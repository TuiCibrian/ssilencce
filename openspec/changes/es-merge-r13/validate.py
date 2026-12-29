"""Validate app/src/main/res/values-es/strings.xml (run from the repo/worktree root)."""
import hashlib
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")
ES = os.path.join(RES, "values-es", "strings.xml")
BASE = os.path.join(RES, "values", "strings.xml")
ARRAYS = os.path.join(RES, "values", "arrays.xml")
rES_FILE = os.path.join(RES, "values-es-rES", "strings.xml")
rUS_FILE = os.path.join(RES, "values-es-rUS", "strings.xml")


def text(el):
    return "".join(el.itertext())


def placeholders(s):
    return sorted(re.findall(r"%(\d+\$)?[sdfxXoeg]|%%", s))


def sha256(path):
    return hashlib.sha256(open(path, "rb").read()).hexdigest()


errors = []
base_root = ET.parse(BASE).getroot()
arr_root = ET.parse(ARRAYS).getroot()
es_root = ET.parse(ES).getroot()
base = {e.get("name"): e for e in base_root}
arr = {e.get("name"): e for e in arr_root}
es = {e.get("name"): e for e in es_root}
rES = {e.get("name") for e in ET.parse(rES_FILE).getroot()}
rUS = {e.get("name") for e in ET.parse(rUS_FILE).getroot()}

if len(es) != len(es_root):
    errors.append("duplicate resource names in values-es")

for name, el in es.items():
    if el.get("translatable") == "false":
        errors.append(f"translatable=false copied into values-es: {name}")
    src = base.get(name)
    if src is None:
        src = arr.get(name)
    if src is None:
        errors.append(f"resource not in base: {name}")
        continue
    if el.tag != src.tag:
        errors.append(f"tag mismatch: {name}")
    if el.tag == "plurals":
        quantities = [q.get("quantity") for q in el]
        if sorted(quantities) != ["many", "one", "other"]:
            errors.append(f"plural quantities {name}: {quantities}")
        for q in el:
            if q.get("quantity") == "many" and q.text != next(
                (o.text for o in el if o.get("quantity") == "other"), None
            ) and " de " not in (q.text or ""):
                # many may equal other when no 'de' is needed; both are allowed.
                pass
    elif el.tag == "string-array":
        if len(list(el)) != len(list(src)):
            errors.append(f"array length {name}: {len(list(el))} != {len(list(src))}")
    else:
        if placeholders(text(src)) != placeholders(text(el)):
            errors.append(f"placeholder mismatch {name}")
        if text(src).strip() == text(el).strip():
            errors.append(f"identical text {name}")

raw = open(ES, encoding="utf-8").read()
for m in re.finditer(r'<string name="([^"]+)"[^>]*>(.*?)</string>', raw, re.S):
    name, inner = m.group(1), m.group(2)
    if "'" in re.sub(r"\\.", "", inner):
        errors.append(f"unescaped apostrophe {name}")

# values-es resources must follow base resource order (strings.xml then arrays.xml).
order = [e.get("name") for e in base_root] + [e.get("name") for e in arr_root]
idx = {n: i for i, n in enumerate(order)}
names = [e.get("name") for e in es_root]
for a, b in zip(names, names[1:]):
    if idx.get(b, -1) < idx.get(a, -1):
        errors.append(f"out of order: {a} -> {b}")
        break

