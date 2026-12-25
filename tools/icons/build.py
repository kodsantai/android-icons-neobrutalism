#!/usr/bin/env python3
"""Generates the whole icon pack into app/src/icons. Run: python3 tools/icons/build.py [--only-data]"""
import datetime, json, re, shutil, sys, unicodedata, zipfile
from collections import Counter, defaultdict
from multiprocessing import Pool
from pathlib import Path
from html import unescape
from xml.sax.saxutils import escape
import original, render
from style import PALETTE, REGION_FILLS, tile_for

HERE = Path(__file__).resolve().parent
DATA, UP = HERE / "data", HERE / "data" / "lawnicons"
ROOT = HERE.parent.parent
OUT = ROOT / "app" / "src" / "icons"
RULES = json.loads((DATA / "categories.json").read_text("utf8"))
ORDER = ["system", "google", "samsung", "social", "messaging", "media", "photo", "games", "finance", "shopping", "food",
         "travel", "health", "education", "productivity", "news", "tools", "weather", "personalization", "lifestyle",
         "folders", "calendar", "drawer", "misc", "other"]
TITLES = {r["id"]: r["title"] for r in RULES["rules"]} | dict(
    folders="Folders", calendar="Calendar", drawer="App drawer", misc="Miscellaneous", other="More apps")
KEYWORDS = set("""abstract assert boolean break byte case catch char class const continue default do double else enum extends
final finally float for goto if implements import instanceof int interface long native new package private protected public
return short static strictfp super switch synchronized this throw throws transient try void volatile while true false null""".split())
FOLDER_COLORS = ["yellow", "blue", "pink", "green", "violet", "orange", "red", "cyan", "white"]
DRAWER_COLORS = ["yellow", "blue", "pink", "green", "violet", "orange", "red", "white"]
MISC_COLORS = ["yellow", "blue", "pink", "green", "violet"]
BACK_COLORS = ["yellow", "blue", "pink", "green", "orange", "violet", "teal", "cyan"]
BLOCKED_ALIASES = {"spotifuck"}
TODAY = datetime.date.today().isoformat()


def rows(name):
    return [l.split("\t") for l in (DATA / name).read_text("utf8").splitlines() if l and not l.startswith("#")]


def version():
    f = ROOT / "gradle.properties"
    m = re.search(r"^VERSION_NAME=(.+)$", f.read_text("utf8") if f.exists() else "", re.M)
    return m[1].strip() if m else "1.0.0"


# ---------- upstream mapping

def rename(d):
    d = re.sub(r"^themed_icon_calendar_(\d+)$", r"calendar_\1", d)
    if d in KEYWORDS or d.startswith("nb_"):
        d = "app_" + d
    return d


def load_mapping():
    text = (UP / "appfilter.xml").read_text("utf8")
    items, cals, expanded, seen, skipped = [], [], [], set(), 0
    for tag, attrs in re.findall(r"<(item|calendar)\b([^>]*?)/?>", text):
        a = {k: unescape(unescape(v)) for k, v in re.findall(r'(\w+)="([^"]*)"', attrs)}
        m = re.fullmatch(r"ComponentInfo\{([\w.]+)/([\w.$-]+)\}", a.get("component", ""))
        if not m:
            skipped += 1
            continue
        short = m[2].startswith(".")
        cls = m[1] + m[2] if short else m[2]     # launchers compare full class names
        m = (m[0], m[1], cls)
        if tag == "calendar":
            cals.append((m[1], m[2], a.get("name", "Calendar")))
        elif short:
            expanded.append((m[1], m[2], a["drawable"], a["name"]))
        elif (m[1], m[2]) not in seen:
            seen.add((m[1], m[2]))
            items.append((m[1], m[2], a["drawable"], a["name"]))
    for i in expanded:                   # an entry with the full name wins
        if i[:2] not in seen:
            seen.add(i[:2])
            items.append(i)
    if skipped:
        print(f"skipped {skipped} malformed upstream components", file=sys.stderr)
    for p, c, n in cals:                 # static icon for launchers without calendar support
        if (p, c) not in seen:
            seen.add((p, c))
            items.append((p, c, "google_calendar" if p == "com.google.android.calendar" else "calendar", n))
    return items, cals


# ---------- categories

