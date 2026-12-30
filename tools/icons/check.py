#!/usr/bin/env python3
"""Fails when the generated pack is incomplete or a launcher could not use it."""
import functools, re, subprocess, sys
import xml.etree.ElementTree as ET
from pathlib import Path
from build import KEYWORDS, OUT, ORDER, OVERRIDES, ROOT, SOURCES, load_overrides, load_sources, merge, override_problems, rename, rows
from style import INK, MIN_CONTRAST, MIN_CONTRAST_WHITE, WHITE, contrast, contrast_white

MIN_APP_ICONS = 18_000
MIN_PACKAGES = 40_000
MAX_OTHER = .35
MAX_PATH = 8000
A = "{http://schemas.android.com/apk/res/android}"
ALLOWED = {"vector", "group", "path"}


@functools.lru_cache(maxsize=None)
def upstream_components():
    """The components Arcticons and Lawnicons map, which an override may not replace without `force`."""
    arc_items, _, law_items, arc_svg, law_svg = load_sources()
    return merge(arc_items, law_items, arc_svg, law_svg, {r[0] for r in rows("exclude.txt")})


def check(out=OUT, previous=None, min_icons=MIN_APP_ICONS, excluded=(), min_packages=MIN_PACKAGES):
    bad = []
    fail = lambda cond, msg: bad.append(msg) if cond else None
    read = lambda f: [l.split("\t") for l in (out / "assets" / f).read_text("utf8").splitlines()]
    cat = read("catalog.tsv")
    names = [r[0] for r in cat]
    fail(any(len(r) != 6 for r in cat), "catalog.tsv: wrong column count")
    fail(any(r[-1] not in SOURCES for r in cat), f"catalog.tsv: unknown source {sorted({r[-1] for r in cat} - set(SOURCES))}")
    meta = dict(read("meta.tsv"))
    fail(meta.get("schema") != "2", "meta.tsv: a catalog with a source column needs schema 2")
    fail(len(set(names)) != len(names), "duplicate drawable names")
    for n in names:
        fail(not re.fullmatch(r"[a-z_][a-z0-9_]*", n) or n in KEYWORDS or n.startswith("nb_"), f"bad drawable name: {n}")
    fail(any(r[2] not in ORDER for r in cat), "unknown category id")
    apps = [r for r in cat if r[2] not in ("folders", "calendar", "drawer", "misc")]
    fail(len(apps) < min_icons, f"only {len(apps)} app icons, need {min_icons}")
    other = sum(r[2] == "other" for r in apps) / max(1, len(apps))
    fail(other > MAX_OTHER, f"{other:.0%} of icons are uncategorised")
    files = {f.stem: f for f in (out / "res/drawable").glob("*.xml")}
    fail(set(names) - set(files), f"missing drawables: {sorted(set(names) - set(files))[:5]}")
    fail(set(files) - set(names), f"drawables not in the catalog: {sorted(set(files) - set(names))[:5]}")
    fail(any(f"calendar_{d}" not in files for d in range(1, 32)), "calendar days incomplete")
    for f in ("appfilter.xml", "drawable.xml"):
        fail((out / "res/xml" / f).read_bytes() != (out / "assets" / f).read_bytes(), f"{f}: res and assets differ")
    af = ET.parse(out / "res/xml/appfilter.xml").getroot()
    seen = set()
    for i in af.iter("item"):
        c = i.get("component")
        fail(c in seen, f"duplicate component: {c}")
        fail(not re.fullmatch(r"ComponentInfo\{\w+(\.\w+)+/(?!\.)[\w.$-]+\}", c), f"malformed component: {c}")
        fail(i.get("drawable") not in files, f"appfilter points to missing {i.get('drawable')}")
        seen.add(c)
    packages = {m[1] for i in af.iter("item") if (m := re.match(r"ComponentInfo\{([^/]+)/", i.get("component", "")))}
    fail(len(packages) < min_packages, f"only {len(packages)} packages in the appfilter, need {min_packages}")
    overrides, problems = load_overrides(OVERRIDES.read_text("utf8") if OVERRIDES.exists() else "")
    problems += override_problems(overrides, upstream_components(), set(names))
    bad.extend(problems)
    placed = {i.get("component"): i.get("drawable") for i in af.iter("item")}
    for p, c, d, _, force in overrides:
        if force or (p, c) not in upstream_components():
            fail(placed.get(f"ComponentInfo{{{p}/{c}}}") != rename(d), f"override {p}/{c} is not in the appfilter as {d}")
    masks = [v for t in ("iconback", "iconmask", "iconupon") for e in af.iter(t) for v in e.attrib.values()]
    fail(len(masks) < 3 or any(not (out / f"res/drawable-nodpi/{m}.png").exists() for m in masks), "mask images missing")
    fail({i.get("drawable") for i in ET.parse(out / "res/xml/drawable.xml").getroot().iter("item")} != set(names), "drawable.xml does not match the catalog")
    prefixes = {i.get("prefix") for i in af.iter("calendar")}
    fail(not prefixes or any(f"{p}{d}" not in files for p in prefixes for d in range(1, 32)), "calendar days incomplete")
    for n, f in files.items():
        root = ET.parse(f).getroot()
        paths = list(root.iter("path"))
        fail(len(paths) < 3, f"{n}: tile without artwork")
        if len(paths) < 3:
            continue
        get = lambda e, k: e.get(A + k)
        tile, face = get(paths[1], "fillColor"), paths[1]
        line = {get(e, k) for e in paths[2:] for k in ("fillColor", "strokeColor")} - {None}
        fail(get(paths[0], "fillColor") != INK or get(face, "strokeColor") != INK, f"{n}: the tile outline and shadow must be black")
        fail(not line <= {INK, WHITE} or len(line) != 1, f"{n}: the drawing must be all black or all white, found {sorted(line)}")
        fail(line == {WHITE} and contrast_white(tile) < MIN_CONTRAST_WHITE, f"{n}: white lines are hard to see on {tile}")
        fail(line == {INK} and contrast(tile) < MIN_CONTRAST, f"{n}: the black drawing is hard to see on {tile}")
        colours = {get(e, k) for e in paths for k in ("fillColor", "strokeColor")} - {None}
        fail(not colours <= {INK, WHITE, tile}, f"{n}: only black, white and the tile colour are allowed, found {sorted(colours)}")
        fail(any(e.get(A + "strokeColor") and e.get(A + "strokeLineJoin") != "round" for g in root.iter("group") for e in g), f"{n}: line without round corners")
        for e in root.iter():
            fail(e.tag not in ALLOWED, f"{n}: <{e.tag}> not allowed")
            if e.tag == "path":
                d = e.get(A + "pathData", "")
                fail(not d or len(d) > MAX_PATH or "nan" in d or "inf" in d, f"{n}: bad path data ({len(d)} characters)")
                fail(not (e.get(A + "fillColor") or e.get(A + "strokeColor")), f"{n}: invisible path")
    if previous is not None:
        gone = set(previous) - set(names) - set(excluded)
        fail(gone, f"released names removed: {sorted(gone)[:5]}")
    return bad


def released_names():
    """Drawables in the last release tag. Launchers store names, so they must never disappear."""
    git = lambda *a: subprocess.run(["git", "-C", str(ROOT), *a], capture_output=True, text=True).stdout
    tag = git("tag", "--list", "v*", "--sort=-v:refname").split()
    return [l.split("\t")[0] for l in git("show", f"{tag[0]}:app/src/icons/assets/catalog.tsv").splitlines()] if tag else None


if __name__ == "__main__":
    problems = check(previous=released_names(), excluded=[rename(r[0]) for r in rows("exclude.txt")])
    print("\n".join(problems[:40]) or "icon pack OK")
    sys.exit(bool(problems))
