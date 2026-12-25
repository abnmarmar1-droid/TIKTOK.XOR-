/*
 * Copyright 2026 Hushfeed contributors
 * https://github.com/SysAdminDoc/hushfeed
 *
 * Built on icysymmetra/tiktok-patches-for-morphe (GPL-3.0).
 */
package app.morphe.extension.tiktok.settings.preference;

import static app.morphe.extension.tiktok.settings.preference.SettingsPageList.mark;
import static app.morphe.extension.tiktok.settings.preference.SettingsPageList.markRows;
import static app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.REPORT_PROBLEM_KEY;
import static app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.SUPPORT_KEY;
import static app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.SUPPORT_URL;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceScreen;

import app.morphe.extension.tiktok.settings.L10n;
import app.morphe.extension.tiktok.settings.ProblemReport;
import app.morphe.extension.tiktok.settings.Settings;
import app.morphe.extension.tiktok.settings.preference.TikTokPreferenceFragment.Section;

import java.util.ArrayList;
import java.util.List;

/** Builds the main settings list and populates each menu when its category first opens. */
@SuppressWarnings("deprecation")
final class SettingsHomePage {
    private final TikTokPreferenceFragment fragment;

    /** The icon, name and version over the rows. The bar above the list names the page once it's gone. */
    SettingsHeader pageHeader;
    private SettingsSearchEntryPreference searchEntry;
    private SettingsViewTogglePreference viewToggle;
    /** Show categories as a grid, beside the list switch while the categories show. */
    private SettingsViewTogglePreference gridToggle;
    /** The categories as tiles, in place of their rows while the grid is picked. */
    private CategoryGrid categoryGrid;
    /** The group names over the categories' cards, which the grid leaves out. */
    private final List<Preference> groupLabels = new ArrayList<>();
    final java.util.Map<Section, SettingsMenuPreference> sectionMenus =
            new java.util.EnumMap<>(Section.class);
    /** Sections whose rows are built: each the first time it opens, Pause and the looks with the main page. */
    private final java.util.Set<Section> builtSections = java.util.EnumSet.noneOf(Section.class);
    /** Tracks which visibility tiers are expanded inside each section (e.g. "FEED_FILTER:ADVANCED"). */
    private final java.util.Set<String> expandedTiers = new java.util.HashSet<>();
    /** Maps a preference instance inside a section to its tier so showsRow() is O(1). */
    private final java.util.Map<Preference, SettingsVisibilityPolicy.Tier> rowTiers = new java.util.IdentityHashMap<>();
    /** The tier toggle rows added to each section so search/deep-link auto-expansion can flip them. */
    private final java.util.Map<String, SectionTierTogglePreference> tierToggles = new java.util.HashMap<>();
    /** The page's chips as a row of the list, under Search. */
    CategoryStrip.Row chipsRow;
    private RiskNoticePreference riskNotice;
    /** Rows of the main page's last part that each start a card of their own. */
    private Preference reportRow, supportRow;

    SettingsHomePage(TikTokPreferenceFragment fragment) {
        this.fragment = fragment;
    }

    /** The five main groups, each with its own heading and category cards (12 sections total). */
    private enum Group {
        CONTENT("Content and browsing", Section.FEED_FILTER, Section.SEARCH_DISCOVERY,
                Section.NAVIGATION_VIEWING),
        MEDIA("Video and interaction", Section.PLAYBACK, Section.DOWNLOADS, Section.SOCIAL_INTERACTIONS),
        ACCOUNT("Account and privacy", Section.PRIVACY, Section.PROFILE_ACCOUNT, Section.REGION),
        CUSTOMIZATION("Customization and control", Section.APPEARANCE, Section.CREATION_FOCUS),
        SYSTEM("System and maintenance", Section.SYSTEM_MAINTENANCE);

        final String title;
        final Section[] sections;

        Group(String title, Section... sections) {
            this.title = title;
            this.sections = sections;
        }
    }

