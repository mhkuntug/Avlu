# Avlu — Görsel Geliştirme İlerleme ve Devir Kaydı

**Başlangıç:** 26 Aralık 2026  
**Kapsam:** Görsel yenileme (G1–G13). Eski geliştirme paketlerini değiştirmez.  
**Tasarım referansı:** [AVLU_GORSEL_GELISTIRME_README.md](AVLU_GORSEL_GELISTIRME_README.md)  
**Varlık referansı:** [AVLU_ASSETS.md](AVLU_ASSETS.md)

Bu dosya AI Studio, Antigravity, GPT/Codex ve diğer geliştiriciler arasında bağlamı korumak içindir. Bir teknik uygulama reçetesi değildir. Güncel proje kodu, Git geçmişi ve test sonuçları esas alınır. Tasarım rehberindeki kullanıcı kararları korunarak daha verimli uygulama yöntemleri seçilebilir.

## 1. Güncel durum

- **Son doğrulanan karar:** Kotlin/OpenGL motoru korunacak; Unity/Godot geçişi yapılmayacak.
- **Öncelikli sıradaki iş:** G1 prototipini CI, emülatör ve gerçek cihazda doğrulamak.
- **Başlangıç durumu:** GitHub `main` (`aba75024`) üzerinden G1 kaynak incelemesi yapıldı. Gerçek cihaz sonuçları henüz doğrulanmadı. Diğer aşamaların durumu yeni görsel planın takip durumudur.
- **İncelenen kaynak:** `main` / `aba75024f46b791775a685e693b56b7dc7f7d561`.
- **En son APK/test:** Henüz kaydedilmedi.
- **Bilinen engeller:** Henüz bu plan kapsamında doğrulanmadı.

### Durum işaretleri

- **İncelenecek:** Güncel kodla karşılaştırılmadı.
- **Hazır:** Kapsam ve bağımlılıklar belirlendi.
- **Devam ediyor:** Aktif çalışma var.
- **Test bekliyor:** Uygulama var, belirtilen kontroller tamamlanmadı.
- **Engelli:** İlerlemek için bağımlılık, karar veya erişim gerekli.
- **Tamamlandı:** Aşama kapsamı ve gerekli testler doğrulandı; kanıt kayıtlı.
- **Ertelendi:** Gerekçesi ve devam koşulu kayıtlı.

## 2. Aşama tablosu

Tercih edilen ortamlar esnektir; kota, erişim, mevcut iş ve uzmanlığa göre herhangi bir geliştirici devralabilir.

| ID | Hedef | Önerilen ortam | Durum | Devralınacak iş / doğrulama |
|---|---|---|---|---|
| G1 | Doku, shader, ortak malzeme altyapısı | Antigravity / GPT | Test bekliyor | Harici doku atlası prototipi ve debug örneği mevcut; CI ve gerçek cihaz görsel/perf. testi gerekli. |
| G2 | Texture Pack entegrasyonu | Antigravity | İncelenecek | Seçilen yüzeyler, malzeme ve renk uyumu, doğal doku tekrarı. |
| G3 | GLTF/GLB yükleme ve önbellek | Antigravity / GPT | İncelenecek | Örnek model, materyal, ölçek/pivot, kaynak yaşam döngüsü. |
| G4 | Çevresel 3D Asset Pack | Antigravity / AI Studio | İncelenecek | Doğa modelleri ve seyrek 3D çimen; işlevleri koru. |
| G5 | İskelet, skinning, animasyon, IK | Antigravity / GPT | İncelenecek | Rig, animasyon ve etkileşim hizalama prototipi. |
| G6 | Character Pack ve özelleştirme | Antigravity / AI Studio | İncelenecek | Onaylı stil, modüler kıyafetler, yüz ve vücut özellikleri. |
| G7 | Animation Pack ve fiziksel etkileşim | AI Studio / Antigravity | İncelenecek | Çalışma, hareket, oturma, yatma ve eşya tutma. |
| G8 | Mobilya ve dekor görselleri | AI Studio / Antigravity | İncelenecek | İyi modelleri koru; ölçü, modüler tekrar ve fiziksel işlevleri doğrula. |
| G9 | Işıklandırma ve gölgeler | AI Studio / Antigravity | İncelenecek | Sıcak atmosfer, dinamik gölgeler, lamba ve mumlar. |
| G10 | Mevsim, doğa hareketi, hava efektleri | AI Studio / Antigravity | İncelenecek | Rüzgâr, bitki etkileşimi, kar, ıslaklık, sis; mevcut hava verisini koru. |
| G11 | UI / GUI Pack | AI Studio | İncelenecek | Krem/yeşil cottagecore tema; sevilen mevcut menü biçimini koru. |
| G12 | Icon Pack | AI Studio / Antigravity | İncelenecek | Renkli çizim ikonları, katalog bütünlüğü. |
| G13 | Grafik seçenekleri ve kapsamlı optimizasyon | Tüm ortamlar | İncelenecek | Kalite kademeleri, FPS seçenekleri, cihaz ve APK testleri. |

