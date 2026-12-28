# G2 — Texture Pack Entegrasyonu (StylizedTextures → Avlu)

**Tarih:** 27 Aralık 2026  
**Dal:** `codex/avlu-g2-texture-pack` (`main` @ `a612ecf` üzerinden; 27.12.2026'da kullanıcı talebiyle `main`'e merge edildi — merge commit `4eeb2ba`, `origin/main`'e push edildi)  
**Durum özeti:** 25 hedef slotun **11'i** uyumlu albedo kaynaklarıyla dolduruldu ve `app/src/main/assets/avlu_textures/` altına kayıpsız WebP olarak eklendi. Kalan **14 slot** için kaynak sette karakter/uyum açısından uygun doku yok; bu malzemeler mevcut prosedürel shader fallback'ini kullanmaya devam eder. **Lisanslar doğrulanmadı** (bkz. §6).

İlgili belgeler: [AVLU_ASSETS.md](../AVLU_ASSETS.md) · [AVLU_PROGRESS.md](../AVLU_PROGRESS.md) · [AVLU-G1-TEXTURES.md](AVLU-G1-TEXTURES.md)

## 1. Kaynak envanteri

- Kaynak klasör: `C:\Users\MHKun\Downloads\texture_sources\` — **50 PNG** (49 × 4096×4096, 1 × 2048×2048), orijinaller değiştirilmedi.
- Lisans dosyası/metadata: yok. Dosya adları `Stylized_*` (StylizedTextures adlandırması); indirme kaynağı/koşulu teyit edilmedi.
- Kaynak türleri: ahşap/kalas (10), taş/kaya/tuğla/kiremit/karo/sıva (27), toprak/çim (5), kabuk (3), saz çatı (3), prop (sandık/çit, 2). Kumaş, metal, seramik, beton, duvar kağıdı, deri, plastik, kadife, mermer kaynağı yok.
- Kaynaklarda alpha yok (tümü opak); yalnızca `Crate_001` ve `Wood_Fence_001` siyah zeminli prop panelleri olduğu için elendi. `Stone_Wall_002_height` bir height map'tir, albedo değildir.

Her kaynak için boyut, ortalama RGB/parlaklık/doygunluk, kenar dikiş oranları ve metadata taraması yapıldı; 50 kaynağın 2×2 döşemeli görsel incelemesi ve adayların nötrleştirilmiş önizlemeleri karşılaştırıldı.

## 2. Eşleme tablosu (11/25)

Hedef başlık: doku **yüksek parlaklıklı nötr gri detay haritası** olarak kullanılır; renk shader'daki `vColor.rgb * surface.rgb` çarpımından gelir. Böylece `MaterialFinishCatalog` renkleri, mevsim/kar/gece tonlamaları ve mevcut vertex renkleri (`ROOF_TERRA=0xB8593E`, wicker `0xDFBD68` vb.) aynen korunur.

| # | Slot (dosya) | Materyal ID | Tier | Kaynak dosya | Kaynak seam (H/V) | Kaynak ort./ss | Hedef ort./ss | Son ort./ss | Son min–maks (0–255) | Boyut |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | `wood.webp` | `WOOD` (3) | 1 | `Stylized_Wood_Planks_002_basecolor.png` | 0,87 / **1,72** | 0,317 / 0,079 | 0,870 / 0,058 | 0,870 / 0,058 | 152–252 | 47.714 B |
| 2 | `grass.webp` | `GRASS` (1) | 1 | `Stylized_Grass_002_color.png` | 0,92 / 0,95 | 0,358 / 0,038 | 0,860 / 0,062 | 0,860 / 0,062 | 154–252 | 49.836 B |
| 3 | `soil.webp` | `SOIL` (2) | 1 | `Stylized_Dry_Mud_001_color.png` | 1,03 / 0,83 | 0,276 / 0,031 | 0,850 / 0,060 | 0,850 / 0,060 | 138–253 | 49.690 B |
| 4 | `stone.webp` | `STONE` (4) | 1 | `Stylized_Stone_Wall_001_basecolor.png` | 0,80 / **2,32** | 0,287 / 0,026 | 0,860 / 0,060 | 0,860 / 0,060 | 135–250 | 48.828 B |
| 5 | `plaster.webp` | `PLASTER` (8) | 1 | `Stylized_Bricks_002_color.png` | 0,67 / **3,54** | 0,416 / 0,020 | 0,920 / 0,030 | 0,920 / 0,030 | 171–252 | 39.274 B |
| 6 | `roof.webp` | `ROOF` (6) | 1 | `Stylized_Roof_Tiles_001_basecolor.png` | 0,33 / **2,12** | 0,343 / 0,084 | 0,860 / 0,060 | 0,860 / 0,060 | 152–251 | 40.074 B |
| 7 | `brick.webp` | `BRICK` (14) | 1 | `Stylized_Bricks_001_color.png` | 0,95 / 1,13 | 0,396 / 0,058 | 0,860 / 0,060 | 0,860 / 0,060 | 141–252 | 48.510 B |
| 8 | `tile.webp` | `TILE` (5) | 1 | `Stylized_Tiles_001_basecolor.png` | **3,59 / 2,36** | 0,316 / 0,032 | 0,880 / 0,052 | 0,880 / 0,052 | 151–252 | 46.358 B |
| 9 | `flagstone.webp` | `FLAGSTONE` (16) | 2 | `Stylized_Stone_Floor_005_basecolor.png` | 0,64 / 0,70 | 0,279 / 0,030 | 0,860 / 0,060 | 0,860 / 0,060 | 146–253 | 49.588 B |
| 10 | `wicker_straw.webp` | `WICKER_STRAW` (20) | 2 | `Stylized_Thatched_Roof_003_basecolor.png` | 1,13 / 0,43 | 0,467 / 0,083 | 0,870 / 0,055 | 0,870 / 0,055 | 150–252 | 48.068 B |
| 11 | `bark.webp` | `BARK` (21) | 3 | `Stylized_Bark_001_basecolor.png` | 0,81 / 0,78 | 0,387 / 0,113 | 0,850 / 0,062 | 0,850 / 0,062 | 146–252 | 49.816 B |

**Toplam:** 11 dosya, **517.756 bayt (505,6 KiB)** — aynı içeriğin 32-bit PNG karşılığı 750.210 bayt (732,6 KiB), kayıpsız WebP ~%31 daha küçük. Yükleyicinin `512 px` örnekleme sınırı ve `248×248` iç alanı nedeniyle 256×256 tam çözünürlüktür; 4096 px kaynakların APK'ya girmesi yalnızca boyut/decode maliyeti getirirdi.

### Seçim gerekçeleri (öne çıkanlar)

- **`wood`:** `Wood_Planks_002` (sıcak altın-kahve kalaslar, küçük çivi detayları) nötr gri detayda en okunaklı ve genel amaçlı ahşap yüzeyi verdi (`MaterialFinishCatalog` tonlarıyla çarpılınca tüm ahşap bitişleri ayırt edilebilir kalıyor). `Wood_Planks_003` daha kısa/parçalı, `Wood_Planks_004`/`Floor_001` perçin ve parke desenleriyle daha spesifik, `Wood_Wall_001` dolap kapağı paneli.
- **`stone`:** `Stone_Wall_001` (sıralı moloz taş örgü + derzler) "yontma/kırma taş duvar" hedefine en yakın aday. Yüksek dikey dikiş oranı (2,32) onarıldı. `Bricks_004` (yosunlu taş bloklar) 8,65'lik dikey dikişle uyumsuz; `Stone_Floor_*` adayları zemin dokusu olduğundan `flagstone`/alternatif olarak değerlendirildi.
- **`plaster`:** `Bricks_002` kaynakta düz kırmızı sıva benzeri yüzey (hafif mala/çizik izleri); nötr %92 ort. parlaklık ve düşük kontrastla (ss 0,030) sıva dokusu verir. Dikey dikiş 3,54 → onarıldı.
- **`roof`:** `Roof_Tiles_001` Akdeniz oluklu/balık sırtı kiremit görünümünü en iyi karşılayan aday; mavi `Roof_Tiles_002` ve yeşil `Wood_Shingles_002` stil olarak uzak. Dikey dikiş 2,12 → onarıldı.
- **`tile`:** `Tiles_001` düzenli kare karo ızgarası ile hedefe uyuyor (`Tiles_002`/`Tiles_004` düzensiz kırma desenler, `Tiles_003` mavi havuz karosu, `Terracotta_Tiles_002` altıgen). Yatay/dikey dikiş 3,59/2,36 → onarıldı.
- **`flagstone`:** `Stone_Floor_005` (yosunlu, doğal kayrak/flagstone) düşük dikiş oranıyla (0,64/0,70) seçildi.
- **`wicker_straw`:** `Thatched_Roof_003` saz lifi dokusu hasır/saman hissini nötr gri detayda iyi veriyor; yatay oluk yönü `wicker_straw` kullanım alanlarında (sepet, veranda mobilyası, saman balyası) kabul edilebilir.
- **`bark`:** `Bark_001` dikey yarıklı, açık tonlu kabuk dokusu; `Bark_002/003` daha koyu ve sert.

## 3. Eksik veya uyumsuz slotlar (14/25)

Detaylı tablo `AVLU_ASSETS.md` §4.3'tedir. Özet:

- **Tier 1:** 8/8 tamam.
- **Tier 2:** `flagstone`, `wicker_straw` eklendi. `fabric`, `metal`, `ceramic`, `wallpaper` kaynak sette yok; `painted_wood` adayları (panel/kalıt desenli ahşap) saten boyalı yüzey karakterine uymuyor; `concrete` adayları (poligonal taş/çakıl) düz beton değil.
- **Tier 3:** `bark` eklendi. `wood_cathedral` / `wood_pine` için kaynak ahşapların tümü kalas/parke/panel ekli olduğundan kavisli hareli veya düz İskandinav damar karakteri elde edilemiyor; `leather`, `plastic`, `velvet`, `marble`, `metal_matte`, `metal_polished` kaynakta yok.

Bu 14 slotun dosyası **bilinçli olarak eklenmedi**: uyumsuz bir doku eklemek (ör. metal yerine ahşap, beton yerine taş) prosedürel shader'dan daha kötü görünür ve yanıltıcı olurdu. Yükleyici bu malzemeler için LUT'ta `alpha=0` bırakır; shader prosedürel dalı çalıştırmaya devam eder. Öneri: eksikler için TEX-02 (Poly Haven / AmbientCG, CC0) ve aynı 256 px nötr gri dönüşüm hattı.

## 4. Teknik uyumluluk ve dönüştürme hattı

### 4.1 Mevcut sistemle uyum

- **Yükleme:** `Farm3DTextureAtlas.prepare` `assets.list("avlu_textures")` içinde `ad` için önce `.webp` sonra `.png` arar → 11 `.webp` bulunur, arka plan thread'inde (`avlu-texture-preload`) çözülür. Kod değişikliği gerekmedi.
- **Boyut / opaklık:** Tüm dosyalar 256×256 kare, alpha yok (opak). Loader `256→248` bilineer ölçekleme ve 4 px wrap gutter uygular; `wrapTileRgba` periyodik komşuluğu koruduğu için ölçekleme sonrası dikiş oluşmaz.
- **Atlas:** 11 tile → `compactGridFor(11)` = **4×4 slot, 1024×1024 RGBA = 4 MiB VRAM** (+ 32×1 LUT). Slot sırası `Farm3DTextureAtlas.names` sırasıyla: `wood`(0,0), `grass`(1,0), `soil`(2,0), `stone`(3,0), `plaster`(0,1), `roof`(1,1), `brick`(2,1), `tile`(3,1), `flagstone`(0,2), `wicker_straw`(1,2), `bark`(2,2). (Kodda LUT otomatik hesaplanır; bu liste doğrulama içindir.)
- **Tint modeli:** Saf gri (R=G=B, chroma farkı 0) olduğundan `vColor.rgb * surface.rgb` çarpımı rengi yalnızca parlaklıkta ölçekler; ton kayması yoktur. Ort. %85–92 parlaklık, tintlenen yüzeylerin aşırı kararmasını önler; `MaterialFinishCatalog` bitiş renkleri, gece/kar/mevsim tintleri ve shader'daki `effGloss`/Fresnel bloğu korunur.
- **UV / tekrar:** Shader triplanar `fract(uv)` (1 dünya birimi = 1 tile) kullanır; doku kenarları periyodik olduğu için her yönde dikişsiz tekrar eder. Malzeme bazlı UV ölçeği hâlâ G2/G3 açık kararıdır (LUT'un boş B kanalı veya uniform).
- **Fallback:** Eksik 14 malzeme ve `PLAIN/FOLIAGE/WATER/SKIN/HAIR/GLASS/FROSTED_GLASS` prosedürel shader'da kalır. Bozuk/şeffaf dosya yüklenmez; tüm dosyalar doğrulandı.

### 4.2 Dönüştürme hattı

1. **Okuma:** 4096×4096 kaynak PNG → `32bppArgb`; alpha tüm kaynaklarda 255.
2. **Luminance:** BT.709 `Y = 0.2126 R + 0.7152 G + 0.0722 B` (float, 0–1).
3. **Ölçekleme:** 4 kademe 2×2 box-average (4096 → 2048 → 1024 → 512 → 256). Box ortalama, periyodik kenar komşuluğunu bozmaz ve alias'ı önler.
4. **Dikiş onarımı (periyodik gradyan düzeltmesi):** Her satırda `d = v[0] − v[255]`; `v[x] ← v[x] − d · 0.5·cos(πx/255)` (sütunlarda da aynı). 3 geçiş + son normalizasyon sonrası kenar farkı tam 0'a çekilir; ortalama mutlak düzeltme düşük dikişli dokularda ~1–3/255, belirgin dikişli dokularda ~6–9/255'tir (doku içinde yumuşak, düşük frekanslı ton geçişi; görsel önizlemede bant oluşmaz).
5. **Normalizasyon:** Önce ortalama/ss standardizasyonu, ardından yumuşak doygunluk (soft-knee): `>0.86` üstü `0.992`'ye, `<0.40` altı `0.30`'a tanh ile yaklaşır (sert kırpma yok). Hedef ort./ss'e yakınsayana kadar offset/ölçek ayarlanır (son ort./ss tabloda birebir).
6. **Son dikiş ve byte dönüşümü:** Son periyodik düzeltme + kenar eşitleme; 8-bit yuvarlama sonrası kenar baytları eşitlenir. Tüm çıktılarda `seamH = seamV = 0.00`, `chroma = 0`, `alpha = [255,255]`.
7. **Kodlama:** Headless Chrome (`--headless=new --dump-dom`, canvas `toDataURL('image/webp', 1.0)`) → **kayıpsız WebP (VP8L + VP8X + sRGB ICCP)**. Chrome'da geri yükleme/karşılaştırma: tüm 11 dosyada `maxAbsErr = 0`, `meanAbsErr = 0` (kayıpsız doğrulandı). Referans karşılaştırması: q=0.95 kayıplı 219,5 KiB (maks hata 7) ve q=0.98 264,5 KiB (maks hata 5) iken kayıpsız 505,6 KiB; nötr tint haritalarında renk/sapma riskini sıfırlamak ve "kayıpsız/yüksek kalite WebP" kuralını karşılamak için kayıpsız seçildi.

### 4.3 Değişen proje dosyaları

- **Eklendi:** `app/src/main/assets/avlu_textures/{wood,grass,soil,stone,plaster,roof,brick,tile,flagstone,wicker_straw,bark}.webp`
- **Silindi:** `app/src/debug/assets/avlu_textures/wood.png` (G1 teknik örnek; `docs/AVLU-G1-TEXTURES.md`'deki G2 planı uyarınca üretim `wood.webp` ile değiştirildi).
- **Güncellendi:** `app/src/test/java/com/example/Farm3DTextureAtlasTest.kt` — 11 üretim tile'ının yüklendiğini, opak + nötr gri olduğunu, her tile için 256×256×4 bayt ve `4×4` / `1024×1024` kompakt atlas üretildiğini doğrular (eski test debug `wood.png` ve tek tile `256×256` bekliyordu). `@GraphicsMode(NATIVE)` eklendi: Robolectric'in legacy bitmap shadow'u WebP'yi çözemeyip boş `100×100` bitmap döndürdüğü için test gerçek native çözücüyle çalışmalıdır (CI Linux'ta zaten varsayılan).
- **Kod değişikliği yok:** Shader, atlas düzeni, loader, tint kataloğu ve oynanış aynen korundu.
- **Belgeler:** `AVLU_ASSETS.md`, `AVLU_PROGRESS.md`, `docs/AVLU-G1-TEXTURES.md`, `docs/AVLU-G2-TEXTURES.md` (bu dosya).

## 5. Doğrulama kanıtları

### 5.1 Görsel ve sayısal kontroller (gerçekleştirildi)

- **Kaynak envanteri:** 50 PNG boyut/format/alpha/parlaklık/ss/ton/seam taraması; PNG metadata taraması (lisans/atıf metni yok).
- **2×2 döşeme önizlemeleri:** 50 kaynağın tümü ve 11 final dokusu düz + kontrastı güçlendirilmiş (150–255 → 0–255) + örnek vertex renkleriyle tintlenmiş olarak incelendi; final dokularda dikiş çizgisi/tekrar deseni bozulması görülmedi.
- **Ölçümler:** Her final PNG için boyut, alpha aralığı, chroma farkı, ort./ss, kenar farkı (seamH/seamV = 0,00) ölçüldü; WebP dosyaları Chrome'da çözülüp piksel-piksel karşılaştırıldı (`maxAbsErr = 0`).
- **Atlas hesabı:** `compactGridFor(11)` → 4×4, 1024×1024 (4 MiB VRAM); APK varlık toplamı 517.756 B.

### 5.2 Otomatik testler

- **Yerel ortam:** Android SDK/`local.properties` sistemde yoktu; `C:\Users\MHKun\AppData\Local\Temp\opencode\android-sdk` altına geçici cmdline-tools + `platforms;android-37.0` + `build-tools;36.0.0` + `platform-tools`, ayrıca geçici fake `app/google-services.json` ve `debug.keystore` (ikisi de `.gitignore`'da) oluşturuldu. Windows'ta Türkçe yerel ayar Conscrypt'in native kütüphane adını bozduğundan testler `JAVA_TOOL_OPTIONS="-Duser.language=en -Duser.country=US"` ile çalıştırıldı (proje değişikliği değil).
- **Çalıştırılan komut:** `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` (Temurin JDK 21.0.13, `ROBOLECTRIC_DEPENDENCY_REPO_URL` Maven Central Google aynası).
- **Sonuç:** **BUILD SUCCESSFUL** — `:app:assembleDebug` başarılı (`app/build/outputs/apk/debug/app-debug.apk`, 41,62 MB); `:app:testDebugUnitTest` **146/146 test geçti** (19 suite, 0 hata, 0 atlanan). Atlas testleri: `Farm3DTextureAtlasTest` 1/1, `Farm3DTextureAtlasLayoutTest` 5/5.
- **İlk deneme ve düzeltme:** (1) Windows'ta Robolectric varsayılan olarak legacy bitmap shadow kullandı; WebP için boş `100×100` bitmap döndürdüğü için test `Tile 3 must stay fully opaque expected:<255> but was:<0>` ile başarısız oldu. Teste `@GraphicsMode(NATIVE)` eklendi; Robolectric'in Windows native DLL'i libwebp içeriyor ve `wood.webp`'yi `256×256 ARGB_8888`, `mime=image/webp`, `hasAlpha=false` olarak çözdü; örnek pikseller (`FFE2E2E2`, `FFE1E1E1`, …) 256 px PNG referansıyla birebir aynı çıktı. (2) İlk Gradle çağrısında Türkçe yerel ayar nedeniyle `conscrypt_openjdk_jni-wındows-x86_64` bulunamadı (`UnsatisfiedLinkError`); `JAVA_TOOL_OPTIONS` ile İngilizce yerel ayar verilerek aşıldı. Her ikisi de yalnızca yerel Windows ortamına özgüdür; Linux CI'da `@GraphicsMode(NATIVE)` zaten varsayılandır.
- **APK içerik kontrolü:** `jar tf app-debug.apk` → `assets/avlu_textures/` altında 11 `.webp` (wood, grass, soil, stone, plaster, roof, brick, tile, flagstone, wicker_straw, bark) paketlenmiş; `wood.png` yok.
- **CI (GitHub Actions):** `main`'e push ile `Android CI` workflow'u tetiklenir; bu oturumda CI sonucu beklenmedi, yerel çalıştırma yukarıdaki gibidir.

### 5.3 Cihaz / emülatör kontrolleri (yapılmadı — kullanıcı/streaming ortam gerekli)

- Gerçek cihaz/emülatörde 11 malzemenin görünümü, ahşap renk özelleştirmeleri, gece/kar/mevsim tonları, EGL context yeniden yükleme, FPS/frame time ve bellek ölçümü bu ortamda yapılamadı (ADB/emülatör yok).
- Release APK'da eski debug test deseninin bulunmadığı ve atlasın release'te de yüklendiği cihazda doğrulanmalıdır.

## 6. Lisans durumu ve yapılması gerekenler

- **Durum:** 11 varlığın tamamı **"lisans doğrulanmadı"**. Kaynak klasörde lisans dosyası, README, arşiv veya PNG metadata'sı yok; dosya adları StylizedTextures adlandırmasına (`Stylized_<Ad>_<NN>_<map>.png`) uyuyor.
- **Bilinen koşul (doğrulanmamış):** `AVLU_ASSETS.md` §2'de kayıtlı olduğu üzere StylizedTextures ücretsiz dokuları aksi belirtilmedikçe CC0; ancak bazı paketler (Patreon vb.) farklı koşullara sahip olabilir. Bu dosyaların hangi indirme/satın alma yoluyla elde edildiği bu oturumda teyit edilemiyor.
- **Gerekli aksiyon:** Kullanıcı indirme sayfasını/sipariş kaydını paylaşmalı veya kullanım koşulunu teyit etmeli; lisans doğrulanana kadar bu varlıklar dış dağıtım/ticari yayın için onaylı sayılmamalıdır. Teyit edilemezse 11 yüzey Poly Haven/AmbientCG (CC0) dokularıyla aynı hat kullanılarak değiştirilmelidir.
- Kaynak orijinal dosyalar (`texture_sources/`) repoya eklenmedi; yalnızca türetilmiş 256 px WebP'ler projededir.

## 7. Sonraki adımlar

1. **Lisans teyidi** (kullanıcı) → `AVLU_ASSETS.md` §4.1'de durum güncellemesi.
2. **Eksik 14 yüzey** için CC0 kaynak seçimi (öncelik: `fabric`, `metal`, `painted_wood`, `ceramic`, `concrete`, `leather`, `marble`; ardından `wood_cathedral`, `wood_pine`, `metal_matte`, `metal_polished`, `plastic`, `velvet`, `wallpaper`). Her yeni doku 256×256 nötr gri + dikişsiz olarak aynı hattan geçirilmeli; 16 dokuya kadar atlas `1024×1024`, 17+ dokuda `2048×1024` olur.
3. **Cihaz doğrulaması:** Emülatör/cihazda görsel kontrol, renk özelleştirmeleri, gece/kar, EGL yeniden yükleme, FPS/bellek.
4. **UV ölçeği (isteğe bağlı):** Büyük duvar/zeminlerde 1 m tekrar sık geliyorsa LUT B kanalıyla malzeme bazlı UV ölçeği (0.5×–2×) eklenebilir; bu kod değişikliği bu dalda yapılmadı.
5. `main`'e merge edildi (`4eeb2ba`); CI (`assembleDebug`, `testDebugUnitTest`) GitHub Actions'ta doğrulanacak.

## 8. Ek (28.12.2026) — G4 CC0 Doğa Yüzeyleri + `Doğa Dokuları` Kategorisi

- Çalışma alanındaki `model_sources/Ultimate_Stylized_Nature/glTF-20261228T115723Z-1-001/glTF/` (CC0) içinde bulunan kullanılabilir 5 opak yüzey dokusu (`Rocks.jpg`, `BirchTree_Bark.jpg`, `PineTree_Bark.jpg`, `PalmTree_Trunk.jpg`, `MapleTree_Bark.jpg`) aynı 256×256 nötr-gri, tam opak, dikişsiz (`seam=0`) kayıpsız WebP hattından geçirilerek `app/src/main/assets/avlu_textures/{rock,birch_bark,pine_bark,palm_bark,maple_bark}.webp` (+125,4 KiB → toplam **16 dosya, 631,0 KiB**) olarak eklendi.
- 16 tile hâlâ `4×4` = `1024×1024` (4 MiB VRAM) kompakt ızgaraya sığdığı için GPU doku belleği artmadı; `LUT_WIDTH` 32→64 çıkarılarak `ROCK(32)..MAPLE_BARK(36)` slotları bağlandı.
- Bilerek hariç tutulanlar: `*_Leaves.png`/`Flowers.png` (alfa kesimli yaprak/çiçek kartları), `Grass.png` (dikey ot gradyanı — düz çim için `grass.webp` kullanılıyor) ve `NormalTree_Bark.jpg` (`maple_bark` ile benzer + 17. tile VRAM'i 8 MiB'e çıkaracağı için 16 slotta tutuldu). Yerel masaüstü `texture_sources/` dosyaları bu konteynerde bulunmadığından dokunulamadı.
- **UI:** **Düzenle → Ekle** çubuğuna **Doğa Dokuları** (`nature_textures`) kategorisi eklendi (10 dış zemin/kabuk malç/kaya/çayır/toprak yüzeyi + **Temizle**); seçildiğinde bahçe/avlu zeminine dokunularak dış mekan zeminleri düz kotla boyanabiliyor veya doğal çime döndürülebiliyor (`183/183` birim testi geçti).

## 9. Ek (28.12.2026) — G2 Part 2: `texture_sources/` İçinden 11 Eksik Tier 2/3 Slotunun Entegrasyonu

- `texture_sources/` (36 ham dosya, `licenseState: unverified`) içinden eksik 14 slotun **11'ine** en temiz seam/karakter eşleşmesi seçildi ve aynı G2 hattıyla (`256×256`, merkez kırpımlı kare, BT.709 nötr gri, kozinüs periyodik dikiş onarımı `seam=0/0`, soft-knee normalizasyon ort. `0,865–0,920` / ss `0,032–0,048`, kayıpsız WebP `maxAbsErr=0`) işlendi:
  - `fabric.webp` (`Fabric087`, 40.894 B), `metal.webp` (`metal_plate`, 36.480 B), `painted_wood.webp` (`PaintedWood008A`, 38.218 B), `ceramic.webp` (`rounded_square_tiled_wall`, 32.790 B), `concrete.webp` (`granular_concrete`, 45.934 B), `wallpaper.webp` (`fabric_pattern_07_col_1`, 35.550 B), `leather.webp` (`brown_leather`, 46.374 B), `velvet.webp` (`velour_velvet`, 43.450 B, `1024×985` merkez kırpımlı), `marble.webp` (`Marble016`, 45.102 B), `metal_matte.webp` (`Metal009`, 28.268 B), `metal_polished.webp` (`Metal011`, 28.888 B).
- **Atlas / bellek etkisi:** Toplam **27 dosya / 1.068.130 B (`1.043,1 KiB`)** → `compactGridFor(27)` = **`8×4` (`2048×1024`, 8 MiB VRAM)**; `MAX_SLOTS = 32` sınırının altında (5 boş slot kaldı).
- **Kalan eksik slotlar (3/25):** `wood_cathedral`, `wood_pine`, `plastic` (uygun kaynak yok; prosedürel shader fallback'te kalır).
- **Doğrulama:** `Farm3DTextureAtlasTest` 27 tile ve `8×4` (`2048×1024`) olarak güncellendi; `compile_applet` başarılı, `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **199/199 test geçti (27 suite, 0 hata, 0 atlanan)**.
- **Lisans uyarısı:** Eklenen 11 dokunun tamamı **`licenseState: unverified` / "lisans doğrulanmadı"** durumundadır; dış dağıtım/ticari yayın öncesi kullanıcı tarafından kaynak lisans belgesi teyit edilmelidir.