    /**
     * The main page, in the order every Hush package's settings share (HushGram's SettingsDialog):
     * the header, the risk notice until Got it, Search, the state card, five groups of categories,
     * then Report a problem and Support. Backup actions live only on Backup and restore.
     */
    void build(Context context, PreferenceScreen screen) {
        sectionMenus.clear();
        builtSections.clear();
        expandedTiers.clear();
        rowTiers.clear();
        tierToggles.clear();
        pageHeader = new SettingsHeader(context);
        pageHeader.setOrder(-1000);
        screen.addPreference(pageHeader);
        riskNotice = null;
        if (!Settings.RISK_NOTICE_DISMISSED.savedValue()) {
            riskNotice = new RiskNoticePreference(context, this::dismissRiskNotice, this::showTikTokSees,
                    this::turnOffTikTokSees);
            screen.addPreference(riskNotice);
        }
        searchEntry = new SettingsSearchEntryPreference(context, preference -> {
            fragment.openSearch();
            return true;
        });
        searchEntry.setKey("action_search_settings");
        searchEntry.setOrder(-900);
        screen.addPreference(searchEntry);
        SettingsStatusPreference status = new SettingsStatusPreference(context,
                () -> fragment.openSection(Section.DIAGNOSTICS));
        status.setTurnBackOnAction(fragment::turnTikTokXorBackOn);
        status.setOrder(-850);
        screen.addPreference(status);
        // Right under the search, shown only while a page is open: Search, then the chips.
        chipsRow = new CategoryStrip.Row(context, () -> chips(fragment.getActivity(), fragment.currentPage()));
        screen.addPreference(chipsRow);
        groupLabels.clear();
        categoryGrid = new CategoryGrid(context, this::gridGroups);
        // Right before the groups, which it stands in for while the grid is picked.
        categoryGrid.setOrder(9_999);
        screen.addPreference(categoryGrid);

        // Search results occupy the space between the field (-900) and the groups (10000 on).
        int order = 10000;
        for (Group group : Group.values()) {
            List<Section> sections = new ArrayList<>();
            for (Section section : group.sections) if (SettingsPageIndex.isAvailable(section)) sections.add(section);
            if (sections.isEmpty()) continue;
            Preference label = SectionHeadingPreference.group(context, group.title);
            label.setOrder(order++);
            screen.addPreference(label);
            groupLabels.add(label);
            for (Section section : sections) addMenu(screen, section).setOrder(order++);
        }
        reportRow = addReportProblem(screen);
        reportRow.setOrder(30_000);
        supportRow = addSupport(screen);
        supportRow.setOrder(30_010);
        // Pause and Diagnostics live under System & Maintenance, built now so search and status find them.
        SettingsMenuPreference systemMenu = sectionMenus.get(Section.SYSTEM_MAINTENANCE);
        if (systemMenu != null) {
            Preference pause = PauseAndDiagnosticsPage.pauseRow(context);
            pause.setOrder(Integer.MAX_VALUE - 10);
            systemMenu.addPreference(pause);
        }
    }

    /** Got it on the risk notice: the card goes, and stays gone. */
    private void dismissRiskNotice() {
        Settings.RISK_NOTICE_DISMISSED.save(true);
        PreferenceScreen screen = fragment.getPreferenceScreen();
        if (screen != null && riskNotice != null) screen.removePreference(riskNotice);
        riskNotice = null;
    }

    /** Show switches TikTok can see from the risk notice. */
    private void showTikTokSees() {
        Activity activity = fragment.getActivity();
        if (activity != null && fragment.isAdded()) TikTokSeesList.show(activity, fragment.tiktokSees(RowMarks.TIKTOK_SEES));
    }

    /** Turn off switches listed by the risk notice. */
    private void turnOffTikTokSees() {
        Activity activity = fragment.getActivity();
        if (activity != null && fragment.isAdded()) TikTokSeesList.turnOff(activity, fragment.tiktokSees(RowMarks.TIKTOK_SEES));
    }

