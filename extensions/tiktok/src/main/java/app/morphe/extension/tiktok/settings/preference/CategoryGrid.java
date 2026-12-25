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

import app.morphe.extension.tiktok.settings.L10n;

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

    /** Group names and their real category rows, in the same order as list mode. */
    interface Groups {
        List<GroupTiles> groups();
    }

    static final class GroupTiles {
        final String title;
        final List<SettingsMenuPreference> tiles;
        GroupTiles(String title, List<SettingsMenuPreference> tiles) {
            this.title = title;
            this.tiles = tiles;
        }
    }

    private final Groups source;

    CategoryGrid(Context context, Groups source) {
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
        int gap = SettingsUi.dp(context, 8);
        int side = SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP);
        grid.setPaddingRelative(side, SettingsUi.dp(context, 8), side, SettingsUi.dp(context, 8));

        int widthDp = context.getResources().getConfiguration().screenWidthDp;
        int columns = widthDp >= 600 ? 3 : widthDp >= 360 ? 2 : 1;
        for (GroupTiles group : source.groups()) {
            if (group.tiles.isEmpty()) continue;
            TextView heading = new TextView(context);
            heading.setText(L10n.t(context, group.title));
            heading.setTextColor(SettingsUi.textSecondary());
            heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            heading.setPaddingRelative(SettingsUi.dp(context, 12), SettingsUi.dp(context, 14),
                    SettingsUi.dp(context, 12), SettingsUi.dp(context, 3));
            SettingsUi.markHeading(heading);
            grid.addView(heading, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            List<SettingsMenuPreference> tiles = new ArrayList<>(group.tiles);
            for (int start = 0; start < tiles.size(); start += columns) {
                int remaining = tiles.size() - start;
                if (columns > 1 && remaining == 1 && tiles.size() > 1) {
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
        boolean isAppearance = "section_appearance".equals(category.getKey());
        float radius = AppearanceConfig.tileRadiusDp();
        tile.setBackground(isAppearance
                ? LiquidGlass.lensPill(context, radius, dark)
                : LiquidGlass.frostedInteractive(context, radius));

        TikTokPreferenceFragment.Section resolved = SettingsRegistry.resolveSection(category.getKey());
        ImageView glyph = new ImageView(context);
        glyph.setImageDrawable(SectionIllustrations.create(context, SectionIllustrations.forSection(resolved)));
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = SettingsUi.dp(context, Math.max(36, AppearanceConfig.illustrationDp() - 4));
        tile.addView(glyph, new LinearLayout.LayoutParams(size, size));

        TextView title = new TextView(context);
        title.setId(android.R.id.title);
        title.setText(category.getTitle());
        title.setTextColor(textColors(dark));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setDuplicateParentStateEnabled(true);
        title.setSingleLine(false);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView summary = summary(context, category, dark, Gravity.START);
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(title, new LinearLayout.LayoutParams(-1, -2));
        labels.addView(summary, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams labelsRoom = new LinearLayout.LayoutParams(0, -2, 1f);
        labelsRoom.setMarginStart(SettingsUi.dp(context, 12));
        tile.addView(labels, labelsRoom);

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
        tile.setMinimumHeight(SettingsUi.dp(context, 150));
        tile.setClickable(true);
        tile.setFocusable(true);
        boolean isAppearance = "section_appearance".equals(category.getKey());
        float radius = AppearanceConfig.tileRadiusDp();
        tile.setBackground(isAppearance
                ? LiquidGlass.lensPill(context, radius, dark)
                : LiquidGlass.frostedInteractive(context, radius));

        TikTokPreferenceFragment.Section resolved = SettingsRegistry.resolveSection(category.getKey());
        ImageView glyph = new ImageView(context);
        glyph.setImageDrawable(SectionIllustrations.create(context, SectionIllustrations.forSection(resolved)));
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setDuplicateParentStateEnabled(true);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = SettingsUi.dp(context, AppearanceConfig.illustrationDp());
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

        TextView description = summary(context, category, dark, Gravity.CENTER);
        LinearLayout.LayoutParams summaryRoom = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryRoom.topMargin = SettingsUi.dp(context, 5);
        tile.addView(description, summaryRoom);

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
                CharSequence summary = category.getSummary();
                CharSequence fallback = TextUtils.isEmpty(summary) ? category.getTitle()
                        : category.getTitle() + ". " + summary;
                info.setContentDescription(TextUtils.isEmpty(said) ? fallback : said);
            }
        });
    }

    private static TextView summary(Context context, SettingsMenuPreference category, boolean dark, int gravity) {
        TextView summary = new TextView(context);
        summary.setText(category.getSummary());
        summary.setTextColor(dark ? 0xFFB8C0D4 : 0xFF596273);
        summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        summary.setGravity(gravity);
        summary.setMaxLines(1);
        summary.setEllipsize(TextUtils.TruncateAt.END);
        summary.setDuplicateParentStateEnabled(true);
        return summary;
    }

    /** Varies the glass lens silhouette by function while keeping its radius on the tile scale. */
    private static float bubbleRadius(SettingsMenuPreference.Icon icon) {
        switch (icon) {
            case SEARCH_DISCOVERY: case PLAYBACK: case PROFILE_ACCOUNT: case REGION:
            case SCREEN_TIME: case DIAGNOSTICS: return 20f;
            case INBOX: case BACKUP: case FILTER: case APP_DEVICE: return 7f;
            case COMMENTS: case POSTING: case PRIVACY: return 13f;
            case SHARE: case VIEWING_INTERFACE: return 17f;
            default: return CategoryTiles.RADIUS_DP;
        }
    }
}
