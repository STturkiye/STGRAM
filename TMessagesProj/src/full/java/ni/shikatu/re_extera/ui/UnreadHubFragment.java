package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.InternalUtils;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Akıllı Okunmamış Merkezi (Smart Unread Hub — OctoGram/Cherrygram inspired, zero raw emojis).
 * Categorizes all unread dialogs into Private / Groups / Channels with quick open or silent mark-as-read.
 */
public class UnreadHubFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90011;
    private static final int ID_METRICS = 90012;
    private static final int ID_FILTER_ALL = 1;
    private static final int ID_REFRESH = 2;
    private static final int ID_ROW_BASE = 200;

    private static final class UnreadEntry {
        final long dialogId;
        final String title;
        final int unreadCount;
        final int topMsgId;
        final int cat; // 1=Private, 2=Group, 3=Channel

        UnreadEntry(long dialogId, String title, int unreadCount, int topMsgId, int cat) {
            this.dialogId = dialogId;
            this.title = title;
            this.unreadCount = unreadCount;
            this.topMsgId = topMsgId;
            this.cat = cat;
        }
    }

    private final ArrayList<UnreadEntry> allEntries = new ArrayList<>();
    private final ArrayList<UnreadEntry> visibleEntries = new ArrayList<>();
    private int activeFilter = 0; // 0=Tümü, 1=Kişisel, 2=Gruplar, 3=Kanallar
    private int countPrivate;
    private int countGroups;
    private int countChannels;
    private int totalUnreadMessages;

    @Override
    public String getTitle() {
        return "Akıllı Okunmamış Merkezi";
    }

    private void loadUnreadDialogs() {
        allEntries.clear();
        countPrivate = 0;
        countGroups = 0;
        countChannels = 0;
        totalUnreadMessages = 0;

        MessagesController mc = getMessagesController();
        if (mc == null) return;
        ArrayList<TLRPC.Dialog> dialogs = mc.getAllDialogs();
        if (dialogs == null) return;

        for (int i = 0; i < dialogs.size(); i++) {
            TLRPC.Dialog d = dialogs.get(i);
            if (d == null || d.id == 0 || d.unread_count <= 0) continue;
            String title;
            int cat;
            if (DialogObject.isUserDialog(d.id)) {
                TLRPC.User u = mc.getUser(d.id);
                title = u != null ? ContactsController.formatName(u.first_name, u.last_name) : ("Kullanıcı " + d.id);
                cat = 1;
                countPrivate++;
            } else {
                TLRPC.Chat c = mc.getChat(-d.id);
                title = (c != null && c.title != null) ? c.title : ("Sohbet " + d.id);
                if (c != null && ChatObject.isChannel(c) && !c.megagroup) {
                    cat = 3;
                    countChannels++;
                } else {
                    cat = 2;
                    countGroups++;
                }
            }
            if (title == null || title.trim().isEmpty()) {
                title = "Sohbet " + d.id;
            }
            totalUnreadMessages += d.unread_count;
            allEntries.add(new UnreadEntry(d.id, title.trim(), d.unread_count, d.top_message, cat));
        }

        Collections.sort(allEntries, new Comparator<UnreadEntry>() {
            @Override
            public int compare(UnreadEntry a, UnreadEntry b) {
                return Integer.compare(b.unreadCount, a.unreadCount);
            }
        });
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        loadUnreadDialogs();
        visibleEntries.clear();
        for (int i = 0; i < allEntries.size(); i++) {
            UnreadEntry e = allEntries.get(i);
            if (activeFilter == 0 || e.cat == activeFilter) {
                visibleEntries.add(e);
            }
        }

        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx != null) {
            String filterName = activeFilter == 1 ? "Kişisel" : (activeFilter == 2 ? "Gruplar" : (activeFilter == 3 ? "Kanallar" : "Tümü"));
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Akıllı Okunmamış Merkezi",
                    allEntries.size() + " sohbet · " + totalUnreadMessages + " okunmamış mesaj (" + filterName + ")",
                    allEntries.isEmpty() ? "TEMİZ" : (allEntries.size() + " OKUNMAMIŞ"),
                    0xFF0D47A1,
                    0xFF1976D2
            )).setTransparent(true));

            String[] mTitles = {"Kişisel", "Gruplar", "Kanallar"};
            String[] mVals = {String.valueOf(countPrivate), String.valueOf(countGroups), String.valueOf(countChannels)};
            int activeCol = org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_avatar_backgroundGreen);
            int[] mCols = {
                    activeFilter == 1 ? activeCol : org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_featuredStickers_addButton),
                    activeFilter == 2 ? activeCol : org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_avatar_backgroundViolet),
                    activeFilter == 3 ? activeCol : org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_avatar_backgroundCyan)
            };
            Runnable[] mClicks = {
                    new Runnable() { @Override public void run() { activeFilter = (activeFilter == 1 ? 0 : 1); reload(); } },
                    new Runnable() { @Override public void run() { activeFilter = (activeFilter == 2 ? 0 : 2); reload(); } },
                    new Runnable() { @Override public void run() { activeFilter = (activeFilter == 3 ? 0 : 3); reload(); } }
            };
            items.add(UItem.asCustom(ID_METRICS, StgramDrawables.createDashboardMetricsRow(ctx, mTitles, mVals, mCols, mClicks)).setTransparent(true));
        }

        items.add(UItem.asHeader("Kontrol"));
        if (activeFilter != 0) {
            items.add(UItem.asButton(ID_FILTER_ALL, R.drawable.msg_folders, "Tüm Kategorileri Göster", String.valueOf(allEntries.size())));
        }
        items.add(UItem.asButton(ID_REFRESH, R.drawable.msg_repeat, "Listeyi Yenile"));

        items.add(UItem.asHeader("Okunmamış Sohbetler (" + visibleEntries.size() + ")"));
        if (visibleEntries.isEmpty()) {
            items.add(UItem.asShadow("Bu kategoride okunmamış sohbet bulunmuyor."));
        } else {
            int max = Math.min(visibleEntries.size(), 60);
            for (int i = 0; i < max; i++) {
                UnreadEntry e = visibleEntries.get(i);
                int icon = e.cat == 1 ? R.drawable.msg_discussion : (e.cat == 2 ? R.drawable.msg_groups : R.drawable.msg_channel);
                String catTag = e.cat == 1 ? "Kişi" : (e.cat == 2 ? "Grup" : "Kanal");
                items.add(UItem.asButton(ID_ROW_BASE + i, icon, e.title, e.unreadCount + " · " + catTag));
            }
            items.add(UItem.asShadow("Bir sohbete dokunarak doğrudan açabilir, sunucuya okundu gönderebilir veya DC/Bilgi kartını inceleyebilirsiniz."));
        }
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_FILTER_ALL) {
            activeFilter = 0;
            reload();
            return;
        }
        if (item.id == ID_REFRESH) {
            reload();
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < visibleEntries.size()) {
            showEntrySheet(visibleEntries.get(idx));
        }
    }

    private void showEntrySheet(final UnreadEntry entry) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] opts = {
                "Sohbeti Aç",
                "Sunucuda Okundu İşaretle (" + entry.unreadCount + " mesaj)",
                "Sohbet / DC Bilgi Kartı"
        };
        int[] icons = {
                R.drawable.msg_discussion,
                R.drawable.msg_markread,
                R.drawable.msg_info
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(entry.title, true);
        b.setItems(opts, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) {
                    Bundle args = new Bundle();
                    if (DialogObject.isUserDialog(entry.dialogId)) args.putLong("user_id", entry.dialogId);
                    else args.putLong("chat_id", -entry.dialogId);
                    presentFragment(new ChatActivity(args));
                } else if (which == 1) {
                    try {
                        TLRPC.InputPeer peer = getMessagesController().getInputPeer(entry.dialogId);
                        if (peer != null && entry.topMsgId > 0) {
                            InternalUtils.sendReadMessage(getCurrentAccount(), peer, entry.topMsgId, true);
                            getMessagesController().markDialogAsRead(entry.dialogId, entry.topMsgId, entry.topMsgId, 0, false, 0, 0, true, 0);
                            BulletinFactory.of(UnreadHubFragment.this).createSuccessBulletin("Okundu işaretlendi: " + entry.title).show();
                            reload();
                        }
                    } catch (Throwable ignored) {}
                } else if (which == 2) {
                    AccountInfoBottomSheet.showForDialog(getParentActivity(), getCurrentAccount(), entry.dialogId);
                }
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
