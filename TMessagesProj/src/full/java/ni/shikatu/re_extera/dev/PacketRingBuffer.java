package ni.shikatu.re_extera.dev;

import android.text.TextUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.json.JSONArray;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;

/**
 * Thread-safe in-memory ring buffer (max 150) for outgoing MTProto RPC packets,
 * with safe test-drop list (critical auth/transport packets are strictly protected).
 * Zero SQLite / disk I/O during packet capture.
 */
public final class PacketRingBuffer {
    public static final int MAX_CAPACITY = 150;

    public static final int STATUS_SENT = 0;
    public static final int STATUS_GHOST_BLOCKED = 1;
    public static final int STATUS_TEST_DROPPED = 2;

    public static final class PacketRecord {
        public final long id;
        public final long timestampMs;
        public final int account;
        public final int dcId;
        public final String rpcName;
        public final String ctorHex;
        public final int sizeBytes;
        public final int status;
        public final String paramDump;

        PacketRecord(long id, long timestampMs, int account, int dcId, String rpcName,
                     String ctorHex, int sizeBytes, int status, String paramDump) {
            this.id = id;
            this.timestampMs = timestampMs;
            this.account = account;
            this.dcId = dcId;
            this.rpcName = rpcName;
            this.ctorHex = ctorHex;
            this.sizeBytes = sizeBytes;
            this.status = status;
            this.paramDump = paramDump;
        }

        public String statusLabel() {
            if (status == STATUS_GHOST_BLOCKED) return "HAYALET ENGELLENDİ";
            if (status == STATUS_TEST_DROPPED) return "TEST DROPPED";
            return "GÖNDERİLDİ";
        }
    }

    private static final Object LOCK = new Object();
    private static final ArrayDeque<PacketRecord> BUFFER = new ArrayDeque<>(MAX_CAPACITY);
    private static final AtomicLong SEQ = new AtomicLong(1L);
    private static final ConcurrentHashMap<Class<?>, String> CTOR_CACHE = new ConcurrentHashMap<>();
    private static volatile Set<String> droppedCache;
    private static volatile Runnable liveListener;
    private static final AtomicBoolean notifyScheduled = new AtomicBoolean(false);

    private PacketRingBuffer() {}

    public static void setListener(Runnable listener) {
        liveListener = listener;
    }

    public static boolean isCriticalRpc(String name) {
        if (TextUtils.isEmpty(name)) return true;
        String n = name.trim();
        String lower = n.toLowerCase(Locale.ROOT);
        if (lower.startsWith("tl_auth_") || lower.startsWith("auth_") || lower.contains(".auth.")) {
            return true;
        }
        return lower.equals("tl_ping")
                || lower.equals("tl_ping_delay_disconnect")
                || lower.equals("tl_msgs_ack")
                || lower.equals("tl_initconnection")
                || lower.equals("tl_invokewithlayer")
                || lower.equals("tl_destroy_session")
                || lower.equals("tl_rpc_drop_answer")
                || lower.equals("tl_get_future_salts")
                || lower.equals("tl_help_getconfig")
                || lower.equals("tl_help_getnearestdc")
                || lower.equals("tl_updates_getstate");
    }

    public static String getRpcDisplayName(TLObject req) {
        if (req == null) return "UnknownTL";
        String simple = req.getClass().getSimpleName();
        Class<?> enc = req.getClass().getEnclosingClass();
        if (enc != null && enc.getSimpleName().startsWith("TL_") && !simple.startsWith("TL_")) {
            return enc.getSimpleName() + "." + simple;
        }
        return simple;
    }

    private static Set<String> ensureDropCache() {
        Set<String> c = droppedCache;
        if (c != null) return c;
        synchronized (LOCK) {
            if (droppedCache != null) return droppedCache;
            HashSet<String> set = new HashSet<>();
            try {
                JSONArray arr = new JSONArray(Settings.getDevSnifferDroppedRpcsJson());
                for (int i = 0; i < arr.length(); i++) {
                    String s = arr.optString(i, "").trim();
                    if (!s.isEmpty() && !isCriticalRpc(s)) {
                        set.add(s);
                    }
                }
            } catch (Throwable ignored) {}
            droppedCache = set;
            return set;
        }
    }

