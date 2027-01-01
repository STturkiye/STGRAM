package ni.shikatu.re_extera.hooks.chatactivity.menuhook;

import de.robv.android.xposed.XC_MethodHook;
import ni.shikatu.re_extera.utils.Res;
import java.util.ArrayList;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.hooks.connectionsmanager.SendRequest;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;

public class FillMessageMenu extends XC_MethodHook {
    private final ThreadLocal<TLRPC.Message> modifiedLocal = new ThreadLocal<>();

    @Override
    public void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
        if (!Settings.noForward()) {
            return;
        }
        MessageObject msgObj = param.args != null && param.args.length > 0 && param.args[0] instanceof MessageObject ? (MessageObject) param.args[0] : null;
        if (msgObj != null && msgObj.messageOwner != null && msgObj.messageOwner.noforwards) {
            msgObj.messageOwner.noforwards = false;
            modifiedLocal.set(msgObj.messageOwner);
        }
    }

    @Override
    public void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
        TLRPC.Message modifiedOwner = modifiedLocal.get();
        modifiedLocal.remove();
        if (modifiedOwner != null) {
            modifiedOwner.noforwards = true;
        }
        MessageObject msgObj = (MessageObject) param.args[0];
        ProcessSelectedOption.selectedObject = msgObj;
        ArrayList<Integer> icons = (ArrayList) param.args[1];
        ArrayList<CharSequence> items = (ArrayList) param.args[2];
        ArrayList<Integer> options = (ArrayList) param.args[3];
        int savedOneTimeTtl = ReExteraDb.get() != null ? ReExteraDb.get().getOneTimeTtl(msgObj.getDialogId(), msgObj.getId()) : 0;
        if (savedOneTimeTtl <= 0 && msgObj.messageOwner != null) {
            if (msgObj.messageOwner.media != null && msgObj.messageOwner.media.ttl_seconds > 0) {
                savedOneTimeTtl = msgObj.messageOwner.media.ttl_seconds;
            } else if (msgObj.messageOwner.ttl > 0) {
                savedOneTimeTtl = msgObj.messageOwner.ttl;
            }
        }
        boolean oneTime = savedOneTimeTtl > 0 || msgObj.isSecret() || msgObj.isSecretMedia() || msgObj.isVoiceOnce() || msgObj.isRoundOnce();
        if (oneTime) {
            String ttlLabel;
            if (msgObj.isOut()) {
                ttlLabel = savedOneTimeTtl == Integer.MAX_VALUE || savedOneTimeTtl <= 0
                        ? "Tek seferlik medya (Gönderilen)"
                        : "Süreli medya (" + savedOneTimeTtl + " sn)";
            } else if (Settings.isOneTimeViewedOnServer(msgObj.getDialogId(), msgObj.getId())) {
                ttlLabel = "Tek seferlik (Karşıya bakıldı)";
            } else {
                ttlLabel = savedOneTimeTtl == Integer.MAX_VALUE || savedOneTimeTtl <= 0
                        ? "Tek seferlik: Bakıldı göster"
                        : "Süreli (" + savedOneTimeTtl + " sn): Bakıldı göster";
            }
            icons.add(0, Integer.valueOf(Res.drawable("msg_autodelete", R.drawable.msg_autodelete)));
            items.add(0, ttlLabel);
            options.add(0, Integer.valueOf(ProcessSelectedOption.OPT_ONE_TIME_INFO));
        }
        if (Settings.getSaveEditedMessages() && ReExteraDb.get().messageHasSavedEdits(msgObj)) {
            icons.add(0, Integer.valueOf(Res.drawable("menu_premium_clock", R.drawable.menu_premium_clock)));
            items.add(0, Localization.MESSAGE_HISTORY);
            options.add(0, Integer.valueOf(ProcessSelectedOption.OPT_MESSAGE_HISTORY));
        }
        if (msgObj.isOut() && Settings.getSaveReadDate()) {
            int readDate = ReExteraDb.get().getReadDate(msgObj.getDialogId(), msgObj.getId());
            if (readDate > 0) {
                String timeStr = new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date(readDate * 1000L));
                icons.add(0, Integer.valueOf(Res.drawable("msg_info", R.drawable.msg_info))); // fallback icon
                items.add(0, String.format(Localization.READ_AT, timeStr));
                options.add(0, Integer.valueOf(ProcessSelectedOption.OPT_READ_AT));
            }
        }
        boolean hideReading = Settings.getHideReadingWithGhost() || SendRequest.getCurrentReadingStatus() == -1;
        boolean alwaysRead = SendRequest.getCurrentReadingStatus() == 1;
        int serverReadMax = ni.shikatu.re_extera.utils.ServerReadTracker.get(msgObj.currentAccount, msgObj.getDialogId());
        if (serverReadMax <= 0) {
            try {
                org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(msgObj.currentAccount);
                if (mc != null) {
                    TLRPC.Dialog d = mc.getDialog(msgObj.getDialogId());
                    if (d != null && d.read_inbox_max_id > 0) {
                        serverReadMax = d.read_inbox_max_id;
                    }
                }
            } catch (Throwable ignored) {}
        }
        int markedReadMaxId = Settings.getMarkedReadMsgId(msgObj.getDialogId());
        int effectiveReadMax = Math.max(serverReadMax, markedReadMaxId);
        boolean unreadOnServer = effectiveReadMax > 0
                ? (msgObj.getId() > effectiveReadMax)
                : msgObj.isUnread();
        boolean alreadyMarkedRead = markedReadMaxId > 0 && msgObj.getId() <= markedReadMaxId;
        boolean needsReadButton = !alreadyMarkedRead && !msgObj.isOut() && msgObj.getId() > 0 && (
                ((hideReading && !alwaysRead) && (msgObj.isUnread() || unreadOnServer))
                || (oneTime && (msgObj.isUnread() || unreadOnServer))
        );
        if (needsReadButton) {
            icons.add(0, Integer.valueOf(Res.drawable("msg_markread", R.drawable.msg_markread)));
            items.add(0, Localization.READ_MESSAGE);
            options.add(0, Integer.valueOf(ProcessSelectedOption.OPT_READ_MESSAGE));
        }
        if (Settings.getSaveOneTimeMessages() && oneTime) {
            appendSaveOptions(msgObj, icons, items, options);
        } else if (Settings.noForward()) {
            if (!options.contains(2)) {
                items.add(LocaleController.getString(Res.string("Forward", R.string.Forward)));
                options.add(2);
                icons.add(Integer.valueOf(Res.drawable("msg_forward", R.drawable.msg_forward)));
            }
            if (!options.contains(3) && (msgObj.messageOwner != null && msgObj.messageOwner.message != null || msgObj.caption != null)) {
                items.add(LocaleController.getString(Res.string("Copy", R.string.Copy)));
                options.add(3);
                icons.add(Integer.valueOf(Res.drawable("msg_copy", R.drawable.msg_copy)));
            }
        }
        if (Settings.getShowMessageDetailsInMenu() && !options.contains(ProcessSelectedOption.OPT_MESSAGE_DETAILS)) {
            icons.add(Integer.valueOf(Res.drawable("msg_info", R.drawable.msg_info)));
            items.add(Localization.MESSAGE_DETAILS);
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_MESSAGE_DETAILS));
        }
        if (msgObj.messageOwner != null && !org.telegram.messenger.DialogObject.isUserDialog(msgObj.getDialogId())
                && !options.contains(ProcessSelectedOption.OPT_SEARCH_FROM_USER)) {
            long senderId = MessageObject.getFromChatId(msgObj.messageOwner);
            if (senderId > 0) {
                icons.add(Integer.valueOf(Res.drawable("msg_search", R.drawable.msg_search)));
                items.add("Bu Kişinin Mesajlarını Ara");
                options.add(Integer.valueOf(ProcessSelectedOption.OPT_SEARCH_FROM_USER));
            }
        }
        if (msgObj.messageOwner != null && msgObj.getId() > 0 && !options.contains(ProcessSelectedOption.OPT_COPY_MSG_LINK)) {
            icons.add(Integer.valueOf(Res.drawable("msg_link2", R.drawable.msg_link2)));
            items.add("Mesaj Bağlantısı / ID Kopyala");
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_COPY_MSG_LINK));
        }
        if (msgObj.messageOwner != null && !options.contains(ProcessSelectedOption.OPT_BOOKMARK)) {
            icons.add(Integer.valueOf(Res.drawable("msg_fave", R.drawable.msg_fave)));
            items.add("Yer İmine Kaydet");
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_BOOKMARK));
        }
        boolean hasTextForTools = (msgObj.messageOwner != null && msgObj.messageOwner.message != null && !msgObj.messageOwner.message.isEmpty())
                || (msgObj.caption != null && msgObj.caption.length() > 0)
                || (msgObj.messageText != null && msgObj.messageText.length() > 0);
        if (hasTextForTools && !options.contains(ProcessSelectedOption.OPT_QUICK_TRANSLATE)) {
            icons.add(Integer.valueOf(Res.drawable("msg_translate", R.drawable.msg_translate)));
            items.add("Hızlı Çevir (Ücretsiz)");
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_QUICK_TRANSLATE));
        }
        if (hasTextForTools && !options.contains(ProcessSelectedOption.OPT_FORWARD_NO_QUOTE)) {
            icons.add(Integer.valueOf(Res.drawable("msg_forward", R.drawable.msg_forward)));
            items.add("Alıntısız İlet (İsimsiz)");
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_FORWARD_NO_QUOTE));
        }
        String rawCipherCheck = msgObj.messageOwner != null && msgObj.messageOwner.message != null
                ? msgObj.messageOwner.message
                : (msgObj.messageText != null ? msgObj.messageText.toString() : null);
        if (ni.shikatu.re_extera.utils.QuickCipherHelper.containsEncryptedPayload(rawCipherCheck)
                && !options.contains(ProcessSelectedOption.OPT_DECRYPT_TEXT)) {
            icons.add(Integer.valueOf(Res.drawable("msg_secret", R.drawable.msg_secret)));
            items.add("Şifreli Metni Çöz (AES-256)");
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_DECRYPT_TEXT));
        }
        if (msgObj.messageOwner != null && !options.contains(ProcessSelectedOption.OPT_LOCAL_RESTORE)) {
            if (ni.shikatu.re_extera.ui.LocalMessageEditor.hasOriginalSnapshot(msgObj)) {
                icons.add(Integer.valueOf(Res.drawable("msg_repeat", R.drawable.msg_repeat)));
                items.add("Orijinal Haline Döndür");
                options.add(Integer.valueOf(ProcessSelectedOption.OPT_LOCAL_RESTORE));
            } else if (ni.shikatu.re_extera.ui.LocalMessageEditor.isLocalRoleplayMessage(msgObj)) {
                icons.add(Integer.valueOf(Res.drawable("msg_delete", R.drawable.msg_delete)));
                items.add("Yerel Test Mesajını Kaldır");
                options.add(Integer.valueOf(ProcessSelectedOption.OPT_LOCAL_RESTORE));
            }
        }
        if (Settings.isLocalMessageEditActive() && msgObj.messageOwner != null && !options.contains(ProcessSelectedOption.OPT_LOCAL_EDIT)) {
            icons.add(Integer.valueOf(Res.drawable("msg_edit", R.drawable.msg_edit)));
            items.add("Yerel Düzenle / Rol Yap (Test)");
            options.add(Integer.valueOf(ProcessSelectedOption.OPT_LOCAL_EDIT));
        }
        if (Settings.getFiltersEnabled() && (msgObj.messageOwner != null && msgObj.messageOwner.message != null || msgObj.messageText != null)) {
            if (Settings.getShowCheckFiltersInMenu()) {
                icons.add(Integer.valueOf(Res.drawable("msg_search", R.drawable.msg_search)));
                items.add(Localization.TEST_FILTERS_MESSAGE_MENU);
                options.add(Integer.valueOf(ProcessSelectedOption.OPT_CHECK_FILTERS));
            }
            if (Settings.getShowAddToFiltersInMenu()) {
                icons.add(Integer.valueOf(Res.drawable("msg_add", R.drawable.msg_add)));
                items.add(Localization.ADD_TO_FILTERS);
                options.add(Integer.valueOf(ProcessSelectedOption.OPT_ADD_TO_FILTERS));
            }
        }
    }

    private static void appendSaveOptions(MessageObject msgObj, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        if (!options.contains(2)) {
            items.add(LocaleController.getString(Res.string("Forward", R.string.Forward)));
            options.add(2);
            icons.add(Integer.valueOf(Res.drawable("msg_forward", R.drawable.msg_forward)));
        }
        if (msgObj.isVideo()) {
            addSaveEntry(items, options, icons, Res.string("SaveToGallery", R.string.SaveToGallery), 4, Res.drawable("msg_gallery", R.drawable.msg_gallery));
            addSaveEntry(items, options, icons, Res.string("ShareFile", R.string.ShareFile), 6, Res.drawable("msg_shareout", R.drawable.msg_shareout));
            return;
        }
        if (msgObj.isMusic()) {
            addSaveEntry(items, options, icons, Res.string("SaveToMusic", R.string.SaveToMusic), 10, Res.drawable("msg_download", R.drawable.msg_download));
            addSaveEntry(items, options, icons, Res.string("ShareFile", R.string.ShareFile), 6, Res.drawable("msg_shareout", R.drawable.msg_shareout));
        } else {
            if (msgObj.getDocument() != null) {
                if (MessageObject.isNewGifDocument(msgObj.getDocument())) {
                    addSaveEntry(items, options, icons, Res.string("SaveToGIFs", R.string.SaveToGIFs), 11, Res.drawable("msg_gif", R.drawable.msg_gif));
                }
                addSaveEntry(items, options, icons, Res.string("SaveToDownloads", R.string.SaveToDownloads), 10, Res.drawable("msg_download", R.drawable.msg_download));
                addSaveEntry(items, options, icons, Res.string("ShareFile", R.string.ShareFile), 6, Res.drawable("msg_shareout", R.drawable.msg_shareout));
                return;
            }
            addSaveEntry(items, options, icons, Res.string("SaveToGallery", R.string.SaveToGallery), 4, Res.drawable("msg_gallery", R.drawable.msg_gallery));
        }
    }

    private static void addSaveEntry(ArrayList<CharSequence> items, ArrayList<Integer> options, ArrayList<Integer> icons, int labelRes, int optionId, int iconRes) {
        if (options.contains(Integer.valueOf(optionId))) {
            return;
        }
        items.add(LocaleController.getString(labelRes));
        options.add(Integer.valueOf(optionId));
        icons.add(Integer.valueOf(iconRes));
    }
}
