/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 *
 * The grid follows HushGram's CategoryGrid (SysAdminDoc/HushGram, from SysAdminDoc/Hushfacebook),
 * the shared settings look of the Hush packages.
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.preference.Preference;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The categories as 3D glossy white-pearl metallic keycaps inside a smoked-glass dock rail.
 * Pressing or focusing a tile flips it into smoked translucent dark glass with bright white
 * icon/text and a glowing white indicator pill underneath.
 */
@SuppressWarnings("deprecation")
final class CategoryGrid extends Preference {
    static final String KEY = "tiktokxor_category_grid";
    /** Marks a tile's view, so a test can find it. */
    static final String TILE_TAG = "tiktokxor_category_tile";

    private static final int KEYCAP_INK_IDLE = 0xFF1A1D24;
    private static final int KEYCAP_INK_ACTIVE = 0xFFFFFFFF;
    private static final int INDICATOR_IDLE = 0x451A1D24;
    private static final int INDICATOR_ACTIVE = 0xFFFFFFFF;

    /** The categories' rows, each standing for its tile: its title, glyph, color and tap. */
    interface Tiles {
        List<SettingsMenuPreference> tiles();
    }

    private final Tiles source;

    CategoryGrid(Context context, Tiles source) {
        super(context);
        this.source = source;
        setKey(KEY);
        setPersistent(false);
        setSelectable(false);
    }

    /** Draws the tiles again: a title, a new-row dot or the look changed. */
    void refresh() {
        notifyChanged();
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        LinearLayout grid = new LinearLayout(getContext());
        grid.setOrientation(LinearLayout.VERTICAL);
        return grid;
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        LinearLayout grid = (LinearLayout) view;
        grid.removeAllViews();
        Context context = grid.getContext();
        List<SettingsMenuPreference> tiles = new ArrayList<>(source.tiles());
        int side = SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP);
        int dockGap = SettingsUi.dp(context, 10);
        int dockPad = SettingsUi.dp(context, 7);
        int tileGap = SettingsUi.dp(context, 4);
        grid.setPaddingRelative(side, SettingsUi.dp(context, 6), side, SettingsUi.dp(context, 6));

