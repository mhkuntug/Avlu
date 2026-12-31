# Avlu — Yeni Model Paketleri: Envanter, Hazırlık ve Oyun Entegrasyon Planı

**Tarih:** 31 Aralık 2026  
**Kapsam:** `C:\Users\MHKun\Avlu ham\model\yeni modeller` altına indirilen 12 yeni varlık paketinin (~880 model) envanteri, lisans durumu, Avlu hazırlık hattına uyarlanması ve oyun içi entegrasyon planı.  
**Hazırlayan:** OpenCode (varlık hazırlama) — **oyun kodu/katalog entegrasyonu AI Studio'ya aittir.**  
**Durum:** Envanter + lisans taraması tamam; **Faz 1 (yiyecek & mutfak, 303 CC0 model) hazırlandı ve doğrulandı** (`model_sources/prepared_packs_2026_12/`). Faz 2–4 hazırlığı, 5 `unverified` paketin lisans teyidi ve AI Studio entegrasyonu bekliyor. `model_sources/` APK'ya girmez.

İlgili belgeler: [AVLU_PROGRESS.md](../AVLU_PROGRESS.md) §39 · [AVLU_GORSEL_GELISTIRME_README.md](../AVLU_GORSEL_GELISTIRME_README.md) §15 · [AVLU_ASSETS.md](../AVLU_ASSETS.md) §11 · G5–G7 veri sözleşmesi örneği: [AVLU-G5-G7-MODELLER.md](AVLU-G5-G7-MODELLER.md)

---

## 1. Kaynak envanteri ve lisans durumu

