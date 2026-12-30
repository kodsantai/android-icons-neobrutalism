"""Draws the icons: a square colour tile, a hard shadow and one line drawing, black or white. Written as SVG or VectorDrawable."""
import io, re, statistics
from dataclasses import dataclass, replace
import cv2, numpy as np, resvg_py
from PIL import Image
from glyph import P, num, parse
from style import INK, hex_of

K = 2            # analysis scale
N = 192 * K
CENTER = 90      # centre of the tile face; the shadow takes the rest
FACE = (15, 150) # tile position and size, measured on the middle of its outline
LINE = 6         # outline of the tile
SHADOW = 10
GLYPH_MAX = 116  # longest glyph side on the tile
SCALE_MAX = .8
STROKE = 3.2     # final line weight of the drawing in 192 space, 2.4 px at 48dp on an xxhdpi screen
STROKE_BUSY = 2.4
STROKE_GROW = 1.2 # thicker lines would close small rings
MAX_PATH = 8000  # longer path data is split into several paths
LARGE_FILL = .3  # a glyph with more of its box filled than this is flagged for review
# Line width of each source in 192 space, before scaling: Arcticons draws 1 in a 48 box, Lawnicons 12 in 192.
UPSTREAM_WIDTH = dict(lawnicons=12, arcticons=4, original=12)


@dataclass
class Group:
    paths: list
    tx: float = 0
    ty: float = 0
    s: float = 1
    fill_ratio: float = 0     # share of the glyph's box that is solid, see LARGE_FILL
    decimals: int = 1         # decimals of its coordinates in the vector drawable, see choose_decimals


# ---------- output formats

def svg_of(groups):
    out = []
    for g in groups:
        out.append(f'<g transform="translate({g.tx:.2f} {g.ty:.2f}) scale({g.s:.3f})">')
        for p in g.paths:
            st = f' stroke="{p.stroke}" stroke-width="{num(p.width)}" stroke-linecap="{p.cap}" stroke-linejoin="{p.join}"' if p.stroke else ""
            out.append(f'<path d="{p.d}" fill="{p.fill or "none"}"{st}{" fill-rule=" + chr(34) + "evenodd" + chr(34) if p.evenodd else ""}/>')
        out.append("</g>")
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="192" height="192" viewBox="0 0 192 192">{"".join(out)}</svg>'


# ---------- compact path data

_CMD = re.compile(r"([MLCQAZ])([^MLCQAZ]*)")
_ARGS = dict(M=2, L=2, C=6, Q=4, A=7)


def fmt(v, nd=1):
    """A number with at most [nd] decimals, without a leading zero or a trailing .0: .5, -.5, 12, 3.2"""
    s = f"{v:.{nd}f}"
    if "." in s:
        s = s.rstrip("0").rstrip(".")
    if s in ("-0", ""):
        return "0"
    if s.startswith("0."):
        return s[1:]
    return "-" + s[2:] if s.startswith("-0.") else s


def _put(s, prev, letter, nums, last):
    """[s] with a command added, and the last number written. A command that repeats the last one needs no letter. A number
    needs no separator before a minus sign, or before a decimal point when the number before it has one."""
    # a second M is a new subpath, not another point of the first, so only L may follow M without a letter
    if (letter != last or letter in "Mm") and not (last in ("M", "m") and letter == ("L" if last == "M" else "l")):
        s, prev = s + letter, ""
    for n in nums:
        if prev and not (n[0] == "-" or (n[0] == "." and "." in prev)):
            s += " "
        s, prev = s + n, n
    return s, prev


def _lines(d):
    """[d] with H and V written as L, so every command takes whole points, and without moves that lead nowhere."""
    out, x, y = [], 0.0, 0.0
    parts = re.findall(r"([MLHVCQAZ])([^MLHVCQAZ]*)", d)
    for i, (cmd, args) in enumerate(parts):
        if cmd == "M" and (i + 1 == len(parts) or parts[i + 1][0] == "M"):
            continue                          # a move to nowhere draws nothing
        v = [float(t) for t in re.findall(r"-?\d*\.?\d+", args)]
        if cmd == "H":
            out += [f"L{t},{y}" for t in v]
            x = v[-1]
        elif cmd == "V":
            out += [f"L{x},{t}" for t in v]
            y = v[-1]
        else:
            out.append(cmd + args)
            if cmd in "ML":
                x, y = v[-2], v[-1]
            elif cmd in "CQ":
                x, y = v[-2], v[-1]
            elif cmd == "A":
                x, y = v[5], v[6]
    return "".join(out)


