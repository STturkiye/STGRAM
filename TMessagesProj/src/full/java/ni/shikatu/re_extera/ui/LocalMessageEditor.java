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
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import ni.shikatu.re_extera.Main;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Full Local Message & Media Editor (never sends anything to Telegram servers):
 *  - Edit existing message text locally (with 1-tap restore to original)
 *  - Replace/attach local Photo, Video, or File on an existing message (with 1-tap restore)
 *  - Send a new local-only message (outgoing OR incoming roleplay) with optional media (removable anytime)
 *  - Reset all local edits & local roleplay messages in a chat
 */
public final class LocalMessageEditor {
    public static final int REQ_PICK_LOCAL_MEDIA = 7391;
    private static final int LOCAL_ID_START = -800000;

    private static final class OriginalSnapshot {
        final String message;
        final ArrayList<TLRPC.MessageEntity> entities;
        final TLRPC.MessageMedia media;
        final String attachPath;
        final int flags;
        final long dialogId;

        OriginalSnapshot(TLRPC.Message src) {
            this.message = src.message;
            this.entities = src.entities != null ? new ArrayList<>(src.entities) : new ArrayList<>();
            this.media = src.media;
            this.attachPath = src.attachPath;
            this.flags = src.flags;
            this.dialogId = src.dialog_id;
        }
    }

    private static final ConcurrentHashMap<String, OriginalSnapshot> snapshots = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Set<Integer>> localFakeIdsByDialog = new ConcurrentHashMap<>();

    private static MessageObject pendingTargetMsg;
    private static long pendingDialogId;
    private static boolean pendingIsNew;
    private static boolean pendingOutgoing;
    private static String pendingCaption;
    private static int localMsgSeq = LOCAL_ID_START;

    private LocalMessageEditor() {}

    private static String makeKey(int account, long dialogId, int msgId) {
        return account + "_" + dialogId + "_" + msgId;
    }

    private static String makeDialogKey(int account, long dialogId) {
        return account + "_" + dialogId;
    }

    private static File getOrigDir() {
        File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "stgram_local_orig");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static File getOrigFile(String key) {
        return new File(getOrigDir(), key + ".tlbin");
    }

    private static File getOrigMetaFile(String key) {
        return new File(getOrigDir(), key + ".meta");
    }

    public static boolean isLocalRoleplayMessage(MessageObject msg) {
        return msg != null && msg.getId() <= LOCAL_ID_START;
    }

    public static boolean hasOriginalSnapshot(MessageObject msg) {
        if (msg == null || msg.messageOwner == null || msg.getId() <= 0) {
            return false;
        }
        String key = makeKey(msg.currentAccount, msg.getDialogId(), msg.getId());
        return snapshots.containsKey(key) || getOrigFile(key).exists();
    }

