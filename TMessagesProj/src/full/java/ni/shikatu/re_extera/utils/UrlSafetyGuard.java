package ni.shikatu.re_extera.utils;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;
import ni.shikatu.re_extera.settings.Settings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

/**
 * Local Suspicious / Lookalike URL Safety Guard & Analyzer (13.2.2.48).
 * Detects Punycode (xn--), mixed-script Cyrillic/Greek/Latin homographs,
 * '@' credential-style host spoofing, raw IPv4 hosts, and direct executable downloads.
 * Zero network calls, zero raw Unicode emojis, 100% Telegram Theme.key_*.
 */
public final class UrlSafetyGuard {
    public static final class Report {
        public final String normalizedUrl;
        public final String host;
        public final int riskScore; // 0..100
        public final ArrayList<String> findings;

        public Report(String normalizedUrl, String host, int riskScore, ArrayList<String> findings) {
            this.normalizedUrl = normalizedUrl;
            this.host = host;
            this.riskScore = Math.min(100, riskScore);
            this.findings = findings;
        }

        public boolean isRisky() {
            return riskScore >= 30;
        }

        public String levelLabel() {
            if (riskScore >= 60) return "YÜKSEK RİSK";
            if (riskScore >= 30) return "ORTA RİSK / DİKKAT";
            return "GÜVENLİ GÖRÜNÜYOR";
        }
    }

    private UrlSafetyGuard() {}

