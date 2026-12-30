#!/usr/bin/env python3
"""Points the data files that are keyed by Lawnicons names at the names that exist once Arcticons comes first.

Run: python3 tools/icons/migrate_names.py [--dry-run]

featured.txt, name_overrides.tsv, category_overrides.tsv and exclude.txt name icons. A Lawnicons icon survives under
its own name when it is still used, or when Arcticons has an icon of that name. Otherwise its components went to
Arcticons icons, and the name becomes the one that took over most of them. Rows that can't be placed are dropped and
listed. Running it again changes nothing."""
import sys
from collections import Counter, defaultdict
import build
from build import ARCTICONS, DATA, KEYWORDS, LAWNICONS, glyphs, merge, parse_appfilter, rename


def raw_name(out):
    """The inverse of rename()."""
    return out[4:] if out.startswith("app_") and (out[4:] in KEYWORDS or out[4:].startswith("nb_")) else out


def name_map():
    """Old (Lawnicons) drawable -> the drawable that replaces it, and the set of names that exist after merging."""
    arc, _ = parse_appfilter((ARCTICONS / "appfilter.xml").read_text("utf8"), label="arcticons")
    law, _ = parse_appfilter((LAWNICONS / "appfilter.xml").read_text("utf8"), label="lawnicons")
    arc_svg, law_svg = glyphs(ARCTICONS), glyphs(LAWNICONS)
    final = merge(arc, law, arc_svg, law_svg)
    kept = {d for d, _, _ in final.values()} | set(arc_svg)
    taken = defaultdict(Counter)
    for p, c, d, _ in law:
        if (p, c) in final:
            taken[d][final[(p, c)][0]] += 1
    new = {d: d if d in kept else max(sorted(t), key=t.get) for d, t in taken.items()}
    return new, kept


def migrate(out, new, kept):
    d = raw_name(out)
    if d in new:
        return rename(new[d])
    if d in kept or out.startswith(("folder_", "drawer_", "misc_")):
        return out
    return None


def main():
    dry = "--dry-run" in sys.argv
    new, kept = name_map()
    for f, columns in (("featured.txt", 1), ("name_overrides.tsv", 2), ("category_overrides.tsv", 2), ("exclude.txt", 1)):
        path = DATA / f
        lines, out, seen, moved, dropped, merged = path.read_text("utf8").splitlines(), [], set(), 0, [], 0
        for line in lines:
            if not line or line.startswith("#"):
                out.append(line)
                continue
            cells = line.split("\t")
            name = migrate(cells[0], new, kept)
            if name is None:
                dropped.append(cells[0])
            elif name in seen:
                merged += 1
            else:
                seen.add(name)
                moved += name != cells[0]
                out.append("\t".join([name, *cells[1:columns]]))
        print(f"{f}: {len(seen)} rows, {moved} renamed, {merged} merged into an earlier row, {len(dropped)} dropped {dropped[:5]}")
        if not dry:
            path.write_text("\n".join(out) + "\n", "utf8")


if __name__ == "__main__":
    main()