def compact(d, nd=1, scale=1.0, dx=0.0, dy=0.0):
    """Absolute path data as short path data: relative commands, H and V, and no separators that aren't needed.

    Coordinates are rounded to [nd] decimals after the optional [scale] and shift. A relative step is the difference of
    two rounded points, so rounding never builds up along the path."""
    r = lambda v: round(v, nd)
    s, prev, cur, start, last = "", "", (0.0, 0.0), (0.0, 0.0), ""
    for cmd, args in _CMD.findall(_lines(d)):
        if cmd == "Z":
            s, prev, cur, last = s + "z", "", start, "z"
            continue
        v = [float(x) for x in re.findall(r"-?\d*\.?\d+", args)]
        n = _ARGS[cmd]
        for k in range(0, len(v) - n + 1, n):
            a = v[k:k + n]
            if cmd == "A":
                end = (r(a[5] * scale + dx), r(a[6] * scale + dy))
                head = [fmt(a[0] * scale, nd), fmt(a[1] * scale, nd), fmt(a[2], nd), fmt(a[3], 0), fmt(a[4], 0)]
                options = [("A", head + [fmt(end[0], nd), fmt(end[1], nd)]),
                           ("a", head + [fmt(r(end[0] - cur[0]), nd), fmt(r(end[1] - cur[1]), nd)])]
            else:
                pts = [(r(a[i] * scale + dx), r(a[i + 1] * scale + dy)) for i in range(0, n, 2)]
                end = pts[-1]
                if cmd == "L" and end[1] == cur[1]:
                    options = [("H", [fmt(end[0], nd)]), ("h", [fmt(r(end[0] - cur[0]), nd)])]
                elif cmd == "L" and end[0] == cur[0]:
                    options = [("V", [fmt(end[1], nd)]), ("v", [fmt(r(end[1] - cur[1]), nd)])]
                else:
                    options = [(cmd, [fmt(c, nd) for p in pts for c in p]),
                               (cmd.lower(), [fmt(r(c - o), nd) for p in pts for c, o in zip(p, cur * len(pts))])]
            if cmd == "M" and k == 0 and not s:
                options = options[:1]                 # a path starts at an absolute point
            tries = [(*_put(s, prev, letter, nums, last), letter) for letter, nums in options]
            s, prev, last = min(tries, key=lambda t: len(t[0]))
            if cmd == "M":
                start = end
            cur = end
    return s


def vector_of(groups):
    a = []
    for g in groups:
        moved = (g.tx, g.ty, g.s) != (0, 0, 1)
        if moved:
            a.append(f'<group android:translateX="{g.tx:.2f}" android:translateY="{g.ty:.2f}" android:scaleX="{g.s:.3f}" android:scaleY="{g.s:.3f}">')
        for p in g.paths:
            x = f'<path android:pathData="{compact(p.d, g.decimals)}"'
            if p.fill:
                x += f' android:fillColor="{p.fill}"'
            if p.evenodd:
                x += ' android:fillType="evenOdd"'
            if p.stroke:
                x += f' android:strokeColor="{p.stroke}" android:strokeWidth="{fmt(p.width, 2)}"'
                if p.cap != "butt":
                    x += f' android:strokeLineCap="{p.cap}"'
                if p.join != "miter":
                    x += f' android:strokeLineJoin="{p.join}"'
            a.append(x + "/>")
        if moved:
            a.append("</group>")
    return ('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="48dp" android:height="48dp" '
            'android:viewportWidth="192" android:viewportHeight="192">\n' + "\n".join(a) + "\n</vector>\n")


def image_of(groups, size):
    png = bytes(resvg_py.svg_to_bytes(svg_string=svg_of(groups), width=size, height=size))
    return Image.open(io.BytesIO(png)).convert("RGBA")


# ---------- shapes

def square(x, y, w, h):
    return f"M{num(x)},{num(y)}H{num(x + w)}V{num(y + h)}H{num(x)}Z"


def tile(color):
    o, s = FACE
    e = LINE / 2
    return Group([P(square(o - e + SHADOW, o - e + SHADOW, s + LINE, s + LINE), fill=INK),
                  P(square(o, o, s, s), fill=hex_of(color), stroke=INK, width=LINE)])


# ---------- drawings

def _ink(paths):
    return (np.asarray(image_of([Group(paths)], N))[..., 3] > 110).astype(np.uint8)


