package app.morphe.extension.tiktok.inbox;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewParent;

/** Waves behind a sent voice message, only while it plays. TikTok's own bubble stays as it is. */
@SuppressWarnings("unused")
public final class GlassVoiceBubble extends Drawable implements Runnable {
    /** The waves stay this long after the last progress step, then are gone. */
    private static final long HOLD_MS = 500;
    private final Drawable original;
    private final VoiceWaves waves = new VoiceWaves();
    private final RectF box = new RectF();
    private final Path clip = new Path();
    private float progress = -1;
    private long movedAt = -HOLD_MS;

    private GlassVoiceBubble(Drawable original) {
        this.original = original;
    }

    public static void attach(View view) {
        // Voice messages keep TikTok's own look, with no waves drawn while they play.
        if (view != null) return;
        // After TikTok's own setup, and without losing the padding it chose.
        view.post(() -> {
            if (view.getBackground() instanceof GlassVoiceBubble) return;
            int left = view.getPaddingLeft(), top = view.getPaddingTop();
            int right = view.getPaddingRight(), bottom = view.getPaddingBottom();
            view.setBackground(new GlassVoiceBubble(view.getBackground()));
            view.setPadding(left, top, right, bottom);
        });
    }

    /** Called from TikTok's waveform setProgress. It only moves forward in small steps in playback. */
    public static void progress(View waveform, float value) {
        ViewParent parent = waveform.getParent();
        while (parent instanceof View) {
            Drawable background = ((View) parent).getBackground();
            if (background instanceof GlassVoiceBubble) {
                ((GlassVoiceBubble) background).onProgress(value);
                return;
            }
            parent = parent.getParent();
        }
    }

    private void onProgress(float value) {
        if (value >= 1f) {
            movedAt = -HOLD_MS;
        } else if (progress >= 0 && value > progress && value - progress < .35f) {
            movedAt = SystemClock.uptimeMillis();
        }
        progress = value;
        invalidateSelf();
    }

    @Override public void draw(Canvas canvas) {
        if (original != null) {
            original.setBounds(getBounds());
            original.draw(canvas);
        }
        long now = SystemClock.uptimeMillis();
        long idle = now - movedAt;
        box.set(getBounds());
        if (idle >= HOLD_MS || box.isEmpty()) return;
        float radius = Math.min(box.height() / 2, box.width() / 8);
        clip.reset();
        clip.addRoundRect(box, radius, radius, Path.Direction.CW);
        float fade = Math.min(1f, (HOLD_MS - idle) / 200f);
        waves.draw(canvas, box, clip, now / 1000f, 1f, fade);
        if (isVisible()) scheduleSelf(this, now + 16);
    }

    @Override public void run() {
        invalidateSelf();
    }

    @Override public void setAlpha(int alpha) {
        if (original != null) original.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter filter) {
        if (original != null) original.setColorFilter(filter);
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