    /** Where a card ends early on the main page: each row of its last part is a card of its own. */
    boolean startsCard(Object item, Preference resetRow) {
        return item != null && (item == reportRow
                || item == supportRow || item == resetRow);
    }

    /** A chip per category, the open page's outlined, each opening its page in place. */
    List<CategoryStrip.Chip> chips(Context context, Section openPage) {
        List<CategoryStrip.Chip> chips = new ArrayList<>();
        if (context == null || openPage == null) return chips;
        for (Group group : Group.values()) {
            for (Section section : group.sections) {
                SettingsMenuPreference menu = sectionMenus.get(section);
                if (menu == null) continue;
                chips.add(new CategoryStrip.Chip(sectionKey(section), L10n.t(context, section.title),
                        section.icon, section == openPage, () -> fragment.openPage(section)));
            }
        }
        return chips;
    }

    /** Whether the home page shows every page's rows in one list. Pause doesn't change it. */
    static boolean settingsAsList() {
        return Settings.SETTINGS_AS_LIST.savedValue();
    }

    /**
     * Every page open in place and fixed open, its row a heading over its rows, or every page
     * folded back under its row.
     */
    void showAsList(boolean list) {
        if (list) fragment.closePage();
        for (java.util.Map.Entry<Section, SettingsMenuPreference> entry : sectionMenus.entrySet()) {
            SettingsMenuPreference menu = entry.getValue();
            if (list) {
                expandSection(entry.getKey());
                menu.setExpandable(false);
            } else {
                // Each page opens on its own again, with nothing left open under its row.
                menu.setExpandable(true);
                menu.setExpanded(false);
            }
            menu.setSelectable(!list);
        }
    }

    /** Whether the main page shows the categories as tiles now: picked, and not the list view. */
    static boolean gridShown() {
        return SettingsViewTogglePreference.grid();
    }

    /** The grid switch: the categories as tiles, or as rows on cards again. Saved for next time. */
    private void toggleGrid() {
        Settings.SETTINGS_CATEGORY_GRID.save(!Settings.SETTINGS_CATEGORY_GRID.savedValue());
        if (gridToggle != null) gridToggle.refresh();
        if (categoryGrid != null) categoryGrid.refresh();
        fragment.refreshShownRows();
    }

    /** The category grid keeps the same five group boundaries as list mode. */
    private List<CategoryGrid.GroupTiles> gridGroups() {
        List<CategoryGrid.GroupTiles> groups = new ArrayList<>();
        for (Group group : Group.values()) {
            List<SettingsMenuPreference> tiles = new ArrayList<>();
            for (Section section : group.sections) {
                SettingsMenuPreference menu = sectionMenus.get(section);
                if (menu != null) tiles.add(menu);
            }
            if (!tiles.isEmpty()) groups.add(new CategoryGrid.GroupTiles(group.title, tiles));
        }
        return groups;
    }

    static final String REPORT_SUMMARY =
            "Opens a GitHub report with your versions and settings filled in. Add what happened.";

    /** Report a problem, after the groups: a GitHub bug report with the facts filled in. */
    private Preference addReportProblem(PreferenceScreen screen) {
        SettingsMenuPreference row = new SettingsMenuPreference(fragment.getActivity(), "Report a problem",
                REPORT_SUMMARY, SettingsMenuPreference.Icon.REPORT, preference -> {
                    reportProblem();
                    return true;
                });
        row.setKey(REPORT_PROBLEM_KEY);
        row.setCompact(true);
        row.setTileColor(CategoryTiles.ORANGE);
        screen.addPreference(row);
        return row;
    }

    /** The last row of the home page: the Ko-fi page, under its title alone. */
    private Preference addSupport(PreferenceScreen screen) {
        SettingsMenuPreference row = new SettingsMenuPreference(fragment.getActivity(), "Support",
                "", SettingsMenuPreference.Icon.SUPPORT, preference -> {
                    openWebPage(fragment.getActivity(), SUPPORT_URL);
                    return true;
                });
        row.setKey(SUPPORT_KEY);
        row.setCompact(true);
        row.setTileColor(CategoryTiles.PINK);
        screen.addPreference(row);
        return row;
    }

