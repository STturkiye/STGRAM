package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.text.TextUtils;
import android.util.Base64;
import android.widget.Toast;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ActionBar.AlertDialog;

/**
 * Mesaj Metin ve Geliştirici Araçları (OctoGram / NekoGram inspired).
 * Purely local on-device text analysis, link/mention extraction, Base64, SHA-256, and cleanup.
 */
public final class TextToolsHelper {
    private static final Pattern EXTRACT_PATTERN = Pattern.compile("(https?://[^\\s]+|@[A-Za-z0-9_]{3,}|#[\\p{L}0-9_]+)");

    private TextToolsHelper() {}

    public static void show(final Context ctx, MessageObject msg) {
        if (ctx == null || msg == null) return;
        final String text = extractRawText(msg);
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(ctx, "Bu mesajda işlenecek metin yok.", Toast.LENGTH_SHORT).show();
            return;
        }
        showForText(ctx, text);
    }

    /**
     * Standalone launcher for Settings -> Geliştirici / Mini Araçlar.
     * Pre-fills clipboard text if present, lets user edit/paste, then opens the BottomSheet tools.
     */
    public static void showStandalone(final Context ctx) {
        if (ctx == null) return;
        String initial = "";
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(ctx);
                if (cs != null) initial = cs.toString();
            }
        } catch (Throwable ignored) {}

        final org.telegram.ui.Components.EditTextBoldCursor input = new org.telegram.ui.Components.EditTextBoldCursor(ctx);
        input.setBackground(org.telegram.ui.ActionBar.Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        input.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        input.setHint("Analiz / Base64 / SHA-256 için metin girin veya yapıştırın");
        input.setMaxLines(6);
        if (!TextUtils.isEmpty(initial)) {
            input.setText(initial);
        }

        android.widget.FrameLayout wrap = new android.widget.FrameLayout(ctx);
        wrap.addView(input, org.telegram.ui.Components.LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Metin ve Geliştirici Araçları")
                .setView(wrap)
                .setPositiveButton("Araçları Aç", (d, w) -> {
                    String val = input.getText().toString();
                    if (TextUtils.isEmpty(val)) {
                        Toast.makeText(ctx, "İşlenecek metin boş.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    showForText(ctx, val);
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    public static void showForText(final Context ctx, final String text) {
        if (ctx == null || TextUtils.isEmpty(text)) return;
        CharSequence[] options = {
                "Kelime / Karakter / Satır Analizi",
                "Linkleri, @Kullanıcıları ve #Etiketleri Ayıkla",
                "Temiz Metin Kopyala (Fazla Boşlukları Sil)",
                "BÜYÜK HARFE Çevir ve Kopyala",
                "küçük harfe Çevir ve Kopyala",
                "Metni Ters Çevir ve Kopyala",
                "Base64 Kodla ve Kopyala",
                "Base64 Çöz ve Kopyala",
                "SHA-256 Özetini (Hash) Kopyala",
                "Biçimlendirme Stüdyosu (Kalın / Kod / Spoiler)"
        };
        int[] icons = {
                org.telegram.messenger.R.drawable.msg_stats,
                org.telegram.messenger.R.drawable.msg_link2,
                org.telegram.messenger.R.drawable.msg_copy,
                org.telegram.messenger.R.drawable.msg_edit,
                org.telegram.messenger.R.drawable.msg_edit,
                org.telegram.messenger.R.drawable.msg_repeat,
                org.telegram.messenger.R.drawable.msg_log,
                org.telegram.messenger.R.drawable.msg_log,
                org.telegram.messenger.R.drawable.msg_secret,
                org.telegram.messenger.R.drawable.msg_theme
        };

        org.telegram.ui.ActionBar.BottomSheet.Builder sheet = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx);
        sheet.setTitle("Metin Araçları", true);
        sheet.setItems(options, icons, (d, which) -> {
            switch (which) {
                case 0:
                    showAnalysis(ctx, text);
                    break;
                case 1:
                    extractEntities(ctx, text);
                    break;
                case 2:
                    copyWithToast(ctx, cleanText(text), "Temiz metin kopyalandı.");
                    break;
                case 3:
                    copyWithToast(ctx, text.toUpperCase(new Locale("tr", "TR")), "BÜYÜK HARF kopyalandı.");
                    break;
                case 4:
                    copyWithToast(ctx, text.toLowerCase(new Locale("tr", "TR")), "küçük harf kopyalandı.");
                    break;
                case 5:
                    copyWithToast(ctx, new StringBuilder(text).reverse().toString(), "Ters metin kopyalandı.");
                    break;
                case 6: {
                    String enc = Base64.encodeToString(text.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
                    copyWithToast(ctx, enc, "Base64 kodlandı ve kopyalandı.");
                    break;
                }
                case 7: {
                    try {
                        byte[] dec = Base64.decode(text.trim(), Base64.DEFAULT);
                        String s = new String(dec, StandardCharsets.UTF_8);
                        copyWithToast(ctx, s, "Base64 çözüldü ve kopyalandı.");
                    } catch (Throwable t) {
                        Toast.makeText(ctx, "Geçerli bir Base64 metni değil.", Toast.LENGTH_SHORT).show();
                    }
                    break;
                }
                case 8: {
                    copyWithToast(ctx, sha256(text), "SHA-256 özeti kopyalandı.");
                    break;
                }
                case 9: {
                    showFormatStudio(ctx, text);
                    break;
                }
            }
        });
        sheet.show();
    }

    private static String extractRawText(MessageObject msg) {
        if (msg.messageOwner != null && !TextUtils.isEmpty(msg.messageOwner.message)) {
            return msg.messageOwner.message;
        }
        if (msg.caption != null && msg.caption.length() > 0) {
            return msg.caption.toString();
        }
        if (msg.messageText != null && msg.messageText.length() > 0) {
            return msg.messageText.toString();
        }
        return "";
    }

    private static void showAnalysis(Context ctx, String text) {
        int chars = text.length();
        int charsNoSpace = text.replaceAll("\\s+", "").length();
        String trimmed = text.trim();
        int words = trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
        int lines = text.split("\r\n|\r|\n", -1).length;
        int bytes = text.getBytes(StandardCharsets.UTF_8).length;
        String report = "Karakter (toplam): " + chars
                + "\nKarakter (boşluksuz): " + charsNoSpace
                + "\nKelime sayısı: " + words
                + "\nSatır sayısı: " + lines
                + "\nUTF-8 boyutu: " + bytes + " bayt"
                + "\nSHA-256 (kısa): " + sha256(text).substring(0, 16);
        new AlertDialog.Builder(ctx)
                .setTitle("Metin Analizi")
                .setMessage(report)
                .setPositiveButton("Kopyala", (d, w) -> copyWithToast(ctx, report, "Analiz kopyalandı."))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private static void extractEntities(Context ctx, String text) {
        LinkedHashSet<String> found = new LinkedHashSet<>();
        Matcher m = EXTRACT_PATTERN.matcher(text);
        while (m.find()) {
            found.add(m.group(1));
        }
        if (found.isEmpty()) {
            Toast.makeText(ctx, "Mesajda link, @kullanıcı veya #etiket bulunamadı.", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String item : found) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(item);
        }
        final String result = sb.toString();
        new AlertDialog.Builder(ctx)
                .setTitle("Ayıklanan Öğeler (" + found.size() + ")")
                .setMessage(result)
                .setPositiveButton("Tümünü Kopyala", (d, w) -> copyWithToast(ctx, result, "Ayıklanan öğeler kopyalandı."))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private static String cleanText(String text) {
        return text.replaceAll("[\\u200B-\\u200D\\uFEFF]", "")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static void copyWithToast(Context ctx, String val, String msg) {
        AndroidUtilities.addToClipboard(val);
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    private static void showFormatStudio(final Context ctx, final String text) {
        String[] styles = {
                "Kalın Markdown (**metin**)",
                "İtalik Markdown (__metin__)",
                "Satır İçi Kod (`metin`)",
                "Kod Bloğu (```metin```)",
                "Spoiler (||metin||)",
                "Alıntı (> satır satır)"
        };
        new AlertDialog.Builder(ctx)
                .setTitle("Biçimlendirme Stüdyosu")
                .setItems(styles, (d, which) -> {
                    String out = text;
                    switch (which) {
                        case 0: out = "**" + text + "**"; break;
                        case 1: out = "__" + text + "__"; break;
                        case 2: out = "`" + text + "`"; break;
                        case 3: out = "```\n" + text + "\n```"; break;
                        case 4: out = "||" + text + "||"; break;
                        case 5: out = "> " + text.replace("\n", "\n> "); break;
                    }
                    copyWithToast(ctx, out, "Biçimlendirilmiş metin kopyalandı.");
                })
                .setNegativeButton("İptal", null)
                .show();
    }
}
