# G4 — Çevresel 3D Asset Pack (Quaternius Ultimate Stylized Nature)

**Tarih:** 28 Aralık 2026  
**Kapsam:** Avlu'nun G3 glTF/GLB altyapısı üzerinde CC0 lisanslı Quaternius **Ultimate Stylized Nature** paketinden seçilen 7 doğa modelinin optimize edilerek `app/src/main/assets/avlu_models/` altına eklenmesi, katalog/özelleştirme/çarpışma/fallback/test entegrasyonu.

İlgili belgeler: [AVLU-G3-GLTF.md](AVLU-G3-GLTF.md) · [AVLU_ASSETS.md](../AVLU_ASSETS.md) · [AVLU_PROGRESS.md](../AVLU_PROGRESS.md)

## 1. Kaynak ve Lisans

- **Kaynak:** `model_sources/Ultimate_Stylized_Nature/` (ham paket, `model_sources/.gitignore` ile `Textures-*/` ve `**/*_Normal.png` hariç tutulur; APK'ya girmez).
- **Lisans:** `License.txt` → **CC0 1.0 Universal** (kamu malı). Not: lisans metninde paket adı "Ultimate Platformer Pack by @Quaternius" olarak geçmektedir; Quaternius paketleri CC0 olarak yayımlanır.
- **Seçilen glTF kaynakları:** `glTF-20261228T115723Z-1-001/glTF/` altındaki `MapleTree_1`, `BirchTree_1`, `DeadTree_5`, `Bush_Flowers`, `Bush_Large`, `Flower_1_Clump`, `Grass_Large`.
- **Pakette kaya glTF'i yoktur** (`Rocks.jpg` tek başına var); bu partide kaya eklenmedi.

## 2. Optimizasyon ve GLB Paketleme

Her kaynak glTF, `glb` olarak yeniden paketlendi (üretim script'i bu oturumda geçici klasörde çalıştırıldı; çıktılar depoda):

- **Normal map'ler çıkarıldı:** Shader `normalTexture` örneklemediği için materyalden silindi; yalnızca `baseColorTexture` tarafından kullanılan texture/image'lar yeniden indekslenerek gömüldü.
- **Doku küçültme (bütçeler `Farm3DGltfManifest.budgetForCategory`):**
  - `TREE` (≤ 6.500 üçgen, ≤ 512 px, ≤ 4 MiB): yapraklar 512 px RGBA PNG (alfa korumalı), kabuk 256 px JPEG (q85); `dead_tree` kabuğu 512 px.
  - `FOLIAGE` (≤ 1.500 üçgen, ≤ 256 px, ≤ 1 MiB): tüm PNG'ler 256 px RGBA, `grass_tuft` 256 px JPEG.
- **Alfa kesme:** Orijinal `BLEND` yaprak/çiçek materyalleri mobil dostu **`MASK` (`alphaCutoff = 0.5`)** yapıldı; G3 GPU store `MASK` modunda derinlik yazar ve kesme uygular. `doubleSided` korunur (renderer zaten arka yüzey ayıklamasını kapatır).
- **Renk:** Model doğal renkleri korunsun diye `allowMaterialTint = false`; `defaultMatId` ağaçlara `WOOD`, çalı/çiçek/çime `FOLIAGE` (dokulu primitiflerde atlas/prosedürel doku devre dışı kalır).

## 3. Eklenen Modeller ve Katalog Kayıtları

| Model ID | Kaynak | GLB Boyutu | Üçgen | Doku (gömülü) | Kategori / Pivot | Hedef Yükseklik | İz (G×D) | Katalog ID |
|---|---|---|---:|---|---|---|---:|---|---|
| `maple_tree` | `MapleTree_1` | 237.644 B | 3.848 | Kabuk 256² JPEG + Yaprak 512² PNG | `TREE` / `ORIGIN` | 3,80 m | 3,56 × 2,80 m | `maple_tree` |
| `birch_tree` | `BirchTree_1` | 253.900 B | 4.596 | Kabuk 256² JPEG + Yaprak 512² PNG | `TREE` / `ORIGIN` | 3,80 m | 1,89 × 1,35 m | `birch_tree` |
| `dead_tree` | `DeadTree_5` | 61.884 B | 1.360 | Kabuk 512² JPEG | `TREE` / `ORIGIN` | 2,30 m | 1,27 × 1,35 m | `dead_tree` |
| `flowering_bush` | `Bush_Flowers` | 98.156 B | 478 | Yaprak 256² PNG + Çiçek 256² PNG (2× MASK) | `FOLIAGE` / `BOTTOM_CENTER` | 0,95 m | 1,36 × 1,39 m | `flowering_bush` |
| `leafy_bush` | `Bush_Large` | 36.296 B | 276 | Yaprak 256² PNG (MASK) | `FOLIAGE` / `BOTTOM_CENTER` | 1,05 m | 1,63 × 0,62 m | `leafy_bush` |
| `wildflower_clump` | `Flower_1_Clump` | 73.564 B | 620 | Çiçek 256² PNG (MASK) | `FOLIAGE` / `ORIGIN` | 0,55 m | 0,39 × 0,36 m | `wildflower_clump` |
| `grass_tuft` | `Grass_Large` | 10.184 B | 108 | Çim 256² JPEG (opak) | `FOLIAGE` / `ORIGIN` | 0,45 m | 0,67 × 0,47 m | `grass_tuft` |

**Toplam:** 771.628 B (~754 KiB) yeni model; `anadolu_amphora.glb` ile birlikte `avlu_models/` 796.280 B (8 dosya).

### Pivot ve ölçü kararları

- **Ağaçlar (`ORIGIN`):** Kaynak pivot gövde dibinde (y=0); taç asimetrik olduğu için `BOTTOM_CENTER` gövdeyi kaydırırdı. `ORIGIN` ile dönüş, seçim ve çarpışma gövde merkezinde kalır.
- **Çalılar (`BOTTOM_CENTER`):** Kaynak yaprakların bir kısmı kök düzleminin altına sarkıyor (`Bush_Flowers` minY ≈ -0,08; `Bush_Large` ≈ -0,18); `BOTTOM_CENTER` zemine tam oturtur (audit `UNGROUNDED_PIVOT` hatası vermez).
- **Küçük yer örtüsü (`ORIGIN`):** Kaynak taban zaten y≈0; ince taban kayması ihmal edilebilir (~0,01 m).
- **Ölçek:** `targetHeightMeters` parser tarafından normalize edilir; dekor ölçeği (`decor.scale`) uniform çarpan olarak uygulanır. `ModelCustomizationCatalog.capabilityForDecor` gerçek GLB sınırlarına eşit `refWidth/refHeight/refDepth`, `centerYOffset = height/2`, `UNIFORM_ONLY` ve ağaçlarda `WOOD`, bitkilerde `SURFACE` bölgeleri döner.

## 4. Oynanış Entegrasyonu

- **`Farm3DModelCatalog.entries`:** 7 `ExternalModelSpec` (`category`, `pivotMode`, hedef yükseklik, `snowMask` 0,32–0,68, `allowMaterialTint=false`, `allowProceduralFallback=true`, ağaçlar `symmetricFootprint=false`; çalılar/çiçek `flowering_bush` ve `wildflower_clump` `true`).
- **`GardenCatalog.accessories`:** 7 yeni dekor (`spriteCol = -1, spriteRow = -1`); 2D dekor tepsisinde `FarmSpriteManager` bu kayıtları dilimlemeyi atlar, `DecorTrayStrip` emoji geri dönüşünü gösterir.
- **`FarmLifeCatalog.placeableProps`:** 7 yeni `IsometricPropDef` — `category = "garden"`, **`isTree = false`** (dikim/büyüme/hasat döngüsüne girmez; ağaçlar dekor olarak yerleştirilir), `sheet = "nature"` ile 2D yerleşim/önizleme tepsisinde mevcut doğa sayfası hücreleri paylaşılır.
- **2D fallback görünümü:** `FarmSpriteManager` `NATURE` kategorisi yeni `placeableProps` kayıtlarını `nature` haritasına ekler; 3D motor kapalıyken 2D dünyada da görünürler.
- **`Farm3DMath.decorCollisionBox`:**
  - `maple_tree`, `birch_tree`: yarım iz 0,34 × 0,34 m (gövde koruması, taç değil)
  - `dead_tree`: 0,30 × 0,30 m
  - `flowering_bush`: 0,64 × 0,64 m
  - `leafy_bush`: 0,80 × 0,34 m (çit gibi uzun çalı)
  - `wildflower_clump`, `grass_tuft`: `null` (içinden geçilebilir yer örtüsü)
- **`Farm3DRenderer.decorTopHeightEstimate`:** `maple_tree`/`birch_tree` 2,10 m, `dead_tree` 1,30 m (pencere kanat açılımı engel hesabı için mevcut ağaçlarla uyumlu).
- **Tester bahçesi (`TesterGardenSeed.createDecor`):** Her yeni dekor için birer örnek: `test_maple_tree` (0,935/0,720), `test_birch_tree` (0,045/0,700), `test_dead_tree` (0,720/0,900), `test_flowering_bush` (0,335/0,545), `test_leafy_bush` (0,700/0,550), `test_wildflower_clump` (0,270/0,610), `test_grass_tuft` (0,440/0,600).
- **Prosedürel fallback (`Farm3DPropModels`):** GLB yüklenemezse devreye girer: `maple_tree` → meşe ağacı, `birch_tree` → limon ağacı, `dead_tree` → yeni çıplak ağaç (`buildDeadTreeFallback`), `flowering_bush` → yeni renkli çiçekli çalı (`buildFloweringBushFallback`), `leafy_bush` → yeni sık çalı (`buildLeafyBushFallback`), `wildflower_clump` → yeni çiçek öbeği (`buildWildflowerClumpFallback`), `grass_tuft` → yeni çim tutamı (`buildGrassTuftFallback`).

## 5. Doğrulama

- **Yerel derleme ve testler (28.12.2026, OpenCode):** `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **180/180 test geçti** (23 suite, 0 hata, 0 atlanan). `app-debug.apk` üretildi (44.505.669 B).
- **Yeni `Farm3DG4NaturePackTest` (8/8):**
  1. `catalogRegistersAllNatureModelsValidAndBundledAssetsExist` — `validate()` boş, tüm asset'ler `avlu_models/` içinde.
  2. `allCatalogModelsParseAuditCleanAndFitCategoryBudgets` — tüm katalog (amfora dahil) parse + `inspectPreparedAsset().isClean`, yükseklik normalizasyonu, doku/üçgen/CPU bütçeleri, pivot zemini.
  3. `natureModelsHaveExpectedGeometryMaterialsBoundsAndNoNormalMaps` — üçgen/doku/MASK sayıları, GLB'de `normalTexture` yok, 300 KB altı dosyalar, doku alfa/renk içeriği, capability ölçüleri.
  4. `natureDecorIdsAreWiredIntoGardenLifeCustomizationAndTesterSeed` — katalog/capability/seed/zone bağlantıları, `isTree=false`.
  5. `collisionBoxesProtectTreeTrunksAndBushesWhileGroundCoverStaysWalkable` — çarpışma kutuları ve 90° dönüş.
  6. `proceduralFallbacksBuildGeometryForEveryNatureDecorInAllSeasons` — tüm mevsimler ve seçim halkasıyla fallback.
  7. `wholeCatalogPreloadsThroughCacheWithinCpuBudgetAndLoadsWithoutFallback` — tüm katalog CPU LRU'da `LOADED`, fallback yok, doğa paketi ≤ 8 MiB.
  8. `testerSeedNaturePositionsStayInsideBoundsAndClearOfTheHouse` — seed konumları dünya içinde ve ev dışında.
- **Mevcut testler:** `Farm3DGltfLoaderTest` 10/10, `Farm3DNextStagePrepTest` 6/6, `Farm3DMathTest` 13/13, `MultiFloorTest` 9/9 ve tüm diğer suite'ler geçti.
- **Cihaz/emülatör görsel doğrulaması YAPILMADI** (bu ortamda emülatör yok). Kullanıcı streaming emülatörde şunları kontrol etmeli:
  - Yaprak/çiçek `MASK` kesimlerinin görünümü (sert kenar, siyah/pembe alfa halkası olmamalı), iki yüzlü yaprakların arka yüzü.
  - Ağaç/çalı ölçekleri, zemine oturma, seçim halkasının gövde/çalı merkezinde olması.
  - Gece/kış (kar maskesi) görünümü, gölge lekesi hizası.
  - 7 modelin aynı sahnede performansı (draw çağrısı/örnek başına maliyet).
  - Yeni "ağaçlar"ın dikilebilir/büyüyen ağaçlar olmadığını (dekor olarak anında yerleştiklerini) ve çim/çiçek öbeklerinin çarpışmasız geçilebildiğini doğrulamak.

## 6. Sonraki Adaylar

- Pakette kullanılmayan `PalmTree_*`, `PineTree_*`, `NormalTree_Leaves`, `Leaves_BW` ve `Rocks.jpg`; kaya glTF'i pakette olmadığı için kaya modeli G4'ün sonraki partisine (veya `Stylized_Nature_MegaKit` kaynağına) bırakıldı.
- Gerçek `oak_tree` / `cypress_tree` gibi dikilebilir ağaçların mevcut prosedürel büyüme aşamalarıyla değiştirilmesi bu partide yapılmadı; GLB büyüme aşamaları ölçeklenerek uygulanabilir (G10).

## 7. AI Studio Denetim Düzeltmeleri (28.12.2026)

- **Arka yüz yaprak/çiçek aydınlatması (`Farm3DShaders.kt`):** `MASK`/`BLEND` dokulu yüzeylerde `!gl_FrontFacing` ise normal ters çevrilerek çift yüzlü yaprakların arkadan kararması önlendi.
- **Vertex rüzgâr salınımı (`Farm3DShaders.kt`, `Farm3DModelCatalog.kt`, `Farm3DGltfGpuStore.kt`, `Farm3DRenderer.kt`):** `uWindSway`/`uWindTime` eklendi (`maple_tree` 0,055; `birch_tree` 0,060; `flowering_bush` 0,040; `leafy_bush` 0,035; `wildflower_clump` 0,070; `grass_tuft` 0,085; `dead_tree` 0). `Farm3DQualityProfile.enableWindSway` kapalıyken (`LOW`/yazılım GL) devre dışı kalır.
- **Görünüm elemesi & gölge ayarı (`Farm3DRenderer.kt`):** Uzun ağaçların kenarda kaybolmasını önlemek için taban/orta/tepe + `maxDrawDistanceMeters` kontrolü eklendi; yer örtüsündeki (`wildflower_clump`, `grass_tuft`) koyu yuvarlak gölge kaldırıldı ve ağaç/çalı gölgeleri orantılandı.
- **Doğrulama:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **180/180 geçti (23 suite, 0 hata, 0 atlanan)**. Canlı görsel/FPS doğrulaması streaming emülatörde bekleniyor.

## 8. G4 Part 2a — Stylized Nature MegaKit (22 Model, 29.12.2026)

- **Kaynak ve Kapsam:** `model_sources/prepared_g4/` (`Stylized_Nature_MegaKit`, CC0 1.0) havuzundaki 68 doğa/kaya/mantar modelinden APK bütçesini koruyan **22 seçili GLB** (`3.616.668 B` = `3,45 MiB`) `app/src/main/assets/avlu_models/` altına alındı (toplam **30 GLB = 4.412.948 B / 4,21 MiB**; `prepared_g4/` APK'ya girmez).
  - **Ağaçlar (4, `TREE`/`ORIGIN`):** `common_tree_3` (`4.10 m`), `pine_tree_1` (`3.90 m`), `pine_tree_5` (`4.30 m`), `twisted_tree_3` (`4.40 m`).
  - **Çalı & Yer Örtüsü (8, `FOLIAGE`/`BOTTOM_CENTER`):** `bush_common` (`1.00 m`), `bush_common_flowers` (`1.04 m`), `flower_3_group` (`0.56 m`), `flower_4_group` (`0.62 m`), `clover_1` (`0.46 m`), `fern_1` (`0.38 m`), `grass_wispy_tall` (`0.54 m`), `plant_1` (`0.52 m`).
  - **Kaya & Çakıl (5, `ROCK`/`BOTTOM_CENTER`):** `rock_medium_1` (`1.05 m`), `rock_medium_2` (`0.90 m`), `rock_medium_3` (`1.15 m`), `pebble_round_1` (`0.12 m`), `pebble_square_1` (`0.14 m`).
  - **Kaya Yolu & Mantar (5, `PROP`/`BOTTOM_CENTER`):** `rock_path_round_small_1` (`0.11 m`), `rock_path_square_small_2` (`0.14 m`), `rock_path_square_wide` (`0.16 m`), `mushroom_common` (`0.36 m`), `mushroom_laetiporus` (`0.48 m`).
- **`alphaCutoff` ve Renk Koruma:** Part 1 (`0.5`) ve MegaKit (`0.2`) kaynak alfa kesme eşikleri değiştirilmeden korundu; `Farm3DGltfGpuStore` her primitifin kendi `alphaCutoff` değerini `uAlphaCutoff`'a geçirir. `allowMaterialTint = false`, tüm doğa/kaya öğelerinde `uniformOnly` özelleştirme aktif.
- **Katalog, Çarpışma ve Fallback:**
  - `FarmLifeCatalog` altında **Doğa → Kaya & Taş (`rocks`)** alt kategorisi açıldı (8 öğe).
  - `Farm3DMath.decorCollisionBox`: ağaç gövdeleri (`0,36–0,42 m`), çalılar (`0,58 m`), büyük kayalar (`rock_medium_1..3` döndürme uyumlu katı kutu); yer örtüsü, çakıllar, kaya yolları ve mantarlar içinden geçilebilir (`null`).
  - `Farm3DPropModels`: 22 modelin tümü için dört mevsim uyumlu prosedürel fallback'ler eklendi; `Farm3DRenderer` pencere yüksekliği ve tema bazlı blob gölgeler güncellendi (`TesterGardenSeed` 22 modelle genişletildi).
- **Önbellek ve Kalite Profili:** `Farm3DGltfCache.DEFAULT_MAX_MEMORY_BYTES` `16 MiB → 48 MiB` yükseltildi; `Farm3DQualityProfile` CPU/GPU bütçeleri `LOW (16/20 MiB)`, `BALANCED & AUTO (32/36 MiB)`, `HIGH (48/56 MiB)` olarak ölçeklendi; `Farm3DRenderer` sahnede yer alan aktif modelleri hash'leyerek gereksiz yeniden yapılandırmayı önler.
- **Doğrulama:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **191/191 geçti (25 suite, 0 hata, 0 atlanan)** (`Farm3DG4Part2NatureTest` 7/7, `NatureTextureCatalogTest`, `Farm3DG4NaturePackTest` 8/8 dahil). Streaming emülatörde Part 2a görsel kontrolü + ardından Part 2b (`Ultimate_Crops`) sırada.

## 9. G4 Part 2b — Ultimate Crops Ekin ve Meyve Ağacı Yaşam Döngüsü (42 Model, 29.12.2026)

- **Kaynak ve Kapsam:** `model_sources/prepared_g4/crops/` (`Ultimate_Crops`, CC0 1.0) havuzundan **42 seçili GLB** (`2.679.328 B` = `2,56 MiB`) `app/src/main/assets/avlu_models/` altına alındı (genel toplam **72 GLB = 7.092.276 B ≈ 6,76 MiB**; `prepared_g4/` APK dışı).
  - **8 tarla ekini × 4 büyüme aşaması (`_1.._4`, `PROP`/`BOTTOM_CENTER`, 32 GLB):** `corn`, `wheat`, `rice`, `tomato`, `pumpkin`, `lettuce`, `watermelon`, `bush_berries` (gömülü doku yok, vertex rengi `COLOR_0`, `OPAQUE`).
  - **2 meyve ağacı × 5 durum (`_1.._4`, `_harvested`, `TREE`/`ORIGIN`, 10 GLB):** `apple` (`tree_apple` / `apple_tree`) ve `orange` (yeni `tree_orange`).
- **Oynanış ve Görsel Bağlantı:**
  - `Farm3DModelCatalog`: `cropSpecForPlot(speciesId, stage)`, `cropClusterOffsets(speciesId, slotSeed)` (tahıl/mısır/pirinç/domates kümeleşmesi) ve `decorSpecForState(accessoryId, treeStage, treeHasFruit)` eklendi.
  - `Farm3DRenderer`: `activeCropGltfInstances` ile parsel ekin GLB'lerini çizer, `GardenClockEngine.evaluatePlotHealth` kuraklık doygunluğuna göre sıcak kahverengi tint ve hafif `scaleY` eğilmesi uygular, `trimUnused` öncesinde hem dekor hem ekin modellerini aktif listede tutar.
  - `Farm3DWorldModels` / `Farm3DPropModels`: Yalnızca aktif GLB yokken prosedürel ekin/ağaç çizilir; `tomato`, `pumpkin`, `watermelon`, `wheat`, `rice`, `lettuce`, `bush_berries` ve `tree_orange` için prosedürel fallback'ler korunur.
  - `GardenCatalog` / `FarmLifeCatalog`: 7 yeni tohum (`tomato`, `pumpkin`, `wheat`, `lettuce`, `watermelon`, `rice`, `bush_berries`), `tree_orange` ve 4 yeni mutfak tarifi (`tomato_soup`, `village_salad`, `orange_juice`, `pumpkin_dessert`) eklendi.
  - `FarmSpriteManager` ve UI: `tree_orange` ve 7 yeni ekin için 2D ikonlar eklendi, `spriteCol/Row < 0` güvenli işlenir; `FarmSeedPickerSheet` ve `SeedPickerDialog` `48.dp` dokunma hedefli ve dikey kaydırılabilir yapıldı.
  - `TesterGardenSeed`: `test_tree_orange`, yeni mutfak kileri malzemeleri ve 4 GLB ekin parseli (`slot_152` `corn`, `slot_154` `tomato`, `slot_155` `pumpkin`, `slot_161` `wheat`) eklendi.
- **Doğrulama:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **195/195 geçti (26 suite, 0 hata, 0 atlanan)** (`Farm3DG4Part2CropsTest` 4/4, `Farm3DG4Part2NatureTest` 7/7, `NatureTextureCatalogTest`, `Farm3DG4NaturePackTest` 8/8 dahil). Streaming emülatörde görsel kontrol bekleniyor.

