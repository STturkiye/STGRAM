package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * TEStgram Tek Tıkla Mod ve Makro Merkezi (Pure Telegram Theme.key_* colors, BottomSheet, zero emojis).
 * Atomically switches cohesive privacy, streamer, focus, and daily presets in one tap.
 */
public class QuickMacrosFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90030;
    private static final int ID_METRICS = 90031;
    private static final int ID_MACRO_FULL_PRIVACY = 1;
    private static final int ID_MACRO_STREAMER = 2;
    private static final int ID_MACRO_NIGHT_FOCUS = 3;
    private static final int ID_MACRO_DAILY_NORMAL = 4;

    @Override
    public String getTitle() {
        return "Tek Tıkla Mod ve Makrolar";
    }

    private String detectActiveProfile() {
        if (Settings.getStreamerMode() && Settings.getGhostModeEnabledGlobal()) {
            return "Yayıncı Modu";
        }
        if (Settings.isFocusModeActive() && Settings.getAutoReplyEnabled()) {
            return "Gece / Odak Modu";
        }
        if (Settings.getGhostModeEnabledGlobal()
                && Settings.getBlockScreenshotNotice()
                && Settings.getConfirmStartCall()
                && Settings.getAutoMuteUnknown()) {
            return "Tam Gizlilik";
        }
        if (!Settings.getGhostModeEnabledGlobal() && !Settings.getStreamerMode() && !Settings.getAutoReplyEnabled()) {
            return "Dengeli Günlük";
        }
        return "Özel Profil";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        String profileName = detectActiveProfile();
        boolean ghostOn = Settings.getGhostModeEnabledGlobal();
        boolean streamerOn = Settings.getStreamerMode();
        boolean focusOrReply = Settings.isFocusOrQuietActive() || Settings.getAutoReplyEnabled();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Tek Tıkla Mod ve Makrolar",
                    "Aktif profil: " + profileName + " · Tek dokunuşla tüm gizlilik ve bildirim ayarlarını topluca değiştirin",
                    profileName.toUpperCase(new java.util.Locale("tr", "TR")),
                    0,
                    0
            )).setTransparent(true));

            int green = Theme.getColor(Theme.key_avatar_backgroundGreen);
            int gray = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            String[] titles = {"Hayalet", "Yayıncı", "Odak / Oto"};
            String[] vals = {
                    ghostOn ? "AÇIK" : "KAPALI",
                    streamerOn ? "AÇIK" : "KAPALI",
                    focusOrReply ? "AKTİF" : "PASİF"
            };
            int[] cols = {
                    ghostOn ? green : gray,
                    streamerOn ? accent : gray,
                    focusOrReply ? Theme.getColor(Theme.key_avatar_backgroundOrange) : gray
            };
            items.add(UItem.asCustom(ID_METRICS, StgramDrawables.createDashboardMetricsRow(ctx, titles, vals, cols, null)).setTransparent(true));
        }

        items.add(UItem.asHeader("Hazır Makro Profilleri"));
        items.add(UItem.asButton(ID_MACRO_FULL_PRIVACY, R.drawable.msg_secret, "Tam Gizlilik Modu", "Hayalet + Kalkan + Oto-Sessiz"));
        items.add(UItem.asButton(ID_MACRO_STREAMER, R.drawable.msg_photo_blur, "Yayıncı ve Ekran Kaydı Modu", "Numara Maskele + Sade Görünüm"));
        items.add(UItem.asButton(ID_MACRO_NIGHT_FOCUS, R.drawable.msg_recent, "Gece ve Odak Modu", "2 Saat Odak + Otomatik Yanıt"));
        items.add(UItem.asButton(ID_MACRO_DAILY_NORMAL, R.drawable.msg_markread, "Dengeli Günlük Mod", "Normal Okuma + Casus Korumalı"));
        items.add(UItem.asShadow("Herhangi bir makroya dokunduğunuzda uygulanacak değişiklikler özetlenir ve tek tıkla anında devreye alınır."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_MACRO_FULL_PRIVACY:
                confirmMacro(
                        "Tam Gizlilik Modu",
                        "Hayalet Modu, Ekran Görüntüsü Koruması, Silinen & Tek Seferlik Medya Koruma, Reklam Engelleme, Onay Kalkanı ve Bilinmeyenleri Otomatik Sessize Alma açılır.",
                        () -> {
                            Settings.setGhostModeEnabledGlobal(true);
                            Settings.setBlockScreenshotNotice(true);
                            Settings.setSaveDeletedMessages(true);
                            Settings.setSaveOneTimeMessages(true);
                            Settings.setDisableAds(true);
                            Settings.setConfirmSendSticker(true);
                            Settings.setConfirmSendGif(true);
                            Settings.setConfirmStartCall(true);
                            Settings.setAutoMuteUnknown(true);
                            syncAndRefresh("Tam Gizlilik Modu etkinleştirildi.");
                        }
                );
                break;
            case ID_MACRO_STREAMER:
                confirmMacro(
                        "Yayıncı ve Ekran Kaydı Modu",
                        "Telefon numarası maskeleme (Yayıncı Modu), Hayalet Modu ve Ekran Görüntüsü Koruması açılır; Laboratuvar Modu ve üst etiket paneli gizlenir.",
                        () -> {
                            Settings.setStreamerMode(true);
                            Settings.setGhostModeEnabledGlobal(true);
                            Settings.setBlockScreenshotNotice(true);
                            Settings.setLabModeEnabled(false);
                            Settings.setShowTopMentionsPanel(false);
                            syncAndRefresh("Yayıncı ve Ekran Kaydı Modu aktif.");
                        }
                );
                break;
            case ID_MACRO_NIGHT_FOCUS:
                confirmMacro(
                        "Gece ve Odak Modu",
                        "2 saatlik Odak Oturumu başlatılır, Hayalet Modu ve Otomatik Yanıtlayıcı (Meşgul Modu) devreye alınır.",
                        () -> {
                            Settings.setFocusModeUntilMs(System.currentTimeMillis() + 2L * 3600_000L);
                            Settings.setFocusAutoGhost(true);
                            Settings.setGhostModeEnabledGlobal(true);
                            Settings.setAutoReplyEnabled(true);
                            syncAndRefresh("Gece ve Odak Modu başlatıldı (2 saat).");
                        }
                );
                break;
            case ID_MACRO_DAILY_NORMAL:
                confirmMacro(
                        "Dengeli Günlük Mod",
                        "Hayalet Modu, Yayıncı Modu, Odak Oturumu, Otomatik Yanıtlayıcı ve Onay Kalkanı kapatılır; Silinen/Tek Seferlik Medya ve Reklam Engelleme açık kalır.",
                        () -> {
                            Settings.setGhostModeEnabledGlobal(false);
                            Settings.setStreamerMode(false);
                            Settings.setFocusModeUntilMs(0L);
                            Settings.setAutoReplyEnabled(false);
                            Settings.setConfirmSendSticker(false);
                            Settings.setConfirmSendGif(false);
                            Settings.setConfirmStartCall(false);
                            Settings.setAutoMuteUnknown(false);
                            Settings.setSaveDeletedMessages(true);
                            Settings.setSaveOneTimeMessages(true);
                            Settings.setDisableAds(true);
                            syncAndRefresh("Dengeli Günlük Mod uygulandı.");
                        }
                );
                break;
            default:
                break;
        }
    }

    private void confirmMacro(String title, String summary, Runnable action) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] opts = {"Bu Profili Şimdi Uygula", "Özet: " + summary};
        int[] icons = {R.drawable.ic_ab_done, R.drawable.msg_info};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(title, true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == 0 && action != null) {
                action.run();
            }
        });
        showDialog(b.create());
    }

    private void syncAndRefresh(String msg) {
        try {
            GhostMenuHelper.syncOnlineStatus();
            GhostMenuHelper.notifyGhostStateChanged();
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
        } catch (Throwable ignored) {}
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
        try {
            BulletinFactory.of(this).createSuccessBulletin(msg).show();
        } catch (Throwable ignored) {}
    }
}
