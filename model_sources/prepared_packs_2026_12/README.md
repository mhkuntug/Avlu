# Yeni model paketleri — Faz 1 (Yiyecek & Mutfak) hazır kaynakları

Bu klasör, 3 kaynaktan üretilmiş **433 GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu ve `licenses/` altındaki 2 CC0 lisans metnini içerir. Modeller henüz oyuna eklenmemiştir; `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri `app/src/main/assets/avlu_models/` altına katalog ve test entegrasyonuyla alır. `cooking_assets` (lisans metni bekliyor) paketi kapsam içindedir ancak lisans teyidine kadar APK'ya alınmaz (aşağıdaki liste).

## İçerik

| Klasör | Model | İçerik |
|---|---:|---|
| `food/` | 236 | Yenilebilir/içilebilir ürünler, hazır yemekler, tabak/tencere içinde servis edilen çanaklar, baharat/kavanoz ürünleri |
| `kitchen/` | 197 | Mutfak aletleri, pişirme kapları, boş sofra eşyaları, saklama kapları, ambalaj, servis araçları ve mutfak cihazları (buzdolabı, fırın, ocak, mikrodalga, blender vb.) |

Paket dağılımı:

| Paket | Model | Lisans | Üçgen | GLB bayt | Dokulu model |
|---|---:|---|---:|---:|---:|
| `kenney_food_kit` | 200 | CC0-1.0 | 34.545 | 3.857.164 | 200 |
| `ultimate_food` | 103 | CC0-1.0 | 43.795 | 2.491.880 | 0 |
| `cooking_assets` | 130 | `unverified` (lisans metni bekliyor) | 121.637 | 4.592.764 | 130 |

- **Toplam:** 433 GLB, 10.941.808 bayt (10,43 MiB); 199.977 üçgen, 249.677 köşe.
- **Dokular:** 330 modelde 330 gömülü doku (2 benzersiz doku, toplam 1.564.950 bayt): `colormap` JPG 512×512 (1 benzersiz, 200 modelde, 7334 bayt; örnekleyici nearest-mipmap); `cook_ramp` PNG 256×1 (1 benzersiz, 130 modelde, 755 bayt; örnekleyici linear-repeat). `ultimate_food` tamamen düz renktir.
- **Ad çakışmaları (37):** Önceki 303 modelli teslimdeki 26 çakışma (`uf_`/`kf_`) değişmedi. `cooking_assets` ile gelen 11 çakışmada mevcut id korunur, yalnız yeni taraf `ca_` öneki alır (ör. `kitchen/mug.glb` + `kitchen/ca_mug.glb`; `frying_pan` üç pakette de olduğu için `uf_frying_pan`, `kf_frying_pan`, `ca_frying_pan`). Çakışmayan adlar ön eksizdir. Tam liste `manifest.json` → `renamedIds`.
- **Ölçek:** `ultimate_food` kaynak dosyaları 10× desimetre ölçeğinde olduğundan ×0.1 ile metreye çevrildi (elma ≈ 0.085 m, pizza ≈ 0.337 m); `kenney_food_kit` kaynak metre ölçeğini korur (elma ≈ 0.191 m); `cooking_assets` kaynak birimi 5 cm olduğundan ×0.05 (buzdolabı 1.66 m, ocak 0.66 m, mikrodalga 0.50 m, bira bardağı 0.14 m). `scaleApplied` her kayıtta yazılıdır; hedef boy normalizasyonu yoktur (`targetHeightMeters = null`).
- **Pivot:** Tüm modeller `BOTTOM_CENTER` — geometri X/Z sınır merkezine taşınır, zemin `minY = 0`'dır (`Farm3DGltfManifest` kurallarına uygun).

## Materyal ve optimizasyon kuralları

- `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor. Düz renkler kaynak lineer değerden sRGB `baseColorFactor`'a çevrilir (Avlu shader geleneği); kaynak lineer değer manifestte `baseColorLinear` olarak da kayıtlıdır.
- Dokulu materyaller `baseColorFactor [1,1,1,1]` + gömülü **JPEG q85** `colormap` (512×512) kullanır; `roughnessFactor 1.0`. Kenney'nin harici `Textures/colormap.png` dosyası (palet PNG, alfasız) her modele gömüldü; örnekleyici kaynaktaki gibi nearest (`magFilter 9728`, `minFilter 9984`).
- `cooking_assets` modellerinin tamamı gömülü renk rampasıyla dokuludur (150 materyalin 148'i dokulu, 2'si düz). 130 kaynak dosyadaki aynı **256×1 PNG** rampa tek paylaşılan `cook_ramp` dokusu olarak (755 bayt, JPEG'e çevrilmeden) gömüldü; örnekleyici kaynaktaki gibi doğrusal + repeat (`magFilter 9729`, `minFilter 9729`, `wrapS/T 10497`). Kaynak `alphaMode BLEND` materyaller (cam/bardak/parlak cihazlar, 33 materyal) sözleşme gereği **opak** (`OPAQUE`, alfa 1) çizilir; dokulu materyallerde `roughnessFactor 1.0`, düz olanlarda kaynak roughness (0.775) ve `baseColorFactor` sRGB'ye çevrilir.
- Düz renkli materyallerde kaynak `roughnessFactor` korunur (Quaternius 0.5; Kenney cam kapları 0.5; cooking_assets 0.775). Kaynak `emissiveFactor` alanları atılır.
- `frying_pan_lid` ve `pot_stew_lid` (Kenney) kaynakta yarı saydam cam (`alphaMode BLEND`, `metallicFactor 0.5`) kullanır; sözleşme gereği **opak** düz renge çevrildi (alfa 1, metalik 0).
- Nitelikler: yalnız `POSITION`, `NORMAL` ve yalnız dokulu primitive'lerde `TEXCOORD_0`. `TANGENT`, `COLOR_0`, `TEXCOORD_1+` ve kimlik amaçlı `KHR_texture_transform` atıldı; düz renkli modellerde UV katmanı yoktur.
- Düğüm dönüşümleri geometriye gömüldü; sahne tek kimlik kök düğüm + tek mesh'tir (Kenney ve cooking_assets'in çok köklü sahneleri tek mesh'te primitive'lere birleştirildi).
- `cooking_assets` Sketchfab sonekli kopyaları (15 ad grubunda 22 dosya): içerik hash'i (geometri + normal + UV + indeks + materyal + doku) karşılaştırıldı; hepsi farklı olduğundan hiçbiri atılmadı, sonek temizlenip `_2`, `_3` ... olarak korundu (`excluded.count = 0`).