Aşamalar tamamlanmadan sonraki aşama araştırılabilir veya prototiplenebilir. Bağımlılık ve kapsam gözetilerek aşama sırası gerekçeli değiştirilebilir. Performans ve regresyon kontrolü her aşamada yapılır.

## 3. Ajanlar arası çalışma ve devir

- Başlamadan önce GitHub'ın güncel kodunu, aktif dalını, bu dosyayı ve tasarım rehberini birlikte incele. Yerel/AI Studio'daki push edilmemiş değişiklikler olup olmadığını dikkate al.
- Çalışılan aşamayı ve varsa eşzamanlı işleri not et. İlgisiz değişiklikleri ezme; gerekirse ayrı dal ve PR kullan. Main ile birleştirme, proje sahibinin geçerli iş akışına göre yapılır.
- Görev boyunca yalnızca gerekli ayrıntıyı kaydet; her dosya değişikliğini tek tek burada tekrarlamak zorunlu değil. Commit/PR ve önemli dosya yolları yeterli olabilir.
- Bir ajan kotası bittiğinde veya görev yarıda kalırsa çıkan işi tamamlanmış diye işaretleme. Son güvenli durumu, kalan işi, uygulanmış/uygulanmamış değişiklikleri ve test durumunu belirt; mümkünse değişiklikleri ayrı dalda sakla. Başka bir ajan aynı noktadan devam edebilsin.
- Derleme, birim test, emülatör/cihaz ve manuel görsel doğrulama birbirinden ayrıdır. Çalıştırılmayan testleri geçmiş gösterme.
- Yeni varlık eklendiyse AVLU_ASSETS.md dosyasındaki gerçek varlık kaydını güncelle. Lisans/dağıtım kontrolünü unutma.
- Proje sahibinin belirlemediği teknik kararları gerektiğinde açıkla. Yeni bir tasarım tercihi veya büyük kapsam değişikliği varsa onay iste; rutin optimizasyon ve hata denetiminde aşırı kısıtlayıcı davranma.
- Bu kayıtlar güncel tutulurken önceki ajanların önemli test kanıtlarını ve gerekçelerini kaybetme. Gereksiz uzun günlükler yerine kısa, somut özetler tut.

## 4. Aktif devir notu

G1 prototipi hazır; doğrulama bekliyor. Üretim dokusu indirilmedi. Koda ve CI sonuçlarına göre devam edin.

Bir görev devredilirken bu bölümü güncelle:

| Alan | Son bilgi |
|---|---|
| Tarih ve çalışan ortam | 26.12.2026 / GPT (planlama) |
| Aşama ve alt görev | G1: harici doku atlası prototipi |
| Dal / commit / PR | codex/avlu-g1-texture-atlas |
| Uygulanan işler | Atlas yükleyici, shader varyantı, fallback, debug örneği ve birim testleri eklendi. |
| Kalan işler | CI, emülatör ve gerçek cihaz kontrolleri. |
| Derleme ve birim testleri | Yerel ortamda çalıştırılamadı; CI sonucunu kontrol et. |
| Emülatör / gerçek cihaz kontrolü | Yapılmadı. |
| Bilinen hata veya engel | — |
| Sonraki somut adım | Debug deseninin görüntüsünü, fallback'i ve performansı doğrula. |

