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
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Components.BulletinFactory;

/**
 * Exports a chat's local TEStgram analytics, private note, and deleted-message count to Downloads
 * as either a styled standalone HTML report or plain UTF-8 TXT (or copies straight to clipboard).
 */
public final class ChatLogExporter {
    private ChatLogExporter() {}

    public static void exportChatSummary(final BaseFragment fragment, final long dialogId) {
        if (fragment == null || dialogId == 0) return;
        final Context ctx = fragment.getParentActivity();
        if (ctx == null) return;
        CharSequence[] opts = {
                "Modern HTML Raporu Kaydet (.html)",
                "Düz Metin Raporu Kaydet (.txt)",
                "Özeti Panoya Kopyala"
        };
        int[] icons = {
                R.drawable.msg_link2,
                R.drawable.msg_download,
                R.drawable.msg_copy
        };
        BottomSheet.Builder sheet = new BottomSheet.Builder(ctx, false, fragment.getResourceProvider());
        sheet.setTitle("Sohbet Raporu Dışa Aktar", true);
        sheet.setItems(opts, icons, (d, which) -> {
            if (which == 0) {
                exportNow(fragment, dialogId, true, false);
            } else if (which == 1) {
                exportNow(fragment, dialogId, false, false);
            } else if (which == 2) {
                exportNow(fragment, dialogId, false, true);
            }
        });
        fragment.showDialog(sheet.create());
    }

