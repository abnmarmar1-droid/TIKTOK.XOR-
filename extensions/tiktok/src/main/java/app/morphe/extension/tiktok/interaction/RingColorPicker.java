package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import app.morphe.extension.tiktok.settings.Settings;
import app.morphe.extension.tiktok.settings.SettingsStatus;
import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** One glass page to pick both colors of the story ring. */
public final class RingColorPicker {
    private RingColorPicker() {}

    public static void show(Activity activity) {
        if (activity == null) return;
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(new Page(activity, dialog));
        dialog.show();
        SettingsUi.styleFramedDialog(dialog);
    }

    private static int parse(String value, int fallback) {
        try {
            return value.startsWith("#") ? Color.parseColor(value) : fallback;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    /** Drawn on a 300 by 420 board: preview and two swatches, shade square, hue bar, buttons. */
    private static final class Page extends View {
        private final Activity activity;
        private final AlertDialog dialog;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[][] hsv = new float[2][3];
        private int editing, dragging;

        Page(Activity activity, AlertDialog dialog) {
            super(activity);
            this.activity = activity;
            this.dialog = dialog;
            Color.colorToHSV(parse(Settings.STORY_RING_COLOR.get(), 0xFF25F4EE), hsv[0]);
            Color.colorToHSV(parse(Settings.STORY_RING_COLOR_2.get(), 0xFFFE2C55), hsv[1]);
            // Shaders on shapes need software drawing on older Android versions.
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(width, width * 420 / 300);
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.scale(getWidth() / 300f, getWidth() / 300f);
            int first = Color.HSVToColor(hsv[0]), second = Color.HSVToColor(hsv[1]);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(7);
            paint.setShader(new SweepGradient(150, 55, new int[]{first, second, first}, null));
            canvas.drawCircle(150, 55, 38, paint);
            paint.setShader(null);
            for (int i = 0; i < 2; i++) {
                float x = i == 0 ? 55 : 245;
                dot(canvas, x, 55, 22, i == 0 ? first : second);
                if (i == editing) ring(canvas, x, 55, 27);
            }
            // Saturation left to right, brightness top to bottom.
            RectF square = new RectF(20, 115, 280, 300);
            paint.setStyle(Paint.Style.FILL);
            int hue = Color.HSVToColor(new float[]{hsv[editing][0], 1, 1});
            paint.setShader(new LinearGradient(20, 0, 280, 0, Color.WHITE, hue, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(square, 12, 12, paint);
            paint.setShader(new LinearGradient(0, 115, 0, 300, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(square, 12, 12, paint);
            paint.setShader(new LinearGradient(20, 0, 280, 0, new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00,
                    0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000}, null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(new RectF(20, 318, 280, 342), 12, 12, paint);
            paint.setShader(null);
            ring(canvas, 20 + hsv[editing][1] * 260, 115 + (1 - hsv[editing][2]) * 185, 10);
            ring(canvas, 20 + hsv[editing][0] / 360 * 260, 330, 13);
            button(canvas, 75, 0x33FFFFFF, "✕");
            button(canvas, 150, 0x33FFFFFF, "↺");
            button(canvas, 225, 0xFFFE2C55, "✓");
        }

        private void dot(Canvas canvas, float x, float y, float radius, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawCircle(x, y, radius, paint);
        }

        private void ring(Canvas canvas, float x, float y, float radius) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, radius, paint);
        }

        private void button(Canvas canvas, float x, int color, String icon) {
            dot(canvas, x, 385, 24, color);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(22);
            canvas.drawText(icon, x, 393, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float scale = getWidth() / 300f;
            float x = event.getX() / scale, y = event.getY() / scale;
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                dragging = y > 105 && y < 308 ? 1 : y >= 308 && y < 355 ? 2 : 0;
                if (y < 95 && x < 100) editing = 0;
                if (y < 95 && x > 200) editing = 1;
            }
            float across = Math.max(0, Math.min(1, (x - 20) / 260));
            if (dragging == 1) {
                hsv[editing][1] = across;
                hsv[editing][2] = 1 - Math.max(0, Math.min(1, (y - 115) / 185));
            } else if (dragging == 2) {
                hsv[editing][0] = across * 359;
            } else if (event.getAction() == MotionEvent.ACTION_UP && y > 355) {
                if (x < 112) dialog.dismiss();
                else if (x < 188) save("stock", "stock");
                else save(hex(hsv[0]), hex(hsv[1]));
            }
            invalidate();
            return true;
        }

        private static String hex(float[] value) {
            return String.format(java.util.Locale.ROOT, "#%06X", Color.HSVToColor(value) & 0xFFFFFF);
        }

        private void save(String first, String second) {
            Settings.STORY_RING_COLOR.save(first);
            Settings.STORY_RING_COLOR_2.save(second);
            dialog.dismiss();
            // TikTok builds its ring colors once per start.
            Context context = activity;
            Toast.makeText(context, SettingsStatus.storyRingColorEnabled
                    ? "أعد تشغيل التطبيق" : "طبّق باتش Hide inbox items", Toast.LENGTH_LONG).show();
        }
    }
}
