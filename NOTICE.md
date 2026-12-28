# Açık Kaynak Telif ve Lisans Bildirimleri (NOTICE)

**TEStgram** (`testgram.com`), [GNU General Public License v3.0](LICENSE) ve [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md) hükümleri uyarınca dağıtılan bağımsız, açık kaynaklı bir Android Telegram istemcisidir.

> **Bağımsız Sürüm Beyanı (`ADDITIONAL_TERMS.md` §2 & §3 ve GPL-3.0 §5):**
> TEStgram, aşağıda belirtilen açık kaynak projelerin değiştirilmiş bir türev çalışmasıdır (fork). Resmi bir **exteraGram** veya **Telegram** ürünü değildir; orijinal yazarlar veya kuruluşlar tarafından onaylandığı, desteklendiği ya da temsil edildiği iddia edilmez. `exteraGram` adı yalnızca `ADDITIONAL_TERMS.md` Bölüm 1 kapsamındaki yasal kaynak atfı yükümlülüğünü doğru biçimde yerine getirmek amacıyla anılmaktadır.

---

## 1. Telegram for Android

- **Kaynak Kod Deposu:** https://github.com/DrKLO/Telegram
- **Telif Hakkı:** Copyright (c) 2013–2026 Nikolai Kudashov, Telegram FZ-LLC ve katkıcıları.
- **Lisans:** GNU General Public License v2.0 veya sonraki sürümleri / GNU GPL v3.0 ([LICENSE](LICENSE)).

---

## 2. exteraGram for Android

- **Kaynak Kod Deposu:** https://github.com/exteraSquad/exteraGram
- **Telif Hakkı:** Copyright (c) 2022–2026 `@exteraGram` ve katkıcıları.
- **Lisans:** GNU General Public License v3.0 veya sonraki sürümleri ([LICENSE](LICENSE)) ile birlikte depoda yer alan Ek Şartlar ([ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md)).
- **Kapsanan Bileşenler:** `com.exteragram.messenger` paketi, `plugins-pysdk` Python eklenti altyapısı, Material You / arayüz bileşenleri ve depo genelindeki exteraGram değişiklikleri.

```text
This project is based on the source code of exteraGram for Android
(https://github.com/exteraSquad/exteraGram).

Copyright @exteraGram, 2022-2026
Licensed under the GNU GPL v. 3 or later, with the additional terms
in ADDITIONAL_TERMS.md at the root of the repository.
```

---

## 3. re:extera Yerel Çekirdek Bileşenleri

- **Paket Alanı:** `ni.shikatu.re_extera.*`
- **Telif ve Atıf:** Orijinal `re:extera` açık kaynak geliştiricilerine ve katkıcılarına saygıyla atfedilmiştir; TEStgram kapsamında yerel Java/Kotlin mimarisine uyarlanmış, güvenlik sertleştirmeleri ve yeni kullanıcı arayüzü modülleriyle genişletilmiştir.
- **Lisans:** GNU General Public License v3.0 ([LICENSE](LICENSE)).

---

## 4. Başlıca Üçüncü Taraf Açık Kaynak Kütüphaneleri

TEStgram derlemesinde yer alan başlıca açık kaynak bileşenleri kendi orijinal lisans koşulları altında kullanılmaktadır:

- **AndroidX & AndroidX Biometric (`androidx.biometric:biometric`):** Copyright (c) The Android Open Source Project — *Apache License 2.0*.
- **Kotlin Standard Library & Kotlinx Coroutines / Serialization:** Copyright (c) JetBrains s.r.o. — *Apache License 2.0*.
- **OkHttp & Retrofit (`com.squareup.okhttp3`, `com.squareup.retrofit2`):** Copyright (c) Square, Inc. — *Apache License 2.0*.
- **Markwon (`io.noties.markwon`):** Copyright (c) Dimitry Ivanov — *Apache License 2.0*.
- **Vosk Android Offline Speech Recognition (`com.alphacephei:vosk-android`):** Copyright (c) Alpha Cephei Inc. — *Apache License 2.0*.
- **Chaquopy Python SDK for Android (`com.chaquo.python`):** Copyright (c) Chaquo Ltd — *MIT / Apache License 2.0*.
- **LSPlant & ShadowHook (`org.lsposed.lsplant`, `com.bytedance.android:shadowhook`):** İlgili yazarların *LGPL-3.0 / MIT* açık kaynak lisansları altında kullanılmaktadır.
- **BoringSSL, FFmpeg, WebRTC, libvpx, dav1d, SQLite:** `TMessagesProj/jni/third_party` altında kendi orijinal açık kaynak lisanslarıyla yer almaktadır.
