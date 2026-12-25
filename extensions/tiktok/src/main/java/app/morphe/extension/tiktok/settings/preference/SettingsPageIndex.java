/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 *
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import static app.morphe.extension.tiktok.settings.preference.SettingsHomePage.sectionKey;


import android.content.Context;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceScreen;
import android.view.View;

import app.morphe.extension.shared.settings.BaseSettings;
import app.morphe.extension.shared.settings.Setting;
import app.morphe.extension.tiktok.settings.L10n;
import app.morphe.extension.tiktok.settings.Settings;
import app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.Section;
import app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.SettingRow;
import app.morphe.extension.tiktok.settings.preference.categories.CommentsPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.DebugPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.DownloadsPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.ExtensionPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.FeedFilterPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.FeedNavigationPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.InboxPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.InterfacePreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.PlaybackPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.PrivacyPreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.ScreenTimePreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.SharePreferenceCategory;
import app.morphe.extension.tiktok.settings.preference.categories.SimSpoofPreferenceCategory;

import java.util.ArrayList;
import java.util.List;

/** Walks detached copies of the page rows for search, presets, highlights and reports. */
@SuppressWarnings("deprecation")
final class SettingsPageIndex {
    private final TikTokPreferenceFragment fragment;

    SettingsPageIndex(TikTokPreferenceFragment fragment) {
        this.fragment = fragment;
    }

    static final class SearchResult implements app.morphe.extension.tiktok.settings.SearchMatch.Row {
        final Section section;
        final String key;
        final String title;
        final String summary;
        final String category;
        /** The setting key of one box in a checklist row, or null for a row of its own. */
        final String member;
        /** Folded once when the index is built: it never changes, and a query is typed a letter
         *  at a time over about 170 of these. */
        final String normalized;
        /** The title alone, folded the same way, so a hit there ranks above a description hit. */
        final String normalizedTitle;
        /** A plain switch, which the results flip where it stands instead of opening its page. */
        boolean flipsInPlace;
        /** The row's text without its choice labels, folded, to tell a hit on one of those apart. */
        private final String normalizedShown;

        SearchResult(Section section, String key, String title, String summary, String category) {
            this(section, key, title, summary, category, "");
        }

        /** {@code keywords} are searched but never shown: words a reader types for the row that
         *  its title and description don't use. */
        SearchResult(Section section, String key, String title, String summary, String category,
                String keywords) {
            this(section, key, title, summary, category, keywords, "");
        }

        /** {@code choices} are a choice row's options, of which its summary names only the chosen one. */
        SearchResult(Section section, String key, String title, String summary, String category,
                String keywords, String choices) {
            this(section, key, null, title, summary, category,
                    title + " " + summary + " " + category + " " + keywords, choices);
        }

        private SearchResult(Section section, String key, String member, String title,
                String summary, String category, String searched, String choices) {
            this.section = section;
            this.key = key;
            this.member = member;
            this.title = title;
            this.summary = summary;
            this.category = category;
            this.normalizedShown = normalizeSearchText(searched);
            this.normalized = choices.isEmpty() ? normalizedShown : normalizeSearchText(searched + " " + choices);
            this.normalizedTitle = normalizeSearchText(title);
        }

        /** Found by an option other than the chosen one, which only the row's dialog shows. */
        boolean foundByChoiceOnly(String query) {
            String folded = normalizeSearchText(query == null ? "" : query);
            return !folded.isEmpty() && normalized.contains(folded) && !normalizedShown.contains(folded);
        }

        /**
         * One box in a checklist row. Its second line names the row it sits in, but the row's
         * title is not searched: "hide buttons" would otherwise list all seven boxes under the
         * row that already answers it.
         */
        static SearchResult member(Section section, String key, String member, String label,
                String rowTitle, String category) {
            return new SearchResult(section, key, member, label, rowTitle, category,
                    label + " " + category, "");
        }

