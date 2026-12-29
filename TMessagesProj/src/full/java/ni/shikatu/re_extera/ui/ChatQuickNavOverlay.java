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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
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
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.ProfileActivity;

/**
 * Non-blocking in-chat floating quick navigation popups (zero raw emojis, 100% Telegram Theme.key_*):
 *  1. "@" floating button (above scroll-down): opens a compact floating 3-row mini-card right over
 *     the chat showing ONLY messages that mention/reply to the current logged-in user (no random
 *     third-party @bot/@channel tags, deduplicated by message ID). If >3 exist, shows a "Digerleri"
 *     button opening the full MentionHistoryFragment for this chat.
 *  2. Canvas-drawn ">" chevron button (below channel/group header): opens a compact floating
 *     5-logo channel/group dock with real Telegram avatars (BackupImageView). Tap = instant jump;
 *     Long-press = Sabitle / Hakkinda (Profil & ID) / ID & DC Karti / TEStgram Ayarlari / Gizle.
 */
public final class ChatQuickNavOverlay {
    private static final String TAG_AT_BTN = "stgram_chat_at_btn";
    private static final String TAG_CHEVRON_BTN = "stgram_chat_chevron_btn";
    private static final String TAG_FLOATING_POPUP = "stgram_chat_floating_popup";
    private static final int MAX_RECENT = 30;
    private static final int MAX_SAVED = 40;
    private static final int DOCK_LOGO_LIMIT = 5;
    private static final int MENTION_PREVIEW_LIMIT = 3;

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

