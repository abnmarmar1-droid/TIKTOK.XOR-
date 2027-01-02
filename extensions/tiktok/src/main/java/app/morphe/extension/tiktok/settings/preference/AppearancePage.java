/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import app.morphe.extension.tiktok.settings.SettingsStatus;
import app.morphe.extension.tiktok.interaction.AvatarShapes;
import app.morphe.extension.tiktok.interaction.RingColorPicker;
import static app.morphe.extension.tiktok.settings.preference.SettingsPageList.mark;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.preference.Preference;
import android.preference.PreferenceGroup;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.morphe.extension.tiktok.interaction.ButtonMover;
import app.morphe.extension.tiktok.interaction.NightFilter;
import app.morphe.extension.tiktok.settings.L10n;
import app.morphe.extension.tiktok.settings.Settings;

/**
 * Dedicated Appearance experience: Theme presets, theme mode, accent color, Liquid Glass / Solid
 * surface style, corner radius, row density, illustration size, and home Grid/List layout —
 * with live preview, Apply, Cancel, and Reset to default, plus all existing Colors & Language rows.
 */
@SuppressWarnings("deprecation")
final class AppearancePage {
    static final String APPLY_KEY = "tiktokxor_appearance_apply";
    static final String CANCEL_KEY = "tiktokxor_appearance_cancel";
    static final String RESET_KEY = "tiktokxor_appearance_reset";

    private static final String[] PRESET_LABELS = {
            "Obsidian Glass", "Midnight Violet", "Arctic Cyan", "Emerald Night", "Pearl Light"
    };
    private static final String[] PRESET_VALUES = {
            "obsidian_glass", "midnight_violet", "arctic_cyan", "emerald_night", "pearl_light"
    };

    private static final String[] ACCENT_LABELS = {
            "Preset default", "Coral", "Violet", "Cyan", "Emerald", "Blue", "Amber", "Pink"
    };
    private static final String[] ACCENT_VALUES = {
            "preset", "coral", "violet", "cyan", "emerald", "blue", "amber", "pink"
    };

    private final TikTokPreferenceFragment fragment;
    private AppearanceConfig.Snapshot draft;
    private AppearancePreviewPreference preview;
    private ThemeMoodPreference themeRow;

    AppearancePage(TikTokPreferenceFragment fragment) {
        this.fragment = fragment;
    }

    void addTo(Context context, PreferenceGroup group) {
        draft = AppearanceConfig.savedSnapshot();

        preview = new AppearancePreviewPreference(context, draft);
        group.addPreference(preview);

        group.addPreference(new SectionHeadingPreference(context, "Theme and presets"));
        group.addPreference(presetRow(context));
        TogglePreference glass = new TogglePreference(context, "Glass effects in TikTok",
                "Glass bottom bar and voice messages. Off restores TikTok's own look.",
                Settings.GLASS_EFFECTS);
        glass.setOnPreferenceChangeListener((preference, value) -> {
            Settings.applyGlassEffects(Boolean.TRUE.equals(value));
            return true;
        });
        group.addPreference(glass);
        TogglePreference mover = new TogglePreference(context, "تحريك الأزرار",
                "حرك أزرار التطبيق من الزر العائم وضعها حيث تريد.",
                Settings.MOVE_BUTTONS);
        mover.setOnPreferenceChangeListener((preference, value) -> {
            boolean on = Boolean.TRUE.equals(value);
            Settings.MOVE_BUTTONS.save(on);
            ButtonMover.onSwitched(fragment.getActivity(), on);
            return true;
        });
        group.addPreference(mover);
        if (SettingsStatus.appIconPickerEnabled && android.os.Build.VERSION.SDK_INT >= 26) {
            group.addPreference(new AppIconPreference(context));
        }
        TogglePreference ghost = new TogglePreference(context, "زر الشبح السريع",
                "زر عائم يشغل وضع الشبح ويطفيه.",
                Settings.GHOST_QUICK_BUTTON);
        ghost.setOnPreferenceChangeListener((preference, value) -> {
            Settings.GHOST_QUICK_BUTTON.save(Boolean.TRUE.equals(value));
            ButtonMover.refresh(fragment.getActivity());
            return true;
        });
        group.addPreference(ghost);
        TogglePreference fade = new TogglePreference(context, "إخفاء الأزرار تلقائيا",
                "تبهت أزرار الفيديو بعد 3 ثواني وترجع أول ما تلمس الشاشة.",
                Settings.AUTO_FADE_BUTTONS);
        fade.setOnPreferenceChangeListener((preference, value) -> {
            Settings.AUTO_FADE_BUTTONS.save(Boolean.TRUE.equals(value));
            ButtonMover.refresh(fragment.getActivity());
            return true;
        });
        group.addPreference(fade);
        Preference night = new Preference(context);
        night.setKey("night_filter");
        night.setPersistent(false);
        night.setTitle("فلتر الليل");
        night.setOnPreferenceClickListener(preference -> {
            NightFilter.show(fragment.getActivity());
            return true;
        });
        group.addPreference(night);
        Preference shapes = new Preference(context);
        shapes.setKey("avatar_shape");
        shapes.setTitle("أشكال صور الحسابات");
        shapes.setOnPreferenceClickListener(preference -> {
            AvatarShapes.pick(fragment.getActivity());
            return true;
        });
        group.addPreference(shapes);
        Preference ringColor = new Preference(context);
        ringColor.setKey(Settings.STORY_RING_COLOR.key);
        ringColor.setPersistent(false);
        ringColor.setTitle("لون دائرة القصص");
        ringColor.setOnPreferenceClickListener(preference -> {
            RingColorPicker.show(fragment.getActivity());
            return true;
        });
        group.addPreference(ringColor);
        if (SettingsStatus.feedTextSizeEnabled) {
            group.addPreference(new ChoicePreference(context, "لون نص الفيديو", Settings.FEED_TEXT_COLOR,
                    new String[]{"لون تيك توك", "أبيض", "رمادي فاتح", "رمادي", "أسود", "أصفر"},
                    new String[]{"off", "white", "light_gray", "gray", "black", "yellow"}));
        }
        group.addPreference(themeModeRow(context));
        group.addPreference(accentColorRow(context));

        group.addPreference(new SectionHeadingPreference(context, "Surface and layout"));
        group.addPreference(surfaceStyleRow(context));
        group.addPreference(glassRow(context));
        group.addPreference(cornerRadiusRow(context));
        group.addPreference(densityRow(context));
        group.addPreference(illustrationSizeRow(context));
        group.addPreference(homeLayoutRow(context));
        group.addPreference(new AppearanceActionsPreference(context));

        group.addPreference(new SectionHeadingPreference(context, "Language and effects"));
        new ColorsAndLanguagePage(fragment).addLanguageAndEffectsTo(context, group);
    }

