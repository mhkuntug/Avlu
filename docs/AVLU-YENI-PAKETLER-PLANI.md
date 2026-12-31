# Avlu — Yeni Model Paketleri: Envanter, Hazırlık ve Oyun Entegrasyon Planı

**Tarih:** 31 Aralık 2026  
**Kapsam:** `C:\Users\MHKun\Avlu ham\model\yeni modeller` altına indirilen 12 yeni varlık paketinin (~880 model) envanteri, lisans durumu, Avlu hazırlık hattına uyarlanması ve oyun içi entegrasyon planı.  
**Hazırlayan:** OpenCode (varlık hazırlama) — **oyun kodu/katalog entegrasyonu AI Studio'ya aittir.**  
**Durum:** Envanter + lisans taraması tamam; **Faz 1 (yiyecek & mutfak) hazırlandı ve doğrulandı: 433 GLB** (`model_sources/prepared_packs_2026_12/`) — 2 CC0 paket (303) + lisans metni bekleyen `cooking_assets` (130). **Kullanıcı kararı (31.12.2026):** 5 `unverified` paket kapsam dışı bırakılmaz; hazırlığa dahil edilir, lisans metni bulunmayanlar ayrı **liste** olarak işaretlenir ve lisans teyidine kadar APK'ya alınmaz. Faz 2–4 hazırlığı ve AI Studio entegrasyonu bekliyor. `model_sources/` APK'ya girmez.

İlgili belgeler: [AVLU_PROGRESS.md](../AVLU_PROGRESS.md) §39–§41 · [AVLU_GORSEL_GELISTIRME_README.md](../AVLU_GORSEL_GELISTIRME_README.md) §15 · [AVLU_ASSETS.md](../AVLU_ASSETS.md) §13 · G5–G7 veri sözleşmesi örneği: [AVLU-G5-G7-MODELLER.md](AVLU-G5-G7-MODELLER.md)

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

**Özet:** 12 kaynak, ~880 model dosyası. **597 model CC0 doğrulamalı**; **280 modelin lisans metni bekleniyor** (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32). **Kullanıcı kararı (31.12.2026):** lisans metni bekleyen 5 paket kapsam dışı değildir — hazırlığa dahil edilir, lisans metni bulunmayanlar ayrı listede (`manifest.pendingLicenses` + README) tutulur ve lisans teyidine kadar APK'ya alınmaz. Sketchfab tarzı rastgele sonekli kopyalar (ad sonunda `-abcdefgh` benzeri blok) içerik-hash ile karşılaştırılır: özdeş olan atılır, farklı olan `_2`, `_3` ile korunur (`cooking_assets` 22 kopya: hepsi farklı, 0 atıldı); Kenney adlarındaki tireler gerçek ad parçasıdır.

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

**APK boyutu uyarısı:** 880 modelin tamamı ~90–150 MiB tutar; hepsi APK'ya girmez. Her fazda AI Studio seçim yapar; `avlu_models/` toplamı G13 kalite profili ve 48 MiB CPU LRU bütçesiyle birlikte izlenir. `model_sources/prepared_packs_2026_12/` her zaman tam katalog olarak kalır.

## 4. Faz planı

### Faz 1 — Yiyecek ve mutfak (en yüksek oyun değeri; 433 model: 303 CC0 + 130 lisans metni bekleyen)

- **Kaynaklar:** `ultimate_food` (103), `kenney_food_kit` (200), `cooking_assets` (130, `unverified` — kapsamda, lisans metni bekliyor).
- **Hazırlık (OpenCode) — TAMAMLANDI (31.12.2026, 2 tur):** Blend→GLB + Kenney gömmesi; ham/pişmiş/yanmış varyant koruma; `food/` + `kitchen/` klasörleri. Çıktı `model_sources/prepared_packs_2026_12/` (**433 GLB**, 10.941.808 B; `food/` 236, `kitchen/` 197; 200 gömülü 512² JPEG q85 `colormap` + 130 gömülü 256×1 PNG `cook_ramp`; `cooking_assets` ×0.05; 2 decimated model; `manifest.json` + `VERIFY_REPORT.txt` `ERRORS: 0`), hat `tools/newpacks/run_packs.ps1 -Phase faz1`. Ayrıntı: §8.
- **AI Studio:** (1) tarif ↔ yemek modeli eşlemesi (`raw`/`cooked`/`burned` durumları ocak pişirme akışına), (2) tabak/tencere üstü 3D yemek gösterimi, (3) `Kitchen_Fridge`/dolap içi yemek yerleşimi (dekoratif), (4) katalog kayıtları + bütçe/pivot `validate()` testleri, (5) emülatör görsel kontrol listesi.

