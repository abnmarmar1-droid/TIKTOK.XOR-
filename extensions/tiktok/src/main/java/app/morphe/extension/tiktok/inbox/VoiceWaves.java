package app.morphe.extension.tiktok.inbox;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;

/** The glowing waves of the reference clip: colored humps that add up to white. */
final class VoiceWaves {
    // Blue, magenta, green, yellow, then the white body in front.
    private static final int[] COLORS = {0xFF1438FF, 0xFFC414FF, 0xFF00FF22, 0xFFFFF200, 0xFFF4FFFF};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint layer = new Paint();
    private final Path path = new Path();

    VoiceWaves() {
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
    }

    /** level 0..1 sets the height; alpha 0..1 fades the whole group. */
    void draw(Canvas canvas, RectF box, Path clip, float t, float level, float alpha) {
        float w = box.width(), h = box.height();
        int save = canvas.save();
        canvas.clipPath(clip);
        layer.setAlpha((int) (255 * alpha));
        canvas.saveLayer(box, layer);
        paint.setMaskFilter(new BlurMaskFilter(Math.max(1f, h * .035f), BlurMaskFilter.Blur.NORMAL));
        for (int i = 0; i < COLORS.length; i++) {
            boolean body = i == COLORS.length - 1;
            float speed = 1.1f + i * .37f;
            float center = .5f + .34f * (float) Math.sin(t * speed + i * 1.7f);
            float second = .5f + .40f * (float) Math.cos(t * speed * .73f + i * 2.9f);
            float height = h * (body ? .24f : .38f) * (.55f + .45f * level)
                    * (.8f + .2f * (float) Math.sin(t * 2.3f + i));
            path.reset();
            path.moveTo(box.left, box.bottom + h * .1f);
            for (int step = 0; step <= 32; step++) {
                float x = step / 32f;
                float y = Math.max(hump(x, center, .2f), .7f * hump(x, second, .16f));
                path.lineTo(box.left + w * x, box.bottom - h * .04f - height * y);
            }
            path.lineTo(box.right, box.bottom + h * .1f);
            path.close();
            paint.setColor(COLORS[i]);
            canvas.drawPath(path, paint);
        }
        canvas.restoreToCount(save);
    }

    private static float hump(float x, float center, float width) {
        float d = (x - center) / width;
        return (float) Math.exp(-d * d);
    }
}
