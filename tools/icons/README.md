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
| `brand_tiles.txt` | tile colour for known brands |
| `region_fills.json` | fills for multi-colour logos, largest area first |
| `category_overrides.tsv` | `drawable`, `category id` |
| `name_overrides.tsv` | `drawable`, `display name` |
| `featured.txt` | well-known icons, shown first in their category |
| `exclude.txt` | icons to drop, for example after a trademark request |
| `versions.tsv` | first version of each icon, generated, append-only |

Launchers save drawable names, so never rename an icon after it has been released.
