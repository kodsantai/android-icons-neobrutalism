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
| `category_overrides.tsv` | `drawable`, `category id` |
| `name_overrides.tsv` | `drawable`, `display name` |
| `featured.txt` | well-known icons, shown first in their category |
| `exclude.txt` | icons to drop, for example after a trademark request |
| `versions.tsv` | first version of each icon, generated, append-only |

Style rules, enforced by `check.py`: a square tile in one flat colour, a hard black shadow, and one black outline
drawing with sharp corners. Nothing else is coloured.

Launchers save drawable names, so never rename an icon after it has been released.
