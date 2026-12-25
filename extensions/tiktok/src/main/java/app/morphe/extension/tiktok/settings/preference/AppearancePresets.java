/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.graphics.Color;

import androidx.annotation.ColorInt;

/**
 * Curated Appearance presets for the TikTok XOR settings Design System.
 * Every dark and light token pair is tuned for WCAG AA/AAA text contrast.
 */
public final class AppearancePresets {

    public static final class Preset {
        public final String id;
        public final String label;
        public final String subtitle;
        public final String defaultTheme;
        public final boolean defaultGlass;

        public final @ColorInt int darkBackground;
        public final @ColorInt int darkSurface;
        public final @ColorInt int darkSurfaceLifted;
        public final @ColorInt int darkBorder;
        public final @ColorInt int darkDivider;
        public final @ColorInt int darkTextPrimary;
        public final @ColorInt int darkTextSecondary;
        public final @ColorInt int darkAccent;
        public final @ColorInt int darkHeading;

        public final @ColorInt int lightBackground;
        public final @ColorInt int lightSurface;
        public final @ColorInt int lightSurfaceLifted;
        public final @ColorInt int lightBorder;
        public final @ColorInt int lightDivider;
        public final @ColorInt int lightTextPrimary;
        public final @ColorInt int lightTextSecondary;
        public final @ColorInt int lightAccent;
        public final @ColorInt int lightHeading;

        public final @ColorInt int meshPrimary;
        public final @ColorInt int meshSecondary;
        public final @ColorInt int meshTertiary;

        Preset(String id, String label, String subtitle, String defaultTheme, boolean defaultGlass,
               @ColorInt int darkBackground, @ColorInt int darkSurface, @ColorInt int darkSurfaceLifted,
               @ColorInt int darkBorder, @ColorInt int darkDivider,
               @ColorInt int darkTextPrimary, @ColorInt int darkTextSecondary,
               @ColorInt int darkAccent, @ColorInt int darkHeading,
               @ColorInt int lightBackground, @ColorInt int lightSurface, @ColorInt int lightSurfaceLifted,
               @ColorInt int lightBorder, @ColorInt int lightDivider,
               @ColorInt int lightTextPrimary, @ColorInt int lightTextSecondary,
               @ColorInt int lightAccent, @ColorInt int lightHeading,
               @ColorInt int meshPrimary, @ColorInt int meshSecondary, @ColorInt int meshTertiary) {
            this.id = id;
            this.label = label;
            this.subtitle = subtitle;
            this.defaultTheme = defaultTheme;
            this.defaultGlass = defaultGlass;
            this.darkBackground = darkBackground;
            this.darkSurface = darkSurface;
            this.darkSurfaceLifted = darkSurfaceLifted;
            this.darkBorder = darkBorder;
            this.darkDivider = darkDivider;
            this.darkTextPrimary = darkTextPrimary;
            this.darkTextSecondary = darkTextSecondary;
            this.darkAccent = darkAccent;
            this.darkHeading = darkHeading;
            this.lightBackground = lightBackground;
            this.lightSurface = lightSurface;
            this.lightSurfaceLifted = lightSurfaceLifted;
            this.lightBorder = lightBorder;
            this.lightDivider = lightDivider;
            this.lightTextPrimary = lightTextPrimary;
            this.lightTextSecondary = lightTextSecondary;
            this.lightAccent = lightAccent;
            this.lightHeading = lightHeading;
            this.meshPrimary = meshPrimary;
            this.meshSecondary = meshSecondary;
            this.meshTertiary = meshTertiary;
        }
    }

    public static final Preset OBSIDIAN_GLASS = new Preset(
            "obsidian_glass",
            "Obsidian Glass",
            "Charcoal obsidian with frosted glass highlights",
            "tiktok",
            true,
            Color.rgb(12, 16, 28),
            Color.rgb(34, 37, 45),
            Color.rgb(46, 50, 60),
            Color.rgb(74, 80, 94),
            Color.rgb(54, 58, 70),
            Color.rgb(248, 249, 252),
            Color.rgb(178, 184, 198),
            Color.rgb(255, 107, 53),
            Color.rgb(236, 240, 248),
            Color.rgb(235, 239, 250),
            Color.rgb(248, 249, 252),
            Color.rgb(255, 255, 255),
            Color.rgb(204, 209, 218),
            Color.rgb(216, 220, 228),
            Color.rgb(22, 22, 28),
            Color.rgb(64, 64, 74),
            Color.rgb(214, 0, 42),
            Color.rgb(5, 93, 90),
            0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899
    );

