# G4 — Ham ve hazır 3D model kaynakları

Bu klasör Android APK'sına girmez; kaynak takibi, lisans ve AI Studio entegrasyon hazırlığı içindir.

## Paketler

| Klasör | İçerik | Lisans |
|---|---|---|
| `Ultimate_Stylized_Nature/` | Quaternius Ultimate Stylized Nature glTF kaynakları (G4 part 1 için kullanıldı). | CC0 1.0 (`License.txt`) |
| `Stylized_Nature_MegaKit/` | Stylized Nature MegaKit (Standard) kaynak paketi. Ham glTF/OBJ/FBX yığını son depo temizliğiyle main'den çıkarıldı; klasörde `License.txt` korunur. | CC0 1.0 (`License.txt`) |
| `Ultimate_Crops/` | Ultimate Crops kaynak paketi. Ham FBX/Blend arşivi main'de tutulmaz; klasörde `License.txt` korunur. | CC0 1.0 (`License.txt`) |
| `prepared_g4/` | G4 part 2 teslimi: 170 optimize edilmiş, doğrulanmış GLB + `manifest.json` + `VERIFY_REPORT.txt` + kısa README. Oyunun kullanacağı modeller AI Studio tarafından `app/src/main/assets/avlu_models/` altına katalog/test entegrasyonuyla alınır. | Türetilmiş; kaynak paket lisanslarına (CC0) tabidir |

## Kurallar ve yeniden üretim

- Orijinal ZIP/FBX/Blend arşivleri katılıcının masaüstündeki `Avlu ham/model` klasöründe ve `%TEMP%\opencode\g4prep` çalışma klasöründe korunur; depoya girmez.
- Dönüşüm/optimizasyon/doğrulama betik zinciri (`tools/g4/`: `export_crops.py`, `decimate_megakit.py`, `build_megakit.py`, `resize_textures.ps1`, `normalize_prepared.py`, `verify_prepared.py`, `build_manifest.py`, `repair_fbx_transform.py`, `pad_square_texture.ps1`, `run_g4_part2.ps1`) `codex/avlu-g4-part2-megakit-crops` dalındadır; main'e taşınmadı.
- `prepared_g4/manifest.json` her model için kaynak paket/adı, kategori, üçgen/sürü sayısı, sınırlar, gömülü dokular ve decimation oranını içerir; entegrasyon bu veriden planlanır.
- Hazırlık GLB'lerinde yaprak/çiçek `MASK` materyalleri kaynak `alphaCutoff=0.2` kullanır (part 1 paketinde 0.5); ayrıştırıcı GLB'deki değeri okur, tekilleştirme AI Studio kararıdır.
