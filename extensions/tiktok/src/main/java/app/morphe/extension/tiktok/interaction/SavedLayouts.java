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
            setMeasuredDimension(width, width * 250 / 300);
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
