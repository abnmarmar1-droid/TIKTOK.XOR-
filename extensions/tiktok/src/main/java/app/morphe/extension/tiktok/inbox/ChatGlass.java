package app.morphe.extension.tiktok.inbox;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;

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

    /**
     * Lets the messages run behind the title bar and the composer instead of being cut there.
     * The list sits in a frame between the bars, so negative margins stretch it. They are part
     * of its layout and stay put; everything is measured from the frame, which they don't move.
     */
    static void underlap(View anchor) {
        View root = anchor.getRootView();
        View content = root == null ? null : root.findViewById(android.R.id.content);
        if (content == null || content.getHeight() <= 0) return;
        ViewGroup list = findList(root);
        if (list == null || !(list.getParent() instanceof FrameLayout)
                || !(list.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) return;
        View frame = (View) list.getParent();

        int[] at = new int[2];
        frame.getLocationInWindow(at);
        int[] page = new int[2];
        content.getLocationInWindow(page);
        float dp = list.getResources().getDisplayMetrics().density;
        // The content view ends where the navigation bar or the keyboard begins.
        int up = Math.max(0, at[1] - page[1]);
        int down = Math.max(0, page[1] + content.getHeight() - (at[1] + frame.getHeight()));
        // A large gap is something real, such as a sticker panel, not a bar.
        if (up > 200 * dp) up = 0;
        if (down > 200 * dp) down = 0;

        int[] base = PADDING.get(list);
        if (base == null) {
            base = new int[]{list.getPaddingTop(), list.getPaddingBottom()};
            PADDING.put(list, base);
        }
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) list.getLayoutParams();
        if (params.topMargin != -up || params.bottomMargin != -down) {
            params.topMargin = -up;
            params.bottomMargin = -down;
            list.setClipToPadding(false);
            list.setPadding(list.getPaddingLeft(), base[0] + up, list.getPaddingRight(), base[1] + down);
            list.setLayoutParams(params);
        }
        for (ViewParent p = list.getParent(); p instanceof ViewGroup && p != content; p = p.getParent()) {
            ((ViewGroup) p).setClipChildren(false);
            ((ViewGroup) p).setClipToPadding(false);
        }
    }

    /** Gives the navigation bar the chat's own colour at its bottom edge, until the chat closes. */
    static void navigationBar(View bar) {
        Context context = bar.getContext();
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            context = ((ContextWrapper) context).getBaseContext();
        }
        if (!(context instanceof Activity) || Build.VERSION.SDK_INT < 26) return;
        Window window = ((Activity) context).getWindow();
        int color = window.getNavigationBarColor();
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        bar.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {
                matchColor(window, view);
            }

            @Override public void onViewDetachedFromWindow(View view) {
                window.setNavigationBarColor(color);
                decor.setSystemUiVisibility(flags);
            }
        });
        if (bar.isAttachedToWindow()) matchColor(window, bar);
    }

    private static void matchColor(Window window, View bar) {
        // Once the chat has finished sliding in.
        bar.postDelayed(() -> {
            View content = window.getDecorView().findViewById(android.R.id.content);
            if (!bar.isAttachedToWindow() || content == null || Build.VERSION.SDK_INT < 26) return;
            int[] page = new int[2];
            content.getLocationInWindow(page);
            int bottom = page[1] + content.getHeight();
            Bitmap pixel = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
            try {
                PixelCopy.request(window, new Rect(2, bottom - 4, 4, bottom - 2), pixel, result -> {
                    if (result != PixelCopy.SUCCESS || !bar.isAttachedToWindow()) return;
                    int found = pixel.getPixel(0, 0);
                    window.setNavigationBarColor(found);
                    View decor = window.getDecorView();
                    int light = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    boolean pale = Color.red(found) + Color.green(found) + Color.blue(found) > 450;
                    decor.setSystemUiVisibility(pale ? decor.getSystemUiVisibility() | light
                            : decor.getSystemUiVisibility() & ~light);
                }, new Handler(Looper.getMainLooper()));
            } catch (IllegalArgumentException ignored) {
                // The window has no surface yet; the navigation bar keeps its own colour.
            }
        }, 600);
    }

    /** True when a long-press menu, popup, dialog, or action sheet is visible in this tree. */
    static boolean hasOverlay(View view) {
        if (view == null || view.getVisibility() != View.VISIBLE) return false;
        String name = view.getClass().getSimpleName();
        if (name.contains("LongPress")
                || name.contains("Popup")
                || name.contains("Dialog")
                || name.contains("ActionSheet")
                || name.contains("BottomSheet")
                || name.contains("ContextMenu")
                || name.contains("Popover")
                || name.contains("TuxSheet")) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (hasOverlay(group.getChildAt(i))) return true;
            }
        }
        return false;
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
    static ViewGroup findList(View view) {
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
