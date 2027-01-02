# Avlu — Yeni Model Paketleri: Envanter, Hazırlık ve Oyun Entegrasyon Planı

**Tarih:** 31 Aralık 2026  
**Kapsam:** `C:\Users\MHKun\Avlu ham\model\yeni modeller` altına indirilen 12 yeni varlık paketinin (~880 model) envanteri, lisans durumu, Avlu hazırlık hattına uyarlanması ve oyun içi entegrasyon planı.  
**Hazırlayan:** OpenCode (varlık hazırlama) — **oyun kodu/katalog entegrasyonu AI Studio'ya aittir.**  
**Durum:** Envanter + lisans taraması tamam; **Faz 1 (yiyecek & mutfak) hazırlandı ve doğrulandı: 433 GLB**; **Faz 2+3+4 (mobilya/iç mekân, çiftlik yapıları, dekor/props) tamamlandı: +443 GLB → toplam 876 GLB** (`model_sources/prepared_packs_2026_12/`; `VERIFY_REPORT.txt` `ERRORS: 0`). İkinci parti 40 doku `texture_sources/` altına eklendi (76 dosya). **Kullanıcı kararı (31.12.2026):** 5 `unverified` paket kapsam dışı bırakılmaz; hazırlığa dahil edilir, lisans metni bulunmayanlar ayrı **liste** olarak işaretlenir (`RAW_FILES.md` + `manifest.pendingLicenses`) ve **280 model oyun + APK'ya dahil edildi** (`app/src/main/assets/avlu_models/`, `PendingPackCatalog.kt`, `AVLU_PROGRESS.md` §43) — kayıtlar lisans metni sağlanana kadar `unverified` bayrağını korur. AI Studio ayrıca 142 CC0 mobilya/banyo/iç mekân modelini entegre etti (498 kök + 70 aktör = 568 GLB); kalan 454 CC0 model entegrasyon bekliyor. `model_sources/` APK'ya girmez.

İlgili belgeler: [AVLU_PROGRESS.md](../AVLU_PROGRESS.md) §39–§42 · [AVLU_GORSEL_GELISTIRME_README.md](../AVLU_GORSEL_GELISTIRME_README.md) §15 · [AVLU_ASSETS.md](../AVLU_ASSETS.md) §13–§14 · G5–G7 veri sözleşmesi örneği: [AVLU-G5-G7-MODELLER.md](AVLU-G5-G7-MODELLER.md)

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

**Özet:** 12 kaynak, ~880 model dosyası. **597 model CC0 doğrulamalı**; **280 modelin lisans metni bekleniyor** (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32). **Kullanıcı kararı (31.12.2026):** lisans metni bekleyen 5 paket kapsam dışı değildir — hazırlığa dahil edilir, lisans metni bulunmayanlar ayrı listede (`manifest.pendingLicenses` + README + `RAW_FILES.md`) tutulur; **280 model oyun + APK'ya dahil edildi** (`PendingPackCatalog.kt` + `PendingPackModelSpecs.kt`, `AVLU_PROGRESS.md` §43), kayıtlar lisans metni sağlanana kadar `unverified` bayrağını korur. Sketchfab tarzı rastgele sonekli kopyalar (ad sonunda `-abcdefgh` benzeri blok) içerik-hash ile karşılaştırılır: özdeş olan atılır, farklı olan `_2`, `_3` ile korunur (`cooking_assets` 22 kopya: hepsi farklı, 0 atıldı); Kenney adlarındaki tireler gerçek ad parçasıdır.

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

- Materyaller: `alphaMode OPAQUE` (açıkça), `metallicFactor 0`, `doubleSided true`; yalnız baseColor. Düz renkler kaynak lineer → **sRGB `baseColorFactor`**; dokulular `baseColorFactor [1,1,1,1]` + gömülü **JPEG q85**, en uzun kenar **≤ 512 px**. İstisna: `cooking_assets` 130 modelinin paylaştığı **256×1 PNG renk rampası** (`cook_ramp`, 755 B) JPEG'e çevrilmeden **PNG** olarak gömülür (JPEG renk rampasını bozar); `verify_packs.py` pack'e göre JPEG/PNG kabul eder. Normal/ORM/yardımcı haritalar ve `Textures/Normals-*` klasörleri atılır.
- Nitelikler: `POSITION`, `NORMAL`, gerekirse `TEXCOORD_0`. Vertex color (`COLOR_0`) varsa materyal düz rengine çevrilir (Quaternius farm geleneği).
- Ölçek/grounding: metre cinsinden gerçek boy; `BOTTOM_CENTER` pivotu için zemin teması (rest bounds minY ≈ 0); `Farm3DGltfManifest.inspectPreparedAsset` kuralları (EMPTY_MESH, UNGROUNDED_PIVOT, DEGENERATE_BOUNDS temiz).
- Bütçe (öneri; AI Studio netleştirir): dekor/mobilya/yemek **≤ 12.000 üçgen**, **≤ 512 px doku**, **≤ 6 MiB CPU** (CHARACTER/ANIMAL ile aynı). Yapılar (Barn vb.) için tek tek ayrı eşik önerilebilir. Decimation yalnız eşiği aşan modellere uygulanır: `tools/newpacks/blender_decimate.py` (Blender 4.2 `Decimate` COLLAPSE + triangulate; hedef 11.800 üçgen); manifestte `decimated`, `sourceTriangles`, `decimateRatio`. Faz 1'de `mesh_strainer` 23.786 → 11.800 ve `strainer` 12.512 → 11.799.
- Adlandırma: `snake_case` id; paketler arası ad çakışmasında mevcut 303 modelin id'leri **değişmez**; `uf_`/`kf_` çakışmaları (26) korunur, yalnız yeni gelen `cooking_assets` tarafı çakışan id'lerde `ca_` öneki alır (11 yeni çakışma; toplam 37; ör. `kitchen/mug.glb` + `kitchen/ca_mug.glb`, `frying_pan` üç pakette: `uf_frying_pan`, `kf_frying_pan`, `ca_frying_pan`). Çakışmayan adlar ön eksizdir. Sketchfab sonekli kopyalar semantik içerik SHA-256'sı (geometri + normal + UV + indeks + materyal + doku) ile karşılaştırılır: özdeşse atılır (`manifest.excluded`), farklıysa sonek temizlenip `_2`, `_3` ile korunur.
- Çıktı: `model_sources/prepared_packs_2026_12/` altında kategori klasörleri — `food/`, `kitchen/`, `furniture/`, `bathroom/`, `interior/`, `buildings/`, `decor/`, `props/` — ve `manifest.json` + `VERIFY_REPORT.txt` + kısa `README.md` (G5–G7 deseni). Her kayıtta kaynak paket/model/lisans/bütçe/üçgen/doku alanları.
- Rig: bu paketlerin tamamı statiktir; skin/joint kontrolleri yalnız "skin yok" biçiminde. Animasyonlu GLB (UA gibi) yoktur.

