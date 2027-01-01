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
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.ui.AboutLicenseRoadmapFragment;
import ni.shikatu.re_extera.ui.AutoReplyFragment;
import ni.shikatu.re_extera.ui.BookmarksFragment;
import ni.shikatu.re_extera.ui.CategoryHubFragment;
import ni.shikatu.re_extera.ui.ChangelogFragment;
import ni.shikatu.re_extera.ui.ChatCleanerFragment;
import ni.shikatu.re_extera.ui.ChatNotesFragment;
import ni.shikatu.re_extera.ui.ChatStatsFragment;
import ni.shikatu.re_extera.ui.ChatVaultFragment;
import ni.shikatu.re_extera.ui.ChatVisitHistoryFragment;
import ni.shikatu.re_extera.ui.ChatsToolsFragment;
import ni.shikatu.re_extera.ui.ConfirmShieldFragment;
import ni.shikatu.re_extera.ui.DevToolsFragment;
import ni.shikatu.re_extera.ui.FeatureControlCenterFragment;
import ni.shikatu.re_extera.ui.FocusScheduleFragment;
import ni.shikatu.re_extera.ui.KeywordAlertsFragment;
import ni.shikatu.re_extera.ui.LocalPremiumStudioFragment;
import ni.shikatu.re_extera.ui.MentionHistoryFragment;
import ni.shikatu.re_extera.ui.PrivacyCenterFragment;
import ni.shikatu.re_extera.ui.QuickMacrosFragment;
import ni.shikatu.re_extera.ui.QuickRepliesFragment;
import ni.shikatu.re_extera.ui.RegexFiltersFragment;
import ni.shikatu.re_extera.ui.RoutineHubFragment;
import ni.shikatu.re_extera.ui.ShadowbanFragment;
import ni.shikatu.re_extera.ui.StgramDrawables;
import ni.shikatu.re_extera.ui.StorageDashboardFragment;
import ni.shikatu.re_extera.ui.UnreadHubFragment;
import ni.shikatu.re_extera.utils.DrawableUtils;
import ni.shikatu.re_extera.utils.Res;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.json.JSONArray;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class SettingsFragmentNew extends BasePreferencesActivityExtended {
    private static final int ICON_SIZE = 28;
    private static final String STGRAM_COMMUNITY_URL = "https://t.me/stgramua";
    private static final String STGRAM_GITHUB_URL = "https://github.com/STturkiye/STGRAM";
    private static final String EXTERAGRAM_SOURCE_URL = "https://github.com/exteraSquad/exteraGram";

    private Drawable privacyCatIcon;
    private Drawable chatsCatIcon;
    private Drawable analyticsCatIcon;
    private Drawable appearanceCatIcon;
    private Drawable systemCatIcon;

    public enum IDs {
        HEADER_ID,
        METRICS_ID,
        FEATURE_CONTROL_CENTER_BTN_ID,
        QUICK_MACROS_BTN_ID,
        CAT_PRIVACY_BTN_ID,
        CAT_CHATS_BTN_ID,
        CAT_ANALYTICS_BTN_ID,
        CAT_APPEARANCE_BTN_ID,
        CAT_SYSTEM_BTN_ID,
        LINK_COMMUNITY_ID,
        LINK_GITHUB_REPO_ID,
        LINK_CHANGELOG_ID,
        LINK_ABOUT_LICENSE_ID,
        LINK_SHARE_PAGE_ID,
        LINK_SOURCE_ID,
        ROUTINES_BTN_ID;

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
        this.privacyCatIcon = loadTintedIcon(context, "ghost", R.drawable.ghost, sizeDp, iconTint);
        this.chatsCatIcon = loadTintedIcon(context, "msg_discussion", R.drawable.msg_discussion, sizeDp, iconTint);
        this.analyticsCatIcon = loadTintedIcon(context, "msg_stats", R.drawable.msg_stats, sizeDp, iconTint);
        this.appearanceCatIcon = loadTintedIcon(context, "msg_theme", R.drawable.msg_theme, sizeDp, iconTint);
        this.systemCatIcon = loadTintedIcon(context, "msg_archive", R.drawable.msg_archive, sizeDp, iconTint);

        View v = super.createView(context);
        if (this.actionBar != null) {
            ActionBarMenu menu = this.actionBar.createMenu();
            menu.addItem(901, Res.drawable("msg_search", R.drawable.msg_search));
            this.actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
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

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showQuickFeatureSearch() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final String[] names = {
                "Tüm Özellikleri Aç / Kapa (Merkezi Panel)",
                "Tek Tıkla Mod ve Makrolar",
                "Kategori: Gizlilik ve Güvenlik",
                "Kategori: Sohbetler ve Mesajlar",
                "Kategori: Geçmiş ve Analiz",
                "Kategori: Görünüm ve Kişiselleştirme",
                "Kategori: Hesap, Sistem ve Geliştirici",
                "Hayalet Modu",
                "Casus (Silinen & Tek Seferlik Medya)",
                "Gizlilik ve Güvenlik Merkezi",
                "Sohbet Kilidi (Kasa)",
                "Onay Kalkanı (Sticker / GIF / Arama / Ses)",
                "Odak ve Uyku Zamanlayıcısı",
                "Akıllı Okunmamış Merkezi",
                "Sohbet ve Kanal Temizlik Asistanı",
                "Kelime Alarmı ve Avcısı",
                "Sohbetler (Yerel Düzenleme & Çift Dokunma)",
                "Otomatik Yanıtlayıcı",
                "Hızlı Cevaplar ve Şablonlar",
                "Mesaj Yer İmleri",
                "Özel Sohbet Notları",
                "Regex Reklam ve Spam Filtreleri",
                "Shadowban (Sessiz Gizleme)",
                "Sohbet Ziyaret Geçmişi",
                "Etiketleyenler Geçmişi",
                "Sohbet İstatistikleri ve Spam",
                "Veri ve Depolama Analizi",
                "Kar, Parçacıklar ve Tema Paleti",
                "Yerel Premium Stüdyosu (8/16 Hesap)",
                "Yedekleme ve Sistem (.stgram / AES-256)",
                "Geliştirici ve Mini Araçlar (DevInspector)",
                "TEStgram Sürüm Merkezi",
                "Hakkında, Lisans ve Yol Haritası"
        };
        final int[] icons = {
                R.drawable.msg_settings,
                R.drawable.msg_settings,
                R.drawable.ghost,
                R.drawable.msg_discussion,
                R.drawable.msg_stats,
                R.drawable.msg_theme,
                R.drawable.msg_archive,
                R.drawable.ghost,
                R.drawable.menu_hide_gift,
                R.drawable.msg_secret,
                R.drawable.msg_secret,
                R.drawable.msg_info,
                R.drawable.msg_recent,
                R.drawable.msg_markread,
                R.drawable.msg_channel,
                R.drawable.msg_search,
                R.drawable.msg_discussion,
                R.drawable.menu_quickreply,
                R.drawable.menu_quickreply,
                R.drawable.msg_fave,
                R.drawable.msg_log,
                R.drawable.msg_folders,
                R.drawable.msg_block,
                R.drawable.msg_recent,
                R.drawable.msg_mention,
                R.drawable.msg_stats,
                R.drawable.msg_archive,
                R.drawable.msg_theme,
                R.drawable.filled_giveaway_premium,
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
                    case 0: presentFragment(new FeatureControlCenterFragment()); break;
                    case 1: presentFragment(new QuickMacrosFragment()); break;
                    case 2: presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_PRIVACY)); break;
                    case 3: presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_CHATS)); break;
                    case 4: presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_ANALYTICS)); break;
                    case 5: presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_APPEARANCE)); break;
                    case 6: presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_SYSTEM)); break;
                    case 7: presentFragment(new GhostFragment()); break;
                    case 8: presentFragment(new DeletedAndEditedMessagesFragment()); break;
                    case 9: presentFragment(new PrivacyCenterFragment()); break;
                    case 10: presentFragment(new ChatVaultFragment()); break;
                    case 11: presentFragment(new ConfirmShieldFragment()); break;
                    case 12: presentFragment(new FocusScheduleFragment()); break;
                    case 13: presentFragment(new UnreadHubFragment()); break;
                    case 14: presentFragment(new ChatCleanerFragment()); break;
                    case 15: presentFragment(new KeywordAlertsFragment()); break;
                    case 16: presentFragment(new ChatsToolsFragment()); break;
                    case 17: presentFragment(new AutoReplyFragment()); break;
                    case 18: presentFragment(new QuickRepliesFragment()); break;
                    case 19: presentFragment(new BookmarksFragment()); break;
                    case 20: presentFragment(new ChatNotesFragment()); break;
                    case 21: presentFragment(new RegexFiltersFragment()); break;
                    case 22: presentFragment(new ShadowbanFragment()); break;
                    case 23: presentFragment(new ChatVisitHistoryFragment()); break;
                    case 24: presentFragment(new MentionHistoryFragment()); break;
                    case 25: presentFragment(new ChatStatsFragment()); break;
                    case 26: presentFragment(new StorageDashboardFragment()); break;
                    case 27: presentFragment(new CustomizationFragment()); break;
                    case 28: presentFragment(new LocalPremiumStudioFragment()); break;
                    case 29: presentFragment(new AdditionalFragment()); break;
                    case 30: presentFragment(new DevToolsFragment()); break;
                    case 31: presentFragment(new ChangelogFragment()); break;
                    case 32: presentFragment(new AboutLicenseRoadmapFragment()); break;
                }
            }
        });
        showDialog(b.create());
    }

    @Override
    public String getTitle() {
        return LocaleController.getString(R.string.TEStgramFeatures);
    }

    private FrameLayout createHeaderView(Context context) {
        FrameLayout frameLayout = new FrameLayout(context);
        View hero = StgramDrawables.createHeroBanner(
                context,
                StgramDrawables.ICON_SHIELD,
                LocaleController.getString(R.string.TEStgramFeatures),
                "Tüm özellikleri tek panelden yönetin veya kategorilere uzun basarak ayar bağlantısı kopyalayın",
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
        Context mCtx = getParentActivity() != null ? getParentActivity() : getContext();
        if (mCtx != null) {
            items.add(UItemUtils.setTransparent(UItem.asCustom(90001, createHeaderView(mCtx)), true));
        }

        boolean ghostOn = Settings.getGhostModeEnabledGlobal();
        int score = 0;
        if (ghostOn) score++;
        if (Settings.getBlockScreenshotNotice()) score++;
        if (Settings.getSaveDeletedMessages()) score++;
        if (Settings.getSaveOneTimeMessages()) score++;
        if (Settings.getDisableAds()) score++;
        if (Settings.noForward()) score++;

        int bmCount = 0;
        try { bmCount = new JSONArray(Settings.getBookmarksJson()).length(); } catch (Throwable ignored) {}
        int lockCount = 0;
        try { lockCount = new JSONArray(Settings.getVaultLockedChatsJson()).length(); } catch (Throwable ignored) {}

        if (mCtx != null) {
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
        int activeTotal = FeatureControlCenterFragment.countActiveManagedFeatures();
        int managedTotal = FeatureControlCenterFragment.getTotalManagedFeatures();

        int activeTrackers = 0;
        if (Settings.getTrackChatVisits()) activeTrackers++;
        if (Settings.getTrackChatStats()) activeTrackers++;
        if (Settings.getTrackMentions()) activeTrackers++;

        String privacySummary = (ghostOn ? "Hayalet Aktif · " : "Koruma ") + score + "/6";
        String chatsSummary = CategoryHubFragment.formatVoiceSpeed(Settings.getVoiceSpeedPreset())
                + (Settings.getDeleteMyMessagesEnabled() ? " · Toplu Sil" : " · Araçlar");
        String analyticsSummary = activeTrackers + "/3 Kayıt Açık";
        String appearanceSummary = Settings.getSnowEffectEnabled() ? "120Hz Efekt" : "Sade Tema";
        String systemSummary = Settings.getLabModeEnabled() ? "Lab Açık · 8/16" : "8/16 Hesap";

        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Tek Yerden Kontrol"));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(
                        IDs.FEATURE_CONTROL_CENTER_BTN_ID.getId(),
                        R.drawable.msg_settings,
                        "Tüm Özellikleri Aç / Kapa",
                        activeTotal + " / " + managedTotal + " Aktif"
                ),
                "stgramFeatureControl",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(
                        IDs.QUICK_MACROS_BTN_ID.getId(),
                        R.drawable.msg_speed,
                        "Tek Tıkla Mod ve Makrolar",
                        "4 Profil"
                ),
                "stgramMacros",
                this
        ));
        RoutineHubFragment.DueTaskRef nextRoutine = RoutineHubFragment.findNextDueTask(currentAccount);
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(
                        IDs.ROUTINES_BTN_ID.getId(),
                        R.drawable.msg_recent,
                        "Çoklu Hesap Günlük Rutinler",
                        nextRoutine != null ? (nextRoutine.totalDue + " Bekliyor") : "JSON & Kapsül"
                ),
                "stgramRoutines",
                this
        ));

        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Kategoriler"));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.CAT_PRIVACY_BTN_ID.getId(), R.drawable.msg_secret, "Gizlilik ve Güvenlik", privacySummary),
                "stgramCatPrivacy",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.CAT_CHATS_BTN_ID.getId(), R.drawable.msg_discussion, "Sohbetler ve Mesajlar", chatsSummary),
                "stgramCatChats",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.CAT_ANALYTICS_BTN_ID.getId(), R.drawable.msg_stats, "Geçmiş ve Analiz", analyticsSummary),
                "stgramCatAnalytics",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.CAT_APPEARANCE_BTN_ID.getId(), R.drawable.msg_theme, "Görünüm ve Kişiselleştirme", appearanceSummary),
                "stgramCatAppearance",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.CAT_SYSTEM_BTN_ID.getId(), R.drawable.msg_bot, "Hesap, Sistem ve Geliştirici", systemSummary),
                "stgramCatSystem",
                this
        ));

        items.add(UItem.asShadow());
        items.add(UItem.asHeader(LocaleController.getString(R.string.Links)));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.LINK_COMMUNITY_ID.getId(), R.drawable.msg_groups, "STGRAM Duyuru ve Güncellemeler", "@stgramua"),
                "stgramCommunity",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.LINK_GITHUB_REPO_ID.getId(), R.drawable.msg_link2, "GitHub Deposu", "STturkiye/STGRAM"),
                "stgramGithubRepo",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.LINK_CHANGELOG_ID.getId(), R.drawable.msg_info, "TEStgram Sürüm Merkezi", "v" + BuildVars.BUILD_VERSION_STRING),
                "stgramChangelog",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.LINK_ABOUT_LICENSE_ID.getId(), R.drawable.msg_secret, "Hakkında, Lisans ve Yol Haritası", "GPL-3.0"),
                "stgramAbout",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.LINK_SHARE_PAGE_ID.getId(), R.drawable.msg_link2, "Bu Sayfanın Bağlantısını Paylaş"),
                "stgramShareLink",
                this
        ));
        items.add(UItemUtils.setLinkAlias(
                UItem.asButton(IDs.LINK_SOURCE_ID.getId(), R.drawable.msg_info, LocaleController.getString(R.string.SourceCode), "exteraGram (GPL-3.0)"),
                "stgramSourceCode",
                this
        ));
        items.add(UItem.asShadow(LocaleUtils.fullyFormatText(String.format("%s · **v%s**", Localization.THANKS, Main.VERSION))));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id <= 0 || item.id > IDs.values().length) {
            return;
        }
        switch (IDs.values()[item.id - 1]) {
            case FEATURE_CONTROL_CENTER_BTN_ID:
                presentFragment(new FeatureControlCenterFragment());
                break;
            case QUICK_MACROS_BTN_ID:
                presentFragment(new QuickMacrosFragment());
                break;
            case ROUTINES_BTN_ID:
                presentFragment(new RoutineHubFragment());
                break;
            case CAT_PRIVACY_BTN_ID:
                presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_PRIVACY));
                break;
            case CAT_CHATS_BTN_ID:
                presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_CHATS));
                break;
            case CAT_ANALYTICS_BTN_ID:
                presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_ANALYTICS));
                break;
            case CAT_APPEARANCE_BTN_ID:
                presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_APPEARANCE));
                break;
            case CAT_SYSTEM_BTN_ID:
                presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_SYSTEM));
                break;
            case LINK_COMMUNITY_ID:
                Browser.openUrl(getParentActivity(), STGRAM_COMMUNITY_URL);
                break;
            case LINK_GITHUB_REPO_ID:
                Browser.openUrl(getParentActivity(), STGRAM_GITHUB_URL);
                break;
            case LINK_CHANGELOG_ID:
                presentFragment(new ChangelogFragment());
                break;
            case LINK_ABOUT_LICENSE_ID:
                presentFragment(new AboutLicenseRoadmapFragment());
                break;
            case LINK_SHARE_PAGE_ID:
                copyOrSharePageLink();
                break;
            case LINK_SOURCE_ID:
                Browser.openUrl(getParentActivity(), EXTERAGRAM_SOURCE_URL);
                break;
            default:
                break;
        }
    }
}
