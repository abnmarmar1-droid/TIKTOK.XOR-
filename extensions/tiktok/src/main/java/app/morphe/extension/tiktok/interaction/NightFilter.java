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

import java.util.Calendar;
import java.util.Locale;

import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** A warm tint over TikTok between two hours, and the glass page that sets it. */
public final class NightFilter {
    private NightFilter() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("tiktokxor_night", Context.MODE_PRIVATE);
    }

    static boolean on(Context context) {
        return prefs(context).getBoolean("on", false);
    }

    /** Draws the tint if it is time. True while the filter is switched on, so the caller checks again. */
    static boolean draw(Context context, Canvas canvas) {
        SharedPreferences p = prefs(context);
        if (!p.getBoolean("on", false)) return false;
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int from = p.getInt("from", 20), to = p.getInt("to", 7);
        // The same hour at both ends means all day; a later start than end runs over midnight.
        boolean now = from == to || (from < to ? hour >= from && hour < to : hour >= from || hour < to);
        if (now) canvas.drawColor(Color.argb(p.getInt("strength", 35) * 128 / 100, 255, 120, 0));
        return true;
    }

    public static void show(final Activity activity) {
        if (activity == null) return;
        ButtonMover.install(activity);
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(new Page(activity, dialog));
        dialog.setOnDismissListener(d -> ButtonMover.refresh(activity));
        dialog.show();
        SettingsUi.styleFramedDialog(dialog);
    }

    /** Drawn on a 300 by 320 board: switch, start and end hour, strength, done. */
    private static final class Page extends View {
        private final AlertDialog dialog;
        private final SharedPreferences p;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean sliding;

        Page(Context context, AlertDialog dialog) {
            super(context);
            this.dialog = dialog;
            p = prefs(context);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(width, width * 320 / 300);
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.scale(getWidth() / 300f, getWidth() / 300f);
            text(canvas, "فلتر الليل", 215, 38, 20);
            boolean on = p.getBoolean("on", false);
            box(canvas, 25, 18, 87, 50, on ? 0xFF34C759 : 0x55FFFFFF);
            dot(canvas, on ? 71 : 41, 34, 13);
            hourRow(canvas, 100, "من", p.getInt("from", 20));
            hourRow(canvas, 160, "إلى", p.getInt("to", 7));
            int strength = p.getInt("strength", 35);
            box(canvas, 30, 217, 270, 225, 0x55FFFFFF);
            box(canvas, 30, 217, 30 + strength * 2.4f, 225, 0xFFFF9500);
            dot(canvas, 30 + strength * 2.4f, 221, 12);
            box(canvas, 90, 262, 210, 304, 0xFFFE2C55);
            text(canvas, "✓", 150, 291, 22);
        }

        private void hourRow(Canvas canvas, float y, String label, int hour) {
            text(canvas, label, 260, y + 7, 17);
            box(canvas, 30, y - 20, 70, y + 20, 0x33FFFFFF);
            text(canvas, "−", 50, y + 8, 22);
            text(canvas, String.format(Locale.ROOT, "%02d:00", hour), 120, y + 8, 22);
            box(canvas, 170, y - 20, 210, y + 20, 0x33FFFFFF);
            text(canvas, "+", 190, y + 8, 22);
        }

        private void box(Canvas canvas, float l, float t, float r, float b, int color) {
            paint.setColor(color);
            canvas.drawRoundRect(new RectF(l, t, r, b), (b - t) / 2, (b - t) / 2, paint);
        }

        private void dot(Canvas canvas, float x, float y, float radius) {
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, radius, paint);
        }

        private void text(Canvas canvas, String value, float x, float y, float size) {
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(size);
            canvas.drawText(value, x, y, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float scale = getWidth() / 300f, x = event.getX() / scale, y = event.getY() / scale;
            int action = event.getAction();
            if (action == MotionEvent.ACTION_DOWN) {
                sliding = y > 200 && y < 245;
                if (sliding && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (sliding) {
                p.edit().putInt("strength", Math.round(Math.max(5, Math.min(100, (x - 30) / 2.4f)))).apply();
            } else if (action == MotionEvent.ACTION_UP) {
                if (y < 65 && x < 100) p.edit().putBoolean("on", !p.getBoolean("on", false)).apply();
                else if (y > 75 && y < 125) step("from", 20, x);
                else if (y > 135 && y < 185) step("to", 7, x);
                else if (y > 255) dialog.dismiss();
            }
            invalidate();
            return true;
        }

        private void step(String key, int fallback, float x) {
            int by = x < 85 ? -1 : x > 155 && x < 225 ? 1 : 0;
            if (by != 0) p.edit().putInt(key, (p.getInt(key, fallback) + by + 24) % 24).apply();
        }
    }
}
