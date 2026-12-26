/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 *
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.preference.Preference;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.morphe.extension.tiktok.settings.L10n;

/** A compact entry to the searchable settings index without opening the keyboard on home. */
@SuppressWarnings("deprecation")
public final class SettingsSearchEntryPreference extends Preference {
    public static final String KEY = "tiktokxor_search_entry";
    public static final String ROW_TAG = "tiktokxor_search_entry_row";

    public SettingsSearchEntryPreference(Context context, OnPreferenceClickListener listener) {
        super(context);
        setKey(KEY);
        setPersistent(false);
        setTitle(L10n.t(context, "Search settings"));
        setOnPreferenceClickListener(listener);
        setOrder(-800);
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setTag(ROW_TAG);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(SettingsUi.dp(context, 54));
        boolean dark = SettingsUi.isDarkMode();
        // Translucent floating Liquid Glass search capsule.
        row.setBackground(new android.graphics.drawable.InsetDrawable(
                LiquidGlass.frostedInteractive(context, 27),
                SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP), SettingsUi.dp(context, 4),
                SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP), SettingsUi.dp(context, 6)));
        row.setPaddingRelative(SettingsUi.dp(context, 34), SettingsUi.dp(context, 10),
                SettingsUi.dp(context, 34), SettingsUi.dp(context, 10));
        SettingsUi.markAsButton(row);

        ImageView icon = new ImageView(context);
        icon.setImageDrawable(SettingsMenuPreference.lineIconDrawable(context, SettingsMenuPreference.Icon.SEARCH));
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(
                dark ? LiquidGlass.LENS_BLUE_DARK : LiquidGlass.LENS_BLUE_LIGHT));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(icon, new LinearLayout.LayoutParams(SettingsUi.dp(context, 22), SettingsUi.dp(context, 22)));
        TextView title = SettingsUi.text(context, getTitle().toString(), 15,
                dark ? 0xFFE6ECFA : 0xFF334155, 0);
        title.setId(android.R.id.title);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1);
        labelParams.setMarginStart(SettingsUi.dp(context, 14));
        row.addView(title, labelParams);
        return row;
    }
}
