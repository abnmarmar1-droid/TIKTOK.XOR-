package app.morphe.extension.tiktok.settings.preference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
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

    @Test public void allEighteenSectionsHaveDistinctVectorAndMaterialIcons() {
        SettingsMenuPreference.Icon[] sections = {
                SettingsMenuPreference.Icon.FILTER,
                SettingsMenuPreference.Icon.SEARCH_DISCOVERY,
                SettingsMenuPreference.Icon.TABS,
                SettingsMenuPreference.Icon.VIEWING_INTERFACE,
                SettingsMenuPreference.Icon.PLAYBACK,
                SettingsMenuPreference.Icon.DOWNLOADS,
                SettingsMenuPreference.Icon.COMMENTS,
                SettingsMenuPreference.Icon.INBOX,
                SettingsMenuPreference.Icon.SHARE,
                SettingsMenuPreference.Icon.PRIVACY,
                SettingsMenuPreference.Icon.PROFILE_ACCOUNT,
                SettingsMenuPreference.Icon.REGION,
                SettingsMenuPreference.Icon.PALETTE,
                SettingsMenuPreference.Icon.POSTING,
                SettingsMenuPreference.Icon.SCREEN_TIME,
                SettingsMenuPreference.Icon.APP_DEVICE,
                SettingsMenuPreference.Icon.DIAGNOSTICS,
                SettingsMenuPreference.Icon.BACKUP,
        };
        assertEquals(18, sections.length);

        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Set<String> materialAssets = new HashSet<>();
        Set<Integer> vectorRenders = new HashSet<>();
        for (SettingsMenuPreference.Icon section : sections) {
            assertTrue("two sections share a Material icon: " + section,
                    materialAssets.add(SettingsIcons.forMenu(section)));

            Drawable vector = SettingsMenuPreference.iconDrawable(activity, section);
            vector.setBounds(0, 0, 96, 96);
            Bitmap bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
            vector.draw(new Canvas(bitmap));
            int hash = 1;
            for (int y = 0; y < bitmap.getHeight(); y++) {
                for (int x = 0; x < bitmap.getWidth(); x++) hash = 31 * hash + bitmap.getPixel(x, y);
            }
            bitmap.recycle();
            assertTrue("two sections render the same vector: " + section, vectorRenders.add(hash));
        }
    }
}
