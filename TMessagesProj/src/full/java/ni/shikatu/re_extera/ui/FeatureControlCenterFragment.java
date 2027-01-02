package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.UItemUtils;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Tek Yerden Ozellik Yonetim Merkezi (Silinen Mesajlari Kaydet haric tum TEStgram anahtarlari).
 * Sifir ham Unicode emoji ve %100 Telegram Theme.key_* uyumludur.
 */
public class FeatureControlCenterFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;

    // 1. Gizlilik ve Hayalet
    private static final int ID_GHOST_GLOBAL = 101;
    private static final int ID_SAVE_ONE_TIME = 102;
    private static final int ID_BLOCK_SCREENSHOT_NOTICE = 103;
    private static final int ID_REMOVE_FLAG_SECURE = 104;
    private static final int ID_NO_FORWARD = 105;
    private static final int ID_STREAMER_MODE = 106;
    private static final int ID_AUTO_MUTE_UNKNOWN = 107;
    private static final int ID_VAULT = 108;
    private static final int ID_CONFIRM_STICKER = 109;
    private static final int ID_CONFIRM_GIF = 110;
    private static final int ID_CONFIRM_CALL = 111;
    private static final int ID_CONFIRM_VOICE = 112;
    private static final int ID_URL_SAFETY_PROMPT = 113;
    private static final int ID_CLIP_AUTOCLEAR = 114;
    private static final int ID_AUTO_RULES = 115;

    // 2. Sohbetler ve Mesajlar
    private static final int ID_DELETE_MY_MESSAGES = 201;
    private static final int ID_EDIT_WORD_DIFF = 202;
    private static final int ID_DEFAULT_DELETE_ALL = 203;
    private static final int ID_DISABLE_ADS = 204;
    private static final int ID_KEYWORD_ALERTS = 205;
    private static final int ID_AUTO_REPLY = 206;
    private static final int ID_SHOW_SECONDS = 207;
    private static final int ID_FORWARD_NO_QUOTE = 208;
    private static final int ID_TRIM_OUTGOING = 209;
    private static final int ID_SEND_HD_PHOTOS = 210;
    private static final int ID_CHAT_QUICK_BUTTONS = 211;
    private static final int ID_CLEAN_URLS = 212;
    private static final int ID_ROUTINE_OVERLAY = 213;

    // 3. Gorunum ve Karsilama
    private static final int ID_SNOW_EFFECT = 301;
    private static final int ID_GHOST_IN_TITLE = 302;
    private static final int ID_TOP_MENTIONS_PANEL = 303;
    private static final int ID_MSG_DETAILS_MENU = 304;
    private static final int ID_WELCOME_ENABLED = 305;
    private static final int ID_WINTER_SCENE = 306;
    private static final int ID_GYRO_SNOW = 307;
    private static final int ID_COMPANION_SPEECH = 308;
    private static final int ID_REDUCE_ANIM = 309;

    // 4. Gecmis ve Arka Plan Kaydi
    private static final int ID_TRACK_VISITS = 401;
    private static final int ID_TRACK_STATS = 402;
    private static final int ID_TRACK_MENTIONS = 403;
    private static final int ID_WORK_IN_BG = 404;
    private static final int ID_NOTIF_HISTORY = 405;

    // 5. Laboratuvar ve Gelistirici
    private static final int ID_LAB_MODE = 501;
    private static final int ID_DEV_VOIP_HUD = 502;
    private static final int ID_DEV_VOIP_FORCE_RELAY = 503;
    private static final int ID_DEV_SNIFFER = 504;

    private static final int TOTAL_MANAGED_FEATURES = 46;

    public static int getTotalManagedFeatures() {
        return TOTAL_MANAGED_FEATURES;
    }

    public static int countActiveManagedFeatures() {
        int c = 0;
        // 1. Gizlilik ve Hayalet (15)
        if (Settings.getGhostModeEnabledGlobal()) c++;
        if (Settings.getSaveOneTimeMessages()) c++;
        if (Settings.getBlockScreenshotNotice()) c++;
        if (Settings.getRemoveFlagSecure()) c++;
        if (Settings.noForward()) c++;
        if (Settings.getStreamerMode()) c++;
        if (Settings.getAutoMuteUnknown()) c++;
        if (Settings.getVaultEnabled() && ChatVaultFragment.hasPin()) c++;
        if (Settings.getConfirmSendSticker()) c++;
        if (Settings.getConfirmSendGif()) c++;
        if (Settings.getConfirmStartCall()) c++;
        if (Settings.getConfirmVoiceNote()) c++;
        if (Settings.getUrlSafetyPromptEnabled()) c++;
        if (Settings.getClipboardAutoClearEnabled()) c++;
        if (Settings.getAutomationEnabled()) c++;

        // 2. Sohbetler ve Mesajlar (13)
        if (Settings.getDeleteMyMessagesEnabled()) c++;
        if (Settings.getEditWordDiffEnabled()) c++;
        if (Settings.getDefaultDeleteForAll()) c++;
        if (Settings.getDisableAds()) c++;
        if (Settings.getKeywordAlertsEnabled()) c++;
        if (Settings.getAutoReplyEnabled()) c++;
        if (Settings.getShowSecondsInTime()) c++;
        if (Settings.getForwardNoQuoteDefault()) c++;
        if (Settings.getTrimOutgoingMessage()) c++;
        if (Settings.getCleanUrlTrackers()) c++;
        if (SharedConfig.photoHighQualityDefault) c++;
        if (Settings.getChatQuickButtonsEnabled()) c++;
        if (Settings.getRoutineOverlayEnabled()) c++;

        // 3. Gorunum ve Karsilama (9)
        if (Settings.getSnowEffectEnabled()) c++;
        if (Settings.getWinterChatSceneEnabled()) c++;
        if (Settings.getGyroSnowEnabled()) c++;
        if (Settings.getCompanionSpeechBubbles()) c++;
        if (Settings.getShowGhostInTitle()) c++;
        if (Settings.getShowTopMentionsPanel()) c++;
        if (Settings.getShowMessageDetailsInMenu()) c++;
        if (Settings.getWelcomeEnabled()) c++;
        if (Settings.getReduceAnimations()) c++;

        // 4. Gecmis ve Arka Plan Kaydi (5)
        if (Settings.getTrackChatVisits()) c++;
        if (Settings.getTrackChatStats()) c++;
        if (Settings.getTrackMentions()) c++;
        if (Settings.getWorkInBackground()) c++;
        if (Settings.getNotifHistoryEnabled()) c++;

        // 5. Laboratuvar ve Gelistirici (4)
        if (Settings.getLabModeEnabled()) c++;
        if (Settings.getDevVoipHud()) c++;
        if (Settings.getDevVoipForceRelay()) c++;
        if (Settings.getDevSnifferEnabled()) c++;
        return c;
    }

    @Override
    public String getTitle() {
        return "Tüm Özellikleri Yönet";
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadList();
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        int active = countActiveManagedFeatures();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Tüm Özellikleri Aç / Kapa",
                    active + " / " + TOTAL_MANAGED_FEATURES + " özellik aktif · Anlık merkezi kontrol paneli",
                    active + " / " + TOTAL_MANAGED_FEATURES + " AKTİF",
                    0,
                    0
            )).setTransparent(true));
        }
        items.add(UItem.asShadow("Silinen mesaj koruması dışındaki tüm TEStgram özelliklerini buradan tek dokunuşla açıp kapatabilirsiniz."));

        items.add(UItem.asHeader("Gizlilik ve Hayalet"));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_GHOST_GLOBAL, "Hayalet Modu (Global)").setChecked(Settings.getGhostModeEnabledGlobal()), "fccGhostGlobal", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_SAVE_ONE_TIME, "Tek Seferlik ve Süreli Medya Koruması").setChecked(Settings.getSaveOneTimeMessages()), "fccSaveOneTime", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_BLOCK_SCREENSHOT_NOTICE, "Ekran Görüntüsü Bildirimi Engeli").setChecked(Settings.getBlockScreenshotNotice()), "fccBlockScreenshotNotice", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_REMOVE_FLAG_SECURE, "Ekran Görüntüsü Kısıtlamasını (FLAG_SECURE) Kaldır").setChecked(Settings.getRemoveFlagSecure()), "fccRemoveFlagSecure", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_NO_FORWARD, "İletim ve Kopyalama Kısıtlamasını Kaldır").setChecked(Settings.noForward()), "fccNoForward", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_STREAMER_MODE, "Yayıncı Modu (Telefon Numaralarını Maskele)").setChecked(Settings.getStreamerMode()), "fccStreamerMode", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_AUTO_MUTE_UNKNOWN, "Bilinmeyen Yeni Özel Sohbetleri Oto-Sessize Al").setChecked(Settings.getAutoMuteUnknown()), "fccAutoMuteUnknown", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_VAULT, "Sohbet Kilidi / Kasa").setChecked(Settings.getVaultEnabled() && ChatVaultFragment.hasPin()), "fccVault", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CONFIRM_STICKER, "Onay Kalkanı — Çıkartma (Sticker) Onayı").setChecked(Settings.getConfirmSendSticker()), "fccConfirmSticker", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CONFIRM_GIF, "Onay Kalkanı — GIF Gönderim Onayı").setChecked(Settings.getConfirmSendGif()), "fccConfirmGif", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CONFIRM_CALL, "Onay Kalkanı — Arama Başlatma Onayı").setChecked(Settings.getConfirmStartCall()), "fccConfirmCall", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CONFIRM_VOICE, "Onay Kalkanı — Sesli / Yuvarlak Video Not Onayı").setChecked(Settings.getConfirmVoiceNote()), "fccConfirmVoice", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_URL_SAFETY_PROMPT, "Şüpheli Bağlantı Açılış Uyarısı (Otomatik)").setChecked(Settings.getUrlSafetyPromptEnabled()), "fccUrlSafetyPrompt", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CLIP_AUTOCLEAR, "60 sn Otomatik Pano Temizleyici (Hassas Kopyalar)").setChecked(Settings.getClipboardAutoClearEnabled()), "fccClipAutoClear", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_AUTO_RULES, "IF-THEN Otomasyon Kuralları").setChecked(Settings.getAutomationEnabled()), "fccAutoRules", this));
        items.add(UItem.asShadow("Kasa kilidini kapatmak veya PIN değiştirmek için güvenlik gereği doğrudan Kasa doğrulama ekranına yönlendirilirsiniz."));

        items.add(UItem.asHeader("Sohbetler ve Mesajlar"));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_DELETE_MY_MESSAGES, "Sohbet 3-Nokta \"Kendi Mesajlarımı Herkesten Sil\"").setChecked(Settings.getDeleteMyMessagesEnabled()), "fccDeleteMyMessages", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_EDIT_WORD_DIFF, "Düzenleme Geçmişi Kelime Farkı (Diff)").setChecked(Settings.getEditWordDiffEnabled()), "fccEditWordDiff", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_DEFAULT_DELETE_ALL, "Mesaj Silmede \"Herkesten Sil\" Varsayılan").setChecked(Settings.getDefaultDeleteForAll()), "fccDefaultDeleteAll", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_DISABLE_ADS, "Sponsorlu Reklamları Kapat").setChecked(Settings.getDisableAds()), "fccDisableAds", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_KEYWORD_ALERTS, "Kelime Alarmı ve Avcısı").setChecked(Settings.getKeywordAlertsEnabled()), "fccKeywordAlerts", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_AUTO_REPLY, "Otomatik Yanıtlayıcı").setChecked(Settings.getAutoReplyEnabled()), "fccAutoReply", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_SHOW_SECONDS, "Saniyeli Mesaj Saati (HH:mm:ss)").setChecked(Settings.getShowSecondsInTime()), "fccShowSeconds", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_FORWARD_NO_QUOTE, "Alıntısız İlet Varsayılanı").setChecked(Settings.getForwardNoQuoteDefault()), "fccForwardNoQuote", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_TRIM_OUTGOING, "Giden Mesaj Boşluk Temizleyici").setChecked(Settings.getTrimOutgoingMessage()), "fccTrimOutgoing", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CLEAN_URLS, "Bağlantı İzleyici Temizleyici (utm / fbclid / igsh)").setChecked(Settings.getCleanUrlTrackers()), "fccCleanUrls", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_SEND_HD_PHOTOS, "Varsayılan HD Fotoğraf Gönderimi").setChecked(SharedConfig.photoHighQualityDefault), "fccSendHdPhotos", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_CHAT_QUICK_BUTTONS, "Sohbet İçi @ Etiket ve > Hızlı Geçiş Butonları").setChecked(Settings.getChatQuickButtonsEnabled()), "fccChatQuickButtons", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_ROUTINE_OVERLAY, "Sohbet İçi Hafif Rutin Kapsülü").setChecked(Settings.getRoutineOverlayEnabled()), "fccRoutineOverlay", this));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Görünüm ve Karşılama"));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_SNOW_EFFECT, "Kar ve Vektör Parçacık Efekti").setChecked(Settings.getSnowEffectEnabled()), "fccSnowEffect", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_WINTER_SCENE, "Kış Sahnesi (Mesaj Üstü Kar ve Canlı Kardan Adam)").setChecked(Settings.getWinterChatSceneEnabled()), "fccWinterScene", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_GYRO_SNOW, "Jiroskop ve Eğim Etkileşimli Kar Yönü").setChecked(Settings.getGyroSnowEnabled()), "fccGyroSnow", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_COMPANION_SPEECH, "Sohbet Arkadaşı Akıllı Konuşma Balonları").setChecked(Settings.getCompanionSpeechBubbles()), "fccCompanionSpeech", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_GHOST_IN_TITLE, "Başlıkta Çizimli Hayalet İkonu").setChecked(Settings.getShowGhostInTitle()), "fccGhostInTitle", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_TOP_MENTIONS_PANEL, "Üstte Etiketleyenler Paneli").setChecked(Settings.getShowTopMentionsPanel()), "fccTopMentionsPanel", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_MSG_DETAILS_MENU, "Mesaj Menüsünde Detaylı Teknik Bilgi").setChecked(Settings.getShowMessageDetailsInMenu()), "fccMsgDetailsMenu", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_WELCOME_ENABLED, "Hesap Girişi Karşılama Ekranı").setChecked(Settings.getWelcomeEnabled()), "fccWelcomeEnabled", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_REDUCE_ANIM, "Tüm Animasyonları Azalt (Erişilebilirlik)").setChecked(Settings.getReduceAnimations()), "fccReduceAnimations", this));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Geçmiş ve Arka Plan Kaydı"));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_TRACK_VISITS, "Sohbet Ziyaret Geçmişi Kaydı (SQLite)").setChecked(Settings.getTrackChatVisits()), "fccTrackVisits", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_TRACK_STATS, "Sohbet İstatistik ve Spam Kaydı (SQLite)").setChecked(Settings.getTrackChatStats()), "fccTrackStats", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_TRACK_MENTIONS, "Etiket Geçmişi Kaydı").setChecked(Settings.getTrackMentions()), "fccTrackMentions", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_WORK_IN_BG, "Arka Planda Çalış").setChecked(Settings.getWorkInBackground()), "fccWorkInBg", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_NOTIF_HISTORY, "Yerel Bildirim Geçmişi (Son 100)").setChecked(Settings.getNotifHistoryEnabled()), "fccNotifHistory", this));
        items.add(UItem.asShadow("Pil ve depolama tasarrufu için ziyaret ve istatistik SQLite kayıtlarını yalnızca ihtiyaç duyduğunuzda açmanız önerilir."));

        items.add(UItem.asHeader("Laboratuvar ve Geliştirici"));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_LAB_MODE, "Laboratuvar / Test Modu").setChecked(Settings.getLabModeEnabled()), "fccLabMode", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_DEV_VOIP_HUD, "VoIP P2P Arama Müfettişi HUD").setChecked(Settings.getDevVoipHud()), "fccDevVoipHud", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_DEV_VOIP_FORCE_RELAY, "Aramalarda P2P Kes / Relay Zorla").setChecked(Settings.getDevVoipForceRelay()), "fccDevVoipRelay", this));
        items.add(UItemUtils.setLinkAlias(UItem.asCheck(ID_DEV_SNIFFER, "Canlı MTProto Paket Koklayıcısı").setChecked(Settings.getDevSnifferEnabled()), "fccDevSniffer", this));
        items.add(UItem.asShadow("Laboratuvar ve geliştirici modülleri yerel arayüz ve ağ tanı testleri içindir."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_GHOST_GLOBAL:
                Settings.setGhostModeEnabledGlobal(!Settings.getGhostModeEnabledGlobal());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reloadList();
                break;
            case ID_SAVE_ONE_TIME:
                Settings.setSaveOneTimeMessages(!Settings.getSaveOneTimeMessages());
                reloadList();
                break;
            case ID_BLOCK_SCREENSHOT_NOTICE:
                Settings.setBlockScreenshotNotice(!Settings.getBlockScreenshotNotice());
                reloadList();
                break;
            case ID_REMOVE_FLAG_SECURE:
                Settings.setRemoveFlagSecure(!Settings.getRemoveFlagSecure());
                reloadList();
                break;
            case ID_NO_FORWARD:
                Settings.setNoForward(!Settings.noForward());
                reloadList();
                break;
            case ID_STREAMER_MODE:
                Settings.setStreamerMode(!Settings.getStreamerMode());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reloadList();
                break;
            case ID_AUTO_MUTE_UNKNOWN:
                Settings.setAutoMuteUnknown(!Settings.getAutoMuteUnknown());
                reloadList();
                break;
            case ID_VAULT:
                if (!ChatVaultFragment.hasPin()) {
                    BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_secret, "Önce Kasa ekranından bir PIN kodu belirleyin").show();
                    presentFragment(new ChatVaultFragment());
                } else if (Settings.getVaultEnabled()) {
                    BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_secret, "Kasa kilidini kapatmak için Kasa ekranından doğrulama yapın").show();
                    presentFragment(new ChatVaultFragment());
                } else {
                    Settings.setVaultEnabled(true);
                    ChatVaultFragment.clearSessionUnlocks();
                    reloadList();
                }
                break;
            case ID_CONFIRM_STICKER:
                Settings.setConfirmSendSticker(!Settings.getConfirmSendSticker());
                reloadList();
                break;
            case ID_CONFIRM_GIF:
                Settings.setConfirmSendGif(!Settings.getConfirmSendGif());
                reloadList();
                break;
            case ID_CONFIRM_CALL:
                Settings.setConfirmStartCall(!Settings.getConfirmStartCall());
                reloadList();
                break;
            case ID_CONFIRM_VOICE:
                Settings.setConfirmVoiceNote(!Settings.getConfirmVoiceNote());
                reloadList();
                break;
            case ID_URL_SAFETY_PROMPT:
                Settings.setUrlSafetyPromptEnabled(!Settings.getUrlSafetyPromptEnabled());
                reloadList();
                break;
            case ID_CLIP_AUTOCLEAR:
                Settings.setClipboardAutoClearEnabled(!Settings.getClipboardAutoClearEnabled());
                reloadList();
                break;
            case ID_AUTO_RULES:
                Settings.setAutomationEnabled(!Settings.getAutomationEnabled());
                reloadList();
                break;
            case ID_ROUTINE_OVERLAY:
                Settings.setRoutineOverlayEnabled(!Settings.getRoutineOverlayEnabled());
                reloadList();
                break;
            case ID_REDUCE_ANIM: {
                boolean redNext = !Settings.getReduceAnimations();
                Settings.setReduceAnimations(redNext);
                if (redNext) {
                    Settings.setSnowEffectEnabled(false);
                    Settings.setGyroSnowEnabled(false);
                }
                reloadList();
                break;
            }
            case ID_NOTIF_HISTORY:
                Settings.setNotifHistoryEnabled(!Settings.getNotifHistoryEnabled());
                reloadList();
                break;
            case ID_DELETE_MY_MESSAGES:
                Settings.setDeleteMyMessagesEnabled(!Settings.getDeleteMyMessagesEnabled());
                reloadList();
                break;
            case ID_EDIT_WORD_DIFF:
                Settings.setEditWordDiffEnabled(!Settings.getEditWordDiffEnabled());
                reloadList();
                break;
            case ID_DEFAULT_DELETE_ALL:
                Settings.setDefaultDeleteForAll(!Settings.getDefaultDeleteForAll());
                reloadList();
                break;
            case ID_DISABLE_ADS:
                Settings.setDisableAds(!Settings.getDisableAds());
                reloadList();
                break;
            case ID_CHAT_QUICK_BUTTONS:
                Settings.setChatQuickButtonsEnabled(!Settings.getChatQuickButtonsEnabled());
                reloadList();
                break;
            case ID_KEYWORD_ALERTS:
                Settings.setKeywordAlertsEnabled(!Settings.getKeywordAlertsEnabled());
                reloadList();
                break;
            case ID_AUTO_REPLY:
                Settings.setAutoReplyEnabled(!Settings.getAutoReplyEnabled());
                reloadList();
                break;
            case ID_SHOW_SECONDS:
                Settings.setShowSecondsInTime(!Settings.getShowSecondsInTime());
                reloadList();
                break;
            case ID_FORWARD_NO_QUOTE:
                Settings.setForwardNoQuoteDefault(!Settings.getForwardNoQuoteDefault());
                reloadList();
                break;
            case ID_TRIM_OUTGOING:
                Settings.setTrimOutgoingMessage(!Settings.getTrimOutgoingMessage());
                reloadList();
                break;
            case ID_CLEAN_URLS:
                Settings.setCleanUrlTrackers(!Settings.getCleanUrlTrackers());
                reloadList();
                break;
            case ID_SEND_HD_PHOTOS: {
                boolean nextHd = !SharedConfig.photoHighQualityDefault;
                SharedConfig.photoHighQualityDefault = nextHd;
                MessagesController.getGlobalMainSettings().edit().putBoolean("photoHighQualityDefault", nextHd).apply();
                reloadList();
                break;
            }
            case ID_SNOW_EFFECT:
                Settings.setSnowEffectEnabled(!Settings.getSnowEffectEnabled());
                reloadList();
                break;
            case ID_WINTER_SCENE:
                Settings.setWinterChatSceneEnabled(!Settings.getWinterChatSceneEnabled());
                reloadList();
                break;
            case ID_GYRO_SNOW:
                Settings.setGyroSnowEnabled(!Settings.getGyroSnowEnabled());
                reloadList();
                break;
            case ID_COMPANION_SPEECH:
                Settings.setCompanionSpeechBubbles(!Settings.getCompanionSpeechBubbles());
                reloadList();
                break;
            case ID_GHOST_IN_TITLE:
                Settings.setShowGhostInTitle(!Settings.getShowGhostInTitle());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reloadList();
                break;
            case ID_TOP_MENTIONS_PANEL:
                Settings.setShowTopMentionsPanel(!Settings.getShowTopMentionsPanel());
                reloadList();
                break;
            case ID_MSG_DETAILS_MENU:
                Settings.setShowMessageDetailsInMenu(!Settings.getShowMessageDetailsInMenu());
                reloadList();
                break;
            case ID_WELCOME_ENABLED:
                Settings.setWelcomeEnabled(!Settings.getWelcomeEnabled());
                reloadList();
                break;
            case ID_TRACK_VISITS:
                Settings.setTrackChatVisits(!Settings.getTrackChatVisits());
                reloadList();
                break;
            case ID_TRACK_STATS:
                Settings.setTrackChatStats(!Settings.getTrackChatStats());
                reloadList();
                break;
            case ID_TRACK_MENTIONS:
                Settings.setTrackMentions(!Settings.getTrackMentions());
                reloadList();
                break;
            case ID_WORK_IN_BG:
                Settings.setWorkInBackground(!Settings.getWorkInBackground());
                reloadList();
                break;
            case ID_LAB_MODE:
                Settings.setLabModeEnabled(!Settings.getLabModeEnabled());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
                reloadList();
                break;
            case ID_DEV_VOIP_HUD:
                Settings.setDevVoipHud(!Settings.getDevVoipHud());
                reloadList();
                break;
            case ID_DEV_VOIP_FORCE_RELAY:
                Settings.setDevVoipForceRelay(!Settings.getDevVoipForceRelay());
                reloadList();
                break;
            case ID_DEV_SNIFFER:
                Settings.setDevSnifferEnabled(!Settings.getDevSnifferEnabled());
                reloadList();
                break;
            default:
                break;
        }
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
