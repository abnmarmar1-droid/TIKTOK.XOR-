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
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import app.morphe.extension.tiktok.settings.Settings;

/** Chat screen look: split glass header, glass composer and shortcuts, no fades. */
@SuppressWarnings("unused")
public final class ChatLook {
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());

    /** Called with the mic button and with the shortcut row; both only exist in a chat. */
    public static void composer(View mic) { watch(mic, false); }

    public static void shortcuts(View row) { watch(row, true); }

    private static void watch(View anchor, boolean row) {
        if (anchor == null) return;
        synchronized (WATCHED) {
            if (!WATCHED.add(anchor)) return;
        }
        final Runnable apply = () -> {
            if (row) styleRow(anchor);
            else style(anchor);
        };
        final View.OnAttachStateChangeListener attach = new View.OnAttachStateChangeListener() {
            private ViewTreeObserver.OnPreDrawListener listener;
            private long last;

            @Override public void onViewAttachedToWindow(View view) {
                if (listener != null) return;
                listener = () -> {
                    long now = SystemClock.uptimeMillis();
                    if (now - last > 200) {
                        last = now;
                        if (row) styleRow(view);
                        else style(view);
                    }
                    return true;
                };
                view.getViewTreeObserver().addOnPreDrawListener(listener);
                view.post(apply);
            }

            @Override public void onViewDetachedFromWindow(View view) {
                if (listener != null) {
                    ViewTreeObserver observer = view.getViewTreeObserver();
                    if (observer.isAlive()) observer.removeOnPreDrawListener(listener);
                    listener = null;
                }
            }
        };
        anchor.addOnAttachStateChangeListener(attach);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && anchor.isAttachedToWindow()) {
            attach.onViewAttachedToWindow(anchor);
        }
        anchor.post(apply);
    }

    private static void style(View mic) {
        View root = mic.getRootView();
        if (root == null || root.getWidth() <= 0 || root.getHeight() <= 0) return;
        float dp = mic.getResources().getDisplayMetrics().density;
        boolean wantComposer = Settings.CHAT_GLASS_COMPOSER.get();
        boolean wantHeader = Settings.CHAT_GLASS_HEADER.get();
        boolean wantClear = Settings.CHAT_NO_FADE.get();

        if (wantComposer) {
            View pill = findComposerPill(mic, root, dp);
            if (pill != null) {
                glass(pill, dp);
            }
        }
        if (wantHeader || wantClear) {
            walk(root, root, dp, wantHeader, wantClear);
        }
    }

    private static View findComposerPill(View mic, View root, float dp) {
        View fallback = null;
        for (ViewParent p = mic.getParent(); p instanceof View; p = p.getParent()) {
            View view = (View) p;
            int w = view.getWidth();
            int h = view.getHeight();
            if (w <= root.getWidth() * 0.45f) continue;
            if (h < 30 * dp || h > 92 * dp) continue;
            Drawable bg = view.getBackground();
            if (bg != null) {
                return view;
            }
            if (fallback == null && view instanceof ViewGroup && containsEditText((ViewGroup) view)) {
                fallback = view;
            }
        }
        return fallback;
    }

    private static boolean containsEditText(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof EditText) return true;
            if (child instanceof ViewGroup && containsEditText((ViewGroup) child)) return true;
        }
        return false;
    }

    private static void walk(View view, View root, float dp, boolean header, boolean clear) {
        if (view.getVisibility() != View.VISIBLE) return;
        int w = view.getWidth();
        int h = view.getHeight();
        if (w <= 0 || h <= 0) return;

        String name = view.getClass().getSimpleName();
        int[] at = new int[2];
        view.getLocationInWindow(at);
        boolean wide = w >= root.getWidth() * 0.88f;
        boolean topEdge = at[1] >= 0 && at[1] < 150 * dp;
        boolean bottomEdge = at[1] + h > root.getHeight() - 220 * dp;

        if (clear) {
            view.setVerticalFadingEdgeEnabled(false);
            if (wide && (topEdge || bottomEdge) && h < 220 * dp) {
                Drawable bg = view.getBackground();
                boolean looksLikeFade = bg instanceof GradientDrawable
                        || name.contains("Gradient")
                        || name.contains("Fade")
                        || name.contains("Mask")
                        || name.contains("Blur")
                        || (view.getClass() == View.class && bg != null);
                if (looksLikeFade) {
                    if (view instanceof ViewGroup) {
                        if (!(bg instanceof Header)) view.setBackground(null);
                    } else {
                        view.setAlpha(0f);
                    }
                }
            }
        }

        if (header && wide && topEdge && h >= 36 * dp && h <= 120 * dp && view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            boolean headerByName = name.contains("NavBar")
                    || name.contains("NavigationBar")
                    || name.contains("TitleBar")
                    || name.contains("Header");
            if (headerByName || looksLikeChatHeader(group, dp)) {
                Drawable bg = view.getBackground();
                if (!(bg instanceof Header)) {
                    if (clear) {
                        // Also clear any solid background directly behind this header bar.
                        ViewParent parent = view.getParent();
                        if (parent instanceof View) {
                            View pv = (View) parent;
                            Drawable pbg = pv.getBackground();
                            if (pv.getHeight() <= 160 * dp
                                    && (pbg instanceof GradientDrawable || pbg instanceof ColorDrawable)) {
                                pv.setBackground(null);
                            }
                        }
                    }
                    view.setBackground(new Header(group, dp));
                }
                return;
            }
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                walk(group.getChildAt(i), root, dp, header, clear);
            }
        }
    }

    private static boolean looksLikeChatHeader(ViewGroup group, float dp) {
        int[] counts = new int[2]; // [textCount, imageCount]
        countHeaderWidgets(group, counts, 0);
        return counts[0] >= 1 && counts[1] >= 2 && group.getHeight() <= 96 * dp;
    }

    private static void countHeaderWidgets(View view, int[] counts, int depth) {
        if (depth > 5 || view.getVisibility() != View.VISIBLE) return;
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (text != null && text.length() > 0) counts[0]++;
        } else if (view instanceof ImageView && view.getWidth() > 0 && view.getHeight() > 0) {
            counts[1]++;
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                countHeaderWidgets(group.getChildAt(i), counts, depth + 1);
            }
        }
    }

    private static void styleRow(View view) {
        float dp = view.getResources().getDisplayMetrics().density;
        if (Settings.CHAT_NO_FADE.get()) {
            Drawable bg = view.getBackground();
            if (!(bg instanceof Glass)) view.setBackground(null);
        }
        if (Settings.CHAT_GLASS_SHORTCUTS.get()) {
            chips(view, dp, 0);
        }
    }

    private static void chips(View view, float dp, int depth) {
        if (view.getVisibility() != View.VISIBLE || depth > 8) return;
        int w = view.getWidth();
        int h = view.getHeight();
        Drawable bg = view.getBackground();
        if (bg != null && !(bg instanceof Glass) && w >= 28 * dp && h >= 22 * dp && h <= 58 * dp) {
            View root = view.getRootView();
            boolean notFullWidth = root == null || w < root.getWidth() * 0.85f;
            if (notFullWidth && (view.isClickable()
                    || bg instanceof GradientDrawable
                    || bg instanceof ColorDrawable
                    || view.getClass().getSimpleName().contains("Button"))) {
                glass(view, dp);
                return;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                chips(group.getChildAt(i), dp, depth + 1);
            }
        }
    }

    private static void glass(View view, float dp) {
        if (view.getBackground() instanceof Glass) return;
        int l = view.getPaddingLeft(), t = view.getPaddingTop();
        int r = view.getPaddingRight(), b = view.getPaddingBottom();
        view.setBackground(new Glass(dp));
        view.setPadding(l, t, r, b);
    }

    /** Smoked liquid glass: translucent dark body with crisp lit top specular edge. */
    private static void pane(Canvas canvas, Paint paint, RectF box, float dp) {
        if (box.width() <= 0 || box.height() <= 0) return;
        float radius = box.height() / 2f;
        float strokeW = Math.max(2f, 1.2f * dp);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x7812161E);
        canvas.drawRoundRect(box, radius, radius, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(strokeW);
        paint.setColor(Color.WHITE);
        paint.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                new int[]{0xB3FFFFFF, 0x24FFFFFF, 0x66FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(box, radius, radius, paint);
    }

    private static class Glass extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float dp;

        Glass(float dp) { this.dp = dp; }

        @Override public void draw(Canvas canvas) {
            RectF box = new RectF(getBounds());
            float inset = Math.max(1f, 0.75f * dp);
            box.inset(inset, inset);
            pane(canvas, paint, box, dp);
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Separate panes, as in Telegram: back, avatar with name, actions. */
    private static final class Header extends Glass {
        private final ViewGroup bar;

        Header(ViewGroup bar, float dp) {
            super(dp);
            this.bar = bar;
        }

        @Override public void draw(Canvas canvas) {
            List<Rect> parts = new ArrayList<>();
            collect(bar, parts);
            if (parts.isEmpty()) return;
            Collections.sort(parts, (a, b) -> a.left - b.left);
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
                float side = Math.max(g.width() / 2f + 10 * dp, half);
                pane(canvas, paint, new RectF(g.exactCenterX() - side, middle - half,
                        g.exactCenterX() + side, middle + half), dp);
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
