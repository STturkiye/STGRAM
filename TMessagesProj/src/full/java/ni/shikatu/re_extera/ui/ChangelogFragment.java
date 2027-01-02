package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Çizimli Sürüm ve Özellik Merkezi (Canvas Timeline Cards, zero emojis).
 */
public class ChangelogFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_CARD_BASE = 100;
    private static final int ID_COMMUNITY = 500;

    private static final String[][] TIMELINE = {
            {
                    "13.2.2.53",
                    "Aktif Şüpheli Link Kalkanı, Soğuk Başlangıç Kısayol Düzeltmesi, 46 Özelliklik Kontrol Merkezi & Yol Haritası",
                    "Şüpheli Bağlantı Güvenlik Analizörü (UrlSafetyGuard) isteğe bağlı olarak Browser.openUrl içine bağlandı (varsayılan kapalı; full/lite uyumlu interface): riskli Punycode, karışık alfabe, '@' kandırmacası, ham IP veya APK/EXE bağlantılarında açmadan önce uyarı diyaloğu gösterir. Android başlatıcı kısayolları soğuk başlangıçta (cold start) güvenilir çalışacak şekilde SettingsRegistry static page alias + retry ile güçlendirildi, 'Tüm Özellikleri Yönet' merkezi 40→46 anahtara eşitlendi, bildirim geçmişi .stgram yedeklerinden gizlendi ve Hakkında/Yol Haritası ekranı güncellendi."
            },
            {
                    "13.2.2.52",
                    "Ağ ve Telegram DC 1-5 Tanılama Ekranı (Final Gece Cilası)",
                    "Sistem Sağlığı ekranı altına bağlantı türü (Wi-Fi / Mobil / Ethernet / VPN / Çevrimdışı), yerel IPv4/IPv6 özeti, DNS çözümleme süresi, Telegram DC 1-5 TCP 443 gecikme testi ve tek tıkla rapor kopyalama sunan Ağ ve DC Tanılama ekranı (NetworkDiagnosticsFragment) eklendi."
            },
            {
                    "13.2.2.51",
                    "Hazır Mesaj Şablonları Kasası & Erişilebilirlik Animasyon Kesici Entegrasyonu",
                    "Sohbetler menüsü altına kategorili (Selam/İş/Destek/Kod/Özel), {saat}/{tarih}/{gun} dinamik değişken destekli ve JSON yedeklemeli Hazır Mesaj Şablonları (MessageTemplatesFragment) eklendi; 'Tüm Animasyonları Azalt (Erişilebilirlik)' anahtarı WinterChatSceneOverlay çizim ve sensör motoruna doğrudan bağlandı."
            },
            {
                    "13.2.2.50",
                    "Çevrimdışı Hızlı Araçlar Stüdyosu (Birim Çevirici, Parola Üretici, Kura, Tarih Farkı, JSON & Base64)",
                    "Hesap, Sistem ve Geliştirici menüsü altına 6 çevrimdışı araç tek ekranda toplandı (QuickToolsHubFragment): km/mil/kg/lb/C/F/cm/inç/MB/GB birim çevirici, SecureRandom tabanlı 12/16/24/32 karakter güçlü parola üretici (60sn pano temizleyici destekli), yazı-tura/zar/liste kurası, tarih farkı ve gün sayacı, JSON doğrulayıcı/düzenleyici ve metin istatistiği + Base64 dönüştürücü."
            },
            {
                    "13.2.2.49",
                    "Sistem Sağlığı & Tanılama Ekranı + Paket 5 Derleme Düzeltmesi",
                    "NotificationHistoryFragment içindeki AlertDialog listener uyumu düzeltildi ve Paket 5'in tüm özellikleri (Şüpheli Bağlantı Güvenlik Analizörü, Kayıtlı Arama Şablonları, Yerel Bildirim Geçmişi, Tüm Animasyonları Azalt) ile birlikte canlı ABI/RAM/depolama/veritabanı/modül raporu sunan Sistem Sağlığı ve Tanılama ekranı (SystemHealthFragment) eklendi."
            },
            {
                    "13.2.2.48",
                    "Paket 5: Şüpheli Link Analizörü, Kayıtlı Arama Şablonları, Yerel Bildirim Geçmişi & Erişilebilirlik",
                    "Punycode (xn--), karışık alfabe taklit alan adı, '@' kandırmacası, ham IP ve doğrudan APK/EXE indirme risklerini çevrimdışı analiz eden Şüpheli Bağlantı Güvenlik Analizörü (UrlSafetyGuard), sık kullanılan arama kalıpları için JSON destekli Kayıtlı Arama Şablonları (SearchTemplatesFragment), Kasa kilitli sohbetleri otomatik gizleyen son 100 mesajlık Yerel Bildirim Geçmişi (NotificationHistoryFragment, varsayılan kapalı) ve tek dokunuşluk 'Tüm Animasyonları Azalt (Erişilebilirlik)' anahtarı eklendi."
            },
            {
                    "13.2.2.47",
                    "Paket 4: SHA-256 Dosya Doğrulayıcı, Kayıpsız JPEG EXIF Temizleyici, 60sn Pano Temizleyici & Yinelenen Medya Avcısı",
                    "Gizlilik ve Güvenlik altına büyük APK/ZIP dosyalarını akış halinde doğrulayan SHA-256/SHA-1/MD5 hesaplayıcı ve kayıpsız ikili JPEG EXIF/GPS/XMP/IPTC temizleyici (FileHashVerifierFragment + ExifCleanerHelper), AES-256 kopyalamaları sonrası aynı içerik panodaysa 60 saniyede güvenle silen otomatik pano temizleyici (ClipboardAutoClearHelper, varsayılan kapalı) ve Medya & Önbellek Stüdyosu'na orijinal kopyayı her zaman koruyan SHA-256 tabanlı Yinelenen Medya Avcısı (MediaToolsFragment v2) eklendi."
            },
            {
                    "13.2.2.46",
                    "Paket 3 Cilalar: Mini App Üstü Elle Kontrollü Rutin Kapsülü, Başlatıcı Kısayolları & Sallama Hareket Eşleyici",
                    "Mini App açıkken bile ekranda kalan sürüklenebilir, zamanlayıcılı ve özel kontrol adımlı (JSON destekli) elle kontrollü Rutin Rehber Kapsülü (RoutineOverlayService), uygulama ikonuna basılı tutunca Hayalet Modu / Günlük Rutinler / Sohbet Kasası / Mini Oyunlar geçişi sağlayan Android App Shortcuts (StgramShortcutHelper) ve özelleştirilebilir telefon sallama hareket eşleyicisi (GestureMapperHelper) eklendi."
            },
            {
                    "13.2.2.45",
                    "Ayarlar Araması Kategori Yönlendirme & Çoklu Hesap Günlük Rutinler Hızlı Erişim Düzeltmesi",
                    "Telegram Ayarlar aramasından Çoklu Hesap Günlük Rutinler veya Sohbetler / Geçmiş / Görünüm / Sistem altındaki herhangi bir ayara tıklandığında yanlış kategoriye (Gizlilik) düşüp 'Böyle bir ayar bulunamadı' uyarısı verme hatası kökten giderildi (SettingsRegistry + BasePreferencesActivity + CategoryHubFragment); RoutineHubFragment, AutomationRulesFragment, CompanionStudioFragment, CompanionArcadeFragment, MediaToolsFragment, QuickMacrosFragment ve ChatCleanerFragment doğrudan arama dizinine eklendi ve TEStgram ana ekranına tek dokunuşluk Günlük Rutinler kısayolu yerleştirildi."
            },
            {
                    "13.2.2.44",
                    "Paket 3 Tam: Çoklu Hesap Günlük Rutin Merkezi, IF-THEN Otomasyon Motoru & Android Üst Panel Hayalet Karesi",
                    "Sohbetler menüsü altına Çoklu Hesap Günlük Rutinler (RoutineHubFragment: @bot/Mini App kısayolları, geri sayım, JSON içe/dışa aktarma, tek tıkla sıradaki göreve/hesaba geçiş ve ekstra sistem izni istemeyen sürüklenebilir hafif Rutin Kapsülü — varsayılan kapalı), Gizlilik menüsü altına cihaz içi Eğer->O Zaman Otomasyon Kural Motoru (AutomationRulesFragment: 8 koşul x 8 eylem, JSON yedekleme, yerel denetim günlüğü) ve Android üst bildirim panelinden tek dokunuşla Hayalet Modu açıp kapatan Hızlı Ayar Karesi (StgramGhostTileService) eklendi."
            },
            {
                    "13.2.2.43",
                    "Paket 2: Canlı Mini Oyunlar, Günlük Hazine Sandığı ve Gelişmiş Çevrimdışı AI",
                    "4 Canvas mini oyun (Yıldız Avı, Küreme Sprinti, Kelime Zinciri, Hızlı Hesap ve Bilmece), animasyonlu günlük hazine sandığı ve 3 günlük görev; AI arkadaşa parantezli hesap, KDV/indirim/faiz, yerel hafıza, EN-TR ifade sözlüğü, parola/SHA-256/Base64, ton dönüştürücü ve hazır mesaj şablonları, Pomodoro 25/5 koçu ve yanıtı mesaj taslağına aktarma eklendi."
            },
            {
                    "13.2.2.42",
                    "Paket 1: 8 Mevsimli Fizik Sahnesi, 12 Aksesuarlı Gardırop, 16 Canlı Duygu, Göz Kırpma/Ağız Senkronu, İkili Dost Modu & Canlı Sahne Stüdyosu",
                    "Sohbet atmosferi kış karının ötesine taşınarak 8 etkileşimli mevsim + zaman döngülü otomatik mod eklendi (Kış Karı, Tipi Fırtınası, 3B dönen Kiraz Çiçeği / Sakura birikintileri, Yaz Ateş Böcekleri, süzülen Sonbahar Yaprakları, sıçrayan ve camdan süzülen Gece Yağmuru, Gökkuşağı Prizma Sisi, dokununca +5 XP dilek tutulan Kayan Yıldız Yağmuru ve dokunmatik hava dalgası); karakterlere 12 el çizimi vektör aksesuar gardırobu (kış şapkası, rüzgâr atkısı, güneş gözlüğü, stüdyo kulaklık, okuma gözlüğü, altın yıldız tacı, yağmurluk şapkası, ışıklı gece feneri, sırt çantası, papyon, çiçek çelengi, safir yaka rozeti), 16 duygu durumu + çizgi film duygu baloncukları, göz kırpma/uykulu göz kapağı + konuşma senkronu, çift dokunuş özel imza hareketleri, basılı tutma hızlı sahne menüsü, telefon sallama ile yaprak/kar silkeleme, İkili Midilli Arkadaş Modu (15 benzersiz ikili diyalog) ve ayarlar içinde 164dp canlı etkileşimli sahne önizleme kartı eklendi."
            },
            {
                    "13.2.2.41",
                    "4-Kareli Çizgi Film Yürüme/Uçma Animasyonları, Ekran Boyu Gezinme, Medya/Önbellek Stüdyosu, AES-256 Metin Şifreleyici & Mesaj İmzası",
                    "Midilli arkadaşları için 20 adet şeffaf 384×384 HD çizgi film yürüme/uçma/zıplama karesi ve 6×6 eklemli mesh (drawBitmapMesh) bacak/kanat hareket motoru eklendi; kanatlı karakterler artık sohbet ekranında özgürce uçup mesaj balonlarının üzerine konabiliyor, yeryüzü karakterleri mesaj çubuğu boyunca yürüyüp balonlara zıplayabiliyor; Telegram medya ve önbellek klasörlerini (Fotoğraf/Video/Ses/Belge/Önbellek) MB bazında tarayıp tek tıkla temizleyen Medya ve Önbellek Stüdyosu (MediaToolsFragment), herhangi bir sohbette parolalı gizli mesaj gönderip mesaj menüsünden tek tıkla çözmeyi sağlayan AES-256-GCM Metin Şifreleyici (QuickCipherHelper) ve isteğe bağlı Otomatik Mesaj İmzası eklendi."
            },
            {
                    "13.2.2.40",
                    "Stüdyo Kalitesinde 7 Yeni İllüstrasyon Karakter, Varsayılan Kapalı Kış Sahnesi & Bağlantı İzleyici Temizleyici",
                    "Basit geometrik daire/oval çizimler tamamen kaldırılarak yerine özel olarak hazırlanmış, yüksek çözünürlüklü şeffaf 512×512 RGBA WebP stüdyo illüstrasyonları (1 kardan adam + 6 özgün midilli arkadaşı) eklendi ve 120Hz yay/nefes/rüzgâr animasyonlarıyla bağlandı; tüm kış sahnesi, kar efekti, jiroskop ve arkadaş modları varsayılan olarak KAPALI konuma alındı; giden mesajlardaki utm_*, fbclid, gclid, yclid, igsh, si gibi gizlilik izleme parametrelerini otomatik temizleyen Bağlantı İzleyici Temizleyici (UrlTrackerCleaner) eklendi; özel grup/kanal mesaj bağlantısı kopyalamadaki -100 önek hatası giderildi."
            },
            {
                    "13.2.2.39",
                    "Final Gece Cilası: Yumuşak Kar Solması, Çoklu Dokunma Koruması, Yaylı Geri Doğuş & Yeni AI Keşif Çipleri",
                    "Kar taneleri artık ekranın üst ve alt kenarlarında yumuşakça belirip sönüyor; iki parmaklı yakınlaştırma/hareketlerde karakter sürüklemenin kazara tetiklenmesini önleyen çoklu dokunma koruması eklendi; fırlatılan kardan adam geri doğarken yaylı pop-in sıçraması yapıyor ve midilli \"Tekrar hoş geldin!\" diyerek karşılıyor; hızlı soru çipleri yeni birim dönüştürme (10 km mil, 100 cm inch, 20 c f), yazı tura ve zar at araçlarını sergileyecek şekilde güncellendi."
            },
            {
                    "13.2.2.38",
                    "Yanak Allığı & Gece Hilal Halesi, Karşılıklı Selamlaşma, Tema Renkli Bağ Çubuğu & Birim Dönüştürücü AI",
                    "Her midilli arkadaşına yumuşak yanak allığı ve gece saatlerinde (20:00–07:00) hafifçe süzülen minik hilal + yıldız halesi eklendi; midilli kardan adamın yanına yaklaştığında ikisi birbirine dönüp küçük bir selamlaşma zıplaması yapıyor; arkadaşlık bağı ilerleme çubukları %100 Telegram tema rengine boyandı; hızlı karakter seçiciye konum sıfırlama kısayolu eklendi; yerel AI motoruna çevrimdışı birim dönüştürme (10 km, 100 cm, 20 c, 10 kg) ile yazı tura / zar at eğlenceli araçları eklendi."
            },
            {
                    "13.2.2.37",
                    "3-B Derinlik Paralakslı Kar Yağışı, Kar Tepesi Parıltıları, Sohbet İçi Hızlı Not & En Yakın Dost Özeti",
                    "Kar taneleri artık gerçek 3-B derinlik paralaksına (yakın kristaller daha hızlı düşüp rüzgârdan daha fazla etkilenir) ve kar yığını tepelerinde zarifçe parıldayan elmas glints (drawSnowbankTwinkles) efektine sahip; çok hızlı kaydırmada kardan adamın şapkasından ufak bir kar pufu silkeleniyor; Bilge Yıldız üzerinden sohbetten çıkmadan doğrudan hızlı not eklenebiliyor ve Arkadaş Stüdyosu'na tüm 6 midilli arasındaki toplam bağı gösteren En Yakın Dost Özeti eklendi."
            },
            {
                    "13.2.2.36",
                    "3-Segmentli Dalgalanan Atkı, Yeni Mesaj Mutluluk Zıplaması, Tek-Tık Hızlı AI Soruları & Gökkuşağı Rüzgârı Butonu",
                    "Kardan adamın atkısı rüzgârda yumuşak S-eğrisiyle dalgalanan 3 segmentli fizik ve beyaz ponpon ucuna kavuştu; açık sohbete yeni mesaj geldiğinde kardan adam ve midilli küçük neşeli bir zıplamayla tepki veriyor; Neşe Balonu için sakin ve zarif pastel konfeti esintisi eklendi; her midillinin yerel yapay zeka paneline tek dokunuşla çalışan 3 özel Hızlı Soru öneri çipi ve Gökkuşağı Rüzgârı için anında kar savuran Anlık Gökkuşağı Rüzgârı aksiyonu eklendi."
            },
            {
                    "13.2.2.35",
                    "Yumuşak Klavye Takibi, Buhar Nefesi Veren & Rüzgârda Eğilen Kardan Adam, Yerel AI Hesap Makinesi & Gelişmiş Arkadaş Stüdyosu",
                    "Klavye açılıp kapanırken kar yığını ve karakterler artık sıçramadan yumuşak interpolasyonla mesaj barını takip ediyor; kardan adam güçlü rüzgârda atkısıyla birlikte hafifçe eğiliyor ve soğukta ağız/burun bölgesinden ince beyaz buhar nefesi (frosty breath puff) veriyor; 6 midilli arkadaşının cihaz içi yapay zeka motoruna çevrimdışı 4 işlem / yüzde hesaplayıcı (ör. \"25 * 4\", \"%20 500\"), hafta sonu/ay sonu/yılbaşı geri sayımları ve arkadaşlık seviyesi (1–10) yükseldikçe açılan özel diyaloglar eklendi; Arkadaş Stüdyosu kartları canlı mod rozetleri, seviye durumu ve Tanış / Örnek Söz Gör önizlemesiyle zenginleştirildi."
            },
            {
                    "13.2.2.34",
                    "Sıfır Bellek Tahsisli 120Hz Çizim Motoru, Güneş Hasadı Kar Küreme Yürüyüşü, Canlı Sohbet Özeti & Metin Biçimlendirici",
                    "Kış sahnesi ve midilli çizicisinde her karede yeniden oluşturulan tüm RadialGradient nesneleri Matrix tabanlı önbelleğe alınarak GC baskısı ve takılmalar (özellikle Redmi 9A / 32-bit cihazlarda) büyük ölçüde azaltıldı; Güneş Hasadı artık isteğe bağlı veya kar yüksekliği arttığında mesaj yazma çubuğu boyunca gerçekten yürüyüp kar yığınını küreyerek ayak izi bırakıyor; kar tepelerine yumuşak rüzgârla yerleşme ve erime eğrisi eklendi; Bilge Yıldız için canlı sohbet özeti kartı (tek tıkla kopyala) ve Safir Elmas için native BottomSheet metin biçimlendirme stüdyosu (Kalın, İtalik, Kod, Alıntı, Üstü Çizili) eklendi."
            },
            {
                    "13.2.2.33",
                    "Midilli–Kardan Adam Canlı Etkileşimleri, Gökkuşağı Rüzgâr İzi, Büyü Kalkanı & Canlı 4-4-4 Nefes Rehberi",
                    "Her midilli arkadaşı artık kardan adamın attığı kartopuna kendi rolüne göre canlı tepki veriyor: Bilge Yıldız ve Safir Elmas yarı saydam büyü kalkanı açıp kartopunu kardan adama geri sektiriyor; Gökkuşağı Rüzgârı arkasında 6 şeritli gökkuşağı izi bırakarak kar yığınını yana savuruyor; Neşe Balonu konfeti patlatıp zıplıyor; Güneş Hasadı kar üstünde ayak izleri bırakıp kar kümesi itiyor; Orman Melodisi fırtınayı yumuşatıp 3 döngülü canlı dairesel Canvas 4-4-4 nefes rehberini açıyor; ayrıca güçlü rüzgârda kar yığını tepelerinden ince kar savrulma (spindrift) parçacıkları ve stgramSettings?s=companions derin bağlantısı eklendi."
            },
            {
                    "13.2.2.32",
                    "Yay Fizikli Akıcı Kardan Adam, Gelişmiş 48-Bölgeli Kar Küreme & 6 Rollü Yapay Zeka Midilli Arkadaşı Stüdyosu",
                    "Kardan adam animasyonu robotik döngü hissinden tamamen kurtarılıp ikinci derece yay fiziği (sıçrama, ezilip uzama, kesintisiz eklemli kol geçişleri, çift göz kırpma ve altındaki karı küreyince yerçekimiyle düşme) ile baştan yazıldı; kar küreme motoru 48 ince bölgeye, doğrusal fırça interpolasyonuna, yanlara kar yığma fiziğine, parlayan kar süpürme izine ve titreşimli geri bildirime yükseltildi; her biri özgün Canvas çizimine, farklı role, arkadaşlık bağı seviyesine (Seviye 1–10), cihaz içi yerel yapay zeka sohbet paneline ve gerçek TEStgram kısayollarına sahip 6 midilli arkadaşı (Bilge Yıldız, Gökkuşağı Rüzgârı, Neşe Balonu, Güneş Hasadı, Orman Melodisi, Safir Elmas) ve Görünüm altında Arkadaş Stüdyosu eklendi; kardan adam ve midilli ekranda etkileşimli şekilde birlikte oynayabilir."
            },
            {
                    "13.2.2.31",
                    "Redmi 9A ve Tüm 32-bit Telefonlar İçin Universal (armeabi-v7a + arm64-v8a) ve v1/v2/v3 İmza Uyumluluğu",
                    "Önceki derlemelerin yalnızca 64-bit (arm64-v8a) ve sadece v2 imzalı üretilmesi nedeniyle Redmi 9A (32-bit Android) ve eski/MIUI cihazlarda yaşanan yüklenmeme sorunu giderildi: derleme hattı artık hem 32-bit (armeabi-v7a) hem 64-bit (arm64-v8a) destekli Universal (afat) APK üretiyor (ayrıca isteğe bağlı tekil armv7 ve arm64 seçenekli); tüm APK paketleri v1 + v2 + v3 imza şemalarıyla imzalanıp CI'da otomatik doğrulanıyor; resmi güncelleme ve duyuru kanalı @stgramua olarak güncellendi."
            },
            {
                    "13.2.2.30",
                    "Gece Fenerli & Müzik Ritmine Dans Eden Kardan Adam, Camdaki Kartopu İzini Silme, Çift Tıkla Konum Sıfırlama & Akıllı @ Kart Hizalaması",
                    "Kardan adam akşam/gece saatlerinde (20:00–07:00) sol dal elinde sıcak ışık yayan minik bir kış feneri tutar; Telegram'da sesli mesaj veya müzik çalarken tema renkli kış kulaklığı takıp ritme göre kafa ve kollarıyla dans eder; ekrana çarpan kartopu izine dokununca anında kar pufuyla silinir; taşınmış kardan adama çift dokununca tek hamlede Gönder butonunun üzerine geri döner; @ Etiket mini kartı da artık @ butonunu sürüklediğin yere göre akıllı hizalanır; pencere arka plandayken kış animasyonu otomatik uyuyarak pil/GPU tasarrufu sağlar."
            },
            {
                    "13.2.2.29",
                    "Elle Kar Küreme, Serbest Taşınabilir Kardan Adam (Üstüne Kar Konar) & Sürüklenebilir Gelişmiş > Sohbet Geçmişi Paneli",
                    "Mesaj yazın barında ve mesaj balonlarının üstünde biriken karı parmakla gerçek zamanlı küreyip yana itebilme özelliği eklendi; kardan adam artık kenarlara yaklaşınca kaybolmadan ekranın herhangi bir yerine elle taşınıp bırakılabiliyor ve konumu hatırlanıyor; düşen kar taneleri artık doğrudan kardan adamın şapkasına ve omuzlarına konarak birikiyor (tıklayınca/taşıyınca silkeleniyor); > sohbet geçmişi paneli Tümü/Sabitli/Kanallar/Gruplar/Kişiler filtre sekmeleri, canlı okunmamış sayaç rozetleri, tür etiketi ve Tam Geçmiş kısayoluyla geliştirildi; hem > hem @ butonları elle sürüklenerek ekranın istenen konumuna taşınabilir ve kaydedilir hâle getirildi."
            },
            {
                    "13.2.2.28",
                    "Kış Sahnesi v2: Mesaj/Bar Üstü Piksel Hizalama, 1-3 Dk Gerçek Kar Birikimi, Kartopu Atan Stüdyo Kardan Adam & Kaydırma Yönü Düzeltmesi",
                    "Sohbete girildiğinde sıfır karla başlayıp düşen her kar tanesinin mesaj balonlarının tam üst kenarına (metni kapatmadan) ve Mesaj Yazın barının üzerine 1–3 dakika içinde kocaman bir kar yığını oluşturacak şekilde birikmesi sağlandı; kardan adam doğrudan Mesaj Gönder butonunun üzerine taşındı ve çok katmanlı 2.5B stüdyo çizimiyle (çift tonlu dal kollar, şapka karı, hareketli kaşlar, parıltılı gözler) yenilendi; kardan adama dokununca veya kendiliğinden kar topu yoğurup ekrana (camda eriyen kar iziyle) ya da mesaj balonlarının üzerine fırlatması eklendi; yukarıdan aşağıya kaydırırken karın yavaşlaması ve aşağıdan yukarıya kaydırırken hızlanması düzeltildi."
            },
            {
                    "13.2.2.27",
                    "Mini @ Etiket Kartı, 5 Logolu > Kanal Paneli, Jiroskop/Kaydırma Etkileşimli Kar ve Canlı Kardan Adam",
                    "Sohbet içi @ Etiket butonu tüm ekranı kaplayan sayfa yerine yalnızca giriş yapılan kullanıcıyı etiketleyen mesajları (3. parti bot/kanal etiketleri ve tekrarlar arındırılmış şekilde) gösteren 3 satırlık kompakt yüzen mini karta dönüştürüldü (3'ten fazlaysa Diğerleri butonuyla tam sayfa açılır); > Hızlı Geçiş butonu sohbeti kapatmadan açılan 5 yuvarlak kanal/grup logolu yüzen mini panele dönüştürüldü (dokununca anında geçiş, basılı tutunca Sabitle, Hakkında/Profil, ID ve DC Kartı, TEStgram Sohbet Ayarları ve Gizle menüsü); kar yağışı yukarı hızlı kaydırınca hızlanan, aşağı kaydırınca yavaşlayıp yoğunluğu artan ve telefonu sağa/sola çevirince jiroskop/eğim ile ters yöne savrulup durunca düzelen canlı fiziğe kavuşturuldu; mesaj balonlarının üstünde kar birikmesi ve mesaj yazma barı üstünde daldan kolları olan, kafası ve gövdesi dönen, mesajları okuyan ve dönüp doğrudan ekrana bakan canlı kardan adam eklendi (mesaj yazma alanına dokunarak veya altındaki mini barla parmakla ekran dışına fırlatarak temizlenebilir)."
            },
            {
                    "13.2.2.26",
                    "Kategorili TEStgram Merkezi, Tek Yerden Aç/Kapa, 3-Nokta Herkesten Sil, Hoş Geldin Kartı ve Yeni 3B Stüdyo İkonlar",
                    "TEStgram Özellikleri 5 temiz kategoriye (Gizlilik & Güvenlik, Sohbetler & Mesajlar, Geçmiş & Analiz, Görünüm & Kişiselleştirme, Hesap/Sistem & Geliştirici) ayrıldı; silinen mesaj koruması dışındaki tüm TEStgram özelliklerini tek ekrandan açıp kapatan Özellik Kontrol Merkezi eklendi; sohbet sağ üst 3-nokta menüsüne (TEStgram ayarından açılması zorunlu) Kendi Mesajlarımı Herkesten Sil (Son 50 / Son 200 / Tümü + onay + ilerleme) eklendi; sohbet içine aşağı git üstüne @ Etiketlenenler butonu ve kanal/grup altına çizimli > Hızlı Son Kanallar/Yayınlar/Gruplar & Basılı Tutarak Kayıt Edilenler penceresi eklendi; hesaba girişte GitHub (STturkiye/STGRAM) ve Resmi Duyuru Kanalı (@SMETPLHB) bağlantılı TEStgram'a Hoş Geldiniz karşılama ekranı eklendi; saniyeli saat (HH:mm:ss), alıntısız ilet varsayılanı, giden mesaj boşluk temizleyici ve sesli/video hız ön ayarı eklendi; 10 özgün TEStgram uygulama simgesi çok katmanlı 3B cam/metalik stüdyo tasarımıyla baştan yenilendi."
            },
            {
                    "13.2.2.25",
                    "v1.0 Yayın Adayı: Güvenlik Sertleştirme, Hata Düzeltmeleri, Kelime Farkı, Biyometrik Kasa & Şifreli Yedek",
                    "Güvenlik & Hata Paketi: PBKDF2-HMAC-SHA256 + rastgele tuzlu ve Parmak İzi/Yüz destekli Sohbet Kasası (5 hatalı denemede 30 sn bekleme + ayar koruması + kilitli sohbet açılış maskesi), PacketRingBuffer hassas alan (şifre/token/kod/telefon) maskeleme, AES-256-GCM parolalı .stgram yedekleme ve yedekte kasa anahtar koruması, CallInspectorOverlay NPE & P2P/Relay tespit düzeltmesi, ChatLogExporter arka plan I/O + kilitli sohbet engeli, DialogsActivityHook JADX lambda temizliği, Düzenleme Geçmişi Kelime Farkı (WordDiffHighlighter), Onay Kalkanı v2, Uygulama İçi Hakkında / GPL-3.0 Lisans / Yol Haritası Merkezi ve güncel README/NOTICE/SECURITY belgeleri."
            },
            {
                    "13.2.2.24",
                    "Geliştirici & Açık Test Müfettişi Paketi (DevInspectorSuite)",
                    "Geliştirici Araçları altına 4 canlı test modülü eklendi: (1) Arama ekranında sürüklenebilir/daraltılabilir VoIP P2P / Relay telemetri HUD'u (IP/Port, Ping, Kayıp, Bitrate, Codec, IP Kopyala ve anlık P2P Kes / Relay Zorla), (2) RAM içi 150 paketlik Canlı MTProto RPC Koklayıcısı (TL constructor hex, byte boyutu, JSON/TL döküm, kritik auth/ping/ack korumalı canlı Test Drop), (3) DC1–DC5 eşzamanlı TCP:443 Gecikme Matrisi Canvas grafiği ve 1x/4x/8x Medya Worker Çarpanı, (4) TL_initConnection Oturum İstemci Kimliği Simülatörü (Desktop 5.9 / iOS 18.2 Pro / Özel), ayrıca voip/sniffer/dcping/drop/spoof reset konsol komutları ve stgramSettings?s=dev_inspector derin bağlantısı."
            },
            {
                    "13.2.2.23",
                    "Silinen Mesajlar v2 (Arama, Medya Filtresi & Özet) ve Sohbet İstatistikleri v2",
                    "Silinen Mesajlar ekranına üst çubuk canlı arama, medya/metin filtresi, eskiden yeniye/yeniden eskiye sıralama, saf Telegram temalı Canvas Hero Banner, tek tıkla silinen mesaj özeti kopyalama ve HTML/TXT dışa aktarma aksiyonları eklendi (ayrıca 4 eski JADX ClassCastException hatası giderildi); Sohbet İstatistikleri ekranına tek tıkla rapor kopyalama ve yazar satırında ikonlu Telegram BottomSheet (Sohbeti Aç / Hesap DC Kartı / Özel Not / ID Kopyala) eklendi."
            },
            {
                    "13.2.2.22",
                    "Etiket Geçmişi Arama/BottomSheet, Ziyaret Geçmişi Cilası ve Konsol DB/Prune Komutları",
                    "Etiketleyenler Geçmişi ekranına canlı arama, tek tıkla toplu kopyalama ve ikonlu Telegram BottomSheet aksiyonları (Mesaja Atla / Gönderen DC Kartı / Metni Kopyala) eklendi; Sohbet Ziyaret Geçmişi satır menüsü tam ikonlu Telegram BottomSheet yapısına (DC Kartı ve Özel Not kısayollarıyla) yükseltildi; Geliştirici Konsolu'na prune, db, lab on/off ve safemode komutları eklendi."
            },
            {
                    "13.2.2.21",
                    "Hızlı Cevap Paketleri, Yer İmleri Arama & BottomSheet ve Tüm Ekranlarda Tema Cilası",
                    "Hızlı Cevaplar ekranına 3 hazır Türkçe şablon paketi (Müsait Değilim, İş/Destek, Kısa Yanıtlar) ve canlı {isim}/{saat}/{tarih}/{gun} değişken rehberi eklendi; Mesaj Yer İmleri ekranı canlı arama, tek tıkla toplu kopyalama ve ikonlu Telegram BottomSheet aksiyonlarıyla güçlendirildi; tüm TEStgram ekranlarındaki Hero Banner'lar eski sabit hex renk parametrelerinden arındırılıp %100 Telegram temasına eşitlendi."
            },
            {
                    "13.2.2.20",
                    "Sohbet & Kanal Temizlik Asistanı ve Modern HTML/TXT Sohbet Raporu",
                    "Tüm sohbetleri Kanallar, Botlar ve Gruplar olarak kategorize edip en eski/pasif, en çok okunmamış veya sessize alınmış sohbetleri 3'lü canlı özet kartıyla sunan Akıllı Sohbet & Kanal Temizlik Asistanı (ChatCleanerFragment) eklendi; Sohbet Raporu Dışa Aktarıcısı (ChatLogExporter) tarayıcıda açılabilir modern HTML rapor, düz TXT ve tek tıkla pano özeti destekli Telegram BottomSheet seçicisine yükseltildi."
            },
            {
                    "13.2.2.19",
                    "Tek Tıkla Mod & Makro Merkezi ve Gelişmiş Sohbet Notları",
                    "Tek dokunuşla Tam Gizlilik, Yayıncı/Ekran Kaydı, Gece/Odak ve Dengeli Günlük profilleri arasında geçiş yapan, canlı durum metrikli Tek Tıkla Mod ve Makro Merkezi (QuickMacrosFragment) eklendi; Sohbet Notları ekranına canlı arama, tek tıkla toplu kopyalama ve ikonlu Telegram BottomSheet aksiyonları getirildi; Hesap/DC Bilgi Kartı içinden doğrudan Özel Not Ekle/Düzenle kısayolu açılabilir hâle getirildi."
            },
            {
                    "13.2.2.18",
                    "Mimari Sadeleştirme, Laboratuvar Modu, SQLite Auto-Prune, Güvenli Mod ve CI/İkon Optimizasyonu",
                    "Sohbet Araç Kutusu ve Metin Araçları sohbet/mesaj menülerinden alınıp Ayarlar > Geliştirici ve Mini Araçlar altında toplandı; Yerel Düzenleme/Profil/Yıldız/Hediye testleri kapalı varsayılanlı Laboratuvar Modu (lab_mode_enabled) arkasına alındı; chat_visits ve chat_stats arka plan SQLite kayıtları opsiyonel (varsayılan kapalı) yapıldı; one_time_media/message_edits/mention_logs/chat_visits için 7/30/90/Asla Auto-Prune + VACUUM ve ReExteraDb MB boyutu eklendi; .json/.stgram tam yedeği exception_users/regex_filters/shadowban_users tablolarını kapsayacak şekilde genişletildi; ilk 10 sn ardışık çökmede otomatik Güvenli Mod (SafeModeGuard) ve stack trace görüntüleyici eklendi; Gradle/Kotlin CI önbelleği, opsiyonel etiketli GitHub Release adımı ve 26 yinelenen ikon dosyasının temizliği tamamlandı."
            },
            {
                    "13.2.2.17",
                    "Orijinal Telegram 3-Nokta Animasyonu, Mesajı Oku Düzeltmesi ve Tam Tema Uyumu",
                    "Sohbet 3-nokta STGRAM alt kategorileri orijinal Telegram PopupSwipeBackLayout çok katmanlı kayma + Liquid Glass cam genişleme ve parmakla geri kaydırma animasyonuna geçirildi; Mesajı Oku butonu hem sunucu okunma takibi (ServerReadTracker) ile mesaj menüsünde hem de 3-nokta STGRAM menüsünün en üstünde kesin görünecek şekilde eklendi; tüm kartlar, önizlemeler, grafikler ve ayar ikonları aktif Telegram temasına (Açık/Koyu/Monet) tam uyumlu hâle getirildi; kar/parçacık ve liste kaydırma animasyonları pürüzsüzleştirildi."
            },
            {
                    "13.2.2.16",
                    "Parçacık Hız & Yoğunluk Stüdyosu, Canvas Dağılım Grafiği ve Mesaj Link/ID Kopyalama",
                    "120Hz kar/parçacık motoru için canlı hız (0.65x / 1.0x / 1.45x) ve yoğunluk (%42 / %72 / %100) BottomSheet ayarları, Sohbet İstatistikleri içinde en aktif 6 yazarın dikey Canvas çubuk dağılım grafiği ve mesaj menüsünde tek tıkla Mesaj Bağlantısı / ID Kopyala."
            },
            {
                    "13.2.2.15",
                    "Kelime Alarmı & Avcısı ve Gelişmiş Kasa Oto-Kilitleme Süresi",
                    "Tüm sohbetlerde gelen mesajları seçtiğiniz anahtar kelimeler için gerçek zamanlı tarayan, hazır kelime paketli ve tek dokunuşla ilgili mesaja zıplayan Kelime Alarmı & Avcısı; ayrıca Sohbet Kilidi (Kasa) için seçilebilir otomatik yeniden kilitleme süresi (Her girişte / 1 dk / 5 dk / 15 dk / Kapanana kadar) ve tek tıkla şimdi kilitleme."
            },
            {
                    "13.2.2.14",
                    "Akıllı Okunmamış Merkezi ve Odak / Uyku Modu Zamanlayıcısı",
                    "Tüm okunmamış sohbetleri Kişisel / Gruplar / Kanallar olarak filtreleyen, 3'lü canlı sayaç kartlı ve tek dokunuş okundu/bilgi aksiyonlu Akıllı Okunmamış Merkezi (hem Ayarlarda hem sohbet STGRAM menüsünde) ve süreli odak oturumları (30 dk – 8 saat) ile otomatik gece uyku takvimine sahip Odak Zamanlayıcısı."
            },
            {
                    "13.2.2.13",
                    "Ücretsiz Hızlı Çeviri, Alıntısız İlet, Sohbet Araç Kutusu ve Canlı Renk Önizleme",
                    "Premium veya API anahtarı gerektirmeyen tek dokunuş Ücretsiz Hızlı Çeviri (otomatik dil algılama + 7 hedef dil), gönderen adı olmadan Alıntısız İlet, Sohbet Araç Kutusu (hesap makinesi, tarih/epoch damgası, 16 karakter güçlü parola, 6 haneli PIN ve UUID üretici) ve Yerel Premium Stüdyosu'nda canlı profil renk önizleme kartı."
            },
            {
                    "13.2.2.12",
                    "Geliştirici & Bot Konsolu, Kişi Mesaj Arama, Link Toplayıcı ve Tam BottomSheet",
                    "Yerleşik Geliştirici, Tanı & Bot API (getMe / Ping / Komut) Konsolu, gruplarda tek tıkla 'Bu Kişinin Mesajlarını Ara', sohbet menüsünde 'Link ve Etiketleri Topla', çizimli hayalet nefes animasyonu, çift dokunma titreşimi ve tüm menülerde ikonlu Telegram BottomSheet bütünlüğü."
            },
            {
                    "13.2.2.11",
                    "exteraGram Tarzı Ayar Bağlantıları, Telegram BottomSheet ve Arayüz Cilası",
                    "Tüm TEStgram ayarlarına ve sayfalarına doğrudan kopyalanabilir/paylaşılabilir ayar bağlantıları (https://t.me/stgramSettings?s=...) ve global ayar araması, üst çubukta tek dokunuş sayfa bağlantısı, 4 dengeli kategori + Bağlantılar bölümü, STGRAM Ayarları'ndan doğrudan TEStgram Özellikleri geçişi, ikonlu Telegram BottomSheet editörleri ve cam uyumlu Hero Banner tasarımı."
            },
            {
                    "13.2.2.10",
                    "120Hz Kar Fiziği, Menü Kayma Animasyonları, Yerel Premium & Gerçek Hediye Düzeltmesi",
                    "3 derinlik katmanlı rüzgâr/parıltı kar motoru, ayar listesinde kaydırma esneme hatası giderimi, sohbet STGRAM menüsünde yönlü yatay kayma animasyonu, Yerel Premium yanlış kilitlenme hatasının çözümü ve profil test hediyelerinde gerçek Telegram kataloğu."
            },
            {
                    "13.2.2.9",
                    "Yerel Mesajı Eski Haline Döndürme, Tek Seferlik Bakıldı, 4 Kategorili Menü & Yeni STGRAM İkonları",
                    "Yerel düzenlenen mesajları tek tıkla orijinal haline döndürme, tek seferlik medyayı karşıya bakıldı gösterme (cihazda koruyarak), 4 alt kategorili sohbet STGRAM menüsü ve yeni STGRAM kalkan+uçak uygulama ikon koleksiyonu."
            },
            {
                    "13.2.2.8",
                    "Yerel Premium Stüdyosu, 16 Hesap Göstergesi ve Sohbet ID/Bağlantı Kopyalama",
                    "Telegram uyumlu Yerel Premium Stüdyosu (çizimli 8/16 hesap slot göstergesi, 12 animasyonlu Telegram isim/profil vurgu rengi seçici, yerel emoji statüsü ve renk sıfırlama), Sohbet 3-nokta STGRAM → Sohbet Bağlantısı / ID Kopyala ve kalan tüm ekranlarda kırpılma sıfır cilası."
            },
            {
                    "13.2.2.7",
                    "Telegram Uyumlu Arayüz, Çizimli Başlık Hayaleti, 8/16 Hesap & Premium Düzeltmesi",
                    "TEStgram yanındaki ham hayalet emojisi kaldırılıp gerçek Canvas vektör hayalet çizildi, tüm kartlar native Telegram açık/koyu temasıyla bütünleştirildi, tüm buton ve satırlara yaylı dokunma animasyonu eklendi, maksimum hesap limiti normal 8 / Plus (Premium) 16 olarak düzeltildi, yerel Premium emoji statüsü ve renk kaybolma sorunu tamamen giderildi, kırpılan metinler ve ziyaret geçmişi çakışması düzeltildi."
            },
            {
                    "13.2.2.6",
                    "Hızlı Özellik Geçişi, Hazır Spam Paketleri ve Akıllı Şablonlar",
                    "TEStgram Özellikleri üst çubuğunda Hızlı Özellik Geçişi arama butonu (18 modüle anında ulaşım), Regex Filtreleri'nde tek dokunuşla Hazır Türkçe Reklam/Spam Paketleri ve Hızlı Cevaplarda dinamik {isim}, {tarih}, {saat}, {gun} değişken desteği."
            },
            {
                    "13.2.2.5",
                    "Canlı Kontrol Paneli, Depolama Analizi ve Biçimlendirme Stüdyosu",
                    "TEStgram Ayarları üstünde etkileşimli 3'lü Canlı Durum Kartı (Hayalet / Koruma Skoru / Kasa & Yer İmi), Canvas çok segmentli Veri ve Depolama Analizi ekranı, Sohbet 3-nokta STGRAM → İlk Mesaja Git + Sohbet/DC Kartı ve Metin Araçları içinde Markdown Biçimlendirme Stüdyosu."
            },
            {
                    "13.2.2.4",
                    "NekoGram / OctoGram / Cherrygram Güç Paketi",
                    "Çift Dokunma Özel Aksiyonu (7 mod), Çizimli Hesap / DC & Kayıt Tarihi Tahmin Kartı (Profil 3-nokta ve Mesaj Bilgisi), Bilinmeyen Yeni Özel Sohbetleri Otomatik Sessize Alma, Varsayılan HD Fotoğraf Gönderimi ve tüm TEStgram kartlarını renklendiren Çizimli Tema Paleti Seçici."
            },
            {
                    "13.2.2.3",
                    "Gelişmiş Metin Araçları & Tam Görsel Bütünlük",
                    "Mesaj menüsünde Metin Araçları (Analiz, Link/Etiket Ayıklama, Base64, SHA-256, Temiz Kopyala), Sohbet Özeti TXT Dışa Aktarma, tüm alt ekranlarda çizimli Canvas Hero Banner kartları, Yerel Biyografi editörü ve Çizimli Sürüm Merkezi."
            },
            {
                    "13.2.2.2",
                    "Onay Kalkanı, Yayıncı Modu ve Tarihe Hızlı Atlama",
                    "NekoGram/Cherrygram esintili Onay Kalkanı (Sticker, GIF ve Arama öncesi koruma), Yayıncı Modu (tüm telefon numaralarını maskeleme) ve Sohbet 3-nokta STGRAM → Tarihe Hızlı Atla."
            },
            {
                    "13.2.2.1",
                    "Kalıcı İmza, Çizimli Kar/Vektör Arayüz ve Kasa Kilidi",
                    "Kalıcı güncelleme imzası, gerçek 6 köşeli kar taneleri + 4 çizim parçacık şekli, sıfır ham emoji Canvas vektör motoru, Gizlilik Merkezi puan halkası, Sohbet Kilidi (SHA-256 PIN), Otomatik Yanıtlayıcı, Mesaj Yer İmleri, Hızlı Cevaplar ve Özel Sohbet Notları."
            },
            {
                    "13.2.2",
                    "Yerleşik Çekirdek, NekoGram Detayları ve Yerel Test",
                    "Tamamen yerleşik Hayalet Modu & Casus çekirdeği, tek seferlik medya koruması, NekoGram tarzı Mesaj Bilgisi + JSON Kopyala, avatarlı/kategorili Sohbet Geçmişi, üstte Etiketleyenler paneli, Yerel Profil & Hediye Editörü ve temizlenmiş Yedek/Veri menüsü."
            }
    };

    @Override
    public String getTitle() {
        return "TEStgram Sürüm Merkezi";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "TEStgram v" + BuildVars.BUILD_VERSION_STRING,
                    "Kalıcı imzalı sürüm serisi · exteraGram 13.2.2 (GPL-3.0) tabanlı",
                    "SÜRÜM ZAMAN ÇİZELGESİ",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Geliştirme Zaman Çizelgesi"));
        if (ctx != null) {
            for (int i = 0; i < TIMELINE.length; i++) {
                items.add(UItem.asCustom(ID_CARD_BASE + i, buildTimelineCard(ctx, TIMELINE[i][0], TIMELINE[i][1], TIMELINE[i][2], i == 0, i == TIMELINE.length - 1)).setTransparent(true));
            }
        }
        items.add(UItem.asHeader("Topluluk ve Eklenti Deposu"));
        items.add(UItem.asButton(
                ID_COMMUNITY,
                StgramDrawables.createIcon(StgramDrawables.ICON_SHIELD, Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4), 22),
                "STGRAM Güncelleme Kanalı (@stgramua) — Kanalı Aç"
        ));
        items.add(UItem.asShadow("Paket: testgram.com · 6 özel eklenti STturkiye/STGRAM-plugins deposunda ayrı yönetilir."));
    }

    private View buildTimelineCard(Context ctx, String version, String title, String desc, final boolean isFirst, final boolean isLast) {
        final int accent = isFirst
                ? Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)
                : Theme.getColor(Theme.key_featuredStickers_addButton);
        final int lineCol = Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.30f);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(4), AndroidUtilities.dp(14), AndroidUtilities.dp(6));

        View timelineGutter = new View(ctx) {
            private final Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);

            {
                lp.setColor(lineCol);
                lp.setStrokeWidth(AndroidUtilities.dp(2));
                dp.setColor(accent);
                gp.setColor(Theme.multAlpha(accent, 0.25f));
            }

            @Override
            protected void onDraw(Canvas canvas) {
                float cx = getWidth() * 0.5f;
                float cy = AndroidUtilities.dp(20);
                if (!isFirst) canvas.drawLine(cx, 0, cx, cy, lp);
                if (!isLast) canvas.drawLine(cx, cy, cx, getHeight(), lp);
                canvas.drawCircle(cx, cy, AndroidUtilities.dp(9), gp);
                canvas.drawCircle(cx, cy, AndroidUtilities.dp(5), dp);
            }
        };
        row.addView(timelineGutter, LayoutHelper.createLinear(24, -1, 0, 0, 0, 10, 0));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(0.75f)), Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        TextView verPill = new TextView(ctx);
        verPill.setText("v" + version + (isFirst ? " · GÜNCEL" : ""));
        verPill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        verPill.setTypeface(AndroidUtilities.bold());
        verPill.setTextColor(accent);
        card.addView(verPill);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(titleTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 4));

        TextView descTv = new TextView(ctx);
        descTv.setText(desc);
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        descTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        card.addView(descTv);
        card.setClickable(true);
        card.setForeground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 14, 14));

        row.addView(card, LayoutHelper.createLinear(0, -2, 1f));
        return row;
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_COMMUNITY && getParentActivity() != null) {
            Browser.openUrl(getParentActivity(), "https://t.me/stgramua");
        }
    }
}
