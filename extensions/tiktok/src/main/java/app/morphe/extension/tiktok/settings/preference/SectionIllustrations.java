/*
 * Copyright 2026 TikTok XOR contributors
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 12 distinct, multi-layered 2.5D vector Canvas illustrations for the 12 canonical settings
 * sections. Each illustration uses a soft tinted squircle backdrop, a depth shadow/back layer,
 * a main 2.5D object, and crisp foreground highlights — adapting cleanly to Dark and Light themes.
 */
public final class SectionIllustrations {

    public enum Kind {
        FEED_FILTERS("settings/illustrations/feed_filters", 0xFF4294D8, 0xFF60A5FA),
        SEARCH_DISCOVERY("settings/illustrations/search_discovery", 0xFF38BDF8, 0xFF818CF8),
        NAVIGATION_VIEWING("settings/illustrations/navigation_viewing", 0xFF4B9DB4, 0xFF38BDF8),
        PLAYBACK_LIVE("settings/illustrations/playback_live", 0xFF6377D8, 0xFFA78BFA),
        DOWNLOADS_MEDIA("settings/illustrations/downloads_media", 0xFF2EAA9B, 0xFF34D399),
        SOCIAL_INTERACTIONS("settings/illustrations/social_interactions", 0xFF32A98A, 0xFF2DD4BF),
        PRIVACY_SECURITY("settings/illustrations/privacy_security", 0xFF7279D9, 0xFFA855F7),
        PROFILE_ACCOUNT("settings/illustrations/profile_account", 0xFF826DD0, 0xFFC084FC),
        REGION_CONNECTIVITY("settings/illustrations/region_connectivity", 0xFF5D82CE, 0xFF38BDF8),
        APPEARANCE("settings/illustrations/appearance", 0xFF9969C8, 0xFFF472B6),
        CREATION_FOCUS("settings/illustrations/creation_focus", 0xFFAC68B5, 0xFFFB7185),
        SYSTEM_MAINTENANCE("settings/illustrations/system_maintenance", 0xFF3EA77D, 0xFF4ADE80);

        public final String assetPath;
        public final @ColorInt int primaryColor;
        public final @ColorInt int secondaryColor;

        Kind(String assetPath, @ColorInt int primaryColor, @ColorInt int secondaryColor) {
            this.assetPath = assetPath;
            this.primaryColor = primaryColor;
            this.secondaryColor = secondaryColor;
        }
    }

    private SectionIllustrations() {
    }

    public static Drawable create(Context context, Kind kind) {
        return new IllustrationDrawable(context, kind, SettingsUi.isDarkMode());
    }

    public static Kind forSection(TikTokPreferenceFragment.Section section) {
        if (section == null) return Kind.SYSTEM_MAINTENANCE;
        TikTokPreferenceFragment.Section canonical = TikTokPreferenceFragment.Section.resolve(section.name());
        if (canonical == null) return Kind.SYSTEM_MAINTENANCE;
        switch (canonical) {
            case FEED_FILTER: return Kind.FEED_FILTERS;
            case SEARCH_DISCOVERY: return Kind.SEARCH_DISCOVERY;
            case NAVIGATION_VIEWING: return Kind.NAVIGATION_VIEWING;
            case PLAYBACK: return Kind.PLAYBACK_LIVE;
            case DOWNLOADS: return Kind.DOWNLOADS_MEDIA;
            case SOCIAL_INTERACTIONS: return Kind.SOCIAL_INTERACTIONS;
            case PRIVACY: return Kind.PRIVACY_SECURITY;
            case PROFILE_ACCOUNT: return Kind.PROFILE_ACCOUNT;
            case REGION: return Kind.REGION_CONNECTIVITY;
            case APPEARANCE: return Kind.APPEARANCE;
            case CREATION_FOCUS: return Kind.CREATION_FOCUS;
            case SYSTEM_MAINTENANCE:
            default: return Kind.SYSTEM_MAINTENANCE;
        }
    }

