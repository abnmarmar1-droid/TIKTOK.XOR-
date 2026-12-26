package app.morphe.extension.tiktok.settings.preference;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.preference.Preference;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;

/** Sun / sunset / moon switch for the settings theme. Sunset means "Match TikTok". */
@SuppressWarnings("deprecation")
final class ThemeMoodPreference extends Preference {
    interface Listener { void onPicked(String value); }

    private static final String[] VALUES = {"light", "tiktok", "dark"};
    private static final String[] LABELS = {"Light", "Match TikTok", "Dark"};
    private final Listener listener;
    private int index;

    ThemeMoodPreference(Context context, String key, String value, Listener listener) {
        super(context);
        setKey(key);
        setPersistent(false);
        this.listener = listener;
        index = indexOf(value);
    }

    private static int indexOf(String value) {
        for (int i = 0; i < VALUES.length; i++) if (VALUES[i].equals(value)) return i;
        return 1;
    }

    void setValue(String value) {
        int next = indexOf(value);
        if (next != index) {
            index = next;
            notifyChanged();
        }
    }

    @Override protected View onCreateView(ViewGroup parent) {
        return new MoodView(getContext());
    }

    @Override protected void onBindView(View view) {
        ((MoodView) view).show(index);
    }

    private final class MoodView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF track = new RectF();
        private final float dp = getResources().getDisplayMetrics().density;
        private float position;
        private ValueAnimator animator;

        MoodView(Context context) {
            super(context);
            setClickable(true);
        }

        void show(int target) {
            if (animator != null) animator.cancel();
            position = target;
            setContentDescription(LABELS[target]);
            invalidate();
        }

        @Override protected void onMeasure(int width, int height) {
            setMeasuredDimension(MeasureSpec.getSize(width), Math.round(96 * dp));
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_UP && track.width() > 0) {
                int slot = (int) ((event.getX() - track.left) / (track.width() / 3));
                pick(Math.max(0, Math.min(2, slot)));
            }
            return true;
        }

        private void pick(int target) {
            if (target == index) return;
            index = target;
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            setContentDescription(LABELS[target]);
            if (animator != null) animator.cancel();
            animator = ValueAnimator.ofFloat(position, target);
            animator.setDuration(420);
            animator.setInterpolator(new OvershootInterpolator(1.1f));
            animator.addUpdateListener(a -> {
                position = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
            listener.onPicked(VALUES[target]);
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = Math.min(getWidth() - 32 * dp, 220 * dp), h = 76 * dp;
            float left = (getWidth() - w) / 2, top = (getHeight() - h) / 2;
            track.set(left, top, left + w, top + h);
            int from = blend(0xFFE6E0F8, 0xFF5E4675, 0xFF2D2740);
            int to = blend(0xFFC9B8F2, 0xFFE09A6A, 0xFF5B4A80);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(track.left, 0, track.right, 0, from, to, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(track, h / 2, h / 2, paint);
            paint.setShader(null);

            float slot = w / 3, cy = track.centerY();
            float knob = left + slot * (position + .5f);
            paint.setColor(blend(0xFFFFFFFF, 0xFF2E2238, 0xFF1A1A1C));
            paint.setShadowLayer(8 * dp, 0, 3 * dp, 0x55000000);
            canvas.drawCircle(knob, cy, 30 * dp, paint);
            paint.clearShadowLayer();

            for (int i = 0; i < 3; i++) {
                float cx = left + slot * (i + .5f);
                boolean on = Math.abs(position - i) < .5f;
                int idle = position < .5f ? 0xFF6B5B95 : 0xCCFFFFFF;
                int active = i == 0 ? 0xFFF0A24B : i == 1 ? 0xFFFFB070 : 0xFFD8CCFF;
                drawIcon(canvas, i, cx, cy, on ? active : idle, on);
            }
        }

        private void drawIcon(Canvas canvas, int which, float cx, float cy, int color, boolean on) {
            float u = dp * (on ? 1.35f : 1f);
            paint.setColor(color);
            paint.setStrokeWidth(1.6f * u);
            paint.setStrokeCap(Paint.Cap.ROUND);
            Paint.Style style = on ? Paint.Style.FILL : Paint.Style.STROKE;
            paint.setStyle(style);
            if (which == 0) {
                canvas.drawCircle(cx, cy, 4 * u, paint);
                paint.setStyle(Paint.Style.STROKE);
                for (int ray = 0; ray < 8; ray++) {
                    // Rays turn as the knob leaves the sun.
                    double a = Math.PI * ray / 4 + position * Math.PI / 2;
                    float x = (float) Math.cos(a), y = (float) Math.sin(a);
                    canvas.drawLine(cx + x * 7 * u, cy + y * 7 * u, cx + x * 9.5f * u, cy + y * 9.5f * u, paint);
                }
            } else if (which == 1) {
                canvas.drawArc(cx - 6 * u, cy - 5 * u, cx + 6 * u, cy + 7 * u, 180, 180, on, paint);
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawLine(cx - 9 * u, cy + 3 * u, cx + 9 * u, cy + 3 * u, paint);
                canvas.drawLine(cx - 5 * u, cy + 7 * u, cx + 5 * u, cy + 7 * u, paint);
            } else {
                Path moon = new Path();
                moon.addCircle(cx, cy, 8 * u, Path.Direction.CW);
                Path bite = new Path();
                bite.addCircle(cx + 4.5f * u, cy - 3.5f * u, 7 * u, Path.Direction.CW);
                moon.op(bite, Path.Op.DIFFERENCE);
                canvas.drawPath(moon, paint);
                if (on) {
                    canvas.drawCircle(cx + 8 * u, cy - 7 * u, 1.2f * u, paint);
                    canvas.drawCircle(cx + 10 * u, cy + u, .8f * u, paint);
                }
            }
        }

        private int blend(int light, int sunset, int dark) {
            float p = Math.max(0, Math.min(2, position));
            int a = p <= 1 ? light : sunset, b = p <= 1 ? sunset : dark;
            float t = p <= 1 ? p : p - 1;
            int out = 0;
            for (int shift = 0; shift <= 24; shift += 8) {
                int x = (a >>> shift) & 255, y = (b >>> shift) & 255;
                out |= Math.round(x + (y - x) * t) << shift;
            }
            return out;
        }
    }
}
