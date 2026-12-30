package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** Three kept button layouts, switched with one tap. */
final class SavedLayouts {
    private SavedLayouts() {}

    private static final int SLOTS = 3;

    interface Use {
        void layout(Map<String, String> saved);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("tiktokxor_layouts", Context.MODE_PRIVATE);
    }

    /** The next filled slot after the last one used, or -1 when all are empty. */
    static int next(Context context) {
        int at = prefs(context).getInt("at", -1);
        for (int i = 1; i <= SLOTS; i++) {
            int slot = (at + i) % SLOTS;
            if (prefs(context).contains("slot" + slot)) return slot;
        }
        return -1;
    }

    static Map<String, String> load(Context context, int slot) {
        prefs(context).edit().putInt("at", slot).apply();
        return unpack(prefs(context).getString("slot" + slot, ""));
    }

    private static final String SHARE_MARK = "XORLAYOUT1:";

    /** Shared layouts keep distances in dp, so they land alike on a denser screen. */
    private static Map<String, String> scaled(Map<String, String> layout, float by) {
        Map<String, String> out = new HashMap<>();
        for (Map.Entry<String, String> e : layout.entrySet()) {
            try {
                String[] parts = e.getValue().split(",");
                parts[0] = String.valueOf(Float.parseFloat(parts[0]) * by);
                parts[1] = String.valueOf(Float.parseFloat(parts[1]) * by);
                out.put(e.getKey(), android.text.TextUtils.join(",", parts));
            } catch (RuntimeException ignored) {
                // A line that isn't a position is left out.
            }
        }
        return out;
    }

    private static void copy(Context context, Map<String, String> layout) {
        float density = context.getResources().getDisplayMetrics().density;
        String code = SHARE_MARK + android.util.Base64.encodeToString(
                pack(scaled(layout, 1 / density)).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                android.util.Base64.NO_WRAP);
        ((android.content.ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE))
                .setPrimaryClip(android.content.ClipData.newPlainText("TikTok XOR", code));
        Toast.makeText(context, "تم نسخ كود الترتيب", Toast.LENGTH_SHORT).show();
    }

    /** The layout on the clipboard, or null when it holds none. */
    private static Map<String, String> paste(Context context) {
        try {
            android.content.ClipData clip = ((android.content.ClipboardManager)
                    context.getSystemService(Context.CLIPBOARD_SERVICE)).getPrimaryClip();
            String code = clip.getItemAt(0).coerceToText(context).toString().trim();
            if (!code.startsWith(SHARE_MARK) || code.length() > 100_000) return null;
            String packed = new String(android.util.Base64.decode(code.substring(SHARE_MARK.length()),
                    android.util.Base64.DEFAULT), java.nio.charset.StandardCharsets.UTF_8);
            Map<String, String> layout = scaled(unpack(packed), context.getResources().getDisplayMetrics().density);
            return layout.isEmpty() ? null : layout;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static void show(Activity activity, Map<String, String> current, Use use) {
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(new Page(activity, dialog, current, use));
        dialog.show();
        SettingsUi.styleFramedDialog(dialog);
    }

    /** A slot is kept as one "key=value" line per button. */
    private static String pack(Map<String, String> layout) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> e : layout.entrySet()) {
            out.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        }
        return out.toString();
    }

    private static Map<String, String> unpack(String packed) {
        Map<String, String> layout = new HashMap<>();
        for (String line : packed.split("\n")) {
            int at = line.lastIndexOf('=');
            if (at > 0) layout.put(line.substring(0, at), line.substring(at + 1));
        }
        return layout;
    }

    /** Drawn on a 300 by 250 board: a row per slot with "use" and "save here". */
    private static final class Page extends View {
        private final Activity activity;
        private final AlertDialog dialog;
        private final Map<String, String> current;
        private final Use use;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Page(Activity activity, AlertDialog dialog, Map<String, String> current, Use use) {
            super(activity);
            this.activity = activity;
            this.dialog = dialog;
            this.current = current;
            this.use = use;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(width, width * 310 / 300);
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.scale(getWidth() / 300f, getWidth() / 300f);
            text(canvas, "ترتيباتي", 150, 34, 20, Color.WHITE);
            for (int i = 0; i < SLOTS; i++) {
                float y = 55 + i * 62;
                boolean full = prefs(activity).contains("slot" + i);
                box(canvas, 15, y, 285, y + 52, 0x22FFFFFF);
                text(canvas, "ترتيب " + (i + 1), 235, y + 32, 15, full ? Color.WHITE : 0x88FFFFFF);
                box(canvas, 25, y + 9, 95, y + 43, 0x44FFFFFF);
                text(canvas, "احفظ هنا", 60, y + 31, 13, Color.WHITE);
                box(canvas, 105, y + 9, 175, y + 43, full ? 0xFFFE2C55 : 0x22FFFFFF);
                text(canvas, "طبّق", 140, y + 31, 13, full ? Color.WHITE : 0x55FFFFFF);
            }
            box(canvas, 15, 248, 145, 292, 0x44FFFFFF);
            text(canvas, "نسخ الكود", 80, 275, 13, Color.WHITE);
            box(canvas, 155, 248, 285, 292, 0x44FFFFFF);
            text(canvas, "لصق كود", 220, 275, 13, Color.WHITE);
        }

        private void box(Canvas canvas, float l, float t, float r, float b, int color) {
            paint.setColor(color);
            canvas.drawRoundRect(new RectF(l, t, r, b), 14, 14, paint);
        }

        private void text(Canvas canvas, String value, float x, float y, float size, int color) {
            paint.setColor(color);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(size);
            canvas.drawText(value, x, y, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() != MotionEvent.ACTION_UP) return true;
            float scale = getWidth() / 300f, x = event.getX() / scale, y = event.getY() / scale;
            if (y > 244) {
                if (x < 150) {
                    copy(activity, current);
                } else {
                    Map<String, String> pasted = paste(activity);
                    if (pasted == null) {
                        Toast.makeText(activity, "انسخ كود الترتيب أولا", Toast.LENGTH_SHORT).show();
                    } else {
                        use.layout(pasted);
                        dialog.dismiss();
                    }
                }
                return true;
            }
            int slot = (int) ((y - 55) / 62);
            if (y < 55 || slot >= SLOTS) return true;
            if (x < 100) {
                prefs(activity).edit().putString("slot" + slot, pack(current)).apply();
                Toast.makeText(activity, "تحفظ في ترتيب " + (slot + 1), Toast.LENGTH_SHORT).show();
                invalidate();
            } else if (x < 180) {
                String packed = prefs(activity).getString("slot" + slot, null);
                if (packed != null) {
                    use.layout(unpack(packed));
                    dialog.dismiss();
                }
            }
            return true;
        }
    }
}
