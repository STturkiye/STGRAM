package ni.shikatu.re_extera.settings.newui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import ni.shikatu.re_extera.ui.StgramDrawables;
import ni.shikatu.re_extera.ui.StorageDashboardFragment;
import ni.shikatu.re_extera.ui.RegexFiltersFragment;
import ni.shikatu.re_extera.ui.ShadowbanFragment;
import ni.shikatu.re_extera.utils.DrawableUtils;
import ni.shikatu.re_extera.utils.Res;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EffectsTextView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class SettingsFragmentNew extends BasePreferencesActivityExtended {
    private static final int ICON_SIZE = 28;
    private Drawable additionalIcon;
    private Drawable chatsIcon;
    private Drawable privacyIcon;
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
        DELETED_AND_EDITED_MESSAGES_BTN_ID,
        FILTERS_BTN_ID,
        SHADOWBAN_BTN_ID,
        PRIVACY_CENTER_BTN_ID,
        CONFIRM_SHIELD_BTN_ID,
        VAULT_BTN_ID,
        AUTO_REPLY_BTN_ID,
        BOOKMARKS_BTN_ID,
        PREMIUM_STUDIO_BTN_ID,
        CHATS_TOOLS_BTN_ID,
        CHAT_VISITS_BTN_ID,
        MENTIONS_BTN_ID,
        CHAT_STATS_BTN_ID,
        CUSTOMIZATION_BTN_ID,
        STORAGE_BTN_ID,
        ADDITIONAL_BTN_ID,
        CHANGELOG_BTN_ID;

        public int getId() {
            return ordinal() + 1;
        }
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        int sizeDp = AndroidUtilities.dp(ICON_SIZE);
        this.ghostIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("ghost", R.drawable.ghost)), sizeDp, sizeDp);
        this.deletedIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("menu_hide_gift", R.drawable.menu_hide_gift)), sizeDp, sizeDp);
        this.filtersIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_folders", R.drawable.msg_folders)), sizeDp, sizeDp);
        this.shadowbanIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_block", R.drawable.msg_block)), sizeDp, sizeDp);
        this.chatsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_discussion", R.drawable.msg_discussion)), sizeDp, sizeDp);
        this.privacyIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_secret", R.drawable.msg_secret)), sizeDp, sizeDp);
        this.visitsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_recent", R.drawable.msg_recent)), sizeDp, sizeDp);
        this.mentionsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_mention", R.drawable.msg_mention)), sizeDp, sizeDp);
        this.statsIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_stats", R.drawable.msg_stats)), sizeDp, sizeDp);
        this.customizationIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_theme", R.drawable.msg_theme)), sizeDp, sizeDp);
        this.additionalIcon = DrawableUtils.resize(context.getResources(), ContextCompat.getDrawable(context, Res.drawable("msg_archive", R.drawable.msg_archive)), sizeDp, sizeDp);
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
                "Hayalet Modu (Çevrimiçi / Okundu / Yazıyor / Hikaye)",
                "Casus (Silinen & Düzenlenen Mesajlar, Tek Seferlik Medya)",
                "Gizlilik & Güvenlik Merkezi (Puan Halkası, Yayıncı Modu, Oto-Sessize Al)",
                "Onay Kalkanı (Sticker / GIF / Arama Öncesi Onay)",
                "Sohbet Kilidi / Kasa (SHA-256 Yerel PIN)",
                "Otomatik Yanıtlayıcı (Meşgul Modu)",
                "Mesaj Yer İmleri (Kaydedilen Önemli Mesajlar)",
                "Yerel Premium Stüdyosu (8/16 Hesap, Renk, Emoji Statüsü)",
                "Sohbetler (Çift Dokunma Aksiyonu, Hızlı Cevaplar, Notlar, Klasörler)",
                "Yerel Düzeltme (Profil, Yıldız Bakiyesi, Test Hediyesi)",
                "Kar, Vektör Parçacıklar, Tema Paleti & HD Fotoğraf",
                "Regex Reklam & Spam Filtreleri (Hazır Paketler)",
                "Shadowban (Sessiz Gizleme)",
                "Sohbet Ziyaret Geçmişi",
                "Etiketleyenler (Mention) Geçmişi",
                "Sohbet İstatistikleri ve Spam Analizi",
                "Veri ve Depolama Analizi (Önbellek & DB)",
                "Yedekleme (JSON Ayar & Veritabanı) ve Sistem",
                "TEStgram Sürüm Merkezi (Zaman Çizelgesi)"
        };
        new org.telegram.ui.ActionBar.AlertDialog.Builder(ctx)
                .setTitle("TEStgram Özelliklerinde Hızlı Geçiş")
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        switch (which) {
                            case 0: presentFragment(new GhostFragment()); break;
                            case 1: presentFragment(new DeletedAndEditedMessagesFragment()); break;
                            case 2: presentFragment(new PrivacyCenterFragment()); break;
                            case 3: presentFragment(new ConfirmShieldFragment()); break;
                            case 4: presentFragment(new ChatVaultFragment()); break;
                            case 5: presentFragment(new AutoReplyFragment()); break;
                            case 6: presentFragment(new BookmarksFragment()); break;
                            case 7: presentFragment(new LocalPremiumStudioFragment()); break;
                            case 8: presentFragment(new ChatsToolsFragment()); break;
                            case 9: presentFragment(new ni.shikatu.re_extera.ui.LocalCorrectionFragment()); break;
                            case 10: presentFragment(new CustomizationFragment()); break;
                            case 11: presentFragment(new RegexFiltersFragment()); break;
                            case 12: presentFragment(new ShadowbanFragment()); break;
                            case 13: presentFragment(new ChatVisitHistoryFragment()); break;
                            case 14: presentFragment(new MentionHistoryFragment()); break;
                            case 15: presentFragment(new ChatStatsFragment()); break;
                            case 16: presentFragment(new StorageDashboardFragment()); break;
                            case 17: presentFragment(new AdditionalFragment()); break;
                            case 18: presentFragment(new ChangelogFragment()); break;
                        }
                    }
                })
                .setNegativeButton("Kapat", null)
                .show();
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
                "Hayalet modu, yerel düzenleyici, kasa kilidi, çizimli kar efektleri ve gelişmiş araçlar",
                "v" + org.telegram.messenger.BuildVars.BUILD_VERSION_STRING + " · KALICI İMZA",
                0xFF102A43,
                0xFF243B53
        );
        frameLayout.addView(hero, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return frameLayout;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        items.add(UItemUtils.setTransparent(UItem.asCustom(IDs.HEADER_ID.getId(), createHeaderView()), true));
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
                    ghostOn ? 0xFF2ECC71 : 0xFF7F8C8D,
                    score >= 5 ? 0xFF2ECC71 : (score >= 3 ? 0xFFF39C12 : 0xFF3498DB),
                    0xFF1E88E5
            };
            Runnable[] mClicks = {
                    new Runnable() { @Override public void run() { presentFragment(new GhostFragment()); } },
                    new Runnable() { @Override public void run() { presentFragment(new PrivacyCenterFragment()); } },
                    new Runnable() { @Override public void run() { presentFragment(new BookmarksFragment()); } }
            };
            items.add(UItemUtils.setTransparent(UItem.asCustom(IDs.METRICS_ID.getId(), StgramDrawables.createDashboardMetricsRow(mCtx, mTitles, mVals, mCols, mClicks)), true));
        }
        items.add(UItem.asShadow());
        items.add(UItem.asHeader(Localization.GENERAL));
        items.add(UItem.asButton(IDs.GHOST_MODE_BTN_ID.getId(), this.ghostIcon, Localization.GHOST_MODE));
        items.add(UItem.asButton(IDs.DELETED_AND_EDITED_MESSAGES_BTN_ID.getId(), this.deletedIcon, Localization.SPY));
        items.add(UItem.asButton(IDs.FILTERS_BTN_ID.getId(), this.filtersIcon, Localization.FILTERS));
        items.add(UItem.asButton(IDs.SHADOWBAN_BTN_ID.getId(), this.shadowbanIcon, Localization.SHADOWBAN));
        items.add(UItem.asShadow());
        items.add(UItem.asHeader(Localization.STGRAM_TOOLS));
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
        items.add(UItem.asButton(IDs.PRIVACY_CENTER_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_SHIELD, accent, 24), "Gizlilik & Güvenlik Merkezi"));
        items.add(UItem.asButton(IDs.CONFIRM_SHIELD_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_SPARKLE, accent, 24), "Onay Kalkanı (Sticker / GIF / Arama)"));
        items.add(UItem.asButton(IDs.VAULT_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_LOCK, accent, 24), "Sohbet Kilidi (Kasa)"));
        items.add(UItem.asButton(IDs.AUTO_REPLY_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOLT, accent, 24), "Otomatik Yanıtlayıcı"));
        items.add(UItem.asButton(IDs.BOOKMARKS_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOOKMARK, accent, 24), "Mesaj Yer İmleri"));
        items.add(UItem.asButton(IDs.PREMIUM_STUDIO_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_STAR, accent, 24), "Yerel Premium Stüdyosu (8/16 Hesap)"));
        items.add(UItem.asButton(IDs.CHATS_TOOLS_BTN_ID.getId(), this.chatsIcon, "Sohbetler (Düzeltme ve Araçlar)"));
        items.add(UItem.asButton(IDs.CHAT_VISITS_BTN_ID.getId(), this.visitsIcon, Localization.CHAT_VISIT_HISTORY));
        items.add(UItem.asButton(IDs.MENTIONS_BTN_ID.getId(), this.mentionsIcon, Localization.MENTION_HISTORY));
        items.add(UItem.asButton(IDs.CHAT_STATS_BTN_ID.getId(), this.statsIcon, Localization.CHAT_STATS));
        items.add(UItem.asShadow());
        items.add(UItem.asHeader("Görünüm ve Yedekleme"));
        items.add(UItem.asButton(IDs.CUSTOMIZATION_BTN_ID.getId(), this.customizationIcon, Localization.CUSTOMIZATION));
        items.add(UItem.asButton(IDs.STORAGE_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_BOLT, accent, 24), "Veri ve Depolama Analizi"));
        items.add(UItem.asButton(IDs.ADDITIONAL_BTN_ID.getId(), this.additionalIcon, Localization.OTHER));
        items.add(UItem.asButton(IDs.CHANGELOG_BTN_ID.getId(), StgramDrawables.createIcon(StgramDrawables.ICON_SPARKLE, accent, 24), "TEStgram Sürüm Merkezi"));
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
            case DELETED_AND_EDITED_MESSAGES_BTN_ID:
                presentFragment(new DeletedAndEditedMessagesFragment());
                break;
            case FILTERS_BTN_ID:
                presentFragment(new RegexFiltersFragment());
                break;
            case SHADOWBAN_BTN_ID:
                presentFragment(new ShadowbanFragment());
                break;
            case PRIVACY_CENTER_BTN_ID:
                presentFragment(new PrivacyCenterFragment());
                break;
            case CONFIRM_SHIELD_BTN_ID:
                presentFragment(new ConfirmShieldFragment());
                break;
            case VAULT_BTN_ID:
                presentFragment(new ChatVaultFragment());
                break;
            case AUTO_REPLY_BTN_ID:
                presentFragment(new AutoReplyFragment());
                break;
            case BOOKMARKS_BTN_ID:
                presentFragment(new BookmarksFragment());
                break;
            case PREMIUM_STUDIO_BTN_ID:
                presentFragment(new LocalPremiumStudioFragment());
                break;
            case CHATS_TOOLS_BTN_ID:
                presentFragment(new ChatsToolsFragment());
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
            case CUSTOMIZATION_BTN_ID:
                presentFragment(new CustomizationFragment());
                break;
            case STORAGE_BTN_ID:
                presentFragment(new StorageDashboardFragment());
                break;
            case ADDITIONAL_BTN_ID:
                presentFragment(new AdditionalFragment());
                break;
            case CHANGELOG_BTN_ID:
                presentFragment(new ChangelogFragment());
                break;
            default:
                break;
        }
    }
}
