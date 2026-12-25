"""Each broken pack must be reported. Run: python3 -m unittest discover tools/icons"""
import shutil, tempfile, unittest
from pathlib import Path
import check, render
from build import OUT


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

    def test_enclosed_areas_are_filled(self):
        ring = '<svg width="192" height="192" fill="none"><circle cx="96" cy="96" r="60" stroke="#000" stroke-width="12"/></svg>'
        px = render.image_of(render.icon(ring, "blue"), 192).getpixel((90, 90))
        self.assertEqual(px[:3], (255, 255, 255))


if __name__ == "__main__":
    unittest.main()
