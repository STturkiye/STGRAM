package ni.shikatu.re_extera.dev;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.HandlerThread;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.voip.VoIPService;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Draggable, collapsible VoIP / P2P Call Telemetry Overlay attached to VoIPFragment.
 * Polls VoIPService.getDebugString() every 1000 ms on a dedicated HandlerThread.
 * 100% Telegram Theme.key_* colors, zero raw Unicode emojis, zero hardcoded hex.
 */
public class CallInspectorOverlay extends FrameLayout {
    private static final String VIEW_TAG = "stgram_call_inspector_hud";

    private static final Pattern IPV4_PORT = Pattern.compile("\\b((?:\\d{1,3}\\.){3}\\d{1,3})(?::(\\d{2,5}))?\\b");
    private static final Pattern IPV6_PORT = Pattern.compile("\\[([0-9a-fA-F:]+)\\](?::(\\d{2,5}))?");
    private static final Pattern PING_PAT = Pattern.compile("(?i)(?:rtt|ping)[^0-9]{0,12}(\\d+(?:\\.\\d+)?)\\s*ms?");
    private static final Pattern LOSS_PAT = Pattern.compile("(?i)(?:packet\\s*loss|loss)[^0-9]{0,12}(\\d+(?:\\.\\d+)?)\\s*%?");
    private static final Pattern BITRATE_PAT = Pattern.compile("(?i)(?:bitrate|rate)[^0-9]{0,12}(\\d+(?:\\.\\d+)?)\\s*(?:kbps|kb/s)?");
    private static final Pattern CODEC_PAT = Pattern.compile("(?i)\\b(opus|vp8|vp9|h264|h265|av1)\\b");

    private final LinearLayout card;
    private final LinearLayout bodyContainer;
    private final TextView headerTitle;
    private final TextView toggleHint;
    private final TextView endpointTv;
    private final TextView modeTv;
    private final TextView metricsTv;
    private final TextView relayBtn;

    private HandlerThread pollThread;
    private Handler pollHandler;
    private volatile boolean running;
    private boolean collapsed;
    private String lastEndpointCopy = "Relay Sunucu (P2P Kapalı)";

    private float downRawX;
    private float downRawY;
    private float startTransX;
    private float startTransY;
    private boolean dragging;

    public static void attachTo(Context ctx, ViewGroup container) {
        if (ctx == null || container == null) return;
        if (SafeModeGuard.isSafeModeActive() || !Settings.getDevVoipHud()) return;
        try {
            if (container.findViewWithTag(VIEW_TAG) != null) return;
            CallInspectorOverlay hud = new CallInspectorOverlay(ctx);
            hud.setTag(VIEW_TAG);
            FrameLayout.LayoutParams lp = LayoutHelper.createFrame(
                    LayoutHelper.WRAP_CONTENT,
                    LayoutHelper.WRAP_CONTENT,
                    Gravity.TOP | Gravity.LEFT,
                    12,
                    AndroidUtilities.statusBarHeight > 0 ? (int) (AndroidUtilities.statusBarHeight / AndroidUtilities.density) + 54 : 78,
                    12,
                    0
            );
            container.addView(hud, lp);
        } catch (Throwable ignored) {}
    }

    public static void detachFrom(ViewGroup container) {
        if (container == null) return;
        try {
            View existing = container.findViewWithTag(VIEW_TAG);
            if (existing instanceof CallInspectorOverlay) {
                ((CallInspectorOverlay) existing).stopPolling();
                container.removeView(existing);
            }
        } catch (Throwable ignored) {}
    }