    void reportProblem() {
        Activity activity = fragment.getActivity();
        if (activity == null) return;
        ProblemReport.Facts facts = ProblemReport.collect(activity, fragment.pages.switchesOnInEnglish(activity));
        openInBrowser(activity, ProblemReport.url(facts));
    }

    /** A web page in the reader's browser, in a task of its own so it never opens inside TikTok's. */
    static Intent webPageIntent(String url) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    static void openWebPage(Context context, String url) {
        if (context == null) return;
        try {
            context.startActivity(webPageIntent(url));
        } catch (ActivityNotFoundException | SecurityException missing) {
            // No browser, or none switched on. Uncaught, Android's exception would close TikTok.
            SettingsActionBanner.showNotice(context, L10n.t(context, "No app on this phone opens web links"));
        }
    }

    /**
     * What Android itself asks to find a browser: a web link with no address on it, which only
     * an app that opens every link answers. An app that claims one site's links doesn't.
     */
    static Intent anyWebPageIntent() {
        return new Intent(Intent.ACTION_VIEW, Uri.fromParts("https", "", null))
                .addCategory(Intent.CATEGORY_BROWSABLE);
    }

    /**
     * A web page in a browser even when an app claims its address. GitHub's app takes a new-issue
     * link into its own composer, which keeps the title and drops every field the bug form is
     * filled through (S25, 2026-10-13), so the report names the browser it goes to: the default
     * one, or the first that answers when none is the default. With no browser found the link is
     * left to open the way any other does.
     */
    static Intent browserPageIntent(Context context, String url) {
        Intent page = webPageIntent(url);
        String browser = browserPackage(context);
        if (browser != null) page.setPackage(browser);
        return page;
    }

    static String browserPackage(Context context) {
        try {
            PackageManager packages = context.getPackageManager();
            Intent anyPage = anyWebPageIntent();
            String chosen = browserNamed(packages.resolveActivity(anyPage, PackageManager.MATCH_DEFAULT_ONLY));
            if (chosen != null) return chosen;
            for (ResolveInfo candidate : packages.queryIntentActivities(anyPage, PackageManager.MATCH_DEFAULT_ONLY)) {
                String name = browserNamed(candidate);
                if (name != null) return name;
            }
        } catch (RuntimeException unreadable) {
            // The plain link still opens somewhere.
        }
        return null;
    }

    /** The package that answered, unless it's Android's own chooser standing in for several. */
    private static String browserNamed(ResolveInfo answer) {
        if (answer == null || answer.activityInfo == null) return null;
        String name = answer.activityInfo.packageName;
        return name == null || "android".equals(name) ? null : name;
    }

    static void openInBrowser(Context context, String url) {
        if (context == null) return;
        try {
            context.startActivity(browserPageIntent(context, url));
        } catch (ActivityNotFoundException | SecurityException refused) {
            // The browser that answered a moment ago is gone or switched off.
            openWebPage(context, url);
        }
    }

    /** A category's row on the main page: its tile and name, opening its page. */
    private SettingsMenuPreference addMenu(PreferenceScreen screen, Section section) {
        String description = L10n.t(fragment.getActivity(), section.description);
        if (description.endsWith(".")) {
            description = description.substring(0, description.length() - 1);
        }
        SettingsMenuPreference row = new SettingsMenuPreference(
                fragment.getActivity(),
                section.title,
                description,
                section.icon,
                preference -> {
                    fragment.selectSection(section);
                    return true;
                }
        );
        row.setKey(sectionKey(section));
        row.setCompact(true);
        row.setExpandable(true);
        row.setOpensPage(true);
        row.setTileColor(tile(section));
        sectionMenus.put(section, row);
        screen.addPreference(row);
        return row;
    }

