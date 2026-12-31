# Avlu — Yeni Model Paketleri: Envanter, Hazırlık ve Oyun Entegrasyon Planı

**Tarih:** 31 Aralık 2026  
**Kapsam:** `C:\Users\MHKun\Avlu ham\model\yeni modeller` altına indirilen 12 yeni varlık paketinin (~880 model) envanteri, lisans durumu, Avlu hazırlık hattına uyarlanması ve oyun içi entegrasyon planı.  
**Hazırlayan:** OpenCode (varlık hazırlama) — **oyun kodu/katalog entegrasyonu AI Studio'ya aittir.**  
**Durum:** Envanter + lisans taraması tamam; hazırlık (GLB üretimi) ve entegrasyon faza bölünmüş, onay bekliyor. `model_sources/` APK'ya girmez.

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
| **Dış dekor kataloğu** (`GardenCatalog`, `Düzenle -> Ekle`) | `outdoor_decorations`, `medieval_village/props`, `fantasy_props_megakit` (seçki), (`survival_kit`, `survival_pack`) | Bank, kuş yuvası, saksular, fenerler, kuyu, fıçı/sandık, mumlar, FarmCrate (elma/havuç kaseleri) — cottagecore stiline uyan seçki |
| **Köy/sahne genişletme (ileri aşama)** | `medieval_village/buildings`, `farm_buildings` | Görüş mesafesinde arka plan köyü (oyunlaştırma kararı kullanıcıya ait) |

Stil notu: `medieval_village` ve `fantasy_props_megakit` "fantasy/ortaçağ" temalıdır; Avlu'nun onaylı cottagecore paletine oturma derecesi **faz 4 seçkisinde kullanıcıyla değerlendirilir** (girişte her şey alınmaz).

## 3. Hazırlık hattı (OpenCode tarafı) — teknik sözleşme

G5–G7 hattının (`tools/g5g7/`) deseni aynen korunur; yeni araçlar `tools/newpacks/` altına yazılır (mevcut: `extract_packs.ps1`, `inspect_glb_packs.py`; eklenecek: `prepare_packs.py`, `verify_packs.py`, `run_packs.ps1`).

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
- **Hazırlık (OpenCode):** Blend→GLB + Kenney gömmesi; ham/pişmiş/yanmış varyant koruma; `food/` + `kitchen/` klasörleri.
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
| Prop/yapı bütçe eşikleri (yapılar için >12k üçgen?) | AI Studio | Öneri: dekor/mobilya 12k/512px/6MiB; yapılar ayrı |
| Faz sırası onayı | Kullanıcı | Öneri: 1 (yemek) → 2 (mobilya) → 3 (yapılar) → 4 (dekor) |

## 7. Yeniden üretim

- Açma + envanter: `tools/newpacks/extract_packs.ps1 -SourceRoot "C:\Users\MHKun\Avlu ham\model\yeni modeller" -Workspace %TEMP%\opencode\newpacks` ardındİndan `inspect_glb_packs.py --extract ... --out inventory.json`.
- Hazırlık hattı (yazılacak): `tools/newpacks/prepare_packs.py` + `verify_packs.py` + `run_packs.ps1` (G5–G7 `run_g5_g7.ps1` deseni).
- Blender 4.2.19 + gömülü Python: `%TEMP%\opencode\g4prep\tools\blender-4.2.19-windows-x64\` (depoya girmez).
- Ham arşivler `Avlu ham\model\yeni modeller` altında kalır; depoya yalnız lisans metinleri (CC0'lar) ve unverified README'leri girer.
