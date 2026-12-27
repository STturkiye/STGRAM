package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * NekoGram / OctoGram inspired Account, DC & Registration Date Estimator Card.
 * Pure Canvas Hero Banner + structured tap-to-copy cards (zero raw emojis).
 */
public class AccountInfoBottomSheet extends BottomSheet {
    private static final long[][] ID_EPOCHS = {
            {1000000L, 2013, 10},
            {2768409L, 2013, 11},
            {7679610L, 2013, 12},
            {11538514L, 2014, 1},
            {15835244L, 2014, 2},
            {23646077L, 2014, 3},
            {38015510L, 2014, 5},
            {44653595L, 2014, 7},
            {62000000L, 2014, 11},
            {100000000L, 2015, 4},
            {150000000L, 2015, 10},
            {200000000L, 2016, 3},
            {260000000L, 2016, 9},
            {330000000L, 2017, 3},
            {420000000L, 2017, 9},
            {520000000L, 2018, 2},
            {650000000L, 2018, 9},
            {800000000L, 2019, 3},
            {1000000000L, 2019, 10},
            {1250000000L, 2020, 4},
            {1500000000L, 2020, 11},
            {1800000000L, 2021, 5},
            {2100000000L, 2021, 10},
            {5000000000L, 2022, 1},
            {5500000000L, 2022, 8},
            {6000000000L, 2023, 3},
            {6600000000L, 2023, 10},
            {7100000000L, 2024, 5},
            {7600000000L, 2024, 12},
            {8100000000L, 2025, 8},
            {8600000000L, 2026, 6}
    };

    private static final String[] MONTHS_TR = {
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    };

    private final Context ctx;
    private final LinearLayout content;
    private final StringBuilder allText = new StringBuilder();

    public static void show(Context context, int account, long userId) {
        if (context == null || userId <= 0) return;
        try {
            new AccountInfoBottomSheet(context, account, userId).show();
        } catch (Throwable ignored) {}
    }

