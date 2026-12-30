package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.SweepGradient;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.os.Build;
import android.view.View;
import android.widget.ImageView;

import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** Cuts profile pictures to a chosen shape. */
public final class AvatarShapes {
    private static final String PREFS = "tiktokxor_avatar", KEY = "shape";
    private static final String[] NAMES = {"الأصلي", "مربع دائري", "سكوركل", "صدفة", "انفجار", "زهرة",
            "برسيم", "كوكي", "قوس", "قلب", "سداسي", "معين", "نجمة", "ثماني", "قطرة"};
    private static volatile int shape;

    private AvatarShapes() {}

    static void load(Context context) {
        shape = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, 0);
    }

    static boolean active() {
        return shape != 0;
    }

    /** A glass panel with a picture of every shape; tapping one applies it. */
    public static void pick(final Activity activity) {
        if (activity == null) return;
        ButtonMover.install(activity);
        final AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(new Grid(activity, which -> {
            shape = which;
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, which).apply();
            ButtonMover.refresh(activity);
            dialog.dismiss();
        }));
        dialog.show();
        SettingsUi.styleFramedDialog(dialog);
    }

    private interface Picked {
        void on(int shape);
    }

    private static final class Grid extends View {
        private static final int COLUMNS = 3, COUNT = 15;
        private final Picked picked;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Grid(Context context, Picked picked) {
            super(context);
            this.picked = picked;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            int screen = getResources().getDisplayMetrics().heightPixels;
            int rows = (COUNT + COLUMNS - 1) / COLUMNS;
            setMeasuredDimension(width, Math.min(width / COLUMNS * rows, (int) (screen * 0.75f)));
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth() / (float) COLUMNS, h = getHeight() / 5f, size = Math.min(w, h) * 0.78f;
            for (int i = 0; i < COUNT; i++) {
                canvas.save();
                canvas.translate(i % COLUMNS * w + (w - size) / 2, i / COLUMNS * h + (h - size) / 2);
                Path outline;
                if (i == 0) {
                    outline = new Path();
                    outline.addCircle(size / 2, size / 2, size / 2 - 3, Path.Direction.CW);
                } else {
                    outline = path(i, size, size);
                }
                // A sample profile picture cut to the shape.
                canvas.save();
                canvas.clipPath(outline);
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(0, 0, size, size, 0xFF25F4EE, 0xFFFE2C55, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, size, size, paint);
                paint.setShader(null);
                paint.setColor(0xE6FFFFFF);
                canvas.drawCircle(size / 2, size * 0.4f, size * 0.17f, paint);
                canvas.drawOval(new RectF(size * 0.2f, size * 0.62f, size * 0.8f, size * 1.15f), paint);
                canvas.restore();
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(i == shape ? size * 0.06f : size * 0.02f);
                paint.setColor(i == shape ? 0xFFFE2C55 : 0x99FFFFFF);
                canvas.drawPath(outline, paint);
                canvas.restore();
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() != MotionEvent.ACTION_UP) return true;
            int column = (int) (event.getX() * COLUMNS / getWidth());
            int index = (int) (event.getY() * 5 / getHeight()) * COLUMNS + column;
            if (index >= 0 && index < COUNT) picked.on(index);
            return true;
        }
    }

    static void apply(View view) {
        if (Build.VERSION.SDK_INT < 23 || view instanceof android.view.ViewGroup) return;
        Drawable current = view.getForeground();
        Mask mask = current instanceof Mask ? (Mask) current : null;
        if (mask == null && (shape == 0 || !(isAvatar(view) || isRingSlot(view) || isRoundInList(view)))) return;
        if (shape == 0) {
            view.setForeground(mask.previous);
            view.setLayerType(View.LAYER_TYPE_NONE, null);
            return;
        }
        if (mask == null || mask.shape != shape) {
            // Erasing pixels needs the view drawn into its own layer.
            view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            mask = new Mask(shape, mask == null ? current : mask.previous);
            view.setForeground(mask);
        }
        // Looked at again on every pass: list rows are reused and ring colors change.
        if (mask.readRing(view)) view.invalidate();
    }

    /** When each unnamed list picture was last looked at. */
    private static final java.util.WeakHashMap<View, Long> looked = new java.util.WeakHashMap<>();

    /**
     * Live accounts in the inbox use views that don't say they are avatars. Takes a big enough
     * picture in a list that draws as a circle or a ring.
     */
    private static boolean isRoundInList(View view) {
        float dp = view.getResources().getDisplayMetrics().density;
        int width = view.getWidth();
        if (!(view instanceof ImageView) || width < 40 * dp || width > 120 * dp
                || Math.abs(width - view.getHeight()) > 2) return false;
        boolean inList = false;
        for (android.view.ViewParent p = view.getParent(); p instanceof View && !inList; p = p.getParent()) {
            inList = ButtonMover.isList((View) p);
        }
        if (!inList) return false;
        Long last = looked.get(view);
        long now = android.os.SystemClock.uptimeMillis();
        if (last != null && now - last < 1000) return false;
        looked.put(view, now);
        try {
            int size = 48;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(size / (float) width, size / (float) width);
            view.draw(canvas);
            boolean cornersEmpty = Color.alpha(bitmap.getPixel(3, 3)) < 16
                    && Color.alpha(bitmap.getPixel(size - 4, 3)) < 16
                    && Color.alpha(bitmap.getPixel(3, size - 4)) < 16
                    && Color.alpha(bitmap.getPixel(size - 4, size - 4)) < 16;
            // A circle or a ring reaches the middle of every side; a small icon does not.
            boolean sidesPainted = true;
            int[][] from = {{size - 1, size / 2, -1, 0}, {size / 2, size - 1, 0, -1},
                    {0, size / 2, 1, 0}, {size / 2, 0, 0, 1}};
            for (int[] side : from) {
                boolean hit = false;
                for (int step = 0; step < size / 8 && !hit; step++) {
                    hit = Color.alpha(bitmap.getPixel(side[0] + side[2] * step, side[1] + side[3] * step)) >= 24;
                }
                sidesPainted &= hit;
            }
            bitmap.recycle();
            return cornersEmpty && sidesPainted;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final java.util.WeakHashMap<View, Boolean> logged = new java.util.WeakHashMap<>();

    /**
     * The first picture inside TikTok's avatar box is where it draws the story or live ring. The
     * live one need not be exactly square.
     */
    private static boolean isRingSlot(View view) {
        if (!(view instanceof ImageView) || !(view.getParent() instanceof android.view.ViewGroup)) return false;
        android.view.ViewGroup box = (android.view.ViewGroup) view.getParent();
        if (!box.getClass().getName().contains("AvatarComponent") || box.getChildAt(0) != view) return false;
        float dp = view.getResources().getDisplayMetrics().density;
        int w = view.getWidth(), h = view.getHeight();
        if (logged.put(box, Boolean.TRUE) == null) {
            // Temporary: says what the box holds, in case a ring still comes out round.
            StringBuilder said = new StringBuilder("box ").append(box.getWidth()).append('x').append(box.getHeight());
            for (int i = 0; i < box.getChildCount(); i++) {
                View child = box.getChildAt(i);
                said.append(" | ").append(child.getClass().getName()).append(' ').append(child.getWidth())
                        .append('x').append(child.getHeight()).append(" v").append(child.getVisibility());
            }
            android.util.Log.i("XORRING", said.toString());
        }
        return view.isShown() && w >= 24 * dp && w >= h * 0.85f && w <= h * 1.18f;
    }

    /** A square picture that says it is an avatar by its class or id, or fills an avatar box. */
    private static boolean isAvatar(View view) {
        float dp = view.getResources().getDisplayMetrics().density;
        if (view.getWidth() < 24 * dp || Math.abs(view.getWidth() - view.getHeight()) > 2) return false;
        View at = view;
        for (int depth = 0; depth < 3 && at != null; depth++) {
            // A small badge inside an avatar box is not the picture.
            if (view.getWidth() < at.getWidth() * 0.6f) return false;
            if (saysAvatar(at)) return true;
            at = at.getParent() instanceof View ? (View) at.getParent() : null;
        }
        return false;
    }

    private static boolean saysAvatar(View view) {
        for (Class<?> c = view.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
            if (c.getName().contains("Avatar")) return true;
        }
        int id = view.getId();
        if (id == View.NO_ID || (id >>> 24) == 0) return false;
        try {
            return view.getResources().getResourceEntryName(id).contains("avatar");
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** The shape inside a w by h box, kept within the circle TikTok already cuts. */
    static Path path(int shape, float w, float h) {
        float r = Math.min(w, h) / 2, x = w / 2, y = h / 2, s = r * 0.8f;
        Path path = new Path();
        RectF box = new RectF(x - s, y - s, x + s, y + s);
        switch (shape) {
            case 1:
                path.addRoundRect(box, s * 0.3f, s * 0.3f, Path.Direction.CW);
                return path;
            case 2:
                path.addRoundRect(box, s * 0.6f, s * 0.6f, Path.Direction.CW);
                return path;
            case 8:
                path.addRoundRect(box, new float[]{s, s, s, s, s / 5, s / 5, s / 5, s / 5}, Path.Direction.CW);
                return path;
            case 9:
                path.moveTo(x, y + r * 0.9f);
                path.cubicTo(x - r * 1.4f, y, x - r * 0.7f, y - r * 1.1f, x, y - r * 0.4f);
                path.cubicTo(x + r * 0.7f, y - r * 1.1f, x + r * 1.4f, y, x, y + r * 0.9f);
                return path;
            case 14:
                path.moveTo(x, y - r);
                path.arcTo(new RectF(x - r * 0.82f, y - r * 0.64f, x + r * 0.82f, y + r), -35, 250);
                path.close();
                return path;
            default:
                break;
        }
        int points = shape == 10 ? 6 : shape == 11 ? 4 : shape == 13 ? 8 : shape == 12 ? 10 : 180;
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points - Math.PI / 2;
            double radius = r;
            if (shape == 3) radius = r * (0.93 + 0.07 * Math.cos(10 * a));
            else if (shape == 4) radius = r * (0.88 + 0.12 * Math.abs(Math.cos(6 * a)));
            else if (shape == 5) radius = r * (0.86 + 0.14 * Math.cos(8 * (a + Math.PI / 2)));
            else if (shape == 6) radius = r * (0.8 + 0.2 * Math.cos(4 * (a + Math.PI / 2)));
            else if (shape == 7) radius = r * (0.95 + 0.05 * Math.cos(7 * a));
            else if (shape == 12 && i % 2 == 1) radius = r * 0.65;
            float px = x + (float) (radius * Math.cos(a)), py = y + (float) (radius * Math.sin(a));
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        return path;
    }

    /** Reused for every ring reading; only the UI thread touches it. */
    private static final Bitmap scratch = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);

    private static final class Mask extends Drawable {
        final int shape;
        final Drawable previous;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mask(int shape, Drawable previous) {
            this.shape = shape;
            this.previous = previous;
        }

        /** Set while the view draws itself for a look, so the mask stays out of the picture. */
        private boolean looking;
        /** Colors at right, bottom, left and top when the view is a story ring, else null. */
        private int[] ring;
        private long readAt;
        private float thickness;

        /** A story ring is empty in the middle and painted near its edge. True if that changed. */
        boolean readRing(View view) {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - readAt < 1500) return false;
            readAt = now;
            int[] found = null;
            float width = 0;
            looking = true;
            try {
                int size = 96;
                Bitmap bitmap = scratch;
                bitmap.eraseColor(0);
                Canvas canvas = new Canvas(bitmap);
                canvas.scale(size / (float) view.getWidth(), size / (float) view.getHeight());
                view.draw(canvas);
                int mid = size / 2;
                boolean hollow = true;
                for (int d = -16; d <= 16; d += 8) {
                    hollow &= Color.alpha(bitmap.getPixel(mid + d, mid)) < 16
                            && Color.alpha(bitmap.getPixel(mid, mid + d)) < 16;
                }
                if (hollow) {
                    int[][] from = {{size - 1, mid, -1, 0}, {mid, size - 1, 0, -1}, {0, mid, 1, 0}, {mid, 0, 0, 1}};
                    int[] colors = new int[4];
                    int painted = 0;
                    for (int side = 0; side < 4; side++) {
                        for (int step = 0; step < size / 4; step++) {
                            int pixel = bitmap.getPixel(from[side][0] + from[side][2] * step,
                                    from[side][1] + from[side][3] * step);
                            if (Color.alpha(pixel) < 24) continue;
                            if (colors[side] == 0) colors[side] = pixel;
                            painted++;
                        }
                    }
                    int any = 0;
                    for (int color : colors) if (color != 0) any = color;
                    // In the ring's own place, one painted side is enough; fill the others from it.
                    if (any != 0 && isRingSlot(view)) {
                        for (int side = 0; side < 4; side++) if (colors[side] == 0) colors[side] = any;
                    }
                    if (colors[0] != 0 && colors[1] != 0 && colors[2] != 0 && colors[3] != 0) {
                        found = colors;
                        width = painted / 4f / size;
                    }
                }
            } catch (Throwable ignored) {
                // Some pictures can't be drawn off screen; they are not rings.
            } finally {
                looking = false;
            }
            if (java.util.Arrays.equals(ring, found) && thickness == width) return false;
            ring = found;
            thickness = width;
            return true;
        }

        @Override public void draw(Canvas canvas) {
            if (looking) return;
            int w = getBounds().width(), h = getBounds().height();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            if (ring == null) {
                Path outside = path(shape, w, h);
                outside.setFillType(Path.FillType.INVERSE_WINDING);
                canvas.drawPath(outside, paint);
                paint.setXfermode(null);
                return;
            }
            // Replace TikTok's circle with a ring of the chosen shape in the same colors.
            canvas.drawRect(0, 0, w, h, paint);
            paint.setXfermode(null);
            float stroke = Math.max(2, w * thickness);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(0xFF000000);
            paint.setShader(new SweepGradient(w / 2f, h / 2f,
                    new int[]{ring[0], ring[1], ring[2], ring[3], ring[0]}, null));
            canvas.save();
            canvas.translate(stroke / 2, stroke / 2);
            canvas.drawPath(path(shape, w - stroke, h - stroke), paint);
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) {}

        @Override public void setColorFilter(ColorFilter filter) {}

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
