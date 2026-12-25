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
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import app.morphe.extension.tiktok.settings.Settings;

/** Chat screen look: split glass header, glass composer and shortcuts, no fades. */
@SuppressWarnings("unused")
public final class ChatLook {
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());

    /** Called with the mic button and with the shortcut row; both only exist in a chat. */
    public static void composer(View mic) { watch(mic, ChatLook::style); }

    public static void shortcuts(View row) { watch(row, ChatLook::styleRow); }

    /** Called with the chat's title bar. */
    public static void titleBar(View bar) { watch(bar, ChatLook::styleHeader); }

    private static final Map<View, Boolean> SHADED = new WeakHashMap<>();

    private interface Styler { void style(View view); }

    private static void watch(View anchor, Styler styler) {
        if (anchor == null) return;
        synchronized (WATCHED) {
            if (!WATCHED.add(anchor)) return;
        }
        final Runnable apply = () -> styler.style(anchor);
        final View.OnAttachStateChangeListener attach = new View.OnAttachStateChangeListener() {
            private ViewTreeObserver.OnPreDrawListener listener;
            private long last;

            @Override public void onViewAttachedToWindow(View view) {
                if (listener != null) return;
                listener = () -> {
                    if (Settings.CHAT_NO_FADE.get() && !ChatGlass.hasOverlay(view.getRootView())) {
                        ChatGlass.underlap(view);
                        ChatGlass.lift(view);
                    }
                    long now = SystemClock.uptimeMillis();
                    if (now - last > 200) {
                        last = now;
                        styler.style(view);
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
        boolean wantClear = Settings.CHAT_NO_FADE.get();

        if (wantComposer) {
            View pill = findComposerPill(mic, root, dp);
            if (pill != null) {
                glass(pill, dp);
            }
        }
        if (wantClear) {
            View page = chatPage(mic);
            if (page != null && !ChatGlass.hasOverlay(page)) walk(page, root, dp);
        }
    }

    /**
     * The smallest ancestor that also holds the message list. Restyling stays inside it, so
     * anything TikTok opens over the chat, such as the long-press menu, keeps its own look.
     */
    private static View chatPage(View anchor) {
        for (ViewParent p = anchor.getParent(); p instanceof View; p = p.getParent()) {
            if (ChatGlass.findList((View) p) != null) return (View) p;
        }
        return null;
    }

    private static void styleHeader(View view) {
        View root = view.getRootView();
        if (!(view instanceof ViewGroup) || root == null || view.getWidth() <= 0) return;
        ViewGroup bar = (ViewGroup) view;
        float dp = view.getResources().getDisplayMetrics().density;
        if (Settings.CHAT_NO_FADE.get()) {
            // Whatever is painted behind the bar: the bar's own parents, as long as they are short.
            for (ViewParent p = bar.getParent(); p instanceof View; p = p.getParent()) {
                View parent = (View) p;
                if (parent.getHeight() > 160 * dp) break;
                parent.setBackground(null);
            }
            View page = chatPage(view);
            if (page != null && !ChatGlass.hasOverlay(page)) walk(page, root, dp);
        }
        if (!Settings.CHAT_GLASS_HEADER.get()) return;
        if (Settings.CHAT_NO_FADE.get() && SHADED.put(view, Boolean.TRUE) == null) {
            ChatGlass.statusShade(view);
            ChatGlass.navigationBar(view);
        }
        clearStrips(bar, bar.getWidth(), 0);
        if (bar.getBackground() instanceof Header) {
            Header header = (Header) bar.getBackground();
            header.makeRoom();
            // Name, avatar and buttons arrive after the bar does.
            if (header.signature() != header.drawn) header.invalidateSelf();
        } else {
            int l = bar.getPaddingLeft(), t = bar.getPaddingTop();
            int r = bar.getPaddingRight(), b = bar.getPaddingBottom();
            bar.setBackground(new Header(bar, dp));
            bar.setPadding(l, t, r, b);
            ((Header) bar.getBackground()).makeRoom();
        }
    }

    /** Full width backgrounds inside the bar would cover the glass panes. */
    private static void clearStrips(ViewGroup group, int width, int depth) {
        if (depth > 4) return;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getWidth() >= width * 0.88f) child.setBackground(null);
            if (child instanceof ViewGroup) clearStrips((ViewGroup) child, width, depth + 1);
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

    private static void walk(View view, View root, float dp) {
        if (view.getVisibility() != View.VISIBLE) return;
        int w = view.getWidth();
        int h = view.getHeight();
        if (w <= 0 || h <= 0) return;

        // Never touch popups, long-press menus, dialogs, action sheets, or reaction bars.
        String name = view.getClass().getSimpleName();
        if (isOverlayName(name)) return;

        // Disable scrolling edge fade on the message list, but never strip its children.
        view.setVerticalFadingEdgeEnabled(false);
        if (isRecyclerView(view)) return;

        int[] at = new int[2];
        view.getLocationInWindow(at);
        boolean wide = w >= root.getWidth() * 0.88f;
        boolean topEdge = at[1] >= 0 && at[1] < 150 * dp;
        boolean bottomEdge = at[1] + h > root.getHeight() - 220 * dp;

        if (wide && (topEdge || bottomEdge) && h < 220 * dp && !view.isClickable()) {
            Drawable bg = view.getBackground();
            boolean looksLikeFade = bg instanceof GradientDrawable
                    || name.contains("Gradient")
                    || name.contains("Fade")
                    || name.contains("Mask")
                    || name.contains("Blur")
                    || (view.getClass() == View.class && bg != null);
            if (looksLikeFade) {
                if (view instanceof ViewGroup) {
                    if (!(bg instanceof Header) && !hasInteractiveContent((ViewGroup) view, 0)) {
                        view.setBackground(null);
                    }
                } else {
                    view.setAlpha(0f);
                }
            }
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                walk(group.getChildAt(i), root, dp);
            }
        }
    }

    private static boolean isOverlayName(String name) {
        return name.contains("LongPress")
                || name.contains("Popup")
                || name.contains("Dialog")
                || name.contains("Menu")
                || name.contains("ActionSheet")
                || name.contains("BottomSheet")
                || name.contains("Reaction")
                || name.contains("Emoji")
                || name.contains("ContextMenu")
                || name.contains("Popover")
                || name.contains("TuxSheet");
    }

    private static boolean isRecyclerView(View view) {
        for (Class<?> type = view.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().endsWith("RecyclerView")) return true;
        }
        return false;
    }

    /** True if the group contains visible text, icons, inputs, or clickable controls. */
    private static boolean hasInteractiveContent(ViewGroup group, int depth) {
        if (depth > 4) return false;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            if (child.isClickable() || child instanceof TextView
                    || child instanceof ImageView || child instanceof EditText) {
                return true;
            }
            if (child instanceof ViewGroup && hasInteractiveContent((ViewGroup) child, depth + 1)) {
                return true;
            }
        }
        return false;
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
        view.setBackground(new Glass(view, dp));
        view.setPadding(l, t, r, b);
    }

    /** Glass body with a crisp lit rim, brightest at the top. */
    private static void pane(Canvas canvas, Paint paint, RectF box, float dp, int tint) {
        if (box.width() <= 0 || box.height() <= 0) return;
        float radius = box.height() / 2f;
        float strokeW = Math.max(2f, 1.2f * dp);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(tint);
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
        final View host;
        private final ChatGlass.Pane[] backdrops =
                {new ChatGlass.Pane(), new ChatGlass.Pane(), new ChatGlass.Pane()};

        Glass(View host, float dp) {
            this.host = host;
            this.dp = dp;
        }

        /** Live glass where the phone can draw it, smoked glass where it can't. */
        void liquid(Canvas canvas, int index, RectF box, int tint) {
            boolean live = backdrops[index].draw(canvas, host, box, dp);
            // Over a live backdrop the tint is much thinner, so the chat shows through.
            pane(canvas, paint, box, dp, live ? (tint & 0x00FFFFFF) | 0x3D000000 : tint);
        }

        @Override public void draw(Canvas canvas) {
            RectF box = new RectF(getBounds());
            float inset = Math.max(1f, 0.75f * dp);
            box.inset(inset, inset);
            liquid(canvas, 0, box, 0x7812161E);
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** As in Telegram: a back pane, one wide pane for avatar and name, an actions pane. */
    private static final class Header extends Glass {
        private final ViewGroup bar;
        int drawn;

        Header(ViewGroup bar, float dp) {
            super(bar, dp);
            this.bar = bar;
        }

        /** Moves the avatar and name clear of the back button's circle. */
        void makeRoom() {
            View avatar = findAvatar(bar);
            if (avatar == null || !(avatar.getParent() instanceof View)) return;
            Rect r = new Rect(0, 0, avatar.getWidth(), avatar.getHeight());
            bar.offsetDescendantRectToMyCoords(avatar, r);
            // The circle is 44dp wide, 4dp from the edge, with 6dp between it and the next pane.
            int clear = Math.round(58 * dp);
            float shift = 0;
            if (r.centerX() > bar.getWidth() / 2) {
                shift = Math.min(0, bar.getWidth() - clear - r.right);
            } else {
                shift = Math.max(0, clear - r.left);
            }
            View holder = (View) avatar.getParent();
            if (holder != bar && holder.getTranslationX() != shift) holder.setTranslationX(shift);
        }

        private View findAvatar(View view) {
            if (view.getClass().getSimpleName().contains("Avatar") && view.getWidth() >= 32 * dp) {
                return view;
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    View found = findAvatar(group.getChildAt(i));
                    if (found != null) return found;
                }
            }
            return null;
        }

        /** Changes whenever something in the bar moves, appears or goes. */
        int signature() {
            List<Rect> texts = new ArrayList<>();
            List<Rect> icons = new ArrayList<>();
            collect(bar, texts, icons);
            return 31 * texts.hashCode() + icons.hashCode();
        }

        @Override public void draw(Canvas canvas) {
            List<Rect> texts = new ArrayList<>();
            List<Rect> icons = new ArrayList<>();
            TextView title = collect(bar, texts, icons);
            drawn = 31 * texts.hashCode() + icons.hashCode();
            if (title == null) return;

            Rect name = new Rect(0, 0, title.getWidth(), title.getHeight());
            bar.offsetDescendantRectToMyCoords(title, name);
            Rect middle = new Rect(name);
            for (Rect text : texts) {
                // The "last active" line sits under or over the name.
                if (text.left < name.right && text.right > name.left) middle.union(text);
            }

            int width = bar.getWidth();
            Rect left = new Rect();
            Rect right = new Rect();
            List<Rect> sides = new ArrayList<>();
            for (Rect icon : icons) {
                boolean atEdge = icon.centerX() < 36 * dp || icon.centerX() > width - 36 * dp;
                // Only the avatar is this big. The call buttons sit right against the name.
                boolean avatar = icon.width() >= 32 * dp && icon.height() >= 32 * dp;
                int gap = Math.max(icon.left - middle.right, middle.left - icon.right);
                if (!atEdge && avatar && gap <= 20 * dp) middle.union(icon);
                else sides.add(icon);
            }
            for (Rect side : sides) {
                (side.centerX() < middle.centerX() ? left : right).union(side);
            }

            // A dark title means a light theme: use a light pane so it stays readable.
            int color = title.getCurrentTextColor();
            boolean darkText = Color.red(color) + Color.green(color) + Color.blue(color) < 384;
            int tint = darkText ? 0x99FFFFFF : 0x7812161E;

            float half = 22 * dp, y = middle.exactCenterY();
            float start = 8 * dp, end = width - 8 * dp;
            if (!left.isEmpty()) {
                RectF box = side(left, y, half, width);
                liquid(canvas, 0, box, tint);
                start = box.right + 8 * dp;
            }
            if (!right.isEmpty()) {
                RectF box = side(right, y, half, width);
                liquid(canvas, 1, box, tint);
                end = box.left - 8 * dp;
            }
            if (end - start > 2 * half) {
                liquid(canvas, 2, new RectF(start, y - half, end, y + half), tint);
            }
        }

        private RectF side(Rect content, float y, float half, int width) {
            float wide = Math.max(content.width() / 2f + 4 * dp, half);
            float x = content.exactCenterX();
            // A lone button at an edge becomes a circle against that edge.
            if (content.width() <= 40 * dp) x = x < width / 2f ? 0 : width;
            x = Math.max(wide + 4 * dp, Math.min(width - wide - 4 * dp, x));
            return new RectF(x - wide, y - half, x + wide, y + half);
        }

        /** Fills both lists and returns the widest text, which is the chat's name. */
        private TextView collect(View view, List<Rect> texts, List<Rect> icons) {
            if (view.getVisibility() != View.VISIBLE) return null;
            boolean group = view instanceof ViewGroup;
            // The avatar and some buttons are small containers or custom views.
            boolean small = view.getWidth() <= 56 * dp && view.getHeight() <= 56 * dp
                    && view.getWidth() >= 20 * dp && view.getHeight() >= 20 * dp;
            if (group && !(small && view != bar)) {
                TextView widest = null;
                ViewGroup parent = (ViewGroup) view;
                for (int i = 0; i < parent.getChildCount(); i++) {
                    TextView found = collect(parent.getChildAt(i), texts, icons);
                    if (found != null && (widest == null || found.getWidth() > widest.getWidth())) {
                        widest = found;
                    }
                }
                return widest;
            }
            if (view.getWidth() <= 0 || view.getHeight() <= 0
                    || view.getWidth() >= bar.getWidth() * 0.9f) return null;
            boolean text = view instanceof TextView && ((TextView) view).getText().length() > 0;
            boolean icon = !text && (view instanceof ImageView
                    || (small && (view.getClass() != View.class || view.isClickable())));
            if (!text && !icon) return null;
            Rect r = new Rect(0, 0, view.getWidth(), view.getHeight());
            bar.offsetDescendantRectToMyCoords(view, r);
            (text ? texts : icons).add(r);
            return text ? (TextView) view : null;
        }
    }
}
