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
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

public class ChatVisitHistoryFragment extends BasePreferencesActivityExtended {
    private static final int ID_CLEAR = 100001;
    private static final int ID_BASE_ROW = 200000;
    private final List<ReExteraDb.ChatVisitEntry> entries = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());

    @Override
    public String getTitle() {
        return Localization.CHAT_VISIT_HISTORY;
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
            entries.addAll(db.getChatVisitsSync(100));
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        if (entries.isEmpty()) {
            items.add(UItem.asShadow(Localization.CHAT_VISIT_HISTORY_EMPTY));
            return;
        }
        items.add(UItem.asHeader(Localization.CHAT_VISIT_HISTORY + " (" + entries.size() + ")"));
        MessagesController mc = MessagesController.getInstance(currentAccount);
        for (int i = 0; i < entries.size(); i++) {
            ReExteraDb.ChatVisitEntry e = entries.get(i);
            String title = resolveTitle(mc, e);
            String value = e.visitCount + "x · " + fmt.format(new Date(e.lastVisitMs));
            items.add(UItem.asButton(ID_BASE_ROW + i, R.drawable.msg_recent, title, value));
        }
        items.add(UItem.asShadow());
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, Localization.CLEAR_HISTORY).red());
        items.add(UItem.asShadow());
    }

    private static String resolveTitle(MessagesController mc, ReExteraDb.ChatVisitEntry e) {
        if (e.title != null && !e.title.isEmpty()) {
            return e.title;
        }
        try {
            if (e.did > 0) {
                TLRPC.User u = mc.getUser(e.did);
                if (u != null) {
                    return ContactsController.formatName(u.first_name, u.last_name);
                }
            } else {
                TLRPC.Chat c = mc.getChat(-e.did);
                if (c != null && c.title != null) {
                    return c.title;
                }
            }
        } catch (Throwable ignored) {}
        return e.username != null && !e.username.isEmpty() ? "@" + e.username : ("ID: " + e.did);
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_CLEAR) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle(Localization.CLEAR_HISTORY)
                    .setMessage(Localization.CHAT_VISIT_HISTORY + "?")
                    .setPositiveButton(Localization.YES, (d, w) -> {
                        ReExteraDb db = ReExteraDb.get();
                        if (db != null) {
                            db.clearChatVisitsAsync();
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
            openDialog(entries.get(idx).did);
        }
    }

    private void openDialog(long did) {
        if (did == 0) {
            return;
        }
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(did)) {
            args.putLong("user_id", did);
        } else if (DialogObject.isChatDialog(did)) {
            args.putLong("chat_id", -did);
        } else if (DialogObject.isEncryptedDialog(did)) {
            args.putInt("enc_id", DialogObject.getEncryptedChatId(did));
        } else {
            return;
        }
        presentFragment(new ChatActivity(args));
    }
}
