"""Tile colours, and the colour of the line drawing on them."""
import hashlib, json, math, re, unicodedata
from pathlib import Path

DATA = Path(__file__).parent / "data"
INK = "#111111"
WHITE = "#FFFFFF"        # white and grey brands get this tile, black brands get white lines
DARK = "#1C1C1C"         # the tile of black and near-black brands, drawn with white lines
MIN_CONTRAST = 3.9       # of the black drawing on the tile
MIN_CONTRAST_WHITE = 4.5 # of white lines on the tile
# yellow, pink and green are the app's primary, accent and success colours (ui/theme/Theme.kt)
PALETTE = dict(
    yellow="#FFD23F", orange="#FF8B3D", red="#FF5A52", pink="#FF6B6B", magenta="#E85BEA", violet="#A97BFF",
    indigo="#7C8CFF", blue="#3FA2FF", cyan="#4FDDF0", teal="#1FD6A6", green="#88D498", lime="#B8F02E")
# used when the colour of a brand is not known
_CATEGORY = dict(
    system="blue teal orange", google="blue green yellow red", samsung="blue indigo", social="pink blue violet", messaging="green blue teal",
    media="red violet pink", photo="pink violet orange", games="violet red orange lime", finance="green blue teal", shopping="orange pink yellow",
    food="orange red yellow", travel="blue teal cyan", health="teal pink green", education="blue yellow orange", productivity="blue yellow teal",
    news="red blue orange", tools="blue orange teal", weather="cyan blue yellow", personalization="violet pink cyan", lifestyle="pink teal yellow",
    other="yellow blue pink violet teal orange")
_WORDS = {w: c for c, ws in dict(
    red="red youtube tube fire hot emergency sos blood heartrate pdf cherry tomato strawberry record recorder rosso rouge rojo rot",
    orange="orange calculator calc fox basketball pumpkin carrot crypto bitcoin honey sunset workout gym barcode",
    yellow="yellow gold notes note notepad sun sunny taxi cab bee banana lemon light flashlight torch lamp files explorer star stars gelb",
    lime="lime tennis",
    green="green phone dialer call calls whatsapp sms plant plants garden tree forest leaf eco nature golf cricket football soccer battery money cash budget "
          "islam muslim quran prayer map gps navigation frog android recycle verde vert grun spotify",
    teal="teal mint clean cleaner vpn doctor medical clinic pharmacy hospital sleep",
    cyan="cyan water ocean sea swim ice snow weather rain wetter meteo aqua clean",
    blue="blue message messages chat browser cloud sky flight air airline airlines police bluetooth wifi internet web contacts blau bleu azul",
    indigo="indigo night moon star astronomy stars",
    violet="violet purple lila podcast podcasts magic dream",
    pink="pink love dating beauty makeup nail wedding baby cake candy period music gallery photos rosa",
).items() for w in ws.split()}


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


def _luminance(h):
    r, g, b = (int(h.lstrip("#")[i:i + 2], 16) / 255 for i in (0, 2, 4))
    r, g, b = (x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4 for x in (r, g, b))
    return .2126 * r + .7152 * g + .0722 * b


def contrast(h):
    """Contrast between a tile colour and the black drawing."""
    return (_luminance(h) + .05) / (_luminance(INK) + .05)


def contrast_white(h):
    """Contrast between a tile colour and white lines."""
    return (_luminance(WHITE) + .05) / (_luminance(h) + .05)


def _from_oklch(l, c, h):
    a, b = c * math.cos(math.radians(h)), c * math.sin(math.radians(h))
    x, y, z = ((l + .3963377774 * a + .2158037573 * b) ** 3, (l - .1055613458 * a - .0638541728 * b) ** 3, (l - .0894841775 * a - 1.291485548 * b) ** 3)
    rgb = (4.0767416621 * x - 3.3077115913 * y + .2309699292 * z, -1.2684380046 * x + 2.6097574011 * y - .3413193965 * z,
           -.0041960863 * x - .7034186147 * y + 1.707614701 * z)
    if min(rgb) < -.001 or max(rgb) > 1.001:
        return None
    return "#" + "".join(f"{round(255 * (12.92 * v if v <= .0031308 else 1.055 * v ** (1 / 2.4) - .055)):02X}" for v in (min(1, max(0, v)) for v in rgb))


