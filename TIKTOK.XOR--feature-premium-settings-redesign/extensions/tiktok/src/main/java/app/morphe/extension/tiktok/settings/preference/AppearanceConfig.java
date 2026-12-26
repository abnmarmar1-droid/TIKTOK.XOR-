/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.graphics.Color;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

import app.morphe.extension.tiktok.settings.Settings;

/**
 * Central Design System token resolver for the TikTok XOR settings experience.
 * Reads persisted Appearance preferences (or an active live-preview draft) and provides
 * consistent color, corner radius, surface, density, and illustration size tokens.
 */
public final class AppearanceConfig {

    public static final String SURFACE_GLASS = "glass";
    public static final String SURFACE_SOLID = "solid";
    public static final String RADIUS_COMPACT = "compact";
    public static final String RADIUS_STANDARD = "standard";
    public static final String RADIUS_ROUNDED = "rounded";
    public static final String ILLUS_COMPACT = "compact";
    public static final String ILLUS_STANDARD = "standard";
    public static final String ILLUS_LARGE = "large";

    public static final class Snapshot {
        public String presetId;
        public String themeMode;
        public String accentColor;
        public String surfaceStyle;
        public boolean glassEnabled;
        public String cornerRadius;
        public String illustrationSize;
        public boolean compactRows;
        public boolean gridLayout;

        public Snapshot copy() {
            Snapshot clone = new Snapshot();
            clone.presetId = presetId;
            clone.themeMode = themeMode;
            clone.accentColor = accentColor;
            clone.surfaceStyle = surfaceStyle;
            clone.glassEnabled = glassEnabled;
            clone.cornerRadius = cornerRadius;
            clone.illustrationSize = illustrationSize;
            clone.compactRows = compactRows;
            clone.gridLayout = gridLayout;
            return clone;
        }
    }

    private static volatile @Nullable Snapshot previewDraft;

    private AppearanceConfig() {
    }

    public static Snapshot savedSnapshot() {
        Snapshot snapshot = new Snapshot();
        snapshot.presetId = Settings.SETTINGS_APPEARANCE_PRESET.savedValue();
        snapshot.themeMode = Settings.SETTINGS_THEME.savedValue();
        snapshot.accentColor = Settings.SETTINGS_ACCENT_COLOR.savedValue();
        snapshot.surfaceStyle = Settings.SETTINGS_SURFACE_STYLE.savedValue();
        snapshot.glassEnabled = Settings.SETTINGS_GLASS_ENABLED.savedValue();
        snapshot.cornerRadius = Settings.SETTINGS_CORNER_RADIUS.savedValue();
        snapshot.illustrationSize = Settings.SETTINGS_ILLUSTRATION_SIZE.savedValue();
        snapshot.compactRows = Settings.SETTINGS_COMPACT_ROWS.savedValue();
        snapshot.gridLayout = Settings.SETTINGS_CATEGORY_GRID.savedValue()
                && !Settings.SETTINGS_AS_LIST.savedValue();
        return snapshot;
    }

    public static void setPreviewDraft(@Nullable Snapshot draft) {
        previewDraft = draft == null ? null : draft.copy();
    }

    public static @Nullable Snapshot previewDraft() {
        return previewDraft;
    }

    public static Snapshot active() {
        Snapshot draft = previewDraft;
        return draft != null ? draft : savedSnapshot();
    }

    public static void applySnapshot(Snapshot snapshot) {
        if (snapshot == null) return;
        Settings.SETTINGS_APPEARANCE_PRESET.save(snapshot.presetId);
        Settings.SETTINGS_THEME.save(snapshot.themeMode);
        Settings.SETTINGS_ACCENT_COLOR.save(snapshot.accentColor);
        Settings.SETTINGS_SURFACE_STYLE.save(snapshot.surfaceStyle);
        Settings.SETTINGS_GLASS_ENABLED.save(snapshot.glassEnabled);
        Settings.SETTINGS_CORNER_RADIUS.save(snapshot.cornerRadius);
        Settings.SETTINGS_ILLUSTRATION_SIZE.save(snapshot.illustrationSize);
        Settings.SETTINGS_COMPACT_ROWS.save(snapshot.compactRows);
        Settings.SETTINGS_CATEGORY_GRID.save(snapshot.gridLayout);
        Settings.SETTINGS_AS_LIST.save(false);
        previewDraft = null;
    }

