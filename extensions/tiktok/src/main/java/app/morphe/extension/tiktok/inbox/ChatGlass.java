package app.morphe.extension.tiktok.inbox;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.tiktok.feed.GlassRefraction;

/** Live backdrop for the chat's glass panes, and the message list running under them. */
final class ChatGlass {
    private static final Map<Pane, Boolean> PANES = new WeakHashMap<>();
    private static final Map<View, Boolean> ROOTS = new WeakHashMap<>();
    /** The list's own top and bottom padding, before anything was added. */
    private static final Map<View, int[]> PADDING = new WeakHashMap<>();
    private static boolean broken;

    private ChatGlass() {
    }

    /** One piece of glass: what is behind it, blurred a little and bent at the rim. */
    static final class Pane {
        private WeakReference<View> host = new WeakReference<>(null);
        private final Rect box = new Rect();
        private Object node;
        private GlassRefraction refraction;

        /** Draws the backdrop into {@code area}. False when this phone or canvas can't. */
        boolean draw(Canvas canvas, View view, RectF area, float dp) {
            if (broken || Build.VERSION.SDK_INT < 31 || !canvas.isHardwareAccelerated()) return false;
            host = new WeakReference<>(view);
            area.roundOut(box);
            synchronized (PANES) {
                PANES.put(this, Boolean.TRUE);
            }
            watch(view.getRootView());
            if (node == null) {
                node = new RenderNode("chat_glass");
                // Nothing recorded yet: draw once more after the first capture.
                view.postInvalidateDelayed(32);
            }
            RenderNode render = (RenderNode) node;
            render.setPosition(box.left, box.top, box.right, box.bottom);
            Path clip = new Path();
            float radius = area.height() / 2f;
            clip.addRoundRect(area, radius, radius, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(clip);
            canvas.drawRenderNode(render);
            canvas.restoreToCount(save);
            return true;
        }

        private void record(View root, View view, List<View> hosts, float dp) {
            RenderNode render = (RenderNode) node;
            int width = box.width(), height = box.height();
            if (width <= 0 || height <= 0) return;
            int[] at = new int[2];
            view.getLocationInWindow(at);
            render.setPosition(box.left, box.top, box.right, box.bottom);
            RenderEffect effect = RenderEffect.createBlurEffect(3 * dp, 3 * dp, Shader.TileMode.CLAMP);
            if (Build.VERSION.SDK_INT >= 33) {
                if (refraction == null) refraction = new GlassRefraction();
                effect = refraction.over(effect, width, height, height / 2f, dp);
            }
            render.setRenderEffect(effect);
            Canvas into = render.beginRecording(width, height);
            try {
                into.translate(-(at[0] + box.left), -(at[1] + box.top));
                picture(into, root, hosts);
            } finally {
                render.endRecording();
            }
        }
    }