## Bütçe

- PROP bütçesi: **≤ 12000 üçgen**, **≤ 512 px doku**, **≤ 6 MiB CPU tahmini**; 433/433 model uyumludur (`budget.fits = true`).
- En büyük GLB: `kitchen/mesh_strainer.glb` (457.104 bayt); en çok üçgen: `kitchen/mesh_strainer.glb` (11800); en yüksek CPU tahmini: `kitchen/mesh_strainer.glb` (2.549.824 bayt).
- Decimation (`decimatedModels = 2`): `mesh_strainer` 23786 → 11800 (oran 0.4961); `strainer` 12512 → 11799 (oran 0.9430). Eşiği (12.000 üçgen) aşan modeller paketlemeden önce Blender 4.2 `Decimate` (COLLAPSE, triangulate) ile indirildi; kayıtlarda `sourceTriangles` ve `decimateRatio` korunur.

## Dosyalar

- `manifest.json` — 433 modelin kayıtları: kimlik, dosya, paket/kaynak, lisans, kategori/alt kategori, üçgen/köşe/nitelik, materyaller (sRGB + lineer renk, roughness, doku), dokular (boyut/sha256), sınırlar, ölçek, optimizasyonlar, CPU tahmini, bütçe, `renamedIds`, `pendingLicenses`, `excluded`.
- `VERIFY_REPORT.txt` — `tools/newpacks/verify_packs.py` özet raporu (yapısal + kaynak çapraz kontrolü).
- `licenses/` — 2 CC0 1.0 lisans metni (kenney_food_kit_License.txt, ultimate_food_License.txt).

## Lisans metni bekleyen paketler (kapsam dışı değil)

Aşağıdaki paketler hazırlık kapsamındadır; arşivlerinde lisans metni bulunmadığı için `unverified` olarak işaretlenir ve kullanıcı lisans metnini bulup yükleyene kadar **APK'ya model alınmaz** (`model_sources/` ve bu katalogda kalır):

| Paket | Model | Durum |
|---|---:|---|
| `cooking_assets` | 130 | `unverified` — kaynak arşivde lisans metni yok; kullanıcı lisans metnini bulup yükleyecek; teyide kadar APK'ya alınmaz (`model_sources/` ve bu katalogda kalır) |
| `furniture` | 23 | `unverified` — henüz hazırlanmadı (Faz 2); lisans metni bekliyor |
| `outdoor_decorations` | 52 | `unverified` — henüz hazırlanmadı (Faz 4); lisans metni bekliyor |
| `survival_kit` | 43 | `unverified` — henüz hazırlanmadı (Faz 4); lisans metni bekliyor |
| `survival_pack` | 32 | `unverified` — henüz hazırlanmadı (Faz 4); lisans metni bekliyor |

## Sonraki fazlar (kapsam)

- Faz 2: `ultimate_furniture` + `ultimate_house_interior` (mobilya, banyo, mutfak cihazları) + lisans metni bekleyen `furniture` → `furniture/`, `bathroom/`, `interior/`.
- Faz 3: `farm_buildings` → `buildings/`. Faz 4: `fantasy_props_megakit`, `medieval_village` (stil onayı alındı) + lisans metni bekleyen `outdoor_decorations`, `survival_kit`, `survival_pack` → `decor/`, `props/`.

## Yeniden üretim

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/newpacks/run_packs.ps1 -Phase faz1
```

Ara adımlar: `extract_packs.ps1` (arşivleri `%TEMP%\opencode\newpacks\extract` altına açar) → `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → çalışma GLB'leri) → `blender_decimate.py` (Blender 4.2 Decimate, 12.000 üçgen üstü `cooking_assets` modelleri → `%TEMP%\opencode\newpacks\work\decimated\cooking_assets\`) → `prepare_packs.py` (bu klasör) → `verify_packs.py` (`VERIFY_REPORT.txt`). Blender + gömülü Python depoya girmez; sabit yollar `run_packs.ps1` parametreleridir.
