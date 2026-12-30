"""Reading Arcticons, merging it with Lawnicons, and drawing it. Run: python3 -m unittest discover tools/icons"""
import io, re, unittest
import svgelements as se
import apps, build, render
from glyph import parse
from style import INK, WHITE

ARC = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="%s"><defs><style>.c{fill:none;stroke:#000;stroke-linecap:round;stroke-linejoin:round;}</style></defs>%s</svg>'


class GlyphTest(unittest.TestCase):
    def test_css_class_stroke_1_becomes_4(self):
        (p,) = parse(ARC % ("0 0 48 48", '<path class="c" d="M8,8H40V40H8Z"/>'))
        self.assertEqual(4, round(p.width, 3))
        self.assertEqual("round", p.cap)
        self.assertEqual("#000000", p.stroke)
        self.assertIsNone(p.fill)

    def test_transform_is_applied(self):
        (p,) = parse(ARC % ("0 0 48 48", '<g transform="translate(10 0)"><path class="c" d="M0,8H5"/></g>'))
        self.assertTrue(p.d.startswith("M40,32L60,32"), p.d)

    def test_other_view_boxes_are_scaled_into_192(self):
        (p,) = parse(ARC % ("0 0 43 43", '<path class="c" d="M0,0H43"/>'))
        self.assertTrue(p.d.endswith("L192,0"), p.d)
        self.assertAlmostEqual(192 / 43, p.width, 2)

    def test_a_glyph_without_a_view_box_uses_its_size(self):
        svg = '<svg xmlns="http://www.w3.org/2000/svg" width="48" height="48"><path d="M0,0H48" stroke="#000" fill="none"/></svg>'
        (p,) = parse(svg)
        self.assertTrue(p.d.endswith("L192,0"), p.d)
        self.assertEqual(4, round(p.width, 3))

    def test_lawnicons_glyphs_keep_their_width(self):
        (p,) = parse('<svg width="192" height="192" viewBox="0 0 192 192"><path d="M0,0H9" stroke="#000" stroke-width="12" fill="none"/></svg>')
        self.assertEqual(12, p.width)

    def test_units_in_stroke_width_and_dashes(self):
        svg = ARC % ("0 0 48 48", '<path class="c" stroke-width="1.6px" stroke-dasharray="4px 2px" d="M2,2H40"/>')
        self.assertTrue(parse(svg))


class DrawTest(unittest.TestCase):
    def final_width(self, svg, width):
        g = render.outline(svg, width=width)
        return max(p.width for p in g.paths if p.stroke) * g.s

    def test_final_line_weight_is_the_same_for_every_source_and_size(self):
        small = ARC % ("0 0 48 48", '<path class="c" d="M18,18H30V30H18Z"/>')
        big = ARC % ("0 0 48 48", '<path class="c" d="M4,4H44V44H4Z"/>')
        lawn = '<svg width="192" height="192" viewBox="0 0 192 192"><rect x="20" y="20" width="150" height="150" rx="12" fill="none" stroke="#000" stroke-width="12"/></svg>'
        widths = [self.final_width(small, 4), self.final_width(big, 4), self.final_width(lawn, 12)]
        for w in widths:
            self.assertAlmostEqual(render.STROKE, w, delta=.12)

    def test_constants(self):
        self.assertEqual((3.2, 2.4, 116, 6, 10), (render.STROKE, render.STROKE_BUSY, render.GLYPH_MAX, render.LINE, render.SHADOW))
        self.assertEqual({"lawnicons": 12, "arcticons": 4}, {k: render.UPSTREAM_WIDTH[k] for k in ("lawnicons", "arcticons")})

    def test_lines_take_the_line_colour(self):
        svg = ARC % ("0 0 48 48", '<path class="c" d="M8,8H40V40H8Z"/>')
        white = render.icon(svg, "#1C1C1C", WHITE, 4)[1]
        self.assertEqual({WHITE}, {p.stroke for p in white.paths})
        self.assertEqual({INK}, {p.stroke for p in render.icon(svg, "yellow", INK, 4)[1].paths})

    def test_a_large_fill_is_flagged(self):
        solid = ARC % ("0 0 48 48", '<path d="M6,6H42V42H6Z" fill="#000"/>')
        lines = ARC % ("0 0 48 48", '<path class="c" d="M6,6H42V42H6Z"/>')
        self.assertGreater(render.outline(solid, width=4).fill_ratio, render.LARGE_FILL)
        self.assertLess(render.outline(lines, width=4).fill_ratio, render.LARGE_FILL)

    def test_a_long_path_is_split(self):
        subs = "".join(f"M{i},0L{i},9L{i + 1},9Z" for i in range(1500))
        p = render.P(subs, None, INK, 3, "round", "round")
        parts = render.split_path(p)
        self.assertGreater(len(parts), 1)
        self.assertTrue(all(len(q.d) <= render.MAX_PATH for q in parts))
        self.assertEqual(subs, "".join(q.d for q in parts))

    def test_one_long_stroke_is_cut_between_commands(self):
        d = "M0,0" + "".join(f"L{i % 90},{i // 90}" for i in range(2500))
        parts = render.split_path(render.P(d, None, INK, 3, "round", "round"))
        self.assertGreater(len(parts), 1)
        self.assertTrue(all(len(q.d) <= render.MAX_PATH and q.d.startswith("M") for q in parts))
        points = lambda s: re.findall(r"L(\d+,\d+)", s)
        self.assertEqual(points(d), [x for q in parts for x in points(q.d)])
        for a, b in zip(parts, parts[1:]):             # each part starts where the last one stopped
            self.assertEqual(points(a.d)[-1], b.d[1:].split("L")[0])

    def test_a_short_path_is_left_alone(self):
        p = render.P("M0,0L9,9", None, INK, 3)
        self.assertEqual([p], render.split_path(p))

    def test_a_filled_subpath_that_is_too_long_fails_loudly(self):
        d = "M0,0" + "L1,1" * 3000 + "Z"
        with self.assertRaises(ValueError):
            render.split_path(render.P(d, INK))


class MergeTest(unittest.TestCase):
    def item(self, package, cls, drawable, name=""):
        return f'<item component="ComponentInfo{{{package}/{cls}}}" drawable="{drawable}" name="{name}"/>'

    def parse(self, *lines):
        return build.parse_appfilter("<resources>" + "".join(lines) + "</resources>", log=io.StringIO())

    def test_the_name_comes_from_the_comment_when_there_is_no_attribute(self):
        items, _ = self.parse("<!-- Signal -->", '<item component="ComponentInfo{org.signal/org.signal.Main}" drawable="signal"/>')
        self.assertEqual([("org.signal", "org.signal.Main", "signal", "Signal")], items)

    def test_short_class_names_are_expanded_and_the_full_one_wins(self):
        items, _ = self.parse(self.item("a.b", ".Main", "short"), self.item("a.b", "a.b.Main", "full"))
        self.assertEqual([("a.b", "a.b.Main", "full", "")], items)

    def test_malformed_and_repeated_components_are_skipped(self):
        items, cals = self.parse(
            self.item("a.b", "a.b.Main", "one"), self.item("a.b", "a.b.Main", "two"),
            self.item("nodots", "x.Main", "bad"), '<item component="ComponentInfo{{a.b/a.b.X}" drawable="bad"/>',
            '<calendar component="ComponentInfo{c.d/c.d.Cal}" prefix="calendar_"/>')
        self.assertEqual(["one"], [i[2] for i in items])
        self.assertEqual([("c.d", "c.d.Cal", "calendar_")], cals)

    def test_arcticons_wins_and_lawnicons_fills_the_rest(self):
        arc = [("a.b", "a.b.Main", "arc_icon", "A")]
        law = [("a.b", "a.b.Main", "law_icon", "A"), ("c.d", "c.d.Main", "law_only", "C")]
        final = build.merge(arc, law, {"arc_icon": ""}, {"law_icon": "", "law_only": ""})
        self.assertEqual(("arc_icon", "arcticons", "A"), final[("a.b", "a.b.Main")])
        self.assertEqual(("law_only", "lawnicons", "C"), final[("c.d", "c.d.Main")])

    def test_a_lawnicons_icon_with_an_arcticons_name_uses_the_arcticons_icon(self):
        arc = [("a.b", "a.b.Main", "shared", "A")]
        law = [("c.d", "c.d.Main", "shared", "C")]
        final = build.merge(arc, law, {"shared": ""}, {"shared": ""})
        self.assertEqual(("shared", "arcticons", "C"), final[("c.d", "c.d.Main")])

    def test_excluded_icons_and_lawnicons_calendar_pages_are_left_out(self):
        law = [("a.b", "a.b.Main", "gone", ""), ("c.d", "c.d.Main", "themed_icon_calendar_3", "")]
        self.assertEqual({}, build.merge([], law, {}, {"gone": "", "themed_icon_calendar_3": ""}, {"gone"}))

    def test_one_drawable_per_component(self):
        arc = [("a.b", "a.b.Main", "x", "")]
        law = [("a.b", "a.b.Main", "y", "")]
        self.assertEqual(1, len(build.merge(arc, law, {"x": ""}, {"y": ""})))

    def test_calendar_prefixes_need_all_31_days(self):
        svg = {f"calendar_{d}": "" for d in range(1, 32)} | {f"half_{d}": "" for d in range(1, 10)}
        cals = [("a", "b", "calendar_"), ("a", "c", "half_"), ("a", "d", "calendar_")]
        self.assertEqual(["calendar_"], build.calendar_prefixes(cals, svg))

    def test_calendar_labels(self):
        self.assertEqual("Kash", build.calendar_label("calendar_kash_"))
        self.assertEqual("Notion", build.calendar_label("notion_calendar_"))


class VectorTest(unittest.TestCase):
    """The compact vector output has to draw what the plain path data drew."""
    D = ("M96,10C48.5,10.1 10,48.6 10,96.2C10,110.6 13.7,124.8 20.6,137.4L14,178L54.6,171.4Z"
         "M30,30L30,60L80.5,60A12,12 0 0 1 92.5,72L92.5,90Q100,100 110,90L130,95Z")

    def points(self, d):
        return [(round(s.end.x, 3), round(s.end.y, 3)) for s in se.Path(d) if getattr(s, "end", None) is not None]

    def test_numbers(self):
        self.assertEqual(["0", ".5", "-.5", "12", "3.2", "-3", "0"], [render.fmt(v) for v in (0, .5, -.5, 12, 3.2, -3, -.04)])
        self.assertEqual("1.25", render.fmt(1.25, 2))
        self.assertEqual("3", render.fmt(3.04, 1))

    def test_compact_data_has_the_same_points(self):
        self.assertEqual(self.points(self.D), self.points(render.compact(self.D)))

    def test_compact_data_is_shorter(self):
        self.assertLess(len(render.compact(self.D)), len(self.D) * .85)

    def test_no_separator_where_the_syntax_doesnt_need_one(self):
        self.assertEqual("M.5.5l-1 1", render.compact("M0.5,0.5L-0.5,1.5"))
        self.assertEqual("M10 10V20h.5", render.compact("M10,10L10,20L10.5,20"))

    def test_a_second_move_keeps_its_letter(self):
        out = render.compact("M10,10L20,10M30,30L40,30")
        self.assertEqual(self.points("M10,10L20,10M30,30L40,30"), self.points(out))
        self.assertGreaterEqual(sum(c in "Mm" for c in out), 2, out)

    def test_moves_to_nowhere_are_dropped(self):
        self.assertEqual("M10 10H20", render.compact("M5,5M10,10L20,10M30,30"))

    def test_rounding_does_not_build_up(self):
        d = "M0,0" + "".join(f"L{i * .1:.1f},{(i % 3) * .1:.1f}" for i in range(1, 400))
        self.assertEqual(self.points(d)[-1], self.points(render.compact(d))[-1])

    def test_moved_applies_scale_and_shift(self):
        moved = render.moved(self.D, .5, 10, 20)
        expected = [(round(x * .5 + 10, 1), round(y * .5 + 20, 1)) for x, y in self.points(self.D)]
        got = self.points(moved)
        self.assertEqual(len(expected), len(got))
        for (a, b), (c, d) in zip(expected, got):
            self.assertAlmostEqual(a, c, delta=.06)
            self.assertAlmostEqual(b, d, delta=.06)

    def test_merging_lines_of_one_style(self):
        mk = lambda d, **kw: render.P(d, kw.get("fill"), INK, kw.get("width", 3), "round", "round")
        a, b = mk("M0,0L9,9"), mk("M5,5L9,0")
        self.assertEqual(["M0,0L9,9M5,5L9,0"], [p.d for p in render.merge_strokes([a, b])])
        self.assertEqual(2, len(render.merge_strokes([a, mk("M5,5L9,0", width=4)])))
        self.assertEqual(2, len(render.merge_strokes([a, mk("M5,5L9,0Z", fill=INK)])))
        self.assertEqual(2, len(render.merge_strokes([a, b], limit=10)))

    def test_an_icon_has_no_group_and_few_paths(self):
        svg = ARC % ("0 0 48 48", '<path class="c" d="M8,8H40V40H8Z"/><path class="c" d="M8,8L40,40"/>')
        xml = render.vector_of(render.icon(svg, "yellow", INK, 4))
        self.assertNotIn("<group", xml)
        self.assertEqual(3, xml.count("<path"))
        self.assertIn(xml.count("strokeLineJoin"), (1,))

    def test_the_decimals_are_one_for_a_plain_drawing(self):
        svg = ARC % ("0 0 48 48", '<circle class="c" cx="24" cy="24" r="16"/>')
        self.assertEqual(1, render.icon(svg, "yellow", INK, 4)[1].decimals)


class OverridesTest(unittest.TestCase):
    ROW = "ComponentInfo{com.vendor.cam/com.vendor.cam.Main}\tgeneric_camera\tgeneric:camera"
    icons = {"generic_camera", "whatsapp", "calendar_31"} | {f"calendar_{d}" for d in range(1, 32)}

    def test_rows_comments_and_the_force_column(self):
        text = "# a comment\n\n" + self.ROW + "\nComponentInfo{a.b/a.b.X}\twhatsapp\tvariant-of:whatsapp\tforce\n"
        rows, problems = build.load_overrides(text)
        self.assertEqual([], problems)
        self.assertEqual([("com.vendor.cam", "com.vendor.cam.Main", "generic_camera", "generic:camera", False),
                          ("a.b", "a.b.X", "whatsapp", "variant-of:whatsapp", True)], rows)

    def test_a_bare_package_is_rejected(self):
        _, problems = build.load_overrides("com.vendor.cam\tgeneric_camera\tgeneric:camera")
        self.assertTrue(any("malformed component" in p for p in problems), problems)

    def test_a_reason_is_required(self):
        for line in ("ComponentInfo{a.b/a.b.X}\tgeneric_camera", "ComponentInfo{a.b/a.b.X}\tgeneric_camera\t "):
            self.assertTrue(any("needs a drawable and a reason" in p for p in build.load_overrides(line)[1]), line)

    def test_duplicates_and_unknown_columns(self):
        self.assertTrue(any("duplicate" in p for p in build.load_overrides(self.ROW + "\n" + self.ROW)[1]))
        self.assertTrue(any("force" in p for p in build.load_overrides(self.ROW + "\tmaybe")[1]))

    def test_the_drawable_must_exist(self):
        rows, _ = build.load_overrides("ComponentInfo{a.b/a.b.X}\tno_such_icon\tgeneric:camera")
        self.assertTrue(any("no icon named no_such_icon" in p for p in build.override_problems(rows, {}, self.icons)))
        rows, _ = build.load_overrides(self.ROW)
        self.assertEqual([], build.override_problems(rows, {}, self.icons))

    def test_an_upstream_component_needs_force(self):
        final = {("com.vendor.cam", "com.vendor.cam.Main"): ("camera", "arcticons", "Camera")}
        rows, _ = build.load_overrides(self.ROW)
        self.assertTrue(any("already mapped to camera" in p for p in build.override_problems(rows, final, self.icons)))
        rows, _ = build.load_overrides(self.ROW + "\tforce")
        self.assertEqual([], build.override_problems(rows, final, self.icons))

    def test_a_calendar_needs_all_its_pages(self):
        ok, _ = build.load_overrides("ComponentInfo{a.b/a.b.Cal}\tcalendar_31\tgeneric:calendar")
        self.assertEqual([], build.override_problems(ok, {}, self.icons))
        bad, _ = build.load_overrides("ComponentInfo{a.b/a.b.Cal}\tgeneric_camera\tgeneric:calendar")
        self.assertTrue(any("calendar needs" in p for p in build.override_problems(bad, {}, self.icons)))
        self.assertTrue(any("calendar needs" in p for p in build.override_problems(ok, {}, self.icons - {"calendar_7"})))

    def test_the_shipped_file_is_valid(self):
        rows, problems = build.load_overrides(build.OVERRIDES.read_text("utf8"))
        self.assertEqual([], problems)
        self.assertGreater(len(rows), 400)
        self.assertTrue(all(r[3].split(":")[0] in ("generic", "variant-of", "original") for r in rows))


class CategoryTest(unittest.TestCase):
    def test_picker_prefixes_decide_before_the_name(self):
        self.assertEqual("misc", build.picker_category("emoji_axe", "Emoji Axe"))
        self.assertEqual("folders", build.picker_category("folder_meta", "Folder Meta"))
        self.assertEqual("finance", build.picker_category("currency_pound", "Currency Pound"))
        self.assertEqual("drawer", build.picker_category("drawer_alt_1", "Drawer Alt 1"))

    def test_a_picker_icon_is_sorted_by_its_name(self):
        self.assertEqual("tools", build.picker_category("nginx", "Nginx"))
        self.assertEqual("other", build.picker_category("zzzqqq", "Zzzqqq"))

    def test_fallback_rules_never_override_a_main_rule(self):
        main = {r["id"] for r in build.RULES["rules"]}
        self.assertTrue(build.RULES["fallback"])
        self.assertTrue({r["id"] for r in build.RULES["fallback"]} <= set(build.ORDER) - {"other"})
        self.assertEqual("games", build.category_of("Whatever", "x", "kemco.execreate.thing"))
        self.assertTrue(main)

    def test_only_tile_categories_have_a_colour(self):
        self.assertNotIn("misc", build.TILE_CATEGORIES)
        self.assertIn("other", build.TILE_CATEGORIES)

    def test_alternatives_strip_to_their_base(self):
        self.assertEqual("spotify", build.ALTERNATIVE.sub("", "spotify_alt_2"))
        self.assertEqual("qq", build.ALTERNATIVE.sub("", "qq_2"))
        self.assertEqual("matrix", build.ALTERNATIVE.sub("", "matrix"))


class AppsTest(unittest.TestCase):
    def test_every_drawing_is_valid_and_has_a_launcher_component(self):
        rows, _ = build.load_overrides(build.OVERRIDES.read_text("utf8"))
        mapped = {r[2] for r in rows if r[3].startswith("original:")}
        self.assertGreaterEqual(len(apps.APPS), 50)
        self.assertEqual(set(apps.APPS), mapped)
        for d, (title, cat, aliases, art) in apps.APPS.items():
            self.assertRegex(d, r"[a-z][a-z0-9_]*", d)
            self.assertIn(cat, build.ORDER, d)
            self.assertNotEqual("other", cat, d)
            self.assertTrue(title, d)
            self.assertIn('viewBox="0 0 48 48"', art, d)
            self.assertGreater(len(parse(art)), 0, d)

    def test_a_drawing_is_line_art_of_width_one(self):
        for d, (_, _, _, art) in apps.APPS.items():
            self.assertIn('stroke-width="1"', art, d)
            self.assertIn('stroke-linecap="round"', art, d)

    def test_a_drawing_does_not_reuse_an_upstream_name(self):
        arc, _ = build.parse_appfilter((build.ARCTICONS / "appfilter.xml").read_text("utf8"), label="arcticons")
        self.assertEqual(set(), set(apps.APPS) & {d for _, _, d, _ in arc})


if __name__ == "__main__":
    unittest.main()
