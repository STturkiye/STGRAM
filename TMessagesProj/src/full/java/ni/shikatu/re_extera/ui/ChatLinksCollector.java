package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.text.TextUtils;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

/**
 * Scans loaded messages in the active chat and collects all unique URLs, @mentions, and #hashtags
 * into a clean native Telegram BottomSheet with 1-tap copy / copy-all.
 */
public final class ChatLinksCollector {
    private static final Pattern ENTITY_PATTERN = Pattern.compile("(https?://[^\\s<>\"'()]+|t\\.me/[A-Za-z0-9_+/\\-?=&#]+|@[A-Za-z0-9_]{3,}|#[\\p{L}0-9_]{2,})");

    private ChatLinksCollector() {}

    public static void showForChat(final ChatActivity chatActivity) {
        if (chatActivity == null || chatActivity.getParentActivity() == null) return;
        final Context ctx = chatActivity.getParentActivity();
        LinkedHashSet<String> urls = new LinkedHashSet<>();
        LinkedHashSet<String> mentions = new LinkedHashSet<>();
        LinkedHashSet<String> tags = new LinkedHashSet<>();

        ArrayList<MessageObject> list = chatActivity.messages;
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                MessageObject mo = list.get(i);
                if (mo == null) continue;
                String raw = "";
                if (mo.messageOwner != null && !TextUtils.isEmpty(mo.messageOwner.message)) {
                    raw = mo.messageOwner.message;
                } else if (mo.caption != null && mo.caption.length() > 0) {
                    raw = mo.caption.toString();
                } else if (mo.messageText != null && mo.messageText.length() > 0) {
                    raw = mo.messageText.toString();
                }
                if (raw.isEmpty()) continue;
                Matcher m = ENTITY_PATTERN.matcher(raw);
                while (m.find()) {
                    String token = m.group(1);
                    if (token == null) continue;
                    while (token.endsWith(".") || token.endsWith(",") || token.endsWith(";") || token.endsWith(")")) {
                        token = token.substring(0, token.length() - 1);
                    }
                    if (token.startsWith("@")) {
                        mentions.add(token);
                    } else if (token.startsWith("#")) {
                        tags.add(token);
                    } else {
                        urls.add(token);
                    }
                }
            }
        }

        final ArrayList<String> all = new ArrayList<>();
        all.addAll(urls);
        all.addAll(mentions);
        all.addAll(tags);

        if (all.isEmpty()) {
            try {
                BulletinFactory.of(chatActivity)
                        .createSimpleBulletin(R.raw.info, "Yüklü mesajlarda link, @kullanıcı veya #etiket bulunamadı.")
                        .show();
            } catch (Throwable ignored) {}
            return;
        }

        int maxRows = Math.min(all.size(), 40);
        CharSequence[] items = new CharSequence[maxRows + 1];
        int[] icons = new int[maxRows + 1];
        items[0] = "Tümünü Panoya Kopyala (" + all.size() + " öğe)";
        icons[0] = R.drawable.msg_copy;
        for (int i = 0; i < maxRows; i++) {
            String item = all.get(i);
            items[i + 1] = item.length() > 60 ? item.substring(0, 57) + "..." : item;
            if (item.startsWith("@")) {
                icons[i + 1] = R.drawable.msg_mention;
            } else if (item.startsWith("#")) {
                icons[i + 1] = R.drawable.msg_folders;
            } else {
                icons[i + 1] = R.drawable.msg_link2;
            }
        }

        BottomSheet.Builder sheet = new BottomSheet.Builder(ctx, false, chatActivity.getResourceProvider());
        sheet.setTitle("Link ve Etiketler (" + urls.size() + " link · " + mentions.size() + " @ · " + tags.size() + " #)", true);
        sheet.setItems(items, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String toCopy;
                String msg;
                if (which == 0) {
                    StringBuilder sb = new StringBuilder();
                    for (int k = 0; k < all.size(); k++) {
                        if (k > 0) sb.append("\n");
                        sb.append(all.get(k));
                    }
                    toCopy = sb.toString();
                    msg = all.size() + " link ve etiket kopyalandı.";
                } else {
                    toCopy = all.get(which - 1);
                    msg = "Kopyalandı: " + toCopy;
                }
                AndroidUtilities.addToClipboard(toCopy);
                try {
                    BulletinFactory.of(chatActivity).createCopyBulletin(msg).show();
                } catch (Throwable ignored) {}
            }
        });
        chatActivity.showDialog(sheet.create());
    }
}