    public static boolean hasAnyLocalChangesInDialog(int account, long dialogId) {
        String prefix = account + "_" + dialogId + "_";
        for (String k : snapshots.keySet()) {
            if (k.startsWith(prefix)) {
                return true;
            }
        }
        Set<Integer> fakeSet = localFakeIdsByDialog.get(makeDialogKey(account, dialogId));
        if (fakeSet != null && !fakeSet.isEmpty()) {
            return true;
        }
        File[] files = getOrigDir().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().startsWith(prefix) && f.getName().endsWith(".tlbin")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void saveOriginalIfAbsent(MessageObject msg) {
        if (msg == null || msg.messageOwner == null || msg.getId() <= 0) {
            return;
        }
        String key = makeKey(msg.currentAccount, msg.getDialogId(), msg.getId());
        if (snapshots.containsKey(key)) {
            return;
        }
        snapshots.put(key, new OriginalSnapshot(msg.messageOwner));
        try {
            File tlFile = getOrigFile(key);
            if (!tlFile.exists()) {
                SerializedData out = new SerializedData(msg.messageOwner.getObjectSize());
                msg.messageOwner.serializeToStream(out);
                byte[] bytes = out.toByteArray();
                out.cleanup();
                FileOutputStream fos = new FileOutputStream(tlFile);
                fos.write(bytes);
                fos.flush();
                fos.close();
                if (!TextUtils.isEmpty(msg.messageOwner.attachPath)) {
                    FileOutputStream mfos = new FileOutputStream(getOrigMetaFile(key));
                    mfos.write(msg.messageOwner.attachPath.getBytes(StandardCharsets.UTF_8));
                    mfos.flush();
                    mfos.close();
                }
            }
        } catch (Throwable t) {
            Main.log("LocalMessageEditor snapshot save error: %s", t.getMessage());
        }
    }

    public static boolean restoreOriginal(ChatActivity activity, MessageObject msg) {
        if (msg == null || msg.messageOwner == null) {
            return false;
        }
        if (isLocalRoleplayMessage(msg)) {
            return removeLocalRoleplayMessage(activity, msg);
        }
        String key = makeKey(msg.currentAccount, msg.getDialogId(), msg.getId());
        OriginalSnapshot snap = snapshots.remove(key);
        File tlFile = getOrigFile(key);
        File metaFile = getOrigMetaFile(key);
        if (snap != null) {
            msg.messageOwner.message = snap.message;
            msg.messageOwner.entities = new ArrayList<>(snap.entities);
            msg.messageOwner.media = snap.media;
            msg.messageOwner.attachPath = snap.attachPath;
            msg.messageOwner.flags = snap.flags;
            if (snap.dialogId != 0) {
                msg.messageOwner.dialog_id = snap.dialogId;
            }
        } else if (tlFile.exists()) {
            try {
                byte[] bytes = new byte[(int) tlFile.length()];
                FileInputStream fis = new FileInputStream(tlFile);
                int off = 0;
                while (off < bytes.length) {
                    int r = fis.read(bytes, off, bytes.length - off);
                    if (r <= 0) break;
                    off += r;
                }
                fis.close();
                SerializedData in = new SerializedData(bytes);
                TLRPC.Message restoredMsg = TLRPC.Message.TLdeserialize(in, in.readInt32(false), false);
                in.cleanup();
                if (restoredMsg == null) {
                    return false;
                }
                String savedAttach = null;
                if (metaFile.exists()) {
                    byte[] mb = new byte[(int) metaFile.length()];
                    FileInputStream mfis = new FileInputStream(metaFile);
                    int mr = mfis.read(mb);
                    mfis.close();
                    if (mr > 0) {
                        savedAttach = new String(mb, 0, mr, StandardCharsets.UTF_8);
                    }
                }
                msg.messageOwner.message = restoredMsg.message;
                msg.messageOwner.entities = restoredMsg.entities != null ? restoredMsg.entities : new ArrayList<>();
                msg.messageOwner.media = restoredMsg.media;
                msg.messageOwner.attachPath = savedAttach;
                msg.messageOwner.flags = restoredMsg.flags;
            } catch (Throwable t) {
                Main.log("LocalMessageEditor restore disk error: %s", t.getMessage());
                return false;
            }
        } else {
            return false;
        }
        try { tlFile.delete(); } catch (Throwable ignored) {}
        try { metaFile.delete(); } catch (Throwable ignored) {}

        MessageObject fresh = new MessageObject(msg.currentAccount, msg.messageOwner, true, true);
        ArrayList<MessageObject> list = new ArrayList<>(1);
        list.add(fresh);
        NotificationCenter.getInstance(msg.currentAccount)
                .postNotificationName(NotificationCenter.replaceMessagesObjects, msg.getDialogId(), list, false);
        if (activity != null) {
            showInfo(activity, "Mesaj orijinal haline döndürüldü.");
        }
        return true;
    }

    public static boolean removeLocalRoleplayMessage(ChatActivity activity, MessageObject msg) {
        if (msg == null || !isLocalRoleplayMessage(msg)) {
            return false;
        }
        int account = msg.currentAccount;
        long did = msg.getDialogId();
        int mid = msg.getId();
        Set<Integer> fakeSet = localFakeIdsByDialog.get(makeDialogKey(account, did));
        if (fakeSet != null) {
            fakeSet.remove(Integer.valueOf(mid));
        }
        if (activity != null) {
            try {
                activity.removeMessageWithThanos(msg);
            } catch (Throwable ignored) {}
        }
        long channelId = did < 0 ? -did : 0L;
        ArrayList<Integer> ids = new ArrayList<>(Collections.singletonList(Integer.valueOf(mid)));
        NotificationCenter.getInstance(account)
                .postNotificationName(NotificationCenter.messagesDeleted, ids, Long.valueOf(channelId), false, false, false, 0);
        if (activity != null) {
            showInfo(activity, "Yerel test mesajı kaldırıldı.");
        }
        return true;
    }

    public static int resetAllInDialog(ChatActivity activity) {
        if (activity == null) {
            return 0;
        }
        int account = activity.getCurrentAccount();
        long dialogId = activity.getDialogId();
        int changed = 0;
        ArrayList<MessageObject> snapshotMessages = activity.messages != null ? new ArrayList<>(activity.messages) : new ArrayList<>();
        ArrayList<MessageObject> toRemoveFake = new ArrayList<>();
        for (MessageObject mo : snapshotMessages) {
            if (mo == null) continue;
            if (isLocalRoleplayMessage(mo)) {
                toRemoveFake.add(mo);
            } else if (hasOriginalSnapshot(mo)) {
                if (restoreOriginal(null, mo)) {
                    changed++;
                }
            }
        }
        for (MessageObject fake : toRemoveFake) {
            if (removeLocalRoleplayMessage(null, fake)) {
                changed++;
            }
        }
        String prefix = account + "_" + dialogId + "_";
        for (String k : new ArrayList<>(snapshots.keySet())) {
            if (k.startsWith(prefix)) {
                snapshots.remove(k);
            }
        }
        File[] files = getOrigDir().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().startsWith(prefix)) {
                    try { f.delete(); } catch (Throwable ignored) {}
                }
            }
        }
        Set<Integer> fakeSet = localFakeIdsByDialog.remove(makeDialogKey(account, dialogId));
        if (fakeSet != null && !fakeSet.isEmpty()) {
            long channelId = dialogId < 0 ? -dialogId : 0L;
            NotificationCenter.getInstance(account)
                    .postNotificationName(NotificationCenter.messagesDeleted, new ArrayList<>(fakeSet), Long.valueOf(channelId), false, false, false, 0);
        }
        showInfo(activity, changed > 0
                ? ("Sohbetteki " + changed + " yerel değişiklik sıfırlandı.")
                : "Bu sohbette sıfırlanacak yerel değişiklik bulunmadı.");
        return changed;
    }

    public static void showLocalActionsSheet(final ChatActivity activity, final MessageObject target) {
        if (activity == null || activity.getParentActivity() == null) return;
        final Context ctx = activity.getParentActivity();
        final boolean hasTarget = target != null && target.messageOwner != null;
        final ArrayList<String> opts = new ArrayList<>();
        final ArrayList<Integer> iconList = new ArrayList<>();
        final ArrayList<Integer> codes = new ArrayList<>();
        if (hasTarget && hasOriginalSnapshot(target)) {
            opts.add("Orijinal Haline Döndür");
            iconList.add(R.drawable.msg_repeat);
            codes.add(10);
        }
        if (hasTarget && isLocalRoleplayMessage(target)) {
            opts.add("Bu Yerel Test Mesajını Kaldır");
            iconList.add(R.drawable.msg_delete);
            codes.add(11);
        }
        if (hasTarget) {
            opts.add("Metni Düzenle (Yerel)");
            iconList.add(R.drawable.msg_edit);
            codes.add(1);
            opts.add("Fotoğraf / Video / Dosya Değiştir (Yerel)");
            iconList.add(R.drawable.msg_gallery);
            codes.add(2);
        }
        opts.add("Yerel Mesaj Gönder (Ben — Metin)");
        iconList.add(R.drawable.msg_send);
        codes.add(3);
        opts.add("Yerel Mesaj Gönder (Karşı Taraf — Rol Yap)");
        iconList.add(R.drawable.msg_discussion);
        codes.add(4);
        opts.add("Yerel Medya Gönder (Ben — Foto/Video/Dosya)");
        iconList.add(R.drawable.msg_gallery);
        codes.add(5);
        opts.add("Yerel Medya Gönder (Karşı Taraf — Rol Yap)");
        iconList.add(R.drawable.msg_media);
        codes.add(6);
        if (hasAnyLocalChangesInDialog(activity.getCurrentAccount(), activity.getDialogId())) {
            opts.add("Sohbetteki Tüm Yerel Değişiklikleri Sıfırla");
            iconList.add(R.drawable.msg_clear);
            codes.add(12);
        }

        int[] iconsArr = new int[iconList.size()];
        for (int i = 0; i < iconList.size(); i++) iconsArr[i] = iconList.get(i);

        org.telegram.ui.ActionBar.BottomSheet.Builder sheet = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, activity.getResourceProvider());
        sheet.setTitle("Yerel Düzenle / Rol Yap (Test)", true);
        sheet.setItems(opts.toArray(new CharSequence[0]), iconsArr, (d, which) -> {
            int code = codes.get(which);
            switch (code) {
                case 10:
                    restoreOriginal(activity, target);
                    break;
                case 11:
                    removeLocalRoleplayMessage(activity, target);
                    break;
                case 12:
                    resetAllInDialog(activity);
                    break;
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
        });
        activity.showDialog(sheet.create());
    }

    private static void showEditTextDialog(final ChatActivity activity, final MessageObject msg) {
        final Context ctx = activity.getParentActivity();
        final String cur = msg.messageOwner.message != null
                ? msg.messageOwner.message
                : (msg.caption != null ? msg.caption.toString() : "");
        final EditTextBoldCursor input = makeInput(ctx, cur, "Yeni mesaj metni...");
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 8, 24, 0));

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx)
                .setTitle("Yerel Düzenle (Test)")
                .setMessage("Yalnızca bu cihazdaki görünümü değiştirir; istediğiniz an orijinal haline döndürebilirsiniz.")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String next = input.getText().toString();
                    if (next.trim().isEmpty()) {
                        AndroidUtilities.shakeView(input);
                        return;
                    }
                    saveOriginalIfAbsent(msg);
                    msg.messageOwner.message = next;
                    msg.messageOwner.entities = new ArrayList<>();
                    msg.caption = msg.messageOwner.media != null && !(msg.messageOwner.media instanceof TLRPC.TL_messageMediaEmpty) ? next : null;
                    msg.applyNewText(next);
                    ArrayList<MessageObject> list = new ArrayList<>(1);
                    list.add(msg);
                    NotificationCenter.getInstance(msg.currentAccount)
                            .postNotificationName(NotificationCenter.replaceMessagesObjects, msg.getDialogId(), list, false);
                    showInfo(activity, "Mesaj yerel olarak düzenlendi (menüden eski haline döndürülebilir).");
                })
                .setNegativeButton("İptal", null);
        if (hasOriginalSnapshot(msg)) {
            builder.setNeutralButton("Eski Haline Döndür", (d, w) -> restoreOriginal(activity, msg));
        }
        builder.show();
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
                saveOriginalIfAbsent(target);
                target.messageOwner.media = media;
                target.messageOwner.flags |= 512;
                target.messageOwner.attachPath = localFile.getAbsolutePath();
                MessageObject fresh = new MessageObject(target.currentAccount, target.messageOwner, true, true);
                ArrayList<MessageObject> list = new ArrayList<>(1);
                list.add(fresh);
                NotificationCenter.getInstance(target.currentAccount)
                        .postNotificationName(NotificationCenter.replaceMessagesObjects, target.getDialogId(), list, false);
                showInfo(activity, "Mesaj medyası yerelde değiştirildi (menüden eski haline döndürülebilir).");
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
        String dKey = makeDialogKey(account, dialogId);
        Set<Integer> fakeSet = localFakeIdsByDialog.get(dKey);
        if (fakeSet == null) {
            fakeSet = Collections.newSetFromMap(new ConcurrentHashMap<>());
            Set<Integer> prev = localFakeIdsByDialog.putIfAbsent(dKey, fakeSet);
            if (prev != null) fakeSet = prev;
        }
        fakeSet.add(Integer.valueOf(msg.id));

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
