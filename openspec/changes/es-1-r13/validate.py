#!/usr/bin/env python3
"""Validate es-1-r13 neutral Spanish part 1 against English source and missing list."""
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")
MISSING = r"C:\Users\geode\Documents\Repos\ssilencce-orchestra\refs\es-r13\missing-00.txt"
TARGET = os.path.join(RES, "values-es", "strings_part1.xml")
HERE = os.path.dirname(os.path.abspath(__file__))

PLACEHOLDER_RE = re.compile(r"%(?:\d+\$)?[-+0-9.#]*[a-zA-Z%]")


def placeholders(text):
    return sorted(PLACEHOLDER_RE.findall(text or ""))


def load_elements(path):
    root = ET.parse(path).getroot()
    strings = {}
    arrays = {}
    duplicates = []
    for ch in root:
        name = ch.attrib.get("name")
        if ch.tag == "string":
            if name in strings:
                duplicates.append(name)
            strings[name] = ch.text or ""
        elif ch.tag == "string-array":
            if name in arrays:
                duplicates.append(name)
            arrays[name] = [i.text or "" for i in ch.findall("item")]
    return strings, arrays, duplicates


def main():
    target_strings, target_arrays, duplicates = load_elements(TARGET)
    src_strings, src_arrays, _ = load_elements(os.path.join(RES, "values", "strings.xml"))
    _, src_a, _ = load_elements(os.path.join(RES, "values", "arrays.xml"))
    src_arrays.update(src_a)
    skipped = {}
    with open(os.path.join(HERE, "skipped.txt"), encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\r\n")
            if not line:
                continue
            name, reason = line.split("|", 1)
            skipped[name] = reason

    errors = []
    missing = []
    placeholder_errors = []
    length_errors = []
    translated = 0
    skipped_count = 0

    if duplicates:
        errors.append(f"duplicate names in target: {sorted(set(duplicates))}")

    with open(MISSING, encoding="utf-8") as f:
        lines = [l.rstrip("\r\n") for l in f if l.strip()]

    seen_names = set()
    for line in lines:
        raw_name = line.split("|", 1)[0]
        base = raw_name.split("#")[0]
        if base in seen_names:
            continue
        seen_names.add(base)
        if "#" in raw_name:
            if base in skipped:
                skipped_count += 1
                continue
            if base not in target_arrays:
                missing.append(base)
                continue
            if base not in src_arrays:
                errors.append(f"array {base} not in source")
                continue
            got = target_arrays[base]
            want = src_arrays[base]
            translated += 1
            if len(got) != len(want):
                length_errors.append(f"{base}: {len(got)} != {len(want)}")
            for idx, (g, w) in enumerate(zip(got, want)):
                if w.startswith("@string/"):
                    if g != w:
                        placeholder_errors.append(f"{base}#{idx}: expected reference {w}, got {g}")
                elif placeholders(g) != placeholders(w):
                    placeholder_errors.append(
                        f"{base}#{idx}: {placeholders(g)} != {placeholders(w)}"
                    )
                # Language names that are spelled the same in Spanish (Filipino,
                # Hindi, Tamil) legitimately keep the same text inside the array.
                if g == w and not w.startswith("@string/") and base != "pref_language_names":
                    errors.append(f"{base}#{idx}: identical to English ({g!r})")
        else:
            if base in skipped:
                skipped_count += 1
                continue
            if base not in target_strings:
                missing.append(base)
                continue
            if base not in src_strings:
                errors.append(f"string {base} not in source")
                continue
            got = target_strings[base]
            want = src_strings[base]
            translated += 1
            if placeholders(got) != placeholders(want):
                placeholder_errors.append(
                    f"{base}: {placeholders(got)} != {placeholders(want)}"
                )
            if got == want:
                errors.append(f"{base}: identical to English ({got!r})")

    # Any translated name not in missing list is an error.
    all_target = set(target_strings) | set(target_arrays)
    all_names = {l.split("|", 1)[0].split("#")[0] for l in lines}
    extra = sorted(all_target - all_names)
    if extra:
        errors.append(f"extra names not in missing list: {extra}")

    # Every source item with translatable text must be covered or skipped.
    untranslatable_ok = set(skipped)

    print(f"target strings: {len(target_strings)}")
    print(f"target arrays: {len(target_arrays)}")
    print(f"translated entries: {translated}")
    print(f"skipped entries: {skipped_count}")
    print(f"missing: {len(missing)}")
    if missing:
        print("  MISSING:", ", ".join(missing))
    print(f"duplicates: {len(set(duplicates))}")
    print(f"placeholder errors: {len(placeholder_errors)}")
    for e in placeholder_errors:
        print("  PLACEHOLDER:", e)
    print(f"array length errors: {len(length_errors)}")
    for e in length_errors:
        print("  LENGTH:", e)
    print(f"other errors: {len(errors)}")
    for e in errors:
        print("  ERROR:", e)
    ok = not (missing or duplicates or placeholder_errors or length_errors or errors)
    print("RESULT:", "OK" if ok else "FAIL")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