    void expandSection(Section section) {
        section = Section.resolve(section == null ? null : section.name());
        if (section == null) return;
        SettingsMenuPreference menu = sectionMenus.get(section);
        if (menu == null) return;
        if (builtSections.add(section)) {
            if (section == Section.SYSTEM_MAINTENANCE) {
                Preference existingPause = menu.findPreference(app.morphe.extension.shared.settings.BaseSettings.PAUSED.key);
                if (existingPause != null) menu.removePreference(existingPause);
            }
            Context context = fragment.getActivity();
            List<SectionQuickJumpPreference.Target> quickTargets = quickJumpTargets(section);
            if (!quickTargets.isEmpty()) {
                SectionQuickJumpPreference jump = new SectionQuickJumpPreference(context, quickTargets,
                        headingKey -> {
                            android.view.View view = fragment.getView();
                            android.widget.ListView list = view == null ? null : view.findViewById(android.R.id.list);
                            if (list != null) SettingsPageList.scrollToPreference(list, headingKey);
                        });
                jump.setOrder(0);
                menu.addPreference(jump);
            }
            PreferenceScreen scratch = fragment.getPreferenceManager().createPreferenceScreen(context);
            PreferenceCategory category = fragment.pages.createCategory(context, scratch, section);
            if (category != null) {
                while (category.getPreferenceCount() > 0) {
                    Preference child = category.getPreference(0);
                    category.removePreference(child);
                    child.setOrder(menu.getPreferenceCount() + 10);
                    menu.addPreference(child);
                }
                scratch.removePreference(category);
            }
            if (section == Section.SYSTEM_MAINTENANCE) {
                SectionHeadingPreference backupHeading = new SectionHeadingPreference(context, "Backup & Restore");
                backupHeading.setKey(SettingsRegistry.SUB_BACKUP);
                backupHeading.setOrder(menu.getPreferenceCount() + 10);
                menu.addPreference(backupHeading);
                PreferenceScreen backupScratch = fragment.getPreferenceManager().createPreferenceScreen(context);
                BackupAndRestorePage.addActions(fragment, backupScratch);
                while (backupScratch.getPreferenceCount() > 0) {
                    Preference child = backupScratch.getPreference(0);
                    backupScratch.removePreference(child);
                    child.setOrder(menu.getPreferenceCount() + 10);
                    menu.addPreference(child);
                }
            }
        }
        // Each time it opens: a row a section adds while it's closed gets its icon too.
        attachTierToggles(section, menu);
        markRows(menu, SettingsIcons.forMenu(section.icon));
        menu.setExpanded(true);
    }