uncovered = [n for n in order if n not in es and n not in rES and n not in rUS]
known_skips = {
    # translatable="false"
    "grid_size_1", "grid_size_2", "grid_size_3", "grid_size_4",
    "grid_size_5", "grid_size_6", "grid_size_7", "grid_size_8",
    # arrays: @string references only / technical values / codes
    "pref_audio_focus_entries", "pref_decoder_mode_entries", "pref_backup_frequency_entries",
    "pref_appbar_mode_entries", "pref_song_video_display_mode_entries", "pref_notification_style_entries",
    "pref_notification_background_entries", "pref_song_title_mode_entries", "pref_hide_website_info_entries",
    "pref_tab_titles_mode_entries", "widget_small_layout_style_entries", "pref_shuffle_behavior_entries",
    "pref_repeat_song_end_entries", "pref_repeat_queue_end_entries", "pref_album_shuffle_mode_entries",
    "pref_artist_shuffle_mode_entries", "pref_shuffle_album_song_order_entries",
    "pref_shuffle_artist_song_order_entries", "pref_shuffle_path_song_order_entries",
    "pref_previous_button_entries", "pref_seek_controls_min_duration_entries", "queue_next_mode_entries",
    "pref_queue_same_source_entries", "pref_image_size_entries", "pref_recursive_folder_action_entries",
    "pref_album_merge_field_entries", "pref_tag_split_separator_entries", "pref_play_on_startup_entries",
    "pref_lyrics_file_format_entries", "pref_playlists_cutoff_entries", "pref_update_mode_titles",
    "pref_lock_screen_wallpaper_entries",
    "pref_audio_focus_values", "pref_decoder_mode_values", "pref_backup_frequency_values",
    "pref_appbar_mode_values", "pref_song_video_display_mode_values", "pref_notification_style_values",
    "pref_notification_background_values", "pref_song_title_mode_values", "pref_hide_website_info_values",
    "pref_tab_titles_mode_values", "widget_small_layout_style_values", "pref_shuffle_behavior_values",
    "pref_repeat_song_end_values", "pref_repeat_queue_end_values", "pref_album_shuffle_mode_values",
    "pref_artist_shuffle_mode_values", "pref_shuffle_album_song_order_values",
    "pref_shuffle_artist_song_order_values", "pref_shuffle_path_song_order_values",
    "pref_previous_button_values", "pref_seek_controls_min_duration_values", "queue_next_mode_values",
    "pref_queue_same_source_values", "pref_image_size_values", "pref_recursive_folder_action_values",
    "pref_album_merge_field_values", "pref_tag_split_separator_values", "pref_tag_split_separator_default_values",
    "pref_play_on_startup_values", "pref_lyrics_file_format_values", "pref_playlists_cutoff_values",
    "pref_update_mode_values", "pref_lock_screen_wallpaper_values", "pref_language_codes",
    # symbol/format-only and identical technical/product strings
    "notification_upcoming_item", "batch_tag_editor_field_status", "batch_tag_editor_skipped_line",
    "replay_gain_scan_failure_detail", "folder_tree_counts", "ab_repeat_active_range", "edit_lines_count",
    "edit_recent_meta", "profile_recap_month_label", "profile_recap_page_of", "repeat_options_summary",
    "ui_customizer_percent", "ui_customizer_dp", "ui_customizer_color_swatch", "background_color_swatch",
    "tags_play_all_source", "tags_row_description", "tempo_step_decrease_symbol",
    "tempo_step_increase_symbol", "tempo_speed_suffix", "lyrics_sync_adjust_earlier",
    "lyrics_sync_adjust_later", "lyrics_sync_preview_none", "lyrics_sync_speed_050", "lyrics_sync_speed_075",
    "lyrics_sync_speed_100", "edit_format_story", "edit_format_portrait", "edit_format_square",
    "edit_format_size", "folder_breadcrumb_separator", "image_crop_aspect_square",
    "image_crop_aspect_4_5", "image_crop_aspect_16_9", "screencast_display_resolution",
    "downloads_duration_plus", "downloads_duration_minus", "background_color_hex_hint", "seek_to_hint",
    "crossfade_seconds", "headset_click_delay_value", "song_info_kbps", "audio_cutter_format_m4a",
    "audio_cutter_format_mp3", "audio_cutter_format_ogg", "edit_export_gif", "edit_template_karaoke",
    "edit_tool_audio", "screencast_instrumental", "downloads_lyrics_instrumental", "reverb_experimental",
    "audio_focus_normal", "aurora_appearance_title", "ui_customizer_preview_artist",
    "ui_customizer_group_aurora", "quick_access_tempo_title", "ghost_pin_label", "ai_lyrics_preset_groq",
    "ai_lyrics_preset_openai", "export_format_m3u", "export_format_m3u8", "export_format_pls",
    "oem_xiaomi", "oem_huawei", "oem_samsung", "oem_oppo", "oem_realme", "oem_vivo", "oem_asus",
    "oem_generic", "edit_export_video", "edit_export_instagram", "downloads_video_tag",
}
unexpected = sorted(set(uncovered) - known_skips)
missing_skip_list = sorted(known_skips - set(uncovered))

print(f"values-es resources: {len(es_root)} "
      f"(strings {sum(1 for e in es_root if e.tag == 'string')}, "
      f"plurals {sum(1 for e in es_root if e.tag == 'plurals')}, "
      f"arrays {sum(1 for e in es_root if e.tag == 'string-array')})")
print(f"base resources: {len(order)}; covered by values-es + regional: {len(order) - len(uncovered)}; "
      f"uncovered justified skips: {len(uncovered)}")
print(f"regional hashes: es-rES {sha256(rES_FILE)}; es-rUS {sha256(rUS_FILE)}")
if unexpected:
    errors.append(f"unexpected uncovered names: {unexpected}")
if missing_skip_list:
    errors.append(f"known skip names no longer uncovered: {missing_skip_list}")
if errors:
    print("ERRORS:")
    for e in errors:
        print("  -", e)
    sys.exit(1)
print("RESULT: OK")
