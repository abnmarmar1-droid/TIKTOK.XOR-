package app.morphe.extension.tiktok.settings;

import static org.junit.Assert.*;

import android.app.Activity;
import android.os.Bundle;
import android.os.Looper;
import android.preference.Preference;
import android.preference.PreferenceScreen;
import android.widget.ListView;
import app.morphe.extension.shared.Utils;
import app.morphe.extension.tiktok.SettingsContextRule;
import app.morphe.extension.tiktok.settings.preference.SectionHeadingPreference;
import app.morphe.extension.tiktok.settings.preference.SettingsVisibilityPolicy;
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
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w480dp-h960dp-night-mdpi")
@SuppressWarnings("deprecation")
public class SettingsSimplificationV2Test {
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
        Settings.SETTINGS_SIMPLIFICATION_DEFAULTS_V1_APPLIED.resetToDefault();
        Settings.SETTINGS_THEME.resetToDefault();
        Settings.SETTINGS_CATEGORY_GRID.resetToDefault();
        Settings.SETTINGS_AS_LIST.resetToDefault();
        Settings.SETTINGS_GLASS_ENABLED.resetToDefault();
    }

    @Test public void homeHasOnlyCleanUserFacingCategoriesAndNoTechnicalClutter() {
        try (var owner = Robolectric.buildActivity(TestActivity.class).setup().visible()) {
            Activity activity = owner.get();
            Utils.setContext(activity);
            TikTokPreferenceFragment home = new TikTokPreferenceFragment();
            activity.getFragmentManager().beginTransaction().replace(android.R.id.content, home).commit();
            activity.getFragmentManager().executePendingTransactions();
            Shadows.shadowOf(Looper.getMainLooper()).idle();

            PreferenceScreen screen = home.getPreferenceScreen();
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
            assertEquals(4, groups.size());
            assertEquals(11, sections.size());
            assertTrue(sections.contains("section_appearance"));
            assertTrue(sections.contains("section_backup"));
            assertFalse(sections.contains("section_system_maintenance"));
            assertFalse(sections.contains("section_diagnostics"));
            assertFalse(sections.contains("section_region"));

            // Removed clutter must not exist on home
            assertNull(home.findPreference("tiktokxor_status"));
            assertNull(home.findPreference("tiktokxor_risk_notice"));
            assertNull(home.findPreference("action_report_problem"));
            assertNull(home.findPreference("action_support_tiktokxor"));
            assertNull(home.findPreference("action_export_settings"));
            assertNull(home.findPreference("action_import_settings"));
            assertNull(home.findPreference("hub_about"));
            assertNull(home.findPreference("action_feature_gate_lab"));
            assertNull(home.findPreference("tiktokxor_suspended"));
            assertNull(home.findPreference("tier_toggle_more_options"));
            assertNull(home.findPreference("tier_toggle_advanced"));

            // Verify every visible category opens with no generic More/Advanced collapsible button
            for (String key : sections) {
                Preference menu = home.findPreference(key);
                assertNotNull(key, menu);
                assertTrue(menu.getOnPreferenceClickListener().onPreferenceClick(menu));
                Shadows.shadowOf(Looper.getMainLooper()).idle();
                assertNull("No More options drawer allowed on " + key,
                        home.findPreference("tier_toggle_more_options"));
                assertNull("No Advanced drawer allowed on " + key,
                        home.findPreference("tier_toggle_advanced"));
                ListView list = home.getView().findViewById(android.R.id.list);
                assertTrue("Category page must not be empty: " + key, list.getAdapter().getCount() > 2);
                assertTrue(home.closeInlineSearch());
                Shadows.shadowOf(Looper.getMainLooper()).idle();
            }
        }
    }

    @Test public void firstRunInitializerRunsOnceAndPreservesExistingUserPreferences() {
        Settings.SETTINGS_SIMPLIFICATION_DEFAULTS_V1_APPLIED.save(false);
        Settings.SETTINGS_THEME.save("light");
        Settings.SETTINGS_CATEGORY_GRID.save(false);

        try (var owner = Robolectric.buildActivity(TestActivity.class).setup().visible()) {
            Activity activity = owner.get();
            Utils.setContext(activity);
            TikTokPreferenceFragment home = new TikTokPreferenceFragment();
            activity.getFragmentManager().beginTransaction().replace(android.R.id.content, home).commit();
            activity.getFragmentManager().executePendingTransactions();
        }

        // Marker is now persisted, and existing user choices were NOT overwritten!
        assertTrue(Settings.SETTINGS_SIMPLIFICATION_DEFAULTS_V1_APPLIED.savedValue());
        assertEquals("light", Settings.SETTINGS_THEME.savedValue());
        assertFalse(Settings.SETTINGS_CATEGORY_GRID.savedValue());

        // High-risk settings remain false / never auto-enabled
        assertFalse(Settings.AUTO_ADVANCE.savedValue());
        assertFalse(Settings.PICTURE_IN_PICTURE.savedValue());
        assertFalse(Settings.APP_LOCK.savedValue());
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("proxy_host"));
    }
}
