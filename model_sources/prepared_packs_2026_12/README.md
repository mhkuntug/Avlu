# Yeni model paketleri — Faz 1 + Faz 2 hazır kaynakları

Bu klasör **12 kaynaktan** üretilmiş **876 GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu, `RAW_FILES.md` ham dosya listesini ve `licenses/` altındaki **7 CC0** lisans metnini içerir. `model_sources/` APK'ya girmez. **Kullanıcı kararı (31.12.2026):** lisans metni bekleyen 5 paketin **280 modeli oyun + APK'ya dahil edildi** (`app/src/main/assets/avlu_models/`, tek doğruluk kaynağı `PendingPackCatalog.kt` + `PendingPackModelSpecs.kt`, `AVLU_PROGRESS.md` §43) — lisans durumu yine de **`unverified`** olarak işaretli kalır (`RAW_FILES.md` + `manifest.json` → `pendingLicenses`). Güncel APK envanteri (01.01.2027, `c99d14d` sonrası doğrulama): **498 kök statik GLB** (76 önceki + 142 CC0 iç mekân + 280 bekleyen) + 70 aktör GLB = **568 GLB**. Kalan 454 CC0 modelin (`food/` 236, `kitchen/` 67, `buildings/` 23, `props/` 128) katalog entegrasyonu AI Studio'ya aittir.

Lisans metni bekleyen **5 paket** kapsam içindedir: `cooking_assets`, `furniture`, `outdoor_decorations`, `survival_kit`, `survival_pack` (ham dosya listesi `RAW_FILES.md` + `manifest.json` → `pendingLicenses`). 280 modeli kullanıcı kararıyla (31.12.2026) oyuna/APK'ya alındı; lisans metinleri kullanıcı tarafından sağlanana kadar kayıtlar `unverified` bayrağını korur.

## Kategoriler

| Klasör | Model | İçerik |
|---|---:|---|
| `food/` | 236 | Yenilebilir/içilebilir ürünler, hazır yemekler, servis çanakları, baharat/kavanoz ürünleri (Faz 1) |
| `kitchen/` | 197 | Mutfak aletleri, pişirme kapları, boş sofra eşyaları, saklama kapları, ambalaj, mutfak cihazları (Faz 1) |
| `furniture/` | 43 | Ev mobilyası: yatak, sandalye, masa, koltuk, bookcase, komodin, ofis sandalyesi, tabure (Faz 2) |
| `bathroom/` | 11 | Banyo: küvet, duş, lavabo, tuvalet, çamaşır makinesi, ayna, havlu (Faz 2) |
| `interior/` | 111 | Ev iç mekânı: kapı, kolon, perde, halı, bitki, aydınlatma, mutfak cihazı, yerinde sabit mobilya (Faz 2) |
| `buildings/` | 23 | Bina: çiftlik yapısı, silo, değirmen, ahır, han, çan kulesi, ahşap ev (Faz 2) |
| `decor/` | 52 | Dış mekân dekoru: ağaç, çiçek, taş, bank, çeşme, kümes, sansar, Bambu (Faz 2) |
| `props/` | 203 | Genel statik prop: fantezi/ortaçağ prop kiti, hayatta kalma kitleri, küçük eşyalar (Faz 2) |

## Paket dağılımı

