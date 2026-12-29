package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class MentionHistoryFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90001;
    private static final int ID_SEARCH = 100002;
    private static final int ID_COPY_ALL = 100003;
    private static final int ID_CLEAR = 100001;
    private static final int ID_BASE_ROW = 200000;
    private final List<ReExteraDb.MentionEntry> entries = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
    private String searchQuery = "";
    private long filterDialogId = 0L;
    private String filterChatTitle = "";
    private List<ReExteraDb.MentionEntry> injectedEntries = null;

    public static MentionHistoryFragment forDialog(long dialogId, String chatTitle, List<ReExteraDb.MentionEntry> preloaded) {
        MentionHistoryFragment f = new MentionHistoryFragment();
        f.filterDialogId = dialogId;
        f.filterChatTitle = chatTitle != null ? chatTitle : "";
        f.injectedEntries = preloaded;
        return f;
    }

    @Override
    public String getTitle() {
        if (filterDialogId != 0L && !TextUtils.isEmpty(filterChatTitle)) {
            return "Etiketler · " + filterChatTitle;
        }
        return Localization.MENTION_HISTORY;
    }

    @Override
    public View createView(Context context) {
        Localization.updateStrings();
        reloadData();
        return super.createView(context);
    }

    private void reloadData() {
        entries.clear();
        ArrayList<Integer> seenMids = new ArrayList<>();
        if (injectedEntries != null) {
            for (ReExteraDb.MentionEntry e : injectedEntries) {
                if (e == null) continue;
                if (e.mid > 0 && seenMids.contains(e.mid)) continue;
                if (e.mid > 0) seenMids.add(e.mid);
                entries.add(e);
            }
        }
        ReExteraDb db = ReExteraDb.get();
        if (db != null) {
            for (ReExteraDb.MentionEntry e : db.getMentionsSync(200)) {
                if (filterDialogId != 0L && e.did != filterDialogId) continue;
                if (e.mid > 0 && seenMids.contains(e.mid)) continue;
                if (e.mid > 0) seenMids.add(e.mid);
                entries.add(e);
            }
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
        ArrayList<Integer> filteredIdx = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            ReExteraDb.MentionEntry e = entries.get(i);
            String who = e.senderName != null ? e.senderName.toLowerCase(Locale.ROOT) : "";
            String chat = e.chatTitle != null ? e.chatTitle.toLowerCase(Locale.ROOT) : "";
            String msg = e.msgText != null ? e.msgText.toLowerCase(Locale.ROOT) : "";
            if (q.isEmpty() || who.contains(q) || chat.contains(q) || msg.contains(q)) {
                filteredIdx.add(i);
            }
        }
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    Localization.MENTION_HISTORY,
                    entries.isEmpty() ? "Sizi etiketleyen herkes burada listelenir" : (entries.size() + " etiket kaydı bulundu"),
                    "ETİKET MERKEZİ",
                    0,
                    0
            )).setTransparent(true));
        }
        if (entries.isEmpty()) {
            items.add(UItem.asShadow(Localization.MENTION_HISTORY_EMPTY));
            return;
        }
        items.add(UItem.asHeader("Ara ve Dışa Aktar"));
        items.add(UItem.asButton(ID_SEARCH, R.drawable.msg_search, "Etiketlerde Ara", q.isEmpty() ? "Tümü" : ("\"" + searchQuery + "\"")));
        items.add(UItem.asButton(ID_COPY_ALL, R.drawable.msg_copy, "Etiketleri Panoya Kopyala", String.valueOf(filteredIdx.size())));

        items.add(UItem.asHeader(Localization.MENTION_HISTORY + " (" + filteredIdx.size() + ")"));
        for (int k = 0; k < filteredIdx.size(); k++) {
            int origIdx = filteredIdx.get(k);
            ReExteraDb.MentionEntry e = entries.get(origIdx);
            String who = (e.senderName != null && !e.senderName.isEmpty()) ? e.senderName : ("ID " + e.senderId);
            String where = (e.chatTitle != null && !e.chatTitle.isEmpty()) ? (" · " + e.chatTitle) : "";
            String title = who + where;
            String preview = e.msgText != null ? e.msgText.replace('\n', ' ') : "";
            if (preview.length() > 48) {
                preview = preview.substring(0, 45) + "...";
            }
            String timeStr = e.date > 0 ? fmt.format(new Date(e.date * 1000L)) : "";
            String sub = preview.isEmpty() ? timeStr : (timeStr + " · " + preview);
            items.add(UItem.asButton(ID_BASE_ROW + origIdx, R.drawable.msg_mention, title, sub));
        }
        items.add(UItem.asShadow("Mesaja atlamak, gönderen bilgisine bakmak veya metni kopyalamak için dokunun."));
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, Localization.CLEAR_HISTORY).red());
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SEARCH) {
            showSearchPrompt();
            return;
        }
        if (item.id == ID_COPY_ALL) {
            StringBuilder sb = new StringBuilder();
            String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
            for (ReExteraDb.MentionEntry e : entries) {
                String who = (e.senderName != null && !e.senderName.isEmpty()) ? e.senderName : ("ID " + e.senderId);
                String chat = e.chatTitle != null ? e.chatTitle : "";
                String txt = e.msgText != null ? e.msgText : "";
                if (q.isEmpty() || who.toLowerCase(Locale.ROOT).contains(q) || chat.toLowerCase(Locale.ROOT).contains(q) || txt.toLowerCase(Locale.ROOT).contains(q)) {
                    String ts = e.date > 0 ? fmt.format(new Date(e.date * 1000L)) : "";
                    sb.append("[").append(ts).append("] ").append(who);
                    if (!chat.isEmpty()) sb.append(" @ ").append(chat);
                    sb.append(": ").append(txt).append("\n");
                }
            }
            if (sb.length() > 0) {
                AndroidUtilities.addToClipboard(sb.toString().trim());
                try { BulletinFactory.of(this).createCopyBulletin("Etiket kayıtları panoya kopyalandı.").show(); } catch (Throwable ignored) {}
            }
            return;
        }
        if (item.id == ID_CLEAR) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle(Localization.CLEAR_HISTORY)
                    .setMessage(Localization.MENTION_HISTORY + "?")
                    .setPositiveButton(Localization.YES, (d, w) -> {
                        ReExteraDb db = ReExteraDb.get();
                        if (db != null) {
                            db.clearMentionsAsync();
                        }
                        entries.clear();
                        searchQuery = "";
                        if (listView != null && listView.adapter != null) {
                            listView.adapter.update(true);
                        }
                    })
                    .setNegativeButton(Localization.CANCEL, null)
                    .show();
            return;
        }
        int idx = item.id - ID_BASE_ROW;
        if (idx >= 0 && idx < entries.size()) {
            showMentionActions(entries.get(idx));
        }
    }

    private void showMentionActions(final ReExteraDb.MentionEntry e) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String who = (e.senderName != null && !e.senderName.isEmpty()) ? e.senderName : ("ID " + e.senderId);
        CharSequence[] opts = {"Mesaja Atla", "Gönderenin Hesap / DC Kartı", "Etiket Metnini Kopyala"};
        int[] icons = {R.drawable.msg_discussion, R.drawable.msg_info, R.drawable.msg_copy};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(who, true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == 0) {
                Bundle args = new Bundle();
                if (DialogObject.isUserDialog(e.did)) args.putLong("user_id", e.did);
                else if (DialogObject.isChatDialog(e.did)) args.putLong("chat_id", -e.did);
                else return;
                if (e.mid > 0) args.putInt("message_id", e.mid);
                presentFragment(new ChatActivity(args));
            } else if (which == 1) {
                if (e.senderId > 0) {
                    AccountInfoBottomSheet.show(ctx, currentAccount, e.senderId);
                } else {
                    AccountInfoBottomSheet.showForDialog(ctx, currentAccount, e.did);
                }
            } else if (which == 2 && !TextUtils.isEmpty(e.msgText)) {
                AndroidUtilities.addToClipboard(e.msgText);
                try { BulletinFactory.of(this).createCopyBulletin("Metin kopyalandı.").show(); } catch (Throwable ignored) {}
            }
        });
        showDialog(b.create());
    }

    private void showSearchPrompt() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Gönderen, sohbet veya metin ara...");
        input.setSingleLine(true);
        if (!TextUtils.isEmpty(searchQuery)) {
            input.setText(searchQuery);
            input.setSelection(searchQuery.length());
        }
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));
        new AlertDialog.Builder(ctx)
                .setTitle("Etiketlerde Ara")
                .setView(wrap)
                .setPositiveButton("Filtrele", (d, w) -> {
                    searchQuery = input.getText().toString().trim();
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                })
                .setNeutralButton("Temizle", (d, w) -> {
                    searchQuery = "";
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                })
                .setNegativeButton("İptal", null)
                .show();
    }
}