**APK boyutu uyarısı:** 880 modelin tamamı ~90–150 MiB tutar; hazırlık kataloğunun tamamı APK'ya girmez. Kullanıcı kararıyla 280 `unverified` model oyun + APK'ya dahil edildi (§43); CC0 modellerden 142'si entegre edilmiştir, kalan 454 CC0 model AI Studio seçimiyle alınır. `avlu_models/` toplamı G13 kalite profili ve 48 MiB CPU LRU bütçesiyle birlikte izlenir. `model_sources/prepared_packs_2026_12/` her zaman tam katalog olarak kalır.

## 4. Faz planı

### Faz 1 — Yiyecek ve mutfak (en yüksek oyun değeri; 433 model: 303 CC0 + 130 lisans metni bekleyen)

- **Kaynaklar:** `ultimate_food` (103), `kenney_food_kit` (200), `cooking_assets` (130, `unverified` — kapsamda, lisans metni bekliyor).
- **Hazırlık (OpenCode) — TAMAMLANDI (31.12.2026, 2 tur):** Blend→GLB + Kenney gömmesi; ham/pişmiş/yanmış varyant koruma; `food/` + `kitchen/` klasörleri. Çıktı `model_sources/prepared_packs_2026_12/` (**433 GLB**, 10.941.808 B; `food/` 236, `kitchen/` 197; 200 gömülü 512² JPEG q85 `colormap` + 130 gömülü 256×1 PNG `cook_ramp`; `cooking_assets` ×0.05; 2 decimated model; `manifest.json` + `VERIFY_REPORT.txt` `ERRORS: 0`), hat `tools/newpacks/run_packs.ps1 -Phase faz1`. Ayrıntı: §8.
- **AI Studio:** (1) tarif ↔ yemek modeli eşlemesi (`raw`/`cooked`/`burned` durumları ocak pişirme akışına), (2) tabak/tencere üstü 3D yemek gösterimi, (3) `Kitchen_Fridge`/dolap içi yemek yerleşimi (dekoratif), (4) katalog kayıtları + bütçe/pivot `validate()` testleri, (5) emülatör görsel kontrol listesi.

### Faz 2 — Mobilya ve iç mekân (G8; 176 model: 165 CC0 + 11 lisans metni bekleyen) — TAMAMLANDI

- **Kaynaklar:** `ultimate_furniture` (20), `ultimate_house_interior` (123), `furniture` (23, `unverified` — kapsamda, lisans metni bekliyor).
- **Hazırlık (OpenCode) — TAMAMLANDI (31.12.2026):** Blend→GLB + kaynak GLB; `furniture/` 43, `bathroom/` 11, `interior/` 111 (`Drawer_4` boş sahne → `excluded`). Çıktı Faz 2+3+4 birlikte `run_packs.ps1 -Phase faz2` ile üretildi (§9).
- **AI Studio:** (1) `Bathroom_Bathtub`'ın mevcut küvet/soyunma akışındaki prosedürel modele alternatifi, (2) mutfak cihaz GLB'lerinin M5 tezgah token sistemiyle görsel eşleşmesi (yerleşim mantığı korunur), (3) mobilya katalog kayıtları + çarpışma + oturma noktaları (kanepe/sandalye) + `UNIFORM_ONLY` renk tint kuralları, (4) kitaplık/raf kitap dolguları, (5) testler + görsel kontrol.

### Faz 3 — Çiftlik yapıları (13 CC0 model) — TAMAMLANDI

- **Kaynaklar:** `farm_buildings`.
- **Hazırlık (OpenCode) — TAMAMLANDI (31.12.2026):** Blend→GLB; metre ölçek ×1.0 (yel değirmeni 11,20 m); `buildings/` klasörü (Faz 2+3 birlikte 23 bina). Bütçe notu: en yüksek `buildings/` 11.799 üçgen — 12.000 eşiğinin altında, decimation gerekmedi.
- **AI Studio:** (1) dekor kataloğuna "çiftlik yapıları" grubu (Barn/SmallBarn/ChickenCoop/Silo/Windmill/Well), (2) mevcut çit sistemiyle `Fence` modellerinin karşılaştırması (çakışma varsa yalnız sahne dekoru olarak), (3) çarpışma/gölge/yerleştirme kuralları, (4) hayvan barınaklarıyla işlevsel bağlantı (opsiyonel, ayrı karar), (5) testler + görsel kontrol.

### Faz 4 — Dekor ve props seçkisi (255 model: 109 CC0 + 146 lisans metni bekleyen) — TAMAMLANDI

- **Kaynaklar:** `fantasy_props_megakit` (94), `medieval_village` (44), `outdoor_decorations` (52), `survival_kit` (43), `survival_pack` (32).
- **Stil onayı alındı (31.12.2026):** ortaçağ/fantasy parçalar (`medieval_village`, `fantasy_props_megakit`) seçkiye **dahil edilecek**. `unverified` paketler (`outdoor_decorations`, `survival_kit`, `survival_pack`) kapsamdadır; lisans metinlerini kullanıcı bulup yükleyecek, o zamana kadar hazırlıkta `unverified` + liste olarak işaretlenir. **Kullanıcı kararıyla (31.12.2026) 5 bekleyen paketin 280 modeli oyun + APK'ya dahil edildi** (`AVLU_PROGRESS.md` §43); `unverified` bayrağı korunur.
- **Hazırlık (OpenCode) — TAMAMLANDI (31.12.2026):** seçki onayı gereği 5 paketin tamamı hazırlandı; `decor/` 52 + `props/` 203. Fantasy trim dokuları 512² JPEG q85'e indirildi; `Chest_Wood` bind pozuyla statikleşti.
- **AI Studio:** dekor kataloğu genişletme, çarpışma, gölge, seçim halkası; `GardenCatalog` gruplaması.

## 5. AI Studio görev listesi (özet)

1. Her fazda: `Farm3DModelCatalog` + ilgili kataloglara (`GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`) kayıt; `validate()` + `inspectPreparedAsset` bütçe/pivot denetimi; prosedürel fallback'ler korunur.
2. Yemek sunumu özelliği (Faz 1): pişirme durumu modelleri + tabak yerleşimi.
3. Banyo/mutfak cihaz görsel yükseltmeleri (Faz 2; prosedürel mantık korunarak).
4. Mobilya etkileşimleri: oturma, çarpışma, özelleştirme tint'leri (Faz 2).
5. Yapı/dekor yerleştirme + çit çakışma denetimi (Faz 3–4).
6. Testler: her faz için Robolectric katalog testleri; `avlu_models/` toplam boyut ve CPU LRU bütçesi izleme; emülatör/cihaz görsel kabul listesi.
7. APK'ya normalde **lisansı doğrulanmış (CC0 metni arşivde/lisans klasöründe olan)** paketlerden GLB alınır. **Kullanıcı kararı istisnası (31.12.2026):** 5 `unverified` paketin 280 modeli oyun + APK'ya dahil edildi (`PendingPackCatalog.kt`; `AVLU_PROGRESS.md` §43); kayıtlar hazırlık kataloğunda (`manifest.pendingLicenses` + `RAW_FILES.md` + README) **lisans metni bekleyenler** listesinde `unverified` olarak kalır ve lisans metni sağlanınca güncellenir. Bu istisna yalnız 280 modele aittir; dokular ve diğer lisansı doğrulanmamış varlıklar için lisans teyidi beklenir.

