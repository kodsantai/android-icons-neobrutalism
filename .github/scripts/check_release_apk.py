#!/usr/bin/env python3
"""Fails when shrinking dropped or renamed an icon in a release APK. Launchers look icons up by name.

Run: python3 .github/scripts/check_release_apk.py app/build/outputs/apk/release/app-release.apk
"""
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CATALOG = ROOT / "app/src/icons/assets/catalog.tsv"


def aapt2():
    tools = Path(os.environ["ANDROID_HOME"], "build-tools")
    return max(tools.glob("*/aapt2"), key=lambda p: [int(n) for n in re.findall(r"\d+", p.parent.name)])


table = subprocess.run([aapt2(), "dump", "resources", sys.argv[1]], capture_output=True, text=True, check=True).stdout
found = set(re.findall(r"^\s*resource 0x\w+ drawable/(\S+)", table, re.M))
wanted = {line.split("\t")[0] for line in CATALOG.read_text("utf8").splitlines()}
wanted |= {f.stem for f in (ROOT / "app/src/icons/res/drawable-nodpi").glob("*.png")}
missing = sorted(wanted - found)
print(f"{len(wanted) - len(missing)} of {len(wanted)} drawables found by name")
if missing or not wanted:
    sys.exit(f"missing: {missing[:20]}")
