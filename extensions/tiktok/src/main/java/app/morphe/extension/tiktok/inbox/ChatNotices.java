package app.morphe.extension.tiktok.inbox;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.tiktok.settings.Settings;

/**
 * Turns the dark panels left in a chat into glass: the typing bubble, sticker notices and reply
 * quotes. They carry no name to hook, so they are found by their solid dark background.
 */
final class ChatNotices {
    private ChatNotices() {
    }

    /** Backgrounds already looked at, so each is rendered once. */
    private static final Map<Drawable, Boolean> DARK = new WeakHashMap<>();

    static void sweep(View page) {
        if (page == null) return;
        if (!Settings.CHAT_GLASS_BUBBLES.get() && !Settings.CHAT_GLASS_NOTICES.get()) return;
        walk(page, false, 0);
    }

    private static void walk(View view, boolean inList, int depth) {
        if (depth > 14 || view.getVisibility() != View.VISIBLE) return;
        if (inList) restyle(view);
        if (!(view instanceof ViewGroup)) return;
        boolean list = inList;
        for (Class<?> c = view.getClass(); c != null && !list; c = c.getSuperclass()) {
            list = c.getName().endsWith("RecyclerView");
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) walk(group.getChildAt(i), list, depth + 1);
    }

    private static void restyle(View view) {
        Drawable background = view.getBackground();
        if (background == null || background instanceof GlassChatBubble.Glass) return;
        if (view instanceof ImageView && ((ImageView) view).getDrawable() != null) return;
        float dp = view.getResources().getDisplayMetrics().density;
        int width = view.getWidth(), height = view.getHeight();
        int screenWidth = view.getResources().getDisplayMetrics().widthPixels;
        int screenHeight = view.getResources().getDisplayMetrics().heightPixels;
        if (width < 24 * dp || height < 20 * dp || width > screenWidth * 0.92f || height > screenHeight / 4) return;
        // The typing bubble is small and goes with the bubbles; the rest has its own switch.
        boolean typing = height <= 52 * dp && width <= 100 * dp;
        if (typing ? !Settings.CHAT_GLASS_BUBBLES.get() : !Settings.CHAT_GLASS_NOTICES.get()) return;
        if (!dark(background)) return;
        int l = view.getPaddingLeft(), t = view.getPaddingTop(), r = view.getPaddingRight(), b = view.getPaddingBottom();
        view.setBackgroundTintList(null);
        view.setBackground(new GlassChatBubble.Glass(dp));
        view.setPadding(l, t, r, b);
        GlassChatBubble.readable(view);
    }

    private static boolean dark(Drawable background) {
        Boolean known = DARK.get(background);
        if (known != null) return known;
        boolean dark = false;
        Rect old = background.copyBounds();
        try {
            Bitmap look = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888);
            background.setBounds(0, 0, 40, 20);
            background.draw(new Canvas(look));
            int middle = look.getPixel(20, 10);
            look.recycle();
            dark = Color.alpha(middle) > 150
                    && Color.red(middle) < 55 && Color.green(middle) < 55 && Color.blue(middle) < 60;
        } catch (RuntimeException failure) {
            // A background that can't be drawn off screen is left as it is.
        } finally {
            background.setBounds(old);
        }
        DARK.put(background, dark);
        return dark;
    }

    private static final Map<View, Boolean> LOGGED = new WeakHashMap<>();

    /** Text that would vanish into what is behind the glass is turned the other way. */
    static void recolor(View view) {
        boolean dark = darkBehind(view);
        // Some styles keep the words beside the bubble's background rather than inside it.
        View root = view;
        if (!hasText(view, 0) && view.getParent() instanceof View) root = (View) view.getParent();
        recolor(root, dark, 0);
        if (LOGGED.put(view, Boolean.TRUE) == null) {
            // Temporary: says what a bubble is made of, in case its text still doesn't change.
            StringBuilder said = new StringBuilder("dark=").append(dark);
            describe(root, said, 0);
            android.util.Log.i("XORTEXT", said.toString());
        }
    }

    /**
     * Reads what is really behind the message. TikTok can be dark while the phone is light, so
     * the phone's theme isn't asked.
     */
    private static boolean darkBehind(View view) {
        for (Object at = view.getParent(); at instanceof View; at = ((View) at).getParent()) {
            Drawable background = ((View) at).getBackground();
            if (background == null) continue;
            Rect old = background.copyBounds();
            try {
                Bitmap look = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
                background.setBounds(0, 0, 8, 8);
                background.draw(new Canvas(look));
                int middle = look.getPixel(4, 4);
                look.recycle();
                if (Color.alpha(middle) > 200) return light(middle) < 128;
            } catch (RuntimeException failure) {
                // Try the next parent.
            } finally {
                background.setBounds(old);
            }
        }
        return true;
    }

    private static int light(int color) {
        return (Color.red(color) * 3 + Color.green(color) * 6 + Color.blue(color)) / 10;
    }

    private static boolean hasText(View view, int depth) {
        if (view instanceof TextView) return true;
        if (depth > 5 || !(view instanceof ViewGroup)) return false;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (hasText(group.getChildAt(i), depth + 1)) return true;
        }
        return false;
    }

    private static void recolor(View view, boolean dark, int depth) {
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            int light = light(text.getCurrentTextColor());
            if (dark && light < 110) text.setTextColor(Color.WHITE);
            else if (!dark && light > 190) text.setTextColor(Color.BLACK);
        }
        if (depth > 5 || !(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) recolor(group.getChildAt(i), dark, depth + 1);
    }

    private static void describe(View view, StringBuilder said, int depth) {
        said.append(" | ").append(depth).append(' ').append(view.getClass().getName());
        if (view instanceof TextView) {
            said.append(" color=").append(Integer.toHexString(((TextView) view).getCurrentTextColor()));
        }
        if (depth > 4 || said.length() > 1500 || !(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) describe(group.getChildAt(i), said, depth + 1);
    }
}