        // 1. "@" Self-Mentions Floating Button (above scroll-down button on bottom-right)
        if (container.findViewWithTag(TAG_AT_BTN) == null) {
            View atBtn = createFloatingCircle(ctx, true);
            atBtn.setTag(TAG_AT_BTN);
            atBtn.setContentDescription("Beni Etiketleyenler");
            atBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleMentionsMiniPopup(chat, container, account, dialogId);
                }
            });
            FrameLayout.LayoutParams atLp = LayoutHelper.createFrame(
                    40, 40, Gravity.BOTTOM | Gravity.RIGHT, 0, 0, 14, 148
            );
            container.addView(atBtn, atLp);
        }

        // 2. Canvas-drawn ">" Quick 5-Logo Channel/Group Mini-Dock (below header & pinned bar)
        if (container.findViewWithTag(TAG_CHEVRON_BTN) == null) {
            View chevronBtn = createFloatingCircle(ctx, false);
            chevronBtn.setTag(TAG_CHEVRON_BTN);
            chevronBtn.setContentDescription("Son Kanallar ve Gruplar");
            chevronBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleRecentLogosMiniPanel(chat, container, account, dialogId);
                }
            });
            chevronBtn.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    togglePinDialog(chat, account, dialogId);
                    return true;
                }
            });
            int topPx = ActionBar.getCurrentActionBarHeight() + AndroidUtilities.statusBarHeight + AndroidUtilities.dp(56);
            int topDp = Math.max(114, (int) (topPx / Math.max(1f, AndroidUtilities.density)));
            FrameLayout.LayoutParams chevLp = LayoutHelper.createFrame(
                    36, 36, Gravity.TOP | Gravity.RIGHT, 0, topDp, 10, 0
            );
            container.addView(chevronBtn, chevLp);
        }
    }

    private static boolean dismissFloatingPopup(ViewGroup container, String expectedSubtype) {
        if (container == null) return false;
        View existing = container.findViewWithTag(TAG_FLOATING_POPUP);
        if (existing != null) {
            Object sub = existing.getTag(R.id.fit_width_tag);
            container.removeView(existing);
            return expectedSubtype != null && expectedSubtype.equals(sub);
        }
        return false;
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
                    textPaint.setTextSize(AndroidUtilities.dp(17f));
                    Paint.FontMetrics fm = textPaint.getFontMetrics();
                    float ty = cy - (fm.ascent + fm.descent) * 0.5f;
                    c.drawText("@", cx, ty, textPaint);
                } else {
                    float d = AndroidUtilities.dp(4.8f);
                    chevronPath.reset();
                    chevronPath.moveTo(cx - d * 0.55f, cy - d);
                    chevronPath.lineTo(cx + d * 0.65f, cy);
                    chevronPath.lineTo(cx - d * 0.55f, cy + d);
                    c.drawPath(chevronPath, iconPaint);
                }
            }
        };
        v.setElevation(AndroidUtilities.dp(4));
        v.setClickable(true);
        v.setFocusable(true);
        return v;
    }

    // ===================== "@" COMPACT 3-ROW SELF-MENTIONS MINI-CARD =====================

    private static void toggleMentionsMiniPopup(final ChatActivity chat, final ViewGroup container,
                                                final int account, final long dialogId) {
        if (dismissFloatingPopup(container, "mentions")) {
            return;
        }
        final Context ctx = chat.getParentActivity() != null ? chat.getParentActivity() : container.getContext();
        if (ctx == null) return;

        final ArrayList<ReExteraDb.MentionEntry> hits = collectSelfMentionsInChat(chat, account, dialogId);

        FrameLayout overlay = new FrameLayout(ctx);
        overlay.setTag(TAG_FLOATING_POPUP);
        overlay.setTag(R.id.fit_width_tag, "mentions");
        overlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissFloatingPopup(container, null);
            }
        });

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        card.setElevation(AndroidUtilities.dp(8));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setCornerRadius(AndroidUtilities.dp(16));
        cardBg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), 0.97f));
        cardBg.setStroke(Math.max(1, AndroidUtilities.dp(0.8f)), Theme.getColor(Theme.key_divider));
        card.setBackground(cardBg);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Sizi Etiketleyenler (" + hits.size() + ")");
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        header.addView(titleTv, LayoutHelper.createLinear(0, -2, 1f));

        TextView closeTv = new TextView(ctx);
        closeTv.setText("Kapat");
        closeTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        closeTv.setTypeface(AndroidUtilities.bold());
        closeTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        closeTv.setPadding(AndroidUtilities.dp(6), AndroidUtilities.dp(2), AndroidUtilities.dp(2), AndroidUtilities.dp(2));
        closeTv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissFloatingPopup(container, null);
            }
        });
        header.addView(closeTv, LayoutHelper.createLinear(-2, -2));
        card.addView(header, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));

        if (hits.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("Bu sohbette sizi etiketleyen veya yanıtlayan mesaj bulunamadı.");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            empty.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            empty.setPadding(0, AndroidUtilities.dp(4), 0, AndroidUtilities.dp(4));
            card.addView(empty, LayoutHelper.createLinear(-1, -2));
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
            int showCount = Math.min(MENTION_PREVIEW_LIMIT, hits.size());
            for (int i = 0; i < showCount; i++) {
                final ReExteraDb.MentionEntry item = hits.get(i);
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(AndroidUtilities.dp(9), AndroidUtilities.dp(7), AndroidUtilities.dp(9), AndroidUtilities.dp(7));
                GradientDrawable rowBg = new GradientDrawable();
                rowBg.setCornerRadius(AndroidUtilities.dp(10));
                rowBg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
                row.setBackground(rowBg);
                row.setForeground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 10, 10));
                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dismissFloatingPopup(container, null);
                        if (item.mid > 0) {
                            try {
                                chat.scrollToMessageId(item.mid, 0, true, 0, true, 0);
                            } catch (Throwable ignored) {}
                        }
                    }
                });

                LinearLayout topLine = new LinearLayout(ctx);
                topLine.setOrientation(LinearLayout.HORIZONTAL);
                TextView whoTv = new TextView(ctx);
                whoTv.setText(!TextUtils.isEmpty(item.senderName) ? item.senderName : ("ID " + item.senderId));
                whoTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
                whoTv.setTypeface(AndroidUtilities.bold());
                whoTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                whoTv.setSingleLine(true);
                whoTv.setEllipsize(TextUtils.TruncateAt.END);
                topLine.addView(whoTv, LayoutHelper.createLinear(0, -2, 1f));

                if (item.date > 0) {
                    TextView timeTv = new TextView(ctx);
                    timeTv.setText(sdf.format(new Date(item.date * 1000L)));
                    timeTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
                    timeTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                    topLine.addView(timeTv, LayoutHelper.createLinear(-2, -2, 0, 6, 0, 0, 0));
                }
                row.addView(topLine, LayoutHelper.createLinear(-1, -2));

                TextView msgTv = new TextView(ctx);
                msgTv.setText(!TextUtils.isEmpty(item.msgText) ? item.msgText : "Etiket mesajı");
                msgTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
                msgTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                msgTv.setSingleLine(true);
                msgTv.setEllipsize(TextUtils.TruncateAt.END);
                row.addView(msgTv, LayoutHelper.createLinear(-1, -2, 0, 0, 2, 0, 0));

                card.addView(row, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, i == showCount - 1 ? 0 : 5));
            }

            if (hits.size() > MENTION_PREVIEW_LIMIT) {
                int more = hits.size() - MENTION_PREVIEW_LIMIT;
                TextView moreBtn = new TextView(ctx);
                moreBtn.setText("Diğerleri (+" + more + " etiket daha)");
                moreBtn.setGravity(Gravity.CENTER);
                moreBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
                moreBtn.setTypeface(AndroidUtilities.bold());
                int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
                moreBtn.setTextColor(accent);
                moreBtn.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(7), AndroidUtilities.dp(10), AndroidUtilities.dp(7));
                GradientDrawable mBg = new GradientDrawable();
                mBg.setCornerRadius(AndroidUtilities.dp(10));
                mBg.setColor(Theme.multAlpha(accent, 0.14f));
                moreBtn.setBackground(mBg);
                moreBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dismissFloatingPopup(container, null);
                        String chatTitle = resolveDialogTitle(MessagesController.getInstance(account), dialogId);
                        chat.presentFragment(MentionHistoryFragment.forDialog(dialogId, chatTitle, hits));
                    }
                });
                card.addView(moreBtn, LayoutHelper.createLinear(-1, -2, 0, 0, 7, 0, 0));
            }
        }

        card.setAlpha(0f);
        card.setScaleX(0.92f);
        card.setScaleY(0.92f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(150).start();

        overlay.addView(card, LayoutHelper.createFrame(266, -2, Gravity.BOTTOM | Gravity.RIGHT, 14, 0, 14, 194));
        container.addView(overlay, LayoutHelper.createFrame(-1, -1));
    }

    /**
     * Strictly collects ONLY messages in this chat that mention or reply to the logged-in user,
     * deduplicated by message ID so third-party @bot/@channel tags never pollute the popup.
     */
    private static ArrayList<ReExteraDb.MentionEntry> collectSelfMentionsInChat(ChatActivity chat, int account, long dialogId) {
        ArrayList<ReExteraDb.MentionEntry> out = new ArrayList<>();
        ArrayList<Integer> seenMids = new ArrayList<>();
        MessagesController mc = MessagesController.getInstance(account);
        TLRPC.User self = UserConfig.getInstance(account).getCurrentUser();
        long selfId = self != null ? self.id : UserConfig.getInstance(account).getClientUserId();
        String selfUsername = (self != null && !TextUtils.isEmpty(self.username))
                ? ("@" + self.username.toLowerCase(Locale.ROOT))
                : null;
        String chatTitle = resolveDialogTitle(mc, dialogId);

        // 1. Loaded messages in current chat
        try {
            if (chat.messages != null) {
                for (int i = 0; i < chat.messages.size(); i++) {
                    MessageObject m = chat.messages.get(i);
                    if (m == null || m.messageOwner == null || m.getId() <= 0 || m.isOutOwner()) continue;
                    if (seenMids.contains(m.getId())) continue;
                    if (!mentionsSelf(m.messageOwner, selfId, selfUsername)) continue;

                    seenMids.add(m.getId());
                    long fromId = m.getFromChatId();
                    String sender = resolveDialogTitle(mc, fromId);
                    String txt = !TextUtils.isEmpty(m.messageOwner.message)
                            ? m.messageOwner.message.replace('\n', ' ').trim()
                            : (!TextUtils.isEmpty(m.caption) ? m.caption.toString().replace('\n', ' ').trim() : "Sizi etiketledi");
                    if (txt.length() > 72) txt = txt.substring(0, 69) + "...";

                    ReExteraDb.MentionEntry e = new ReExteraDb.MentionEntry();
                    e.did = dialogId;
                    e.mid = m.getId();
                    e.senderId = fromId;
                    e.senderName = sender;
                    e.chatTitle = chatTitle;
                    e.msgText = txt;
                    e.date = m.messageOwner.date;
                    out.add(e);
                }
            }
        } catch (Throwable ignored) {}

        // 2. Stored DB self-mention logs strictly for this dialogId
        try {
            ReExteraDb db = ReExteraDb.get();
            if (db != null) {
                for (ReExteraDb.MentionEntry e : db.getMentionsSync(200)) {
                    if (e == null || e.did != dialogId || e.mid <= 0) continue;
                    if (seenMids.contains(e.mid)) continue;
                    seenMids.add(e.mid);
                    out.add(e);
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static boolean mentionsSelf(TLRPC.Message msg, long selfId, String selfAtLower) {
        if (msg == null) return false;
        if (msg.mentioned) return true;
        String text = msg.message;
        if (msg.entities != null && !TextUtils.isEmpty(text)) {
            for (int i = 0; i < msg.entities.size(); i++) {
                TLRPC.MessageEntity ent = msg.entities.get(i);
                if (ent instanceof TLRPC.TL_messageEntityMentionName) {
                    if (((TLRPC.TL_messageEntityMentionName) ent).user_id == selfId) {
                        return true;
                    }
                } else if (ent instanceof TLRPC.TL_messageEntityMention && selfAtLower != null) {
                    int st = Math.max(0, ent.offset);
                    int en = Math.min(text.length(), ent.offset + ent.length);
                    if (en > st && text.substring(st, en).toLowerCase(Locale.ROOT).equals(selfAtLower)) {
                        return true;
                    }
                }
            }
        }
        if (selfAtLower != null && !TextUtils.isEmpty(text) && text.toLowerCase(Locale.ROOT).contains(selfAtLower)) {
            return true;
        }
        return false;
    }

    // ===================== ">" COMPACT 5-LOGO RECENT CHANNELS / GROUPS PANEL =====================

    private static final class DockEntry {
        final long did;
        final int mid;
        final String title;
        final String kind;
        final boolean pinned;

        DockEntry(long did, int mid, String title, String kind, boolean pinned) {
            this.did = did;
            this.mid = mid;
            this.title = title;
            this.kind = kind;
            this.pinned = pinned;
        }
    }

    private static void toggleRecentLogosMiniPanel(final ChatActivity chat, final ViewGroup container,
                                                   final int account, final long currentDid) {
        if (dismissFloatingPopup(container, "logos")) {
            return;
        }
        final Context ctx = chat.getParentActivity() != null ? chat.getParentActivity() : container.getContext();
        if (ctx == null) return;

        final ArrayList<DockEntry> dockItems = buildTopFiveDockEntries(account, currentDid);

        FrameLayout overlay = new FrameLayout(ctx);
        overlay.setTag(TAG_FLOATING_POPUP);
        overlay.setTag(R.id.fit_width_tag, "logos");
        overlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissFloatingPopup(container, null);
            }
        });

        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        panel.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        panel.setElevation(AndroidUtilities.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(18));
        bg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), 0.96f));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.8f)), Theme.getColor(Theme.key_divider));
        panel.setBackground(bg);

        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView headTv = new TextView(ctx);
        headTv.setText("Son Kanallar ve Gruplar");
        headTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        headTv.setTypeface(AndroidUtilities.bold());
        headTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        topBar.addView(headTv, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 10, 0));

        TextView pinThisTv = new TextView(ctx);
        boolean curPinned = isDialogPinned(currentDid);
        pinThisTv.setText(curPinned ? "Sabitli" : "+ Sabitle");
        pinThisTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        pinThisTv.setTypeface(AndroidUtilities.bold());
        pinThisTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        pinThisTv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                togglePinDialog(chat, account, currentDid);
                dismissFloatingPopup(container, null);
                toggleRecentLogosMiniPanel(chat, container, account, currentDid);
            }
        });
        topBar.addView(pinThisTv, LayoutHelper.createLinear(-2, -2));
        panel.addView(topBar, LayoutHelper.createLinear(-1, -2, 0, 2, 0, 2, 8));

        if (dockItems.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("Başka kanal veya gruba girdiğinizde son 5 logo burada görünür.");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
            empty.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            panel.addView(empty, LayoutHelper.createLinear(230, -2));
        } else {
            HorizontalScrollView hScroll = new HorizontalScrollView(ctx);
            hScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            MessagesController mc = MessagesController.getInstance(account);
            for (int i = 0; i < dockItems.size(); i++) {
                final DockEntry entry = dockItems.get(i);
                View logoCell = buildLogoCell(ctx, mc, account, entry, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dismissFloatingPopup(container, null);
                        openTarget(chat, entry.did, entry.mid);
                    }
                }, new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        dismissFloatingPopup(container, null);
                        showLogoContextOptions(chat, account, entry);
                        return true;
                    }
                });
                row.addView(logoCell, LayoutHelper.createLinear(56, -2, 0, i == 0 ? 0 : 4, 0, 0, 0));
            }
            hScroll.addView(row);
            panel.addView(hScroll, LayoutHelper.createLinear(-2, -2));
        }

        panel.setAlpha(0f);
        panel.setScaleX(0.92f);
        panel.setScaleY(0.92f);
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(145).start();

        int topPx = ActionBar.getCurrentActionBarHeight() + AndroidUtilities.statusBarHeight + AndroidUtilities.dp(56);
        int topDp = Math.max(114, (int) (topPx / Math.max(1f, AndroidUtilities.density)));
        overlay.addView(panel, LayoutHelper.createFrame(-2, -2, Gravity.TOP | Gravity.RIGHT, 12, topDp, 50, 0));
        container.addView(overlay, LayoutHelper.createFrame(-1, -1));
    }

    private static View buildLogoCell(Context ctx, MessagesController mc, int account, DockEntry entry,
                                      View.OnClickListener onTap, View.OnLongClickListener onLong) {
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(AndroidUtilities.dp(3), AndroidUtilities.dp(4), AndroidUtilities.dp(3), AndroidUtilities.dp(4));
        cell.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 12, 12));
        cell.setOnClickListener(onTap);
        cell.setOnLongClickListener(onLong);

        FrameLayout avatarWrap = new FrameLayout(ctx);
        if (entry.pinned) {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setStroke(AndroidUtilities.dp(2f), Theme.getColor(Theme.key_featuredStickers_addButton));
            avatarWrap.setBackground(ring);
        }
        avatarWrap.setPadding(AndroidUtilities.dp(2.5f), AndroidUtilities.dp(2.5f), AndroidUtilities.dp(2.5f), AndroidUtilities.dp(2.5f));

        BackupImageView avatarView = new BackupImageView(ctx);
        avatarView.setRoundRadius(AndroidUtilities.dp(21));
        AvatarDrawable avatarDrawable = new AvatarDrawable();
        TLObject peerObj = null;
        if (entry.did > 0) {
            TLRPC.User u = mc.getUser(entry.did);
            peerObj = u;
            if (u != null) avatarDrawable.setInfo(account, u);
            else avatarDrawable.setInfo(entry.did, entry.title, "");
        } else {
            TLRPC.Chat c = mc.getChat(-entry.did);
            peerObj = c;
            if (c != null) avatarDrawable.setInfo(account, c);
            else avatarDrawable.setInfo(entry.did, entry.title, "");
        }
        avatarView.setForUserOrChat(peerObj, avatarDrawable);
        avatarWrap.addView(avatarView, LayoutHelper.createFrame(42, 42, Gravity.CENTER));
        cell.addView(avatarWrap, LayoutHelper.createLinear(47, 47));

        TextView label = new TextView(ctx);
        label.setText(entry.title);
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
        label.setTextColor(entry.pinned
                ? Theme.getColor(Theme.key_featuredStickers_addButton)
                : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        if (entry.pinned) label.setTypeface(AndroidUtilities.bold());
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        cell.addView(label, LayoutHelper.createLinear(52, -2, 0, 0, 3, 0, 0));
        return cell;
    }

    private static void showLogoContextOptions(final ChatActivity chat, final int account, final DockEntry entry) {
        final Context ctx = chat.getParentActivity();
        if (ctx == null) return;
        final boolean pinned = isDialogPinned(entry.did);
        CharSequence[] opts = {
                pinned ? "Sabitlemeyi Kaldır" : "Hızlı Panele Sabitle",
                "Hakkında (Profil ve Bilgiler)",
                "ID ve DC Bilgi Kartı",
                "TEStgram Sohbet Ayarları",
                "Son Listeden Kaldır"
        };
        int[] icons = {
                pinned ? R.drawable.msg_unpin : R.drawable.msg_pin,
                R.drawable.msg_openprofile,
                R.drawable.msg_info,
                R.drawable.msg_settings,
                R.drawable.msg_delete
        };
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, chat.getResourceProvider());
        b.setTitle(entry.title, true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == 0) {
                togglePinDialog(chat, account, entry.did);
            } else if (which == 1) {
                Bundle args = new Bundle();
                if (entry.did > 0) {
                    args.putLong("user_id", entry.did);
                } else {
                    args.putLong("chat_id", -entry.did);
                }
                chat.presentFragment(new ProfileActivity(args));
            } else if (which == 2) {
                AccountInfoBottomSheet.showForDialog(ctx, account, entry.did);
            } else if (which == 3) {
                chat.presentFragment(CategoryHubFragment.newInstance(CategoryHubFragment.CAT_CHATS));
            } else if (which == 4) {
                removeDialogFromRecentAndSaved(entry.did);
                Toast.makeText(ctx, entry.title + " listeden kaldırıldı", Toast.LENGTH_SHORT).show();
            }
        });
        chat.showDialog(b.create());
    }

    private static ArrayList<DockEntry> buildTopFiveDockEntries(int account, long currentDid) {
        ArrayList<DockEntry> result = new ArrayList<>();
        ArrayList<Long> addedDids = new ArrayList<>();
        MessagesController mc = MessagesController.getInstance(account);

        JSONArray savedArr = loadJsonArray(Settings.getQuickSavedItemsJson());
        for (int i = 0; i < savedArr.length() && result.size() < DOCK_LOGO_LIMIT; i++) {
            JSONObject o = savedArr.optJSONObject(i);
            if (o == null) continue;
            long did = o.optLong("did", 0L);
            if (did == 0L || did == currentDid || addedDids.contains(did)) continue;
            addedDids.add(did);
            String title = resolveDialogTitle(mc, did);
            if (title.startsWith("Sohbet ")) title = o.optString("title", title);
            result.add(new DockEntry(did, o.optInt("mid", 0), title, o.optString("kind", resolveDialogKind(mc, did)), true));
        }

        // Prioritize channels, live broadcasts, and groups first, then private chats
        JSONArray recentArr = loadJsonArray(Settings.getQuickRecentChatsJson());
        for (int pass = 0; pass < 2 && result.size() < DOCK_LOGO_LIMIT; pass++) {
            for (int i = 0; i < recentArr.length() && result.size() < DOCK_LOGO_LIMIT; i++) {
                JSONObject o = recentArr.optJSONObject(i);
                if (o == null) continue;
                long did = o.optLong("did", 0L);
                if (did == 0L || did == currentDid || addedDids.contains(did)) continue;
                String kind = o.optString("kind", resolveDialogKind(mc, did));
                boolean isChannelOrGroup = "channel".equals(kind) || "live".equals(kind) || "group".equals(kind);
                if (pass == 0 && !isChannelOrGroup) continue;
                if (pass == 1 && isChannelOrGroup) continue;
                addedDids.add(did);
                String title = resolveDialogTitle(mc, did);
                if (title.startsWith("Sohbet ")) title = o.optString("title", title);
                result.add(new DockEntry(did, o.optInt("mid", 0), title, kind, false));
            }
        }
        return result;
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

    private static boolean isDialogPinned(long did) {
        JSONArray arr = loadJsonArray(Settings.getQuickSavedItemsJson());
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optLong("did", 0L) == did) return true;
        }
        return false;
    }

    private static void togglePinDialog(ChatActivity chat, int account, long dialogId) {
        MessagesController mc = MessagesController.getInstance(account);
        String title = resolveDialogTitle(mc, dialogId);
        String kind = resolveDialogKind(mc, dialogId);
        JSONArray arr = loadJsonArray(Settings.getQuickSavedItemsJson());
        JSONArray out = new JSONArray();
        boolean removed = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optLong("did", 0L) == dialogId) {
                removed = true;
                continue;
            }
            out.put(o);
        }
        if (!removed) {
            try {
                JSONObject item = new JSONObject();
                item.put("did", dialogId);
                item.put("mid", 0);
                item.put("title", title);
                item.put("kind", kind);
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
        try {
            BulletinFactory.of(chat).createSimpleBulletin(
                    R.raw.info,
                    !removed ? (title + " hızlı panele sabitlendi.") : (title + " sabitlemesi kaldırıldı.")
            ).show();
        } catch (Throwable ignored) {}
    }

    private static void removeDialogFromRecentAndSaved(long did) {
        JSONArray rec = loadJsonArray(Settings.getQuickRecentChatsJson());
        JSONArray outRec = new JSONArray();
        for (int i = 0; i < rec.length(); i++) {
            JSONObject o = rec.optJSONObject(i);
            if (o != null && o.optLong("did", 0L) != did) outRec.put(o);
        }
        Settings.setQuickRecentChatsJson(outRec.toString());

        JSONArray sav = loadJsonArray(Settings.getQuickSavedItemsJson());
        JSONArray outSav = new JSONArray();
        for (int i = 0; i < sav.length(); i++) {
            JSONObject o = sav.optJSONObject(i);
            if (o != null && o.optLong("did", 0L) != did) outSav.put(o);
        }
        Settings.setQuickSavedItemsJson(outSav.toString());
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
