package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.exteragram.messenger.appicons.ui.AppIconsActivity;
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity;
import java.util.ArrayList;
import java.util.Locale;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.AdditionalFragment;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.settings.newui.CustomizationFragment;
import ni.shikatu.re_extera.settings.newui.DeletedAndEditedMessagesFragment;
import ni.shikatu.re_extera.settings.newui.GhostFragment;
import ni.shikatu.re_extera.utils.QuickCipherHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Kategorili TEStgram Hub Ekrani (5 ana kategoriye ayrilmis duzenli alt merkez).
 * Sifir ham Unicode emoji ve %100 Telegram Theme.key_* uyumludur.
 */
public class CategoryHubFragment extends BasePreferencesActivityExtended {
    public static final int CAT_PRIVACY = 0;
    public static final int CAT_CHATS = 1;
    public static final int CAT_ANALYTICS = 2;
    public static final int CAT_APPEARANCE = 3;
    public static final int CAT_SYSTEM = 4;

    private static final int ID_HERO = 1;

    // CAT_PRIVACY
    private static final int ID_PRIV_GHOST = 101;
    private static final int ID_PRIV_MACROS = 102;
    private static final int ID_PRIV_SPY = 103;
    private static final int ID_PRIV_CENTER = 104;
    private static final int ID_PRIV_VAULT = 105;
    private static final int ID_PRIV_CONFIRM_SHIELD = 106;
    private static final int ID_PRIV_FOCUS = 107;
    private static final int ID_PRIV_SHADOWBAN = 108;
    private static final int ID_PRIV_QUICK_CIPHER = 109;
    private static final int ID_PRIV_AUTOMATION = 110;
    private static final int ID_PRIV_FILE_HASH_EXIF = 111;
    private static final int ID_PRIV_CLIP_AUTOCLEAR = 112;
    private static final int ID_PRIV_URL_GUARD = 113;
    private static final int ID_PRIV_URL_SAFETY_PROMPT = 114;

    // CAT_CHATS
    private static final int ID_CHAT_DELETE_MY_MSGS = 201;
    private static final int ID_CHAT_SHOW_SECONDS = 202;
    private static final int ID_CHAT_FWD_NO_QUOTE = 203;
    private static final int ID_CHAT_TRIM_OUTGOING = 204;
    private static final int ID_CHAT_VOICE_SPEED = 205;
    private static final int ID_CHAT_EDIT_DIFF = 206;
    private static final int ID_CHAT_QUICK_BUTTONS = 207;
    private static final int ID_CHAT_CLEAN_URLS = 208;
    private static final int ID_CHAT_MSG_SIGNATURE = 209;
    private static final int ID_CHAT_UNREAD_HUB = 210;
    private static final int ID_CHAT_CLEANER = 211;
    private static final int ID_CHAT_KEYWORD_ALERTS = 212;
    private static final int ID_CHAT_TOOLS = 213;
    private static final int ID_CHAT_AUTO_REPLY = 214;
    private static final int ID_CHAT_QUICK_REPLIES = 215;
    private static final int ID_CHAT_BOOKMARKS = 216;
    private static final int ID_CHAT_NOTES = 217;
    private static final int ID_CHAT_REGEX_FILTERS = 218;
    private static final int ID_CHAT_ROUTINES = 219;
    private static final int ID_CHAT_SEARCH_TEMPLATES = 220;
    private static final int ID_CHAT_MSG_TEMPLATES = 221;

    // CAT_ANALYTICS
    private static final int ID_ANA_VISITS = 301;
    private static final int ID_ANA_MENTIONS = 302;
    private static final int ID_ANA_STATS = 303;
    private static final int ID_ANA_STORAGE = 304;
    private static final int ID_ANA_MEDIA_TOOLS = 305;
    private static final int ID_ANA_NOTIF_HISTORY = 306;
    private static final int ID_ANA_TRACK_VISITS = 310;
    private static final int ID_ANA_TRACK_STATS = 311;
    private static final int ID_ANA_TRACK_MENTIONS = 312;

    // CAT_APPEARANCE
    private static final int ID_APP_CUSTOMIZATION = 401;
    private static final int ID_APP_ICONS = 402;
    private static final int ID_APP_GHOST_TITLE = 403;
    private static final int ID_APP_TOP_MENTIONS = 404;
    private static final int ID_APP_WELCOME_ENABLED = 405;
    private static final int ID_APP_WELCOME_PREVIEW = 406;
    private static final int ID_APP_WINTER_SCENE = 407;
    private static final int ID_APP_GYRO_SNOW = 408;
    private static final int ID_APP_COMPANIONS = 409;
    private static final int ID_APP_SEASON_WEATHER = 410;
    private static final int ID_APP_ARCADE = 411;
    private static final int ID_APP_REDUCE_ANIM = 412;

