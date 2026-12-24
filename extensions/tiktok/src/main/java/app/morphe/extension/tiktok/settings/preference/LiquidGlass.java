/*
 * LiquidGlass: 3D frosted smoked-glass & white-pearl metallic keycap drawables
 * inspired by tactile glass dock UIs. Pure Android Canvas, zero extra dependencies.
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Draws multi-layered 3D liquid glass surfaces:
 * <ul>
 *   <li><b>Pearl Keycap</b>: glossy white/silver gradient, bright specular inner rim, subtle side sheen, bottom depth.</li>
 *   <li><b>Smoked Active Glass</b>: deep translucent charcoal glass, frosted rim highlight, glowing bottom indicator pill.</li>
 *   <li><b>Smoked Dock Rail</b>: glossy dark capsule/card container framing keycap tiles.</li>
 * </ul>
 */
public final class LiquidGlass {

    private LiquidGlass() {
    }

    /** Creates the glossy pearl-white keycap (normal) ↔ smoked dark glass (pressed/focused) state list. */
    public static Drawable keycapStateDrawable(Context context, float radiusDp) {
        float density = context.getResources().getDisplayMetrics().density;
        float r = radiusDp * density;
        StateListDrawable states = new StateListDrawable();
        Drawable active = new SmokedGlassDrawable(r, density, true);
        Drawable idle = new PearlKeycapDrawable(r, density);
        states.addState(new int[]{android.R.attr.state_pressed}, active);
        states.addState(new int[]{android.R.attr.state_focused}, active);
        states.addState(new int[]{android.R.attr.state_selected}, active);
        states.addState(new int[]{}, idle);
        return states;
    }

    /** Smoked-glass dock rail framing a row of keycap tiles. */
    public static Drawable dockRail(Context context, float radiusDp) {
        float density = context.getResources().getDisplayMetrics().density;
        return new SmokedGlassDrawable(radiusDp * density, density, false);
    }

    /** 3D glossy frosted icon squircle (neutral pearl or subtle tinted glass). */
    public static Drawable glassSquircle(Context context, @ColorInt int tint, float radiusDp) {
        float density = context.getResources().getDisplayMetrics().density;
        return new GlassSquircleDrawable(tint, radiusDp * density, density);
    }

    /** Glossy white-pearl metallic 3D keycap surface. */
    public static final class PearlKeycapDrawable extends Drawable {
        private final float radius;
        private final float density;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sideShadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outerBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint topSpecularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF innerRect = new RectF();

