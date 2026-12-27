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
import android.os.Build;
import android.view.View;
import android.widget.ImageView;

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

    public static void pick(final Activity activity) {
        if (activity == null) return;
        ButtonMover.install(activity);
        new AlertDialog.Builder(activity)
                .setTitle("أشكال صور الحسابات")
                .setSingleChoiceItems(NAMES, shape, (dialog, which) -> {
                    shape = which;
                    activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, which).apply();
                    ButtonMover.refresh(activity);
                    dialog.dismiss();
                })
                .show();
    }

    static void apply(View view) {
        if (Build.VERSION.SDK_INT < 23 || !(view instanceof ImageView)) return;
        boolean ours = view.getForeground() instanceof Mask;
        if (!ours && shape == 0) return;
        if (!ours && (view.getForeground() != null || !isAvatar(view))) return;
        if (shape == 0) {
            view.setForeground(null);
            view.setLayerType(View.LAYER_TYPE_NONE, null);
        } else if (!ours || ((Mask) view.getForeground()).shape != shape) {
            // The mask erases pixels, which needs the picture drawn into its own layer.
            view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            view.setForeground(new Mask(shape));
        }
    }

    private static boolean isAvatar(View view) {
        if (view.getWidth() < 24 || Math.abs(view.getWidth() - view.getHeight()) > 2) return false;
        for (Class<?> c = view.getClass(); c != null && c != ImageView.class; c = c.getSuperclass()) {
            if (c.getName().contains("Avatar")) return true;
        }
        return false;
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
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mask(int shape) {
            this.shape = shape;
            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        }

        @Override public void draw(Canvas canvas) {
            Path outside = path(shape, getBounds().width(), getBounds().height());
            outside.setFillType(Path.FillType.INVERSE_WINDING);
            canvas.drawPath(outside, paint);
        }

        @Override public void setAlpha(int alpha) {}

        @Override public void setColorFilter(ColorFilter filter) {}

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