    // CAT_SYSTEM
    private static final int ID_SYS_PREMIUM_STUDIO = 501;
    private static final int ID_SYS_BACKUP = 502;
    private static final int ID_SYS_DEV_TOOLS = 503;
    private static final int ID_SYS_CHANGELOG = 504;
    private static final int ID_SYS_ABOUT_LICENSE = 505;
    private static final int ID_SYS_HEALTH = 506;
    private static final int ID_SYS_QUICK_TOOLS = 507;

    private static final float[] VOICE_SPEED_VALUES = {1.0f, 1.25f, 1.5f, 1.75f, 2.0f};
    private static final String[] VOICE_SPEED_LABELS = {
            "1.0x (Normal Hız)",
            "1.25x (Akıcı)",
            "1.5x (Hızlı)",
            "1.75x (Çok Hızlı)",
            "2.0x (Maksimum)"
    };

    private int category = CAT_PRIVACY;

    public CategoryHubFragment() {
        this.category = CAT_PRIVACY;
    }

    public CategoryHubFragment(int category) {
        this.category = sanitizeCategory(category);
        Bundle b = new Bundle();
        b.putInt("category", this.category);
        this.arguments = b;
    }

    public static CategoryHubFragment newInstance(int category) {
        return new CategoryHubFragment(category);
    }

    public static int categoryForItemId(int itemId) {
        if (itemId >= 200 && itemId < 300) {
            return CAT_CHATS;
        }
        if (itemId >= 300 && itemId < 400) {
            return CAT_ANALYTICS;
        }
        if (itemId >= 400 && itemId < 500) {
            return CAT_APPEARANCE;
        }
        if (itemId >= 500 && itemId < 600) {
            return CAT_SYSTEM;
        }
        return CAT_PRIVACY;
    }

    @Override
    public void prepareForItemId(int itemId) {
        this.category = categoryForItemId(itemId);
        Bundle b = new Bundle();
        b.putInt("category", this.category);
        this.arguments = b;
    }

    @Override
    public void indexExtraVariantsForSearch(BaseFragment lastFragment) {
        if (this.category != CAT_PRIVACY || lastFragment == null) {
            return;
        }
        Context ctx = lastFragment.getContext();
        for (int cat = CAT_CHATS; cat <= CAT_SYSTEM; cat++) {
            try {
                CategoryHubFragment extra = new CategoryHubFragment(cat);
                extra.setParentFragment(lastFragment);
                if (ctx != null) {
                    extra.createActionBar(ctx);
                }
            } catch (Throwable ignored) {}
        }
    }

    private static int sanitizeCategory(int cat) {
        if (cat < CAT_PRIVACY || cat > CAT_SYSTEM) {
            return CAT_PRIVACY;
        }
        return cat;
    }

    public static String formatVoiceSpeed(float speed) {
        if (Math.abs(speed - Math.round(speed)) < 0.01f) {
            return String.format(Locale.US, "%.1fx", speed);
        }
        return String.format(Locale.US, "%.2fx", speed);
    }

    @Override
    public boolean onFragmentCreate() {
        Bundle args = getArguments();
        if (args != null && args.containsKey("category")) {
            this.category = sanitizeCategory(args.getInt("category", CAT_PRIVACY));
        }
        Localization.updateStrings();
        return super.onFragmentCreate();
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadList();
    }