    private void attachTierToggles(Section section, SettingsMenuPreference menu) {
        if (section == Section.APPEARANCE || section == Section.SYSTEM_MAINTENANCE) return;
        String moreKey = tierKey(section, SettingsVisibilityPolicy.Tier.MORE_OPTIONS);
        if (tierToggles.containsKey(moreKey)) return;

        int moreTotal = 0, moreActive = 0;
        int advTotal = 0, advActive = 0;
        int recTotal = 0;
        for (int i = 0; i < menu.getPreferenceCount(); i++) {
            Preference child = menu.getPreference(i);
            String key = child.getKey();
            if (child instanceof SectionHeadingPreference
                    || child instanceof SectionQuickJumpPreference
                    || child instanceof SectionTierTogglePreference
                    || TikTokPreferenceFragment.RESET_PAGE_KEY.equals(key)) {
                continue;
            }
            SettingsVisibilityPolicy.Tier tier = SettingsVisibilityPolicy.tierOf(key);
            rowTiers.put(child, tier);
            boolean active = SettingsVisibilityPolicy.isNonDefault(key);
            if (tier == SettingsVisibilityPolicy.Tier.RECOMMENDED) {
                recTotal++;
            } else if (tier == SettingsVisibilityPolicy.Tier.MORE_OPTIONS) {
                moreTotal++;
                if (active) moreActive++;
            } else if (tier == SettingsVisibilityPolicy.Tier.ADVANCED) {
                advTotal++;
                if (active) advActive++;
            }
        }
        // Only collapse large sections where Recommended already has entries to keep the first screen focused.
        if (recTotal == 0 && (moreTotal + advTotal) <= 10) {
            expandedTiers.add(moreKey);
            expandedTiers.add(tierKey(section, SettingsVisibilityPolicy.Tier.ADVANCED));
            return;
        }
        Context context = fragment.getActivity();
        if (context == null) return;
        if (moreTotal > 0) {
            boolean startExpanded = moreTotal <= 3;
            if (startExpanded) expandedTiers.add(moreKey);
            SectionTierTogglePreference toggle = new SectionTierTogglePreference(
                    context, SettingsVisibilityPolicy.Tier.MORE_OPTIONS, moreTotal, moreActive, startExpanded,
                    () -> {
                        if (!expandedTiers.remove(moreKey)) expandedTiers.add(moreKey);
                        fragment.refreshShownRows();
                    });
            toggle.setOrder(Integer.MAX_VALUE - 30);
            tierToggles.put(moreKey, toggle);
            menu.addPreference(toggle);
        }
        if (advTotal > 0) {
            String advKey = tierKey(section, SettingsVisibilityPolicy.Tier.ADVANCED);
            SectionTierTogglePreference toggle = new SectionTierTogglePreference(
                    context, SettingsVisibilityPolicy.Tier.ADVANCED, advTotal, advActive, false,
                    () -> {
                        if (!expandedTiers.remove(advKey)) expandedTiers.add(advKey);
                        fragment.refreshShownRows();
                    });
            toggle.setOrder(Integer.MAX_VALUE - 20);
            tierToggles.put(advKey, toggle);
            menu.addPreference(toggle);
        }
    }

    void expandTierFor(Section section, String key) {
        if (section == null || key == null) return;
        Section canonical = Section.resolve(section.name());
        if (canonical == null) return;
        SettingsVisibilityPolicy.Tier tier = SettingsVisibilityPolicy.tierOf(key);
        if (tier == SettingsVisibilityPolicy.Tier.MORE_OPTIONS
                || tier == SettingsVisibilityPolicy.Tier.ADVANCED) {
            String tk = tierKey(canonical, tier);
            expandedTiers.add(tk);
            SectionTierTogglePreference toggle = tierToggles.get(tk);
            if (toggle != null) toggle.setExpanded(true);
            fragment.refreshShownRows();
        }
    }

    private static String tierKey(Section section, SettingsVisibilityPolicy.Tier tier) {
        return section.name() + ":" + tier.name();
    }

    private static List<SectionQuickJumpPreference.Target> quickJumpTargets(Section section) {
        List<SectionQuickJumpPreference.Target> targets = new ArrayList<>();
        if (section == Section.NAVIGATION_VIEWING) {
            targets.add(new SectionQuickJumpPreference.Target("Tabs & Navigation", SettingsRegistry.SUB_TABS_NAVIGATION));
            targets.add(new SectionQuickJumpPreference.Target("Viewing Interface", SettingsRegistry.SUB_VIEWING_INTERFACE));
        } else if (section == Section.SOCIAL_INTERACTIONS) {
            targets.add(new SectionQuickJumpPreference.Target("Comments", SettingsRegistry.SUB_COMMENTS));
            targets.add(new SectionQuickJumpPreference.Target("Inbox", SettingsRegistry.SUB_INBOX));
            targets.add(new SectionQuickJumpPreference.Target("Sharing", SettingsRegistry.SUB_SHARING));
        } else if (section == Section.CREATION_FOCUS) {
            targets.add(new SectionQuickJumpPreference.Target("Creation & Posting", SettingsRegistry.SUB_CREATION_POSTING));
            targets.add(new SectionQuickJumpPreference.Target("Screen Time & Focus", SettingsRegistry.SUB_SCREEN_TIME));
        } else if (section == Section.SYSTEM_MAINTENANCE) {
            targets.add(new SectionQuickJumpPreference.Target("App & Device", SettingsRegistry.SUB_APP_DEVICE));
            targets.add(new SectionQuickJumpPreference.Target("Performance", SettingsRegistry.SUB_PERFORMANCE));
            targets.add(new SectionQuickJumpPreference.Target("Diagnostics", SettingsRegistry.SUB_DIAGNOSTICS));
            targets.add(new SectionQuickJumpPreference.Target("Backup & Restore", SettingsRegistry.SUB_BACKUP));
        }
        return targets;
    }

