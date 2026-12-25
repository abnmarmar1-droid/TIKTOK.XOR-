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

/** Glass capsule with moving colored waves behind a voice message in a chat. */
@SuppressWarnings("unused")
public final class GlassVoiceBubble extends Drawable implements Runnable {
    private static final int[] WAVES = {0xB02F5BFF, 0xB0D44CFF, 0xB000D418, 0xB0FFEA00, 0x907CEBFF};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF capsule = new RectF();
    private final Path clip = new Path();
    private final Path wave = new Path();

    public static void attach(View view) {
        if (view == null || !app.morphe.extension.tiktok.settings.Settings.GLASS_EFFECTS.get()) return;
        // After TikTok's own setup, and without losing the padding it chose.
        view.post(() -> {
            if (view.getBackground() instanceof GlassVoiceBubble) return;
            int left = view.getPaddingLeft(), top = view.getPaddingTop();
            int right = view.getPaddingRight(), bottom = view.getPaddingBottom();
            view.setBackground(new GlassVoiceBubble());
            view.setPadding(left, top, right, bottom);
        });
    }

    @Override public void draw(Canvas canvas) {
        capsule.set(getBounds());
        float w = capsule.width(), h = capsule.height();
        if (w <= 0 || h <= 0) return;
        float t = SystemClock.uptimeMillis() / 1000f;
        float radius = Math.min(h / 2, w / 8);
        clip.reset();
        clip.addRoundRect(capsule, radius, radius, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(clip);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x80203848);
        canvas.drawRect(capsule, paint);
        for (int i = 0; i < WAVES.length; i++) {
            float base = capsule.top + h * (.74f + i * .05f);
            wave.reset();
            wave.moveTo(capsule.left, capsule.bottom);
            for (int step = 0; step <= 24; step++) {
                double phase = step / 24.0 * Math.PI * 2 + t * (1.3 + i * .35) * (i % 2 == 0 ? 1 : -1) + i;
                wave.lineTo(capsule.left + w * step / 24, base + (float) Math.sin(phase) * h * .1f);
            }
            wave.lineTo(capsule.right, capsule.bottom);
            wave.close();
            paint.setColor(WAVES[i]);
            canvas.drawPath(wave, paint);
        }
        canvas.restoreToCount(save);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        paint.setColor(0xFFFFFFFF);
        paint.setShader(new LinearGradient(0, capsule.top, 0, capsule.bottom,
                0xCCFFFFFF, 0x22FFFFFF, Shader.TileMode.CLAMP));
        capsule.inset(1, 1);
        canvas.drawRoundRect(capsule, radius, radius, paint);
        paint.setShader(null);
        // About 30 frames a second. A detached or hidden view ignores this, which stops the loop.
        if (isVisible()) scheduleSelf(this, SystemClock.uptimeMillis() + 33);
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
