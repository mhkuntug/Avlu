# Avlu G5–G7 — Hazır karakter, kıyafet, animasyon ve hayvan modelleri

**Tarih:** 29 Aralık 2026  
**Kapsam:** G5 (iskelet, skinning, animasyon), G6 (karakter/kuyafet özelleştirme) ve G7 (animasyon paketi) için 6 CC0 1.0 paketinden üretilen 70 hazır GLB modeli.  
**Durum:** Hazırlık, paketleme ve doğrulama tamamlandı; **oyun koduna/kataloglara entegre edilmedi** (entegrasyon AI Studio'ya aittir).  
**Dal:** `codex/avlu-g5-g7-model-prep`; kullanıcı onayıyla `main`'e merge edildi (merge `141d137`, 29.12.2026).  
**Kayıt:** `model_sources/prepared_g5_g7/manifest.json` (70 model), `VERIFY_REPORT.txt`, `README.md`, `licenses/` (6 metin).

İlgili belgeler: [AVLU_PROGRESS.md](../AVLU_PROGRESS.md) · [AVLU_ASSETS.md](../AVLU_ASSETS.md) · [model_sources/README.md](../model_sources/README.md) · [tools/g5g7](../tools/g5g7) · G4 örneği: [AVLU-G4-PART2-MODELS.md](AVLU-G4-PART2-MODELS.md)

> Bu belge elle yazılmış bir özettir; sayısal bir çelişkide `manifest.json` ve `VERIFY_REPORT.txt` esastır.

## 1. Özet

| Ölçü | Değer |
|---|---:|
| Model (GLB) | **70** (51 `CHARACTER`, 19 `ANIMAL`) |
| Toplam boyut | **24.177.040 B** ≈ 23,06 MiB |
| Kaynak paket | 6 (hepsi CC0 1.0 Universal) |
| Üçgen / köşe | 228.995 / 239.926 |
| Rig'li model | 62 (43'ü ortak **65 eklemli** kanonik iskelette, 19 hayvan kendi iskeletiyle) |
| Animasyon | 21 modelde **280 klip**, 10.144 kanal, 224.796 anahtar kare |
| Morph (`Size`) | 28 model (4 tam kıyafet + 24 modüler parça) |
| Gömülü doku | 48 modelde 52 JPEG (7 benzersiz baseColor; 512², `T_Eye_Brown` 256²) |
| Decimation | 8 model (2 gövde, 3 tam kıyafet, UAL1, UAL2, Mannequin_F) |
| Bütçe | CHARACTER/ANIMAL: ≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini — **70/70 uyumlu** |
| Doğrulama | `ERRORS: 0` (yapısal + istatistik + kaynak çapraz kontrolü + manifest) |
| Lisanslar | 6 CC0 1.0 metni `prepared_g5_g7/licenses/` altında |

`model_sources/` APK'ya girmez. AI Studio seçtiği modelleri `app/src/main/assets/avlu_models/` altına kopyalayıp `Farm3DModelCatalog` ve ilgili katalog/test kayıtlarını kendisi ekler.

## 2. Kaynak paketler ve lisanslar

| Paket anahtarı | Kaynak arşiv(ler) | Lisans metni (`licenses/`) | Ürün klasörleri | Model | GLB bayt |
|---|---|---|---|---:|---:|
| `base_characters` | `Universal Base Characters[Standard].zip` | `base_characters_License.txt` | `characters/body/`, `characters/hair/` | 18 | 2.776.668 |
| `outfits_fantasy` | `Modular Character Outfits - Fantasy[Standard].zip` | `outfits_License.txt` | `outfits/`, `outfits/modular/` | 30 | 9.165.332 |
| `anim_lib_1` | `Universal Animation Library[Standard].zip` | `anim_lib_1_License.txt` | `animations/ual1_standard.glb` | 1 | 1.542.792 |
| `anim_lib_2` | `Universal Animation Library 2[Standard].zip` | `anim_lib_2_License.txt` | `animations/ual2_standard.glb`, `animations/mannequin_f.glb` | 2 | 2.724.124 |
| `farm_animals` | `farm animal pack` (`Blends-*.zip`; `FBX-*.zip` kullanılmadı) | `farm_animals_License.txt` | `animals/farm/` | 7 | 1.486.960 |
| `animated_animals` | `Ultimate Animated Animal Pack` (`glTF-*.zip`; Blend/FBX kopyaları kullanılmadı) | `animated_animals_License.txt` | `animals/animated/` | 12 | 6.481.164 |

- Altı lisans metninin tamamı **"License: CC0 1.0 Universal (CC0 1.0) Public Domain Dedication"** ifadesini taşır (Kiro tarafından doğrulandı; `verify_prepared.py` her metinde `CC0` varlığını ve 6 dosyanın eksiksizliğini kontrol eder).
- Ham arşivler `C:\Users\MHKun\Avlu ham\character models` altında ve `%TEMP%\opencode\g5prep\extract` çalışma klasöründe tutulur; depoya eklenmedi.

## 3. Klasör düzeni ve model listesi

```
model_sources/prepared_g5_g7/
  characters/body/       body_female.glb, body_male.glb                         (2)
  characters/hair/       8 stil × ( <stil>.glb + <stil>_origin0.glb )           (16)
  outfits/               female_peasant, female_ranger, male_peasant, male_ranger (4)
  outfits/modular/       26 modüler parça (küçük harf adlar)                    (26)
  animations/            ual1_standard.glb, ual2_standard.glb, mannequin_f.glb  (3)
  animals/animated/      alpaca, bull, cow, deer, donkey, fox, horse, horse_white,
                         husky, shiba_inu, stag, wolf                            (12)
  animals/farm/          cow, horse, llama, pig, pug, sheep, zebra               (7)
  licenses/              6 × *_License.txt
  manifest.json  README.md  VERIFY_REPORT.txt
```

Kimlik kuralı: dosya adı = küçük harf kaynak adı; hayvan kimlikleri `animated_<ad>` / `farm_<ad>` ön ekini taşır (`alpaca.glb` → `animated_alpaca`, `cow.glb` → `farm_cow`). Saç `_origin0` kopyaları kaynak paketteki "Origin at 0" (dünya başlangıcında, iskeletsiz) varyantlardır.

### characters/body (2)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `body_female.glb` | `body_female` | Superhero_Female_FullBody | 11.830 | 7.143 | 65 | — | — | — | 0.7855 (15060→11830) | 527.628 |
| `body_male.glb` | `body_male` | Superhero_Male_FullBody | 11.930 | 7.216 | 65 | — | — | — | 0.8332 (14318→11930) | 527.904 |

