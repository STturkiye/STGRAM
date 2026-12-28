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
import ni.shikatu.re_extera.dev.ClientSpooferSheet;
import ni.shikatu.re_extera.dev.DcBenchmarkFragment;
import ni.shikatu.re_extera.dev.MtprotoSnifferFragment;
import ni.shikatu.re_extera.dev.PacketRingBuffer;
import ni.shikatu.re_extera.hooks.userconfig.isPremium;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import ni.shikatu.re_extera.utils.SettingsRegistryHelper;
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
    private static final int ID_DEV_VOIP_HUD = 30;
    private static final int ID_DEV_VOIP_RELAY = 31;
    private static final int ID_DEV_SNIFFER = 32;
    private static final int ID_DEV_DC_BENCH = 33;
    private static final int ID_DEV_SPOOF = 34;
    private static final int ID_MINI_UTILITY = 20;
    private static final int ID_MINI_TEXT_TOOLS = 21;
    private static final int ID_SAFE_MODE_STATUS = 22;
    private static final int ID_LAST_CRASH_TRACE = 23;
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
        return "Geliştirici ve Mini Araçlar";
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
                    "Geliştirici ve Mini Araçlar",
                    lastOutput,
                    "v" + BuildVars.BUILD_VERSION_STRING + " · KONSOL",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Geliştirici ve Açık Test Müfettişi"));
        UItem voipHudItem = UItem.asCheck(ID_DEV_VOIP_HUD, "VoIP P2P Arama Müfettişi (HUD)").setChecked(Settings.getDevVoipHud());
        SettingsRegistryHelper.addLinkAliasForOption("dev_inspector", this, voipHudItem);
        items.add(voipHudItem);
        items.add(UItem.asCheck(ID_DEV_VOIP_RELAY, "Aramalarda P2P Kes (Relay Zorla)").setChecked(Settings.getDevVoipForceRelay()));
        String snifferVal = Settings.getDevSnifferEnabled()
                ? ("AKTİF · " + PacketRingBuffer.size() + " paket")
                : "Kapalı";
        items.add(UItem.asButton(ID_DEV_SNIFFER, R.drawable.msg_log, "Canlı MTProto Paket Koklayıcısı", snifferVal));
        items.add(UItem.asButton(ID_DEV_DC_BENCH, R.drawable.msg_speed, "DC Gecikme Matrisi ve Hız Testi", Settings.getDevDcWorkerMultiplier() + "x"));
        items.add(UItem.asButton(ID_DEV_SPOOF, R.drawable.msg_settings, "Oturum İstemci Kimliği Simülatörü", ClientSpooferSheet.getActiveProfileLabel()));
        items.add(UItem.asShadow("VoIP telemetri HUD'u, canlı RAM MTProto koklayıcı, DC1–DC5 TCP ping matrisi ve TL_initConnection kimlik testi. Güvenli Mod açıkken tüm müfettiş kancaları otomatik kapanır."));

        items.add(UItem.asHeader("Mini Araçlar (Tek Çatı)"));
        items.add(UItem.asButton(ID_MINI_UTILITY, R.drawable.msg_calculator, "Sohbet Araç Kutusu", "Hesap / Zaman / Parola / UUID"));
        items.add(UItem.asButton(ID_MINI_TEXT_TOOLS, R.drawable.msg_log, "Metin ve Geliştirici Araçları", "Analiz / Base64 / SHA-256"));
        items.add(UItem.asShadow("Sohbet ve mesaj menülerini sade tutmak için yardımcı mini araçlar bu bölüm altında toplandı."));

        boolean safeMode = ni.shikatu.re_extera.utils.SafeModeGuard.isSafeModeActive();
        long crashTs = ni.shikatu.re_extera.utils.SafeModeGuard.getLastCrashTime();
        String crashVal = crashTs > 0
                ? new java.text.SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(new java.util.Date(crashTs))
                : "Kayıt yok";
        items.add(UItem.asHeader("Güvenli Mod ve Hata Kalkanı"));
        items.add(UItem.asButton(ID_SAFE_MODE_STATUS, R.drawable.msg_secret, "Güvenli Mod (Safe Mode)", safeMode ? "AKTİF (Kancalar Kapalı)" : "Normal"));
        items.add(UItem.asButton(ID_LAST_CRASH_TRACE, R.drawable.msg_info, "Son Çökme Kaydı (Stack Trace)", crashVal));
        items.add(UItem.asShadow("Açılışın ilk 10 saniyesinde art arda 2 çökme olursa kancalar otomatik devre dışı bırakılır."));

        items.add(UItem.asHeader("Komut ve Bot Test Araçları"));
        items.add(UItem.asButton(ID_RUN_CMD, R.drawable.msg_log, "Hızlı Komut Çalıştır (Terminal)"));
        items.add(UItem.asButton(ID_BOT_TEST, R.drawable.msg_bot, "Telegram Bot API Testi (getMe)"));
        items.add(UItem.asButton(ID_PING_TEST, R.drawable.msg_stats, "Telegram Sunucu Gecikme Ölçümü (Ping)"));
        items.add(UItem.asButton(ID_COPY_DIAG, R.drawable.msg_copy, "Tam Tanı Raporunu Kopyala"));
        items.add(UItem.asShadow("Desteklenen komutlar: help, status, voip, sniffer, dcping, drop <rpc>, spoof reset, ghost on/off, lab on/off, db, prune, safemode, ping, bot <TOKEN> getMe"));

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
            case ID_DEV_VOIP_HUD: {
                boolean next = !Settings.getDevVoipHud();
                Settings.setDevVoipHud(next);
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                showInfo(next ? "VoIP arama müfettişi HUD'u aktif." : "VoIP arama müfettişi HUD'u kapatıldı.");
                break;
            }
            case ID_DEV_VOIP_RELAY: {
                boolean next = !Settings.getDevVoipForceRelay();
                Settings.setDevVoipForceRelay(next);
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                showInfo(next ? "Aramalarda P2P kapalı (Relay zorlanacak)." : "Normal P2P arama moduna dönüldü.");
                break;
            }
            case ID_DEV_SNIFFER:
                presentFragment(new MtprotoSnifferFragment());
                break;
            case ID_DEV_DC_BENCH:
                presentFragment(new DcBenchmarkFragment());
                break;
            case ID_DEV_SPOOF:
                ClientSpooferSheet.show(this, () -> {
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                });
                break;
            case ID_MINI_UTILITY:
                ChatUtilityBox.showStandalone(this);
                break;
            case ID_MINI_TEXT_TOOLS:
                if (getParentActivity() != null) {
                    TextToolsHelper.showStandalone(getParentActivity());
                }
                break;
            case ID_SAFE_MODE_STATUS:
                showSafeModeSheet();
                break;
            case ID_LAST_CRASH_TRACE:
                showLastCrashDialog();
                break;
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

    private void showSafeModeSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        boolean safe = ni.shikatu.re_extera.utils.SafeModeGuard.isSafeModeActive();
        CharSequence[] opts = safe
                ? new CharSequence[]{"Normal Moda Dön (Kancaları Etkinleştir)", "Güvenli Modda Kal"}
                : new CharSequence[]{"Sonraki Açılışta Güvenli Modu Etkinleştir", "Çökme Sayacını Sıfırla"};
        int[] icons = {R.drawable.msg_secret, R.drawable.msg_repeat};
        org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Güvenli Mod Kontrolü", true);
        b.setItems(opts, icons, (d, which) -> {
            if (safe) {
                if (which == 0) {
                    ni.shikatu.re_extera.utils.SafeModeGuard.exitSafeMode(ctx);
                    ni.shikatu.re_extera.Main.getInstance().enableHooksAfterSafeMode();
                    showOk("Normal moda dönüldü ve kancalar etkinleştirildi.");
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                }
            } else {
                if (which == 0) {
                    ni.shikatu.re_extera.utils.SafeModeGuard.enterSafeMode(ctx);
                    showInfo("Sonraki açılışta Güvenli Mod aktif olacak.");
                } else {
                    ni.shikatu.re_extera.utils.SafeModeGuard.exitSafeMode(ctx);
                    showOk("Başlangıç çökme sayacı sıfırlandı.");
                }
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
            }
        });
        showDialog(b.create());
    }

    private void showLastCrashDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final String trace = ni.shikatu.re_extera.utils.SafeModeGuard.getLastCrashTrace();
        if (TextUtils.isEmpty(trace)) {
            showInfo("Henüz kaydedilmiş bir çökme kaydı yok.");
            return;
        }
        String preview = trace.length() > 3500 ? (trace.substring(0, 3500) + "\n... (tamamı Kopyala ile alınabilir)") : trace;
        new AlertDialog.Builder(ctx)
                .setTitle("Son Çökme Kaydı (Stack Trace)")
                .setMessage(preview)
                .setPositiveButton("Tamamını Kopyala", (d, w) -> {
                    AndroidUtilities.addToClipboard(trace);
                    showOk("Stack trace panoya kopyalandı.");
                })
                .setNeutralButton("Kaydı Temizle", (d, w) -> {
                    ni.shikatu.re_extera.utils.SafeModeGuard.clearLastCrashTrace();
                    showOk("Çökme kaydı temizlendi.");
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                })
                .setNegativeButton("Kapat", null)
                .show();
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
            setOutput("Komutlar: help | status | voip | sniffer | dcping | drop <rpc> | spoof reset | ghost on/off | lab on/off | db | prune | safemode | ping | bot <token> getMe");
        } else if (lower.equals("voip") || lower.equals("voip on") || lower.equals("voip off")) {
            boolean next = lower.equals("voip") ? !Settings.getDevVoipHud() : lower.endsWith("on");
            Settings.setDevVoipHud(next);
            setOutput("VoIP P2P HUD -> " + (next ? "AÇIK" : "KAPALI") + " · RelayZorla=" + (Settings.getDevVoipForceRelay() ? "AÇIK" : "KAPALI"));
        } else if (lower.equals("voip relay")) {
            boolean next = !Settings.getDevVoipForceRelay();
            Settings.setDevVoipForceRelay(next);
            setOutput("VoIP P2P Kes (Relay Zorla) -> " + (next ? "AÇIK" : "KAPALI"));
        } else if (lower.equals("sniffer") || lower.equals("sniffer on") || lower.equals("sniffer off")) {
            if (lower.equals("sniffer")) {
                presentFragment(new MtprotoSnifferFragment());
                setOutput("Canlı MTProto Koklayıcı açıldı (" + PacketRingBuffer.size() + " paket).");
            } else {
                boolean next = lower.endsWith("on");
                Settings.setDevSnifferEnabled(next);
                setOutput("MTProto Koklayıcı -> " + (next ? "AKTİF" : "KAPALI"));
            }
        } else if (lower.equals("sniffer clear")) {
            PacketRingBuffer.clear();
            setOutput("MTProto RAM tamponu temizlendi.");
        } else if (lower.equals("dcping")) {
            setOutput("DC1–DC5 TCP ping ölçülüyor...");
            DcBenchmarkFragment.measureAllAsync(res -> {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < res.length; i++) {
                    if (i > 0) sb.append(" · ");
                    sb.append("DC").append(i + 1).append(":").append(res[i] < 0 ? "TO" : (res[i] + "ms"));
                }
                setOutput(sb.toString());
            });
        } else if (lower.equals("drop clear")) {
            PacketRingBuffer.clearDroppedRpcs();
            setOutput("Test Drop listesi temizlendi.");
        } else if (lower.startsWith("drop ")) {
            String targetRpc = raw.substring(5).trim();
            if (TextUtils.isEmpty(targetRpc)) {
                setOutput("Kullanım: drop <rpc_adı> veya drop clear");
            } else if (PacketRingBuffer.isCriticalRpc(targetRpc)) {
                setOutput("Engellendi: " + targetRpc + " kritik oturum paketi olduğu için düşürülemez.");
            } else {
                PacketRingBuffer.addDroppedRpc(targetRpc);
                setOutput("Drop listesine eklendi: " + targetRpc + " (Toplam: " + PacketRingBuffer.getDroppedRpcs().size() + ")");
            }
        } else if (lower.equals("spoof reset")) {
            Settings.setDevSpoofProfile(ClientSpooferSheet.PROFILE_DEFAULT);
            setOutput("İstemci kimliği varsayılana sıfırlandı (yeniden başlatınca aktif).");
        } else if (lower.equals("status")) {
            setOutput("Hayalet=" + (Settings.getGhostModeEnabledGlobal() ? "AÇIK" : "KAPALI")
                    + " · Lab=" + (Settings.getLabModeEnabled() ? "AÇIK" : "KAPALI")
                    + " · YerelPrem=" + (Settings.getLocalPremium() ? "AÇIK" : "KAPALI")
                    + " · Hesap=" + UserConfig.getActivatedAccountsCount() + "/" + UserConfig.getMaxAccountCount());
        } else if (lower.equals("lab on") || lower.equals("lab off")) {
            boolean on = lower.endsWith("on");
            Settings.setLabModeEnabled(on);
            NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.mainUserInfoChanged);
            NotificationCenter.getInstance(acc).postNotificationName(NotificationCenter.starBalanceUpdated);
            setOutput("Laboratuvar Modu -> " + (on ? "AÇIK" : "KAPALI"));
        } else if (lower.equals("db")) {
            ni.shikatu.re_extera.db.ReExteraDb db = ni.shikatu.re_extera.db.ReExteraDb.get();
            long bytes = db != null ? db.getDatabaseSizeBytes() : 0L;
            setOutput(String.format(Locale.US, "ReExteraDb: %.2f MB · Auto-Prune: %d gün", bytes / (1024.0 * 1024.0), Settings.getAutoPruneDays()));
        } else if (lower.equals("prune")) {
            ni.shikatu.re_extera.db.ReExteraDb db = ni.shikatu.re_extera.db.ReExteraDb.get();
            if (db == null) {
                setOutput("Veritabanı hazır değil.");
            } else {
                int days = Settings.getAutoPruneDays();
                int eff = days > 0 ? days : 30;
                setOutput("Auto-Prune (" + eff + " gün) çalıştırılıyor...");
                db.pruneOldRecordsAsync(eff, true, r -> {
                    long freed = Math.max(0L, r.bytesBefore - r.bytesAfter);
                    setOutput(String.format(Locale.US, "Prune tamamlandı: %d kayıt silindi (%.2f MB kazanıldı)", r.totalDeleted(), freed / (1024.0 * 1024.0)));
                });
            }
        } else if (lower.equals("safemode")) {
            boolean sm = ni.shikatu.re_extera.utils.SafeModeGuard.isSafeModeActive();
            int cc = ni.shikatu.re_extera.utils.SafeModeGuard.getConsecutiveCrashCount();
            setOutput("Güvenli Mod: " + (sm ? "AKTİF" : "Normal") + " · Ardışık başlangıç çökmesi: " + cc);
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