    private static final class IllustrationDrawable extends Drawable {
        private final Kind kind;
        private final boolean dark;
        private final float density;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint accent = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint backLayer = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        IllustrationDrawable(Context context, Kind kind, boolean dark) {
            this.kind = kind;
            this.dark = dark;
            this.density = context == null ? 1f : context.getResources().getDisplayMetrics().density;
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            RectF b = new RectF(getBounds());
            if (b.isEmpty()) return;
            float w = b.width();
            float h = b.height();
            float cx = b.centerX();
            float cy = b.centerY();

            // 1. Soft 2.5D squircle backdrop with subtle vertical gradient & specular rim
            float r = Math.min(w, h) * 0.28f;
            int bgTop = blendAlpha(kind.primaryColor, dark ? 76 : 46);
            int bgBot = blendAlpha(kind.secondaryColor, dark ? 34 : 22);
            fill.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, bgTop, bgBot, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(b, r, r, fill);
            fill.setShader(null);

            stroke.setStrokeWidth(Math.max(1f, w * 0.025f));
            stroke.setColor(blendAlpha(dark ? Color.WHITE : kind.primaryColor, dark ? 64 : 80));
            RectF inset = new RectF(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f);
            canvas.drawRoundRect(inset, r, r, stroke);

            // Base palette for foreground 2.5D shapes
            int fgMain = dark ? 0xFFF4F7FF : 0xFF1A2234;
            int fgBack = blendAlpha(kind.primaryColor, dark ? 140 : 120);
            int fgHighlight = kind.secondaryColor;
            float sw = Math.max(1.2f, w * 0.045f);

            switch (kind) {
                case FEED_FILTERS:
                    // Back card layer
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.28f, cy - h * 0.24f, cx + w * 0.14f, cy + h * 0.22f),
                            w * 0.06f, w * 0.06f, backLayer);
                    // Front funnel prism
                    fill.setColor(fgMain);
                    path.reset();
                    path.moveTo(cx - w * 0.22f, cy - h * 0.18f);
                    path.lineTo(cx + w * 0.26f, cy - h * 0.18f);
                    path.lineTo(cx + w * 0.07f, cy + h * 0.03f);
                    path.lineTo(cx + w * 0.07f, cy + h * 0.24f);
                    path.lineTo(cx - w * 0.03f, cy + h * 0.28f);
                    path.lineTo(cx - w * 0.03f, cy + h * 0.03f);
                    path.close();
                    canvas.drawPath(path, fill);
                    // Accent filter chip
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.22f, cy + h * 0.18f, w * 0.09f, accent);
                    break;

