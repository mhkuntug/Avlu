# G3 — GLTF/GLB Yükleme, Önbellek ve Yaşam Döngüsü Altyapısı

**Tarih:** 27 Aralık 2026  
**Kapsam:** Avlu OpenGL ES 2.0 motoru (`com.example.ui.farm3d`) için sıfır harici kütüphaneli glTF 2.0 / GLB 2.0 ayrıştırıcı, hiyerarşi düzleştirme, materyal/normal/pivot normalizasyonu, CPU LRU + GPU VBO/doku önbelleği ve prosedürel fallback güvencesi.

İlgili belgeler: [AVLU_GORSEL_GELISTIRME_README.md](../AVLU_GORSEL_GELISTIRME_README.md) · [AVLU_PROGRESS.md](../AVLU_PROGRESS.md) · [AVLU_ASSETS.md](../AVLU_ASSETS.md)

## 1. Mimari Özeti

Motor değişikliği yapılmadan (mevcut saf Kotlin + OpenGL ES 2.0 boru hattı korunarak) 5 yeni modül eklendi:

| Dosya | Sorumluluk |
|---|---|
| `Farm3DGltfModels.kt` | `ExternalModelSpec`, `ModelPivotMode` (`BOTTOM_CENTER`, `CENTER`, `ORIGIN`), `GltfPbrMaterial`, `PreparedGltfPrimitive` (15-float vertex formatı), `PreparedGltfAsset`, `GltfRigMetadata` ve `GltfLoadDiagnostic`. |
| `Farm3DModelCatalog.kt` | Harici modellerin merkezi kataloğu (`assets/avlu_models/`). `symmetricFootprint`, `isSymmetric()` ve toplu içe aktarma öncesi `validate()` kontrolü sağlar. |
| `Farm3DGltfParser.kt` | GLB 2.0 (`JSON` + `BIN\0` chunk) ve `.gltf` (harici dosya veya `data:` Base64/MIME URI) ayrıştırıcı. Node `matrix` / `TRS` hiyerarşisini düzleştirir, aynalı düğümlerde (negatif determinant) üçgen sarımını düzeltir, eksik `NORMAL` için yüzey normali üretir, aralık dışı indeks ve `NaN`/`Infinity` köşelerini reddeder, `./` göreli yollarını normalize eder ve `baseColorTexture` dokuları en fazla 512 px olarak çözer. |
| `Farm3DGltfCache.kt` | İş parçacığı güvenli (`Synchronized`) 16 MiB CPU LRU önbelleği, tembel (lazy) yeniden oluşturulabilir tekil arka plan yükleyicisi (`shutdown()` destekli), nesil (generation) anahtarıyla `invalidate()`/`clear()` koruması, `loadedDigest()`, `diagnosticsSummary()` ve yapılandırılmış hata tanılaması. |
| `Farm3DGltfGpuStore.kt` | GL thread üzerinde VBO (`GL_ARRAY_BUFFER`) ve `GL_TEXTURE2` dokusu yükleme, `uAlphaCutoff` + `BLEND` `glDepthMask(false)` ve `try/finally` durum kurtarma, `hasUploaded()`, yumuşak bellek bütçesiyle `trimUnused`, dünya uzayı `FarmPickMesh` seçimi ve `onContextLost` / `releaseAll`. |

## 2. Vertex Düzeni ve Shader (`AVLU_MODEL_UV_TEX`)

`PreparedGltfPrimitive`, Avlu'nun mevcut prosedürel 13-float düzenini `TEXCOORD_0` (`u, v`) ile genişleten 15-float (60 bayt/köşe) kesintisiz VBO düzenini kullanır:

`[px, py, pz, nx, ny, nz, r, g, b, a, snowMask, gloss, matId, u, v]`

`Farm3DShaders.kt` içindeki `#ifdef AVLU_MODEL_UV_TEX` varyantı `modelLitProgram` olarak derlenir ve G1/G2 atlas varyantı (`AVLU_MATERIAL_ATLAS`) ile aynı gölge, güneş, sis, kar, nokta ışık (fener/şömine/ocak), Fresnel ve `MaterialFinishCatalog` renk tinti (`uModelTint`) kurallarını paylaşır:

- `uNormalMat`: Ölçek/dönüşüm altında bozulmayan normaller için `mat3` normal matrisi.
- `aTexCoord`: `vec2` UV özniteliği (`vModelUv`).
- `uModelTex` / `uHasModelTex`: GLB içinde `baseColorTexture` varsa örnekler, yoksa prosedürel yüzey + `baseColorFactor` rengini korur.
- `uAlphaCutoff`: `OPAQUE` için `-1.0`, `MASK` için malzemenin `alphaCutoff` değeri, `BLEND` için `0.01` geçirilerek G4 yaprak/bitki kesitleri desteklenir.
- `uModelTint`: Kullanıcı özelleştirme kataloğundan gelen boya/materyal rengini dokuya güvenli şekilde çarpar.