Gövde modelleri 3 mesh düğümü içerir (ten, göz, saç) ve 3 JPEG doku taşır (`MI_Superhero_Female`+`MI_Eyes`+`MI_Hair_2` / `MI_Superhero_Male`+`MI_Eyes`+`MI_Hair_1`).

### characters/hair (16)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `eyebrows_female.glb` | `eyebrows_female` | Eyebrows_Female | 1.480 | 912 | 65 | — | — | — | — | 112.644 |
| `eyebrows_female_origin0.glb` | `eyebrows_female_origin0` | Eyebrows_Female | 1.480 | 912 | — | — | — | — | — | 74.628 |
| `eyebrows_regular.glb` | `eyebrows_regular` | Eyebrows_Regular | 984 | 646 | 65 | — | — | — | — | 90.556 |
| `eyebrows_regular_origin0.glb` | `eyebrows_regular_origin0` | Eyebrows_Regular | 984 | 646 | — | — | — | — | — | 58.408 |
| `hair_beard.glb` | `hair_beard` | Hair_Beard | 1.034 | 596 | 65 | — | — | — | — | 88.248 |
| `hair_beard_origin0.glb` | `hair_beard_origin0` | Hair_Beard | 1.034 | 596 | — | — | — | — | — | 57.100 |
| `hair_buns.glb` | `hair_buns` | Hair_Buns | 3.284 | 3.501 | 65 | — | — | — | — | 258.092 |
| `hair_buns_origin0.glb` | `hair_buns_origin0` | Hair_Buns | 3.284 | 3.502 | — | — | — | — | — | 168.348 |
| `hair_buzzed.glb` | `hair_buzzed` | Hair_Buzzed | 830 | 466 | 65 | — | — | — | — | 80.268 |
| `hair_buzzed_origin0.glb` | `hair_buzzed_origin0` | Hair_Buzzed | 830 | 466 | — | — | — | — | — | 51.716 |
| `hair_buzzed_female.glb` | `hair_buzzed_female` | Hair_BuzzedFemale | 830 | 466 | 65 | — | — | — | — | 80.816 |
| `hair_buzzed_female_origin0.glb` | `hair_buzzed_female_origin0` | Hair_BuzzedFemale | 830 | 466 | — | — | — | — | — | 51.720 |
| `hair_long.glb` | `hair_long` | Hair_Long | 2.906 | 3.080 | 65 | — | — | — | — | 233.940 |
| `hair_long_origin0.glb` | `hair_long_origin0` | Hair_Long | 2.906 | 3.080 | — | — | — | — | — | 152.568 |
| `hair_simple_parted.glb` | `hair_simple_parted` | Hair_SimpleParted | 1.301 | 757 | 65 | — | — | — | — | 98.228 |
| `hair_simple_parted_origin0.glb` | `hair_simple_parted_origin0` | Hair_SimpleParted | 1.301 | 757 | — | — | — | — | — | 63.856 |

- **İskeletli sürümler** (65 eklem, gövdeyle aynı kanonik iskelet) karaktere bağlanmak içindir; saç için ayrı bir "takma" dönüşümü gerekmez, gövde iskeletiyle aynı eklem adlarını kullanır.
- **`_origin0` sürümleri** tek statik mesh düğümüdür (skin yok, dönüşüm yok); kaynak "Origin at 0" varyantındaki düğüm dönüşümü (dönüş + 0,01 ölçek) POSITION/NORMAL'e gömülmüştür. Kaynakta yalnız `Hair_Buns` ve `Hair_BuzzedFemale` dönüşüm taşıyordu; diğer altısı zaten kimlikti.

### outfits (4)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `female_peasant.glb` | `female_peasant` | Female_Peasant | 11.761 | 8.961 | 65 | — | — | Size | 0.8997 (13072→11761) | 704.764 |
| `female_ranger.glb` | `female_ranger` | Female_Ranger | 11.804 | 13.643 | 65 | — | — | Size | 0.5197 (22712→11804) | 1.008.836 |
| `male_peasant.glb` | `male_peasant` | Male_Peasant | 8.520 | 5.803 | 65 | — | — | Size | — | 483.664 |
| `male_ranger.glb` | `male_ranger` | Male_Ranger | 11.731 | 13.860 | 65 | — | — | Size | 0.4498 (26082→11731) | 1.023.436 |

