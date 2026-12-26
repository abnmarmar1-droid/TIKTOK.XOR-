package app.morphe.extension.tiktok.interaction;

import android.graphics.Canvas;
import android.view.View;

import app.morphe.extension.tiktok.theme.LogoLoader;

/** Kept for the hook that calls it; the drawing and the choice of style live in LogoLoader. */
@SuppressWarnings("unused")
public final class LogoLoading {
    public static boolean draw(View view, Canvas canvas) {
        return LogoLoader.draw(view, canvas);
    }
}
