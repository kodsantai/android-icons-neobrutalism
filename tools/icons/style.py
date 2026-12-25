"""Palette and colour selection."""
import hashlib, json, math, re, unicodedata
from pathlib import Path

DATA = Path(__file__).parent / "data"
INK = "#111111"
PALETTE = dict(
    yellow="#FFD02F", orange="#FF8B3D", red="#FF5A52", pink="#FF7BC0", magenta="#E85BEA", violet="#A97BFF",
    indigo="#7C8CFF", blue="#3FA2FF", cyan="#4FDDF0", teal="#1FD6A6", green="#54D65B", lime="#B8F02E",
    cream="#FFF3D1", white="#FFFFFF")
# Fill for enclosed regions by nesting depth: 1st, 2nd. Deeper regions go back to the tile colour.
ACCENTS = {c: ("white", "yellow") for c in PALETTE} | dict(
    yellow=("white", "red"), cyan=("white", "pink"), lime=("white", "pink"), indigo=("white", "pink"),
    magenta=("white", "cyan"), cream=("yellow", "red"), white=("yellow", "blue"))
_WEIGHTED = (["yellow"] * 3 + ["pink"] * 3 + ["blue"] * 3 + ["orange", "violet", "teal", "red", "lime", "cyan", "green"] * 2
             + ["indigo", "magenta", "cream", "white"])


def norm(s):
    s = unicodedata.normalize("NFKD", s.lower()).replace("+", "plus")
    return re.sub(r"[^\w]|_", "", "".join(c for c in s if not unicodedata.combining(c)))


def hex_of(c):
    return PALETTE.get(c, c)


def _oklch(h):
    r, g, b = (int(h.lstrip("#")[i:i + 2], 16) / 255 for i in (0, 2, 4))
    r, g, b = (x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4 for x in (r, g, b))
    l = (.4122214708 * r + .5363325363 * g + .0514459929 * b) ** (1 / 3)
    m = (.2119034982 * r + .6806995451 * g + .1073969566 * b) ** (1 / 3)
    s = (.0883024619 * r + .2817188376 * g + .6299787005 * b) ** (1 / 3)
    a = 1.9779984951 * l - 2.428592205 * m + .4505937099 * s
    bb = .0259040371 * l + .7827717662 * m - .808675766 * s
    return .2104542553 * l + .793617785 * m - .0040720468 * s, math.hypot(a, bb), math.degrees(math.atan2(bb, a)) % 360


_HUES = {k: _oklch(v)[2] for k, v in PALETTE.items() if k not in ("cream", "white")}


def snap(h):
    """Nearest palette colour by hue, so every brand stays loud and black outlines stay visible."""
    light, chroma, hue = _oklch(h)
    if chroma < .045:
        return "white" if light < .5 else "cream"
    return min(_HUES, key=lambda k: abs((_HUES[k] - hue + 180) % 360 - 180))


_BRANDS = {}
for _line in (DATA / "brand_tiles.txt").read_text("utf8").splitlines():
    if ":" in _line and not _line.startswith("#"):
        _c, _names = _line.split(":", 1)
        assert _c in PALETTE, f"unknown colour in brand_tiles.txt: {_c}"
        for _n in _names.split(", "):
            _BRANDS[norm(_n)] = _c
_HEX = {norm(k): v for k, v in json.loads((DATA / "simple_icons_hex.json").read_text("utf8")).items()}
REGION_FILLS = {k: v for k, v in json.loads((DATA / "region_fills.json").read_text("utf8")).items() if k[0] != "_"}


def tile_for(drawable, names):
    keys = [norm(drawable)] + [norm(n) for n in names]
    for k in keys:
        if k in _BRANDS:
            return _BRANDS[k]
    for k in keys:
        if k in _HEX:
            return snap(_HEX[k])
    return _WEIGHTED[int(hashlib.sha1(drawable.encode()).hexdigest(), 16) % len(_WEIGHTED)]
