package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.tiktok.settings.Settings;

/** Lets the user drag TikTok's buttons to new places, and keeps them there. */
public final class ButtonMover {
    private static final String PREFS = "tiktokxor_button_layout";
    private static final String BUBBLE_X = "bubble_x", BUBBLE_Y = "bubble_y";
    private static final String HIDDEN = "bubble_hidden";

    private static Application application;
    private static SharedPreferences prefs;
    /** Unsaved layout: view key to offset in pixels. */
    private static final Map<String, float[]> draft = new HashMap<>();
    private static final List<String[]> undo = new ArrayList<>();
    private static final WeakHashMap<Activity, Layer> layers = new WeakHashMap<>();
    private static boolean editing;
    private static final java.util.HashSet<String> wanted = new java.util.HashSet<>();

    public static void install(Context context) {
        try {
            if (application != null || context == null) return;
            application = (Application) context.getApplicationContext();
            prefs = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            AvatarShapes.load(application);
            load();
            application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity activity) { attach(activity); }
                @Override public void onActivityPaused(Activity activity) { }
                @Override public void onActivityDestroyed(Activity activity) { layers.remove(activity); }
                @Override public void onActivityCreated(Activity activity, Bundle state) { }
                @Override public void onActivityStarted(Activity activity) { }
                @Override public void onActivityStopped(Activity activity) { }
                @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
            });
        } catch (Throwable ignored) {
            application = null;
        }
    }

    /** Called by the settings switch. */
    public static void onSwitched(Activity activity, boolean on) {
        if (activity == null) return;
        install(activity);
        editing = false;
        if (on) {
            prefs.edit().remove(HIDDEN).apply();
            attach(activity);
            showGuide(activity);
        } else {
            load();
        }
        Layer layer = layers.get(activity);
        if (layer != null) layer.invalidate();
    }

    /** Redraws the screen after a choice made in settings. */
    public static void refresh(Activity activity) {
        install(activity);
        attach(activity);
    }

    private static boolean enabled() {
        return Settings.MOVE_BUTTONS.get();
    }

    private static void attach(Activity activity) {
        try {
            Layer layer = layers.get(activity);
            // Costs nothing for someone who never used the feature.
            if (layer == null && !enabled() && draft.isEmpty() && !AvatarShapes.active()
                    && !Settings.AUTO_FADE_BUTTONS.get() && !NightFilter.on(activity)
                    && !Settings.GHOST_QUICK_BUTTON.get()) return;
            ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
            if (layer == null) {
                layer = new Layer(activity, decor);
                layers.put(activity, layer);
            }
            if (layer.getParent() == null) {
                decor.addView(layer, new ViewGroup.LayoutParams(-1, -1));
            }
            layer.bringToFront();
            layer.touched();
            layer.schedule();
            layer.invalidate();
        } catch (Throwable ignored) {
        }
    }

    private static void load() {
        draft.clear();
        undo.clear();
        if (prefs == null) return;
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            if (!(entry.getValue() instanceof String)) continue;
            try {
                draft.put(entry.getKey(), parse((String) entry.getValue()));
            } catch (RuntimeException ignored) {
            }
        }
    }

    /** dx, dy, hidden, size and opacity; older saves stop after the third. */
    private static float[] parse(String value) {
        String[] parts = value.split(",");
        float[] parsed = {0, 0, 0, 1, 1};
        for (int i = 0; i < parts.length && i < parsed.length; i++) parsed[i] = Float.parseFloat(parts[i]);
        return parsed;
    }

    private static boolean unchanged(float[] v) {
        return v[0] == 0 && v[1] == 0 && v[2] == 0 && v[3] == 1 && v[4] == 1;
    }

    private static String text(float[] value) {
        return value[0] + "," + value[1] + "," + value[2] + "," + value[3] + "," + value[4];
    }

    private static void save() {
        float x = prefs.getFloat(BUBBLE_X, -1), y = prefs.getFloat(BUBBLE_Y, -1);
        SharedPreferences.Editor editor = prefs.edit().clear().putFloat(BUBBLE_X, x).putFloat(BUBBLE_Y, y)
                .putBoolean(HIDDEN, prefs.getBoolean(HIDDEN, false));
        for (Map.Entry<String, float[]> e : draft.entrySet()) {
            editor.putString(e.getKey(), text(e.getValue()));
        }
        editor.apply();
        undo.clear();
    }

    /** RecyclerView or ListView, matched by name because the extension can't link the library. */
    static boolean isList(View view) {
        if (view instanceof android.widget.AbsListView) return true;
        for (Class<?> c = view.getClass(); c != null && c != ViewGroup.class; c = c.getSuperclass()) {
            if (c.getName().endsWith("RecyclerView")) return true;
        }
        return false;
    }

    /**
     * Whether the view sits in a list row. Rows are reused for other content, so a saved offset would
     * jump between them. A page that fills its list, like a video in the feed, is not a row.
     */
    private static boolean inListRow(View view) {
        View child = view;
        for (ViewParent p = view.getParent(); p instanceof View; p = p.getParent()) {
            View parent = (View) p;
            if (isList(parent) && (child.getHeight() < parent.getHeight() * 0.7f
                    || child.getWidth() < parent.getWidth() * 0.7f)) {
                return true;
            }
            child = parent;
        }
        return false;
    }

    /** Resource names by id, so the layout pass doesn't look each one up again. */
    private static final android.util.SparseArray<String> names = new android.util.SparseArray<>();

    private static String name(View view) {
        int id = view.getId();
        if (id != View.NO_ID && (id >>> 24) != 0) {
            try {
                String cached = names.get(id);
                if (cached == null) {
                    cached = view.getResources().getResourceEntryName(id);
                    names.put(id, cached);
                }
                return cached;
            } catch (RuntimeException ignored) {
            }
        }
        return null;
    }

    private static String ownName(View view) {
        String own = name(view);
        if (own != null) return own;
        ViewParent parent = view.getParent();
        int index = parent instanceof ViewGroup ? ((ViewGroup) parent).indexOfChild(view) : 0;
        return view.getClass().getName() + '#' + index;
    }

    /** Stable across restarts: the view's id (or class and position) under its two nearest named parents. */
    private static String key(Activity activity, View view) {
        StringBuilder key = new StringBuilder(activity.getClass().getName()).append('|');
        ViewParent parent = view.getParent();
        key.append(ownName(view));
        View child = view;
        for (int named = 0; named < 2 && parent instanceof View; parent = parent.getParent()) {
            String n = name((View) parent);
            if (n != null) {
                key.append('<').append(n);
                named++;
            } else if (parent instanceof ViewGroup && !isList((View) parent)) {
                key.append('<').append(((ViewGroup) parent).indexOfChild(child));
            }
            child = (View) parent;
        }
        return key.toString();
    }

    /** One transparent view per window: draws the bubble and outline, and takes only its own touches. */
    private static final class Layer extends View {
        private final Activity activity;
        private final ViewGroup decor;
        private final float dp;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        /** View to {applied x, applied y, translation x we set, translation y we set}. */
        private final WeakHashMap<View, float[]> moved = new WeakHashMap<>();
        // ✎ move mode, ✓ save, ↺ original, ↶ undo, ✕ cancel
        private final String[] icons = {"✎", "✓", "↺", "↶", "✕", "🗑", "⊘", "♻", "▦"};
        private final float[][] spots = new float[9][2];
        private float bubbleX, bubbleY, downX, downY, startX, startY;
        /** What is picked, with its saved key; more than one only in multi-select. */
        private final java.util.LinkedHashMap<View, String> picked = new java.util.LinkedHashMap<>();
        private final Map<String, float[]> starts = new HashMap<>();
        private final List<Rect> lines = new ArrayList<>();
        private View grabbed;
        private Rect grabbedAt;
        private boolean holding, multi, unpick;
        private float guideX = -1, guideY = -1;
        private int step;
        private long lastTap;
        private boolean open, onBubble, dragged, scheduled;
        private View forwarding;
        private long lastApply;

        private final Runnable apply = new Runnable() {
            @Override public void run() {
                scheduled = false;
                lastApply = SystemClock.uptimeMillis();
                try {
                    wanted.clear();
                    String here = activity.getClass().getName() + '|';
                    for (String saved : draft.keySet()) {
                        if (!saved.startsWith(here)) continue;
                        String own = saved.substring(saved.indexOf('|') + 1);
                        int end = own.indexOf('<');
                        wanted.add(end < 0 ? own : own.substring(0, end));
                    }
                    // Nothing saved for this screen: don't walk its whole view tree.
                    if (!wanted.isEmpty() || !moved.isEmpty() || AvatarShapes.active()
                            || Settings.AUTO_FADE_BUTTONS.get() || Settings.GHOST_QUICK_BUTTON.get()) {
                        inboxSeen = false;
                        walk(decor);
                        inbox = inboxSeen;
                    }
                } catch (Throwable ignored) {
                }
                invalidate();
            }
        };

        Layer(Activity activity, ViewGroup decor) {
            super(activity);
            this.activity = activity;
            this.decor = decor;
            dp = activity.getResources().getDisplayMetrics().density;
            bubbleX = prefs.getFloat(BUBBLE_X, -1);
            bubbleY = prefs.getFloat(BUBBLE_Y, -1);
            decor.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() { schedule(); }
            });
            decor.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
                @Override public void onScrollChanged() { schedule(); }
            });
        }

        /** At most one pass over the screen every 200 ms. */
        void schedule() {
            if (scheduled || (draft.isEmpty() && moved.isEmpty() && !AvatarShapes.active()
                    && !Settings.AUTO_FADE_BUTTONS.get() && faded.isEmpty() && !Settings.GHOST_QUICK_BUTTON.get())) return;
            scheduled = true;
            postDelayed(apply, Math.max(0, 200 - (SystemClock.uptimeMillis() - lastApply)));
        }

        private void walk(View view) {
            if (view == this) return;
            AvatarShapes.apply(view);
            fade(view);
            seeInbox(view);
            float[] offset = wanted.isEmpty() || !wanted.contains(ownName(view))
                    ? null : draft.get(key(activity, view));
            if (offset != null && inListRow(view)) offset = null;
            if (offset != null || moved.containsKey(view)) place(view, offset);
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) walk(group.getChildAt(i));
            }
        }

        private void place(View view, float[] offset) {
            float[] state = moved.get(view);
            float x = view.getTranslationX(), y = view.getTranslationY();
            // Take our old offset off, unless the app has set its own translation since.
            if (state != null && x == state[2] && y == state[3]) {
                x -= state[0];
                y -= state[1];
            }
            float dx = offset == null ? 0 : offset[0], dy = offset == null ? 0 : offset[1];
            view.setTranslationX(x + dx);
            view.setTranslationY(y + dy);
            if (offset == null) {
                if (state != null && state[4] == 1) view.setVisibility(VISIBLE);
                if (state != null && state[5] == 1) {
                    view.setScaleX(1);
                    view.setScaleY(1);
                }
                if (state != null && state[6] == 1) view.setAlpha(1);
                view.setTranslationZ(0);
                moved.remove(view);
                return;
            }
            float scale = offset[3], alpha = offset[4];
            boolean sized = state != null && state[5] == 1, faint = state != null && state[6] == 1;
            // Only touch size and opacity where the user changed them: TikTok animates both.
            if (scale != 1 || sized) {
                view.setScaleX(scale);
                view.setScaleY(scale);
            }
            if (alpha != 1 || faint) view.setAlpha(alpha);
            boolean hide = offset[2] == 1;
            boolean wasHidden = state != null && state[4] == 1;
            if (hide) view.setVisibility(INVISIBLE);
            else if (wasHidden) view.setVisibility(VISIBLE);
            // Draw above the siblings it may now overlap.
            view.setTranslationZ(1);
            moved.put(view, new float[]{dx, dy, x + dx, y + dy, offset[2], scale != 1 ? 1 : 0, alpha != 1 ? 1 : 0});
            for (ViewParent p = view.getParent(); p instanceof ViewGroup && p != decor; p = p.getParent()) {
                // Unclipping a list lets its rows draw over the header.
                if (isList((View) p)) break;
                ((ViewGroup) p).setClipChildren(false);
                ((ViewGroup) p).setClipToPadding(false);
            }
        }

        private Rect bounds(View view) {
            int[] at = new int[2], own = new int[2];
            view.getLocationInWindow(at);
            getLocationInWindow(own);
            int left = at[0] - own[0], top = at[1] - own[1];
            return new Rect(left, top, left + view.getWidth(), top + view.getHeight());
        }

        /** The topmost button, icon or label under the finger. */
        private View find(View view, int x, int y) {
            if (view == this || !view.isShown() || view.getAlpha() == 0) return null;
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = group.getChildCount() - 1; i >= 0; i--) {
                    View hit = find(group.getChildAt(i), x, y);
                    if (hit != null) return hit;
                }
            }
            if (!bounds(view).contains(x, y)) return null;
            boolean small = (long) view.getWidth() * view.getHeight() < (long) getWidth() * getHeight() / 12;
            boolean leaf = !(view instanceof ViewGroup);
            return small && (leaf || view.isClickable()) && draws(view) ? view : null;
        }

        /** Whether the view puts anything on screen; empty placeholders are not buttons. */
        private boolean draws(View view) {
            if (view.getWidth() <= 0 || view.getHeight() <= 0) return false;
            try {
                Bitmap look = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(look);
                canvas.scale(24f / view.getWidth(), 24f / view.getHeight());
                view.draw(canvas);
                int[] pixels = new int[24 * 24];
                look.getPixels(pixels, 0, 24, 0, 0, 24, 24);
                look.recycle();
                for (int pixel : pixels) if ((pixel >>> 24) > 16) return true;
                return false;
            } catch (Throwable ignored) {
                // A picture that can't be drawn off screen is still a picture.
                return true;
            }
        }

        /** An icon inside a button moves the whole button. */
        private View buttonOf(View view) {
            // Something moved before is picked as itself: its parent is still where it was.
            View at = view;
            for (int i = 0; i < 4 && at != null; i++) {
                if (moved.containsKey(at)) return at;
                at = at.getParent() instanceof View ? (View) at.getParent() : null;
            }
            View button = clickableOf(view);
            if (!bounds(button).contains(bounds(view).centerX(), bounds(view).centerY())) button = view;
            // Take the small box around it too, so an icon and its count stay together.
            for (int i = 0; i < 2 && button.getParent() instanceof ViewGroup; i++) {
                ViewGroup box = (ViewGroup) button.getParent();
                boolean small = box.getChildCount() <= 3 && box.getWidth() <= getWidth() / 5
                        && box.getHeight() <= 110 * dp;
                boolean pill = box.getBackground() != null && box.getHeight() <= 80 * dp
                        && box.getWidth() < getWidth() * 0.95f;
                if (isList(box) || !(small || pill)) break;
                button = box;
            }
            return button;
        }

        private View clickableOf(View view) {
            View at = view;
            for (int i = 0; i < 3 && at != null; i++) {
                if (at.isClickable() && at.getWidth() < getWidth() / 2) return at;
                at = at.getParent() instanceof View ? (View) at.getParent() : null;
            }
            return view;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float x = event.getX(), y = event.getY();
            int action = event.getActionMasked();
            if (forwarding != null) {
                forward(event);
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) forwarding = null;
                return true;
            }
            if (action == MotionEvent.ACTION_DOWN) {
                touched();
                downX = x;
                downY = y;
                dragged = false;
                holding = false;
                onBubble = false;
                if (Settings.GHOST_QUICK_BUTTON.get() && inbox && Math.hypot(x - ghostX(), y - ghostY()) < 26 * dp) {
                    boolean on = !Settings.GHOST_MODE.get();
                    Settings.GHOST_MODE.save(on);
                    Toast.makeText(activity, on ? "وضع الشبح مشعول" : "وضع الشبح مطفي", Toast.LENGTH_SHORT).show();
                    invalidate();
                    return true;
                }
                if (enabled() && !prefs.getBoolean(HIDDEN, false)) {
                    if (open) {
                        for (int i = 0; i < spots.length; i++) {
                            if (Math.hypot(x - spots[i][0], y - spots[i][1]) < 26 * dp) {
                                choose(i);
                                return true;
                            }
                        }
                    }
                    if (Math.hypot(x - bubbleX, y - bubbleY) < 30 * dp) {
                        onBubble = true;
                        startX = bubbleX;
                        startY = bubbleY;
                        return true;
                    }
                    if (editing) {
                        for (int i = 0; i < 5; i++) {
                            if (Math.hypot(x - barX(i), y - barY()) < 26 * dp) {
                                tool(i);
                                return true;
                            }
                        }
                        open = false;
                        pick(x, y);
                        invalidate();
                        return true;
                    }
                }
                // A moved button may sit where its parents, or its click listener, don't reach.
                for (View view : moved.keySet()) {
                    float[] state = moved.get(view);
                    if (state == null || (state[0] == 0 && state[1] == 0) || !view.isShown()
                            || !view.getGlobalVisibleRect(new Rect())
                            || !bounds(view).contains((int) x, (int) y)) continue;
                    View target = view;
                    toCentre = false;
                    if (!clickableWithin(view)) {
                        // The listener is on a parent that stayed behind: tap that one.
                        View up = view.getParent() instanceof View ? (View) view.getParent() : null;
                        for (int i = 0; i < 6 && up != null && !up.isClickable(); i++) {
                            up = up.getParent() instanceof View ? (View) up.getParent() : null;
                        }
                        if (up == null || !up.isClickable() || up.getHeight() > getHeight() / 2) continue;
                        if (reaches(view, (int) x, (int) y) && bounds(up).contains((int) x, (int) y)) continue;
                        target = up;
                        toCentre = true;
                    } else if (reaches(view, (int) x, (int) y)) {
                        continue;
                    }
                    forwarding = target;
                    forward(event);
                    return true;
                }
                return false;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                if (Math.hypot(x - downX, y - downY) > ViewConfiguration.get(activity).getScaledTouchSlop()) dragged = true;
                if (!dragged) return true;
                if (onBubble) {
                    bubbleX = Math.max(26 * dp, Math.min(getWidth() - 26 * dp, startX + x - downX));
                    bubbleY = Math.max(60 * dp, Math.min(getHeight() - 26 * dp, startY + y - downY));
                    open = false;
                } else if (holding) {
                    drag(x - downX, y - downY);
                }
                invalidate();
                return true;
            }
            if (onBubble) {
                if (dragged) prefs.edit().putFloat(BUBBLE_X, bubbleX).putFloat(BUBBLE_Y, bubbleY).apply();
                else tapBubble();
            } else if (holding) {
                if (!dragged) {
                    // A tap changed nothing; in multi-select a second tap lets go.
                    forgetStep();
                    if (unpick) picked.remove(grabbed);
                }
                holding = false;
                guideX = guideY = -1;
            }
            invalidate();
            return true;
        }

        /** Set while the inbox is on screen; the button lives in its header only. */
        private boolean inbox, inboxSeen;
        private float headerY;
        private int headerColor = 0xFFFFFFFF;

        /** Looks for the inbox title near the top of the screen. */
        private void seeInbox(View view) {
            if (inboxSeen || !(view instanceof android.widget.TextView)) return;
            String title = String.valueOf(((android.widget.TextView) view).getText()).trim();
            if (!title.equals("صندوق الوارد") && !title.equals("Inbox")) return;
            if (!view.isShown() || !view.getGlobalVisibleRect(new Rect())) return;
            Rect at = bounds(view);
            // The tab of the same name sits at the bottom.
            if (at.centerY() > getHeight() / 5 || at.centerX() < getWidth() / 5 || at.centerX() > getWidth() * 4 / 5) return;
            inboxSeen = true;
            headerY = at.exactCenterY();
            // The title is readable on this header in either theme, so the ghost takes its color.
            headerColor = ((android.widget.TextView) view).getCurrentTextColor() | 0xFF000000;
        }

        private float ghostX() {
            boolean rtl = getResources().getConfiguration().getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            return rtl ? getWidth() - 76 * dp : 76 * dp;
        }

        private float ghostY() {
            return headerY;
        }

        private void ghost(Canvas canvas, float x, float y) {
            boolean on = Settings.GHOST_MODE.get();
            float u = dp * 1.35f;
            android.graphics.Path body = new android.graphics.Path();
            body.moveTo(x - 9 * u, y + 10 * u);
            body.lineTo(x - 9 * u, y - 2 * u);
            body.arcTo(new RectF(x - 9 * u, y - 11 * u, x + 9 * u, y + 7 * u), 180, 180);
            body.lineTo(x + 9 * u, y + 10 * u);
            body.lineTo(x + 4.5f * u, y + 7 * u);
            body.lineTo(x, y + 10 * u);
            body.lineTo(x - 4.5f * u, y + 7 * u);
            body.close();
            int plain = headerColor;
            paint.setStyle(on ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
            paint.setStrokeWidth(2 * u);
            paint.setColor(on ? 0xFFFE2C55 : plain);
            canvas.drawPath(body, paint);
            paint.setColor(on ? 0xFFFFFFFF : plain);
            // Two slanted half moons for eyes.
            paint.setStyle(Paint.Style.FILL);
            canvas.drawArc(new RectF(x - 6 * u, y - 5 * u, x - 1 * u, y), 15, 180, true, paint);
            canvas.drawArc(new RectF(x + 1 * u, y - 5 * u, x + 6 * u, y), -15, 180, true, paint);
        }

        private float barX(int i) {
            return getWidth() / 2f + (i - 2) * 58 * dp;
        }

        private float barY() {
            return getHeight() - 150 * dp;
        }

        private float[] saved(String key) {
            float[] old = draft.get(key);
            return old == null ? new float[]{0, 0, 0, 1, 1} : old.clone();
        }

        /** Remembers a button as it is now, as part of the current undo step. */
        private void remember(String key) {
            float[] old = draft.get(key);
            undo.add(new String[]{key, old == null ? null : text(old), String.valueOf(step)});
        }

        private void forgetStep() {
            while (!undo.isEmpty() && undo.get(undo.size() - 1)[2].equals(String.valueOf(step))) {
                undo.remove(undo.size() - 1);
            }
        }

        private void pick(float x, float y) {
            View hit = find(decor, (int) x, (int) y);
            View button = hit == null ? null : buttonOf(hit);
            if (button != null && inListRow(button)) {
                Toast.makeText(activity, "صفوف القوائم لا تتحرك", Toast.LENGTH_SHORT).show();
                button = null;
            }
            if (!multi) picked.clear();
            if (button == null) return;
            for (java.util.Iterator<View> it = picked.keySet().iterator(); it.hasNext(); ) {
                View other = it.next();
                if (other != button && (holds(other, button) || holds(button, other))) it.remove();
            }
            unpick = multi && picked.containsKey(button);
            picked.put(button, key(activity, button));
            grabbed = button;
            grabbedAt = bounds(button);
            holding = true;
            step++;
            starts.clear();
            for (String k : picked.values()) {
                starts.put(k, saved(k));
                remember(k);
            }
            lines.clear();
            collectLines(decor);
        }

        private boolean holds(View outer, View inner) {
            for (ViewParent p = inner.getParent(); p instanceof View; p = p.getParent()) {
                if (p == outer) return true;
            }
            return false;
        }

        /** Where the other buttons are, for the alignment lines. */
        private void collectLines(View view) {
            if (view == this || !view.isShown() || picked.containsKey(view)) return;
            if ((view.isClickable() || view instanceof android.widget.ImageView) && view.getWidth() > 0
                    && view.getWidth() < getWidth() / 3 && view.getHeight() < getHeight() / 6) {
                Rect at = bounds(view);
                if (at.centerX() > 0 && at.centerX() < getWidth() && at.centerY() > 0 && at.centerY() < getHeight()) {
                    lines.add(at);
                }
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) collectLines(group.getChildAt(i));
            }
        }

        /** Moves everything picked, sticking to the nearest line within reach. */
        private void drag(float dx, float dy) {
            float cx = grabbedAt.centerX() + dx, cy = grabbedAt.centerY() + dy;
            float reach = 7 * dp, bestX = reach, bestY = reach;
            guideX = guideY = -1;
            if (Math.abs(cx - getWidth() / 2f) < bestX) {
                bestX = Math.abs(cx - getWidth() / 2f);
                guideX = getWidth() / 2f;
            }
            for (Rect other : lines) {
                if (Math.abs(cx - other.centerX()) < bestX) {
                    bestX = Math.abs(cx - other.centerX());
                    guideX = other.centerX();
                }
                if (Math.abs(cy - other.centerY()) < bestY) {
                    bestY = Math.abs(cy - other.centerY());
                    guideY = other.centerY();
                }
            }
            if (guideX >= 0) dx = guideX - grabbedAt.centerX();
            if (guideY >= 0) dy = guideY - grabbedAt.centerY();
            for (Map.Entry<View, String> e : picked.entrySet()) {
                float[] next = starts.get(e.getValue());
                if (next == null) continue;
                next = next.clone();
                next[0] += dx;
                next[1] += dy;
                draft.put(e.getValue(), next);
                place(e.getKey(), next);
            }
        }

        /** 0 smaller, 1 bigger, 2 opacity, 3 multi-select, 4 put the picked ones back. */
        private void tool(int which) {
            if (which == 3) {
                multi = !multi;
                picked.clear();
                Toast.makeText(activity, multi ? "تحديد متعدد: اضغط على الأزرار" : "تحديد واحد",
                        Toast.LENGTH_SHORT).show();
                invalidate();
                return;
            }
            if (picked.isEmpty()) {
                Toast.makeText(activity, "حدد زرا أولا", Toast.LENGTH_SHORT).show();
                return;
            }
            step++;
            for (Map.Entry<View, String> e : picked.entrySet()) {
                remember(e.getValue());
                if (which == 4) {
                    draft.remove(e.getValue());
                    place(e.getKey(), null);
                    continue;
                }
                float[] next = saved(e.getValue());
                if (which == 2) next[4] = next[4] > 0.8f ? 0.65f : next[4] > 0.5f ? 0.35f : 1;
                else next[3] = Math.max(0.5f, Math.min(2f, Math.round((next[3] + (which == 0 ? -0.1f : 0.1f)) * 10) / 10f));
                draft.put(e.getValue(), next);
                place(e.getKey(), next);
            }
            invalidate();
        }

        /** One tap opens the menu; two quick taps switch to the next kept layout. */
        private void tapBubble() {
            long now = SystemClock.uptimeMillis();
            if (now - lastTap > 300) {
                open = !open;
                lastTap = now;
                return;
            }
            lastTap = 0;
            open = false;
            int slot = SavedLayouts.next(activity);
            if (slot < 0) {
                Toast.makeText(activity, "لا يوجد ترتيب محفوظ", Toast.LENGTH_SHORT).show();
                return;
            }
            useLayout(SavedLayouts.load(activity, slot));
            Toast.makeText(activity, "ترتيب " + (slot + 1), Toast.LENGTH_SHORT).show();
        }

        private void useLayout(Map<String, String> layout) {
            draft.clear();
            for (Map.Entry<String, String> e : layout.entrySet()) {
                try {
                    draft.put(e.getKey(), parse(e.getValue()));
                } catch (RuntimeException ignored) {
                }
            }
            picked.clear();
            editing = false;
            save();
            lastApply = 0;
            schedule();
            invalidate();
        }

        /** When the screen was last touched, for fading the buttons. */
        private long lastTouch = SystemClock.uptimeMillis();
        private final WeakHashMap<View, Float> faded = new WeakHashMap<>();
        private final Runnable idle = () -> {
            lastApply = 0;
            schedule();
        };

        private void touched() {
            lastTouch = SystemClock.uptimeMillis();
            removeCallbacks(idle);
            if (!Settings.AUTO_FADE_BUTTONS.get() && faded.isEmpty()) return;
            for (Map.Entry<View, Float> entry : faded.entrySet()) entry.getKey().setAlpha(entry.getValue());
            faded.clear();
            postDelayed(idle, 3000);
        }

        /** The layer TikTok draws a video's buttons and caption in. */
        private void fade(View view) {
            if (!"widget_container".equals(name(view))) return;
            boolean away = Settings.AUTO_FADE_BUTTONS.get() && !editing
                    && SystemClock.uptimeMillis() - lastTouch >= 3000;
            Float before = faded.get(view);
            if (away && before == null) {
                faded.put(view, view.getAlpha());
                view.animate().alpha(0.12f).setDuration(400).start();
            } else if (!away && before != null) {
                view.animate().cancel();
                view.setAlpha(before);
                faded.remove(view);
            }
        }

        private boolean toCentre;

        private boolean clickableWithin(View view) {
            if (view.isClickable()) return true;
            if (!(view instanceof ViewGroup)) return false;
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (clickableWithin(group.getChildAt(i))) return true;
            }
            return false;
        }

        /** Whether Android would hand a touch here down to the view: every parent must contain it. */
        private boolean reaches(View view, int x, int y) {
            for (ViewParent p = view.getParent(); p instanceof View && p != decor; p = p.getParent()) {
                if (!bounds((View) p).contains(x, y)) return false;
            }
            return true;
        }

        private void forward(MotionEvent event) {
            MotionEvent copy = MotionEvent.obtain(event);
            if (toCentre) {
                copy.offsetLocation(forwarding.getWidth() / 2f - downX, forwarding.getHeight() / 2f - downY);
            } else {
                Rect at = bounds(forwarding);
                copy.offsetLocation(-at.left, -at.top);
            }
            forwarding.dispatchTouchEvent(copy);
            copy.recycle();
        }

        private void choose(int index) {
            String said = null;
            if (index == 0) {
                editing = !editing;
                picked.clear();
                said = editing ? "وضع التحريك: اسحب أي زر" : "وضع الاستعمال العادي";
            } else if (index == 1) {
                save();
                editing = false;
                picked.clear();
                said = "تم الحفظ";
            } else if (index == 2) {
                draft.clear();
                undo.clear();
                picked.clear();
                said = "رجع التصميم الأصلي، اضغط ✓ للحفظ";
            } else if (index == 3) {
                // Takes back the last move or delete, one step per tap.
                if (undo.isEmpty()) {
                    said = "لا يوجد شيء للتراجع عنه";
                } else {
                    String group = undo.get(undo.size() - 1)[2];
                    while (!undo.isEmpty() && undo.get(undo.size() - 1)[2].equals(group)) {
                        String[] last = undo.remove(undo.size() - 1);
                        if (last[1] == null) draft.remove(last[0]);
                        else draft.put(last[0], parse(last[1]));
                    }
                    picked.clear();
                    said = "تم التراجع";
                }
            } else if (index == 5) {
                if (editing && !picked.isEmpty()) {
                    step++;
                    for (Map.Entry<View, String> e : picked.entrySet()) {
                        remember(e.getValue());
                        DeletedButtons.remember(e.getKey(), e.getValue());
                        float[] gone = saved(e.getValue());
                        gone[2] = 1;
                        draft.put(e.getValue(), gone);
                        place(e.getKey(), gone);
                    }
                    picked.clear();
                    said = "تم الحذف، اضغط ✓ للحفظ أو ♻ للإرجاع";
                } else {
                    said = "فعّل ✎ وحدد عنصرا أولا";
                }
            } else if (index == 8) {
                showLayouts();
            } else if (index == 7) {
                showDeleted();
            } else if (index == 6) {
                prefs.edit().putBoolean(HIDDEN, true).apply();
                editing = false;
                picked.clear();
                said = "اختفى الزر. لإرجاعه أطفئ خيار تحريك الأزرار ثم فعّله";
            } else {
                load();
                editing = false;
                picked.clear();
                said = "تم الإلغاء";
            }
            open = false;
            if (said != null) Toast.makeText(activity, said, Toast.LENGTH_SHORT).show();
            schedule();
            invalidate();
        }

        /** Keeps what is on screen in a slot, or swaps to a kept one and saves it. */
        private void showLayouts() {
            Map<String, String> current = new HashMap<>();
            for (Map.Entry<String, float[]> e : draft.entrySet()) current.put(e.getKey(), text(e.getValue()));
            SavedLayouts.show(activity, current, this::useLayout);
        }

        /** Lists what was deleted; the one tapped comes back where it was. */
        private void showDeleted() {
            List<String> gone = new ArrayList<>();
            for (Map.Entry<String, float[]> entry : draft.entrySet()) {
                if (entry.getValue()[2] == 1) gone.add(entry.getKey());
            }
            DeletedButtons.show(activity, gone, key -> {
                float[] old = draft.get(key);
                if (old == null) return;
                step++;
                remember(key);
                float[] back = old.clone();
                back[2] = 0;
                if (unchanged(back)) draft.remove(key);
                else draft.put(key, back);
                schedule();
                Toast.makeText(activity, "رجع الزر، اضغط ✓ للحفظ", Toast.LENGTH_SHORT).show();
            });
        }

        @Override protected void onDraw(Canvas canvas) {
            // Under the controls, and whether or not buttons can be moved.
            if (NightFilter.draw(activity, canvas)) postInvalidateDelayed(60_000);
            if (Settings.GHOST_QUICK_BUTTON.get()) {
                if (inbox) ghost(canvas, ghostX(), ghostY());
            }
            if (!enabled() || prefs.getBoolean(HIDDEN, false)) return;
            if (bubbleX < 0) {
                bubbleX = 36 * dp;
                bubbleY = getHeight() * 0.4f;
            }
            bubbleX = Math.min(bubbleX, getWidth() - 26 * dp);
            bubbleY = Math.max(60 * dp, Math.min(bubbleY, getHeight() - 26 * dp));
            if (editing) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2 * dp);
                paint.setColor(0xFF25F4EE);
                paint.setPathEffect(new DashPathEffect(new float[]{6 * dp, 4 * dp}, 0));
                for (View view : picked.keySet()) {
                    if (!view.isShown() || !view.getGlobalVisibleRect(new Rect())) continue;
                    RectF box = new RectF(bounds(view));
                    box.inset(-4 * dp, -4 * dp);
                    canvas.drawRoundRect(box, 8 * dp, 8 * dp, paint);
                }
                paint.setPathEffect(null);
                paint.setColor(0xFFFFD60A);
                paint.setStrokeWidth(dp);
                if (holding && guideX >= 0) canvas.drawLine(guideX, 0, guideX, getHeight(), paint);
                if (holding && guideY >= 0) canvas.drawLine(0, guideY, getWidth(), guideY, paint);
                String[] tools = {"−", "+", "◐", "⧉", "⤺"};
                for (int i = 0; i < tools.length; i++) {
                    circle(canvas, barX(i), barY(), 24 * dp, i == 3 && multi ? 0xFFFE2C55 : 0xE6222222, tools[i]);
                }
            }
            if (open) {
                // A half circle that opens toward the middle of the screen.
                double facing = Math.atan2(getHeight() / 2f - bubbleY, getWidth() / 2f - bubbleX);
                for (int i = 0; i < spots.length; i++) {
                    double angle = facing + (i - 4) * Math.PI / 8;
                    spots[i][0] = Math.max(22 * dp, Math.min(getWidth() - 22 * dp, bubbleX + (float) Math.cos(angle) * 120 * dp));
                    spots[i][1] = Math.max(22 * dp, Math.min(getHeight() - 22 * dp, bubbleY + (float) Math.sin(angle) * 120 * dp));
                    circle(canvas, spots[i][0], spots[i][1], 22 * dp,
                            i == 0 && editing ? 0xFFFE2C55 : 0xE6222222, icons[i]);
                }
            }
            circle(canvas, bubbleX, bubbleY, 24 * dp, editing ? 0xE6FE2C55 : 0x99222222, "✥");
        }

        private void circle(Canvas canvas, float x, float y, float radius, int color, String icon) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawCircle(x, y, radius, paint);
            paint.setColor(0xFFFFFFFF);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(20 * dp);
            canvas.drawText(icon, x, y - (paint.ascent() + paint.descent()) / 2, paint);
        }
    }

    private static void showGuide(Activity activity) {
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dialog.setContentView(new Guide(activity, dialog));
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        dialog.show();
    }

    /** The how-to card: a looping animation of a button being dragged, the steps, and a close button. */
    private static final class Guide extends View {
        private final Dialog dialog;
        private final float dp;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long start = SystemClock.uptimeMillis();
        private static final String[] STEPS = {
                "١. اضغط الزر العائم ✥ ثم ✎ من الدائرة",
                "٢. اسحب الزر الذي تريد إلى مكانه",
                "٣. ✓ حفظ  ↺ الأصلي  ↶ تراجع ♻ المحذوفة  ✕ إلغاء  🗑 حذف",
                "للتنقل بين الصفحات أوقف وضع التحريك"};

        Guide(Context context, Dialog dialog) {
            super(context);
            this.dialog = dialog;
            dp = context.getResources().getDisplayMetrics().density;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension((int) (310 * dp), (int) (430 * dp));
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.scale(getWidth() / 310f, getHeight() / 430f);
            fill(canvas, 0, 0, 310, 430, 24, 0xFF161616);
            text(canvas, "تحريك الأزرار", 155, 32, 19, 0xFFFFFFFF);
            fill(canvas, 85, 48, 225, 260, 18, 0xFF000000);
            float t = ((SystemClock.uptimeMillis() - start) % 3000) / 3000f;
            float p = Math.max(0, Math.min(1, (t - 0.2f) / 0.55f));
            float x = 200 - 90 * p, y = 205 - 110 * p;
            paint.setColor(0xFF25F4EE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            canvas.drawLine(190, 188, 126, 110, paint);
            canvas.drawLine(126, 110, 128, 124, paint);
            canvas.drawLine(126, 110, 139, 115, paint);
            if (t > 0.1f) {
                paint.setPathEffect(new DashPathEffect(new float[]{5, 3}, 0));
                canvas.drawCircle(x, y, 19, paint);
                paint.setPathEffect(null);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFE2C55);
            canvas.drawCircle(x, y, 14, paint);
            text(canvas, "♥", x, y + 6, 16, 0xFFFFFFFF);
            text(canvas, "☝", x + 8, y + 36, 26, 0xFFFFFFFF);
            for (int i = 0; i < STEPS.length; i++) text(canvas, STEPS[i], 155, 288 + i * 24, 13, 0xFFDDDDDD);
            fill(canvas, 30, 378, 280, 416, 19, 0xFFFE2C55);
            text(canvas, "فهمت", 155, 402, 15, 0xFFFFFFFF);
            postInvalidateOnAnimation();
        }

        private void fill(Canvas canvas, float l, float t, float r, float b, float radius, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawRoundRect(new RectF(l, t, r, b), radius, radius, paint);
        }

        private void text(Canvas canvas, String value, float x, float y, float size, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(size);
            canvas.drawText(value, x, y, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getY() > getHeight() * 370f / 430f) dialog.dismiss();
            return true;
        }
    }
}