## 6. Açık kararlar / engeller

| Konu | Sahip | Not |
|---|---|---|
| 5 paketin lisans metni (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) | Kullanıcı | **Kapsam içi** (31.12.2026 kararı: kapsam dışı bırakılmaz). **5 paketin hazırlığı tamamlandı** (280 GLB) ve **kullanıcı kararıyla 280 model oyun + APK'ya dahil edildi** (`AVLU_PROGRESS.md` §43); lisans metinleri kullanıcı tarafından sağlanana kadar kayıtlar `unverified` bayrağını korur (`prepared_packs_2026_12/RAW_FILES.md` + `manifest.pendingLicenses`) |
| 40 ikinci parti dokunun lisans metni (`texture_sources/` 31.12.2026 parti) | Kullanıcı | Kaynak klasörde lisans belgesi yok; `manifest.json` girdileri `licenseState: unverified`. Lisans teyidine kadar APK'ya doku alınmaz |
| Faz 4 stil seçkisi (fantasy/ortaçağ uyumu) | Kullanıcı | **Onaylandı (31.12.2026):** ortaçağ/fantasy parçalar seçkiye dahil edilecek; yalnız lisans metni bekleniyor |
| Faz 1 entegrasyonu (433 GLB hazır; 303 CC0 + 130 `cooking_assets`) | AI Studio / OpenCode | `food/` 236 + `kitchen/` 197; **`cooking_assets` 130 model oyun + APK'da** (§43, `PendingPackCatalog`), lisans metni bekliyor. 303 CC0 modelin (`food/` + `kitchen/`) katalog entegrasyonu + testler + emülatör görsel kontrolü kaldı |
| Faz 2+3+4 entegrasyonu (443 GLB hazır; 293 CC0 + 150 bekleyen) | AI Studio / OpenCode | **`unverified` 150 model oyun + APK'da** (§43, `PendingPackCatalog`; lisans metni bekliyor). CC0'lardan `ultimate_furniture` 20 + `ultimate_house_interior` 122 entegre edildi (`AVLU_PROGRESS.md` §44); kalan 454 CC0 = `food/` 236 + `kitchen/` 67 + `buildings/` 23 + `props/` 128 (`fantasy_props_megakit` 94 + `medieval_village` prop 34) |
| Prop/yapı bütçe eşikleri (yapılar için >12k üçgen?) | AI Studio | Öneri: dekor/mobilya 12k/512px/6MiB; yapılar ayrı. Faz 2+3+4'te decimation gerekmedi (en yüksek 11.799 üçgen < 12.000) |
| Faz sırası onayı | Kullanıcı | **Uygulandı:** 1 (yemek) → 2 (mobilya) → 3 (yapılar) → 4 (dekor) hazırlığı tamam; entegrasyon sırası AI Studio'da |

## 7. Yeniden üretim

