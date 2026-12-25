/*
 * Rounded rectangle distance and rim lens idea adapted from PrismalAGSL.
 * MIT License, Copyright (c) 2026 Saurav Sajeev. https://github.com/styropyr0/PrismalAGSL
 */
package app.morphe.extension.tiktok.inbox;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.util.List;

/** The reference clip while recording: glass capsule, four bars that follow the voice, waves. */
@SuppressWarnings("unused")
public final class GlassRecordBar extends Drawable implements Runnable {
    private static final float[] SHAPE = {.8f, 1f, .92f, .85f};
    private final VoiceWaves waves = new VoiceWaves();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final RectF bar = new RectF();
    private final Path clip = new Path();
    private float target, level;
    private final float[] heights = new float[4];
    private final Object shader = Build.VERSION.SDK_INT >= 33 ? new RuntimeShader(GLASS) : null;
    private final Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** AGSL, Android 13 and newer. */
    private static final String GLASS = ""
            + "uniform float2 size;\n"
            + "uniform float2 origin;\n"
            + "uniform float time;\n"
            + "uniform float level;\n"
            + "uniform float4 bars;\n"
            + "\n"
            + "// Rounded rectangle distance, from PrismalAGSL (MIT).\n"
            + "float sdRoundRect(float2 p, float2 halfSize, float r) {\n"
            + "    float2 c = abs(p) - (halfSize - float2(r));\n"
            + "    return length(max(c, 0.0)) - r + min(max(c.x, c.y), 0.0);\n"
            + "}\n"
            + "\n"
            + "float hash(float2 p) {\n"
            + "    return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453);\n"
            + "}\n"
            + "\n"
            + "// Smooth frosted colours: blue at the top, warm in the middle right, deep teal below.\n"
            + "float3 frost(float2 uv) {\n"
            + "    float3 c = mix(float3(0.42, 0.68, 0.82), float3(0.17, 0.27, 0.32), smoothstep(0.0, 0.8, uv.y));\n"
            + "    float2 w = (uv - float2(0.74, 0.34)) * float2(2.6, 2.0);\n"
            + "    c = mix(c, float3(0.60, 0.52, 0.48), 0.65 * exp(-dot(w, w)));\n"
            + "    float2 g = (uv - float2(0.95, 0.85)) * float2(3.0, 3.0);\n"
            + "    return mix(c, float3(0.55, 0.45, 0.36), 0.5 * exp(-dot(g, g)));\n"
            + "}\n"
            + "\n"
            + "float hump(float x, float at, float width) {\n"
            + "    float d = (x - at) / width;\n"
            + "    return exp(-d * d);\n"
            + "}\n"
            + "\n"
            + "// One wave per colour channel: together they are white, apart they give the coloured fringes.\n"
            + "float wave(float2 uv, float k) {\n"
            + "    float a = 0.42 + 0.30 * sin(time * 1.3 + k * 0.40);\n"
            + "    float b = 0.66 + 0.26 * cos(time * 0.9 + k * 0.60 + 2.0);\n"
            + "    float h = 1.0 - (1.0 - hump(uv.x, a, 0.22)) * (1.0 - 0.45 * hump(uv.x, b, 0.17));\n"
            + "    float top = 1.0 - (0.07 + (0.25 + 0.17 * level) * h + 0.025 * sin(time * 2.1 + k * 2.0));\n"
            + "    return smoothstep(top - 0.035, top + 0.035, uv.y);\n"
            + "}\n"
            + "\n"
            + "half4 main(float2 coord) {\n"
            + "    float2 p = coord - origin;\n"
            + "    float2 halfSize = size * 0.5;\n"
            + "    float radius = halfSize.y;\n"
            + "    float2 c = p - halfSize;\n"
            + "    float sd = sdRoundRect(c, halfSize, radius);\n"
            + "    if (sd > 0.5) return half4(0.0);\n"
            + "\n"
            + "    // Lens at the rim: the content is pulled outwards near the edge.\n"
            + "    float depth = clamp(1.0 + sd / (size.y * 0.28), 0.0, 1.0);\n"
            + "    float lift = 1.0 - sqrt(max(1.0 - depth * depth, 0.0));\n"
            + "    float2 n = normalize(float2(c.x - clamp(c.x, -(halfSize.x - radius), halfSize.x - radius), c.y) + 0.0001);\n"
            + "    float2 q = p - n * lift * size.y * 0.16;\n"
            + "    float2 uv = q / size;\n"
            + "    float2 spread = n * lift * 0.03;\n"
            + "\n"
            + "    float3 color = frost(uv);\n"
            + "    float3 light = float3(wave(uv + spread, 0.0), wave(uv, 1.0), wave(uv - spread, 2.0));\n"
            + "    // Magenta, green and blue add up to white, as in the reference.\n"
            + "    float3 glow = 1.0 - (1.0 - light.r * float3(1.0, 0.0, 0.85))\n"
            + "            * (1.0 - light.g * float3(0.2, 1.0, 0.0)) * (1.0 - light.b * float3(0.0, 0.35, 1.0));\n"
            + "    color = 1.0 - (1.0 - color) * (1.0 - glow * 0.98);\n"
            + "\n"
            + "    // Four bars.\n"
            + "    float w = size.y * 0.15;\n"
            + "    float gap = size.y * 0.075;\n"
            + "    float x = halfSize.x - (4.0 * w + 3.0 * gap) * 0.5 + w * 0.5;\n"
            + "    for (int i = 0; i < 4; i++) {\n"
            + "        float h = i == 0 ? bars.x : i == 1 ? bars.y : i == 2 ? bars.z : bars.w;\n"
            + "        float d = sdRoundRect(p - float2(x + float(i) * (w + gap), size.y * 0.47),\n"
            + "                float2(w, max(h * size.y, w)) * 0.5, w * 0.5);\n"
            + "        color = mix(color, float3(0.81, 0.99, 1.0), 1.0 - smoothstep(-0.7, 0.7, d));\n"
            + "    }\n"
            + "\n"
            + "    // Grainy dark rim with a thin light catch on top.\n"
            + "    float rim = smoothstep(-size.y * 0.09, 0.0, sd);\n"
            + "    float grain = step(1.0 - rim * rim, hash(floor(coord)));\n"
            + "    color = mix(color, float3(0.03, 0.05, 0.07), grain * 0.75 * (1.0 - light.g));\n"
            + "    color += 0.16 * smoothstep(-2.5, -0.5, sd) * max(-n.y, 0.0);\n"
            + "    color += (hash(coord) - 0.5) * 0.025;\n"
            + "\n"
            + "    float alpha = 1.0 - smoothstep(-0.5, 0.5, sd);\n"
            + "    return half4(half3(clamp(color, 0.0, 1.0)) * alpha, alpha);\n"
            + "}\n";

