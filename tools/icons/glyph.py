"""Normalises an SVG glyph to a flat list of absolute paths in a 192x192 space."""
import math
from dataclasses import dataclass
from io import StringIO
import numpy as np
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


CORNER = 60      # longest rounded corner that is turned into a point
CORNER_SMALL = 20


def _heading(s, end):
    """Unit direction at the start or end of a segment."""
    a, b = (s.point(.98), s.point(1)) if end else (s.point(0), s.point(.02))
    n = math.hypot(b.x - a.x, b.y - a.y)
    return ((b.x - a.x) / n, (b.y - a.y) / n) if n > 1e-9 else None


def _turn(u, v):
    return math.degrees(math.atan2(u[0] * v[1] - u[1] * v[0], u[0] * v[0] + u[1] * v[1]))


def _corner(run, u, v, limit):
    """Where the straight sides around a rounded corner meet, or None if this is not one."""
    a, b = run[0].start, run[-1].end
    turns = [_turn(_heading(s, False) or u, _heading(s, True) or u) for s in run]
    total = sum(turns)
    if not 40 < abs(total) < 140 or any(t * total < 0 for t in turns) or math.hypot(b.x - a.x, b.y - a.y) > limit:
        return None
    den = u[0] * v[1] - u[1] * v[0]
    if abs(den) < .3:
        return None
    dx, dy = b.x - a.x, b.y - a.y
    t, w = (dx * v[1] - dy * v[0]) / den, (dx * u[1] - dy * u[0]) / den
    return (a.x + t * u[0], a.y + t * u[1]) if 0 < t < limit and -limit < w < 0 else None


def sharpen(path, limit=CORNER):
    """Replaces rounded corners with points. Circles and real curves keep their shape."""
    out = se.Path()
    for sub in path.as_subpaths():
        segs = [s for s in se.Path(sub) if not isinstance(s, se.Move)]
        closed = bool(segs) and isinstance(segs[-1], se.Close)
        if closed:
            z = segs.pop()
            if z.start and z.end and math.hypot(z.start.x - z.end.x, z.start.y - z.end.y) > .05:
                segs.append(se.Line(z.start, z.end))
        segs = [s for s in segs if math.hypot(s.end.x - s.start.x, s.end.y - s.start.y) > .02 or not isinstance(s, se.Line)]
        if not segs:
            out += se.Path(sub)
            continue
        n = len(segs)
        flat = [math.hypot(s.end.x - s.start.x, s.end.y - s.start.y) > 3 if isinstance(s, se.Line) else abs(_turn(_heading(s, False) or (1, 0), _heading(s, True) or (1, 0))) < 22 for s in segs]
        k = next((i for i in range(n) if flat[i]), None)
        if k is not None and closed:                    # start on a straight side so corners never wrap
            segs, flat = segs[k:] + segs[:k], flat[k:] + flat[:k]
        res, i = [], 0
        while i < n:
            j = i
            while j < n and not flat[j]:
                j += 1
            nxt = segs[j] if j < n else (segs[0] if closed and k is not None else None)
            if j > i and i > 0 and nxt is not None and j - i <= 3:
                u, v = _heading(segs[i - 1], True), _heading(nxt, False)
                x = u and v and _corner(segs[i:j], u, v, limit)
                if x:
                    res += [se.Line(segs[i].start, x), se.Line(x, segs[j - 1].end)]
                    i = j
                    continue
            res += segs[i:max(j, i + 1)]
            i = max(j, i + 1)
        out += se.Path(se.Move(res[0].start), *res, *([se.Close(res[-1].end, res[0].start)] if closed else []))
    return out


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


def _pts(segs):
    """Points along the line with their distance from its start."""
    out, run = [], 0
    for s in segs:
        n = 2 if isinstance(s, se.Line) else 12
        if isinstance(s, se.Line):
            n = max(2, int(math.hypot(s.end.x - s.start.x, s.end.y - s.start.y) / 3))
        for i in range(n + 1):
            q = s.point(i / n)
            if out:
                run += math.hypot(q.x - out[-1][0], q.y - out[-1][1])
            out.append((q.x, q.y, run))
    return np.array(out)


def _reverse(segs):
    p = se.Path(se.Move(segs[0].start), *segs)
    p.reverse()
    return [x for x in p if not isinstance(x, se.Move)]


