package app.morphe.extension.tiktok.settings.preference;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.preference.Preference;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.tiktok.font.ImportedFont;
import app.morphe.extension.tiktok.settings.Settings;

/** Downloads a text or emoji font and makes it the imported one, without leaving TikTok. */
@SuppressWarnings("deprecation")
public final class DownloadFontPreference extends Preference {
    private static final String[][] FONTS = {
            {"القاهرة", "https://cdn.jsdelivr.net/fontsource/fonts/cairo@latest/arabic-400-normal.ttf"},
            {"تجوال", "https://cdn.jsdelivr.net/fontsource/fonts/tajawal@latest/arabic-400-normal.ttf"},
            {"المراعي", "https://cdn.jsdelivr.net/fontsource/fonts/almarai@latest/arabic-400-normal.ttf"},
            {"أميري", "https://cdn.jsdelivr.net/fontsource/fonts/amiri@latest/arabic-400-normal.ttf"},
            {"تشانغا", "https://cdn.jsdelivr.net/fontsource/fonts/changa@latest/arabic-400-normal.ttf"},
            {"المسيري", "https://cdn.jsdelivr.net/fontsource/fonts/el-messiri@latest/arabic-400-normal.ttf"},
            {"لطيف", "https://cdn.jsdelivr.net/fontsource/fonts/lateef@latest/arabic-400-normal.ttf"},
            {"ريم كوفي", "https://cdn.jsdelivr.net/fontsource/fonts/reem-kufi@latest/arabic-400-normal.ttf"},
            {"IBM Plex عربي", "https://cdn.jsdelivr.net/fontsource/fonts/ibm-plex-sans-arabic@latest/arabic-400-normal.ttf"},
            {"Noto كوفي", "https://cdn.jsdelivr.net/fontsource/fonts/noto-kufi-arabic@latest/arabic-400-normal.ttf"},
            {"Roboto", "https://cdn.jsdelivr.net/fontsource/fonts/roboto@latest/latin-400-normal.ttf"},
            {"Poppins", "https://cdn.jsdelivr.net/fontsource/fonts/poppins@latest/latin-400-normal.ttf"},
            {"Montserrat", "https://cdn.jsdelivr.net/fontsource/fonts/montserrat@latest/latin-400-normal.ttf"},
            {"Inter", "https://cdn.jsdelivr.net/fontsource/fonts/inter@latest/latin-400-normal.ttf"},
            {"Nunito", "https://cdn.jsdelivr.net/fontsource/fonts/nunito@latest/latin-400-normal.ttf"},
            {"Lato", "https://cdn.jsdelivr.net/fontsource/fonts/lato@latest/latin-400-normal.ttf"},
            {"Oswald", "https://cdn.jsdelivr.net/fontsource/fonts/oswald@latest/latin-400-normal.ttf"},
            {"Pacifico", "https://cdn.jsdelivr.net/fontsource/fonts/pacifico@latest/latin-400-normal.ttf"},
            {"Caveat", "https://cdn.jsdelivr.net/fontsource/fonts/caveat@latest/latin-400-normal.ttf"},
            {"Press Start 2P", "https://cdn.jsdelivr.net/fontsource/fonts/press-start-2p@latest/latin-400-normal.ttf"}
    };
    private static final String[][] EMOJI = {
            {"Google Noto", "https://raw.githubusercontent.com/googlefonts/noto-emoji/main/fonts/NotoColorEmoji.ttf"},
            {"Twitter Twemoji", "https://github.com/MawCeron/twemoji-cbdt/releases/download/v17.0.3.1/TwemojiCBDT.ttf"},
            {"OpenMoji", "https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/font/OpenMoji-color-cbdt/OpenMoji-color-cbdt.ttf"},
            {"Blobmoji", "https://raw.githubusercontent.com/C1710/blobmoji/main/fonts/Blobmoji.ttf"},
            {"Microsoft Fluent", "https://github.com/iebb/emojifonts/releases/download/latest/fluent-flat-colrv0.ttf"}
    };
    private static volatile boolean busy;
    private final boolean emoji;

    public DownloadFontPreference(Context context, boolean emoji) {
        super(context);
        this.emoji = emoji;
        setKey(emoji ? "tiktokxor_download_emoji" : "tiktokxor_download_font");
        setPersistent(false);
        setTitle(emoji ? "تحميل إيموجي" : "تحميل خط");
        setSummary(emoji ? "5 أشكال، تتحمل داخل التطبيق." : "10 خطوط عربية و10 إنجليزية.");
    }

    @Override
    protected void onClick() {
        String[][] choices = emoji ? EMOJI : FONTS;
        String[] names = new String[choices.length];
        for (int i = 0; i < choices.length; i++) names[i] = choices[i][0];
        new AlertDialog.Builder(getContext())
                .setTitle(getTitle())
                .setItems(names, (dialog, which) -> download(choices[which][0], choices[which][1]))
                .show();
    }

    private void download(String name, String address) {
        Context app = getContext().getApplicationContext();
        if (busy) {
            say(app, "استنى حتى يكمل التحميل الأول.");
            return;
        }
        busy = true;
        say(app, "جاري تحميل " + name + "...");
        new Thread(() -> {
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
                connection.setConnectTimeout(20_000);
                connection.setReadTimeout(30_000);
                if (connection.getResponseCode() != 200) {
                    throw new IOException("HTTP " + connection.getResponseCode());
                }
                try (InputStream input = connection.getInputStream()) {
                    ImportedFont.Incoming incoming = emoji
                            ? ImportedFont.EMOJI.take(app, input, name + ".ttf")
                            : ImportedFont.receive(app, input, name + ".ttf");
                    incoming.install();
                }
                if (emoji) {
                    Settings.SYSTEM_EMOJI.save(false);
                    Settings.IMPORTED_EMOJI_FONT.save(true);
                } else {
                    Settings.SYSTEM_FONT.save(false);
                    Settings.IMPORTED_FONT.save(true);
                }
                say(app, name + " جاهز. أعد تشغيل TikTok.");
            } catch (IOException | RuntimeException failure) {
                Logger.printInfo(() -> "Could not download " + address, failure);
                say(app, "ما تحملش " + name + ". تأكد من الإنترنت.");
            } finally {
                busy = false;
            }
        }, "tiktokxor-font-download").start();
    }

    private static void say(Context context, String text) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(context, text, Toast.LENGTH_LONG).show());
    }
}
