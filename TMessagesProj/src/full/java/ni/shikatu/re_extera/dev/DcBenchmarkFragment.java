package ni.shikatu.re_extera.dev;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.ui.StgramDrawables;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * DC1-DC5 concurrent TCP handshake latency matrix + Canvas horizontal bars
 * + media download/upload concurrent worker multiplier selector.
 * Zero hardcoded hex colors, zero raw Unicode emojis.
 */
public class DcBenchmarkFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90001;
    private static final int ID_CHART = 90002;
    private static final int ID_RUN_PING = 1;
    private static final int ID_WORKER_MULT = 2;
    private static final int ID_COPY_RES = 3;

    public static final String[][] DC_ENDPOINTS = {
            {"DC1", "Miami (US)", "149.154.175.53"},
            {"DC2", "Amsterdam (NL)", "149.154.167.51"},
            {"DC3", "Miami (US)", "149.154.175.100"},
            {"DC4", "Amsterdam (NL)", "149.154.167.91"},
            {"DC5", "Singapur (SG)", "91.108.56.130"}
    };

    private final long[] latenciesMs = {-2L, -2L, -2L, -2L, -2L}; // -2=idle, -1=timeout/err, >=0=ms
    private volatile boolean measuring;
    private int activeDcId;

    @Override
    public String getTitle() {
        return "DC Gecikme Matrisi ve Hız";
    }

    @Override
    public View createView(Context context) {
        try {
            activeDcId = ConnectionsManager.getInstance(currentAccount).getCurrentDatacenterId();
        } catch (Throwable ignored) {}
        View v = super.createView(context);
        runBenchmark();
        return v;
    }

    public static void measureAllAsync(final java.util.function.Consumer<long[]> onDone) {
        ExecutorService pool = Executors.newFixedThreadPool(5);
        final long[] res = new long[DC_ENDPOINTS.length];
        final CountDownLatch latch = new CountDownLatch(DC_ENDPOINTS.length);
        for (int i = 0; i < DC_ENDPOINTS.length; i++) {
            final int idx = i;
            pool.execute(() -> {
                res[idx] = measureTcpHandshake(DC_ENDPOINTS[idx][2], 443, 2000);
                latch.countDown();
            });
        }
        pool.execute(() -> {
            try {
                latch.await();
            } catch (InterruptedException ignored) {}
            pool.shutdownNow();
            AndroidUtilities.runOnUIThread(() -> {
                if (onDone != null) onDone.accept(res);
            });
        });
    }

    private static long measureTcpHandshake(String host, int port, int timeoutMs) {
        Socket socket = null;
        long t0 = android.os.SystemClock.elapsedRealtime();
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return Math.max(1L, android.os.SystemClock.elapsedRealtime() - t0);
        } catch (Throwable t) {
            return -1L;
        } finally {
            if (socket != null) {
                try { socket.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private void runBenchmark() {
        if (measuring) return;
        measuring = true;
        for (int i = 0; i < latenciesMs.length; i++) latenciesMs[i] = -2L;
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
        measureAllAsync(res -> {
            if (isFinishing() || listView == null || listView.adapter == null) return;
            System.arraycopy(res, 0, latenciesMs, 0, Math.min(res.length, latenciesMs.length));
            measuring = false;
            listView.adapter.update(true);
        });
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        int mult = Settings.getDevDcWorkerMultiplier();
        String bestSummary = buildBestSummary();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    measuring ? "DC1–DC5 Ölçülüyor..." : ("Aktif Hesap: DC" + activeDcId),
                    bestSummary,
                    "TCP 443 · " + mult + "x WORKER",
                    0,
                    0
            )).setTransparent(true));
            items.add(UItem.asCustom(ID_CHART, createLatencyMatrixCard(ctx)).setTransparent(true));
        }

        items.add(UItem.asHeader("Ölçüm ve Çoklu Bağlantı Ayarı"));
        items.add(UItem.asButton(ID_RUN_PING, R.drawable.msg_repeat,
                measuring ? "Ölçüm Sürüyor..." : "DC1–DC5 TCP Ping Yenile",
                "2000 ms zaman aşımı"));
        items.add(UItem.asButton(ID_WORKER_MULT, R.drawable.msg_speed, "Medya Worker Çarpanı", formatMultiplier(mult)));
        items.add(UItem.asButton(ID_COPY_RES, R.drawable.msg_copy, "Ölçüm Sonuçlarını Panoya Kopyala"));
        items.add(UItem.asShadow("Medya Worker Çarpanı, dosya/medya indirirken paralel istek ve blok boyutunu artırır (1x Varsayılan, 4x Hızlı, 8x Agresif). 8x yüksek bellek (dosya başı 16 MB'a kadar) ve hız limiti (FLOOD_WAIT) riski taşıyabilir. Güvenli Mod açıkken otomatik 1x uygulanır."));
    }

    private String buildBestSummary() {
        if (measuring) return "5 veri merkezine eşzamanlı TCP el sıkışma gönderiliyor...";
        long bestMs = Long.MAX_VALUE;
        int bestIdx = -1;
        for (int i = 0; i < latenciesMs.length; i++) {
            if (latenciesMs[i] >= 0 && latenciesMs[i] < bestMs) {
                bestMs = latenciesMs[i];
                bestIdx = i;
            }
        }
        if (bestIdx >= 0) {
            return "En hızlı: " + DC_ENDPOINTS[bestIdx][0] + " (" + DC_ENDPOINTS[bestIdx][1] + ") · " + bestMs + " ms";
        }
        return "Henüz geçerli yanıt alınamadı (ağ bağlantısını kontrol edin).";
    }

    private static String formatMultiplier(int mult) {
        if (mult == 8) return "8x Agresif";
        if (mult == 4) return "4x Hızlı";
        return "1x Varsayılan";
    }

    private View createLatencyMatrixCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(14));

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        TextView title = new TextView(ctx);
        title.setText("Veri Merkezi Gecikme Matrisi (TCP:443)");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(title, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        long maxMs = 200L;
        for (long ms : latenciesMs) {
            if (ms > maxMs) maxMs = ms;
        }
        final long scaleMax = Math.min(2000L, maxMs);

        for (int i = 0; i < DC_ENDPOINTS.length; i++) {
            final int dcNum = i + 1;
            final long ms = latenciesMs[i];
            final boolean isCurrent = (dcNum == activeDcId);

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, AndroidUtilities.dp(4), 0, AndroidUtilities.dp(6));

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView nameTv = new TextView(ctx);
            nameTv.setText(DC_ENDPOINTS[i][0] + " · " + DC_ENDPOINTS[i][1] + (isCurrent ? " (Aktif)" : ""));
            nameTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
            nameTv.setTypeface(isCurrent ? AndroidUtilities.bold() : null);
            nameTv.setTextColor(isCurrent
                    ? Theme.getColor(Theme.key_featuredStickers_addButton)
                    : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            top.addView(nameTv, LayoutHelper.createLinear(0, -2, 1f));

            TextView valTv = new TextView(ctx);
            String valStr = ms == -2L ? "..." : (ms < 0 ? "Zaman aşımı" : (ms + " ms"));
            valTv.setText(valStr);
            valTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            valTv.setTypeface(AndroidUtilities.bold());
            valTv.setTextColor(ms < 0 && ms != -2L
                    ? Theme.getColor(Theme.key_text_RedRegular)
                    : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            top.addView(valTv, LayoutHelper.createLinear(-2, -2));

            row.addView(top, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 5));

            final float frac = ms <= 0 ? 0.04f : Math.max(0.06f, Math.min(1f, (float) ms / (float) scaleMax));
            final boolean isErr = (ms == -1L);
            View bar = new View(ctx) {
                private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                private final RectF rect = new RectF();

                @Override
                protected void onDraw(Canvas canvas) {
                    trackPaint.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.16f));
                    int accent = isErr
                            ? Theme.getColor(Theme.key_text_RedRegular)
                            : Theme.getColor(Theme.key_featuredStickers_addButton);
                    fillPaint.setColor(isCurrent ? accent : Theme.multAlpha(accent, 0.78f));
                    float h = getHeight();
                    float w = getWidth();
                    float r = h * 0.5f;
                    rect.set(0, 0, w, h);
                    canvas.drawRoundRect(rect, r, r, trackPaint);
                    float fw = Math.max(h, w * (isErr ? 1f : frac));
                    rect.set(0, 0, fw, h);
                    canvas.drawRoundRect(rect, r, r, fillPaint);
                }
            };
            row.addView(bar, LayoutHelper.createLinear(-1, 8));
            card.addView(row, LayoutHelper.createLinear(-1, -2));
        }

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(8));
        wrap.addView(card, LayoutHelper.createLinear(-1, -2));
        return wrap;
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_RUN_PING) {
            runBenchmark();
            return;
        }
        if (item.id == ID_WORKER_MULT) {
            showWorkerMultiplierSheet();
            return;
        }
        if (item.id == ID_COPY_RES) {
            StringBuilder sb = new StringBuilder();
            sb.append("TEStgram DC Gecikme Matrisi (Aktif: DC").append(activeDcId).append(")\n");
            for (int i = 0; i < DC_ENDPOINTS.length; i++) {
                String v = latenciesMs[i] == -2L ? "ölçülmedi" : (latenciesMs[i] < 0 ? "zaman aşımı" : (latenciesMs[i] + " ms"));
                sb.append(DC_ENDPOINTS[i][0]).append(" (").append(DC_ENDPOINTS[i][1]).append(" · ")
                        .append(DC_ENDPOINTS[i][2]).append("): ").append(v).append("\n");
            }
            sb.append("Medya Worker Çarpanı: ").append(formatMultiplier(Settings.getDevDcWorkerMultiplier()));
            AndroidUtilities.addToClipboard(sb.toString());
            try { BulletinFactory.of(this).createCopyBulletin("DC gecikme raporu kopyalandı.").show(); } catch (Throwable ignored) {}
        }
    }

    private void showWorkerMultiplierSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final int[] values = {1, 4, 8};
        CharSequence[] labels = {
                "1x Varsayılan (Standart Telegram)",
                "4x Hızlı (512 KB blok · 8 paralel istek)",
                "8x Agresif (1 MB blok · 16 istek — yüksek RAM/hız limiti riski)"
        };
        int[] icons = {R.drawable.msg_speed, R.drawable.msg_speed, R.drawable.msg_download};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Medya Eşzamanlı Worker Çarpanı", true);
        b.setItems(labels, icons, (d, which) -> {
            if (which >= 0 && which < values.length) {
                Settings.setDevDcWorkerMultiplier(values[which]);
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                try {
                    BulletinFactory.of(this).createSuccessBulletin("Worker çarpanı: " + formatMultiplier(values[which])).show();
                } catch (Throwable ignored) {}
            }
        });
        showDialog(b.create());
    }
}
