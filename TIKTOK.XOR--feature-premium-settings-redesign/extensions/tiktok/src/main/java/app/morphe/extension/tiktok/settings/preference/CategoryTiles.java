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
    /** A consistent squircle keeps the icons distinct without making every tile a circle. */
    public static final int RADIUS_DP = 15;
    /** The tile at the start of a category's page, the size of the main page's logo. */
    public static final int HERO_TILE_DP = SettingsHeader.LOGO_DP;
    public static final int HERO_INSET_DP = 10;
    public static final int HERO_RADIUS_DP = 18;

    /** Soft translucent jewel-blue/cyan/violet/coral palette matching the Liquid Glass video. */
    public static final int INDIGO = 0xFF818CF8;
    public static final int PURPLE = 0xFFC084FC;
    public static final int GREEN = 0xFF34D399;
    public static final int CYAN = 0xFF38BDF8;
    public static final int TEAL = 0xFF2DD4BF;
    public static final int PINK = 0xFFFB7185;
    public static final int RED = 0xFFFF6B6B;
    public static final int ORANGE = 0xFFFBBF24;
    public static final int GREY = 0xFFA8C7FA;

    // A distinct accent for every settings destination, grouped into five related color families.
    public static final int FILTER = 0xFF4294D8;
    public static final int DISCOVERY = 0xFF4A9FDB;
    public static final int NAVIGATION = 0xFF438FBF;
    public static final int VIEWING = 0xFF4B9DB4;
    public static final int PLAYER = 0xFF6377D8;
    public static final int DOWNLOAD = 0xFF2EAA9B;
    public static final int COMMENT = 0xFF32A98A;
    public static final int INBOX = 0xFF318FAE;
    public static final int SHARING = 0xFF3A9F9A;
    public static final int PRIVACY = 0xFF7279D9;
    public static final int PROFILE = 0xFF826DD0;
    public static final int CONNECTIVITY = 0xFF5D82CE;
    public static final int COLORS = 0xFF9969C8;
    public static final int POSTING = 0xFFAC68B5;
    public static final int SCREEN_TIME = 0xFFBE6D9C;
    public static final int DEVICE = 0xFF4B9A89;
    public static final int DIAGNOSTICS = 0xFF3EA77D;
    public static final int ARCHIVE = 0xFF588D9D;

    private CategoryTiles() {
    }

    /** The tile colour [preference] wears, or 0 for a row that keeps its line icon. */
    static int color(android.preference.Preference preference) {
        // The view switch is a row about the screen, in the grey every Hush package gives it.
        if (preference instanceof SettingsViewTogglePreference) return GREY;
        return preference instanceof SettingsMenuPreference
                ? ((SettingsMenuPreference) preference).tileColor() : 0;
    }

    /** A translucent frosted Liquid Glass bubble with [radiusDp] corners. */
    public static Drawable tile(Context context, int color, int radiusDp) {
        return LiquidGlass.iconBubble(context, color, Math.max(radiusDp, 18));
    }

    /** A row's tile. */
    public static Drawable tile(Context context, int color) {
        return tile(context, color, RADIUS_DP);
    }
}
