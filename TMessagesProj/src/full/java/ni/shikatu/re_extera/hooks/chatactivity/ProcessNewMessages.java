package ni.shikatu.re_extera.hooks.chatactivity;

import de.robv.android.xposed.XC_MethodHook;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.MessageUtils;
import ni.shikatu.re_extera.utils.ShadowbanCache;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ChatActivity;

public class ProcessNewMessages extends XC_MethodHook {
    public void beforeHookedMethod(XC_MethodHook.MethodHookParam param) {
        char c;
        ArrayList<MessageObject> messages = (ArrayList) param.args[0];
        if (messages == null || messages.isEmpty()) {
            return;
        }
        ChatActivity chatActivity = (ChatActivity) param.thisObject;
        long dialogId = chatActivity.getDialogId();
        boolean isGroup = dialogId < 0;
        boolean filtersEnabled = Settings.getFiltersEnabled();
        Set<Long> bannedGroupIds = new HashSet<>();
        if (!filtersEnabled) {
            c = 0;
        } else {
            for (MessageObject message : messages) {
                if (!message.isOut()) {
                    if (MessageUtils.shouldFilterMessage(message)) {
                        long groupId = message.getGroupId();
                        if (groupId != 0) {
                            bannedGroupIds.add(Long.valueOf(groupId));
                        }
                    }
                }
            }
            c = 0;
        }
        ArrayList<MessageObject> filtered = new ArrayList<>(messages.size());
        boolean hasOut = false;
        boolean hasIn = false;
        for (MessageObject message2 : messages) {
            if (message2.isOut()) {
                filtered.add(message2);
                hasOut = true;
            } else {
                if (isGroup) {
                    long fromId = message2.getFromChatId();
                    if (fromId > 0 && ShadowbanCache.shouldHideInGroups(fromId)) {
                        continue;
                    }
                }
                if (filtersEnabled) {
                    long groupId2 = message2.getGroupId();
                    boolean byGroup = groupId2 != 0 && bannedGroupIds.contains(Long.valueOf(groupId2));
                    if (byGroup || MessageUtils.shouldFilterMessage(message2)) {
                        continue;
                    }
                }
                filtered.add(message2);
                hasIn = true;
                try {
                    if (Settings.getNotifHistoryEnabled() && message2.messageText != null) {
                        String title = "";
                        try {
                            if (chatActivity.getCurrentUser() != null && chatActivity.getCurrentUser().first_name != null) {
                                title = chatActivity.getCurrentUser().first_name;
                            } else if (chatActivity.getCurrentChat() != null && chatActivity.getCurrentChat().title != null) {
                                title = chatActivity.getCurrentChat().title;
                            }
                        } catch (Throwable ignored2) {}
                        ni.shikatu.re_extera.ui.NotificationHistoryFragment.recordIncoming(
                                dialogId, title, message2.messageText.toString()
                        );
                    }
                } catch (Throwable ignored) {}
            }
        }
        param.args[c] = filtered;
        if (hasOut) {
            ni.shikatu.re_extera.ui.WinterChatSceneOverlay.notifyChatEvent(
                    chatActivity, ni.shikatu.re_extera.ui.WinterChatSceneOverlay.EVENT_OUTGOING_MSG);
        } else if (hasIn) {
            ni.shikatu.re_extera.ui.WinterChatSceneOverlay.notifyChatEvent(
                    chatActivity, ni.shikatu.re_extera.ui.WinterChatSceneOverlay.EVENT_INCOMING_MSG);
        }
    }
}
