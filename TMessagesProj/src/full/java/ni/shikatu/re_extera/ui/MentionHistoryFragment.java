package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.localization.Localization;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class MentionHistoryFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90001;
    private static final int ID_CLEAR = 100001;
    private static final int ID_BASE_ROW = 200000;
    private final List<ReExteraDb.MentionEntry> entries = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());

    @Override
    public String getTitle() {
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
        ReExteraDb db = ReExteraDb.get();
        if (db != null) {
            entries.addAll(db.getMentionsSync(120));
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    Localization.MENTION_HISTORY,
                    entries.isEmpty() ? "Sizi etiketleyen herkes burada listelenir" : (entries.size() + " etiket kaydı bulundu"),
                    "ETİKET MERKEZİ",
                    0xFF283593,
                    0xFF1565C0
            )).setTransparent(true));
        }
        if (entries.isEmpty()) {
            items.add(UItem.asShadow(Localization.MENTION_HISTORY_EMPTY));
            return;
        }
        items.add(UItem.asHeader(Localization.MENTION_HISTORY + " (" + entries.size() + ")"));
        for (int i = 0; i < entries.size(); i++) {
            ReExteraDb.MentionEntry e = entries.get(i);
            String who = (e.senderName != null && !e.senderName.isEmpty()) ? e.senderName : ("ID " + e.senderId);
            String where = (e.chatTitle != null && !e.chatTitle.isEmpty()) ? (" · " + e.chatTitle) : "";
            String title = who + where;
            String preview = e.msgText != null ? e.msgText.replace('\n', ' ') : "";
            if (preview.length() > 48) {
                preview = preview.substring(0, 45) + "...";
            }
            String timeStr = e.date > 0 ? fmt.format(new Date(e.date * 1000L)) : "";
            String sub = preview.isEmpty() ? timeStr : (timeStr + " · " + preview);
            items.add(UItem.asButton(ID_BASE_ROW + i, R.drawable.msg_mention, title, sub));
        }
        items.add(UItem.asShadow());
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, Localization.CLEAR_HISTORY).red());
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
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
            ReExteraDb.MentionEntry e = entries.get(idx);
            Bundle args = new Bundle();
            if (DialogObject.isUserDialog(e.did)) {
                args.putLong("user_id", e.did);
            } else if (DialogObject.isChatDialog(e.did)) {
                args.putLong("chat_id", -e.did);
            } else {
                return;
            }
            if (e.mid > 0) {
                args.putInt("message_id", e.mid);
            }
            presentFragment(new ChatActivity(args));
        }
    }
}
