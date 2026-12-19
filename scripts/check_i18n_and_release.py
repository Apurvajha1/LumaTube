#!/usr/bin/env python3
"""Verify LumaTube i18n string resource parity and v1.3.1 release metadata."""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

def load_keys(path: Path) -> set[str]:
    tree = ET.parse(path)
    return {el.attrib["name"] for el in tree.getroot().findall("string")}

en = load_keys(ROOT / "app/src/main/res/values/strings.xml")
hi = load_keys(ROOT / "app/src/main/res/values-hi/strings.xml")
es = load_keys(ROOT / "app/src/main/res/values-es/strings.xml")

errors = []
for name, keys in [("hi", hi), ("es", es)]:
    missing = sorted(en - keys)
    extra = sorted(keys - en)
    if missing: errors.append(f"values-{name} missing keys: {missing}")
    if extra: errors.append(f"values-{name} extra keys: {extra}")

gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
if 'versionName = "1.3.1"' not in gradle or "versionCode = 10" not in gradle:
    errors.append("app/build.gradle.kts version mismatch (expected 1.2.0 / versionCode 3)")
if 'LumaTube-v${variant.versionName}' not in gradle:
    errors.append("app/build.gradle.kts missing LumaTube-v${variant.versionName} APK naming")
if (ROOT / "docs/screenshots").exists():
    errors.append("docs/screenshots directory should be removed")

if errors:
    for err in errors:
        print("ERROR:", err, file=sys.stderr)
    sys.exit(1)

print(f"OK: {len(en)} string keys matched across en/hi/es and v1.3.1 metadata verified.")
