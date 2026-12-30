"""Each broken pack must be reported. Run: python3 -m unittest discover tools/icons"""
import shutil, tempfile, unittest
from pathlib import Path
import build, check, render, style
from build import OUT
from glyph import parse
from style import DARK, INK, MIN_CONTRAST, PALETTE, WHITE, contrast, contrast_white, look, tile_for


def split_glyph(xml):
    """A drawable's text as the tile, which is its first two paths, and the drawing after it."""
    i = xml.index("<path", xml.index("<path", xml.index("<path") + 1) + 1)
    return xml[:i], xml[i:]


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
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace("</vector>", '<path android:pathData="M0,0H9V9Z" android:fillColor="#FF5A52"/></vector>'), "only black, white and the tile colour")

    def test_dark_tile(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace("#25D366", "#075E54"), "hard to see")

    def test_white_lines_on_a_light_tile(self):
        def edit(s):
            head, tail = split_glyph(s)
            return head + tail.replace("#111111", "#FFFFFF")
        self.broken("res/drawable/whatsapp.xml", edit, "white lines are hard to see")

    def test_white_lines_on_a_dark_tile_are_fine(self):
        text = (self.base / "res/drawable/whatsapp.xml").read_text("utf8")
        head, tail = split_glyph(text)
        dark = head.replace("#25D366", DARK) + tail.replace("#111111", "#FFFFFF")
        f = self.base / "res/drawable/whatsapp.xml"
        try:
            f.write_text(dark, "utf8")
            self.assertEqual(check.check(self.base), [])
        finally:
            f.write_text(text, "utf8")

    def test_mixed_line_colours(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace("</vector>", '<path android:pathData="M0,0H9V9Z" android:fillColor="#FFFFFF"/></vector>'), "all black or all white")

    def test_tile_outline_must_be_black(self):
        self.broken("res/drawable/whatsapp.xml", lambda s: s.replace('android:strokeColor="#111111"', 'android:strokeColor="#FFFFFF"', 1), "outline and shadow")

    def test_unknown_source(self):
        self.broken("assets/catalog.tsv", lambda s: s.replace("\tarcticons\n", "\tpaintbrush\n", 1), "unknown source")

    def test_five_column_rows(self):
        self.broken("assets/catalog.tsv", lambda s: s.replace("\tarcticons\n", "\n", 1), "wrong column count")

    def test_source_column_needs_schema_2(self):
        self.broken("assets/meta.tsv", lambda s: s.replace("schema\t2", "schema\t1"), "needs schema 2")

    def test_calendar_prefix_needs_all_days(self):
        self.broken("res/drawable/calendar_kash_9.xml", lambda s: None, "calendar days incomplete")

    def test_every_source_is_used(self):
        rows = [l.split("\t") for l in (OUT / "assets/catalog.tsv").read_text("utf8").splitlines()]
        self.assertEqual({"arcticons", "lawnicons", "original"}, {r[5] for r in rows})
        self.assertEqual("2", dict(l.split("\t") for l in (OUT / "assets/meta.tsv").read_text("utf8").splitlines())["schema"])

    def test_override_missing_from_the_appfilter(self):
        rows, _ = build.load_overrides(build.OVERRIDES.read_text("utf8"))
        p, c, d, _, _ = rows[0]
        item = f'  <item component="ComponentInfo{{{p}/{c}}}" drawable="{d}"/>\n'
        self.broken("res/xml/appfilter.xml", lambda s: s.replace(item, ""), "is not in the appfilter")

    def test_too_few_packages(self):
        self.assertTrue(any("packages in the appfilter" in m for m in check.check(self.base, min_packages=10**6)))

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
        self.assertEqual(tile_for("whatsapp", ["WhatsApp"]), ("#25D366", INK))
        self.assertEqual(tile_for("facebook", ["Facebook"]), ("#0866FF", INK))

    def test_sister_apps_share_the_brand_colour(self):
        self.assertEqual(tile_for("shopee_seller_hub", ["Shopee Seller Hub"]), tile_for("shopee", ["Shopee"]))
        self.assertEqual(tile_for("abc", ["Abc"], ["com.shopee.abc"]), tile_for("shopee", ["Shopee"]))

    def test_dark_brands_are_lightened_and_black_ones_are_white(self):
        self.assertGreaterEqual(contrast(look("003087")[0]), MIN_CONTRAST)
        self.assertEqual(look("003087")[1], INK)
        self.assertEqual(look("000000"), (DARK, WHITE))
        self.assertEqual(look("#1A1A1A"), (DARK, WHITE))

    def test_light_tiles_get_ink_lines(self):
        for h in ("FFD23F", "25D366", "0866FF"):
            tile, line = look(h)
            self.assertEqual(INK, line)
            self.assertGreaterEqual(contrast(tile), MIN_CONTRAST)
        self.assertEqual(look("FFFFFF"), (WHITE, INK))      # white brands
        self.assertEqual(look("8A8A8A"), (WHITE, INK))      # grey brands

    def test_white_lines_only_on_tiles_that_carry_them(self):
        self.assertGreaterEqual(contrast_white(DARK), style.MIN_CONTRAST_WHITE)
        self.assertLess(contrast_white(PALETTE["yellow"]), style.MIN_CONTRAST_WHITE)

    def test_dark_tile_list_overrides_the_brand_colour(self):
        old = style.DARK_TILES
        style.DARK_TILES = {style.norm("whatsapp")}
        try:
            self.assertEqual(tile_for("whatsapp", ["WhatsApp"]), (DARK, WHITE))
        finally:
            style.DARK_TILES = old

    def test_palette_matches_the_app(self):
        self.assertEqual(PALETTE["yellow"], "#FFD23F")
        self.assertEqual(PALETTE["pink"], "#FF6B6B")
        self.assertEqual(PALETTE["green"], "#88D498")

    def test_unknown_brand_follows_its_name_then_its_category(self):
        self.assertEqual(tile_for("qqq", ["Qqq Plant Care"], [], "tools"), (PALETTE["green"], INK))
        self.assertIn(tile_for("qqq", ["Qqq"], [], "weather")[0], [PALETTE[c] for c in ("cyan", "blue", "yellow")])


if __name__ == "__main__":
    unittest.main()