### Faz 2 — Mobilya ve iç mekân (G8; ~143 CC0 model)

- **Kaynaklar:** `ultimate_furniture` (20), `ultimate_house_interior` (123), `furniture` (23, `unverified` — kapsamda, lisans metni bekliyor).
- **Hazırlık (OpenCode):** Blend→GLB; `furniture/`, `bathroom/`, `interior/` klasörleri; `Bathroom_Bathtub` öncelikli.
- **AI Studio:** (1) `Bathroom_Bathtub`'ın mevcut küvet/soyunma akışındaki prosedürel modele alternatifi, (2) mutfak cihaz GLB'lerinin M5 tezgah token sistemiyle görsel eşleşmesi (yerleşim mantığı korunur), (3) mobilya katalog kayıtları + çarpışma + oturma noktaları (kanepe/sandalye) + `UNIFORM_ONLY` renk tint kuralları, (4) kitaplık/raf kitap dolguları, (5) testler + görsel kontrol.

### Faz 3 — Çiftlik yapıları (13 CC0 model)

- **Kaynaklar:** `farm_buildings`.
- **Hazırlık (OpenCode):** Blend→GLB; metre ölçek (barn ~6–10 m beklenir); `buildings/` klasörü; büyük modeller için bütçe/LOD notu.
- **AI Studio:** (1) dekor kataloğuna "çiftlik yapıları" grubu (Barn/SmallBarn/ChickenCoop/Silo/Windmill/Well), (2) mevcut çit sistemiyle `Fence` modellerinin karşılaştırması (çakışma varsa yalnız sahne dekoru olarak), (3) çarpışma/gölge/yerleştirme kuralları, (4) hayvan barınaklarıyla işlevsel bağlantı (opsiyonel, ayrı karar), (5) testler + görsel kontrol.

### Faz 4 — Dekor ve props seçkisi (~290 model aday; seçki yapılacak)

- **Kaynaklar:** `fantasy_props_megakit` (94), `medieval_village` (44), `outdoor_decorations` (52), `survival_kit` (43), `survival_pack` (32).
- **Stil onayı alındı (31.12.2026):** ortaçağ/fantasy parçalar (`medieval_village`, `fantasy_props_megakit`) seçkiye **dahil edilecek**. `unverified` paketler (`outdoor_decorations`, `survival_kit`, `survival_pack`) kapsamdadır; lisans metinlerini kullanıcı bulup yükleyecek, o zamana kadar hazırlıkta `unverified` + liste olarak işaretlenir ve APK'ya girmez.
- **Hazırlık (OpenCode):** onaylanan seçki kadar GLB; `decor/` + `props/` klasörleri.
- **AI Studio:** dekor kataloğu genişletme, çarpışma, gölge, seçim halkası; `GardenCatalog` gruplaması.

## 5. AI Studio görev listesi (özet)

1. Her fazda: `Farm3DModelCatalog` + ilgili kataloglara (`GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`) kayıt; `validate()` + `inspectPreparedAsset` bütçe/pivot denetimi; prosedürel fallback'ler korunur.
2. Yemek sunumu özelliği (Faz 1): pişirme durumu modelleri + tabak yerleşimi.
3. Banyo/mutfak cihaz görsel yükseltmeleri (Faz 2; prosedürel mantık korunarak).
4. Mobilya etkileşimleri: oturma, çarpışma, özelleştirme tint'leri (Faz 2).
5. Yapı/dekor yerleştirme + çit çakışma denetimi (Faz 3–4).
6. Testler: her faz için Robolectric katalog testleri; `avlu_models/` toplam boyut ve CPU LRU bütçesi izleme; emülatör/cihaz görsel kabul listesi.
7. APK'ya yalnız **lisansı doğrulanmış (CC0 metni arşivde/lisans klasöründe olan)** paketlerden GLB alınır; `unverified` paketler hazırlık kataloğunda (`model_sources/prepared_packs_2026_12/`) kalır, `manifest.pendingLicenses` + README'de **lisans metni bekleyenler listesinde** gösterilir ve lisans teyidine kadar APK'ya alınmaz.

