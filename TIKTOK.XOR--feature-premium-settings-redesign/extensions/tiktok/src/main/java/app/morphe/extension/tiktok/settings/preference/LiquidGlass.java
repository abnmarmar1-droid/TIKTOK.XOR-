/*
 * LiquidGlass: Optical frosted liquid glass drawables incorporating LiquidTab's
 * MIUIX continuous squircle geometry, dual-light specular bloom stroke shader
 * (AGSL RuntimeShader on API 33+), and ambient color-refraction backdrop.
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Pure-Canvas/AGSL optical Liquid Glass ported from LiquidTab:
 * <ul>
 *   <li><b>MIUIX continuous squircle</b> path ({@code extent = r * 1.1, controlRatio = 0.357}).</li>
 *   <li><b>BLOOM_STROKE_DUAL_SHADER</b> dual-light traveling specular rim on API 33+.</li>
 *   <li><b>ambientBackdrop</b> soft multi-color mesh glow so translucent glass refracts rich color.</li>
 *   <li><b>frostedCard / frostedInteractive / lensPill / iconBubble</b> for every settings surface.</li>
 * </ul>
 */
public final class LiquidGlass {

    /** Luminous sky-blue lens accent matching the active nav pill in the reference video. */
    public static final @ColorInt int LENS_BLUE_DARK = 0xFFA8C7FA;
    public static final @ColorInt int LENS_BLUE_LIGHT = 0xFF2563EB;

    /**
     * Exact dual-light specular rim AGSL shader from LiquidTab's GlassHostLayout.kt.
     * Canvas strokes the continuous MIUIX squircle Path; this shader shades the moving
     * dual-peak specular reflection along the rim.
     */
    private static final String BLOOM_STROKE_DUAL_SHADER =
            "uniform float2 halfView;" +
            "uniform float highlightAlpha;" +
            "layout(color) uniform half4 strokeColor;" +
            "uniform float strokeAlphaMul;" +
            "uniform float3 lightDir1;" +
            "layout(color) uniform half4 lightColor1;" +
            "uniform float lightIntensity1;" +
            "uniform float3 lightDir2;" +
            "layout(color) uniform half4 lightColor2;" +
            "uniform float lightIntensity2;" +
            "half4 main(float2 fragCoord) {" +
            "    float2 delta = fragCoord - halfView;" +
            "    float2 n = delta / max(length(delta), 0.001);" +
            "    half3 rgb = strokeColor.rgb * half(strokeAlphaMul);" +
            "    float l1 = dot(n, normalize(lightDir1.xy));" +
            "    rgb += half(l1 * l1 * lightIntensity1) * lightColor1.rgb;" +
            "    float l2 = dot(n, normalize(lightDir2.xy));" +
            "    rgb += half(l2 * l2 * lightIntensity2) * lightColor2.rgb;" +
            "    return half4(rgb * half(highlightAlpha), half(highlightAlpha));" +
            "}";

    private LiquidGlass() {
    }

    /** Full-screen subtle multi-color mesh backdrop behind all translucent glass surfaces. */
    public static Drawable ambientBackdrop(boolean dark) {
        return new AmbientBackdropDrawable(dark);
    }

