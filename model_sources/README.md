# G4–G7 ve yeni paketler — Ham ve hazır 3D model kaynakları

Bu klasör Android APK'sına girmez; kaynak takibi, lisans ve AI Studio entegrasyon hazırlığı içindir.

## Paketler

| Klasör | İçerik | Lisans |
|---|---|---|
| `Ultimate_Stylized_Nature/` | Quaternius Ultimate Stylized Nature glTF kaynakları (G4 part 1 için kullanıldı). | CC0 1.0 (`License.txt`) |
| `Stylized_Nature_MegaKit/` | Stylized Nature MegaKit (Standard) kaynak paketi. Ham glTF/OBJ/FBX yığını son depo temizliğiyle main'den çıkarıldı; klasörde `License.txt` korunur. | CC0 1.0 (`License.txt`) |
| `Ultimate_Crops/` | Ultimate Crops kaynak paketi. Ham FBX/Blend arşivi main'de tutulmaz; klasörde `License.txt` korunur. | CC0 1.0 (`License.txt`) |
| `prepared_g4/` | G4 part 2 teslimi: 170 optimize edilmiş, doğrulanmış GLB + `manifest.json` + `VERIFY_REPORT.txt` + kısa README. Oyunun kullanacağı modeller AI Studio tarafından `app/src/main/assets/avlu_models/` altına katalog/test entegrasyonuyla alınır. | Türetilmiş; kaynak paket lisanslarına (CC0) tabidir |
| `prepared_g5_g7/` | G5–G7 hazırlık teslimi: 6 CC0 paketinden **70 optimize ve doğrulanmış GLB** (2 gövde, 16 saç, 4 tam + 26 modüler kıyafet, 3 animasyon/manken, 12 animasyonlu + 7 çiftlik hayvanı) + `manifest.json` + `VERIFY_REPORT.txt` + kısa README + `licenses/` altında 6 CC0 1.0 metni. Henüz oyuna eklenmedi; entegrasyon AI Studio'ya aittir. | Türetilmiş; kaynak paketler CC0 1.0 (`prepared_g5_g7/licenses/`) |
| `prepared_packs_2026_12/` | Yeni paketler **Faz 1** teslimi: 2 CC0 paket (`ultimate_food` 103 + `kenney_food_kit` 200) + lisans metni bekleyen `cooking_assets` (130) → **433 optimize ve doğrulanmış statik GLB** — `food/` 236, `kitchen/` 197 — + `manifest.json` + `VERIFY_REPORT.txt` (`ERRORS: 0`) + kısa README + `licenses/` altında 2 CC0 1.0 metni. APK'ya şimdilik yalnız doğrulanmış 303 CC0 model girebilir; `cooking_assets` lisans metni gelene kadar listede bekler. Henüz oyuna eklenmedi; entegrasyon AI Studio'ya aittir. | Türetilmiş; kaynak paketler CC0 1.0 (`prepared_packs_2026_12/licenses/`) + 1 paket `unverified` (lisans metni bekliyor) |

## Yeni paketler (31.12.2026) — envanter tamam, Faz 1 hazır (433 GLB)

Ham arşivleri `Avlu ham\model\yeni modeller` altında tutulur; depoya yalnız lisans metinleri/unverified README'leri girer. Ayrıntılı envanter, hazırlık hattı sözleşmesi ve 4 fazlı oyun entegrasyon planı: `docs/AVLU-YENI-PAKETLER-PLANI.md` (özet: ~880 model; 597 model CC0 doğrulamalı, 280 model lisans metni bekliyor — **kapsam dışı değil**, listede).

