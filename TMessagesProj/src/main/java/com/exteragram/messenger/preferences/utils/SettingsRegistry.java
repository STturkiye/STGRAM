/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences.utils;

import android.text.TextUtils;

import com.exteragram.messenger.ExteraConfig;
import com.exteragram.messenger.ai.ui.activities.AiPreferencesActivity;
import com.exteragram.messenger.feed.ui.FeedChannelsActivity;
import com.exteragram.messenger.plugins.PluginsController;
import com.exteragram.messenger.plugins.ui.PluginsInfoActivity;
import com.exteragram.messenger.pillstack.ui.PillStackPreferencesActivity;
import com.exteragram.messenger.preferences.BasePreferencesActivity;
import com.exteragram.messenger.preferences.GeneralPreferencesActivity;
import com.exteragram.messenger.preferences.MainPreferencesActivity;
import com.exteragram.messenger.preferences.OtherPreferencesActivity;
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity;
import com.exteragram.messenger.preferences.appearance.AppNavigationPreferencesActivity;
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity;
import com.exteragram.messenger.preferences.chats.InlineResultsPreferencesActivity;
import com.exteragram.messenger.preferences.chats.SwipeActionsPreferencesActivity;
import com.exteragram.messenger.utils.text.LocaleUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity.SearchAdapter;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class SettingsRegistry {

    public static final String deeplinkPrefix = "stgramSettings";
    public static final String legacyDeeplinkPrefix = "exteraSettings";
    public static final String deeplinkPluginIdQueryKey = "p";
    public static final String deeplinkSettingQueryKey = "s";
    public static final String SHRUG_MAN = "🤷‍♂️";

    private final ConcurrentHashMap<Integer, Entry> preparedEntries = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Entry> entriesStringAlias = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, String> primaryAliases = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Class<? extends BaseFragment>> pageAliases = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Class<? extends BaseFragment>, String> primaryPageAliases = new ConcurrentHashMap<>();
    private static final java.util.LinkedHashMap<Class<? extends BaseFragment>, Integer> categoriesIcons = new java.util.LinkedHashMap<>();
    private static final ConcurrentHashMap<String, Class<? extends BaseFragment>> staticPageAliases = new ConcurrentHashMap<>();

    static {
        categoriesIcons.put(MainPreferencesActivity.class, R.drawable.extera_outline);
        categoriesIcons.put(GeneralPreferencesActivity.class, R.drawable.msg_media);
        categoriesIcons.put(AppearancePreferencesActivity.class, R.drawable.msg_theme);
        categoriesIcons.put(ChatsPreferencesActivity.class, R.drawable.msg_discussion);
        categoriesIcons.put(PluginsInfoActivity.class, R.drawable.msg_plugins);
        categoriesIcons.put(OtherPreferencesActivity.class, R.drawable.msg_fave);
        categoriesIcons.put(AiPreferencesActivity.class, R.drawable.msg_bot);
        categoriesIcons.put(AppNavigationPreferencesActivity.class, R.drawable.msg_list);
        categoriesIcons.put(PillStackPreferencesActivity.class, R.drawable.outline_header_search);
        categoriesIcons.put(FeedChannelsActivity.class, R.drawable.ic_feed);
        categoriesIcons.put(SwipeActionsPreferencesActivity.class, R.drawable.menu_reply);
        categoriesIcons.put(InlineResultsPreferencesActivity.class, R.drawable.msg_calculator);

        registerOptionalCategory("ni.shikatu.re_extera.settings.newui.SettingsFragmentNew", R.drawable.extera_outline);
        registerOptionalCategory("ni.shikatu.re_extera.ui.FeatureControlCenterFragment", R.drawable.msg_settings);
        registerOptionalCategory("ni.shikatu.re_extera.ui.CategoryHubFragment", R.drawable.msg_folders);
        registerOptionalCategory("ni.shikatu.re_extera.settings.newui.GhostFragment", R.drawable.ghost);
        registerOptionalCategory("ni.shikatu.re_extera.settings.newui.DeletedAndEditedMessagesFragment", R.drawable.menu_hide_gift);
        registerOptionalCategory("ni.shikatu.re_extera.settings.newui.CustomizationFragment", R.drawable.msg_theme);
        registerOptionalCategory("ni.shikatu.re_extera.settings.newui.AdditionalFragment", R.drawable.msg_archive);
        registerOptionalCategory("ni.shikatu.re_extera.ui.PrivacyCenterFragment", R.drawable.msg_secret);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ConfirmShieldFragment", R.drawable.msg_secret);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChatVaultFragment", R.drawable.msg_secret);
        registerOptionalCategory("ni.shikatu.re_extera.ui.AutoReplyFragment", R.drawable.menu_quickreply);
        registerOptionalCategory("ni.shikatu.re_extera.ui.BookmarksFragment", R.drawable.msg_fave);
        registerOptionalCategory("ni.shikatu.re_extera.ui.LocalPremiumStudioFragment", R.drawable.filled_giveaway_premium);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChatsToolsFragment", R.drawable.msg_discussion);
        registerOptionalCategory("ni.shikatu.re_extera.ui.LocalCorrectionFragment", R.drawable.msg_edit);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChatVisitHistoryFragment", R.drawable.msg_recent);
        registerOptionalCategory("ni.shikatu.re_extera.ui.MentionHistoryFragment", R.drawable.msg_mention);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChatStatsFragment", R.drawable.msg_stats);
        registerOptionalCategory("ni.shikatu.re_extera.ui.StorageDashboardFragment", R.drawable.msg_archive);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChangelogFragment", R.drawable.msg_info);
        registerOptionalCategory("ni.shikatu.re_extera.ui.AboutLicenseRoadmapFragment", R.drawable.msg_secret);
        registerOptionalCategory("ni.shikatu.re_extera.ui.RegexFiltersFragment", R.drawable.msg_folders);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ShadowbanFragment", R.drawable.msg_block);
        registerOptionalCategory("ni.shikatu.re_extera.ui.QuickRepliesFragment", R.drawable.menu_quickreply);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChatNotesFragment", R.drawable.msg_log);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ExclusionsFragment", R.drawable.msg_secret);
        registerOptionalCategory("ni.shikatu.re_extera.ui.DevToolsFragment", R.drawable.msg_bot);
        registerOptionalCategory("ni.shikatu.re_extera.dev.MtprotoSnifferFragment", R.drawable.msg_log);
        registerOptionalCategory("ni.shikatu.re_extera.dev.DcBenchmarkFragment", R.drawable.msg_speed);
        registerOptionalCategory("ni.shikatu.re_extera.ui.UnreadHubFragment", R.drawable.msg_discussion);
        registerOptionalCategory("ni.shikatu.re_extera.ui.FocusScheduleFragment", R.drawable.msg_recent);
        registerOptionalCategory("ni.shikatu.re_extera.ui.KeywordAlertsFragment", R.drawable.msg_search);
        registerOptionalCategory("ni.shikatu.re_extera.ui.RoutineHubFragment", R.drawable.msg_recent);
        registerOptionalCategory("ni.shikatu.re_extera.ui.AutomationRulesFragment", R.drawable.msg_speed);
        registerOptionalCategory("ni.shikatu.re_extera.ui.CompanionStudioFragment", R.drawable.msg_fave);
        registerOptionalCategory("ni.shikatu.re_extera.ui.CompanionArcadeFragment", R.drawable.msg_fave);
        registerOptionalCategory("ni.shikatu.re_extera.ui.MediaToolsFragment", R.drawable.msg_photos);
        registerOptionalCategory("ni.shikatu.re_extera.ui.QuickMacrosFragment", R.drawable.msg_speed);
        registerOptionalCategory("ni.shikatu.re_extera.ui.ChatCleanerFragment", R.drawable.msg_channel);
        registerOptionalCategory("ni.shikatu.re_extera.ui.FileHashVerifierFragment", R.drawable.msg_secret);
        registerOptionalCategory("ni.shikatu.re_extera.ui.SearchTemplatesFragment", R.drawable.msg_search);
        registerOptionalCategory("ni.shikatu.re_extera.ui.NotificationHistoryFragment", R.drawable.msg_notifications);
        registerOptionalCategory("ni.shikatu.re_extera.ui.SystemHealthFragment", R.drawable.msg_stats);
        registerOptionalCategory("ni.shikatu.re_extera.ui.QuickToolsHubFragment", R.drawable.msg_speed);
        registerOptionalCategory("ni.shikatu.re_extera.ui.MessageTemplatesFragment", R.drawable.msg_edit);
        registerOptionalCategory("ni.shikatu.re_extera.ui.NetworkDiagnosticsFragment", R.drawable.msg_speed);
    }

    @SuppressWarnings("unchecked")
    private static void registerOptionalCategory(String className, int iconRes) {
        try {
            Class<?> cls = Class.forName(className);
            if (BaseFragment.class.isAssignableFrom(cls)) {
                Class<? extends BaseFragment> fragCls = (Class<? extends BaseFragment>) cls;
                categoriesIcons.put(fragCls, iconRes);
                String simple = fragCls.getSimpleName()
                        .replace("FragmentNew", "Home")
                        .replace("Fragment", "")
                        .replace("Activity", "");
                staticPageAliases.putIfAbsent("page_" + simple, fragCls);
            }
        } catch (Throwable ignored) {}
    }

    public static List<String> newFeatures = List.of(
            // General
            "customSavePath",
            "defaultProfileTab",
            "disableNotificationDelay",

            // Chats
            "Camera-ExtendedSettings-StartWithWideAngle",
            "zoomSlider",
            "widePosts",
            "swipeActions",
            "swipeActionsLoop",
            "swipeActionsReversed",
            "aiFeatures",
            "inlineMathResult",
            "inlineCurrencyRates",
            "inlineUnitConversion",
            "inlineTimeZones",
            "stickerTime",

            // Appearance
            "hideDialogsSearchBar",
            "Appearance-M3Styles-ChatHeader",
            "Appearance-M3Styles-NavigationBar",
            "hideNavigationBarLabels",
            "Appearance-M3Styles-FloatingButton",
            "Appearance-Sections",
            "glassOutlineStyle",
            "glassMessageMenu",
            "pillStackCustom",

            // Feed
            "feedBottomTab",

            // AI
            "aiTemperature",
            "AI-Service-Reasoning"
    );

    private boolean entriesFetched;
    private String entriesLangCode;

    public static SettingsRegistry getInstance() {
        return SingletonHolder.INSTANCE;
    }

    public static boolean isValidForSearch(UItem item) {
        if (item.id == 0 || TextUtils.isEmpty(item.text)) {
            FileLog.e(String.format(
                    "[Extera] UItems with ID 0 or empty text cannot be added as search result. (UItem ID: %s; View type: %s; View: %s; Text: %s; Subtext: %s)",
                    item.id, item.viewType, item.view == null ? null : item.view.getClass().getName(), item.text, TextUtils.concat(item.subtext, item.animatedText)
            ));
            return false;
        }
        return true;
    }

    public static boolean isValidForLinkAliases(UItem item) {
        if (item.id == 0) {
            FileLog.e(String.format(
                    "[Extera] Cannot set link aliases for UItems with ID 0. (UItem ID: %s; View type: %s; View: %s; Text: %s; Subtext: %s)",
                    item.id, item.viewType, item.view == null ? null : item.view.getClass().getName(), item.text, TextUtils.concat(item.subtext, item.animatedText)
            ));
            return false;
        }
        return true;
    }

    public void addSearchEntry(BaseFragment fragment, UItem item) {
        if (!isValidForSearch(item))
            return;

        var entry = Entry.fromUItem(fragment, item);
        var guid = generateGUIDForUItem(fragment.getClass(), item);
        if (!preparedEntries.containsKey(guid))
            FileLog.d("[Extera] Added an entry: " + entry);
        preparedEntries.putIfAbsent(entry.guid, entry);
    }

    public static boolean markAsNewFeature(String alias) {
        if (!newFeatures.contains(alias) || ExteraConfig.getDoNotMarkAsNew().contains(alias)) return false;

        Long timestamp = ExteraConfig.getNewFeaturesShowedAt().get(alias);
        if (timestamp == null || timestamp == 0L) {
            ExteraConfig.getNewFeaturesShowedAt().put(alias, System.currentTimeMillis());
            ExteraConfig.getEditor().putString("newFeaturesShowedAt", ExteraConfig.getGSON().toJson(ExteraConfig.getNewFeaturesShowedAt())).apply();
        } else if (Math.abs(System.currentTimeMillis() - timestamp) > TimeUnit.DAYS.toMillis(1)) {
            ExteraConfig.getNewFeaturesShowedAt().remove(alias);
            ExteraConfig.getEditor().putString("newFeaturesShowedAt", ExteraConfig.getGSON().toJson(ExteraConfig.getNewFeaturesShowedAt()));

            ExteraConfig.getDoNotMarkAsNew().add(alias);
            ExteraConfig.getEditor().putString("doNotMarkAsNew", ExteraConfig.getGSON().toJson(ExteraConfig.getDoNotMarkAsNew())).apply();
            return false;
        }
        return true;
    }

    public void addLinkAliasForOption(String alias, BaseFragment fragment, UItem item) {
        if (!isValidForLinkAliases(item))
            return;

        if (markAsNewFeature(alias) && item.text != null && item.text.length() > 0 && item.text.toString().charAt(item.text.toString().length() - 1) != 'd')
            item.text = LocaleUtils.applyNewSpan(item.text.toString());

        if (entriesStringAlias.containsKey(alias)) {
            FileLog.d("[Extera] Key '" + alias + "' already linked to an entry.");
            return;
        }

        var guid = generateGUIDForUItem(fragment.getClass(), item);
        var entry = preparedEntries.get(guid);
        if (entry == null)
            entry = Entry.fromUItem(fragment, item);

        FileLog.d(String.format("[Extera] Added link alias %s for an entry %s", alias, entry));
        entriesStringAlias.put(alias, entry);
        primaryAliases.putIfAbsent(entry.guid, alias);
    }

    public void handleLink(String alias, String pluginId) {
        FileLog.d("[Extera] Setting link handler called with alias " + alias);
        if (pluginId != null && !TextUtils.isEmpty(pluginId)) {
            PluginsController.openPluginSettings(pluginId, alias);
            return;
        }

        if (alias != null) {
            var staticPage = staticPageAliases.get(alias);
            if (staticPage != null) {
                openActivity(staticPage, null, true);
                return;
            }
        }

        createEntriesIfNeeded();

        if (alias != null) {
            var pageClass = pageAliases.get(alias);
            if (pageClass != null) {
                openActivity(pageClass, null, true);
                return;
            }
        }

        var entry = alias != null ? entriesStringAlias.get(alias) : null;
        if (entry == null) {
            onSettingNotFound();
            return;
        }

        FileLog.d("[Extera] Found entry for alias: " + entry);
        FileLog.d("[Extera] Opening fragment...");
        openActivity(entry.fragmentClass, entry.itemId);
    }

    public void registerPageAlias(String alias, Class<? extends BaseFragment> fragmentClass) {
        if (TextUtils.isEmpty(alias) || fragmentClass == null) return;
        pageAliases.putIfAbsent(alias, fragmentClass);
        primaryPageAliases.putIfAbsent(fragmentClass, alias);
    }

    public String getPageLink(Class<? extends BaseFragment> fragmentClass) {
        if (fragmentClass == null) return null;
        String alias = primaryPageAliases.get(fragmentClass);
        if (alias == null) {
            String simple = fragmentClass.getSimpleName()
                    .replace("FragmentNew", "Home")
                    .replace("Fragment", "")
                    .replace("Activity", "");
            alias = "page_" + simple;
            registerPageAlias(alias, fragmentClass);
        }
        return "https://t.me/" + deeplinkPrefix + "?" + deeplinkSettingQueryKey + "=" + alias;
    }

    public void onSettingNotFound() {
        onSettingNotFound(LaunchActivity.getLastFragment());
    }

    public void onSettingNotFound(BaseFragment fragment) {
        BulletinFactory.of(fragment).createEmojiBulletin(SHRUG_MAN, LocaleController.getString(R.string.NoSuchSetting)).show();
    }

    public String getFirstSettingLink(Class<? extends BaseFragment> fragmentClass, UItem item) {
        var alias = primaryAliases.get(generateGUIDForUItem(fragmentClass, item));
        if (alias == null)
            return null;
        return "https://t.me/" + deeplinkPrefix + "?" + deeplinkSettingQueryKey + "=" + alias;
    }

    public SearchAdapter.SearchResult[] getSearchResults(SearchAdapter searchAdapter) {
        createEntriesIfNeeded();
        return preparedEntries.values().stream()
                .map(e -> e.toSearchResult(searchAdapter))
                .toArray(SearchAdapter.SearchResult[]::new);
    }

    private int getCategoryIcon(Class<? extends BaseFragment> activity) {
        return Objects.requireNonNullElse(categoriesIcons.get(activity), 0);
    }

    private BaseFragment initiateFragment(Class<? extends BaseFragment> fragmentClass) {
        try {
            var lastFragment = LaunchActivity.getLastFragment();
            if (lastFragment == null)
                return null;

            String simple = fragmentClass.getSimpleName()
                    .replace("FragmentNew", "Home")
                    .replace("Fragment", "")
                    .replace("Activity", "");
            registerPageAlias("page_" + simple, fragmentClass);

            var ctor = fragmentClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            var fragment = ctor.newInstance();
            fragment.setParentFragment(lastFragment);
            fragment.createActionBar(lastFragment.getContext());
            if (fragment instanceof BasePreferencesActivity prefs) {
                prefs.indexExtraVariantsForSearch(lastFragment);
            }
            return fragment;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private void openActivity(Class<? extends BaseFragment> fragmentClass, Integer itemId) {
        openActivity(fragmentClass, itemId, true);
    }

    private void openActivity(Class<? extends BaseFragment> fragmentClass, Integer itemId, boolean allowRetry) {
        var lastFragment = LaunchActivity.getLastFragment();
        if (lastFragment == null) {
            if (allowRetry) {
                AndroidUtilities.runOnUIThread(() -> openActivity(fragmentClass, itemId, false), 450L);
            }
            return;
        }

        BaseFragment openFragment;
        try {
            var ctor = fragmentClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            openFragment = ctor.newInstance();
        } catch (Exception e) {
            FileLog.e(e);
            return;
        }

        if (itemId != null && itemId > 0 && openFragment instanceof BasePreferencesActivity prefs) {
            prefs.prepareForItemId(itemId);
        }
        AndroidUtilities.runOnUIThread(() -> lastFragment.presentFragment(openFragment));
        if (itemId != null && itemId > 0 && openFragment instanceof BasePreferencesActivity prefs)
            AndroidUtilities.runOnUIThread(() -> prefs.scrollToItem(itemId));
    }

    public boolean isSearchIndexReady() {
        return entriesFetched && TextUtils.equals(entriesLangCode, getCurrentLangCode());
    }

    private static String getCurrentLangCode() {
        var localeInfo = LocaleController.getInstance().getCurrentLocaleInfo();
        return localeInfo == null ? "" : localeInfo.getKey();
    }

    private void createEntriesIfNeeded() {
        var langCode = getCurrentLangCode();
        if (entriesFetched) {
            if (TextUtils.equals(entriesLangCode, langCode)) return;
            FileLog.d("[Extera] Language changed to " + langCode + ", rebuilding entries...");
            preparedEntries.clear();
        }
        FileLog.d("[Extera] Initialising activities...");
        categoriesIcons.keySet().forEach(this::initiateFragment);
        entriesFetched = true;
        entriesLangCode = langCode;
    }

    private static int generateGUIDForUItem(Class<?> fragmentClass, UItem item) {
        return Objects.hash(fragmentClass.getName(), item.id);
    }

    private record Entry(int guid, int itemId, String title, String subtext, int icon,
                         Class<? extends BaseFragment> fragmentClass) {

        public static Entry fromUItem(BaseFragment fragment, UItem item) {
            var fragmentClass = fragment.getClass();
            var text = item.text == null ? null : String.valueOf(item.text);
            var subtext = (fragment instanceof BasePreferencesActivity p) ? p.getTitle() : null;
            var icon = SettingsRegistry.getInstance().getCategoryIcon(fragmentClass);
            return new Entry(
                    generateGUIDForUItem(fragmentClass, item),
                    item.id, text, subtext, icon, fragmentClass
            );
        }

        public SearchAdapter.SearchResult toSearchResult(SearchAdapter adapter) {
            return adapter.new SearchResult(
                    guid, title, String.valueOf(itemId), subtext, icon,
                    () -> SettingsRegistry.getInstance().openActivity(fragmentClass, itemId)
            );
        }
    }

    private static class SingletonHolder {
        private static final SettingsRegistry INSTANCE = new SettingsRegistry();
    }
}