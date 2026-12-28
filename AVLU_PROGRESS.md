# Avlu — Görsel Geliştirme İlerleme ve Devir Kaydı

**Başlangıç:** 26 Aralık 2026  
**Kapsam:** Görsel yenileme (G1–G13). Eski geliştirme paketlerini değiştirmez.  
**Tasarım referansı:** [AVLU_GORSEL_GELISTIRME_README.md](AVLU_GORSEL_GELISTIRME_README.md)  
**Varlık referansı:** [AVLU_ASSETS.md](AVLU_ASSETS.md)

Bu dosya AI Studio, Antigravity, GPT/Codex ve diğer geliştiriciler arasında bağlamı korumak içindir. Bir teknik uygulama reçetesi değildir. Güncel proje kodu, Git geçmişi ve test sonuçları esas alınır. Tasarım rehberindeki kullanıcı kararları korunarak daha verimli uygulama yöntemleri seçilebilir.

## 1. Güncel durum

- **Son doğrulanan karar:** Kotlin/OpenGL motoru korunacak; Unity/Godot geçişi yapılmayacak.
- **Öncelikli sıradaki iş:**
  1. G3 GLTF/GLB model yükleme + `anadolu_amphora` (test bahçesinde küp yanında) görsel görünümünü, seçim/özelleştirmesini ve G2 dokularını streaming emülatörde doğrulamak.
  2. G2 kaynak dokularının lisansını teyit etmek ve eksik 14 Tier 2/3 yüzeyini CC0 kaynaklardan tamamlamak.
  3. Onay sonrası **G4 (Çevresel 3D Asset Pack)** veya **G5 (İskelet/Animasyon)** aşamasına geçmek.
