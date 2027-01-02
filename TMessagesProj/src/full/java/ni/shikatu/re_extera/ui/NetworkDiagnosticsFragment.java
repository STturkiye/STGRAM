package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Enumeration;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Local Network & Telegram DC TCP Diagnostics Screen (13.2.2.52).
 * Shows active transport (Wi-Fi / Mobil / Ethernet / Çevrimdışı), local IPv4/IPv6 summary,
 * DNS resolution check, and non-blocking TCP latency tests against Telegram DC 1-5 endpoints.
 * Zero raw Unicode emojis, 100% Telegram Theme.key_*.
 */
public class NetworkDiagnosticsFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_RUN_TEST = 2;
    private static final int ID_COPY_REPORT = 3;
    private static final int ID_INFO_BASE = 100;

    private static final String[][] DC_HOSTS = {
            {"DC 1 (Miami)", "149.154.175.53"},
            {"DC 2 (Amsterdam)", "149.154.167.50"},
            {"DC 3 (Miami)", "149.154.175.100"},
            {"DC 4 (Amsterdam)", "149.154.167.91"},
            {"DC 5 (Singapur)", "91.108.56.130"}
    };

    private boolean testing = false;
    private String transportLabel = "Bilinmiyor";
    private String localIpLabel = "Taranmadı";
    private String dnsLabel = "Test edilmedi";
    private final String[] dcLatency = {"-", "-", "-", "-", "-"};

    @Override
    public String getTitle() {
        return "Ağ ve DC Tanılama";
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshLocalInfo();
    }

    private void refreshLocalInfo() {
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx != null) {
            transportLabel = detectTransport(ctx);
            localIpLabel = readLocalIps();
        }
        reloadList();
    }

    private static String detectTransport(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "Bilinmiyor";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network nw = cm.getActiveNetwork();
                if (nw == null) return "Çevrimdışı";
                NetworkCapabilities caps = cm.getNetworkCapabilities(nw);
                if (caps == null) return "Çevrimdışı";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "Mobil Veri";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return "VPN Bağlantısı";
                return "Bağlı";
            } else {
                NetworkInfo ni = cm.getActiveNetworkInfo();
                if (ni == null || !ni.isConnected()) return "Çevrimdışı";
                return ni.getTypeName() != null ? ni.getTypeName() : "Bağlı";
            }
        } catch (Throwable t) {
            return "Bilinmiyor";
        }
    }

    private static String readLocalIps() {
        String v4 = null;
        String v6 = null;
        try {
            Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
            while (en != null && en.hasMoreElements()) {
                NetworkInterface intf = en.nextElement();
                if (!intf.isUp() || intf.isLoopback()) continue;
                Enumeration<InetAddress> addrs = intf.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr.isLoopbackAddress()) continue;
                    if (addr instanceof Inet4Address && v4 == null) {
                        v4 = addr.getHostAddress();
                    } else if (addr instanceof Inet6Address && !addr.isLinkLocalAddress() && v6 == null) {
                        v6 = addr.getHostAddress();
                    }
                }
            }
        } catch (Throwable ignored) {}
        if (v4 != null && v6 != null) return v4 + " (IPv4+IPv6)";
        if (v4 != null) return v4;
        if (v6 != null) return "IPv6 aktif";
        return "Yok";
    }

    private void runDiagnostics() {
        if (testing) return;
        testing = true;
        refreshLocalInfo();
        Utilities.globalQueue.postRunnable(new Runnable() {
            @Override
            public void run() {
                String dnsRes;
                try {
                    long t0 = SystemClock.elapsedRealtime();
                    InetAddress.getByName("telegram.org");
                    long dt = SystemClock.elapsedRealtime() - t0;
                    dnsRes = dt + " ms (Başarılı)";
                } catch (Throwable t) {
                    dnsRes = "Hata / Zaman Aşımı";
                }

                final String[] results = new String[DC_HOSTS.length];
                for (int i = 0; i < DC_HOSTS.length; i++) {
                    results[i] = tcpPing(DC_HOSTS[i][1], 443, 2200);
                }
                final String finalDns = dnsRes;
                AndroidUtilities.runOnUIThread(new Runnable() {
                    @Override
                    public void run() {
                        dnsLabel = finalDns;
                        System.arraycopy(results, 0, dcLatency, 0, results.length);
                        testing = false;
                        reloadList();
                    }
                });
            }
        });
    }

    private static String tcpPing(String ip, int port, int timeoutMs) {
        Socket socket = null;
        try {
            socket = new Socket();
            long t0 = SystemClock.elapsedRealtime();
            socket.connect(new InetSocketAddress(ip, port), timeoutMs);
            long dt = SystemClock.elapsedRealtime() - t0;
            return dt + " ms";
        } catch (Throwable t) {
            return "Erişilemedi";
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private String buildReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("TEStgram Ağ ve DC Tanılama Raporu\n");
        sb.append("Bağlantı Türü: ").append(transportLabel).append("\n");
        sb.append("Yerel IP Özeti: ").append(localIpLabel).append("\n");
        sb.append("DNS (telegram.org): ").append(dnsLabel).append("\n");
        for (int i = 0; i < DC_HOSTS.length; i++) {
            sb.append(DC_HOSTS[i][0]).append(": ").append(dcLatency[i]).append("\n");
        }
        return sb.toString();
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Ağ ve DC Tanılama",
                    "Bağlantı: " + transportLabel + " · DNS: " + dnsLabel,
                    testing ? "TEST EDİLİYOR" : transportLabel.toUpperCase(),
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Yerel Ağ Özeti"));
        items.add(UItem.asButton(ID_INFO_BASE + 1, R.drawable.msg_speed, "Bağlantı Türü", transportLabel));
        items.add(UItem.asButton(ID_INFO_BASE + 2, R.drawable.msg_info, "Yerel IP Ailesi", localIpLabel));
        items.add(UItem.asButton(ID_INFO_BASE + 3, R.drawable.msg_search, "DNS Çözümleme (telegram.org)", dnsLabel));

        items.add(UItem.asHeader("Telegram DC 1-5 TCP 443 Gecikme Testi"));
        for (int i = 0; i < DC_HOSTS.length; i++) {
            items.add(UItem.asButton(ID_INFO_BASE + 10 + i, R.drawable.msg_bot, DC_HOSTS[i][0], dcLatency[i]));
        }

        items.add(UItem.asHeader("İşlemler"));
        items.add(UItem.asButton(ID_RUN_TEST, R.drawable.msg_reset, testing ? "Test Sürüyor..." : "Ağ ve DC Testini Çalıştır"));
        items.add(UItem.asButton(ID_COPY_REPORT, R.drawable.msg_copy, "Ağ Raporunu Kopyala"));
        items.add(UItem.asShadow("Gecikme değerleri cihazından Telegram veri merkezlerine yapılan anlık TCP bağlantısıyla ölçülür."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_RUN_TEST) {
            runDiagnostics();
        } else if (item.id == ID_COPY_REPORT) {
            if (AndroidUtilities.addToClipboard(buildReport())) {
                BulletinFactory.of(this).createCopyBulletin("Ağ raporu panoya kopyalandı").show();
            }
        }
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
