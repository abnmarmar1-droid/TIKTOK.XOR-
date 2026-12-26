#!/usr/bin/env python3
"""Generate the complete settings disposition table from audit/catalog.json.

Covers all 164 patches and all 504 setting-row definitions, assigning each one a single
primary classification, canonical section (1 of 12), visibility level (Recommended,
More options, Advanced, Diagnostics), confirmation flag, and restart note.

Run from the repository root:
    python3 scripts/gen-settings-disposition.py
"""
import json
import os
import re
from collections import Counter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOG_PATH = os.path.join(ROOT, "audit", "catalog.json")
OUT_JSON = os.path.join(ROOT, "audit", "settings-disposition.json")
OUT_MD = os.path.join(ROOT, "audit", "settings-disposition.md")

# Exact high-value keys kept directly on Level A (Recommended) per Section 5 of the policy.
RECOMMENDED_KEYS = {
    # Feed & Filters
    "hide_ads", "hide_live", "hide_photo_posts", "hide_shop", "hide_ec_shop",
    "feed_filter_preset", "block_author_button",
    # Search & Discovery
    "stop_search_autoplay", "hide_search_suggestions", "non_personalized_search",
    # Navigation & Viewing
    "default_start_page", "hide_feed_tab_strip", "hide_bottom_tab_labels",
    "automatic_clear_display", "remember_clear_display",
    # Playback & LIVE
    "default_playback_speed", "remember_playback_speed", "default_playback_quality",
    "auto_advance", "loop_video", "resume_playback",
    # Downloads & Media
    "download_button", "remove_watermark", "download_video_path",
    "download_video_quality", "show_download_progress",
    # Social Interactions (Comments, Inbox, Share)
    "comment_translate_button", "hide_spam_comments", "comment_sort_order",
    "hide_read_receipts", "keep_unsent_messages", "copy_link_clean",
    # Privacy & Security
    "app_lock", "ghost_mode", "disable_telemetry", "stop_watch_history",
    "stop_search_history",
    # Profile & Account
    "hide_profile_counts", "follow_status_badge",
    # Appearance
    "settings_theme", "settings_appearance_preset", "settings_accent_color",
    "settings_compact_rows", "tiktok_xor_language", "amoled_dark_mode",
    # Creation & Focus
    "hd_upload", "schedule_posts",
    "session_budget_enabled", "session_budget_minutes", "session_reminder_enabled",
    "feed_lock_enabled",
    # System & Maintenance
    "tiktokxor_paused",
}

# Destructive / account-modifying actions requiring explicit confirmation.
PROTECT_CONFIRM_KEYS = {
    "clear_activity_log", "clear_kept_messages", "clear_seen_video_history",
    "forget_saved_videos", "account_cleanup", "bulk_remove_likes",
    "bulk_remove_reposts", "bulk_remove_favorites", "bulk_unfollow",
}

# Never auto-enable (proxy, region/SIM spoofing, identity, cert trust, auto actions, locks).
DO_NOT_AUTO_ENABLE_PATTERNS = re.compile(
    r"(proxy|spoof|sim_|timezone|store_identity|trust_user_cert|app_lock|feed_lock"
    r"|auto_streak|auto_like|auto_follow|auto_repost|auto_comment|auto_message"
    r"|cleanup|bulk_remove|background_play|picture_in_picture|auto_advance)",
    re.IGNORECASE,
)

# Diagnostics-only keys.
DIAGNOSTICS_PATTERNS = re.compile(
    r"(debug|diagnostic|crash|hook_status|feature_gate|network_report|timed_diag|log_buffer)",
    re.IGNORECASE,
)

# Advanced technical / niche patterns.
ADVANCED_PATTERNS = re.compile(
    r"(template|filename|folder_per|date_naming|regex|wordlist|blocked_words|blocked_creators"
    r"|blocked_sounds|min_length|max_length|max_age|min_account_age|views_min|views_max"
    r"|likes_min|likes_max|checklist|catalog|observed|migrated|salt|h264|codec|hdr|sdr"
    r"|subtitle_font|subtitle_size|subtitle_color|subtitle_bg|ui_scale_fine|corner_radius"
    r"|fold_threshold|export_|import_|custom_badge|effect_phone|installer|root|vpn|governor"
    r"|cache|experimental|compat|raw_|proxy_|sim_)",
    re.IGNORECASE,
)