- **G2 durumu (27.12.2026):** `codex/avlu-g2-texture-pack` dalında 50 orijinal PNG incelendi; **11/25 doku** (`wood, grass, soil, stone, plaster, roof, brick, tile, flagstone, wicker_straw, bark`) nötr gri, opak, dikişsiz `256×256` kayıpsız WebP olarak `app/src/main/assets/avlu_textures/` altına eklendi (toplam 505,6 KiB; yükleyicide `4×4` = `1024×1024` atlas, 4 MiB VRAM). Kalan 14 slot için uyumlu kaynak yok; prosedürel shader fallback'i korunuyor. G1 debug örneği `wood.png` kaldırıldı. **Lisanslar doğrulanmadı.** 27.12.2026'da `main`'e merge edildi (merge commit `4eeb2ba`) ve `origin/main`'e push edildi.
- **G3 durumu (27.12.2026):** Sıfır dış bağımlılıkla saf Kotlin GLB 2.0 / glTF 2.0 yükleyici, arka plan ön-yükleme + 16 MiB CPU LRU + OpenGL ES 2.0 VBO/doku önbelleği (`AVLU_MODEL_UV_TEX` shader varyantı, `FarmPickMesh` dünya seçimi, EGL context/dispose yönetimi ve prosedürel fallback izolasyonu) ve CC0 örnek `anadolu_amphora.glb` (`TesterGardenSeed` + katalog + özelleştirme) entegre edildi (§10).
- **En son derleme / test kanıtı:** **G3 + İleri Hazırlık Paketi (27.12.2026, AI Studio):** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **172/172 test geçti (22 suite, 0 hata, 0 atlanan)**; `Farm3DNextStagePrepTest` (6/6), `Farm3DGltfLoaderTest` (10/10), `Farm3DTextureAtlasLayoutTest` (5/5), `Farm3DTextureAtlasTest` (1/1) ve `WallAndFloor2RegressionTest` (10/10) dahil (§10.4).
- **Bilinen engeller:** G2 kaynak dokularının lisansı doğrulanmadı (dosyalarda lisans/metadata yok, indirme kaynağı teyit edilmedi); 14 Tier 2/3 doku kaynak sette yok/uyumsuz; ajan ortamında ADB/emülatör yok — canlı görsel/FPS kontrolü kullanıcıya/streaming emülatöre bırakıldı.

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
| G2 | Texture Pack entegrasyonu | AI Studio / Antigravity | Devam ediyor (kısmi: 11/25 doku; `main`'e merge edildi) | 11 doku entegre edildi (8/8 Tier 1, 2/8 Tier 2, 1/9 Tier 3), test güncellendi, yerel `assembleDebug` + 146/146 birim testi geçti (§8); `main`'e merge `4eeb2ba`. Kalan: lisans teyidi, eksik 14 yüzey, cihazda görsel doğrulama. |
| G3 | GLTF/GLB yükleme ve önbellek | AI Studio / Antigravity | Test bekliyor (görsel) | GLB 2.0 / glTF 2.0 ayrıştırıcı, 16 MiB CPU LRU + GPU VBO/doku önbelleği, `AVLU_MODEL_UV_TEX` shader (`uAlphaCutoff` + `depthMask`), `FarmPickMesh` seçimi, EGL lifecycle/thread shutdown, hata/NaN/mirror sertleştirmesi, G4/G5 hazırlığı, CC0 `anadolu_amphora.glb` ve 10/10 birim testi geçti; canlı emülatör görsel doğrulaması bekleniyor (§10). |
| G4 | Çevresel 3D Asset Pack | Antigravity / AI Studio | Hazırlık yapıldı | `Farm3DFoliagePrep` (deterministik seyrek ot/doğa dağıtımı + rüzgâr/karakter eğilme matematiği) ve `Farm3DGltfManifest` bütçe denetimi hazır; `.glb` modelleri bekleniyor (§10.4). |
| G5 | İskelet, skinning, animasyon, IK | Antigravity / GPT | Hazırlık yapıldı | `Farm3DSkeleton` (SLERP, klip/crossfade, topolojik `world * inverseBind`, boy/en ölçekli soket, 2 kemik IK) hazır ve birim testli; rigged `.glb` bekleniyor (§10.4). |
| G6 | Character Pack ve özelleştirme | Antigravity / AI Studio | İncelenecek | Onaylı stil, modüler kıyafetler, yüz ve vücut özellikleri. |
| G7 | Animation Pack ve fiziksel etkileşim | AI Studio / Antigravity | İncelenecek | Çalışma, hareket, oturma, yatma ve eşya tutma. |
| G8 | Mobilya ve dekor modellerinin iyileştirilmesi | AI Studio / Antigravity | İncelenecek | İyi modelleri koru; ölçü, modüler tekrar ve fiziksel işlevleri doğrula. |
| G9 | Işıklandırma ve gölgeler | AI Studio / Antigravity | İncelenecek | Sıcak atmosfer, dinamik gölgeler, lamba ve mumlar. |
| G10 | Mevsim, doğa hareketi, hava efektleri | AI Studio / Antigravity | İncelenecek | Rüzgâr, bitki etkileşimi, kar, ıslaklık, sis; mevcut hava verisini koru. |
| G11 | UI / GUI Pack | AI Studio | İncelenecek | Krem/yeşil cottagecore tema; sevilen mevcut menü biçimini koru. |
| G12 | Icon Pack | AI Studio / Antigravity | İncelenecek | Renkli çizim simgeleri, katalog bütünlüğü. |
| G13 | Grafik seçenekleri ve kapsamlı optimizasyon | Tüm ortamlar | Kısmi (altyapı hazır) | `Farm3DQualityProfile` oluşturuldu ve `Farm3DRenderer` içine bağlandı (FPS, fast shader, sis mesafesi, yazılım GL otomatik düşürme ve glTF GPU bellek bütçesi); cihaz ölçümleri bekleniyor (§10.4). |

## 3. Ajanlar arası çalışma ve devir

- Başlamadan önce GitHub'ın güncel kodunu, aktif dalını, bu dosyayı ve tasarım rehberini birlikte incele. Yerel/AI Studio'daki push edilmemiş değişiklikler olup olmadığını dikkate al.
- Çalışılan aşamayı ve varsa eşzamanlı işleri not et. İlgisiz değişiklikleri ezme; gerekirse ayrı dal ve PR kullan.
- Derleme, birim test, emülatör/cihaz ve manuel görsel doğrulama birbirinden ayrıdır. Çalıştırılmayan testleri geçmiş gösterme.
- Yeni varlık eklendiyse `AVLU_ASSETS.md` dosyasındaki gerçek varlık kaydını güncelle. Lisans/dağıtım kontrolünü unutma.

## 4. Aktif devir notu

| Alan | Son bilgi |
|---|---|
| Tarih ve çalışan ortam | 27.12.2026 / AI Studio (G3 — GLTF/GLB yükleme, önbellek ve örnek model) |
| Aşama ve alt görev | G3 — GLTF/GLB yükleme, önbellek, yaşam döngüsü ve ilk örnek varlık |
| Uygulanan işler | (1) `Farm3DGltfModels`, `Farm3DModelCatalog`, `Farm3DGltfParser`, `Farm3DGltfCache`, `Farm3DGltfGpuStore` ve `Farm3DShaders` (`AVLU_MODEL_UV_TEX`) eklendi; (2) `Farm3DRenderer` + `Farm3DView` içine arka plan ön-yükleme, çoklu örnek VBO paylaşımı, `FarmPickMesh` dünya seçimi, EGL bağlam kaybı/serbest bırakma ve prosedürel fallback geçişi bağlandı; (3) CC0 `anadolu_amphora.glb` + `Farm3DPropModels.buildAnadoluAmphora` yedeği + katalog/özelleştirme/çarpışma/test bahçesi (`test_anadolu_amphora`) eklendi; (4) `Farm3DGltfLoaderTest` (6 test) yazıldı ve `AVLU_ASSETS.md`, `AVLU_PROGRESS.md`, `docs/AVLU-G3-GLTF.md` güncellendi. |
| Kalan işler | Canlı emülatör/gerçek cihazda `anadolu_amphora.glb` görünüm/tint/seçim doğrulaması; ayrıca G2 lisans teyidi ve eksik 14 Tier 2/3 doku. |
| Derleme ve birim testleri | **G3 + İleri Hazırlık Paketi (27.12.2026, AI Studio):** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **172/172 geçti** (22 suite, 0 hata, 0 atlanan; `Farm3DNextStagePrepTest` 6/6, `Farm3DGltfLoaderTest` 10/10 dahil). |
| Emülatör / gerçek cihaz kontrolü | ADB/emülatör erişimi olmadığı için konteynerde yapılamadı; kullanıcı streaming emülatörde doğrulayacak. |
| Bilinen hata veya engel | G3 için bilinen kod hatası yok. G2'deki 11 dokunun lisansı ve eksik 14 yüzey açık kalem olarak devam ediyor. |
| Sonraki somut adım | Streaming emülatörde G3 Anadolu Testisi ve G2 dokularını kontrol edip G4 (Çevresel 3D varlıklar) aşamasına geç. |

## 5. Kısa değişiklik geçmişi

| Tarih | Aşama | Ortam | Özet | Commit / PR / kanıt |
|---|---|---|---|---|
| 26.12.2026 | Planlama | GPT | Görsel gelişim rehberi, ilerleme ve varlık takibi düzeni hazırlandı. | Yerel dokümantasyon |
| 26.12.2026 | G1 | GPT | Sabit `2048x1024` harici doku atlası prototipi, debug `wood.png` ve temel layout testi eklendi. | `codex/avlu-g1-texture-atlas` -> `main` |
| 27.12.2026 | G1 Denetim | AI Studio | Bağımsız denetimde shader boşta gürültü hesabı, 8 MiB bitmap israfı, GL-thread blokajı ve fp16 `mediump` UV hassasiyet riski giderildi; POT kompakt atlas + 32x1 LUT + arka plan decode + Robolectric testi eklendi. | `compile_applet` OK, `testDebugUnitTest` 146/146 geçti |
| 27.12.2026 | G2 (kısmi) | OpenCode | 50 kaynak PNG incelendi; 11/25 doku (`wood, grass, soil, stone, plaster, roof, brick, tile, flagstone, wicker_straw, bark`) nötr gri, dikişsiz 256×256 kayıpsız WebP olarak eklendi; G1 debug `wood.png` kaldırıldı; `Farm3DTextureAtlasTest` üretim setine göre güncellendi; `AVLU_ASSETS.md`, `AVLU_PROGRESS.md`, `docs/AVLU-G1-TEXTURES.md` ve `docs/AVLU-G2-TEXTURES.md` güncellendi. | `codex/avlu-g2-texture-pack` (`f63f7bf`) → `main` merge `4eeb2ba`; yerel `assembleDebug` + 146/146 test geçti (§8) |
| 27.12.2026 | G2 doğrulama + 2. Kat/Duvar/Bina/Ocak | AI Studio | G2 üretim WebP seti (`11/25`) ve debug `wood.png` temizliği konteynerde doğrulandı. Kat ekleme, 2. kat kesit/yürüme/etkileşim izolasyonu, pencere camı & özelleştirme yüksekliği, kapı seçimi, duvar ekle/seç/taşı/uzat/yükseklik/kenetlenme/birleştirme, `Bina` (Oda Seç / Bina Seç / kat duvar boyu), 2. kat merdiven yerleşimi, koltuk minderi/yatak tarafı oturma ve ocak hazır bildirimi eklendi. | `compile_applet` OK, `testDebugUnitTest` 156/156 geçti (§9) |
| 27.12.2026 | G3 | AI Studio | Sıfır ek bağımlılıkla GLB 2.0 / glTF 2.0 yükleyici, CPU LRU (16 MiB) + GPU VBO/doku önbelleği, `AVLU_MODEL_UV_TEX` shader, `FarmPickMesh` dünya seçimi, prosedürel fallback ve CC0 `anadolu_amphora.glb` örneği eklendi (`docs/AVLU-G3-GLTF.md`). | `compile_applet` OK, `testDebugUnitTest` 162/162 geçti (§10) |
| 27.12.2026 | G3 Denetim & G4/G5 Hazırlık | AI Studio | Thread sızıntısı (`shutdown`), `floorLevel` cache hash eksikliği, kare başı LRU/cacheHit kirliliği ve `activeModelIds` tahsisi, `uAlphaCutoff`/`depthMask` (G4 yaprak/cam), göreli yol/traversal/NaN/indeks/ayna-düğüm sertleştirmeleri, `symmetricFootprint`, `validate()` ve G5 `JOINTS_0`/`WEIGHTS_0`/çoklu-skin meta verisi eklendi. | `compile_applet` OK, `testDebugUnitTest` 166/166 geçti (§10.3) |
| 27.12.2026 | G4/G5/G8/G13 İleri Hazırlık | AI Studio | `ModelCategory` + `Farm3DQualityProfile` (`Farm3DRenderer` FPS/fastShader/sis/GPU bütçesi bağlantısı), `Farm3DFoliagePrep`, `Farm3DSkeleton` (birim testin yakaladığı `localMat` ezilme hatası düzeltildi) ve `Farm3DGltfManifest` ön-uçuş varlık denetçisi eklendi. | `compile_applet` OK, `testDebugUnitTest` 172/172 geçti (§10.4) |

## 6. Açık kararlar ve engeller

- **G2 Renk / Tint Stratejisi (karar — 27.12.2026):** Tintlenen yüzeylerde `MaterialFinishCatalog` renkleri, mevsim/kar/gece tonları ve mevcut vertex renkleri korunacak. Bu nedenle kaynak albedo dokuları BT.709 luminance ile nötr griye çevrilip ortalama %85–92 / ss 0,030–0,062 aralığına normalize edildi; vertex renkleri değiştirilmedi. Renkli albedo + nötr vertex alternatifi kullanılmadı; `roof`, `brick`, `grass` gibi yüzeyler de mevcut `vColor` değerleriyle tintlenmeye devam ediyor (ör. `ROOF_TERRA=0xB8593E`, wicker `0xDFBD68`).
- **G2 Lisans Doğrulaması (engel):** Kaynak 50 PNG'de lisans dosyası veya metadata yoktur; dosya adları StylizedTextures adlandırmasındadır. İndirme kaynağı/koşulu (ücretsiz katalog / Patreon vb.) kullanıcı tarafından teyit edilene kadar 11 varlık **"lisans doğrulanmadı"** sayılır; dış dağıtım öncesi teyit zorunludur.
- **UV Tekrar Ölçeği:** Şu an tüm atlas tile'ları `1.0` dünya birimi (`fract(uv)`) başına 1 kez tekrar ediyor. G2'de 11 tile için 4×4 atlas kullanılıyor (4 MiB VRAM); ileride büyük zemin/duvar yüzeyleri için malzeme bazlı UV ölçeği (`0.5x..2.0x`) LUT'un boş `B` kanalından veya uniform'dan eklenebilir.
- Grafik kalite kademelerinin gerçek eşikleri cihaz ölçümleriyle G13'e kadar netleştirilecek.

## 7. G1 — Denetim Bulguları (27.12.2026)

1. **Shader ALU israfı (`Farm3DShaders.kt`):** Önceki sürümde `uMaterialAtlas` aktifken bile tüm `if/else if (mat == 1..31)` prosedürel `fbm`/`vnoise` zinciri her pikselde çalışıyor, ardından atlas örneği `baseColor` ve `bumpShade`'i eziyordu. Ayrıca atlas uygulandığında `TILE`, `CERAMIC`, `METAL*`, `VELVET` gibi malzemelerin `effGloss` ve Fresnel tepkileri kayboluyordu. **Çözüldü:** `uMaterialLut` erken kontrolü prosedürel zincirin önüne taşındı; dokulu malzemeler yalnızca hafif optik parlaklık/Fresnel bloğunu çalıştırıyor.
2. **GPU/CPU bellek israfı (`Farm3DTextureAtlas.kt`):** Yalnızca 1 (`wood.png`, `64x64`) doku varken bile Java/native tarafta `2048x1024 ARGB_8888` Bitmap (8 MiB CPU + 8 MiB GPU) ayrılıyordu. **Çözüldü:** Kompakt POT ızgara (`256x256` -> 256 KiB; %96.9 VRAM tasarrufu) + `32x1` LUT + tek `256 KiB` direct buffer ile `glTexSubImage2D`.
3. **GL thread blokajı ve çift decode (`Farm3DTextureAtlas.kt` + `Farm3DRenderer.kt`):** Asset akışı dosya başına iki kez açılıp GL thread'inde decode ediliyordu. **Çözüldü:** Tek `readBytes()` okuması + `image.hasAlpha()` kontrolü + `avlu-texture-preload` arka plan ön-çözümlemesi.
4. **`mediump` fp16 UV kayma riski (`Farm3DShaders.kt`):** Mobil Mali/Adreno GPU'larda `mediump` (10-bit mantissa) ile dünya koordinatı/atlas UV kırılması oluşabiliyordu. **Çözüldü:** `#ifdef GL_FRAGMENT_PRECISION_HIGH` altında `AVLU_HIGHP` yalnızca `vWorldPos`, `triUV`, `uv` ve `atlasUV` için aktif edildi.
5. **Debug `wood.png` analizi:** `64x64` saf gri PNG (min `209`, max `249`, ort. `229`, opak), T-B sarması çok temiz (`1.3`), L-R kenar farkı (`9.31`) hafif dikey test şeridi görünümü veriyor — debug test deseni olarak işlevsel, G2'de gerçek dikişsiz ahşap ile değiştirilecek. **G2'de kaldırıldı.**

## 8. G2 — Texture Pack entegrasyonu (27.12.2026)

**Dal:** `codex/avlu-g2-texture-pack` (`main @ a612ecf` üzerinden; 27.12.2026'da kullanıcı talebiyle `main`'e merge edildi — merge commit `4eeb2ba`, `origin/main`'e push edildi). Ayrıntılı teknik kayıt: [docs/AVLU-G2-TEXTURES.md](docs/AVLU-G2-TEXTURES.md), varlık envanteri: [AVLU_ASSETS.md](AVLU_ASSETS.md) §4.

### 8.1 Yapılanlar

- `C:\Users\MHKun\Downloads\texture_sources\` içindeki **50 orijinal PNG** (49 × 4096², 1 × 2048²) değiştirilmeden incelendi: tür, alpha, ortalama RGB/parlaklık/doygunluk, seam oranı, PNG metadata (lisans metni yok), 2×2 tile görsel inceleme.
- **11 doku** entegre edildi — 8/8 Tier 1 (`wood, grass, soil, stone, plaster, roof, brick, tile`), 2/8 Tier 2 (`flagstone, wicker_straw`), 1/9 Tier 3 (`bark`). Dosyalar `app/src/main/assets/avlu_textures/*.webp`: `256×256`, saf gri (`R=G=B`), tam opak, dikişsiz (`seamH=seamV=0`), **kayıpsız WebP (VP8L)**, ort. parlaklık %85–92, ss 0,030–0,062, toplam **517.756 B (505,6 KiB)**.
- **14 slot** (`fabric, painted_wood, metal, ceramic, concrete, wallpaper, wood_cathedral, wood_pine, leather, plastic, velvet, marble, metal_matte, metal_polished`) kaynakta bulunmadığı veya karakter olarak uyuşmadığı için **eklenmedi**; prosedürel shader fallback'i sürüyor. Gerekçeler `AVLU_ASSETS.md` §4.3'te.
- Dönüştürme hattı: 4096→256 wrap-safe 2×2 box indirme → BT.709 luminance → periyodik gradyan dikiş onarımı → hedef ortalama/ss'ye yumuşak normalizasyon → son dikiş/kenar eşitleme → Chrome headless canvas kayıpsız WebP (geri okumada maksimum hata 0). Görsel doğrulama: gri, kontrastı güçlendirilmiş dikiş ve temsili vertex renkleriyle tintlenmiş 2×2 önizlemeler.
- G1 debug `app/src/debug/assets/avlu_textures/wood.png` kaldırıldı (üretim `wood.webp` tarafından gölgeleniyordu).
- `app/src/test/java/com/example/Farm3DTextureAtlasTest.kt` güncellendi: `@GraphicsMode(NATIVE)` eklendi (Robolectric legacy bitmap shadow'u WebP'yi çözemiyor, boş `100×100` bitmap dönüyor; testin gerçek çözücüyü çalıştırması için zorunlu) ve 11 tile'ın yüklendiği, her tile'ın `256×256×4` bayt, opak ve nötr gri olduğu, iç `248×248` ort. parlaklığın `0.82..0.95` ve ss'in `0.02..0.08` aralığında kaldığı, `compactGridFor(11)` = `4×4` / `1024×1024` olduğu doğrulanıyor. Üretim kodu (shader, loader, atlas, tint kataloğu, oynanış, auth/Firebase) değiştirilmedi.
- **Atlas / APK etkisi:** `4×4` = `1024×1024` RGBA atlas = **4 MiB VRAM** (+ 32×1 LUT); APK varlık artışı **~0,51 MB** (WebP kayıpsız; 32-bit PNG karşılığı 732,6 KiB olurdu).

### 8.2 Doğrulama kanıtları (yalnızca gerçekten çalıştırılanlar)

| Tür | Ne çalıştırıldı | Sonuç |
|---|---|---|
| Veri / dönüşüm ölçümleri | 50 kaynak envanteri; 11 final çıktı için boyut, alpha, chroma, ortalama/ss, min–maks, seamH/seamV, WebP geri okuma hatası | 11/11: `256×256`, `alpha=255`, `chroma=0`, `seamH=seamV=0`, WebP `maxAbsErr=0` |
| Görsel (statik önizleme) | 50 kaynak + 11 final için 2×2 tile gri / yüksek kontrast / tintli önizleme incelemesi | Dikiş çizgisi/tekrar bozulması yok; tintli görünüm doğal |
| JVM / Robolectric birim testleri | Yerel (Windows 11, Temurin JDK 21.0.13 + geçici Android SDK 37.0/build-tools 36.0.0 + geçici fake `app/google-services.json` ve `debug.keystore`): `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` | **BUILD SUCCESSFUL — 146/146 test geçti** (19 suite, 0 hata, 0 atlanan). Atlas testleri: `Farm3DTextureAtlasTest` 1/1, `Farm3DTextureAtlasLayoutTest` 5/5. Robolectric native çözücü `wood.webp`'yi `256×256 ARGB_8888`, `hasAlpha=false`, `image/webp` olarak çözdü; örnek pikseller 256 px PNG referansıyla birebir aynı (`FFE2E2E2`, `FFE1E1E1`, …) |
| Android derleme (`assembleDebug`) | Yerel (aynı komut) | **Başarılı** — `app/build/outputs/apk/debug/app-debug.apk` (41,62 MB); `jar tf` ile `assets/avlu_textures/` altında 11 `.webp` paketlenmiş, `wood.png` yok |
| CI (GitHub Actions) | `main`'e push sonrası `Android CI` workflow'u tetiklenir (`assembleDebug` + `testDebugUnitTest`) | Bu oturumda yerel olarak çalıştırılmadı; sonuç GitHub Actions'tan kontrol edilmeli |
| Emülatör / gerçek cihaz | Yapılmadı (bu ortamda bağlı ADB cihazı/emülatör yok) | Görsel/FPS/bellek/EGL yeniden yükleme kontrolü kullanıcıya kaldı |

**Yerel test ortamı notu:** Android SDK sistemde kurulu değildi; doğrulama için `C:\Users\MHKun\AppData\Local\Temp\opencode\android-sdk` altına geçici cmdline-tools + `platforms;android-37.0` + `build-tools;36.0.0` + `platform-tools` kuruldu. `local.properties`, `app/google-services.json` ve `debug.keystore` yalnızca yerel doğrulama içindir, `.gitignore` kapsamındadır ve commit'e girmez. Kaynaklara/bağımlılık listesine dokunulmadı. Windows'a özgü iki yerel çalıştırma ayarı (proje değişikliği değil, CI Linux'ta gerekmez): (1) JVM'de Türkçe yerel ayar Conscrypt'in native kütüphane adını bozduğundan (`conscrypt_openjdk_jni-wındows-x86_64`) testler `JAVA_TOOL_OPTIONS="-Duser.language=en -Duser.country=US"` ile çalıştırıldı; (2) Robolectric Windows'ta varsayılan olarak legacy bitmap shadow kullandığından `Farm3DTextureAtlasTest`'e `@GraphicsMode(NATIVE)` eklendi (legacy shadow WebP'yi çözemiyor, boş `100×100` bitmap dönüyordu; native DLL'de libwebp desteği mevcut).

### 8.3 Açık işler / engeller

- **Lisans teyidi (kullanıcı):** 11 dokunun tamamı "lisans doğrulanmadı". Dosya adları StylizedTextures adlandırması (`Stylized_*_<map>.png`) ve sitenin ücretsiz dokuları CC0 olarak belgelenmiş olsa da indirme kaynağı/koşulu (ücretsiz katalog mu, Patreon/özel paket mi) teyit edilmedi. Teyit edilemezse 11 yüzey TEX-02 (Poly Haven / AmbientCG, CC0) ile değiştirilmeli.
- **Eksik 14 yüzey:** Tier 2/3 kumaş, metal, seramik, beton, duvar kağıdı, deri, plastik, kadife, mermer, boyalı ahşap, ahşap damar türleri, metal varyantları. Öneri: CC0 kaynaklardan aynı 256 px nötr gri hattıyla tamamlama (12–16 doku `1024×1024`, 17+ doku `2048×1024` atlas).
- **Cihaz doğrulaması:** 11 malzemenin oyunda görünümü, renk özelleştirme tintleri, gece/kar/mevsim, 14 eksik malzemede prosedürel fallback, EGL context yeniden yükleme, FPS/frame time ve bellek.
- **Dal:** `codex/avlu-g2-texture-pack` → `main`'e merge edildi (`4eeb2ba`) ve `origin/main`'e push edildi; CI doğrulaması GitHub Actions'ta yapılacak.

## 9. G2 Doğrulama + 2. Kat / Duvar Düzenleme / Bina / Ocak Paketi (27.12.2026)

### 9.1 G2 son doğrulama
- `app/src/main/assets/avlu_textures/` altındaki **11 kayıpsız WebP** doku doğrulandı, debug `wood.png` kaldırılmış durumda.
- `Farm3DTextureAtlas*` ve tüm test paketi konteynerde tekrar doğrulandı.
- **Kalan G2 işleri:** 14 Tier 2/3 doku (prosedürel fallback aktif), StylizedTextures lisans teyidi ve streaming emülatör/cihaz üzerinde görsel doğrulama.

### 9.2 Tamamlanan işlevsel düzeltmeler ve özellikler
- **Kat Ekleme:** Zemin sekmesine boş 2. kat döşemesi ekleyen **Kat Ekle** butonu eklendi.
- **2. Kat Kesit ve İzolasyon:** Bağımsız/iç 2. kat duvarlarının kamera dönüşünde her iki yönden görünür kalması sağlandı; yürüme sınırları 2. kat döşemesine sabitlendi ve 2. kattayken alt kat eşyaları/evcil hayvanlar/zeminle yanlış etkileşim engellendi.
- **Kapı Seçimi, Pencere Camları ve Özelleştirme:** Kesitli kapıların seçilebilmesi düzeltildi; 2. kat pencere camı hizası `wallBaseY(wall)` ile düzeltildi; özelleştirme kamerası ve yönlendirme okları eşyanın/duvarın gerçek kat yüksekliğine hizalandı.
- **Duvar Modu ve Düzenleme:** Duvar sekmesine **Ekle** anahtarı eklendi. Kapalıyken uzun basarak duvar seçme, taşıma, silme, yatay uç oklarıyla uzatma ve üzerinde üst kat yoksa dikey okla boy yükseltme aktif. Çizimde otomatik kenetlenme, köşe birleştirme direkleri, bağlı duvar yüksekliği devralma ve aynı çizgideki paralel duvarların otomatik tek duvara birleşmesi (açıklıklar korunarak) eklendi.
- **Üst Katta Eşya Sıçraması:** `inferWallMount` yalnızca eşyanın kendi katındaki duvarları arayacak şekilde sınırlandı; `hasUpperFloorAbove` ise duvarın oturduğu 2. kat döşeme kenarını tam dikdörtgen kesişimiyle algılıyor.
- **Bina Menüsü:** `Taşı/Sil` sekmesi **Bina** olarak yenilendi (**Oda Seç**, **Bina Seç**, **Kaldır**). Seçilen oda veya bina duvarları, çatısı ve içindeki eşyalarıyla bütün olarak taşınabiliyor/silinebiliyor; binada kat seçilip o katın duvar yüksekliği ayarlanabiliyor.
- **2. Kat Merdiven ve Oturma:** 2. kata merdiven koyma engeli kaldırıldı; koltuk ve çift kişilik yatakta tıklanan mindere/tarafa gidip oturma-yatma eklendi.
- **Ocak Bildirimi:** Ocakta birden fazla yemek pişerken herhangi biri bittiği anda **"Hazır! Servis Et"** kartı ve canlı geri sayımlar gösteriliyor.

### 9.3 Doğrulama kanıtı
- **Derleme:** `compile_applet` başarılı.
- **Birim testleri:** `./gradlew :app:testDebugUnitTest --no-daemon` -> **156/156 geçti** (20 suite, 0 hata, 0 atlanan; `WallAndFloor2RegressionTest` 10/10, `Farm3DTextureAtlas*` 6/6 dahil).
- **Canlı emülatör / ADB:** Bu ortamda erişim yok; görsel ve etkileşim testleri streaming emülatörde kullanıcı tarafından doğrulanmalı.

## 10. G3 — GLTF/GLB Yükleme ve Önbellek Altyapısı (27.12.2026)

Ayrıntılı teknik belge: [docs/AVLU-G3-GLTF.md](docs/AVLU-G3-GLTF.md), varlık kaydı: [AVLU_ASSETS.md](AVLU_ASSETS.md) §4.4.

### 10.1 Yapılanlar
- **Saf Kotlin glTF 2.0 / GLB 2.0 hattı (sıfır yeni Gradle bağımlılığı):** `Farm3DGltfModels.kt`, `Farm3DModelCatalog.kt`, `Farm3DGltfParser.kt`, `Farm3DGltfCache.kt`, `Farm3DGltfGpuStore.kt` oluşturuldu. TRS/matris sahne düğümleri düzleştiriliyor, eksik normaller otomatik üretiliyor, `BASE_COLOR` dokular `512 px` sınırı ile arka planda çözülüyor ve `BOTTOM_CENTER` / `CENTER` / `ORIGIN` pivot + metre cinsinden yükseklik normalizasyonu uygulanıyor.
- **Paylaşılan önbellek ve EGL yaşam döngüsü:** `16 MiB` CPU LRU önbelleği (`Farm3DGltfCache`) tekil arka plan thread'i ile yüklemeyi yinelenen isteklerden arındırıyor. `Farm3DGltfGpuStore` tek VBO/`GL_TEXTURE2` kümesini birden fazla nesne örneği arasında paylaşıyor, `onContextLost()` ve `Farm3DView` `onDispose` içinden `releaseGpuResources()` ile VRAM temizliği yapıyor.
- **Shader, seçim ve prosedürel güvence:** `Farm3DShaders.kt` içindeki `#ifdef AVLU_MODEL_UV_TEX` varyantı G1/G2 aydınlatma, sis, kar, nokta ışık ve `MaterialFinishCatalog` renk özelleştirmesi (`uModelTint`) ile birebir uyumlu. `Farm3DGltfGpuStore.buildWorldPickMesh` tam üçgen ışın seçimini koruyor; eksik/bozuk dosyalarda çökme yerine `GltfLoadStatus` tanılaması kaydedilip otomatik prosedürel fallback (`Farm3DPropModels`) çiziliyor.
- **CC0 ilk örnek varlık (`anadolu_amphora`):** `app/src/main/assets/avlu_models/anadolu_amphora.glb` (24.652 B, 880 üçgen, `64×64` PNG doku, CC0-1.0) eklendi; `GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`, `Farm3DMath.decorCollisionBox` ve test bahçesine (`test_anadolu_amphora`) entegre edildi.

### 10.2 Doğrulama kanıtı
- **Derleme:** `compile_applet` başarılı.
- **Birim / Robolectric testleri:** `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **166/166 geçti** (21 suite, 0 hata, 0 atlanan). `Farm3DGltfLoaderTest` (**10/10**): gerçek `.glb` + `64×64` PNG doku/normalizasyon doğrulaması, dünya uzayı `FarmPickMesh` seçimi, `.gltf` `data:` URI + TRS hiyerarşi/normal üretimi, `encodeGlb` + indeksli `COLOR_0`/PBR/rig meta veri gidiş-dönüşü, CPU LRU isabet/bellek sınırı tahliyesi, bozuk/eksik asset fallback izolasyonu, katalog doğrulama, `./` normalleştirme + traversal/NaN/indeks reddi, aynalı düğüm sarım düzeltmesi + çoklu skin `JOINTS_0`/`WEIGHTS_0` tespiti ve `invalidate`/`shutdown` yeniden kullanımı.
- **Canlı emülatör / ADB:** Konteyner ortamında erişim yok; görsel kalite, shader tint ve etkileşim streaming emülatörde kullanıcı tarafından doğrulanmalı.

### 10.3 Geçmişe yönelik hata denetimi ve G4/G5 hazırlıkları (27.12.2026)
- **Thread & GPU yaşam döngüsü düzeltmesi:** `Farm3DGltfCache` artık tembel (lazy) yeniden oluşturulabilen executor kullanıyor ve `releaseGpuResources()` sırasında `shutdown()` çağrılarak yüzey kapatıldığında OS thread sızıntısı önleniyor. `invalidate()`/`clear()` için nesil (generation) anahtarı eklendi; `releaseGpuResources()` ve `onSurfaceCreated()` tüm uniform handle'larını ve `initStage = 0` durumunu sıfırlıyor; `preparedAtlasFuture.get(2000ms)` ile açılışta olası ANR riski kapatıldı.
- **Kat/Önbellek ve kare-başı performans düzeltmeleri:** `propsDigest` içine eksik olan `decor.floorLevel` eklendi (kat değişiminde eski mesh/pick önbelleğini önler). Kare başı gereksiz LRU/`cacheHits` güncellemesi `loadedDigest(...)` ile kaldırıldı ve `activeModelIdsScratch` ile `onDrawFrame` içi `HashSet` tahsisi sıfırlandı.
- **glTF ayrıştırıcı sertleştirmeleri:** `resolveSafeRelativePath` (`./` normalleştirme, `..`/mutlak yol reddi), aralık dışı indeks reddi, `NaN`/`Infinity` köşe engeli, pozitif ölçek kontrolü, negatif determinantlı (aynalı) düğümlerde üçgen sarım yönü düzeltmesi ve çok satırlı Base64 (`getMimeDecoder`) yedeği eklendi.
- **G4/G5/G8 hazırlıkları:** `uAlphaCutoff` uniformu (`OPAQUE`=-1, `MASK`=`alphaCutoff`, `BLEND`=0.01 + `glDepthMask(false)` + `try/finally` GL durum kurtarma), `ExternalModelSpec.symmetricFootprint` + `Farm3DModelCatalog.isSymmetric`/`validate()`, `Farm3DGltfGpuStore.hasUploaded()`, `Farm3DGltfCache.diagnosticsSummary()` ve G5 için çoklu-skin (`skinCount`, `totalJointCount`) + `JOINTS_0`/`WEIGHTS_0` algılaması eklendi.

### 10.4 İleriye dönük hazırlık modülleri — G4 / G5 / G8 / G13 (27.12.2026)
- **G13 Merkezi Kalite Profili (`Farm3DQualityProfile.kt`):** `LOW`, `BALANCED`, `HIGH` ve `AUTO` (yazılım GL için otomatik `LOW` bütçesine düşer) kademeleri tek kaynakta toplandı ve `Farm3DRenderer.kt` içine bağlandı (aktif/boşta FPS hedefleri, `useFastShader`, `uFogStart`/`uFogEnd` ve `gltfGpuStore.trimUnused` GPU bütçesi).
- **G4/G10 Doğa ve Çimen Hazırlığı (`Farm3DFoliagePrep.kt`):** `Farm3DWorld.WallBox` engelleme kutularına ve yoğunluk çarpanına uyan deterministik seyrek foliage dağıtımı (`scatterSparseFoliage`) ile rüzgâr salınımı + karakter geçerken eğilme/yükseklik düşme matematiği (`computeGrassBendAndSway`) eklendi.
- **G5/G6/G7 İskelet ve IK Çekirdeği (`Farm3DSkeleton.kt`):** Android native stub bağımlılığı olmadan saf Kotlin en kısa yol `slerp`, klip örnekleme/döngüleme/crossfade, topolojik `world * inverseBind` matris paleti, boy/en ölçekli etkileşim soket çözümü (`resolveScaledSocket`) ve analitik 2 kemik IK (`solveTwoBoneIk`) eklendi. Birim test (`Farm3DNextStagePrepTest`) sırasında `computeSkinMatrices` içindeki ortak `localMat` ezilme hatası yakalanıp üst kemik önce çözülecek şekilde düzeltildi.
- **G3/G4/G8 Ön-Uçuş Varlık Denetçisi (`Farm3DGltfManifest.kt` + `ModelCategory`):** Kategori bazlı üçgen/doku/CPU bellek bütçeleri, `BOTTOM_CENTER` zemin pivot kontrolü, bozuk sınır/UV ve eksik `JOINTS_0`/`WEIGHTS_0` uyarıları ile eksik dosya listeleme (`findMissingAssets`) eklendi. Mevcut `anadolu_amphora.glb` denetimden sıfır uyarıyla geçti.
- **Doğrulama:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **172/172 geçti (22 suite, 0 hata, 0 atlanan; `Farm3DNextStagePrepTest` 6/6 dahil)**.

