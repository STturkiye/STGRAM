package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.db.ReExteraDb;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * NekoGram-style rich Message Details BottomSheet for TEStgram.
 * Grouped cards with tap-to-copy rows + "Tümünü Kopyala" button.
 */
public class MessageDetailsBottomSheet extends BottomSheet {
    private final StringBuilder allText = new StringBuilder();
    private final org.json.JSONObject jsonDump = new org.json.JSONObject();
    private final Context ctx;
    private final LinearLayout content;

    public static void show(Context context, MessageObject msg) {
        if (context == null || msg == null || msg.messageOwner == null) {
            return;
        }
        try {
            new MessageDetailsBottomSheet(context, msg).show();
        } catch (Throwable ignored) {}
    }

    private MessageDetailsBottomSheet(Context context, MessageObject msg) {
        super(context, false);
        this.ctx = context;
        setApplyBottomPadding(false);
        setApplyTopPadding(false);

        int bgColor = Theme.getColor(Theme.key_dialogBackground);
        int textColor = Theme.getColor(Theme.key_dialogTextBlack);
        int subColor = Theme.getColor(Theme.key_dialogTextGray2);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgColor);

        // Header handle
        View handle = new View(context);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setCornerRadius(AndroidUtilities.dp(2));
        handleBg.setColor(Theme.getColor(Theme.key_sheet_scrollUp));
        handle.setBackground(handleBg);
        root.addView(handle, LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL, 0, 10, 0, 6));

        // Title row
        LinearLayout titleRow = new LinearLayout(context);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(6), AndroidUtilities.dp(20), AndroidUtilities.dp(10));

        ImageView icon = new ImageView(context);
        icon.setImageDrawable(StgramDrawables.createIcon(StgramDrawables.ICON_SHIELD, accent, 26));
        titleRow.addView(icon, LayoutHelper.createLinear(26, 26, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

        LinearLayout titleCol = new LinearLayout(context);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView titleTv = new TextView(context);
        titleTv.setText("Mesaj Bilgisi");
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(textColor);
        titleCol.addView(titleTv);

        TextView subTv = new TextView(context);
        subTv.setText("Kopyalamak için herhangi bir satıra dokunun");
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        subTv.setTextColor(subColor);
        titleCol.addView(subTv);
        titleRow.addView(titleCol, LayoutHelper.createLinear(0, -2, 1f));
        root.addView(titleRow);

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        scroll.addView(content);
        root.addView(scroll, LayoutHelper.createLinear(-1, 0, 1f));

        populate(msg);

        // Action buttons row (Copy All + Copy JSON)
        LinearLayout btnRow = new LinearLayout(context);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(6), AndroidUtilities.dp(14), AndroidUtilities.dp(14));

        TextView copyAllBtn = new TextView(context);
        copyAllBtn.setText("Tümünü Kopyala");
        copyAllBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        copyAllBtn.setTypeface(AndroidUtilities.bold());
        copyAllBtn.setGravity(Gravity.CENTER);
        copyAllBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(AndroidUtilities.dp(12));
        btnBg.setColor(accent);
        copyAllBtn.setBackground(btnBg);
        org.telegram.ui.Components.ScaleStateListAnimator.apply(copyAllBtn, 0.04f, 1.5f);
        copyAllBtn.setOnClickListener(v -> {
            AndroidUtilities.addToClipboard(allText.toString().trim());
            Toast.makeText(ctx, "Tüm mesaj bilgileri kopyalandı", Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(copyAllBtn, LayoutHelper.createLinear(0, 46, 1.3f, 0, 0, 8, 0));

        TextView jsonBtn = new TextView(context);
        jsonBtn.setText("JSON Kopyala");
        jsonBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        jsonBtn.setTypeface(AndroidUtilities.bold());
        jsonBtn.setGravity(Gravity.CENTER);
        jsonBtn.setTextColor(accent);
        GradientDrawable jsonBg = new GradientDrawable();
        jsonBg.setCornerRadius(AndroidUtilities.dp(12));
        jsonBg.setColor(Theme.multAlpha(accent, 0.14f));
        jsonBtn.setBackground(jsonBg);
        org.telegram.ui.Components.ScaleStateListAnimator.apply(jsonBtn, 0.04f, 1.5f);
        jsonBtn.setOnClickListener(v -> {
            try {
                AndroidUtilities.addToClipboard(jsonDump.toString(2));
                Toast.makeText(ctx, "JSON olarak kopyalandı", Toast.LENGTH_SHORT).show();
            } catch (Throwable ignored) {}
        });
        btnRow.addView(jsonBtn, LayoutHelper.createLinear(0, 46, 1f));
        root.addView(btnRow, LayoutHelper.createLinear(-1, -2));

        setCustomView(root);
    }

    private void populate(MessageObject msg) {
        TLRPC.Message m = msg.messageOwner;
        MessagesController mc = MessagesController.getInstance(msg.currentAccount);
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault());
        long did = msg.getDialogId();
        int mid = msg.getId();

        // 1. Privacy / One-time TTL card
        int savedTtl = ReExteraDb.get() != null ? ReExteraDb.get().getOneTimeTtl(did, mid) : 0;
        if (savedTtl <= 0 && m.media != null && m.media.ttl_seconds > 0) {
            savedTtl = m.media.ttl_seconds;
        } else if (savedTtl <= 0 && m.ttl > 0) {
            savedTtl = m.ttl;
        }
        if (savedTtl > 0) {
            LinearLayout ttlCard = startCard("Gizlilik ve Süre");
            String ttlDesc = savedTtl == Integer.MAX_VALUE ? "Tek seferlik (1x)" : (savedTtl + " saniye süreli");
            addRow(ttlCard, "Medya Türü", ttlDesc);
            addRow(ttlCard, "Koruma Durumu", "Yerel olarak korundu (süresi dolmaz)");
        }

        // 2. Message Card
        LinearLayout msgCard = startCard("Mesaj");
        addRow(msgCard, "Mesaj ID", String.valueOf(mid));
        if (m.grouped_id != 0) {
            addRow(msgCard, "Grup / Albüm ID", String.valueOf(m.grouped_id));
        }
        if (m.date > 0) {
            addRow(msgCard, "Gönderim Tarihi", sdf.format(new Date(m.date * 1000L)));
        }
        if (m.edit_date > 0) {
            addRow(msgCard, "Düzenlenme", sdf.format(new Date(m.edit_date * 1000L)));
        }
        if (msg.isOut() && ReExteraDb.get() != null) {
            int readDate = ReExteraDb.get().getReadDate(did, mid);
            if (readDate > 0) {
                addRow(msgCard, "Okunma Zamanı", sdf.format(new Date(readDate * 1000L)));
            }
        }
        addRow(msgCard, "Yön", msg.isOut() ? "Giden mesaj" : "Gelen mesaj");
        if (m.views > 0) {
            addRow(msgCard, "Görüntülenme", String.valueOf(m.views));
        }
        if (m.forwards > 0) {
            addRow(msgCard, "İletim Sayısı", String.valueOf(m.forwards));
        }
        String rawText = !TextUtils.isEmpty(m.message) ? m.message : (msg.caption != null ? msg.caption.toString() : "");
        if (!rawText.isEmpty()) {
            addRow(msgCard, "Metin Uzunluğu", rawText.length() + " karakter");
        }
        if (m.reply_to != null && m.reply_to.reply_to_msg_id > 0) {
            addRow(msgCard, "Yanıtlanan Mesaj", "#" + m.reply_to.reply_to_msg_id);
        }
        if (m.noforwards) {
            addRow(msgCard, "İçerik Koruması", "Açık (İletim kısıtlı)");
        }

        // 3. Sender Card
        long senderId = MessageObject.getFromChatId(m);
        if (senderId != 0) {
            LinearLayout sCard = startCard("Gönderen");
            addRow(sCard, "Gönderen ID", String.valueOf(senderId));
            if (senderId > 0) {
                TLRPC.User u = mc.getUser(senderId);
                if (u != null) {
                    String name = ContactsController.formatName(u.first_name, u.last_name);
                    if (!TextUtils.isEmpty(name)) addRow(sCard, "Ad", name);
                    String un = UserObject.getPublicUsername(u);
                    if (!TextUtils.isEmpty(un)) addRow(sCard, "Kullanıcı Adı", "@" + un);
                    if (u.photo != null && u.photo.dc_id > 0) {
                        addRow(sCard, "Veri Merkezi (DC)", AccountInfoBottomSheet.formatDc(u.photo.dc_id));
                    }
                    addRow(sCard, "Tahmini Hesap Açılışı", AccountInfoBottomSheet.estimateCreationDate(senderId));
                    if (u.bot) addRow(sCard, "Tür", "Bot");
                }
                final long finalSenderId = senderId;
                final int finalAcc = msg.currentAccount;
                TextView openAccountCardBtn = new TextView(ctx);
                openAccountCardBtn.setText("Hesap / DC Bilgi Kartını Aç");
                openAccountCardBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
                openAccountCardBtn.setTypeface(AndroidUtilities.bold());
                openAccountCardBtn.setGravity(Gravity.CENTER);
                openAccountCardBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
                openAccountCardBtn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
                openAccountCardBtn.setBackground(Theme.getSelectorDrawable(false));
                openAccountCardBtn.setOnClickListener(v -> AccountInfoBottomSheet.show(ctx, finalAcc, finalSenderId));
                View divBtn = new View(ctx);
                divBtn.setBackgroundColor(Theme.getColor(Theme.key_divider));
                sCard.addView(divBtn, LayoutHelper.createLinear(-1, 1, 0, 14, 0, 14, 0));
                sCard.addView(openAccountCardBtn, LayoutHelper.createLinear(-1, -2));
            } else {
                TLRPC.Chat c = mc.getChat(-senderId);
                if (c != null) {
                    if (!TextUtils.isEmpty(c.title)) addRow(sCard, "Ad", c.title);
                    String un = ChatObject.getPublicUsername(c);
                    if (!TextUtils.isEmpty(un)) addRow(sCard, "Kullanıcı Adı", "@" + un);
                }
            }
        }

        // 4. Chat Card
        LinearLayout cCard = startCard("Sohbet");
        addRow(cCard, "Sohbet ID", String.valueOf(did));
        if (did > 0) {
            TLRPC.User u = mc.getUser(did);
            if (u != null) {
                addRow(cCard, "Sohbet Adı", ContactsController.formatName(u.first_name, u.last_name));
                String un = UserObject.getPublicUsername(u);
                if (!TextUtils.isEmpty(un)) addRow(cCard, "Kullanıcı Adı", "@" + un);
                addRow(cCard, "Tür", u.bot ? "Bot Sohbeti" : "Özel Sohbet");
            }
        } else if (did < 0) {
            TLRPC.Chat c = mc.getChat(-did);
            if (c != null) {
                addRow(cCard, "Sohbet Adı", c.title);
                String un = ChatObject.getPublicUsername(c);
                if (!TextUtils.isEmpty(un)) addRow(cCard, "Kullanıcı Adı", "@" + un);
                addRow(cCard, "Tür", ChatObject.isChannel(c) && !c.megagroup ? "Kanal" : (c.megagroup ? "Süper Grup" : "Grup"));
                if (c.photo != null && c.photo.dc_id > 0) {
                    addRow(cCard, "Veri Merkezi (DC)", "DC " + c.photo.dc_id);
                }
            }
        }

        // 5. Media / Technical Card
        ArrayList<String[]> mediaRows = new ArrayList<>();
        TLRPC.Document doc = msg.getDocument();
        if (doc != null) {
            String fileName = FileLoader.getDocumentFileName(doc);
            if (!TextUtils.isEmpty(fileName)) mediaRows.add(new String[]{"Dosya Adı", fileName});
            if (!TextUtils.isEmpty(doc.mime_type)) mediaRows.add(new String[]{"MIME Türü", doc.mime_type});
            if (doc.size > 0) mediaRows.add(new String[]{"Boyut", AndroidUtilities.formatFileSize(doc.size)});
            if (doc.dc_id > 0) mediaRows.add(new String[]{"Medya DC", "DC " + doc.dc_id});
            if (doc.attributes != null) {
                for (TLRPC.DocumentAttribute a : doc.attributes) {
                    if (a instanceof TLRPC.TL_documentAttributeVideo) {
                        TLRPC.TL_documentAttributeVideo v = (TLRPC.TL_documentAttributeVideo) a;
                        if (v.w > 0 && v.h > 0) mediaRows.add(new String[]{"Çözünürlük", v.w + " × " + v.h});
                        if (v.duration > 0) mediaRows.add(new String[]{"Süre", AndroidUtilities.formatShortDuration((int) v.duration)});
                    } else if (a instanceof TLRPC.TL_documentAttributeImageSize) {
                        mediaRows.add(new String[]{"Çözünürlük", a.w + " × " + a.h});
                    } else if (a instanceof TLRPC.TL_documentAttributeAudio) {
                        TLRPC.TL_documentAttributeAudio au = (TLRPC.TL_documentAttributeAudio) a;
                        if (au.duration > 0) mediaRows.add(new String[]{"Süre", AndroidUtilities.formatShortDuration((int) au.duration)});
                    }
                }
            }
            if (!TextUtils.isEmpty(msg.messageOwner.attachPath)) {
                mediaRows.add(new String[]{"Yerel Dosya", msg.messageOwner.attachPath});
            }
        } else if (m.media != null && m.media.photo instanceof TLRPC.TL_photo) {
            TLRPC.TL_photo photo = (TLRPC.TL_photo) m.media.photo;
            mediaRows.add(new String[]{"Medya Türü", "Fotoğraf"});
            if (photo.dc_id > 0) mediaRows.add(new String[]{"Medya DC", "DC " + photo.dc_id});
            if (photo.sizes != null && !photo.sizes.isEmpty()) {
                TLRPC.PhotoSize best = FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize());
                if (best != null) {
                    if (best.w > 0 && best.h > 0) mediaRows.add(new String[]{"Çözünürlük", best.w + " × " + best.h});
                    if (best.size > 0) mediaRows.add(new String[]{"Boyut", AndroidUtilities.formatFileSize(best.size)});
                }
            }
        }
        if (!mediaRows.isEmpty()) {
            LinearLayout mCard = startCard("Medya ve Teknik");
            for (String[] pair : mediaRows) {
                addRow(mCard, pair[0], pair[1]);
            }
        }
    }

    private LinearLayout startCard(String header) {
        TextView h = new TextView(ctx);
        h.setText(header.toUpperCase(new Locale("tr", "TR")));
        h.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        h.setTypeface(AndroidUtilities.bold());
        h.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
        h.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(10), AndroidUtilities.dp(8), AndroidUtilities.dp(4));
        content.addView(h);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.5f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);
        content.addView(card, LayoutHelper.createLinear(-1, -2));

        allText.append("\n[").append(header).append("]\n");
        return card;
    }

    private void addRow(LinearLayout card, final String label, final String value) {
        if (TextUtils.isEmpty(value)) return;
        allText.append(label).append(": ").append(value).append("\n");
        try { jsonDump.put(label, value); } catch (Throwable ignored) {}

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(9), AndroidUtilities.dp(14), AndroidUtilities.dp(9));
        row.setBackground(Theme.getSelectorDrawable(false));
        row.setOnClickListener(v -> {
            AndroidUtilities.addToClipboard(value);
            Toast.makeText(ctx, label + " kopyalandı", Toast.LENGTH_SHORT).show();
        });

        TextView labelTv = new TextView(ctx);
        labelTv.setText(label);
        labelTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        labelTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        row.addView(labelTv);

        TextView valTv = new TextView(ctx);
        valTv.setText(value);
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
        valTv.setTypeface(Typeface.MONOSPACE);
        valTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        valTv.setPadding(0, AndroidUtilities.dp(2), 0, 0);
        row.addView(valTv);

        if (card.getChildCount() > 0) {
            View div = new View(ctx);
            div.setBackgroundColor(Theme.getColor(Theme.key_divider));
            card.addView(div, LayoutHelper.createLinear(-1, 1, 0, 14, 0, 14, 0));
        }
        card.addView(row, LayoutHelper.createLinear(-1, -2));
    }
}
