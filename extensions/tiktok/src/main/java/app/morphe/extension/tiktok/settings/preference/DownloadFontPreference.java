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
import java.net.HttpURLConnection;
import java.net.URL;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.tiktok.font.BuiltInFonts;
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

        TextView normal = card(context, list, dp, emoji ? "إيموجي تيك توك العادي" : "خط تيك توك العادي", null, null);
        normal.setText(on ? "استعمل" : "✓ مستعمل");
        ((View) normal.getParent()).setOnClickListener(view -> {
            if (emoji) Settings.IMPORTED_EMOJI_FONT.save(false);
            else Settings.IMPORTED_FONT.save(false);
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
        } else if (font != null) {
            TextView sample = text(context, emoji ? "😀 😍 😂 🔥 ❤️" : "أبجد هوز  Aa Bb 123", 20, 0xFFC9C3E8);
            sample.setTypeface(font);
            info.addView(sample);
        }
        ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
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
        if (busy) return;
        busy = true;
        Context app = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        action.setText("...");
        ProgressBar bar = (ProgressBar) action.getTag();
        bar.setIndeterminate(true);
        bar.setVisibility(View.VISIBLE);
        new Thread(() -> {
            File file = cached(app, name);
            File part = new File(file.getPath() + ".part");
            try {
                if (!file.exists()) {
                    HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
                    connection.setConnectTimeout(20_000);
                    connection.setReadTimeout(30_000);
                    // Unpacked bytes, so the size is known and the bar can fill.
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
                            out.write(buffer, 0, n);
                            got += n;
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
                    if (!part.renameTo(file)) throw new IOException("Could not keep " + file);
                }
                try (InputStream in = new FileInputStream(file)) {
                    if (emoji) ImportedFont.EMOJI.take(app, in, name + ".ttf").install();
                    else ImportedFont.receive(app, in, name + ".ttf").install();
                }
                if (emoji) {
                    Settings.SYSTEM_EMOJI.save(false);
                    Settings.IMPORTED_EMOJI_FONT.save(true);
                } else {
                    Settings.SYSTEM_FONT.save(false);
                    Settings.IMPORTED_FONT.save(true);
                }
                prefs(app).edit().putString(key(), name).apply();
                main.post(() -> done(context, page));
            } catch (IOException | RuntimeException failure) {
                Logger.printInfo(() -> "Could not get " + address, failure);
                part.delete();
                file.delete();
                main.post(() -> {
                    bar.setVisibility(View.GONE);
                    action.setText("فشل، عاود");
                });
            } finally {
                busy = false;
            }
        }, "tiktokxor-font-download").start();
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
