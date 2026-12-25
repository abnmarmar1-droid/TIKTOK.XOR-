package app.morphe.extension.tiktok.settings;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** The only rows the settings pages still show. Add a setting here to bring its row back. */
public final class SimpleSettings {
    private static final Set<String> SHOWN = new HashSet<>(Arrays.asList(
            Settings.HIDE_LIVE.key,
            Settings.HIDE_SHOP.key,
            Settings.HIDE_STORY.key,
            Settings.HIDE_IMAGE.key,
            Settings.AUTO_ADVANCE.key,
            Settings.BACKGROUND_PLAY.key,
            Settings.PICTURE_IN_PICTURE.key,
            Settings.PLAYBACK_QUALITY.key,
            Settings.DOWNLOAD_VIDEO_QUALITY.key,
            Settings.DOWNLOAD_PATH.key,
            Settings.GHOST_HIDE_STORY_VIEWS.key,
            Settings.GHOST_HIDE_PROFILE_VISITS.key,
            Settings.GHOST_HIDE_TYPING.key,
            Settings.GHOST_HIDE_ONLINE_STATUS.key,
            Settings.HIDE_READ_RECEIPTS.key,
            Settings.KEEP_UNSENT_MESSAGES.key,
            "chat_look_heading",
            Settings.LOGO_LOADING.key,
            Settings.CHAT_LOOK_ALL.key,
            Settings.CHAT_GLASS_HEADER.key,
            Settings.CHAT_GLASS_COMPOSER.key,
            Settings.CHAT_GLASS_SHORTCUTS.key,
            Settings.CHAT_NO_FADE.key,
            Settings.APP_LOCK.key,
            Settings.AMOLED_DARK_MODE.key,
            Settings.TIKTOK_XOR_LANGUAGE.key,
            // Appearance: colour, size, fonts, bottom bar and the home screen icon.
            "tiktokxor_app_icon",
            Settings.ACCENT_PICK.key,
            Settings.ACCENT_GRADIENT_END.key,
            Settings.UI_SCALE_PERCENT.key,
            Settings.SYSTEM_FONT.key,
            Settings.SYSTEM_EMOJI.key,
            Settings.IMPORTED_FONT.key,
            Settings.IMPORTED_EMOJI_FONT.key,
            Settings.LIQUID_GLASS_BOTTOM_BAR.key,
            Settings.FLOATING_BOTTOM_BAR.key,
            Settings.SEE_THROUGH_BOTTOM_BAR.key,
            Settings.BOTTOM_TAB_ICON_STYLE.key
    ));

    public static boolean shows(String key) {
        return key != null && SHOWN.contains(key);
    }
}
