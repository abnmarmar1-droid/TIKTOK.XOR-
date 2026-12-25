package app.morphe.extension.tiktok.settings.preference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import app.morphe.extension.shared.Utils;
import app.morphe.extension.tiktok.SettingsContextRule;
import java.util.HashSet;
import java.util.Set;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "night-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SettingsSectionIconTest {
    @Rule public final SettingsContextRule settingsContext = new SettingsContextRule();

    @Test public void allTwelveSectionsHaveDistinctIllustrationsInDarkAndLight() {
        SectionIllustrations.Kind[] kinds = SectionIllustrations.Kind.values();
        assertEquals(12, kinds.length);

        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        for (boolean dark : new boolean[]{true, false}) {
            Utils.setIsDarkModeEnabled(dark);
            Set<Integer> renderedHashes = new HashSet<>();
            for (SectionIllustrations.Kind kind : kinds) {
                Drawable illustration = SectionIllustrations.create(activity, kind);
                illustration.setBounds(0, 0, 96, 96);
                Bitmap bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
                illustration.draw(new Canvas(bitmap));
                int hash = 1;
                for (int y = 0; y < bitmap.getHeight(); y++) {
                    for (int x = 0; x < bitmap.getWidth(); x++) {
                        hash = 31 * hash + bitmap.getPixel(x, y);
                    }
                }
                bitmap.recycle();
                assertTrue("two sections render identical illustration in dark=" + dark + ": " + kind,
                        renderedHashes.add(hash));
            }
        }
    }
}
