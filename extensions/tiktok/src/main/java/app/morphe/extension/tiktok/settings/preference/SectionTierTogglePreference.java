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
import android.widget.LinearLayout;
import android.widget.TextView;

import app.morphe.extension.tiktok.settings.L10n;

/**
 * Compact expandable toggle row representing a collapsed visibility tier
 * ("More options" or "Advanced") inside a settings section.
 * Displays the count of contained controls and highlights active non-default options.
 */
@SuppressWarnings("deprecation")
final class SectionTierTogglePreference extends Preference {
    private final SettingsVisibilityPolicy.Tier tier;
    private final int totalCount;
    private final int activeCount;
    private boolean expanded;
    private final Runnable onToggle;

    SectionTierTogglePreference(Context context, SettingsVisibilityPolicy.Tier tier,
                                int totalCount, int activeCount, boolean expanded, Runnable onToggle) {
        super(context);
        this.tier = tier;
        this.totalCount = totalCount;
        this.activeCount = activeCount;
        this.expanded = expanded;
        this.onToggle = onToggle;
        setKey("tier_toggle_" + tier.name().toLowerCase(java.util.Locale.ROOT));
        setPersistent(false);
        setSelectable(true);
        setOnPreferenceClickListener(p -> {
            this.expanded = !this.expanded;
            notifyChanged();
            if (this.onToggle != null) this.onToggle.run();
            return true;
        });
    }

    SettingsVisibilityPolicy.Tier tier() {
        return tier;
    }

    boolean isExpanded() {
        return expanded;
    }

    void setExpanded(boolean expanded) {
        if (this.expanded == expanded) return;
        this.expanded = expanded;
        notifyChanged();
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(SettingsUi.dp(context, 48));
        int padH = SettingsUi.dp(context, 16);
        int padV = SettingsUi.dp(context, 10);
        row.setPaddingRelative(padH, padV, padH, padV);

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(context);
        title.setId(android.R.id.title);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        labels.addView(title);

        TextView summary = new TextView(context);
        summary.setId(android.R.id.summary);
        summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        labels.addView(summary);

        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView chevron = new TextView(context);
        chevron.setTag("tier_chevron");
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        chevron.setGravity(Gravity.CENTER);
        row.addView(chevron, new LinearLayout.LayoutParams(SettingsUi.dp(context, 28), SettingsUi.dp(context, 28)));
        return row;
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        Context context = view.getContext();
        boolean dark = SettingsUi.isDarkMode();

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(dark ? 0x22FFFFFF : 0x100F172A);
        bg.setCornerRadius(SettingsUi.dp(context, 14));
        bg.setStroke(SettingsUi.dp(context, 1), SettingsUi.border());
        view.setBackground(bg);

        TextView title = view.findViewById(android.R.id.title);
        if (title != null) {
            title.setText(L10n.t(context, tier.label));
            title.setTextColor(SettingsUi.textPrimary());
        }
        TextView summary = view.findViewById(android.R.id.summary);
        if (summary != null) {
            String desc = activeCount > 0
                    ? L10n.f(context, "%1$d options · %2$d active", totalCount, activeCount)
                    : L10n.f(context, "%1$d options", totalCount);
            summary.setText(desc);
            summary.setTextColor(activeCount > 0 ? SettingsUi.accent() : SettingsUi.textSecondary());
        }
        TextView chevron = view.findViewWithTag("tier_chevron");
        if (chevron != null) {
            chevron.setText(expanded ? "▲" : "▼");
            chevron.setTextColor(SettingsUi.textSecondary());
        }
    }
}
