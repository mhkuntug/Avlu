# Yeni model paketleri — Faz 1 (Yiyecek & Mutfak) hazır kaynakları

Bu klasör, 2 CC0 1.0 paketten üretilmiş **303 GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu ve `licenses/` altındaki 2 lisans metnini içerir. Modeller henüz oyuna eklenmemiştir; `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri `app/src/main/assets/avlu_models/` altına katalog ve test entegrasyonuyla alır.

## İçerik

| Klasör | Model | İçerik |
|---|---:|---|
| `food/` | 236 | Yenilebilir/içilebilir ürünler, hazır yemekler, tabak/tencere içinde servis edilen çanaklar, baharat/kavanoz ürünleri |
| `kitchen/` | 67 | Mutfak aletleri, pişirme kapları, boş sofra eşyaları, saklama kapları, ambalaj ve servis araçları |

Paket dağılımı:

| Paket | Model | Lisans | Üçgen | GLB bayt | Doku |
|---|---:|---|---:|---:|---:|
| `kenney_food_kit` | 200 | CC0-1.0 | 34.545 | 3.857.164 | 200 |
| `ultimate_food` | 103 | CC0-1.0 | 43.795 | 2.491.880 | 0 |

- **Toplam:** 303 GLB, 6.349.044 bayt (6,05 MiB); 78.340 üçgen, 140.305 köşe.
- **Dokular:** 200 modelde 200 gömülü JPEG (`colormap`, 512×512 q85; 1 benzersiz, toplam 1.466.800 bayt). Yalnız `kenney_food_kit` modelleri dokuludur; `ultimate_food` tamamen düz renktir.
- **Ad çakışmaları (26):** İki pakette de bulunan adlar her iki tarafta paket ön ekiyle ayrıştırıldı (`uf_` = ultimate_food, `kf_` = kenney_food_kit; ör. `food/uf_apple.glb`, `food/kf_apple.glb`). Çakışmayan adlar ön eksizdir. Tam liste `manifest.json` → `renamedIds`.
- **Ölçek:** `ultimate_food` kaynak dosyaları 10× desimetre ölçeğinde olduğundan ×0.1 ile metreye çevrildi (elma ≈ 0.085 m, pizza ≈ 0.337 m); `kenney_food_kit` kaynak metre ölçeğini korur (elma ≈ 0.191 m). `scaleApplied` her kayıtta yazılıdır; hedef boy normalizasyonu yoktur (`targetHeightMeters = null`).
- **Pivot:** Tüm modeller `BOTTOM_CENTER` — geometri X/Z sınır merkezine taşınır, zemin `minY = 0`'dır (`Farm3DGltfManifest` kurallarına uygun).

## Materyal ve optimizasyon kuralları

- `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor. Düz renkler kaynak lineer değerden sRGB `baseColorFactor`'a çevrilir (Avlu shader geleneği); kaynak lineer değer manifestte `baseColorLinear` olarak da kayıtlıdır.
- Dokulu materyaller `baseColorFactor [1,1,1,1]` + gömülü **JPEG q85** `colormap` (512×512) kullanır; `roughnessFactor 1.0`. Kenney'nin harici `Textures/colormap.png` dosyası (palet PNG, alfasız) her modele gömüldü; örnekleyici kaynaktaki gibi nearest (`magFilter 9728`, `minFilter 9984`).
- Düz renkli materyallerde kaynak `roughnessFactor` korunur (Quaternius 0.5; Kenney cam kapları 0.5). Kaynak `emissiveFactor` alanları atılır.
- `frying_pan_lid` ve `pot_stew_lid` (Kenney) kaynakta yarı saydam cam (`alphaMode BLEND`, `metallicFactor 0.5`) kullanır; sözleşme gereği **opak** düz renge çevrildi (alfa 1, metalik 0).
- Nitelikler: yalnız `POSITION`, `NORMAL` ve yalnız dokulu primitive'lerde `TEXCOORD_0`. `TANGENT`, `COLOR_0`, `TEXCOORD_1+` ve kimlik amaçlı `KHR_texture_transform` atıldı; düz renkli modellerde UV katmanı yoktur.
- Düğüm dönüşümleri geometriye gömüldü; sahne tek kimlik kök düğüm + tek mesh'tir (Kenney'nin çok köklü ve çocuk düğümlü sahneleri tek mesh'te primitive'lere birleştirildi).

## Bütçe

- PROP bütçesi: **≤ 12000 üçgen**, **≤ 512 px doku**, **≤ 6 MiB CPU tahmini**; 303/303 model uyumludur (`budget.fits = true`).
- En büyük GLB: `food/burger_large.glb` (88.256 bayt); en çok üçgen: `food/ice_cream_4.glb` (1498); en yüksek CPU tahmini: `food/watermelon.glb` (1.345.792 bayt).
- Decimation uygulanmadı (Faz 1'de eşiği aşan model yok; `decimatedModels = 0`).

## Dosyalar

- `manifest.json` — 303 modelin kayıtları: kimlik, dosya, paket/kaynak, lisans, kategori/alt kategori, üçgen/köşe/nitelik, materyaller (sRGB + lineer renk, roughness, doku), dokular (boyut/sha256), sınırlar, ölçek, optimizasyonlar, CPU tahmini, bütçe, `renamedIds`.
- `VERIFY_REPORT.txt` — `tools/newpacks/verify_packs.py` özet raporu (yapısal + kaynak çapraz kontrolü).
- `licenses/` — 2 kaynak paketin CC0 1.0 lisans metinleri.

## Kapsam dışı / sonraki fazlar

- `cooking_assets` (130 GLB, Tekken/Sketchfab toplu indirme) lisans metni beklediği için Faz 1'e alınmadı; lisans teyidinden sonra `kitchen/` altına eklenebilir.
- Faz 2: `ultimate_furniture` + `ultimate_house_interior` (mobilya, banyo, mutfak cihazları) → `furniture/`, `bathroom/`, `interior/`.
- Faz 3: `farm_buildings` → `buildings/`. Faz 4: `fantasy_props_megakit`, `medieval_village` (stil onayı alındı) + lisans teyidi sonrası `outdoor_decorations`, `survival_kit`, `survival_pack` → `decor/`, `props/`.

## Yeniden üretim

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/newpacks/run_packs.ps1 -Phase faz1
```

Ara adımlar: `extract_packs.ps1` (arşivleri `%TEMP%\opencode\newpacks\extract` altına açar) → `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → çalışma GLB'leri) → `prepare_packs.py` (bu klasör) → `verify_packs.py` (`VERIFY_REPORT.txt`). Blender + gömülü Python depoya girmez; sabit yollar `run_packs.ps1` parametreleridir.
