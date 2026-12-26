package app.morphe.extension.tiktok.settings.preference;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.preference.Preference;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.net.HttpURLConnection;
import java.net.URL;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.tiktok.font.BuiltInFonts;
import app.morphe.extension.tiktok.font.EmojiCatalog;
import app.morphe.extension.tiktok.font.ImportedFont;
import app.morphe.extension.tiktok.settings.Settings;

/** A dark page of fonts or emoji sets: preview, download with progress, and switch. */
@SuppressWarnings("deprecation")
public final class DownloadFontPreference extends Preference {
    private static final String[][] EMOJI = {
            {"Google Noto", "https://raw.githubusercontent.com/googlefonts/noto-emoji/main/fonts/NotoColorEmoji.ttf"},
            {"Twitter Twemoji", "https://github.com/MawCeron/twemoji-cbdt/releases/download/v17.0.3.1/TwemojiCBDT.ttf"},
            {"OpenMoji", "https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/font/OpenMoji-color-cbdt/OpenMoji-color-cbdt.ttf"},
            {"Blobmoji", "https://raw.githubusercontent.com/C1710/blobmoji/main/fonts/Blobmoji.ttf"},
            {"Microsoft Fluent", "https://github.com/iebb/emojifonts/releases/download/latest/fluent-flat-colrv0.ttf"}
    };
    private static final String STORE = "tiktokxor_font_choice";
    private static volatile boolean busy;
    private final boolean emoji;

    public DownloadFontPreference(Context context, boolean emoji) {
        super(context);
        this.emoji = emoji;
        setKey(emoji ? "tiktokxor_download_emoji" : "tiktokxor_download_font");
        setPersistent(false);
        setTitle(emoji ? "الرموز التعبيرية" : "الخطوط");
        setSummary(emoji ? "عاين، حمّل وبدّل شكل الإيموجي." : "خطوط جاهزة داخل التطبيق، اختار وخلاص.");
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        float dp = context.getResources().getDisplayMetrics().density;
        Dialog page = new Dialog(context, android.R.style.Theme_Black_NoTitleBar);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        list.setBackgroundColor(0xFF0D0F17);
        list.setPadding(px(dp, 16), px(dp, 44), px(dp, 16), px(dp, 32));
        TextView title = text(context, "‹  " + getTitle(), 24, Color.WHITE);
        title.setPadding(0, 0, 0, px(dp, 16));
        title.setOnClickListener(view -> page.dismiss());
        list.addView(title);
        String chosen = prefs(context).getString(key(), "");
        boolean on = emoji ? Settings.IMPORTED_EMOJI_FONT.get() : Settings.IMPORTED_FONT.get();
        boolean defaultInUse = emoji
                ? !Settings.IMPORTED_EMOJI_FONT.get() && !Settings.SYSTEM_EMOJI.get()
                : !Settings.IMPORTED_FONT.get();

        TextView normal = card(context, list, dp, emoji ? "إيموجي تيك توك العادي" : "خط تيك توك العادي", null, null);
        normal.setText(defaultInUse ? "✓ مستعمل" : "استعمل");
        ((View) normal.getParent()).setOnClickListener(view -> {
            if (emoji) {
                Settings.IMPORTED_EMOJI_FONT.save(false);
                Settings.SYSTEM_EMOJI.save(false);
                prefs(context).edit().remove(key()).apply();
            } else {
                Settings.IMPORTED_FONT.save(false);
                prefs(context).edit().remove(key()).apply();
            }
            done(context, page);
        });

        if (emoji) {
            for (String[] choice : EMOJI) {
                String name = choice[0];
                File file = cached(context, name);
                Typeface face = null;
                try {
                    if (file.exists()) face = Typeface.createFromFile(file);
                } catch (RuntimeException unreadable) {
                    Logger.printInfo(() -> "No preview for " + name, unreadable);
                }
                TextView action = card(context, list, dp, name, face, preview(name));
                action.setText(on && name.equals(chosen) ? "✓ مستعمل" : file.exists() ? "استعمل" : "تحميل");
                ((View) action.getParent()).setOnClickListener(view -> fetch(context, page, action, name, choice[1]));
            }
            // The platform fonts and preview artwork are described by Instaxor's pinned catalog.
            // The large TTF files stay remote and are fetched only when the reader picks one.
            for (EmojiCatalog.Choice choice : EmojiCatalog.load(context)) {
                if (!"emoji_ios".equals(choice.id) && !"emoji_samsung".equals(choice.id)) continue;
                File file = cached(context, choice.id);
                Typeface face = null;
                try {
                    if (file.exists()) face = Typeface.createFromFile(file);
                } catch (RuntimeException unreadable) {
                    Logger.printInfo(() -> "No preview font for " + choice.title(), unreadable);
                }
                TextView action = cardWithAsset(context, list, dp, choice.title(), face,
                        EmojiCatalog.ASSET_FOLDER + "/" + choice.preview);
                action.setText(on && choice.id.equals(chosen) ? "✓ مستعمل" : file.exists() ? "استعمل" : "تحميل");
                ((View) action.getParent()).setOnClickListener(view -> fetch(context, page, action, choice));
            }
        } else {
            for (String name : BuiltInFonts.names(context)) {
                TextView action = card(context, list, dp, name, BuiltInFonts.face(context, name), null);
                action.setText(on && name.equals(chosen) ? "✓ مستعمل" : "استعمل");
                ((View) action.getParent()).setOnClickListener(view -> useBuiltIn(context, page, name));
            }
        }
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(0xFF0D0F17);
        scroll.addView(list);
        page.setContentView(scroll);
        page.show();
    }

