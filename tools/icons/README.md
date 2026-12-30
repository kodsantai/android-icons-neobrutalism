# Icon generator

```bash
pip install -r tools/icons/requirements.txt
python3 tools/icons/build.py              # everything, about 2 minutes on 10 cores
python3 tools/icons/build.py --only-data  # names, categories and launcher files only
python3 tools/icons/check.py
python3 -m unittest discover tools/icons
```

Output goes to `app/src/icons`. Never edit it by hand. Nothing is fetched while building: the sources are vendored in
`data/arcticons/` and `data/lawnicons/`, each with the commit it was taken from. `update_upstream.py <sha>` refreshes the
Arcticons copy.

## Where icons come from

1. **Arcticons**: every glyph in `data/arcticons/glyphs.zip` is in the pack, under its own name. Those no component points to
   are offered in the picker under "More apps". The nine calendar prefixes (31 pages each) are the calendar icons.
2. **Lawnicons**: icons for components Arcticons doesn't map. A Lawnicons icon with the same name as an Arcticons one is
   dropped, and its components use the Arcticons icon.
3. **Originals** (`original.py`, `apps.py`): folders, app drawers, miscellaneous icons, and line drawings of popular apps no upstream covers. Their components are in `component_overrides.tsv` with the reason `original:<drawable>`.

After that, `data/component_overrides.tsv` adds components for common OEM and regional apps: system apps mapped to a
generic icon of this pack (`generic:camera`) and other builds of an app we already draw (`variant-of:whatsapp`). Each row
is a full `ComponentInfo{package/class}`, one of our own drawables and a reason. `check.py` rejects a missing drawable,
a duplicate, a missing reason and a component that Arcticons or Lawnicons already map, unless the row says `force`.

For each component (package and full class name) the first source that maps it wins. `catalog.tsv` has a sixth column,
`source`, and `meta.tsv` says `schema 2`. `migrate_names.py` points the data files below at the surviving names, and can
be run again after changing the sources.

Change these files in `data/` instead:

| File | Purpose |
|---|---|
| `brand_colours.txt` | brand colour for well-known apps, checked first |
| `simple_icons_hex.json` | brand colours from Simple Icons |
| `logo_colours.json` | main colour of open-licensed logos, for brands the other two do not know |
| `category_overrides.tsv` | `drawable`, `category id` |
| `name_overrides.tsv` | `drawable`, `display name` |
| `featured.txt` | well-known icons, shown first in their category |
| `exclude.txt` | icons to drop, for example after a trademark request |
| `component_overrides.tsv` | extra components mapped to our own icons, see above |
| `dark_tiles.txt` | apps that get a dark tile with white lines although their brand colour is not black |
| `versions.tsv` | first version of each icon, generated, append-only |

## Vector output

The icons are VectorDrawables, and there are 20,000 of them, so their size is most of the APK. `render.py` writes them
compactly: the glyph's scale and shift are baked into its points (no `<group>`), paths use relative commands, `H` and `V`
and no separators the syntax doesn't need, and neighbouring line-only paths of one style become one path. Two checks keep
this lossless. Paths are only merged if the icon looks the same, because an edge shared by two paths is drawn twice and
comes out darker than the same edge drawn once. And each icon gets the fewest decimals (1 to 3) at which it differs from
the full-precision drawing in at most 0.1% of its pixels by more than 32/255. Both compare the icon at 192 px, drawn at
twice the size and averaged down: the rasteriser rounds edge coverage to quarters, so a change of a thousandth of a pixel
would otherwise flip edge pixels by 64/255.

Style rules, enforced by `check.py`: a square tile in one flat colour, a hard black shadow, and one thin line drawing with
round corners, 3.2 wide in the 192 space whatever the source. The main detail of a logo is solid. The tile has the colour
of the brand, lightened when black lines would be hard to see on it, or white for white and grey brands. Black and
near-black brands get a dark tile (#1C1C1C) and white lines. Apps with an unknown brand get a colour that fits their name or
category. The tile outline and shadow are always black, and nothing else is coloured. A glyph with more than 30% of its
box filled is listed in `app/src/icons/large_fills.tsv` for review.

Launchers save drawable names, so never rename an icon after it has been released.
