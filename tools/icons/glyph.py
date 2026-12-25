"""Normalises an SVG glyph to a flat list of absolute paths in a 192x192 space."""
import math
from dataclasses import dataclass
from io import StringIO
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


def parse(svg):
    doc = se.SVG.parse(StringIO(svg), reify=True, ppi=96, color="black")
    res = []
    for e in doc.elements():
        if not isinstance(e, se.Shape) or e.values.get("visibility") == "hidden":
            continue
        path = abs(se.Path(e))
        if len(path) == 0:
            continue
        v = e.values
        fill = None if e.fill is None or e.fill.value is None else e.fill.hex
        stroke = None if e.stroke is None or e.stroke.value is None else e.stroke.hex
        if not fill and not stroke:
            continue
        dash = v.get("stroke-dasharray")
        if stroke and dash and dash != "none":
            pat = [float(x) for x in dash.replace(",", " ").split()]
            pat = pat * 2 if len(pat) % 2 else pat
            k = e.stroke_width / float(v.get("stroke-width", 1) or 1)
            d = _dash(path, [x * k for x in pat], float(v.get("stroke-dashoffset", 0) or 0) * k)
        else:
            d = _d(path)
        res.append(P(d, fill, stroke, float(e.stroke_width) if stroke else 0,
                     v.get("stroke-linecap", "butt"), v.get("stroke-linejoin", "miter"), v.get("fill-rule") == "evenodd"))
    return res