## 3. Yaşam Döngüsü, Picking ve Fallback Güvencesi

1. **Arka plan ön-yükleme:** `Farm3DRenderer` başlangıcında ve `onSurfaceCreated` sonrası `startGltfPreloadIfNeeded()` tüm katalog modellerini GL thread'ini dondurmadan arka planda açar. İlk karede model henüz hazır değilse veya asset bozuk/eksikse aynı karede prosedürel yedek geometri (`Farm3DPropModels`) çizilir.
2. **Hazır olduğunda anında geçiş:** Yükleme tamamlandığında `gltfLoadedDigest` değişir; `nextPropsKey` otomatik yenilenir ve prosedürel yedek yerini tekil paylaşılan GLB VBO örneğine bırakır.
3. **Ortak seçim, çarpışma ve özelleştirme:** `Farm3DGltfGpuStore.buildWorldPickMesh` seçilen konum/dönüş/ölçek için tam dünya üçgenleri (`FarmPickMesh`) üretir; `Farm3DPropModels.buildSelectionRingOnly` aynı seçim halkası ve yön oklarını çizer.
4. **Temiz kapatma:** `Farm3DView.kt` içindeki `DisposableEffect.onDispose`, `syncPause()` öncesinde `glView.queueEvent { renderer.releaseGpuResources() }` çağırarak tüm VBO ve dokuları GL thread'inde serbest bırakır; EGL context kaybında `onContextLost()` eski GL ID'lerini güvenle düşürür.

## 4. Örnek Varlık: Anadolu Testisi (`anadolu_amphora`)

- **Asset:** `app/src/main/assets/avlu_models/anadolu_amphora.glb` (24.652 B, 880 üçgen, gömülü `64×64` PNG doku, lisans: **CC0-1.0**).
- **Normalizasyon:** `ModelPivotMode.BOTTOM_CENTER`, `targetHeightMeters = 0.84f`, `defaultMatId = Farm3DMaterial.CERAMIC`, taban izi `0.56 × 0.56 m`.
- **Katalog ve Sahne:** `GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog` (seramik boyama destekli), `Farm3DMath.decorCollisionBox` ve `TesterGardenSeed` (`test_anadolu_amphora`) ile tam entegredir; yedek çizim `Farm3DPropModels.buildAnadoluAmphora`.

## 5. G4 / G5 / G6 / G8 / G13 İçin Hazırlık

- **G4/G8 (Doğa ve Mobilya):** `avlu_models/` altına `.glb` ekleyip `Farm3DModelCatalog.entries`'e tek satır `ExternalModelSpec` (`ModelCategory` dahil) eklemek yeterlidir (`validate()` ve `Farm3DGltfManifest.inspectPreparedAsset()` ile bütçe, pivot, UV ve eksik dosya kontrolü yapılabilir); yuvarlak nesneler için `symmetricFootprint = true`, yaprak/foliage için `alphaMode = MASK` doğrudan çalışır. `Farm3DFoliagePrep` seyrek foliage dağıtımı ile rüzgâr/eğilme matematiğini hazır tutar.
- **G5 (İskelet ve Animasyon):** `PreparedGltfAsset.rigMetadata` şimdiden `skins` (`skinCount`, `totalJointCount`, `jointCount`), `JOINTS_0`/`WEIGHTS_0` öznitelik varlığını (`hasJointsAndWeights`) ve `animations` klip adlarını ayrıştırır; `Farm3DSkeleton` ise `slerp`, klip karıştırma, `world * inverseBind` matris paleti, boy/en ölçekli soketler ve analitik 2 kemik IK çözümünü sağlar.
- **G5–G7 (hazır varlıklar):** G5–G7 için 70 doğrulanmış GLB `model_sources/prepared_g5_g7/` altında hazırlandı: 43 model ortak 65 eklemli kanonik iskelette, 19 hayvan kendi iskeletiyle (hedef boylara normalize), 280 in-place klip, tümü CHARACTER/ANIMAL bütçesinde (`manifest.json` + `VERIFY_REPORT.txt`, `ERRORS: 0`). Klasör APK'ya girmez; seçilen modeller `avlu_models/` altına kopyalanır. Veri sözleşmesi: [AVLU-G5-G7-MODELLER.md](AVLU-G5-G7-MODELLER.md).
- **G13 (Kalite Profilleri):** `Farm3DQualityProfile`, `Farm3DRenderer` içinde FPS, `useFastShader`, sis mesafesi, yazılım GL fallback ve glTF GPU bellek bütçesini tek merkezden yönetir.
