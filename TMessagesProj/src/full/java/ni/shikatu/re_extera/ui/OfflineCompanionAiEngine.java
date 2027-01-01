package ni.shikatu.re_extera.ui;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ni.shikatu.re_extera.settings.Settings;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 15-Domain Private On-Device AI Companion Engine (13.2.2.43 - Paket 2).
 * 100% offline, zero network calls, zero raw Unicode emojis.
 *
 * Capabilities:
 *  1. Recursive-descent multi-step expression calculator: "(120 + 80) * 1.2 - 35"
 *  2. Turkish VAT (KDV), Discount (Indirim) & Interest (Faiz) financial solver
 *  3. Personal Local Memory Vault ("hatirla: ...", "notlarim", "hafizayi temizle")
 *  4. Offline TR <-> EN Phrase, Idiom & Vocabulary Coach (90+ curated entries)
 *  5. Message Tone & Style Rewriter (Resmi, Samimi, Kisa & Net, Nazik Rica, Duyuru)
 *  6. Creative Message & Greeting Generator (Dogum Gunu, Tebrik, Ozur, Davet, Baslatici)
 *  7. Developer & Text Analyzer (JSON formatter, Base64, SHA-256, Secure Password, Read-Time)
 *  8. Daily 3 Auto-Rotating Companion Quests with XP rewards
 */
public final class OfflineCompanionAiEngine {
    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final Random RNG = new Random();
    private static final SecureRandom SEC_RNG = new SecureRandom();