    private static void exportNow(final BaseFragment fragment, final long dialogId, final boolean asHtml, final boolean copyOnly) {
        final Context ctx = fragment.getParentActivity();
        if (ctx == null) return;
        if (ChatVaultFragment.isChatLocked(dialogId) && !ChatVaultFragment.isSessionUnlocked(dialogId)) {
            try {
                BulletinFactory.of(fragment).createErrorBulletin("Bu sohbet Kasa kilidiyle korunuyor. Önce kilidi açın.").show();
            } catch (Throwable ignored) {}
            return;
        }
        final Context appCtx = ctx.getApplicationContext();
        final int acc = fragment.getCurrentAccount();
        final MessagesController mc = MessagesController.getInstance(acc);
        String resolvedTitle = "Sohbet " + dialogId;
        if (dialogId > 0) {
            TLRPC.User u = mc.getUser(dialogId);
            if (u != null) resolvedTitle = ContactsController.formatName(u.first_name, u.last_name);
        } else {
            TLRPC.Chat c = mc.getChat(-dialogId);
            if (c != null && !TextUtils.isEmpty(c.title)) resolvedTitle = c.title;
        }
        final String title = resolvedTitle;
        final String nowStr = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(new Date());
        final String note = ChatNotesFragment.getNote(dialogId);
        final boolean locked = ChatVaultFragment.isChatLocked(dialogId);

        Utilities.globalQueue.postRunnable(() -> {
            try {
                int deletedCount = 0;
                List<ReExteraDb.ChatStatEntry> stats = null;

                ReExteraDb db = ReExteraDb.get();
                if (db != null) {
                    ArrayList<Integer> delIds = db.allMessageIdsByDid(dialogId);
                    deletedCount = delIds != null ? delIds.size() : 0;
                    stats = db.getTopSendersSync(dialogId, 25);
                }

                if (copyOnly) {
                    final String txt = buildPlainText(title, dialogId, nowStr, note, deletedCount, locked, stats);
                    AndroidUtilities.runOnUIThread(() -> {
                        if (fragment.isFinished || fragment.getParentActivity() == null) return;
                        AndroidUtilities.addToClipboard(txt);
                        try {
                            BulletinFactory.of(fragment).createCopyBulletin("Sohbet özeti panoya kopyalandı.").show();
                        } catch (Throwable ignored) {}
                    });
                    return;
                }

                String content = asHtml
                        ? buildHtmlReport(title, dialogId, nowStr, note, deletedCount, locked, stats)
                        : buildPlainText(title, dialogId, nowStr, note, deletedCount, locked, stats);
                String ext = asHtml ? ".html" : ".txt";
                String mime = asHtml ? "text/html" : "text/plain";
                final String fileName = "TEStgram_chat_" + Math.abs(dialogId) + "_" + System.currentTimeMillis() + ext;
                byte[] bytes = content.getBytes(StandardCharsets.UTF_8);

                boolean saved = false;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentResolver cr = appCtx.getContentResolver();
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                    values.put(MediaStore.Downloads.MIME_TYPE, mime);
                    values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TEStgram");
                    Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                    if (uri != null) {
                        try (OutputStream os = cr.openOutputStream(uri)) {
                            if (os != null) {
                                os.write(bytes);
                                os.flush();
                                saved = true;
                            }
                        }
                    }
                }
                if (!saved) {
                    File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    File out = new File(dl, fileName);
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        fos.write(bytes);
                        fos.flush();
                    }
                }

                AndroidUtilities.runOnUIThread(() -> {
                    if (fragment.isFinished || fragment.getParentActivity() == null) return;
                    try {
                        BulletinFactory.of(fragment).createSuccessBulletin("Rapor kaydedildi: " + fileName).show();
                    } catch (Throwable ignored) {}
                });
            } catch (final Throwable t) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (fragment.isFinished || fragment.getParentActivity() == null) return;
                    try {
                        BulletinFactory.of(fragment).createErrorBulletin("Dışa aktarma hatası: " + t.getMessage()).show();
                    } catch (Throwable ignored) {}
                });
            }
        });
    }

    private static String buildPlainText(
            String title, long dialogId, String nowStr, String note, int deletedCount, boolean locked,
            List<ReExteraDb.ChatStatEntry> stats
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("TEStgram Sohbet Özeti\n");
        sb.append("========================================\n");
        sb.append("Sohbet: ").append(title).append("\n");
        sb.append("Sohbet ID: ").append(dialogId).append("\n");
        sb.append("Tarih: ").append(nowStr).append("\n\n");
        if (!TextUtils.isEmpty(note)) {
            sb.append("[Özel Sohbet Notu]\n").append(note).append("\n\n");
        }
        sb.append("[Yerel Kayıtlar]\n");
        sb.append("Kaydedilen silinen mesaj sayısı: ").append(deletedCount).append("\n");
        sb.append("Kasa kilidi durumu: ").append(locked ? "Kilitli" : "Açık").append("\n\n");
        if (stats != null && !stats.isEmpty()) {
            sb.append("[En Çok Yazanlar]\n");
            int rank = 1;
            for (ReExteraDb.ChatStatEntry e : stats) {
                sb.append(rank++).append(". ")
                        .append(!TextUtils.isEmpty(e.senderName) ? e.senderName : ("ID " + e.senderId))
                        .append(" — ").append(e.msgCount).append(" mesaj")
                        .append(e.mediaCount > 0 ? (", " + e.mediaCount + " medya") : "")
                        .append(e.spamHits > 0 ? (", " + e.spamHits + " spam") : "")
                        .append("\n");
            }
        }
        return sb.toString();
    }

    private static String buildHtmlReport(
            String title, long dialogId, String nowStr, String note, int deletedCount, boolean locked,
            List<ReExteraDb.ChatStatEntry> stats
    ) {
        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang=\"tr\"><head><meta charset=\"utf-8\">");
        h.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">");
        h.append("<title>TEStgram Rapor — ").append(esc(title)).append("</title>");
        h.append("<style>body{font-family:-apple-system,BlinkMacSystemFont,Roboto,sans-serif;background:#0f172a;color:#e2e8f0;margin:0;padding:20px}");
        h.append(".card{max-width:720px;margin:0 auto 16px;background:#1e293b;border-radius:16px;padding:20px;border:1px solid #334155}");
        h.append("h1{margin:0 0 6px;font-size:20px;color:#38bdf8}h2{margin:0 0 12px;font-size:15px;color:#94a3b8;text-transform:uppercase;letter-spacing:.5px}");
        h.append(".meta{color:#94a3b8;font-size:13px}.grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px;margin-top:14px}");
        h.append(".stat{background:#0f172a;padding:12px;border-radius:12px}.stat b{display:block;font-size:18px;color:#f8fafc}");
        h.append("table{width:100%;border-collapse:collapse;font-size:14px}th,td{text-align:left;padding:8px 10px;border-bottom:1px solid #334155}");
        h.append("th{color:#94a3b8;font-weight:600}.note{white-space:pre-wrap;background:#0f172a;padding:12px;border-radius:10px;line-height:1.5}</style></head><body>");

        h.append("<div class=\"card\"><h1>").append(esc(title)).append("</h1>");
        h.append("<div class=\"meta\">TEStgram Sohbet Raporu · ID: ").append(dialogId).append(" · ").append(esc(nowStr)).append("</div>");
        h.append("<div class=\"grid\"><div class=\"stat\"><span class=\"meta\">Silinen Mesajlar</span><b>").append(deletedCount).append("</b></div>");
        h.append("<div class=\"stat\"><span class=\"meta\">Kasa Kilidi</span><b>").append(locked ? "Kilitli" : "Açık").append("</b></div></div></div>");

        if (!TextUtils.isEmpty(note)) {
            h.append("<div class=\"card\"><h2>Özel Sohbet Notu</h2><div class=\"note\">").append(esc(note)).append("</div></div>");
        }
        if (stats != null && !stats.isEmpty()) {
            h.append("<div class=\"card\"><h2>En Aktif Yazarlar</h2><table><tr><th>#</th><th>Kullanıcı</th><th>Mesaj</th><th>Medya</th><th>Spam</th></tr>");
            int rank = 1;
            for (ReExteraDb.ChatStatEntry e : stats) {
                String nm = !TextUtils.isEmpty(e.senderName) ? e.senderName : ("ID " + e.senderId);
                h.append("<tr><td>").append(rank++).append("</td><td>").append(esc(nm))
                        .append("</td><td>").append(e.msgCount).append("</td><td>").append(e.mediaCount)
                        .append("</td><td>").append(e.spamHits).append("</td></tr>");
            }
            h.append("</table></div>");
        }
        h.append("</body></html>");
        return h.toString();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
