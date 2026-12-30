"""Normalises an SVG glyph to a flat list of absolute paths in a 192x192 space."""
import math, re
from dataclasses import dataclass
from io import StringIO
import cv2, numpy as np
import svgelements as se


@dataclass
class P:
    d: str
    fill: str | None = None
    stroke: str | None = None
    width: float = 0
    cap: str = "butt"
    join: str = "miter"
    evenodd: bool = False


def _len(v, default=0.0):
    """A CSS length such as "1.6px" or "2", as a number."""
    m = re.match(r"\s*(-?[\d.]+(?:e-?\d+)?)", str(v or ""))
    return float(m[1]) if m else default


def num(v):
    s = f"{v:.1f}"
    return "0" if s in ("-0.0", "0.0") else s.removesuffix(".0")


def _d(path):
    """Absolute path data."""
    out = []
    for s in path:
        e = s.end
        if isinstance(s, se.Move):
            out.append(f"M{num(e.x)},{num(e.y)}")
        elif isinstance(s, se.Close):
            out.append("Z")
        elif isinstance(s, se.Line):
            out.append(f"L{num(e.x)},{num(e.y)}")
        elif isinstance(s, se.Arc):
            if s.rx < .05 or s.ry < .05:
                out.append(f"L{num(e.x)},{num(e.y)}")
                continue
            n = math.ceil(abs(s.sweep) / 1.6)            # short arcs: rounding cannot move the centre
            for i in range(1, n + 1):
                q = s.point(i / n) if i < n else e
                rot = 0 if abs(s.rx - s.ry) < .01 else math.degrees(s.get_rotation())
                out.append(f"A{num(s.rx)},{num(s.ry)} {num(rot)} 0 {int(s.sweep > 0)} {num(q.x)},{num(q.y)}")
        elif isinstance(s, se.QuadraticBezier):
            out.append(f"Q{num(s.control.x)},{num(s.control.y)} {num(e.x)},{num(e.y)}")
        elif isinstance(s, se.CubicBezier):
            out.append(f"C{num(s.control1.x)},{num(s.control1.y)} {num(s.control2.x)},{num(s.control2.y)} {num(e.x)},{num(e.y)}")
        else:
            raise ValueError(type(s))
    return "".join(out)


