package ni.shikatu.re_extera.settings.newui;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.FrameLayout;
import androidx.core.content.ContextCompat;
import com.exteragram.messenger.utils.text.LocaleUtils;
import java.util.ArrayList;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.ui.AutoReplyFragment;
import ni.shikatu.re_extera.ui.BookmarksFragment;
import ni.shikatu.re_extera.ui.ChangelogFragment;
import ni.shikatu.re_extera.ui.ChatStatsFragment;
import ni.shikatu.re_extera.ui.ChatVaultFragment;
import ni.shikatu.re_extera.ui.ChatVisitHistoryFragment;
import ni.shikatu.re_extera.ui.ChatsToolsFragment;
import ni.shikatu.re_extera.ui.ConfirmShieldFragment;
import ni.shikatu.re_extera.ui.LocalPremiumStudioFragment;
import ni.shikatu.re_extera.ui.MentionHistoryFragment;
import ni.shikatu.re_extera.ui.PrivacyCenterFragment;
import ni.shikatu.re_extera.ui.RegexFiltersFragment;
import ni.shikatu.re_extera.ui.ShadowbanFragment;
import ni.shikatu.re_extera.ui.StgramDrawables;
import ni.shikatu.re_extera.ui.StorageDashboardFragment;
import ni.shikatu.re_extera.utils.DrawableUtils;
import ni.shikatu.re_extera.utils.Res;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class SettingsFragmentNew extends BasePreferencesActivityExtended {
    private static final int ICON_SIZE = 28;
    private static final String STGRAM_COMMUNITY_URL = "https://t.me/SMETPLHB";
    private Drawable additionalIcon;
    private Drawable chatsIcon;
    private Drawable deletedIcon;
    private Drawable filtersIcon;
    private Drawable ghostIcon;
    private Drawable shadowbanIcon;
    private Drawable customizationIcon;
    private Drawable visitsIcon;
    private Drawable mentionsIcon;
    private Drawable statsIcon;

    public enum IDs {
        HEADER_ID,
        METRICS_ID,
        GHOST_MODE_BTN_ID,
        QUICK_MACROS_BTN_ID,
        DELETED_AND_EDITED_MESSAGES_BTN_ID,
        PRIVACY_CENTER_BTN_ID,
        VAULT_BTN_ID,
        CONFIRM_SHIELD_BTN_ID,
        FOCUS_SCHEDULE_BTN_ID,
        UNREAD_HUB_BTN_ID,
        CHAT_CLEANER_BTN_ID,
        KEYWORD_ALERTS_BTN_ID,
        CHATS_TOOLS_BTN_ID,
        AUTO_REPLY_BTN_ID,
        BOOKMARKS_BTN_ID,
        FILTERS_BTN_ID,
        SHADOWBAN_BTN_ID,
        CHAT_VISITS_BTN_ID,
        MENTIONS_BTN_ID,
        CHAT_STATS_BTN_ID,
        STORAGE_BTN_ID,
        PREMIUM_STUDIO_BTN_ID,
        CUSTOMIZATION_BTN_ID,
        ADDITIONAL_BTN_ID,
        DEV_TOOLS_BTN_ID,
        LINK_COMMUNITY_ID,
        LINK_CHANGELOG_ID,
        LINK_ABOUT_LICENSE_ID,
        LINK_SHARE_PAGE_ID,
        LINK_SOURCE_ID;

        public int getId() {
            return ordinal() + 1;
        }
    }

    private static Drawable loadTintedIcon(Context context, String resName, int fallbackRes, int sizePx, int tintColor) {
        Drawable raw = ContextCompat.getDrawable(context, Res.drawable(resName, fallbackRes));
        Drawable d = DrawableUtils.resize(context.getResources(), raw, sizePx, sizePx);
        if (d != null) {
            d = d.mutate();
            d.setColorFilter(new android.graphics.PorterDuffColorFilter(tintColor, android.graphics.PorterDuff.Mode.MULTIPLY));
        }
        return d;
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        int sizeDp = AndroidUtilities.dp(ICON_SIZE);
        int iconTint = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon);
        this.ghostIcon = loadTintedIcon(context, "ghost", R.drawable.ghost, sizeDp, iconTint);
        this.deletedIcon = loadTintedIcon(context, "menu_hide_gift", R.drawable.menu_hide_gift, sizeDp, iconTint);
        this.filtersIcon = loadTintedIcon(context, "msg_folders", R.drawable.msg_folders, sizeDp, iconTint);
        this.shadowbanIcon = loadTintedIcon(context, "msg_block", R.drawable.msg_block, sizeDp, iconTint);
        this.chatsIcon = loadTintedIcon(context, "msg_discussion", R.drawable.msg_discussion, sizeDp, iconTint);
        this.visitsIcon = loadTintedIcon(context, "msg_recent", R.drawable.msg_recent, sizeDp, iconTint);
        this.mentionsIcon = loadTintedIcon(context, "msg_mention", R.drawable.msg_mention, sizeDp, iconTint);
        this.statsIcon = loadTintedIcon(context, "msg_stats", R.drawable.msg_stats, sizeDp, iconTint);
        this.customizationIcon = loadTintedIcon(context, "msg_theme", R.drawable.msg_theme, sizeDp, iconTint);
        this.additionalIcon = loadTintedIcon(context, "msg_archive", R.drawable.msg_archive, sizeDp, iconTint);
        View v = super.createView(context);
        if (this.actionBar != null) {
            org.telegram.ui.ActionBar.ActionBarMenu menu = this.actionBar.createMenu();
            menu.addItem(901, Res.drawable("msg_search", R.drawable.msg_search));
            this.actionBar.setActionBarMenuOnItemClick(new org.telegram.ui.ActionBar.ActionBar.ActionBarMenuOnItemClick() {
                @Override
                public void onItemClick(int id) {
                    if (id == -1) {
                        finishFragment();
                    } else if (id == 901) {
                        showQuickFeatureSearch();
                    }
                }
            });
        }
        return v;
    }

    private void showQuickFeatureSearch() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final String[] names = {
                "Hayalet Modu",
                "Tek Tıkla Mod ve Makrolar",
                "Casus (Silinen & Tek Seferlik Medya)",
                "Gizlilik & Güvenlik Merkezi",
                "Sohbet Kilidi (Kasa)",
                "Onay Kalkanı (Sticker / GIF / Arama)",
                "Odak ve Uyku Zamanlayıcısı",
                "Akıllı Okunmamış Merkezi",
                "Sohbet ve Kanal Temizlik Asistanı",
                "Kelime Alarmı ve Avcısı",
                "Sohbetler ve Yerel Düzeltme",
                "Yerel Premium Stüdyosu (8/16 Hesap)",
                "Otomatik Yanıtlayıcı",
                "Mesaj Yer İmleri",
                "Kar, Parçacıklar ve Tema Paleti",
                "Regex Reklam & Spam Filtreleri",
                "Shadowban (Sessiz Gizleme)",
                "Sohbet Ziyaret Geçmişi",
                "Etiketleyenler Geçmişi",
                "Sohbet İstatistikleri ve Spam",
                "Veri ve Depolama Analizi",
                "Yedekleme ve Sistem",
                "Geliştirici ve Mini Araçlar",
                "TEStgram Sürüm Merkezi",
                "Hakkında, Lisans ve Yol Haritası"
        };
        final int[] icons = {
                R.drawable.ghost,
                R.drawable.msg_settings,
                R.drawable.menu_hide_gift,
                R.drawable.msg_secret,
                R.drawable.msg_secret,
                R.drawable.msg_info,
                R.drawable.msg_recent,
                R.drawable.msg_discussion,
                R.drawable.msg_channel,
                R.drawable.msg_search,
                R.drawable.msg_discussion,
                R.drawable.filled_giveaway_premium,
                R.drawable.menu_quickreply,
                R.drawable.msg_fave,
                R.drawable.msg_theme,
                R.drawable.msg_folders,
                R.drawable.msg_block,
                R.drawable.msg_recent,
                R.drawable.msg_mention,
                R.drawable.msg_stats,
                R.drawable.msg_archive,
                R.drawable.msg_settings,
                R.drawable.msg_bot,
                R.drawable.msg_info,
                R.drawable.msg_secret
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("TEStgram Hızlı Geçiş", true);
        b.setItems(names, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int which) {
                switch (which) {
                    case 0: presentFragment(new GhostFragment()); break;
                    case 1: presentFragment(new ni.shikatu.re_extera.ui.QuickMacrosFragment()); break;
                    case 2: presentFragment(new DeletedAndEditedMessagesFragment()); break;
                    case 3: presentFragment(new PrivacyCenterFragment()); break;
                    case 4: presentFragment(new ChatVaultFragment()); break;
                    case 5: presentFragment(new ConfirmShieldFragment()); break;
                    case 6: presentFragment(new ni.shikatu.re_extera.ui.FocusScheduleFragment()); break;
                    case 7: presentFragment(new ni.shikatu.re_extera.ui.UnreadHubFragment()); break;
                    case 8: presentFragment(new ni.shikatu.re_extera.ui.ChatCleanerFragment()); break;
                    case 9: presentFragment(new ni.shikatu.re_extera.ui.KeywordAlertsFragment()); break;
                    case 10: presentFragment(new ChatsToolsFragment()); break;
                    case 11: presentFragment(new LocalPremiumStudioFragment()); break;
                    case 12: presentFragment(new AutoReplyFragment()); break;
                    case 13: presentFragment(new BookmarksFragment()); break;
                    case 14: presentFragment(new CustomizationFragment()); break;
                    case 15: presentFragment(new RegexFiltersFragment()); break;
                    case 16: presentFragment(new ShadowbanFragment()); break;
                    case 17: presentFragment(new ChatVisitHistoryFragment()); break;
                    case 18: presentFragment(new MentionHistoryFragment()); break;
                    case 19: presentFragment(new ChatStatsFragment()); break;
                    case 20: presentFragment(new StorageDashboardFragment()); break;
                    case 21: presentFragment(new AdditionalFragment()); break;
                    case 22: presentFragment(new ni.shikatu.re_extera.ui.DevToolsFragment()); break;
                    case 23: presentFragment(new ChangelogFragment()); break;
                    case 24: presentFragment(new ni.shikatu.re_extera.ui.AboutLicenseRoadmapFragment()); break;
                }
            }
        });
        showDialog(b.create());
    }

    @Override
    public String getTitle() {
        return LocaleController.getString(R.string.TEStgramFeatures);
    }

    private FrameLayout createHeaderView() {
        Context context = getContext();
        FrameLayout frameLayout = new FrameLayout(context);
        View hero = StgramDrawables.createHeroBanner(
                context,
                StgramDrawables.ICON_SHIELD,
                LocaleController.getString(R.string.TEStgramFeatures),
                "Herhangi bir ayara uzun basarak exteraGram tarzı doğrudan ayar bağlantısı kopyalayabilirsiniz",
                "v" + BuildVars.BUILD_VERSION_STRING + " · KALICI İMZA",
                0,
                0
        );
        frameLayout.addView(hero, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return frameLayout;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        items.add(UItemUtils.setTransparent(UItem.asCustom(90001, createHeaderView()), true));
        Context mCtx = getParentActivity() != null ? getParentActivity() : getContext();
        if (mCtx != null) {
            boolean ghostOn = ni.shikatu.re_extera.settings.Settings.getGhostModeEnabledGlobal();
            int score = 0;
            if (ghostOn) score++;
            if (ni.shikatu.re_extera.settings.Settings.getBlockScreenshotNotice()) score++;
            if (ni.shikatu.re_extera.settings.Settings.getSaveDeletedMessages()) score++;
            if (ni.shikatu.re_extera.settings.Settings.getSaveOneTimeMessages()) score++;
            if (ni.shikatu.re_extera.settings.Settings.getDisableAds()) score++;
            if (ni.shikatu.re_extera.settings.Settings.noForward()) score++;
            int bmCount = 0;
            try { bmCount = new org.json.JSONArray(ni.shikatu.re_extera.settings.Settings.getBookmarksJson()).length(); } catch (Throwable ignored) {}
            int lockCount = 0;
            try { lockCount = new org.json.JSONArray(ni.shikatu.re_extera.settings.Settings.getVaultLockedChatsJson()).length(); } catch (Throwable ignored) {}
            String[] mTitles = {"Hayalet", "Koruma", "Kasa / Yer İmi"};
            String[] mVals = {ghostOn ? "AKTİF" : "PASİF", score + " / 6", lockCount + " / " + bmCount};
            int[] mCols = {
                    ghostOn ? Theme.getColor(Theme.key_avatar_backgroundGreen) : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText),
                    score >= 5 ? Theme.getColor(Theme.key_avatar_backgroundGreen) : (score >= 3 ? Theme.getColor(Theme.key_avatar_backgroundOrange) : Theme.getColor(Theme.key_featuredStickers_addButton)),
                    Theme.getColor(Theme.key_featuredStickers_addButton)
            };
            Runnable[] mClicks = {
                    new Runnable() { @Override public void run() { presentFragment(new GhostFragment()); } },
                    new Runnable() { @Override public void run() { presentFragment(new PrivacyCenterFragment()); } },
                    new Runnable() { @Override public void run() { presentFragment(new BookmarksFragment()); } }
            };
            items.add(UItemUtils.setTransparent(UItem.asCustom(90002, StgramDrawables.createDashboardMetricsRow(mCtx, mTitles, mVals, mCols, mClicks)), true));
        }

        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon);

        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Gizlilik ve Koruma"));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.GHOST_MODE_BTN_ID.getId(), this.ghostIcon, Localization.GHOST_MODE), "stgramGhost", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.QUICK_MACROS_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOLT, accent, 24), "Tek Tıkla Mod ve Makrolar"), "stgramMacros", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.DELETED_AND_EDITED_MESSAGES_BTN_ID.getId(), this.deletedIcon, Localization.SPY), "stgramSpy", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.PRIVACY_CENTER_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_SHIELD, accent, 24), "Gizlilik ve Güvenlik Merkezi"), "stgramPrivacyCenter", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.VAULT_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_LOCK, accent, 24), "Sohbet Kilidi (Kasa)"), "stgramVault", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.CONFIRM_SHIELD_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_SPARKLE, accent, 24), "Onay Kalkanı (Sticker / GIF / Arama)"), "stgramConfirmShield", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.FOCUS_SCHEDULE_BTN_ID.getId(), R.drawable.msg_recent, "Odak ve Uyku Zamanlayıcısı"), "stgramFocusSchedule", this));

        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Sohbet ve Mesaj Araçları"));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.UNREAD_HUB_BTN_ID.getId(), R.drawable.msg_markread, "Akıllı Okunmamış Merkezi"), "stgramUnreadHub", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.CHAT_CLEANER_BTN_ID.getId(), R.drawable.msg_channel, "Sohbet ve Kanal Temizlik Asistanı"), "stgramChatCleaner", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.KEYWORD_ALERTS_BTN_ID.getId(), R.drawable.msg_search, "Kelime Alarmı ve Avcısı"), "stgramKeywordAlerts", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.CHATS_TOOLS_BTN_ID.getId(), this.chatsIcon, "Sohbetler (Düzeltme ve Araçlar)"), "stgramChatsTools", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.AUTO_REPLY_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOLT, accent, 24), "Otomatik Yanıtlayıcı"), "stgramAutoReply", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.BOOKMARKS_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOOKMARK, accent, 24), "Mesaj Yer İmleri"), "stgramBookmarks", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.FILTERS_BTN_ID.getId(), this.filtersIcon, Localization.FILTERS), "stgramFilters", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.SHADOWBAN_BTN_ID.getId(), this.shadowbanIcon, Localization.SHADOWBAN), "stgramShadowban", this));

        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Geçmiş ve Analiz"));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.CHAT_VISITS_BTN_ID.getId(), this.visitsIcon, Localization.CHAT_VISIT_HISTORY), "stgramChatVisits", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.MENTIONS_BTN_ID.getId(), this.mentionsIcon, Localization.MENTION_HISTORY), "stgramMentions", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.CHAT_STATS_BTN_ID.getId(), this.statsIcon, Localization.CHAT_STATS), "stgramChatStats", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.STORAGE_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOLT, accent, 24), "Veri ve Depolama Analizi"), "stgramStorage", this));

        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Görünüm, Premium ve Sistem"));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.PREMIUM_STUDIO_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_STAR, accent, 24), "Yerel Premium Stüdyosu (8/16 Hesap)"), "stgramPremiumStudio", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.CUSTOMIZATION_BTN_ID.getId(), this.customizationIcon, Localization.CUSTOMIZATION), "stgramCustomization", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.ADDITIONAL_BTN_ID.getId(), this.additionalIcon, Localization.OTHER), "stgramBackup", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.DEV_TOOLS_BTN_ID.getId(), R.drawable.msg_bot, "Geliştirici ve Mini Araçlar"), "stgramDevTools", this));

        items.add(UItem.asShadow());
        items.add(UItem.asHeader(LocaleController.getString(R.string.Links)));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.LINK_COMMUNITY_ID.getId(), R.drawable.msg_groups, "STGRAM Topluluğu", "@SMETPLHB"), "stgramCommunity", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.LINK_CHANGELOG_ID.getId(), R.drawable.msg_info, "TEStgram Sürüm Merkezi", "v" + BuildVars.BUILD_VERSION_STRING), "stgramChangelog", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.LINK_ABOUT_LICENSE_ID.getId(), R.drawable.msg_secret, "Hakkında, Lisans ve Yol Haritası", "GPL-3.0"), "stgramAbout", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.LINK_SHARE_PAGE_ID.getId(), R.drawable.msg_link2, "Bu Sayfanın Bağlantısını Paylaş"), "stgramShareLink", this));
        items.add(UItemUtils.setLinkAlias(UItem.asButton(IDs.LINK_SOURCE_ID.getId(), R.drawable.msg_info, LocaleController.getString(R.string.SourceCode), "exteraGram (GPL-3.0)"), "stgramSourceCode", this));
        items.add(UItem.asShadow(LocaleUtils.fullyFormatText(String.format("%s · **v%s**", Localization.THANKS, Main.VERSION))));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id <= 0 || item.id > IDs.values().length) {
            return;
        }
        switch (IDs.values()[item.id - 1]) {
            case GHOST_MODE_BTN_ID:
                presentFragment(new GhostFragment());
                break;
            case QUICK_MACROS_BTN_ID:
                presentFragment(new ni.shikatu.re_extera.ui.QuickMacrosFragment());
                break;
            case DELETED_AND_EDITED_MESSAGES_BTN_ID:
                presentFragment(new DeletedAndEditedMessagesFragment());
                break;
            case PRIVACY_CENTER_BTN_ID:
                presentFragment(new PrivacyCenterFragment());
                break;
            case VAULT_BTN_ID:
                presentFragment(new ChatVaultFragment());
                break;
            case CONFIRM_SHIELD_BTN_ID:
                presentFragment(new ConfirmShieldFragment());
                break;
            case FOCUS_SCHEDULE_BTN_ID:
                presentFragment(new ni.shikatu.re_extera.ui.FocusScheduleFragment());
                break;
            case UNREAD_HUB_BTN_ID:
                presentFragment(new ni.shikatu.re_extera.ui.UnreadHubFragment());
                break;
            case CHAT_CLEANER_BTN_ID:
                presentFragment(new ni.shikatu.re_extera.ui.ChatCleanerFragment());
                break;
            case KEYWORD_ALERTS_BTN_ID:
                presentFragment(new ni.shikatu.re_extera.ui.KeywordAlertsFragment());
                break;
            case CHATS_TOOLS_BTN_ID:
                presentFragment(new ChatsToolsFragment());
                break;
            case AUTO_REPLY_BTN_ID:
                presentFragment(new AutoReplyFragment());
                break;
            case BOOKMARKS_BTN_ID:
                presentFragment(new BookmarksFragment());
                break;
            case FILTERS_BTN_ID:
                presentFragment(new RegexFiltersFragment());
                break;
            case SHADOWBAN_BTN_ID:
                presentFragment(new ShadowbanFragment());
                break;
            case CHAT_VISITS_BTN_ID:
                presentFragment(new ChatVisitHistoryFragment());
                break;
            case MENTIONS_BTN_ID:
                presentFragment(new MentionHistoryFragment());
                break;
            case CHAT_STATS_BTN_ID:
                presentFragment(new ChatStatsFragment());
                break;
            case STORAGE_BTN_ID:
                presentFragment(new StorageDashboardFragment());
                break;
            case PREMIUM_STUDIO_BTN_ID:
                presentFragment(new LocalPremiumStudioFragment());
                break;
            case CUSTOMIZATION_BTN_ID:
                presentFragment(new CustomizationFragment());
                break;
            case ADDITIONAL_BTN_ID:
                presentFragment(new AdditionalFragment());
                break;
            case DEV_TOOLS_BTN_ID:
                presentFragment(new ni.shikatu.re_extera.ui.DevToolsFragment());
                break;
            case LINK_COMMUNITY_ID:
                Browser.openUrl(getParentActivity(), STGRAM_COMMUNITY_URL);
                break;
            case LINK_CHANGELOG_ID:
                presentFragment(new ChangelogFragment());
                break;
            case LINK_ABOUT_LICENSE_ID:
                presentFragment(new ni.shikatu.re_extera.ui.AboutLicenseRoadmapFragment());
                break;
            case LINK_SHARE_PAGE_ID:
                copyOrSharePageLink();
                break;
            case LINK_SOURCE_ID:
                Browser.openUrl(getParentActivity(), "https://github.com/exteraSquad/exteraGram");
                break;
            default:
                break;
        }
    }
}
