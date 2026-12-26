package ni.shikatu.re_extera.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.webkit.MimeTypeMap;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import ni.shikatu.re_extera.Main;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Full Local Message & Media Editor (never sends anything to Telegram servers):
 *  - Edit existing message text locally
 *  - Replace/attach local Photo, Video, or File on an existing message
 *  - Send a new local-only message (outgoing OR incoming roleplay) with optional media
 */
public final class LocalMessageEditor {
    public static final int REQ_PICK_LOCAL_MEDIA = 7391;

    private static MessageObject pendingTargetMsg;
    private static long pendingDialogId;
    private static boolean pendingIsNew;
    private static boolean pendingOutgoing;
    private static String pendingCaption;
    private static int localMsgSeq = -800000;

    private LocalMessageEditor() {}

    public static void showLocalActionsSheet(final ChatActivity activity, final MessageObject target) {
        if (activity == null || activity.getParentActivity() == null) return;
        final Context ctx = activity.getParentActivity();
        final boolean hasTarget = target != null && target.messageOwner != null;
        final ArrayList<String> opts = new ArrayList<>();
        final ArrayList<Integer> codes = new ArrayList<>();
        if (hasTarget) {
            opts.add("Metni Düzenle (Yerel)");
            codes.add(1);
            opts.add("Fotoğraf / Video / Dosya Değiştir (Yerel)");
            codes.add(2);
        }
        opts.add("Yerel Mesaj Gönder (Ben — Metin)");
        codes.add(3);
        opts.add("Yerel Mesaj Gönder (Karşı Taraf — Rol Yap)");
        codes.add(4);
        opts.add("Yerel Medya Gönder (Ben — Foto/Video/Dosya)");
        codes.add(5);
        opts.add("Yerel Medya Gönder (Karşı Taraf — Rol Yap)");
        codes.add(6);

        new AlertDialog.Builder(ctx)
                .setTitle("Yerel Düzenle / Rol Yap (Test)")
                .setItems(opts.toArray(new String[0]), (d, which) -> {
                    int code = codes.get(which);
                    switch (code) {
                        case 1:
                            showEditTextDialog(activity, target);
                            break;
                        case 2:
                            startMediaPicker(activity, target, activity.getDialogId(), false, target.isOut(), "");
                            break;
                        case 3:
                            showNewTextDialog(activity, true);
                            break;
                        case 4:
                            showNewTextDialog(activity, false);
                            break;
                        case 5:
                            startMediaPicker(activity, null, activity.getDialogId(), true, true, "");
                            break;
                        case 6:
                            startMediaPicker(activity, null, activity.getDialogId(), true, false, "");
                            break;
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static void showEditTextDialog(final ChatActivity activity, final MessageObject msg) {
        final Context ctx = activity.getParentActivity();
        final String cur = msg.messageOwner.message != null
                ? msg.messageOwner.message
                : (msg.caption != null ? msg.caption.toString() : "");
        final EditTextBoldCursor input = makeInput(ctx, cur, "Yeni mesaj metni...");
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 8, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Yerel Düzenle (Test)")
                .setMessage("Yalnızca bu cihazdaki görünümü değiştirir; sunucuya gönderilmez.")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String next = input.getText().toString();
                    if (next.trim().isEmpty()) {
                        AndroidUtilities.shakeView(input);
                        return;
                    }
                    msg.messageOwner.message = next;
                    msg.messageOwner.entities = new ArrayList<>();
                    msg.caption = msg.messageOwner.media != null && !(msg.messageOwner.media instanceof TLRPC.TL_messageMediaEmpty) ? next : null;
                    msg.applyNewText(next);
                    ArrayList<MessageObject> list = new ArrayList<>(1);
                    list.add(msg);
                    NotificationCenter.getInstance(msg.currentAccount)
                            .postNotificationName(NotificationCenter.replaceMessagesObjects, msg.getDialogId(), list, false);
                    showInfo(activity, "Mesaj yalnızca yerel olarak düzenlendi.");
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static void showNewTextDialog(final ChatActivity activity, final boolean outgoing) {
        final Context ctx = activity.getParentActivity();
        final EditTextBoldCursor input = makeInput(ctx, "", outgoing ? "Gönderilecek yerel mesaj..." : "Karşı taraftan gelmiş gibi mesaj...");
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 8, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle(outgoing ? "Yerel Mesaj (Ben)" : "Yerel Mesaj (Karşı Taraf)")
                .setMessage("Yalnızca bu cihazda görünür; Telegram sunucusuna gönderilmez.")
                .setView(wrap)
                .setPositiveButton("Gönder (Yerel)", (d, w) -> {
                    String txt = input.getText().toString().trim();
                    if (txt.isEmpty()) return;
                    insertLocalMessage(activity.getCurrentAccount(), activity.getDialogId(), outgoing, txt, null, null);
                    showInfo(activity, "Yerel mesaj eklendi.");
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private static void startMediaPicker(ChatActivity activity, MessageObject target, long dialogId, boolean isNew, boolean outgoing, String caption) {
        pendingTargetMsg = target;
        pendingDialogId = dialogId;
        pendingIsNew = isNew;
        pendingOutgoing = outgoing;
        pendingCaption = caption;
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            activity.startActivityForResult(intent, REQ_PICK_LOCAL_MEDIA);
        } catch (Throwable t) {
            Main.log("LocalMessageEditor picker error: %s", t.getMessage());
            showInfo(activity, "Dosya seçici açılamadı.");
        }
    }

    public static boolean handleActivityResult(ChatActivity activity, int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_PICK_LOCAL_MEDIA) {
            return false;
        }
        MessageObject target = pendingTargetMsg;
        long dialogId = pendingDialogId != 0 ? pendingDialogId : activity.getDialogId();
        boolean isNew = pendingIsNew;
        boolean outgoing = pendingOutgoing;
        pendingTargetMsg = null;

        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return true;
        }
        try {
            Uri uri = data.getData();
            Context ctx = ApplicationLoader.applicationContext;
            String mime = ctx.getContentResolver().getType(uri);
            String displayName = queryFileName(ctx, uri);
            if (TextUtils.isEmpty(displayName)) {
                String ext = mime != null ? MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) : "bin";
                displayName = "local_" + System.currentTimeMillis() + "." + (ext != null ? ext : "bin");
            }
            if (TextUtils.isEmpty(mime)) {
                mime = "application/octet-stream";
            }
            File dir = new File(ctx.getFilesDir(), "stgram_local_media");
            if (!dir.exists()) dir.mkdirs();
            File localFile = new File(dir, System.currentTimeMillis() + "_" + displayName);
            InputStream is = ctx.getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(localFile);
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) {
                fos.write(buf, 0, n);
            }
            fos.flush();
            fos.close();
            is.close();

            TLRPC.MessageMedia media = buildMedia(localFile, displayName, mime);
            if (isNew || target == null) {
                insertLocalMessage(activity.getCurrentAccount(), dialogId, outgoing, pendingCaption != null ? pendingCaption : "", media, localFile.getAbsolutePath());
                showInfo(activity, "Yerel medya mesajı eklendi.");
            } else {
                target.messageOwner.media = media;
                target.messageOwner.flags |= 512;
                target.messageOwner.attachPath = localFile.getAbsolutePath();
                target.generateThumbs(false);
                target.applyNewText(target.messageOwner.message != null ? target.messageOwner.message : "");
                ArrayList<MessageObject> list = new ArrayList<>(1);
                list.add(target);
                NotificationCenter.getInstance(target.currentAccount)
                        .postNotificationName(NotificationCenter.replaceMessagesObjects, target.getDialogId(), list, false);
                showInfo(activity, "Mesaj medyası yerelde değiştirildi.");
            }
        } catch (Throwable t) {
            Main.log("LocalMessageEditor handleActivityResult error: %s", t.getMessage());
            showInfo(activity, "Medya eklenemedi: " + t.getMessage());
        }
        return true;
    }

    private static TLRPC.MessageMedia buildMedia(File file, String fileName, String mime) {
        if (mime != null && mime.startsWith("image/")) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            int w = opts.outWidth > 0 ? opts.outWidth : 800;
            int h = opts.outHeight > 0 ? opts.outHeight : 800;

            TLRPC.TL_messageMediaPhoto mp = new TLRPC.TL_messageMediaPhoto();
            mp.flags |= 1;
            TLRPC.TL_photo photo = new TLRPC.TL_photo();
            photo.id = -Math.abs(System.currentTimeMillis());
            photo.date = (int) (System.currentTimeMillis() / 1000L);
            photo.file_reference = new byte[0];
            TLRPC.TL_photoSize sz = new TLRPC.TL_photoSize();
            sz.type = "x";
            sz.w = w;
            sz.h = h;
            sz.size = (int) file.length();
            sz.location = new TLRPC.TL_fileLocationUnavailable();
            photo.sizes.add(sz);
            mp.photo = photo;
            return mp;
        }
        TLRPC.TL_messageMediaDocument md = new TLRPC.TL_messageMediaDocument();
        md.flags |= 1;
        TLRPC.TL_document doc = new TLRPC.TL_document();
        doc.id = -Math.abs(System.currentTimeMillis());
        doc.date = (int) (System.currentTimeMillis() / 1000L);
        doc.mime_type = mime != null ? mime : "application/octet-stream";
        doc.size = file.length();
        doc.file_reference = new byte[0];
        TLRPC.TL_documentAttributeFilename fn = new TLRPC.TL_documentAttributeFilename();
        fn.file_name = fileName;
        doc.attributes.add(fn);
        if (mime != null && mime.startsWith("video/")) {
            TLRPC.TL_documentAttributeVideo v = new TLRPC.TL_documentAttributeVideo();
            v.w = 1280;
            v.h = 720;
            v.duration = 10;
            doc.attributes.add(v);
        }
        md.document = doc;
        return md;
    }

    private static void insertLocalMessage(int account, long dialogId, boolean outgoing, String text, TLRPC.MessageMedia media, String attachPath) {
        TLRPC.TL_message msg = new TLRPC.TL_message();
        msg.id = --localMsgSeq;
        msg.out = outgoing;
        msg.date = ConnectionsManager.getInstance(account).getCurrentTime();
        msg.dialog_id = dialogId;
        msg.peer_id = MessagesController.getInstance(account).getPeer(dialogId);
        msg.flags = 256 | (outgoing ? 2 : 0) | (media != null ? 512 : 0);
        TLRPC.TL_peerUser from = new TLRPC.TL_peerUser();
        from.user_id = outgoing ? UserConfig.getInstance(account).getClientUserId() : (dialogId > 0 ? dialogId : UserConfig.getInstance(account).getClientUserId());
        msg.from_id = from;
        msg.message = text != null ? text : "";
        msg.entities = new ArrayList<>();
        if (media != null) {
            msg.media = media;
        }
        if (attachPath != null) {
            msg.attachPath = attachPath;
        }
        MessageObject mo = new MessageObject(account, msg, true, true);
        ArrayList<MessageObject> list = new ArrayList<>(1);
        list.add(mo);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.didReceiveNewMessages, dialogId, list, false, 0);
    }

    private static EditTextBoldCursor makeInput(Context ctx, String initial, String hint) {
        EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setTextSize(16.0f);
        input.setHint(hint);
        input.setSingleLine(false);
        input.setMaxLines(8);
        input.setText(initial);
        input.setSelection(initial.length());
        input.setPadding(AndroidUtilities.dp(12.0f), AndroidUtilities.dp(8.0f), AndroidUtilities.dp(12.0f), AndroidUtilities.dp(8.0f));
        return input;
    }

    private static String queryFileName(Context ctx, Uri uri) {
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                return c.getString(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    private static void showInfo(ChatActivity activity, String text) {
        try {
            BulletinFactory.of(activity).createSimpleBulletin(R.raw.info, text).show();
        } catch (Throwable ignored) {}
    }
}
