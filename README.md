<p align="center">
  <img src="TMessagesProj/src/main/res-appicons/mipmap-xxxhdpi/ic_launcher.webp" width="96" alt="STGRAM">
</p>

<h1 align="center">STGRAM (exteraGram Tabanlı Test Sürümü)</h1>

<p align="center">
  <strong>Test amaçlı STGRAM oluşturuluyor — çok yakında sizlerle!</strong><br>
  exteraGram (Full) altyapısı üzerine inşa edilen, özelleştirilebilir ve eklenti destekli Android Telegram istemcisi.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Durum-Test%20A%C5%9Famas%C4%B1nda-orange?style=for-the-badge" alt="Durum">
  <img src="https://img.shields.io/badge/S%C3%BCr%C3%BCm-Yak%C4%B1nda%20Gelecek-blue?style=for-the-badge" alt="Yakında">
  <img src="https://img.shields.io/badge/Paket-extera.stgram.com-6f42c1?style=for-the-badge" alt="Paket Adı">
  <img src="https://img.shields.io/badge/Editions-Full%20(Python%20Eklentili)-2ea44f?style=for-the-badge" alt="Full Sürüm">
  <img src="https://img.shields.io/badge/Destek%20Kanal%C4%B1-Yak%C4%B1nda%20A%C3%A7%C4%B1lacak-yellow?style=for-the-badge" alt="Destek">
  <a href="LICENSE"><img src="https://img.shields.io/badge/Lisans-GPL--3.0-red?style=for-the-badge" alt="Lisans"></a>
</p>

---

## Proje Durumu

> **Bilgilendirme:** Bu depo şu anda **aktif test ve geliştirme aşamasındadır**. Resmi sürümler (Releases) henüz herkese açık olarak yayınlanmamıştır; testler, güvenlik yapılandırmaları ve özel ayarlar tamamlandıktan sonra ilk kararlı sürüm paylaşılacaktır.

| Bileşen | Durum | Açıklama |
|---|---|---|
| **Uygulama Adı** | Hazır | `STGRAM` |
| **Paket Adı** | Hazır | `extera.stgram.com` (Resmi Telegram & exteraGram ile yan yana kurulabilir) |
| **Sürüm Tipi** | Testte | `Full` (Python 3.11 eklenti motoru dahil, `arm64-v8a`) |
| **Güvenlik & Özel Ayarlar** | Planlanıyor | İlk testlerden sonra gizlilik ve güvenlik ayarları yapılandırılacak |
| **Destek & Topluluk Yeri** | Yakında | Resmi STGRAM Destek Grubu ve Duyuru Kanalı yakında açılacak |
| **İlk Kararlı Yayın** | Yakında | Test süreci tamamlandığında GitHub Releases üzerinden yayınlanacak |

---

## Neler Olacak? (Planlanan & Mevcut Özellikler)

- **Python Eklenti Desteği (`Full` Sürüm):** Uygulamaya özel Python eklentileri yükleyebilme, eklenti ayarları ve SDK desteği (`plugins-pysdk`).
- **Bağımsız Paket Yapısı (`extera.stgram.com`):** Cihazdaki diğer Telegram istemcilerini silmeden yan yana kurulum ve test imkânı.
- **Modern Arayüz & Kişiselleştirme:** Material You temaları, özel simge paketleri, alternatif uygulama ikonları ve gelişmiş sohbet görünümü ayarları.
- **Güvenlik & Gizlilik İyileştirmeleri (Yakında):** Test aşamasının ardından eklenecek özel güvenlik kontrolleri, varsayılan gizlilik profilleri ve kararlılık güncellemeleri.
- **Topluluk & Destek Merkezi (Yakında):** Geri bildirim, hata bildirimi, tema/eklenti paylaşımı ve kullanıcı desteği için özel destek kanalı ve grubu açılacak.

---

## Mimari & Geliştirme Akışı

```mermaid
flowchart LR
    A["Telegram Açık Kaynak Çekirdeği"] --> B["exteraGram 13.2.2 Full Altyapısı"]
    B --> C["Python Eklenti Motoru & Material You"]
    C --> D["STGRAM Özelleştirme (extera.stgram.com)"]
    D --> E{"Test Aşaması"}
    E -->|Geri Bildirim| F["Güvenlik & Özel Ayarlar"]
    F --> G["Destek Kanalı & Topluluk Açılışı"]
    G --> H["İlk Kararlı Yayın (Yakında)"]
```

---

## Geliştirme İlerleme Grafiği

```mermaid
pie showData
    title STGRAM Hazırlık Süreci (%)
    "Altyapı & Paket Yapılandırması (Tamamlandı)" : 35
    "CI Derleme & İlk Testler (Aktif)" : 25
    "Güvenlik & Özel Ayarlar (Sırada)" : 20
    "Destek Yeri & Topluluk (Yakında)" : 10
    "İlk Kararlı Sürüm Yayını (Yakında)" : 10
```

---

## Yol Haritası

```mermaid
gantt
    title STGRAM Geliştirme Yol Haritası
    dateFormat  YYYY-MM-DD
    section Faz 1 - Altyapı
    Paket Adı ve İsimlendirme (extera.stgram.com) :done, p1, 2026-12-21, 3d
    Otomatik Full ARM64 Derleme Hattı            :active, p2, 2026-12-24, 2d
    section Faz 2 - Test & Güvenlik
    Cihaz İçi Test Süreci                        :p3, after p2, 5d
    Güvenlik & Özel Ayarların Eklenmesi          :p4, after p3, 5d
    section Faz 3 - Topluluk & Yayın
    Destek Kanalı ve Topluluk Açılışı            :p5, after p4, 3d
    İlk Herkese Açık Sürüm (Release)             :milestone, after p5, 1d
```

---

## Destek & İletişim (Yakında Açılacak)

- **Duyuru Kanalı:** *Yakında açılacak*
- **Destek & Yardım Grubu:** *Yakında açılacak*
- **Hata Bildirimleri:** Test süreci tamamlandığında GitHub Issues ve destek grubu üzerinden kabul edilecektir.

---

## Kaynak & Lisans

Bu proje [exteraGram](https://github.com/exteraSquad/exteraGram) ve [Telegram for Android](https://github.com/DrKLO/Telegram) açık kaynak kodları temel alınarak geliştirilmektedir.

[GNU General Public License v3.0](LICENSE) ve [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md) koşulları geçerlidir.