### outfits/modular (26)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `female_peasant_arms.glb` | `female_peasant_arms` | Female_Peasant_Arms | 6.248 | 4.942 | 65 | — | — | Size | — | 410.024 |
| `female_peasant_body.glb` | `female_peasant_body` | Female_Peasant_Body | 2.252 | 1.766 | 65 | — | — | Size | — | 182.780 |
| `female_peasant_feet.glb` | `female_peasant_feet` | Female_Peasant_Feet | 2.588 | 1.892 | 65 | — | — | Size | — | 192.864 |
| `female_peasant_legs.glb` | `female_peasant_legs` | Female_Peasant_Legs | 1.984 | 1.148 | 65 | — | — | Size | — | 141.620 |
| `female_ranger_acc_pauldrons.glb` | `female_ranger_acc_pauldrons` | Female_Ranger_Acc_Pauldrons | 1.376 | 1.092 | 65 | — | — | Size | — | 140.196 |
| `female_ranger_arms.glb` | `female_ranger_arms` | Female_Ranger_Arms | 2.224 | 1.370 | 65 | — | — | Size | — | 163.064 |
| `female_ranger_arms_bracer.glb` | `female_ranger_arms_bracer` | Female_Ranger_Arms_Bracer | 3.636 | 4.000 | 65 | — | — | Size | — | 339.872 |
| `female_ranger_body.glb` | `female_ranger_body` | Female_Ranger_Body | 2.864 | 2.691 | 65 | — | — | Size | — | 251.452 |
| `female_ranger_body_belts.glb` | `female_ranger_body_belts` | Female_Ranger_Body_Belts | 1.028 | 1.284 | 65 | — | — | Size | — | 150.400 |
| `female_ranger_feet_boots.glb` | `female_ranger_feet_boots` | Female_Ranger_Feet_Boots | 6.932 | 7.642 | 65 | — | — | Size | — | 592.740 |
| `female_ranger_feet_kneepads.glb` | `female_ranger_feet_kneepads` | Female_Ranger_Feet_Kneepads | 968 | 1.240 | 65 | — | — | Size | — | 147.216 |
| `female_ranger_head_hood.glb` | `female_ranger_head_hood` | Female_Ranger_Head_Hood | 2.136 | 1.240 | 65 | — | — | — | — | 139.148 |
| `female_ranger_legs.glb` | `female_ranger_legs` | Female_Ranger_Legs | 1.548 | 876 | 65 | — | — | Size | — | 127.380 |
| `male_peasant_arms.glb` | `male_peasant_arms` | Male_Peasant_Arms | 1.476 | 856 | 65 | — | — | Size | — | 120.768 |
| `male_peasant_body.glb` | `male_peasant_body` | Male_Peasant_Body | 3.292 | 2.386 | 65 | — | — | Size | — | 229.596 |
| `male_peasant_feet.glb` | `male_peasant_feet` | Male_Peasant_Feet | 2.588 | 1.874 | 65 | — | — | Size | — | 192.608 |
| `male_peasant_legs.glb` | `male_peasant_legs` | Male_Peasant_Legs | 1.164 | 687 | 65 | — | — | Size | — | 108.080 |
| `male_ranger_acc_pauldron.glb` | `male_ranger_acc_pauldron` | Male_Ranger_Acc_Pauldron | 1.376 | 1.092 | 65 | — | — | Size | — | 141.088 |
| `male_ranger_arms.glb` | `male_ranger_arms` | Male_Ranger_Arms | 2.416 | 1.472 | 65 | — | — | Size | — | 171.636 |
| `male_ranger_arms_bracer.glb` | `male_ranger_arms_bracer` | Male_Ranger_Arms_Bracer | 6.616 | 7.360 | 65 | — | — | Size | — | 573.688 |
| `male_ranger_body.glb` | `male_ranger_body` | Male_Ranger_Body | 2.998 | 2.825 | 65 | — | — | Size | — | 261.728 |
| `male_ranger_body_belts.glb` | `male_ranger_body_belts` | Male_Ranger_Body_Belts | 1.028 | 1.276 | 65 | — | — | Size | — | 150.780 |
| `male_ranger_feet_boots.glb` | `male_ranger_feet_boots` | Male_Ranger_Feet_Boots | 7.056 | 7.762 | 65 | — | — | Size | — | 602.064 |
| `male_ranger_feet_kneepads.glb` | `male_ranger_feet_kneepads` | Male_Ranger_Feet_KneePads | 968 | 1.240 | 65 | — | — | Size | — | 148.116 |
| `male_ranger_head_hood.glb` | `male_ranger_head_hood` | Male_Ranger_Head_Hood | 2.136 | 1.240 | 65 | — | — | — | — | 140.044 |
| `male_ranger_legs.glb` | `male_ranger_legs` | Male_Ranger_Legs | 1.488 | 841 | 65 | — | — | Size | — | 125.680 |

Not: Kaynakta `Female_Ranger_Head_Hood` ve `Male_Ranger_Head_Hood` parçaları `Size` shape key'i taşımadığı için bu iki modüler GLB morph'suzdur; tam kıyafetlerde (`female_ranger`, `male_ranger`) diğer parçalardan gelen `Size` hedefi vardır.

### animations (3)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `ual1_standard.glb` | `ual1_standard` | UAL1_Standard | 10.993 | 7.104 | 65 | 43 | — | — | 0.7998 (13744→10993) | 1.542.792 |
| `ual2_standard.glb` | `ual2_standard` | UAL2_Standard | 10.993 | 7.104 | 65 | 43 | — | — | 0.7998 (13744→10993) | 1.702.848 |
| `mannequin_f.glb` | `mannequin_f` | Mannequin_F | 11.689 | 21.105 | 65 | — | — | — | 0.8000 (14612→11689) | 1.021.276 |

- `ual1_standard` / `ual2_standard`: 65 eklemli manken mesh'i (decimated, morph'suz) + 43'er animasyon klibi. Mesh'ler Blender'da 0.80 oranında decimate edilmiş donörden alınmış; `JOINTS_0` eklem adı → orijinal eklem indeksi eşlemesiyle uint8 olarak yeniden yazılmış; düğümler, skin ve animasyonlar orijinal kaynaktandır (bu sayede animasyonlar decimation'dan etkilenmez).
- `mannequin_f`: animasyonsuz statik manken (65 eklemli, tek mesh), tamamen decimated donörden; flat renkler kaynaktan alınmıştır (aşağıdaki tabloda). `anim_lib_2` paketindedir.
- **Düz renkli UAL/manken materyalleri** (GLB `baseColorFactor`, sRGB kodlu; `metallic 0`, `roughness 0.5`, `OPAQUE`, `doubleSided`):

| Model | Materyal | sRGB (`baseColorFactor`) | Lineer (manifest) |
|---|---|---|---|
| `ual1_standard` | `M_Main` | [0.9059, 0.6667, 0.2275] | [0.8040, 0.4020, 0.0423] |
| `ual1_standard` | `M_Joints` | [0.6667, 0.4000, 0.8588] | [0.4020, 0.1329, 0.7084] |
| `ual2_standard` | `M_Main` | [0.9067, 0.6674, 0.2292] | [0.8055, 0.4027, 0.0440] |
| `ual2_standard` | `M_Joints` | [0.6655, 0.3982, 0.8582] | [0.4005, 0.1316, 0.7037] |
| `mannequin_f` | `M_Main` | [0.6632, 0.4675, 0.8590] | [0.3976, 0.1855, 0.7048] |
| `mannequin_f` | `M_Joints` | [0.9059, 0.6667, 0.2275] | [0.8040, 0.4020, 0.0423] |

(`baseColorLinear` değerleri manifestte 4 ondalığa yuvarlanmıştır; sRGB→lineer dönüşümü standart IEC 61966-2-1 formülüdür.)

