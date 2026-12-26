/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.preference.Preference;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.morphe.extension.tiktok.settings.L10n;

/**
 * Live interactive preview card at the top of the Appearance page.
 * Renders a miniature settings surface using the uncommitted draft tokens so the user sees
 * every preset, accent, surface, corner radius, and density choice before tapping Apply.
 */
@SuppressWarnings("deprecation")
final class AppearancePreviewPreference extends Preference {
    static final String KEY = "tiktokxor_appearance_preview";

    private AppearanceConfig.Snapshot draft;

    AppearancePreviewPreference(Context context, AppearanceConfig.Snapshot draft) {
        super(context);
        this.draft = draft;
        setKey(KEY);
        setPersistent(false);
        setSelectable(false);
    }

    void updateDraft(AppearanceConfig.Snapshot draft) {
        this.draft = draft;
        notifyChanged();
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        LinearLayout container = new LinearLayout(getContext());
        container.setOrientation(LinearLayout.VERTICAL);
        return container;
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        LinearLayout container = (LinearLayout) view;
        container.removeAllViews();
        Context context = container.getContext();
        int side = SettingsUi.dp(context, ScreenColors.CARD_SIDE_DP);
        container.setPaddingRelative(side, SettingsUi.dp(context, 8), side, SettingsUi.dp(context, 10));

        // Temporarily evaluate tokens under the draft snapshot.
        AppearanceConfig.Snapshot previous = AppearanceConfig.previewDraft();
        AppearanceConfig.setPreviewDraft(draft);
        try {
            boolean dark = "dark".equals(draft.themeMode)
                    || (!"light".equals(draft.themeMode) && SettingsUi.isDarkContext(context));
            int bg = AppearanceConfig.background(dark);
            int surface = AppearanceConfig.surface(dark);
            int border = AppearanceConfig.border(dark);
            int textPrimary = AppearanceConfig.textPrimary(dark);
            int textSecondary = AppearanceConfig.textSecondary(dark);
            int accent = AppearanceConfig.accent(dark);
            int cardRadius = SettingsUi.dp(context, AppearanceConfig.cardRadiusDp());
            boolean glass = AppearanceConfig.isGlass();

            LinearLayout stage = new LinearLayout(context);
            stage.setOrientation(LinearLayout.VERTICAL);
            stage.setPadding(SettingsUi.dp(context, 14), SettingsUi.dp(context, 14),
                    SettingsUi.dp(context, 14), SettingsUi.dp(context, 14));
            GradientDrawable stageBg = new GradientDrawable();
            stageBg.setColor(bg);
            stageBg.setCornerRadius(cardRadius);
            stageBg.setStroke(SettingsUi.dp(context, 1), border);
            stage.setBackground(stageBg);

            // Top preview label + preset badge
            LinearLayout topRow = new LinearLayout(context);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView badge = new TextView(context);
            badge.setText(L10n.t(context, "Live preview"));
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            badge.setTextColor(dark ? Color.BLACK : Color.WHITE);
            badge.setPadding(SettingsUi.dp(context, 8), SettingsUi.dp(context, 3),
                    SettingsUi.dp(context, 8), SettingsUi.dp(context, 3));
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(accent);
            badgeBg.setCornerRadius(SettingsUi.dp(context, 10));
            badge.setBackground(badgeBg);
            topRow.addView(badge, new LinearLayout.LayoutParams(-2, -2));

            TextView presetName = new TextView(context);
            presetName.setText(L10n.t(context, AppearancePresets.byId(draft.presetId).label));
            presetName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            presetName.setTextColor(textSecondary);
            presetName.setGravity(Gravity.END);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, -2, 1f);
            topRow.addView(presetName, nameLp);
            stage.addView(topRow, new LinearLayout.LayoutParams(-1, -2));

            // Sample card showing illustration + title + switch pill
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int padV = SettingsUi.dp(context, draft.compactRows ? 8 : 12);
            card.setPadding(SettingsUi.dp(context, 12), padV,
                    SettingsUi.dp(context, 12), padV);
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(glass ? ((surface & 0x00FFFFFF) | (dark ? 0xB8000000 : 0xD8000000)) : surface);
            cardBg.setCornerRadius(SettingsUi.dp(context, Math.max(10, AppearanceConfig.cardRadiusDp() - 4)));
            cardBg.setStroke(SettingsUi.dp(context, 1), glass
                    ? ((Color.WHITE & 0x00FFFFFF) | (dark ? 0x33000000 : 0x88000000))
                    : border);
            card.setBackground(cardBg);

            int illusDp = AppearanceConfig.illustrationDp();
            ImageView illus = new ImageView(context);
            illus.setImageDrawable(SectionIllustrations.create(context, SectionIllustrations.Kind.APPEARANCE));
            illus.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(illus, new LinearLayout.LayoutParams(
                    SettingsUi.dp(context, illusDp), SettingsUi.dp(context, illusDp)));

            LinearLayout labels = new LinearLayout(context);
            labels.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(context);
            title.setText(L10n.t(context, "Appearance"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            title.setTextColor(textPrimary);
            labels.addView(title);

            TextView sub = new TextView(context);
            sub.setText(L10n.t(context, draft.gridLayout ? "Grid view" : "List view")
                    + " · "
                    + L10n.t(context, glass ? "Liquid Glass" : "Solid"));
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setTextColor(textSecondary);
            labels.addView(sub);

            LinearLayout.LayoutParams labelsLp = new LinearLayout.LayoutParams(0, -2, 1f);
            labelsLp.setMarginStart(SettingsUi.dp(context, 10));
            labelsLp.setMarginEnd(SettingsUi.dp(context, 8));
            card.addView(labels, labelsLp);

            // Sample active pill
            View pill = new View(context);
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setColor(accent);
            pillBg.setCornerRadius(SettingsUi.dp(context, 12));
            pill.setBackground(pillBg);
            card.addView(pill, new LinearLayout.LayoutParams(
                    SettingsUi.dp(context, 36), SettingsUi.dp(context, 20)));

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = SettingsUi.dp(context, 10);
            stage.addView(card, cardLp);

            container.addView(stage, new LinearLayout.LayoutParams(-1, -2));
        } finally {
            AppearanceConfig.setPreviewDraft(previous);
        }
    }
}
