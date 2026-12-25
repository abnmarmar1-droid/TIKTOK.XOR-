package app.morphe.extension.tiktok.settings;

import static org.junit.Assert.*;

import app.morphe.extension.tiktok.settings.preference.SettingsVisibilityPolicy;
import app.morphe.extension.tiktok.settings.preference.SettingsVisibilityPolicy.Tier;
import org.junit.Test;

public class SettingsSimplificationPolicyTest {

    @Test public void classifiesRecommendedMoreAdvancedAndDiagnosticsTiers() {
        assertEquals(Tier.RECOMMENDED, SettingsVisibilityPolicy.tierOf("hide_live"));
        assertEquals(Tier.RECOMMENDED, SettingsVisibilityPolicy.tierOf("auto_advance"));
        assertEquals(Tier.RECOMMENDED, SettingsVisibilityPolicy.tierOf("download_video_quality"));
        assertEquals(Tier.RECOMMENDED, SettingsVisibilityPolicy.tierOf("settings_theme"));
        assertEquals(Tier.RECOMMENDED, SettingsVisibilityPolicy.tierOf("settings_appearance_preset"));
        assertEquals(Tier.RECOMMENDED, SettingsVisibilityPolicy.tierOf("app_lock"));

        assertEquals(Tier.MORE_OPTIONS, SettingsVisibilityPolicy.tierOf("hide_playlist_bar"));
        assertEquals(Tier.MORE_OPTIONS, SettingsVisibilityPolicy.tierOf("hide_inbox_tako"));

        assertEquals(Tier.ADVANCED, SettingsVisibilityPolicy.tierOf("download_video_filename_template"));
        assertEquals(Tier.ADVANCED, SettingsVisibilityPolicy.tierOf("blocked_words_list"));
        assertEquals(Tier.ADVANCED, SettingsVisibilityPolicy.tierOf("simspoof_iso"));
        assertEquals(Tier.ADVANCED, SettingsVisibilityPolicy.tierOf("proxy_host"));

        assertEquals(Tier.DIAGNOSTICS, SettingsVisibilityPolicy.tierOf("debug_log_filters"));
        assertEquals(Tier.DIAGNOSTICS, SettingsVisibilityPolicy.tierOf("hook_status_summary"));
    }

    @Test public void destructiveConfirmationExcludesBenignClearDisplay() {
        assertTrue(SettingsVisibilityPolicy.requiresConfirmation("clear_activity_log"));
        assertTrue(SettingsVisibilityPolicy.requiresConfirmation("clear_kept_messages"));
        assertTrue(SettingsVisibilityPolicy.requiresConfirmation("clear_seen_video_history"));
        assertTrue(SettingsVisibilityPolicy.requiresConfirmation("forget_saved_videos"));
        assertTrue(SettingsVisibilityPolicy.requiresConfirmation("account_cleanup"));
        assertTrue(SettingsVisibilityPolicy.requiresConfirmation("bulk_remove_likes"));

        assertFalse(SettingsVisibilityPolicy.requiresConfirmation("automatic_clear_display"));
        assertFalse(SettingsVisibilityPolicy.requiresConfirmation("keep_captions_clear_display"));
    }

    @Test public void flagsHighRiskAndNeverAutoEnableKeys() {
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("proxy_host"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("sim_spoof_country"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("store_identity"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("app_lock"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("feed_lock_enabled"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("auto_advance"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("picture_in_picture"));
        assertTrue(SettingsVisibilityPolicy.isNeverAutoEnable("background_playback"));

        assertFalse(SettingsVisibilityPolicy.isNeverAutoEnable("hide_live"));
        assertFalse(SettingsVisibilityPolicy.isNeverAutoEnable("settings_theme"));
    }

    @Test public void searchPathIncludesTierForNonRecommendedSettings() {
        assertEquals("Feed & Filters",
                SettingsVisibilityPolicy.searchPath("Feed & Filters", "hide_live"));
        assertEquals("Downloads & Media → Advanced",
                SettingsVisibilityPolicy.searchPath("Downloads & Media", "download_video_filename_template"));
        assertEquals("Navigation & Viewing → More options",
                SettingsVisibilityPolicy.searchPath("Navigation & Viewing", "hide_playlist_bar"));
        assertEquals("System & Maintenance → Diagnostics",
                SettingsVisibilityPolicy.searchPath("System & Maintenance", "debug_log_filters"));
    }
}
