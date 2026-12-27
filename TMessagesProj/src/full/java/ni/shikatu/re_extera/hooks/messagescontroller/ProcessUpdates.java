package ni.shikatu.re_extera.hooks.messagescontroller;

import androidx.collection.LongSparseArray;
import de.robv.android.xposed.XC_MethodHook;
import java.util.ArrayList;
import java.util.Iterator;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.utils.AccountUtils;
import ni.shikatu.re_extera.utils.InternalUtils;
import ni.shikatu.re_extera.utils.MessageUtils;
import ni.shikatu.re_extera.utils.ServerReadTracker;
import ni.shikatu.re_extera.utils.ShadowbanCache;
import ni.shikatu.re_extera.hooks.userconfig.isPremium;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;

public class ProcessUpdates extends XC_MethodHook {
    private final ReExteraDb redb = ReExteraDb.get();
    private static final java.util.concurrent.atomic.AtomicBoolean isStatusUpdateQueued = new java.util.concurrent.atomic.AtomicBoolean(false);
    public static final java.util.Set<Integer> serverDeletedMessageIds = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<Integer, Boolean>());
    private static final java.util.Set<Long> autoMutedUnknownDialogs = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<Long, Boolean>());

    public void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
        try {
            if (param.args == null || param.args.length == 0 || !(param.args[0] instanceof TLRPC.Updates)) {
                return;
            }
            int currentAccount = AccountUtils.getCurrentAccount(param.thisObject);
            TLRPC.Updates updates = (TLRPC.Updates) param.args[0];
            LongSparseArray<ArrayList<Integer>> channelDeleted = new LongSparseArray<>();
            if (updates instanceof org.telegram.tgnet.TLRPC.TL_updateShortMessage) {
                org.telegram.tgnet.TLRPC.TL_updateShortMessage shortMsg = (org.telegram.tgnet.TLRPC.TL_updateShortMessage) updates;
                if (ni.shikatu.re_extera.settings.Settings.getSaveLastOnline() && shortMsg.user_id > 0 && shortMsg.date > 0) {
                    ReExteraDb.get().saveLastOnlineAsync(shortMsg.user_id, shortMsg.date);
                    triggerUIUpdate(currentAccount);
                }
            } else if (updates instanceof org.telegram.tgnet.TLRPC.TL_updateShortChatMessage) {
                org.telegram.tgnet.TLRPC.TL_updateShortChatMessage shortChatMsg = (org.telegram.tgnet.TLRPC.TL_updateShortChatMessage) updates;
                if (ni.shikatu.re_extera.settings.Settings.getSaveLastOnline() && shortChatMsg.from_id > 0 && shortChatMsg.date > 0) {
                    ReExteraDb.get().saveLastOnlineAsync(shortChatMsg.from_id, shortChatMsg.date);
                    triggerUIUpdate(currentAccount);
                }
            } else if (updates.update != null) {
                processSingleUpdate(updates.update, channelDeleted, currentAccount, null);
            } else if (updates.updates != null) {
                android.util.SparseArray<Long> midToDid = new android.util.SparseArray<>();
                for (TLRPC.Update update : updates.updates) {
                    if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) {
                        org.telegram.tgnet.tl.TL_update.TL_updateNewMessage nm = (org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) update;
                        if (nm.message != null) {
                            preserveOneTimeMessage(nm.message);
                            recordMessageAnalytics(currentAccount, nm.message);
                            midToDid.put(nm.message.id, MessageUtils.getDialogIdFromMessage(nm.message));
                        }
                    } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) {
                        org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage ncm = (org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) update;
                        if (ncm.message != null) {
                            preserveOneTimeMessage(ncm.message);
                            recordMessageAnalytics(currentAccount, ncm.message);
                            midToDid.put(ncm.message.id, MessageUtils.getDialogIdFromMessage(ncm.message));
                        }
                    } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) {
                        preserveOneTimeMessage(((org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) update).message);
                    } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage) {
                        preserveOneTimeMessage(((org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage) update).message);
                    }
                }
                for (TLRPC.Update update : updates.updates) {
                    processSingleUpdate(update, channelDeleted, currentAccount, midToDid);
                }
            }
            flushChannelDeleted(channelDeleted, currentAccount);
            param.args[0] = updates;
        } catch (Throwable t) {
            Main.log("ProcessUpdates.beforeHookedMethod error: %s", t.getMessage());
        }
    }

    @Override
    public void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
        try {
            if (!ni.shikatu.re_extera.settings.Settings.getLocalPremium()) {
                return;
            }
            isPremium.refresh(AccountUtils.getCurrentAccount(param.thisObject));
        } catch (Throwable t) {
            Main.log("ProcessUpdates.afterHookedMethod error: %s", t.getMessage());
        }
    }

    public static void preserveOneTimeMessage(Object update) {
        if (!ni.shikatu.re_extera.settings.Settings.getSaveOneTimeMessages()) {
            return;
        }
        if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) {
            preserveOneTimeMessage(((org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) update).message);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) {
            preserveOneTimeMessage(((org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) update).message);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) {
            preserveOneTimeMessage(((org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) update).message);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage) {
            preserveOneTimeMessage(((org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage) update).message);
        } else if (update instanceof TLRPC.Message) {
            TLRPC.Message message = (TLRPC.Message) update;
            long did = MessageUtils.getDialogIdFromMessage(message);
            boolean isMediaEmpty = message.media == null
                    || message.media instanceof TLRPC.TL_messageMediaEmpty
                    || (message.media instanceof TLRPC.TL_messageMediaPhoto
                        && (message.media.photo == null || message.media.photo instanceof TLRPC.TL_photoEmpty))
                    || (message.media instanceof TLRPC.TL_messageMediaDocument
                        && (message.media.document == null || message.media.document instanceof TLRPC.TL_documentEmpty))
                    || message.media.photo instanceof TLRPC.TL_photoEmpty
                    || message.media.document instanceof TLRPC.TL_documentEmpty;
            int origTtl = 0;
            if (message.media != null && message.media.ttl_seconds > 0) {
                origTtl = message.media.ttl_seconds;
            } else if (message.ttl > 0) {
                origTtl = message.ttl;
            }

            ReExteraDb db = ReExteraDb.get();
            if (isMediaEmpty) {
                if (db != null && did != 0 && message.id > 0 && db.getOneTimeTtl(did, message.id) > 0) {
                    TLRPC.MessageMedia restored = db.getSavedOneTimeMediaSync(did, message.id);
                    if (restored != null) {
                        message.media = restored;
                        message.ttl = 0;
                        message.media.ttl_seconds = 0;
                    }
                }
                return;
            }

            if (origTtl > 0) {
                if (db != null && did != 0 && message.id > 0) {
                    db.saveOneTimeMedia(did, message.id, origTtl, message.media);
                }
                if (!message.out) {
                    message.ttl = 0;
                    if (message.media != null) {
                        message.media.ttl_seconds = 0;
                    }
                }
            }
        }
    }

    public static void recordMessageAnalytics(int currentAccount, TLRPC.Message message) {
        if (message == null || message.id <= 0) {
            return;
        }
        boolean trackStats = ni.shikatu.re_extera.settings.Settings.getTrackChatStats();
        boolean trackMentions = ni.shikatu.re_extera.settings.Settings.getTrackMentions();
        boolean autoReply = ni.shikatu.re_extera.settings.Settings.getAutoReplyEnabled();
        boolean kwAlerts = ni.shikatu.re_extera.settings.Settings.getKeywordAlertsEnabled();
        boolean autoMute = ni.shikatu.re_extera.settings.Settings.getAutoMuteUnknown();
        if (!trackStats && !trackMentions && !autoReply && !kwAlerts && !autoMute) {
            return;
        }
        try {
            ReExteraDb db = ReExteraDb.get();
            if (db == null) {
                return;
            }
            long did = MessageUtils.getDialogIdFromMessage(message);
            if (did == 0) {
                return;
            }
            org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(currentAccount);
            long senderId = 0;
            if (message.from_id != null) {
                senderId = org.telegram.messenger.MessageObject.getFromChatId(message);
            } else if (!message.out && did > 0) {
                senderId = did;
            } else if (message.out) {
                senderId = org.telegram.messenger.UserConfig.getInstance(currentAccount).getClientUserId();
            }
            String senderName = resolvePeerName(mc, senderId);
            String chatTitle = resolvePeerName(mc, did);
            boolean hasMedia = message.media != null && !(message.media instanceof TLRPC.TL_messageMediaEmpty);
            String text = message.message != null ? message.message : "";
            int date = message.date > 0 ? message.date : (int) (System.currentTimeMillis() / 1000L);

            if (ni.shikatu.re_extera.settings.Settings.getTrackChatStats() && senderId != 0) {
                db.recordChatMessageStatAsync(did, senderId, senderName, hasMedia, text, date);
            }

            if (ni.shikatu.re_extera.settings.Settings.getTrackMentions() && !message.out) {
                boolean isMention = message.mentioned;
                if (!isMention && !text.isEmpty()) {
                    TLRPC.User me = org.telegram.messenger.UserConfig.getInstance(currentAccount).getCurrentUser();
                    if (me != null && me.username != null && !me.username.isEmpty()) {
                        if (text.toLowerCase(java.util.Locale.ROOT).contains("@" + me.username.toLowerCase(java.util.Locale.ROOT))) {
                            isMention = true;
                        }
                    }
                }
                if (isMention) {
                    String preview = !text.isEmpty() ? text : (hasMedia ? "[Medya]" : "");
                    db.recordMentionAsync(did, message.id, senderId, senderName, chatTitle, preview, date);
                }
            }
            ni.shikatu.re_extera.ui.AutoReplyFragment.maybeHandleIncoming(currentAccount, did, message, text);
            if (!message.out && !text.isEmpty()) {
                ni.shikatu.re_extera.ui.KeywordAlertsFragment.scanIncoming(did, message.id, senderName, chatTitle, text, date);
            }
            maybeAutoMuteUnknown(currentAccount, did, message);
        } catch (Throwable t) {
            Main.log("recordMessageAnalytics error: %s", t.getMessage());
        }
    }

    private static void maybeAutoMuteUnknown(int currentAccount, long did, TLRPC.Message message) {
        if (!ni.shikatu.re_extera.settings.Settings.getAutoMuteUnknown()) {
            return;
        }
        if (message == null || message.out || did <= 0 || did == 777000L) {
            return;
        }
        try {
            long selfId = org.telegram.messenger.UserConfig.getInstance(currentAccount).getClientUserId();
            if (did == selfId || autoMutedUnknownDialogs.contains(did)) {
                return;
            }
            MessagesController mc = MessagesController.getInstance(currentAccount);
            TLRPC.User u = mc.getUser(did);
            if (u == null || u.contact || u.mutual_contact || u.bot || u.support) {
                return;
            }
            if (!mc.isDialogMuted(did, 0)) {
                autoMutedUnknownDialogs.add(did);
                org.telegram.messenger.NotificationsController.getInstance(currentAccount).muteDialog(did, 0, true);
            }
        } catch (Throwable ignored) {}
    }

    private static String resolvePeerName(org.telegram.messenger.MessagesController mc, long id) {
        if (mc == null || id == 0) {
            return "";
        }
        try {
            if (id > 0) {
                TLRPC.User u = mc.getUser(id);
                if (u != null) {
                    return org.telegram.messenger.ContactsController.formatName(u.first_name, u.last_name);
                }
            } else {
                TLRPC.Chat c = mc.getChat(-id);
                if (c != null && c.title != null) {
                    return c.title;
                }
            }
        } catch (Throwable ignored) {}
        return String.valueOf(id);
    }

    private void flushChannelDeleted(LongSparseArray<ArrayList<Integer>> channelDeleted, final int currentAccount) {
        for (int i = 0; i < channelDeleted.size(); i++) {
            final ArrayList<Integer> ids = (ArrayList) channelDeleted.valueAt(i);
            if (ids != null && !ids.isEmpty()) {
                serverDeletedMessageIds.addAll(ids);
            }
        }
    }

    private static void triggerUIUpdate(int currentAccount) {
        final int currentAccountFinal = currentAccount;
        if (isStatusUpdateQueued.compareAndSet(false, true)) {
            org.telegram.messenger.AndroidUtilities.runOnUIThread(new Runnable() {
                @Override
                public void run() {
                    isStatusUpdateQueued.set(false);
                    org.telegram.messenger.NotificationCenter.getInstance(currentAccountFinal).postNotificationName(
                            org.telegram.messenger.NotificationCenter.updateInterfaces,
                            Integer.valueOf(org.telegram.messenger.MessagesController.UPDATE_MASK_STATUS)
                    );
                }
            }, 1000);
        }
    }

    private boolean processSingleUpdate(TLRPC.Update update, LongSparseArray<ArrayList<Integer>> channelDeleted, int currentAccount, android.util.SparseArray<Long> midToDid) {
        if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) {
            org.telegram.tgnet.tl.TL_update.TL_updateEditMessage edit = (org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) update;
            processEditedMessage(edit.message, currentAccount);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage) {
            org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage edit2 = (org.telegram.tgnet.tl.TL_update.TL_updateEditChannelMessage) update;
            processEditedMessage(edit2.message, currentAccount);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateDeleteMessages) {
            org.telegram.tgnet.tl.TL_update.TL_updateDeleteMessages del = (org.telegram.tgnet.tl.TL_update.TL_updateDeleteMessages) update;
            processDeleteMessages(del, currentAccount, midToDid);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateDeleteChannelMessages) {
            org.telegram.tgnet.tl.TL_update.TL_updateDeleteChannelMessages del2 = (org.telegram.tgnet.tl.TL_update.TL_updateDeleteChannelMessages) update;
            processDeleteChannelMessages(del2, channelDeleted);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) {
            org.telegram.tgnet.tl.TL_update.TL_updateNewMessage newMsg = (org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) update;
            if (shadowbanFilterHideDialog(newMsg.message)) {
                TLRPC.TL_messageEmpty empty = new TLRPC.TL_messageEmpty();
                if (newMsg.message != null) {
                    empty.id = newMsg.message.id;
                    empty.peer_id = newMsg.message.peer_id;
                }
                newMsg.message = empty;
            }
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) {
            org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage newMsg2 = (org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) update;
            if (shadowbanFilterHideInGroups(newMsg2.message)) {
                TLRPC.TL_messageEmpty empty2 = new TLRPC.TL_messageEmpty();
                if (newMsg2.message != null) {
                    empty2.id = newMsg2.message.id;
                    empty2.peer_id = newMsg2.message.peer_id;
                }
                newMsg2.message = empty2;
            }
        }

        if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateReadHistoryInbox) {
            org.telegram.tgnet.tl.TL_update.TL_updateReadHistoryInbox inbox = (org.telegram.tgnet.tl.TL_update.TL_updateReadHistoryInbox) update;
            long did = org.telegram.messenger.DialogObject.getPeerDialogId(inbox.peer);
            ServerReadTracker.update(currentAccount, did, inbox.max_id);
            MessageUtils.forceUpdateAllVisibleViews(currentAccount, did);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateReadChannelInbox) {
            org.telegram.tgnet.tl.TL_update.TL_updateReadChannelInbox inbox2 = (org.telegram.tgnet.tl.TL_update.TL_updateReadChannelInbox) update;
            long did = -inbox2.channel_id;
            ServerReadTracker.update(currentAccount, did, inbox2.max_id);
            MessageUtils.forceUpdateAllVisibleViews(currentAccount, did);
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateReadHistoryOutbox) {
            org.telegram.tgnet.tl.TL_update.TL_updateReadHistoryOutbox outbox = (org.telegram.tgnet.tl.TL_update.TL_updateReadHistoryOutbox) update;
            long did = org.telegram.messenger.DialogObject.getPeerDialogId(outbox.peer);
            if (ni.shikatu.re_extera.settings.Settings.getSaveReadDate()) {
                ReExteraDb.get().saveReadEventAsync(did, outbox.max_id);
            }
            if (ni.shikatu.re_extera.settings.Settings.getSaveLastOnline() && did > 0) {
                int now = (int) (System.currentTimeMillis() / 1000L);
                ReExteraDb.get().saveLastOnlineAsync(did, now);
                triggerUIUpdate(currentAccount);
            }
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateReadChannelOutbox) {
            org.telegram.tgnet.tl.TL_update.TL_updateReadChannelOutbox outbox2 = (org.telegram.tgnet.tl.TL_update.TL_updateReadChannelOutbox) update;
            long did = -outbox2.channel_id;
            if (ni.shikatu.re_extera.settings.Settings.getSaveReadDate()) {
                ReExteraDb.get().saveReadEventAsync(did, outbox2.max_id);
            }
        } else if (update instanceof org.telegram.tgnet.tl.TL_update.TL_updateEncryptedMessagesRead) {
            org.telegram.tgnet.tl.TL_update.TL_updateEncryptedMessagesRead readEncrypted = (org.telegram.tgnet.tl.TL_update.TL_updateEncryptedMessagesRead) update;
            if (ni.shikatu.re_extera.settings.Settings.getSaveLastOnline()) {
                TLRPC.EncryptedChat chat = MessagesController.getInstance(currentAccount).getEncryptedChat(readEncrypted.chat_id);
                if (chat != null && chat.user_id > 0) {
                    int now = (int) (System.currentTimeMillis() / 1000L);
                    ReExteraDb.get().saveLastOnlineAsync(chat.user_id, now);
                    triggerUIUpdate(currentAccount);
                }
            }
        }
        recordLastOnlineFromUpdate(currentAccount, update);
        return true;
    }

    public static void recordLastOnlineFromUpdate(int currentAccount, Object update) {
        if (!ni.shikatu.re_extera.settings.Settings.getSaveLastOnline() || !(update instanceof TLRPC.Update)) {
            return;
        }
        TLRPC.Update typedUpdate = (TLRPC.Update) update;
        if (typedUpdate instanceof org.telegram.tgnet.tl.TL_update.TL_updateUserStatus) {
            org.telegram.tgnet.tl.TL_update.TL_updateUserStatus statusUpdate = (org.telegram.tgnet.tl.TL_update.TL_updateUserStatus) typedUpdate;
            if (statusUpdate.status instanceof TLRPC.TL_userStatusOffline) {
                saveLastOnline(currentAccount, statusUpdate.user_id, ((TLRPC.TL_userStatusOffline) statusUpdate.status).expires);
            } else if (statusUpdate.status instanceof TLRPC.TL_userStatusOnline) {
                saveLastOnline(currentAccount, statusUpdate.user_id, (int) (System.currentTimeMillis() / 1000L));
            }
            return;
        }

        long onlineUserId = 0;
        int onlineDate = 0;
        if (typedUpdate instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) {
            TLRPC.Message message = ((org.telegram.tgnet.tl.TL_update.TL_updateNewMessage) typedUpdate).message;
            if (isIncomingMessage(message)) {
                onlineUserId = getFromId(message);
                onlineDate = message.date;
            }
        } else if (typedUpdate instanceof org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) {
            TLRPC.Message message = ((org.telegram.tgnet.tl.TL_update.TL_updateNewChannelMessage) typedUpdate).message;
            if (isIncomingMessage(message)) {
                onlineUserId = getFromId(message);
                onlineDate = message.date;
            }
        } else if (typedUpdate instanceof org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) {
            TLRPC.Message message = ((org.telegram.tgnet.tl.TL_update.TL_updateEditMessage) typedUpdate).message;
            if (isIncomingMessage(message) && message.edit_date > 0) {
                onlineUserId = getFromId(message);
                onlineDate = message.edit_date;
            }
        } else if (typedUpdate instanceof org.telegram.tgnet.tl.TL_update.TL_updateUserTyping) {
            onlineUserId = ((org.telegram.tgnet.tl.TL_update.TL_updateUserTyping) typedUpdate).user_id;
            onlineDate = (int) (System.currentTimeMillis() / 1000L);
        } else if (typedUpdate instanceof org.telegram.tgnet.tl.TL_update.TL_updateChatUserTyping) {
            org.telegram.tgnet.tl.TL_update.TL_updateChatUserTyping typing = (org.telegram.tgnet.tl.TL_update.TL_updateChatUserTyping) typedUpdate;
            onlineUserId = typing.from_id != null ? typing.from_id.user_id : 0;
            onlineDate = (int) (System.currentTimeMillis() / 1000L);
        }
        saveLastOnline(currentAccount, onlineUserId, onlineDate);
    }

    private static boolean isIncomingMessage(TLRPC.Message message) {
        return message != null && !(message instanceof TLRPC.TL_messageEmpty) && !message.out;
    }

    private static void saveLastOnline(int currentAccount, long userId, int timestamp) {
        if (userId > 0 && timestamp > 0) {
            ReExteraDb.get().saveLastOnlineAsync(userId, timestamp);
            triggerUIUpdate(currentAccount);
        }
    }

    private boolean shadowbanFilterHideDialog(TLRPC.Message message) {
        if (message == null) {
            return false;
        }
        long fromId = getFromId(message);
        if (fromId <= 0 || !ShadowbanCache.shouldHideDialog(fromId)) {
            return false;
        }
        Main.log("ProcessUpdates: filtered new message from shadowbanned user %d", Long.valueOf(fromId));
        return true;
    }

    private boolean shadowbanFilterHideInGroups(TLRPC.Message message) {
        if (message == null) {
            return false;
        }
        long fromId = getFromId(message);
        if (fromId <= 0 || !ShadowbanCache.shouldHideInGroups(fromId)) {
            return false;
        }
        Main.log("ProcessUpdates: filtered channel message from shadowbanned user %d", Long.valueOf(fromId));
        return true;
    }

    private static long getFromId(TLRPC.Message message) {
        if (message.from_id instanceof TLRPC.TL_peerUser) {
            return message.from_id.user_id;
        }
        return 0L;
    }

    private void processEditedMessage(final TLRPC.Message message, final int currentAccount) {
        if (message == null || message.out) {
            return;
        }
        final long did = MessageUtils.getDialogIdFromMessage(message);
        if (did == 0) {
            return;
        }
        if (!ni.shikatu.re_extera.settings.Settings.getSaveBotChats()) {
            org.telegram.tgnet.TLRPC.User user = org.telegram.messenger.MessagesController.getInstance(currentAccount).getUser(did);
            if (user != null && user.bot) {
                return;
            }
        }
        this.redb.postToDbThread(new Runnable() {
            @Override
            public void run() {
                MessageObject oldObj = MessageUtils.getStoredMessage(currentAccount, did, message.id);
                if (oldObj != null && !oldObj.isOut() && oldObj.messageOwner != null) {
                    String oldText = oldObj.messageOwner.message != null ? oldObj.messageOwner.message : "";
                    String newText = message.message != null ? message.message : "";
                    boolean textChanged = !oldText.equals(newText);
                    boolean editDateChanged = message.edit_date != 0 && message.edit_date != oldObj.messageOwner.edit_date;
                    boolean mediaChanged = (oldObj.messageOwner.media == null && message.media != null) ||
                                           (oldObj.messageOwner.media != null && message.media == null);
                    if (textChanged || editDateChanged || mediaChanged) {
                        if (!redb.messageHasSavedEdits(did, message.id)) {
                            redb.saveOriginalMessageAsync(did, message.id, oldObj.messageOwner);
                        }
                        redb.saveNewVersionMessageAsync(did, message.id, message);
                    }
                }
            }
        });
    }

    private void processDeleteMessages(org.telegram.tgnet.tl.TL_update.TL_updateDeleteMessages update, final int currentAccount, android.util.SparseArray<Long> midToDid) {
        if (update.messages == null) {
            return;
        }
        serverDeletedMessageIds.addAll(update.messages);
    }

    private void processDeleteScheduledMessages(org.telegram.tgnet.tl.TL_update.TL_updateDeleteScheduledMessages update, int currentAccount) {
        long dialogId = DialogObject.getPeerDialogId(update.peer);
        // update.sent_messages = IDs of the NEW real messages that were just delivered
        //   from the scheduled list — these must NOT be deleted, they are live messages.
        // update.messages     = IDs of the scheduled-slot entries being removed.
        //   Only these should be saved as "deleted scheduled messages".
        if (update.sent_messages != null && !update.sent_messages.isEmpty()) {
            Main.log("processDeleteScheduledMessages: ignoring %d sent_messages (live) for did=%d",
                    update.sent_messages.size(), dialogId);
        }
        if (update.messages == null || update.messages.isEmpty()) {
            return;
        }
        ArrayList<Integer> toDelete = new ArrayList<>(update.messages);
        Main.log("processDeleteScheduledMessages: saving %d deleted scheduled ids for did=%d", toDelete.size(), dialogId);
        InternalUtils.deleteMessages(currentAccount, dialogId, toDelete, true);
    }

    private void processDeleteChannelMessages(org.telegram.tgnet.tl.TL_update.TL_updateDeleteChannelMessages update, LongSparseArray<ArrayList<Integer>> channelDeleted) {
        if (update.messages == null || update.messages.isEmpty()) {
            return;
        }
        long did = -update.channel_id;
        ArrayList<Integer> acc = (ArrayList) channelDeleted.get(did);
        if (acc == null) {
            acc = new ArrayList<>();
            channelDeleted.put(did, acc);
        }
        acc.addAll(update.messages);
    }
}
