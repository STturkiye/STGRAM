package ni.shikatu.re_extera.hooks.chatactivity.menuhook;

import de.robv.android.xposed.XC_MethodHook;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.ui.MessageHistoryFragment;
import ni.shikatu.re_extera.utils.InternalUtils;
import ni.shikatu.re_extera.utils.MessageUtils;
import ni.shikatu.re_extera.utils.ReflectionUtils;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EditTextBoldCursor;
import android.widget.FrameLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.LayoutHelper;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class ProcessSelectedOption extends XC_MethodHook {
    public static final int OPT_DELETE = 24;
    public static final int OPT_MESSAGE_HISTORY = 6363;
    public static final int OPT_READ_MESSAGE = 6565;
    public static final int OPT_READ_AT = 6767;
    public static final int OPT_CHECK_FILTERS = 6969;
    public static final int OPT_ADD_TO_FILTERS = 7070;
    public static final int OPT_ONE_TIME_INFO = 7171;
    public static final int OPT_MESSAGE_DETAILS = 7272;
    public static final int OPT_LOCAL_EDIT = 7373;
    public static final int OPT_BOOKMARK = 7474;
    public static final int OPT_TEXT_TOOLS = 7575;
    public static final int OPT_LOCAL_RESTORE = 7676;
    public static final int OPT_SEARCH_FROM_USER = 7777;
    public static final int OPT_QUICK_TRANSLATE = 7878;
    public static final int OPT_FORWARD_NO_QUOTE = 7979;
    public static final int OPT_COPY_MSG_LINK = 8080;
    public static final int OPT_DECRYPT_TEXT = 8081;
    private static final Field SELECTED_OBJECT_FIELD;
    public static MessageObject selectedObject;

    static {
        Field f = null;
        try {
            f = ChatActivity.class.getDeclaredField("selectedObject");
            f.setAccessible(true);
        } catch (Exception e) {
            Main.log("ProcessSelectedOption: %s", e.getMessage());
        }
        SELECTED_OBJECT_FIELD = f;
    }

    public void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
        int option = ((Integer) param.args[0]).intValue();
        ChatActivity thisObj = (ChatActivity) param.thisObject;
        if (thisObj == null || SELECTED_OBJECT_FIELD == null) {
            return;
        }
        MessageObject messageObject = (MessageObject) ReflectionUtils.get(SELECTED_OBJECT_FIELD, thisObj);
        if (option == 6363) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                thisObj.presentFragment(MessageHistoryFragment.newInstance(target.getDialogId(), target.getId()));
                return;
            }
            return;
        }
        if (option == 6565) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                ni.shikatu.re_extera.settings.Settings.setMarkedReadMsgId(target.getDialogId(), target.getId());
                InternalUtils.sendReadMessage(target, true);
                try {
                    org.telegram.ui.Components.BulletinFactory.of(thisObj)
                            .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Mesaj okundu olarak işaretlendi.")
                            .show();
                } catch (Throwable ignored) {}
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_CHECK_FILTERS) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                String text = target.messageOwner != null && target.messageOwner.message != null ? target.messageOwner.message : (target.messageText != null ? target.messageText.toString() : "");
                ni.shikatu.re_extera.ui.RegexFiltersFragment.showFilterTesterDialog(thisObj.getParentActivity(), text);
                return;
            }
            return;
        }
        if (option == OPT_ONE_TIME_INFO) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                if (target.isOut()) {
                    try {
                        org.telegram.ui.Components.BulletinFactory.of(thisObj)
                                .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Gönderdiğiniz tek seferlik medya cihazınızda korundu.")
                                .show();
                    } catch (Throwable ignored) {}
                } else if (ni.shikatu.re_extera.settings.Settings.isOneTimeViewedOnServer(target.getDialogId(), target.getId())) {
                    try {
                        org.telegram.ui.Components.BulletinFactory.of(thisObj)
                                .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Karşı tarafa zaten bakıldı görünüyor; medya cihazınızda kayıtlı.")
                                .show();
                    } catch (Throwable ignored) {}
                } else {
                    InternalUtils.markOneTimeMediaViewedOnServer(target, true);
                    try {
                        org.telegram.ui.Components.BulletinFactory.of(thisObj)
                                .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Karşı tarafa bakıldı (açıldı) olarak bildirildi; medya korundu.")
                                .show();
                    } catch (Throwable ignored) {}
                }
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_MESSAGE_DETAILS) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && thisObj.getParentActivity() != null) {
                ni.shikatu.re_extera.ui.MessageDetailsBottomSheet.show(thisObj.getParentActivity(), target);
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_LOCAL_RESTORE) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                ni.shikatu.re_extera.ui.LocalMessageEditor.restoreOriginal(thisObj, target);
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_SEARCH_FROM_USER) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && target.messageOwner != null) {
                long senderId = MessageObject.getFromChatId(target.messageOwner);
                if (senderId > 0) {
                    org.telegram.tgnet.TLRPC.User sender = org.telegram.messenger.MessagesController
                            .getInstance(thisObj.getCurrentAccount()).getUser(senderId);
                    if (sender != null) {
                        thisObj.openSearchWithUser(sender);
                    }
                }
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_LOCAL_EDIT) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && thisObj.getParentActivity() != null) {
                ni.shikatu.re_extera.ui.LocalMessageEditor.showLocalActionsSheet(thisObj, target);
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_DECRYPT_TEXT) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                String raw = target.messageOwner != null && target.messageOwner.message != null
                        ? target.messageOwner.message
                        : (target.messageText != null ? target.messageText.toString() : null);
                ni.shikatu.re_extera.utils.QuickCipherHelper.showDecryptSheet(thisObj, raw);
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_COPY_MSG_LINK) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && target.getId() > 0) {
                long did = target.getDialogId();
                int mid = target.getId();
                String link;
                org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(thisObj.getCurrentAccount());
                if (did < 0 && mc != null) {
                    org.telegram.tgnet.TLRPC.Chat chat = mc.getChat(-did);
                    String un = chat != null ? org.telegram.messenger.ChatObject.getPublicUsername(chat) : null;
                    if (un != null && !un.isEmpty()) {
                        link = "https://t.me/" + un + "/" + mid;
                    } else {
                        long absId = Math.abs(did);
                        String rawId = String.valueOf(absId);
                        if (rawId.startsWith("100") && rawId.length() > 10) {
                            rawId = rawId.substring(3);
                        }
                        link = "https://t.me/c/" + rawId + "/" + mid;
                    }
                } else {
                    link = "Sohbet ID: " + did + " · Mesaj ID: #" + mid;
                }
                AndroidUtilities.addToClipboard(link);
                try {
                    org.telegram.ui.Components.BulletinFactory.of(thisObj).createCopyBulletin("Kopyalandı: " + link).show();
                } catch (Throwable ignored) {}
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_BOOKMARK) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                ni.shikatu.re_extera.ui.BookmarksFragment.addBookmark(target);
                try {
                    org.telegram.ui.Components.BulletinFactory.of(thisObj)
                            .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Mesaj yer imlerine kaydedildi.")
                            .show();
                } catch (Throwable ignored) {}
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_QUICK_TRANSLATE) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && thisObj.getParentActivity() != null) {
                ni.shikatu.re_extera.ui.QuickTranslateHelper.translateMessage(thisObj, target);
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_FORWARD_NO_QUOTE) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && thisObj.getParentActivity() != null) {
                String cleanText = target.messageOwner != null && target.messageOwner.message != null && !target.messageOwner.message.isEmpty()
                        ? target.messageOwner.message
                        : (target.caption != null && target.caption.length() > 0 ? target.caption.toString() : (target.messageText != null ? target.messageText.toString() : ""));
                if (!cleanText.isEmpty()) {
                    try {
                        org.telegram.ui.Components.ShareAlert alert = new org.telegram.ui.Components.ShareAlert(
                                thisObj.getParentActivity(), null, cleanText, false, cleanText, false, thisObj.getResourceProvider());
                        thisObj.showDialog(alert);
                    } catch (Throwable ignored) {
                        AndroidUtilities.addToClipboard(cleanText);
                    }
                }
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_TEXT_TOOLS) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null && thisObj.getParentActivity() != null) {
                ni.shikatu.re_extera.ui.TextToolsHelper.show(thisObj.getParentActivity(), target);
            }
            param.setResult(null);
            return;
        }
        if (option == OPT_ADD_TO_FILTERS) {
            MessageObject target = messageObject != null ? messageObject : selectedObject;
            if (target != null) {
                String text = target.messageOwner != null && target.messageOwner.message != null ? target.messageOwner.message : (target.messageText != null ? target.messageText.toString() : "");
                showAddToFiltersDialog(thisObj, text);
                return;
            }
            return;
        }
        if (option == 24 && messageObject != null && ReExteraDb.get().messageIsDeleted(messageObject)) {
            int currentAccount = messageObject.currentAccount;
            SendMessagesHelper.getInstance(currentAccount).cancelSendingMessage(messageObject);
            InternalUtils.deleteMessages(currentAccount, messageObject.getDialogId(), new ArrayList(Collections.singletonList(Integer.valueOf(messageObject.getId()))), Long.valueOf(messageObject.getChannelId()), true);
        }
    }

    private static void showAddToFiltersDialog(ChatActivity activity, String messageText) {
        android.content.Context context = activity.getParentActivity();
        if (context == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(Localization.ADD_TO_FILTERS);

        android.widget.LinearLayout layout = new android.widget.LinearLayout(context);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);

        if (messageText != null && !messageText.trim().isEmpty()) {
            android.widget.TextView previewLabel = new android.widget.TextView(context);
            previewLabel.setText(messageText.length() > 150 ? messageText.substring(0, 147) + "..." : messageText);
            previewLabel.setTextSize(13.0f);
            previewLabel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            previewLabel.setPadding(AndroidUtilities.dp(4.0f), 0, AndroidUtilities.dp(4.0f), AndroidUtilities.dp(8.0f));
            layout.addView(previewLabel, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0));
        }

        final EditTextBoldCursor editText = new EditTextBoldCursor(context);
        editText.setBackground(Theme.createEditTextDrawable(context, false));
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        editText.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        editText.setTextSize(16.0f);
        editText.setHint(Localization.ADD_TO_FILTERS_HINT);
        editText.setInputType(1);
        editText.setPadding(AndroidUtilities.dp(16.0f), AndroidUtilities.dp(8.0f), AndroidUtilities.dp(16.0f), AndroidUtilities.dp(8.0f));

        if (messageText != null && !messageText.trim().isEmpty()) {
            String initial = Pattern.quote(messageText.trim());
            editText.setText(initial);
            editText.setSelection(initial.length());
        }

        layout.addView(editText, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0));

        FrameLayout container = new FrameLayout(context);
        container.addView(layout, LayoutHelper.createFrame(-1, -2.0f, 0, 24.0f, 12.0f, 24.0f, 0.0f));
        builder.setView(container);
        builder.setPositiveButton(Localization.ADD, (dialog, which) -> {
            String regex = editText.getText().toString().trim();
            if (regex.isEmpty()) {
                AndroidUtilities.shakeView(editText);
                return;
            }
            try {
                Pattern.compile(regex);
                ReExteraDb.get().addRegexFilter(regex);
                MessageUtils.updatePatterns();
            } catch (PatternSyntaxException e) {
                AlertDialog.Builder errorBuilder = new AlertDialog.Builder(context);
                errorBuilder.setTitle(Localization.PATTERN_ERROR);
                errorBuilder.setMessage(e.getMessage());
                errorBuilder.setPositiveButton(Localization.YES, (AlertDialog.OnButtonClickListener) null);
                errorBuilder.show();
            }
        });
        builder.setNegativeButton(Localization.CANCEL, (AlertDialog.OnButtonClickListener) null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });
        dialog.show();
    }

    private static void showMessageDetailsDialog(final android.content.Context context, final MessageObject msg, boolean focusOneTime) {
        if (msg == null || msg.messageOwner == null) {
            return;
        }
        long did = msg.getDialogId();
        int mid = msg.getId();
        long senderId = MessageObject.getFromChatId(msg.messageOwner);
        int savedTtl = ReExteraDb.get() != null ? ReExteraDb.get().getOneTimeTtl(did, mid) : 0;
        if (savedTtl <= 0 && msg.messageOwner.media != null && msg.messageOwner.media.ttl_seconds > 0) {
            savedTtl = msg.messageOwner.media.ttl_seconds;
        } else if (savedTtl <= 0 && msg.messageOwner.ttl > 0) {
            savedTtl = msg.messageOwner.ttl;
        }
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss", java.util.Locale.getDefault());
        StringBuilder sb = new StringBuilder();
        if (savedTtl > 0) {
            String ttlDesc = savedTtl == Integer.MAX_VALUE ? "Tek seferlik (1 görüntüleme)" : (savedTtl + " saniye süreli");
            sb.append("Medya türü: ").append(ttlDesc).append("\n");
            sb.append("Durum: Yerel olarak korundu (süresi dolmaz)\n\n");
        }
        sb.append("Mesaj ID: ").append(mid).append("\n");
        sb.append("Sohbet ID: ").append(did).append("\n");
        if (senderId != 0) {
            sb.append("Gönderen ID: ").append(senderId).append("\n");
        }
        if (msg.messageOwner.date > 0) {
            sb.append("Tarih: ").append(sdf.format(new java.util.Date(msg.messageOwner.date * 1000L))).append("\n");
        }
        if (msg.messageOwner.edit_date > 0) {
            sb.append("Düzenleme: ").append(sdf.format(new java.util.Date(msg.messageOwner.edit_date * 1000L))).append("\n");
        }
        if (msg.isOut()) {
            sb.append("Yön: Giden mesaj");
        } else {
            sb.append("Yön: Gelen mesaj");
        }
        final String detailsText = sb.toString();
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(focusOneTime ? "Tek Seferlik Medya Bilgisi" : Localization.MESSAGE_DETAILS);
        builder.setMessage(detailsText);
        builder.setPositiveButton(Localization.COPY_TEXT, (d, w) -> {
            AndroidUtilities.addToClipboard(detailsText);
        });
        builder.setNegativeButton(Localization.CANCEL, null);
        builder.show();
    }

    private static void showLocalEditDialog(final ChatActivity activity, final MessageObject msg) {
        final android.content.Context context = activity.getParentActivity();
        if (context == null || msg == null || msg.messageOwner == null) {
            return;
        }
        final String currentText = msg.messageOwner.message != null
                ? msg.messageOwner.message
                : (msg.caption != null ? msg.caption.toString() : "");

        final EditTextBoldCursor input = new EditTextBoldCursor(context);
        input.setBackground(Theme.createEditTextDrawable(context, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setTextSize(16.0f);
        input.setSingleLine(false);
        input.setMaxLines(8);
        input.setText(currentText);
        input.setSelection(currentText.length());
        input.setPadding(AndroidUtilities.dp(12.0f), AndroidUtilities.dp(8.0f), AndroidUtilities.dp(12.0f), AndroidUtilities.dp(8.0f));

        FrameLayout wrap = new FrameLayout(context);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2.0f, 0, 24.0f, 8.0f, 24.0f, 0.0f));

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Yerel Düzenle (Test)");
        builder.setMessage("Yalnızca bu cihazdaki görünümü değiştirir; sunucuya gönderilmez.");
        builder.setView(wrap);
        builder.setPositiveButton(Localization.SAVE, (d, w) -> {
            String next = input.getText().toString();
            if (next.trim().isEmpty()) {
                AndroidUtilities.shakeView(input);
                return;
            }
            msg.messageOwner.message = next;
            msg.messageOwner.entities = new ArrayList<>();
            msg.caption = msg.messageOwner.media != null && !(msg.messageOwner.media instanceof org.telegram.tgnet.TLRPC.TL_messageMediaEmpty) ? next : null;
            msg.applyNewText(next);
            ArrayList<MessageObject> list = new ArrayList<>(1);
            list.add(msg);
            org.telegram.messenger.NotificationCenter.getInstance(msg.currentAccount)
                    .postNotificationName(org.telegram.messenger.NotificationCenter.replaceMessagesObjects, msg.getDialogId(), list, false);
            try {
                org.telegram.ui.Components.BulletinFactory.of(activity)
                        .createSimpleBulletin(org.telegram.messenger.R.raw.info, "Mesaj yalnızca yerel olarak düzenlendi.")
                        .show();
            } catch (Throwable ignored) {}
        });
        builder.setNegativeButton(Localization.CANCEL, null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(dl -> {
            input.requestFocus();
            AndroidUtilities.showKeyboard(input);
        });
        dialog.show();
    }
}