    public static void attach(View root) {
        if (root == null || !app.morphe.extension.tiktok.settings.Settings.GLASS_EFFECTS.get()) return;
        root.post(() -> {
            if (root.getBackground() instanceof GlassRecordBar) return;
            int left = root.getPaddingLeft(), top = root.getPaddingTop();
            int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
            root.setBackground(new GlassRecordBar());
            root.setPadding(left, top, right, bottom);
            // TikTok's bar is 44dp high, too thin for the glass.
            ViewGroup.LayoutParams params = root.getLayoutParams();
            if (params != null) {
                params.height = Math.round(72 * root.getResources().getDisplayMetrics().density);
                root.setLayoutParams(params);
            }
        });
    }

    /** Called with the newest microphone samples, each 0..1. */
    public static void level(View liveWave, List<?> samples) {
        if (samples == null || samples.isEmpty()) return;
        Object last = samples.get(samples.size() - 1);
        if (!(last instanceof Number)) return;
        ViewParent parent = liveWave.getParent();
        while (parent instanceof View) {
            View view = (View) parent;
            if (view.getBackground() instanceof GlassRecordBar) {
                GlassRecordBar glass = (GlassRecordBar) view.getBackground();
                glass.target = (float) Math.sqrt(Math.max(0f,
                        Math.min(1f, ((Number) last).floatValue())));
                // The bars take the place of TikTok's dots, and its panels must not cover the glass.
                view.post(() -> {
                    liveWave.setAlpha(0f);
                    clearPanels((ViewGroup) view, view.getWidth());
                    glass.invalidateSelf();
                });
                return;
            }
            parent = parent.getParent();
        }
    }

    private static void clearPanels(ViewGroup group, int width) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ViewGroup && child.getWidth() >= width * .8f) {
                child.setBackground(null);
                clearPanels((ViewGroup) child, width);
            }
        }
    }

    @Override public void draw(Canvas canvas) {
        box.set(getBounds());
        if (box.isEmpty()) return;
        float w = box.width(), h = box.height(), radius = h / 2;
        long now = SystemClock.uptimeMillis();
        float t = now / 1000f;
        level += (target - level) * .3f;
        for (int i = 0; i < SHAPE.length; i++) {
            float wobble = .75f + .25f * (float) Math.sin(t * 9 + i * 1.9f);
            heights[i] = .15f + .29f * level * SHAPE[i] * wobble;
        }
        if (Build.VERSION.SDK_INT >= 33) {
            RuntimeShader glass = (RuntimeShader) shader;
            glass.setFloatUniform("size", w, h);
            glass.setFloatUniform("origin", box.left, box.top);
            // Wrapped so the float keeps its precision on a phone that has been on for days.
            glass.setFloatUniform("time", (now % 600_000L) / 1000f);
            glass.setFloatUniform("level", level);
            glass.setFloatUniform("bars", heights[0], heights[1], heights[2], heights[3]);
            glassPaint.setShader(glass);
            canvas.drawRect(box, glassPaint);
        } else {
            drawSimple(canvas, t, radius);
        }
        if (isVisible()) scheduleSelf(this, now + 16);
    }

    /** Before Android 13: the same layout without the lens. */
    private void drawSimple(Canvas canvas, float t, float radius) {
        float w = box.height();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                0xE66FA9BC, 0xE62A3A44, Shader.TileMode.CLAMP));
        canvas.drawPath(clip, paint);
        paint.setShader(null);
        waves.draw(canvas, box, clip, t, level, 1f);
        float barWidth = w * .15f, gap = w * .075f;
        float x = box.centerX() - (barWidth * 4 + gap * 3) / 2;
        float middle = box.top + w * .47f;
        paint.setColor(0xFFCFFCFF);
        for (float height : heights) {
            bar.set(x, middle - height * w / 2, x + barWidth, middle + height * w / 2);
            canvas.drawRoundRect(bar, barWidth / 2, barWidth / 2, paint);
            x += barWidth + gap;
        }
    }

    @Override public void run() {
        invalidateSelf();
    }

    @Override public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
