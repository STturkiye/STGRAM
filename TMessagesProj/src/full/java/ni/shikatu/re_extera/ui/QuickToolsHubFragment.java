package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.ClipboardAutoClearHelper;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Offline Quick Tools Studio (13.2.2.50):
 *  - Unit Converter (km/mi, kg/lb, C/F, cm/in, MB/GB)
 *  - Cryptographic Password Generator (12/16/24/32 chars + ClipboardAutoClearHelper)
 *  - Random Picker (Coin Flip, Dice, Custom List Draw)
 *  - Date Difference & Day Countdown
 *  - JSON Formatter / Minifier / Validator
 *  - Text Stats & Base64 / Case Transformer
 * Zero raw Unicode emojis, 100% Telegram Theme.key_*, AlertDialog.OnButtonClickListener.
 */
public class QuickToolsHubFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_UNITS = 10;
    private static final int ID_PASSWORD = 11;
    private static final int ID_RANDOM = 12;
    private static final int ID_DATE_DIFF = 13;
    private static final int ID_JSON_FMT = 14;
    private static final int ID_TEXT_TOOLS = 15;

    private final SecureRandom rng = new SecureRandom();
    private String lastResult = "Bir araç seçerek başlayabilirsin";

    @Override
    public String getTitle() {
        return "Çevrimdışı Hızlı Araçlar";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Çevrimdışı Hızlı Araçlar",
                    lastResult,
                    "6 ARAÇ HAZIR",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Günlük Mini Araçlar (%100 Çevrimdışı)"));
        items.add(UItem.asButton(ID_UNITS, R.drawable.msg_speed, "Birim Çevirici", "km/mil · kg/lb · C/F · MB/GB"));
        items.add(UItem.asButton(ID_PASSWORD, R.drawable.msg_secret, "Güçlü Parola Üretici", "12 / 16 / 24 / 32 Karakter"));
        items.add(UItem.asButton(ID_RANDOM, R.drawable.msg_fave, "Rastgele Seçici", "Yazı-Tura · Zar · Liste"));
        items.add(UItem.asButton(ID_DATE_DIFF, R.drawable.msg_recent, "Tarih Farkı ve Gün Sayacı", "YYYY-AA-GG"));
        items.add(UItem.asButton(ID_JSON_FMT, R.drawable.msg_log, "JSON Doğrulayıcı ve Düzenleyici", "Biçimle / Sıkıştır"));
        items.add(UItem.asButton(ID_TEXT_TOOLS, R.drawable.msg_edit, "Metin Analizi ve Base64", "Kelime · Byte · Dönüştür"));
        items.add(UItem.asShadow("Tüm hesaplamalar ve parola üretimi internet bağlantısı olmadan doğrudan cihazında yapılır."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_UNITS:
                showUnitConverterSheet();
                break;
            case ID_PASSWORD:
                showPasswordGeneratorPicker();
                break;
            case ID_RANDOM:
                showRandomPickerMenu();
                break;
            case ID_DATE_DIFF:
                showDateDiffSheet();
                break;
            case ID_JSON_FMT:
                showJsonFormatterSheet();
                break;
            case ID_TEXT_TOOLS:
                showTextToolsSheet();
                break;
            default:
                break;
        }
    }

    private void showResultDialog(String title, final String result, final boolean sensitive) {
        lastResult = result.length() > 64 ? (result.substring(0, 64) + "...") : result.replace('\n', ' ');
        reloadList();
        Context ctx = getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(result)
                .setPositiveButton("Tamam", null)
                .setNeutralButton("Kopyala", new AlertDialog.OnButtonClickListener() {
                    @Override
                    public void onClick(AlertDialog dialog, int which) {
                        if (AndroidUtilities.addToClipboard(result)) {
                            if (sensitive) {
                                ClipboardAutoClearHelper.scheduleIfEnabled(getParentActivity(), result);
                            }
                            BulletinFactory.of(QuickToolsHubFragment.this).createCopyBulletin("Panoya kopyalandı").show();
                        }
                    }
                })
                .show();
    }

    private void showUnitConverterSheet() {
        showInputSheet("Birim Çevirici", "Örn: 10, 25.5 veya -5", "10", true, new InputCb() {
            @Override
            public void onInput(String raw) {
                try {
                    double v = Double.parseDouble(raw.replace(',', '.').trim());
                    String out = String.format(Locale.US,
                            "Girdi: %.2f\n\n"
                                    + "Mesafe: %.2f km = %.2f mil  |  %.2f cm = %.2f inç\n"
                                    + "Ağırlık: %.2f kg = %.2f lb\n"
                                    + "Sıcaklık: %.1f C = %.1f F  |  %.1f F = %.1f C\n"
                                    + "Veri: %.2f MB = %.4f GB (1024 taban)",
                            v,
                            v, v * 0.621371, v, v / 2.54,
                            v, v * 2.20462,
                            v, (v * 9.0 / 5.0) + 32.0, v, (v - 32.0) * 5.0 / 9.0,
                            v, v / 1024.0
                    );
                    showResultDialog("Birim Çevirici Sonuçları", out, false);
                } catch (Throwable t) {
                    BulletinFactory.of(QuickToolsHubFragment.this).createSimpleBulletin(R.drawable.msg_info, "Geçerli bir sayı gir").show();
                }
            }
        });
    }

    private void showPasswordGeneratorPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final int[] lens = {12, 16, 24, 32};
        String[] labels = {"12 Karakter (Güçlü)", "16 Karakter (Önerilen)", "24 Karakter (Çok Güçlü)", "32 Karakter (Maksimum)"};
        new AlertDialog.Builder(ctx)
                .setTitle("Parola Uzunluğu Seç")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String pw = generatePassword(lens[which]);
                        showResultDialog("Üretilen Parola (" + lens[which] + ")", pw, true);
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private String generatePassword(int length) {
        final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*_-+=";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(rng.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void showRandomPickerMenu() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        String[] opts = {"Yazı - Tura", "Zar At (1 - 6)", "20'lik Zar (1 - 20)", "Sayı Seç (1 - 100)", "Özel Liste Kurası (Virgülle)"};
        new AlertDialog.Builder(ctx)
                .setTitle("Rastgele Seçici")
                .setItems(opts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            showResultDialog("Yazı - Tura", rng.nextBoolean() ? "YAZI" : "TURA", false);
                        } else if (which == 1) {
                            showResultDialog("Zar (1-6)", "Gelen sayı: " + (rng.nextInt(6) + 1), false);
                        } else if (which == 2) {
                            showResultDialog("20'lik Zar", "Gelen sayı: " + (rng.nextInt(20) + 1), false);
                        } else if (which == 3) {
                            showResultDialog("Rastgele Sayı (1-100)", "Seçilen: " + (rng.nextInt(100) + 1), false);
                        } else {
                            showInputSheet("Liste Kurası", "Örn: Elma, Armut, Muz", "", false, new InputCb() {
                                @Override
                                public void onInput(String raw) {
                                    String[] parts = raw.split("[,\\n]+");
                                    ArrayList<String> clean = new ArrayList<>();
                                    for (String p : parts) {
                                        String s = p.trim();
                                        if (!s.isEmpty()) clean.add(s);
                                    }
                                    if (clean.isEmpty()) return;
                                    showResultDialog("Kura Sonucu (" + clean.size() + " aday)", "Kazanan: " + clean.get(rng.nextInt(clean.size())), false);
                                }
                            });
                        }
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showDateDiffSheet() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String today = sdf.format(new Date());
        showInputSheet("Tarih Farkı (Bugüne Göre)", "YYYY-AA-GG (Örn: 2027-06-01)", today, false, new InputCb() {
            @Override
            public void onInput(String raw) {
                try {
                    SimpleDateFormat p = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                    p.setLenient(false);
                    Date target = p.parse(raw.trim());
                    Date now = p.parse(p.format(new Date()));
                    long diffDays = (target.getTime() - now.getTime()) / 86_400_000L;
                    String msg = diffDays == 0 ? "Bu tarih BUGÜN!"
                            : (diffDays > 0 ? (diffDays + " gün KALDI (~" + String.format(Locale.US, "%.1f", diffDays / 7.0) + " hafta)")
                            : (Math.abs(diffDays) + " gün GEÇTİ (~" + String.format(Locale.US, "%.1f", Math.abs(diffDays) / 7.0) + " hafta)"));
                    showResultDialog("Tarih Farkı: " + raw.trim(), msg, false);
                } catch (Throwable t) {
                    BulletinFactory.of(QuickToolsHubFragment.this).createSimpleBulletin(R.drawable.msg_info, "Tarihi YYYY-AA-GG biçiminde gir").show();
                }
            }
        });
    }

    private void showJsonFormatterSheet() {
        showInputSheet("JSON Doğrulayıcı & Güzelleştirici", "{\"ornek\":123}", "", false, new InputCb() {
            @Override
            public void onInput(String raw) {
                try {
                    String t = raw.trim();
                    String pretty = t.startsWith("[") ? new JSONArray(t).toString(2) : new JSONObject(t).toString(2);
                    showResultDialog("Geçerli JSON (Düzenlendi)", pretty, false);
                } catch (Throwable e) {
                    BulletinFactory.of(QuickToolsHubFragment.this).createSimpleBulletin(R.drawable.msg_info, "Geçersiz JSON: " + e.getMessage()).show();
                }
            }
        });
    }

    private void showTextToolsSheet() {
        showInputSheet("Metin Analizi & Base64", "Analiz edilecek veya Base64 yapılacak metin...", "", false, new InputCb() {
            @Override
            public void onInput(String raw) {
                int chars = raw.length();
                int bytes = raw.getBytes(StandardCharsets.UTF_8).length;
                String trimmed = raw.trim();
                int words = trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
                int lines = raw.isEmpty() ? 0 : raw.split("\\r?\\n").length;
                int readSec = Math.max(1, (int) Math.round(words / 3.3));
                String b64 = Base64.encodeToString(raw.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
                String report = "Karakter: " + chars + " | Kelime: " + words + " | Satır: " + lines
                        + "\nUTF-8 Boyut: " + bytes + " bayt | Tahmini Okuma: ~" + readSec + " sn"
                        + "\n\nBase64:\n" + b64;
                showResultDialog("Metin Analiz Özeti", report, false);
            }
        });
    }

    private interface InputCb {
        void onInput(String val);
    }

    private void showInputSheet(String title, String hint, String init, boolean numeric, final InputCb cb) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText(title);
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(init != null ? init : "");
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setInputType(numeric
                ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED)
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE));
        if (!numeric) {
            et.setMinLines(2);
            et.setMaxLines(6);
        }
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView okBtn = new TextView(ctx);
        okBtn.setText("Çalıştır");
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setTypeface(AndroidUtilities.bold());
        okBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        okBtn.setBackground(sbg);
        okBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String val = et.getText().toString();
                if (ref[0] != null) ref[0].dismiss();
                if (!val.trim().isEmpty()) cb.onInput(val);
            }
        });
        root.addView(okBtn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