### animals/animated (12)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `alpaca.glb` | `animated_alpaca` | Alpaca | 2.060 | 4.156 | 46 | 13 | 1,15 m | — | — | 507.536 |
| `bull.glb` | `animated_bull` | Bull | 2.418 | 4.906 | 42 | 13 | 1,60 m | — | — | 578.928 |
| `cow.glb` | `animated_cow` | Cow | 2.450 | 4.970 | 42 | 13 | 1,45 m | — | — | 582.004 |
| `deer.glb` | `animated_deer` | Deer | 2.098 | 4.278 | 46 | 13 | 1,25 m | — | — | 503.780 |
| `donkey.glb` | `animated_donkey` | Donkey | 2.000 | 4.044 | 50 | 13 | 1,35 m | — | — | 577.004 |
| `fox.glb` | `animated_fox` | Fox | 1.848 | 3.752 | 51 | 12 | 0,45 m | — | — | 512.524 |
| `horse.glb` | `animated_horse` | Horse | 2.182 | 4.400 | 50 | 13 | 1,65 m | — | — | 596.392 |
| `horse_white.glb` | `animated_horse_white` | Horse_White | 2.182 | 4.400 | 50 | 13 | 1,65 m | — | — | 595.324 |
| `husky.glb` | `animated_husky` | Husky | 1.920 | 3.900 | 49 | 12 | 0,62 m | — | — | 483.480 |
| `shiba_inu.glb` | `animated_shiba_inu` | ShibaInu | 1.950 | 3.966 | 46 | 12 | 0,42 m | — | — | 462.004 |
| `stag.glb` | `animated_stag` | Stag | 3.670 | 7.438 | 38 | 13 | 1,55 m | — | — | 561.052 |
| `wolf.glb` | `animated_wolf` | Wolf | 1.962 | 3.994 | 51 | 12 | 0,85 m | — | — | 521.136 |

### animals/farm (7)

| Dosya | Kimlik | Kaynak model | Üçgen | Köşe | Eklem | Klip | Hedef boy | Morph | Decimate | GLB bayt |
|---|---|---|---|---:|---:|---:|---:|---|---|---:|
| `cow.glb` | `farm_cow` | Cow | 796 | 1.636 | 28 | 6 | 1,45 m | — | — | 239.080 |
| `horse.glb` | `farm_horse` | Horse | 690 | 1.416 | 28 | 6 | 1,65 m | — | — | 212.312 |
| `llama.glb` | `farm_llama` | Llama | 662 | 1.350 | 24 | 6 | 1,75 m | — | — | 193.360 |
| `pig.glb` | `farm_pig` | Pig | 562 | 1.158 | 24 | 6 | 0,85 m | — | — | 187.224 |
| `pug.glb` | `farm_pug` | Pug | 644 | 1.284 | 24 | 6 | 0,32 m | — | — | 193.156 |
| `sheep.glb` | `farm_sheep` | Sheep | 612 | 1.248 | 24 | 6 | 0,85 m | — | — | 186.792 |
| `zebra.glb` | `farm_zebra` | Zebra | 1.354 | 2.748 | 28 | 6 | 1,55 m | — | — | 275.036 |

## 4. Teknik kurallar (üretim sözleşmesi)

### 4.1 Avlu G5 çalışma zamanı kurallarına uyum

`Farm3DGltfRigParser` ve `Farm3DSkeleton` (AI Studio, 28.12.2026) şu kurallarla çalışır; hazır GLB'ler bu kurallara göre üretildi ve doğrulandı:

- **Joint kümesi:** Yalnız `skins[0].joints` listesi joint sayılır. Ebeveyni joint olmayan joint'lerin `parentIndex` değeri `-1`'dir; `Armature` / `AnimalArmature` dönüşümü yok sayılır. Bu nedenle bu düğümler **kimlik dönüşümlüdür** (TRS yok, `matrix` yok).
- **Rest poz:** Joint rest TRS'si node'dan, ters bağlama matrisleri `inverseBindMatrices` accessor'ından okunur.
- **Skin matrisi:** `world = parentJointWorld * local`, `skinMat = world * IBM` (4 kemik LBS, ağırlıklar normalize).
- **Animasyon kanalları:** Yalnız joint düğümlerini hedefleyen `translation` / `rotation` / `scale` kanalları; `interpolation: LINEAR`; her kanal tek `sampler` kullanır, kullanılmayan sampler yoktur; `times` kesin artan, `min`/`max` doğru, `rotation` birim kuaterniyon ve işaret süreklidir.
- **Mesh düğümleri:** Skinli mesh düğümleri kimlik dönüşümlüdür; `skin: 0`. Sahne tek kök düğüm içerir (`Armature`, `AnimalArmature` veya `_origin0` saçta tek mesh düğümü). `matrix` kullanılmaz; düğüm adları benzersizdir.

### 4.2 İskeletler ve ölçek normalizasyonu

| Grup | Joint sayısı | Kök joint(ler) | Not |
|---|---|---|---|
| Karakterler, kıyafetler, saç, UAL1/UAL2, Mannequin_F | **65** (ortak sıra ve adlar) | `root` | Orijinal kaynak ölçeği korunur (`scaleApplied 1.0`, `targetHeightMeters null`) |
| `animals/animated/*` | 38–51 | 5 kök: `Body`, `IKBackLeg.L`, `IKFrontLeg.L`, `IKBackLeg.R`, `IKFrontLeg.R` | Hedef metreye normalize |
| `animals/farm/*` | 24–28 | `root` | Hedef metreye normalize |

Kanonik 65 joint listesi tüm karakter/kıyafet/saç/animasyon çıktılarında birebir aynı sıradadır (referans: `body_female.glb`). `Stag_Horns` tek istisna mesh düğümüdür: skin taşımaz, `Head` joint'ine bağlıdır ve kendi TRS'sini korur; ölçeği `Head` joint'inden miras alır.

**Ölçek normalizasyonu (hayvanlar):**

1. Kaynak glTF'in rest-poz skinning dünya yüksekliği ölçülür (`sourceBoundsHeight`).
2. `s = hedef boy / kaynak yükseklik` (`scaleApplied`).
3. Her kök joint için rest `translation *= s` ve rest `scale *= s`; tüm animasyonlarda o kök joint'e giden `translation` ve `scale` değerleri `* s` (rotation değişmez).
4. `inverseBindMatrices` ve vertex verisi değiştirilmez.
5. Joint olmayan mesh düğümleri (ör. `Stag_Horns`) kendi TRS'sini korur; ölçeği bağlı olduğu joint üzerinden miras alır.