def tokens(s):
    return {x for x in re.findall(r"[0-9]*[^\W\d_]+[0-9]*|[0-9]+", re.sub(r"(?<=[a-z])(?=[A-Z])", " ", s).lower())}


GENERIC = set("com org net android app apps mobile co io de uk".split())


def category_of(name, drawable, package):
    toks = tokens(name) | tokens(drawable)
    for s in package.split("."):
        if s not in GENERIC:
            toks |= tokens(s)
    hay = f"{name} {drawable} {package}".lower()
    for r in RULES["rules"]:
        if any(package == p or package.startswith(p + ".") for p in r.get("pkg", [])):
            return r["id"]
    for r in RULES["rules"]:
        if toks & set(r.get("kw", [])):
            return r["id"]
    for r in RULES["rules"]:
        if any(s in hay for s in r.get("sub", [])):
            return r["id"]
    return "other"


# ---------- drawing

def draw(job):
    name, kind, args = job
    if kind == "glyph":
        g = render.HANDMADE[name]() if name in render.HANDMADE else render.icon(*args)
    else:
        g = render.calendar(*args)
    return name, render.vector_of(g)


def slug(s):
    return re.sub(r"[^a-z0-9]", "", s.lower())


def sort_key(name):
    s = unicodedata.normalize("NFKD", name)
    return "".join(c for c in s if not unicodedata.combining(c)).casefold(), name


