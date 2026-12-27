package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Akıllı Sohbet ve Kanal Temizlik Asistanı (Pure Telegram Theme.key_* colors, BottomSheet, zero emojis).
 * Categorizes all dialogs (Channels, Bots, Groups, Private) and highlights inactive or high-unread chats.
 */
public class ChatCleanerFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90040;
    private static final int ID_METRICS = 90041;
    private static final int ID_SORT = 1;
    private static final int ID_FILTER_ALL = 2;
    private static final int ID_REFRESH = 3;
    private static final int ID_ROW_BASE = 2000;

    private static final class DialogRow {
        final long did;
        final String title;
        final String username;
        final int cat; // 1=Kanal, 2=Bot, 3=Grup, 4=Kişi
        final int unread;
        final int lastDate;
        final boolean muted;

        DialogRow(long did, String title, String username, int cat, int unread, int lastDate, boolean muted) {
            this.did = did;
            this.title = title;
            this.username = username;
            this.cat = cat;
            this.unread = unread;
            this.lastDate = lastDate;
            this.muted = muted;
        }
    }

    private final ArrayList<DialogRow> allRows = new ArrayList<>();
    private final ArrayList<DialogRow> visibleRows = new ArrayList<>();
    private int activeCat = 0; // 0=Tümü, 1=Kanallar, 2=Botlar, 3=Gruplar
    private int sortMode = 0;  // 0=En Eski/Pasif, 1=En Çok Okunmamış, 2=Sadece Sessize Alınmış
    private int cntChannels, cntBots, cntGroups, cntPrivate;

    @Override
    public String getTitle() {
        return "Sohbet ve Kanal Asistanı";
    }

    private void loadDialogs() {
        allRows.clear();
        cntChannels = 0;
        cntBots = 0;
        cntGroups = 0;
        cntPrivate = 0;
        try {
            MessagesController mc = MessagesController.getInstance(currentAccount);
            if (mc == null) return;
            ArrayList<TLRPC.Dialog> dialogs = new ArrayList<>(mc.getAllDialogs());
            for (int i = 0; i < dialogs.size(); i++) {
                TLRPC.Dialog d = dialogs.get(i);
                if (d == null || d.id == 0) continue;
                long did = d.id;
                String title = "";
                String un = "";
                int cat = 4;
                if (DialogObject.isUserDialog(did)) {
                    TLRPC.User u = mc.getUser(did);
                    if (u != null) {
                        title = ContactsController.formatName(u.first_name, u.last_name);
                        un = UserObject.getPublicUsername(u);
                        if (u.bot) {
                            cat = 2;
                            cntBots++;
                        } else {
                            cat = 4;
                            cntPrivate++;
                        }
                    } else {
                        cntPrivate++;
                    }
                } else if (DialogObject.isChatDialog(did)) {
                    TLRPC.Chat c = mc.getChat(-did);
                    if (c != null) {
                        title = c.title != null ? c.title : "";
                        un = ChatObject.getPublicUsername(c);
                        if (ChatObject.isChannel(c) && !c.megagroup) {
                            cat = 1;
                            cntChannels++;
                        } else {
                            cat = 3;
                            cntGroups++;
                        }
                    } else {
                        cat = 3;
                        cntGroups++;
                    }
                }
                if (TextUtils.isEmpty(title)) title = "ID: " + did;
                boolean muted = mc.isDialogMuted(did, 0);
                allRows.add(new DialogRow(did, title, un != null ? un : "", cat, Math.max(0, d.unread_count), d.last_message_date, muted));
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        loadDialogs();
        visibleRows.clear();
        for (int i = 0; i < allRows.size(); i++) {
            DialogRow r = allRows.get(i);
            if (activeCat != 0 && r.cat != activeCat) continue;
            if (sortMode == 2 && !r.muted) continue;
            visibleRows.add(r);
        }
        if (sortMode == 0) {
            Collections.sort(visibleRows, (a, b) -> Integer.compare(a.lastDate, b.lastDate));
        } else if (sortMode == 1) {
            Collections.sort(visibleRows, (a, b) -> Integer.compare(b.unread, a.unread));
        } else {
            Collections.sort(visibleRows, (a, b) -> Integer.compare(a.lastDate, b.lastDate));
        }

        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        String catName = activeCat == 1 ? "Kanallar" : (activeCat == 2 ? "Botlar" : (activeCat == 3 ? "Gruplar" : "Tümü"));
        String sortName = sortMode == 0 ? "En Eski / Pasif" : (sortMode == 1 ? "En Çok Okunmamış" : "Sessiz Sohbetler");

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SHIELD,
                    "Sohbet ve Kanal Temizlik Asistanı",
                    allRows.size() + " toplam sohbet · " + cntChannels + " kanal, " + cntBots + " bot, " + cntGroups + " grup, " + cntPrivate + " kişi",
                    catName.toUpperCase(new Locale("tr", "TR")),
                    0,
                    0
            )).setTransparent(true));

            int green = Theme.getColor(Theme.key_avatar_backgroundGreen);
            String[] mTitles = {"Kanallar", "Botlar", "Gruplar"};
            String[] mVals = {String.valueOf(cntChannels), String.valueOf(cntBots), String.valueOf(cntGroups)};
            int[] mCols = {
                    activeCat == 1 ? green : Theme.getColor(Theme.key_featuredStickers_addButton),
                    activeCat == 2 ? green : Theme.getColor(Theme.key_avatar_backgroundViolet),
                    activeCat == 3 ? green : Theme.getColor(Theme.key_avatar_backgroundCyan)
            };
            Runnable[] mClicks = {
                    () -> { activeCat = (activeCat == 1 ? 0 : 1); reload(); },
                    () -> { activeCat = (activeCat == 2 ? 0 : 2); reload(); },
                    () -> { activeCat = (activeCat == 3 ? 0 : 3); reload(); }
            };
            items.add(UItem.asCustom(ID_METRICS, StgramDrawables.createDashboardMetricsRow(ctx, mTitles, mVals, mCols, mClicks)).setTransparent(true));
        }

        items.add(UItem.asHeader("Filtre ve Sıralama"));
        items.add(UItem.asButton(ID_SORT, R.drawable.msg_recent, "Sıralama Ölçütü", sortName));
        if (activeCat != 0) {
            items.add(UItem.asButton(ID_FILTER_ALL, R.drawable.msg_folders, "Tüm Kategorileri Göster", String.valueOf(allRows.size())));
        }
        items.add(UItem.asButton(ID_REFRESH, R.drawable.msg_repeat, "Listeyi Yenile"));

        int limit = Math.min(visibleRows.size(), 80);
        items.add(UItem.asHeader("Sohbet Listesi (" + visibleRows.size() + ")"));
        if (visibleRows.isEmpty()) {
            items.add(UItem.asShadow("Seçili filtreye uyan sohbet bulunamadı."));
            return;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yy", Locale.getDefault());
        for (int i = 0; i < limit; i++) {
            DialogRow r = visibleRows.get(i);
            int icon = r.cat == 1 ? R.drawable.msg_channel : (r.cat == 2 ? R.drawable.msg_bot : (r.cat == 3 ? R.drawable.msg_groups : R.drawable.msg_discussion));
            String meta = r.unread > 0
                    ? (r.unread + " okunmamış")
                    : (r.lastDate > 0 ? sdf.format(new Date(r.lastDate * 1000L)) : "Pasif");
            if (r.muted) meta += " · Sessiz";
            items.add(UItem.asButton(ID_ROW_BASE + i, icon, r.title, meta));
        }
        items.add(UItem.asShadow("Sohbeti açmak, DC/Hesap kartına bakmak, bağlantı/ID kopyalamak veya not eklemek için dokunun."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SORT) {
            showSortSheet();
            return;
        }
        if (item.id == ID_FILTER_ALL) {
            activeCat = 0;
            reload();
            return;
        }
        if (item.id == ID_REFRESH) {
            reload();
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < visibleRows.size()) {
            showRowActions(visibleRows.get(idx));
        }
    }

    private void showSortSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] opts = {"En Eski / Pasif Sohbetler", "En Çok Okunmamış Mesajlı", "Yalnızca Sessize Alınmışlar"};
        int[] icons = {R.drawable.msg_recent, R.drawable.msg_markread, R.drawable.msg_mute};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Sıralama Ölçütü", true);
        b.setItems(opts, icons, (d, which) -> {
            sortMode = which;
            reload();
        });
        showDialog(b.create());
    }

    private void showRowActions(final DialogRow r) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] opts = {
                "Sohbeti Aç",
                "Sohbet / DC Bilgi Kartı",
                "Bağlantı / ID Kopyala",
                "Özel Sohbet Notu Ekle / Düzenle"
        };
        int[] icons = {
                R.drawable.msg_discussion,
                R.drawable.msg_info,
                R.drawable.msg_copy,
                R.drawable.msg_log
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(r.title, true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == 0) {
                Bundle args = new Bundle();
                if (DialogObject.isUserDialog(r.did)) args.putLong("user_id", r.did);
                else args.putLong("chat_id", -r.did);
                presentFragment(new ChatActivity(args));
            } else if (which == 1) {
                AccountInfoBottomSheet.showForDialog(ctx, currentAccount, r.did);
            } else if (which == 2) {
                String out = !TextUtils.isEmpty(r.username)
                        ? ("https://t.me/" + r.username + " (ID: " + r.did + ")")
                        : String.valueOf(r.did);
                AndroidUtilities.addToClipboard(out);
                try { BulletinFactory.of(this).createCopyBulletin("Kopyalandı: " + out).show(); } catch (Throwable ignored) {}
            } else if (which == 3) {
                ChatNotesFragment.showNoteDialog(this, r.did, r.title, null);
            }
        });
        showDialog(b.create());
    }

    private void reload() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
