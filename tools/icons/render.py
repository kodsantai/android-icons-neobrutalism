"""Turns 192x192 line art into a neo-brutalist icon. One layer model, written as SVG or VectorDrawable."""
import io, re
from dataclasses import dataclass, replace
import cv2, numpy as np, resvg_py
from PIL import Image
from glyph import P, num, parse
from style import ACCENTS, INK, hex_of

K = 2            # analysis scale
N = 192 * K
CENTER = 90      # centre of the tile face; the shadow takes the rest
GLYPH_MAX = 108  # longest glyph side on the tile
SCALE_MAX = .80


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

def rrect(x, y, w, h, r):
    a = f"A{r},{r} 0 0 1 "
    return (f"M{x + r},{y}H{x + w - r}{a}{x + w},{y + r}V{y + h - r}{a}{x + w - r},{y + h}H{x + r}{a}{x},{y + h - r}"
            f"V{y + r}{a}{x + r},{y}Z")


def tile(color):
    return Group([P(rrect(23, 23, 158, 158, 36), fill=INK),
                  P(rrect(15, 15, 150, 150, 32), fill=hex_of(color), stroke=INK, width=9)])


# ---------- analysis

def _ink(paths):
    return (np.asarray(image_of([Group(paths)], N))[..., 3] > 110).astype(np.uint8)


def _regions(ink):
    """Areas fully enclosed by strokes as (depth, area, path data), largest first."""
    pad = np.pad(1 - ink, 1, constant_values=1)
    n, lab, stats, _ = cv2.connectedComponentsWithStats(pad, connectivity=4)
    outside, lab = lab[0, 0], lab[1:-1, 1:-1]
    shapes = []
    for i in range(1, n):
        if i == outside or stats[i, 4] < 60 or ink[lab == i].any():
            continue
        cs, _ = cv2.findContours((lab == i).astype(np.uint8), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
        c = max(cs, key=cv2.contourArea)
        shapes.append((cv2.contourArea(c), c))
    shapes.sort(key=lambda s: -s[0])
    ker = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (9, 9))
    out = []
    for idx, (area, c) in enumerate(shapes):
        pt = tuple(map(float, c[0][0]))
        depth = 1 + sum(cv2.pointPolygonTest(o, pt, False) > 0 for _, o in shapes[:idx])
        mask = np.zeros((N, N), np.uint8)
        cv2.drawContours(mask, [c], -1, 1, -1)
        mask = cv2.dilate(mask, ker)     # tuck the fill under the stroke
        cs, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
        poly = cv2.approxPolyDP(max(cs, key=cv2.contourArea), 2, True)[:, 0] / K
        out.append((depth, area / K / K, "M" + "L".join(f"{num(x)},{num(y)}" for x, y in poly) + "Z"))
    return out


def _can_outline(ink):
    """True when a fatter stroke would not close any gap in the drawing."""
    r = 9 * K
    k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * r + 1, 2 * r + 1))
    p = np.pad(ink, r * 2)
    closed = cv2.morphologyEx(p, cv2.MORPH_CLOSE, k)
    return (closed.sum() - p.sum()) / max(1, p.sum()) < .06


def _place(paths, box, size=GLYPH_MAX, smax=SCALE_MAX):
    x0, x1, y0, y1 = box
    s = round(min(size / max(x1 - x0, y1 - y0), smax), 3)
    return Group(paths, CENTER - s * (x0 + x1) / 2, CENTER - s * (y0 + y1) / 2, s)


def _box(ink, extra=0):
    ys, xs = np.where(ink)
    return xs.min() / K - extra, xs.max() / K + extra, ys.min() / K - extra, ys.max() / K + extra


def _dye(p, color):
    return replace(p, fill=color if p.fill else None, stroke=color if p.stroke else None)


# ---------- icons

def icon(svg, color, fills=None):
    glyph = [_dye(p, INK) for p in parse(svg)]
    ink = _ink(glyph)
    if not ink.any():
        raise ValueError("glyph renders empty")
    regions, extra, art = _regions(ink), 0, glyph
    a1, a2 = ACCENTS[color]
    if not fills and (not regions or regions[0][1] < 480):
        regions = []                     # only letter counters: leave them open
        if _can_outline(ink):
            extra = 8
            top = hex_of("white" if color != "white" else "yellow")
            art = [replace(p, stroke=INK, width=p.width + 16, cap=p.cap, join="round") for p in glyph]
            art += [replace(_dye(p, top), width=max(1, p.width - 1)) for p in glyph]
    paint = []
    for i, (depth, _, d) in enumerate(regions):
        c = fills[i] if fills and i < len(fills) else {1: a1, 2: a2}.get(depth, "tile")
        paint.append(P(d, fill=hex_of(color if c == "tile" else c)))
    return [tile(color), _place(paint + art, _box(ink, extra))]


PAGE_OUTLINE = re.compile(r'<path[^>]*d="M22 41c[^"]*"[^>]*/>')


def calendar(svg, color="yellow", header="red"):
    """Calendar page with a coloured header. Only the numerals come from the upstream glyph."""
    svg, n = PAGE_OUTLINE.subn("", svg)
    if n != 1:
        raise ValueError("calendar glyph: page outline not found")
    digits = [_dye(p, INK) for p in parse(svg)]
    x0, x1, y0, y1 = _box(_ink(digits))
    line = dict(stroke=INK, width=12, cap="round", join="round")
    s = .68
    page = Group([P(rrect(22, 36, 148, 134, 14), fill="#FFFFFF"),
                  P("M22,72V50A14,14 0 0 1 36,36H156A14,14 0 0 1 170,50V72Z", fill=hex_of(header)),
                  P("M22,72H170M62,22V48M130,22V48", **line), P(rrect(22, 36, 148, 134, 14), **line)],
                 CENTER - 96 * s, CENTER - 96 * s, s)
    k = .626
    return [tile(color), page, Group(digits, CENTER - k * (x0 + x1) / 2, CENTER + 25 * s - k * (y0 + y1) / 2, k)]


def google():
    arcs = [("M146,49A71,71 0 0 0 37,57", "red"), ("M37,57A71,71 0 0 0 37,135", "yellow"),
            ("M37,135A71,71 0 0 0 142,150", "green"), ("M142,150A71,71 0 0 0 167,96H100", "blue")]
    body = [P("M153,57L146,49A71,71 0 0 0 37,57A71,71 0 0 0 37,135A71,71 0 0 0 142,150A71,71 0 0 0 167,96H90", stroke=INK, width=46)]
    return [tile("white"), Group(body + [P(d, stroke=hex_of(c), width=26) for d, c in arcs], CENTER - 96 * .62, CENTER - 96 * .62, .62)]


HANDMADE = {"google": google}


def masks(colors):
    """iconback / iconmask / iconupon. Shifted by 6 so the face is centred: launchers centre the app icon on the canvas."""
    ring = P(rrect(15, 15, 150, 150, 32), stroke=INK, width=9)
    res = {f"iconback_{i}": [replace(tile(c), tx=6, ty=6)] for i, c in enumerate(colors, 1)}
    res["iconupon"] = [Group([ring], 6, 6)]
    res["iconmask"] = [Group([P("M0,0H192V192H0Z" + rrect(21, 21, 150, 150, 32), fill="#000000", evenodd=True)])]
    return res
