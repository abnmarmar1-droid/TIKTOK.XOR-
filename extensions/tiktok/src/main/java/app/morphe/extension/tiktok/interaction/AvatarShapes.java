package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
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
        if (Build.VERSION.SDK_INT < 23 || !(view instanceof ImageView)) return;
        Drawable current = view.getForeground();
        Mask mask = current instanceof Mask ? (Mask) current : null;
        if (mask == null && (shape == 0 || !isAvatar(view))) return;
        if (shape == 0) {
            view.setForeground(mask.previous);
            view.setLayerType(View.LAYER_TYPE_NONE, null);
        } else if (mask == null || mask.shape != shape) {
            // The mask erases pixels, which needs the picture drawn into its own layer.
            view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            view.setForeground(new Mask(shape, mask == null ? current : mask.previous));
        }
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
                path.lineTo(x + r * 0.71f, y - r * 0.29f);
                path.arcTo(new RectF(x - r, y - r, x + r, y + r), -45, 270);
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

    private static final class Mask extends Drawable {
        final int shape;
        final Drawable previous;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mask(int shape, Drawable previous) {
            this.shape = shape;
            this.previous = previous;
        }

        @Override public void draw(Canvas canvas) {
            int w = getBounds().width(), h = getBounds().height();
            Path outside = path(shape, w, h);
            outside.setFillType(Path.FillType.INVERSE_WINDING);
            paint.setStyle(Paint.Style.FILL);
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            canvas.drawPath(outside, paint);
            // A thin white edge, so the shape reads on dark and light videos.
            paint.setXfermode(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2, w * 0.035f));
            paint.setColor(0xFFFFFFFF);
            canvas.drawPath(path(shape, w, h), paint);
        }

        @Override public void setAlpha(int alpha) {}

        @Override public void setColorFilter(ColorFilter filter) {}

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