    private static void persistDropCache(Set<String> set) {
        JSONArray arr = new JSONArray();
        for (String s : set) {
            arr.put(s);
        }
        Settings.setDevSnifferDroppedRpcsJson(arr.toString());
    }

    public static boolean isDropped(TLObject req) {
        if (req == null || SafeModeGuard.isSafeModeActive()) return false;
        Set<String> set = ensureDropCache();
        if (set.isEmpty()) return false;
        String display = getRpcDisplayName(req);
        String simple = req.getClass().getSimpleName();
        if (isCriticalRpc(display) || isCriticalRpc(simple)) return false;
        synchronized (LOCK) {
            return set.contains(display) || set.contains(simple);
        }
    }

    public static boolean isDroppedName(String rpcName) {
        if (TextUtils.isEmpty(rpcName)) return false;
        Set<String> set = ensureDropCache();
        synchronized (LOCK) {
            return set.contains(rpcName.trim());
        }
    }

    public static boolean addDroppedRpc(String rpcName) {
        if (TextUtils.isEmpty(rpcName)) return false;
        String clean = rpcName.trim();
        if (isCriticalRpc(clean)) return false;
        synchronized (LOCK) {
            Set<String> set = new HashSet<>(ensureDropCache());
            boolean added = set.add(clean);
            droppedCache = set;
            persistDropCache(set);
            return added;
        }
    }

    public static boolean removeDroppedRpc(String rpcName) {
        if (TextUtils.isEmpty(rpcName)) return false;
        synchronized (LOCK) {
            Set<String> set = new HashSet<>(ensureDropCache());
            boolean removed = set.remove(rpcName.trim());
            droppedCache = set;
            persistDropCache(set);
            return removed;
        }
    }

    public static void clearDroppedRpcs() {
        synchronized (LOCK) {
            droppedCache = new HashSet<>();
            Settings.setDevSnifferDroppedRpcsJson("[]");
        }
    }

    public static List<String> getDroppedRpcs() {
        synchronized (LOCK) {
            return new ArrayList<>(ensureDropCache());
        }
    }

    public static void record(int account, TLObject req, int status) {
        if (req == null || SafeModeGuard.isSafeModeActive()) return;
        if (!Settings.getDevSnifferEnabled()) return;
        try {
            String rpcName = getRpcDisplayName(req);
            String ctorHex = resolveConstructorHex(req.getClass());
            int size = 0;
            try {
                size = Math.max(0, req.getObjectSize());
            } catch (Throwable ignored) {}
            int dcId = 0;
            try {
                dcId = ConnectionsManager.getInstance(account).getCurrentDatacenterId();
            } catch (Throwable ignored) {}
            String dump = buildSafeParamDump(req, rpcName, ctorHex, size, dcId, status);
            PacketRecord rec = new PacketRecord(
                    SEQ.getAndIncrement(),
                    System.currentTimeMillis(),
                    account,
                    dcId,
                    rpcName,
                    ctorHex,
                    size,
                    status,
                    dump
            );
            synchronized (LOCK) {
                if (BUFFER.size() >= MAX_CAPACITY) {
                    BUFFER.removeFirst();
                }
                BUFFER.addLast(rec);
            }
            scheduleNotify();
        } catch (Throwable ignored) {}
    }

    private static void scheduleNotify() {
        final Runnable l = liveListener;
        if (l == null || !notifyScheduled.compareAndSet(false, true)) return;
        AndroidUtilities.runOnUIThread(() -> {
            notifyScheduled.set(false);
            Runnable active = liveListener;
            if (active != null) {
                try {
                    active.run();
                } catch (Throwable ignored) {}
            }
        }, 550);
    }

    public static List<PacketRecord> snapshotNewestFirst() {
        ArrayList<PacketRecord> list;
        synchronized (LOCK) {
            list = new ArrayList<>(BUFFER.size());
            java.util.Iterator<PacketRecord> it = BUFFER.descendingIterator();
            while (it.hasNext()) {
                list.add(it.next());
            }
        }
        return list;
    }

    public static int size() {
        synchronized (LOCK) {
            return BUFFER.size();
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            BUFFER.clear();
        }
    }

