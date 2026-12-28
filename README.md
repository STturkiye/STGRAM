<p align="center">
  <img src="TMessagesProj/src/main/res-appicons/mipmap-xxxhdpi/ic_launcher.webp" width="96" alt="TEStgram">
</p>

<h1 align="center">TEStgram</h1>

<p align="center">
  <strong>Gizlilik, hız, şeffaf yerel koruma ve temiz Telegram tema uyumu odaklı açık kaynak Android istemcisi.</strong><br>
  <a href="https://github.com/exteraSquad/exteraGram">exteraGram 13.2.2</a> ve <a href="https://github.com/DrKLO/Telegram">Telegram for Android</a> açık kaynak çekirdeği üzerine inşa edilmiştir.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/S%C3%BCr%C3%BCm-13.2.2.25%20(v1.0%20RC)-1f6feb?style=for-the-badge" alt="Sürüm">
  <img src="https://img.shields.io/badge/Paket-testgram.com-6f42c1?style=for-the-badge" alt="Paket">
  <img src="https://img.shields.io/badge/Mimari-Full%20ARM64%20(Python%203.11)-2ea44f?style=for-the-badge" alt="Mimari">
  <a href="https://t.me/SMETPLHB"><img src="https://img.shields.io/badge/Topluluk-%40SMETPLHB-0088cc?style=for-the-badge" alt="Topluluk"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/Lisans-GPL--3.0-d73a49?style=for-the-badge" alt="Lisans"></a>
</p>

---

## Proje Özeti ve Kimlik

**TEStgram**, resmi Telegram ve exteraGram uygulamalarıyla aynı cihazda **yan yana kurulabilen** (`testgram.com`), kalıcı imzalı (`APK Sig Block 42`) ve tüm ek yetenekleri harici betik indirmeden doğrudan derlenmiş yerel Java/Kotlin çekirdeğinde barındıran bağımsız bir açık kaynak Telegram istemcisidir.

