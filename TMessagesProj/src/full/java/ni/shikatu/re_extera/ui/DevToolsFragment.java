package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Locale;
import ni.shikatu.re_extera.hooks.userconfig.isPremium;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * TEStgram Geliştirici, Tanı & Bot Test Konsolu (Telegram-native, zero raw emojis).
 */
public class DevToolsFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90010;
    private static final int ID_RUN_CMD = 1;
    private static final int ID_BOT_TEST = 2;
    private static final int ID_PING_TEST = 3;
    private static final int ID_COPY_DIAG = 4;
    private static final int ID_INFO_DEVICE = 10;
    private static final int ID_INFO_APP = 11;
    private static final int ID_INFO_ACCOUNTS = 12;
    private static final int ID_INFO_SIG = 13;

    private String lastOutput = "Hazır · Komut: help, status, ghost on/off, premium on/off, sig, ping, bot <token> getMe";

    @Override
    public String getTitle() {
        return "Geliştirici ve Tanı Konsolu";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        int activeAcc = UserConfig.getActivatedAccountsCount();
        int maxAcc = UserConfig.getMaxAccountCount();
        String sigShort = getSigningSha256Short();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Geliştirici & Bot Konsolu",
                    lastOutput,
                    "v" + BuildVars.BUILD_VERSION_STRING + " · KONSOL",
                    0xFF102A43,
                    0xFF1E4E79
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Komut ve Bot Test Araçları"));
        items.add(UItem.asButton(ID_RUN_CMD, R.drawable.msg_log, "Hızlı Komut Çalıştır (Terminal)"));
        items.add(UItem.asButton(ID_BOT_TEST, R.drawable.msg_bot, "Telegram Bot API Testi (getMe)"));
        items.add(UItem.asButton(ID_PING_TEST, R.drawable.msg_stats, "Telegram Sunucu Gecikme Ölçümü (Ping)"));
        items.add(UItem.asButton(ID_COPY_DIAG, R.drawable.msg_copy, "Tam Tanı Raporunu Kopyala"));
        items.add(UItem.asShadow("Desteklenen komutlar: help, status, ghost on/off, premium on/off, accounts, sig, ping, bot <TOKEN> getMe"));

        items.add(UItem.asHeader("Sistem ve İmza Bilgisi"));
        items.add(UItem.asButton(ID_INFO_DEVICE, R.drawable.msg_info, "Cihaz / Android", Build.MODEL + " (API " + Build.VERSION.SDK_INT + ")"));
        items.add(UItem.asButton(ID_INFO_APP, R.drawable.extera_outline, "Sürüm / Paket", BuildVars.BUILD_VERSION_STRING + " · testgram.com"));
        items.add(UItem.asButton(ID_INFO_ACCOUNTS, R.drawable.msg_groups, "Hesap Slotları", activeAcc + " / " + maxAcc));
        items.add(UItem.asButton(ID_INFO_SIG, R.drawable.msg_secret, "Kalıcı İmza SHA-256", sigShort));
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_RUN_CMD:
                showCommandPrompt();
                break;
            case ID_BOT_TEST:
                showBotTestPrompt();
                break;
            case ID_PING_TEST:
                runPingTest();
                break;
            case ID_COPY_DIAG:
                String report = buildDiagReport();
                AndroidUtilities.addToClipboard(report);
                showOk("Tanı raporu panoya kopyalandı.");
                break;
            case ID_INFO_SIG:
                AndroidUtilities.addToClipboard(getSigningSha256Full());
                showOk("İmza SHA-256 kopyalandı.");
                break;
            default:
                break;
        }
    }

    private void showCommandPrompt() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Örn: status, ghost on, ping, bot <TOKEN> getMe");
        input.setSingleLine(true);

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("TEStgram Konsol")
                .setView(wrap)
                .setPositiveButton("Çalıştır", (d, w) -> executeCommand(input.getText().toString().trim()))
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showBotTestPrompt() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("123456:ABC-DEF... (BotFather Token)");
        input.setSingleLine(true);

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Telegram Bot API Testi (getMe)")
                .setMessage("Token yalnızca doğrudan api.telegram.org'a getMe isteği için kullanılır, kaydedilmez.")
                .setView(wrap)
                .setPositiveButton("Test Et", (d, w) -> {
                    String token = input.getText().toString().trim();
                    if (!token.contains(":")) {
                        showInfo("Geçersiz BotFather token biçimi.");
                        return;
                    }
                    runBotGetMe(token);
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void executeCommand(String raw) {
        if (TextUtils.isEmpty(raw)) return;
        String lower = raw.toLowerCase(Locale.ROOT);
        int acc = getCurrentAccount();
        if (lower.equals("help")) {
            setOutput("Komutlar: help | status | ghost on/off | premium on/off | accounts | sig | ping | bot <token> getMe");
        } else if (lower.equals("status")) {
            setOutput("Hayalet=" + (Settings.getGhostModeEnabledGlobal() ? "AÇIK" : "KAPALI")
                    + " · YerelPrem=" + (Settings.getLocalPremium() ? "AÇIK" : "KAPALI")
                    + " · Hesap=" + UserConfig.getActivatedAccountsCount() + "/" + UserConfig.getMaxAccountCount());
        } else if (lower.equals("ghost on") || lower.equals("ghost off")) {
            boolean on = lower.endsWith("on");
            Settings.setGhostModeEnabledGlobal(on);
            GhostMenuHelper.syncOnlineStatus();
            GhostMenuHelper.notifyGhostStateChanged();
            setOutput("Hayalet Modu -> " + (on ? "AKTİF" : "PASİF"));
        } else if (lower.equals("premium on") || lower.equals("premium off")) {
            boolean on = lower.endsWith("on");
            if (on) Settings.setRealPremium(acc, false);
            Settings.setLocalPremium(on);
            if (on) isPremium.refresh(acc);
            else isPremium.restore(acc);
            NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
            NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.mainUserInfoChanged);
            setOutput("Yerel Premium -> " + (on ? "AKTİF (16 hesap)" : "PASİF (8 hesap)"));
        } else if (lower.equals("accounts")) {
            setOutput("Aktif: " + UserConfig.getActivatedAccountsCount() + " · Limit: " + UserConfig.getMaxAccountCount());
        } else if (lower.equals("sig")) {
            setOutput("SHA-256: " + getSigningSha256Short());
        } else if (lower.equals("ping")) {
            runPingTest();
        } else if (lower.startsWith("bot ")) {
            String[] parts = raw.split("\\s+");
            if (parts.length >= 2 && parts[1].contains(":")) {
                runBotGetMe(parts[1]);
            } else {
                setOutput("Kullanım: bot <TOKEN> getMe");
            }
        } else {
            setOutput("Bilinmeyen komut: " + raw + " (help yazın)");
        }
    }

    private void runPingTest() {
        setOutput("Telegram API gecikmesi ölçülüyor...");
        Utilities.globalQueue.postRunnable(() -> {
            long t0 = System.currentTimeMillis();
            String result;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL("https://api.telegram.org/").openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestMethod("HEAD");
                int code = conn.getResponseCode();
                long ms = System.currentTimeMillis() - t0;
                conn.disconnect();
                result = "api.telegram.org yanıtı: " + ms + " ms (HTTP " + code + ")";
            } catch (Throwable t) {
                result = "Ping hatası: " + t.getMessage();
            }
            final String out = result;
            AndroidUtilities.runOnUIThread(() -> {
                setOutput(out);
                showInfo(out);
            });
        });
    }

    private void runBotGetMe(final String token) {
        setOutput("Bot API getMe sorgulanıyor...");
        Utilities.globalQueue.postRunnable(() -> {
            String result;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL("https://api.telegram.org/bot" + token + "/getMe").openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                int code = conn.getResponseCode();
                BufferedReader br = new BufferedReader(new InputStreamReader(code >= 400 ? conn.getErrorStream() : conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                conn.disconnect();
                result = "HTTP " + code + " · " + sb.toString();
            } catch (Throwable t) {
                result = "Bot API hatası: " + t.getMessage();
            }
            final String out = result;
            AndroidUtilities.runOnUIThread(() -> {
                setOutput(out.length() > 96 ? out.substring(0, 93) + "..." : out);
                Context ctx = getParentActivity();
                if (ctx != null) {
                    new AlertDialog.Builder(ctx)
                            .setTitle("Bot API Sonucu")
                            .setMessage(out)
                            .setPositiveButton("Kopyala", (d, w) -> {
                                AndroidUtilities.addToClipboard(out);
                                showOk("Sonuç kopyalandı.");
                            })
                            .setNegativeButton("Kapat", null)
                            .show();
                }
            });
        });
    }

    private void setOutput(String msg) {
        this.lastOutput = msg;
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private String buildDiagReport() {
        return "TEStgram Tanı Raporu\n"
                + "Sürüm: " + BuildVars.BUILD_VERSION_STRING + " (" + BuildVars.BUILD_VERSION + ")\n"
                + "Paket: " + ApplicationLoader.applicationContext.getPackageName() + "\n"
                + "Cihaz: " + Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT + ")\n"
                + "Hesaplar: " + UserConfig.getActivatedAccountsCount() + " / " + UserConfig.getMaxAccountCount() + "\n"
                + "Hayalet Modu: " + (Settings.getGhostModeEnabledGlobal() ? "Aktif" : "Pasif") + "\n"
                + "Yerel Premium: " + (Settings.getLocalPremium() ? "Aktif" : "Pasif") + "\n"
                + "İmza SHA-256: " + getSigningSha256Full();
    }

    private static String getSigningSha256Full() {
        try {
            Context ctx = ApplicationLoader.applicationContext;
            PackageManager pm = ctx.getPackageManager();
            Signature sig = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo pi = pm.getPackageInfo(ctx.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (pi.signingInfo != null) {
                    Signature[] arr = pi.signingInfo.getApkContentsSigners();
                    if (arr != null && arr.length > 0) sig = arr[0];
                }
            } else {
                @SuppressWarnings("deprecation")
                PackageInfo pi = pm.getPackageInfo(ctx.getPackageName(), PackageManager.GET_SIGNATURES);
                if (pi.signatures != null && pi.signatures.length > 0) sig = pi.signatures[0];
            }
            if (sig == null) return "Bilinmiyor";
            byte[] dig = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < dig.length; i++) {
                if (i > 0) sb.append(":");
                sb.append(String.format(Locale.US, "%02X", dig[i] & 0xFF));
            }
            return sb.toString();
        } catch (Throwable t) {
            return "Okunamadı";
        }
    }

    private static String getSigningSha256Short() {
        String full = getSigningSha256Full();
        return full.length() > 17 ? (full.substring(0, 17) + "...") : full;
    }

    private void showOk(String msg) {
        try { BulletinFactory.of(this).createSuccessBulletin(msg).show(); } catch (Throwable ignored) {}
    }

    private void showInfo(String msg) {
        try { BulletinFactory.of(this).createSimpleBulletin(R.raw.info, msg).show(); } catch (Throwable ignored) {}
    }
}