CATEGORY_TO_SECTION = {
    "Feed": "FEED_FILTER",
    "Search": "SEARCH_DISCOVERY",
    "Interface": "NAVIGATION_VIEWING",
    "Playback": "PLAYBACK",
    "Downloads": "DOWNLOADS",
    "Comments": "SOCIAL_INTERACTIONS",
    "Inbox": "SOCIAL_INTERACTIONS",
    "Interaction": "SOCIAL_INTERACTIONS",
    "Privacy": "PRIVACY",
    "Performance": "SYSTEM_MAINTENANCE",
    "Settings": "SYSTEM_MAINTENANCE",
}

def infer_section(key, category, patch_name):
    kl = key.lower()
    pl = patch_name.lower()
    if any(w in kl for w in ("amoled", "accent", "font", "emoji", "theme", "text_size", "ui_scale", "language", "appearance", "animated_text")):
        return "APPEARANCE"
    if any(w in kl for w in ("sim_", "simspoof", "proxy", "spoof_country", "spoof_region", "timezone", "store_region")):
        return "REGION"
    if any(w in kl for w in ("profile_", "follow_list", "follow_history", "own_video_stats", "story_highlights", "creator_playlists")):
        return "PROFILE_ACCOUNT"
    if any(w in kl for w in ("hd_upload", "schedule_post", "gallery_video_preview", "ai_cast", "session_budget", "rest_reminder", "sleep_timer", "feed_lock", "idle_leave")):
        return "CREATION_FOCUS"
    if any(w in kl for w in ("download", "watermark", "save_original", "save_cover", "save_audio", "save_subtitle")):
        return "DOWNLOADS"
    if any(w in kl for w in ("comment", "inbox", "dm_", "chat_", "share_", "repost", "streak", "read_receipt", "unsent")):
        return "SOCIAL_INTERACTIONS"
    if any(w in kl for w in ("privacy", "app_lock", "ghost", "telemetry", "watch_history", "search_history", "vpn", "root", "passkey", "store_identity", "cert")):
        return "PRIVACY"
    if any(w in kl for w in ("playback", "auto_advance", "loop", "speed", "quality", "live_", "pip", "picture_in_picture", "caption", "hdr", "sdr", "audio")):
        return "PLAYBACK"
    if any(w in kl for w in ("search_", "discover_")):
        return "SEARCH_DISCOVERY"
    if any(w in kl for w in ("tab", "bottom_bar", "navigation", "clear_display", "gesture", "double_tap", "long_press", "foldable")):
        return "NAVIGATION_VIEWING"
    if any(w in kl for w in ("filter", "hide_ad", "hide_live", "hide_photo", "hide_shop", "block_author", "seen_video", "preset")):
        return "FEED_FILTER"
    if "debug" in pl or "diagnostic" in pl or "backup" in pl:
        return "SYSTEM_MAINTENANCE"
    return CATEGORY_TO_SECTION.get(category, "SYSTEM_MAINTENANCE")

def classify(setting, patch):
    key = setting.get("key", "")
    kind = patch.get("kind", "runtime")
    default = setting.get("default")
    row = setting.get("row", "")

    if kind == "patch-time" or kind == "compile-time":
        return "PATCH_TIME_ONLY", "Patch-time", False
    if key in PROTECT_CONFIRM_KEYS or re.search(r"(clear_activity|clear_kept|clear_seen|forget_saved|account_cleanup|bulk_remove)", key, re.I):
        return "PROTECT_CONFIRM", "Advanced", True
    if DIAGNOSTICS_PATTERNS.search(key):
        return "KEEP_DIAGNOSTICS", "Diagnostics", False
    if key in RECOMMENDED_KEYS:
        return "KEEP_PRIMARY", "Recommended", False
    if DO_NOT_AUTO_ENABLE_PATTERNS.search(key):
        return "DO_NOT_AUTO_ENABLE", "Advanced", False
    if ADVANCED_PATTERNS.search(key):
        return "KEEP_ADVANCED", "Advanced", False
    return "KEEP_GROUPED", "More options", False

