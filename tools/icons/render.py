"""Draws the icons: a square colour tile, a hard shadow and one black outline drawing. Written as SVG or VectorDrawable."""
import io, re
from dataclasses import dataclass, replace
import cv2, numpy as np, resvg_py
from PIL import Image
from glyph import P, num, parse
from style import INK, hex_of

K = 2            # analysis scale
N = 192 * K
CENTER = 90      # centre of the tile face; the shadow takes the rest
FACE = (15, 150) # tile position and size, measured on the middle of its outline
LINE = 9         # outline of the tile
SHADOW = 11.5
GLYPH_MAX = 108  # longest glyph side on the tile
SCALE_MAX = .8
STROKE = 9.5     # line weight of the drawing
STROKE_BUSY = 7.5
STROKE_GROW = 1.2 # thicker lines would close small rings


@dataclass
class Group:
    paths: list
    tx: float = 0
    ty: float = 0
    s: float = 1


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


def outline(svg, size=GLYPH_MAX):
    """The drawing in thick black lines, all of the same weight. Solid details stay clear of them."""
    glyph = [replace(p, fill=INK if p.fill else None, stroke=INK if p.stroke else None) for p in parse(svg)]
    ink = _ink(glyph)
    if not ink.any():
        raise ValueError("glyph renders empty")
    x0, x1, y0, y1 = _box(ink)
    s = min(size / max(x1 - x0, y1 - y0), SCALE_MAX)
    k = min(_weight(ink) / 12 / s, STROKE_GROW)     # upstream lines are 12 wide
    glyph = [replace(p, width=p.width * k) if p.stroke else p for p in glyph]
    x0, x1, y0, y1 = _box(_ink(glyph))
    s = round(min(size / max(x1 - x0, y1 - y0), SCALE_MAX), 3)
    return Group(glyph, CENTER - s * (x0 + x1) / 2, CENTER - s * (y0 + y1) / 2, s)


def icon(svg, color):
    return [tile(color), outline(svg)]


PAGE_OUTLINE = re.compile(r'<path[^>]*d="M22 41c[^"]*"[^>]*/>')


def calendar(svg, color="yellow"):
    """Calendar page. Only the numerals come from the upstream glyph."""
    svg, n = PAGE_OUTLINE.subn("", svg)
    if n != 1:
        raise ValueError("calendar glyph: page outline not found")
    digits = outline(svg, 44)
    digits.ty += 13
    line = dict(stroke=INK, width=8.5, cap="round", join="round")
    page = Group([P("M50,48H130A8,8 0 0 1 138,56V130A8,8 0 0 1 130,138H50A8,8 0 0 1 42,130V56A8,8 0 0 1 50,48Z", **line), P("M42,72H138M66,36V56M114,36V56", **line)])
    return [tile(color), page, digits]


def masks(colors):
    """iconback / iconmask / iconupon. Shifted by 6 so the face is centred: launchers centre the app icon on the canvas."""
    o, s = FACE
    res = {f"iconback_{i}": [replace(tile(c), tx=6, ty=6)] for i, c in enumerate(colors, 1)}
    res["iconupon"] = [Group([P(square(o, o, s, s), stroke=INK, width=LINE)], 6, 6)]
    res["iconmask"] = [Group([P("M0,0H192V192H0Z" + square(o + 6, o + 6, s, s), fill="#000000", evenodd=True)])]
    return res