| Paket | Model | Lisans | Üçgen | GLB bayt | Dokulu model |
|---|---:|---|---:|---:|---:|
| `cooking_assets` | 130 | `unverified` (lisans metni bekliyor) | 121.637 | 4.592.764 | 130 |
| `fantasy_props_megakit` | 94 | CC0-1.0 | 121.603 | 11.907.708 | 94 |
| `farm_buildings` | 13 | CC0-1.0 | 31.508 | 1.405.236 | 0 |
| `furniture` | 23 | `unverified` (lisans metni bekliyor) | 10.784 | 563.436 | 0 |
| `kenney_food_kit` | 200 | CC0-1.0 | 34.545 | 3.857.164 | 200 |
| `medieval_village` | 44 | CC0-1.0 | 89.006 | 3.512.312 | 0 |
| `outdoor_decorations` | 52 | `unverified` (lisans metni bekliyor) | 47.320 | 2.746.444 | 0 |
| `survival_kit` | 43 | `unverified` (lisans metni bekliyor) | 9.054 | 488.160 | 0 |
| `survival_pack` | 32 | `unverified` (lisans metni bekliyor) | 14.745 | 867.572 | 0 |
| `ultimate_food` | 103 | CC0-1.0 | 43.795 | 2.491.880 | 0 |
| `ultimate_furniture` | 20 | CC0-1.0 | 56.594 | 2.791.832 | 0 |
| `ultimate_house_interior` | 122 | CC0-1.0 | 55.914 | 1.800.016 | 0 |

- **Toplam:** 876 GLB, 37.024.524 bayt (35,31 MiB); 636.505 üçgen, 843.270 köşe.
- **Dokular:** 424 modelde 482 gömülü doku (7 benzersiz): `colormap` JPG 512×512 (1 benzersiz, 200 modelde, 7334 bayt); `cook_ramp` PNG 256×1 (1 benzersiz, 130 modelde, 755 bayt); `fpm_cloth` JPG 512×512 (1 benzersiz, 10 modelde, 36371 bayt); `fpm_furniture` JPG 512×512 (1 benzersiz, 41 modelde, 39922 bayt); `fpm_metal` JPG 512×512 (1 benzersiz, 60 modelde, 32739 bayt); `fpm_page` JPG 512×512 (1 benzersiz, 2 modelde, 23134 bayt); `fpm_props` JPG 512×512 (1 benzersiz, 39 modelde, 48705 bayt).
  - `cook_ramp` (Faz 1 `cooking_assets`): 256×1 PNG, tüm kaynak GLB'lerde aynı, paylaşılan. `fpm_*` (Faz 2 `fantasy_props_megakit`): 5 paylaşılan trim dokusu (Metal/Furniture/Props/Cloth/Page BaseColor), 2048/4096 px kaynak → 512×512 JPEG q85; normal/ORM haritaları atıldı.

## Ad çakışmaları