    public static final Preset MIDNIGHT_VIOLET = new Preset(
            "midnight_violet",
            "Midnight Violet",
            "Deep indigo night with soft violet glass",
            "dark",
            true,
            Color.rgb(15, 11, 30),
            Color.rgb(29, 23, 51),
            Color.rgb(41, 34, 70),
            Color.rgb(86, 75, 128),
            Color.rgb(56, 48, 88),
            Color.rgb(245, 243, 255),
            Color.rgb(196, 187, 230),
            Color.rgb(167, 139, 250),
            Color.rgb(221, 214, 254),
            Color.rgb(243, 240, 252),
            Color.rgb(251, 249, 255),
            Color.rgb(255, 255, 255),
            Color.rgb(206, 198, 230),
            Color.rgb(221, 214, 240),
            Color.rgb(24, 19, 44),
            Color.rgb(72, 62, 104),
            Color.rgb(109, 40, 217),
            Color.rgb(76, 29, 149),
            0xFF8B5CF6, 0xFF6366F1, 0xFFD946EF
    );

    public static final Preset ARCTIC_CYAN = new Preset(
            "arctic_cyan",
            "Arctic Cyan",
            "Cool slate surfaces with crisp cyan accents",
            "dark",
            true,
            Color.rgb(8, 20, 30),
            Color.rgb(18, 37, 54),
            Color.rgb(28, 52, 74),
            Color.rgb(66, 101, 130),
            Color.rgb(42, 68, 92),
            Color.rgb(240, 249, 255),
            Color.rgb(176, 204, 224),
            Color.rgb(56, 189, 248),
            Color.rgb(186, 230, 253),
            Color.rgb(236, 245, 252),
            Color.rgb(249, 252, 255),
            Color.rgb(255, 255, 255),
            Color.rgb(192, 212, 228),
            Color.rgb(212, 226, 238),
            Color.rgb(15, 29, 44),
            Color.rgb(58, 78, 96),
            Color.rgb(2, 132, 199),
            Color.rgb(7, 89, 133),
            0xFF0EA5E9, 0xFF38BDF8, 0xFF2DD4BF
    );

    public static final Preset EMERALD_NIGHT = new Preset(
            "emerald_night",
            "Emerald Night",
            "Dark forest slate with emerald highlights",
            "dark",
            true,
            Color.rgb(8, 23, 18),
            Color.rgb(17, 40, 32),
            Color.rgb(26, 56, 46),
            Color.rgb(62, 106, 90),
            Color.rgb(40, 72, 60),
            Color.rgb(236, 253, 245),
            Color.rgb(174, 212, 196),
            Color.rgb(52, 211, 153),
            Color.rgb(167, 243, 208),
            Color.rgb(238, 249, 244),
            Color.rgb(249, 253, 251),
            Color.rgb(255, 255, 255),
            Color.rgb(194, 218, 206),
            Color.rgb(214, 232, 222),
            Color.rgb(14, 34, 26),
            Color.rgb(54, 78, 68),
            Color.rgb(5, 150, 105),
            Color.rgb(6, 95, 70),
            0xFF10B981, 0xFF34D399, 0xFF0D9488
    );

    public static final Preset PEARL_LIGHT = new Preset(
            "pearl_light",
            "Pearl Light",
            "Clean pearl surfaces with royal blue clarity",
            "light",
            false,
            Color.rgb(14, 18, 30),
            Color.rgb(30, 36, 52),
            Color.rgb(42, 49, 68),
            Color.rgb(78, 86, 108),
            Color.rgb(54, 62, 82),
            Color.rgb(248, 250, 252),
            Color.rgb(186, 196, 214),
            Color.rgb(96, 165, 250),
            Color.rgb(226, 232, 240),
            Color.rgb(241, 244, 251),
            Color.rgb(255, 255, 255),
            Color.rgb(255, 255, 255),
            Color.rgb(203, 213, 225),
            Color.rgb(226, 232, 240),
            Color.rgb(15, 23, 42),
            Color.rgb(64, 74, 92),
            Color.rgb(37, 99, 235),
            Color.rgb(30, 64, 175),
            0xFF2563EB, 0xFF60A5FA, 0xFF818CF8
    );

    public static final Preset[] ALL = {
            OBSIDIAN_GLASS, MIDNIGHT_VIOLET, ARCTIC_CYAN, EMERALD_NIGHT, PEARL_LIGHT
    };

    private AppearancePresets() {
    }

    public static Preset byId(String id) {
        if (id != null) {
            for (Preset preset : ALL) {
                if (preset.id.equals(id)) return preset;
            }
        }
        return OBSIDIAN_GLASS;
    }
}
