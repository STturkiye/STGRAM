package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * TEStgram Gizlilik & Güvenlik Merkezi:
 *  - Live privacy/stealth score
 *  - One-tap "Maksimum Gizlilik" & "Normal Görünür Mod" presets
 *  - Selective local history/test-data cleanup
 *  - Build & persistent signature info
 */
public class PrivacyCenterFragment extends BasePreferencesActivityExtended {
    private static final int ID_SCORE_CARD = 100;
    private static final int ID_MAX_STEALTH = 1;
    private static final int ID_NORMAL_MODE = 2;
    private static final int ID_BLOCK_SS = 3;
    private static final int ID_FLAG_SECURE = 4;
    private static final int ID_NO_FORWARD = 5;
    private static final int ID_DISABLE_ADS = 6;
    private static final int ID_STREAMER_MODE = 10;
    private static final int ID_CONFIRM_SHIELD = 11;
    private static final int ID_AUTO_MUTE_UNKNOWN = 12;
    private static final int ID_CLEAR_VISITS = 7;
    private static final int ID_CLEAR_MENTIONS = 8;
    private static final int ID_CLEAR_LOCAL_TESTS = 9;

    @Override
    public String getTitle() {
        return "Gizlilik & Güvenlik Merkezi";
    }

    private int computeScore() {
        int s = 0;
        if (Settings.getGhostModeEnabledGlobal()) s++;
        if (Settings.getBlockScreenshotNotice()) s++;
        if (Settings.getSaveDeletedMessages()) s++;
        if (Settings.getSaveOneTimeMessages()) s++;
        if (Settings.getDisableAds()) s++;
        if (Settings.noForward()) s++;
        return s;
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        int score = computeScore();
        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_SCORE_CARD, StgramDrawables.createPrivacyScoreCard(ctx, score, 6)).setTransparent(true));
        }
        items.add(UItem.asHeader("Hazır Koruma Profilleri"));
        items.add(UItem.asButton(ID_MAX_STEALTH, R.drawable.msg_secret, "Maksimum Gizlilik (Tam Hayalet)", "Tüm gizlilik korumalarını aç"));
        items.add(UItem.asButton(ID_NORMAL_MODE, R.drawable.msg_openprofile, "Normal Görünür Mod", "Hayalet modunu kapat"));
        items.add(UItem.asShadow("Tek dokunuşla hayalet modu, ekran görüntüsü koruması, reklam engelleme ve tek seferlik medya kaydını toplu ayarlayabilirsiniz."));

        items.add(UItem.asHeader("Hızlı Güvenlik Anahtarları"));
        items.add(UItem.asCheck(ID_BLOCK_SS, "Ekran görüntüsü bildirimini engelle").setChecked(Settings.getBlockScreenshotNotice()));
        items.add(UItem.asCheck(ID_FLAG_SECURE, "Ekran görüntüsü kilidini kaldır (FLAG_SECURE)").setChecked(Settings.getRemoveFlagSecure()));
        items.add(UItem.asCheck(ID_NO_FORWARD, "İletim/kopyalama kısıtlarını kaldır").setChecked(Settings.noForward()));
        items.add(UItem.asCheck(ID_DISABLE_ADS, "Sponsorlu reklamları gizle").setChecked(Settings.getDisableAds()));
        items.add(UItem.asCheck(ID_STREAMER_MODE, "Yayıncı modu (Telefon numarasını maskele)").setChecked(Settings.getStreamerMode()));
        items.add(UItem.asCheck(ID_AUTO_MUTE_UNKNOWN, "Bilinmeyen yeni özel sohbetleri otomatik sessize al").setChecked(Settings.getAutoMuteUnknown()));
        items.add(UItem.asButton(ID_CONFIRM_SHIELD, R.drawable.msg_secret, "Onay Kalkanı (Sticker / GIF / Arama)", "Yanlışlıkla gönderimi engelle"));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Seçici Yerel Temizlik"));
        items.add(UItem.asButton(ID_CLEAR_VISITS, R.drawable.msg_recent, "Sadece Sohbet Ziyaret Geçmişini Temizle"));
        items.add(UItem.asButton(ID_CLEAR_MENTIONS, R.drawable.msg_mention, "Sadece Etiket Geçmişini Temizle"));
        items.add(UItem.asButton(ID_CLEAR_LOCAL_TESTS, R.drawable.msg_delete, "Sadece Yerel Test Verilerini Sıfırla").red());
        items.add(UItem.asShadow("TEStgram v" + BuildVars.BUILD_VERSION_STRING + " · Kalıcı imzalı sürüm (üzerine güncellenebilir) · Telegram sohbetlerinize dokunulmaz."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_MAX_STEALTH:
                Settings.setGhostModeEnabledGlobal(true);
                Settings.setHideOnline(true);
                Settings.setHideTyping(true);
                Settings.setHideReading(true);
                Settings.setNoReadStories(true);
                Settings.setImmediateOffline(true);
                Settings.setBlockScreenshotNotice(true);
                Settings.setSaveDeletedMessages(true);
                Settings.setSaveEditedMessages(true);
                Settings.setSaveOneTimeMessages(true);
                Settings.setDisableAds(true);
                Settings.setNoForward(true);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reload();
                showInfo("Maksimum Gizlilik (6/6) aktif edildi!");
                break;
            case ID_NORMAL_MODE:
                Settings.setGhostModeEnabledGlobal(false);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reload();
                showInfo("Normal görünür moda geçildi.");
                break;
            case ID_BLOCK_SS:
                Settings.setBlockScreenshotNotice(!Settings.getBlockScreenshotNotice());
                reload();
                break;
            case ID_FLAG_SECURE:
                Settings.setRemoveFlagSecure(!Settings.getRemoveFlagSecure());
                reload();
                break;
            case ID_NO_FORWARD:
                Settings.setNoForward(!Settings.noForward());
                reload();
                break;
            case ID_DISABLE_ADS:
                Settings.setDisableAds(!Settings.getDisableAds());
                reload();
                break;
            case ID_STREAMER_MODE:
                Settings.setStreamerMode(!Settings.getStreamerMode());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                reload();
                showInfo(Settings.getStreamerMode() ? "Yayıncı modu açıldı: telefon numaraları maskeleniyor." : "Yayıncı modu kapatıldı.");
                break;
            case ID_CONFIRM_SHIELD:
                presentFragment(new ConfirmShieldFragment());
                break;
            case ID_AUTO_MUTE_UNKNOWN:
                Settings.setAutoMuteUnknown(!Settings.getAutoMuteUnknown());
                reload();
                showInfo(Settings.getAutoMuteUnknown() ? "Rehberde olmayan yeni sohbetler otomatik sessize alınacak." : "Otomatik sessize alma kapatıldı.");
                break;
            case ID_CLEAR_VISITS:
                confirmAction("Ziyaret Geçmişini Temizle", "Tüm sohbet ziyaret geçmişi silinsin mi?", () -> {
                    if (ReExteraDb.get() != null) ReExteraDb.get().clearChatVisitsAsync();
                    showInfo("Ziyaret geçmişi temizlendi.");
                });
                break;
            case ID_CLEAR_MENTIONS:
                confirmAction("Etiket Geçmişini Temizle", "Kaydedilen tüm @ etiket kayıtları silinsin mi?", () -> {
                    if (ReExteraDb.get() != null) ReExteraDb.get().clearMentionsAsync();
                    showInfo("Etiket geçmişi temizlendi.");
                });
                break;
            case ID_CLEAR_LOCAL_TESTS:
                confirmAction("Yerel Test Verilerini Sıfırla", "Yerel yıldız bakiyesi, yerel profil adları ve test hediyeleri sıfırlansın mı?", () -> {
                    Settings.setLocalStarsEnabled(false);
                    Settings.setLocalStarsBalance(1000L);
                    Settings.setLocalGiftsEnabled(false);
                    Settings.setLocalGiftsJson("[]");
                    Settings.setLocalProfileNameEnabled(false);
                    Settings.setLocalProfileName("");
                    Settings.setLocalProfilesJson("{}");
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.starBalanceUpdated);
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                    showInfo("Tüm yerel test verileri sıfırlandı.");
                });
                break;
        }
    }

    private void confirmAction(String title, String message, Runnable onYes) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Evet", (d, w) -> onYes.run())
                .setNegativeButton("İptal", null)
                .show();
    }

    private void reload() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showInfo(String text) {
        try {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, text).show();
        } catch (Throwable ignored) {}
    }
}