| Model | Hedef boy | Kaynak yükseklik | `scaleApplied` | Ham rest minY | Normalize yükseklik |
|---|---:|---:|---:|---:|---:|
| `animated_alpaca` | 1,15 m | 5,30618 | 0,216729 | 0,0011 | 1,15 m |
| `animated_bull` | 1,60 m | 4,58667 | 0,348837 | −0,0194 | 1,60 m |
| `animated_cow` | 1,45 m | 4,58667 | 0,316133 | −0,0175 | 1,45 m |
| `animated_deer` | 1,25 m | 4,27409 | 0,292460 | −0,0038 | 1,25 m |
| `animated_donkey` | 1,35 m | 3,95378 | 0,341445 | 0,0017 | 1,35 m |
| `animated_fox` | 0,45 m | 2,66658 | 0,168755 | −0,0003 | 0,45 m |
| `animated_horse` | 1,65 m | 4,82395 | 0,342043 | −0,0038 | 1,65 m |
| `animated_horse_white` | 1,65 m | 4,82395 | 0,342043 | −0,0038 | 1,65 m |
| `animated_husky` | 0,62 m | 3,18252 | 0,194814 | 0,0006 | 0,62 m |
| `animated_shiba_inu` | 0,42 m | 3,08648 | 0,136077 | 0,0006 | 0,42 m |
| `animated_stag` | 1,55 m | 5,37825 | 0,288198 | 0,0028 | 1,55 m |
| `animated_wolf` | 0,85 m | 2,67394 | 0,317883 | −0,0032 | 0,85 m |
| `farm_cow` | 1,45 m | 5,14775 | 0,281677 | −0,0192 | 1,45 m |
| `farm_horse` | 1,65 m | 6,90532 | 0,238946 | 0,0044 | 1,65 m |
| `farm_llama` | 1,75 m | 5,85303 | 0,298991 | −0,0039 | 1,75 m |
| `farm_pig` | 0,85 m | 4,58965 | 0,185199 | −0,0003 | 0,85 m |
| `farm_pug` | 0,32 m | 2,65901 | 0,120345 | −0,0021 | 0,32 m |
| `farm_sheep` | 0,85 m | 4,35973 | 0,194966 | −0,0020 | 0,85 m |
| `farm_zebra` | 1,55 m | 7,07180 | 0,219180 | −0,0097 | 1,55 m |

**Zemin payı (grounding):** `manifest.json` `bounds` alanı rest-poz skinning sonrası ham dünya sınırlarıdır. Bazı hayvanlarda kaynak duruş pozundan gelen küçük negatif `minY` değerleri vardır (en fazla −0,0194 m, ör. `animated_bull`, `farm_cow`). Çalışma zamanı `BOTTOM_CENTER` pivotu `pivotY = rMinY` aldığı için normalize sınırlar `minY = 0` olur; `Farm3DGltfManifest.inspectPreparedAsset` `normalizedBounds.minY > 0.02` hatası oluşmaz. Karakter/kıyafet/saç modellerinde `minY` kaynak sahne düzenine göredir (ör. saçlar baş hizasında, minY ≈ 1,4–1,5 m).

### 4.3 Materyaller, dokular ve renk

- Tüm materyaller: `alphaMode: "OPAQUE"` (açıkça yazılır), `metallicFactor: 0`, `doubleSided: true`; `alphaCutoff`, normal/ORM/emissive/occlusion haritası ve `extensions` yoktur.
- **Dokulu modeller** (gövde, saç, kıyafetler, modüler parçalar — 48 model): `baseColorFactor: [1,1,1,1]`, `roughnessFactor: 1.0`, `baseColorTexture` gömülü **JPEG (q85)**. Kaynak baseColor PNG'lerinin tamamı opaktı; alfa korunmadı.
- **Düz renkli modeller** (UAL1, UAL2, Mannequin_F, 12 animated, 7 farm — 22 model): `baseColorFactor` kaynak lineer rengin **sRGB'ye çevrilmiş** hali (4 ondalık; G4 geleneği). Doku yoktur, `roughnessFactor: 0.5` (kaynak değeri).
- **Doku eşlemesi:** `MI_Hair_1` → `T_Hair_1_BaseColor`, `MI_Hair_2` → `T_Hair_2_BaseColor`, `MI_Eyes` → `T_Eye_Brown`, `MI_Peasant` → `T_Peasant_BaseColor`, `MI_Ranger` → `T_Ranger_BaseColor`, `MI_Superhero_Female` → `T_Superhero_Female_Dark_BaseColor`, `MI_Superhero_Male` → `T_Superhero_Male_Dark`. Decimated GLB'lerdeki Blender `.001` materyal adı sonekleri orijinal adlara eşlendi.
- **Yedi benzersiz doku** (for each model kopyası ayrı gömülüdür; 52 gömülü kopya, toplam 1.797.515 B):

| Doku | Boyut | JPEG bayt | Kullanan model |
|---|---:|---:|---:|
| `T_Eye_Brown` | 256×256 | 4.612 | 2 |
| `T_Hair_1_BaseColor` | 512×512 | 30.340 | 11 |
| `T_Hair_2_BaseColor` | 512×512 | 35.074 | 7 |
| `T_Peasant_BaseColor` | 512×512 | 35.046 | 10 |
| `T_Ranger_BaseColor` | 512×512 | 40.843 | 20 |
| `T_Superhero_Female_Dark_BaseColor` | 512×512 | 20.619 | 1 |
| `T_Superhero_Male_Dark` | 512×512 | 21.094 | 1 |

