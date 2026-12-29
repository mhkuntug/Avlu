# G5–G7 hazır model kaynakları

Bu klasör, G5–G7 (iskelet, karakter, kıyafet, animasyon ve hayvanlar) için 6 CC0 1.0 paketinden üretilmiş **70 GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu ve `licenses/` altındaki 6 lisans metnini içerir. Modeller henüz oyuna eklenmemiştir; `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri `app/src/main/assets/avlu_models/` altına katalog ve test entegrasyonuyla alır.

## İçerik

| Klasör | Model | İçerik |
|---|---:|---|
| `characters/body/` | 2 | Yetişkin kadın/erkek gövde; 65 eklemli ortak iskelet, decimated, JPEG baseColor |
| `characters/hair/` | 16 | 8 saç/kaş/sakal stili × (65 eklemli iskeletli + `_origin0` statik) |
| `outfits/` | 4 | 4 tam kıyafet; 65 eklem, `Size` morph hedefli, JPEG baseColor |
| `outfits/modular/` | 26 | 26 modüler kıyafet parçası; 65 eklem (2 `*_head_hood` parça morph'suz) |
| `animations/` | 3 | `ual1_standard` ve `ual2_standard` (65 eklem, 43'er klip) + `mannequin_f` (statik manken) |
| `animals/animated/` | 12 | 12 animasyonlu hayvan; 38–51 eklem, 12–13 klip |
| `animals/farm/` | 7 | 7 çiftlik hayvanı; 24–28 eklem, 6 klip (`Death, Idle, Jump, Run, Walk, WalkSlow`) |

- **Toplam:** 70 GLB, 24.177.040 bayt (23.06 MiB); 51 karakter, 19 hayvan.
- **Dokular:** 48 modelde 52 gömülü JPEG (7 benzersiz baseColor; biri 256², diğerleri 512²).
- **Animasyon:** 21 modelde 280 klip, 224.796 anahtar kare; tümü LINEER ve in-place (`_RM` yok).
- **Morph:** 28 modelde yalnız `Size` hedefi (POSITION delta, varsayılan ağırlık 0).
- **İskelet:** 43 model ortak 65 eklemli kanonik iskelette; 19 hayvan kendi iskeletiyle (toplam 741 eklem).

## Bütçe ve ortak optimizasyonlar

- Bütçe (CHARACTER/ANIMAL): en fazla **12000 üçgen**, **512 px doku**, **6 MiB CPU tahmini**; 70 modelin tamamı uyumludur (`budget.fits = true`).
- En büyük GLB: `animations/ual2_standard.glb` (1.702.848 bayt); en çok üçgen: `characters/body/body_male.glb` (11.930); en yüksek CPU tahmini: `characters/body/body_male.glb` (4.936.176 bayt).
- Gömülü yalnız baseColor JPEG (q85); normal/ORM/yardımcı dokular atıldı. `metallicFactor 0`, `alphaMode OPAQUE`, `doubleSided true`; düz renkler `baseColorFactor` olarak sRGB'ye çevrildi.
- Dokulu modellerde `baseColorFactor` beyaz ve `roughnessFactor 1.0`; düz renklerde kaynak roughness (0.5) korunur. Gövde/saç/kıyafette `COLOR_0`, `COLOR_1+` ve `TEXCOORD_1+` atıldı.
- Sahnede tek kök düğüm vardır (`Armature` / `AnimalArmature` / statik mesh); kök dönüşümü yoktur, ölçek kök eklem(ler)e gömülüdür. Hayvan boyları hedef metre değerlerine normalize edilmiştir.
- Decimation (Blender 4.2 Collapse): `body_female`, `body_male`, `female_peasant`, `female_ranger`, `male_ranger`, `ual1_standard`, `ual2_standard`, `mannequin_f`; oranlar `manifest.json` içindeki `sourceTriangles` / `decimateRatio` alanlarındadır.
- Animasyon sıkıştırma: rest ile aynı sabit kanallar atıldı, kalan sabitler 2 anahtara indirildi, lineer ara değerler seyreltildi, quaternion işaret sürekliliği korundu; sonuçlar kaynakla anlamsal olarak karşılaştırıldı.

## Dosyalar

- `manifest.json` — 70 modelin kayıtları: kimlik, dosya, paket/kaynak, kategori, üçgen/köşe/nitelik, materyaller (sRGB + lineer renk, roughness, doku), dokular, sınırlar, hedef boy/ölçek, decimation, animasyon listeleri/sıkıştırma, CPU tahmini, bütçe, `excluded` (Legacy 24 + 2 `_RM` kütüphanesi).
- `VERIFY_REPORT.txt` — `tools/g5g7/verify_prepared.py` özet raporu (yapısal + kaynak çapraz kontrolü).
- `licenses/` — 6 kaynak paketin CC0 1.0 lisans metinleri.

## Kapsam dışı

- `outfits_fantasy/Legacy` altındaki 20 modüler parça + 4 tam kıyafet (glTF/FBX kopyaları): mevcut `Exports` sürümleri kullanıldığı için hazırlanmadı.
- `UAL1_Standard_RM` ve `UAL2_Standard_RM` (root-motion) kütüphaneleri: in-place `UAL1_Standard` / `UAL2_Standard` sürümleri kullanıldı.
- Ham arşivler, `.blend` dosyaları, 4K kaynak dokular ve dev glTF/GLB kaynakları depoya eklenmedi.

## Yeniden üretim

- Uçtan uca akış: `tools/g5g7/run_g5_g7.ps1` (Blender decimate/export → `prepare_g5_g7.py` → `build_manifest.py` → `verify_prepared.py` → `write_readme.py`).
- Kaynaklar `%TEMP%\opencode\g5prep\extract` altında `extract_packs.ps1` ile açılır; çalışma klasörü `%TEMP%\opencode\g5prep\work`, Blender 4.2.19 `%TEMP%\opencode\g4prep\tools` altındadır.
- Bu klasördeki dosyalar `tools/g5g7/` ile üretilmiştir; `model_sources/prepared_g5_g7` dışına yazmaz.

