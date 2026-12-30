package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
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
                    && !Settings.AUTO_FADE_BUTTONS.get() && !NightFilter.on(activity)) return;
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
        private float[] startOffset;
        private boolean open, onBubble, dragged, scheduled;
        private View selected, forwarding;
        private String selectedKey;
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
                            || Settings.AUTO_FADE_BUTTONS.get()) walk(decor);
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
                    && !Settings.AUTO_FADE_BUTTONS.get() && faded.isEmpty())) return;
            scheduled = true;
            postDelayed(apply, Math.max(0, 200 - (SystemClock.uptimeMillis() - lastApply)));
        }

        private void walk(View view) {
            if (view == this) return;
            AvatarShapes.apply(view);
            fade(view);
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
            return small && (leaf || view.isClickable()) ? view : null;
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
                startOffset = null;
                onBubble = false;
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
                    if (editing && selected != null) {
                        for (int i = 0; i < 3; i++) {
                            if (Math.hypot(x - barX(i), y - barY()) < 26 * dp) {
                                resize(i);
                                return true;
                            }
                        }
                    }
                    if (editing) {
                        open = false;
                        View hit = find(decor, (int) x, (int) y);
                        selected = hit == null ? null : buttonOf(hit);
                        if (selected != null && inListRow(selected)) {
                            selected = null;
                            Toast.makeText(activity, "صفوف القوائم لا تتحرك", Toast.LENGTH_SHORT).show();
                        }
                        if (selected != null) {
                            selectedKey = key(activity, selected);
                            float[] old = draft.get(selectedKey);
                            startOffset = old == null ? new float[]{0, 0, 0, 1, 1} : old.clone();
                            undo.add(new String[]{selectedKey, old == null ? null : text(old)});
                        }
                        invalidate();
                        return true;
                    }
                }
                // A button dragged outside its parent gets no touches of its own, so hand them over.
                for (View view : moved.keySet()) {
                    if (view.isShown() && view.getParent() instanceof View && bounds(view).contains((int) x, (int) y)
                            && !bounds((View) view.getParent()).contains((int) x, (int) y)) {
                        forwarding = view;
                        forward(event);
                        return true;
                    }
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
                } else if (startOffset != null && selected != null) {
                    float[] offset = startOffset.clone();
                    offset[0] += x - downX;
                    offset[1] += y - downY;
                    draft.put(selectedKey, offset);
                    place(selected, offset);
                }
                invalidate();
                return true;
            }
            if (onBubble) {
                if (dragged) prefs.edit().putFloat(BUBBLE_X, bubbleX).putFloat(BUBBLE_Y, bubbleY).apply();
                else open = !open;
            } else if (startOffset != null && !dragged && !undo.isEmpty()) {
                undo.remove(undo.size() - 1);
            }
            invalidate();
            return true;
        }

        private float barX(int i) {
            return getWidth() / 2f + (i - 1) * 60 * dp;
        }

        private float barY() {
            return getHeight() - 150 * dp;
        }

        /** 0 smaller, 1 bigger, 2 steps through full, faded and faint. */
        private void resize(int which) {
            float[] old = draft.get(selectedKey);
            undo.add(new String[]{selectedKey, old == null ? null : text(old)});
            float[] next = old == null ? new float[]{0, 0, 0, 1, 1} : old.clone();
            if (which == 2) next[4] = next[4] > 0.8f ? 0.65f : next[4] > 0.5f ? 0.35f : 1;
            else next[3] = Math.max(0.5f, Math.min(2f, Math.round((next[3] + (which == 0 ? -0.1f : 0.1f)) * 10) / 10f));
            draft.put(selectedKey, next);
            startOffset = null;
            place(selected, next);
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

        private void forward(MotionEvent event) {
            Rect at = bounds(forwarding);
            MotionEvent copy = MotionEvent.obtain(event);
            copy.offsetLocation(-at.left, -at.top);
            forwarding.dispatchTouchEvent(copy);
            copy.recycle();
        }

        private void choose(int index) {
            String said = null;
            if (index == 0) {
                editing = !editing;
                selected = null;
                said = editing ? "وضع التحريك: اسحب أي زر" : "وضع الاستعمال العادي";
            } else if (index == 1) {
                save();
                editing = false;
                selected = null;
                said = "تم الحفظ";
            } else if (index == 2) {
                draft.clear();
                undo.clear();
                selected = null;
                said = "رجع التصميم الأصلي، اضغط ✓ للحفظ";
            } else if (index == 3) {
                // Takes back the last move or delete, one step per tap.
                if (undo.isEmpty()) {
                    said = "لا يوجد شيء للتراجع عنه";
                } else {
                    String[] last = undo.remove(undo.size() - 1);
                    if (last[1] == null) {
                        draft.remove(last[0]);
                    } else {
                        draft.put(last[0], parse(last[1]));
                    }
                    selected = null;
                    said = "تم التراجع";
                }
            } else if (index == 5) {
                if (editing && selected != null) {
                    float[] old = draft.get(selectedKey);
                    undo.add(new String[]{selectedKey, old == null ? null : text(old)});
                    DeletedButtons.remember(selected, selectedKey);
                    float[] gone = old == null ? new float[]{0, 0, 0, 1, 1} : old.clone();
                    gone[2] = 1;
                    draft.put(selectedKey, gone);
                    place(selected, gone);
                    selected = null;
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
                selected = null;
                said = "اختفى الزر. لإرجاعه أطفئ خيار تحريك الأزرار ثم فعّله";
            } else {
                load();
                editing = false;
                selected = null;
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
            SavedLayouts.show(activity, current, saved -> {
                draft.clear();
                for (Map.Entry<String, String> e : saved.entrySet()) {
                    try {
                        draft.put(e.getKey(), parse(e.getValue()));
                    } catch (RuntimeException ignored) {
                    }
                }
                selected = null;
                editing = false;
                save();
                lastApply = 0;
                schedule();
                invalidate();
            });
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
                undo.add(new String[]{key, text(old)});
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
            if (!enabled() || prefs.getBoolean(HIDDEN, false)) return;
            if (bubbleX < 0) {
                bubbleX = 36 * dp;
                bubbleY = getHeight() * 0.4f;
            }
            bubbleX = Math.min(bubbleX, getWidth() - 26 * dp);
            bubbleY = Math.max(60 * dp, Math.min(bubbleY, getHeight() - 26 * dp));
            if (editing && selected != null && selected.isShown()) {
                RectF box = new RectF(bounds(selected));
                box.inset(-4 * dp, -4 * dp);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2 * dp);
                paint.setColor(0xFF25F4EE);
                paint.setPathEffect(new DashPathEffect(new float[]{6 * dp, 4 * dp}, 0));
                canvas.drawRoundRect(box, 8 * dp, 8 * dp, paint);
                paint.setPathEffect(null);
            }
            if (editing && selected != null) {
                circle(canvas, barX(0), barY(), 24 * dp, 0xE6222222, "−");
                circle(canvas, barX(1), barY(), 24 * dp, 0xE6222222, "+");
                circle(canvas, barX(2), barY(), 24 * dp, 0xE6222222, "◐");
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
