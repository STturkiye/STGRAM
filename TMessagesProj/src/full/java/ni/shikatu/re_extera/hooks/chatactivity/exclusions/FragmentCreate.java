package ni.shikatu.re_extera.hooks.chatactivity.exclusions;

import android.content.Context;
import ni.shikatu.re_extera.utils.Res;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import de.robv.android.xposed.XC_MethodHook;
import java.lang.reflect.Field;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.hooks.connectionsmanager.SendRequest;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.ui.ChatStatsFragment;
import ni.shikatu.re_extera.ui.DeletedMessagesInChatFragment;
import ni.shikatu.re_extera.ui.FilteredLogFragment;
import ni.shikatu.re_extera.ui.RegexFiltersFragment;
import ni.shikatu.re_extera.utils.ExceptionsPopupWrapper;
import ni.shikatu.re_extera.utils.ExclusionUtils;
import ni.shikatu.re_extera.utils.InternalUtils;
import ni.shikatu.re_extera.utils.MessageUtils;
import ni.shikatu.re_extera.utils.ReflectionUtils;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;

public class FragmentCreate extends XC_MethodHook {
    private static final String MENU_ITEM_TEXT = "STGRAM";
    private static final Field ARGUMENTS_FIELD;
    private static final Field HEADER_ITEM_FIELD;

    static {
        Field headerField = null;
        Field argsField = null;
        try {
            headerField = ChatActivity.class.getDeclaredField("headerItem");
            headerField.setAccessible(true);
            argsField = BaseFragment.class.getDeclaredField("arguments");
            argsField.setAccessible(true);
        } catch (NoSuchFieldException e) {
            Main.log("FragmentCreate: field not found: %s", e.getMessage());
        }
        HEADER_ITEM_FIELD = headerField;
        ARGUMENTS_FIELD = argsField;
    }

