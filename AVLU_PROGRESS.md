# Avlu — Görsel Geliştirme İlerleme ve Devir Kaydı

**Başlangıç:** 26 Aralık 2026  
**Kapsam:** Görsel yenileme (G1–G13). Eski geliştirme paketlerini değiştirmez.  
**Tasarım referansı:** [AVLU_GORSEL_GELISTIRME_README.md](AVLU_GORSEL_GELISTIRME_README.md)  
**Varlık referansı:** [AVLU_ASSETS.md](AVLU_ASSETS.md)

Bu dosya AI Studio, Antigravity, GPT/Codex ve diğer geliştiriciler arasında bağlamı korumak içindir. Bir teknik uygulama reçetesi değildir. Güncel proje kodu, Git geçmişi ve test sonuçları esas alınır. Tasarım rehberindeki kullanıcı kararları korunarak daha verimli uygulama yöntemleri seçilebilir.

## 1. Güncel durum

- **Son doğrulanan karar:** Kotlin/OpenGL motoru korunacak; Unity/Godot geçişi yapılmayacak.
- **Öncelikli sıradaki iş:**
  1. G1 iyileştirmelerini streaming emülatör / gerçek cihazda görsel olarak doğrulamak (bu ajan ortamında canlı ADB/emülatör erişimi yoktur).
  2. G2 için belirlenen Tier 1 doku setini (`AVLU_ASSETS.md` §3) `app/src/main/assets/avlu_textures/` içine eklemek ve renk/ölçek ayarını yapmak.
