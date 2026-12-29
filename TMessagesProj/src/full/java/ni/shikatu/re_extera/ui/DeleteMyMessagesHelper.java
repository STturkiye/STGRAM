package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicBoolean;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;

/**
 * Allows the user to scan and delete their own outgoing messages for everyone in a chat.
 * Strictly opt-in via Settings.getDeleteMyMessagesEnabled().
 * Zero raw Unicode emojis, 100% Telegram Theme.key_* colors, native BottomSheet.Builder.
 */
public final class DeleteMyMessagesHelper {
    private static final int SCOPE_50 = 50;
    private static final int SCOPE_200 = 200;
    private static final int SCOPE_ALL = Integer.MAX_VALUE;
    private static final int PAGE_LIMIT = 100;
    private static final int DELETE_BATCH_SIZE = 100;
    private static final long BATCH_DELAY_MS = 350L;
    private static final int MAX_SAFETY_PAGES = 200;

    private DeleteMyMessagesHelper() {}

    public static void start(final BaseFragment fragment, final int account, final long dialogId) {
        if (fragment == null || fragment.getParentActivity() == null || dialogId == 0) {
            return;
        }
        if (!Settings.getDeleteMyMessagesEnabled()) {
            try {
                BulletinFactory.of(fragment)
                        .createSimpleBulletin(
                                R.raw.info,
                                "Bu özelliği TEStgram > Sohbetler ve Mesajlar içinden etkinleştirin."
                        )
                        .show();
            } catch (Throwable ignored) {}
            return;
        }
        final Context ctx = fragment.getParentActivity();
        CharSequence[] options = {
                "Son 50 kendi mesajımı herkesten sil",
                "Son 200 kendi mesajımı herkesten sil",
                "Bu sohbetteki TÜM kendi mesajlarımı herkesten sil"
        };
        int[] icons = {
                R.drawable.msg_delete,
                R.drawable.msg_delete,
                R.drawable.msg_clear
        };
        final int[] limits = {SCOPE_50, SCOPE_200, SCOPE_ALL};

        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, false, fragment.getResourceProvider());
        builder.setTitle("Kendi Mesajlarımı Herkesten Sil", true);
        builder.setItems(options, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which >= 0 && which < limits.length) {
                    confirmDelete(fragment, account, dialogId, limits[which]);
                }
            }
        });
        fragment.showDialog(builder.create());
    }

    private static void confirmDelete(final BaseFragment fragment, final int account, final long dialogId, final int maxCount) {
        Context ctx = fragment.getParentActivity();
        if (ctx == null || fragment.isFinished) {
            return;
        }
        String scopeText = maxCount == SCOPE_ALL
                ? "Bu sohbetteki TÜM kendi mesajlarınız"
                : ("Son " + maxCount + " kendi mesajınız");

        AlertDialog dialog = new AlertDialog.Builder(ctx, fragment.getResourceProvider())
                .setTitle("Geri Alınamaz İşlem")
                .setMessage(scopeText + " hem sizden hem karşı taraftan (herkes için) kalıcı olarak silinecek. Devam etmek istiyor musunuz?")
                .setPositiveButton("Herkesten Sil", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        beginScanAndDelete(fragment, account, dialogId, maxCount);
                    }
                })
                .setNegativeButton("İptal", null)
                .create();
        dialog.show();
        try {
            TextView posBtn = (TextView) dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (posBtn != null) {
                posBtn.setTextColor(Theme.getColor(Theme.key_text_RedRegular, fragment.getResourceProvider()));
            }
        } catch (Throwable ignored) {}
    }

    private static void beginScanAndDelete(final BaseFragment fragment, final int account, final long dialogId, final int maxCount) {
        final Context ctx = fragment.getParentActivity();
        if (ctx == null || fragment.isFinished) {
            return;
        }
        final long selfUid = UserConfig.getInstance(account).getClientUserId();
        final MessagesController mc = MessagesController.getInstance(account);
        if (selfUid <= 0 || mc == null) {
            showInfo(fragment, "Aktif hesap bilgisi alınamadı.");
            return;
        }
        final TLRPC.InputPeer peer = mc.getInputPeer(dialogId);
        final TLRPC.InputPeer selfPeer = mc.getInputPeer(selfUid);
        if (peer == null || peer instanceof TLRPC.TL_inputPeerEmpty || selfPeer == null) {
            showInfo(fragment, "Sohbet bilgisi çözümlenemedi.");
            return;
        }
        if (dialogId < 0) {
            TLRPC.Chat chat = mc.getChat(-dialogId);
            if (chat != null && ChatObject.isChannel(chat) && !chat.megagroup && !chat.creator && (chat.admin_rights == null || !chat.admin_rights.delete_messages)) {
                showInfo(fragment, "Bu kanalda mesaj silme yetkiniz bulunmuyor.");
                return;
            }
        }

        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final AlertDialog progress = new AlertDialog(ctx, AlertDialog.ALERT_TYPE_SPINNER);
        progress.setMessage("Kendi mesajlarınız taranıyor...");
        progress.setCanceledOnTouchOutside(false);
        progress.setCancelable(true);
        progress.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                cancelled.set(true);
            }
        });
        try {
            progress.show();
        } catch (Throwable ignored) {}

        final ArrayList<Integer> collected = new ArrayList<>();
        final HashSet<Integer> seenIds = new HashSet<>();

        scanSearchPage(fragment, account, dialogId, selfUid, peer, selfPeer, maxCount, 0, 0, false, collected, seenIds, cancelled, progress);
    }

    private static void scanSearchPage(
            final BaseFragment fragment,
            final int account,
            final long dialogId,
            final long selfUid,
            final TLRPC.InputPeer peer,
            final TLRPC.InputPeer selfPeer,
            final int maxCount,
            final int offsetId,
            final int pageIndex,
            final boolean useHistoryFallback,
            final ArrayList<Integer> collected,
            final HashSet<Integer> seenIds,
            final AtomicBoolean cancelled,
            final AlertDialog progress
    ) {
        if (cancelled.get() || fragment.isFinished || fragment.getParentActivity() == null) {
            dismissSafe(progress);
            return;
        }
        if (collected.size() >= maxCount || pageIndex >= MAX_SAFETY_PAGES) {
            startBatchDeletion(fragment, account, dialogId, collected, cancelled, progress);
            return;
        }

        if (!useHistoryFallback) {
            TLRPC.TL_messages_search req = new TLRPC.TL_messages_search();
            req.peer = peer;
            req.from_id = selfPeer;
            req.flags |= 1; // FLAG_0 for from_id
            req.q = "";
            req.filter = new TLRPC.TL_inputMessagesFilterEmpty();
            req.offset_id = offsetId;
            req.limit = PAGE_LIMIT;

            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
                if (cancelled.get()) {
                    dismissSafe(progress);
                    return;
                }
                if (error != null) {
                    if (pageIndex == 0 && dialogId > 0) {
                        scanSearchPage(fragment, account, dialogId, selfUid, peer, selfPeer, maxCount, 0, 0, true, collected, seenIds, cancelled, progress);
                    } else {
                        handleScanFinishedOrError(fragment, account, dialogId, collected, error.text, cancelled, progress);
                    }
                    return;
                }
                ArrayList<TLRPC.Message> msgs = extractMessages(response);
                if (msgs.isEmpty()) {
                    if (pageIndex == 0 && collected.isEmpty() && dialogId > 0) {
                        scanSearchPage(fragment, account, dialogId, selfUid, peer, selfPeer, maxCount, 0, 0, true, collected, seenIds, cancelled, progress);
                        return;
                    }
                    startBatchDeletion(fragment, account, dialogId, collected, cancelled, progress);
                    return;
                }
                int minId = Integer.MAX_VALUE;
                for (TLRPC.Message m : msgs) {
                    if (m == null || m.id <= 0) continue;
                    if (m.id < minId) minId = m.id;
                    if (isOwnMessage(m, selfUid) && seenIds.add(m.id)) {
                        collected.add(m.id);
                        if (collected.size() >= maxCount) break;
                    }
                }
                updateProgressSafe(progress, "Taranıyor... Bulunan kendi mesaj: " + collected.size());
                if (collected.size() >= maxCount || minId == Integer.MAX_VALUE || minId == offsetId || msgs.size() < PAGE_LIMIT) {
                    startBatchDeletion(fragment, account, dialogId, collected, cancelled, progress);
                } else {
                    final int nextOffset = minId;
                    AndroidUtilities.runOnUIThread(() -> scanSearchPage(
                            fragment, account, dialogId, selfUid, peer, selfPeer,
                            maxCount, nextOffset, pageIndex + 1, false,
                            collected, seenIds, cancelled, progress
                    ), 220L);
                }
            }));
        } else {
            TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
            req.peer = peer;
            req.offset_id = offsetId;
            req.limit = PAGE_LIMIT;

            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
                if (cancelled.get()) {
                    dismissSafe(progress);
                    return;
                }
                if (error != null) {
                    handleScanFinishedOrError(fragment, account, dialogId, collected, error.text, cancelled, progress);
                    return;
                }
                ArrayList<TLRPC.Message> msgs = extractMessages(response);
                if (msgs.isEmpty()) {
                    startBatchDeletion(fragment, account, dialogId, collected, cancelled, progress);
                    return;
                }
                int minId = Integer.MAX_VALUE;
                for (TLRPC.Message m : msgs) {
                    if (m == null || m.id <= 0) continue;
                    if (m.id < minId) minId = m.id;
                    if (m.out && seenIds.add(m.id)) {
                        collected.add(m.id);
                        if (collected.size() >= maxCount) break;
                    }
                }
                updateProgressSafe(progress, "Geçmiş taranıyor... Bulunan: " + collected.size());
                if (collected.size() >= maxCount || minId == Integer.MAX_VALUE || minId == offsetId || msgs.size() < PAGE_LIMIT) {
                    startBatchDeletion(fragment, account, dialogId, collected, cancelled, progress);
                } else {
                    final int nextOffset = minId;
                    AndroidUtilities.runOnUIThread(() -> scanSearchPage(
                            fragment, account, dialogId, selfUid, peer, selfPeer,
                            maxCount, nextOffset, pageIndex + 1, true,
                            collected, seenIds, cancelled, progress
                    ), 220L);
                }
            }));
        }
    }

    private static void handleScanFinishedOrError(
            BaseFragment fragment,
            int account,
            long dialogId,
            ArrayList<Integer> collected,
            String errorText,
            AtomicBoolean cancelled,
            AlertDialog progress
    ) {
        if (!collected.isEmpty()) {
            startBatchDeletion(fragment, account, dialogId, collected, cancelled, progress);
        } else {
            dismissSafe(progress);
            showInfo(fragment, "Mesaj tarama hatası: " + (errorText != null ? errorText : "bilinmeyen hata"));
        }
    }

    private static void startBatchDeletion(
            final BaseFragment fragment,
            final int account,
            final long dialogId,
            final ArrayList<Integer> ids,
            final AtomicBoolean cancelled,
            final AlertDialog progress
    ) {
        if (cancelled.get()) {
            dismissSafe(progress);
            return;
        }
        if (ids.isEmpty()) {
            dismissSafe(progress);
            showInfo(fragment, "Bu sohbette silinecek kendi mesajınız bulunamadı.");
            return;
        }
        deleteNextBatch(fragment, account, dialogId, ids, 0, cancelled, progress);
    }

    private static void deleteNextBatch(
            final BaseFragment fragment,
            final int account,
            final long dialogId,
            final ArrayList<Integer> ids,
            final int startIndex,
            final AtomicBoolean cancelled,
            final AlertDialog progress
    ) {
        if (cancelled.get()) {
            dismissSafe(progress);
            showInfo(fragment, startIndex + " kendi mesajınız silindikten sonra işlem iptal edildi.");
            return;
        }
        if (startIndex >= ids.size()) {
            dismissSafe(progress);
            showInfo(fragment, ids.size() + " kendi mesajınız herkes için silindi.");
            return;
        }
        int endIndex = Math.min(ids.size(), startIndex + DELETE_BATCH_SIZE);
        ArrayList<Integer> batch = new ArrayList<>(ids.subList(startIndex, endIndex));
        updateProgressSafe(progress, "Siliniyor: " + endIndex + " / " + ids.size());
        try {
            MessagesController.getInstance(account).deleteMessages(batch, null, null, dialogId, 0, true, 0);
        } catch (Throwable t) {
            dismissSafe(progress);
            showInfo(fragment, "Silme sırasında hata: " + t.getMessage());
            return;
        }
        final int nextStart = endIndex;
        if (nextStart >= ids.size()) {
            AndroidUtilities.runOnUIThread(() -> {
                dismissSafe(progress);
                showInfo(fragment, ids.size() + " kendi mesajınız herkes için silindi.");
            }, 250L);
        } else {
            AndroidUtilities.runOnUIThread(() -> deleteNextBatch(fragment, account, dialogId, ids, nextStart, cancelled, progress), BATCH_DELAY_MS);
        }
    }

    private static ArrayList<TLRPC.Message> extractMessages(Object response) {
        ArrayList<TLRPC.Message> out = new ArrayList<>();
        if (response instanceof TLRPC.messages_Messages) {
            TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
            if (res.messages != null) {
                out.addAll(res.messages);
            }
        }
        return out;
    }

    private static boolean isOwnMessage(TLRPC.Message m, long selfUid) {
        if (m == null) return false;
        if (m.out) return true;
        if (m.from_id instanceof TLRPC.TL_peerUser && ((TLRPC.TL_peerUser) m.from_id).user_id == selfUid) {
            return true;
        }
        return false;
    }

    private static void updateProgressSafe(AlertDialog progress, String msg) {
        try {
            if (progress != null && progress.isShowing()) {
                progress.setMessage(msg);
            }
        } catch (Throwable ignored) {}
    }

    private static void dismissSafe(AlertDialog progress) {
        try {
            if (progress != null && progress.isShowing()) {
                progress.dismiss();
            }
        } catch (Throwable ignored) {}
    }

    private static void showInfo(BaseFragment fragment, String msg) {
        if (fragment == null || fragment.isFinished || fragment.getParentActivity() == null) return;
        try {
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, msg).show();
        } catch (Throwable ignored) {}
    }
}
