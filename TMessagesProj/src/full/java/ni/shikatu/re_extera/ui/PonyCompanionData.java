package ni.shikatu.re_extera.ui;

import android.graphics.Color;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ni.shikatu.re_extera.settings.Settings;

/**
 * 6 original procedural pony companions inspired by classic friendship archetypes.
 * Each character has its own silhouette (alicorn / pegasus / unicorn / earth pony),
 * personality voice, friendship level (1..10), and private on-device AI helper role.
 * Zero raw Unicode emojis and zero network/data transmission.
 */
public final class PonyCompanionData {
    public static final int PONY_TWILIGHT = 0; // Bilge Yildiz (Alicorn - Akademisyen & AI Asistan)
    public static final int PONY_RAINBOW = 1;  // Gokkusagi Ruzgari (Pegasus - Hiz & Spor Kocu)
    public static final int PONY_PINKIE = 2;   // Nese Balonu (Earth Pony - Parti & Moral Dostu)
    public static final int PONY_APPLEJACK = 3;// Gunes Hasadi (Earth Pony - Guven & Duzen Yardimcisi)
    public static final int PONY_FLUTTERSHY = 4;// Orman Melodisi (Pegasus - Sakinlik & Gizlilik Rehberi)
    public static final int PONY_RARITY = 5;   // Safir Elmas (Unicorn - Stil & Tema Ustasi)
    public static final int PONY_COUNT = 6;

    public static final class PonyProfile {
        public final int id;
        public final String name;
        public final String title;
        public final String species;
        public final String roleSummary;
        public final boolean hasHorn;
        public final boolean hasWings;
        public final boolean hasHat;
        public final boolean isCurlyMane;
        public final boolean isLongMane;
        public final int coatColor;
        public final int coatShade;
        public final int maneColor;
        public final int maneAccent;
        public final int eyeColor;
        public final int emblemColor;
        public final String[] actionLabels;
        public final String[] idleLines;
        public final String[] snowLines;
        public final String[] scrollLines;
        public final String[] musicLines;

