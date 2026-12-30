#!/usr/bin/env python3
"""Generates the whole icon pack into app/src/icons. Run: python3 tools/icons/build.py [--only-data]

Icons come from the vendored Arcticons first, then the vendored Lawnicons, then our own artwork. For each component
(package and full class name) the first source that maps it wins. Nothing is fetched while building."""
import datetime, json, re, subprocess, sys, unicodedata, zipfile
from collections import Counter, defaultdict
from multiprocessing import Pool
from pathlib import Path
from html import unescape
from xml.sax.saxutils import escape
import apps, original, render
from style import INK, tile_for

HERE = Path(__file__).resolve().parent
DATA = HERE / "data"
ARCTICONS, LAWNICONS = DATA / "arcticons", DATA / "lawnicons"
ROOT = HERE.parent.parent
OUT = ROOT / "app" / "src" / "icons"
RULES = json.loads((DATA / "categories.json").read_text("utf8"))
ORDER = ["system", "google", "samsung", "social", "messaging", "media", "photo", "games", "finance", "shopping", "food",
         "travel", "health", "education", "productivity", "news", "tools", "weather", "personalization", "lifestyle",
         "folders", "calendar", "drawer", "misc", "other"]
TITLES = {r["id"]: r["title"] for r in RULES["rules"]} | dict(
    folders="Folders", calendar="Calendar", drawer="App drawer", misc="Miscellaneous", other="More apps")
SOURCES = ("arcticons", "lawnicons", "original")
KEYWORDS = set("""abstract assert boolean break byte case catch char class const continue default do double else enum extends
final finally float for goto if implements import instanceof int interface long native new package private protected public
return short static strictfp super switch synchronized this throw throws transient try void volatile while true false null""".split())
FOLDER_COLORS = ["yellow", "blue", "pink", "green", "violet", "orange", "red", "cyan", "teal"]
DRAWER_COLORS = ["yellow", "blue", "pink", "green", "violet", "orange", "red", "teal"]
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
    if d in KEYWORDS or d.startswith("nb_"):
        d = "app_" + d
    return d


def parse_appfilter(text, log=sys.stderr, label="appfilter"):
    """Components of an upstream appfilter: ([(package, class, drawable, name)], [(package, class, prefix)]).

    The name is the item's own `name`, or else the comment above it, which is how Arcticons names its apps. Entries
    with a malformed component and repeated components are skipped and counted."""
    items, cals, expanded, seen, skipped, repeated, name = [], [], [], set(), 0, 0, ""
    for comment, tag, attrs in re.findall(r"<!--(.*?)-->|<(item|calendar)\b([^>]*?)/?>", text, re.S):
        if not tag:
            name = comment.strip()
            continue
        a = {k: unescape(unescape(v)) for k, v in re.findall(r'(\w+)="([^"]*)"', attrs)}
        m = re.fullmatch(r"ComponentInfo\{(\w+(?:\.\w+)+)/([\w.$-]+)\}", a.get("component", ""))
        if not m or (tag == "item" and not a.get("drawable")):
            skipped += 1
            continue
        short = m[2].startswith(".")
        cls = m[1] + m[2] if short else m[2]     # launchers compare full class names
        if tag == "calendar":
            cals.append((m[1], cls, a.get("prefix", "")))
            continue
        item = (m[1], cls, a["drawable"], a.get("name") or name)
        if short:
            expanded.append(item)
        elif item[:2] in seen:
            repeated += 1
        else:
            seen.add(item[:2])
            items.append(item)
    for i in expanded:                   # an entry with the full name wins
        if i[:2] not in seen:
            seen.add(i[:2])
            items.append(i)
        else:
            repeated += 1
    if skipped or repeated:
        print(f"{label}: skipped {skipped} malformed and {repeated} repeated components", file=log)
    return items, cals


def glyphs(folder):
    """name -> svg text, from the vendored zip."""
    zf = zipfile.ZipFile(folder / "glyphs.zip")
    return {n[:-4]: zf.read(n).decode() for n in zf.namelist() if n.endswith(".svg")}