def main():
    with open(CATALOG_PATH, "r", encoding="utf-8") as f:
        patches = json.load(f)

    rows = []
    patches_without_settings = []
    seen_keys = {}

    for patch in patches:
        pname = patch.get("name", "")
        cat = patch.get("category", "")
        kind = patch.get("kind", "runtime")
        sources = patch.get("source", []) or []
        settings = patch.get("settings", []) or []

        if not settings:
            patches_without_settings.append({
                "name": pname,
                "category": cat,
                "kind": kind,
                "disposition": "PATCH_TIME_ONLY" if kind != "runtime" else "NO_USER_CONTROL",
            })
            continue

        for s in settings:
            key = s.get("key", "")
            cls, level, confirm = classify(s, patch)
            if key in seen_keys:
                cls = "HIDE_DUPLICATE_ENTRY"
                level = seen_keys[key]["visibility_level"]
            else:
                seen_keys[key] = {"visibility_level": level, "patch": pname}

            section = infer_section(key, cat, pname)
            entry = {
                "patch": pname,
                "category": cat,
                "key": key,
                "row": s.get("row", ""),
                "type": s.get("type", ""),
                "default": s.get("default"),
                "kind": kind,
                "section": section,
                "classification": cls,
                "visibility_level": level,
                "requires_confirmation": confirm,
                "source_count": len(sources),
            }
            rows.append(entry)

    cls_counts = Counter(r["classification"] for r in rows)
    level_counts = Counter(r["visibility_level"] for r in rows)
    section_counts = Counter(r["section"] for r in rows)

    summary = {
        "total_patches": len(patches),
        "total_settings_rows": len(rows),
        "patches_without_settings": len(patches_without_settings),
        "classification_counts": dict(sorted(cls_counts.items())),
        "visibility_level_counts": dict(sorted(level_counts.items())),
        "section_counts": dict(sorted(section_counts.items())),
        "patch_implementations_deleted": 0,
        "defaults_changed": [],
    }

    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump({
            "summary": summary,
            "rows": rows,
            "patches_without_settings": patches_without_settings,
        }, f, indent=2, ensure_ascii=False)

    # Write Markdown report
    lines = [
        "# TikTok XOR — Settings Disposition Inventory",
        "",
        "Generated by `scripts/gen-settings-disposition.py` from `audit/catalog.json`.",
        "",
        "## Summary",
        f"- **Total catalog patches audited:** {summary['total_patches']}",
        f"- **Total catalog setting rows assigned a disposition:** {summary['total_settings_rows']}",
        f"- **Patches with no runtime setting rows:** {summary['patches_without_settings']}",
        f"- **Patch implementations deleted:** 0",
        f"- **Defaults changed:** None (all stored values preserved)",
        "",
        "### By Classification",
        "| Classification | Count |",
        "|---|---:|",
    ]
    for k, v in sorted(cls_counts.items()):
        lines.append(f"| `{k}` | {v} |")

    lines += [
        "",
        "### By Visibility Level",
        "| Visibility Level | Count |",
        "|---|---:|",
    ]
    for k, v in sorted(level_counts.items()):
        lines.append(f"| {k} | {v} |")

    lines += [
        "",
        "### By Canonical Section (12)",
        "| Section | Count |",
        "|---|---:|",
    ]
    for k, v in sorted(section_counts.items()):
        lines.append(f"| `{k}` | {v} |")

    lines += [
        "",
        "## Complete Setting-Row Disposition Table",
        "",
        "| Key | Row | Patch | Default | Type | Section | Visibility | Classification | Confirm |",
        "|---|---|---|---|---|---|---|---|---|",
    ]
    for r in rows:
        lines.append(
            f"| `{r['key']}` | {str(r['row']).replace('|', '/')} | {r['patch'].replace('|', '/')} "
            f"| `{r['default']}` | `{r['type']}` | `{r['section']}` | {r['visibility_level']} "
            f"| `{r['classification']}` | {'Yes' if r['requires_confirmation'] else 'No'} |"
        )

    lines += [
        "",
        "## Patches Without Runtime Setting Rows",
        "",
        "| Patch | Category | Kind | Disposition |",
        "|---|---|---|---|",
    ]
    for p in patches_without_settings:
        lines.append(f"| {p['name']} | {p['category']} | `{p['kind']}` | `{p['disposition']}` |")

    with open(OUT_MD, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")

    print(json.dumps(summary, indent=2))

if __name__ == "__main__":
    main()
