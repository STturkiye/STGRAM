package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class ChatsToolsFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 100;
    private static final int ID_LAB_MODE = 16;
    private static final int ID_LOCAL_MSG_EDIT = 1;
    private static final int ID_CONTACTS_LP_HISTORY = 2;
    private static final int ID_TOP_MENTIONS_PANEL = 8;
    private static final int ID_CORRECTION = 3;
    private static final int ID_QUICK_REPLIES = 10;
    private static final int ID_CHAT_NOTES = 11;
    private static final int ID_VAULT = 12;
    private static final int ID_AUTO_REPLY = 13;
    private static final int ID_BOOKMARKS = 14;
    private static final int ID_DOUBLE_TAP = 15;
    private static final int ID_SHAKE_ACTION = 19;
    private static final int ID_TRACK_VISITS = 17;
    private static final int ID_TRACK_STATS = 18;
    private static final int ID_FOLDERS = 9;
    private static final int ID_VISITS = 4;
    private static final int ID_MENTIONS = 5;
    private static final int ID_STATS = 6;
    private static final int ID_FILTERS = 7;

    @Override
    public String getTitle() {
        return "Sohbetler";
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        return super.createView(context);
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Sohbet Araçları ve Kontrol",
                    "Yerel düzenleme, kasa kilidi, yer imleri, hızlı cevaplar ve klasörler",
                    "TESTGRAM ARAÇLARI",
                    0,
                    0
            )).setTransparent(true));
        }
        items.add(UItem.asHeader("Sohbet Kısayolları ve Araçlar"));
        items.add(UItem.asCheck(ID_CONTACTS_LP_HISTORY, "Kişilere basılı tutunca geçmiş").setChecked(Settings.getContactsLongPressHistory()));
        items.add(UItem.asCheck(ID_TOP_MENTIONS_PANEL, "Üstte etiketleyenler paneli").setChecked(Settings.getShowTopMentionsPanel()));
        items.add(UItem.asButton(ID_DOUBLE_TAP, R.drawable.msg_reactions, "Çift Dokunma", getDoubleTapShortLabel(Settings.getDoubleTapAction())));
        items.add(UItem.asButton(ID_SHAKE_ACTION, R.drawable.msg_speed, "Telefon Sallama Hareketi", ni.shikatu.re_extera.utils.GestureMapperHelper.getShortLabel(Settings.getShakeGestureAction())));
        items.add(UItem.asButton(ID_VAULT, R.drawable.msg_secret, "Sohbet Kilidi (Kasa)", Settings.getVaultEnabled() ? "Aktif" : "Kapalı"));
        items.add(UItem.asButton(ID_AUTO_REPLY, R.drawable.msg_recent, "Otomatik Yanıtlayıcı", Settings.getAutoReplyEnabled() ? "Aktif" : "Kapalı"));
        items.add(UItem.asButton(ID_BOOKMARKS, R.drawable.msg_fave, "Mesaj Yer İmleri", "Kayıtlı"));
        items.add(UItem.asButton(ID_QUICK_REPLIES, R.drawable.menu_quickreply, "Hızlı Cevaplar", "Şablonlar"));
        items.add(UItem.asButton(ID_CHAT_NOTES, R.drawable.msg_log, "Özel Sohbet Notları", "Yerel"));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Laboratuvar / Test Modu"));
        items.add(UItem.asCheck(ID_LAB_MODE, "Laboratuvar / Test Modunu Etkinleştir").setChecked(Settings.getLabModeEnabled()));
        if (Settings.getLabModeEnabled()) {
            items.add(UItem.asCheck(ID_LOCAL_MSG_EDIT, "Yerel mesaj düzenleme / rol yapma").setChecked(Settings.getLocalMessageEditEnabled()));
            items.add(UItem.asButton(ID_CORRECTION, R.drawable.msg_edit, "Düzeltme", "Profil, Yıldız & Hediye"));
        }
        items.add(UItem.asShadow("Kapalıyken yerel mesaj/profil/yıldız/hediye test özellikleri sohbet ve profil menülerinde görünmez."));

        items.add(UItem.asHeader("Arka Plan Kayıtları ve Kategoriler"));
        items.add(UItem.asCheck(ID_TRACK_VISITS, "Sohbet ziyaretlerini kaydet (SQLite)").setChecked(Settings.getTrackChatVisits()));
        items.add(UItem.asCheck(ID_TRACK_STATS, "Sohbet mesaj istatistiklerini kaydet (SQLite)").setChecked(Settings.getTrackChatStats()));
        items.add(UItem.asButton(ID_FOLDERS, R.drawable.msg_folders, "Sohbet Klasörleri", "Düzenle"));
        items.add(UItem.asButton(ID_VISITS, R.drawable.msg_recent, Localization.CHAT_VISIT_HISTORY));
        items.add(UItem.asButton(ID_MENTIONS, R.drawable.msg_mention, Localization.MENTION_HISTORY));
        items.add(UItem.asButton(ID_STATS, R.drawable.msg_stats, Localization.CHAT_STATS));
        items.add(UItem.asButton(ID_FILTERS, R.drawable.msg_search, Localization.FILTERS));
        items.add(UItem.asShadow("Arka plan SQLite yazma yükünü azaltmak için ziyaret ve istatistik kayıtları varsayılan olarak kapalıdır."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_LAB_MODE:
                Settings.setLabModeEnabled(!Settings.getLabModeEnabled());
                org.telegram.messenger.NotificationCenter.getInstance(currentAccount).postNotificationName(org.telegram.messenger.NotificationCenter.mainUserInfoChanged);
                org.telegram.messenger.NotificationCenter.getInstance(currentAccount).postNotificationName(org.telegram.messenger.NotificationCenter.starBalanceUpdated);
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                break;
            case ID_TRACK_VISITS:
                Settings.setTrackChatVisits(!Settings.getTrackChatVisits());
                refreshCheckBox(item, position, Settings.getTrackChatVisits(), false);
                break;
            case ID_TRACK_STATS:
                Settings.setTrackChatStats(!Settings.getTrackChatStats());
                refreshCheckBox(item, position, Settings.getTrackChatStats(), false);
                break;
            case ID_LOCAL_MSG_EDIT:
                Settings.setLocalMessageEditEnabled(!Settings.getLocalMessageEditEnabled());
                refreshCheckBox(item, position, Settings.getLocalMessageEditEnabled(), false);
                break;
            case ID_CONTACTS_LP_HISTORY:
                Settings.setContactsLongPressHistory(!Settings.getContactsLongPressHistory());
                refreshCheckBox(item, position, Settings.getContactsLongPressHistory(), false);
                break;
            case ID_TOP_MENTIONS_PANEL:
                Settings.setShowTopMentionsPanel(!Settings.getShowTopMentionsPanel());
                refreshCheckBox(item, position, Settings.getShowTopMentionsPanel(), false);
                break;
            case ID_DOUBLE_TAP:
                showDoubleTapPicker();
                break;
            case ID_SHAKE_ACTION:
                showShakeActionPicker();
                break;
            case ID_FOLDERS:
                presentFragment(new org.telegram.ui.FiltersSetupActivity());
                break;
            case ID_CORRECTION:
                presentFragment(new LocalCorrectionFragment());
                break;
            case ID_QUICK_REPLIES:
                presentFragment(new QuickRepliesFragment());
                break;
            case ID_CHAT_NOTES:
                presentFragment(new ChatNotesFragment());
                break;
            case ID_VAULT:
                presentFragment(new ChatVaultFragment());
                break;
            case ID_AUTO_REPLY:
                presentFragment(new AutoReplyFragment());
                break;
            case ID_BOOKMARKS:
                presentFragment(new BookmarksFragment());
                break;
            case ID_VISITS:
                presentFragment(new ChatVisitHistoryFragment());
                break;
            case ID_MENTIONS:
                presentFragment(new MentionHistoryFragment());
                break;
            case ID_STATS:
                presentFragment(new ChatStatsFragment());
                break;
            case ID_FILTERS:
                presentFragment(new RegexFiltersFragment());
                break;
            default:
                break;
        }
    }

    private static final String[] DOUBLE_TAP_LABELS = {
            "Varsayılan (Tepki / exteraGram)",
            "Yer İmine Kaydet",
            "Mesaj Bilgisi (NekoGram Kartı)",
            "Metin Araçları (Analiz / Base64)",
            "Metni Hızlı Kopyala",
            "Yerel Düzenle / Rol Yap (Test)",
            "Gönderen Hesap / DC Bilgi Kartı",
            "Çift Dokunmayı Devre Dışı Bırak"
    };

    private static final String[] DOUBLE_TAP_SHORT = {
            "Varsayılan",
            "Yer İmi",
            "Mesaj Bilgisi",
            "Metin Araçları",
            "Kopyala",
            "Yerel Düzenle",
            "Hesap/DC",
            "Kapalı"
    };

    private static String getDoubleTapShortLabel(int idx) {
        if (idx < 0 || idx >= DOUBLE_TAP_SHORT.length) return DOUBLE_TAP_SHORT[0];
        return DOUBLE_TAP_SHORT[idx];
    }

    private void showDoubleTapPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        new org.telegram.ui.ActionBar.AlertDialog.Builder(ctx)
                .setTitle("Çift Dokunma Özel Aksiyonu")
                .setItems(DOUBLE_TAP_LABELS, (d, which) -> {
                    Settings.setDoubleTapAction(which);
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showShakeActionPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        new org.telegram.ui.ActionBar.AlertDialog.Builder(ctx)
                .setTitle("Telefon Sallama Hareketi")
                .setItems(ni.shikatu.re_extera.utils.GestureMapperHelper.SHAKE_LABELS, (d, which) -> {
                    Settings.setShakeGestureAction(which);
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }
}
