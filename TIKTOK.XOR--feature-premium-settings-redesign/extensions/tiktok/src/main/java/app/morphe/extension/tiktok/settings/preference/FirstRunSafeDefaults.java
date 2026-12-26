/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import app.morphe.extension.tiktok.settings.Settings;

/**
 * Applies a minimal, explicitly safe, one-time allowlist of local UI defaults on a fresh install.
 *
 * <p>Never overwrites existing saved user preferences, never runs again after its versioned
 * marker is saved, and never enables any account, privacy, network, region, SIM, device-identity,
 * certificate, lock, background-playback, PiP, auto-advance, or logging setting.
 */
final class FirstRunSafeDefaults {

    private FirstRunSafeDefaults() {
    }

    static boolean applyIfNeeded() {
        if (Settings.SETTINGS_SIMPLIFICATION_DEFAULTS_V1_APPLIED.savedValue()) {
            return false;
        }
        // Only apply the tiny local visual allowlist; never touch any behavioral or privacy key.
        // Note: if the user had already saved a custom theme or layout, keep it untouched.
        if (!Settings.SETTINGS_THEME.isSetToDefault()
                || !Settings.SETTINGS_CATEGORY_GRID.isSetToDefault()
                || !Settings.SETTINGS_AS_LIST.isSetToDefault()) {
            Settings.SETTINGS_SIMPLIFICATION_DEFAULTS_V1_APPLIED.save(true);
            return false;
        }
        Settings.SETTINGS_CATEGORY_GRID.save(true);
        Settings.SETTINGS_GLASS_ENABLED.save(true);
        Settings.SETTINGS_SIMPLIFICATION_DEFAULTS_V1_APPLIED.save(true);
        return true;
    }
}