        PonyProfile(
                int id, String name, String title, String species, String roleSummary,
                boolean hasHorn, boolean hasWings, boolean hasHat,
                boolean isCurlyMane, boolean isLongMane,
                int coatColor, int coatShade, int maneColor, int maneAccent,
                int eyeColor, int emblemColor,
                String[] actionLabels, String[] idleLines,
                String[] snowLines, String[] scrollLines, String[] musicLines
        ) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.species = species;
            this.roleSummary = roleSummary;
            this.hasHorn = hasHorn;
            this.hasWings = hasWings;
            this.hasHat = hasHat;
            this.isCurlyMane = isCurlyMane;
            this.isLongMane = isLongMane;
            this.coatColor = coatColor;
            this.coatShade = coatShade;
            this.maneColor = maneColor;
            this.maneAccent = maneAccent;
            this.eyeColor = eyeColor;
            this.emblemColor = emblemColor;
            this.actionLabels = actionLabels;
            this.idleLines = idleLines;
            this.snowLines = snowLines;
            this.scrollLines = scrollLines;
            this.musicLines = musicLines;
        }
    }

    private static final Random RNG = new Random();
    private static final Pattern PCT_FIRST_RE = Pattern.compile("%\\s*(\\d+(?:[.,]\\d+)?)\\s+(?:of\\s+)?(\\d+(?:[.,]\\d+)?)");
    private static final Pattern PCT_SECOND_RE = Pattern.compile("(\\d+(?:[.,]\\d+)?)(?:['’a-zçğıöşü]+)?\\s*%\\s*(\\d+(?:[.,]\\d+)?)");
    private static final Pattern BINARY_MATH_RE = Pattern.compile("^\\s*(-?\\d+(?:[.,]\\d+)?)\\s*([+\\-*/x×÷])\\s*(-?\\d+(?:[.,]\\d+)?)\\s*$");
    private static final Pattern UNIT_CONV_RE = Pattern.compile("^\\s*(-?\\d+(?:[.,]\\d+)?)\\s*(km|mil|cm|inch|in|m|ft|c|f|kg|lb)\\b", Pattern.CASE_INSENSITIVE);

    private static final PonyProfile[] PROFILES = new PonyProfile[]{
            new PonyProfile(
                    PONY_TWILIGHT,
                    "Bilge Yıldız",
                    "Büyü ve Bilgi Asistanı",
                    "Alicorn (Boynuz + Kanat)",
                    "Sohbet istatistikleri, hızlı çeviri, yer imleri ve not alma konusunda düzenli bilgi arkadaşın.",
                    true, true, false, false, false,
                    Color.rgb(209, 174, 232), Color.rgb(166, 126, 198),
                    Color.rgb(42, 46, 112), Color.rgb(228, 72, 152),
                    Color.rgb(92, 54, 152), Color.rgb(224, 72, 158),
                    new String[]{
                            "Sohbet İstatistiklerini Aç",
                            "Özel Sohbet Notu Al",
                            "Kayıtlı Yer İmlerini Aç",
                            "Canlı Sohbet Özeti"
                    },
                    new String[]{
                            "Bir not almak ister misin?",
                            "Her şey düzenli ve hazır.",
                            "Bilgi paylaşıldıkça güzelleşir.",
                            "İstersen sohbeti özetleyelim."
                    },
                    new String[]{
                            "Bu kar kristalleri çok simetrik.",
                            "Kar kalınlaşıyor, sihirle izleyelim.",
                            "Parmağınla karı küreyebilirsin."
                    },
                    new String[]{
                            "Hızlı tarama yapıyorsun, takip ediyorum.",
                            "Önemli bir şey görürsen yer imine ekle."
                    },
                    new String[]{
                            "Müzik odaklanmak için harika.",
                            "Ritme eşlik ediyorum."
                    }
            ),
            new PonyProfile(
                    PONY_RAINBOW,
                    "Gökkuşağı Rüzgârı",
                    "Hız ve Enerji Koçu",
                    "Pegasus (Kanatlı)",
                    "Hızlı gezinme, ilk mesaja veya tarihe atlama ve bağlantı hız testlerinde enerjik uçuş ortağın.",
                    false, true, false, false, false,
                    Color.rgb(152, 212, 246), Color.rgb(104, 172, 222),
                    Color.rgb(232, 68, 78), Color.rgb(252, 206, 54),
                    Color.rgb(198, 42, 92), Color.rgb(52, 186, 242),
                    new String[]{
                            "İlk Mesaja Hızla Uç",
                            "Tarihe Hızlı Atla",
                            "DC Gecikme / Hız Testi",
                            "Anlık Gökkuşağı Rüzgârı"
                    },
                    new String[]{
                            "Bugün yüzde yirmi daha hızlıyız.",
                            "Hazırsan göklere çıkalım.",
                            "Yavaşlamak yok, tempo yüksek.",
                            "Dokun da bir tur uçayım."
                    },
                    new String[]{
                            "Kanatlarımla karı savurabilirim.",
                            "Brr, bu fırtına tam bana göre.",
                            "Kardan adama yetişebilir miyim?"
                    },
                    new String[]{
                            "İşte bu hız! Harika kaydırıyorsun.",
                            "Rüzgârı hissettim, hızlanıyoruz."
                    },
                    new String[]{
                            "Bu şarkı tam koşu temposunda.",
                            "Kanatlarım ritim tutuyor."
                    }
            ),
            new PonyProfile(
                    PONY_PINKIE,
                    "Neşe Balonu",
                    "Parti ve Moral Dostu",
                    "Yeryüzü Midillisi",
                    "Hızlı cevap şablonları, eğlenceli sohbet açıcılar ve konfeti/kar pufu patlamalarıyla neşe kaynağın.",
                    false, false, false, true, false,
                    Color.rgb(252, 182, 214), Color.rgb(228, 134, 178),
                    Color.rgb(234, 62, 146), Color.rgb(255, 118, 182),
                    Color.rgb(42, 162, 214), Color.rgb(252, 198, 54),
                    new String[]{
                            "Hızlı Cevap Şablonları",
                            "Konfeti ve Kar Patlat",
                            "Günün Moral Cümlesi",
                            "Sohbet Başlatıcı Fikir"
                    },
                    new String[]{
                            "Selam! Bugün harika olacak.",
                            "Sürpriz bir konfeti ister misin?",
                            "Gülümsemek en güzel mesajdır.",
                            "Bir şaka anlatmamı ister misin?"
                    },
                    new String[]{
                            "Yaşasın kar! Kartopu savaşı.",
                            "Karı küreyip dev bir tepe yapalım.",
                            "Kardan adam çok tatlı."
                    },
                    new String[]{
                            "Zıp zıp! Aşağı yukarı kaydırıyoruz.",
                            "Çok hızlı gidiyoruz, yaşasın."
                    },
                    new String[]{
                            "Parti zamanı! Zıplamaya başladım.",
                            "Bu ritim harika!"
                    }
            ),
            new PonyProfile(
                    PONY_APPLEJACK,
                    "Güneş Hasadı",
                    "Güven ve Düzen Yardımcısı",
                    "Yeryüzü Midillisi (Şapkalı)",
                    "Okunmamış sohbetleri toparlama, kanal temizliği, yedekleme ve güvenlik özetinde sağlam sağ kolun.",
                    false, false, true, false, false,
                    Color.rgb(248, 188, 98), Color.rgb(214, 146, 58),
                    Color.rgb(248, 224, 108), Color.rgb(222, 186, 62),
                    Color.rgb(72, 164, 72), Color.rgb(214, 58, 58),
                    new String[]{
                            "Okunmamış Merkezini Aç",
                            "Sohbet ve Kanal Temizliği",
                            "Yedekleme ve Sistem",
                            "Karı Küremeye Yardım Et"
                    },
                    new String[]{
                            "İşleri sırayla ve sağlam hallederiz.",
                            "Sohbetlerini düzenli tutalım.",
                            "Bir şeye ihtiyacın olursa buradayım.",
                            "Yedek almayı unutma, tedbir iyidir."
                    },
                    new String[]{
                            "Hadi bu karı güzelce küreyelim.",
                            "Şapkama bile kar konmuş.",
                            "Emek olmadan kar yolu açılmaz."
                    },
                    new String[]{
                            "Sakince bak, kaçırdığın mesaj kalmasın.",
                            "Okunmamışları toparlayalım mı?"
                    },
                    new String[]{
                            "Çalışırken müzik iyi gidiyor.",
                            "Güzel bir tempo."
                    }
            ),
            new PonyProfile(
                    PONY_FLUTTERSHY,
                    "Orman Melodisi",
                    "Sakinlik ve Gizlilik Rehberi",
                    "Pegasus (Kelebekli)",
                    "Hayalet modu, odak/uyku zamanlayıcısı, gizlilik merkezi ve 4-4-4 sakinleştirici nefes rehberin.",
                    false, true, false, false, true,
                    Color.rgb(252, 242, 174), Color.rgb(226, 212, 128),
                    Color.rgb(244, 152, 194), Color.rgb(252, 196, 222),
                    Color.rgb(54, 148, 156), Color.rgb(236, 132, 182),
                    new String[]{
                            "Hayalet Modunu Aç / Kapat",
                            "Odak ve Uyku Zamanlayıcısı",
                            "Gizlilik Merkezini Aç",
                            "4-4-4 Nefes Rehberi"
                    },
                    new String[]{
                            "Rahatla, derin bir nefes al.",
                            "Sakin ve huzurlu bir sohbet olsun.",
                            "İstersen hayalet moduna geçebiliriz.",
                            "Kendine biraz mola ver lütfen."
                    },
                    new String[]{
                            "Kar çok sessiz ve yumuşak yağıyor.",
                            "Kelebekler üşümesin diye yanımda.",
                            "Usulca yağan karı izlemek çok iyi."
                    },
                    new String[]{
                            "Yavaşla istersen, acelemiz yok.",
                            "Gözlerini dinlendirmeyi unutma."
                    },
                    new String[]{
                            "Çok güzel ve yumuşak bir melodi.",
                            "Sessizce eşlik ediyorum."
                    }
            ),
            new PonyProfile(
                    PONY_RARITY,
                    "Safir Elmas",
                    "Stil ve Tema Ustası",
                    "Tekboynuz (Boynuzlu)",
                    "Tema paletleri, parçacık tasarımları, uygulama simgeleri ve zarif metin biçimlendirme danışmanın.",
                    true, false, false, false, true,
                    Color.rgb(244, 244, 250), Color.rgb(206, 210, 228),
                    Color.rgb(104, 72, 168), Color.rgb(154, 114, 218),
                    Color.rgb(56, 128, 206), Color.rgb(66, 178, 236),
                    new String[]{
                            "Tema ve Parçacık Stüdyosu",
                            "Uygulama İkon Koleksiyonu",
                            "Şık Metin Biçimlendir",
                            "Günün Stil Önerisi"
                    },
                    new String[]{
                            "Bu tema gerçekten çok zarif.",
                            "Detaylar her zaman fark yaratır.",
                            "İkon koleksiyonuna baktın mı?",
                            "Harika bir renk uyumu yakalamışsın."
                    },
                    new String[]{
                            "Kar taneleri elmas gibi parlıyor.",
                            "Yeleme biraz kar değdi ama şık durdu.",
                            "Kış teması tam bir sanat eseri."
                    },
                    new String[]{
                            "Akıcı kaydırma harika görünüyor.",
                            "Temanın kontrastı oldukça dengeli."
                    },
                    new String[]{
                            "Bu ezgi oldukça sofistike.",
                            "Ruhumuza zarafet kattı."
                    }
            )
    };

    private PonyCompanionData() {}

    public static PonyProfile getProfile(int id) {
        if (id < 0 || id >= PROFILES.length) {
            return PROFILES[0];
        }
        return PROFILES[id];
    }

    public static PonyProfile[] getAllProfiles() {
        return PROFILES;
    }

    public static int getBondLevel(int id) {
        int xp = Settings.getPonyBondXp(id);
        return Math.min(10, 1 + (xp / 45));
    }

    public static int getBondProgressInLevel(int id) {
        int xp = Settings.getPonyBondXp(id);
        if (xp >= 405) return 100;
        return ((xp % 45) * 100) / 45;
    }

    public static String[] getQuickPrompts(int id) {
        switch (id) {
            case PONY_RAINBOW:
                return new String[]{"%25 indirim 800", "10 km mil", "görevler"};
            case PONY_PINKIE:
                return new String[]{"yazı tura", "şifre üret", "Şaka anlat"};
            case PONY_APPLEJACK:
                return new String[]{"%20 kdv 1500", "notlarım", "Ayın sonu?"};
            case PONY_FLUTTERSHY:
                return new String[]{"çevir kolay gelsin", "Yorgunum", "görevler"};
            case PONY_RARITY:
                return new String[]{"%30 indirim 1250", "Tema önerisi", "20 c f"};
            default:
                return new String[]{"(120+80)*1.2", "%20 kdv 1500", "çevir merhaba"};
        }
    }

    public static String getBondPerkStatus(int id) {
        int lvl = getBondLevel(id);
        if (lvl >= 7) return "Usta Dost (Tüm özel diyaloglar açık)";
        if (lvl >= 4) return "Yakın Dost (Özel selam ve ipuçları açık)";
        if (lvl >= 2) return "İyi Arkadaş (Ek sohbet tepkileri açık)";
        return "Yeni Tanıştınız (Sohbet ederek seviye atla)";
    }

    public static String pickContextualLine(PonyProfile p, String context) {
        if (p == null) return "";
        String nick = Settings.getCompanionUserNickname();
        String greetNick = (nick != null && !nick.isEmpty()) ? (" " + nick) : "";
        int lvl = getBondLevel(p.id);
        if ("idle".equals(context) && lvl >= 4 && RNG.nextInt(3) == 0) {
            return lvl >= 7
                    ? ("Seninle vakit geçirmek en sevdiğim şey" + greetNick + "!")
                    : ("Seviye " + lvl + " dost olduk" + greetNick + ", hep buradayım.");
        }
        if ("incoming_msg".equals(context)) {
            switch (p.id) {
                case PONY_RAINBOW: return "Yeni mesaj uçarak geldi!";
                case PONY_PINKIE: return "Bip bip! Yeni bir mesajın var!";
                case PONY_APPLEJACK: return "Yeni mesaj düştü, bakalım neymiş.";
                case PONY_FLUTTERSHY: return "Birisi sana yazdı...";
                case PONY_RARITY: return "Zarif bir bildirim ulaştı.";
                default: return "Yeni bir mesaj geldi, okumaya hazırım.";
            }
        }
        if ("outgoing_msg".equals(context)) {
            switch (p.id) {
                case PONY_RAINBOW: return "Mesaj ışık hızında iletildi!";
                case PONY_PINKIE: return "Harika yazdın!";
                case PONY_APPLEJACK: return "Net ve sağlam bir mesaj oldu.";
                case PONY_FLUTTERSHY: return "Nazik mesajın gönderildi.";
                case PONY_RARITY: return "Çok şık bir ifade oldu.";
                default: return "Mesajın başarıyla gönderildi.";
            }
        }
        if ("deleted_msg".equals(context)) {
            return p.id == PONY_TWILIGHT
                    ? "Bir mesaj silindi! Neyse ki yerel arşiv koruyor."
                    : "Hey, az önce bir mesaj silindi!";
        }
        if ("shake".equals(context)) {
            switch (p.id) {
                case PONY_RAINBOW: return "Vay! Türbülansa girdik!";
                case PONY_PINKIE: return "Hahaha! Yine salla, çok eğlenceli!";
                case PONY_FLUTTERSHY: return "Ay! Biraz başım döndü...";
                default: return "Üstümdeki bütün yaprak ve karları silkeledim!";
            }
        }
        if ("charging".equals(context)) {
            return "Şarj takıldı! Enerjimiz doluyor" + greetNick + ".";
        }
        if ("low_battery".equals(context)) {
            return "Pil azalıyor, tasarruf adımlarına geçtim.";
        }
        if ("signature".equals(context)) {
            switch (p.id) {
                case PONY_RAINBOW: return "Sonik gökkuşağı dönüşü!";
                case PONY_PINKIE: return "Süper parti zıplaması!";
                case PONY_APPLEJACK: return "Tam güç temizlik koşusu!";
                case PONY_FLUTTERSHY: return "Sakin kelebek meltemi...";
                case PONY_RARITY: return "Safir elmas ışıltısı!";
                default: return "Yıldız büyüsü çemberi aktif!";
            }
        }
        if ("sakura".equals(context)) {
            return p.id == PONY_RARITY ? "Kiraz çiçekleri ekranına bahar zarafeti kattı." : "Kiraz çiçekleri ne güzel süzülüyor!";
        }
        if ("autumn".equals(context)) {
            return "Sonbahar yapraklarını parmağınla savurabilirsin.";
        }
        if ("rain".equals(context)) {
            return "Yağmur damlaları camdan süzülüyor, dokunup silebilirsin.";
        }
        if ("stars".equals(context)) {
            return "Kayan bir yıldız görürsen üstüne dokunup dilek tut!";
        }
        String[] pool = p.idleLines;
        if ("snow".equals(context)) pool = p.snowLines;
        else if ("scroll".equals(context)) pool = p.scrollLines;
        else if ("music".equals(context)) pool = p.musicLines;
        else if ("time".equals(context)) {
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (hour >= 6 && hour < 12) return "Günaydın" + greetNick + "! " + pool[0];
            if (hour >= 18 && hour < 22) return "İyi akşamlar" + greetNick + "! " + pool[0];
            if (hour >= 22 || hour < 6) return "İyi geceler" + greetNick + ", gözlerini dinlendir.";
        }
        return pool[RNG.nextInt(pool.length)];
    }

    /**
     * 2-turn authentic banter when two pony companions meet in Dual Pony Mode (CompanionMode == 4).
     */
    public static String[] pickDualPonyDialogue(int idA, int idB) {
        int lo = Math.min(idA, idB);
        int hi = Math.max(idA, idB);
        String lineLo;
        String lineHi;
        if (lo == PONY_TWILIGHT && hi == PONY_RAINBOW) {
            lineLo = "Hız kadar doğru plan da önemlidir!";
            lineHi = "Planı uçarken yaparız Bilge Yıldız!";
        } else if (lo == PONY_TWILIGHT && hi == PONY_PINKIE) {
            lineLo = "Bugünkü mesaj trafiği çok ilginç.";
            lineHi = "Bence bunu konfetiyle kutlamalıyız!";
        } else if (lo == PONY_TWILIGHT && hi == PONY_APPLEJACK) {
            lineLo = "Notları ve yedekleri kontrol ettim.";
            lineHi = "Harika iş ortak, her şey yerli yerinde.";
        } else if (lo == PONY_TWILIGHT && hi == PONY_FLUTTERSHY) {
            lineLo = "Sessiz odak modu çok verimli çalışıyor.";
            lineHi = "Evet... Huzurlu okumak çok dinlendirici.";
        } else if (lo == PONY_TWILIGHT && hi == PONY_RARITY) {
            lineLo = "Büyü kalkanlarımız bugün tam senkron.";
            lineHi = "Hem güvenli hem de göz kamaştırıcı!";
        } else if (lo == PONY_RAINBOW && hi == PONY_PINKIE) {
            lineLo = "En tepeye kim önce zıplayacak?";
            lineHi = "Ben zaten zıplamaya başladım bile!";
        } else if (lo == PONY_RAINBOW && hi == PONY_APPLEJACK) {
            lineLo = "Yine yarışa var mısın ortak?";
            lineHi = "Önce şu okunmamışları toparlayalım!";
        } else if (lo == PONY_RAINBOW && hi == PONY_FLUTTERSHY) {
            lineLo = "Hadi biraz daha yüksekten uçalım!";
            lineHi = "Yavaş uçarsak ben de gelirim...";
        } else if (lo == PONY_RAINBOW && hi == PONY_RARITY) {
            lineLo = "Gökkuşağı izim nasıl görünüyor?";
            lineHi = "Renk geçişlerin bugün oldukça çarpıcı!";
        } else if (lo == PONY_PINKIE && hi == PONY_APPLEJACK) {
            lineLo = "Mola zamanı! Biraz eğlenelim!";
            lineHi = "Haklısın, kısa bir mola iyi gelecek.";
        } else if (lo == PONY_PINKIE && hi == PONY_FLUTTERSHY) {
            lineLo = "Sana sessiz mini konfetiler getirdim!";
            lineHi = "Çok düşüncelisin, teşekkür ederim.";
        } else if (lo == PONY_PINKIE && hi == PONY_RARITY) {
            lineLo = "Parti dekorasyonu için elmas parıltısı lazım!";
            lineHi = "Zevkle! Hemen biraz ışıltı katıyorum.";
        } else if (lo == PONY_APPLEJACK && hi == PONY_FLUTTERSHY) {
            lineLo = "Bir şeye ihtiyacın olursa yanındayım.";
            lineHi = "Sen yanımdayken kendimi güvende hissediyorum.";
        } else if (lo == PONY_APPLEJACK && hi == PONY_RARITY) {
            lineLo = "Pratiklik her zaman önce gelir.";
            lineHi = "Biraz zarafet eklemenin zararı olmaz dostum!";
        } else {
            lineLo = "Kelebekler yeni temanı çok sevdi.";
            lineHi = "Ne kadar zarif! Doğal renkler her zaman ilham verir.";
        }
        return idA == lo ? new String[]{lineLo, lineHi} : new String[]{lineHi, lineLo};
    }

    /**
     * Private 100% on-device conversational AI reply engine tailored to each pony's role.
     * Supports greetings, time/date, simple Turkish Q&A, quick math, mood support & role advice.
     */
    public static String generateLocalReply(PonyProfile p, String userInput) {
        if (p == null) return "";
        String raw = userInput != null ? userInput.trim() : "";
        String q = raw.toLowerCase(Locale.forLanguageTag("tr"));

        if (q.isEmpty()) {
            return pickContextualLine(p, "idle");
        }
        String advAns = OfflineCompanionAiEngine.trySolveAdvancedQuery(p, raw);
        if (advAns != null) {
            return advAns;
        }
        String mathAns = tryEvalLocalMath(raw);
        if (mathAns != null) {
            return mathAns + " " + getRoleVoiceNote(p);
        }
        String cdAns = tryAnswerCountdown(q);
        if (cdAns != null) {
            return cdAns;
        }
        String unitAns = tryConvertUnits(q);
        if (unitAns != null) {
            return unitAns;
        }
        if (q.contains("yazı tura") || q.contains("yazi tura")) {
            return "Para havada döndü... Sonuç: " + (RNG.nextBoolean() ? "Yazı!" : "Tura!");
        }
        if (q.contains("zar at") || q.equals("zar")) {
            return "Zar atıldı! Gelen sayı: " + (1 + RNG.nextInt(6)) + ".";
        }
        if (q.contains("saat") || q.contains("zaman")) {
            return "Şu an saat " + new SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr")).format(new Date()) + ". " + getRoleVoiceNote(p);
        }
        if (q.contains("tarih") || q.contains("bugün") || q.contains("gun")) {
            return "Bugün " + new SimpleDateFormat("d MMMM EEEE", Locale.forLanguageTag("tr")).format(new Date()) + ". " + getRoleVoiceNote(p);
        }
        if (q.contains("selam") || q.contains("merhaba") || q.contains("günaydın") || q.contains("iyi akşam") || q.contains("hey")) {
            switch (p.id) {
                case PONY_RAINBOW: return "Selam! Bugün her zamankinden daha hızlı ve enerjik görünüyoruz. Nereden başlayalım?";
                case PONY_PINKIE: return "Merhabaaa! Seni gördüğüme çok sevindim. Hadi biraz neşe ve konfeti katalım!";
                case PONY_APPLEJACK: return "Selam dostum. Her şey yolunda mı? İşleri toparlamaya hazırım.";
                case PONY_FLUTTERSHY: return "Merhaba... İyi olduğuna sevindim. Sakin ve huzurlu bir sohbet olsun.";
                case PONY_RARITY: return "Hoş geldiniz! Bugün de ekranınız oldukça şık görünüyor. Stil konusunda nasıl yardımcı olabilirim?";
                default: return "Merhaba! Ben " + p.name + ". Araştırma, not veya düzen konusunda yanındayım.";
            }
        }
        if (q.contains("üzgün") || q.contains("yorgun") || q.contains("stres") || q.contains("kötü") || q.contains("bıktım")) {
            switch (p.id) {
                case PONY_FLUTTERSHY: return "Üzülme lütfen, biraz durup 4 saniye nefes al, 4 saniye tut, 4 saniye ver. Yanındayım.";
                case PONY_PINKIE: return "Hemen moral modu! Bazen küçük bir gülümseme ve bir bardak su her şeyi değiştirir. İstersen konfeti patlatayım.";
                case PONY_APPLEJACK: return "Biraz soluklanmak hakkın. Zor günler geçer; önemli olan sağlam durmak ve küçük adımlarla gitmek.";
                case PONY_RAINBOW: return "Hey, moralini yüksek tut! Kısa bir mola ver, omuzlarını gevşet ve sonra geri dön.";
                case PONY_RARITY: return "Kendine hak ettiğin değeri ver lütfen. Bugün kendine küçük bir iyilik yap.";
                default: return "Yorulduğunda mola vermek zekice bir karardır. İstersen odak zamanlayıcısını kapatıp dinlenebilirsin.";
            }
        }
        if (q.contains("kar") || q.contains("kardan")) {
            return "Ekrandaki kar taneleri zamanla mesajların ve karakterlerin üstüne konar. Parmağınla karı küreyebilir, kardan adama dokunup kartopu attırabilir veya karakterleri sürükleyip istediğin yere bırakabilirsin.";
        }
        if (q.contains("gizli") || q.contains("hayalet") || q.contains("güven")) {
            return "Gizlilik için Hayalet Modu okundu, yazıyor ve çevrimiçi bilgilerini gizler; Sohbet Kasası ise hassas sohbetlerini biyometrik kilitle korur.";
        }
        if (q.contains("yedek")) {
            return "TEStgram > Hesap ve Sistem > Yedekleme ve Sistem menüsünden tüm ayarlarını AES-256-GCM şifreli .stgram dosyası olarak güvenle yedekleyebilirsin.";
        }
        if (q.contains("tema") || q.contains("renk") || q.contains("ikon")) {
            return "Görünüm ve Kişiselleştirme bölümünden 10 farklı 3B uygulama simgesini, tema paletini ve parçacık şeklini dilediğin gibi değiştirebilirsin.";
        }
        if (q.contains("yardım") || q.contains("ne yap") || q.contains("rol")) {
            return p.name + " (" + p.title + "): " + p.roleSummary;
        }
        if (q.contains("teşekkür") || q.contains("sağol") || q.contains("harika")) {
            return "Rica ederim! Arkadaşlığımız büyüdükçe yeni ipuçları açılacak (Seviye " + getBondLevel(p.id) + ").";
        }
        if (q.contains("şaka") || q.contains("fıkra") || q.contains("komik")) {
            String[] jokes = {
                    "Kardan adam neden mesaj yazarken eldiven takmaz? Çünkü zaten hep soğukkanlıdır.",
                    "Midilli neden bilgisayarı çok sever? Çünkü içinde bir sürü bayt (yem) vardır.",
                    "Telefonun şarjı neden kışın daha mutlu olur? Çünkü ekranda kar yağınca serinler."
            };
            return jokes[RNG.nextInt(jokes.length)];
        }
        if (q.contains("motivasyon") || q.contains("ilham")) {
            return getMotivationLine(p);
        }
        return getContextualDefaultReply(p, raw);
    }

    private static double parseTrNumber(String s) {
        return Double.parseDouble(s.replace(',', '.'));
    }

    private static String fmtNum(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9 && Math.abs(v) < 1e12) {
            return String.valueOf((long) Math.rint(v));
        }
        DecimalFormat df = new DecimalFormat("0.####");
        return df.format(v);
    }

    /** Safe offline 4-operation & percentage calculator inside the AI companion. */
    private static String tryEvalLocalMath(String raw) {
        try {
            Matcher m1 = PCT_FIRST_RE.matcher(raw);
            if (m1.find()) {
                double pct = parseTrNumber(m1.group(1));
                double base = parseTrNumber(m1.group(2));
                return fmtNum(base) + " sayısının %" + fmtNum(pct) + " değeri = " + fmtNum(base * pct / 100.0) + ".";
            }
            Matcher m2 = PCT_SECOND_RE.matcher(raw);
            if (m2.find()) {
                double base = parseTrNumber(m2.group(1));
                double pct = parseTrNumber(m2.group(2));
                return fmtNum(base) + " sayısının %" + fmtNum(pct) + " değeri = " + fmtNum(base * pct / 100.0) + ".";
            }
            Matcher mb = BINARY_MATH_RE.matcher(raw);
            if (mb.matches()) {
                double a = parseTrNumber(mb.group(1));
                String op = mb.group(2);
                double b = parseTrNumber(mb.group(3));
                double res;
                if ("+".equals(op)) res = a + b;
                else if ("-".equals(op)) res = a - b;
                else if ("*".equals(op) || "x".equals(op) || "×".equals(op)) res = a * b;
                else {
                    if (Math.abs(b) < 1e-12) return "Sıfıra bölme tanımsızdır.";
                    res = a / b;
                }
                return "Hızlı hesap: " + fmtNum(a) + " " + op + " " + fmtNum(b) + " = " + fmtNum(res) + ".";
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static String tryAnswerCountdown(String q) {
        Calendar now = Calendar.getInstance();
        if (q.contains("hafta sonu") || q.contains("haftasonu") || q.contains("cumartesi")) {
            int dow = now.get(Calendar.DAY_OF_WEEK);
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
                return "Zaten hafta sonundayız! Biraz dinlenip keyfini çıkar.";
            }
            int daysLeft = Calendar.SATURDAY - dow;
            if (daysLeft < 0) daysLeft += 7;
            return "Hafta sonuna " + daysLeft + " gün kaldı.";
        }
        if (q.contains("ayın son") || q.contains("ay son") || q.contains("ayın bit")) {
            int curDay = now.get(Calendar.DAY_OF_MONTH);
            int maxDay = now.getActualMaximum(Calendar.DAY_OF_MONTH);
            int rem = Math.max(0, maxDay - curDay);
            return "Bu ayın bitmesine " + rem + " gün kaldı.";
        }
        if (q.contains("yılbaşı") || q.contains("yeni yıl") || q.contains("yilbasi") || q.contains("yeni yil")) {
            Calendar next = Calendar.getInstance();
            next.set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0);
            long diffMs = Math.max(0L, next.getTimeInMillis() - now.getTimeInMillis());
            long days = diffMs / (1000L * 60L * 60L * 24L);
            return "Bir sonraki yeni yıla " + days + " gün kaldı.";
        }
        return null;
    }

    private static String tryConvertUnits(String q) {
        try {
            Matcher m = UNIT_CONV_RE.matcher(q);
            if (!m.find()) return null;
            double v = parseTrNumber(m.group(1));
            String u = m.group(2).toLowerCase(Locale.US);
            if ("km".equals(u)) return fmtNum(v) + " km = " + fmtNum(v * 0.621371) + " mil.";
            if ("mil".equals(u)) return fmtNum(v) + " mil = " + fmtNum(v * 1.60934) + " km.";
            if ("cm".equals(u)) return fmtNum(v) + " cm = " + fmtNum(v / 2.54) + " inch.";
            if ("inch".equals(u) || "in".equals(u)) return fmtNum(v) + " inch = " + fmtNum(v * 2.54) + " cm.";
            if ("m".equals(u)) return fmtNum(v) + " m = " + fmtNum(v * 3.28084) + " ft.";
            if ("ft".equals(u)) return fmtNum(v) + " ft = " + fmtNum(v / 3.28084) + " m.";
            if ("c".equals(u)) return fmtNum(v) + " °C = " + fmtNum(v * 9.0 / 5.0 + 32.0) + " °F.";
            if ("f".equals(u)) return fmtNum(v) + " °F = " + fmtNum((v - 32.0) * 5.0 / 9.0) + " °C.";
            if ("kg".equals(u)) return fmtNum(v) + " kg = " + fmtNum(v * 2.20462) + " lb.";
            if ("lb".equals(u)) return fmtNum(v) + " lb = " + fmtNum(v / 2.20462) + " kg.";
        } catch (Throwable ignored) {}
        return null;
    }

    public static String getMotivationLine(PonyProfile p) {
        switch (p.id) {
            case PONY_RAINBOW: return "Sınırlar sadece geçmek için var. Küçük bir adım at, hız zaten ardından gelir.";
            case PONY_PINKIE: return "Bugünün küçük bir başarısı bile kutlanmayı hak eder!";
            case PONY_APPLEJACK: return "Sabırlı ve dürüst çalışmanın sonucu her zaman bereketlidir.";
            case PONY_FLUTTERSHY: return "Kendine nazik davran; en güzel şeyler yavaş yavaş büyür.";
            case PONY_RARITY: return "Özgün tarzın ve özenin, yaptığın her işe değer katar.";
            default: return "Merakla öğrenmeye devam et; her yeni bilgi yeni bir kapı açar.";
        }
    }

    private static String getRoleVoiceNote(PonyProfile p) {
        switch (p.id) {
            case PONY_RAINBOW: return "Temponu yüksek tutmaya devam.";
            case PONY_PINKIE: return "Gülümsemek için harika bir an.";
            case PONY_APPLEJACK: return "Düzenli gitmek her zaman kazandırır.";
            case PONY_FLUTTERSHY: return "Sakin bir mola almayı unutma.";
            case PONY_RARITY: return "Zarif bir gün dilerim.";
            default: return "Planlarını gözden geçirmek için iyi bir zaman.";
        }
    }

    private static String getContextualDefaultReply(PonyProfile p, String raw) {
        String shortEcho = raw.length() > 28 ? raw.substring(0, 28) + "..." : raw;
        switch (p.id) {
            case PONY_TWILIGHT:
                return "\"" + shortEcho + "\" güzel bir konu. Aşağıdaki hızlı araçlarla bunu not alabilir veya sohbet istatistiklerine bakabilirsin.";
            case PONY_RAINBOW:
                return "Harika! \"" + shortEcho + "\" için hızla harekete geçelim; alttaki kısayollarla anında atlayabilirsin.";
            case PONY_PINKIE:
                return "\"" + shortEcho + "\" kulağa süper geliyor! Neşe modunu açıp bir kutlama pufu patlatalım mı?";
            case PONY_APPLEJACK:
                return "\"" + shortEcho + "\" konusunu anladım. Pratik olup önce okunmamışları ve düzeni kontrol etmeni öneririm.";
            case PONY_FLUTTERSHY:
                return "\"" + shortEcho + "\" için teşekkürler. İstersen alttaki butonlardan gizlilik veya nefes rehberini açabiliriz.";
            default:
                return "\"" + shortEcho + "\" üzerine düşündüm; bunu şık bir başlıkla düzenlemek veya tema uyumunu yenilemek harika olur.";
        }
    }
}
