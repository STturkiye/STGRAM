package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class ChatStatsFragment extends BasePreferencesActivityExtended {
    private static final int ID_CLEAR = 100001;
    private static final int ID_COPY_REPORT = 100002;
    private static final int ID_EXPORT_CHAT = 100003;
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
                    0,
                    0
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

        items.add(UItem.asHeader("Rapor ve İşlemler"));
        items.add(UItem.asButton(ID_COPY_REPORT, R.drawable.msg_copy, "İstatistik Raporunu Panoya Kopyala", totalMsgs + " msj"));
        if (dialogId != 0L) {
            items.add(UItem.asButton(ID_EXPORT_CHAT, R.drawable.msg_download, "Sohbet Raporu Dışa Aktar (HTML / TXT)"));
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
                    ? "Toplam " + totalSpam + " hızlı seri / tekrar spam sinyali algılandı. Yazar satırına dokunarak Hesap/DC kartı veya özel not açabilirsiniz."
                    : "Henüz spam / tekrar sinyali algılanmadı. Yazar satırına dokunarak Hesap/DC kartı veya özel not açabilirsiniz."));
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
        if (item.id == ID_COPY_REPORT) {
            copyStatsReport();
            return;
        }
        if (item.id == ID_EXPORT_CHAT && dialogId != 0L) {
            ChatLogExporter.exportChatSummary(this, dialogId);
            return;
        }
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
            showSenderActions(senders.get(sIdx));
        }
    }

    private void copyStatsReport() {
        MessagesController mc = MessagesController.getInstance(currentAccount);
        int totalMsgs = 0;
        int totalSpam = 0;
        for (ReExteraDb.ChatStatEntry s : senders) {
            totalMsgs += s.msgCount;
            totalSpam += s.spamHits;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("TEStgram Sohbet İstatistik Raporu");
        if (dialogId != 0L) {
            sb.append(" · ").append(resolveDialogTitle(mc, dialogId));
        } else {
            sb.append(" · Genel");
        }
        sb.append("\nToplam Mesaj: ").append(totalMsgs)
                .append(" | Yazar: ").append(senders.size())
                .append(" | Spam Sinyali: ").append(totalSpam).append("\n\n");
        if (!senders.isEmpty()) {
            sb.append("En Çok Yazanlar:\n");
            for (int i = 0; i < senders.size(); i++) {
                ReExteraDb.ChatStatEntry s = senders.get(i);
                String name = resolveSenderName(mc, s);
                int pct = totalMsgs > 0 ? Math.max(1, (s.msgCount * 100) / totalMsgs) : 0;
                sb.append(i + 1).append(". ").append(name)
                        .append(" — ").append(s.msgCount).append(" mesaj (%").append(pct).append(")");
                if (s.mediaCount > 0) sb.append(", ").append(s.mediaCount).append(" medya");
                if (s.spamHits > 0) sb.append(", ").append(s.spamHits).append(" spam");
                sb.append("\n");
            }
        }
        if (dialogId == 0L && !dialogs.isEmpty()) {
            sb.append("\nEn Aktif Sohbetler:\n");
            for (int i = 0; i < dialogs.size(); i++) {
                ReExteraDb.DialogStatEntry d = dialogs.get(i);
                sb.append(i + 1).append(". ").append(resolveDialogTitle(mc, d.did))
                        .append(" — ").append(d.totalMessages).append(" msj, ")
                        .append(d.uniqueSenders).append(" kişi");
                if (d.totalSpam > 0) sb.append(", ").append(d.totalSpam).append(" spam");
                sb.append("\n");
            }
        }
        AndroidUtilities.addToClipboard(sb.toString().trim());
        try {
            BulletinFactory.of(this).createCopyBulletin("İstatistik raporu panoya kopyalandı.").show();
        } catch (Throwable ignored) {}
    }

    private void showSenderActions(final ReExteraDb.ChatStatEntry s) {
        final Context ctx = getParentActivity();
        if (ctx == null || s == null) return;
        final MessagesController mc = MessagesController.getInstance(currentAccount);
        final String name = resolveSenderName(mc, s);
        CharSequence[] opts = {
                "Sohbeti Aç",
                "Hesap / DC Bilgi Kartı",
                "Özel Not Ekle / Düzenle",
                "Kullanıcı ID Kopyala (" + s.senderId + ")"
        };
        int[] icons = {
                R.drawable.msg_discussion,
                R.drawable.msg_info,
                R.drawable.msg_edit,
                R.drawable.msg_copy
        };
        BottomSheet.Builder sheet = new BottomSheet.Builder(ctx, false, getResourceProvider());
        sheet.setTitle(name + " · " + s.msgCount + " mesaj", true);
        sheet.setItems(opts, icons, (d, which) -> {
            if (which == 0) {
                Bundle args = new Bundle();
                if (DialogObject.isUserDialog(s.senderId)) {
                    args.putLong("user_id", s.senderId);
                } else if (DialogObject.isChatDialog(s.senderId)) {
                    args.putLong("chat_id", -s.senderId);
                } else {
                    return;
                }
                presentFragment(new ChatActivity(args));
            } else if (which == 1) {
                AccountInfoBottomSheet.showForDialog(ctx, currentAccount, s.senderId);
            } else if (which == 2) {
                ChatNotesFragment.showNoteDialog(this, s.senderId, name, null);
            } else if (which == 3) {
                AndroidUtilities.addToClipboard(String.valueOf(s.senderId));
                try {
                    BulletinFactory.of(this).createCopyBulletin("ID kopyalandı: " + s.senderId).show();
                } catch (Throwable ignored) {}
            }
        });
        showDialog(sheet.create());
    }
}