    private static void watch(View root) {
        if (ROOTS.put(root, Boolean.TRUE) != null) return;
        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                capture(root);
                return true;
            }
        });
    }

    /** Records what is behind every pane, with the panes' own views left out of the picture. */
    private static void capture(View root) {
        if (broken || Build.VERSION.SDK_INT < 31) return;
        List<Pane> panes = new ArrayList<>();
        List<View> hosts = new ArrayList<>();
        synchronized (PANES) {
            for (Pane pane : PANES.keySet()) {
                View host = pane.host.get();
                if (host == null || host.getRootView() != root) {
                    // An old picture must not stay around: it could lead back to a pane.
                    ((RenderNode) pane.node).discardDisplayList();
                    continue;
                }
                // Hidden hosts are left out of the picture too.
                if (!hosts.contains(host)) hosts.add(host);
                if (host.isShown()) panes.add(pane);
                else ((RenderNode) pane.node).discardDisplayList();
            }
        }
        if (panes.isEmpty()) return;
        float dp = root.getResources().getDisplayMetrics().density;
        try {
            for (Pane pane : panes) pane.record(root, pane.host.get(), hosts, dp);
        } catch (RuntimeException failure) {
            broken = true;
            Logger.printException(() -> "Could not capture the chat behind the glass", failure);
        }
    }

    /**
     * Draws {@code view} without any pane's host. Android keeps a drawing of every view, and a
     * parent's drawing still points at its children's, so hiding a host isn't enough: a parent of
     * a host has to be taken apart and its children drawn one by one. A glass that reaches its own
     * picture overflows the render thread's stack and kills the app.
     */
    private static void picture(Canvas canvas, View view, List<View> hosts) {
        if (hosts.contains(view)) return;
        boolean holdsHost = false;
        for (View host : hosts) {
            if (contains(view, host)) {
                holdsHost = true;
                break;
            }
        }
        int save = canvas.save();
        if (!holdsHost) {
            canvas.translate(-view.getScrollX(), -view.getScrollY());
            view.draw(canvas);
        } else {
            Drawable background = view.getBackground();
            if (background != null) background.draw(canvas);
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE || child.getAlpha() <= 0f) continue;
                int at = canvas.save();
                canvas.translate(child.getLeft() - group.getScrollX(), child.getTop() - group.getScrollY());
                canvas.concat(child.getMatrix());
                picture(canvas, child, hosts);
                canvas.restoreToCount(at);
            }
        }
        canvas.restoreToCount(save);
    }

    /** Lets the messages run behind the title bar and the composer instead of being cut there. */
    static void underlap(View anchor) {
        View root = anchor.getRootView();
        if (root == null || root.getHeight() <= 0) return;
        ViewGroup list = findList(root);
        if (list == null) return;

        int[] at = new int[2];
        list.getLocationInWindow(at);
        int bottomInset = 0;
        WindowInsets insets = root.getRootWindowInsets();
        if (insets != null) bottomInset = insets.getSystemWindowInsetBottom();
        int up = Math.max(0, at[1]);
        int down = Math.max(0, root.getHeight() - bottomInset - (at[1] + list.getHeight()));

        int[] base = PADDING.get(list);
        if (base == null) {
            base = new int[]{list.getPaddingTop(), list.getPaddingBottom(), 0, 0};
            PADDING.put(list, base);
        }
        float dp = list.getResources().getDisplayMetrics().density;
        // Once stretched there is nothing left to add, so keep what was added before.
        if (up > 0 || down > 0) {
            // A large gap is something real, such as a panel, not a bar.
            if (up > 200 * dp || down > 200 * dp) {
                list.setPadding(list.getPaddingLeft(), base[0], list.getPaddingRight(), base[1]);
                return;
            }
            base[2] = up > 0 ? up : base[2];
            base[3] = down > 0 ? down : base[3];
            list.setClipToPadding(false);
            list.setPadding(list.getPaddingLeft(), base[0] + base[2],
                    list.getPaddingRight(), base[1] + base[3]);
            int width = list.getWidth();
            int height = list.getHeight() + up + down;
            int left = list.getLeft(), top = list.getTop() - up;
            list.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            list.layout(left, top, left + width, top + height);
        }
        for (ViewParent p = list.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            ((ViewGroup) p).setClipChildren(false);
            ((ViewGroup) p).setClipToPadding(false);
        }
    }

    /** Draws a bar over the message list and removes what is painted behind it. */
    static void lift(View bar) {
        View root = bar.getRootView();
        ViewGroup list = root == null ? null : findList(root);
        if (list == null) return;
        float dp = bar.getResources().getDisplayMetrics().density;
        View branch = bar;
        while (branch.getParent() instanceof View && !contains((View) branch.getParent(), list)) {
            branch = (View) branch.getParent();
            if (branch.getHeight() <= 200 * dp && branch.getWidth() >= root.getWidth() * 0.95f) {
                branch.setBackground(null);
            }
        }
        if (branch.getTranslationZ() < dp) {
            branch.setOutlineProvider(null);
            branch.setTranslationZ(dp);
        }
    }

    /** A soft shade behind the status bar only, so its white icons stay readable. */
    static void statusShade(View bar) {
        View root = bar.getRootView();
        WindowInsets insets = root.getRootWindowInsets();
        if (insets == null || !(root instanceof ViewGroup)) return;
        final Drawable shade = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x66000000, 0x00000000});
        shade.setBounds(0, 0, root.getWidth(), insets.getSystemWindowInsetTop());
        ViewGroup group = (ViewGroup) root;
        group.getOverlay().add(shade);
        bar.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {
                group.getOverlay().add(shade);
            }

            @Override public void onViewDetachedFromWindow(View view) {
                group.getOverlay().remove(shade);
            }
        });
    }

    private static boolean contains(View parent, View child) {
        for (ViewParent p = child.getParent(); p != null; p = p.getParent()) {
            if (p == parent) return true;
        }
        return false;
    }

    /** The chat's message list: a tall, visible RecyclerView. */
    private static ViewGroup findList(View view) {
        if (view.getVisibility() != View.VISIBLE || !(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        if (group.getHeight() > group.getRootView().getHeight() * 0.35f) {
            for (Class<?> type = group.getClass(); type != null; type = type.getSuperclass()) {
                if (type.getName().endsWith("RecyclerView")) return group;
            }
        }
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            ViewGroup found = findList(group.getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }
}