- Açma + envanter: `tools/newpacks/extract_packs.ps1 -SourceRoot "C:\Users\MHKun\Avlu ham\model\yeni modeller" -Workspace %TEMP%\opencode\newpacks` ardından `inspect_glb_packs.py --extract ... --out inventory.json`.
- Hazırlık hattı: `tools/newpacks/run_packs.ps1 -Phase faz1` (`-SkipExport` mevcut Blender/decimation çıktılarını kullanır ve `work\decimated\cooking_assets\summary.json` arar; `-SourceRoot` verilirse önce `extract_packs.ps1` çalışır). Sıra: `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → `%TEMP%\opencode\newpacks\work\blender\ultimate_food\*.glb`) → `blender_decimate.py` (Blender 4.2 `Decimate`, 12.000 üçgen üstü `cooking_assets` GLB'leri → `%TEMP%\opencode\newpacks\work\decimated\cooking_assets\*.glb` + `summary.json`; 2 dosya, ~0,7 s) → `prepare_packs.py` → `verify_packs.py` (`VERIFY_REPORT.txt`; hata varsa çıkış kodu 1).
- Faz 2+3+4 hattı: `tools/newpacks/run_packs.ps1 -Phase faz2`. Sıra: 6 blend paketi (`ultimate_house_interior` 122, `ultimate_furniture` 20, `furniture` 23, `farm_buildings` 13, `medieval_village` bina/prop 10/34) → `%TEMP%\opencode\newpacks\work\blender\<paket>\*.glb` (eksizse Blender export, varsa yeniden kullanma; faz2'de decimation adımı yok — tüm kaynaklar <12.000 üçgen) → `prepare_packs.py --phase faz2` (mevcut `manifest.json`'daki faz1 kayıtlarını **olduğu gibi** koruyarak birleştirir; fantasy `.gltf+bin` ve Sketchfab GLB'leri doğrudan işlenir; `fpm_*` trim dokuları `work\textures\` altına 512² JPEG q85) → `verify_packs.py` (faz1+faz2 birlikte; 876 kayıt).
- Blender 4.2.19 + gömülü Python: `%TEMP%\opencode\g4prep\tools\blender-4.2.19-windows-x64\` (depoya girmez).
- Ham arşivler `Avlu ham\model\yeni modeller` altında kalır; depoya yalnız lisans metinleri (CC0'lar), unverified README'leri ve hazır GLB katalogları girer. Lisans metni bekleyen paketin lisans dosyası `prepared_packs_2026_12/licenses/` altına konmaz (`copy_licenses` atlar, stale dosyaları temizler).

## 8. Faz 1 sonucu — yiyecek & mutfak hazırlığı (1. tur: 303 CC0 model, 31.12.2026)

> 2. turda `cooking_assets` (130) eklenerek toplam **433 GLB** olmuştur; güncel sonuç için §8.1'e bakın.

- **Çıktı:** `model_sources/prepared_packs_2026_12/` — **303 GLB / 6.349.044 B (6,05 MiB)**, `food/` **236**, `kitchen/` **67**; `manifest.json` (303 kayıt + `renamedIds`), `VERIFY_REPORT.txt` (**`ERRORS: 0`**), `README.md`, `licenses/` (2 CC0 1.0 metni). `model_sources/` APK'ya girmez; oyun kodu/kataloglar değiştirilmedi.
- **Kaynak dağılımı:** `ultimate_food` 103 (43.795 üçgen, 2.491.880 B, tamamen düz renk) + `kenney_food_kit` 200 (34.545 üçgen, 3.857.164 B, 200/200 dokulu). Toplam 78.340 üçgen, 140.305 köşe.
- **Ölçek/pivot:** `ultimate_food` kaynak 10× desimetre → ×0.1 (`scaleApplied = 0.1`; elma 0,085 m, pizza 0,337 m); `kenney_food_kit` metre ölçeği korunur (`scaleApplied = 1.0`; elma 0,191 m). Tüm modeller `BOTTOM_CENTER` (X/Z merkez, `minY = 0`); yükseklikler 0,002–0,882 m (en ince dimler 2–5 mm: `bacon_*`, `cheese_singles`, `fork`, `knife` — `DEGENERATE_BOUNDS` kuralı yalnız üç boyut da <5 mm iken tetiklenir).
- **Ad çakışmaları (26):** İki pakette de bulunan 26 ad her iki tarafta paket ön ekiyle ayrıştırıldı (`uf_` = ultimate_food, `kf_` = kenney_food_kit); çakışmayanlar ön eksiz. Liste `manifest.json` → `renamedIds.collisions`.
- **Sınıflandırma:** `kitchen/` 67 (UF 10: `chopsticks`, `cooking_pot`, `cooking_pot2`, `fork`, `uf_frying_pan`, `knife`, `uf_plate`, `plate2`, `plate_square`, `spoon`; Kenney 57: boş sofra eşyaları, pişirme kapları/araçları, kesme tahtaları, saklama/ambalaj/servis). Ürün olan şişe/kavanozlar (`Bottle1`, `Bottle2`, `Jar_Large`, ketçap/mayo/hardal, soya sosu) `food/` içindedir; `CookingPot_Soup`/`CookingPot2_Soup` yemektir. Kural + açık override listeleri `prepare_packs.py` başında; `verify_packs.py` beklenen sayıları (236/67) ve 26 çakışma ön ekini kilitler.
- **Materyaller:** Tümü `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor; 229 düz + 200 dokulu materyal. Düz renkler kaynak lineer → sRGB `baseColorFactor` (manifestte `baseColorLinear` + `baseColorSrgb`; kaynak roughness korunur: Quaternius 0.5). Kenney `colormap.png` her modele **512×512 JPEG q85** (7.334 B, sha256 `c743b1b8c8ed…`) olarak gömüldü; örnekleyici nearest (9728/9984) korunur; kimlik `KHR_texture_transform` atıldı. Kenney cam kapakları (`frying_pan_lid`, `pot_stew_lid`; kaynak `BLEND`, `metallicFactor 0.5`) sözleşme gereği opak düz renge çevrildi (alfa 1, metalik 0, emissive atıldı).
- **Nitelikler/düğümler:** Yalnız `POSITION` + `NORMAL` (+ dokulu primitive'lerde `TEXCOORD_0`); `TANGENT`, `COLOR_0`, fazla UV'ler atıldı. Düğüm dönüşümleri geometriye gömüldü; Kenney'nin çok köklü (7 dosya) ve çocuk düğümlü (29 dosya) sahneleri tek kök düğüm + tek mesh'in primitive'lerine birleştirildi (model başına 1–12 primitive, en fazla 6 materyal); negatif determinantlı dönüşüm veya sıfır normalli köşe çıkmadı (sarım/normal düzeltmesi gerekmedi).
- **Bütçe:** 303/303 uyumlu (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini `üçgen×3×72 + Σ w×h×4`). En çok üçgen `food/ice_cream_4.glb` 1.498; en büyük GLB `food/burger_large.glb` 88.256 B; en yüksek CPU tahmini `food/watermelon.glb` 1.345.792 B (dokulu modellerin 1 MiB'ı gömülü 512² dokudan gelir). Decimation gerekmedi (`decimatedModels = 0`).
- **Doğrulama (çalıştırılan):** `run_packs.ps1 -Phase faz1 -SkipExport` → `AVLU_NP_DONE models=303 bytes=6349044 tris=78340 collisions=26`; `verify_packs.py` → **303/303 GLB doğrulandı, `ERRORS: 0`** (yapı/erişimci/indeks/normal/sınır/pivot/bütçe/manifest tutarlılığı + 303/303 kaynak çapraz kontrolü: `ultimate_food` Blender work GLB'si üzerinden üçgen/köşe/primitive/malzeme rengi ×0.1 sınırlar, `kenney_food_kit` kaynak GLB'si üzerinden aynı alanlar; 26 çakışma ön eki, 236/67 dağılımı, 2 lisans metni). Blender export: 103 dosya, 43.795 üçgen, 6,5 s. **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).
- **Sonraki adım (1. tur):** AI Studio Faz 1 entegrasyonu; OpenCode tarafında Faz 2 (`ultimate_furniture` 20 + `ultimate_house_interior` 123 → `furniture/`, `bathroom/`, `interior/`).

### 8.1 cooking_assets eklenmesi — 2. tur (31.12.2026)

Kullanıcı kararı (**"Lisansları bulurum ben sen dahil et ama lisansı bulunmayanları liste yap sadece. Kapsam dışı bırakma."**) üzerine `cooking_assets` (130 GLB, `unverified`) Faz 1'e dahil edildi.

- **Çıktı:** `model_sources/prepared_packs_2026_12/` — **433 GLB / 10.941.808 B (10,43 MiB)**: `food/` **236** (değişmedi), `kitchen/` **197** (+130); `manifest.json` (433 kayıt + `renamedIds` 37 + `pendingLicenses` + `sharedTextures` + `excluded`), `VERIFY_REPORT.txt` (**`ERRORS: 0`**), `README.md`, `licenses/` (yalnız 2 CC0 metni; `cooking_assets` lisans dosyası konmaz). Önceki 303 modelin id'leri, dosyaları ve içerikleri değişmedi.
- **Paket sonuçları:** `ultimate_food` 103 (43.795 ▲, 2.491.880 B, 0 doku) + `kenney_food_kit` 200 (34.545 ▲, 3.857.164 B, 200 `colormap`) + `cooking_assets` 130 (121.637 ▲, 4.592.764 B, 130 `cook_ramp`, 150 materyal: 148 dokulu + 2 düz). Toplam 199.977 üçgen, 249.677 köşe, 231 düz + 348 dokulu materyal.
- **Ölçek/pivot:** `cooking_assets` kaynak birimi 5 cm → **×0.05** (`scaleApplied = 0.05`; buzdolabı 1,664 m, ocak 0,66 m, mikrodalga 0,50 m, bira bardağı 0,14 m; en küçük `scissors` 0,004 m yükseklik — `DEGENERATE_BOUNDS` yalnız üç boyut da <5 mm iken tetiklenir). Tümü `BOTTOM_CENTER`, `minY = 0`; yükseklikler 0,002–1,664 m. Çok köklü sahneler (1×102, 2×16 ...) tek kök + tek mesh'e birleştirildi; non-identity düğüm/skin/anim/morph yok.
- **Doku:** 130 kaynak GLB'deki tüm görseller aynı **256×1 RGB PNG** renk rampasıdır (755 B, sha256 `eba4c31150db…`). JPEG'e çevrilmeden **PNG** olarak her modele gömüldü (`cook_ramp`, `image/png`, `format: "png"`); örnekleyici kaynaktaki gibi doğrusal + repeat (`magFilter 9729`, `minFilter 9729`, `wrapS/T 10497`). `manifest.sharedTextures.cook_ramp` sha256 + 130 kaynak modeli kaydeder; `verify_packs.py` gömülü görselin `work/textures/cook_ramp.png` sha256'sıyla eşleştiğini ve PNG 256×1 olduğunu doğrular. `colormap` değişmedi (512×512 JPEG q85, nearest 9728/9984).
- **Materyaller:** Tümü `OPAQUE` + `metallicFactor 0` + `doubleSided true`, yalnız baseColor. Kaynak `BLEND` 33 materyal (cam/bardak/parlak cihazlar) opak (alfa 1) yapıldı; manifestte `sourceAlphaMode` korunur. Dokulu materyallerde `roughnessFactor 1.0`, düz olanlarda (`electric_oven`, `rice_cooker` — 2 materyal) kaynak roughness 0.775 ve kaynak lineer renkten sRGB'ye çevrilmiş `baseColorFactor` kullanılır; dokulularda `baseColorFactor [1,1,1,1]`.
- **Adlar ve kopyalar:** Mevcut 303 id değişmedi. `cooking_assets` ile **11 yeni çakışma** (`chopsticks`, `cutting_board`, `fork`, `glass`, `mug`, `pan`, `pizza_cutter`, `plate_rectangle`, `rolling_pin`, `spoon`, `whisk`) — mevcut id korunur, yalnız CA tarafı `ca_` öneki alır (`ca_chopsticks` ... `ca_whisk`; `frying_pan` üç pakette: `uf_frying_pan`, `kf_frying_pan`, `ca_frying_pan`). Önceki `uf_`/`kf_` 26 çakışma korunur → toplam **37** (`renamedIds.collisions`, `legacy` 26, `new` 11, `prefixes`, `mapping`). 15 ad grubundaki 22 Sketchfab sonekli kopya semantik içerik hash'iyle karşılaştırıldı: hepsi farklı → hiçbiri atılmadı, `_2`/`_3`/`_4` adlarıyla korundu (`excluded.count = 0`).
- **Decimation (2 model):** Bütçeyi (12.000 üçgen) aşan `Mesh Strainer` 23.786 → **11.800** (oran 0,4961) ve `Strainer` 12.512 → **11.799** (oran 0,9430) Blender 4.2 `Decimate` (COLLAPSE, triangulate; `tools/newpacks/blender_decimate.py`, hedef 11.800) ile indirildi; çalışma çıktıları `%TEMP%\opencode\newpacks\work\decimated\cooking_assets\` (`summary.json`: `before=36298 after=23599`). Manifestte `decimated: true`, `sourceTriangles`, `decimateRatio`; `verify_packs.py` orijinal kaynak GLB üçgeniyle `sourceTriangles`'ı, decimated work GLB'siyle üretilen GLB'yi çapraz doğrular.
- **Bütçe:** 433/433 uyumlu (≤ 12.000 üçgen, ≤ 512 px, ≤ 6 MiB CPU tahmini); en büyük GLB/üçgen/CPU `kitchen/mesh_strainer.glb` (457.104 B / 11.800 ▲ / 2.549.824 B).
- **Doğrulama (çalıştırılan, 31.12.2026):** `run_packs.ps1 -Phase faz1` → `AVLU_STATIC_DONE files=103 tris=43795 time=6.4s`; `AVLU_DECIMATE_DONE files=2 before=36298 after=23599 time=0.7s`; `AVLU_NP_DONE models=433 bytes=10941808 tris=199977 collisions=37 decimated=2 excluded=0`; `verify_packs.py` → **433/433 GLB doğrulandı, `ERRORS: 0`** (yapı + kaynak çapraz kontrolü: `ultimate_food` Blender work GLB, `kenney_food_kit` kaynak GLB, `cooking_assets` kaynak GLB + decimated work GLB; 37 çakışma eşlemesi, 2/2 CC0 lisans dosyası + 1 pending, `cook_ramp` PNG + sampler, `decimated` 2). `run_packs.ps1 -Phase faz1 -SkipExport` aynı sonucu verdi (decimated work GLB'leri yeniden üretmeden). **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).
- **Lisans durumu:** `cooking_assets` `unverified` (`manifest.licenses.cooking_assets`, `manifest.pendingLicenses.cooking_assets`, kayıt başına `license: "unverified"`, README'deki "Lisans metni bekleyen paketler" tablosu). Kaynak arşivde lisans metni yok; lisans metni sağlanana kadar `unverified` kalır. **Kullanıcı kararıyla (31.12.2026) 130 model oyun + APK'ya dahil edildi** (`PendingPackCatalog.kt`, `AVLU_PROGRESS.md` §43). Tüm 5 bekleyen paket: `furniture` 23 (Faz 2), `cooking_assets` 130 (Faz 1, hazır), `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32 (Faz 4) — toplam 280 model oyun + APK'da.
- **Dal / sonraki adım:** `codex/avlu-newpacks-faz1-ca` → `main` merge + push. Sonraki: AI Studio Faz 1 entegrasyonu (lisansı doğrulanmış 303 CC0 model; CA lisans gelince); OpenCode Faz 2 (`ultimate_furniture` 20 + `ultimate_house_interior` 123 + `furniture` 23 → `furniture/`, `bathroom/`, `interior/`).

### 8.2 Faz 2+3+4 sonucu — mobilya/iç mekân, yapılar, dekor/props (443 GLB, 31.12.2026)

Kalan 9 paket tek fazda (`run_packs.ps1 -Phase faz2`) hazırlandı; faz1'in 433 id'si/dosyası **dokunulmadı**.

- **Çıktı:** `model_sources/prepared_packs_2026_12/` — **+443 GLB / 26.082.716 B** (toplam katalog **876 GLB / 37.024.524 B = 35,31 MiB**). Yeni klasörler: `furniture/` **43**, `bathroom/` **11**, `interior/` **111**, `buildings/` **23**, `decor/` **52**, `props/` **203**. `manifest.json` faz1 kayıtlarını birebir koruyarak birleşti (`renamedIds.phase1` + `phase2`); `VERIFY_REPORT.txt` **`ERRORS: 0`** (876/876).
- **Kaynak dağılımı (faz2):** `ultimate_house_interior` 122 (`Drawer_4` boş sahne → `excluded`, kaynak 123), `ultimate_furniture` 20, `furniture` 23 (`unverified`), `farm_buildings` 13, `medieval_village` 44 (bina 10 + prop 34), `fantasy_props_megakit` 94, `outdoor_decorations` 52 (`unverified`), `survival_kit` 43 (`unverified`), `survival_pack` 32 (`unverified`). Toplam 436.528 üçgen; en yüksek `buildings/` 11.799 → **decimation gerekmedi** (faz2'de decimation adımı hiç çalışmadı).
- **Ölçek tablosu (kilitli):** `ultimate_house_interior` ×0.5 (temel id'ler {`chair`, `desk`, `night_stand`, `office_chair`, `stool`, `table`, `table2`} ×1.0 override); `ultimate_furniture` ×0.5; `furniture`/`farm_buildings`/`fantasy_props_megakit`/`outdoor_decorations` ×1.0; `medieval_village` bina ×1.0 / prop ×3.0; `survival_kit` ×3.0; `survival_pack` ×0.15 (çadır 3,73 m, balta 0,49 m). Dağılım {0.5: 135, 1.0: 199, 0.15: 32, 3.0: 77}; yükseklikler 0,002–14,643 m (en yüksek ağaç `decor/`).
- **Ad çakışmaları (32 = 24 yeni-vs-yeni + 11 yeni-vs-mevcut):** faz1 id'leri değişmez; çakışan her faz2 tarafı paket öneki alır (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`; ör. `bag`/`barrel`/`knife` hem faz1'de hem faz2'de, `cup` od/fur/sp arasında). Tam eşleme `manifest.json` → `renamedIds.phase2.mapping`; `verify_packs.py` 32/24/11 eşlemeyi kilitler. Sketchfab sonekli kopyalar (od/sk/sp) içerik-hash'te farklı çıktı → **sıfır eleme** (tümü `_2`/`_3` ile korundu).
- **Fantasy (`fantasy_props_megakit`):** 5 paylaşılan trim dokusu (`fpm_metal`/`fpm_furniture`/`fpm_props`/`fpm_cloth` 2048², `fpm_page` 4096² → 512² JPEG q85, lineer + repeat sampler) `manifest.sharedTextures` altında; her materyal kendi dokusunu taşır (çoklu doku destekli). `COLOR_0` köşe renkleri float32 VEC4 **korundu** (Avlu shader `vColor × uModelTint × texel` çarpıyor; düz materyallerde de `baseColorTexture` ile birlikte çalışır). `Chest_Wood` skin/animasyon atılarak bind pozuyla statikleşti; normal/ORM haritaları atıldı.
- **Lisans:** `licenses/` altında **7 CC0 metni** (yeni: `farm_buildings`, `medieval_village`, `ultimate_furniture`, `ultimate_house_interior`, `fantasy_props_megakit_License.txt`). 5 `unverified` paket (280 model) **kapsamda**; ham dosya isimleri kategori bazında `RAW_FILES.md` + `manifest.pendingLicenses.<paket>.rawFilesByCategory` listelerinde; **kullanıcı kararıyla (31.12.2026) oyun + APK'ya dahil edildi** (`AVLU_PROGRESS.md` §43), lisans metni sağlanana kadar kayıtlar `unverified` bayrağını korur.
- **Doğrulama (çalıştırılan, 31.12.2026):** `run_packs.ps1 -Phase faz2` → 6 blend paketi work GLB yeniden kullanımı (122/20/23/13/10/34); `AVLU_NP_START phase=faz2 jobs=443 textures=5 excluded=1`; `AVLU_NP_DONE models=876 (faz1=433 faz2=443) bytes=37024524 tris=636505 collisions2=32 excluded=1`; `verify_packs.py` → **876/876 GLB doğrulandı, `ERRORS: 0`** (yapı + 876/876 kaynak çapraz kontrolü: blend paketleri work GLB, fantasy harici-buffer `.gltf`, Sketchfab kaynak GLB; 8 kategori sayısı, ölçek override'ları, `COLOR_0`/çoklu doku/sampler kontrolleri, faz1+faz2 çakışma eşlemeleri, 7 CC0 + 5 pending, `RAW_FILES.md`, `excluded=1`). **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).
- **Doku ikinci parti (aynı tur):** `C:\Users\MHKun\Avlu ham` kökündeki 40 JPEG baseColor kaynağı `texture_sources/` aile klasörlerine kopyalandı (34 wood, 4 walls, 1 metals, 1 tiles), `manifest.json` 76 girdiye çıktı (`fileCount: 76`, `totalBytes: 75.245.702`); mevcut 36 dosyaya dokunulmadı; hepsi `licenseState: unverified`. Ayrıntı: `texture_sources/README.md`.
- **Dal / sonraki adım:** `codex/avlu-newpacks-faz2` → `main` merge + push. **Güncelleme (01.01.2027):** `unverified` 280 model kullanıcı kararıyla oyun + APK'ya alındı (§43); AI Studio 142 CC0 modeli daha entegre etti (toplam 498 kök + 70 aktör = 568 GLB). Kalan 454 CC0 model entegrasyonu ile 280 model + 76 doku lisans metinleri bekliyor.

## 9. Yeni modellerin oyun dinamiklerine uyarlanması — aşamalı entegrasyon planı (01.01.2027, OpenCode)

**Amaç (kullanıcı isteği):** Yeni eklenen 142 CC0 iç mekân modeli (`ultimate_furniture` 20 + `ultimate_house_interior` 122) ve 280 bekleyen lisans modeli (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) yalnız statik GLB dekor olarak kalmaz; mevcut oyun sistemlerindeki karşılıkları gibi çalışır:

- **Kapılar** inşa modundaki mevcut kapı gibi duvar açıklığı olarak eklenir, açılır/kapanır, seçilir/taşınır/silinir ve özelleştirilir.
- **Pencere** ler mevcut modüler pencere gibi duvar açıklığı olarak eklenir, açılır/kapanır, özelleştirilir.
- **Buzdolabı ve dolaplar** `retro_fridge` gibi açılabilir kapağa sahip olur.
- **Mobilya** lar mevcut özelleştirme moduna (ölçü eksenleri, yüzey/desen/bölge malzeme seçimi, oturma/yatma noktaları) bağlanır.
- **Tüm öğeler** amaçlarına uygun kullanım/etkileşim seçenekleri sunar; mevcut prosedürel fallback'ler ve etkileşimler korunur; performans bütçeleri (≤12k üçgen, ≤512 px doku, 48 MiB CPU glTF LRU) gözetilir.

Çalışma **faz faz** uygulanır; her faz kendi testleri ve `AVLU_PROGRESS.md` kaydıyla kapatılır. Lisansı bekleyen 280 model `unverified`/`pendingLicenses` bayrağını korur, bu iş bu bayrağı değiştirmez.

### Entegrasyon Faz 1 — Kapı ve pencerelerin inşa modu açıklık stiline dönüştürülmesi (bu tur)

- **Kapsam:** 13 CC0 kapı (`door1-3`, `door_1-9`, `door_double`) + 8 CC0 pencere (`window_large1-2`, `window_round1-3`, `window_small1-3`) = 21 açılış stili.
- **Stil kataloğu:** `OpeningStyleCatalog` (yeni): her stil için tür (kapı/pencere), Türkçe etiket, GLB `modelId`, gerçek model ölçüleri, kanat sayısı, menteşe/açılma açısı, çift kanatta primitive bölme noktası. Varsayılan `""` stili mevcut parametrik modeli korur (geriye dönük uyumluluk).
- **Veri modeli:** `ModelCustomSpec` içine güvenli `os=<stil>` token'ı eklenir (`encode`/`decode`/`clampedTo`/`isDefault`); pencere `wid` ve malzeme token'ları korunur; bozuk/yanlış tür stil token'ı güvenle düşürülür.
- **İnşa modu:** Kapı/Pencere Ekle sekmesine stil seçici pill'leri eklenir (`Klasik` + türün GLB stilleri); seçilen stil `addOpeningToWall` ile yeni açıklığa tohumlanır (`w`/`h` ölçüleri modelin doğal boyutuna ayarlanır, pencere `wid` üretimi korunur). Duvara kapılı/pencere ekleme akışı stil seçimini kullanır.
- **Özelleştirme:** Kapı ve pencere özelleştirme çubuğuna `OpeningStyleCustomizeControls` eklenir; GLB stili seçilince ölçüler doğal boyuta çekilir, pencere panel ayarları yerine stil satırı + bilgi notu gösterilir; `Klasik` seçimi parametrik görünüme döner. Reset, ilk `wid`'yi korur, stili varsayılan parametrik görünüme döndürür.
- **Render:** `Farm3DRenderer` açıklık stilleri için GLB çizim listesi ekler; `Farm3DGltfGpuStore.drawInstanceWithMatrix` keyfi dünya matrisiyle menteşe dönüşü uygular; `doorProgress` / pencere grup ilerlemesi mevcut açılma mantığıyla sürülür. Çift kapıda GLB primitive aralığı (`primitiveRange`) sayesinde iki kanat ayrı menteşelerden açılır. GLB yüklenene kadar parametrik model fallback olarak çizilir. Pencere GLB'lerinde çerçeve+cam tek mesh olduğu için kanat, dış kenardan dışa doğru döner (doküman/trade-off notu).
- **Katalog ayrımı:** Bu 21 model statik dekor kataloglarından (`GardenCatalog`, `FarmLifeCatalog`) çıkarılır; kayıtlar 142/139 sayıları ve `house` bölgesi korunur, eski yerleşimlerin render'ı bozulmaz. İlgili testler bilinçli güncellenir + stil kataloğu/serialization/menteşe matrisi testleri eklenir.

### Entegrasyon Faz 2 — Açılabilir cihaz/kapak/ lamba/perde dinamikleri

- **Kapsam:** `kitchen_fridge`, `refrigerator`, `electric_oven`, `stove*`, `microwave`, `toaster_oven`, `cooler_box`, dolaplar (`ufn_closet`, `fur_closet`, `closet2`, `drawer_*`, `upper_cabinet`), lambalar (`lamp*`, `light_stand*`), perdeler (`curtains_single/double`).
- **Durum:** Tek global `chat.fridgeOpen` yerine öğe bazlı açık/kapalı durum listesi (ör. `openPropIds`) ve her cihazda bakılabilir/etkileşim balonu (`Aç/Kapat`, `Buzdolabını Aç`, `Fırını Aç`). Eski `fridgeOpen` geriye dönük uyumlu kalır.
- **Görsel:** Kapak/kanat ayrı GLB'ye ayrılmadıysa hazırlık hattında gövde+kapak ayrımı (veya runtime primitive/eksen bölme) yapılır; kullanıcı onayı/maliyet gerekirse önce runtime çözümü, sonra gerekirse GLB bölme.
- **Etkileşim:** Fırın/ocak pişirme istasyonları mevcut tezgah/ocak token akışına bağlanır; lambalar gece ışığına, perdeler mevcut `openCurtainIds` mekanizmasına bağlanır.
- **Testler:** Öğe bazlı durum, açılma ilerlemesi, etkileşim eşlemesi ve fallback testleri.

### Entegrasyon Faz 3 — Oturma/yatma mobilyaları + tam mobilya özelleştirmesi

- **Kapsam:** Kanepeler (`ufn_sofa`, `fur_sofa`, `sofa_long/double`, `couch_*`), koltuklar/sandalyeler (`uhi_chair_*`, `ufn_chair`, `fur_chair`, `chair_cushioned`, `fur_stool`, `od_chair/bench`), yataklar (`uhi_bed_king`, `fur_bed_king`, `bed`, `bedroll`, `bedroll_frame`, `sleepbed`), masalar/sehpalar.
- **Dinamikler:** Mevcut `sofa_sit`/`sit_bench`/`bed_sleep`/battaniye-yorgan örtüsü akışlarına bağlanır; oturma noktası/yonü hesaplanır, çoklu oturma ve yatak örtüsü overlay'leri uygulanır.
- **Özelleştirme:** İç mekân CC0/pending kayıtlarında `UNIFORM_ONLY` kısıtı gerçek eksenlere açılır (kanepede genişlik/derinlik, masada bacak yüksekliği, yatakta ölçü); desen/kumaş malzeme bölgeleri ve renk varyasyonları eklenir; `capabilityForDecor` + `MaterialFinishCatalog` + `Farm3DMaterialOverrides` güncellenir.
- **Testler:** Eksen sınırları, bölge malzemeleri, oturma/yatma noktası ve fallback testleri.

### Entegrasyon Faz 4 — Kalan etkileşimler, optimizasyon ve performans doğrulaması

- **Kapsam:** Mutfak/banyo aksesuarları (bathtub→küvet akışı opsiyonel alternatif, banyo lavabo/ayna), dekoratif/oyuncak/çiftlik öğeleri (`chest`, `box`, `campfire`, `od_*`, `survival_*`), yemek/kitchen eşyaları.
- **Optimizasyon:** Görünürlük/mesafe far culling, GLB örnekleme paylaşımı, cache pin/trim dengesi, büyük iç mekân modellerinde gerekirse decimation; APK boyutu ve CPU LRU 48 MiB bütçe ölçümü.
- **Testler:** Kapsam envanteri (142+280 modelin her biri en az bir dinamiğe veya bilinçli "dekor" sınıfına bağlı), bütçe/pivot denetimi, regresyon paketi.

### Entegrasyon Faz 5 — Dokümantasyon, lisans durumu ve cihaz doğrulama listesi

- `AVLU_PROGRESS.md`, `AVLU_ASSETS.md`, `docs/AVLU-YENI-PAKETLER-PLANI.md` güncellemeleri; 280 modelin `unverified` durumunun korunduğunun doğrulanması.
- Emülatör/cihaz görsel kabul listesi: kapı/pencere ekleme-açma-kapama-özelleştirme, buzdolabı/dolap kapakları, mobilya oturma/yatma/özelleştirme, performans (FPS/bellek).
- Yalnızca kullanıcı onayıyla dal merge/push (§3 protokolü).

#### §9 durum özeti (02.01.2027 — OpenCode)

| Faz | Durum | Kanıt / kapsam |
|---|---|---|
| Entegrasyon Faz 1 | ✅ TAMAM | 21 CC0 kapı/pencere açılış stili (`OpeningStyleCatalog`, `os=` token, menteşeli GLB); `main` `80f8b1e` |
| Entegrasyon Faz 2 | ✅ TAMAM | `OpenPropCatalog` (Faz 2: 31 spec) + `openPropIds` + runtime kapak bindirmesi + perdeler/lambalar; `main` `8d3e510` |
| Entegrasyon Faz 3 | ✅ TAMAM | `SeatingFurnitureCatalog` (50 GLB kimlik, 4 aile) + gerçek eksenler + `sit_bench`/`sleep` + GLB yorgan bindirmesi; `main` `a8f9a3c` |
| Entegrasyon Faz 4 | ✅ TAMAM | `chest`/`box`/`sk_barrel` LID (toplam 34 spec) + kapsam envanteri kilidi (139+279 kayıt) + bütçe/culling testleri; `main` `a572c8f` |
| Entegrasyon Faz 5 | ✅ KOD TAMAM (merge onayı bekliyor) | Bu bölüm + §10 cihaz kabul listesi + `AVLU_ASSETS.md` §16 + `Phase5LicenseStatusTest`; `main` sayıları: 52 suite → Faz 5 ile **53 suite / 345 test** |

**Korunan kısıtlar (Faz 5 doğrulaması, 02.01.2027):** 280 bekleyen lisans modeli `unverified` kalmaya devam ediyor — `model_sources/prepared_packs_2026_12/manifest.json` → `pendingLicenses` 5 paket (`cooking_assets` 130, `furniture` 23, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32), `license = "unverified"`; README "Lisans metni bekleyen paketler" tablosu aynı sayıları verir; kodda `PendingPackCatalog.kt` başlığı `unverified` semantiğini belgeler ve `PendingPackModelSpecs` tüm 280 spec'te `allowMaterialTint = false` tutar (Faz 5'te `Phase5LicenseStatusTest` ile kilitlendi). APK envanteri: **498 kök statik GLB + 70 aktör GLB = 568 GLB** (142 CC0 iç mekân + 280 bekleyen + 76 önceki + 70 aktör). Bütçeler: ≤12.000 üçgen, ≤512 px doku, 48 MiB CPU glTF LRU (HIGH).

---

## 10. Emülatör / cihaz görsel kabul listesi (Faz 5 — 02.01.2027)

> Otomatik testler mantık/katalog/bütçe tarafını kilitler; aşağıdaki **görsel/etkileşim kabul** maddeleri emülatör veya gerçek cihazda (streaming emülatör) elle doğrulanır. Referans commit'ler: Faz 1 `80f8b1e`, Faz 2 `8d3e510`, Faz 3 `a8f9a3c`, Faz 4 `a572c8f`.

### 10.1 Kapı ve pencereler (Faz 1)
- [ ] İnşa modu → Kapı Ekle / Pencere Ekle: `Klasik` + GLB stil pill'leri görünür; stil seçilince ölçüler modelin doğal boyutuna çekilir.
- [ ] Duvar açıklığına GLB kapı/pencere ekleme, seçme, taşıma, silme; eski parametrik stiller bozulmamış.
- [ ] Kapı açma/kapama animasyonu menteşe yönleri (sol/sağ, çift kapıda iki kanat ayrı menteşe) ve pencere kanat döndürme; hız/bitiş çizgisi parametrik ile aynı.
- [ ] Özelleştirme çubuğu: stil değiştirme (Klasik ↔ GLB), `Reset` ilk `wid`'yi korur, GLB stili bilgi notu görünür.
- [ ] GLB yüklenene kadar parametrik fallback çizilir (yavaş yükleme/eksik asset senaryosu).

### 10.2 Buzdolabı / dolap / cihaz kapakları (Faz 2 + Faz 4)
- [ ] `kitchen_fridge`, `refrigerator` çift kanat aç/kapat; `microwave` (sağ menteşe), fırınlar (`electric_oven`, `kitchen_oven`, `kitchen_oven_large`, `stove_oven`, `toaster_oven` — alt menteşe) kapak bindirmesi hizalı.
- [ ] `ufn_closet`, `short_closet`, `closet2`, `fur_closet`, `upper_cabinet`, `kitchen_cabinet1/2/small` kapakları; çekmeceler (`drawer_1/2/3/5`, `kitchen_*_drawers`) öne kayma.
- [ ] `cooler_box`, `chest`, `box`, `sk_barrel` üst kapak (arka menteşe): "…Aç/Kapat" balonu, koyu iç panel + kalkan kapak; kapanınca GLB'nin kendi kapağı görünür.
- [ ] `retro_fridge` eski global akışını (`fridgeOpen`) koruyor; `openPropIds` yeniden bağlanma sonrası kalıcı.
- [ ] Lambalar (`light_stand1/2`, `lamp2`, `floor_lamp`, `lamp_post`): "Yak/Söndür", gece ışık küresi + point-light; varsayılan kapalı.
- [ ] Perdeler (`curtains_single/double`): aç/kapat taşma (bunch) animasyonu, rod sabit.

### 10.3 Mobilya oturma / yatma / özelleştirme (Faz 3)
- [ ] Kanepeler (`ufn_sofa`, `sofa_long/double`, `couch_*`, `fur_sofa`) ve sandalye/tabure/banklar (`ufn_chair`, `uhi_chair_1`, `od_bench`, `fur_stool`…): "Otur" pill'i → `sit_bench` pozu; karakter oturma yüzeyine hizalı (ayaklar zeminde, kalça yüzeyde).
- [ ] Yataklar (`bed_double`, `uhi_bed_king`, `fur_bed_king`, `bed`, `bedroll*`): "Uyu" → `sleep` pozu, yastık yönü (−Z başlık) doğru; "Yorganı Ört/Aç" → runtime yorgan bindirmesi ayak→yastık yönünde kayıyor.
- [ ] Parametrik `double_bed`/`cozy_sofa`/`kitchen_chair` eski oturma/yorgan akışları bozulmamış (GLB'li görünümle uyumlu).
- [ ] Özelleştirme: oturma/yatak W+D eksenleri, masa W+H+D eksenleri (HEIGHT tüm gövdeyi ölçekler — beklenen trade-off); `Reset`; eksen dışı değerler clamp.
- [ ] `sleepbed` (dış mekân PROP) yatak ailesinde değil — oturma/yatma sunmuyor.

### 10.4 Genel / performans (Faz 2–4)
- [ ] Camp/meşale (`campfire`, `sp_bonfire`, `torch`, `wooden_torch`) gece ışığı.
- [ ] Aynı GLB'den çok örnek (ör. 20 sandalye + 20 saksı) → kare düşüşü yok; uzak öğeler mesafeye göre culling; bellek (Faz 2/3/4 `cachedModelCount`, `gpuBytes`) 48 MiB CPU / profil GPU bütçesi içinde.
- [ ] FPS: HIGH 60/60, BALANCED 60/30, LOW 30/20 hedefleri; FPS tavanı (30/60) ayarı çalışır.
- [ ] Prosedürel fallback: GLB'siz eski kayıtlar (`retro_fridge`, `bathroom_sink`, `bathtub` gövdeleri) aynen çalışıyor.

**Kabul kuralı:** 10.1–10.4 maddeleri cihazda tiklenmeden lisans/cihaz doğrulaması kapanmış sayılmaz; bulunan görsel sapmalar §9 faz commit'lerine atıfla yeni bir `AVLU_PROGRESS.md` kaydı açar.
