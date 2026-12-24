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
import android.graphics.Typeface;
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
 * Airy translucent Liquid Glass category capsules floating directly over the soft ambient
 * backdrop — matching the iOS 26 / music mini-player & glass nav bar style.
 */
@SuppressWarnings("deprecation")
final class CategoryGrid extends Preference {
    static final String KEY = "tiktokxor_category_grid";
    /** Marks a tile's view, so a test can find it. */
    static final String TILE_TAG = "tiktokxor_category_tile";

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
        int gap = SettingsUi.dp(context, 8);
        int side = SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP);
        grid.setPaddingRelative(side, SettingsUi.dp(context, 8), side, SettingsUi.dp(context, 8));

        int columns = context.getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2;
        for (int start = 0; start < tiles.size(); start += columns) {
            int remaining = tiles.size() - start;
            if (remaining == 1 && tiles.size() > 1) {
                LinearLayout.LayoutParams fullRoom = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                fullRoom.setMargins(gap, gap, gap, gap);
                grid.addView(wideTile(context, tiles.get(start)), fullRoom);
                break;
            }
            LinearLayout line = new LinearLayout(context);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int column = 0; column < columns; column++) {
                int at = start + column;
                LinearLayout.LayoutParams room = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                room.setMargins(gap, gap, gap, gap);
                line.addView(at < tiles.size() ? tile(context, tiles.get(at)) : new View(context), room);
            }
            grid.addView(line, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static ColorStateList iconColors(boolean dark) {
        int idle = dark ? 0xFFF4F7FF : 0xFF1A1F2C;
        int active = dark ? LiquidGlass.LENS_BLUE_DARK : LiquidGlass.LENS_BLUE_LIGHT;
        return new ColorStateList(
                new int[][]{
                        {android.R.attr.state_pressed},
                        {android.R.attr.state_focused},
                        {android.R.attr.state_selected},
                        {}
                },
                new int[]{active, active, active, idle});
    }

    private static ColorStateList textColors(boolean dark) {
        int idle = dark ? 0xFFEFF3FF : 0xFF141824;
        int active = dark ? 0xFFFFFFFF : 0xFF0F172A;
        return new ColorStateList(
                new int[][]{
                        {android.R.attr.state_pressed},
                        {android.R.attr.state_focused},
                        {android.R.attr.state_selected},
                        {}
                },
                new int[]{active, active, active, idle});
    }

    private View wideTile(Context context, SettingsMenuPreference category) {
        boolean dark = SettingsUi.isDarkMode();
        LinearLayout tile = new LinearLayout(context);
        tile.setTag(TILE_TAG);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(SettingsUi.dp(context, 18), SettingsUi.dp(context, 14),
                SettingsUi.dp(context, 18), SettingsUi.dp(context, 14));
        tile.setMinimumHeight(SettingsUi.dp(context, 64));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setBackground(LiquidGlass.frostedInteractive(context, 24));

        int bubbleColor = category.pageColor() != 0 ? category.pageColor() : LiquidGlass.LENS_BLUE_DARK;
        ImageView glyph = new ImageView(context);
        glyph.setImageDrawable(SettingsMenuPreference.lineIconDrawable(context, category.menuIcon()));
        glyph.setImageTintList(iconColors(dark));
        int inset = SettingsUi.dp(context, 8);
        glyph.setPadding(inset, inset, inset, inset);
        glyph.setBackground(LiquidGlass.iconBubble(context, bubbleColor, CategoryTiles.RADIUS_DP));
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = SettingsUi.dp(context, 36);
        tile.addView(glyph, new LinearLayout.LayoutParams(size, size));

        TextView title = new TextView(context);
        title.setId(android.R.id.title);
        title.setText(category.getTitle());
        title.setTextColor(textColors(dark));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setDuplicateParentStateEnabled(true);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleRoom = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleRoom.setMarginStart(SettingsUi.dp(context, 12));
        tile.addView(title, titleRoom);

        NewSettingDots.paint(tile, category, SettingsUi.accent());
        bindClickAndA11y(tile, title, category);
        return tile;
    }

    private View tile(Context context, SettingsMenuPreference category) {
        boolean dark = SettingsUi.isDarkMode();
        LinearLayout tile = new LinearLayout(context);
        tile.setTag(TILE_TAG);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(SettingsUi.dp(context, 12), SettingsUi.dp(context, 16),
                SettingsUi.dp(context, 12), SettingsUi.dp(context, 14));
        tile.setMinimumHeight(SettingsUi.dp(context, 106));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setBackground(LiquidGlass.frostedInteractive(context, 26));

        int bubbleColor = category.pageColor() != 0 ? category.pageColor() : LiquidGlass.LENS_BLUE_DARK;
        ImageView glyph = new ImageView(context);
        glyph.setImageDrawable(SettingsMenuPreference.lineIconDrawable(context, category.menuIcon()));
        glyph.setImageTintList(iconColors(dark));
        int inset = SettingsUi.dp(context, 9);
        glyph.setPadding(inset, inset, inset, inset);
        glyph.setBackground(LiquidGlass.iconBubble(context, bubbleColor, CategoryTiles.RADIUS_DP));
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = SettingsUi.dp(context, 40);
        tile.addView(glyph, new LinearLayout.LayoutParams(size, size));

        TextView title = new TextView(context);
        title.setId(android.R.id.title);
        title.setText(category.getTitle());
        title.setTextColor(textColors(dark));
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

        NewSettingDots.paint(tile, category, SettingsUi.accent());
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