    ArrayList<String> expandedGroups() {
        ArrayList<String> result = new ArrayList<>();
        for (Section section : Section.VISIBLE) {
            SettingsMenuPreference menu = sectionMenus.get(section);
            if (menu != null && menu.isExpanded()) result.add(section.name());
        }
        return result;
    }

    /** Its tile's colour, from the palette every Hush package shares (HushGram's CategoryTiles). */
    private static int tile(Section section) {
        Section canonical = Section.resolve(section.name());
        if (canonical == null) return CategoryTiles.INDIGO;
        switch (canonical) {
            case FEED_FILTER: return CategoryTiles.FILTER;
            case SEARCH_DISCOVERY: return CategoryTiles.DISCOVERY;
            case NAVIGATION_VIEWING: return CategoryTiles.VIEWING;
            case PLAYBACK: return CategoryTiles.PLAYER;
            case DOWNLOADS: return CategoryTiles.DOWNLOAD;
            case SOCIAL_INTERACTIONS: return CategoryTiles.COMMENT;
            case PRIVACY: return CategoryTiles.PRIVACY;
            case PROFILE_ACCOUNT: return CategoryTiles.PROFILE;
            case REGION: return CategoryTiles.CONNECTIVITY;
            case APPEARANCE: return CategoryTiles.COLORS;
            case CREATION_FOCUS: return CategoryTiles.POSTING;
            case SYSTEM_MAINTENANCE: return CategoryTiles.DIAGNOSTICS;
            default: return CategoryTiles.INDIGO;
        }
    }

    static String sectionKey(Section section) {
        return SettingsRegistry.canonicalSectionKey(section);
    }

    void hideSearchControls(PreferenceScreen screen) {
        screen.removePreference(searchEntry);
    }

    void restoreSearchControls(PreferenceScreen screen) {
        screen.addPreference(searchEntry);
    }

    void refreshViewToggles(boolean list) {
        if (categoryGrid != null) categoryGrid.refresh();
    }

    boolean showsRow(Object item, Section page, SettingsListAdapter adapter) {
        // The Region page's check card (#688) has nothing to say while both spoofs are off. Read
        // each time the list changes, so flipping the SIM switch brings it or takes it away.
        if (item instanceof RegionCheckPreference && !RegionCheckPreference.shows()) return false;
        if (item == chipsRow && chipsRow != null) return page != null;
        if (item == categoryGrid && categoryGrid != null) return page == null && gridShown();
        if (page == null) {
            // The grid stands in for the categories' rows and their group names.
            if (!gridShown()) return true;
            return !(item instanceof SettingsMenuPreference && sectionMenus.containsValue(item)
                    || groupLabels.contains(item));
        }
        SettingsMenuPreference menu = sectionMenus.get(page);
        if (item == menu || item == searchEntry) return true;
        if (adapter == null || adapter.menuOf(item) != menu) return false;
        if (item instanceof Preference) {
            SettingsVisibilityPolicy.Tier tier = rowTiers.get(item);
            if (tier == SettingsVisibilityPolicy.Tier.MORE_OPTIONS
                    || tier == SettingsVisibilityPolicy.Tier.ADVANCED) {
                return expandedTiers.contains(tierKey(page, tier));
            }
        }
        return true;
    }
}