| Bileşen | Değer | Açıklama |
|---|---|---|
| **Uygulama Adı** | `TEStgram` | Sıfır ham emoji, %100 `Theme.key_*` uyumlu Canvas vektör arayüz |
| **Paket Kimliği** | `testgram.com` | Resmi Telegram ve exteraGram ile çakışmadan yan yana kurulum |
| **Yayın Adayı Sürümü** | `13.2.2.25` (`v1.0 RC`) | Kalıcı imza ile veri kaybı olmadan doğrudan üzerine güncelleme |
| **Çekirdek Tabanı** | `exteraGram 13.2.2 Full` | Telegram 13.2.2 + Python 3.11 eklenti motoru (`plugins-pysdk`) + yerel çekirdek |
| **Topluluk ve Katalog** | [`@SMETPLHB`](https://t.me/SMETPLHB) | Resmi duyuru, eklenti kataloğu ve geri bildirim kanalı |
| **Lisans ve Uyum** | [GPL-3.0](LICENSE) + [Ek Şartlar](ADDITIONAL_TERMS.md) | Tam açık kaynak atıfları için bkz. [`NOTICE.md`](NOTICE.md) ve [`SECURITY.md`](SECURITY.md) |

---

## Mimari Akış

```mermaid
flowchart LR
    A["Telegram for Android (GPL)"] --> B["exteraGram 13.2.2 Full Altyapısı"]
    B --> C["Python 3.11 Eklenti SDK + Yerleşik AI / STT"]
    C --> D["TEStgram Yerel Çekirdek (testgram.com)"]
    D --> E["Gizlilik, Biyometrik Kasa & AES-256-GCM Yedek"]
    E --> F["SafeModeGuard + Kalıcı İmza (v1.0 Yayın Adayı)"]
```

---

## 1. TEStgram v1.0 (`13.2.2.25`) — Kararlı (Stable) Özellikler

| Kategori | Öne Çıkan Özellikler | Durum | Varsayılan |
|---|---|---|---|
| **Gizlilik ve Hayalet Çekirdeği** | Hayalet Modu (okundu, yazıyor/ses kaydediyor, çevrimiçi ve hikâye izleme gizleme), sunucu okunma takipli **Mesajı Oku** (`ServerReadTracker`), Tek Tıkla Mod & Makro Merkezi (`Tam Gizlilik`, `Yayıncı`, `Gece/Odak`, `Dengeli`), Odak & Uyku Zamanlayıcısı | `[Kararlı]` | Kullanıcı Kontrolünde |
| **Mesaj, Fark (Diff) ve Medya Koruması** | Silinen Mesaj Koruması (canlı arama, medya/metin filtresi, sıralama, HTML/TXT dışa aktarma), **Düzenleme Geçmişi Kelime Farkı (`WordDiffHighlighter`)** (silinen/eklenen kelimeleri renkli vurgulama), Tek Seferlik / Süreli Medya BLOB Koruması | `[Kararlı]` | Açık |
| **Kasa, Kalkanlar ve Güvenlik** | **Biyometrik + Korumalı PIN Sohbet Kasası (`ChatVaultFragment`)** (parmak izi/yüz açma, oto-kilit süresi, hatalı giriş koruması), **Onay Kalkanı v2** (Sticker, GIF, Arama, Sesli/Yuvarlak Video Not onayı ve varsayılan "Herkesten Sil" tercihi), Gizlilik Merkezi (`FLAG_SECURE` kontrolü, ekran görüntüsü bildirim engeli), Yayıncı Modu (telefon numarası maskeleme) | `[Kararlı]` | İsteğe Bağlı |
| **Filtreleme ve Anti-Spam** | Regex Reklam/Spam Filtresi (hazır Türkçe paketler + filtrelenen mesaj günlüğü), Kullanıcı/Sohbet Shadowban, Kişi ve Sohbet İstisna Listeleri, Bilinmeyen Yeni Özel Sohbetleri Otomatik Sessize Alma | `[Kararlı]` | İsteğe Bağlı |
| **Sohbet ve Günlük Verimlilik** | Akıllı Okunmamış Merkezi, Kelime Alarmı & Avcısı, Sohbet & Kanal Temizlik Asistanı, Hızlı Cevaplar (`{isim}`, `{saat}`, `{tarih}`, `{gun}` şablonlu), Otomatik Yanıtlayıcı, Mesaj Yer İmleri, Özel Yerel Sohbet Notları, Ücretsiz 7 Dil Hızlı Çeviri, Alıntısız İlet, Tarihe / İlk Mesaja Atla, Link & Etiket Toplayıcı | `[Kararlı]` | Hazır |
| **Görünüm, Tema ve Hesap** | 120Hz 3 Katmanlı Canvas Parçacık Motoru (sıfır ham emoji, %100 `Theme.key_*` Açık/Koyu/Monet uyumu), Orijinal Liquid Glass 3-Nokta Alt Menüsü, **8 Normal / 16 Premium** Hesap Slotu, `https://t.me/stgramSettings?s=...` Derin Ayar Bağlantıları | `[Kararlı]` | Açık |
| **exteraGram Full Yetenekleri** | Python 3.11 Eklenti Motoru (`plugins-pysdk`), Yerleşik Yapay Zeka Asistanı, Cihaz İçi Ses-Metin (Vosk STT), Çoklu Çeviri Sağlayıcıları, WebView AdBlock ve CameraX Desteği | `[Kararlı]` | Yerleşik |
| **Şifreli Yedekleme ve Kararlılık** | **AES-256-GCM Parola Korumalı `.stgram` Yedekleme (`BackupCryptoHelper`)** ve düz JSON yedek desteği, Otomatik SQLite Temizleyici (`Auto-Prune` + `VACUUM`), Çok Segmentli Depolama Analizi, Ardışık Çökme Koruması (`SafeModeGuard`), Uygulama İçi Hakkında/Lisans/Yol Haritası Merkezi | `[Kararlı]` | Açık |

---

## 2. Opt-In Analiz, Laboratuvar ve Geliştirici Müfettişi (Varsayılan Kapalı)

Pil ömrünü, sıfır arka plan I/O prensibini ve sade günlük menü deneyimini korumak için aşağıdaki ileri düzey modüller **varsayılan olarak kapalı** gelir; yalnızca kullanıcı istediğinde açılır:

| Modül | Kapsam ve İşlev | Neden Varsayılan Kapalı? | Etkinleştirme Yolu |
|---|---|---|---|
| **Sohbet Ziyaret & İstatistik Kaydı** | Avatarlı Sohbet Ziyaret Geçmişi, En Çok Yazanlar Canvas Dağılım Grafiği, Seri Spam Analizi ve Hesap/DC Kayıt Tarihi Tahmin Kartı | Arka plan SQLite yazma yükünü sıfırda tutmak için | `TEStgram Özellikleri > Sohbetler > Arka Plan Kayıtları` |
| **Laboratuvar / Test Modu** | Yerel Mesaj Düzenleme (`.tlbin` snapshot ile tek tıkla orijinale döndürme), Yerel Profil, Yıldız ve Hediye Katalog Önizlemesi | Yalnızca yerel arayüz testi içindir; kapalıyken sohbet menülerini kalabalıklaştırmaz | `TEStgram Özellikleri > Sohbetler > Laboratuvar Modu` |
| **DevInspectorSuite** | Sürüklenebilir VoIP P2P/Relay Telemetri HUD'u, 150 Paketlik RAM-İçi Maskeli MTProto RPC Koklayıcı, DC1–DC5 TCP:443 Gecikme Matrisi & Medya Worker Çarpanı, `TL_initConnection` İstemci Kimliği Simülatörü ve Komut Konsolu | Ağ/protokol analizi ve geliştirici hata ayıklama aracıdır | `TEStgram Özellikleri > Geliştirici ve Mini Araçlar` |

---

## 3. Güncelleme Takvimli Resmi Yol Haritası (`v1.0 → v2.0`)

| Sürüm Hedefi | Planlanan Dönem | Ana Odak | Kapsamdaki Başlıca Yenilikler | Durum |
|---|---|---|---|---|
| **v1.0 (`13.2.2.25`)** | **İlk Resmi Yayın Adayı** | **Güvenlik, Cila ve Lisans Uyumu** | Güvenlik sertleştirmeleri, Düzenleme Geçmişi Kelime Farkı (Diff), Biyometrik Kasa, AES-256-GCM Şifreli `.stgram` Yedeği, Onay Kalkanı v2, Uygulama İçi Lisans & Yol Haritası Merkezi | `[Yayın Adayı]` |
| **v1.1 (`13.2.2.3x`)** | **Yayın + 2–3 Hafta** | **Görsel Kimlik & OTA Güncelleyici** | Özgün Canvas / `AnimatedVectorDrawable` açılış animasyonu, Android 13+ Monochrome/Themed adaptif ikon seti, imza doğrulamalı Uygulama İçi OTA Güncelleyici, Sohbet İçi Mini Hızlı Çubuk | `[Planlandı]` |
| **v1.2 (`13.2.2.4x`)** | **Yayın + 6–8 Hafta** | **Akıllı Otomasyon & Grup Yönetimi** | Tekrarlayan/Şablonlu Akıllı Yerel Mesaj Planlayıcı, Sohbet Başına İnce Hayalet Matrisi, Sesli Mesajlarda Sessizlik Atlama (Silence Skip), Grup Anti-Raid Moderasyon Paketi | `[Planlandı]` |
| **v2.0 (`13.4.6+` Tabanı)** | **Üst Akım Göç Fazı** | **Yeni Nesil Telegram Çekirdek Geçişi** | Güncel resmi Telegram ve exteraGram üst akımına (`mtproto-engine`, `WebRTC m159`, yenilenmiş JNI katmanı) kalıcı imzayı ve `.stgram` yedek uyumluluğunu koruyarak tam geçiş | `[Uzun Vadeli Hedef]` |

---

## Güvenlik ve Gizlilik Mimarisi

- **Şifreli Yerel Yedekleme:** `.stgram` yedekleri `PBKDF2WithHmacSHA256` (100.000 iterasyon, 16-byte rastgele salt) + `AES-256-GCM` (12-byte IV, 128-bit doğrulama etiketi) ile şifrelenebilir; kasa PIN/kilit anahtarları düz ayar dışa aktarımlarından otomatik olarak hariç tutulur.
- **Kasa ve Dışa Aktarma İzolasyonu:** Kilitli sohbetler açılış anında görünüm katmanında gizlenir (`View.INVISIBLE`), biyometrik doğrulama veya PIN çözülmeden sohbet raporu dışa aktarılamaz ve ardışık hatalı PIN girişlerinde geçici bekleme uygulanır.
- **Maskeli RAM-İçi Tanı:** Geliştirici MTProto koklayıcısı varsayılan kapalıdır, diske yazmaz ve `TL_auth_*` istekleri ile parola/kod/hash/telefon/token alanlarını otomatik olarak `[REDACTED]` maskeler.
- **Otomatik Kurtarma (`SafeModeGuard`):** Uygulama açılışının ilk 10 saniyesinde ardışık 2 beklenmeyen çökme yaşanırsa bir sonraki açılışta tüm kancalar otomatik devre dışı bırakılarak kullanıcı verilerine güvenli erişim korunur.

Detaylı güvenlik mimarisi ve sorumlu bildirim politikası için [`SECURITY.md`](SECURITY.md) belgesini inceleyin.

---

## Açık Kaynak Atıfları ve Yasal Lisans Uyumu

**TEStgram** (`testgram.com`), aşağıdaki açık kaynak projeleri temel alınarak **[GNU General Public License v3.0](LICENSE)** ve **[exteraGram Ek Şartları (`ADDITIONAL_TERMS.md`)](ADDITIONAL_TERMS.md)** kapsamında geliştirilen **bağımsız ve değiştirilmiş** bir sürümdür:

- **exteraGram for Android:** [https://github.com/exteraSquad/exteraGram](https://github.com/exteraSquad/exteraGram) — Copyright `@exteraGram`, 2022–2026 (`ADDITIONAL_TERMS.md` §1–§3 kapsamında açıkça atfedilmiştir).
- **Telegram for Android:** [https://github.com/DrKLO/Telegram](https://github.com/DrKLO/Telegram) — Copyright Nikolai Kudashov & Telegram FZ-LLC.
- **re:extera Yerel Çekirdek Bileşenleri ve Üçüncü Taraf Kütüphaneler:** Tam telif ve lisans listesi için [`NOTICE.md`](NOTICE.md) dosyasına bakınız.

> **Önemli Yasal Beyan (`ADDITIONAL_TERMS.md` §2 & §3):** TEStgram bağımsız bir açık kaynak çatalıdır (fork); resmi bir **exteraGram** veya **Telegram** ürünü değildir ve bu projelerin yazarları tarafından onaylandığı veya desteklendiği iddia edilmez.

---

## Topluluk ve İletişim

- **Resmi Duyuru, Eklenti ve Topluluk Kanalı:** [https://t.me/SMETPLHB](https://t.me/SMETPLHB) (`@SMETPLHB`)
- **Güvenlik ve Hata Bildirimleri:** [`SECURITY.md`](SECURITY.md) yönergelerini izleyerek `@SMETPLHB` üzerinden veya depo hata takipçisinden iletebilirsiniz.