- **Faz 1 (37 çakışma):** 303 modelli teslimdeki 26 eski çakışma (`uf_`/`kf_` her iki pakete önekli) + `cooking_assets` ile gelen 11 yeni çakışma (mevcut id korunur, yalnız `ca_` tarafı önekli).
- **Faz 2 (32 çakışma):** faz1'i yayımlanmış 37 id değişmez; çakışan her faz2 tarafı (paketler arası **24 yeni-vs-yeni** veya faz1'e karşı **11 yeni-vs-mevcut**) kendi paket önekini alır (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`). Tam liste `manifest.json` → `renamedIds.phase2.mapping`.

## Ölçek

- `ultimate_house_interior` ×0.5 (kapı 2.10 m, yatak 1.98 m, buzdolabı 1.66 m); `ultimate_furniture` karma: büyük ×0.5 (yatak 2.13 m, koltuk 2.12 m), küçük ×1.0 (sandalye 1.07 m, masa 0.82 m); `furniture` ×1.0 (sandalye 0.99 m, lamba 1.04 m); `farm_buildings` ×1.0 (yel değirmeni 11.20 m); `medieval_village` bina ×1.0 (çan kulesi 4.76 m) / prop ×3.0 (küçük ölçek → metre, kümbet 4.05 m, kuyu 3.75 m); `fantasy_props_megakit` ×1.0 (afiş 2.39 m, örs 0.56 m, sikke 0.07 m); `outdoor_decorations` ×1.0 (ağaç 14.64 m); `survival_kit` ×3.0 (varil 1.02 m); `survival_pack` ×0.15 (çadır 3.73 m, balta 0.49 m). Faz 1: `ultimate_food` ×0.1, `cooking_assets` ×0.05, `kenney_food_kit` ×1.0. `scaleApplied` her kayıtta; hedef boy normalizasyonu yok (`targetHeightMeters = null`).
- **Pivot:** tüm modeller `BOTTOM_CENTER` — geometri X/Z sınır merkezine, zemin `minY = 0`.

## Materyal ve optimizasyon kuralları

- `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor. Düz renkler kaynak lineer değerden sRGB `baseColorFactor`'a çevrilir (Avlu shader geleneği).
- `fantasy_props_megakit`: `COLOR_0` köşe renkleri float32 VEC4 olarak korunur (vertex-tinted trim materyalleri Avlu shader'da `vColor × texel` çarpılır); her materyal kendi 512×512 trim dokusunu taşır (bir modelde çoklu doku desteklidir).
- Nitelikler: `POSITION`, `NORMAL`, dokulu primitive'lerde `TEXCOORD_0`, yalnız fantasy'de `COLOR_0`. `TANGENT`, `TEXCOORD_1+`, normal/ORM, skin/animasyon ve KHR eklentileri atıldı (`Chest_Wood` bind pozu ile statikleşti).
- Düğüm dönüşümleri geometriye gömüldü; sahne tek kimlik kök düğüm + tek mesh.

## Bütçe

- PROP bütçesi: **≤ 12000 üçgen**, **≤ 512 px doku**, **≤ 6 MiB CPU**; 876/876 model uyumlu (`budget.fits = true`).
- En büyük GLB: `furniture/bookcase_books.glb` (534.620); en çok üçgen: `kitchen/mesh_strainer.glb` (11800); en yüksek CPU: `props/chandelier.glb` (4.372.608).
- Decimation uygulanmadı (`decimatedModels = 2`); Faz 1'in 2 `cooking_assets` modeli hariç tüm faz2 kaynakları 12.000 üçgen eşiğinin altında.

## Dosyalar

- `manifest.json` — 876 model kaydı + `renamedIds.phase1/phase2`, `pendingLicenses` (rawFilesByCategory), `sharedTextures`, `excluded`, `totals`.
- `VERIFY_REPORT.txt` — `tools/newpacks/verify_packs.py` özeti (yapısal + kaynak çapraz kontrol).
- `RAW_FILES.md` — lisansı net olmayan 5 paketin ham dosya listesi (kategoriye göre).
- `licenses/` — 7 CC0 1.0 metni (fantasy_props_megakit_License.txt, farm_buildings_License.txt, kenney_food_kit_License.txt, medieval_village_License.txt, ultimate_food_License.txt, ultimate_furniture_License.txt, ultimate_house_interior_License.txt).

## Lisans metni bekleyen paketler (kapsam dışı değil)

| Paket | Model | Durum |
|---|---:|---|
| `cooking_assets` | 130 | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi (`avlu_models/`, `PendingPackCatalog`) |
| `furniture` | 23 | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi (paketin `coffee_table` id'si oyun prop'uyla çakıştığı için yalnız `fur_coffee_table` spec takma adıyla kayıtlı, oyun kataloğunda değil) |
| `outdoor_decorations` | 52 | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi (`avlu_models/`, `PendingPackCatalog`) |
| `survival_kit` | 43 | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi (`avlu_models/`, `PendingPackCatalog`) |
| `survival_pack` | 32 | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi (`avlu_models/`, `PendingPackCatalog`) |

## Yeniden üretim

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/newpacks/run_packs.ps1 -Phase faz2
```

Ara adımlar: `extract_packs.ps1` → `blender_export_static.py` (6 blend paketi → çalışma GLB'leri; boş sahne `Drawer_4` atlanır) → `prepare_packs.py --phase faz2` (faz1 manifest'i ile birleştirir) → `verify_packs.py`. Blender + gömülü Python depoya girmez.
