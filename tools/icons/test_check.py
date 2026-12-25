"""Each broken pack must be reported. Run: python3 -m unittest discover tools/icons"""
import shutil, tempfile, unittest
from pathlib import Path
import check, render
from build import OUT
from glyph import parse
from style import PALETTE


class CheckTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = Path(tempfile.mkdtemp())
        shutil.copytree(OUT, cls.tmp / "p")
        cls.base = cls.tmp / "p"

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp)

    def broken(self, file, edit, expect):
        f = self.base / file
        old = f.read_bytes()
        try:
            new = edit(old.decode("utf8", "ignore"))
            f.unlink() if new is None else f.write_text(new, "utf8")
            self.assertTrue(any(expect in m for m in check.check(self.base)), expect)
        finally:
            f.write_bytes(old)

    def test_generated_pack_is_valid(self):
        self.assertEqual(check.check(self.base), [])

    def test_too_few_icons(self):
        self.assertTrue(any("need 99999" in m for m in check.check(self.base, min_icons=99999)))

    def test_missing_drawable(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: None, "missing drawables")

    def test_missing_calendar_day(self):
        self.broken("res/drawable/calendar_9.xml", lambda s: None, "calendar days incomplete")

    def test_missing_mask(self):
        self.broken("res/drawable-nodpi/iconmask.png", lambda s: None, "mask images missing")

    def test_copies_differ(self):
        self.broken("assets/drawable.xml", lambda s: s + " ", "differ")

    def test_duplicate_component(self):
        line = '  <item component="ComponentInfo{com.whatsapp/com.whatsapp.Main}" drawable="whatsapp"/>\n'
        self.broken("res/xml/appfilter.xml", lambda s: s.replace("</resources>", line * 2 + "</resources>"), "duplicate component")

    def test_malformed_component(self):
        self.broken("res/xml/appfilter.xml", lambda s: s.replace("ComponentInfo{com.whatsapp/", "ComponentInfo{com.whatsapp", 1), "malformed component")

    def test_class_shorthand_never_matches_in_launchers(self):
        self.broken("res/xml/appfilter.xml", lambda s: s.replace("/com.whatsapp.", "/.", 1), "malformed component")

    def test_unsupported_vector_tag(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace("</vector>", "<clip-path/></vector>"), "not allowed")

    def test_released_name_removed(self):
        self.assertTrue(any("released names removed" in m for m in check.check(self.base, previous=["gone_icon"])))

    def test_excluded_icon_may_disappear(self):
        self.assertEqual(check.check(self.base, previous=["gone_icon"], excluded=["gone_icon"]), [])

    def test_second_colour(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace("</vector>", '<path android:pathData="M0,0H9V9Z" android:fillColor="#FF5A52"/></vector>'), "one tile colour")

    def test_rounded_line(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace('android:strokeWidth="9"', 'android:strokeWidth="9" android:strokeLineCap="round"', 1), "rounded line")


class DrawTest(unittest.TestCase):
    wrap = '<svg width="192" height="192" fill="none"><g stroke="#000" stroke-width="12" stroke-linecap="round" stroke-linejoin="round">%s</g></svg>'

    def path(self, body):
        return " ".join(p.d for p in parse(self.wrap % body))

    def test_enclosed_areas_keep_the_tile_colour(self):
        px = render.image_of(render.icon(self.wrap % '<circle cx="96" cy="96" r="60"/>', "blue"), 192).getpixel((90, 90))
        self.assertEqual("#%02X%02X%02X" % px[:3], PALETTE["blue"])

    def test_rounded_rectangle_gets_sharp_corners(self):
        d = self.path('<rect x="40" y="40" width="100" height="100" rx="16"/>')
        self.assertNotIn("A", d)
        self.assertIn("140,40", d)

    def test_circle_stays_round(self):
        self.assertIn("A", self.path('<circle cx="96" cy="96" r="60"/>'))

    def test_lines_that_share_an_end_are_joined(self):
        self.assertEqual(self.path('<path d="M40 40H100"/><path d="M100 100V40"/>').count("M"), 1)

    def test_curved_line_end_is_not_a_corner(self):
        self.assertIn("A", self.path('<path d="M40 140V80A30 30 0 0 1 70 50"/>'))


if __name__ == "__main__":
    unittest.main()