def main():
    items, cals = load_mapping()
    excluded = {r[0] for r in rows("exclude.txt")}
    items = [i for i in items if i[2] not in excluded]
    names, votes = defaultdict(Counter), defaultdict(Counter)
    for p, _, d, n in items:
        names[d][n] += 1
        votes[d][category_of(n, d, p)] += 1
    name_over, cat_over = dict(rows("name_overrides.tsv")), dict(rows("category_overrides.tsv"))
    zf = zipfile.ZipFile(UP / "glyphs.zip")
    svg = {n[:-4]: zf.read(n).decode() for n in zf.namelist()}

    icons, jobs = {}, []                 # drawable -> (title, category, aliases)
    for d in sorted(names):
        if d not in svg or re.fullmatch(r"themed_icon_calendar_\d+", d):
            continue
        out = rename(d)
        ranked = [n for n, _ in names[d].most_common()]
        # "native name ~~ Latin name": show the Latin one, keep both searchable
        parts = [x.strip() for n in ranked for x in n.split("~~")]
        own = [n for n in parts if slug(n) in (slug(d), slug(d.removeprefix("generic_")))]
        title = name_over.get(out) or (own or [ranked[0].split("~~")[-1].strip()])[0]
        cat = cat_over.get(out) or min(votes[d], key=lambda c: (c == "other", -votes[d][c], ORDER.index(c)))
        icons[out] = (title, cat, [a for a in dict.fromkeys(parts) if a != title and a.lower() not in BLOCKED_ALIASES])
        jobs.append((out, "glyph", (svg[d], tile_for(d, ranked), REGION_FILLS.get(d))))
    app_icons = len(icons)

    def add(prefix, cat, art, colors, label):
        for key, body in art.items():
            for c in colors:
                n = f"{prefix}_{key}_{c}"
                icons[n] = (f"{label(key.replace('_', ' '))} ({c})", cat, [])
                jobs.append((n, "glyph", (wrap(body), c, None)))
    wrap = lambda b: f'<svg xmlns="http://www.w3.org/2000/svg" width="192" height="192" fill="none">{b}</svg>'
    add("folder", "folders", {e: original.folder(e) for e in original.E}, FOLDER_COLORS,
        lambda k: "Folder" if k == "plain" else f"{k.capitalize()} folder")
    add("drawer", "drawer", original.DRAWER, DRAWER_COLORS, lambda k: f"App drawer {k}")
    add("misc", "misc", original.MISC, MISC_COLORS, str.capitalize)
    for day in range(1, 32):
        icons[f"calendar_{day}"] = (f"Calendar {day}", "calendar", [])
        jobs.append((f"calendar_{day}", "calendar", (svg[f"themed_icon_calendar_{day}"],)))

    versions, ver = dict(rows("versions.tsv")) if (DATA / "versions.tsv").exists() else {}, version()
    for d in sorted(icons):
        versions.setdefault(d, ver)
    (DATA / "versions.tsv").write_text("".join(f"{k}\t{v}\n" for k, v in sorted(versions.items())), "utf8")

    featured = {r[0]: i for i, r in enumerate(rows("featured.txt"))}
    unknown = (set(featured) | set(name_over) | set(cat_over)) - set(icons) - {rename(d) for d in excluded}
    if unknown:
        sys.exit(f"data files name icons that do not exist: {sorted(unknown)}")
    key = lambda d: (ORDER.index(icons[d][1]), featured.get(d, len(featured)), [int(d[9:])] if icons[d][1] == "calendar" and d[9:].isdigit() else [0], sort_key(icons[d][0]), d)
    order = sorted(icons, key=key)
    index = {d: i for i, d in enumerate(order)}

    for sub in ("res/drawable", "res/drawable-nodpi", "res/xml", "assets"):
        (OUT / sub).mkdir(parents=True, exist_ok=True)
    clean = lambda s: re.sub(r"\s+", " ", s.replace("|", "/")).strip()
    tsv = lambda f, rs: (OUT / "assets" / f).write_text("".join("\t".join(map(str, r)) + "\n" for r in rs), "utf8")
    tsv("catalog.tsv", [(d, clean(icons[d][0]), icons[d][1], versions[d], "|".join(map(clean, icons[d][2]))) for d in order])
    count = Counter(c for _, c, _ in icons.values())
    tsv("categories.tsv", [(c, TITLES[c], count[c]) for c in ORDER if count[c]])
    comps = sorted((p, c, rename(d)) for p, c, d, _ in items if rename(d) in index and "." in p)   # upstream lists letters as fake packages
    short = lambda p, c: c[len(p):] if c.startswith(p + ".") else c
    tsv("components.tsv", [(p, short(p, c), index[d]) for p, c, d in comps])
    old = OUT / "assets" / "meta.tsv"
    prev = dict(r.split("\t") for r in old.read_text("utf8").splitlines()) if old.exists() else {}
    tsv("meta.tsv", [("schema", 1), ("version", ver), ("date", prev["date"] if prev.get("version") == ver else TODAY),
                     ("iconCount", len(icons)), ("newCount", sum(versions[d] == ver for d in icons))])

    x = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>",
         "  <iconback " + " ".join(f'img{i}="iconback_{i}"' for i in range(1, len(BACK_COLORS) + 1)) + "/>",
         '  <iconmask img1="iconmask"/>', '  <iconupon img1="iconupon"/>', '  <scale factor="0.62"/>']
    x += [f'  <calendar component="ComponentInfo{{{p}/{c}}}" prefix="calendar_"/>' for p, c, _ in sorted(set(cals))]
    x += [f'  <item component="ComponentInfo{{{p}/{c}}}" drawable="{d}"/>' for p, c, d in comps]
    y = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", "  <version>1</version>"]
    for c in ORDER:
        if count[c]:
            y.append(f'  <category title="{escape(TITLES[c])}"/>')
            y += [f'  <item drawable="{d}"/>' for d in order if icons[d][1] == c]
    for f, lines in (("appfilter.xml", x), ("drawable.xml", y)):
        for sub in ("res/xml", "assets"):
            (OUT / sub / f).write_text("\n".join(lines + ["</resources>", ""]), "utf8")

    print(f"{app_icons} app icons + {len(icons) - app_icons} original, {len(comps)} components, "
          f"{len({p for p, _, _ in comps})} packages, other {count['other'] / app_icons:.0%}")
    if "--only-data" in sys.argv:
        return
    assert set(REGION_FILLS) <= set(svg), set(REGION_FILLS) - set(svg)
    dst = OUT / "res" / "drawable"
    for f in dst.glob("*.xml"):
        if f.stem not in icons:
            f.unlink()
    with Pool() as pool:
        for n, xml in pool.imap_unordered(draw, jobs, 32):
            (dst / f"{n}.xml").write_text(xml, "utf8")
    for n, g in render.masks(BACK_COLORS).items():
        render.image_of(g, 192).save(OUT / "res" / "drawable-nodpi" / f"{n}.png", optimize=True)


if __name__ == "__main__":
    main()
