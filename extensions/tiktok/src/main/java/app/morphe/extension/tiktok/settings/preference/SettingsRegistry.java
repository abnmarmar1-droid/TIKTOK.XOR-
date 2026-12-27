/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import androidx.annotation.Nullable;

import app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.Section;

/**
 * Central ownership and backward-compatibility registry mapping every legacy section ID,
 * route key, and subsection to one of the 12 canonical sections.
 */
final class SettingsRegistry {

    static final String SUB_TABS_NAVIGATION = "sub_navigation_tabs";
    static final String SUB_VIEWING_INTERFACE = "sub_navigation_viewing";
    static final String SUB_DISPLAY_LAYOUT = "sub_navigation_layout";

    static final String SUB_COMMENTS = "sub_social_comments";
    static final String SUB_INBOX = "sub_social_inbox";
    static final String SUB_SHARING = "sub_social_sharing";

    static final String SUB_CREATION_POSTING = "sub_creation_posting";
    static final String SUB_SCREEN_TIME = "sub_creation_screen_time";

    static final String SUB_APP_DEVICE = "sub_system_app_device";
    static final String SUB_PERFORMANCE = "sub_system_performance";
    static final String SUB_DIAGNOSTICS = "sub_system_diagnostics";
    static final String SUB_BACKUP = "sub_system_backup";

    private SettingsRegistry() {
    }

    /** Resolves any canonical or legacy Section name (or section_* key) to its canonical Section. */
    static @Nullable Section resolveSection(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String name = raw.startsWith("section_") ? raw.substring("section_".length()) : raw;
        name = name.toUpperCase(java.util.Locale.ROOT);
        switch (name) {
            case "FEED_FILTER":
                return Section.FEED_FILTER;
            case "SEARCH_DISCOVERY":
                return Section.SEARCH_DISCOVERY;
            case "NAVIGATION_VIEWING":
            case "FEED_NAVIGATION":
            case "VIEWING_INTERFACE":
            case "INTERFACE":
                return Section.NAVIGATION_VIEWING;
            case "PLAYBACK":
                return Section.PLAYBACK;
            case "DOWNLOADS":
                return Section.DOWNLOADS;
            case "SOCIAL_INTERACTIONS":
            case "COMMENTS":
            case "INBOX":
            case "SHARE":
                return Section.SOCIAL_INTERACTIONS;
            case "PRIVACY":
                return Section.PRIVACY;
            case "PROFILE_ACCOUNT":
                return Section.PROFILE_ACCOUNT;
            case "APPEARANCE":
            case "COLORS_LANGUAGE":
            case "LOOK":
                return Section.APPEARANCE;
            case "CREATION_FOCUS":
            case "POSTING":
            case "SCREEN_TIME":
                return Section.CREATION_FOCUS;
            case "BACKUP":
                return Section.BACKUP;
            case "SYSTEM_MAINTENANCE":
                return Section.SYSTEM_MAINTENANCE;
            // Technical, maintenance, diagnostics, and region/SIM-spoofing routes are removed
            // from normal user navigation and fall back safely to the home page (never empty).
            case "REGION":
            case "APP_DEVICE":
            case "BEHAVIOR":
            case "DIAGNOSTICS":
            default:
                return null;
        }
    }

    /** Returns the subsection heading key to scroll to when opening a legacy section name, or null. */
    static @Nullable String legacySubsectionKey(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String name = raw.startsWith("section_") ? raw.substring("section_".length()) : raw;
        name = name.toUpperCase(java.util.Locale.ROOT);
        switch (name) {
            case "FEED_NAVIGATION": return SUB_TABS_NAVIGATION;
            case "VIEWING_INTERFACE":
            case "INTERFACE": return SUB_VIEWING_INTERFACE;
            case "COMMENTS": return SUB_COMMENTS;
            case "INBOX": return SUB_INBOX;
            case "SHARE": return SUB_SHARING;
            case "POSTING": return SUB_CREATION_POSTING;
            case "SCREEN_TIME": return SUB_SCREEN_TIME;
            case "APP_DEVICE":
            case "BEHAVIOR": return SUB_APP_DEVICE;
            case "DIAGNOSTICS": return SUB_DIAGNOSTICS;
            case "BACKUP": return SUB_BACKUP;
            default: return null;
        }
    }

    static String canonicalSectionKey(Section section) {
        Section canonical = resolveSection(section.name());
        if (canonical == null) canonical = section;
        return "section_" + canonical.name().toLowerCase(java.util.Locale.ROOT);
    }
}