def _box(ink):
    ys, xs = np.where(ink)
    return xs.min() / K, (xs.max() + 1) / K, ys.min() / K, (ys.max() + 1) / K


def _weight(ink):
    """Line weight: thick for plain drawings, thinner when a lot of line is packed together. A plain ring scores about 3."""
    x0, x1, y0, y1 = _box(ink)
    cs, _ = cv2.findContours(ink, cv2.RETR_LIST, cv2.CHAIN_APPROX_NONE)
    score = sum(cv2.arcLength(c, True) for c in cs) / K / 2 / max(x1 - x0, y1 - y0)
    return float(np.interp(score, (5, 8), (STROKE, STROKE_BUSY)))


def _upstream_width(glyph, nominal):
    """The line width the glyph really has, which differs from [nominal] when its viewBox isn't the usual size."""
    widths = [p.width for p in glyph if p.stroke and not p.fill and p.width > 0]
    return statistics.median(widths) if widths else nominal


def _fill_ratio(glyph, x0, x1, y0, y1):
    solid = _ink([replace(p, stroke=None) for p in glyph if p.fill])
    return float(solid.sum()) / K / K / max(1, (x1 - x0) * (y1 - y0))


def outline(svg, size=GLYPH_MAX, width=UPSTREAM_WIDTH["lawnicons"], line=INK):
    """The drawing in thin lines of one [line] colour, all of the same final weight. Solid details stay clear of them.

    [width] is the line width of the source in 192 space. Whatever the glyph's fit scale, the lines end up STROKE
    wide (STROKE_BUSY for drawings with a lot of line packed together)."""
    glyph = [replace(p, fill=line if p.fill else None, stroke=line if p.stroke else None) for p in parse(svg)]
    ink = _ink(glyph)
    if not ink.any():
        raise ValueError("glyph renders empty")
    x0, x1, y0, y1 = _box(ink)
    weight, width = _weight(ink), _upstream_width(glyph, width)
    ratio = _fill_ratio(glyph, x0, x1, y0, y1)
    s = min(size / max(x1 - x0, y1 - y0), SCALE_MAX)
    for _ in range(3):      # the box grows with the lines, which changes the scale, which changes the lines
        k = min(weight / width / s, STROKE_GROW)
        thin = [replace(p, width=p.width * k) if p.stroke else p for p in glyph]
        x0, x1, y0, y1 = _box(_ink(thin))
        s2 = min(size / max(x1 - x0, y1 - y0), SCALE_MAX)
        if abs(s2 - s) < .002:
            break
        s = s2
    s = round(s2, 3)
    return Group(thin, CENTER - s * (x0 + x1) / 2, CENTER - s * (y0 + y1) / 2, s, ratio)


def split_path(p, limit=MAX_PATH):
    """Path data over [limit] characters, as several paths. Lines have round ends, so a cut in a stroke can't be seen."""
    if len(p.d) <= limit:
        return [p]
    pieces, cur = [], ""
    for sub in re.findall(r"M[^M]*", p.d):
        if len(sub) > limit:
            if p.fill:
                raise ValueError(f"filled subpath of {len(sub)} characters can't be split")
            pieces += [cur] if cur else []
            cur = ""
            pieces += _cut(sub, limit)
        elif len(cur) + len(sub) > limit:
            pieces.append(cur)
            cur = sub
        else:
            cur += sub
    pieces += [cur] if cur else []
    return [replace(p, d=d) for d in pieces]


def _cut(sub, limit):
    """One long subpath, cut between commands. Each part starts where the last one stopped."""
    out, cur, at, start = [], "", None, None
    for cmd in re.findall(r"[MLAQCZ][^MLAQCZ]*", sub):
        nums = re.findall(r"-?\d+(?:\.\d+)?", cmd)
        if cmd[0] != "M" and len(cur) + len(cmd) > limit:
            out.append(cur)
            cur = f"M{at[0]},{at[1]}"
        cur += cmd
        if cmd[0] == "M":
            at = start = (nums[0], nums[1])
        elif cmd[0] == "Z":
            at = start
        else:
            at = (nums[-2], nums[-1])
    return out + [cur]


