#!/usr/bin/env python3
"""
translate_strings.py
────────────────────
Translates KawaAI's English strings.xml into Luganda, Runyankole, and Swahili
using the Sunbird AI Translation API.

Usage:
    pip install requests
    SUNBIRD_API_KEY=<your_key> python3 scripts/translate_strings.py

The script:
  1. Parses res/values/strings.xml
  2. Skips strings already in the glossary (they are manually curated)
  3. Calls Sunbird AI for each translatable string
  4. Writes res/values-b+{lg,nyn,sw}/strings.xml with:
       - A header comment: "MACHINE-TRANSLATED via Sunbird AI. Needs human review."
       - Each translated string tagged with <!-- MT --> for reviewer tooling
  5. Preserves glossary overrides from GLOSSARY dict below

Set DRY_RUN=1 to print translations to stdout without writing files.
"""

import os
import re
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

try:
    import requests
except ImportError:
    sys.exit("Install requests: pip install requests")

# ── Config ────────────────────────────────────────────────────────────────────

API_KEY = os.environ.get("SUNBIRD_API_KEY", "")
API_URL = "https://api.sunbird.ai/tasks/nllb_translate"
DRY_RUN = os.environ.get("DRY_RUN", "0") == "1"

REPO_ROOT = Path(__file__).parent.parent
RES_DIR = REPO_ROOT / "android/app/src/main/res"
SOURCE_XML = RES_DIR / "values/strings.xml"

TARGETS = {
    "Luganda":    ("lug", RES_DIR / "values-b+lg/strings.xml"),
    "Runyankole": ("nyn", RES_DIR / "values-b+nyn/strings.xml"),
    "Swahili":    ("swa", RES_DIR / "values-b+sw/strings.xml"),
}

# Glossary: key → {lang_code: translation}
# These are NOT sent to the API — they are written verbatim.
GLOSSARY = {
    "glossary_leaf_rust": {
        "lug": "Akamwandu k'omuti gwa kawuwa",
        "nyn": "Obworo bw'omuti gwa kofi",
        "swa": "Kutu ya majani ya kahawa",
    },
    "glossary_mulching": {
        "lug": "okufunika ettaka",
        "nyn": "okushweka eitaka",
        "swa": "kuweka matandazo",
    },
    "glossary_spraying": {
        "lug": "okusiga eddagala",
        "nyn": "okusiga eihumuro",
        "swa": "kunyunyizia dawa",
    },
    "glossary_flowering": {
        "lug": "okukwata emimwa",
        "nyn": "okukwata amabere",
        "swa": "kutoa maua",
    },
    "glossary_treatment": {
        "lug": "eddagala",
        "nyn": "eihumuro",
        "swa": "matibabu",
    },
}

# Strings that should NOT be translated (proper nouns, format specifiers, etc.)
SKIP_KEYS = {"app_name", "label_phone_placeholder"}

HEADER_COMMENT = """\
  MACHINE-TRANSLATED via Sunbird AI (eng→{code}). Needs human review.
  Run scripts/translate_strings.py to regenerate.
  Glossary overrides (do NOT change without agronomist sign-off) are at the
  bottom of this file — they were NOT sent to the API.
"""

# ── Helpers ───────────────────────────────────────────────────────────────────

def sunbird_translate(text: str, source: str, target: str) -> str:
    """Call Sunbird AI NLLB translation endpoint."""
    if not API_KEY:
        raise RuntimeError("SUNBIRD_API_KEY not set")
    resp = requests.post(
        API_URL,
        headers={"Authorization": f"Bearer {API_KEY}", "Content-Type": "application/json"},
        json={"source_language": source, "target_language": target, "text": text},
        timeout=30,
    )
    resp.raise_for_status()
    return resp.json().get("output", {}).get("translated_text", text)


def escape_android(text: str) -> str:
    """Escape apostrophes for Android XML strings."""
    return text.replace("'", "\\'")


def parse_source(path: Path) -> list[tuple[str, str]]:
    """Return list of (name, value) from strings.xml, preserving order."""
    tree = ET.parse(path)
    root = tree.getroot()
    result = []
    for elem in root.iter("string"):
        name = elem.get("name", "")
        text = elem.text or ""
        result.append((name, text))
    return result


def write_xml(path: Path, lang_name: str, lang_code: str, strings: list[tuple[str, str, bool]]):
    """
    Write translated strings.xml.
    strings: list of (name, translated_value, is_machine_translated)
    """
    lines = ['<?xml version="1.0" encoding="utf-8"?>']
    lines.append(f"<!--\n{HEADER_COMMENT.format(code=lang_code)}-->")
    lines.append("<resources>")
    for name, value, is_mt in strings:
        tag = " <!-- MT -->" if is_mt else ""
        lines.append(f'    <string name="{name}">{escape_android(value)}</string>{tag}')
    lines.append("</resources>")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"  ✓ Wrote {path.relative_to(REPO_ROOT)}")


# ── Main ──────────────────────────────────────────────────────────────────────

def main():
    if not API_KEY and not DRY_RUN:
        sys.exit("Set SUNBIRD_API_KEY or use DRY_RUN=1")

    source_strings = parse_source(SOURCE_XML)
    print(f"Loaded {len(source_strings)} strings from {SOURCE_XML.relative_to(REPO_ROOT)}")

    for lang_name, (lang_code, out_path) in TARGETS.items():
        print(f"\nTranslating → {lang_name} ({lang_code})")
        translated: list[tuple[str, str, bool]] = []

        for name, value in source_strings:
            # Glossary override — write verbatim, no API call
            if name in GLOSSARY:
                gl_val = GLOSSARY[name].get(lang_code, value)
                translated.append((name, gl_val, False))
                continue

            # Skip keys that should not be translated
            if name in SKIP_KEYS or not value.strip():
                translated.append((name, value, False))
                continue

            # Strip Android format args before translating, restore after
            placeholders: list[str] = re.findall(r"%\d+\$[sd]", value)
            clean = value
            for i, ph in enumerate(placeholders):
                clean = clean.replace(ph, f"__PH{i}__")

            if DRY_RUN:
                result = f"[{lang_code}] {clean}"
            else:
                try:
                    result = sunbird_translate(clean, "eng", lang_code)
                    time.sleep(0.3)  # be polite to the API
                except Exception as e:
                    print(f"    ✗ {name}: {e} — keeping English")
                    result = clean

            # Restore placeholders
            for i, ph in enumerate(placeholders):
                result = result.replace(f"__PH{i}__", ph)

            translated.append((name, result, True))
            if DRY_RUN:
                print(f"    {name}: {result}")

        if not DRY_RUN:
            write_xml(out_path, lang_name, lang_code, translated)

    print("\nDone.")


if __name__ == "__main__":
    main()
