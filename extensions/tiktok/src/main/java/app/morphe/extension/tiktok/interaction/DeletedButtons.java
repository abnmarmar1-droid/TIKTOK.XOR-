package app.morphe.extension.tiktok.interaction;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.ScrollView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** Pictures of deleted buttons, and the glass page that brings back the one tapped. */
final class DeletedButtons {
    private DeletedButtons() {}

    interface Chosen {
        void restore(String key);
    }

    private static File file(Context context, String key) {
        return new File(context.getFilesDir(), "tiktokxor_deleted_" + Integer.toHexString(key.hashCode()) + ".png");
    }

    /** Takes the button's picture before it is hidden. */
    static void remember(View view, String key) {
        if (view.getWidth() <= 0 || view.getHeight() <= 0) return;
        try {
            Bitmap picture = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
            view.draw(new Canvas(picture));
            try (FileOutputStream out = new FileOutputStream(file(view.getContext(), key))) {
                picture.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            picture.recycle();
        } catch (Throwable ignored) {
            // Some pictures can't be drawn off screen; the page shows the button's name instead.
        }
    }

    static void show(Activity activity, List<String> keys, Chosen chosen) {
        if (keys.isEmpty()) {
            Toast.makeText(activity, "لا توجد أزرار محذوفة", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(new Grid(activity, keys, key -> {
            dialog.dismiss();
            chosen.restore(key);
        }));
        dialog.setView(scroll);
        dialog.show();
        SettingsUi.styleFramedDialog(dialog);
    }

    private static final class Grid extends View {
        private static final int COLUMNS = 3;
        private final List<String> keys;
        private final Chosen chosen;
        private final Bitmap[] pictures;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private float downX, downY;

        Grid(Context context, List<String> keys, Chosen chosen) {
            super(context);
            this.keys = keys;
            this.chosen = chosen;
            pictures = new Bitmap[keys.size()];
            for (int i = 0; i < pictures.length; i++) {
                pictures[i] = BitmapFactory.decodeFile(file(context, keys.get(i)).getPath());
            }
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            setMeasuredDimension(width, width / COLUMNS * ((keys.size() + COLUMNS - 1) / COLUMNS));
        }

        @Override protected void onDraw(Canvas canvas) {
            float cell = getWidth() / (float) COLUMNS, dp = getResources().getDisplayMetrics().density;
            for (int i = 0; i < pictures.length; i++) {
                float left = i % COLUMNS * cell, top = i / COLUMNS * cell;
                RectF tile = new RectF(left + 6 * dp, top + 6 * dp, left + cell - 6 * dp, top + cell - 6 * dp);
                paint.setColor(0x66000000);
                canvas.drawRoundRect(tile, 16 * dp, 16 * dp, paint);
                Bitmap picture = pictures[i];
                if (picture != null) {
                    float scale = Math.min(2f, Math.min((tile.width() - 12 * dp) / picture.getWidth(),
                            (tile.height() - 12 * dp) / picture.getHeight()));
                    float w = picture.getWidth() * scale, h = picture.getHeight() * scale;
                    paint.setColor(0xFFFFFFFF);
                    canvas.drawBitmap(picture, null, new RectF(tile.centerX() - w / 2, tile.centerY() - h / 2,
                            tile.centerX() + w / 2, tile.centerY() + h / 2), paint);
                } else {
                    // Deleted before pictures were kept: its id is all there is to show.
                    String name = keys.get(i).substring(keys.get(i).indexOf('|') + 1);
                    int end = name.indexOf('<');
                    if (end >= 0) name = name.substring(0, end);
                    name = name.substring(name.lastIndexOf('.') + 1);
                    paint.setColor(0xFFFFFFFF);
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setTextSize(11 * dp);
                    canvas.drawText(name.length() > 14 ? name.substring(0, 14) : name,
                            tile.centerX(), tile.centerY(), paint);
                }
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    && Math.hypot(event.getX() - downX, event.getY() - downY)
                    < ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                int column = (int) (event.getX() * COLUMNS / getWidth());
                int index = (int) (event.getY() / (getWidth() / (float) COLUMNS)) * COLUMNS + column;
                if (index >= 0 && index < keys.size()) chosen.restore(keys.get(index));
            }
            return true;
        }
    }
}