    /** Adds one card and returns its action label. */
    private TextView card(Context context, LinearLayout list, float dp, String name, Typeface font, String picture) {
        return card(context, list, dp, name, font, picture, null);
    }

    /** Adds a card whose preview is a bundled asset instead of an embedded Base64 image. */
    private TextView cardWithAsset(Context context, LinearLayout list, float dp, String name,
                                   Typeface font, String assetPath) {
        return card(context, list, dp, name, font, null, assetPath);
    }

    private TextView card(Context context, LinearLayout list, float dp, String name, Typeface font,
                          String picture, String assetPath) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(px(dp, 16), px(dp, 14), px(dp, 16), px(dp, 14));
        GradientDrawable back = new GradientDrawable();
        back.setColor(0xFF1A1D2A);
        back.setCornerRadius(18 * dp);
        back.setStroke(px(dp, 1), 0x33FFFFFF);
        row.setBackground(back);

        LinearLayout info = new LinearLayout(context);
        info.setOrientation(LinearLayout.VERTICAL);
        info.addView(text(context, name, 17, Color.WHITE));
        if (picture != null) {
            byte[] bytes = Base64.decode(picture, Base64.DEFAULT);
            ImageView image = new ImageView(context);
            image.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
            image.setAdjustViewBounds(true);
            info.addView(image, new LinearLayout.LayoutParams(px(dp, 128), px(dp, 32)));
        } else if (assetPath != null) {
            try (InputStream input = context.getAssets().open(assetPath)) {
                android.graphics.Bitmap bitmap = BitmapFactory.decodeStream(input);
                if (bitmap != null) {
                    ImageView image = new ImageView(context);
                    image.setImageBitmap(bitmap);
                    image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    image.setAdjustViewBounds(true);
                    info.addView(image, new LinearLayout.LayoutParams(px(dp, 180), px(dp, 180)));
                }
            } catch (IOException | RuntimeException unreadable) {
                Logger.printInfo(() -> "No bundled emoji preview: " + assetPath, unreadable);
            }
        } else if (font != null) {
            TextView sample = text(context, emoji ? "😀 😍 😂 🔥 ❤️" : "أبجد هوز  Aa Bb 123", 20, 0xFFC9C3E8);
            sample.setTypeface(font);
            info.addView(sample);
        }
        // Keep the preview and download status together inside each rounded card.
        ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgressTintList(ColorStateList.valueOf(0xFF8F6BFF));
        bar.setIndeterminateTintList(ColorStateList.valueOf(0xFF8F6BFF));
        bar.setVisibility(View.GONE);
        info.addView(bar, new LinearLayout.LayoutParams(-1, px(dp, 8)));
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