                case SEARCH_DISCOVERY:
                    // Back result bars
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.28f, cy - h * 0.22f, cx + w * 0.24f, cy - h * 0.10f),
                            w * 0.04f, w * 0.04f, backLayer);
                    canvas.drawRoundRect(new RectF(cx - w * 0.28f, cy - h * 0.03f, cx + w * 0.06f, cy + h * 0.08f),
                            w * 0.04f, w * 0.04f, backLayer);
                    // Compass star inside lens
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx - w * 0.04f, cy - h * 0.02f, w * 0.08f, accent);
                    // Magnifying glass ring + handle
                    stroke.setColor(fgMain);
                    stroke.setStrokeWidth(sw);
                    canvas.drawCircle(cx - w * 0.04f, cy - h * 0.02f, w * 0.20f, stroke);
                    canvas.drawLine(cx + w * 0.11f, cy + h * 0.13f, cx + w * 0.28f, cy + h * 0.28f, stroke);
                    break;

                case NAVIGATION_VIEWING:
                    // Back phone frame
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.20f, cy - h * 0.28f, cx + w * 0.20f, cy + h * 0.28f),
                            w * 0.08f, w * 0.08f, backLayer);
                    // Top & bottom floating tab bars
                    fill.setColor(fgMain);
                    canvas.drawRoundRect(new RectF(cx - w * 0.26f, cy - h * 0.18f, cx + w * 0.26f, cy - h * 0.06f),
                            w * 0.05f, w * 0.05f, fill);
                    accent.setColor(fgHighlight);
                    canvas.drawRoundRect(new RectF(cx - w * 0.26f, cy + h * 0.10f, cx + w * 0.26f, cy + h * 0.23f),
                            w * 0.06f, w * 0.06f, accent);
                    break;

                case PLAYBACK_LIVE:
                    // Outer broadcast ring
                    stroke.setColor(fgBack);
                    stroke.setStrokeWidth(sw * 0.85f);
                    canvas.drawCircle(cx, cy, w * 0.28f, stroke);
                    // Play triangle prism
                    fill.setColor(fgMain);
                    path.reset();
                    path.moveTo(cx - w * 0.10f, cy - h * 0.17f);
                    path.lineTo(cx + w * 0.18f, cy);
                    path.lineTo(cx - w * 0.10f, cy + h * 0.17f);
                    path.close();
                    canvas.drawPath(path, fill);
                    // LIVE indicator dot
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.22f, cy - h * 0.20f, w * 0.07f, accent);
                    break;

                case DOWNLOADS_MEDIA:
                    // Media folder tray
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.27f, cy + h * 0.06f, cx + w * 0.27f, cy + h * 0.25f),
                            w * 0.06f, w * 0.06f, backLayer);
                    // Descending arrow
                    stroke.setColor(fgMain);
                    stroke.setStrokeWidth(sw);
                    canvas.drawLine(cx, cy - h * 0.24f, cx, cy + h * 0.08f, stroke);
                    canvas.drawLine(cx - w * 0.14f, cy - h * 0.04f, cx, cy + h * 0.10f, stroke);
                    canvas.drawLine(cx + w * 0.14f, cy - h * 0.04f, cx, cy + h * 0.10f, stroke);
                    // Photo badge
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.18f, cy - h * 0.18f, w * 0.065f, accent);
                    break;

                case SOCIAL_INTERACTIONS:
                    // Back bubble
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.06f, cy - h * 0.24f, cx + w * 0.28f, cy + h * 0.06f),
                            w * 0.09f, w * 0.09f, backLayer);
                    // Front speech bubble
                    fill.setColor(fgMain);
                    canvas.drawRoundRect(new RectF(cx - w * 0.28f, cy - h * 0.10f, cx + w * 0.14f, cy + h * 0.18f),
                            w * 0.09f, w * 0.09f, fill);
                    // Share node dot
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.18f, cy + h * 0.19f, w * 0.08f, accent);
                    break;

                case PRIVACY_SECURITY:
                    // Shield silhouette
                    backLayer.setColor(fgBack);
                    path.reset();
                    path.moveTo(cx, cy - h * 0.28f);
                    path.lineTo(cx + w * 0.24f, cy - h * 0.17f);
                    path.lineTo(cx + w * 0.20f, cy + h * 0.10f);
                    path.lineTo(cx, cy + h * 0.28f);
                    path.lineTo(cx - w * 0.20f, cy + h * 0.10f);
                    path.lineTo(cx - w * 0.24f, cy - h * 0.17f);
                    path.close();
                    canvas.drawPath(path, backLayer);
                    // Padlock core
                    fill.setColor(fgMain);
                    canvas.drawRoundRect(new RectF(cx - w * 0.12f, cy - h * 0.02f, cx + w * 0.12f, cy + h * 0.15f),
                            w * 0.04f, w * 0.04f, fill);
                    stroke.setColor(fgHighlight);
                    stroke.setStrokeWidth(sw * 0.85f);
                    canvas.drawArc(new RectF(cx - w * 0.08f, cy - h * 0.14f, cx + w * 0.08f, cy + h * 0.02f),
                            180f, 180f, false, stroke);
                    break;

                case PROFILE_ACCOUNT:
                    // Profile card backdrop
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.26f, cy - h * 0.24f, cx + w * 0.26f, cy + h * 0.24f),
                            w * 0.09f, w * 0.09f, backLayer);
                    // Avatar head & shoulders
                    fill.setColor(fgMain);
                    canvas.drawCircle(cx, cy - h * 0.08f, w * 0.10f, fill);
                    canvas.drawRoundRect(new RectF(cx - w * 0.17f, cy + h * 0.06f, cx + w * 0.17f, cy + h * 0.20f),
                            w * 0.08f, w * 0.08f, fill);
                    // Verified/badge dot
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.18f, cy - h * 0.16f, w * 0.065f, accent);
                    break;

                case REGION_CONNECTIVITY:
                    // Globe sphere
                    stroke.setColor(fgMain);
                    stroke.setStrokeWidth(sw * 0.85f);
                    canvas.drawCircle(cx, cy, w * 0.24f, stroke);
                    // Meridian & equator
                    stroke.setColor(fgBack);
                    canvas.drawOval(new RectF(cx - w * 0.11f, cy - h * 0.24f, cx + w * 0.11f, cy + h * 0.24f), stroke);
                    canvas.drawLine(cx - w * 0.24f, cy, cx + w * 0.24f, cy, stroke);
                    // Signal pin
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.18f, cy - h * 0.18f, w * 0.08f, accent);
                    break;

                case APPEARANCE:
                    // Layered color swatches
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.24f, cy - h * 0.22f, cx + w * 0.06f, cy + h * 0.14f),
                            w * 0.07f, w * 0.07f, backLayer);
                    accent.setColor(fgHighlight);
                    canvas.drawRoundRect(new RectF(cx - w * 0.06f, cy - h * 0.14f, cx + w * 0.24f, cy + h * 0.22f),
                            w * 0.07f, w * 0.07f, accent);
                    // Foreground glass droplet
                    fill.setColor(fgMain);
                    canvas.drawCircle(cx, cy + h * 0.02f, w * 0.12f, fill);
                    break;

                case CREATION_FOCUS:
                    // Creation frame + focus timer dial
                    backLayer.setColor(fgBack);
                    canvas.drawRoundRect(new RectF(cx - w * 0.26f, cy - h * 0.20f, cx + w * 0.14f, cy + h * 0.18f),
                            w * 0.07f, w * 0.07f, backLayer);
                    stroke.setColor(fgMain);
                    stroke.setStrokeWidth(sw * 0.85f);
                    canvas.drawCircle(cx + w * 0.08f, cy + h * 0.06f, w * 0.18f, stroke);
                    // Clock hands
                    canvas.drawLine(cx + w * 0.08f, cy + h * 0.06f, cx + w * 0.08f, cy - h * 0.04f, stroke);
                    canvas.drawLine(cx + w * 0.08f, cy + h * 0.06f, cx + w * 0.17f, cy + h * 0.09f, stroke);
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx - w * 0.16f, cy - h * 0.10f, w * 0.065f, accent);
                    break;

                case SYSTEM_MAINTENANCE:
                    // Precision gear ring + diagnostic pulse
                    stroke.setColor(fgBack);
                    stroke.setStrokeWidth(sw);
                    canvas.drawCircle(cx, cy, w * 0.23f, stroke);
                    // Diagnostic waveform across center
                    stroke.setColor(fgMain);
                    stroke.setStrokeWidth(sw * 0.85f);
                    path.reset();
                    path.moveTo(cx - w * 0.26f, cy);
                    path.lineTo(cx - w * 0.11f, cy);
                    path.lineTo(cx - w * 0.04f, cy - h * 0.16f);
                    path.lineTo(cx + w * 0.05f, cy + h * 0.16f);
                    path.lineTo(cx + w * 0.12f, cy);
                    path.lineTo(cx + w * 0.26f, cy);
                    canvas.drawPath(path, stroke);
                    accent.setColor(fgHighlight);
                    canvas.drawCircle(cx + w * 0.20f, cy - h * 0.20f, w * 0.065f, accent);
                    break;
            }
        }

        private static @ColorInt int blendAlpha(@ColorInt int color, int alpha) {
            return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
        }

        @Override
        public void setAlpha(int alpha) {
            fill.setAlpha(alpha);
            stroke.setAlpha(alpha);
            accent.setAlpha(alpha);
            backLayer.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            fill.setColorFilter(colorFilter);
            stroke.setColorFilter(colorFilter);
            accent.setColorFilter(colorFilter);
            backLayer.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
