package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

/**
 * In-chat floating quick navigation buttons (zero raw Unicode emojis, 100% Telegram Theme.key_*):
 *  1. "@" button positioned above the scroll-down button: lists everyone mentioned in this chat;
 *     tap jumps straight to the message, long-press saves it to Quick Saved.
 *  2. Canvas-drawn ">" chevron button right below the channel/group header: opens a compact
 *     popup with Quick Saved items (pinned via long-press), Recent Channels & Live Broadcasts,
 *     Recent Groups & Chats, and last visited messages (works seamlessly on Premium & regular accounts).
 */
public final class ChatQuickNavOverlay {
    private static final String TAG_AT_BTN = "stgram_chat_at_btn";
    private static final String TAG_CHEVRON_BTN = "stgram_chat_chevron_btn";
    private static final int MAX_RECENT = 30;
    private static final int MAX_SAVED = 40;

    private ChatQuickNavOverlay() {}

    public static void attachAndRecord(final ChatActivity chat, final int account, final long dialogId) {
        if (chat == null || dialogId == 0 || SafeModeGuard.isSafeModeActive()) return;
        recordVisit(chat, account, dialogId);
        if (!Settings.getChatQuickButtonsEnabled()) return;
        View root = chat.getFragmentView();
        if (!(root instanceof ViewGroup)) return;
        final ViewGroup container = (ViewGroup) root;
        final Context ctx = chat.getParentActivity() != null ? chat.getParentActivity() : container.getContext();
        if (ctx == null) return;

        // 1. "@" Mentions Floating Button (above scroll-down button on bottom-right)
        if (container.findViewWithTag(TAG_AT_BTN) == null) {
            View atBtn = createFloatingCircle(ctx, true);
            atBtn.setTag(TAG_AT_BTN);
            atBtn.setContentDescription("Sohbette Etiketlenenler");
            atBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showMentionsSheet(chat, account, dialogId);
                }
            });
            FrameLayout.LayoutParams atLp = LayoutHelper.createFrame(
                    42, 42, Gravity.BOTTOM | Gravity.RIGHT, 0, 0, 14, 146
            );
            container.addView(atBtn, atLp);
        }

        // 2. Canvas-drawn ">" Quick Recent Channels/Groups/Live & Saved Switcher (below channel/group header)
        if (container.findViewWithTag(TAG_CHEVRON_BTN) == null) {
            View chevronBtn = createFloatingCircle(ctx, false);
            chevronBtn.setTag(TAG_CHEVRON_BTN);
            chevronBtn.setContentDescription("Son Kanallar, Gruplar ve Kayıtlılar");
            chevronBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showQuickSwitcherSheet(chat, account, dialogId);
                }
            });
            chevronBtn.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    toggleSaveCurrentChat(chat, account, dialogId);
                    return true;
                }
            });
            int topPx = ActionBar.getCurrentActionBarHeight() + AndroidUtilities.statusBarHeight + AndroidUtilities.dp(10);
            int topDp = Math.max(66, (int) (topPx / Math.max(1f, AndroidUtilities.density)));
            FrameLayout.LayoutParams chevLp = LayoutHelper.createFrame(
                    38, 38, Gravity.TOP | Gravity.RIGHT, 0, topDp, 12, 0
            );
            container.addView(chevronBtn, chevLp);
        }
    }

    private static View createFloatingCircle(Context ctx, final boolean isAtSymbol) {
        View v = new View(ctx) {
            private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path chevronPath = new Path();

            {
                bgPaint.setStyle(Paint.Style.FILL);
                strokePaint.setStyle(Paint.Style.STROKE);
                strokePaint.setStrokeWidth(Math.max(1f, AndroidUtilities.dp(1f)));
                iconPaint.setStyle(Paint.Style.STROKE);
                iconPaint.setStrokeWidth(AndroidUtilities.dp(2.2f));
                iconPaint.setStrokeCap(Paint.Cap.ROUND);
                iconPaint.setStrokeJoin(Paint.Join.ROUND);
                textPaint.setTypeface(AndroidUtilities.bold());
                textPaint.setTextAlign(Paint.Align.CENTER);
            }

            @Override
            protected void onDraw(Canvas c) {
                float w = getWidth();
                float h = getHeight();
                float cx = w * 0.5f;
                float cy = h * 0.5f;
                float r = Math.min(w, h) * 0.5f - AndroidUtilities.dp(1.5f);

                bgPaint.setColor(Theme.multAlpha(Theme.getColor(Theme.key_chat_goDownButton), 0.94f));
                strokePaint.setColor(Theme.getColor(Theme.key_divider));
                int fg = Theme.getColor(Theme.key_chat_messagePanelIcons);
                iconPaint.setColor(fg);
                textPaint.setColor(fg);

                c.drawCircle(cx, cy, r, bgPaint);
                c.drawCircle(cx, cy, r, strokePaint);

                if (isAtSymbol) {
                    textPaint.setTextSize(AndroidUtilities.dp(18f));
                    Paint.FontMetrics fm = textPaint.getFontMetrics();
                    float ty = cy - (fm.ascent + fm.descent) * 0.5f;
                    c.drawText("@", cx, ty, textPaint);
                } else {
                    float d = AndroidUtilities.dp(5.2f);
                    chevronPath.reset();
                    chevronPath.moveTo(cx - d * 0.55f, cy - d);
                    chevronPath.lineTo(cx + d * 0.65f, cy);
                    chevronPath.lineTo(cx - d * 0.55f, cy + d);
                    c.drawPath(chevronPath, iconPaint);
                }
            }
        };
        v.setElevation(AndroidUtilities.dp(3));
        v.setClickable(true);
        v.setFocusable(true);
        return v;
    }

    public static void recordVisit(ChatActivity chat, int account, long dialogId) {
        if (dialogId == 0) return;
        try {
            MessagesController mc = MessagesController.getInstance(account);
            String title = resolveDialogTitle(mc, dialogId);
            String kind = resolveDialogKind(mc, dialogId);
            int lastMsgId = 0;
            TLRPC.Dialog dlg = mc.getDialog(dialogId);
            if (dlg != null && dlg.top_message > 0) {
                lastMsgId = dlg.top_message;
            }
            if (chat != null && chat.messages != null && !chat.messages.isEmpty()) {
                MessageObject top = chat.messages.get(0);
                if (top != null && top.getId() > 0) {
                    lastMsgId = top.getId();
                }
            }

            JSONArray arr = loadJsonArray(Settings.getQuickRecentChatsJson());
            JSONArray out = new JSONArray();
            JSONObject cur = new JSONObject();
            cur.put("did", dialogId);
            cur.put("title", title);
            cur.put("kind", kind);
            cur.put("mid", lastMsgId);
            cur.put("ts", System.currentTimeMillis());
            out.put(cur);

            for (int i = 0; i < arr.length() && out.length() < MAX_RECENT; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || o.optLong("did", 0L) == dialogId) continue;
                out.put(o);
            }
            Settings.setQuickRecentChatsJson(out.toString());
        } catch (Throwable ignored) {}
    }

    private static String resolveDialogKind(MessagesController mc, long did) {
        try {
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                return (u != null && u.bot) ? "bot" : "user";
            }
            TLRPC.Chat c = mc.getChat(-did);
            if (c != null) {
                if (c.call_active) return "live";
                if (ChatObject.isChannel(c) && !c.megagroup) return "channel";
                return "group";
            }
        } catch (Throwable ignored) {}
        return did > 0 ? "user" : "group";
    }

    private static String kindLabel(String kind) {
        if ("live".equals(kind)) return "CANLI YAYIN";
        if ("channel".equals(kind)) return "Kanal / Yayın";
        if ("group".equals(kind)) return "Grup";
        if ("bot".equals(kind)) return "Bot";
        return "Sohbet";
    }

    private static String resolveDialogTitle(MessagesController mc, long did) {
        try {
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                if (u != null) {
                    String n = ContactsController.formatName(u.first_name, u.last_name);
                    if (!TextUtils.isEmpty(n)) return n;
                }
            } else {
                TLRPC.Chat c = mc.getChat(-did);
                if (c != null && !TextUtils.isEmpty(c.title)) return c.title;
            }
        } catch (Throwable ignored) {}
        return "Sohbet " + did;
    }

    private static JSONArray loadJsonArray(String raw) {
        try {
            if (!TextUtils.isEmpty(raw)) return new JSONArray(raw);
        } catch (Throwable ignored) {}
        return new JSONArray();
    }

    private static boolean isSavedItem(long did, int mid) {
        JSONArray arr = loadJsonArray(Settings.getQuickSavedItemsJson());
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optLong("did", 0L) == did && o.optInt("mid", 0) == mid) {
                return true;
            }
        }
        return false;
    }

    private static boolean toggleSaveItem(long did, int mid, String title, String subtitle, String kind) {
        JSONArray arr = loadJsonArray(Settings.getQuickSavedItemsJson());
        JSONArray out = new JSONArray();
        boolean removed = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optLong("did", 0L) == did && o.optInt("mid", 0) == mid) {
                removed = true;
                continue;
            }
            out.put(o);
        }
        if (!removed) {
            try {
                JSONObject item = new JSONObject();
                item.put("did", did);
                item.put("mid", mid);
                item.put("title", title != null ? title : ("Sohbet " + did));
                item.put("sub", subtitle != null ? subtitle : "");
                item.put("kind", kind != null ? kind : "chat");
                item.put("ts", System.currentTimeMillis());
                JSONArray prepended = new JSONArray();
                prepended.put(item);
                for (int i = 0; i < out.length() && prepended.length() < MAX_SAVED; i++) {
                    prepended.put(out.optJSONObject(i));
                }
                out = prepended;
            } catch (Throwable ignored) {}
        }
        Settings.setQuickSavedItemsJson(out.toString());
        return !removed;
    }

    private static void toggleSaveCurrentChat(ChatActivity chat, int account, long dialogId) {
        MessagesController mc = MessagesController.getInstance(account);
        String title = resolveDialogTitle(mc, dialogId);
        String kind = resolveDialogKind(mc, dialogId);
        boolean added = toggleSaveItem(dialogId, 0, title, kindLabel(kind), kind);
        try {
            BulletinFactory.of(chat).createSimpleBulletin(
                    R.raw.info,
                    added ? (title + " kayıt edilenlere eklendi.") : (title + " kayıt edilenlerden çıkarıldı.")
            ).show();
        } catch (Throwable ignored) {}
    }

    private static final class MentionHit {
        final int msgId;
        final String target;
        final String sender;
        final String preview;
        final long dateSec;

        MentionHit(int msgId, String target, String sender, String preview, long dateSec) {
            this.msgId = msgId;
            this.target = target;
            this.sender = sender;
            this.preview = preview;
            this.dateSec = dateSec;
        }
    }

    private static void showMentionsSheet(final ChatActivity chat, final int account, final long dialogId) {
        final Context ctx = chat.getParentActivity();
        if (ctx == null) return;

        final ArrayList<MentionHit> hits = collectMentionsInChat(chat, account, dialogId);
        final BottomSheet sheet = new BottomSheet(ctx, false, chat.getResourceProvider());

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Bu Sohbette Etiketlenenler (" + hits.size() + ")");
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        root.addView(titleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        TextView hintTv = new TextView(ctx);
        hintTv.setText("Dokun: mesaja atla · Basılı tut: kayıt edilenlere ekle");
        hintTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        hintTv.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
        root.addView(hintTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);

        if (hits.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("Bu sohbette yüklenen mesajlarda henüz @ etiketi bulunamadı.");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            empty.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
            empty.setPadding(0, AndroidUtilities.dp(12), 0, AndroidUtilities.dp(12));
            list.addView(empty);
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
            for (int i = 0; i < hits.size(); i++) {
                final MentionHit h = hits.get(i);
                String time = h.dateSec > 0 ? sdf.format(new Date(h.dateSec * 1000L)) : "";
                String top = h.target + (TextUtils.isEmpty(h.sender) ? "" : (" · " + h.sender));
                String sub = (time.isEmpty() ? "" : (time + " · ")) + h.preview;
                boolean saved = isSavedItem(dialogId, h.msgId);
                View row = buildSheetRow(ctx, top, sub, saved ? "KAYITLI" : "MESAJ", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sheet.dismiss();
                        if (h.msgId > 0) {
                            try {
                                chat.scrollToMessageId(h.msgId, 0, true, 0, true, 0);
                            } catch (Throwable ignored) {}
                        }
                    }
                }, new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        boolean added = toggleSaveItem(dialogId, h.msgId, h.target + " (" + resolveDialogTitle(MessagesController.getInstance(account), dialogId) + ")", h.preview, "mention");
                        Toast.makeText(ctx, added ? "Kayıt edilenlere eklendi" : "Kayıt edilenlerden çıkarıldı", Toast.LENGTH_SHORT).show();
                        return true;
                    }
                });
                list.addView(row, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));
            }
        }
        scroll.addView(list);
        root.addView(scroll, LayoutHelper.createLinear(-1, AndroidUtilities.dp(340)));

        sheet.setCustomView(root);
        chat.showDialog(sheet);
    }

    private static ArrayList<MentionHit> collectMentionsInChat(ChatActivity chat, int account, long dialogId) {
        ArrayList<MentionHit> out = new ArrayList<>();
        ArrayList<Integer> seenIds = new ArrayList<>();
        MessagesController mc = MessagesController.getInstance(account);

        // 1. Scan loaded messages in ChatActivity
        try {
            if (chat.messages != null) {
                for (int i = 0; i < chat.messages.size() && out.size() < 60; i++) {
                    MessageObject m = chat.messages.get(i);
                    if (m == null || m.messageOwner == null || m.getId() <= 0) continue;
                    String text = m.messageOwner.message;
                    if (TextUtils.isEmpty(text)) continue;
                    ArrayList<String> mentions = extractMentionTargets(mc, m.messageOwner);
                    if (mentions.isEmpty()) continue;
                    if (seenIds.contains(m.getId())) continue;
                    seenIds.add(m.getId());
                    String sender = resolveDialogTitle(mc, m.getFromChatId());
                    String clean = text.replace('\n', ' ').trim();
                    if (clean.length() > 64) clean = clean.substring(0, 61) + "...";
                    out.add(new MentionHit(m.getId(), TextUtils.join(", ", mentions), sender, clean, m.messageOwner.date));
                }
            }
        } catch (Throwable ignored) {}

        // 2. Also merge stored DB mention logs for this dialog
        try {
            ReExteraDb db = ReExteraDb.get();
            if (db != null) {
                java.util.List<ReExteraDb.MentionEntry> dbEntries = db.getMentionsSync(150);
                for (ReExteraDb.MentionEntry e : dbEntries) {
                    if (e.did != dialogId || e.mid <= 0 || seenIds.contains(e.mid)) continue;
                    seenIds.add(e.mid);
                    String clean = e.msgText != null ? e.msgText.replace('\n', ' ').trim() : "";
                    if (clean.length() > 64) clean = clean.substring(0, 61) + "...";
                    out.add(new MentionHit(e.mid, "@siz", e.senderName != null ? e.senderName : "", clean, e.date));
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static ArrayList<String> extractMentionTargets(MessagesController mc, TLRPC.Message msg) {
        ArrayList<String> found = new ArrayList<>();
        if (msg == null || msg.entities == null || TextUtils.isEmpty(msg.message)) return found;
        String txt = msg.message;
        for (int i = 0; i < msg.entities.size(); i++) {
            TLRPC.MessageEntity e = msg.entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityMention) {
                int start = Math.max(0, e.offset);
                int end = Math.min(txt.length(), e.offset + e.length);
                if (end > start) {
                    String tag = txt.substring(start, end);
                    if (!found.contains(tag)) found.add(tag);
                }
            } else if (e instanceof TLRPC.TL_messageEntityMentionName) {
                long uid = ((TLRPC.TL_messageEntityMentionName) e).user_id;
                String name = "@" + resolveDialogTitle(mc, uid);
                if (!found.contains(name)) found.add(name);
            }
        }
        return found;
    }

    private static void showQuickSwitcherSheet(final ChatActivity chat, final int account, final long currentDid) {
        final Context ctx = chat.getParentActivity();
        if (ctx == null) return;

        final BottomSheet sheet = new BottomSheet(ctx, false, chat.getResourceProvider());
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Hızlı Geçiş · Son Sohbetler ve Kayıtlılar");
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        root.addView(titleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        TextView hintTv = new TextView(ctx);
        hintTv.setText("Dokun: sohbete / mesaja git · Basılı tut: Kayıt Edilenlere ekle / çıkar");
        hintTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        hintTv.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
        root.addView(hintTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        ScrollView scroll = new ScrollView(ctx);
        final LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);

        final MessagesController mc = MessagesController.getInstance(account);
        JSONArray savedArr = loadJsonArray(Settings.getQuickSavedItemsJson());
        JSONArray recentArr = loadJsonArray(Settings.getQuickRecentChatsJson());

        // Section 1: Quick Saved (Pinned by long-press)
        if (savedArr.length() > 0) {
            list.addView(buildSectionHeader(ctx, "Kayıt Edilenler (" + savedArr.length() + ")"));
            for (int i = 0; i < savedArr.length(); i++) {
                final JSONObject o = savedArr.optJSONObject(i);
                if (o == null) continue;
                final long did = o.optLong("did", 0L);
                final int mid = o.optInt("mid", 0);
                final String title = o.optString("title", resolveDialogTitle(mc, did));
                final String sub = o.optString("sub", kindLabel(o.optString("kind", "")));
                final String kind = o.optString("kind", "chat");
                String badge = mid > 0 ? ("#" + mid) : kindLabel(kind);
                list.addView(buildSheetRow(ctx, title, sub, badge, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sheet.dismiss();
                        openTarget(chat, did, mid);
                    }
                }, new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        toggleSaveItem(did, mid, title, sub, kind);
                        Toast.makeText(ctx, title + " kayıt edilenlerden çıkarıldı", Toast.LENGTH_SHORT).show();
                        sheet.dismiss();
                        showQuickSwitcherSheet(chat, account, currentDid);
                        return true;
                    }
                }), LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));
            }
        }

        // Section 2: Recent Channels & Live Broadcasts
        ArrayList<JSONObject> channels = new ArrayList<>();
        ArrayList<JSONObject> groupsAndUsers = new ArrayList<>();
        for (int i = 0; i < recentArr.length(); i++) {
            JSONObject o = recentArr.optJSONObject(i);
            if (o == null) continue;
            String kind = o.optString("kind", "");
            if ("channel".equals(kind) || "live".equals(kind)) {
                channels.add(o);
            } else {
                groupsAndUsers.add(o);
            }
        }

        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        if (!channels.isEmpty()) {
            list.addView(buildSectionHeader(ctx, "Son Kanallar ve Yayınlar (" + channels.size() + ")"));
            for (int i = 0; i < channels.size(); i++) {
                final JSONObject o = channels.get(i);
                final long did = o.optLong("did", 0L);
                final int mid = o.optInt("mid", 0);
                final String kind = o.optString("kind", "channel");
                final String title = o.optString("title", resolveDialogTitle(mc, did));
                long ts = o.optLong("ts", 0L);
                final String sub = kindLabel(kind) + (mid > 0 ? (" · Son mesaj #" + mid) : "") + (ts > 0 ? (" · " + sdf.format(new Date(ts))) : "");
                list.addView(buildSheetRow(ctx, title, sub, isSavedItem(did, mid) ? "KAYITLI" : ("live".equals(kind) ? "CANLI" : "KANAL"), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sheet.dismiss();
                        openTarget(chat, did, mid);
                    }
                }, new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        boolean added = toggleSaveItem(did, mid, title, sub, kind);
                        Toast.makeText(ctx, added ? (title + " kayıt edilenlere eklendi") : (title + " kayıt edilenlerden çıkarıldı"), Toast.LENGTH_SHORT).show();
                        sheet.dismiss();
                        showQuickSwitcherSheet(chat, account, currentDid);
                        return true;
                    }
                }), LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));
            }
        }

        // Section 3: Recent Groups & Private Chats
        if (!groupsAndUsers.isEmpty()) {
            list.addView(buildSectionHeader(ctx, "Son Gruplar ve Sohbetler (" + groupsAndUsers.size() + ")"));
            for (int i = 0; i < groupsAndUsers.size(); i++) {
                final JSONObject o = groupsAndUsers.get(i);
                final long did = o.optLong("did", 0L);
                final int mid = o.optInt("mid", 0);
                final String kind = o.optString("kind", "group");
                final String title = o.optString("title", resolveDialogTitle(mc, did));
                long ts = o.optLong("ts", 0L);
                final String sub = kindLabel(kind) + (mid > 0 ? (" · Son mesaj #" + mid) : "") + (ts > 0 ? (" · " + sdf.format(new Date(ts))) : "");
                list.addView(buildSheetRow(ctx, title, sub, isSavedItem(did, mid) ? "KAYITLI" : kindLabel(kind).toUpperCase(Locale.ROOT), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sheet.dismiss();
                        openTarget(chat, did, mid);
                    }
                }, new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        boolean added = toggleSaveItem(did, mid, title, sub, kind);
                        Toast.makeText(ctx, added ? (title + " kayıt edilenlere eklendi") : (title + " kayıt edilenlerden çıkarıldı"), Toast.LENGTH_SHORT).show();
                        sheet.dismiss();
                        showQuickSwitcherSheet(chat, account, currentDid);
                        return true;
                    }
                }), LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));
            }
        }

        if (savedArr.length() == 0 && recentArr.length() == 0) {
            TextView empty = new TextView(ctx);
            empty.setText("Henüz son girilen sohbet veya kayıtlı öğe yok.");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            empty.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
            list.addView(empty);
        }

        scroll.addView(list);
        root.addView(scroll, LayoutHelper.createLinear(-1, AndroidUtilities.dp(370)));

        sheet.setCustomView(root);
        chat.showDialog(sheet);
    }

    private static TextView buildSectionHeader(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        tv.setPadding(AndroidUtilities.dp(2), AndroidUtilities.dp(8), 0, AndroidUtilities.dp(6));
        return tv;
    }

    private static View buildSheetRow(Context ctx, String title, String sub, String badgeText,
                                      View.OnClickListener onClick, View.OnLongClickListener onLongClick) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(12));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        card.setBackground(bg);
        card.setClickable(true);
        card.setForeground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 12, 12));
        card.setOnClickListener(onClick);
        card.setOnLongClickListener(onLongClick);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        t.setTypeface(AndroidUtilities.bold());
        t.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(t);

        if (!TextUtils.isEmpty(sub)) {
            TextView s = new TextView(ctx);
            s.setText(sub);
            s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            s.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
            s.setSingleLine(true);
            s.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(s, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));
        }

        card.addView(col, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 8, 0));

        if (!TextUtils.isEmpty(badgeText)) {
            TextView badge = new TextView(ctx);
            badge.setText(badgeText);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f);
            badge.setTypeface(AndroidUtilities.bold());
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            badge.setTextColor(accent);
            badge.setPadding(AndroidUtilities.dp(7), AndroidUtilities.dp(3), AndroidUtilities.dp(7), AndroidUtilities.dp(3));
            GradientDrawable bBg = new GradientDrawable();
            bBg.setCornerRadius(AndroidUtilities.dp(8));
            bBg.setColor(Theme.multAlpha(accent, 0.14f));
            badge.setBackground(bBg);
            card.addView(badge, LayoutHelper.createLinear(-2, -2));
        }
        return card;
    }

    private static void openTarget(ChatActivity current, long dialogId, int msgId) {
        if (current == null || dialogId == 0) return;
        if (dialogId == current.getDialogId() && msgId > 0) {
            try {
                current.scrollToMessageId(msgId, 0, true, 0, true, 0);
            } catch (Throwable ignored) {}
            return;
        }
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(dialogId)) {
            args.putLong("user_id", dialogId);
        } else if (DialogObject.isChatDialog(dialogId)) {
            args.putLong("chat_id", -dialogId);
        } else {
            return;
        }
        if (msgId > 0) {
            args.putInt("message_id", msgId);
        }
        current.presentFragment(new ChatActivity(args));
    }
}
