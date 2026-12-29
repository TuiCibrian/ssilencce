"""Validation for es-4-r13: values-es/strings_part4.xml against missing-03.txt."""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
MISSING = Path(r"C:/Users/geode/Documents/Repos/ssilencce-orchestra/refs/es-r13/missing-03.txt")
SOURCE = ROOT / "app/src/main/res/values/strings.xml"
TARGET = ROOT / "app/src/main/res/values-es/strings_part4.xml"

SKIPPED = {
    "ghost_pin_label": "PIN acronym is identical in Spanish",
    "oem_xiaomi": "vendor/brand name identical",
    "oem_huawei": "vendor/brand name identical",
    "oem_samsung": "vendor/brand name identical",
    "oem_oppo": "vendor/brand name identical",
    "oem_realme": "vendor/brand name identical",
    "oem_vivo": "vendor/brand name identical",
    "oem_asus": "vendor/brand name identical",
    "oem_generic": "brand name Android identical",
    "audio_focus_normal": "Normal is identical in Spanish",
    "export_format_m3u": "format name identical",
    "export_format_m3u8": "format name identical",
    "export_format_pls": "format name identical",
    "aurora_appearance_title": "Aurora Glass product look name identical",
    "ui_customizer_group_aurora": "Aurora product name identical",
    "ui_customizer_preview_artist": "ssilencce product name identical",
    "ui_customizer_color_swatch": "Color %1$s is identical in Spanish",
    "ui_customizer_percent": "%1$d%% numeric pattern identical",
    "ui_customizer_dp": "%1$d dp unit token identical",
    "repeat_options_summary": "%1$s · %2$s placeholders only identical",
    "profile_recap_page_of": "%1$d / %2$d placeholders only identical",
    "profile_recap_month_label": "%1$s %2$d placeholders only identical",
}

PLACEHOLDER = re.compile(r"%%|%(?:\d+\$)?[-,.\d]*[a-zA-Z]")


def ph(text: str):
    return sorted(PLACEHOLDER.findall(text))


def load_source():
    text = re.sub(r"^<\?xml[^>]*\?>", "", SOURCE.read_text(encoding="utf-8").strip())
    root = ET.fromstring(text)
    out = {}
    for e in root:
        if e.tag in ("string", "plurals", "string-array"):
            out[e.get("name")] = e
    return out


def load_target():
    root = ET.parse(TARGET).getroot()
    out = {}
    duplicates = []
    for e in root:
        if e.tag not in ("string", "plurals"):
            duplicates.append(f"unexpected tag {e.tag}")
            continue
        key = (e.tag, e.get("name"))
        if key in out:
            duplicates.append(str(key))
        out[key] = e
    return out, duplicates


def main():
    lines = [l for l in MISSING.read_text(encoding="utf-8").splitlines() if l]
    listed = set()
    for l in lines:
        listed.add(l.split("|", 1)[0].split("#", 1)[0])
    source = load_source()
    target, tag_errors = load_target()
    src_by_name = {n: e for n, e in source.items() if n in listed}
    tgt_names = {n for (_, n) in target}

    errors = []
    errors.extend(tag_errors)
    unknown = sorted(tgt_names - listed)
    if unknown:
        errors.append(f"not in missing-03: {unknown}")
    missing = sorted((listed - tgt_names) - set(SKIPPED))
    if missing:
        errors.append(f"missing: {missing}")
    extra_skipped = sorted(set(SKIPPED) - listed)
    if extra_skipped:
        errors.append(f"stale SKIPPED: {extra_skipped}")
    skipped_present = sorted(set(SKIPPED) & tgt_names)
    if skipped_present:
        errors.append(f"skipped names found in output: {skipped_present}")

    ph_errors = []
    identical = []
    for name in sorted(tgt_names):
        e = target[("string", name)] if ("string", name) in target else target[("plurals", name)]
        src = src_by_name[name]
        if e.tag == "string":
            en = src.text or ""
            es = e.text or ""
            if ph(en) != ph(es):
                ph_errors.append((name, ph(en), ph(es)))
            if en.count("\\n") != es.count("\\n"):
                ph_errors.append((name + " \\n", en.count("\\n"), es.count("\\n")))
            if en.count('\\"') != es.count('\\"'):
                ph_errors.append((name + ' \\"', en.count('\\"'), es.count('\\"')))
            if en == es:
                identical.append(name)
            if "'" in es:
                errors.append(f"unescaped apostrophe in {name}: {es!r}")
        else:
            items = {c.get("quantity"): (c.text or "") for c in e}
            if set(items) != {"one", "many", "other"}:
                errors.append(f"{name}: plural quantities {sorted(items)}")
                continue
            src_items = {c.get("quantity"): (c.text or "") for c in src}
            en_one, en_other = src_items.get("one", ""), src_items.get("other", "")
            if ph(en_one) != ph(items["one"]):
                ph_errors.append((name + "#one", ph(en_one), ph(items["one"])))
            if ph(en_other) != ph(items["other"]):
                ph_errors.append((name + "#other", ph(en_other), ph(items["other"])))
            if ph(en_other) != ph(items["many"]):
                ph_errors.append((name + "#many", ph(en_other), ph(items["many"])))
            if not (items["many"].endswith(items["other"].split(" ", 1)[-1])):
                errors.append(f"{name}: many/other mismatch {items['many']!r} vs {items['other']!r}")
            if " de " not in items["many"]:
                errors.append(f"{name}: many lacks 'de'")
            if items["one"] == en_one or items["other"] == en_other:
                identical.append(name)

    if identical:
        errors.append(f"identical to English: {identical}")
    if ph_errors:
        errors.append(f"placeholder errors: {ph_errors}")

    strings = sum(1 for t, _ in target if t == "string")
    plurals = sum(1 for t, _ in target if t == "plurals")
    print(f"target: {TARGET.relative_to(ROOT)}")
    print(f"missing-03 entries: {len(lines)} lines / {len(listed)} names")
    print(f"translated resources: {strings} strings + {plurals} plurals (1/1/1 items checked)")
    print(f"skipped: {len(SKIPPED)}")
    for name in sorted(SKIPPED):
        print(f"  SKIPPED {name}: {SKIPPED[name]}")
    print(f"missing: {len(missing)}")
    print(f"placeholder errors: {len(ph_errors)}")
    print(f"other errors: {len(errors) - (1 if missing else 0) - (1 if ph_errors else 0)}")
    for err in errors:
        print("ERROR:", err)
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
