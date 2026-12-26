/*
 * Forked from:
 * https://github.com/ReVanced/revanced-patches/blob/377d4e15016296b45d809697f7f69bce74badd3a/extensions/tiktok/src/main/java/app/revanced/extension/tiktok/settings/preference/categories/ConditionalPreferenceCategory.java
 * Mirror, since GitHub blocks the original: https://gitlab.com/ReVanced/revanced-patches/-/blob/main/extensions/tiktok/src/main/java/app/revanced/extension/tiktok/settings/preference/categories/ConditionalPreferenceCategory.java
 */

package app.morphe.extension.tiktok.settings.preference.categories;

import app.morphe.extension.tiktok.settings.L10n;
import android.content.Context;
import android.preference.Preference;
import app.morphe.extension.tiktok.settings.SimpleSettings;
import android.preference.PreferenceCategory;
import android.preference.PreferenceScreen;
import android.view.View;

import app.morphe.extension.tiktok.settings.preference.SettingsUi;

@SuppressWarnings("deprecation")
public abstract class ConditionalPreferenceCategory extends PreferenceCategory {
    private final Object buildScope;

    public ConditionalPreferenceCategory(Context context, PreferenceScreen screen) {
        this(context, screen, null);
    }

    /** Carries a subclass's requested scope through the virtual build invoked during construction. */
    protected ConditionalPreferenceCategory(Context context, PreferenceScreen screen, Object buildScope) {
        super(context);
        this.buildScope = buildScope;

        if (getSettingsStatus()) {
            screen.addPreference(this);
            addPreferences(context);
            if (getPreferenceCount() == 0) screen.removePreference(this);
        }
    }

    protected final Object buildScope() {
        return buildScope;
    }

    public abstract boolean getSettingsStatus();

    public abstract void addPreferences(Context context);

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        SettingsUi.styleCategory(view);
    }

    @Override
    public void setTitle(CharSequence title) {
        super.setTitle(L10n.t(getContext(), title));
    }

    @Override
    public boolean addPreference(Preference preference) {
        boolean whole = this instanceof SimSpoofPreferenceCategory;
        if (!whole && !SimpleSettings.shows(preference.getKey())) return false;
        return super.addPreference(preference);
    }
}