    private static boolean isTrustedHost(String host) {
        if (host == null || host.isEmpty()) return false;
        String[] trusted = {"t.me", "telegram.org", "telegram.dog", "telegra.ph", "github.com", "google.com", "youtube.com"};
        for (int i = 0; i < trusted.length; i++) {
            String t = trusted[i];
            if (host.equals(t) || host.endsWith("." + t)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Optional active interception callback wired to Browser.urlOpenGuard.
     * Default OFF (Settings.getUrlSafetyPromptEnabled()). Fails open if no Activity context exists.
     */
    public static boolean interceptOpen(Context context, Uri uri, final Runnable proceed) {
        if (uri == null || proceed == null) return false;
        if (!Settings.getUrlSafetyPromptEnabled()) return false;
        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.US) : "";
        if (!"http".equals(scheme) && !"https".equals(scheme)) return false;

        final Report rep = analyze(uri.toString());
        if (!rep.isRisky()) return false;
        if (isTrustedHost(rep.host) && rep.riskScore < 55) return false;

        Activity act = null;
        if (context instanceof Activity) {
            act = (Activity) context;
        } else {
            BaseFragment last = LaunchActivity.getLastFragment();
            if (last != null) act = last.getParentActivity();
        }
        if (act == null || act.isFinishing()) return false;

        StringBuilder sb = new StringBuilder();
        sb.append("Durum: ").append(rep.levelLabel()).append(" (Risk: ").append(rep.riskScore).append("/100)\n");
        sb.append("Gerçek Hedef Alan Adı: ").append(rep.host.isEmpty() ? "-" : rep.host).append("\n\n");
        for (int i = 0; i < rep.findings.size(); i++) {
            sb.append("- ").append(rep.findings.get(i));
            if (i < rep.findings.size() - 1) sb.append("\n");
        }

        final Activity dialogAct = act;
        final String msg = sb.toString();
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                if (dialogAct.isFinishing()) return;
                try {
                    new AlertDialog.Builder(dialogAct)
                            .setTitle("Şüpheli Bağlantı Uyarısı")
                            .setMessage(msg)
                            .setNegativeButton("Vazgeç", null)
                            .setPositiveButton("Yine de Aç", new AlertDialog.OnButtonClickListener() {
                                @Override
                                public void onClick(AlertDialog dialog, int which) {
                                    proceed.run();
                                }
                            })
                            .show();
                } catch (Throwable ignored) {}
            }
        });
        return true;
    }

    public static Report analyze(String rawUrl) {
        ArrayList<String> findings = new ArrayList<>();
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            findings.add("Boş bağlantı");
            return new Report("", "", 0, findings);
        }
        String u = rawUrl.trim();
        if (!u.contains("://")) {
            u = "https://" + u;
        }
        int score = 0;
        String host = "";
        String path = "";
        String scheme = "";
        try {
            Uri uri = Uri.parse(u);
            scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.US) : "";
            String authority = uri.getAuthority() != null ? uri.getAuthority() : "";
            host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.US) : "";
            path = uri.getPath() != null ? uri.getPath().toLowerCase(Locale.US) : "";

            if ("http".equals(scheme)) {
                score += 20;
                findings.add("Şifresiz HTTP bağlantısı kullanılıyor (HTTPS değil).");
            }
            if (authority.contains("@")) {
                score += 55;
                findings.add("'@' kandırmacası tespit edildi: gerçek hedef '@' işaretinden sonraki alan adıdır.");
            }
        } catch (Throwable t) {
            score += 35;
            findings.add("Bağlantı biçimi çözümlenemedi (şüpheli sözdizimi).");
        }

        if (host.contains("xn--")) {
            score += 45;
            findings.add("Punycode (xn--) uluslararası alan adı içeriyor; taklit site (homograf) riski olabilir.");
        }
        if (hasMixedLatinAndCyrillicOrGreek(host)) {
            score += 65;
            findings.add("Karışık alfabe (Latin + Kiril/Yunan) tespit edildi; görsel taklit alan adı riski çok yüksek!");
        }
        if (isRawIpv4(host)) {
            score += 40;
            findings.add("Alan adı yerine doğrudan ham IP adresi kullanılıyor.");
        }
        if (host.split("\\.").length >= 5) {
            score += 25;
            findings.add("Çok sayıda alt alan adı (subdomain) içeriyor; gerçek ana alan adını kontrol et.");
        }
        if (path.endsWith(".apk") || path.endsWith(".exe") || path.endsWith(".scr") || path.endsWith(".bat")) {
            score += 35;
            findings.add("Doğrudan çalıştırılabilir/kurulabilir dosya indirimi bağlantısı (.apk / .exe).");
        }
        if (findings.isEmpty()) {
            findings.add("Bilinen bir taklit alan adı, Punycode veya '@' kandırmacası saptanmadı.");
        }
        return new Report(u, host, score, findings);
    }

    private static boolean hasMixedLatinAndCyrillicOrGreek(String s) {
        if (s == null || s.isEmpty()) return false;
        boolean hasLatin = false;
        boolean hasOther = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) {
                hasLatin = true;
            } else if ((ch >= 0x0400 && ch <= 0x04FF) || (ch >= 0x0370 && ch <= 0x03FF)) {
                hasOther = true;
            }
            if (hasLatin && hasOther) return true;
        }
        return false;
    }

    private static boolean isRawIpv4(String host) {
        if (host == null || host.isEmpty()) return false;
        String[] parts = host.split("\\.");
        if (parts.length != 4) return false;
        for (String p : parts) {
            if (p.isEmpty() || p.length() > 3) return false;
            try {
                int v = Integer.parseInt(p);
                if (v < 0 || v > 255) return false;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }

    public static void showInspectorSheet(final BaseFragment fragment) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        final Context ctx = fragment.getParentActivity();
        final BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, fragment.getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText("Şüpheli Bağlantı Güvenlik Analizörü");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 4));

        TextView sub = new TextView(ctx);
        sub.setText("Tıklamadan önce bir URL yapıştır; Punycode, karışık alfabe taklidi, '@' kandırmacası ve ham IP kontrollerini çevrimdışı çalıştır.");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        sub.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(sub, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText et = new EditText(ctx);
        et.setHint("https://ornek-site.com/...");
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final TextView resultTv = new TextView(ctx);
        resultTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        resultTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        resultTv.setVisibility(View.GONE);
        resultTv.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable rbg = new GradientDrawable();
        rbg.setCornerRadius(AndroidUtilities.dp(12));
        rbg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.12f));
        resultTv.setBackground(rbg);
        root.addView(resultTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView scanBtn = new TextView(ctx);
        scanBtn.setText("Analiz Et");
        scanBtn.setGravity(Gravity.CENTER);
        scanBtn.setTypeface(AndroidUtilities.bold());
        scanBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        scanBtn.setBackground(sbg);

        final TextView openBtn = new TextView(ctx);
        openBtn.setText("Yine de Aç");
        openBtn.setGravity(Gravity.CENTER);
        openBtn.setTypeface(AndroidUtilities.bold());
        openBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        GradientDrawable obg = new GradientDrawable();
        obg.setCornerRadius(AndroidUtilities.dp(12));
        obg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.14f));
        openBtn.setBackground(obg);
        openBtn.setVisibility(View.GONE);

        final String[] analyzedUrl = {""};
        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Report rep = analyze(et.getText().toString());
                analyzedUrl[0] = rep.normalizedUrl;
                StringBuilder sb = new StringBuilder();
                sb.append("Durum: ").append(rep.levelLabel()).append(" (Risk: ").append(rep.riskScore).append("/100)\n");
                sb.append("Gerçek Hedef Alan Adı: ").append(rep.host.isEmpty() ? "-" : rep.host).append("\n");
                for (int i = 0; i < rep.findings.size(); i++) {
                    sb.append("- ").append(rep.findings.get(i));
                    if (i < rep.findings.size() - 1) sb.append("\n");
                }
                resultTv.setText(sb.toString());
                resultTv.setTextColor(rep.riskScore >= 60
                        ? Theme.getColor(Theme.key_text_RedBold)
                        : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                resultTv.setVisibility(View.VISIBLE);
                openBtn.setVisibility(rep.normalizedUrl.isEmpty() ? View.GONE : View.VISIBLE);
            }
        });
        openBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!analyzedUrl[0].isEmpty()) {
                    if (ref[0] != null) ref[0].dismiss();
                    try {
                        Browser.openUrl(ctx, analyzedUrl[0]);
                    } catch (Throwable ignored) {
                        BulletinFactory.of(fragment).createSimpleBulletin(R.drawable.msg_info, "Bağlantı açılamadı").show();
                    }
                }
            }
        });

        row.addView(scanBtn, LayoutHelper.createLinear(0, 44, 1.1f, 0, 0, 5, 0));
        row.addView(openBtn, LayoutHelper.createLinear(0, 44, 0.9f, 5, 0, 0, 0));
        root.addView(row, LayoutHelper.createLinear(-1, -2));

        builder.setCustomView(root);
        ref[0] = builder.create();
        fragment.showDialog(ref[0]);
    }
}
