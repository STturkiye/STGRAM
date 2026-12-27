package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class ChatStatsFragment extends BasePreferencesActivityExtended {
    private static final int ID_CLEAR = 100001;
    private static final int ID_DIALOG_BASE = 200000;
    private static final int ID_SENDER_BASE = 300000;

    private final long dialogId;
    private final List<ReExteraDb.ChatStatEntry> senders = new ArrayList<>();
    private final List<ReExteraDb.DialogStatEntry> dialogs = new ArrayList<>();

    public ChatStatsFragment() {
        this(0L);
    }

    public ChatStatsFragment(long dialogId) {
        this.dialogId = dialogId;
    }

    public static ChatStatsFragment newInstance(long dialogId) {
        return new ChatStatsFragment(dialogId);
    }

    @Override
    public String getTitle() {
        return Localization.CHAT_STATS;
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        reloadData();
        return super.createView(context);
    }

    private void reloadData() {
        senders.clear();
        dialogs.clear();
        ReExteraDb db = ReExteraDb.get();
        if (db != null) {
            senders.addAll(db.getTopSendersSync(dialogId, 25));
            if (dialogId == 0L) {
                dialogs.addAll(db.getTopDialogsSync(15));
            }
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        if (senders.isEmpty() && dialogs.isEmpty()) {
            items.add(UItem.asShadow(Localization.CHAT_STATS_EMPTY));
            return;
        }
        MessagesController mc = MessagesController.getInstance(currentAccount);

        int totalMsgs = 0;
        int totalSpam = 0;
        int maxCount = 1;
        for (ReExteraDb.ChatStatEntry s : senders) {
            totalMsgs += s.msgCount;
            totalSpam += s.spamHits;
            if (s.msgCount > maxCount) maxCount = s.msgCount;
        }

        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(90001, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    totalMsgs + " Mesaj Analiz Edildi",
                    totalSpam > 0 ? (senders.size() + " yazar · " + totalSpam + " seri spam sinyali") : (senders.size() + " yazar · Spam sinyali yok"),
                    "CANLI İSTATİSTİK",
                    0xFF1B3A4B,
                    0xFF2C5E73
            )).setTransparent(true));
            if (senders.size() >= 2) {
                int chartN = Math.min(senders.size(), 6);
                String[] cLabels = new String[chartN];
                int[] cCounts = new int[chartN];
                for (int i = 0; i < chartN; i++) {
                    cLabels[i] = resolveSenderName(mc, senders.get(i));
                    cCounts[i] = senders.get(i).msgCount;
                }
                items.add(UItem.asCustom(90002, StgramDrawables.createSenderDistributionChart(ctx, cLabels, cCounts, maxCount)).setTransparent(true));
            }
        }

        if (!senders.isEmpty()) {
            String header = dialogId == 0L
                    ? "En Çok Yazanlar (Genel · " + totalMsgs + " mesaj)"
                    : "Bu Sohbette En Çok Yazanlar (" + totalMsgs + " mesaj)";
            items.add(UItem.asHeader(header));
            for (int i = 0; i < senders.size(); i++) {
                ReExteraDb.ChatStatEntry s = senders.get(i);
                String name = resolveSenderName(mc, s);
                if (name.length() > 18) {
                    name = name.substring(0, 17) + "…";
                }
                int pct = totalMsgs > 0 ? Math.max(1, (s.msgCount * 100) / totalMsgs) : 0;
                if (ctx != null) {
                    items.add(UItem.asCustom(ID_SENDER_BASE + i, StgramDrawables.createStatsBarRow(ctx, i + 1, name, s.msgCount, maxCount, pct, s.mediaCount, s.spamHits)));
                } else {
                    items.add(UItem.asButton(ID_SENDER_BASE + i, R.drawable.msg_stats, (i + 1) + ". " + name, s.msgCount + " (" + pct + "%)"));
                }
            }
            items.add(UItem.asShadow(totalSpam > 0
                    ? "Toplam " + totalSpam + " hızlı seri / tekrar spam sinyali algılandı."
                    : "Henüz spam / tekrar sinyali algılanmadı."));
        }

        if (dialogId == 0L && !dialogs.isEmpty()) {
            items.add(UItem.asHeader("En Aktif Sohbetler"));
            for (int i = 0; i < dialogs.size(); i++) {
                ReExteraDb.DialogStatEntry d = dialogs.get(i);
                String title = resolveDialogTitle(mc, d.did);
                String val = d.totalMessages + " msj · " + d.uniqueSenders + " kişi" + (d.totalSpam > 0 ? " · " + d.totalSpam + " spam" : "");
                items.add(UItem.asButton(ID_DIALOG_BASE + i, R.drawable.msg_groups, title, val));
            }
            items.add(UItem.asShadow("Bir sohbete dokunarak o sohbetin detaylı yazar ve spam istatistiğini açabilirsiniz."));
        }

        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, Localization.CLEAR_HISTORY).red());
        items.add(UItem.asShadow());
    }

    private static String resolveSenderName(MessagesController mc, ReExteraDb.ChatStatEntry s) {
        if (s.senderName != null && !s.senderName.isEmpty() && !s.senderName.equals(String.valueOf(s.senderId))) {
            return s.senderName;
        }
        try {
            if (s.senderId > 0) {
                TLRPC.User u = mc.getUser(s.senderId);
                if (u != null) {
                    return ContactsController.formatName(u.first_name, u.last_name);
                }
            } else {
                TLRPC.Chat c = mc.getChat(-s.senderId);
                if (c != null && c.title != null) {
                    return c.title;
                }
            }
        } catch (Throwable ignored) {}
        return "ID: " + s.senderId;
    }

    private static String resolveDialogTitle(MessagesController mc, long did) {
        try {
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                if (u != null) {
                    return ContactsController.formatName(u.first_name, u.last_name);
                }
            } else {
                TLRPC.Chat c = mc.getChat(-did);
                if (c != null && c.title != null) {
                    return c.title;
                }
            }
        } catch (Throwable ignored) {}
        return "Sohbet " + did;
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_CLEAR) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle(Localization.CLEAR_HISTORY)
                    .setMessage(Localization.CHAT_STATS + "?")
                    .setPositiveButton(Localization.YES, (d, w) -> {
                        ReExteraDb db = ReExteraDb.get();
                        if (db != null) {
                            db.clearChatStatsAsync(dialogId);
                        }
                        senders.clear();
                        dialogs.clear();
                        if (listView != null && listView.adapter != null) {
                            listView.adapter.update(true);
                        }
                    })
                    .setNegativeButton(Localization.CANCEL, null)
                    .show();
            return;
        }
        int dIdx = item.id - ID_DIALOG_BASE;
        if (dIdx >= 0 && dIdx < dialogs.size()) {
            presentFragment(ChatStatsFragment.newInstance(dialogs.get(dIdx).did));
            return;
        }
        int sIdx = item.id - ID_SENDER_BASE;
        if (sIdx >= 0 && sIdx < senders.size()) {
            long sid = senders.get(sIdx).senderId;
            if (DialogObject.isUserDialog(sid)) {
                Bundle args = new Bundle();
                args.putLong("user_id", sid);
                presentFragment(new ChatActivity(args));
            }
        }
    }
}
