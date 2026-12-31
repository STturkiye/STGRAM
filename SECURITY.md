# Güvenlik Politikası ve Mimari Özeti (SECURITY)

Bu belge, **TEStgram** (`testgram.com`) istemcisinin yerel veri koruma mimarisini, kriptografik standartlarını ve güvenlik açığı bildirim (responsible disclosure) sürecini açıklar.

---

## 1. Desteklenen Sürümler

Güvenlik yamaları aktif geliştirme serisi üzerindeki en güncel yayın adayına ve kararlı sürüme uygulanır:

| Sürüm Serisi | Paket Kimliği | Durum |
|---|---|---|
| **`13.2.2.31+` (`v1.0` serisi)** | `testgram.com` | **Aktif Güvenlik Desteği** |
| `< 13.2.2.31` (Eski test yapıları) | `testgram.com` / eski test paketleri | Desteklenmiyor (Güncellenmesi önerilir) |

---

## 2. Güvenlik ve Gizlilik Mimarisi

### A. Kalıcı İmza ve Güncelleme Bütünlüğü
- Resmi TEStgram APK paketleri kalıcı anahtar deposu (`CN=TEStgram, OU=STturkiye`, `APK Sig Block 42`) ile imzalanır.
- **Resmi İmza Sertifikası Parmak İzi (SHA-256):** `70:3C:92:64:2A:E1:59:28:7E:B3:DE:63:05:C7:4D:81:B3:7C:00:69:14:D4:DE:BB:3D:24:4A:48:9D:68:F4:35`
- Android paket yöneticisi, farklı bir anahtarla imzalanmış değiştirilmiş APK'ların mevcut kurulumun üzerine yüklenmesini işletim sistemi düzeyinde reddeder (`keytool -printcert -jarfile TEStgram.apk` komutuyla doğrulanabilir).

### B. Sohbet Kasası (`ChatVaultFragment`) ve Yerel Kilit İzolasyonu
- **PIN ve Kaba Kuvvet Koruması:** Kasa PIN doğrulaması rastgele salt destekli kriptografik özetleme ve ardışık hatalı girişlerde geçici kilitleme (lockout) mekanizmasıyla korunur.
- **Donanım Destekli Biyometrik Doğrulama:** Android `androidx.biometric.BiometricPrompt` entegrasyonu ile cihazın güvenli donanım katmanı üzerinden parmak izi veya yüz doğrulaması desteklenir; başarısızlık veya iptal durumunda PIN doğrulamasına güvenli geçiş yapılır.
- **Görünüm ve Dışa Aktarma Koruması:** Kilitli bir sohbet açıldığında doğrulama tamamlanana kadar içerik katmanı anında gizlenir (`View.INVISIBLE`). Oturum kilidi açılmamış sohbetlerin `ChatLogExporter` üzerinden HTML/TXT olarak dışa aktarılması engellenir.
- **Yedek İzolasyonu:** `stgram_vault_*` anahtarları düz ayar dışa aktarımlarından otomatik olarak hariç tutulur; böylece yedek dosyası üzerinden kasa kilidinin sıfırlanması veya atlanması önlenir.

### C. Parola Korumalı AES-256-GCM Yedekleme (`BackupCryptoHelper`)
- Kullanıcılar `.stgram` yedeklerini parola korumalı olarak şifreleyebilir (`STGRAM_ENC_V1:` biçimi).
- Anahtar türetimi **`PBKDF2WithHmacSHA256`** (`100.000` iterasyon, `16-byte` `SecureRandom` salt) ile 256-bit olarak gerçekleştirilir; türetilen geçici anahtar dizileri işlem sonunda bellekte sıfırlanır (`Arrays.fill(..., 0)`).
- Şifreleme ve bütünlük doğrulaması **`AES/GCM/NoPadding`** (`12-byte` `SecureRandom` IV ve `128-bit` GCM kimlik doğrulama etiketi) ile sağlanır; değiştirilmiş veya bozulmuş yedek dosyaları şifre çözme aşamasında reddedilir.
- Yedek içe aktarımlarında (`Settings.importAllSettingsJson`) maksimum dosya boyutu, anahtar sayısı ve değer uzunluğu sınırlandırılarak bellek tüketimi (DoS) riskleri engellenir.

### D. RAM-İçi Maskeli MTProto Tanı Koklayıcısı (`PacketRingBuffer`)
- Geliştirici Araçları altındaki MTProto RPC koklayıcısı **varsayılan olarak kapalıdır** ve yalnızca uçucu bellekte (150 elemanlık dairesel RAM tamponu) çalışır; diske paket günlüğü yazmaz.
- `TL_auth_*` kimlik doğrulama istekleri ve parola içeren RPC parametreleri tamamen maskelenir (`{"redacted": "auth/sensitive"}`).
- `password`, `hash`, `srp`, `code`, `phone`, `token`, `secret`, `api_hash`, `email`, `auth_key`, `salt`, `bytes` gibi hassas alan adları otomatik olarak `"[REDACTED]"` değerine dönüştürülür.

### E. Çökme Döngüsü Koruması (`SafeModeGuard`) ve Çıktı Güvenliği
- **SafeModeGuard:** Uygulama açılışının ilk 10 saniyesi içinde ardışık 2 yakalanmamış çökme tespit edilirse, bir sonraki açılışta yerel kanca köprüsü (`InuHookBridge`) otomatik olarak devre dışı bırakılır ve kullanıcıya kurtarma seçenekleri sunulur.
- **HTML XSS Koruması:** Sohbet ve silinen mesaj HTML dışa aktarımlarında (`ChatLogExporter`) tüm kullanıcı metinleri `<`, `>`, `&`, `"` ve `'` (`&#39;`) karakterlerine karşı kaçışlanarak (escaping) statik raporlarda betik enjeksiyonu (XSS) engellenir.
- **Sıfır İstenmeyen Arka Plan İzleme:** Sohbet ziyaret geçmişi (`track_chat_visits`), sohbet istatistikleri (`track_chat_stats`) ve Laboratuvar Modu (`lab_mode_enabled`) varsayılan olarak kapalıdır.

---

## 3. Sorumlu Güvenlik Açığı Bildirimi (Responsible Disclosure)

TEStgram'da bir güvenlik veya gizlilik açığı tespit ederseniz, kullanıcıları riske atmamak için lütfen açığı **herkese açık bir tartışma veya genel issue olarak paylaşmadan önce** aşağıdaki adımları izleyin:

1. **Bildirim Kanalı:** Resmi güncelleme ve geliştirici iletişim kanalı olan [`@stgramua`](https://t.me/stgramua) üzerinden geliştirici ekibine doğrudan ulaşın.
2. **Eklenecek Bilgiler:**
   - Etkilenen sürüm numarası (`Hakkında, Lisans ve Yol Haritası > Tanı Özeti Kopyala` çıktısı; kişisel veri içermez),
   - Sorunun bulunduğu sınıf/bileşen ve yeniden üretme (reproduction) adımları,
   - Varsa etki analizi ve önerilen çözüm yaklaşımı.
3. **Yanıt ve Çözüm Süreci:** Bildirimler öncelik derecesine (`P0 Kritik` / `P1 Yüksek` / `P2 Orta`) göre incelenir, doğrulanan güvenlik yamaları kalıcı imzalı ara sürümle yayınlanır ve sürüm notlarında (bildiren kişinin tercihi doğrultusunda) teşekkür atfı yapılır.