def merge(arcticons, lawnicons, arc_svg, law_svg, excluded=()):
    """Component (package, class) -> (drawable, source, name). Arcticons first, then Lawnicons.

    A Lawnicons icon that has the same name as an Arcticons one is dropped, and its components use the Arcticons icon."""
    final, missing = {}, 0
    for p, c, d, n in arcticons:
        if d in excluded:
            continue
        if d in arc_svg:
            final[(p, c)] = (d, "arcticons", n)
        else:
            missing += 1
    for p, c, d, n in lawnicons:
        if (p, c) in final or d in excluded or re.fullmatch(r"themed_icon_calendar_\d+", d):
            continue
        if d in arc_svg:
            final[(p, c)] = (d, "arcticons", n)
        elif d in law_svg:
            final[(p, c)] = (d, "lawnicons", n)
        else:
            missing += 1
    if missing:
        print(f"skipped {missing} components whose drawable has no glyph", file=sys.stderr)
    return final


# ---------- component overrides

OVERRIDES = DATA / "component_overrides.tsv"
COMPONENT = re.compile(r"ComponentInfo\{(\w+(?:\.\w+)+)/([\w.$-]+)\}")
CALENDAR = "generic:calendar"


def load_overrides(text):
    """Rows of component_overrides.tsv as [(package, class, drawable, reason, force)], and the problems found.

    Columns: `ComponentInfo{package/class}`, our drawable, a reason such as `generic:camera` or `variant-of:whatsapp`, and
    optionally `force`. A bare package is not accepted: nothing here can tell which activity is its launcher."""
    rows_, problems, seen = [], [], set()
    for n, line in enumerate(text.splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        f = line.split("\t")
        where = f"component_overrides.tsv line {n}"
        m = COMPONENT.fullmatch(f[0])
        if not m:
            problems.append(f"{where}: malformed component {f[0]!r}, it must be ComponentInfo{{package/class}}")
        elif len(f) < 3 or not f[1].strip() or not f[2].strip():
            problems.append(f"{where}: needs a drawable and a reason")
        elif len(f) > 4 or (len(f) == 4 and f[3] not in ("", "force")):
            problems.append(f"{where}: the fourth column can only be `force`")
        elif (m[1], m[2]) in seen:
            problems.append(f"{where}: duplicate component {f[0]}")
        else:
            seen.add((m[1], m[2]))
            rows_.append((m[1], m[2], f[1].strip(), f[2].strip(), len(f) == 4 and f[3] == "force"))
    return rows_, problems


def override_problems(overrides, final, icons):
    """Overrides whose drawable doesn't exist, or that replace a component an upstream source already maps.

    [final] is what Arcticons and Lawnicons map, and [icons] the names of every icon in the pack."""
    problems = []
    for p, c, d, reason, force in overrides:
        if rename(d) not in icons:
            problems.append(f"override {p}/{c}: no icon named {d}")
        elif reason == CALENDAR and not (d.endswith("_31") and all(f"{d[:-2]}{day}" in icons for day in range(1, 32))):
            problems.append(f"override {p}/{c}: a calendar needs a drawable like calendar_31 with all 31 pages")
        if (p, c) in final and not force:
            problems.append(f"override {p}/{c}: already mapped to {final[(p, c)][0]}, add `force` to replace it")
    return problems


def calendar_prefixes(cals, svg):
    """Prefixes of the calendar icons that have all 31 days, in the order the appfilter lists them."""
    prefixes = list(dict.fromkeys(p for _, _, p in cals if p))
    whole = [p for p in prefixes if all(f"{p}{d}" in svg for d in range(1, 32))]
    if len(whole) != len(prefixes):
        print(f"calendar prefixes without 31 pages: {sorted(set(prefixes) - set(whole))}", file=sys.stderr)
    return whole


def calendar_label(prefix):
    words = [w for w in prefix.split("_") if w and w != "calendar"]
    return " ".join(words).title()


def released():
    """Is there a release tag? Launchers save icon names, so after the first release versions.tsv is append-only."""
    tags = subprocess.run(["git", "-C", str(ROOT), "tag", "--list", "v*"], capture_output=True, text=True).stdout
    return bool(tags.split())


# ---------- categories

# Arcticons icons that are shapes, symbols or folders and not apps
PICKER_PREFIXES = (("emoji_", "misc"), ("letter_", "misc"), ("number_", "misc"), ("symbol_", "misc"), ("arcticons_", "misc"),
                   ("file_", "misc"), ("folder_", "folders"), ("drawer", "drawer"), ("currency_", "finance"))
# tile colours by category exist for these, see style.py
TILE_CATEGORIES = set(ORDER) - {"folders", "calendar", "drawer", "misc"}
ALTERNATIVE = re.compile(r"(_alt(_\d+)?|_\d+)$")


def picker_category(drawable, title):
    for prefix, cat in PICKER_PREFIXES:
        if drawable.startswith(prefix):
            return cat
    return category_of(title, drawable, "")


def tokens(s):
    return {x for x in re.findall(r"[0-9]*[^\W\d_]+[0-9]*|[0-9]+", re.sub(r"(?<=[a-z])(?=[A-Z])", " ", s).lower())}


GENERIC = set("com org net android app apps mobile co io de uk".split())


def category_of(name, drawable, package):
    toks = tokens(name) | tokens(drawable)
    for s in package.split("."):
        if s not in GENERIC:
            toks |= tokens(s)
    hay = f"{name} {drawable} {package}".lower()
    # "fallback" rules are only tried when nothing above matched, so adding one can't move an icon that has a category
    for rules in (RULES["rules"], RULES.get("fallback", [])):
        for r in rules:
            if any(package == p or package.startswith(p + ".") for p in r.get("pkg", [])):
                return r["id"]
        for r in rules:
            if toks & set(r.get("kw", [])):
                return r["id"]
        for r in rules:
            if any(s in hay for s in r.get("sub", [])):
                return r["id"]
    return "other"


# ---------- drawing

def draw(job):
    name, svg, tile, line, width = job
    groups = render.icon(svg, tile, line, width)
    return name, render.vector_of(groups), groups[1].fill_ratio


def slug(s):
    return re.sub(r"[^a-z0-9]", "", s.lower())


def sort_key(name):
    s = unicodedata.normalize("NFKD", name)
    return "".join(c for c in s if not unicodedata.combining(c)).casefold(), name


def load_sources():
    """What the generator reads: Arcticons and Lawnicons components, calendars and glyphs."""
    arc_items, arc_cals = parse_appfilter((ARCTICONS / "appfilter.xml").read_text("utf8"), label="arcticons")
    law_items, _ = parse_appfilter((LAWNICONS / "appfilter.xml").read_text("utf8"), label="lawnicons")
    return arc_items, arc_cals, law_items, glyphs(ARCTICONS), glyphs(LAWNICONS)


def main():
    arc_items, arc_cals, law_items, arc_svg, law_svg = load_sources()
    excluded = {r[0] for r in rows("exclude.txt")}
    final = merge(arc_items, law_items, arc_svg, law_svg, excluded)
    items = [(p, c, d, n) for (p, c), (d, _, n) in final.items()]
    source_of = {d: s for d, s, _ in final.values()}
    names, votes, packages = defaultdict(Counter), defaultdict(Counter), defaultdict(list)
    for p, _, d, n in items:
        names[d][n] += 1
        packages[d].append(p)
        votes[d][category_of(n, d, p)] += 1
    # Lawnicons names its apps with care, so its names are tried for the title and kept as aliases: the names it gave
    # the same drawable, and the names it gave components that Arcticons drew with another drawable
    same_name, known_as = defaultdict(Counter), defaultdict(Counter)
    for p, c, d, n in law_items:
        hit = final.get((p, c))
        if n and d not in excluded:
            same_name[d][n] += 1
        if hit and hit[1] == "arcticons" and n and hit[0] not in excluded:
            known_as[hit[0]][n] += 1
    name_over, cat_over = dict(rows("name_overrides.tsv")), dict(rows("category_overrides.tsv"))
    cal_prefixes = calendar_prefixes(arc_cals, arc_svg)
    pages = {f"{p}{d}": (p, d) for p in cal_prefixes for d in range(1, 32)}

    icons, jobs, tile_inputs = {}, [], {}    # drawable -> (title, category, aliases, source)
    used = set(names)
    for d in sorted(names):
        if d in pages:
            continue
        out, src = rename(d), source_of[d]
        ranked = [n for n, _ in names[d].most_common()]
        # "native name ~~ Latin name": show the Latin one, keep both searchable
        known, extra = [n for n, _ in known_as[d].most_common()], [n for n, _ in same_name[d].most_common()]
        parts = [x.strip() for n in known + extra + ranked for x in n.split("~~")]
        own = [n for n in parts if slug(n) in (slug(d), slug(d.removeprefix("generic_")))]
        fallback = (known or extra or ranked)[0].split("~~")[-1].strip()
        title = name_over.get(out) or (own or [fallback])[0]
        cat = cat_over.get(out) or min(votes[d], key=lambda c: (c == "other", -votes[d][c], ORDER.index(c)))
        art, width = (arc_svg if src == "arcticons" else law_svg)[d], render.UPSTREAM_WIDTH[src]
        if out in original.BRANDS and src == "lawnicons":
            art, width, src = original.BRANDS[out], render.UPSTREAM_WIDTH["original"], "original"
        icons[out] = (title, cat, [a for a in dict.fromkeys(parts) if a != title and a.lower() not in BLOCKED_ALIASES], src)
        tile, line = tile_for(d, ranked, packages[d], cat)
        jobs.append((out, art, tile, line, width))
        tile_inputs[out] = (len(jobs) - 1, d, ranked, packages[d])
    # Original drawings of popular apps that neither upstream set covers. Their components are in component_overrides.tsv.
    for d, (title, cat, aliases, art) in sorted(apps.APPS.items()):
        if d in icons:
            sys.exit(f"apps.py: {d} is already an icon of the pack")
        icons[d] = (title, cat, aliases, "original")
        tile, line = tile_for(d, [title], [], cat)
        jobs.append((d, art, tile, line, render.UPSTREAM_WIDTH["arcticons"]))
    mapped = len(icons)

    # Arcticons icons no component points to are still offered in the picker. They are sorted by what their name says.
    for d in sorted(set(arc_svg) - used - set(pages) - excluded):
        out = rename(d)
        title = name_over.get(out) or d.strip("_").replace("_", " ").title()
        cat = cat_over.get(out) or picker_category(d, title)
        icons[out] = (title, cat, [], "arcticons")
        tile, line = tile_for(d, [title], [], cat if cat in TILE_CATEGORIES else "other")
        jobs.append((out, arc_svg[d], tile, line, render.UPSTREAM_WIDTH["arcticons"]))
    # an alternative drawing of an app belongs where the app does
    for out, (title, cat, aliases, src) in list(icons.items()):
        base = ALTERNATIVE.sub("", out)
        if cat == "other" and base != out and out not in cat_over and icons.get(base, ("", "other"))[1] != "other":
            icons[out] = (title, icons[base][1], aliases, src)
            if out in tile_inputs:                  # its tile colour may depend on the category
                at, d, ranked, pkgs = tile_inputs[out]
                tile, line = tile_for(d, ranked, pkgs, icons[out][1])
                jobs[at] = (*jobs[at][:2], tile, line, jobs[at][4])
    app_icons = len(icons)

    def add(prefix, cat, art, colors, label):
        for key, body in art.items():
            for c in colors:
                n = f"{prefix}_{key}_{c}"
                icons[n] = (f"{label(key.replace('_', ' '))} ({c})", cat, [], "original")
                jobs.append((n, wrap(body), c, INK, render.UPSTREAM_WIDTH["original"]))
    wrap = lambda b: f'<svg xmlns="http://www.w3.org/2000/svg" width="192" height="192" fill="none">{b}</svg>'
    add("folder", "folders", {e: original.folder(e) for e in original.E}, FOLDER_COLORS,
        lambda k: "Folder" if k == "plain" else f"{k.capitalize()} folder")
    add("drawer", "drawer", original.DRAWER, DRAWER_COLORS, lambda k: f"App drawer {k}")
    add("misc", "misc", original.MISC, MISC_COLORS, str.capitalize)

    cal_order = {}
    for n, (prefix, day) in pages.items():
        label = "" if prefix == "calendar_" else f" ({calendar_label(prefix)})"
        icons[n] = (f"Calendar {day}{label}", "calendar", [], "arcticons")
        cal_order[n] = (cal_prefixes.index(prefix), day)
        jobs.append((n, arc_svg[n], "yellow", INK, render.UPSTREAM_WIDTH["arcticons"]))

    versions, ver = (dict(rows("versions.tsv")) if released() and (DATA / "versions.tsv").exists() else {}), version()
    for d in sorted(icons):
        versions.setdefault(d, ver)
    (DATA / "versions.tsv").write_text("".join(f"{k}\t{v}\n" for k, v in sorted(versions.items())), "utf8")

    featured = {r[0]: i for i, r in enumerate(rows("featured.txt"))}
    unknown = (set(featured) | set(name_over) | set(cat_over)) - set(icons) - {rename(d) for d in excluded}
    if unknown:
        sys.exit(f"data files name icons that do not exist: {sorted(unknown)}")
    key = lambda d: (ORDER.index(icons[d][1]), featured.get(d, len(featured)), cal_order.get(d, (0, 0)), sort_key(icons[d][0]), d)
    order = sorted(icons, key=key)
    index = {d: i for i, d in enumerate(order)}

    for sub in ("res/drawable", "res/drawable-nodpi", "res/xml", "assets"):
        (OUT / sub).mkdir(parents=True, exist_ok=True)
    clean = lambda s: re.sub(r"\s+", " ", s.replace("|", "/")).strip()
    tsv = lambda f, rs: (OUT / "assets" / f).write_text("".join("\t".join(map(str, r)) + "\n" for r in rs), "utf8")
    tsv("catalog.tsv", [(d, clean(icons[d][0]), icons[d][1], versions[d], "|".join(map(clean, icons[d][2])), icons[d][3]) for d in order])
    count = Counter(v[1] for v in icons.values())
    tsv("categories.tsv", [(c, TITLES[c], count[c]) for c in ORDER if count[c]])
    mapped_to = {(p, c): rename(d) for p, c, d, _ in items if rename(d) in index and "." in p}   # upstream lists letters as fake packages
    overrides, bad = load_overrides(OVERRIDES.read_text("utf8") if OVERRIDES.exists() else "")
    bad += override_problems(overrides, final, set(icons))
    if bad:
        sys.exit("\n".join(bad[:20]))
    extra_cals = []
    for p, c, d, reason, _ in overrides:
        mapped_to[(p, c)] = rename(d)
        if reason == CALENDAR:
            extra_cals.append((p, c, d[:-2]))
    comps = sorted((p, c, d) for (p, c), d in mapped_to.items())
    short = lambda p, c: c[len(p):] if c.startswith(p + ".") else c
    tsv("components.tsv", [(p, short(p, c), index[d]) for p, c, d in comps])
    old = OUT / "assets" / "meta.tsv"
    prev = dict(r.split("\t") for r in old.read_text("utf8").splitlines()) if old.exists() else {}
    tsv("meta.tsv", [("schema", 2), ("version", ver), ("date", prev["date"] if prev.get("version") == ver else TODAY),
                     ("iconCount", len(icons)), ("newCount", sum(versions[d] == ver for d in icons))])

    x = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>",
         "  <iconback " + " ".join(f'img{i}="iconback_{i}"' for i in range(1, len(BACK_COLORS) + 1)) + "/>",
         '  <iconmask img1="iconmask"/>', '  <iconupon img1="iconupon"/>', '  <scale factor="0.62"/>']
    x += [f'  <calendar component="ComponentInfo{{{p}/{c}}}" prefix="{k}"/>' for p, c, k in sorted(set(arc_cals) | set(extra_cals)) if k in cal_prefixes]
    x += [f'  <item component="ComponentInfo{{{p}/{c}}}" drawable="{d}"/>' for p, c, d in comps]
    y = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", "  <version>1</version>"]
    for c in ORDER:
        if count[c]:
            y.append(f'  <category title="{escape(TITLES[c])}"/>')
            y += [f'  <item drawable="{d}"/>' for d in order if icons[d][1] == c]
    for f, lines in (("appfilter.xml", x), ("drawable.xml", y)):
        for sub in ("res/xml", "assets"):
            (OUT / sub / f).write_text("\n".join(lines + ["</resources>", ""]), "utf8")

    by_source = Counter(v[3] for v in icons.values())
    print(f"{len(overrides)} component overrides")
    print(f"{app_icons} app icons ({mapped} mapped, {app_icons - mapped} only in the picker) + {len(icons) - app_icons} original, "
          f"{len(comps)} components, {len({p for p, _, _ in comps})} packages, other {count['other'] / app_icons:.0%}, "
          f"sources {dict(by_source)}")
    if "--only-data" in sys.argv:
        return
    dst = OUT / "res" / "drawable"
    for f in dst.glob("*.xml"):
        if f.stem not in icons:
            f.unlink()
    large = []
    with Pool() as pool:
        for n, xml, ratio in pool.imap_unordered(draw, jobs, 32):
            (dst / f"{n}.xml").write_text(xml, "utf8")
            if ratio > render.LARGE_FILL:
                large.append((n, ratio))
    # for review only, never fails the build
    (OUT / "large_fills.tsv").write_text("".join(f"{n}\t{r:.0%}\n" for n, r in sorted(large)), "utf8")
    print(f"{len(large)} glyphs have more than {render.LARGE_FILL:.0%} of their box filled, see app/src/icons/large_fills.tsv")
    for n, g in render.masks(BACK_COLORS).items():
        render.image_of(g, 192).save(OUT / "res" / "drawable-nodpi" / f"{n}.png", optimize=True)


if __name__ == "__main__":
    main()
