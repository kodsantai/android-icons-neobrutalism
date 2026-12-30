#!/usr/bin/env python3
"""Vendors Arcticons at one commit into data/arcticons/. Usage: update_upstream.py <40-character sha>

Fetches only the black icons, appfilter.xml and the licence at that commit: a blobless, sparse, depth-1 fetch, never
the whole repository. The zip is reproducible, so the same commit always gives the same bytes."""
import re, shutil, subprocess, sys, tempfile, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
DEST = HERE / "data" / "arcticons"
REPO = "https://github.com/Arcticons-Team/Arcticons.git"
ICONS = "icons/black"
APPFILTER = "app/src/main/res/xml/appfilter.xml"
LICENCE = "LICENSE"
# Zip entries get a fixed time and mode, so the archive doesn't depend on when or where it was built.
ZIP_TIME = (2026, 1, 1, 0, 0, 0)
ZIP_MODE = 0o100644 << 16


def build_zip(svgs: Path, out: Path):
    """Writes every *.svg in [svgs] to [out], sorted by name, with no timestamps, owners or extra fields."""
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in sorted(svgs.glob("*.svg"), key=lambda f: f.name):
            info = zipfile.ZipInfo(f.name, ZIP_TIME)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.create_system = 3
            info.external_attr = ZIP_MODE
            z.writestr(info, f.read_bytes(), compresslevel=9)


def git(cwd: Path, *args: str) -> str:
    return subprocess.run(["git", *args], cwd=cwd, check=True, capture_output=True, text=True).stdout.strip()


def fetch(sha: str, work: Path):
    """Checks out only the three paths we need. GitHub serves a fetch by full sha, so no abbreviations."""
    git(work, "init", "-q")
    git(work, "remote", "add", "origin", REPO)
    git(work, "sparse-checkout", "set", "--no-cone", f"/{ICONS}/", f"/{APPFILTER}", f"/{LICENCE}")
    git(work, "fetch", "-q", "--depth=1", "--filter=blob:none", "origin", sha)
    git(work, "checkout", "-q", "FETCH_HEAD")
    if git(work, "rev-parse", "HEAD") != sha:
        sys.exit(f"fetched {git(work, 'rev-parse', 'HEAD')}, not {sha}")


def update(sha: str, dest: Path = DEST):
    work = Path(tempfile.mkdtemp())
    try:
        fetch(sha, work)
        dest.mkdir(parents=True, exist_ok=True)
        build_zip(work / ICONS, dest / "glyphs.zip")
        shutil.copyfile(work / APPFILTER, dest / "appfilter.xml")
        shutil.copyfile(work / LICENCE, dest / "LICENSE-GPL-3.0.txt")
        (dest / "UPSTREAM_COMMIT").write_text(sha + "\n", "utf8")
    finally:
        shutil.rmtree(work, ignore_errors=True)
    with zipfile.ZipFile(dest / "glyphs.zip") as z:
        print(f"arcticons {sha}: {len(z.namelist())} icons")


if __name__ == "__main__":
    if len(sys.argv) != 2 or not re.fullmatch(r"[0-9a-f]{40}", sys.argv[1]):
        sys.exit(__doc__ + "\nResolve a short sha first: gh api repos/Arcticons-Team/Arcticons/commits/<sha> --jq .sha")
    update(sys.argv[1])