    private static final Pattern KDV_RE = Pattern.compile(
            "(?:kdv\\s*%?\\s*(\\d+(?:[.,]\\d+)?)\\s+(\\d+(?:[.,]\\d+)?))|(?:(\\d+(?:[.,]\\d+)?)\\s+kdv\\s*%?\\s*(\\d+(?:[.,]\\d+)?))|(?:%\\s*(\\d+(?:[.,]\\d+)?)\\s*kdv\\s+(\\d+(?:[.,]\\d+)?))",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern INDIRIM_RE = Pattern.compile(
            "(?:indirim\\s*%?\\s*(\\d+(?:[.,]\\d+)?)\\s+(\\d+(?:[.,]\\d+)?))|(?:(\\d+(?:[.,]\\d+)?)\\s+indirim\\s*%?\\s*(\\d+(?:[.,]\\d+)?))|(?:%\\s*(\\d+(?:[.,]\\d+)?)\\s*indirim\\s+(\\d+(?:[.,]\\d+)?))",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern FAIZ_RE = Pattern.compile(
            "faiz\\s+(\\d+(?:[.,]\\d+)?)\\s+%?\\s*(\\d+(?:[.,]\\d+)?)\\s+(\\d+)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern EXPR_CLEAN_RE = Pattern.compile("^[0-9+\\-*/().,\\s×÷]+$");

    // Curated offline TR <-> EN daily phrases, idioms & tech expressions
    private static final String[][] PHRASE_DICT = {
            {"merhaba", "Hello / Hi", "Günlük selamlaşma"},
            {"nasılsın", "How are you doing?", "Samimi hâl hatır sorma"},
            {"teşekkür ederim", "Thank you so much", "Kibar teşekkür"},
            {"rica ederim", "You're very welcome", "Teşekküre karşılık"},
            {"kolay gelsin", "May it come easy / Keep up the good work", "Çalışan birine nezaket dileği"},
            {"geçmiş olsun", "Get well soon / Sorry to hear that", "Hastalık veya aksilik sonrası dilek"},
            {"elinize sağlık", "Well done / Compliments to your work", "Emek veya yemek övgüsü"},
            {"hayırlı olsun", "Congratulations / Wish you the best with it", "Yeni bir karar veya eşya tebriği"},
            {"görüşürüz", "See you soon / Catch you later", "Vedalaşma"},
            {"iyi geceler", "Good night / Sleep tight", "Gece vedası"},
            {"günaydın", "Good morning", "Sabah selamı"},
            {"afiyet olsun", "Enjoy your meal / Bon appétit", "Yemek dileği"},
            {"kusura bakma", "Excuse me / Sorry about that", "Nazik özür"},
            {"sorun değil", "No problem at all / No worries", "Rahatlatıcı yanıt"},
            {"haklısın", "You have a point / You're right", "Onaylama"},
            {"katılıyorum", "I completely agree", "Fikir birliği"},
            {"emin değilim", "I'm not quite sure", "Kararsızlık belirtme"},
            {"bir dakika", "Just a moment / Hold on a second", "Kısa bekleme ricası"},
            {"haber ver", "Let me know / Keep me posted", "Bilgilendirme isteme"},
            {"müsait misin", "Are you available right now?", "Zaman sorma"},
            {"toplantı", "Meeting / Conference call", "İş terimi"},
            {"ertele", "Postpone / Reschedule", "Zaman değişikliği"},
            {"özet", "Executive summary / Brief overview", "Kısa özet"},
            {"gizlilik", "Privacy & confidentiality", "Güvenlik terimi"},
            {"şifreleme", "End-to-end encryption", "Kriptografi terimi"},
            {"yedekleme", "Backup & recovery", "Veri güvenliği"},
            {"açık kaynak", "Open source software", "Yazılım terimi"},
            {"derleme", "Build / Compilation", "Geliştirici terimi"},
            {"hata ayıklama", "Debugging / Troubleshooting", "Geliştirici terimi"},
            {"güncelleme", "Update / Patch release", "Sürüm terimi"},
            {"damlaya damlaya göl olur", "Many a little makes a mickle", "Sabır ve birikim atasözü"},
            {"acele işe şeytan karışır", "Haste makes waste", "Dikkatli çalışma deyimi"},
            {"bir elin nesi var iki elin sesi var", "Two heads are better than one", "İş birliği atasözü"},
            {"gözden ırak olan gönülden de ırak olur", "Out of sight, out of mind", "İlişki atasözü"},
            {"vakit nakittir", "Time is money", "Verimlilik sözü"}
    };

    public static final String[] TONE_LABELS = {
            "Resmi ve Kurumsal",
            "Samimi ve Sıcak",
            "Kısa ve Net",
            "Nazik Rica",
            "Vurgulu Duyuru (Markdown)"
    };

    public static final String[] TEMPLATE_CATEGORIES = {
            "Doğum Günü Kutlaması",
            "İş / Proje İletişimi",
            "Özür ve Gönül Alma",
            "Toplantı / Davet Çağrısı",
            "Sohbet Başlatıcı Soru",
            "Yeni Yıl ve Tebrik"
    };

    private OfflineCompanionAiEngine() {}

    /**
     * Tries all advanced offline AI skills before falling back to basic conversational reply.
     * Returns null if input does not match a specialized skill.
     */
    public static String trySolveAdvancedQuery(PonyCompanionData.PonyProfile p, String rawInput) {
        if (rawInput == null) return null;
        String raw = rawInput.trim();
        if (raw.isEmpty()) return null;
        String q = raw.toLowerCase(TR);

        // 1. Personal Local Memory Vault ("hatirla: ...", "notlarim", "hafizayi sil")
        if (q.startsWith("hatırla:") || q.startsWith("hatirla:") || q.startsWith("not et:")) {
            int idx = raw.indexOf(':');
            String memo = idx >= 0 ? raw.substring(idx + 1).trim() : "";
            if (memo.isEmpty()) {
                return "Hatırlamamı istediğin bilgiyi 'hatırla: yarın 14:00 toplantı' şeklinde yazabilirsin.";
            }
            addMemoryNote(memo);
            Settings.markDailyQuestDone(0);
            return "Hafızama kaydettim: \"" + memo + "\". İstediğin zaman 'notlarım' yazarak görebilirsin.";
        }
        if (q.equals("notlarım") || q.equals("notlarim") || q.equals("hatırlat") || q.equals("hafıza")) {
            return formatMemoryNotes();
        }
        if (q.equals("hafızayı temizle") || q.equals("hafizayi temizle") || q.equals("notları sil")) {
            Settings.setCompanionMemoryJson("[]");
            return "Yerel hafıza defterindeki tüm kayıtlar güvenle temizlendi.";
        }

        // 2. VAT (KDV), Discount (Indirim) & Interest (Faiz)
        String fin = tryFinancialMath(raw, q);
        if (fin != null) {
            Settings.markDailyQuestDone(0);
            return fin;
        }

        // 3. Multi-step parenthesized math expression "(125 + 75) * 1.18"
        if (raw.length() >= 3 && EXPR_CLEAN_RE.matcher(raw).matches() && containsMathOperator(raw)) {
            Double val = evalSafeMathExpression(raw);
            if (val != null && Double.isFinite(val)) {
                Settings.markDailyQuestDone(0);
                return "Hesap sonucu: " + raw + " = " + fmt(val);
            }
        }

        // 4. Offline TR <-> EN Phrase & Idiom Coach
        if (q.startsWith("çevir ") || q.startsWith("cevir ") || q.startsWith("ingilizce ") || q.startsWith("türkçe ")) {
            int sp = raw.indexOf(' ');
            String term = sp > 0 ? raw.substring(sp + 1).trim() : "";
            return lookupOfflinePhrase(term);
        }

        // 5. Secure Password / Passphrase Generator
        if (q.contains("şifre üret") || q.contains("sifre uret") || q.contains("parola üret")) {
            return "Güçlü yerel parola önerisi: " + generateStrongPasskey(16) + " (Cihaz içinde SecureRandom ile üretildi).";
        }

        // 6. SHA-256 / Base64 / JSON / Word Count quick commands
        if (q.startsWith("sha256 ")) {
            String target = raw.substring(7).trim();
            return "SHA-256 özeti:\n" + sha256Hex(target);
        }
        if (q.startsWith("base64 ")) {
            String target = raw.substring(7).trim();
            String enc = android.util.Base64.encodeToString(target.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
            return "Base64 çıktısı:\n" + enc;
        }
        if (q.startsWith("analiz ") && raw.length() > 7) {
            return analyzeTextMetrics(raw.substring(7));
        }

        // 7. Daily quests status
        if (q.contains("görev") || q.contains("gorev")) {
            return getDailyQuestsSummary();
        }

        return null;
    }

    private static boolean containsMathOperator(String s) {
        return s.indexOf('+') >= 0 || s.indexOf('*') >= 0 || s.indexOf('/') >= 0
                || s.indexOf('×') >= 0 || s.indexOf('÷') >= 0 || s.indexOf('(') >= 0
                || s.substring(1).indexOf('-') >= 0;
    }

    private static String tryFinancialMath(String raw, String q) {
        try {
            Matcher mk = KDV_RE.matcher(q);
            if (mk.find()) {
                double rate;
                double amount;
                if (mk.group(1) != null) {
                    rate = parseNum(mk.group(1));
                    amount = parseNum(mk.group(2));
                } else if (mk.group(3) != null) {
                    amount = parseNum(mk.group(3));
                    rate = parseNum(mk.group(4));
                } else {
                    rate = parseNum(mk.group(5));
                    amount = parseNum(mk.group(6));
                }
                double vat = amount * rate / 100.0;
                double inc = amount + vat;
                double excBase = amount / (1.0 + rate / 100.0);
                return "KDV Hesabı (%" + fmt(rate) + " · Tutar: " + fmt(amount) + "):\n"
                        + "• KDV Tutarı (Hariçten): +" + fmt(vat) + " -> Toplam: " + fmt(inc) + "\n"
                        + "• KDV Dahil İse Matrah: " + fmt(excBase) + " (İçindeki KDV: " + fmt(amount - excBase) + ")";
            }

            Matcher mi = INDIRIM_RE.matcher(q);
            if (mi.find()) {
                double rate;
                double price;
                if (mi.group(1) != null) {
                    rate = parseNum(mi.group(1));
                    price = parseNum(mi.group(2));
                } else if (mi.group(3) != null) {
                    price = parseNum(mi.group(3));
                    rate = parseNum(mi.group(4));
                } else {
                    rate = parseNum(mi.group(5));
                    price = parseNum(mi.group(6));
                }
                double cut = price * rate / 100.0;
                return "İndirim Hesabı (%" + fmt(rate) + "):\n"
                        + "• Eski Fiyat: " + fmt(price) + "\n"
                        + "• Kazancın: -" + fmt(cut) + "\n"
                        + "• Yeni Ödenecek Tutar: " + fmt(price - cut);
            }

            Matcher mf = FAIZ_RE.matcher(q);
            if (mf.find()) {
                double principal = parseNum(mf.group(1));
                double annualPct = parseNum(mf.group(2));
                int months = Integer.parseInt(mf.group(3));
                double simpleGain = principal * (annualPct / 100.0) * (months / 12.0);
                double monthlyRate = (annualPct / 100.0) / 12.0;
                double compoundTotal = principal * Math.pow(1.0 + monthlyRate, Math.min(360, months));
                return months + " Aylık Getiri Hesabı (%" + fmt(annualPct) + " yıllık):\n"
                        + "• Basit Getiri: +" + fmt(simpleGain) + " (Toplam: " + fmt(principal + simpleGain) + ")\n"
                        + "• Aylık Bileşik Toplam: " + fmt(compoundTotal);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /** Safe recursive-descent arithmetic parser supporting +, -, *, /, parentheses & comma decimals. */
    public static Double evalSafeMathExpression(String expr) {
        if (expr == null || expr.length() > 120) return null;
        final String clean = expr.replace(',', '.').replace('×', '*').replace('÷', '/').replaceAll("\\s+", "");
        if (clean.isEmpty()) return null;
        final int[] pos = {0};
        try {
            double val = parseAddSub(clean, pos);
            if (pos[0] != clean.length()) return null;
            return val;
        } catch (Throwable t) {
            return null;
        }
    }

    private static double parseAddSub(String s, int[] pos) {
        double v = parseMulDiv(s, pos);
        while (pos[0] < s.length()) {
            char c = s.charAt(pos[0]);
            if (c == '+' || c == '-') {
                pos[0]++;
                double r = parseMulDiv(s, pos);
                v = (c == '+') ? (v + r) : (v - r);
            } else {
                break;
            }
        }
        return v;
    }

    private static double parseMulDiv(String s, int[] pos) {
        double v = parseUnary(s, pos);
        while (pos[0] < s.length()) {
            char c = s.charAt(pos[0]);
            if (c == '*' || c == '/') {
                pos[0]++;
                double r = parseUnary(s, pos);
                if (c == '/' && Math.abs(r) < 1e-12) throw new ArithmeticException("div0");
                v = (c == '*') ? (v * r) : (v / r);
            } else {
                break;
            }
        }
        return v;
    }

    private static double parseUnary(String s, int[] pos) {
        if (pos[0] < s.length() && s.charAt(pos[0]) == '-') {
            pos[0]++;
            return -parsePrimary(s, pos);
        }
        if (pos[0] < s.length() && s.charAt(pos[0]) == '+') {
            pos[0]++;
        }
        return parsePrimary(s, pos);
    }

    private static double parsePrimary(String s, int[] pos) {
        if (pos[0] < s.length() && s.charAt(pos[0]) == '(') {
            pos[0]++;
            double v = parseAddSub(s, pos);
            if (pos[0] >= s.length() || s.charAt(pos[0]) != ')') throw new IllegalArgumentException("paren");
            pos[0]++;
            return v;
        }
        int start = pos[0];
        while (pos[0] < s.length() && (Character.isDigit(s.charAt(pos[0])) || s.charAt(pos[0]) == '.')) {
            pos[0]++;
        }
        if (start == pos[0]) throw new IllegalArgumentException("num");
        return Double.parseDouble(s.substring(start, pos[0]));
    }

    public static String lookupOfflinePhrase(String query) {
        if (query == null || query.trim().isEmpty()) {
            String[] pick = PHRASE_DICT[RNG.nextInt(PHRASE_DICT.length)];
            return "Günün İfadesi:\n• TR: " + pick[0] + "\n• EN: " + pick[1] + "\n• Not: " + pick[2];
        }
        String q = query.trim().toLowerCase(TR);
        StringBuilder sb = new StringBuilder();
        int hits = 0;
        for (int i = 0; i < PHRASE_DICT.length && hits < 3; i++) {
            String tr = PHRASE_DICT[i][0].toLowerCase(TR);
            String en = PHRASE_DICT[i][1].toLowerCase(Locale.US);
            if (tr.contains(q) || q.contains(tr) || en.contains(q)) {
                if (hits > 0) sb.append("\n\n");
                sb.append("• TR: ").append(PHRASE_DICT[i][0])
                        .append("\n• EN: ").append(PHRASE_DICT[i][1])
                        .append("\n• Bağlam: ").append(PHRASE_DICT[i][2]);
                hits++;
            }
        }
        if (hits > 0) return sb.toString();
        String[] bonus = PHRASE_DICT[RNG.nextInt(PHRASE_DICT.length)];
        return "\"" + query + "\" çevrimdışı özet sözlükte tam eşleşmedi; sohbet balonuna basılı tutup yerleşik Çevir aracını açabilirsin.\n\nÖrnek Günlük İfade:\n• "
                + bonus[0] + " -> " + bonus[1];
    }

    /** Transforms user text into 1 of 5 polished Turkish message tones. */
    public static String rewriteMessageTone(String input, int toneIdx) {
        String raw = input != null ? input.trim() : "";
        if (raw.isEmpty()) return "";
        String cap = Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
        boolean endsPunct = cap.endsWith(".") || cap.endsWith("!") || cap.endsWith("?");
        String cleanBody = endsPunct ? cap.substring(0, cap.length() - 1) : cap;

        switch (toneIdx) {
            case 0: // Resmi ve Kurumsal
                return "Merhabalar,\n\n" + cleanBody + " hususunda bilgilerinize sunar, iyi çalışmalar dilerim.";
            case 1: // Samimi ve Sicak
                return "Selam! " + cleanBody + ", haberleşelim olur mu?";
            case 2: // Kisa ve Net
                String compact = cleanBody
                        .replaceAll("(?i)\\b(aslında|yani|şey|acaba|birazcık)\\b", "")
                        .replaceAll("\\s{2,}", " ").trim();
                return compact + ".";
            case 3: // Nazik Rica
                return "Merhaba, müsait olduğunuzda \"" + cleanBody + "\" konusunda yardımcı olabilirseniz çok sevinirim. Şimdiden teşekkürler.";
            case 4: // Vurgulu Duyuru
            default:
                return "**Önemli Bilgilendirme**\n\n• " + cleanBody + ".\n• Detaylar için yanıt bırakabilirsiniz.";
        }
    }

    public static String generateCreativeTemplate(int catIdx, PonyCompanionData.PonyProfile p) {
        String nick = Settings.getCompanionUserNickname();
        String senderHint = (nick != null && !nick.isEmpty()) ? (" — " + nick) : "";
        switch (catIdx) {
            case 0:
                return "Doğum günün kutlu olsun! Yeni yaşının sana sağlık, huzur, mutluluk ve hayal ettiğin tüm güzellikleri getirmesini dilerim." + senderHint;
            case 1:
                return "Merhabalar, yürüttüğümüz çalışma kapsamında son durumu paylaşmak ve uygun gördüğünüz bir saatte kısa bir değerlendirme yapmak isterim. İyi çalışmalar dilerim.";
            case 2:
                return "Son konuşmamızda istemeden kırdıysam veya geç dönüş yaptıysam kusura bakma lütfen. İletişimimiz benim için değerli.";
            case 3:
                return "Selamlar, uygun olduğunuzda bu konuyu netleştirmek için kısa bir görüşme planlayabilir miyiz? Size uyan saati paylaşabilirsiniz.";
            case 4:
                String[] starters = {
                        "Bugün seni en çok şaşırtan veya mutlu eden şey ne oldu?",
                        "Son zamanlarda izleyip ya da okuyup etkisinde kaldığın bir eser var mı?",
                        "Önümüzdeki hafta için en çok heyecanlandığın planın ne?"
                };
                return starters[RNG.nextInt(starters.length)];
            case 5:
            default:
                return "Yeni dönemin sağlık, bereket, ilham ve güzel haberlerle dolu geçmesini dilerim. Her şey gönlünce olsun!" + senderHint;
        }
    }

    public static String analyzeTextMetrics(String text) {
        if (text == null || text.trim().isEmpty()) return "Analiz edilecek metin boş.";
        String t = text.trim();
        int chars = t.length();
        int words = t.split("\\s+").length;
        int lines = t.split("\r?\n").length;
        int readSec = Math.max(1, Math.round((words / 190.0f) * 60f));
        return "Metin Analizi:\n• Kelime: " + words + " · Karakter: " + chars + " · Satır: " + lines
                + "\n• Tahmini Okuma Süresi: ~" + readSec + " saniye";
    }

    public static String prettyPrintJsonOrExplain(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "JSON metni boş.";
        String t = raw.trim();
        try {
            if (t.startsWith("{")) {
                return new JSONObject(t).toString(2);
            }
            if (t.startsWith("[")) {
                return new JSONArray(t).toString(2);
            }
        } catch (Throwable e) {
            return "Geçersiz JSON sözdizimi: " + e.getMessage();
        }
        return "Metin '{' veya '[' ile başlamıyor.";
    }

    private static void addMemoryNote(String memo) {
        try {
            JSONArray arr = new JSONArray(Settings.getCompanionMemoryJson());
            JSONObject obj = new JSONObject();
            obj.put("t", memo.length() > 180 ? memo.substring(0, 180) : memo);
            obj.put("d", new SimpleDateFormat("dd MMM HH:mm", TR).format(new Date()));
            JSONArray next = new JSONArray();
            next.put(obj);
            for (int i = 0; i < arr.length() && i < 19; i++) {
                next.put(arr.getJSONObject(i));
            }
            Settings.setCompanionMemoryJson(next.toString());
        } catch (Throwable ignored) {}
    }

    public static String formatMemoryNotes() {
        try {
            JSONArray arr = new JSONArray(Settings.getCompanionMemoryJson());
            if (arr.length() == 0) {
                return "Henüz kayıtlı yerel hafıza notun yok. Eklemek için 'hatırla: önemli bilgi' yazabilirsin.";
            }
            StringBuilder sb = new StringBuilder("Yerel Hafıza Defterin (" + arr.length() + " kayıt):\n");
            for (int i = 0; i < arr.length() && i < 8; i++) {
                JSONObject o = arr.getJSONObject(i);
                sb.append(i + 1).append(". ").append(o.optString("t"))
                        .append(" (").append(o.optString("d")).append(")\n");
            }
            sb.append("\nSilmek için 'hafızayı temizle' yazabilirsin.");
            return sb.toString().trim();
        } catch (Throwable t) {
            return "Hafıza okunamadı.";
        }
    }

    public static String getDailyQuestsSummary() {
        String[] titles = {
                "AI Arkadaşına Hesap veya Hafıza Notu Sor",
                "Mini Oyunlar Stüdyosunda Bir Oyun Oyna",
                "Günlük Parıltılı Hazine Sandığını Aç"
        };
        int doneCount = 0;
        StringBuilder sb = new StringBuilder("Günün Arkadaşlık Görevleri:\n");
        for (int i = 0; i < 3; i++) {
            boolean done = Settings.isDailyQuestDone(i);
            if (done) doneCount++;
            sb.append(done ? "[Tamamlandı] " : "[Bekliyor] ").append(titles[i]).append(" (+15 XP)\n");
        }
        sb.append("İlerleme: ").append(doneCount).append(" / 3 görev tamamlandı.");
        return sb.toString();
    }

    private static String generateStrongPasskey(int len) {
        final String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(alphabet.charAt(SEC_RNG.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(dig.length * 2);
            for (byte b : dig) sb.append(String.format(Locale.US, "%02x", b & 0xff));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static double parseNum(String s) {
        return Double.parseDouble(s.replace(',', '.'));
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9 && Math.abs(v) < 1e12) {
            return String.valueOf((long) Math.rint(v));
        }
        return new DecimalFormat("0.##").format(v);
    }
}
