package app.morphe.extension.tiktok.inbox;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.util.List;

/** The reference clip while recording: glass capsule, four bars that follow the voice, waves. */
@SuppressWarnings("unused")
public final class GlassRecordBar extends Drawable implements Runnable {
    private static final float[] SHAPE = {.8f, 1f, .92f, .85f};
    private final VoiceWaves waves = new VoiceWaves();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final RectF bar = new RectF();
    private final Path clip = new Path();
    private float target, level;

    public static void attach(View root) {
        if (root == null || !app.morphe.extension.tiktok.settings.Settings.GLASS_EFFECTS.get()) return;
        root.post(() -> {
            if (root.getBackground() instanceof GlassRecordBar) return;
            int left = root.getPaddingLeft(), top = root.getPaddingTop();
            int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
            root.setBackground(new GlassRecordBar());
            root.setPadding(left, top, right, bottom);
        });
    }

    /** Called with the newest microphone samples, each 0..1. */
    public static void level(View liveWave, List<?> samples) {
        if (samples == null || samples.isEmpty()) return;
        Object last = samples.get(samples.size() - 1);
        if (!(last instanceof Number)) return;
        ViewParent parent = liveWave.getParent();
        while (parent instanceof View) {
            View view = (View) parent;
            if (view.getBackground() instanceof GlassRecordBar) {
                GlassRecordBar glass = (GlassRecordBar) view.getBackground();
                glass.target = Math.max(0f, Math.min(1f, ((Number) last).floatValue()));
                // The bars take the place of TikTok's dots, and its panels must not cover the glass.
                view.post(() -> {
                    liveWave.setAlpha(0f);
                    clearPanels((ViewGroup) view, view.getWidth());
                    glass.invalidateSelf();
                });
                return;
            }
            parent = parent.getParent();
        }
    }

    private static void clearPanels(ViewGroup group, int width) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ViewGroup && child.getWidth() >= width * .8f) {
                child.setBackground(null);
                clearPanels((ViewGroup) child, width);
            }
        }
    }

    @Override public void draw(Canvas canvas) {
        box.set(getBounds());
        if (box.isEmpty()) return;
        float w = box.width(), h = box.height(), radius = h / 2;
        long now = SystemClock.uptimeMillis();
        float t = now / 1000f;
        level += (target - level) * .25f;
        clip.reset();
        clip.addRoundRect(box, radius, radius, Path.Direction.CW);

        // Frosted body.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                new int[]{0xE66FA9BC, 0xE6344650, 0xE62A3A44}, null, Shader.TileMode.CLAMP));
        canvas.drawPath(clip, paint);
        paint.setShader(null);
        // Ribbed glass.
        int save = canvas.save();
        canvas.clipPath(clip);
        float rib = Math.max(4f, h / 12);
        paint.setColor(0x14FFFFFF);
        for (float x = box.left; x < box.right; x += rib) {
            canvas.drawRect(x, box.top, x + rib * .4f, box.bottom, paint);
        }
        canvas.restoreToCount(save);

        waves.draw(canvas, box, clip, t, level, 1f);

        float barWidth = h * .17f, gap = h * .08f;
        float x = box.centerX() - (barWidth * 4 + gap * 3) / 2;
        float middle = box.top + h * .45f;
        paint.setColor(0xFFDCFFFF);
        for (int i = 0; i < SHAPE.length; i++) {
            float wobble = .75f + .25f * (float) Math.sin(t * 9 + i * 1.9f);
            float height = barWidth + (h * .62f - barWidth) * level * SHAPE[i] * wobble;
            bar.set(x, middle - height / 2, x + barWidth, middle + height / 2);
            canvas.drawRoundRect(bar, barWidth / 2, barWidth / 2, paint);
            x += barWidth + gap;
        }

        // Dark rim.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        paint.setColor(0x99101820);
        box.inset(1, 1);
        canvas.drawRoundRect(box, radius, radius, paint);
        if (isVisible()) scheduleSelf(this, now + 16);
    }

    @Override public void run() {
        invalidateSelf();
    }

    @Override public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
