package app.morphe.extension.tiktok.inbox;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewTreeObserver;

import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.tiktok.settings.Settings;

/**
 * Replaces the whole bubble of a text or voice message with glass, whichever bubble style
 * TikTok picked for it. Only this phone sees it.
 */
@SuppressWarnings("unused")
public final class GlassChatBubble {
    private static final Map<View, Boolean> WATCHED = new WeakHashMap<>();

    private GlassChatBubble() {
    }

    /** Whether glass stands in for the message style, so TikTok's painter can stand aside. */
    public static boolean replacesStyle() {
        return Settings.CHAT_GLASS_BUBBLES.get();
    }

    /** Called with the bubble's view each time TikTok is about to paint its style. */
    public static void attach(View bubble) {
        if (bubble == null || !Settings.CHAT_GLASS_BUBBLES.get() || WATCHED.put(bubble, Boolean.TRUE) != null) return;
        Keeper keeper = new Keeper(bubble);
        bubble.addOnAttachStateChangeListener(keeper);
        if (bubble.isAttachedToWindow()) keeper.onViewAttachedToWindow(bubble);
    }

    /** Keeps the message's text readable on glass, whatever color its style used. */
    static void readable(View view) {
        ChatNotices.recolor(view);
    }

    /**
     * TikTok sets some styles later, once their picture has loaded, so the glass is checked
     * before every frame instead of being set once.
     */
    private static final class Keeper
            implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
        private final View bubble;
        private ViewTreeObserver observer;
        private Glass glass;

        Keeper(View bubble) {
            this.bubble = bubble;
        }

        @Override public void onViewAttachedToWindow(View view) {
            if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
            observer = view.getViewTreeObserver();
            observer.addOnPreDrawListener(this);
        }

        @Override public void onViewDetachedFromWindow(View view) {
            if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
            observer = null;
        }

        @Override public boolean onPreDraw() {
            if (!Settings.CHAT_GLASS_BUBBLES.get()) return true;
            readable(bubble);
            Drawable current = bubble.getBackground();
            if (glass != null && current == glass) return true;
            if (bubble.getWidth() <= 0 || bubble.getHeight() <= 0) return true;
            if (glass == null) glass = new Glass(bubble.getResources().getDisplayMetrics().density);
            int l = bubble.getPaddingLeft(), t = bubble.getPaddingTop();
            int r = bubble.getPaddingRight(), b = bubble.getPaddingBottom();
            bubble.setBackgroundTintList(null);
            bubble.setBackground(glass);
            bubble.setPadding(l, t, r, b);
            return true;
        }
    }

    /** The same body and lit rim as the chat's header panes, */
    static final class Glass extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final float dp;
        Glass(float dp) {
            this.dp = dp;
        }

        @Override public void draw(Canvas canvas) {
            box.set(getBounds());
            float stroke = Math.max(2f, 1.2f * dp);
            box.inset(stroke / 2f, stroke / 2f);
            if (box.width() <= 0 || box.height() <= 0) return;
            float radius = Math.min(box.height() / 2f, 22 * dp);

            // The header's tint over its live backdrop: thin, so the wallpaper shows through.
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(0x3D12161E);
            canvas.drawRoundRect(box, radius, radius, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setColor(Color.WHITE);
            paint.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                    new int[]{0xB3FFFFFF, 0x24FFFFFF, 0x66FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(box, radius, radius, paint);
        }

        /** No padding of its own: the bubble keeps the one TikTok chose. */
        @Override public boolean getPadding(Rect padding) {
            return false;
        }

        @Override public void setAlpha(int alpha) {
        }

        @Override public void setColorFilter(ColorFilter filter) {
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
