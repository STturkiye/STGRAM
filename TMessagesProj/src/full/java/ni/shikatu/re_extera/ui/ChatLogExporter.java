package ni.shikatu.re_extera.ui;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import ni.shikatu.re_extera.db.ReExteraDb;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/**
 * Exports a chat's local TEStgram analytics, private note, and deleted-message count to Downloads as TXT.
 * Uses MediaStore.Downloads on Android 10+ (Scoped Storage safe) and direct FileOutputStream below API 29.
 */
public final class ChatLogExporter {
    private ChatLogExporter() {}

    public static void exportChatSummary(BaseFragment fragment, long dialogId) {
        if (fragment == null || dialogId == 0) return;
        Context ctx = fragment.getParentActivity();
        if (ctx == null) return;
        try {
            int acc = fragment.getCurrentAccount();
            MessagesController mc = MessagesController.getInstance(acc);
            String title = "Sohbet " + dialogId;
            if (dialogId > 0) {
                TLRPC.User u = mc.getUser(dialogId);
                if (u != null) title = ContactsController.formatName(u.first_name, u.last_name);
            } else {
                TLRPC.Chat c = mc.getChat(-dialogId);
                if (c != null && !TextUtils.isEmpty(c.title)) title = c.title;
            }
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault());
            StringBuilder sb = new StringBuilder();
            sb.append("TEStgram Sohbet Ozeti\n");
            sb.append("========================================\n");
            sb.append("Sohbet: ").append(title).append("\n");
            sb.append("Sohbet ID: ").append(dialogId).append("\n");
            sb.append("Tarih: ").append(sdf.format(new Date())).append("\n\n");

            String note = ChatNotesFragment.getNote(dialogId);
            if (!TextUtils.isEmpty(note)) {
                sb.append("[Ozel Sohbet Notu]\n").append(note).append("\n\n");
            }

            ReExteraDb db = ReExteraDb.get();
            if (db != null) {
                ArrayList<Integer> delIds = db.allMessageIdsByDid(dialogId);
                sb.append("[Yerel Kayitlar]\n");
                sb.append("Kaydedilen silinen mesaj sayisi: ").append(delIds != null ? delIds.size() : 0).append("\n");
                sb.append("Kasa kilidi durumu: ").append(ChatVaultFragment.isChatLocked(dialogId) ? "Kilitli" : "Acik").append("\n\n");

                List<ReExteraDb.ChatStatEntry> stats = db.getTopSendersSync(dialogId, 25);
                if (stats != null && !stats.isEmpty()) {
                    sb.append("[En Cok Yazanlar]\n");
                    int rank = 1;
                    for (ReExteraDb.ChatStatEntry e : stats) {
                        sb.append(rank++).append(". ")
                                .append(!TextUtils.isEmpty(e.senderName) ? e.senderName : ("ID " + e.senderId))
                                .append(" — ").append(e.msgCount).append(" mesaj")
                                .append(e.mediaCount > 0 ? (", " + e.mediaCount + " medya") : "")
                                .append(e.spamHits > 0 ? (", " + e.spamHits + " spam") : "")
                                .append("\n");
                    }
                    sb.append("\n");
                }
            }

            String fileName = "TEStgram_chat_" + Math.abs(dialogId) + "_" + System.currentTimeMillis() + ".txt";
            byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
            boolean saved = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver cr = ctx.getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TEStgram");
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    OutputStream os = cr.openOutputStream(uri);
                    if (os != null) {
                        os.write(bytes);
                        os.flush();
                        os.close();
                        saved = true;
                    }
                }
            }
            if (!saved) {
                File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File out = new File(dl, fileName);
                FileOutputStream fos = new FileOutputStream(out);
                fos.write(bytes);
                fos.flush();
                fos.close();
            }

            BulletinFactory.of(fragment).createSuccessBulletin("Sohbet özeti kaydedildi: " + fileName).show();
        } catch (Throwable t) {
            try {
                BulletinFactory.of(fragment).createErrorBulletin("Dışa aktarma hatası: " + t.getMessage()).show();
            } catch (Throwable ignored) {}
        }
    }
}