        int columns = context.getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2;
        for (int start = 0; start < tiles.size(); start += columns) {
            LinearLayout dock = new LinearLayout(context);
            dock.setOrientation(LinearLayout.HORIZONTAL);
            dock.setBackground(LiquidGlass.dockRail(context, 24));
            dock.setPadding(dockPad, dockPad, dockPad, dockPad);

            LinearLayout.LayoutParams dockParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dockParams.bottomMargin = dockGap;

            int remaining = tiles.size() - start;
            if (remaining == 1 && tiles.size() > 1) {
                LinearLayout.LayoutParams fullRoom = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                dock.addView(wideTile(context, tiles.get(start)), fullRoom);
                grid.addView(dock, dockParams);
                break;
            }
            for (int column = 0; column < columns; column++) {
                int at = start + column;
                LinearLayout.LayoutParams room = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                room.setMargins(tileGap, 0, tileGap, 0);
                dock.addView(at < tiles.size() ? tile(context, tiles.get(at)) : new View(context), room);
            }
            grid.addView(dock, dockParams);
        }
    }

    private static ColorStateList keycapInkColors() {
        return new ColorStateList(
                new int[][]{
                        {android.R.attr.state_pressed},
                        {android.R.attr.state_focused},
                        {android.R.attr.state_selected},
                        {}
                },
                new int[]{
                        KEYCAP_INK_ACTIVE,
                        KEYCAP_INK_ACTIVE,
                        KEYCAP_INK_ACTIVE,
                        KEYCAP_INK_IDLE
                });
    }

    private static View indicatorPill(Context context) {
        View pill = new View(context);
        float r = SettingsUi.dp(context, 2);
        GradientDrawable idle = new GradientDrawable();
        idle.setColor(INDICATOR_IDLE);
        idle.setCornerRadius(r);
        GradientDrawable active = new GradientDrawable();
        active.setColor(INDICATOR_ACTIVE);
        active.setCornerRadius(r);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, active);
        states.addState(new int[]{android.R.attr.state_focused}, active);
        states.addState(new int[]{android.R.attr.state_selected}, active);
        states.addState(new int[]{}, idle);
        pill.setBackground(states);
        pill.setDuplicateParentStateEnabled(true);
        pill.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return pill;
    }

    private View wideTile(Context context, SettingsMenuPreference category) {
        LinearLayout tile = new LinearLayout(context);
        tile.setTag(TILE_TAG);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(SettingsUi.dp(context, 18), SettingsUi.dp(context, 14),
                SettingsUi.dp(context, 18), SettingsUi.dp(context, 10));
        tile.setMinimumHeight(SettingsUi.dp(context, 86));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setBackground(LiquidGlass.keycapStateDrawable(context, 18));

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setDuplicateParentStateEnabled(true);

        ColorStateList ink = keycapInkColors();

        ImageView glyph = new ImageView(context);
        glyph.setImageDrawable(SettingsMenuPreference.lineIconDrawable(context, category.menuIcon()));
        glyph.setImageTintList(ink);
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = SettingsUi.dp(context, 28);
        row.addView(glyph, new LinearLayout.LayoutParams(size, size));

        TextView title = new TextView(context);
        title.setId(android.R.id.title);
        title.setText(category.getTitle());
        title.setTextColor(ink);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setDuplicateParentStateEnabled(true);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleRoom = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleRoom.setMarginStart(SettingsUi.dp(context, 10));
        row.addView(title, titleRoom);

        tile.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams pillRoom = new LinearLayout.LayoutParams(
                SettingsUi.dp(context, 20), SettingsUi.dp(context, 3));
        pillRoom.topMargin = SettingsUi.dp(context, 10);
        tile.addView(indicatorPill(context), pillRoom);

        NewSettingDots.paint(tile, category, SettingsUi.ACCENT);
        bindClickAndA11y(tile, title, category);
        return tile;
    }

    private View tile(Context context, SettingsMenuPreference category) {
        LinearLayout tile = new LinearLayout(context);
        tile.setTag(TILE_TAG);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(SettingsUi.dp(context, 12), SettingsUi.dp(context, 16),
                SettingsUi.dp(context, 12), SettingsUi.dp(context, 11));
        tile.setMinimumHeight(SettingsUi.dp(context, 106));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setBackground(LiquidGlass.keycapStateDrawable(context, 18));

        ColorStateList ink = keycapInkColors();

        ImageView glyph = new ImageView(context);
        glyph.setImageDrawable(SettingsMenuPreference.lineIconDrawable(context, category.menuIcon()));
        glyph.setImageTintList(ink);
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = SettingsUi.dp(context, 30);
        tile.addView(glyph, new LinearLayout.LayoutParams(size, size));

        TextView title = new TextView(context);
        title.setId(android.R.id.title);
        title.setText(category.getTitle());
        title.setTextColor(ink);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setGravity(Gravity.CENTER);
        title.setDuplicateParentStateEnabled(true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleRoom = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleRoom.topMargin = SettingsUi.dp(context, 10);
        tile.addView(title, titleRoom);

        LinearLayout.LayoutParams pillRoom = new LinearLayout.LayoutParams(
                SettingsUi.dp(context, 18), SettingsUi.dp(context, 3));
        pillRoom.topMargin = SettingsUi.dp(context, 9);
        tile.addView(indicatorPill(context), pillRoom);

        NewSettingDots.paint(tile, category, SettingsUi.ACCENT);
        bindClickAndA11y(tile, title, category);
        return tile;
    }

    private static void bindClickAndA11y(View tile, TextView title, SettingsMenuPreference category) {
        tile.setOnClickListener(tapped -> {
            OnPreferenceClickListener open = category.getOnPreferenceClickListener();
            if (open != null) open.onPreferenceClick(category);
        });
        tile.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Button.class.getName());
                CharSequence said = title.getContentDescription();
                info.setContentDescription(TextUtils.isEmpty(said) ? category.getTitle() : said);
            }
        });
    }
}
