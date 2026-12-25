package app.morphe.extension.tiktok.settings;

import static org.junit.Assert.*;

import android.app.Activity;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceScreen;
import app.morphe.extension.shared.Utils;
import app.morphe.extension.tiktok.SettingsContextRule;
import app.morphe.extension.tiktok.settings.preference.AppearanceConfig;
import app.morphe.extension.tiktok.settings.preference.AppearancePresets;
import app.morphe.extension.tiktok.settings.preference.SectionHeadingPreference;
import app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w480dp-h960dp-night-mdpi")
@SuppressWarnings("deprecation")
public class SettingsTwelveSectionsAndAppearanceTest {
    @Rule public final SettingsContextRule settingsContext = new SettingsContextRule();
    private final Map<Field, Boolean> statuses = new LinkedHashMap<>();

    public static class TestActivity extends Activity {
        @Override public void onCreate(Bundle state) {
            setTheme(android.R.style.Theme_Material_NoActionBar);
            super.onCreate(state);
        }
    }

    @Before public void enableAllPatches() throws Exception {
        for (Field field : SettingsStatus.class.getDeclaredFields()) {
            if (field.getType() == boolean.class && Modifier.isStatic(field.getModifiers())) {
                field.setAccessible(true);
                statuses.put(field, field.getBoolean(null));
                field.setBoolean(null, true);
            }
        }
    }

    @After public void restore() throws Exception {
        for (var entry : statuses.entrySet()) entry.getKey().setBoolean(null, entry.getValue());
        AppearanceConfig.resetToDefaults();
    }

    @Test public void homeHasExactlyFiveGroupsAndTwelveMainSections() {
        try (var owner = Robolectric.buildActivity(TestActivity.class).setup().visible()) {
            Activity activity = owner.get();
            Utils.setContext(activity);
            TikTokPreferenceFragment fragment = new TikTokPreferenceFragment();
            activity.getFragmentManager().beginTransaction().replace(android.R.id.content, fragment).commit();
            activity.getFragmentManager().executePendingTransactions();

            PreferenceScreen screen = fragment.getPreferenceScreen();
            List<String> groups = new ArrayList<>();
            List<String> sections = new ArrayList<>();
            for (int i = 0; i < screen.getPreferenceCount(); i++) {
                Preference p = screen.getPreference(i);
                if (p instanceof SectionHeadingPreference) {
                    groups.add(String.valueOf(p.getTitle()));
                } else if (p.getKey() != null && p.getKey().startsWith("section_")) {
                    sections.add(p.getKey());
                }
            }
            assertEquals(5, groups.size());
            assertEquals(12, sections.size());
            assertTrue(sections.contains("section_appearance"));
            assertTrue(sections.contains("section_system_maintenance"));
            assertTrue(sections.contains("section_social_interactions"));
            assertTrue(sections.contains("section_navigation_viewing"));
            assertTrue(sections.contains("section_creation_focus"));
        }
    }

    @Test public void appearancePresetsAndPreviewDraftApplyCancelResetWork() {
        assertEquals(5, AppearancePresets.ALL.length);
        AppearanceConfig.Snapshot initial = AppearanceConfig.savedSnapshot();
        assertEquals("obsidian_glass", initial.presetId);
        assertTrue(initial.gridLayout);

        AppearanceConfig.Snapshot draft = initial.copy();
        draft.presetId = "midnight_violet";
        draft.themeMode = "dark";
        draft.surfaceStyle = AppearanceConfig.SURFACE_SOLID;
        draft.glassEnabled = false;
        draft.gridLayout = false;

        AppearanceConfig.setPreviewDraft(draft);
        assertEquals(AppearancePresets.MIDNIGHT_VIOLET, AppearanceConfig.preset());
        assertFalse(AppearanceConfig.isGlass());

        // Cancel clears preview without overwriting saved values
        AppearanceConfig.setPreviewDraft(null);
        assertEquals("obsidian_glass", AppearanceConfig.savedSnapshot().presetId);
        assertTrue(AppearanceConfig.savedSnapshot().gridLayout);

        // Apply persists draft
        AppearanceConfig.applySnapshot(draft);
        AppearanceConfig.Snapshot applied = AppearanceConfig.savedSnapshot();
        assertEquals("midnight_violet", applied.presetId);
        assertFalse(applied.glassEnabled);
        assertFalse(applied.gridLayout);

        // Reset restores defaults
        AppearanceConfig.resetToDefaults();
        AppearanceConfig.Snapshot reset = AppearanceConfig.savedSnapshot();
        assertEquals("obsidian_glass", reset.presetId);
        assertTrue(reset.glassEnabled);
        assertTrue(reset.gridLayout);
    }
}