    public CallInspectorOverlay(Context context) {
        super(context);

        card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        card.setMinimumWidth(AndroidUtilities.dp(236));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhite), 0.92f));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(1f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        headerTitle = new TextView(context);
        headerTitle.setText("VoIP / P2P Müfettiş");
        headerTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        headerTitle.setTypeface(AndroidUtilities.bold());
        headerTitle.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        header.addView(headerTitle, LayoutHelper.createLinear(0, -2, 1f));

        toggleHint = new TextView(context);
        toggleHint.setText("Daralt");
        toggleHint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        toggleHint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        toggleHint.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(2), AndroidUtilities.dp(2), AndroidUtilities.dp(2));
        toggleHint.setOnClickListener(v -> toggleCollapse());
        header.addView(toggleHint, LayoutHelper.createLinear(-2, -2));

        card.addView(header, LayoutHelper.createLinear(-1, -2));

        bodyContainer = new LinearLayout(context);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        bodyContainer.setPadding(0, AndroidUtilities.dp(6), 0, 0);

        modeTv = makeLine(context, "Mod: Bağlantı bekleniyor...", true);
        endpointTv = makeLine(context, "Uç Nokta: Relay Sunucu (P2P Kapalı)", false);
        metricsTv = makeLine(context, "Ping: -- ms · Kayıp: --% · -- kbps · --", false);

        bodyContainer.addView(modeTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 2));
        bodyContainer.addView(endpointTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 2));
        bodyContainer.addView(metricsTv, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        TextView copyBtn = makeChipButton(context, "IP Kopyala", false);
        copyBtn.setOnClickListener(v -> {
            AndroidUtilities.addToClipboard(lastEndpointCopy);
            Toast.makeText(getContext(), "Uç nokta kopyalandı: " + lastEndpointCopy, Toast.LENGTH_SHORT).show();
        });
        actions.addView(copyBtn, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 6, 0));

        relayBtn = makeChipButton(context, Settings.getDevVoipForceRelay() ? "Relay Aktif" : "P2P Kes (Relay)", true);
        relayBtn.setOnClickListener(v -> forceRelayNow());
        actions.addView(relayBtn, LayoutHelper.createLinear(0, -2, 1.25f));

        bodyContainer.addView(actions, LayoutHelper.createLinear(-1, -2));
        card.addView(bodyContainer, LayoutHelper.createLinear(-1, -2));

        addView(card, LayoutHelper.createFrame(-2, -2));
        setupDrag(header);
    }

    private TextView makeLine(Context ctx, String txt, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        if (bold) tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(bold
                ? Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
                : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        tv.setMaxLines(2);
        return tv;
    }

    private TextView makeChipButton(Context ctx, String text, boolean danger) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        tv.setTypeface(AndroidUtilities.bold());
        int accent = danger
                ? Theme.getColor(Theme.key_text_RedRegular)
                : Theme.getColor(Theme.key_featuredStickers_addButton);
        tv.setTextColor(accent);
        tv.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(6), AndroidUtilities.dp(8), AndroidUtilities.dp(6));
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setCornerRadius(AndroidUtilities.dp(8));
        chipBg.setColor(Theme.multAlpha(accent, 0.14f));
        tv.setBackground(chipBg);
        return tv;
    }

    private void toggleCollapse() {
        collapsed = !collapsed;
        bodyContainer.setVisibility(collapsed ? View.GONE : View.VISIBLE);
        toggleHint.setText(collapsed ? "Aç" : "Daralt");
    }

    private void forceRelayNow() {
        Settings.setDevVoipForceRelay(true);
        boolean applied = false;
        try {
            VoIPService svc = VoIPService.getSharedInstance();
            if (svc != null) {
                applied = svc.forceRelayForCurrentCall();
            }
        } catch (Throwable ignored) {}
        relayBtn.setText("Relay Zorlandı");
        Toast.makeText(
                getContext(),
                applied
                        ? "Relay zorlama aktif edildi — bağlantıda yenileme istendi, sonraki/yeniden bağlanan aramalarda kesin Relay kullanılır."
                        : "Relay zorlama aktif edildi — sonraki/yeniden bağlanan aramalarda kesin Relay kullanılır.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void setupDrag(View handle) {
        handle.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downRawX = ev.getRawX();
                    downRawY = ev.getRawY();
                    startTransX = getTranslationX();
                    startTransY = getTranslationY();
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = ev.getRawX() - downRawX;
                    float dy = ev.getRawY() - downRawY;
                    if (Math.abs(dx) > AndroidUtilities.dp(4) || Math.abs(dy) > AndroidUtilities.dp(4)) {
                        dragging = true;
                        setTranslationX(startTransX + dx);
                        setTranslationY(startTransY + dy);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) {
                        toggleCollapse();
                    }
                    return true;
                default:
                    return false;
            }
        });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startPolling();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopPolling();
        super.onDetachedFromWindow();
    }

    private void startPolling() {
        if (running) return;
        running = true;
        pollThread = new HandlerThread("stgram_voip_hud");
        pollThread.start();
        pollHandler = new Handler(pollThread.getLooper());
        pollHandler.post(pollRunnable);
    }

    public void stopPolling() {
        running = false;
        if (pollHandler != null) {
            pollHandler.removeCallbacksAndMessages(null);
            pollHandler = null;
        }
        if (pollThread != null) {
            try { pollThread.quitSafely(); } catch (Throwable ignored) {}
            pollThread = null;
        }
    }

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            try {
                VoIPService svc = VoIPService.getSharedInstance();
                String raw = svc != null ? svc.getDebugString() : "";
                int dcId = 0;
                try {
                    dcId = ConnectionsManager.getInstance(UserConfig.selectedAccount).getCurrentDatacenterId();
                } catch (Throwable ignored) {}
                final ParsedTelemetry t = parseDebugString(raw, dcId, Settings.getDevVoipForceRelay());
                AndroidUtilities.runOnUIThread(() -> {
                    if (!running) return;
                    modeTv.setText("Mod: " + t.mode);
                    endpointTv.setText("Uç Nokta: " + t.endpoint);
                    metricsTv.setText(t.metrics);
                    lastEndpointCopy = t.copyValue;
                });
            } catch (Throwable ignored) {}
            Handler h = pollHandler;
            if (running && h != null) {
                try {
                    h.postDelayed(this, 1000L);
                } catch (Throwable ignored) {}
            }
        }
    };

    private static final class ParsedTelemetry {
        final String mode;
        final String endpoint;
        final String metrics;
        final String copyValue;

        ParsedTelemetry(String mode, String endpoint, String metrics, String copyValue) {
            this.mode = mode;
            this.endpoint = endpoint;
            this.metrics = metrics;
            this.copyValue = copyValue;
        }
    }

    private static boolean detectActiveP2p(String safe, boolean forceRelay) {
        if (forceRelay || TextUtils.isEmpty(safe)) return false;
        String[] lines = safe.split("\\r?\\n");
        Boolean selectedDecision = null;
        for (String line : lines) {
            String l = line.toLowerCase(Locale.ROOT);
            boolean isActiveLine = l.contains("selected")
                    || l.contains("active")
                    || l.contains("current")
                    || l.contains("connected")
                    || l.contains("best");
            if (!isActiveLine) continue;
            boolean hasRelay = l.contains("relay") || l.contains("reflector") || l.contains("turn");
            boolean hasPeer = l.contains("p2p") || l.contains("peer") || l.contains("direct")
                    || l.contains("srflx") || l.contains("prflx") || l.contains("reflexive");
            if (hasRelay && !hasPeer) {
                selectedDecision = Boolean.FALSE;
            } else if (hasPeer && !hasRelay) {
                selectedDecision = Boolean.TRUE;
            } else if (l.contains("remote:") && hasPeer) {
                selectedDecision = Boolean.TRUE;
            } else if (l.contains("type: relay") || l.contains("type=relay") || l.contains("mode: relay")) {
                selectedDecision = Boolean.FALSE;
            } else if (l.contains("type: p2p") || l.contains("type=p2p") || l.contains("mode: p2p")) {
                selectedDecision = Boolean.TRUE;
            }
        }
        if (selectedDecision != null) return selectedDecision;
        String lower = safe.toLowerCase(Locale.ROOT);
        boolean mentionsRelayActive = lower.contains("relay_only") || lower.contains("using relay") || lower.contains("via relay");
        if (mentionsRelayActive) return false;
        return lower.contains("p2p") && !lower.contains("reflector");
    }

    private static ParsedTelemetry parseDebugString(String raw, int dcId, boolean forceRelay) {
        String safe = raw != null ? raw : "";
        boolean looksP2p = detectActiveP2p(safe, forceRelay);

        String ipStr = null;
        Matcher m4 = IPV4_PORT.matcher(safe);
        while (m4.find()) {
            String candidate = m4.group(1);
            if (candidate != null && !candidate.startsWith("127.") && !candidate.startsWith("0.")) {
                String port = m4.group(2);
                ipStr = port != null ? (candidate + ":" + port) : candidate;
                break;
            }
        }
        if (ipStr == null) {
            Matcher m6 = IPV6_PORT.matcher(safe);
            if (m6.find()) {
                String port = m6.group(2);
                ipStr = port != null ? ("[" + m6.group(1) + "]:" + port) : m6.group(1);
            }
        }

        String mode;
        String endpoint;
        String copyVal;
        if (TextUtils.isEmpty(ipStr)) {
            mode = "Relay Sunucu (P2P Kapalı)";
            endpoint = "Telegram Relay · DC" + (dcId > 0 ? dcId : 2);
            copyVal = endpoint;
        } else {
            mode = looksP2p ? "P2P Doğrudan" : "Relay Sunucu (DC" + (dcId > 0 ? dcId : 2) + ")";
            endpoint = ipStr;
            copyVal = ipStr + " (" + mode + ")";
        }

        String ping = extractGroup(PING_PAT, safe, "--");
        String loss = extractGroup(LOSS_PAT, safe, "--");
        String bitrate = extractGroup(BITRATE_PAT, safe, "--");
        String codec = extractGroup(CODEC_PAT, safe, "--").toUpperCase(Locale.US);
        String metrics = "Ping: " + ping + " ms · Kayıp: " + loss + "% · " + bitrate + " kbps · " + codec;

        return new ParsedTelemetry(mode, endpoint, metrics, copyVal);
    }

    private static String extractGroup(Pattern p, String src, String fallback) {
        if (TextUtils.isEmpty(src)) return fallback;
        Matcher m = p.matcher(src);
        if (m.find() && m.groupCount() >= 1 && !TextUtils.isEmpty(m.group(1))) {
            return m.group(1);
        }
        return fallback;
    }
}