def moved(d, scale=1.0, dx=0.0, dy=0.0, nd=1):
    """Absolute path data with every point scaled and shifted, as another absolute path."""
    out = []
    for cmd, args in _CMD.findall(_lines(d)):
        if cmd == "Z":
            out.append("Z")
            continue
        v = [float(x) for x in re.findall(r"-?\d*\.?\d+", args)]
        n = _ARGS[cmd]
        for k in range(0, len(v) - n + 1, n):
            a = v[k:k + n]
            if cmd == "A":
                nums = [f"{a[0] * scale:.{nd}f}", f"{a[1] * scale:.{nd}f}", f"{a[2]:g}", f"{a[3]:g}", f"{a[4]:g}",
                        f"{a[5] * scale + dx:.{nd}f}", f"{a[6] * scale + dy:.{nd}f}"]
            else:
                nums = [f"{c * scale + (dx if i % 2 == 0 else dy):.{nd}f}" for i, c in enumerate(a)]
            out.append(cmd + ",".join(nums))
    return "".join(out)


def bake(g):
    """The same drawing with the group's scale and shift applied to the paths, so no <group> is needed.

    The points keep three decimals here. choose_decimals decides how many of them the drawable needs. A line width keeps the
    tenth of glyph space it has always had, so the lines don't change weight."""
    paths = [replace(p, d=moved(p.d, g.s, g.tx, g.ty, 3), width=round(p.width, 1) * g.s if p.stroke else p.width) for p in g.paths]
    return replace(g, paths=paths, tx=0, ty=0, s=1)


def merge_strokes(paths, limit=MAX_PATH):
    """Neighbouring line-only paths with the same style as one path. Lines have no fill to interact, and all of them are the
    same colour, so one path draws the same pixels. Filled paths stay apart: where shapes overlap their holes would change."""
    out = []
    for p in paths:
        q = out[-1] if out else None
        if (q and not p.fill and not q.fill and p.stroke and (q.stroke, q.width, q.cap, q.join) == (p.stroke, p.width, p.cap, p.join)
                and len(compact(q.d + p.d, 3)) <= limit):
            out[-1] = replace(q, d=q.d + p.d)
        else:
            out.append(p)
    return out


PIXEL_TOLERANCE = .001   # share of pixels that may differ by more than 32/255 from the full-precision drawing


def _pixels(groups, scale=2):
    """The drawing at 192 px, drawn at [scale] times that and averaged down. The rasteriser rounds edge coverage to quarters,
    so at 192 px a change of a thousandth of a pixel can flip an edge by 64/255. Averaging removes that noise."""
    big = np.asarray(image_of(groups, 192 * scale).convert("RGB")).astype(np.float32)
    return big.reshape(192, scale, 192, scale, 3).mean(axis=(1, 3))


def _differs(a, b):
    """Share of pixels that differ by more than 32/255."""
    return float((np.abs(a - b).max(axis=2) > 32).mean())


def choose_decimals(tile_group, g, reference):
    """The fewest decimals (1 to 3) at which the drawable still looks like the [reference] drawing at 192 px.

    One decimal is enough for most icons. Dense drawings, where lines lie closer than a pixel, need more."""
    for nd in (1, 2):
        paths = [replace(p, d=compact(p.d, nd), width=round(p.width, 2)) for p in g.paths]
        if _differs(_pixels([tile_group, replace(g, paths=paths)]), reference) <= PIXEL_TOLERANCE:
            return nd
    return 3


def icon(svg, color, line=INK, width=UPSTREAM_WIDTH["lawnicons"]):
    g = outline(svg, width=width, line=line)
    g.paths = [q for p in g.paths for q in split_path(p)]
    g = bake(g)
    t = tile(color)
    reference = _pixels([t, g])
    merged = replace(g, paths=merge_strokes(g.paths))
    # Where drawn lines overlap, one path covers an edge once where two paths cover it twice, so only merge if nothing shows
    if len(merged.paths) < len(g.paths) and _differs(_pixels([t, merged]), reference) <= PIXEL_TOLERANCE:
        g = merged
    g.decimals = choose_decimals(t, g, reference)
    return [t, g]


def masks(colors):
    """iconback / iconmask / iconupon. Shifted by 6 so the face is centred: launchers centre the app icon on the canvas."""
    o, s = FACE
    res = {f"iconback_{i}": [replace(tile(c), tx=6, ty=6)] for i, c in enumerate(colors, 1)}
    res["iconupon"] = [Group([P(square(o, o, s, s), stroke=INK, width=LINE)], 6, 6)]
    res["iconmask"] = [Group([P("M0,0H192V192H0Z" + square(o + 6, o + 6, s, s), fill="#000000", evenodd=True)])]
    return res
