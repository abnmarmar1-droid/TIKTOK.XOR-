package app.morphe.extension.tiktok.inbox;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.*;

import app.morphe.extension.tiktok.settings.Settings;

/** Chat screen look: split glass header, glass composer and shortcuts, no fades. */
@SuppressWarnings("unused")
public final class ChatLook {
    private static final Set<View> ROOTS = Collections.newSetFromMap(new WeakHashMap<>());

    /** Called with the mic button and with the shortcut row; both only exist in a chat. */
    public static void composer(View mic) { watch(mic, false); }

    public static void shortcuts(View row) { watch(row, true); }

    private static void watch(View anchor, boolean row) {
        if (anchor == null) return;
        anchor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            private ViewTreeObserver.OnPreDrawListener listener;
            private long last;

            @Override public void onViewAttachedToWindow(View view) {
                listener = () -> {
                    long now = SystemClock.uptimeMillis();
                    if (now - last > 250) {
                        last = now;
                        if (row) styleRow(view);
                        else style(view);
                    }
                    return true;
                };
                view.getViewTreeObserver().addOnPreDrawListener(listener);
            }

            @Override public void onViewDetachedFromWindow(View view) {
                view.getViewTreeObserver().removeOnPreDrawListener(listener);
            }
        });
    }

    private static void style(View mic) {
        View root = mic.getRootView();
        float dp = mic.getResources().getDisplayMetrics().density;
        if (Settings.CHAT_GLASS_COMPOSER.get()) {
            for (ViewParent p = mic.getParent(); p instanceof View; p = p.getParent()) {
                View view = (View) p;
                if (view.getBackground() != null && view.getWidth() > root.getWidth() * .6f
                        && view.getHeight() <= 72 * dp) {
                    glass(view);
                    break;
                }
            }
        }
        boolean header = Settings.CHAT_GLASS_HEADER.get();
        boolean clear = Settings.CHAT_NO_FADE.get();
        if (header || clear) walk(root, root, dp, header, clear);
    }

    private static void walk(View view, View root, float dp, boolean header, boolean clear) {
        if (view.getVisibility() != View.VISIBLE) return;
        String name = view.getClass().getSimpleName();
        int[] at = new int[2];
        view.getLocationInWindow(at);
        boolean wide = view.getWidth() >= root.getWidth() * .95f;
        boolean edge = at[1] < 140 * dp || at[1] + view.getHeight() > root.getHeight() - 200 * dp;
        if (clear) {
            view.setVerticalFadingEdgeEnabled(false);
            // A fade is a plain full width strip at the top or the bottom.
            if (wide && edge && view.getHeight() < 200 * dp && (view.getClass() == View.class
                    || name.contains("Gradient") || name.contains("Fade") || name.contains("Mask"))) {
                view.setAlpha(0f);
            }
        }
        if (header && name.contains("NavBar") && at[1] < 120 * dp && wide) {
            if (!(view.getForeground() instanceof Header) && !(view.getBackground() instanceof Header)) {
                view.setBackground(new Header((ViewGroup) view));
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                walk(group.getChildAt(i), root, dp, header, clear);
            }
        }
    }

    private static void styleRow(View view) {
        if (!Settings.CHAT_GLASS_SHORTCUTS.get()) return;
        if (Settings.CHAT_NO_FADE.get()) view.setBackground(null);
        chips(view, view.getResources().getDisplayMetrics().density);
    }

    private static void chips(View view, float dp) {
        if (view.getBackground() != null && view.isClickable() && view.getHeight() <= 52 * dp) {
            glass(view);
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) chips(group.getChildAt(i), dp);
        }
    }

    private static void glass(View view) {
        if (view.getBackground() instanceof Glass) return;
        int l = view.getPaddingLeft(), t = view.getPaddingTop();
        int r = view.getPaddingRight(), b = view.getPaddingBottom();
        view.setBackground(new Glass());
        view.setPadding(l, t, r, b);
    }

    /** Smoked glass: see-through body, lit top edge. White text stays readable on it. */
    private static void pane(Canvas canvas, Paint paint, RectF box) {
        float radius = box.height() / 2;
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x73101418);
        canvas.drawRoundRect(box, radius, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        paint.setColor(Color.WHITE);
        paint.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                new int[]{0x99FFFFFF, 0x14FFFFFF, 0x4DFFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(box, radius, radius, paint);
    }

    private static class Glass extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override public void draw(Canvas canvas) {
            RectF box = new RectF(getBounds());
            box.inset(1, 1);
            pane(canvas, paint, box);
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Separate panes, as in Telegram: back, avatar with name, actions. */
    private static final class Header extends Glass {
        private final ViewGroup bar;

        Header(ViewGroup bar) { this.bar = bar; }

        @Override public void draw(Canvas canvas) {
            List<Rect> parts = new ArrayList<>();
            collect(bar, parts);
            if (parts.isEmpty()) return;
            Collections.sort(parts, (a, b) -> a.left - b.left);
            float dp = bar.getResources().getDisplayMetrics().density;
            List<Rect> groups = new ArrayList<>();
            Rect group = null;
            for (Rect part : parts) {
                boolean atEdge = part.width() < 48 * dp
                        && (part.left < 40 * dp || part.right > bar.getWidth() - 40 * dp);
                boolean backSide = atEdge && (part.right > bar.getWidth() - 40 * dp);
                if (group != null && !backSide && part.left - group.right < 28 * dp) {
                    group.union(part);
                } else {
                    group = new Rect(part);
                    groups.add(group);
                }
            }
            for (Rect g : groups) {
                float half = 22 * dp, middle = g.exactCenterY();
                float side = Math.max(g.width() / 2f + 8 * dp, half);
                pane(canvas, paint, new RectF(g.exactCenterX() - side, middle - half,
                        g.exactCenterX() + side, middle + half));
            }
        }

        private void collect(View view, List<Rect> out) {
            if (view.getVisibility() != View.VISIBLE) return;
            if ((view instanceof ImageView || view instanceof TextView)
                    && view.getWidth() > 0 && view.getHeight() > 0) {
                Rect r = new Rect(0, 0, view.getWidth(), view.getHeight());
                bar.offsetDescendantRectToMyCoords(view, r);
                out.add(r);
            } else if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), out);
            }
        }
    }
}