def look(h):
    """(tile, line) for a brand colour. The brand colour itself with black lines, or a lighter tone of it when the lines
    would be hard to see. White and grey brands get a white tile. Black and near-black brands get a dark tile with white
    lines, because black lines would disappear on it."""
    h = "#" + h.lstrip("#").upper()
    l, c, hue = _oklch(h)
    if c < .045:
        return (DARK, WHITE) if l < .35 else (WHITE, INK)
    c = max(c, .1) if contrast(h) < MIN_CONTRAST else c
    while contrast(h) < MIN_CONTRAST:
        l += .01
        k = c
        while not (new := _from_oklch(l, k, hue)):
            k -= .005
        h = new
    return h, INK


def readable(h):
    return look(h)[0]


def _load():
    """Brand name -> colour. The first source that knows a brand wins."""
    res = {}
    for line in (DATA / "brand_colours.txt").read_text("utf8").splitlines():
        if line and not line.startswith("#"):
            h, names = line.split(": ", 1)
            for n in names.split(", "):
                res.setdefault(norm(n), h)
    icons = {norm(k): v for k, v in json.loads((DATA / "simple_icons_hex.json").read_text("utf8")).items()}
    logos = json.loads((DATA / "logo_colours.json").read_text("utf8"))
    for source in ({k: v for k, v in icons.items() if _oklch(v)[1] >= .045}, logos, icons):
        for k, v in source.items():
            res.setdefault(k, v)
    return res


BRANDS = _load()


def _load_dark():
    """Names of apps that get a dark tile and white lines although their brand colour is not black."""
    f = DATA / "dark_tiles.txt"
    lines = f.read_text("utf8").splitlines() if f.exists() else []
    return {norm(x.strip()) for x in lines if x.strip() and not x.startswith("#")}


DARK_TILES = _load_dark()
# first words and package parts that are ordinary words as well as brands
_COMMON = set("""android apple simple smart super mobile games game music photo video camera clock notes world daily first google samsung
microsoft open free online home your live play social media radio news weather health fitness calendar signal line element target shell
wise bolt flow orange square stripe sonic delta total linear arc zoom slides docs draw plus beta tools studio design files matrix master
digital magic easy fast quick true launcher keyboard browser wallpaper widget player manager editor scanner tracker reader maps
pocket medium notion discover drive meet chat mail email phone contacts messages gallery clean secure safe private public
icon icons network mini videodownloader just root circle mint black shadow bubble express neon rocket rush lens vector nebula recorder
settings scan literal json crayon glass flat flower looker midi norwegian office messenger calculator bluetooth compass gmail edge aura metro
phantom atomic filemanager chatbot blue white dark light retro super hello happy city turbo alpha omega prime core spark wave pulse
github gitlab codeberg sourceforge flutter react kotlin unity expo ionic xiaomi huawei oppo vivo sony motorola oneplus""".split())


def tile_for(drawable, names, packages=(), category="other"):
    """(tile colour, line colour) of an icon."""
    keys = [norm(drawable)] + [norm(n) for n in names]
    if DARK_TILES & set(keys):
        return DARK, WHITE
    for k in keys:
        if k in BRANDS:
            return look(BRANDS[k])
    parts = [p for x in packages for p in x.lower().split(".")[1:2]]        # com.<vendor>.app
    firsts = [w for n in names for w in (" ".join(n.split()[:2]), n.split()[0])]
    for k in [norm(x) for x in firsts + parts]:
        if len(k) > 3 and k in BRANDS and k not in _COMMON:
            return look(BRANDS[k])
    pick = lambda options: options[int(hashlib.sha1(drawable.encode()).hexdigest(), 16) % len(options)]
    for n in [drawable.replace("_", " "), *names]:
        for w in re.findall(r"[^\W\d_]+", re.sub(r"(?<=[a-z])(?=[A-Z])", " ", n).lower()):
            if w in _WORDS:
                return PALETTE[_WORDS[w]], INK
    return PALETTE[pick(_CATEGORY[category].split())], INK
