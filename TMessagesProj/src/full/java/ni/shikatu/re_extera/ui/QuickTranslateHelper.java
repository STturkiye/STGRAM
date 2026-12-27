package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.text.TextUtils;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

/**
 * Free instant message translator (no Premium / no API key required).
 * Auto-detects source language: Turkish -> English, any other language -> Turkish,
 * with quick target language switching inside a native Telegram sheet.
 */
public final class QuickTranslateHelper {

    private QuickTranslateHelper() {}

    public static void translateMessage(final ChatActivity chatActivity, final MessageObject msg) {
        if (chatActivity == null || chatActivity.getParentActivity() == null || msg == null) return;
        final String raw = extractText(msg);
        if (TextUtils.isEmpty(raw)) {
            showInfo(chatActivity, "Bu mesajda çevrilecek metin bulunamadı.");
            return;
        }
        String defaultTarget = looksTurkish(raw) ? "en" : "tr";
        runTranslate(chatActivity, raw, defaultTarget);
    }

    private static void runTranslate(final ChatActivity chatActivity, final String rawText, final String targetLang) {
        final Context ctx = chatActivity.getParentActivity();
        if (ctx == null) return;
        final AlertDialog progress = new AlertDialog(ctx, AlertDialog.ALERT_TYPE_SPINNER);
        try {
            progress.setCanCancel(true);
            progress.show();
        } catch (Throwable ignored) {}

        Utilities.globalQueue.postRunnable(() -> {
            String translated = null;
            String detectedLang = "auto";
            String error = null;
            try {
                String encoded = URLEncoder.encode(rawText.length() > 2500 ? rawText.substring(0, 2500) : rawText, "UTF-8");
                String api = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl="
                        + URLEncoder.encode(targetLang, "UTF-8") + "&dt=t&q=" + encoded;
                HttpURLConnection conn = (HttpURLConnection) new URL(api).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                int code = conn.getResponseCode();
                BufferedReader br = new BufferedReader(new InputStreamReader(
                        code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                conn.disconnect();

                if (code == 200) {
                    JSONArray root = new JSONArray(sb.toString());
                    JSONArray segments = root.optJSONArray(0);
                    StringBuilder out = new StringBuilder();
                    if (segments != null) {
                        for (int i = 0; i < segments.length(); i++) {
                            JSONArray seg = segments.optJSONArray(i);
                            if (seg != null && !seg.isNull(0)) {
                                out.append(seg.optString(0, ""));
                            }
                        }
                    }
                    translated = out.toString().trim();
                    if (root.length() > 2 && !root.isNull(2)) {
                        detectedLang = root.optString(2, "auto");
                    }
                } else {
                    error = "HTTP " + code;
                }
            } catch (Throwable t) {
                error = t.getMessage();
            }

            final String fTranslated = translated;
            final String fDetected = detectedLang;
            final String fError = error;
            AndroidUtilities.runOnUIThread(() -> {
                try { progress.dismiss(); } catch (Throwable ignored) {}
                if (TextUtils.isEmpty(fTranslated)) {
                    showInfo(chatActivity, "Çeviri başarısız: " + (fError != null ? fError : "Bilinmeyen hata"));
                    return;
                }
                showResultDialog(chatActivity, rawText, fTranslated, fDetected, targetLang);
            });
        });
    }

    private static void showResultDialog(
            final ChatActivity chatActivity,
            final String rawText,
            final String translated,
            final String detectedLang,
            final String targetLang
    ) {
        final Context ctx = chatActivity.getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle("Hızlı Çeviri (" + detectedLang.toUpperCase() + " → " + targetLang.toUpperCase() + ")")
                .setMessage(translated)
                .setPositiveButton("Çeviriyi Kopyala", (d, w) -> {
                    AndroidUtilities.addToClipboard(translated);
                    try { BulletinFactory.of(chatActivity).createCopyBulletin("Çeviri kopyalandı.").show(); } catch (Throwable ignored) {}
                })
                .setNeutralButton("Dil Değiştir", (d, w) -> showLanguagePicker(chatActivity, rawText))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private static void showLanguagePicker(final ChatActivity chatActivity, final String rawText) {
        final Context ctx = chatActivity.getParentActivity();
        if (ctx == null) return;
        final CharSequence[] labels = {"Türkçe (TR)", "İngilizce (EN)", "Almanca (DE)", "Rusça (RU)", "Arapça (AR)", "Fransızca (FR)", "İspanyolca (ES)"};
        final String[] codes = {"tr", "en", "de", "ru", "ar", "fr", "es"};
        final int[] icons = {
                R.drawable.msg_translate, R.drawable.msg_translate, R.drawable.msg_translate,
                R.drawable.msg_translate, R.drawable.msg_translate, R.drawable.msg_translate, R.drawable.msg_translate
        };
        BottomSheet.Builder sheet = new BottomSheet.Builder(ctx, false, chatActivity.getResourceProvider());
        sheet.setTitle("Hedef Dili Seçin", true);
        sheet.setItems(labels, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                runTranslate(chatActivity, rawText, codes[which]);
            }
        });
        chatActivity.showDialog(sheet.create());
    }

    private static boolean looksTurkish(String text) {
        String low = text.toLowerCase();
        int trChars = 0;
        for (int i = 0; i < low.length(); i++) {
            char c = low.charAt(i);
            if (c == 'ğ' || c == 'ş' || c == 'ı' || c == 'ö' || c == 'ü' || c == 'ç') {
                trChars++;
            }
        }
        if (trChars >= 2) return true;
        return low.contains(" merhaba") || low.startsWith("merhaba") || low.contains("selam")
                || low.contains("tamam") || low.contains("nasıl") || low.contains("teşekkür");
    }

    private static String extractText(MessageObject msg) {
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

    private static void showInfo(ChatActivity activity, String text) {
        try { BulletinFactory.of(activity).createSimpleBulletin(R.raw.info, text).show(); } catch (Throwable ignored) {}
    }
}