    public void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
        Bundle arguments;
        ChatActivity thisObject = (ChatActivity) param.thisObject;
        if (ARGUMENTS_FIELD == null || (arguments = (Bundle) ReflectionUtils.get(ARGUMENTS_FIELD, thisObject)) == null) {
            return;
        }
        long dialog_id = 0;
        long chat_id = arguments.getLong("chat_id", 0L);
        long user_id = arguments.getLong("user_id", 0L);
        int enc_id = arguments.getInt("enc_id", 0);
        if (chat_id != 0) {
            dialog_id = -chat_id;
        } else if (user_id != 0) {
            dialog_id = user_id;
        } else if (enc_id != 0) {
            dialog_id = DialogObject.makeEncryptedDialogId(enc_id);
        }
        MessageUtils.updatePatterns();
        if (ni.shikatu.re_extera.settings.Settings.isFocusOrQuietActive()
                && ni.shikatu.re_extera.settings.Settings.getFocusAutoGhost()
                && !ni.shikatu.re_extera.settings.Settings.getGhostModeEnabledGlobal()) {
            ni.shikatu.re_extera.settings.Settings.setGhostModeEnabledGlobal(true);
            ni.shikatu.re_extera.utils.GhostMenuHelper.syncOnlineStatus();
            ni.shikatu.re_extera.utils.GhostMenuHelper.notifyGhostStateChanged();
        }
        SendRequest.notifyDialogIdChanged(dialog_id);
        if (dialog_id != 0 && ReExteraDb.get() != null && ni.shikatu.re_extera.settings.Settings.getTrackChatVisits()) {
            try {
                String title = "";
                String username = "";
                org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(thisObject.getCurrentAccount());
                if (dialog_id > 0) {
                    org.telegram.tgnet.TLRPC.User u = mc.getUser(dialog_id);
                    if (u != null) {
                        title = org.telegram.messenger.ContactsController.formatName(u.first_name, u.last_name);
                        username = u.username != null ? u.username : "";
                    }
                } else {
                    org.telegram.tgnet.TLRPC.Chat c = mc.getChat(-dialog_id);
                    if (c != null) {
                        title = c.title != null ? c.title : "";
                        username = c.username != null ? c.username : "";
                    }
                }
                ReExteraDb.get().recordChatVisitAsync(dialog_id, title, username);
            } catch (Throwable ignored) {}
        }
    }

    public void afterHookedMethod(XC_MethodHook.MethodHookParam param) {
        ActionBarMenuItem headerItem;
        ChatActivity thisObject = (ChatActivity) param.thisObject;
        long dialog_id = thisObject.getDialogId();
        int currentAccount = thisObject.getCurrentAccount();
        if (dialog_id != 0
                && ni.shikatu.re_extera.ui.ChatVaultFragment.isChatLocked(dialog_id)
                && !ni.shikatu.re_extera.ui.ChatVaultFragment.isSessionUnlocked(dialog_id)
                && thisObject.getParentActivity() != null) {
            final ChatActivity chatRef = thisObject;
            final long lockedDid = dialog_id;
            final View lockedView = thisObject.getFragmentView();
            if (lockedView != null) {
                lockedView.setVisibility(View.INVISIBLE);
            }
            org.telegram.messenger.AndroidUtilities.runOnUIThread(new Runnable() {
                @Override
                public void run() {
                    if (chatRef.getParentActivity() == null || chatRef.isFinished || chatRef.getParentActivity().isFinishing()) {
                        return;
                    }
                    ni.shikatu.re_extera.ui.ChatVaultFragment.promptUnlock(
                            chatRef.getParentActivity(),
                            lockedDid,
                            new Runnable() {
                                @Override
                                public void run() {
                                    View v = lockedView != null ? lockedView : chatRef.getFragmentView();
                                    if (v != null) {
                                        v.setVisibility(View.VISIBLE);
                                    }
                                }
                            },
                            new Runnable() {
                                @Override
                                public void run() {
                                    chatRef.finishFragment();
                                }
                            }
                    );
                }
            }, 120);
        }
        try {
            ni.shikatu.re_extera.ui.WinterChatSceneOverlay.attach(thisObject);
        } catch (Throwable ignored) {}
        try {
            ni.shikatu.re_extera.ui.ChatQuickNavOverlay.attachAndRecord(thisObject, currentAccount, dialog_id);
        } catch (Throwable ignored) {}
        try {
            ni.shikatu.re_extera.ui.RoutineQuickOverlay.attach(thisObject);
        } catch (Throwable ignored) {}
        try {
            ni.shikatu.re_extera.ui.AutomationRulesFragment.evaluateAllIfDue(thisObject.getParentActivity(), currentAccount, false);
        } catch (Throwable ignored) {}
        if (HEADER_ITEM_FIELD == null || (headerItem = (ActionBarMenuItem) ReflectionUtils.get(HEADER_ITEM_FIELD, thisObject)) == null) {
            return;
        }
        ActionBarPopupWindow.ActionBarPopupWindowLayout popup = headerItem.getPopupLayout();
        if (popup == null) {
            return;
        }
        for (int i = 0; i < popup.getItemsCount(); i++) {
            View item = popup.getItemAt(i);
            if (item instanceof ActionBarMenuSubItem) {
                ActionBarMenuSubItem sub = (ActionBarMenuSubItem) item;
                if (sub.getTextView() != null && sub.getTextView().getText() != null
                        && MENU_ITEM_TEXT.contentEquals(sub.getTextView().getText())) {
                    return;
                }
            }
        }
        Context context = thisObject.getContext();
        final ExceptionsPopupWrapper exceptionsPopupWrapper = new ExceptionsPopupWrapper(context, headerItem.getPopupLayout().getSwipeBack(), new AnonymousClass1(headerItem, context, currentAccount, dialog_id, thisObject), thisObject.getResourceProvider());
        final ActionBarMenuSubItem exceptionsItem = headerItem.addSwipeBackItem(Res.drawable("filled_giveaway_premium", R.drawable.filled_giveaway_premium), (Drawable) null, MENU_ITEM_TEXT, exceptionsPopupWrapper.windowLayout);
        exceptionsPopupWrapper.attachSubPages(headerItem.getPopupLayout());
        exceptionsItem.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                exceptionsItem.openSwipeBack();
            }
        });
    }

    /* JADX INFO: renamed from: ni.shikatu.re_extera.hooks.chatactivity.exclusions.FragmentCreate$1, reason: invalid class name */
    class AnonymousClass1 implements ExceptionsPopupWrapper.Callback {
        final /* synthetic */ Context val$context;
        final /* synthetic */ int val$currentAccount;
        final /* synthetic */ long val$dialog_id;
        final /* synthetic */ ActionBarMenuItem val$headerItem;
        final /* synthetic */ ChatActivity val$thisObject;

        AnonymousClass1(ActionBarMenuItem actionBarMenuItem, Context context, int i, long j, ChatActivity chatActivity) {
            this.val$headerItem = actionBarMenuItem;
            this.val$context = context;
            this.val$currentAccount = i;
            this.val$dialog_id = j;
            this.val$thisObject = chatActivity;
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void dismiss() {
            this.val$headerItem.toggleSubMenu();
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void markChatRead() {
            try {
                org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(this.val$currentAccount);
                if (mc == null) {
                    return;
                }
                org.telegram.tgnet.TLRPC.Dialog dialog = mc.getDialog(this.val$dialog_id);
                int topId = dialog != null ? dialog.top_message : 0;
                if (topId <= 0) {
                    Integer cached = mc.dialogs_read_inbox_max.get(this.val$dialog_id);
                    if (cached != null && cached.intValue() > 0) {
                        topId = cached.intValue();
                    }
                }
                if (topId > 0) {
                    org.telegram.tgnet.TLRPC.InputPeer peer = mc.getInputPeer(this.val$dialog_id);
                    ni.shikatu.re_extera.settings.Settings.setMarkedReadMsgId(this.val$dialog_id, topId);
                    InternalUtils.sendReadMessage(this.val$currentAccount, peer, topId, true);
                    org.telegram.ui.Components.BulletinFactory.of(this.val$thisObject)
                            .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Sohbet sunucuda okundu olarak işaretlendi.")
                            .show();
                } else {
                    org.telegram.ui.Components.BulletinFactory.of(this.val$thisObject)
                            .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Okunacak yeni mesaj bulunamadı.")
                            .show();
                }
            } catch (Throwable ignored) {}
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void deleteMyOwnMessagesForAll() {
            ni.shikatu.re_extera.ui.DeleteMyMessagesHelper.start(this.val$thisObject, this.val$currentAccount, this.val$dialog_id);
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void finallyRemoveAllDeletedMessages() {
            AlertDialog.Builder builder = new AlertDialog.Builder(this.val$context);
            builder.setTitle(Localization.DELETE);
            builder.setSubtitle(Localization.FINALLY_REMOVE_ALL_DELETED_MESSAGES);
            String str = Localization.YES;
            final int i = this.val$currentAccount;
            final long j = this.val$dialog_id;
            builder.setPositiveButton(str, new AlertDialog.OnButtonClickListener() { 
                public final void onClick(AlertDialog alertDialog, int i2) {
                    lambda$finallyRemoveAllDeletedMessages$0(i, j, alertDialog, i2);
                }
            });
            builder.setNegativeButton(Localization.NO, new AlertDialog.OnButtonClickListener() { 
                public final void onClick(AlertDialog alertDialog, int i2) {
                    alertDialog.dismiss();
                }
            });
            builder.show();
        }

        void lambda$finallyRemoveAllDeletedMessages$0(int currentAccount, long dialog_id, AlertDialog dialog, int which) {
            InternalUtils.deleteAllMessages(currentAccount, dialog_id);
            dialog.dismiss();
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void showDeletedMessages() {
            this.val$thisObject.presentFragment(DeletedMessagesInChatFragment.newInstance(this.val$dialog_id));
        }

        @Override
        public void showChatStats() {
            this.val$thisObject.presentFragment(ChatStatsFragment.newInstance(this.val$dialog_id));
        }

        @Override
        public void openQuickReplies() {
            ni.shikatu.re_extera.ui.QuickRepliesFragment.showChatPicker(this.val$thisObject);
        }

        @Override
        public void openChatNote() {
            ni.shikatu.re_extera.ui.ChatNotesFragment.showNoteDialog(this.val$thisObject, this.val$dialog_id, "", null);
        }

        @Override
        public void openLocalRoleplay() {
            ni.shikatu.re_extera.ui.LocalMessageEditor.showLocalActionsSheet(this.val$thisObject, null);
        }

        @Override
        public void resetLocalChanges() {
            ni.shikatu.re_extera.ui.LocalMessageEditor.resetAllInDialog(this.val$thisObject);
        }

        @Override
        public void toggleChatLock() {
            if (!ni.shikatu.re_extera.ui.ChatVaultFragment.hasPin()) {
                this.val$thisObject.presentFragment(new ni.shikatu.re_extera.ui.ChatVaultFragment());
                return;
            }
            boolean wasLocked = ni.shikatu.re_extera.ui.ChatVaultFragment.isChatLocked(this.val$dialog_id);
            ni.shikatu.re_extera.ui.ChatVaultFragment.toggleLockChat(this.val$dialog_id);
            try {
                org.telegram.ui.Components.BulletinFactory.of(this.val$thisObject)
                        .createSimpleBulletin(org.telegram.messenger.R.raw.info, wasLocked ? "Sohbet kilidi kaldırıldı." : "Sohbet kasa PIN ile kilitlendi.")
                        .show();
            } catch (Throwable ignored) {}
        }

        @Override
        public void openJumpToDate() {
            final android.app.Activity act = this.val$thisObject.getParentActivity();
            if (act == null) return;
            java.util.Calendar cal = java.util.Calendar.getInstance();
            final ChatActivity chatRef = this.val$thisObject;
            new android.app.DatePickerDialog(
                    act,
                    new android.app.DatePickerDialog.OnDateSetListener() {
                        @Override
                        public void onDateSet(android.widget.DatePicker view, int year, int month, int dayOfMonth) {
                            java.util.Calendar target = java.util.Calendar.getInstance();
                            target.set(year, month, dayOfMonth, 12, 0, 0);
                            chatRef.jumpToDate((int) (target.getTimeInMillis() / 1000L));
                        }
                    },
                    cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH),
                    cal.get(java.util.Calendar.DAY_OF_MONTH)
            ).show();
        }

        @Override
        public void jumpToFirstMessage() {
            this.val$thisObject.jumpToDate(1);
        }

        @Override
        public void openDialogInfoCard() {
            ni.shikatu.re_extera.ui.AccountInfoBottomSheet.showForDialog(
                    this.val$thisObject.getParentActivity(),
                    this.val$currentAccount,
                    this.val$dialog_id
            );
        }

        @Override
        public void openUnreadHub() {
            this.val$thisObject.presentFragment(new ni.shikatu.re_extera.ui.UnreadHubFragment());
        }

        @Override
        public void copyChatIdOrLink() {
            try {
                org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(this.val$currentAccount);
                String out;
                if (this.val$dialog_id > 0) {
                    org.telegram.tgnet.TLRPC.User u = mc.getUser(this.val$dialog_id);
                    String un = u != null ? org.telegram.messenger.UserObject.getPublicUsername(u) : null;
                    out = !android.text.TextUtils.isEmpty(un) ? ("https://t.me/" + un + " (ID: " + this.val$dialog_id + ")") : String.valueOf(this.val$dialog_id);
                } else {
                    org.telegram.tgnet.TLRPC.Chat c = mc.getChat(-this.val$dialog_id);
                    String un = c != null ? org.telegram.messenger.ChatObject.getPublicUsername(c) : null;
                    out = !android.text.TextUtils.isEmpty(un) ? ("https://t.me/" + un + " (ID: -100" + Math.abs(this.val$dialog_id) + ")") : ("-100" + Math.abs(this.val$dialog_id));
                }
                org.telegram.messenger.AndroidUtilities.addToClipboard(out);
                org.telegram.ui.Components.BulletinFactory.of(this.val$thisObject)
                        .createSimpleBulletin(org.telegram.messenger.R.raw.copy, "Kopyalandı: " + out)
                        .show();
            } catch (Throwable ignored) {}
        }

        @Override
        public void collectChatLinks() {
            ni.shikatu.re_extera.ui.ChatLinksCollector.showForChat(this.val$thisObject);
        }

        @Override
        public void exportChatSummary() {
            ni.shikatu.re_extera.ui.ChatLogExporter.exportChatSummary(this.val$thisObject, this.val$dialog_id);
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void showFilteredPosts() {
            this.val$thisObject.presentFragment(new FilteredLogFragment());
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void openFilterSettings() {
            this.val$thisObject.presentFragment(new RegexFiltersFragment());
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void openReading() {
            Context context = this.val$context;
            long j = this.val$dialog_id;
            final long j2 = this.val$dialog_id;
            new ExclusionUtils.ExclusionReadingDialog(context, j, new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    SendRequest.notifyDialogIdChanged(j2);
                }
            }).show();
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void openTyping() {
            Context context = this.val$context;
            long j = this.val$dialog_id;
            final long j2 = this.val$dialog_id;
            new ExclusionUtils.ExclusionTypingDialog(context, j, new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    SendRequest.notifyDialogIdChanged(j2);
                }
            }).show();
        }

        @Override // ni.shikatu.re_extera.utils.ExceptionsPopupWrapper.Callback
        public void openDeletedExclusion() {
            new ExclusionUtils.ExclusionDeletedDialog(this.val$context, this.val$dialog_id, null).show();
        }
    }
}