- **Başlangıç ve denetim durumu:** GPT'nin `main` ile birleştirdiği G1 doku atlası altyapısı bağımsız olarak denetlendi; 4 teknik/performans iyileştirmesi uygulandı, Android derleme ve 146 JVM/Robolectric birim testi geçti. Canlı emülatör/cihaz üzerinde görsel piksel ve FPS kontrolü henüz kullanıcı/cihaz ortamında yapılmayı bekliyor.
- **En son derleme / test kanıtı:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest` -> **146 test geçti (0 hata, 0 atlanan)**; `Farm3DTextureAtlasLayoutTest` (5 test) + `Farm3DTextureAtlasTest` (1 Robolectric asset testi) dahil.
- **Bilinen engeller:** Ajan konteynerinde ADB/emülatör yok (canlı görsel kontrol kullanıcıya/streaming emülatöre bırakıldı). G2 üretim dokuları henüz indirilmedi.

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
| G1 | Doku, shader, ortak malzeme altyapısı | AI Studio / Antigravity | Test bekliyor (görsel) | Bağımsız denetim + bellek/shader/UV optimizasyonları uygulandı; CI/JVM/Robolectric geçti. Canlı emülatör ve gerçek cihaz görsel/FPS testi bekleniyor. |
| G2 | Texture Pack entegrasyonu | AI Studio / Antigravity | Hazır | Öncelikli doku listesi ve format/parlaklık kuralları `AVLU_ASSETS.md` içinde netleştirildi; dokular temin edilince `avlu_textures/` içine entegre edilecek. |
| G3 | GLTF/GLB yükleme ve önbellek | Antigravity / GPT | İncelenecek | Örnek model, materyal, ölçek/pivot, kaynak yaşam döngüsü. |
| G4 | Çevresel 3D Asset Pack | Antigravity / AI Studio | İncelenecek | Doğa modelleri ve seyrek 3D çimen; işlevleri koru. |
| G5 | İskelet, skinning, animasyon, IK | Antigravity / GPT | İncelenecek | Rig, animasyon ve etkileşim hizalama prototipi. |
| G6 | Character Pack ve özelleştirme | Antigravity / AI Studio | İncelenecek | Onaylı stil, modüler kıyafetler, yüz ve vücut özellikleri. |
| G7 | Animation Pack ve fiziksel etkileşim | AI Studio / Antigravity | İncelenecek | Çalışma, hareket, oturma, yatma ve eşya tutma. |
| G8 | Mobilya ve dekor modellerinin iyileştirilmesi | AI Studio / Antigravity | İncelenecek | İyi modelleri koru; ölçü, modüler tekrar ve fiziksel işlevleri doğrula. |
| G9 | Işıklandırma ve gölgeler | AI Studio / Antigravity | İncelenecek | Sıcak atmosfer, dinamik gölgeler, lamba ve mumlar. |
| G10 | Mevsim, doğa hareketi, hava efektleri | AI Studio / Antigravity | İncelenecek | Rüzgâr, bitki etkileşimi, kar, ıslaklık, sis; mevcut hava verisini koru. |
| G11 | UI / GUI Pack | AI Studio | İncelenecek | Krem/yeşil cottagecore tema; sevilen mevcut menü biçimini koru. |
| G12 | Icon Pack | AI Studio / Antigravity | İncelenecek | Renkli çizim simgeleri, katalog bütünlüğü. |
| G13 | Grafik seçenekleri ve kapsamlı optimizasyon | Tüm ortamlar | İncelenecek | Kalite kademeleri, FPS seçenekleri, cihaz ve APK testleri. |

## 3. Ajanlar arası çalışma ve devir

- Başlamadan önce GitHub'ın güncel kodunu, aktif dalını, bu dosyayı ve tasarım rehberini birlikte incele. Yerel/AI Studio'daki push edilmemiş değişiklikler olup olmadığını dikkate al.
- Çalışılan aşamayı ve varsa eşzamanlı işleri not et. İlgisiz değişiklikleri ezme; gerekirse ayrı dal ve PR kullan.
- Derleme, birim test, emülatör/cihaz ve manuel görsel doğrulama birbirinden ayrıdır. Çalıştırılmayan testleri geçmiş gösterme.
- Yeni varlık eklendiyse `AVLU_ASSETS.md` dosyasındaki gerçek varlık kaydını güncelle. Lisans/dağıtım kontrolünü unutma.

## 4. Aktif devir notu

| Alan | Son bilgi |
|---|---|
| Tarih ve çalışan ortam | 27.12.2026 / AI Studio (bağımsız G1 denetimi ve iyileştirme) |
| Aşama ve alt görev | G1 denetimi + performans/doğruluk düzeltmeleri; G2 doku ihtiyaç listesi çıkarıldı |
| Uygulanan işler | (1) `Farm3DShaders.kt`: Atlas LUT kontrolü prosedürel `fbm`/`vnoise` dalının önüne alınarak dokulu piksellerde atılan gürültü hesabı kaldırıldı; dokulu malzemelerin `effGloss`/Fresnel tepkisi korundu; Adreno/Mali fp16 UV kaymasını önlemek için `AVLU_HIGHP` (`highp`) eklendi. (2) `Farm3DTextureAtlasLayout.kt` + `Farm3DTextureAtlas.kt`: Sabit `2048x1024` (8 MiB) bitmap ayırmak yerine yüklü doku sayısına göre en küçük POT ızgaraya (`256x256`–`2048x1024`) paketleme + `32x1` LUT + tek `256 KiB` direct buffer ile `glTexSubImage2D` yükleme + tek seferde asset okuma + arka plan thread'inde ön-çözümleme eklendi. (3) `Farm3DRenderer.kt`: `avlu-texture-preload` arka plan hazırlığı, EGL context sıfırlamada `materialLutTexture` temizliği ve `GL_TEXTURE0/1` bağlamaları eklendi. (4) `Farm3DTextureAtlasLayoutTest.kt` ve `Farm3DTextureAtlasTest.kt` (Robolectric) güncellendi/eklendi. |
| Kalan işler | Canlı emülatör / gerçek cihazda `wood.png` görünümü, özelleştirme ahşap renkleri, gece/kar geçişi, arka plan/ön plan EGL yeniden yükleme kontrolü; ardından G2 dokularının temini. |
| Derleme ve birim testleri | `compile_applet` başarılı; `./gradlew :app:testDebugUnitTest` 146/146 geçti (Atlas testleri: 6/6 geçti). |
| Emülatör / gerçek cihaz kontrolü | Bu ajan konteynerinde ADB/emülatör bulunmadığı için yapılamadı; kullanıcı streaming emülatörde doğrulayacak. |
| Bilinen hata veya engel | Yok; yalnızca görsel cihaz doğrulaması ve G2 doku dosyaları bekleniyor. |
| Sonraki somut adım | Streaming emülatörde ahşap desenini görsel olarak kontrol et; ardından G2 Tier 1 dokularını ekle. |

## 5. Kısa değişiklik geçmişi

| Tarih | Aşama | Ortam | Özet | Commit / PR / kanıt |
|---|---|---|---|---|
| 26.12.2026 | Planlama | GPT | Görsel gelişim rehberi, ilerleme ve varlık takibi düzeni hazırlandı. | Yerel dokümantasyon |
| 26.12.2026 | G1 | GPT | Sabit `2048x1024` harici doku atlası prototipi, debug `wood.png` ve temel layout testi eklendi. | `codex/avlu-g1-texture-atlas` -> `main` |
| 27.12.2026 | G1 Denetim | AI Studio | Bağımsız denetimde shader boşta gürültü hesabı, 8 MiB bitmap israfı, GL-thread blokajı ve fp16 `mediump` UV hassasiyet riski giderildi; POT kompakt atlas + 32x1 LUT + arka plan decode + Robolectric testi eklendi. | `compile_applet` OK, `testDebugUnitTest` 146/146 geçti |

## 6. Açık kararlar ve engeller

- **G2 Renk / Tint Stratejisi:** Mevcut shader `vColor.rgb * surface.rgb` kullanır. `MaterialFinishCatalog` ile renk değişen yüzeylerde (`wood`, `fabric`, `plaster`, `ceramic` vb.) yüksek parlaklıklı nötr gri dokular mı kullanılacak, yoksa `grass`/`roof`/`flagstone` gibi sabit malzemelerde tam renkli hand-painted dokular için vertex renkleri nötr beyaz (`1,1,1`) olarak mı güncellenecek, G2'de seçilecek paket tonlarına göre karar verilecek.
- **UV Tekrar Ölçeği:** Şu an tüm atlas tile'ları `1.0` dünya birimi (`fract(uv)`) başına 1 kez tekrar ediyor. G2'de büyük zemin/duvar yüzeyleri ile küçük mobilya dokuları için `LUT`'un boş `B` kanalından veya uniform'dan malzeme bazlı UV ölçeği (`0.5x..2.0x`) kolayca açılabilir.
- Grafik kalite kademelerinin gerçek eşikleri cihaz ölçümleriyle G13'e kadar netleştirilecek.

## 7. G1 — Denetim Bulguları (27.12.2026)

1. **Shader ALU israfı (`Farm3DShaders.kt`):** Önceki sürümde `uMaterialAtlas` aktifken bile tüm `if/else if (mat == 1..31)` prosedürel `fbm`/`vnoise` zinciri her pikselde çalışıyor, ardından atlas örneği `baseColor` ve `bumpShade`'i eziyordu. Ayrıca atlas uygulandığında `TILE`, `CERAMIC`, `METAL*`, `VELVET` gibi malzemelerin `effGloss` ve Fresnel tepkileri kayboluyordu. **Çözüldü:** `uMaterialLut` erken kontrolü prosedürel zincirin önüne taşındı; dokulu malzemeler yalnızca hafif optik parlaklık/Fresnel bloğunu çalıştırıyor.
2. **GPU/CPU bellek israfı (`Farm3DTextureAtlas.kt`):** Yalnızca 1 (`wood.png`, `64x64`) doku varken bile Java/native tarafta `2048x1024 ARGB_8888` Bitmap (8 MiB CPU + 8 MiB GPU) ayrılıyordu. **Çözüldü:** Kompakt POT ızgara (`256x256` -> 256 KiB; %96.9 VRAM tasarrufu) + `32x1` LUT + tek `256 KiB` direct buffer ile `glTexSubImage2D`.
3. **GL thread blokajı ve çift decode (`Farm3DTextureAtlas.kt` + `Farm3DRenderer.kt`):** Asset akışı dosya başına iki kez açılıp GL thread'inde decode ediliyordu. **Çözüldü:** Tek `readBytes()` okuması + `image.hasAlpha()` kontrolü + `avlu-texture-preload` arka plan ön-çözümlemesi.
4. **`mediump` fp16 UV kayma riski (`Farm3DShaders.kt`):** Mobil Mali/Adreno GPU'larda `mediump` (10-bit mantissa) ile dünya koordinatı/atlas UV kırılması oluşabiliyordu. **Çözüldü:** `#ifdef GL_FRAGMENT_PRECISION_HIGH` altında `AVLU_HIGHP` yalnızca `vWorldPos`, `triUV`, `uv` ve `atlasUV` için aktif edildi.
5. **Debug `wood.png` analizi:** `64x64` saf gri PNG (min `209`, max `249`, ort. `229`, opak), T-B sarması çok temiz (`1.3`), L-R kenar farkı (`9.31`) hafif dikey test şeridi görünümü veriyor — debug test deseni olarak işlevsel, G2'de gerçek dikişsiz ahşap ile değiştirilecek.