    /** Shared GPU blur + saturation RenderEffect from LiquidTab's NativeBackdropBlur (API 31+). */
    @Nullable
    public static Object createBackdropBlur(float radiusPx, float saturation) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null;
        float radius = Float.isFinite(radiusPx) ? Math.max(0f, radiusPx) : 0f;
        ColorMatrix matrix = new ColorMatrix();
        matrix.setSaturation(saturation);
        RenderEffect color = RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(matrix));
        return radius > 0f
                ? RenderEffect.createBlurEffect(radius, radius, color, Shader.TileMode.CLAMP)
                : color;
    }

    /** Translucent frosted liquid glass capsule/card using continuous MIUIX squircle geometry. */
    public static Drawable frostedCard(Context context, float radiusDp, boolean elevated) {
        float d = context.getResources().getDisplayMetrics().density;
        return frostedCard(radiusDp * d, radiusDp * d, d, SettingsUi.isDarkMode(), elevated, false);
    }

    /** Frosted squircle card with separate top & bottom corner radii (for grouped list rows). */
    public static Drawable frostedCard(float topR, float botR, float density,
                                       boolean dark, boolean elevated, boolean active) {
        return new FrostedGlassDrawable(topR, botR, density, dark, elevated, active);
    }

    /** Interactive translucent glass tile/pill that shifts into a luminous glass lens on press. */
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

    /** Translucent squircle/circle glass bubble behind icons. */
    public static Drawable iconBubble(Context context, @ColorInt int tint, float radiusDp) {
        float d = context.getResources().getDisplayMetrics().density;
        return new GlassBubbleDrawable(tint, radiusDp * d, d, SettingsUi.isDarkMode());
    }

    /**
     * Exact continuous MIUIX squircle curve ported from LiquidTab's GlassHostLayout.kt.
     * Supports independent top and bottom corner radii for grouped preference cards.
     */
    static void setSquirclePath(Path path, RectF rect, float topRadius, float bottomRadius, float smoothing) {
        path.reset();
        if (rect.isEmpty()) return;
        float halfMin = Math.min(rect.width(), rect.height()) * 0.5f;
        float strength = Math.max(0f, Math.min(1f, smoothing));
        float controlRatio = 0.448f - 0.182f * strength;

        float te = Math.min(halfMin, Math.max(0f, topRadius * (1f + 0.2f * strength)));
        float be = Math.min(halfMin, Math.max(0f, bottomRadius * (1f + 0.2f * strength)));
        float tc = te * controlRatio;
        float bc = be * controlRatio;

        float l = rect.left;
        float t = rect.top;
        float r = rect.right;
        float b = rect.bottom;

        path.moveTo(l + te, t);
        path.lineTo(r - te, t);
        if (te > 0f) {
            path.cubicTo(r - tc, t, r, t + tc, r, t + te);
        }
        path.lineTo(r, b - be);
        if (be > 0f) {
            path.cubicTo(r, b - bc, r - bc, b, r - be, b);
        }
        path.lineTo(l + be, b);
        if (be > 0f) {
            path.cubicTo(l + bc, b, l, b - bc, l, b - be);
        }
        path.lineTo(l, t + te);
        if (te > 0f) {
            path.cubicTo(l, t + tc, l + tc, t, l + te, t);
        }
        path.close();
    }

    /** Builds LiquidTab's dual-light AGSL specular rim shader on API 33+, null otherwise. */
    @Nullable
    private static Shader buildBloomStrokeShader(float width, float height, boolean dark, boolean active) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null;
        try {
            RuntimeShader shader = new RuntimeShader(BLOOM_STROKE_DUAL_SHADER);
            shader.setFloatUniform("halfView", width * 0.5f, height * 0.5f);
            shader.setFloatUniform("highlightAlpha", active ? 0.95f : (dark ? 0.72f : 0.90f));
            if (dark) {
                shader.setColorUniform("strokeColor", Color.argb(255, 255, 255, 255));
                shader.setFloatUniform("strokeAlphaMul", active ? 0.28f : 0.14f);
                shader.setFloatUniform("lightDir1", -0.65f, -0.76f, 0.0f);
                shader.setColorUniform("lightColor1", Color.argb(255, 255, 255, 255));
                shader.setFloatUniform("lightIntensity1", active ? 0.95f : 0.58f);
                shader.setFloatUniform("lightDir2", 0.65f, 0.76f, 0.0f);
                shader.setColorUniform("lightColor2", active ? 0xFFA8C7FA : 0xFFCBD5E1);
                shader.setFloatUniform("lightIntensity2", active ? 0.65f : 0.34f);
            } else {
                shader.setColorUniform("strokeColor", Color.argb(255, 255, 255, 255));
                shader.setFloatUniform("strokeAlphaMul", active ? 0.55f : 0.42f);
                shader.setFloatUniform("lightDir1", -0.65f, -0.76f, 0.0f);
                shader.setColorUniform("lightColor1", Color.argb(255, 255, 255, 255));
                shader.setFloatUniform("lightIntensity1", active ? 1.0f : 0.80f);
                shader.setFloatUniform("lightDir2", 0.65f, 0.76f, 0.0f);
                shader.setColorUniform("lightColor2", active ? 0xFF93C5FD : 0xFFE2E8F0);
                shader.setFloatUniform("lightIntensity2", active ? 0.55f : 0.35f);
            }
            return shader;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Soft multi-color radial glow backdrop that shines through frosted liquid glass cards. */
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
            AppearancePresets.Preset preset = AppearanceConfig.preset();
            @ColorInt int baseBg = AppearanceConfig.background(dark);
            int c1 = (preset.meshPrimary & 0x00FFFFFF);
            int c2 = (preset.meshSecondary & 0x00FFFFFF);
            int c3 = (preset.meshTertiary & 0x00FFFFFF);

            if (!AppearanceConfig.isGlass()) {
                basePaint.setShader(null);
                basePaint.setColor(baseBg);
                orb1.setShader(null); orb1.setColor(Color.TRANSPARENT);
                orb2.setShader(null); orb2.setColor(Color.TRANSPARENT);
                orb3.setShader(null); orb3.setColor(Color.TRANSPARENT);
                orb4.setShader(null); orb4.setColor(Color.TRANSPARENT);
                return;
            }

            if (dark) {
                basePaint.setShader(new LinearGradient(
                        0, b.top, w, b.bottom,
                        new int[]{baseBg, baseBg, baseBg},
                        null, Shader.TileMode.CLAMP));
                orb1.setShader(new RadialGradient(
                        w * 0.14f, h * 0.16f, Math.max(w, h) * 0.58f,
                        new int[]{0x58000000 | c1, 0x1E000000 | c1, c1},
                        new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
                orb2.setShader(new RadialGradient(
                        w * 0.88f, h * 0.28f, Math.max(w, h) * 0.54f,
                        new int[]{0x48000000 | c2, 0x18000000 | c2, c2},
                        new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
                orb3.setShader(new RadialGradient(
                        w * 0.20f, h * 0.72f, Math.max(w, h) * 0.56f,
                        new int[]{0x48000000 | c3, 0x18000000 | c3, c3},
                        new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
                orb4.setShader(new RadialGradient(
                        w * 0.84f, h * 0.84f, Math.max(w, h) * 0.50f,
                        new int[]{0x38000000 | c1, 0x12000000 | c1, c1},
                        new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
            } else {
                basePaint.setShader(new LinearGradient(
                        0, b.top, w, b.bottom,
                        new int[]{baseBg, baseBg, baseBg},
                        null, Shader.TileMode.CLAMP));
                orb1.setShader(new RadialGradient(
                        w * 0.14f, h * 0.16f, Math.max(w, h) * 0.60f,
                        new int[]{0x44000000 | c1, 0x18000000 | c1, c1},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                orb2.setShader(new RadialGradient(
                        w * 0.88f, h * 0.30f, Math.max(w, h) * 0.54f,
                        new int[]{0x3C000000 | c2, 0x14000000 | c2, c2},
                        new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
                orb3.setShader(new RadialGradient(
                        w * 0.24f, h * 0.74f, Math.max(w, h) * 0.56f,
                        new int[]{0x38000000 | c3, 0x12000000 | c3, c3},
                        new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                orb4.setShader(new RadialGradient(
                        w * 0.84f, h * 0.88f, Math.max(w, h) * 0.50f,
                        new int[]{0x30000000 | c1, 0x10000000 | c1, c1},
                        new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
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

    /** Translucent frosted MIUIX squircle with LiquidTab's dual-light specular bloom rim. */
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
        private final Path path = new Path();
        private final RectF rect = new RectF();

        FrostedGlassDrawable(float topR, float botR, float density,
                             boolean dark, boolean elevated, boolean active) {
            this.topR = topR;
            this.botR = botR;
            this.density = density;
            this.dark = dark;
            this.elevated = elevated;
            this.active = active;

            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(Math.max(1f, (active ? 1.45f : 1.05f) * density));
        }

        @Override
        protected void onBoundsChange(@NonNull Rect b) {
            super.onBoundsChange(b);
            float w = Math.max(1f, b.width());
            float h = Math.max(1f, b.height());

            if (!AppearanceConfig.isGlass()) {
                fillPaint.setShader(null);
                fillPaint.setColor(active
                        ? AppearanceConfig.liftedSurface(dark)
                        : elevated ? AppearanceConfig.liftedSurface(dark) : AppearanceConfig.surface(dark));
                sheenPaint.setShader(null);
                sheenPaint.setColor(Color.TRANSPARENT);
                rimPaint.setShader(null);
                rimPaint.setColor(active ? AppearanceConfig.accent(dark) : AppearanceConfig.border(dark));
                return;
            }

            if (dark) {
                int topFill = active ? 0x3EFFFFFF : elevated ? 0x26FFFFFF : 0x1AFFFFFF;
                int botFill = active ? 0x22A8C7FA : elevated ? 0x12FFFFFF : 0x0CFFFFFF;
                fillPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        new int[]{topFill, botFill},
                        null, Shader.TileMode.CLAMP));
                sheenPaint.setShader(new LinearGradient(
                        0, b.top, 0, b.top + h * 0.42f,
                        new int[]{active ? 0x2CFFFFFF : 0x18FFFFFF, 0x00FFFFFF},
                        null, Shader.TileMode.CLAMP));
            } else {
                int topFill = active ? 0xDEFFFFFF : elevated ? 0xA8FFFFFF : 0x7AFFFFFF;
                int botFill = active ? 0xB8DCE9FF : elevated ? 0x72FFFFFF : 0x4EFFFFFF;
                fillPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        new int[]{topFill, botFill},
                        null, Shader.TileMode.CLAMP));
                sheenPaint.setShader(new LinearGradient(
                        0, b.top, 0, b.top + h * 0.42f,
                        new int[]{active ? 0x80FFFFFF : 0x4EFFFFFF, 0x00FFFFFF},
                        null, Shader.TileMode.CLAMP));
            }

            // Smooth diagonal specular rim gradient (crash-safe & leak-free on all GPUs and OEM skins).
            if (dark) {
                rimPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        active
                                ? new int[]{0xEEFFFFFF, 0x55A8C7FA, 0x18FFFFFF, 0xAAFFFFFF}
                                : new int[]{0x6EFFFFFF, 0x24FFFFFF, 0x10FFFFFF, 0x42FFFFFF},
                        new float[]{0f, 0.35f, 0.68f, 1f},
                        Shader.TileMode.CLAMP));
            } else {
                rimPaint.setShader(new LinearGradient(
                        b.left, b.top, b.right, b.bottom,
                        active
                                ? new int[]{0xFFFFFFFF, 0x99FFFFFF, 0x4493B4FF, 0xEEFFFFFF}
                                : new int[]{0xF2FFFFFF, 0x77FFFFFF, 0x30FFFFFF, 0xB8FFFFFF},
                        new float[]{0f, 0.38f, 0.72f, 1f},
                        Shader.TileMode.CLAMP));
            }
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float inset = 0.65f * density;
            rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
            setSquirclePath(path, rect, topR, botR, 0.5f);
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

    /** Soft luminous glass bubble behind category/row icons using squircle geometry. */
    private static final class GlassBubbleDrawable extends Drawable {
        private final @ColorInt int tint;
        private final float radius;
        private final float density;
        private final boolean dark;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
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
            int top = (tint & 0x00FFFFFF) | (dark ? 0x3D000000 : 0x30000000);
            int bot = dark ? 0x16FFFFFF : 0x6EFFFFFF;
            fillPaint.setShader(new LinearGradient(
                    b.left, b.top, b.right, b.bottom,
                    new int[]{top, bot},
                    null, Shader.TileMode.CLAMP));
            rimPaint.setShader(new LinearGradient(
                    b.left, b.top, b.right, b.bottom,
                    new int[]{dark ? 0x7AFFFFFF : 0xF2FFFFFF, dark ? 0x1CFFFFFF : 0x4CFFFFFF},
                    null, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float p = 0.5f * density;
            rect.set(b.left + p, b.top + p, b.right - p, b.bottom - p);
            setSquirclePath(path, rect, radius, radius, 0.5f);
            canvas.drawPath(path, fillPaint);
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
}
