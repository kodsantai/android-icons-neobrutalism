"""Each broken pack must be reported. Run: python3 -m unittest discover tools/icons"""
import shutil, tempfile, unittest
from pathlib import Path
import check, render
from build import OUT
from glyph import parse
from style import MIN_CONTRAST, PALETTE, contrast, readable, tile_for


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

    def test_dark_tile(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace("#25D366", "#075E54"), "hard to see")

    def test_pointed_line(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace('android:strokeLineJoin="round"', "", 1), "round corners")


class DrawTest(unittest.TestCase):
    wrap = '<svg width="192" height="192" fill="none"><g stroke="#000" stroke-width="12" stroke-linecap="round" stroke-linejoin="round">%s</g></svg>'

    def solid(self, body):
        return [bool(p.fill) for p in parse(self.wrap % body)]

    def test_enclosed_areas_keep_the_tile_colour(self):
        px = render.image_of(render.icon(self.wrap % '<circle cx="96" cy="96" r="60"/>', "blue"), 192).getpixel((90, 90))
        self.assertEqual("#%02X%02X%02X" % px[:3], PALETTE["blue"])

    def test_detail_in_the_middle_becomes_solid(self):
        self.assertEqual(self.solid('<rect x="22" y="40" width="148" height="112" rx="14"/><path d="M78 70L124 96L78 122Z"/>'), [False, True])

    def test_ring_stays_a_ring(self):
        self.assertEqual(self.solid('<rect x="22" y="22" width="148" height="148" rx="14"/><circle cx="96" cy="96" r="30"/>'), [False, False])

    def test_hole_of_a_letter_stays_open(self):
        self.assertEqual(self.solid('<path d="M50 22H145V126H86V170H50Z"/><path d="M86 58H109V90H86Z"/>'), [False, False])


class ColourTest(unittest.TestCase):
    def test_known_brands_use_their_own_colour(self):
        self.assertEqual(tile_for("whatsapp", ["WhatsApp"]), "#25D366")
        self.assertEqual(tile_for("facebook", ["Facebook"]), "#0866FF")

    def test_sister_apps_share_the_brand_colour(self):
        self.assertEqual(tile_for("shopee_seller_hub", ["Shopee Seller Hub"]), tile_for("shopee", ["Shopee"]))
        self.assertEqual(tile_for("abc", ["Abc"], ["com.shopee.abc"]), tile_for("shopee", ["Shopee"]))

    def test_dark_brands_are_lightened_and_black_ones_are_white(self):
        self.assertGreaterEqual(contrast(readable("003087")), MIN_CONTRAST)
        self.assertEqual(readable("000000"), "#FFFFFF")

    def test_unknown_brand_follows_its_name_then_its_category(self):
        self.assertEqual(tile_for("qqq", ["Qqq Plant Care"], [], "tools"), PALETTE["green"])
        self.assertIn(tile_for("qqq", ["Qqq"], [], "weather"), [PALETTE[c] for c in ("cyan", "blue", "yellow")])


if __name__ == "__main__":
    unittest.main()