    public static void resetToDefaults() {
        Settings.SETTINGS_APPEARANCE_PRESET.resetToDefault();
        Settings.SETTINGS_THEME.resetToDefault();
        Settings.SETTINGS_ACCENT_COLOR.resetToDefault();
        Settings.SETTINGS_SURFACE_STYLE.resetToDefault();
        Settings.SETTINGS_GLASS_ENABLED.resetToDefault();
        Settings.SETTINGS_CORNER_RADIUS.resetToDefault();
        Settings.SETTINGS_ILLUSTRATION_SIZE.resetToDefault();
        Settings.SETTINGS_COMPACT_ROWS.resetToDefault();
        Settings.SETTINGS_CATEGORY_GRID.resetToDefault();
        Settings.SETTINGS_AS_LIST.resetToDefault();
        previewDraft = null;
    }

    public static AppearancePresets.Preset preset() {
        return AppearancePresets.byId(active().presetId);
    }

    public static boolean isGlass() {
        Snapshot s = active();
        return s.glassEnabled && !SURFACE_SOLID.equals(s.surfaceStyle);
    }

    public static int cardRadiusDp() {
        String scale = active().cornerRadius;
        if (RADIUS_COMPACT.equals(scale)) return 14;
        if (RADIUS_ROUNDED.equals(scale)) return 28;
        return 22;
    }

    public static int tileRadiusDp() {
        String scale = active().cornerRadius;
        if (RADIUS_COMPACT.equals(scale)) return 16;
        if (RADIUS_ROUNDED.equals(scale)) return 30;
        return 24;
    }

    public static int illustrationDp() {
        String size = active().illustrationSize;
        if (ILLUS_COMPACT.equals(size)) return 36;
        if (ILLUS_LARGE.equals(size)) return 52;
        return 44;
    }

    public static @ColorInt int background(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkBackground : p.lightBackground;
    }

    public static @ColorInt int surface(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkSurface : p.lightSurface;
    }

    public static @ColorInt int liftedSurface(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkSurfaceLifted : p.lightSurfaceLifted;
    }

    public static @ColorInt int border(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkBorder : p.lightBorder;
    }

    public static @ColorInt int divider(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkDivider : p.lightDivider;
    }

    public static @ColorInt int textPrimary(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkTextPrimary : p.lightTextPrimary;
    }

    public static @ColorInt int textSecondary(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkTextSecondary : p.lightTextSecondary;
    }

    public static @ColorInt int heading(boolean dark) {
        AppearancePresets.Preset p = preset();
        return dark ? p.darkHeading : p.lightHeading;
    }

    public static @ColorInt int accent(boolean dark) {
        String override = active().accentColor;
        @ColorInt int custom = resolveAccentOverride(override, dark);
        if (custom != 0) return custom;
        AppearancePresets.Preset p = preset();
        return dark ? p.darkAccent : p.lightAccent;
    }

    public static @ColorInt int resolveAccentOverride(String key, boolean dark) {
        if (key == null || key.isEmpty() || "preset".equals(key)) return 0;
        switch (key) {
            case "coral": return dark ? Color.rgb(255, 107, 53) : Color.rgb(214, 0, 42);
            case "violet": return dark ? Color.rgb(167, 139, 250) : Color.rgb(109, 40, 217);
            case "cyan": return dark ? Color.rgb(56, 189, 248) : Color.rgb(2, 132, 199);
            case "emerald": return dark ? Color.rgb(52, 211, 153) : Color.rgb(5, 150, 105);
            case "blue": return dark ? Color.rgb(96, 165, 250) : Color.rgb(37, 99, 235);
            case "amber": return dark ? Color.rgb(251, 191, 36) : Color.rgb(180, 83, 9);
            case "pink": return dark ? Color.rgb(244, 114, 182) : Color.rgb(190, 24, 93);
            default:
                if (key.startsWith("#")) {
                    try {
                        return Color.parseColor(key);
                    } catch (IllegalArgumentException ignored) { }
                }
                return 0;
        }
    }
}
