package app.morphe.extension.tiktok.settings.preference.categories;

import android.content.Context;
import android.preference.PreferenceScreen;

import app.morphe.extension.tiktok.settings.Settings;
import app.morphe.extension.tiktok.settings.preference.SectionHeadingPreference;
import app.morphe.extension.tiktok.settings.preference.TogglePreference;

/** Every chat look switch under one heading, apart from the Inbox rows. */
@SuppressWarnings("deprecation")
public final class ChatLookPreferenceCategory extends ConditionalPreferenceCategory {
    public ChatLookPreferenceCategory(Context context, PreferenceScreen screen) {
        super(context, screen);
    }

    @Override
    public boolean getSettingsStatus() {
        return InboxPreferenceCategory.isAvailable();
    }

    @Override
    public void addPreferences(Context context) {
        SectionHeadingPreference chatLookHeading = new SectionHeadingPreference(context, "مظهر المحادثة");
        chatLookHeading.setKey("chat_look_heading");
        addPreference(chatLookHeading);
        TogglePreference all = new TogglePreference(context, "تفعيل كل الخيارات",
                "يشعل ولا يطفي كل خيارات مظهر المحادثة.", Settings.CHAT_LOOK_ALL);
        TogglePreference[] looks = {
                new TogglePreference(context, "رأس المحادثة الزجاجي",
                        "رجوع، اسم وصورة، أزرار: كل واحد وحدو.", Settings.CHAT_GLASS_HEADER),
                new TogglePreference(context, "شريط الكتابة الزجاجي",
                        "زجاج في خانة الرسالة.", Settings.CHAT_GLASS_COMPOSER),
                new TogglePreference(context, "الأزرار السريعة الزجاجية",
                        "القلب، مشاركة منشور، الردود المحفوظة.", Settings.CHAT_GLASS_SHORTCUTS),
                new TogglePreference(context, "إزالة الضبابية",
                        "ينحي التدرج لفوق ولتحت في المحادثة.", Settings.CHAT_NO_FADE)
        };
        addPreference(all);
        for (TogglePreference look : looks) addPreference(look);
        addPreference(new TogglePreference(context, "تحميل بشعار XOR",
                "شعار متحرك بالنجوم في بلاصة نقاط التحميل.", Settings.LOGO_LOADING));
        all.setOnPreferenceChangeListener((preference, value) -> {
            for (TogglePreference look : looks) look.setChecked((Boolean) value);
            return true;
        });
    }
}
