/*
 * LiquidGlass: True translucent frosted liquid glass drawables with directional
 * specular refraction rims and a soft ambient mesh backdrop (API 24+, zero deps).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Pure-Canvas Apple-style translucent Liquid Glass:
 * <ul>
 *   <li><b>ambientBackdrop</b>: soft multi-color mesh glow so translucent glass refracts rich color.</li>
 *   <li><b>frostedCard</b>: ultra-clean translucent glass panel/pill with razor-thin diagonal specular rim.</li>
 *   <li><b>frostedInteractive</b>: calm translucent glass at rest, luminous floating glass lens on press.</li>
 *   <li><b>iconBubble</b>: circular/squircle translucent frosted glass bubble for icons.</li>
 * </ul>
 */
public final class LiquidGlass {

    /** Soft luminous sky-blue tint matching the active icon/lens accent in the reference video. */
    public static final @ColorInt int LENS_BLUE_DARK = 0xFFA8C7FA;
    public static final @ColorInt int LENS_BLUE_LIGHT = 0xFF2563EB;

    private LiquidGlass() {
    }

    /** Full-screen subtle multi-color mesh backdrop behind all translucent glass surfaces. */
    public static Drawable ambientBackdrop(boolean dark) {
        return new AmbientBackdropDrawable(dark);
    }

    /** Translucent frosted liquid glass surface (capsule/pill/rounded card). */
    public static Drawable frostedCard(Context context, float radiusDp, boolean elevated) {
        float d = context.getResources().getDisplayMetrics().density;
        return frostedCard(radiusDp * d, radiusDp * d, d, SettingsUi.isDarkMode(), elevated, false);
    }

    /** Frosted card with separate top & bottom corner radii (for grouped rows). */
    public static Drawable frostedCard(float topR, float botR, float density,
                                       boolean dark, boolean elevated, boolean active) {
        return new FrostedGlassDrawable(topR, botR, density, dark, elevated, active);
    }

    /** Interactive translucent glass tile/pill that shifts into a brighter floating glass lens on press. */
    public static Drawable frostedInteractive(Context context, float radiusDp) {
        float d = context.getResources().getDisplayMetrics().density;
        float r = radiusDp * d;
        boolean dark = SettingsUi.isDarkMode();
        StateListDrawable states = new StateListDrawable();
        Drawable active = new FrostedGlassDrawable(r, r, d, dark, true, true);
        Drawable idle = new FrostedGlassDrawable(r, r, d, dark, false, false);
        states.addState(new int[]{android.R.attr.state_pressed}, active);
        states.addState(new int[]{android.R.attr.state_focused}, active);
        states.addState(new int[]{android.R.attr.state_selected}, active);
        states.addState(new int[]{}, idle);
        return states;
    }