    private void onDraftChanged() {
        if (themeRow != null) themeRow.setValue(draft.themeMode);
        if (preview != null) preview.updateDraft(draft);
    }

    private Preference presetRow(Context context) {
        ChoicePreference row = new ChoicePreference(context, "Theme preset",
                Settings.SETTINGS_APPEARANCE_PRESET, PRESET_LABELS, PRESET_VALUES);
        row.setPersistent(false);
        row.setValue(draft.presetId);
        row.setOnPreferenceChangeListener((pref, val) -> {
            String id = String.valueOf(val);
            AppearancePresets.Preset p = AppearancePresets.byId(id);
            draft.presetId = p.id;
            draft.themeMode = p.defaultTheme;
            draft.glassEnabled = p.defaultGlass;
            draft.surfaceStyle = p.defaultGlass ? AppearanceConfig.SURFACE_GLASS : AppearanceConfig.SURFACE_SOLID;
            draft.accentColor = "preset";
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.APPEARANCE);
    }

    private Preference themeModeRow(Context context) {
        themeRow = new ThemeMoodPreference(context, Settings.SETTINGS_THEME.key, draft.themeMode, value -> {
            draft.themeMode = value;
            onDraftChanged();
        });
        return themeRow;
    }

    private Preference accentColorRow(Context context) {
        ChoicePreference row = new ChoicePreference(context, "Accent color",
                Settings.SETTINGS_ACCENT_COLOR, ACCENT_LABELS, ACCENT_VALUES);
        row.setPersistent(false);
        row.setValue(draft.accentColor);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.accentColor = String.valueOf(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.APPEARANCE);
    }

    private Preference surfaceStyleRow(Context context) {
        ChoicePreference row = new ChoicePreference(context, "Card surface style",
                Settings.SETTINGS_SURFACE_STYLE,
                new String[]{"Liquid Glass", "Solid"},
                new String[]{AppearanceConfig.SURFACE_GLASS, AppearanceConfig.SURFACE_SOLID});
        row.setPersistent(false);
        row.setValue(draft.surfaceStyle);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.surfaceStyle = String.valueOf(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.LAYOUT);
    }

    private Preference glassRow(Context context) {
        TogglePreference row = new TogglePreference(context, "Liquid Glass transparency",
                "Use translucent frosted glass cards and ambient glow. Turn off for a lighter flat look.",
                Settings.SETTINGS_GLASS_ENABLED);
        row.setPersistent(false);
        row.setChecked(draft.glassEnabled);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.glassEnabled = Boolean.TRUE.equals(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.APPEARANCE);
    }

    private Preference cornerRadiusRow(Context context) {
        ChoicePreference row = new ChoicePreference(context, "Corner radius",
                Settings.SETTINGS_CORNER_RADIUS,
                new String[]{"Compact", "Standard", "Rounded"},
                new String[]{AppearanceConfig.RADIUS_COMPACT, AppearanceConfig.RADIUS_STANDARD,
                        AppearanceConfig.RADIUS_ROUNDED});
        row.setPersistent(false);
        row.setValue(draft.cornerRadius);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.cornerRadius = String.valueOf(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.LAYOUT);
    }

    private Preference densityRow(Context context) {
        TogglePreference row = new TogglePreference(context, "Compact settings rows",
                "Leave less space above and below each setting. The text stays the same size.",
                Settings.SETTINGS_COMPACT_ROWS);
        row.setPersistent(false);
        row.setChecked(draft.compactRows);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.compactRows = Boolean.TRUE.equals(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.MENU);
    }

    private Preference illustrationSizeRow(Context context) {
        ChoicePreference row = new ChoicePreference(context, "Illustration size",
                Settings.SETTINGS_ILLUSTRATION_SIZE,
                new String[]{"Compact", "Standard", "Large"},
                new String[]{AppearanceConfig.ILLUS_COMPACT, AppearanceConfig.ILLUS_STANDARD,
                        AppearanceConfig.ILLUS_LARGE});
        row.setPersistent(false);
        row.setValue(draft.illustrationSize);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.illustrationSize = String.valueOf(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.FEED);
    }

    private Preference homeLayoutRow(Context context) {
        TogglePreference row = new TogglePreference(context, "Grid view",
                "Show the 12 main sections as a 2-column grid instead of a list.",
                Settings.SETTINGS_CATEGORY_GRID);
        row.setPersistent(false);
        row.setChecked(draft.gridLayout);
        row.setOnPreferenceChangeListener((pref, val) -> {
            draft.gridLayout = Boolean.TRUE.equals(val);
            onDraftChanged();
            return true;
        });
        return mark(row, SettingsIcons.FEED);
    }

    private void applyDraft() {
        AppearanceConfig.applySnapshot(draft);
        recreateOrRefresh();
    }

    private void cancelDraft() {
        draft = AppearanceConfig.savedSnapshot();
        AppearanceConfig.setPreviewDraft(null);
        onDraftChanged();
        SettingsActionBanner.showNotice(fragment.getActivity(), L10n.t(fragment.getActivity(), "Changes discarded"));
    }

    private void resetAppearance() {
        AppearanceConfig.resetToDefaults();
        draft = AppearanceConfig.savedSnapshot();
        recreateOrRefresh();
    }

    private void recreateOrRefresh() {
        Activity activity = fragment.getActivity();
        if (activity != null) {
            activity.getWindow().getDecorView().post(activity::recreate);
        }
    }

    /** Apply, Cancel, and Reset to default action bar at the bottom of the Appearance controls. */
    private final class AppearanceActionsPreference extends Preference {
        AppearanceActionsPreference(Context context) {
            super(context);
            setKey("tiktokxor_appearance_actions");
            setPersistent(false);
            setSelectable(false);
        }

        @Override
        protected View onCreateView(ViewGroup parent) {
            Context context = getContext();
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int padH = SettingsUi.dp(context, 16);
            int padV = SettingsUi.dp(context, 12);
            row.setPadding(padH, padV, padH, padV);

            TextView apply = actionButton(context, L10n.t(context, "Apply"), true);
            apply.setTag(APPLY_KEY);
            apply.setOnClickListener(v -> applyDraft());

            TextView cancel = actionButton(context, L10n.t(context, "Cancel"), false);
            cancel.setTag(CANCEL_KEY);
            cancel.setOnClickListener(v -> cancelDraft());

            TextView reset = actionButton(context, L10n.t(context, "Reset"), false);
            reset.setTag(RESET_KEY);
            reset.setOnClickListener(v -> resetAppearance());

            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, SettingsUi.dp(context, 48), 1f);
            lp1.setMarginEnd(SettingsUi.dp(context, 8));
            row.addView(apply, lp1);

            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, SettingsUi.dp(context, 48), 1f);
            lp2.setMarginEnd(SettingsUi.dp(context, 8));
            row.addView(cancel, lp2);

            LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, SettingsUi.dp(context, 48), 1f);
            row.addView(reset, lp3);
            return row;
        }

        private TextView actionButton(Context context, String label, boolean primary) {
            boolean dark = SettingsUi.isDarkMode();
            TextView button = new TextView(context);
            button.setText(label);
            button.setGravity(Gravity.CENTER);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            button.setClickable(true);
            button.setFocusable(true);
            button.setTextColor(primary
                    ? (dark ? 0xFF0F172A : 0xFFFFFFFF)
                    : SettingsUi.textPrimary());
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(primary ? SettingsUi.accent() : SettingsUi.liftedSurface());
            bg.setCornerRadius(SettingsUi.dp(context, 14));
            if (!primary) bg.setStroke(SettingsUi.dp(context, 1), SettingsUi.border());
            button.setBackground(bg);
            return button;
        }
    }
}