## 6. Açık kararlar / engeller

| Konu | Sahip | Not |
|---|---|---|
| 5 paketin lisans metni (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) | Kullanıcı | **Kapsam içi** (31.12.2026 kararı: kapsam dışı bırakılmaz). Kullanıcı lisans metinlerini bulup yükleyecek; teyit öncesi APK'ya model girmez, listede bekler. `cooking_assets` hazırlığı tamamlandı (Faz 1, 130 GLB, `unverified`), diğerleri Faz 2/4'te hazırlanacak |
| Faz 4 stil seçkisi (fantasy/ortaçağ uyumu) | Kullanıcı | **Onaylandı (31.12.2026):** ortaçağ/fantasy parçalar seçkiye dahil edilecek; yalnız lisans metni bekleniyor |
| Faz 1 entegrasyonu (433 GLB hazır; APK'ya uygun 303 CC0 model) | AI Studio | `model_sources/prepared_packs_2026_12/` (`food/` 236, `kitchen/` 197) katalog kayıtları + testler + emülatör görsel kontrolü. `cooking_assets` (130) lisans metni gelene kadar **APK'ya alınmaz** |
| Prop/yapı bütçe eşikleri (yapılar için >12k üçgen?) | AI Studio | Öneri: dekor/mobilya 12k/512px/6MiB; yapılar ayrı |
| Faz sırası onayı | Kullanıcı | Öneri: 1 (yemek) → 2 (mobilya) → 3 (yapılar) → 4 (dekor) |

## 7. Yeniden üretim

- Açma + envanter: `tools/newpacks/extract_packs.ps1 -SourceRoot "C:\Users\MHKun\Avlu ham\model\yeni modeller" -Workspace %TEMP%\opencode\newpacks` ardından `inspect_glb_packs.py --extract ... --out inventory.json`.
- Hazırlık hattı: `tools/newpacks/run_packs.ps1 -Phase faz1` (`-SkipExport` mevcut Blender/decimation çıktılarını kullanır ve `work\decimated\cooking_assets\summary.json` arar; `-SourceRoot` verilirse önce `extract_packs.ps1` çalışır). Sıra: `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → `%TEMP%\opencode\newpacks\work\blender\ultimate_food\*.glb`) → `blender_decimate.py` (Blender 4.2 `Decimate`, 12.000 üçgen üstü `cooking_assets` GLB'leri → `%TEMP%\opencode\newpacks\work\decimated\cooking_assets\*.glb` + `summary.json`; 2 dosya, ~0,7 s) → `prepare_packs.py` → `verify_packs.py` (`VERIFY_REPORT.txt`; hata varsa çıkış kodu 1).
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
- **Lisans durumu:** `cooking_assets` `unverified` (`manifest.licenses.cooking_assets`, `manifest.pendingLicenses.cooking_assets`, kayıt başına `license: "unverified"`, README'deki "Lisans metni bekleyen paketler" tablosu). Kaynak arşivde lisans metni yok; kullanıcı bulup yükleyene kadar **APK'ya alınmaz**, hazırlık kataloğunda kalır. Tüm 5 bekleyen paket: `furniture` 23 (Faz 2), `cooking_assets` 130 (Faz 1, hazır), `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32 (Faz 4).
- **Dal / sonraki adım:** `codex/avlu-newpacks-faz1-ca` → `main` merge + push. Sonraki: AI Studio Faz 1 entegrasyonu (lisansı doğrulanmış 303 CC0 model; CA lisans gelince); OpenCode Faz 2 (`ultimate_furniture` 20 + `ultimate_house_interior` 123 + `furniture` 23 → `furniture/`, `bathroom/`, `interior/`).