## 5. Kısa değişiklik geçmişi

| Tarih | Aşama | Ortam | Özet | Commit / PR / kanıt |
|---|---|---|---|---|
| 26.12.2026 | Planlama | GPT | Görsel gelişim rehberi, ilerleme ve varlık takibi düzeni hazırlandı. | Yerel dokümantasyon; GitHub entegrasyonu henüz doğrulanmadı. |

## 6. Açık kararlar ve engeller

- Kesin olarak kullanılacak doku, çevre, karakter, animasyon ve UI paketleri henüz seçilmiş değil.
- Güncel projenin zaten desteklediği renderer özellikleri ve model/animasyon eksikleri G1/G3/G5 başında araştırılmalı.
- Grafik kalite kademelerinin gerçek eşikleri cihaz ölçümleriyle belirlenmeli.
- Tasarım rehberindeki sonraya bırakılan konular, kullanıcı yeni öncelik verene kadar ilk aşamaların şartı sayılmaz.

Yeni engel veya karar kaydı gerektiğinde kısa biçimde tarih, ilgili aşama, durum, seçenekler ve çözüm/sonraki adımı yaz. Bu dosyanın amacı ekip koordinasyonudur; teknik yaratıcılığı sınırlamak değildir.

## 7. G1 — ilk kaynak incelemesi (26.12.2026)

- `Farm3DShaders.kt`: GLES 2.0, 0–31 malzeme kimliği, dünya koordinatı ve dominant düzlem seçimi (`triUV`), prosedürel yüzeyler ve `uFastShader` yolu bulunuyor. Harici `sampler2D` henüz yok.
- `Farm3DMeshBuilder.kt`: renk, normal, parlaklık, kar maskesi ve malzeme kimliğini taşıyan 13 float vertex yapısı ve VBO batch'leri var. Yeni doku desteği için bu düzeni değiştirmek zorunlu değil.
- `MaterialFinishCatalog.kt` ve `Farm3DMaterialOverrides.kt`: var olan kullanıcı kaplama seçimleri ve bölge bazlı malzemeler yeniden kullanılabilir; mevcut kimliklerin uyumluluğu korunmalı.
- `Farm3DRenderer.kt` ve `Farm3DView.kt`: GL kaynakları ve context yeniden yaratımı mevcut; Android asset erişimi View üzerinden sağlanabilir. Doku yükleme GPU bağlamında bir kez yapılmalı, her karede decode/yükleme yapılmamalı.
- İlk öneri: isteğe bağlı doku atlası/tek sampler, eksik dokuda mevcut prosedürel görünüm, yüzeyin alfa ve gloss özelliklerini koruma; gerçek paket seçilmeden üretim görselini değiştirmeme. Test örneği ve cihaz doğrulaması G1'i tamamlamak için gereklidir.
- Bu inceleme statiktir; Gradle, GLSL çalışma zamanı ve cihaz performans testi yapılmadı.

## 8. G1 prototip devir notu

- Dal: `codex/avlu-g1-texture-atlas`. Doku atlasa yüklenir, shader mevcut malzeme kimliğini kullanır; eksik/uyumsuz tile ve shader derleme hatasında prosedürel yol korunur. Kullanıcı kataloğu/Firestore/mesh formatında değişiklik yok.
- Debug-only özgün test deseni ve atlas yerleşimi/kenar sarma JVM testleri eklendi. Ayrıntılı kullanım: [docs/AVLU-G1-TEXTURES.md](docs/AVLU-G1-TEXTURES.md).
- Yerel Android SDK/Gradle ortamı mevcut değildi; CI ve cihaz testleri henüz doğrulanmadı. Yeni testlerin geçeceği varsayılmamalı. G1'in tamamlanma ölçütü gerçek görüntü, fallback ve performansın doğrulanmasıdır.
- Sıradaki iş: CI çıktısı, emülatör ve gerçek telefon üzerinde test; ardından G2 gerçek doku paketi seçimi. Debug test deseni nihai stil tercihi değildir.