| Paket | İçerik | Model | Kaynak formatı | Üçgen (min/med/max) | Doku | Lisans |
|---|---|---:|---|---|---|---|
| `farm_buildings` | Barn, BigBarn, SmallBarn, OpenBarn, ChickenCoop, Silo, Silo_House, Windmill, TowerWindmill, WaterTower, Well, Fence, Fence2 | 13 | `.blend` + `.fbx` | TBD (Blender) | düz renk beklenir | **CC0 1.0 ✓** (`License.txt`) |
| `furniture` | Bed, BedKing, BookCase ×3, Chair ×3, Closet ×2, CoffeeTable ×2, Lamp ×2, Plant, Sofa ×3, Stool, Table, Vase ×2 | 23 | `.blend` + `.fbx` | TBD | düz renk beklenir | **`unverified`** (arşivde lisans yok) |
| `medieval_village` | Binalar 10 (House ×4, Inn, Mill, Blacksmith, Bell_Tower, Sawmill, Stable) + props 34 (Barrel, Bench, Bonfire ×2, Cart, Cauldron, Crate, Fence, Gazebo, MarketStand ×2, Well, Window ×4...) | 44 | `.blend` + `.fbx` + `.obj` | TBD | düz renk beklenir | **CC0 1.0 ✓** |
| `ultimate_food` | 103 yemek/içecek: ham/pişmiş/yanmış varyantlar (Bacon, BurgerPatty, Egg), meyveler, fast food, mutfak kapları (CookingPot ×4, FryingPan, Fork, Knife, Chopsticks) | 103 | `.blend` + `.fbx` | TBD | düz renk beklenir | **CC0 1.0 ✓** |
| `ultimate_furniture` | BedDouble, BedTwin, Bookcase ×2, Chair, Closet ×2, Desk, Door ×3, NightStand, OfficeChair, Sofa ×4, Stool, Table ×2 | 20 | `.blend` + `.fbx` | TBD | düz renk beklenir | **CC0 1.0 ✓** |
| `ultimate_house_interior` | 123 iç mekân: Bathroom ×11 (**Bathtub**, Shower ×2, Sink, Toilet ×2, WashingMachine), Kitchen ×10 (**Fridge**, **Oven** ×2, **Sink**, dolaplar), Couch ×8, Light ×20, Door ×10, Bookshelf, Shelf ×6, Houseplant ×8, Carpet ×3, Table ×3, Trashcan ×5,Plate ×3, Fork/Knife/Spoon | 123 | `.blend` + `.fbx` | TBD | düz renk beklenir | **CC0 1.0 ✓** |
| `fantasy_props_megakit` | 94 prop: Anvil, Axe, Barrel, Banner ×4, Bed ×2, Bench, Book ×N, Bucket ×2, Cabinet, Candle ×4, Cauldron, Chest, Coin, Coin_Pile ×2, Crate ×2, **FarmCrate** (Apple/Carrot/Empty), Key ×2, Lantern, Mug, Pickaxe, Potion ×3, Rope ×3, Scroll... | 94 | `.gltf`+`.bin` (FBX/OBJ de var) | TBD | 43 PNG (Normals klasörü atılacak) | **CC0 1.0 ✓** (`License_Standard.txt`; Quaternius "Standard" bedava sürüm) |
| `kenney_food_kit` | 200 yemek: elma, avokado, pizza, pasta, kek, sebze/meyve yarım kesitleri, mutfak araçları | 200 | `.glb` (+ FBX/OBJ) | 12 / 124 / 1.376 | **harici `Textures/colormap.png`** (512×512) → gömülecek | **CC0 1.0 ✓** (Kenney Food Kit 2.0) |
| `cooking_assets` | 130 mutfak aracı (Beer Mug, Big Spoon, Blender, Boning Knife, Grater, Strainer...) | 130 (22'si sonekli kopya) | `.glb` | 52 / 412 / **23.786** | 130/130 gömülü | **`unverified`** (Sketchfab toplu indirme, lisans yok) |
| `outdoor_decorations` | 52 dış dekor (Bamboo, Bench, Bird House, Bonsai, Flower Bed/Pot, Tree...) | 52 (23'ü sonekli) | `.glb` | 28 / 450 / 7.612 | yok (düz renk) | **`unverified`** |
| `survival_kit` | 43 kamp/araç (Barrel, Bedroll, Campfire, Workbench, Structure...) | 43 (4'ü sonekli) | `.glb` | 36 / 200 / 641 | yok (düz renk) | **`unverified`** |
| `survival_pack` | 32 araç (Axe, Backpack, Battery, Bear Trap, Gas Can, Raft...) | 32 (3'ü sonekli) | `.glb` | 28 / 428 / 1.748 | yok (düz renk) | **`unverified`** |

**Özet:** 12 kaynak, ~880 model dosyası. **597 model CC0 doğrulamalı** ve hemen işlenebilir; **280 model lisans teyidi bekler** (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32). Sketchfab tarzı rastgele sonekli kopyalar (ad sonunda `-abcdefgh` benzeri blok) içerik-hash ile ayıklanacaktır; Kenney adlarındaki tireler gerçek ad parçasıdır.

> **Önemli:** `kenney_food_kit` GLB'leri dokuURI'sı **harici** dosyaya işaret eder (`uri: "Textures/colormap.png"`). Bu GLB'ler olduğu gibi APK'ya konamaz; hazırlık hattı 512×512 colormap'i her modelin içine gömmek zorundadır (G5–G7 packer'daki gömme deseni aynen kullanılabilir).

## 2. Oyun sistemlerine eşleme (hangi paket nereye hizmet eder)

| Oyun sistemi / kataloğu | Paketler | Somut fırsatlar |
|---|---|---|
| **Yemek–tarif–pişirme döngüsü** (mevcut tarifler, `FarmLifeCatalog`, ocak pişirme akışı) | `ultimate_food`, `kenney_food_kit`, (`cooking_assets`) | Ham/pişmiş/yanmış varyantlar (Bacon, BurgerPatty, Egg) mevcut pişirme durumlarına birebir eşlenir; tarif çıktılarının tabak/tencere üstünde 3D gösterimi; buzdolabı/dolap içi yemek dolgusu |
| **Mutfak (M5 modüler tezgah/cihazlar)** | `ultimate_house_interior` (Kitchen_*), `ultimate_food` (kaplar) | `Kitchen_Oven`, `Kitchen_Fridge`, `Kitchen_Sink` GLB'leriyle prosedürel cihazların görsel yükseltmesi (yerleşim token sistemi korunur); tezgah üstü tencere/pan modelleri |
| **Banyo** (yeni eklenen küvet/soyunma akışı) | `ultimate_house_interior` (Bathroom_*) | `Bathroom_Bathtub` ile prosedürel küvetin değiştirilmesi; lavabo, ayna, tuvalet kağıdı gibi destekleyici dekorlar |
| **Mobilya & iç mekân (G8)** | `ultimate_furniture`, `ultimate_house_interior`, (`furniture`) | Yatak odası/salon döşemesi (kanepe, kitaplık, gece lambası, halı), kitaplıkta kitap dolgusu (`BookCaseBooks` varyantları), `ModelCustomizationCatalog` renk/ölçek özelleştirmesi, oturulabilir koltuklar (mevcut `sit` sistemi) |
| **Çiftlik yapıları** (dış sahne) | `farm_buildings` | Barn/ChickenCoop hayvan barınakları (ahır/tavuk sisteminin görsel kabuğu), Silo, Windmill/WaterTower/Well dekor; Fence modelleri mevcut çit sistemiyle karşılaştırılır (çakışırsa yalnız dekor çitleri) |
| **Dış dekor kataloğu** (`GardenCatalog`, `Düzenle -> Ekle`) | `outdoor_decorations`, `medieval_village/props`, `fantasy_props_megakit` (seçki), (`survival_kit`, `survival_pack`) | Bank, kuş yuvası, saksılar, fenerler, kuyu, fıçı/sandık, mumlar, FarmCrate (elma/havuç kaseleri) — cottagecore stiline uyan seçki |
| **Köy/sahne genişletme (ileri aşama)** | `medieval_village/buildings`, `farm_buildings` | Görüş mesafesinde arka plan köyü (oyunlaştırma kararı kullanıcıya ait) |

Stil notu: `medieval_village` ve `fantasy_props_megakit` "fantasy/ortaçağ" temalıdır. **Kullanıcı kararı (31.12.2026):** ortaçağ/fantasy parçalar Faz 4 dekor seçkisine dahil edilecek (tamamı değil, seçkiyle).

## 3. Hazırlık hattı (OpenCode tarafı) — teknik sözleşme

G5–G7 hattının (`tools/g5g7/`) deseni aynen korunur; yeni araçlar `tools/newpacks/` altındadır (`extract_packs.ps1`, `inspect_glb_packs.py`, `probe_blend.py`, `blender_export_static.py`, `resize_textures.ps1`, `prepare_packs.py`, `verify_packs.py`, `run_packs.ps1`).

**Kaynak formatına göre akış:**

1. **GLB → GLB** (`cooking_assets`, `kenney_food_kit`, `outdoor_decorations`, `survival_*`): saf Python GLB yeniden paketleme — materyal kuralları, doku gömme/indirgeme, nitelik temizliği, ölçek/grounding, bütçe ölçümü. Kenney'de colormap gömme zorunlu (bkz. §1 uyarısı).
2. **.blend → GLB** (`farm_buildings`, `furniture`, `medieval_village`, `ultimate_*`): Blender 4.19/4.2 headless export (`blender_export_farm.py` deseni: factory startup, NLA gereksiz — statik; object-level dönüşümler uygulanır, düğüm kimlik bırakılır).
3. **.gltf + .bin → GLB** (`fantasy_props_megakit`): harici buffer/görselleri tek GLB'ye gömme + kurallar.
4. `.fbx` ve `.obj` kopyaları kullanılmaz (yedek format).

**Ortak kurallar (G4/G5–G7 geleneği):**

- Materyaller: `alphaMode OPAQUE` (açıkça), `metallicFactor 0`, `doubleSided true`; yalnız baseColor. Düz renkler kaynak lineer → **sRGB `baseColorFactor`**; dokulular `baseColorFactor [1,1,1,1]` + gömülü **JPEG q85**, en uzun kenar **≤ 512 px**. Normal/ORM/yardımcı haritalar ve `Textures/Normals-*` klasörleri atılır.
- Nitelikler: `POSITION`, `NORMAL`, gerekirse `TEXCOORD_0`. Vertex color (`COLOR_0`) varsa materyal düz rengine çevrilir (Quaternius farm geleneği).
- Ölçek/grounding: metre cinsinden gerçek boy; `BOTTOM_CENTER` pivotu için zemin teması (rest bounds minY ≈ 0); `Farm3DGltfManifest.inspectPreparedAsset` kuralları (EMPTY_MESH, UNGROUNDED_PIVOT, DEGENERATE_BOUNDS temiz).
- Bütçe (öneri; AI Studio netleştirir): dekor/mobilya/yemek **≤ 12.000 üçgen**, **≤ 512 px doku**, **≤ 6 MiB CPU** (CHARACTER/ANIMAL ile aynı). Yapılar (Barn vb.) için tek tek ayrı eşik önerilebilir. Decimation yalnız eşiği aşan modellere (ör. `Mesh Strainer` 23.786 üçgen).
- Adlandırma: `snake_case` id; paketler arası ad çakışmasında (`Bed`, `Chair`, `Sofa`, `Table`...) çakışan tarafa paket ön eki (ör. `uf_chair`). Sketchfab sonekli kopyalar SHA-256 ile karşılaştırılır: özdeşse atılır, farklıysa `_2`, `_3` ile korunur.
- Çıktı: `model_sources/prepared_packs_2026_12/` altında kategori klasörleri — `food/`, `kitchen/`, `furniture/`, `bathroom/`, `interior/`, `buildings/`, `decor/`, `props/` — ve `manifest.json` + `VERIFY_REPORT.txt` + kısa `README.md` (G5–G7 deseni). Her kayıtta kaynak paket/model/lisans/bütçe/üçgen/doku alanları.
- Rig: bu paketlerin tamamı statiktir; skin/joint kontrolleri yalnız "skin yok" biçiminde. Animasyonlu GLB (UA gibi) yoktur.

**APK boyutu uyarısı:** 880 modelin tamamı ~90–150 MiB tutar; hepsi APK'ya girmez. Her fazda AI Studio seçim yapar; `avlu_models/` toplamı G13 kalite profili ve 48 MiB CPU LRU bütçesiyle birlikte izlenir. `model_sources/prepared_packs_2026_12/` her zaman tam katalog olarak kalır.

## 4. Faz planı

### Faz 1 — Yiyecek ve mutfak (en yüksek oyun değeri; ~303 CC0 model)

- **Kaynaklar:** `ultimate_food` (103), `kenney_food_kit` (200). `cooking_assets` (130) lisans teyidi sonrası eklenir.
- **Hazırlık (OpenCode) — TAMAMLANDI (31.12.2026):** Blend→GLB + Kenney gömmesi; ham/pişmiş/yanmış varyant koruma; `food/` + `kitchen/` klasörleri. Çıktı `model_sources/prepared_packs_2026_12/` (303 GLB, 6.349.044 B; `food/` 236, `kitchen/` 67; 200 gömülü 512² JPEG q85 `colormap`; `manifest.json` + `VERIFY_REPORT.txt` `ERRORS: 0`), hat `tools/newpacks/run_packs.ps1 -Phase faz1`. Ayrıntı: §8.
- **AI Studio:** (1) tarif ↔ yemek modeli eşlemesi (`raw`/`cooked`/`burned` durumları ocak pişirme akışına), (2) tabak/tencere üstü 3D yemek gösterimi, (3) `Kitchen_Fridge`/dolap içi yemek yerleşimi (dekoratif), (4) katalog kayıtları + bütçe/pivot `validate()` testleri, (5) emülatör görsel kontrol listesi.

### Faz 2 — Mobilya ve iç mekân (G8; ~143 CC0 model)

- **Kaynaklar:** `ultimate_furniture` (20), `ultimate_house_interior` (123). `furniture` (23) lisans teyidi sonrası.
- **Hazırlık (OpenCode):** Blend→GLB; `furniture/`, `bathroom/`, `interior/` klasörleri; `Bathroom_Bathtub` öncelikli.
- **AI Studio:** (1) `Bathroom_Bathtub`'ın mevcut küvet/soyunma akışındaki prosedürel modele alternatifi, (2) mutfak cihaz GLB'lerinin M5 tezgah token sistemiyle görsel eşleşmesi (yerleşim mantığı korunur), (3) mobilya katalog kayıtları + çarpışma + oturma noktaları (kanepe/sandalye) + `UNIFORM_ONLY` renk tint kuralları, (4) kitaplık/raf kitap dolguları, (5) testler + görsel kontrol.

### Faz 3 — Çiftlik yapıları (13 CC0 model)

- **Kaynaklar:** `farm_buildings`.
- **Hazırlık (OpenCode):** Blend→GLB; metre ölçek (barn ~6–10 m beklenir); `buildings/` klasörü; büyük modeller için bütçe/LOD notu.
- **AI Studio:** (1) dekor kataloğuna "çiftlik yapıları" grubu (Barn/SmallBarn/ChickenCoop/Silo/Windmill/Well), (2) mevcut çit sistemiyle `Fence` modellerinin karşılaştırması (çakışma varsa yalnız sahne dekoru olarak), (3) çarpışma/gölge/yerleştirme kuralları, (4) hayvan barınaklarıyla işlevsel bağlantı (opsiyonel, ayrı karar), (5) testler + görsel kontrol.

### Faz 4 — Dekor ve props seçkisi (~290 model aday; seçki yapılacak)

- **Kaynaklar:** `fantasy_props_megakit` (94), `medieval_village` (44), `outdoor_decorations` (52), `survival_kit` (43), `survival_pack` (32).
- **Stil onayı alındı (31.12.2026):** ortaçağ/fantasy parçalar (`medieval_village`, `fantasy_props_megakit`) seçkiye **dahil edilecek**. Kalan ön koşul: `unverified` paketlerin (`outdoor_decorations`, `survival_kit`, `survival_pack`) lisans teyidi — kullanıcı lisans metinlerini bulup yükleyecek.
- **Hazırlık (OpenCode):** onaylanan seçki kadar GLB; `decor/` + `props/` klasörleri.
- **AI Studio:** dekor kataloğu genişletme, çarpışma, gölge, seçim halkası; `GardenCatalog` gruplaması.

## 5. AI Studio görev listesi (özet)

1. Her fazda: `Farm3DModelCatalog` + ilgili kataloglara (`GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`) kayıt; `validate()` + `inspectPreparedAsset` bütçe/pivot denetimi; prosedürel fallback'ler korunur.
2. Yemek sunumu özelliği (Faz 1): pişirme durumu modelleri + tabak yerleşimi.
3. Banyo/mutfak cihaz görsel yükseltmeleri (Faz 2; prosedürel mantık korunarak).
4. Mobilya etkileşimleri: oturma, çarpışma, özelleştirme tint'leri (Faz 2).
5. Yapı/dekor yerleştirme + çit çakışma denetimi (Faz 3–4).
6. Testler: her faz için Robolectric katalog testleri; `avlu_models/` toplam boyut ve CPU LRU bütçesi izleme; emülatör/cihaz görsel kabul listesi.
7. APK'ya yalnız **CC0 doğrulanmış** paketlerden GLB alınır; `unverified` paketler `model_sources/`ta bekler.

## 6. Açık kararlar / engeller

| Konu | Sahip | Not |
|---|---|---|
| 5 paketin lisans teyidi (`furniture`, `cooking_assets`, `outdoor_decorations`, `survival_kit`, `survival_pack`) | Kullanıcı | **Kullanıcı lisans metinlerini bulup yükleyecek** (31.12.2026 kararı); teyit öncesi APK'ya model girmez |
| Faz 4 stil seçkisi (fantasy/ortaçağ uyumu) | Kullanıcı | **Onaylandı (31.12.2026):** ortaçağ/fantasy parçalar seçkiye dahil edilecek; yalnız lisans teyidi bekleniyor |
| Faz 1 entegrasyonu (303 GLB hazır) | AI Studio | `model_sources/prepared_packs_2026_12/` (`food/` 236, `kitchen/` 67) katalog kayıtları + testler + emülatör görsel kontrolü |
| Prop/yapı bütçe eşikleri (yapılar için >12k üçgen?) | AI Studio | Öneri: dekor/mobilya 12k/512px/6MiB; yapılar ayrı |
| Faz sırası onayı | Kullanıcı | Öneri: 1 (yemek) → 2 (mobilya) → 3 (yapılar) → 4 (dekor) |

## 7. Yeniden üretim

- Açma + envanter: `tools/newpacks/extract_packs.ps1 -SourceRoot "C:\Users\MHKun\Avlu ham\model\yeni modeller" -Workspace %TEMP%\opencode\newpacks` ardından `inspect_glb_packs.py --extract ... --out inventory.json`.
- Hazırlık hattı: `tools/newpacks/run_packs.ps1 -Phase faz1` (`-SkipExport` mevcut Blender çıktılarını kullanır; `-SourceRoot` verilirse önce `extract_packs.ps1` çalışır). Sıra: `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → `%TEMP%\opencode\newpacks\work\blender\ultimate_food\*.glb`) → `prepare_packs.py` → `verify_packs.py` (`VERIFY_REPORT.txt`; hata varsa çıkış kodu 1).
- Blender 4.2.19 + gömülü Python: `%TEMP%\opencode\g4prep\tools\blender-4.2.19-windows-x64\` (depoya girmez).
- Ham arşivler `Avlu ham\model\yeni modeller` altında kalır; depoya yalnız lisans metinleri (CC0'lar), unverified README'leri ve hazır GLB katalogları girer.

## 8. Faz 1 sonucu — yiyecek & mutfak hazırlığı (31.12.2026)

- **Çıktı:** `model_sources/prepared_packs_2026_12/` — **303 GLB / 6.349.044 B (6,05 MiB)**, `food/` **236**, `kitchen/` **67**; `manifest.json` (303 kayıt + `renamedIds`), `VERIFY_REPORT.txt` (**`ERRORS: 0`**), `README.md`, `licenses/` (2 CC0 1.0 metni). `model_sources/` APK'ya girmez; oyun kodu/kataloglar değiştirilmedi.
- **Kaynak dağılımı:** `ultimate_food` 103 (43.795 üçgen, 2.491.880 B, tamamen düz renk) + `kenney_food_kit` 200 (34.545 üçgen, 3.857.164 B, 200/200 dokulu). Toplam 78.340 üçgen, 140.305 köşe.
- **Ölçek/pivot:** `ultimate_food` kaynak 10× desimetre → ×0.1 (`scaleApplied = 0.1`; elma 0,085 m, pizza 0,337 m); `kenney_food_kit` metre ölçeği korunur (`scaleApplied = 1.0`; elma 0,191 m). Tüm modeller `BOTTOM_CENTER` (X/Z merkez, `minY = 0`); yükseklikler 0,002–0,882 m (en ince dimler 2–5 mm: `bacon_*`, `cheese_singles`, `fork`, `knife` — `DEGENERATE_BOUNDS` kuralı yalnız üç boyut da <5 mm iken tetiklenir).
- **Ad çakışmaları (26):** İki pakette de bulunan 26 ad her iki tarafta paket ön ekiyle ayrıştırıldı (`uf_` = ultimate_food, `kf_` = kenney_food_kit); çakışmayanlar ön eksiz. Liste `manifest.json` → `renamedIds.collisions`.
- **Sınıflandırma:** `kitchen/` 67 (UF 10: `chopsticks`, `cooking_pot`, `cooking_pot2`, `fork`, `uf_frying_pan`, `knife`, `uf_plate`, `plate2`, `plate_square`, `spoon`; Kenney 57: boş sofra eşyaları, pişirme kapları/araçları, kesme tahtaları, saklama/ambalaj/servis). Ürün olan şişe/kavanozlar (`Bottle1`, `Bottle2`, `Jar_Large`, ketçap/mayo/hardal, soya sosu) `food/` içindedir; `CookingPot_Soup`/`CookingPot2_Soup` yemektir. Kural + açık override listeleri `prepare_packs.py` başında; `verify_packs.py` beklenen sayıları (236/67) ve 26 çakışma ön ekini kilitler.
- **Materyaller:** Tümü `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor; 229 düz + 200 dokulu materyal. Düz renkler kaynak lineer → sRGB `baseColorFactor` (manifestte `baseColorLinear` + `baseColorSrgb`; kaynak roughness korunur: Quaternius 0.5). Kenney `colormap.png` her modele **512×512 JPEG q85** (7.334 B, sha256 `c743b1b8c8ed…`) olarak gömüldü; örnekleyici nearest (9728/9984) korunur; kimlik `KHR_texture_transform` atıldı. Kenney cam kapakları (`frying_pan_lid`, `pot_stew_lid`; kaynak `BLEND`, `metallicFactor 0.5`) sözleşme gereği opak düz renge çevrildi (alfa 1, metalik 0, emissive atıldı).
- **Nitelikler/düğümler:** Yalnız `POSITION` + `NORMAL` (+ dokulu primitive'lerde `TEXCOORD_0`); `TANGENT`, `COLOR_0`, fazla UV'ler atıldı. Düğüm dönüşümleri geometriye gömüldü; Kenney'nin çok köklü (7 dosya) ve çocuk düğümlü (29 dosya) sahneleri tek kök düğüm + tek mesh'in primitive'lerine birleştirildi (model başına 1–12 primitive, en fazla 6 materyal); negatif determinantlı dönüşüm veya sıfır normalli köşe çıkmadı (sarım/normal düzeltmesi gerekmedi).
- **Bütçe:** 303/303 uyumlu (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini `üçgen×3×72 + Σ w×h×4`). En çok üçgen `food/ice_cream_4.glb` 1.498; en büyük GLB `food/burger_large.glb` 88.256 B; en yüksek CPU tahmini `food/watermelon.glb` 1.345.792 B (dokulu modellerin 1 MiB'ı gömülü 512² dokudan gelir). Decimation gerekmedi (`decimatedModels = 0`).
- **Doğrulama (çalıştırılan):** `run_packs.ps1 -Phase faz1 -SkipExport` → `AVLU_NP_DONE models=303 bytes=6349044 tris=78340 collisions=26`; `verify_packs.py` → **303/303 GLB doğrulandı, `ERRORS: 0`** (yapı/erişimci/indeks/normal/sınır/pivot/bütçe/manifest tutarlılığı + 303/303 kaynak çapraz kontrolü: `ultimate_food` Blender work GLB'si üzerinden üçgen/köşe/primitive/malzeme rengi ×0.1 sınırlar, `kenney_food_kit` kaynak GLB'si üzerinden aynı alanlar; 26 çakışma ön eki, 236/67 dağılımı, 2 lisans metni). Blender export: 103 dosya, 43.795 üçgen, 6,5 s. **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).
- **Sonraki adım:** AI Studio Faz 1 entegrasyonu; OpenCode tarafında Faz 2 (`ultimate_furniture` 20 + `ultimate_house_interior` 123 → `furniture/`, `bathroom/`, `interior/`). `cooking_assets` (130) lisans teyidi gelene kadar kapsam dışı.
