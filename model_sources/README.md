# G4 — Ham ve hazır 3D model kaynakları

Bu klasör Android APK'sına girmez; yalnızca kaynak takibi, yeniden üretilebilirlik ve AI Studio entegrasyon hazırlığı içindir.

## Paketler

| Klasör | İçerik | Lisans |
|---|---|---|
| `Ultimate_Stylized_Nature/` | Quaternius Ultimate Stylized Nature glTF kaynakları (G4 part 1 için kullanıldı). | CC0 1.0 (`License.txt`) |
| `Stylized_Nature_MegaKit/` | Stylized Nature MegaKit (Standard) glTF kaynakları: ağaçlar, yaprak/çiçek/çim yer örtüsü, kayalar/çakıllar, mantarlar, kaya yolu parçaları. `OBJ/`, `FBX/` kopyaları depoya alınmaz. | CC0 1.0 (`License.txt`) |
| `Ultimate_Crops/` | Ultimate Crops FBX kaynakları (102 ekin/ağaç modeli, büyüme ve hasat aşamaları). `.blend` arşivi depoya alınmaz; FBX dönüşüm kaynağıdır. | CC0 1.0 (`License.txt`) |
| `prepared_g4/` | Optimize edilmiş, doğrulanmış GLB'ler (part 2 teslimi) + `manifest.json` + `VERIFY_REPORT.txt`. | Türetilmiş; kaynak paket lisanslarına tabidir |

## Kurallar

- Orijinal paket klasör yapısı, glTF/FBX dosyaları, ilgili BIN ve dokular, `License.txt` ve önizleme korunur.
- Büyük/gereksiz kaynaklar (`Textures-*/`, `*_Normal.png`, `OBJ/`, `.blend` arşivleri) `model_sources/.gitignore` ile dışarıda tutulur.
- Oyunun kullanacağı modeller yalnızca `app/src/main/assets/avlu_models/` içine, katalog/test entegrasyonuyla birlikte konur; `prepared_g4/` doğrudan APK'ya paketlenmez.
- Dönüşüm/optimizasyon zinciri `tools/g4/` altındaki betiklerle yeniden üretilebilir (aşağıya bakın).

## Yeniden üretim (tools/g4)

1. `export_crops.py` — Blender 4.2 headless: `Ultimate_Crops/FBX/*.fbx` → prepared GLB (düz renkler sRGB `baseColorFactor`, OPAQUE).
2. `decimate_megakit.py` — Blender headless: bütçeyi aşan MegaKit glTF'leri üçgen bütçesine indirir (`decimate_jobs.json` → `decimate_stats.json`).
3. `resize_textures.ps1` — GDI+ ile doku küçültme/kodlama (JPEG q85 / alfa korumalı PNG; `tex_jobs.json`).
4. `build_megakit.py` — MegaKit glTF → prepared GLB (normal map'ler çıkar, yalnız baseColor gömülür, MASK `alphaCutoff=0.2`).
5. `normalize_prepared.py` — prepared GLB'lerde tek-node/tek-mesh normalizasyonu ve eksik `COLOR_0` beyaz vertex rengi tamamlaması.
6. `verify_prepared.py` — bütçe/struct/doku/materyal doğrulaması (rapor `prepared_g4/VERIFY_REPORT.txt`).
7. `build_manifest.py` — birleşik `manifest.json` üretir ve istatistik↔dosya tutarlılığını denetler.
8. `run_g4_part2.ps1` — tüm zinciri doğrulayıp depoya taşıyan, belgeleri güncelleyen ve dal açıp push eden orkestratör.

Blender 4.2.19 taşınabilir ZIP'i depoya işlenmez; yalnızca yerel çalıştırma içindir (`tools/g4/.gitignore`).
