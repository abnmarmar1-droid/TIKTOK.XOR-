/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import app.morphe.extension.shared.settings.Setting;

/**
 * Central visibility-tier and safe-default policy for TikTok XOR settings.
 * Implements the three-tier simplification model (Recommended / More options / Advanced)
 * plus Diagnostics, without deleting any patch or changing stored user values.
 */
public final class SettingsVisibilityPolicy {

    public enum Tier {
        RECOMMENDED("Recommended"),
        MORE_OPTIONS("More options"),
        ADVANCED("Advanced"),
        DIAGNOSTICS("Diagnostics");

        public final String label;

        Tier(String label) {
            this.label = label;
        }
    }

    /** High-value controls shown immediately on Level A (Recommended). */
    public static final Set<String> RECOMMENDED_KEYS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            // Feed & Filters
            "hide_ads", "hide_live", "hide_photo_posts", "hide_shop", "hide_ec_shop",
            "feed_filter_preset", "block_author_button",
            // Search & Discovery
            "stop_search_autoplay", "hide_search_suggestions", "non_personalized_search",
            // Navigation & Viewing
            "default_start_page", "hide_feed_tab_strip", "hide_bottom_tab_labels",
            "automatic_clear_display", "remember_clear_display",
            // Playback & LIVE
            "default_playback_speed", "remember_playback_speed", "default_playback_quality",
            "auto_advance", "loop_video", "resume_playback",
            // Downloads & Media
            "download_button", "remove_watermark", "download_video_path",
            "download_video_quality", "show_download_progress",
            // Social Interactions
            "comment_translate_button", "hide_spam_comments", "comment_sort_order",
            "hide_read_receipts", "keep_unsent_messages", "copy_link_clean",
            // Privacy & Security
            "app_lock", "ghost_mode", "disable_telemetry", "stop_watch_history",
            "stop_search_history",
            // Profile & Account
            "hide_profile_counts", "follow_status_badge",
            // Appearance
            "settings_theme", "settings_appearance_preset", "settings_accent_color",
            "settings_compact_rows", "tiktok_xor_language", "amoled_dark_mode",
            "settings_surface_style", "settings_glass_enabled", "settings_corner_radius",
            "settings_illustration_size", "settings_category_grid",
            // Creation & Focus
            "hd_upload", "schedule_posts",
            "session_budget_enabled", "session_budget_minutes", "session_reminder_enabled",
            "feed_lock_enabled",
            // System & Maintenance
            "tiktokxor_paused"
    )));

    /** Destructive or account-data-modifying actions requiring explicit confirmation. */
    public static final Set<String> PROTECT_CONFIRM_KEYS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "clear_activity_log", "clear_kept_messages", "clear_seen_video_history",
            "forget_saved_videos", "account_cleanup", "bulk_remove_likes",
            "bulk_remove_reposts", "bulk_remove_favorites", "bulk_unfollow"
    )));

    private SettingsVisibilityPolicy() {
    }

    /** Returns the canonical visibility tier for a given preference key. */
    public static Tier tierOf(@Nullable String key) {
        if (key == null || key.isEmpty()) return Tier.MORE_OPTIONS;
        if (RECOMMENDED_KEYS.contains(key)) return Tier.RECOMMENDED;
        String k = key.toLowerCase(Locale.ROOT);
        if (isDiagnostics(k)) return Tier.DIAGNOSTICS;
        if (requiresConfirmation(key) || isNeverAutoEnable(key) || isAdvanced(k)) {
            return Tier.ADVANCED;
        }
        return Tier.MORE_OPTIONS;
    }

    /** Whether a setting modifies/clears user data and must require explicit confirmation. */
    public static boolean requiresConfirmation(@Nullable String key) {
        if (key == null || key.isEmpty()) return false;
        if (PROTECT_CONFIRM_KEYS.contains(key)) return true;
        String k = key.toLowerCase(Locale.ROOT);
        return k.contains("clear_activity") || k.contains("clear_kept")
                || k.contains("clear_seen") || k.contains("forget_saved")
                || k.contains("account_cleanup") || k.contains("bulk_remove");
    }

    /** Whether a setting is high-risk or sensitive and must never be auto-enabled by a preset. */
    public static boolean isNeverAutoEnable(@Nullable String key) {
        if (key == null || key.isEmpty()) return false;
        String k = key.toLowerCase(Locale.ROOT);
        return k.contains("proxy") || k.contains("spoof") || k.contains("sim_")
                || k.contains("timezone") || k.contains("store_identity")
                || k.contains("trust_user_cert") || k.contains("app_lock")
                || k.contains("feed_lock") || k.contains("auto_streak")
                || k.contains("auto_like") || k.contains("auto_follow")
                || k.contains("auto_repost") || k.contains("auto_comment")
                || k.contains("auto_message") || k.contains("cleanup")
                || k.contains("bulk_remove") || k.contains("background_play")
                || k.contains("picture_in_picture") || k.contains("auto_advance");
    }

    private static boolean isDiagnostics(String k) {
        return k.contains("debug") || k.contains("diagnostic") || k.contains("crash")
                || k.contains("hook_status") || k.contains("feature_gate")
                || k.contains("network_report") || k.contains("timed_diag")
                || k.contains("log_buffer");
    }

    private static boolean isAdvanced(String k) {
        return k.contains("template") || k.contains("filename") || k.contains("folder_per")
                || k.contains("date_naming") || k.contains("regex") || k.contains("wordlist")
                || k.contains("blocked_words") || k.contains("blocked_creators")
                || k.contains("blocked_sounds") || k.contains("min_length")
                || k.contains("max_length") || k.contains("max_age")
                || k.contains("min_account_age") || k.contains("views_min")
                || k.contains("views_max") || k.contains("likes_min")
                || k.contains("likes_max") || k.contains("checklist")
                || k.contains("catalog") || k.contains("observed")
                || k.contains("migrated") || k.contains("salt")
                || k.contains("h264") || k.contains("codec")
                || k.contains("hdr") || k.contains("sdr")
                || k.contains("subtitle_font") || k.contains("subtitle_size")
                || k.contains("subtitle_color") || k.contains("subtitle_bg")
                || k.contains("ui_scale_fine") || k.contains("corner_radius")
                || k.contains("fold_threshold") || k.contains("export_")
                || k.contains("import_") || k.contains("custom_badge")
                || k.contains("effect_phone") || k.contains("installer")
                || k.contains("root") || k.contains("vpn")
                || k.contains("governor") || k.contains("cache")
                || k.contains("experimental") || k.contains("compat")
                || k.contains("raw_");
    }

    /** Returns true when a stored setting currently differs from its default value. */
    public static boolean isNonDefault(@Nullable String key) {
        if (key == null || key.isEmpty()) return false;
        Setting<?> setting = Setting.getSettingFromPath(key);
        if (setting == null) return false;
        return !Objects.equals(setting.savedValue(), setting.defaultValue);
    }

    /** Human-readable search path combining section name and visibility tier. */
    public static String searchPath(String sectionTitle, @Nullable String key) {
        Tier tier = tierOf(key);
        if (tier == Tier.RECOMMENDED) return sectionTitle;
        return sectionTitle + " → " + tier.label;
    }
}