    /** Floating luminous glass lens pill (for Diagnostics / action pills / active chip). */
    public static Drawable lensPill(Context context, float radiusDp, boolean dark) {
        float d = context.getResources().getDisplayMetrics().density;
        float r = radiusDp * d;
        StateListDrawable states = new StateListDrawable();
        Drawable pressed = new FrostedGlassDrawable(r, r, d, dark, true, true);
        Drawable normal = new FrostedGlassDrawable(r, r, d, dark, true, false);
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{android.R.attr.state_focused}, pressed);
        states.addState(new int[]{}, normal);
        return states;
    }

    /** Translucent circular/squircle glass bubble behind icons. */
    public static Drawable iconBubble(Context context, @ColorInt int tint, float radiusDp) {
        float d = context.getResources().getDisplayMetrics().density;
        return new GlassBubbleDrawable(tint, radiusDp * d, d, SettingsUi.isDarkMode());
    }

    /** Soft multi-color radial glow backdrop that shines through frosted glass cards. */
    private static final class AmbientBackdropDrawable extends Drawable {
        private final boolean dark;
        private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orb1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orb2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orb3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orb4 = new Paint(Paint.ANTI_ALIAS_FLAG);

        AmbientBackdropDrawable(boolean dark) {
            this.dark = dark;
        }

        @Override
        protected void onBoundsChange(@NonNull Rect b) {
            super.onBoundsChange(b);
            float w = Math.max(1f, b.width());
            float h = Math.max(1f, b.height());

            if (dark) {
                basePaint.setShader(new LinearGradient(
                        0, b.top, w, b.bottom,
                        new int[]{0xFF0E1220, 0xFF0B0E18, 0xFF10131F},
                        null, Shader.TileMode.CLAMP));
                orb1.setShader(new RadialGradient(
                        w * 0.16f, h * 0.14f, Math.max(w, h) * 0.56f,
                        new int[]{0x484F7CFF, 0x184F7CFF, 0x004F7CFF},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                orb2.setShader(new RadialGradient(
                        w * 0.88f, h * 0.28f, Math.max(w, h) * 0.52f,
                        new int[]{0x42FF5E62, 0x16FF5E62, 0x00FF5E62},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                orb3.setShader(new RadialGradient(
                        w * 0.22f, h * 0.72f, Math.max(w, h) * 0.54f,
                        new int[]{0x3E7C4DFF, 0x147C4DFF, 0x007C4DFF},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                orb4.setShader(new RadialGradient(
                        w * 0.82f, h * 0.86f, Math.max(w, h) * 0.48f,
                        new int[]{0x3600D2FF, 0x1000D2FF, 0x0000D2FF},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            } else {
                basePaint.setShader(new LinearGradient(
                        0, b.top, w, b.bottom,
                        new int[]{0xFFE8EEFA, 0xFFF2ECF8, 0xFFFAEFE9},
                        null, Shader.TileMode.CLAMP));
                orb1.setShader(new RadialGradient(
                        w * 0.15f, h * 0.15f, Math.max(w, h) * 0.58f,
                        new int[]{0x5593B4FF, 0x1E93B4FF, 0x0093B4FF},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                orb2.setShader(new RadialGradient(
                        w * 0.88f, h * 0.30f, Math.max(w, h) * 0.52f,
                        new int[]{0x50FFA3A8, 0x1CFFA3A8, 0x00FFA3A8},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                orb3.setShader(new RadialGradient(
                        w * 0.25f, h * 0.74f, Math.max(w, h) * 0.55f,
                        new int[]{0x48C4B5FD, 0x18C4B5FD, 0x00C4B5FD},
                        new float[]{0f, 0.54f, 1f}, Shader.TileMode.CLAMP));
                orb4.setShader(new RadialGradient(
                        w * 0.84f, h * 0.88f, Math.max(w, h) * 0.48f,
                        new int[]{0x4286E3FF, 0x1486E3FF, 0x0086E3FF},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
            }
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            canvas.drawRect(b, basePaint);
            canvas.drawRect(b, orb1);
            canvas.drawRect(b, orb2);
            canvas.drawRect(b, orb3);
            canvas.drawRect(b, orb4);
        }

        @Override
        public void setAlpha(int alpha) {
            basePaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter filter) {
            basePaint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    /** Ultra-clean translucent frosted glass panel with diagonal specular refraction rim. */
    private static final class FrostedGlassDrawable extends Drawable {
        private final float topR;
        private final float botR;
        private final float density;
        private final boolean dark;
        private final boolean elevated;
        private final boolean active;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();
        private final RectF rect = new RectF();
        private final float[] radii;

        FrostedGlassDrawable(float topR, float botR, float density,
                             boolean dark, boolean elevated, boolean active) {
            this.topR = topR;
            this.botR = botR;
            this.density = density;
            this.dark = dark;
            this.elevated = elevated;
            this.active = active;
            this.radii = new float[]{topR, topR, topR, topR, botR, botR, botR, botR};

            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(Math.max(1f, (active ? 1.35f : 1.0f) * density));
        }

        @Override
        protected void onBoundsChange(@NonNull Rect b) {
            super.onBoundsChange(b);
            float h = Math.max(1f, b.height());

            if (dark) {
                int topFill = active ? 0x42FFFFFF : elevated ? 0x2BFFFFFF : 0x1FFFFFFF;
                int botFill = active ? 0x26A8C7FA : elevated ? 0x16FFFFFF : 0x0FFFFFFF;
                fillPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        new int[]{topFill, botFill},
                        null, Shader.TileMode.CLAMP));
                sheenPaint.setShader(new LinearGradient(
                        0, b.top, 0, b.top + h * 0.45f,
                        new int[]{active ? 0x2EFFFFFF : 0x1AFFFFFF, 0x00FFFFFF},
                        null, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        active
                                ? new int[]{0xDDFFFFFF, 0x55A8C7FA, 0x22FFFFFF, 0x99FFFFFF}
                                : new int[]{0x66FFFFFF, 0x24FFFFFF, 0x12FFFFFF, 0x3DFFFFFF},
                        new float[]{0f, 0.35f, 0.68f, 1f},
                        Shader.TileMode.CLAMP));
            } else {
                int topFill = active ? 0xE6FFFFFF : elevated ? 0xB8FFFFFF : 0x8CFFFFFF;
                int botFill = active ? 0xC8DCE9FF : elevated ? 0x88FFFFFF : 0x5EFFFFFF;
                fillPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        new int[]{topFill, botFill},
                        null, Shader.TileMode.CLAMP));
                sheenPaint.setShader(new LinearGradient(
                        0, b.top, 0, b.top + h * 0.45f,
                        new int[]{active ? 0x88FFFFFF : 0x55FFFFFF, 0x00FFFFFF},
                        null, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        active
                                ? new int[]{0xFFFFFFFF, 0x99FFFFFF, 0x4493B4FF, 0xDDFFFFFF}
                                : new int[]{0xEEFFFFFF, 0x77FFFFFF, 0x33FFFFFF, 0xAAFFFFFF},
                        new float[]{0f, 0.38f, 0.72f, 1f},
                        Shader.TileMode.CLAMP));
            }
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float inset = 0.6f * density;
            rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
            path.rewind();
            path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
            canvas.drawPath(path, fillPaint);
            canvas.drawPath(path, sheenPaint);
            canvas.drawPath(path, rimPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter filter) {
            fillPaint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Soft luminous glass bubble behind category/row icons. */
    private static final class GlassBubbleDrawable extends Drawable {
        private final @ColorInt int tint;
        private final float radius;
        private final float density;
        private final boolean dark;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        GlassBubbleDrawable(@ColorInt int tint, float radius, float density, boolean dark) {
            this.tint = tint;
            this.radius = radius;
            this.density = density;
            this.dark = dark;
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(Math.max(1f, 0.9f * density));
        }

        @Override
        protected void onBoundsChange(@NonNull Rect b) {
            super.onBoundsChange(b);
            int top = (tint & 0x00FFFFFF) | (dark ? 0x38000000 : 0x2E000000);
            int bot = dark ? 0x18FFFFFF : 0x66FFFFFF;
            fillPaint.setShader(new LinearGradient(
                    b.left, b.top, b.right, b.bottom,
                    new int[]{top, bot},
                    null, Shader.TileMode.CLAMP));
            rimPaint.setShader(new LinearGradient(
                    b.left, b.top, b.right, b.bottom,
                    new int[]{dark ? 0x70FFFFFF : 0xEEFFFFFF, dark ? 0x18FFFFFF : 0x44FFFFFF},
                    null, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float p = 0.5f * density;
            rect.set(b.left + p, b.top + p, b.right - p, b.bottom - p);
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            canvas.drawRoundRect(rect, radius, radius, rimPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter filter) {
            fillPaint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