- **Nitelikler:** Yalnız `POSITION`, `NORMAL`, (dokuluysa) `TEXCOORD_0`, (skinliyse) `JOINTS_0`, `WEIGHTS_0`. `COLOR_0`, `COLOR_1+`, `TEXCOORD_1+` atıldı. `JOINTS_0` uint8 VEC4, `WEIGHTS_0` float32 VEC4 (satır toplamı 1, en az bir pozitif ağırlık), `NORMAL` float32 birim; düz modellerde UV yoktur.
- **Manifest renk alanları:** `materials[].baseColorSrgb` (GLB'deki `baseColorFactor`), `baseColorLinear` (sRGB→lineer çevrimi, 4 ondalık), `roughness`, `metallic`, `alphaMode`, `texture`. Doku adı `textures[].name` ile eşleşir; `textures[]` kayıtları `format,width,height,bytes,alpha,source` içerir.

### 4.4 Morph hedefleri (`Size`)

- 28 modelde (4 tam kıyafet + 24 modüler parça) tek morph hedefi vardır: `extras.targetNames = ["Size"]`, `mesh.weights = [0]`.
- Hedefler yalnız `POSITION` delta içerir (kaynak `NORMAL` deltaları atıldı); tüm primitive'ler aynı sayıda hedef taşır.
- `female_ranger_head_hood.glb` ve `male_ranger_head_hood.glb` kaynakta shape key taşımadığı için morph'suzdur.
- Çalışma zamanı `Farm3DGltfParser` şu an morph hedeflerini okumaz; `Size` ağırlığı 0'da olduğundan modeller kaynak boyutta görünür. Vücut ölçüsü özelleştirmesi için morph uygulaması AI Studio entegrasyonunda ele alınmalıdır.

### 4.5 Decimation ve animasyon sıkıştırma

**Decimation (Blender 4.2 Collapse, decimated donör → packer):**

| Model | Kaynak üçgen | Çıktı üçgen | Oran | Morph |
|---|---:|---:|---:|---|
| `body_female` | 15.060 | 11.830 | 0,7855 | — |
| `body_male` | 14.318 | 11.930 | 0,8332 | — |
| `female_peasant` | 13.072 | 11.761 | 0,8997 | korunur |
| `female_ranger` | 22.712 | 11.804 | 0,5197 | korunur |
| `male_ranger` | 26.082 | 11.731 | 0,4498 | korunur |
| `ual1_standard` | 13.744 | 10.993 | 0,7998 | — |
| `ual2_standard` | 13.744 | 10.993 | 0,7998 | — |
| `mannequin_f` | 14.612 | 11.689 | 0,8000 | — |

UAL1/UAL2'de mesh'ler decimated donörden alınır, animasyon/iskelet orijinalden korunur; `JOINTS_0` eklem adı eşlemesiyle yeniden yazılır. `female_peasant` kaynağı 13.072 üçgenle bütçenin (%12.000) hemen üzerinde olduğu için 0,90 oranıyla sınırın altına indirildi.

**Animasyon sıkıştırma (uygulanan kurallar):**

1. Rest pozuyla aynı kalan (sabit) kanallar tamamen atılır.
2. Kalan sabit kanallar 2 anahtara indirilir.
3. Lineer ara değerler, hata toleransı içinde seyreltilir (quaternion işaret sürekliliği korunur).
4. Özdeş `input`/`output` accessor'ları ve sampler'lar paylaşılır; `interpolation: LINEAR` açıkça yazılır.

Örnek kazanımlar: UAL1 395.655 → 32.390 anahtar, 8.385 → 2.062 kanal (6.323 rest kanalı atıldı); UAL2 436.800 → 41.181 anahtar, 8.385 → 2.116 kanal (6.269 atıldı); animated_alpaca 20.627 → 9.301 anahtar, 1.130 → 426 kanal (704 atıldı); farm_cow 32.844 → 4.898 anahtar, 504 → 181 kanal (323 atıldı). Toplam çıktı: 21 animasyonlu modelde (UAL1, UAL2 + 12 animated + 7 farm; manken animasyonsuz) 2.169.131 → 224.796 anahtar, 40.634 → 10.144 kanal (30.490 rest kanalı atıldı; 1.847 sabit kanal 2 anahtara indirildi); çıktıda 10.133 sampler vardır (11 kanal özdeş sampler'ı paylaşır).

### 4.6 Animasyon klipleri

- **`ual1_standard` (43):** `A_TPose`, `Crouch_Fwd_Loop`, `Crouch_Idle_Loop`, `Dance_Loop`, `Death01`, `Driving_Loop`, `Fixing_Kneeling`, `Hit_Chest`, `Hit_Head`, `Idle_Loop`, `Idle_Talking_Loop`, `Idle_Torch_Loop`, `Interact`, `Jog_Fwd_Loop`, `Jump_Land`, `Jump_Loop`, `Jump_Start`, `PickUp_Table`, `Pistol_Aim_Down`, `Pistol_Aim_Neutral`, `Pistol_Aim_Up`, `Pistol_Idle_Loop`, `Pistol_Reload`, `Pistol_Shoot`, `Punch_Cross`, `Punch_Jab`, `Push_Loop`, `Roll`, `Sitting_Enter`, `Sitting_Exit`, `Sitting_Idle_Loop`, `Sitting_Talking_Loop`, `Spell_Simple_Enter`, `Spell_Simple_Exit`, `Spell_Simple_Idle_Loop`, `Spell_Simple_Shoot`, `Sprint_Loop`, `Swim_Fwd_Loop`, `Swim_Idle_Loop`, `Sword_Attack`, `Sword_Idle`, `Walk_Formal_Loop`, `Walk_Loop`
- **`ual2_standard` (43):** `A_TPose`, `Chest_Open`, `ClimbUp_1m`, `Consume`, `Farm_Harvest`, `Farm_PlantSeed`, `Farm_Watering`, `Hit_Knockback`, `Idle_FoldArms_Loop`, `Idle_Lantern_Loop`, `Idle_No_Loop`, `Idle_Rail_Call`, `Idle_Rail_Loop`, `Idle_Shield_Break`, `Idle_Shield_Loop`, `Idle_TalkingPhone_Loop`, `LayToIdle`, `Melee_Hook`, `Melee_Hook_Rec`, `NinjaJump_Idle_Loop`, `NinjaJump_Land`, `NinjaJump_Start`, `OverhandThrow`, `Shield_Dash`, `Shield_OneShot`, `Slide_Exit`, `Slide_Loop`, `Slide_Start`, `Sword_Block`, `Sword_Dash`, `Sword_Heavy_Combo`, `Sword_Regular_A`, `Sword_Regular_A_Rec`, `Sword_Regular_B`, `Sword_Regular_B_Rec`, `Sword_Regular_C`, `Sword_Regular_Combo`, `TreeChopping_Loop`, `Walk_Carry_Loop`, `Yes`, `Zombie_Idle_Loop`, `Zombie_Scratch`, `Zombie_Walk_Fwd_Loop`
- **Animated hayvanlar — 13 klipli 8 tür** (`alpaca`, `bull`, `cow`, `deer`, `donkey`, `horse`, `horse_white`, `stag`): `Attack_Headbutt`, `Attack_Kick`, `Death`, `Eating`, `Gallop`, `Gallop_Jump`, `Idle`, `Idle_2`, `Idle_Headlow`, `Idle_HitReact1`, `Idle_HitReact2`, `Jump_toIdle`, `Walk`
- **Animated hayvanlar — 12 klipli 4 tür** (`fox`, `husky`, `shiba_inu`, `wolf`): `Attack`, `Death`, `Eating`, `Gallop`, `Gallop_Jump`, `Idle`, `Idle_2`, `Idle_2_HeadLow`, `Idle_HitReact1`, `Idle_HitReact2`, `Jump_ToIdle`, `Walk`
- **Farm hayvanları (7 tür):** `Death`, `Idle`, `Jump`, `Run`, `Walk`, `WalkSlow`
- Hiçbir çıktıda `_RM` (root-motion) klibi yoktur; UAL1/UAL2 kaynak paketlerinde `_RM` son ekli ayrı kütüphaneler (`UAL1_Standard_RM`, `UAL2_Standard_RM`) kapsam dışı bırakıldı.

### 4.7 Bütçe

`Farm3DGltfManifest` bütçeleri (CHARACTER/ANIMAL): **12.000 üçgen**, **512 px en büyük doku kenarı**, **6 MiB (6.291.456 B) CPU tahmini** (`tris × 3 × 72 + Σ(w × h × 4)`).

- En büyük üçgen: `body_male` 11.930; en büyük CPU tahmini: `body_male` 4.936.176 B; en büyük GLB: `animations/ual2_standard.glb` 1.702.848 B.
- Manifestte her kayıtta `budget: {maxTriangles, maxTexturePx, maxCpuBytes, category, fits}` bulunur; 70/70 `fits: true`.

## 5. Kapsam dışı (manifest `excluded`)

| Grup | Sayı | Gerekçe |
|---|---:|---|
| `legacyOutfits` | 24 varlık (48 dosya + 24 `.bin` + README) | `outfits_fantasy/Legacy` altındaki 20 modüler parça + 4 tam kıyafetin eski glTF/FBX kopyaları; güncel `Exports` sürümleri kullanıldı |
| `rootMotionAnimationLibraries` | 2 kütüphane (4 dosya) | `UAL1_Standard_RM` ve `UAL2_Standard_RM` (glb + fbx); in-place `UAL1_Standard` / `UAL2_Standard` kullanıldı |

Ayrıca kullanılmayan kaynak kopyaları hazırlanmadı: `anim_lib_*` Unity FBX'leri, `farm_animals` FBX'leri ve PNG dokuları (Blender `.blend` → düz materyal), `animated_animals` Unity/FBX kopyaları, 4K/2K kaynak dokular, normal/ORM/yardımcı haritalar, README/kurulum görselleri. Manifest `excluded` bölümü Legacy ve `_RM` dosyalarının tam yollarını listeler.

## 6. Doğrulama

### 6.1 Çalıştırılan kontroller ve sonuçlar

| Kontrol | Yöntem | Sonuç |
|---|---|---|
| Paketleme | `prepare_g5_g7.py` (uçtan uca `run_g5_g7.ps1`) | 70 iş, 7 benzersiz baseColor JPEG, 70 GLB + 6 lisans, `prepared_stats.json`; deterministik (aynı toplam bayt: 24.177.040) |
| Manifest | `build_manifest.py` (stats ↔ disk çapraz kontrolü) | 70 kayıt, 6 paket, 24.177.040 B, 280 klip, 52 gömülü doku; eksik/fazla GLB yok |
| Yapısal doğrulama | `verify_prepared.py` (70 GLB, `manifest.json` dahil) | **`ERRORS: 0`** |
| Kaynak çapraz kontrolü | `verify_prepared.py --stats --extract --work` | 70/70 model kaynağıyla karşılaştırıldı (materyal adı/renk/roughness/doku, joint sırası ve rest TRS, üçgen/köşe sayısı, `_origin0` bake); `origin0` dönüşümü gömülen 2 model doğrulandı |
| Animasyon anlamsal denklik | Kaynak + çıktı anahtar zamanlarının birleşiminde örnekleme | 10.144 çıktı kanalı kaynakla eşleşti; atılan 30.490 kanalın tamamı rest-pozla aynı; UAL1/UAL2 43'er klip, farm 7×6, animated 8×13 + 4×12 adları birebir |
| Lisanslar | `verify_prepared.py` | 6/6 metin mevcut ve `CC0` içeriyor |
| Manifest ↔ kayıt | `verify_prepared.py` | 70 kaydın tüm alanları GLB baytlarıyla ve `prepared_stats.json` ile aynı |

`verify_prepared.py` ayrıca her GLB için bağımsız olarak şunları kontrol eder: GLB 2.0 başlık/chunk hizaları, tek gömülü buffer, URI/extension yokluğu, düğüm ağacı ve tek kök, kimlik dönüşümleri, skin/IBM geçerliliği, kanonik 65 joint sırası, hayvan kök joint'leri, izin verilen nitelikler, indeks aralığı, ağırlık normalizasyonu, normallerin birim uzunluğu, `POSITION` min/max tutarlılığı, morph hedefleri, materyal kuralları ve doku imza/boyutları, animasyon zaman ekseni/kuaterniyon/sampler kullanımı, rest-poz skinning sınırları ve hedef boy/grounding. Rapor `model_sources/prepared_g5_g7/VERIFY_REPORT.txt` dosyasındadır (özet: 70/70 GLB, 24.177.040 B, 0 hata).

### 6.2 Yapılmayanlar / sınırlar

- **Oyun entegrasyonu ve Android testleri:** Bu değişiklikte oyun kodu, kataloglar, renderer veya Gradle yapılandırması değiştirilmedi; `assembleDebug` / birim testleri / emülatör görsel testi çalıştırılmadı (hazırlık kapsamı dışı).
- **Görsel önizleme:** Model ve animasyonlar hedef cihaz/emülatörde oynatılarak görsel olarak incelenmedi; doğrulama sayısal/veri düzeyindedir.
- **Çalışma zamanı morph desteği:** `Size` hedefleri GLB'de korunur, ancak mevcut `Farm3DGltfParser` morph hedeflerini okumaz (varsayılan ağırlık 0).
- **Kaynak duruş kaynaklı negatif `minY`:** 0,0194 m'ye kadar (bkz. §4.2); runtime `BOTTOM_CENTER` pivotu bunu normalize eder, ancak zemin teması cihazda kontrol edilmelidir.

## 7. AI Studio entegrasyon notları

- **Veri kaynağı:** Kopyalama ve katalog kayıtları `manifest.json` üzerinden yapılmalıdır (`id`, `file`, `category`, `subcategory`, `joints`, `animations`, `bounds`, `targetHeightMeters`, `materials`, `textures`). `model_sources/` klasörü APK'ya dahil edilmez; seçilen GLB'ler `app/src/main/assets/avlu_models/` altına alınır.
- **G5 iskelet/skinning:** Çıktılar `Farm3DGltfRigParser` + `Farm3DSkeleton` kurallarına göre biçimlendirildi (§4.1). Karakter, saç, kıyafet, modüler parça, UAL ve mankenler aynı 65 joint adını/sırasını paylaşır; aynı iskeletle üst üste giydirilebilir. Hayvanlar kendi iskeletleriyle gelir (`skins[0]`, `Armature`/`AnimalArmature` kimlik).
- **Yükleme boyu:** Hayvanlarda `targetHeightMeters` zaten uygulanmıştır (`scaleApplied`); `Farm3DModelCatalog` hedef boyu yeniden uygularsa iki kez ölçekleme yapılmamasına dikkat edilmelidir (`normalizedBounds` yüksekliği hedefe eşittir, `targetScale = targetHeight / rawHeight ≈ 1`). Karakter/kıyafetlerde hedef boy `null`'dur (kaynak ~1,50–1,83 m).
- **Pivot/zemin:** Tüm modeller `BOTTOM_CENTER` için uygundur (§4.2); `inspectPreparedAsset` hata koşulları (EMPTY_MESH, UNGROUNDED_PIVOT, DEGENERATE_BOUNDS) veri düzeyinde temizdir. İskeletli modellerde bağlama noktası `bounds.min[1]` yerine gövde/ayak eklemlerine göre seçilmelidir.
- **Animasyon eşleme önerisi:** UAL1 `Idle_Loop`, `Walk_Loop`, `Jog_Fwd_Loop`, `Sprint_Loop`, `Jump_Start/Loop/Land`, `Sitting_*`, `Interact`, `PickUp_Table`, `Push_Loop`, `Roll`; UAL2 `Farm_Harvest`, `Farm_PlantSeed`, `Farm_Watering`, `TreeChopping_Loop`, `Walk_Carry_Loop`, `Consume`, `Chest_Open`, `ClimbUp_1m`, `LayToIdle`, `Yes`. Animated hayvanlarda ortak `Idle`, `Idle_2`, `Walk`, `Gallop`, `Gallop_Jump`, `Jump_toIdle`, `Eating`, `Death`; `Attack_Headbutt`/`Attack_Kick` yalnız 13 klipli türlerde, `Attack` yalnız 12 klipli türlerde vardır. Farm hayvanlarında `Idle`, `Walk`, `WalkSlow`, `Run`, `Jump`, `Death` ortaktır. Tüm klipler in-place ve döngü bilgisi adda (`_Loop` / `Loop`) belirtilmiştir.
- **Renk:** Düz renkli 22 modelde `baseColorFactor` sRGB kodlu değerlerdir (G4 geleneği); mevcut `Farm3DGltfParser` bu değerleri olduğu gibi okur. Manifestte `baseColorLinear` alanı da hazırdır; renderer sabit renkleri lineer bekliyorsa entegrasyonda dönüşüm test edilmelidir. Dokulu modellerde renk çarpanı beyazdır.
- **Kıyafet ve saç kombinasyonu:** Tam kıyafetler (`female_peasant`, `female_ranger`, `male_peasant`, `male_ranger`) ve modüler parçalar aynı 65 joint iskeletindedir. Saç/kıyafetlerin `Size` morph'u olmadan da varsayılan ağırlıkla (0) gövdeyle uyumlu olduğu unutulmamalıdır; aşırı vücut ölçüsü değişiminde morph uygulanması gerekir.
- **Ses/IK/etkileşim:** Animasyon adlarından rol eşleme (`Farm3DGltfRigParser` rol sezgisi) ve `solveTwoBoneIk` entegrasyonu AI Studio tarafından yapılacaktır; bu belge yalnızca veri sözleşmesini tanımlar.

## 8. Yeniden üretim

Tüm araçlar `tools/g5g7/` altındadır (Kiro'nun özgün betikleri silinmedi):

| Dosya | Görev |
|---|---|
| `extract_packs.ps1` | 6 paketi `%TEMP%\opencode\g5prep\extract` altına açar ve 6 lisans metnini `licenses\` altına çıkarır (bir kez koşuldu; tekrarlanmadı) |
| `inspect_sources.py` | Kaynak envanter/inceleme yardımcısı |
| `blender_decimate.py` | 8 karakter/kıyafet/manken kaynağını Blender 4.2.19 ile decimate eder |
| `blender_export_farm.py` | 7 `.blend` çiftlik hayvanını NLA action'larıyla GLB'ye aktarır |
| `prepare_g5_g7.py` | Ana packer: 70 GLB, lisanslar, `prepared_stats.json` |
| `resize_textures.ps1`, `pad_square_texture.ps1` | Doku küçültme/kareleme yardımcıları (packer `resize_textures.ps1`'i çağırır) |
| `build_manifest.py` | `prepared_stats.json` ↔ disk çapraz kontrolü + `manifest.json` |
| `verify_prepared.py` | Bağımsız yapısal + kaynak çapraz doğrulaması; `VERIFY_REPORT.txt` |
| `write_readme.py` | Manifestten `prepared_g5_g7/README.md` üretir |
| `run_g5_g7.ps1` | Uçtan uca akış (Blender → packer → manifest → verify → README); `-SkipBlender` mevcut Blender çıktılarını yeniden kullanır |

**Çalıştırma (PowerShell 5.1):**

```powershell
# Tam akış (Blender 4.2.19 + gömülü Python %TEMP%\opencode\g4prep\tools altında):
powershell -NoProfile -ExecutionPolicy Bypass -File tools\g5g7\run_g5_g7.ps1

# Blender çıktıları hazırsa yalnız packer + manifest + verify + README:
powershell -NoProfile -ExecutionPolicy Bypass -File tools\g5g7\run_g5_g7.ps1 -SkipBlender
```

Varsayılan yollar: `-Extract %TEMP%\opencode\g5prep\extract`, `-Work %TEMP%\opencode\g5prep\work`, `-Licenses %TEMP%\opencode\g5prep\licenses`, `-Prepared model_sources\prepared_g5_g7`. Packer her koşuda `prepared_g5_g7` içeriğini temizleyip yeniden üretir; `run_g5_g7.ps1` bu yüzden manifest, rapor ve README'yi paketlemeden sonra yeniden yazar. `prepared_g5_g7` dışındaki depo dosyalarına dokunulmaz.

**Çalışma klasörü özeti (`%TEMP%\opencode\g5prep\work`):** `blender\jobs\*.json` (8 decimate işi), `blender\out\*.glb|json`, `blender\farm\*.glb|json`, `textures\` (7 JPEG), `prepared_stats.json`, `pack_run.log`, `verify_run.log`. Blender 4.2.19 ve gömülü Python `%TEMP%\opencode\g4prep\tools\blender-4.2.19-windows-x64\` altındadır (depoya girmez).