        PearlKeycapDrawable(float radius, float density) {
            this.radius = radius;
            this.density = density;

            outerBorderPaint.setStyle(Paint.Style.STROKE);
            outerBorderPaint.setStrokeWidth(Math.max(1f, 0.9f * density));
            outerBorderPaint.setColor(0x52000000);

            innerRimPaint.setStyle(Paint.Style.STROKE);
            innerRimPaint.setStrokeWidth(Math.max(1f, 1.3f * density));

            topSpecularPaint.setStyle(Paint.Style.STROKE);
            topSpecularPaint.setStrokeWidth(Math.max(1f, 1.6f * density));
            topSpecularPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            super.onBoundsChange(bounds);
            float h = Math.max(1f, bounds.height());
            float w = Math.max(1f, bounds.width());

            // Vertical glossy white-pearl metallic base
            fillPaint.setShader(new LinearGradient(
                    0, bounds.top, 0, bounds.bottom,
                    new int[]{0xFFFFFFFF, 0xFFF6F7FA, 0xFFEBEEF3, 0xFFD9DEE6},
                    new float[]{0f, 0.42f, 0.78f, 1f},
                    Shader.TileMode.CLAMP));

            // Subtle left/right metallic curvature shading (gives the tactile keycap feel from the video)
            sideShadePaint.setShader(new LinearGradient(
                    bounds.left, 0, bounds.right, 0,
                    new int[]{0x28000000, 0x00000000, 0x00000000, 0x24000000},
                    new float[]{0f, 0.14f, 0.86f, 1f},
                    Shader.TileMode.CLAMP));

            // Soft glossy upper sheen
            sheenPaint.setShader(new LinearGradient(
                    0, bounds.top, 0, bounds.top + h * 0.48f,
                    new int[]{0xAAFFFFFF, 0x00FFFFFF},
                    null,
                    Shader.TileMode.CLAMP));

            // Crisp bright inner bevel rim
            innerRimPaint.setShader(new LinearGradient(
                    0, bounds.top, 0, bounds.bottom,
                    new int[]{0xFFFFFFFF, 0xCCFFFFFF, 0x66FFFFFF, 0x99FFFFFF},
                    new float[]{0f, 0.35f, 0.75f, 1f},
                    Shader.TileMode.CLAMP));

            // Focused top specular glint
            topSpecularPaint.setShader(new LinearGradient(
                    bounds.left + w * 0.12f, bounds.top, bounds.right - w * 0.12f, bounds.top,
                    new int[]{0x00FFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.3f, 0.7f, 1f},
                    Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;

            float pad = 0.6f * density;
            rect.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            canvas.drawRoundRect(rect, radius, radius, sideShadePaint);
            canvas.drawRoundRect(rect, radius, radius, sheenPaint);

            float inset = 1.6f * density;
            innerRect.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset);
            canvas.drawRoundRect(innerRect, Math.max(0f, radius - inset), Math.max(0f, radius - inset), innerRimPaint);

            // Top specular hairline glint
            float sx = rect.left + radius * 0.7f;
            float ex = rect.right - radius * 0.7f;
            if (ex > sx) {
                float sy = rect.top + 1.4f * density;
                canvas.drawLine(sx, sy, ex, sy, topSpecularPaint);
            }

            canvas.drawRoundRect(rect, radius, radius, outerBorderPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            fillPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Translucent smoked-charcoal liquid glass (dock rail or pressed active keycap). */
    public static final class SmokedGlassDrawable extends Drawable {
        private final float radius;
        private final float density;
        private final boolean isActiveCap;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint outerBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint topSpecularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF innerRect = new RectF();

        SmokedGlassDrawable(float radius, float density, boolean isActiveCap) {
            this.radius = radius;
            this.density = density;
            this.isActiveCap = isActiveCap;

            outerBorderPaint.setStyle(Paint.Style.STROKE);
            outerBorderPaint.setStrokeWidth(Math.max(1f, 1.0f * density));
            outerBorderPaint.setColor(isActiveCap ? 0x66FFFFFF : 0x55000000);

            innerRimPaint.setStyle(Paint.Style.STROKE);
            innerRimPaint.setStrokeWidth(Math.max(1f, (isActiveCap ? 1.25f : 1.0f) * density));

            topSpecularPaint.setStyle(Paint.Style.STROKE);
            topSpecularPaint.setStrokeWidth(Math.max(1f, 1.4f * density));
            topSpecularPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            super.onBoundsChange(bounds);
            float h = Math.max(1f, bounds.height());
            float w = Math.max(1f, bounds.width());

            if (isActiveCap) {
                fillPaint.setShader(new LinearGradient(
                        0, bounds.top, 0, bounds.bottom,
                        new int[]{0xFF4F545F, 0xFF3A3E48, 0xFF2B2F37},
                        new float[]{0f, 0.5f, 1f},
                        Shader.TileMode.CLAMP));
                innerRimPaint.setShader(new LinearGradient(
                        0, bounds.top, 0, bounds.bottom,
                        new int[]{0xBBFFFFFF, 0x44FFFFFF, 0x22FFFFFF, 0x66FFFFFF},
                        new float[]{0f, 0.35f, 0.72f, 1f},
                        Shader.TileMode.CLAMP));
            } else {
                // Glossy smoked dock rail
                fillPaint.setShader(new LinearGradient(
                        0, bounds.top, 0, bounds.bottom,
                        new int[]{0xEB3B3F48, 0xF0252830, 0xF51A1C22},
                        new float[]{0f, 0.5f, 1f},
                        Shader.TileMode.CLAMP));
                innerRimPaint.setShader(new LinearGradient(
                        0, bounds.top, 0, bounds.bottom,
                        new int[]{0x77FFFFFF, 0x26FFFFFF, 0x18FFFFFF, 0x44FFFFFF},
                        new float[]{0f, 0.3f, 0.75f, 1f},
                        Shader.TileMode.CLAMP));
            }

            sheenPaint.setShader(new LinearGradient(
                    0, bounds.top, 0, bounds.top + h * 0.42f,
                    new int[]{isActiveCap ? 0x38FFFFFF : 0x2BFFFFFF, 0x00FFFFFF},
                    null,
                    Shader.TileMode.CLAMP));

            topSpecularPaint.setShader(new LinearGradient(
                    bounds.left + w * 0.1f, bounds.top, bounds.right - w * 0.1f, bounds.top,
                    new int[]{0x00FFFFFF, 0xCCFFFFFF, 0xCCFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.3f, 0.7f, 1f},
                    Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;

            float pad = 0.5f * density;
            rect.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            canvas.drawRoundRect(rect, radius, radius, sheenPaint);

            float inset = 1.4f * density;
            innerRect.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset);
            canvas.drawRoundRect(innerRect, Math.max(0f, radius - inset), Math.max(0f, radius - inset), innerRimPaint);

            float sx = rect.left + radius * 0.65f;
            float ex = rect.right - radius * 0.65f;
            if (ex > sx) {
                float sy = rect.top + 1.3f * density;
                canvas.drawLine(sx, sy, ex, sy, topSpecularPaint);
            }

            canvas.drawRoundRect(rect, radius, radius, outerBorderPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            fillPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Crisp 3D frosted glass squircle for row/category icons. */
    private static final class GlassSquircleDrawable extends Drawable {
        private final @ColorInt int tint;
        private final float radius;
        private final float density;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF inner = new RectF();

        GlassSquircleDrawable(@ColorInt int tint, float radius, float density) {
            this.tint = tint;
            this.radius = radius;
            this.density = density;

            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(Math.max(1f, 1.1f * density));

            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(Math.max(1f, 0.8f * density));
            borderPaint.setColor(0x38000000);
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            super.onBoundsChange(bounds);
            boolean dark = SettingsUi.isDarkMode();
            int topColor = blend(dark ? 0xFF3E434F : 0xFFFFFFFF, tint, 0.16f);
            int botColor = blend(dark ? 0xFF23262E : 0xFFDFE3EA, tint, 0.10f);
            fillPaint.setShader(new LinearGradient(
                    0, bounds.top, 0, bounds.bottom,
                    new int[]{topColor, botColor},
                    null,
                    Shader.TileMode.CLAMP));

            rimPaint.setShader(new LinearGradient(
                    0, bounds.top, 0, bounds.bottom,
                    new int[]{dark ? 0x88FFFFFF : 0xFFFFFFFF, dark ? 0x18FFFFFF : 0x55FFFFFF},
                    null,
                    Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float p = 0.5f * density;
            rect.set(b.left + p, b.top + p, b.right - p, b.bottom - p);
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            float i = 1.2f * density;
            inner.set(rect.left + i, rect.top + i, rect.right - i, rect.bottom - i);
            canvas.drawRoundRect(inner, Math.max(0f, radius - i), Math.max(0f, radius - i), rimPaint);
            canvas.drawRoundRect(rect, radius, radius, borderPaint);
        }

        private static @ColorInt int blend(@ColorInt int base, @ColorInt int over, float ratio) {
            float inv = 1f - ratio;
            int r = Math.round(Color.red(base) * inv + Color.red(over) * ratio);
            int g = Math.round(Color.green(base) * inv + Color.green(over) * ratio);
            int b = Math.round(Color.blue(base) * inv + Color.blue(over) * ratio);
            return Color.rgb(r, g, b);
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            fillPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
