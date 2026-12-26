/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.preference.Preference;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import app.morphe.extension.tiktok.settings.L10n;

/**
 * Compact horizontal quick-jump index at the top of multi-part sections
 * (Navigation & Viewing, Social Interactions, Creation & Focus, System & Maintenance).
 */
@SuppressWarnings("deprecation")
final class SectionQuickJumpPreference extends Preference {

    static final class Target {
        final String label;
        final String headingKey;

        Target(String label, String headingKey) {
            this.label = label;
            this.headingKey = headingKey;
        }
    }

    interface Listener {
        void onJumpTo(String headingKey);
    }

    private final List<Target> targets;
    private final Listener listener;

    SectionQuickJumpPreference(Context context, List<Target> targets, Listener listener) {
        super(context);
        this.targets = targets;
        this.listener = listener;
        setKey("tiktokxor_section_quick_jump");
        setPersistent(false);
        setSelectable(false);
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        Context context = getContext();
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        int side = SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP);
        scroll.setPaddingRelative(side, SettingsUi.dp(context, 4), side, SettingsUi.dp(context, 8));

        LinearLayout strip = new LinearLayout(context);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);

        for (int i = 0; i < targets.size(); i++) {
            Target target = targets.get(i);
            TextView pill = new TextView(context);
            pill.setText(L10n.t(context, target.label));
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            pill.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            pill.setTextColor(SettingsUi.textPrimary());
            pill.setGravity(Gravity.CENTER);
            pill.setMinimumHeight(SettingsUi.dp(context, 38));
            pill.setPadding(SettingsUi.dp(context, 14), SettingsUi.dp(context, 6),
                    SettingsUi.dp(context, 14), SettingsUi.dp(context, 6));
            pill.setClickable(true);
            pill.setFocusable(true);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(SettingsUi.liftedSurface());
            bg.setCornerRadius(SettingsUi.dp(context, 19));
            bg.setStroke(SettingsUi.dp(context, 1), SettingsUi.border());
            pill.setBackground(bg);
            pill.setOnClickListener(v -> listener.onJumpTo(target.headingKey));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i + 1 < targets.size()) lp.setMarginEnd(SettingsUi.dp(context, 8));
            strip.addView(pill, lp);
        }

        scroll.addView(strip, new HorizontalScrollView.LayoutParams(-2, -2));
        return scroll;
    }
}