        String displaySummary() {
            if (summary.isEmpty()) {
                return category;
            }
            return category + " · " + summary;
        }

        @Override public String searchedText() {
            return normalized;
        }

        @Override public String titleText() {
            return normalizedTitle;
        }
    }

    /**
     * A result whose setting waits on another one (#413). Its page greys the row and says which
     * switch to turn on, and the result read as a row ready to use and said nothing of it. It's
     * greyed here the same way, yet stays a row to tap, since its page is where that switch is.
     */
    static final class WaitingResultPreference extends Preference {
        WaitingResultPreference(Context context) {
            super(context);
        }

        @Override
        protected void onBindView(View view) {
            super.onBindView(view);
            greyInside(view);
        }

        private static void greyInside(View view) {
            if (!(view instanceof android.view.ViewGroup)) return;
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                child.setEnabled(false);
                greyInside(child);
            }
        }
    }

    static List<Preference> allRows(PreferenceGroup group) {
        List<Preference> rows = new ArrayList<>();
        for (int index = 0; index < group.getPreferenceCount(); index++) {
            Preference row = group.getPreference(index);
            rows.add(row);
            if (row instanceof PreferenceGroup) rows.addAll(allRows((PreferenceGroup) row));
        }
        return rows;
    }

    List<SearchResult> buildSearchIndex(Context context, boolean ignoredFeatureGateState) {
        return buildSearchIndex(context);
    }

    List<SearchResult> buildSearchIndex(Context context) {
        List<SearchResult> results = new ArrayList<>();
        PreferenceScreen scratch = fragment.getPreferenceManager().createPreferenceScreen(context);
        for (Section section : Section.VISIBLE) {
            PreferenceCategory category = createCategory(context, scratch, section);
            if (category == null) {
                continue;
            }
            String categoryTitle = String.valueOf(category.getTitle());
            indexRows(results, category, section, categoryTitle);
            scratch.removePreference(category);
            if (section == Section.SYSTEM_MAINTENANCE) {
                PreferenceScreen backupRows = fragment.getPreferenceManager().createPreferenceScreen(context);
                BackupAndRestorePage.addActions(fragment, backupRows);
                indexRows(results, backupRows, section, categoryTitle);
            }
        }
        // These two external actions remain on the home page.
        String homeTitle = "TikTok XOR";
        // Pause TikTok XOR is what a reader asking whether a problem is TikTok XOR's searches for.
        results.add(new SearchResult(
                Section.SYSTEM_MAINTENANCE,
                BaseSettings.PAUSED.key,
                L10n.t(context, "Pause TikTok XOR"),
                L10n.t(context, PauseAndDiagnosticsPage.PAUSE_SUMMARY),
                L10n.t(context, Section.SYSTEM_MAINTENANCE.title)
        ));
        // Report and Support remain directly accessible and searchable.
        results.add(new SearchResult(
                null,
                TikTokPreferenceFragment.REPORT_PROBLEM_KEY,
                L10n.t(context, "Report a problem"),
                L10n.t(context, SettingsHomePage.REPORT_SUMMARY),
                homeTitle,
                L10n.t(context, "bug issue broken crash")
        ));
        results.add(new SearchResult(
                null,
                TikTokPreferenceFragment.SUPPORT_KEY,
                L10n.t(context, "Support"),
                "",
                homeTitle,
                "Ko-fi " + L10n.t(context, "buy me a coffee donate donation")
        ));
        return results;
    }

    /**
     * Every setting a page shows, by key, with its row's title and a choice row's labels: what a
     * preset may change and how its preview names each change (#685). A setting from a patch left
     * out has no row, so a preset never changes it out of sight. A box in a checklist row is named
     * by its own label. The pages are walked the way the search index walks them.
     */
    java.util.Map<String, SettingRow> settingRows() {
        java.util.Map<String, SettingRow> rows = new java.util.LinkedHashMap<>();
        Context context = fragment.getActivity();
        if (context == null) return rows;
        PreferenceScreen scratch = fragment.getPreferenceManager().createPreferenceScreen(context);
        for (Section section : Section.VISIBLE) {
            String page = L10n.t(context, section.title);
            try {
                PreferenceCategory category = createCategory(context, scratch, section);
                if (category == null) continue;
                collectSettingRows(category, page, rows);
                scratch.removePreference(category);
            } catch (RuntimeException unreadable) {
                app.morphe.extension.shared.Logger.printException(
                        () -> "Couldn't read the rows on " + section + " for a preset", unreadable);
            }
        }
        return rows;
    }

    private static void collectSettingRows(PreferenceGroup group, String page, java.util.Map<String, SettingRow> rows) {
        for (int index = 0; index < group.getPreferenceCount(); index++) {
            Preference preference = group.getPreference(index);
            if (preference instanceof PreferenceGroup) {
                collectSettingRows((PreferenceGroup) preference, page, rows);
                continue;
            }
            if (preference instanceof SwitchListPreference) {
                for (SwitchListPreference.Item item : ((SwitchListPreference) preference).items()) {
                    if (!rows.containsKey(item.setting.key)) {
                        rows.put(item.setting.key, new SettingRow(item.label, page, null));
                    }
                }
                continue;
            }
            String key = preference.getKey();
            CharSequence title = preference.getTitle();
            if (key == null || title == null || title.length() == 0 || rows.containsKey(key)
                    || Setting.getSettingFromPath(key) == null) {
                continue;
            }
            java.util.Map<String, String> labels = null;
            if (preference instanceof android.preference.ListPreference) {
                CharSequence[] entries = ((android.preference.ListPreference) preference).getEntries();
                CharSequence[] values = ((android.preference.ListPreference) preference).getEntryValues();
                if (entries != null && values != null && entries.length == values.length) {
                    labels = new java.util.HashMap<>();
                    for (int choice = 0; choice < values.length; choice++) {
                        labels.put(String.valueOf(values[choice]), String.valueOf(entries[choice]));
                    }
                }
            }
            rows.put(key, new SettingRow(title.toString(), page, labels));
        }
    }

    private void indexRows(List<SearchResult> results, PreferenceGroup group, Section section,
            String categoryTitle) {
        for (int index = 0; index < group.getPreferenceCount(); index++) {
            Preference preference = group.getPreference(index);
            if (!preference.hasKey() || !preference.isSelectable()) {
                continue;
            }
            // A row greyed until its parent switch is on is still found: its page shows it with
            // the switch to turn on first, where leaving it out sent the reader to an empty
            // result that blamed patches not ticked in Morphe Manager.
            CharSequence title = preference.getTitle();
            if (title == null || title.length() == 0) {
                continue;
            }
            CharSequence summary = preference.getSummary();
            // A choice row's summary names only the chosen option, so "save the frame" found
            // nothing while Double tap was set to anything else.
            StringBuilder choices = new StringBuilder();
            if (preference instanceof android.preference.ListPreference
                    && ((android.preference.ListPreference) preference).getEntries() != null) {
                for (CharSequence choice : ((android.preference.ListPreference) preference).getEntries())
                    choices.append(choice).append(' ');
            }
            String tierCategory = SettingsVisibilityPolicy.searchPath(categoryTitle, preference.getKey());
            SearchResult result = new SearchResult(
                    section,
                    preference.getKey(),
                    title.toString(),
                    summary == null ? "" : summary.toString(),
                    tierCategory,
                    searchKeywords(preference.getContext(), preference.getKey()),
                    choices.toString().trim()
            );
            result.flipsInPlace = flipsInPlace(preference);
            results.add(result);
            // The row's summary names only the boxes that are ticked, so "counts" found nothing
            // while Counts under the buttons sat unticked inside it. Every box is a result of
            // its own, in the row's place, and opening one opens the row's dialog on that box.
            if (preference instanceof SwitchListPreference) {
                for (SwitchListPreference.Item item : ((SwitchListPreference) preference).items()) {
                    results.add(SearchResult.member(section, preference.getKey(), item.setting.key,
                            item.label, title.toString(), categoryTitle));
                }
            }
            // The profile tabs picker names its tabs only inside its dialog, so "stickers" found
            // the sticker features and never the Stickers tab (#456). Each tab is a result too.
            if (preference instanceof ProfileTabChecklistPreference) {
                for (app.morphe.extension.tiktok.profile.ProfileTabs.Row tab
                        : app.morphe.extension.tiktok.profile.ProfileTabs.ROWS) {
                    results.add(SearchResult.member(section, preference.getKey(),
                            ProfileTabChecklistPreference.memberKey(tab.key),
                            L10n.t(preference.getContext(), tab.label), title.toString(), categoryTitle));
                }
            }
        }
    }

    /**
     * Whether a found row can be flipped in the results. Only a plain switch: one with a handler
     * of its own (a locked day's refusal, Ghost mode's status line, a background job to stop) or
     * a parent switch it waits on still opens its page, where that logic lives.
     */
    static boolean flipsInPlace(Preference preference) {
        return preference.getClass() == TogglePreference.class
                && preference.getOnPreferenceChangeListener() == null
                && preference.getDependency() == null
                && Setting.getSettingFromPath(preference.getKey())
                        instanceof app.morphe.extension.shared.settings.BooleanSetting;
    }

    /** Bug report templates ask for "debug logs", and "debug" found nothing: Log diagnostics never
     *  says the word. English stays searchable beside the translation, since that's the word
     *  the templates and guides use. */
    static final String LOG_DIAGNOSTICS_KEYWORDS = "debug debugging logs logging";

    /** What people call a see-through bar. */
    static final String TRANSPARENT_BAR_KEYWORDS = "transparent navigation bar transparent bottom bar translucent bar";

    /**
     * The words people use for a feature that its row never says, by setting key: "autoplay"
     * found nothing, and "picture in picture" missed Keep watching in a small window. Title hits
     * still rank first, so an alias can't push an exact title down. A setting moved to another
     * page gets its old page's name here, so the name people remember still finds it. Each
     * alias needs a row in every l10n table.
     */
    static final java.util.Map<String, String> SEARCH_ALIASES = java.util.Map.of(
            BaseSettings.DEBUG.key, LOG_DIAGNOSTICS_KEYWORDS,
            Settings.STOP_SEARCH_AUTOPLAY.key, "autoplay auto play",
            Settings.PICTURE_IN_PICTURE.key, "picture in picture PiP",
            Settings.HIDE_SEARCH_SUGGESTIONS.key, "search suggestions",
            Settings.HIDE_INBOX_TAKO.key, "AI chat",
            // Asked for as a new option by someone who had both (#776).
            Settings.SEE_THROUGH_BOTTOM_BAR.key, TRANSPARENT_BAR_KEYWORDS,
            Settings.PAGES_UNDER_BOTTOM_BAR.key, TRANSPARENT_BAR_KEYWORDS,
            Settings.DOWNLOAD_ORIGINAL_PHOTOS.key, "save photos",
            // The save button's switch sits with the other buttons on videos, on Feed screen, and
            // people who call it the download button looked for it there in vain (#299).
            Settings.DOWNLOAD_BUTTON.key, "download button",
            Settings.STARTUP_MESSAGE.key, "dialog popup greeting");

    /** The red line under a switch TikTok can see, in English, which stays searchable beside its translation. */
    static final String TIKTOK_SEES_KEYWORDS = "TikTok can see this.";

    private static String searchKeywords(Context context, String key) {
        StringBuilder words = new StringBuilder();
        String aliases = SEARCH_ALIASES.get(key);
        if (aliases != null) words.append(aliases).append(' ').append(L10n.t(context, aliases));
        // A switch TikTok can see wears that red line on its page, never in its description, so
        // searching the line found none of them (#635).
        if (key != null && RowMarks.TIKTOK_SEES.contains(key)) {
            words.append(' ').append(TIKTOK_SEES_KEYWORDS).append(' ').append(RowMarks.line(context));
        }
        return words.toString().trim();
    }

    static String normalizeSearchText(String value) {
        return app.morphe.extension.tiktok.settings.SearchText.normalize(value);
    }

    /** Whether the bundle carries the patches behind this page. */
    static boolean isAvailable(Section section) {
        if (section == null) return false;
        Section canonical = Section.resolve(section.name());
        if (canonical == null) return false;
        switch (canonical) {
            case FEED_FILTER: return FeedFilterPreferenceCategory.isAvailable();
            case SEARCH_DISCOVERY: return ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.SEARCH);
            case NAVIGATION_VIEWING:
                return FeedNavigationPreferenceCategory.isAvailable()
                        || InterfacePreferenceCategory.isAvailable()
                        || ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.LAYOUT);
            case PLAYBACK:
                return PlaybackPreferenceCategory.isAvailable()
                        || ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.PLAYBACK);
            case DOWNLOADS: return DownloadsPreferenceCategory.isAvailable();
            case SOCIAL_INTERACTIONS:
                return CommentsPreferenceCategory.isAvailable()
                        || InboxPreferenceCategory.isAvailable()
                        || SharePreferenceCategory.isAvailable();
            case PRIVACY:
                return PrivacyPreferenceCategory.isAvailable()
                        || ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.PRIVACY);
            case PROFILE_ACCOUNT: return ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.PROFILE);
            case REGION: return SimSpoofPreferenceCategory.isAvailable();
            case APPEARANCE: return true;
            case CREATION_FOCUS:
                return ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.POSTING)
                        || ScreenTimePreferenceCategory.isAvailable();
            case SYSTEM_MAINTENANCE: return true;
            default: return false;
        }
    }

    PreferenceCategory createCategory(
            Context context,
            PreferenceScreen screen,
            Section section
    ) {
        if (section == null) return null;
        section = Section.resolve(section.name());
        if (section == null) return null;
        switch (section) {
            case FEED_FILTER:
                return new FeedFilterPreferenceCategory(context, screen);
            case SEARCH_DISCOVERY:
                return new ExtensionPreferenceCategory(context, screen, ExtensionPreferenceCategory.Scope.SEARCH);
            case NAVIGATION_VIEWING:
                return composite(context, screen, section,
                        (ctx, target) -> {
                            if (FeedNavigationPreferenceCategory.isAvailable()) {
                                target.addPreference(keyedHeading(ctx, "Tabs & Navigation", SettingsRegistry.SUB_TABS_NAVIGATION));
                                new FeedNavigationPreferenceCategory(ctx, target);
                            }
                        },
                        (ctx, target) -> {
                            if (InterfacePreferenceCategory.isAvailable()
                                    || ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.LAYOUT)) {
                                target.addPreference(keyedHeading(ctx, "Viewing Interface", SettingsRegistry.SUB_VIEWING_INTERFACE));
                            }
                            new InterfacePreferenceCategory(ctx, target);
                            new ExtensionPreferenceCategory(ctx, target, ExtensionPreferenceCategory.Scope.LAYOUT);
                        });
            case PLAYBACK:
                return composite(context, screen, section,
                        (ctx, target) -> new PlaybackPreferenceCategory(ctx, target),
                        (ctx, target) -> new ExtensionPreferenceCategory(ctx, target,
                                ExtensionPreferenceCategory.Scope.PLAYBACK));
            case DOWNLOADS:
                return new DownloadsPreferenceCategory(context, screen);
            case SOCIAL_INTERACTIONS:
                return composite(context, screen, section,
                        (ctx, target) -> {
                            if (CommentsPreferenceCategory.isAvailable()) {
                                target.addPreference(keyedHeading(ctx, "Comments", SettingsRegistry.SUB_COMMENTS));
                                new CommentsPreferenceCategory(ctx, target);
                            }
                        },
                        (ctx, target) -> {
                            if (InboxPreferenceCategory.isAvailable()) {
                                target.addPreference(keyedHeading(ctx, "Inbox", SettingsRegistry.SUB_INBOX));
                                new InboxPreferenceCategory(ctx, target);
                            }
                        },
                        (ctx, target) -> {
                            if (SharePreferenceCategory.isAvailable()) {
                                target.addPreference(keyedHeading(ctx, "Sharing", SettingsRegistry.SUB_SHARING));
                                new SharePreferenceCategory(ctx, target);
                            }
                        });
            case PRIVACY:
                return composite(context, screen, section,
                        (ctx, target) -> new PrivacyPreferenceCategory(ctx, target),
                        (ctx, target) -> new ExtensionPreferenceCategory(ctx, target,
                                ExtensionPreferenceCategory.Scope.PRIVACY));
            case PROFILE_ACCOUNT:
                return new ExtensionPreferenceCategory(context, screen, ExtensionPreferenceCategory.Scope.PROFILE);
            case REGION:
                return new SimSpoofPreferenceCategory(context, screen);
            case APPEARANCE:
                return composite(context, screen, section,
                        (ctx, target) -> new AppearancePage(fragment).addTo(ctx, target),
                        (ctx, target) -> new ExtensionPreferenceCategory(ctx, target,
                                ExtensionPreferenceCategory.Scope.APPEARANCE));
            case CREATION_FOCUS:
                return composite(context, screen, section,
                        (ctx, target) -> {
                            if (ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.POSTING)) {
                                target.addPreference(keyedHeading(ctx, "Creation & Posting", SettingsRegistry.SUB_CREATION_POSTING));
                                new ExtensionPreferenceCategory(ctx, target, ExtensionPreferenceCategory.Scope.POSTING);
                            }
                        },
                        (ctx, target) -> {
                            if (ScreenTimePreferenceCategory.isAvailable()) {
                                target.addPreference(keyedHeading(ctx, "Screen Time & Focus", SettingsRegistry.SUB_SCREEN_TIME));
                                new ScreenTimePreferenceCategory(ctx, target);
                            }
                        });
            case SYSTEM_MAINTENANCE:
                return composite(context, screen, section,
                        (ctx, target) -> {
                            target.addPreference(keyedHeading(ctx, "App & Device", SettingsRegistry.SUB_APP_DEVICE));
                            new ExtensionPreferenceCategory(ctx, target, ExtensionPreferenceCategory.Scope.SYSTEM);
                        },
                        (ctx, target) -> {
                            if (ExtensionPreferenceCategory.isAvailable(ExtensionPreferenceCategory.Scope.PERFORMANCE)) {
                                target.addPreference(keyedHeading(ctx, "Performance", SettingsRegistry.SUB_PERFORMANCE));
                                new ExtensionPreferenceCategory(ctx, target, ExtensionPreferenceCategory.Scope.PERFORMANCE);
                            }
                        },
                        (ctx, target) -> {
                            target.addPreference(keyedHeading(ctx, "Diagnostics", SettingsRegistry.SUB_DIAGNOSTICS));
                            target.addPreference(PauseAndDiagnosticsPage.pauseRow(ctx));
                            new DebugPreferenceCategory(ctx, target);
                        });
            default:
                return null;
        }
    }

    private static SectionHeadingPreference keyedHeading(Context context, String title, String key) {
        SectionHeadingPreference heading = new SectionHeadingPreference(context, title);
        heading.setKey(key);
        return heading;
    }

    private interface CategoryBuilder {
        void build(Context context, PreferenceScreen screen);
    }

    private PreferenceCategory composite(Context context, PreferenceScreen screen, Section section,
                                         CategoryBuilder... builders) {
        PreferenceScreen children = fragment.getPreferenceManager().createPreferenceScreen(context);
        for (CategoryBuilder builder : builders) builder.build(context, children);
        if (children.getPreferenceCount() == 0) return null;
        PreferenceCategory result = new PreferenceCategory(context);
        result.setTitle(L10n.t(context, section.title));
        screen.addPreference(result);
        while (children.getPreferenceCount() > 0) {
            Preference item = children.getPreference(0);
            children.removePreference(item);
            if (item instanceof PreferenceGroup) {
                PreferenceGroup group = (PreferenceGroup) item;
                while (group.getPreferenceCount() > 0) {
                    Preference child = group.getPreference(0);
                    group.removePreference(child);
                    result.addPreference(child);
                }
            } else {
                result.addPreference(item);
            }
        }
        return result;
    }

    /**
     * The title of every switch that's on, page by page, for a problem report. Read in English,
     * which is what the tracker is written in, whatever language the phone shows.
     */
    List<String> switchesOnInEnglish(Context context) {
        Context english = context;
        try {
            android.content.res.Configuration configuration =
                    new android.content.res.Configuration(context.getResources().getConfiguration());
            configuration.setLocale(java.util.Locale.ENGLISH);
            english = context.createConfigurationContext(configuration);
        } catch (RuntimeException unavailable) {
            // The phone's own language then: a report in German still says which switches are on.
        }
        List<String> titles = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        PreferenceScreen scratch = fragment.getPreferenceManager().createPreferenceScreen(context);
        for (Section section : Section.VISIBLE) {
            try {
                PreferenceCategory category = createCategory(english, scratch, section);
                if (category == null) continue;
                collectSwitchesOn(category, titles, seen);
                scratch.removePreference(category);
            } catch (RuntimeException unreadable) {
                app.morphe.extension.shared.Logger.printException(
                        () -> "Couldn't read the switches on " + section + " for the report", unreadable);
            }
        }
        return titles;
    }

    private static void collectSwitchesOn(PreferenceGroup group, List<String> titles,
            java.util.Set<String> seen) {
        for (int index = 0; index < group.getPreferenceCount(); index++) {
            Preference preference = group.getPreference(index);
            if (preference instanceof PreferenceGroup) {
                collectSwitchesOn((PreferenceGroup) preference, titles, seen);
                continue;
            }
            if (preference instanceof SwitchListPreference) {
                for (SwitchListPreference.Item item : ((SwitchListPreference) preference).items()) {
                    if (item.setting.savedValue() && seen.add(item.setting.key)) {
                        titles.add(preference.getTitle() + ": " + item.label);
                    }
                }
                continue;
            }
            if (!(preference instanceof android.preference.SwitchPreference) || !preference.hasKey()) continue;
            Setting<?> setting = Setting.getSettingFromPath(preference.getKey());
            if (setting instanceof app.morphe.extension.shared.settings.BooleanSetting
                    && Boolean.TRUE.equals(setting.savedValue()) && seen.add(setting.key)) {
                titles.add(String.valueOf(preference.getTitle()));
            }
        }
    }

    /**
     * Every row the settings show, with the section row it sits under, for the dots on new
     * settings (#349). A checklist row's boxes are settings of their own, each on that row.
     */
    List<NewSettingDots.Row> newSettingRows() {
        List<NewSettingDots.Row> rows = new ArrayList<>();
        for (SearchResult result : buildSearchIndex(fragment.getActivity())) {
            rows.add(new NewSettingDots.Row(
                    result.section == null ? null : sectionKey(result.section),
                    result.key,
                    result.member != null ? result.member : result.key));
        }
        return rows;
    }
}