    @Override
    public String getTitle() {
        switch (this.category) {
            case CAT_CHATS:
                return "Sohbetler ve Mesajlar";
            case CAT_ANALYTICS:
                return "Geçmiş ve Analiz";
            case CAT_APPEARANCE:
                return "Görünüm ve Kişiselleştirme";
            case CAT_SYSTEM:
                return "Hesap, Sistem ve Geliştirici";
            case CAT_PRIVACY:
            default:
                return "Gizlilik ve Güvenlik";
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        switch (this.category) {
            case CAT_CHATS:
                fillChatsCategory(ctx, items);
                break;
            case CAT_ANALYTICS:
                fillAnalyticsCategory(ctx, items);
                break;
            case CAT_APPEARANCE:
                fillAppearanceCategory(ctx, items);
                break;
            case CAT_SYSTEM:
                fillSystemCategory(ctx, items);
                break;
            case CAT_PRIVACY:
            default:
                fillPrivacyCategory(ctx, items);
                break;
        }
    }

    private void fillPrivacyCategory(Context ctx, ArrayList<UItem> items) {
        boolean ghostOn = Settings.getGhostModeEnabledGlobal();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SHIELD,
                    "Gizlilik ve Güvenlik",
                    "Hayalet modu, silinen mesaj koruması, biyometrik kasa ve kaza kalkanları",
                    ghostOn ? "HAYALET AKTİF" : "KORUMA MERKEZİ",
                    0,
                    0
            )).setTransparent(true));
        }
        items.add(UItem.asHeader("Gizlilik ve Koruma Modülleri"));
        items.add(UItem.asButton(ID_PRIV_GHOST, R.drawable.ghost, Localization.GHOST_MODE, ghostOn ? "Aktif" : "Pasif"));
        items.add(UItem.asButton(ID_PRIV_MACROS, R.drawable.msg_settings, "Tek Tıkla Mod ve Makrolar", "4 Profil"));
        items.add(UItem.asButton(ID_PRIV_SPY, R.drawable.menu_hide_gift, Localization.SPY, Settings.getSaveDeletedMessages() ? "Korumada" : "Kapalı"));
        items.add(UItem.asButton(ID_PRIV_CENTER, R.drawable.msg_secret, "Gizlilik ve Güvenlik Merkezi", Settings.getStreamerMode() ? "Yayıncı Açık" : "Kalkanlar"));
        items.add(UItem.asButton(ID_PRIV_VAULT, R.drawable.msg_secret, "Sohbet Kilidi (Kasa)", (Settings.getVaultEnabled() && ChatVaultFragment.hasPin()) ? "Aktif" : "Kapalı"));
        items.add(UItem.asButton(ID_PRIV_CONFIRM_SHIELD, R.drawable.msg_info, "Onay Kalkanı (Sticker / GIF / Arama / Ses)"));
        items.add(UItem.asButton(ID_PRIV_FOCUS, R.drawable.msg_recent, "Odak ve Uyku Zamanlayıcısı", Settings.isFocusOrQuietActive() ? "Aktif" : "Hazır"));
        items.add(UItem.asButton(ID_PRIV_SHADOWBAN, R.drawable.msg_block, Localization.SHADOWBAN));
        items.add(UItem.asButton(ID_PRIV_QUICK_CIPHER, R.drawable.msg_secret, "AES-256-GCM Metin Şifreleyici", "Şifreli Mesaj Oluştur"));
        items.add(UItem.asButton(ID_PRIV_FILE_HASH_EXIF, R.drawable.msg_info, "SHA-256 Doğrulayıcı ve EXIF Temizleyici", "APK / JPEG"));
        items.add(UItem.asButton(ID_PRIV_URL_GUARD, R.drawable.msg_link2, "Şüpheli Bağlantı Güvenlik Analizörü", "Punycode / Taklit"));
        items.add(UItem.asCheck(ID_PRIV_URL_SAFETY_PROMPT, "Şüpheli Bağlantı Açılış Uyarısı (Otomatik)").setChecked(Settings.getUrlSafetyPromptEnabled()));
        items.add(UItem.asCheck(ID_PRIV_CLIP_AUTOCLEAR, "60 sn Otomatik Pano Temizleyici (Hassas Kopyalar)").setChecked(Settings.getClipboardAutoClearEnabled()));
        items.add(UItem.asButton(ID_PRIV_AUTOMATION, R.drawable.msg_speed, "IF-THEN Otomasyon Kuralları", Settings.getAutomationEnabled() ? "Aktif" : "Kapalı"));
        items.add(UItem.asShadow("Tüm gizlilik ve kasa verileri yalnızca cihazınızda yerel olarak işlenir."));
    }

    private void fillChatsCategory(Context ctx, ArrayList<UItem> items) {
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Sohbetler ve Mesajlar",
                    "Toplu kendi mesajlarını silme, işlevsel saat/iletim ayarları ve sohbet araçları",
                    "SOHBET MERKEZİ",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Sohbet Güvenlik ve Toplu İşlem"));
        items.add(UItem.asCheck(ID_CHAT_DELETE_MY_MSGS, "Sohbet 3-Nokta \"Kendi Mesajlarımı Herkesten Sil\"").setChecked(Settings.getDeleteMyMessagesEnabled()));
        items.add(UItem.asShadow("Etkinleştirildiğinde sohbet sağ üst 3-nokta > STGRAM menüsüne kendi mesajlarınızı herkes için toplu silme seçeneği eklenir."));

        items.add(UItem.asHeader("İşlevsel Sohbet Ayarları"));
        items.add(UItem.asCheck(ID_CHAT_SHOW_SECONDS, "Saniyeli Mesaj Saati (HH:mm:ss)").setChecked(Settings.getShowSecondsInTime()));
        items.add(UItem.asCheck(ID_CHAT_FWD_NO_QUOTE, "Alıntısız İlet Varsayılanı").setChecked(Settings.getForwardNoQuoteDefault()));
        items.add(UItem.asCheck(ID_CHAT_TRIM_OUTGOING, "Giden Mesaj Boşluk Temizleyici").setChecked(Settings.getTrimOutgoingMessage()));
        items.add(UItem.asCheck(ID_CHAT_CLEAN_URLS, "Bağlantı İzleyici Temizleyici (utm / fbclid / igsh / si)").setChecked(Settings.getCleanUrlTrackers()));
        items.add(UItem.asButton(ID_CHAT_MSG_SIGNATURE, R.drawable.msg_edit, "Otomatik Mesaj İmzası", Settings.getMsgSignatureEnabled() ? Settings.getMsgSignatureText() : "Kapalı"));
        items.add(UItem.asButton(ID_CHAT_VOICE_SPEED, R.drawable.msg_speed, "Sesli / Video Oynatma Hızı Ön Ayarı", formatVoiceSpeed(Settings.getVoiceSpeedPreset())));
        items.add(UItem.asCheck(ID_CHAT_EDIT_DIFF, "Düzenleme Geçmişi Kelime Farkı (Diff)").setChecked(Settings.getEditWordDiffEnabled()));
        items.add(UItem.asCheck(ID_CHAT_QUICK_BUTTONS, "Sohbet İçi @ Etiket ve > Hızlı Geçiş Butonları").setChecked(Settings.getChatQuickButtonsEnabled()));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Sohbet Araçları"));
        RoutineHubFragment.DueTaskRef dueRef = RoutineHubFragment.findNextDueTask(currentAccount);
        items.add(UItem.asButton(ID_CHAT_ROUTINES, R.drawable.msg_recent, "Çoklu Hesap Günlük Rutinler",
                dueRef != null ? (dueRef.totalDue + " Bekliyor") : "JSON & Kapsül"));
        items.add(UItem.asButton(ID_CHAT_UNREAD_HUB, R.drawable.msg_markread, "Akıllı Okunmamış Merkezi"));
        items.add(UItem.asButton(ID_CHAT_CLEANER, R.drawable.msg_channel, "Sohbet ve Kanal Temizlik Asistanı"));
        items.add(UItem.asButton(ID_CHAT_KEYWORD_ALERTS, R.drawable.msg_search, "Kelime Alarmı ve Avcısı", Settings.getKeywordAlertsEnabled() ? "Aktif" : "Kapalı"));
        items.add(UItem.asButton(ID_CHAT_TOOLS, R.drawable.msg_discussion, "Sohbetler (Yerel Düzenleme ve Çift Dokunma)"));
        items.add(UItem.asButton(ID_CHAT_AUTO_REPLY, R.drawable.menu_quickreply, "Otomatik Yanıtlayıcı", Settings.getAutoReplyEnabled() ? "Aktif" : "Kapalı"));
        items.add(UItem.asButton(ID_CHAT_QUICK_REPLIES, R.drawable.menu_quickreply, "Hızlı Cevaplar", "Şablonlar"));
        items.add(UItem.asButton(ID_CHAT_BOOKMARKS, R.drawable.msg_fave, "Mesaj Yer İmleri"));
        items.add(UItem.asButton(ID_CHAT_NOTES, R.drawable.msg_log, "Özel Sohbet Notları"));
        items.add(UItem.asButton(ID_CHAT_REGEX_FILTERS, R.drawable.msg_folders, Localization.FILTERS));
        items.add(UItem.asButton(ID_CHAT_SEARCH_TEMPLATES, R.drawable.msg_search, "Kayıtlı Arama Şablonları", "APK / PDF / JSON"));
        items.add(UItem.asButton(ID_CHAT_MSG_TEMPLATES, R.drawable.msg_edit, "Hazır Mesaj Şablonları", "{saat} · {tarih} · JSON"));
        items.add(UItem.asShadow());
    }

    private void fillAnalyticsCategory(Context ctx, ArrayList<UItem> items) {
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Geçmiş ve Analiz",
                    "Sohbet ziyaretleri, etiket geçmişi, yazar istatistikleri ve SQLite depolama analizi",
                    "ANALİZ & VERİ",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Geçmiş ve Analiz Ekranları"));
        items.add(UItem.asButton(ID_ANA_VISITS, R.drawable.msg_recent, Localization.CHAT_VISIT_HISTORY, Settings.getTrackChatVisits() ? "Kaydediliyor" : "Kayıt Kapalı"));
        items.add(UItem.asButton(ID_ANA_MENTIONS, R.drawable.msg_mention, Localization.MENTION_HISTORY, Settings.getTrackMentions() ? "Kaydediliyor" : "Kayıt Kapalı"));
        items.add(UItem.asButton(ID_ANA_STATS, R.drawable.msg_stats, Localization.CHAT_STATS, Settings.getTrackChatStats() ? "Kaydediliyor" : "Kayıt Kapalı"));
        items.add(UItem.asButton(ID_ANA_STORAGE, R.drawable.msg_archive, "Veri ve Depolama Analizi", Settings.getAutoPruneDays() == 0 ? "Oto-Temizlik Kapalı" : (Settings.getAutoPruneDays() + " Gün")));
        items.add(UItem.asButton(ID_ANA_MEDIA_TOOLS, R.drawable.msg_photos, "Medya ve Önbellek Stüdyosu", "Klasör Temizliği"));
        items.add(UItem.asButton(ID_ANA_NOTIF_HISTORY, R.drawable.msg_notifications, "Yerel Bildirim Geçmişi", Settings.getNotifHistoryEnabled() ? "Kayıtta" : "Kapalı"));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Hızlı Arka Plan Kayıt Anahtarları"));
        items.add(UItem.asCheck(ID_ANA_TRACK_VISITS, "Sohbet ziyaret geçmişini kaydet (SQLite)").setChecked(Settings.getTrackChatVisits()));
        items.add(UItem.asCheck(ID_ANA_TRACK_STATS, "Sohbet istatistik ve spam analizini kaydet (SQLite)").setChecked(Settings.getTrackChatStats()));
        items.add(UItem.asCheck(ID_ANA_TRACK_MENTIONS, "Etiketleyen mesajları kaydet").setChecked(Settings.getTrackMentions()));
        items.add(UItem.asShadow("Arka plan SQLite yazma yükünü azaltmak için ziyaret ve istatistik kayıtları varsayılan olarak kapalıdır."));
    }

    private void fillAppearanceCategory(Context ctx, ArrayList<UItem> items) {
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_STAR,
                    "Görünüm ve Kişiselleştirme",
                    "120Hz çizimli parçacık stüdyosu, tema paleti, uygulama ikonları ve karşılama ekranı",
                    Settings.getSnowEffectEnabled() ? "120HZ EFEKT AÇIK" : "SADE TEMA",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Tema, Efekt ve İkonlar"));
        items.add(UItem.asButton(ID_APP_COMPANIONS, R.drawable.msg_fave, "Canlı Arkadaş, Gardırop ve Mevsim Stüdyosu",
                Settings.getCompanionMode() == 3 ? "Kapalı" : PonyCompanionData.getProfile(Settings.getActivePonyId()).name));
        items.add(UItem.asButton(ID_APP_ARCADE, R.drawable.msg_fave, "Mini Oyunlar ve Günlük Hazine", "4 Oyun"));
        items.add(UItem.asButton(ID_APP_SEASON_WEATHER, R.drawable.msg_theme, "8 Mevsim ve Hava Sahnesi",
                SeasonWeatherEngine.SEASON_NAMES[Settings.getSceneSeason()]));
        items.add(UItem.asButton(ID_APP_CUSTOMIZATION, R.drawable.msg_theme, "Kar, Parçacıklar ve Tema Paleti"));
        items.add(UItem.asCheck(ID_APP_GYRO_SNOW, "Jiroskop, Eğim ve Sallama Etkileşimi").setChecked(Settings.getGyroSnowEnabled()));
        items.add(UItem.asCheck(ID_APP_REDUCE_ANIM, "Tüm Animasyonları Azalt (Erişilebilirlik)").setChecked(Settings.getReduceAnimations()));
        items.add(UItem.asButton(ID_APP_ICONS, R.drawable.msg_photos, "Uygulama İkon Koleksiyonu", "STGRAM & exteraGram"));
        items.add(UItem.asShadow("STGRAM kalkan+uçak ikonları dahil tüm uygulama ikonlarını buradan veya Ayarlar > Görünüm menüsünden değiştirebilirsiniz."));

        items.add(UItem.asHeader("Başlık, Panel ve Karşılama"));
        items.add(UItem.asCheck(ID_APP_GHOST_TITLE, "Başlıkta Çizimli Hayalet İkonu").setChecked(Settings.getShowGhostInTitle()));
        items.add(UItem.asCheck(ID_APP_TOP_MENTIONS, "Üstte Etiketleyenler Paneli").setChecked(Settings.getShowTopMentionsPanel()));
        items.add(UItem.asCheck(ID_APP_WELCOME_ENABLED, "Hesap Girişi Karşılama Ekranı Aktif").setChecked(Settings.getWelcomeEnabled()));
        items.add(UItem.asButton(ID_APP_WELCOME_PREVIEW, R.drawable.msg_info, "Karşılama Ekranını Önizle"));
        items.add(UItem.asShadow("Karşılama ekranı yeni giriş yapılan hesaplarda TEStgram topluluk ve GitHub bağlantılarını bir kez tanıtır."));
    }

    private void fillSystemCategory(Context ctx, ArrayList<UItem> items) {
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_LOCK,
                    "Hesap, Sistem ve Geliştirici",
                    "8/16 hesap stüdyosu, AES-256-GCM şifreli yedekleme, geliştirici müfettişi ve lisans",
                    "SİSTEM & DEV",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Hesap, Yedekleme ve Geliştirici"));
        items.add(UItem.asButton(ID_SYS_PREMIUM_STUDIO, R.drawable.filled_giveaway_premium, "Yerel Premium Stüdyosu (8/16 Hesap)"));
        items.add(UItem.asButton(ID_SYS_BACKUP, R.drawable.msg_archive, "Yedekleme ve Sistem", ".stgram / AES-256"));
        items.add(UItem.asButton(ID_SYS_HEALTH, R.drawable.msg_stats, "Sistem Sağlığı ve Tanılama", "ABI / RAM / DB"));
        items.add(UItem.asButton(ID_SYS_QUICK_TOOLS, R.drawable.msg_speed, "Çevrimdışı Hızlı Araçlar", "6 Mini Araç"));
        items.add(UItem.asButton(ID_SYS_DEV_TOOLS, R.drawable.msg_bot, "Geliştirici ve Mini Araçlar", "DevInspector"));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Sürüm ve Yasal Uyum"));
        items.add(UItem.asButton(ID_SYS_CHANGELOG, R.drawable.msg_info, "TEStgram Sürüm Merkezi"));
        items.add(UItem.asButton(ID_SYS_ABOUT_LICENSE, R.drawable.msg_secret, "Hakkında, Lisans ve Yol Haritası", "GPL-3.0"));
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            // CAT_PRIVACY
            case ID_PRIV_GHOST:
                presentFragment(new GhostFragment());
                break;
            case ID_PRIV_MACROS:
                presentFragment(new QuickMacrosFragment());
                break;
            case ID_PRIV_SPY:
                presentFragment(new DeletedAndEditedMessagesFragment());
                break;
            case ID_PRIV_CENTER:
                presentFragment(new PrivacyCenterFragment());
                break;
            case ID_PRIV_VAULT:
                presentFragment(new ChatVaultFragment());
                break;
            case ID_PRIV_CONFIRM_SHIELD:
                presentFragment(new ConfirmShieldFragment());
                break;
            case ID_PRIV_FOCUS:
                presentFragment(new FocusScheduleFragment());
                break;
            case ID_PRIV_SHADOWBAN:
                presentFragment(new ShadowbanFragment());
                break;
            case ID_PRIV_QUICK_CIPHER:
                QuickCipherHelper.showEncryptSheet(this);
                break;
            case ID_PRIV_FILE_HASH_EXIF:
                presentFragment(new FileHashVerifierFragment());
                break;
            case ID_PRIV_URL_GUARD:
                ni.shikatu.re_extera.utils.UrlSafetyGuard.showInspectorSheet(this);
                break;
            case ID_PRIV_URL_SAFETY_PROMPT:
                Settings.setUrlSafetyPromptEnabled(!Settings.getUrlSafetyPromptEnabled());
                refreshCheckBox(item, position, Settings.getUrlSafetyPromptEnabled(), false);
                break;
            case ID_PRIV_CLIP_AUTOCLEAR:
                Settings.setClipboardAutoClearEnabled(!Settings.getClipboardAutoClearEnabled());
                refreshCheckBox(item, position, Settings.getClipboardAutoClearEnabled(), false);
                break;
            case ID_PRIV_AUTOMATION:
                presentFragment(new AutomationRulesFragment());
                break;

            // CAT_CHATS
            case ID_CHAT_DELETE_MY_MSGS:
                Settings.setDeleteMyMessagesEnabled(!Settings.getDeleteMyMessagesEnabled());
                refreshCheckBox(item, position, Settings.getDeleteMyMessagesEnabled(), false);
                break;
            case ID_CHAT_SHOW_SECONDS:
                Settings.setShowSecondsInTime(!Settings.getShowSecondsInTime());
                refreshCheckBox(item, position, Settings.getShowSecondsInTime(), false);
                break;
            case ID_CHAT_FWD_NO_QUOTE:
                Settings.setForwardNoQuoteDefault(!Settings.getForwardNoQuoteDefault());
                refreshCheckBox(item, position, Settings.getForwardNoQuoteDefault(), false);
                break;
            case ID_CHAT_TRIM_OUTGOING:
                Settings.setTrimOutgoingMessage(!Settings.getTrimOutgoingMessage());
                refreshCheckBox(item, position, Settings.getTrimOutgoingMessage(), false);
                break;
            case ID_CHAT_CLEAN_URLS:
                Settings.setCleanUrlTrackers(!Settings.getCleanUrlTrackers());
                refreshCheckBox(item, position, Settings.getCleanUrlTrackers(), false);
                break;
            case ID_CHAT_MSG_SIGNATURE:
                showMessageSignatureBottomSheet();
                break;
            case ID_CHAT_VOICE_SPEED:
                showVoiceSpeedBottomSheet();
                break;
            case ID_CHAT_EDIT_DIFF:
                Settings.setEditWordDiffEnabled(!Settings.getEditWordDiffEnabled());
                refreshCheckBox(item, position, Settings.getEditWordDiffEnabled(), false);
                break;
            case ID_CHAT_QUICK_BUTTONS:
                Settings.setChatQuickButtonsEnabled(!Settings.getChatQuickButtonsEnabled());
                refreshCheckBox(item, position, Settings.getChatQuickButtonsEnabled(), false);
                break;
            case ID_CHAT_ROUTINES:
                presentFragment(new RoutineHubFragment());
                break;
            case ID_CHAT_UNREAD_HUB:
                presentFragment(new UnreadHubFragment());
                break;
            case ID_CHAT_CLEANER:
                presentFragment(new ChatCleanerFragment());
                break;
            case ID_CHAT_KEYWORD_ALERTS:
                presentFragment(new KeywordAlertsFragment());
                break;
            case ID_CHAT_TOOLS:
                presentFragment(new ChatsToolsFragment());
                break;
            case ID_CHAT_AUTO_REPLY:
                presentFragment(new AutoReplyFragment());
                break;
            case ID_CHAT_QUICK_REPLIES:
                presentFragment(new QuickRepliesFragment());
                break;
            case ID_CHAT_BOOKMARKS:
                presentFragment(new BookmarksFragment());
                break;
            case ID_CHAT_NOTES:
                presentFragment(new ChatNotesFragment());
                break;
            case ID_CHAT_REGEX_FILTERS:
                presentFragment(new RegexFiltersFragment());
                break;
            case ID_CHAT_SEARCH_TEMPLATES:
                presentFragment(new SearchTemplatesFragment());
                break;
            case ID_CHAT_MSG_TEMPLATES:
                presentFragment(new MessageTemplatesFragment());
                break;

            // CAT_ANALYTICS
            case ID_ANA_VISITS:
                presentFragment(new ChatVisitHistoryFragment());
                break;
            case ID_ANA_MENTIONS:
                presentFragment(new MentionHistoryFragment());
                break;
            case ID_ANA_STATS:
                presentFragment(new ChatStatsFragment());
                break;
            case ID_ANA_STORAGE:
                presentFragment(new StorageDashboardFragment());
                break;
            case ID_ANA_MEDIA_TOOLS:
                presentFragment(new MediaToolsFragment());
                break;
            case ID_ANA_NOTIF_HISTORY:
                presentFragment(new NotificationHistoryFragment());
                break;
            case ID_ANA_TRACK_VISITS:
                Settings.setTrackChatVisits(!Settings.getTrackChatVisits());
                reloadList();
                break;
            case ID_ANA_TRACK_STATS:
                Settings.setTrackChatStats(!Settings.getTrackChatStats());
                reloadList();
                break;
            case ID_ANA_TRACK_MENTIONS:
                Settings.setTrackMentions(!Settings.getTrackMentions());
                reloadList();
                break;

            // CAT_APPEARANCE
            case ID_APP_CUSTOMIZATION:
                presentFragment(new CustomizationFragment());
                break;
            case ID_APP_COMPANIONS:
                presentFragment(new CompanionStudioFragment());
                break;
            case ID_APP_ARCADE:
                presentFragment(new CompanionArcadeFragment());
                break;
            case ID_APP_SEASON_WEATHER: {
                Context sCtx = getParentActivity();
                if (sCtx != null) {
                    int[] sIcons = new int[SeasonWeatherEngine.SEASON_NAMES.length];
                    for (int i = 0; i < sIcons.length; i++) sIcons[i] = i == 0 ? R.drawable.msg_clear : R.drawable.msg_theme;
                    BottomSheet.Builder sb = new BottomSheet.Builder(sCtx, false, getResourceProvider());
                    sb.setTitle("8 Mevsim ve Hava Sahnesi", true);
                    sb.setItems(SeasonWeatherEngine.SEASON_NAMES, sIcons, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            Settings.setSceneSeason(which);
                            reloadList();
                        }
                    });
                    showDialog(sb.create());
                }
                break;
            }
            case ID_APP_WINTER_SCENE:
                Settings.setWinterChatSceneEnabled(!Settings.getWinterChatSceneEnabled());
                refreshCheckBox(item, position, Settings.getWinterChatSceneEnabled(), false);
                break;
            case ID_APP_GYRO_SNOW:
                Settings.setGyroSnowEnabled(!Settings.getGyroSnowEnabled());
                refreshCheckBox(item, position, Settings.getGyroSnowEnabled(), false);
                break;
            case ID_APP_REDUCE_ANIM:
                boolean redNext = !Settings.getReduceAnimations();
                Settings.setReduceAnimations(redNext);
                if (redNext) {
                    Settings.setSnowEffectEnabled(false);
                    Settings.setGyroSnowEnabled(false);
                }
                reloadList();
                break;
            case ID_APP_ICONS:
                try {
                    presentFragment(new AppIconsActivity());
                } catch (Throwable fallback) {
                    presentFragment(new AppearancePreferencesActivity());
                }
                break;
            case ID_APP_GHOST_TITLE:
                Settings.setShowGhostInTitle(!Settings.getShowGhostInTitle());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                refreshCheckBox(item, position, Settings.getShowGhostInTitle(), false);
                break;
            case ID_APP_TOP_MENTIONS:
                Settings.setShowTopMentionsPanel(!Settings.getShowTopMentionsPanel());
                refreshCheckBox(item, position, Settings.getShowTopMentionsPanel(), false);
                break;
            case ID_APP_WELCOME_ENABLED:
                Settings.setWelcomeEnabled(!Settings.getWelcomeEnabled());
                refreshCheckBox(item, position, Settings.getWelcomeEnabled(), false);
                break;
            case ID_APP_WELCOME_PREVIEW:
                openWelcomePreview();
                break;

            // CAT_SYSTEM
            case ID_SYS_PREMIUM_STUDIO:
                presentFragment(new LocalPremiumStudioFragment());
                break;
            case ID_SYS_BACKUP:
                presentFragment(new AdditionalFragment());
                break;
            case ID_SYS_HEALTH:
                presentFragment(new SystemHealthFragment());
                break;
            case ID_SYS_QUICK_TOOLS:
                presentFragment(new QuickToolsHubFragment());
                break;
            case ID_SYS_DEV_TOOLS:
                presentFragment(new DevToolsFragment());
                break;
            case ID_SYS_CHANGELOG:
                presentFragment(new ChangelogFragment());
                break;
            case ID_SYS_ABOUT_LICENSE:
                presentFragment(new AboutLicenseRoadmapFragment());
                break;
            default:
                break;
        }
    }

    private void showMessageSignatureBottomSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView title = new TextView(ctx);
        title.setText("Otomatik Mesaj İmzası");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(title, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        TextView sub = new TextView(ctx);
        sub.setText("Etkinleştirildiğinde giden düz metin mesajlarının altına belirlediğin imza otomatik eklenir (/komut ve şifreli mesajlar hariç).");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(sub, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText et = new EditText(ctx);
        et.setText(Settings.getMsgSignatureText());
        et.setHint("Örn: — TEStgram");
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setSingleLine(true);
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView offBtn = new TextView(ctx);
        offBtn.setText("Kapat");
        offBtn.setGravity(Gravity.CENTER);
        offBtn.setTypeface(AndroidUtilities.bold());
        offBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        offBtn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 12, 12));
        offBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Settings.setMsgSignatureEnabled(false);
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
                BulletinFactory.of(CategoryHubFragment.this).createSimpleBulletin(R.drawable.msg_info, "Otomatik mesaj imzası kapatıldı").show();
            }
        });
        row.addView(offBtn, LayoutHelper.createLinear(0, 44, 1f, 0, 0, 6, 0));

        TextView saveBtn = new TextView(ctx);
        saveBtn.setText("Kaydet ve Aç");
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setTypeface(AndroidUtilities.bold());
        saveBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        saveBtn.setBackground(sbg);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String txt = et.getText().toString().trim();
                if (txt.isEmpty()) txt = "— TEStgram";
                Settings.setMsgSignatureText(txt);
                Settings.setMsgSignatureEnabled(true);
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
                BulletinFactory.of(CategoryHubFragment.this).createSimpleBulletin(R.drawable.msg_edit, "İmza aktif: " + txt).show();
            }
        });
        row.addView(saveBtn, LayoutHelper.createLinear(0, 44, 1f, 6, 0, 0, 0));

        root.addView(row, LayoutHelper.createLinear(-1, -2));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private void showVoiceSpeedBottomSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) {
            return;
        }
        int[] icons = {
                R.drawable.msg_speed,
                R.drawable.msg_speed,
                R.drawable.msg_speed,
                R.drawable.msg_speed,
                R.drawable.msg_speed
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Sesli ve Video Oynatma Hızı", true);
        b.setItems(VOICE_SPEED_LABELS, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which < 0 || which >= VOICE_SPEED_VALUES.length) {
                    return;
                }
                float speed = VOICE_SPEED_VALUES[which];
                Settings.setVoiceSpeedPreset(speed);
                try {
                    MediaController.getInstance().setPlaybackSpeed(false, speed);
                } catch (Throwable ignored) {}
                reloadList();
                BulletinFactory.of(CategoryHubFragment.this).createSimpleBulletin(
                        R.drawable.msg_speed,
                        "Sesli ve video oynatma hızı " + formatVoiceSpeed(speed) + " olarak ayarlandı"
                ).show();
            }
        });
        showDialog(b.create());
    }

    private void openWelcomePreview() {
        WelcomeBottomSheet.showNow(this, currentAccount);
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
