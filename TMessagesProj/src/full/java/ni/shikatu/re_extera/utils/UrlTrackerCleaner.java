package ni.shikatu.re_extera.utils;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.telegram.tgnet.TLRPC;

/**
 * Strips privacy-invasive URL tracking parameters (utm_*, fbclid, igsh, si, gclid, yclid, etc.)
 * from outgoing Telegram messages and copied links while keeping functional query parameters intact.
 * 100% local, zero network calls.
 */
public final class UrlTrackerCleaner {
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"']+");

    private static final Set<String> TRACKER_KEYS = new HashSet<>();
    static {
        TRACKER_KEYS.add("fbclid");
        TRACKER_KEYS.add("gclid");
        TRACKER_KEYS.add("gclsrc");
        TRACKER_KEYS.add("dclid");
        TRACKER_KEYS.add("msclkid");
        TRACKER_KEYS.add("yclid");
        TRACKER_KEYS.add("ttclid");
        TRACKER_KEYS.add("twclid");
        TRACKER_KEYS.add("igsh");
        TRACKER_KEYS.add("igshid");
        TRACKER_KEYS.add("si");
        TRACKER_KEYS.add("feature");
        TRACKER_KEYS.add("mc_cid");
        TRACKER_KEYS.add("mc_eid");
        TRACKER_KEYS.add("mkt_tok");
        TRACKER_KEYS.add("oly_enc_id");
        TRACKER_KEYS.add("oly_anon_id");
        TRACKER_KEYS.add("vero_id");
        TRACKER_KEYS.add("s_kwcid");
        TRACKER_KEYS.add("sc_cid");
        TRACKER_KEYS.add("spm");
        TRACKER_KEYS.add("_ga");
        TRACKER_KEYS.add("_gl");
        TRACKER_KEYS.add("ref_src");
        TRACKER_KEYS.add("ref_url");
        TRACKER_KEYS.add("share_id");
    }

    private UrlTrackerCleaner() {}

    public static boolean isTrackerParam(String rawKey) {
        if (rawKey == null || rawKey.isEmpty()) return false;
        String k = rawKey.toLowerCase(Locale.US);
        return k.startsWith("utm_") || k.startsWith("mtm_") || k.startsWith("pk_")
                || k.startsWith("hsa_") || TRACKER_KEYS.contains(k);
    }

    /** Cleans a single URL string. Returns the cleaned URL (or the original if unchanged). */
    public static String cleanUrl(String url) {
        if (url == null || url.indexOf('?') < 0) {
            return url;
        }
        String trailing = "";
        int end = url.length();
        while (end > 0) {
            char c = url.charAt(end - 1);
            if (c == '.' || c == ',' || c == ')' || c == ']' || c == ';' || c == '!') {
                end--;
            } else {
                break;
            }
        }
        if (end < url.length()) {
            trailing = url.substring(end);
            url = url.substring(0, end);
        }

        int hashIdx = url.indexOf('#');
        String fragment = "";
        String beforeHash = url;
        if (hashIdx >= 0) {
            fragment = url.substring(hashIdx);
            beforeHash = url.substring(0, hashIdx);
        }

        int qIdx = beforeHash.indexOf('?');
        if (qIdx < 0 || qIdx == beforeHash.length() - 1) {
            return url + trailing;
        }

        String base = beforeHash.substring(0, qIdx);
        String query = beforeHash.substring(qIdx + 1);
        String[] parts = query.split("&");
        StringBuilder kept = new StringBuilder();
        boolean removedAny = false;
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) {
                removedAny = true;
                continue;
            }
            int eq = part.indexOf('=');
            String key = eq >= 0 ? part.substring(0, eq) : part;
            if (isTrackerParam(key)) {
                removedAny = true;
                continue;
            }
            if (kept.length() > 0) kept.append('&');
            kept.append(part);
        }

        if (!removedAny) {
            return url + trailing;
        }
        if (kept.length() == 0) {
            return base + fragment + trailing;
        }
        return base + "?" + kept + fragment + trailing;
    }

    /** Cleans all tracking URLs inside a plain text string. */
    public static String cleanText(String text) {
        if (text == null || text.indexOf('?') < 0) {
            return text;
        }
        Matcher m = URL_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer(text.length());
        boolean changed = false;
        while (m.find()) {
            String orig = m.group();
            String cleaned = cleanUrl(orig);
            if (!cleaned.equals(orig)) {
                changed = true;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
        }
        if (!changed) {
            return text;
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /**
     * Safely strips tracking parameters from an outgoing TL_messages_sendMessage request.
     * Skips entity adjustment complexity if the message has rich formatting entities
     * (only cleans plain URLs when entity offsets stay 100% intact).
     */
    public static void cleanOutgoingMessage(TLRPC.TL_messages_sendMessage sm) {
        if (sm == null || sm.message == null || sm.message.indexOf('?') < 0) {
            return;
        }
        if (sm.entities != null && !sm.entities.isEmpty()) {
            // Only proceed if all entities are plain URLs so formatting offsets never corrupt.
            for (int i = 0; i < sm.entities.size(); i++) {
                TLRPC.MessageEntity e = sm.entities.get(i);
                if (e != null && !(e instanceof TLRPC.TL_messageEntityUrl)) {
                    return;
                }
            }
            sm.entities.clear();
        }
        String cleaned = cleanText(sm.message);
        if (!cleaned.equals(sm.message)) {
            sm.message = cleaned;
        }
    }
}
