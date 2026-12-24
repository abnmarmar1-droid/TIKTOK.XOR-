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

    /** Harmonious jewel-tone palette for modern glass-tinted category badges. */
    public static final int INDIGO = 0xFF818CF8;
    public static final int PURPLE = 0xFFC084FC;
    public static final int GREEN = 0xFF34D399;
    public static final int CYAN = 0xFF38BDF8;
    public static final int TEAL = 0xFF2DD4BF;
    public static final int PINK = 0xFFFB7185;
    public static final int RED = 0xFFF87171;
    public static final int ORANGE = 0xFFFBBF24;
    public static final int GREY = 0xFF94A3B8;

    private CategoryTiles() {
    }

    /** The tile colour [preference] wears, or 0 for a row that keeps its line icon. */
    static int color(android.preference.Preference preference) {
        // The view switch is a row about the screen, in the grey every Hush package gives it.
        if (preference instanceof SettingsViewTogglePreference) return GREY;
        return preference instanceof SettingsMenuPreference
                ? ((SettingsMenuPreference) preference).tileColor() : 0;
    }

    /** A modern translucent tinted glass squircle of [color] with [radiusDp] corners. */
    public static Drawable tile(Context context, int color, int radiusDp) {
        float density = context.getResources().getDisplayMetrics().density;
        GradientDrawable tile = new GradientDrawable();
        tile.setColor((color & 0x00FFFFFF) | 0x26000000);
        tile.setStroke(Math.max(1, Math.round(density)), (color & 0x00FFFFFF) | 0x55000000);
        tile.setCornerRadius(radiusDp * density);
        return tile;
    }

    /** A row's tile. */
    public static Drawable tile(Context context, int color) {
        return tile(context, color, RADIUS_DP);
    }
}