    public static void showForDialog(Context context, int account, long dialogId) {
        if (context == null || dialogId == 0) return;
        if (dialogId > 0) {
            show(context, account, dialogId);
            return;
        }
        try {
            TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
            String title = chat != null && !TextUtils.isEmpty(chat.title) ? chat.title : ("Sohbet " + dialogId);
            String username = chat != null ? org.telegram.messenger.ChatObject.getPublicUsername(chat) : null;
            int dcId = (chat != null && chat.photo != null) ? chat.photo.dc_id : 0;
            String type = chat == null ? "Sohbet" : (org.telegram.messenger.ChatObject.isChannel(chat) && !chat.megagroup ? "Kanal" : (chat.megagroup ? "Süper Grup" : "Grup"));
            StringBuilder sb = new StringBuilder();
            sb.append("Ad: ").append(title).append("\n");
            sb.append("Sohbet ID: ").append(dialogId).append("\n");
            sb.append("Bot API ID: -100").append(Math.abs(dialogId)).append("\n");
            if (!TextUtils.isEmpty(username)) sb.append("Kullanıcı Adı: @").append(username).append("\n");
            sb.append("Tür: ").append(type).append("\n");
            sb.append("Veri Merkezi (DC): ").append(formatDc(dcId)).append("\n");
            if (chat != null && chat.participants_count > 0) {
                sb.append("Üye Sayısı: ").append(chat.participants_count).append("\n");
            }
            if (chat != null && chat.verified) sb.append("Doğrulanmış: Evet\n");
            if (chat != null && (chat.scam || chat.fake)) sb.append("Uyarı: ").append(chat.scam ? "SCAM" : "FAKE").append("\n");
            String note = ChatNotesFragment.getNote(dialogId);
            if (!TextUtils.isEmpty(note)) sb.append("Özel Not: ").append(note);
            final String report = sb.toString().trim();
            new org.telegram.ui.ActionBar.AlertDialog.Builder(context)
                    .setTitle("Sohbet / DC Bilgi Kartı")
                    .setMessage(report)
                    .setPositiveButton("Kopyala", (d, w) -> {
                        AndroidUtilities.addToClipboard(report);
                        Toast.makeText(context, "Sohbet bilgileri kopyalandı", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Kapat", null)
                    .show();
        } catch (Throwable ignored) {}
    }

    private AccountInfoBottomSheet(Context context, int account, long userId) {
        super(context, false);
        this.ctx = context;
        setApplyBottomPadding(false);
        setApplyTopPadding(false);

        int bgColor = Theme.getColor(Theme.key_dialogBackground);
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);

        TLRPC.User user = MessagesController.getInstance(account).getUser(userId);
        String displayName = user != null ? ContactsController.formatName(user.first_name, user.last_name) : ("Kullanıcı " + userId);
        if (TextUtils.isEmpty(displayName)) displayName = "Kullanıcı " + userId;
        String username = user != null ? UserObject.getPublicUsername(user) : null;
        int dcId = (user != null && user.photo != null) ? user.photo.dc_id : 0;
        String dcLabel = formatDc(dcId);
        String regEst = estimateCreationDate(userId);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgColor);

        View handle = new View(context);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setCornerRadius(AndroidUtilities.dp(2));
        handleBg.setColor(Theme.getColor(Theme.key_sheet_scrollUp));
        handle.setBackground(handleBg);
        root.addView(handle, LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL, 0, 10, 0, 4));

        // Drawn Gradient Hero Banner
        root.addView(StgramDrawables.createHeroBanner(
                context,
                StgramDrawables.ICON_SHIELD,
                displayName,
                (!TextUtils.isEmpty(username) ? ("@" + username + " · ") : "") + "ID: " + userId + " · " + regEst,
                dcId > 0 ? dcLabel.toUpperCase(new Locale("tr", "TR")) : "HESAP & DC ANALİZİ",
                0xFF0D3B66,
                0xFF1D6FA5
        ), LayoutHelper.createLinear(-1, -2));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14), AndroidUtilities.dp(10));
        scroll.addView(content);
        root.addView(scroll, LayoutHelper.createLinear(-1, 0, 1f));

        LinearLayout idCard = startCard("Kimlik ve Veri Merkezi");
        addRow(idCard, "Kullanıcı ID", String.valueOf(userId));
        if (!TextUtils.isEmpty(username)) {
            addRow(idCard, "Kullanıcı Adı", "@" + username);
        }
        addRow(idCard, "Veri Merkezi (DC)", dcLabel);
        addRow(idCard, "Tahmini Hesap Açılışı", regEst);

        LinearLayout flagsCard = startCard("Hesap Durumu ve Bayraklar");
        if (user != null) {
            String type = user.bot ? "Bot Hesabı" : (user.support ? "Resmi Destek" : "Kişisel Hesap");
            addRow(flagsCard, "Hesap Türü", type);
            addRow(flagsCard, "Telegram Premium", user.premium ? "Aktif" : "Hayır");
            addRow(flagsCard, "Doğrulanmış Rozeti", user.verified ? "Evet" : "Hayır");
            addRow(flagsCard, "Rehber Durumu", user.mutual_contact ? "Karşılıklı Kişi" : (user.contact ? "Rehberde Kayıtlı" : "Rehberde Değil"));
            if (user.scam || user.fake) {
                addRow(flagsCard, "Güvenlik Uyarısı", user.scam ? "SCAM İşaretli" : "FAKE İşaretli");
            }
            if (user.restricted) {
                addRow(flagsCard, "Hesap Kısıtlaması", "Kısıtlı Hesap");
            }
            if (user.deleted) {
                addRow(flagsCard, "Durum", "Silinmiş Hesap");
            }
        } else {
            addRow(flagsCard, "Durum", "Önbellekte tam kullanıcı verisi yok (yalnızca ID analizi)");
        }

        String note = ChatNotesFragment.getNote(userId);
        if (!TextUtils.isEmpty(note)) {
            LinearLayout noteCard = startCard("Yerel Özel Not");
            addRow(noteCard, "Notunuz", note);
        }

        // Action buttons row (Copy All + Edit Private Note)
        LinearLayout btnRow = new LinearLayout(context);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(6), AndroidUtilities.dp(14), AndroidUtilities.dp(14));

        TextView copyBtn = new TextView(context);
        copyBtn.setText("Bilgileri Kopyala");
        copyBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        copyBtn.setTypeface(AndroidUtilities.bold());
        copyBtn.setGravity(Gravity.CENTER);
        copyBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(AndroidUtilities.dp(12));
        btnBg.setColor(accent);
        copyBtn.setBackground(btnBg);
        org.telegram.ui.Components.ScaleStateListAnimator.apply(copyBtn, 0.04f, 1.5f);
        copyBtn.setOnClickListener(v -> {
            AndroidUtilities.addToClipboard(allText.toString().trim());
            Toast.makeText(ctx, "Hesap bilgileri kopyalandı", Toast.LENGTH_SHORT).show();
        });
        btnRow.addView(copyBtn, LayoutHelper.createLinear(0, 46, 1.2f, 0, 0, 8, 0));

        TextView noteBtn = new TextView(context);
        noteBtn.setText(TextUtils.isEmpty(note) ? "Özel Not Ekle" : "Notu Düzenle");
        noteBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        noteBtn.setTypeface(AndroidUtilities.bold());
        noteBtn.setGravity(Gravity.CENTER);
        noteBtn.setTextColor(accent);
        GradientDrawable noteBg = new GradientDrawable();
        noteBg.setCornerRadius(AndroidUtilities.dp(12));
        noteBg.setColor(Theme.multAlpha(accent, 0.14f));
        noteBtn.setBackground(noteBg);
        org.telegram.ui.Components.ScaleStateListAnimator.apply(noteBtn, 0.04f, 1.5f);
        final String noteDisplayName = displayName;
        noteBtn.setOnClickListener(v -> {
            dismiss();
            ChatNotesFragment.showNoteDialog(ctx, account, userId, noteDisplayName, () ->
                    Toast.makeText(ctx, "Özel not kaydedildi", Toast.LENGTH_SHORT).show()
            );
        });
        btnRow.addView(noteBtn, LayoutHelper.createLinear(0, 46, 1f));
        root.addView(btnRow, LayoutHelper.createLinear(-1, -2));

        setCustomView(root);
    }

    public static String formatDc(int dcId) {
        switch (dcId) {
            case 1: return "DC 1 · Miami (ABD)";
            case 2: return "DC 2 · Amsterdam (Avrupa)";
            case 3: return "DC 3 · Miami (ABD)";
            case 4: return "DC 4 · Amsterdam (Avrupa)";
            case 5: return "DC 5 · Singapur (Asya)";
            default: return "Bilinmiyor (Profil fotoğrafı yok)";
        }
    }

    public static String estimateCreationDate(long userId) {
        if (userId <= 0) return "Bilinmiyor";
        if (userId < ID_EPOCHS[0][0]) {
            return "Ekim 2013 öncesi (İlk kullanıcılar)";
        }
        for (int i = 1; i < ID_EPOCHS.length; i++) {
            long id0 = ID_EPOCHS[i - 1][0];
            long id1 = ID_EPOCHS[i][0];
            if (userId <= id1) {
                double frac = (double) (userId - id0) / (double) Math.max(1L, id1 - id0);
                double m0 = ID_EPOCHS[i - 1][1] * 12 + (ID_EPOCHS[i - 1][2] - 1);
                double m1 = ID_EPOCHS[i][1] * 12 + (ID_EPOCHS[i][2] - 1);
                int totalMonths = (int) Math.round(m0 + frac * (m1 - m0));
                int year = totalMonths / 12;
                int monthIdx = Math.max(0, Math.min(11, totalMonths % 12));
                return "~" + MONTHS_TR[monthIdx] + " " + year + " (Tahmini)";
            }
        }
        return "2026+ (Çok yeni hesap)";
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
