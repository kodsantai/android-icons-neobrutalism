# Icon generator

```bash
pip install -r tools/icons/requirements.txt
python3 tools/icons/build.py              # everything, 1 to 2 minutes
python3 tools/icons/build.py --only-data  # names, categories and launcher files only
python3 tools/icons/check.py
python3 -m unittest discover tools/icons
```

Output goes to `app/src/icons`. Never edit it by hand. Change these files in `data/` instead:

| File | Purpose |
|---|---|
| `brand_colours.txt` | brand colour for well-known apps, checked first |
| `simple_icons_hex.json` | brand colours from Simple Icons |
| `logo_colours.json` | main colour of open-licensed logos, for brands the other two do not know |
| `category_overrides.tsv` | `drawable`, `category id` |
| `name_overrides.tsv` | `drawable`, `display name` |
| `featured.txt` | well-known icons, shown first in their category |
| `exclude.txt` | icons to drop, for example after a trademark request |
| `versions.tsv` | first version of each icon, generated, append-only |

Style rules, enforced by `check.py`: a square tile in one flat colour, a hard black shadow, and one thick black line
drawing with round corners. The main detail of a logo is solid black. The tile has the colour of the brand, lightened when
black would be hard to see on it, or white for black and white brands. Apps with an unknown brand get a colour that fits
their name or category. Nothing else is coloured.

Launchers save drawable names, so never rename an icon after it has been released.
