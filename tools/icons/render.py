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


def vector_of(groups):
    a = []
    for g in groups:
        moved = (g.tx, g.ty, g.s) != (0, 0, 1)
        if moved:
            a.append(f'<group android:translateX="{g.tx:.2f}" android:translateY="{g.ty:.2f}" android:scaleX="{g.s:.3f}" android:scaleY="{g.s:.3f}">')
        for p in g.paths:
            x = f'<path android:pathData="{p.d}"'
            if p.fill:
                x += f' android:fillColor="{p.fill}"'
            if p.evenodd:
                x += ' android:fillType="evenOdd"'
            if p.stroke:
                x += f' android:strokeColor="{p.stroke}" android:strokeWidth="{num(p.width)}"'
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


def icon(svg, color, line=INK, width=UPSTREAM_WIDTH["lawnicons"]):
    g = outline(svg, width=width, line=line)
    g.paths = [q for p in g.paths for q in split_path(p)]
    return [tile(color), g]


def masks(colors):
    """iconback / iconmask / iconupon. Shifted by 6 so the face is centred: launchers centre the app icon on the canvas."""
    o, s = FACE
    res = {f"iconback_{i}": [replace(tile(c), tx=6, ty=6)] for i, c in enumerate(colors, 1)}
    res["iconupon"] = [Group([P(square(o, o, s, s), stroke=INK, width=LINE)], 6, 6)]
    res["iconmask"] = [Group([P("M0,0H192V192H0Z" + square(o + 6, o + 6, s, s), fill="#000000", evenodd=True)])]
    return res
