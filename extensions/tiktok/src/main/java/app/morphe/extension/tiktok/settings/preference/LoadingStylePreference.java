package app.morphe.extension.tiktok.settings.preference;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.preference.Preference;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import app.morphe.extension.tiktok.settings.Settings;
import app.morphe.extension.tiktok.theme.LogoLoader;

/** Picks the loading animation, with each one moving next to its name. */
@SuppressWarnings("deprecation")
public final class LoadingStylePreference extends Preference {
    private static final String[] VALUES = {"logo", "shapes", "tiktok"};
    private static final String[] LABELS = {"لوقو ونجوم", "أشكال متحولة", "تيك توك العادي"};

    public LoadingStylePreference(Context context) {
        super(context);
        setTitle("أنيميشن التحميل");
        setKey(Settings.LOADING_STYLE.key);
        setPersistent(false);
        showCurrent();
    }

    private void showCurrent() {
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i].equals(Settings.LOADING_STYLE.get())) setSummary(LABELS[i]);
        }
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        float dp = context.getResources().getDisplayMetrics().density;
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        list.setBackgroundColor(0xFF1F2230);
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(wrap(context, list)).create();
        for (int i = 0; i < VALUES.length; i++) {
            final String value = VALUES[i];
            boolean chosen = value.equals(Settings.LOADING_STYLE.get());
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int) (20 * dp), (int) (6 * dp), (int) (20 * dp), (int) (6 * dp));
            TextView name = new TextView(context);
            name.setText((chosen ? "✓ " : "") + LABELS[i]);
            name.setTextSize(18);
            name.setTextColor(chosen ? 0xFFB79CFF : Color.WHITE);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            int side = (int) (100 * dp);
            row.addView(new Sample(context, value), new LinearLayout.LayoutParams(side, side));
            row.setOnClickListener(view -> {
                Settings.LOADING_STYLE.save(value);
                showCurrent();
                dialog.dismiss();
            });
            list.addView(row);
        }
        dialog.show();
    }

    private static ScrollView wrap(Context context, View content) {
        ScrollView scroll = new ScrollView(context);
        scroll.addView(content);
        return scroll;
    }

    /** One style, animating. TikTok's own dots are imitated, as they are not ours to call. */
    private static final class Sample extends View {
        private final String style;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Sample(Context context, String style) {
            super(context);
            this.style = style;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!"tiktok".equals(style)) {
                LogoLoader.draw(this, canvas, style);
                return;
            }
            float dp = getResources().getDisplayMetrics().density;
            float swing = 7 * dp * (float) Math.sin(SystemClock.uptimeMillis() / 180.0);
            paint.setColor(0xFF25F4EE);
            canvas.drawCircle(getWidth() / 2f - swing, getHeight() / 2f, 7 * dp, paint);
            paint.setColor(0xFFFE2C55);
            canvas.drawCircle(getWidth() / 2f + swing, getHeight() / 2f, 7 * dp, paint);
            postInvalidateOnAnimation();
        }
    }
}