| Klasör | İçerik | Model | Lisans |
|---|---|---:|---|
| `farm_buildings/` | Barn ×4, ChickenCoop, Silo ×2, Windmill ×2, WaterTower, Well, Fence ×2 (`.blend`+`.fbx`) | 13 | CC0 1.0 (`License.txt`) |
| `furniture/` | Yatak/kitaplık/sandalye/koltuk/masa/lamba/vazo seti (`.blend`+`.fbx`) | 23 | **`unverified`** (arşivde lisans yok; `README.md`) |
| `medieval_village/` | 10 bina + 34 prop (kuyu, tezgah, fıçı, bank, ateş...) (`.blend`+`.fbx`+`.obj`) | 44 | CC0 1.0 (`License.txt`) |
| `ultimate_food/` | 103 yemek/içecek; ham/pişmiş/yanmış varyantlar (`.blend`+`.fbx`) | 103 | CC0 1.0 (`License.txt`) |
| `ultimate_furniture/` | 20 mobilya (yatak, kanepe, masa, kapı...) (`.blend`+`.fbx`) | 20 | CC0 1.0 (`License.txt`) |
| `ultimate_house_interior/` | 123 iç mekân (Bathroom 11 — küvet dahil, Kitchen 10 — fırın/buzdolabı/lavabo, Couch 8, Light 20, Door 10...) (`.blend`+`.fbx`) | 123 | CC0 1.0 (`License.txt`) |
| `fantasy_props_megakit/` | 94 fantasy prop (örs, fıçı, sandık, mum, iksir, FarmCrate...) (`.gltf`+`.bin`) | 94 | CC0 1.0 (`License_Standard.txt`; Quaternius Standard bedava sürüm) |
| `kenney_food_kit/` | 200 yemek GLB; dokular harici `colormap.png` (512²) → hazırlıkta gömülecek | 200 | CC0 1.0 (Kenney Food Kit 2.0, `License.txt`) |
| `cooking_assets/` | 130 mutfak aracı GLB (22'si rastgele sonekli kopya; hepsi içerik farklı → `_2`..`_4` korundu); Faz 1'de hazırlandı (`kitchen/`, `ca_` öneki çakışanlarda) | 130 | **`unverified`** — lisans metni bekliyor (Sketchfab toplu indirme; `README.md`); APK'ya alınmaz |
| `outdoor_decorations/` | 52 dış dekor GLB (bank, kuş yuvası, saksı, ağaç...) | 52 | **`unverified`** (`README.md`) |
| `survival_kit/` | 43 kamp/araç GLB (kamp ateşi, iş bench, varil...) | 43 | **`unverified`** (`README.md`) |
| `survival_pack/` | 32 araç GLB (balta, sırt çantası, raft...) | 32 | **`unverified`** (`README.md`) |

- Envanter/arac: `tools/newpacks/extract_packs.ps1` + `inspect_glb_packs.py` (GLB kaynaklar), `probe_blend.py` (tek `.blend` inceleme: `blender -b --python probe_blend.py -- --src dosya.blend`); hazırlık hattı (`blender_export_static.py`, `blender_decimate.py`, `resize_textures.ps1`, `prepare_packs.py`, `verify_packs.py`, `run_packs.ps1`) G5–G7 deseniyle yazıldı ve **Faz 1** (`run_packs.ps1 -Phase faz1`) bu hatla üretildi (`blender_decimate.py`: 12.000 üçgen üstü modelleri Blender 4.2 `Decimate` COLLAPSE + triangulate ile 11.800'e indirir).
- `prepared_packs_2026_12/manifest.json` (433 kayıt) her model için kimlik, dosya, paket/kaynak dosya, lisans, kategori/alt kategori (`PROP`; `food`/`kitchen`), statik rig, üçgen/köşe/primitive/nitelik, materyaller (sRGB + lineer renk, roughness, doku), dokular (boyut/sha256/format/mimeType), sınırlar, `scaleApplied` (`ultimate_food` 0.1; `kenney_food_kit` 1.0; `cooking_assets` 0.05), pivot (`BOTTOM_CENTER`), `decimated`/`sourceTriangles`/`decimateRatio`, optimizasyonlar, CPU tahmini ve bütçe alanlarını içerir; `renamedIds` (`{collisions: 37, legacy: 26, new: 11, prefixes, mapping}`), `pendingLicenses.cooking_assets`, `sharedTextures.cook_ramp`, `excluded` (0) alanlarını taşır. 433/433 model bütçeye uyar (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini); düz renkler sRGB `baseColorFactor`, Kenney `colormap` her modele 512² JPEG q85, CA `cook_ramp` 256×1 **PNG** olarak gömülü; tüm materyaller `OPAQUE` + `metallicFactor 0` + `doubleSided true`. 2 decimated model: `kitchen/mesh_strainer.glb` (23.786 → 11.800) ve `kitchen/strainer.glb` (12.512 → 11.799).
- `prepared_packs_2026_12/` doğrulaması: `tools/newpacks/verify_packs.py` (yapısal + kaynak çapraz kontrolü + manifest) → **433/433 GLB, `ERRORS: 0`**; özet `prepared_packs_2026_12/VERIFY_REPORT.txt`, ayrıntı `docs/AVLU-YENI-PAKETLER-PLANI.md` §8–§8.1. Doğrulama veri düzeyindedir; oyun kodu/kataloglar değiştirilmedi, Android testleri ve emülatör görsel kontrolü yapılmadı.
- `unverified` paketlerden APK'ya model alınmaz; lisans metni bekleyen 5 paket (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) kapsam içindedir ve `docs/AVLU-YENI-PAKETLER-PLANI.md` §6'daki engel tablosu + `prepared_packs_2026_12/README.md` listesinde izlenir.

## Kurallar ve yeniden üretim

- Orijinal ZIP/FBX/Blend arşivleri katılıcının masaüstündeki `Avlu ham/model` klasöründe ve `%TEMP%\opencode\g4prep` çalışma klasöründe korunur; depoya girmez.
- G5–G7 kaynak arşivleri (`Universal Base Characters[Standard]`, `Modular Character Outfits - Fantasy[Standard]`, `Universal Animation Library[Standard]`, `Universal Animation Library 2[Standard]`, `farm animal pack`, `Ultimate Animated Animal Pack`) `Avlu ham\character models` klasöründe tutulur; açılmış kopyaları `%TEMP%\opencode\g5prep\extract` çalışma klasöründedir. Ham arşivler, `.blend` dosyaları, 4K kaynak dokular ve dev glTF/GLB kaynakları depoya eklenmedi.
- Dönüşüm/optimizasyon/doğrulama betik zinciri (`tools/g4/`: `export_crops.py`, `decimate_megakit.py`, `build_megakit.py`, `resize_textures.ps1`, `normalize_prepared.py`, `verify_prepared.py`, `build_manifest.py`, `repair_fbx_transform.py`, `pad_square_texture.ps1`, `run_g4_part2.ps1`) `codex/avlu-g4-part2-megakit-crops` dalındadır; main'e taşınmadı.
- G5–G7 betik zinciri `tools/g5g7/` altındadır (`extract_packs.ps1`, `inspect_sources.py`, `blender_decimate.py`, `blender_export_farm.py`, `prepare_g5_g7.py`, `resize_textures.ps1`, `pad_square_texture.ps1`, `build_manifest.py`, `verify_prepared.py`, `write_readme.py`, `run_g5_g7.ps1`); kullanıcı onayıyla `main`'e merge edildi (`codex/avlu-g5-g7-model-prep` dalından, `141d137`). Belge: `docs/AVLU-G5-G7-MODELLER.md`.
- `prepared_g4/manifest.json` her model için kaynak paket/adı, kategori, üçgen/sürü sayısı, sınırlar, gömülü dokular ve decimation oranını içerir; entegrasyon bu veriden planlanır.
- `prepared_g5_g7/manifest.json` her model için kimlik, dosya, paket/kaynak, kategori/alt kategori, iskelet (joint sayısı/`rigType`), nitelikler, materyaller (sRGB + lineer renk), dokular, sınırlar, hedef boy/ölçek, decimation, animasyon listeleri/sıkıştırma, CPU tahmini ve bütçe alanlarını içerir; `excluded` bölümü 24 Legacy kıyafet kopyasını ve 2 root-motion (`_RM`) kütüphanesini gerekçeleriyle listeler. 70/70 model bütçeye uyar (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini).
- Hazırlık GLB'lerinde yaprak/çiçek `MASK` materyalleri kaynak `alphaCutoff=0.2` kullanır (part 1 paketinde 0.5); ayrıştırıcı GLB'deki değeri okur, tekilleştirme AI Studio kararıdır. G5–G7 çıktılarında tüm materyaller `OPAQUE`, `metallicFactor 0`, `doubleSided true`; düz renkler `baseColorFactor` olarak sRGB'ye çevrilmiştir.
- `prepared_g5_g7/` doğrulaması: `tools/g5g7/verify_prepared.py` (yapısal + kaynak çapraz kontrolü + manifest) → `ERRORS: 0`; özet `prepared_g5_g7/VERIFY_REPORT.txt` dosyasındadır. Doğrulama veri düzeyindedir; oyun kodu/kataloglar değiştirilmedi, Android testleri ve emülatör görsel kontrolü çalıştırılmadı.
