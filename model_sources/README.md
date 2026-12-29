# G4–G7 — Ham ve hazır 3D model kaynakları

Bu klasör Android APK'sına girmez; kaynak takibi, lisans ve AI Studio entegrasyon hazırlığı içindir.

## Paketler

| Klasör | İçerik | Lisans |
|---|---|---|
| `Ultimate_Stylized_Nature/` | Quaternius Ultimate Stylized Nature glTF kaynakları (G4 part 1 için kullanıldı). | CC0 1.0 (`License.txt`) |
| `Stylized_Nature_MegaKit/` | Stylized Nature MegaKit (Standard) kaynak paketi. Ham glTF/OBJ/FBX yığını son depo temizliğiyle main'den çıkarıldı; klasörde `License.txt` korunur. | CC0 1.0 (`License.txt`) |
| `Ultimate_Crops/` | Ultimate Crops kaynak paketi. Ham FBX/Blend arşivi main'de tutulmaz; klasörde `License.txt` korunur. | CC0 1.0 (`License.txt`) |
| `prepared_g4/` | G4 part 2 teslimi: 170 optimize edilmiş, doğrulanmış GLB + `manifest.json` + `VERIFY_REPORT.txt` + kısa README. Oyunun kullanacağı modeller AI Studio tarafından `app/src/main/assets/avlu_models/` altına katalog/test entegrasyonuyla alınır. | Türetilmiş; kaynak paket lisanslarına (CC0) tabidir |
| `prepared_g5_g7/` | G5–G7 hazırlık teslimi: 6 CC0 paketinden **70 optimize ve doğrulanmış GLB** (2 gövde, 16 saç, 4 tam + 26 modüler kıyafet, 3 animasyon/manken, 12 animasyonlu + 7 çiftlik hayvanı) + `manifest.json` + `VERIFY_REPORT.txt` + kısa README + `licenses/` altında 6 CC0 1.0 metni. Henüz oyuna eklenmedi; entegrasyon AI Studio'ya aittir. | Türetilmiş; kaynak paketler CC0 1.0 (`prepared_g5_g7/licenses/`) |

## Kurallar ve yeniden üretim

- Orijinal ZIP/FBX/Blend arşivleri katılıcının masaüstündeki `Avlu ham/model` klasöründe ve `%TEMP%\opencode\g4prep` çalışma klasöründe korunur; depoya girmez.
- G5–G7 kaynak arşivleri (`Universal Base Characters[Standard]`, `Modular Character Outfits - Fantasy[Standard]`, `Universal Animation Library[Standard]`, `Universal Animation Library 2[Standard]`, `farm animal pack`, `Ultimate Animated Animal Pack`) `Avlu ham\character models` klasöründe tutulur; açılmış kopyaları `%TEMP%\opencode\g5prep\extract` çalışma klasöründedir. Ham arşivler, `.blend` dosyaları, 4K kaynak dokular ve dev glTF/GLB kaynakları depoya eklenmedi.
- Dönüşüm/optimizasyon/doğrulama betik zinciri (`tools/g4/`: `export_crops.py`, `decimate_megakit.py`, `build_megakit.py`, `resize_textures.ps1`, `normalize_prepared.py`, `verify_prepared.py`, `build_manifest.py`, `repair_fbx_transform.py`, `pad_square_texture.ps1`, `run_g4_part2.ps1`) `codex/avlu-g4-part2-megakit-crops` dalındadır; main'e taşınmadı.
- G5–G7 betik zinciri `tools/g5g7/` altındadır (`extract_packs.ps1`, `inspect_sources.py`, `blender_decimate.py`, `blender_export_farm.py`, `prepare_g5_g7.py`, `resize_textures.ps1`, `pad_square_texture.ps1`, `build_manifest.py`, `verify_prepared.py`, `write_readme.py`, `run_g5_g7.ps1`) ve `codex/avlu-g5-g7-model-prep` dalındadır; main'e merge/push edilmedi, kullanıcı onayı bekliyor. Belge: `docs/AVLU-G5-G7-MODELLER.md`.
- `prepared_g4/manifest.json` her model için kaynak paket/adı, kategori, üçgen/sürü sayısı, sınırlar, gömülü dokular ve decimation oranını içerir; entegrasyon bu veriden planlanır.
- `prepared_g5_g7/manifest.json` her model için kimlik, dosya, paket/kaynak, kategori/alt kategori, iskelet (joint sayısı/`rigType`), nitelikler, materyaller (sRGB + lineer renk), dokular, sınırlar, hedef boy/ölçek, decimation, animasyon listeleri/sıkıştırma, CPU tahmini ve bütçe alanlarını içerir; `excluded` bölümü 24 Legacy kıyafet kopyasını ve 2 root-motion (`_RM`) kütüphanesini gerekçeleriyle listeler. 70/70 model bütçeye uyar (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini).
- Hazırlık GLB'lerinde yaprak/çiçek `MASK` materyalleri kaynak `alphaCutoff=0.2` kullanır (part 1 paketinde 0.5); ayrıştırıcı GLB'deki değeri okur, tekilleştirme AI Studio kararıdır. G5–G7 çıktılarında tüm materyaller `OPAQUE`, `metallicFactor 0`, `doubleSided true`; düz renkler `baseColorFactor` olarak sRGB'ye çevrilmiştir.
- `prepared_g5_g7/` doğrulaması: `tools/g5g7/verify_prepared.py` (yapısal + kaynak çapraz kontrolü + manifest) → `ERRORS: 0`; özet `prepared_g5_g7/VERIFY_REPORT.txt` dosyasındadır. Doğrulama veri düzeyindedir; oyun kodu/kataloglar değiştirilmedi, Android testleri ve emülatör görsel kontrolü çalıştırılmadı.