def _dash(path, pattern, offset):
    """Expands a dashed stroke into separate polylines (VectorDrawable has no dashes)."""
    out = []
    for sub in path.as_subpaths():
        sub = se.Path(sub)
        n = max(200, int(sub.length(error=1e-3) * 2))
        pts = [sub.point(i / n) for i in range(n + 1)]
        pos, seg, on = -offset, [], None
        total, i = sum(pattern), 0
        prev = pts[0]
        for q in pts:
            pos += math.hypot(q.x - prev.x, q.y - prev.y)
            prev, m = q, pos % total
            acc, state = 0, True
            for k, w in enumerate(pattern):
                acc += w
                if m < acc:
                    state = k % 2 == 0
                    break
            if state:
                seg.append(q)
            elif seg:
                out.append(seg)
                seg = []
        if seg:
            out.append(seg)
    return "".join("M" + "L".join(f"{num(q.x)},{num(q.y)}" for q in s[:: max(1, len(s) // 12)] + s[-1:]) for s in out)


def _polygon(sub):
    """Points along a path, about 3 units apart."""
    out = []
    for s in sub:
        if isinstance(s, se.Move):
            continue
        n = max(2, int(math.hypot(s.end.x - s.start.x, s.end.y - s.start.y) / 3)) if isinstance(s, (se.Line, se.Close)) else 14
        out += [(q.x, q.y) for q in (s.point(i / n) for i in range(n + 1))]
    return np.array(out, np.float32).reshape(-1, 2)


def _area(p):
    return cv2.contourArea(p) if len(p) > 2 else 0


def _solid(i, polys, closed, owner):
    """Is this the small detail inside a bigger outline, like the play button of a video player?"""
    p = polys[i]
    if not closed[i] or _area(p) < 60:
        return False
    x, y, w, h = cv2.boundingRect(p)
    round_ = abs(w - h) < 4 and _area(p) > .74 * w * h and cv2.minEnclosingCircle(p)[1] ** 2 * 3.1 < _area(p) * 1.08
    if round_ and w > 30:                                       # rings stay rings: lenses, wheels, eyes
        return False
    bx = max((cv2.boundingRect(q) for k, q in enumerate(polys) if k != i and len(q) > 2), key=lambda b: b[2] * b[3], default=None)
    if bx and math.hypot(x + w / 2 - bx[0] - bx[2] / 2, y + h / 2 - bx[1] - bx[3] / 2) > .145 * max(bx[2:]):
        return False                                            # off centre: more likely the hole of a letter
    others = [q for k, q in enumerate(polys) if k != i and len(q)]
    if not others or min(np.hypot(q[:, None, 0] - p[None, :, 0], q[:, None, 1] - p[None, :, 1]).min() for q in others) < 13:
        return False                                            # touches or nearly touches another line
    if any(owner[k] == owner[i] and _area(q) > _area(p) for k, q in enumerate(polys) if k != i):
        return False                                            # a hole drawn together with its shape
    if any(cv2.pointPolygonTest(p, tuple(map(float, q[0])), False) > 0 for q in others):
        return False                                            # has a drawing of its own inside
    return any(_area(q) > 3 * _area(p) and all(cv2.pointPolygonTest(q, tuple(map(float, v)), False) > 0 for v in p[::4])
               for q in others)


def _with_viewbox(svg):
    """Scaling into 192 space needs a viewBox. A few Arcticons files only have width and height."""
    head = re.search(r"<svg\b[^>]*>", svg)
    if not head or "viewBox" in head[0]:
        return svg
    size = [re.search(rf'\b{a}="([\d.]+)', head[0]) for a in ("width", "height")]
    w, h = (m[1] if m else "48" for m in size)
    tag = re.sub(r'\s(?:width|height)="[^"]*"', "", head[0])     # else the file's own size would win over ours
    return svg[:head.start()] + tag.replace("<svg", f'<svg viewBox="0 0 {w} {h}"', 1) + svg[head.end():]


def parse(svg):
    """Lines with round ends and corners. Small details inside an outline become solid.

    The glyph is scaled into 192 space whatever its viewBox, and CSS classes and transforms are resolved. An Arcticons
    line of width 1 in its 48 box comes out 4 wide, a Lawnicons one is already 12."""
    doc = se.SVG.parse(StringIO(_with_viewbox(svg)), reify=True, ppi=96, color="black", width=192, height=192)
    res, subs = [], []
    for e in doc.elements():
        if not isinstance(e, se.Shape) or e.values.get("visibility") == "hidden":
            continue
        path = abs(se.Path(e))
        if len(path) == 0:
            continue
        v = e.values
        fill = None if e.fill is None or e.fill.value is None else e.fill.hex
        stroke = None if e.stroke is None or e.stroke.value is None else e.stroke.hex
        dash = v.get("stroke-dasharray")
        if fill:
            res.append(P(_d(path), fill, evenodd=v.get("fill-rule") == "evenodd"))
        if stroke and dash and dash != "none":
            pat = [_len(x) for x in dash.replace(",", " ").split()]
            pat = pat * 2 if len(pat) % 2 else pat
            k = e.stroke_width / (_len(v.get("stroke-width"), 1) or 1)
            d = _dash(path, [x * k for x in pat], _len(v.get("stroke-dashoffset")) * k)
            res.append(P(d, None, stroke, float(e.stroke_width), "butt" if v.get("stroke-linecap", "butt") == "butt" else "round", "round"))
        elif stroke:
            subs += [(se.Path(x), float(e.stroke_width), id(e)) for x in path.as_subpaths()]
    polys = [_polygon(p) for p, _, _ in subs]
    closed = [len(q) > 2 and math.hypot(*(q[0] - q[-1])) < 2 for q in polys]
    owner = [o for _, _, o in subs]
    for i, (path, w, _) in enumerate(subs):
        solid = _solid(i, polys, closed, owner)
        res.append(P(_d(path), "#000000" if solid else None, "#000000", w * .5 if solid else w, "round", "round"))
    return [p for p in res if p.d]     # a dash pattern can leave nothing to draw
