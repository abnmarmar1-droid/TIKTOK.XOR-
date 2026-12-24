/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 *
 * The tile sizes and colours follow HushGram's CategoryTiles (SysAdminDoc/HushGram), the shared
 * settings look of the Hush packages.
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

/**
 * The coloured tiles the main page's rows lead with: a rounded square per category with the row's
 * glyph in white over it. A category page's large tile is the same colour, and the rows on that
 * page tint their line icons with it. The glyph says nothing the title doesn't, so a screen reader
 * skips the tile.
 */
public final class CategoryTiles {
    /** A row's tile, and how far its glyph sits in from the tile's edge. */
    public static final int TILE_DP = 36;
    public static final int GLYPH_INSET_DP = 8;
    public static final int RADIUS_DP = 11;
    /** The tile at the start of a category's page, the size of the main page's logo. */
    public static final int HERO_TILE_DP = SettingsHeader.LOGO_DP;
    public static final int HERO_INSET_DP = 10;
    public static final int HERO_RADIUS_DP = 14;

    /** Subtle metallic glass icon tones matching the smoked-glass & pearl dock aesthetic. */
    public static final int INDIGO = 0xFF6B7280;
    public static final int PURPLE = 0xFF71717A;
    public static final int GREEN = 0xFF52525B;
    public static final int CYAN = 0xFF64748B;
    public static final int TEAL = 0xFF475569;
    public static final int PINK = 0xFF78716C;
    public static final int RED = 0xFFFF6B35;
    public static final int ORANGE = 0xFF6B7280;
    public static final int GREY = 0xFF64748B;

    private CategoryTiles() {
    }

    /** The tile colour [preference] wears, or 0 for a row that keeps its line icon. */
    static int color(android.preference.Preference preference) {
        // The view switch is a row about the screen, in the grey every Hush package gives it.
        if (preference instanceof SettingsViewTogglePreference) return GREY;
        return preference instanceof SettingsMenuPreference
                ? ((SettingsMenuPreference) preference).tileColor() : 0;
    }

    /** A 3D glossy frosted glass squircle of [color] with [radiusDp] corners. */
    public static Drawable tile(Context context, int color, int radiusDp) {
        return LiquidGlass.glassSquircle(context, color, radiusDp);
    }

    /** A row's tile. */
    public static Drawable tile(Context context, int color) {
        return tile(context, color, RADIUS_DP);
    }
}
