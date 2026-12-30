"""The vendored zip must not depend on time, order or machine. Run: python3 -m unittest discover tools/icons"""
import hashlib, os, shutil, tempfile, time, unittest, zipfile
from pathlib import Path
from update_upstream import ZIP_TIME, build_zip


class BuildZipTest(unittest.TestCase):
    def setUp(self):
        self.tmp = Path(tempfile.mkdtemp())
        self.svgs = self.tmp / "svgs"
        self.svgs.mkdir()
        for name in ("zeta", "alpha", "mid_1"):
            (self.svgs / f"{name}.svg").write_text(f"<svg id='{name}'/>", "utf8")
        (self.svgs / "notes.txt").write_text("not an icon", "utf8")

    def tearDown(self):
        shutil.rmtree(self.tmp)

    def digest(self, name):
        out = self.tmp / name
        build_zip(self.svgs, out)
        return hashlib.sha256(out.read_bytes()).hexdigest()

    def test_same_input_gives_the_same_bytes(self):
        first = self.digest("a.zip")
        for f in self.svgs.glob("*.svg"):  # a later checkout has newer file times
            os.utime(f, (time.time() + 1000, time.time() + 1000))
        self.assertEqual(first, self.digest("b.zip"))

    def test_entries_are_sorted_svgs_only(self):
        build_zip(self.svgs, self.tmp / "c.zip")
        with zipfile.ZipFile(self.tmp / "c.zip") as z:
            self.assertEqual(["alpha.svg", "mid_1.svg", "zeta.svg"], z.namelist())
            self.assertEqual(b"<svg id='alpha'/>", z.read("alpha.svg"))

    def test_entries_carry_no_attributes(self):
        build_zip(self.svgs, self.tmp / "d.zip")
        with zipfile.ZipFile(self.tmp / "d.zip") as z:
            for i in z.infolist():
                self.assertEqual(ZIP_TIME, i.date_time)
                self.assertEqual(b"", i.extra)
                self.assertEqual(0o644, (i.external_attr >> 16) & 0o777)


if __name__ == "__main__":
    unittest.main()