    public static String exportText(List<PacketRecord> records) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append("TEStgram MTProto RPC Sniffer Log (").append(records.size()).append(" paket)\n");
        sb.append("--------------------------------------------------\n");
        for (int i = 0; i < records.size(); i++) {
            PacketRecord r = records.get(i);
            sb.append("[").append(sdf.format(new Date(r.timestampMs))).append("] ")
                    .append(r.rpcName).append(" (").append(r.ctorHex).append(") ")
                    .append(r.sizeBytes).append(" B | DC").append(r.dcId)
                    .append(" | ").append(r.statusLabel()).append("\n");
        }
        return sb.toString().trim();
    }

    private static String resolveConstructorHex(Class<?> cls) {
        String cached = CTOR_CACHE.get(cls);
        if (cached != null) return cached;
        String val = "0x00000000";
        try {
            Field f = cls.getField("constructor");
            int ctor = f.getInt(null);
            val = String.format(Locale.US, "0x%08x", ctor);
        } catch (Throwable ignored) {}
        CTOR_CACHE.put(cls, val);
        return val;
    }

    private static final String[] SENSITIVE_FIELD_MARKERS = {
            "password", "hash", "srp", "code", "phone", "token",
            "secret", "api_hash", "email", "auth_key", "salt", "bytes", "text"
    };

    private static boolean isSensitiveRpc(String rpcName) {
        if (TextUtils.isEmpty(rpcName)) return true;
        String lower = rpcName.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("tl_auth_")
                || lower.startsWith("auth_")
                || lower.contains(".auth.")
                || lower.contains("password")
                || lower.contains("signin")
                || lower.contains("signup")
                || lower.contains("sendcode")
                || lower.contains("resetauth")
                || lower.contains("twostep");
    }

    private static boolean isSensitiveField(String fieldName) {
        if (TextUtils.isEmpty(fieldName)) return false;
        String lower = fieldName.toLowerCase(Locale.ROOT);
        for (String marker : SENSITIVE_FIELD_MARKERS) {
            if (lower.contains(marker)) return true;
        }
        return false;
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': out.append("\\\\"); break;
                case '"': out.append("\\\""); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }

    private static String buildSafeParamDump(TLObject req, String rpcName, String ctorHex, int size, int dcId, int status) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"rpc\": \"").append(escapeJson(rpcName)).append("\",\n");
        sb.append("  \"constructor\": \"").append(escapeJson(ctorHex)).append("\",\n");
        sb.append("  \"size_bytes\": ").append(size).append(",\n");
        sb.append("  \"dc\": ").append(dcId).append(",\n");
        sb.append("  \"status\": \"").append(status == STATUS_GHOST_BLOCKED ? "GHOST_BLOCKED" : (status == STATUS_TEST_DROPPED ? "TEST_DROPPED" : "SENT")).append("\",\n");
        sb.append("  \"params\": {\n");
        if (isSensitiveRpc(rpcName)) {
            sb.append("    \"redacted\": \"auth/sensitive\"\n");
        } else {
            try {
                Field[] fields = req.getClass().getFields();
                int written = 0;
                for (Field f : fields) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    String fn = f.getName();
                    if ("networkType".equals(fn) || "disableFree".equals(fn)) continue;
                    if (written > 0) sb.append(",\n");
                    if (isSensitiveField(fn)) {
                        sb.append("    \"").append(escapeJson(fn)).append("\": \"[REDACTED]\"");
                    } else {
                        Object v = f.get(req);
                        sb.append("    \"").append(escapeJson(fn)).append("\": ").append(formatFieldValue(v));
                    }
                    written++;
                    if (written >= 18 || sb.length() > 1100) break;
                }
                if (written > 0) sb.append("\n");
            } catch (Throwable ignored) {}
        }
        sb.append("  }\n}");
        return sb.toString();
    }

    private static String formatFieldValue(Object v) {
        if (v == null) return "null";
        if (v instanceof Number || v instanceof Boolean) return String.valueOf(v);
        if (v instanceof byte[]) return "\"byte[" + ((byte[]) v).length + "]\"";
        if (v instanceof List) return "\"List[" + ((List<?>) v).size() + "]\"";
        if (v instanceof String) {
            String s = (String) v;
            if (s.length() > 80) s = s.substring(0, 77) + "...";
            return "\"" + escapeJson(s) + "\"";
        }
        return "\"" + escapeJson(v.getClass().getSimpleName()) + "\"";
    }
}