def _near(a, b, tol=1.5):
    return math.hypot(a.x - b.x, a.y - b.y) < tol


def _join(lines):
    """Connects lines that share an endpoint, so they meet in a clean corner."""
    lines, i = list(lines), 0
    while i < len(lines):
        a, hit = lines[i], None
        for j in range(i + 1, len(lines)):
            b = lines[j]
            if _near(a[-1].end, b[0].start):
                hit = a, b
            elif _near(a[-1].end, b[-1].end):
                hit = a, _reverse(b)
            elif _near(a[0].start, b[-1].end):
                hit = b, a
            elif _near(a[0].start, b[0].start):
                hit = _reverse(b), a
            if hit:
                x, y = hit
                gap = [] if _near(x[-1].end, y[0].start, .01) else [se.Line(x[-1].end, y[0].start)]
                lines[i] = [*x, *gap, *y]
                del lines[j]
                break
        if not hit:
            i += 1
    return lines


def _finish(strokes, limit):
    """Joins lines, sharpens corners and squares off the ends that do not run into another line."""
    done = []                                        # [segments, closed, width]
    for w in sorted({w for _, w in strokes}):
        free = []
        for path, _ in (x for x in strokes if x[1] == w):
            for sub in path.as_subpaths():
                segs = [s for s in se.Path(sub) if not isinstance(s, se.Move)]
                if not segs:
                    continue
                if isinstance(segs[-1], se.Close):
                    done.append([segs, True, w])
                elif sum(s.length(error=1e-2) for s in segs) < 1:       # a dot: a zero-length line with a cap
                    q = segs[0].start
                    done.append([[se.Line((q.x - w / 2, q.y), (q.x + w / 2, q.y))], None, w])
                else:
                    free.append(segs)
        for segs in _join(free):
            closed = len(segs) > 1 and _near(segs[0].start, segs[-1].end)
            done.append([segs + [se.Close(segs[-1].end, segs[0].start)] if closed else segs, closed, w])
    pts = [_pts([s for s in segs if not isinstance(s, se.Close) or not _near(s.start, s.end, .01)]) for segs, _, _ in done]
    out = []
    for i, (segs, closed, w) in enumerate(done):
        path = sharpen(se.Path(se.Move(segs[0].start), *segs), limit)
        if closed is False:
            segs = [x for x in path if not isinstance(x, se.Move)]
            for end in (False, True):
                q = segs[-1].end if end else segs[0].start
                h = _heading(segs[-1] if end else segs[0], end)
                own = pts[i]
                away = own[np.abs(own[:, 2] - (own[-1, 2] if end else 0)) > w * 2]
                rest = np.vstack([away, *(p for k, p in enumerate(pts) if k != i)])
                if h and not (len(rest) and np.hypot(rest[:, 0] - q.x, rest[:, 1] - q.y).min() < w * .7):
                    k = w / 2 if end else -w / 2
                    x = se.Point(q.x + h[0] * k, q.y + h[1] * k)
                    segs = [*segs, se.Line(q, x)] if end else [se.Line(x, q), *segs]
            path = se.Path(se.Move(segs[0].start), *segs)
        out.append(P(_d(path), None, "#000000", w))
    return out


def parse(svg, limit=CORNER):
    """Filled shapes and dashes as they are, plus all other lines cleaned up by _finish. Line ends are flat."""
    doc = se.SVG.parse(StringIO(svg), reify=True, ppi=96, color="black")
    res, strokes = [], []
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
            res.append(P(_d(sharpen(path, limit)), fill, evenodd=v.get("fill-rule") == "evenodd"))
        if stroke and dash and dash != "none":
            pat = [float(x) for x in dash.replace(",", " ").split()]
            pat = pat * 2 if len(pat) % 2 else pat
            k = e.stroke_width / float(v.get("stroke-width", 1) or 1)
            d = _dash(path, [x * k for x in pat], float(v.get("stroke-dashoffset", 0) or 0) * k)
            res.append(P(d, None, stroke, float(e.stroke_width), "butt" if v.get("stroke-linecap", "butt") == "butt" else "square"))
        elif stroke:
            strokes.append((path, round(float(e.stroke_width), 2)))
    return res + _finish(strokes, limit)