        TextView action = text(context, "", 14, 0xFFB79CFF);
        action.setPadding(px(dp, 12), 0, px(dp, 12), 0);
        action.setTag(bar);
        row.addView(action);
        LinearLayout.LayoutParams space = new LinearLayout.LayoutParams(-1, -2);
        space.bottomMargin = px(dp, 10);
        list.addView(row, space);
        return action;
    }

    /** The font is already inside the app: copy it into place, no network. */
    private void useBuiltIn(Context context, Dialog page, String name) {
        try (InputStream in = BuiltInFonts.open(context, name)) {
            ImportedFont.receive(context, in, BuiltInFonts.fileName(name)).install();
            Settings.SYSTEM_FONT.save(false);
            Settings.IMPORTED_FONT.save(true);
            prefs(context).edit().putString(key(), name).apply();
            done(context, page);
        } catch (IOException | RuntimeException failure) {
            Logger.printInfo(() -> "Could not use " + name, failure);
            Toast.makeText(context, "ما خدمش هذا الخط.", Toast.LENGTH_LONG).show();
        }
    }

    private void fetch(Context context, Dialog page, TextView action, String name, String address) {
        fetch(context, page, action, name, name, address, null, 0L);
    }

    private void fetch(Context context, Dialog page, TextView action, EmojiCatalog.Choice choice) {
        fetch(context, page, action, choice.title(), choice.id, choice.url, choice.sha256, choice.size);
    }

    /** Downloads one emoji font, checks catalog size/hash when present, then installs it. */
    private void fetch(Context context, Dialog page, TextView action, String name, String cacheName,
                       String address, String expectedSha256, long expectedSize) {
        if (busy) return;
        busy = true;
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        action.setText("...");
        ProgressBar bar = (ProgressBar) action.getTag();
        bar.setIndeterminate(true);
        bar.setVisibility(View.VISIBLE);
        new Thread(() -> {
            File file = cached(app, cacheName);
            File part = new File(file.getPath() + ".part");
            HttpURLConnection connection = null;
            try {
                if (file.exists() && !matchesCatalog(file, expectedSha256, expectedSize)) file.delete();
                if (!file.exists()) {
                    connection = (HttpURLConnection) new URL(address).openConnection();
                    connection.setConnectTimeout(20_000);
                    connection.setReadTimeout(60_000);
                    connection.setInstanceFollowRedirects(true);
                    // Ask for the raw stream so Content-Length matches the downloaded bytes.
                    connection.setRequestProperty("Accept-Encoding", "identity");
                    if (connection.getResponseCode() != 200) {
                        throw new IOException("HTTP " + connection.getResponseCode());
                    }
                    long total = connection.getContentLength(), got = 0;
                    int shown = -1;
                    try (InputStream in = connection.getInputStream();
                         OutputStream out = new FileOutputStream(part)) {
                        byte[] buffer = new byte[65536];
                        for (int n; (n = in.read(buffer)) > 0; ) {
                            got += n;
                            if (got > ImportedFont.EMOJI_MAX_BYTES) throw new IOException("Emoji font is too large");
                            out.write(buffer, 0, n);
                            int percent = total > 0 ? (int) (got * 100 / total) : 0;
                            if (percent != shown) {
                                shown = percent;
                                main.post(() -> {
                                    action.setText(percent + "%");
                                    if (total > 0) {
                                        bar.setIndeterminate(false);
                                        bar.setProgress(percent);
                                    }
                                });
                            }
                        }
                    }
                    if (total > 0 && got != total) throw new IOException("Cut short");
                    if (!matchesCatalog(part, expectedSha256, expectedSize)) {
                        throw new IOException("Emoji font did not match the catalog checksum or size");
                    }
                    if (!part.renameTo(file)) throw new IOException("Could not keep " + file);
                }
                if (!matchesCatalog(file, expectedSha256, expectedSize)) throw new IOException("Cached font failed verification");
                try (InputStream in = new FileInputStream(file)) {
                    ImportedFont.EMOJI.take(app, in, cacheName + ".ttf").install();
                }
                Settings.SYSTEM_EMOJI.save(false);
                Settings.IMPORTED_EMOJI_FONT.save(true);
                prefs(app).edit().putString(key(), cacheName).apply();
                main.post(() -> done(context, page));
            } catch (IOException | RuntimeException failure) {
                Logger.printInfo(() -> "Could not get " + address + " for " + name, failure);
                part.delete();
                file.delete();
                main.post(() -> {
                    bar.setVisibility(View.GONE);
                    action.setText("فشل، عاود");
                });
            } finally {
                if (connection != null) connection.disconnect();
                busy = false;
            }
        }, "tiktokxor-emoji-download").start();
    }

    private static boolean matchesCatalog(File file, String expectedSha256, long expectedSize) throws IOException {
        if (expectedSize > 0 && file.length() != expectedSize) return false;
        if (expectedSha256 == null || expectedSha256.isEmpty()) return true;
        return expectedSha256.equalsIgnoreCase(sha256(file));
    }

    private static String sha256(File file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = new FileInputStream(file)) {
                byte[] buffer = new byte[65536];
                for (int count; (count = input.read(buffer)) != -1; ) digest.update(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder(64);
            for (byte value : digest.digest()) hex.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("SHA-256 is unavailable", impossible);
        }
    }

    private static void done(Context context, Dialog page) {
        page.dismiss();
        Toast.makeText(context, "تم. أعد تشغيل TikTok.", Toast.LENGTH_LONG).show();
    }

    private String key() {
        return emoji ? "emoji" : "text";
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }

    private File cached(Context context, String name) {
        File folder = new File(context.getFilesDir(), "tiktokxor_downloads/" + key());
        folder.mkdirs();
        return new File(folder, name + ".ttf");
    }

    private static TextView text(Context context, String value, int size, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private static int px(float dp, int value) {
        return Math.round(value * dp);
    }

    private static String preview(String name) {
        if ("Google Noto".equals(name)) return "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";
        if ("OpenMoji".equals(name)) return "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";
        if ("Blobmoji".equals(name)) return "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";
        return null;
    }
}
