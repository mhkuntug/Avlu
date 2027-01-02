# Avlu — Varlık, Lisans ve Entegrasyon Kaydı

**Başlangıç:** 26 Aralık 2026  
**Güncelleme:** 30 Aralık 2026 (G4: `76` kök GLB [`26/68` MegaKit + `42/102` Ultimate Crops + `8` G3/Part 1], G5–G7: `70/70` CC0 GLB -> toplam **146 GLB, `32.135.832 B`**; G2: **22/30** aktif `.webp`, `877.378 B`)  
**Referanslar:** [Görsel gelişim rehberi](AVLU_GORSEL_GELISTIRME_README.md) · [İlerleme ve devir kaydı](AVLU_PROGRESS.md) · [G2 teknik kaydı](docs/AVLU-G2-TEXTURES.md) · [G3 teknik kaydı](docs/AVLU-G3-GLTF.md) · [G4 teknik kaydı](docs/AVLU-G4-NATURE.md) · [G4 Part 2 kaydı](docs/AVLU-G4-PART2-MODELS.md) · [G5–G7 model kaydı](docs/AVLU-G5-G7-MODELLER.md)

Bu dosya AI Studio, Antigravity ve GPT/Codex'in aynı varlıkları yanlışlıkla yeniden indirmesini veya farklı lisans/formatlarla tekrar eklemesini önlemek için ortak envanterdir. Proje içindeki gerçek dosyalar, güncel katalog ve lisans metinleri esas alınır. **Kalıcı protokol:** her rapordan önce bu dosyaya envanter/lisans kaydı yazılır; doğrulanmamış lisans durumu asla “doğrulandı” olarak işaretlenmez.

## 1. Seçim ölçütleri

- Görsel öncelik **hand-painted**; uyum ve verimlilik gerektiğinde **soft stylized** veya uyumlu yarı gerçekçi varlık kullanılabilir.
- Doğal sıcak Anadolu/Akdeniz ve masalsı öğeler (`AVLU_GORSEL_GELISTIRME_README.md` §3), orta detay, mobil performans.
- Ücretsiz, ticari kullanıma ve oyun içinde dağıtıma izin veren lisans (**CC0 tercih edilir**; gerekirse atıf yapılabilir).
- Mevcut `vColor.rgb * surface.rgb` tint modeli nedeniyle `MaterialFinishCatalog` renkleriyle kullanılan dokuların **yüksek parlaklıklı nötr gri / açık nötr albedo** olması kritik gereksinimdir (koyu kahve/koyu renkli doku koyu boyayla çarpılınca aşırı kararır).
- Teknik format: Kare, **tam opak (alpha=255)**, **seamless (dikişsiz)**, **WebP (kayıpsız/yüksek kalite) veya PNG**. Yükleyici kaynağı `248x248` iç + 4 px dikişsiz gutter olarak `256x256` atlas tile'ına hazırlar; bu nedenle `256x256` dosya boyutu tam çözünürlük kabul edilir (daha büyük kaynak APK/decode maliyeti dışında kazanç sağlamaz).

## 2. Paket adayları

| ID | Tür | Aday / kaynak | Lisans veya kapsam notu | Durum |
|---|---|---|---|---|
| TEX-01 | Texture Pack | [StylizedTextures](https://stylizedtextures.com/browse) | [Koşullar](https://stylizedtextures.com/terms): ücretsiz dokular aksi belirtilmedikçe CC0; Patreon kaynak dosyaları ayrı koşullarda olabilir. Yalnızca temel albedo (`BaseColor`/`Diffuse`) haritaları yeterlidir. | **Kısmen kullanıldı (10 aktif / 30 slot)** — `wood.webp` kalas deseni nedeniyle §11.2'de kaldırıldı; lisans teyidi bekliyor (`unverified`) |
| TEX-02 | Texture Pack (alternatif/ek) | [Poly Haven](https://polyhaven.com/textures) / [AmbientCG](https://ambientcg.com/) | Tamamı **CC0**, yüksek kaliteli dikişsiz dokular. Soft-stylized/hand-painted uyumu için renk/kontrast yumuşatılarak Avlu'ya uyarlanabilir. | Aday — eksik **8/30** slot (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`, `wood_cathedral`, `wood_pine`, `plastic`) ve `unverified` dokuların CC0 değişimi için önerilir |
| ENV-01 | Çevresel 3D modeller | [Quaternius Ultimate Stylized Nature](https://quaternius.com/packs/ultimatestylizednature.html) (ham kaynak: `model_sources/Ultimate_Stylized_Nature/`) | `License.txt`: **CC0 1.0 Universal** (metinde "Ultimate Platformer Pack by @Quaternius" yazıyor; Quaternius paketleri CC0). Ağaç/çalı/çiçek/çim glTF'leri (`glTF-20261228T115723Z-1-001/glTF/`); kayada yalnızca `Rocks.jpg` var, kaya glTF'i yok. | **Kısmen kullanıldı (G4: 7 model)** — `maple_tree`, `birch_tree`, `dead_tree`, `flowering_bush`, `leafy_bush`, `wildflower_clump`, `grass_tuft` (`docs/AVLU-G4-NATURE.md`) + 5 CC0 doğa dokusu |
| CHAR-01 | Character Pack | [Quaternius Universal Base Characters](https://quaternius.com/packs/universalbasecharacters.html) + Modular Outfits Fantasy | `licenses/base_characters_License.txt` ve `licenses/outfits_License.txt`: **CC0 1.0 Universal**. | **Lisans doğrulandı · Entegre (G5–G7)** — 2 gövde, 16 saç/kaş/sakal, 4 tam + 26 modüler kıyafet (`docs/AVLU-G5-G7-MODELLER.md`) |
| ANIM-01 | Animation Pack | [Quaternius Universal Animation Library 1 & 2](https://quaternius.com/packs/universalanimationlibrary.html) | `licenses/anim_lib_1_License.txt` ve `licenses/anim_lib_2_License.txt`: **CC0 1.0 Universal**. | **Lisans doğrulandı · Entegre (G5–G7)** — `ual1_standard`, `ual2_standard` (86 in-place klip) + `mannequin_f` (`docs/AVLU-G5-G7-MODELLER.md`) |
| PROP-01 | Mobilya / dekor | Henüz seçilmedi | Dinamik boyutlandırmaya uygun mevcut, modüler veya hazır modeller. | Araştırılacak |
| UI-01 | UI / GUI Pack | Henüz seçilmedi | Krem/yeşil cottagecore, hafif şeffaf; mevcut menü biçimine uyarlanabilir. | Araştırılacak |
| ICON-01 | Icon Pack | Henüz seçilmedi | Renkli çizim; GUI ve kataloglarla uyum. | Araştırılacak |

## 3. G2 Doku İhtiyaç Listesi ve İndirme Gereksinimleri

Hedef klasör: `app/src/main/assets/avlu_textures/`  
Dosya adı kuralı: Aşağıdaki **tam dosya adı** + `.webp` (tercih edilen) veya `.png`.

> **Not:** `PLAIN`, `FOLIAGE`, `WATER`, `SKIN`, `HAIR`, `GLASS`, `FROSTED_GLASS` malzemeleri şeffaflık, animasyon ve Fresnel nedeniyle G2 atlasında doku gerektirmez; shader-tabanlı kalır.  
> **Güncel durum (30.12.2026):** `Farm3DTextureAtlas` toplam **30 slot** (`MAX_SLOTS = 32`; aşağıda listelenen 25 slot + `rock`, `birch_bark`, `pine_bark`, `palm_bark`, `maple_bark` CC0 doğa slotları) içerir. İlk G2 (11), doğa (5) ve Part 2 (11) sonrası §11.2'de 5 uyumsuz doku (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`) kaldırıldığı için aktif set **22/30 `.webp` (`877.378 B`)**'dir; eksik **8/30** slot için prosedürel shader fallback'i çalışır. Aşağıdaki tablolar ilk G2 (27.12.2026) anlık kaydıdır; güncel dosya ve lisans durumu için **§4.1 ve §11.2** esas alınır.

### Öncelik 1 (Tier 1 — Sahne ve Yapı Omurgası: 8 doku -> `1024x512` atlas, 2 MiB VRAM)

Oyunda en sık görülen ve dünyayı hemen dönüştürecek 8 temel yüzey (tamamı eklendi):

| Dosya adı (`.webp`/`.png`) | Kod içi kullanım | Renk / Albedo kuralı | İstenen görsel karakter | G2 durumu (27.12.2026) |
|---|---|---|---|---|
| `wood` | 130+ yer (mobilya, kapı, çit, kiriş) | **Nötr açık gri (ort. %82–90 parlaklık)** — tüm `MaterialFinishCatalog` ahşap renkleriyle çarpılır | Yumuşak hand-painted doğal ahşap damarı | **Eklendi** — `Stylized_Wood_Planks_002` (ort. %87) |
| `grass` | Tüm bahçe/orman zemini | Açık nötr gri veya G2'de vertex yeşili nötrlenirse zeytin/adaçayı hand-painted | Çimen öbekleri, yumuşak çayır dokusu | **Eklendi** — `Stylized_Grass_002` (ort. %86) |
| `soil` | Tarla parselleri, dikim yatakları | Açık-orta nötr (veya kahve albedo + nötr vertex) | Hafif kesekli, sıcak verimli bahçe toprağı | **Eklendi** — `Stylized_Dry_Mud_001` (ort. %85) |
| `stone` | Duvarlar, bahçe yolları, temel | **Nötr açık gri** (`MaterialFinishCatalog` taş tonlarıyla uyumlu) | Anadolu/Akdeniz yontma/kırma taş örgü | **Eklendi** — `Stylized_Stone_Wall_001` (ort. %86) |
| `plaster` | Ev dış ve iç duvarları (Anadolu/Akdeniz sıva) | **Nötr beyaz/açık gri** (duvar boyası renklerini bozmaz) | Sıcak el sıvası, hafif mala dokusu | **Eklendi** — `Stylized_Bricks_002` (ort. %92) |
| `roof` | Ev ve ahır kiremit çatıları | Açık nötr veya sıcak kiremit (vertex rengi ile uyumlu) | Akdeniz oluklu / balık sırtı kiremit | **Eklendi** — `Stylized_Roof_Tiles_001` (ort. %86) |
| `brick` | Şömine, bahçe duvarı, fırın, çatı/cephe | Açık nötr veya sıcak pişmiş tuğla | Derzli sıcak kil tuğla örgü | **Eklendi** — `Stylized_Bricks_001` (ort. %86) |
| `tile` | Banyo, mutfak, veranda zemini | **Nötr açık gri** (seramik/zemin renk seçimleri için) | Hafif derzli kare seramik/karo | **Eklendi** — `Stylized_Tiles_001` (ort. %88) |

### Öncelik 2 (Tier 2 — İç Mekân ve Mobilya Zenginliği: +8 doku -> toplam 16, `1024x1024`, 4 MiB VRAM)

| Dosya adı (`.webp`/`.png`) | Kod içi kullanım | Renk / Albedo kuralı | İstenen görsel karakter | G2 durumu (27.12.2026) |
|---|---|---|---|---|
| `fabric` | Koltuk, yatak, perde, halı, kıyafet (50+ yer) | **Nötr açık gri** | Yumuşak dokuma keten / pamuk kumaş | **Eksik** — kaynak sette kumaş dokusu yok |
| `painted_wood` | Dolaplar, pencere çerçeveleri, boyalı mobilya (26 yer) | **Nötr çok açık gri (%88–95)** | İnce fırça izli saten boyalı ahşap | **Eksik / uyumsuz** — adaylar panel/kalıt desenli (§4.3) |
| `metal` | Menteşe, kulp, lamba, fener, boru (126 yer) | **Nötr açık gri** | İnce fırçalanmış metal yüzeyi | **Eksik** — kaynak sette metal dokusu yok |
| `ceramic` | Küvet, lavabo, saksı, kupa (34 yer) | **Nötr çok açık gri (%90–96)** | Pürüzsüz sırlı seramik mikrodoku | **Eksik** — kaynak sette seramik yok |
| `flagstone` | Bahçe yürüyüş taşları | Açık nötr gri | Yosunlu/doğal kayrak bahçe taşı | **Eklendi** — `Stylized_Stone_Floor_005` (ort. %86) |
| `wicker_straw` | Sepet, veranda mobilyası, saman balyası | Açık sıcak nötr | Örgü hasır / saman lifi | **Eklendi** — `Stylized_Thatched_Roof_003` (ort. %87; saz dokusu) |
| `concrete` | İç mekân temel döşemesi | Nötr açık gri | Pürüzsüz malalanmış beton | **Eksik / uyumsuz** — kaynakta düz beton yok (§4.3) |
| `wallpaper` | Oda duvar kağıdı | **Nötr açık gri** | İnce dokulu çizgili / keten duvar kağıdı | **Eksik** — kaynak sette duvar kağıdı yok |

### Öncelik 3 (Tier 3 — Özelleştirme Kataloğu İnce Detayları: +9 doku -> toplam 25, `2048x1024`, 8 MiB VRAM)

`MaterialFinishCatalog` alt türlerini birbirinden iyice ayırmak için (yalnızca 1'i eklendi):

| Dosya adı (`.webp`/`.png`) | Renk / Albedo kuralı | İstenen görsel karakter | G2 durumu (27.12.2026) |
|---|---|---|---|
| `wood_cathedral` | Nötr açık gri | Ceviz/Maun/Bal meşe için kavisli hareli ahşap damarı | **Eksik / uyumsuz** — kaynak ahşaplar kalas/panel desenli (§4.3) |
| `wood_pine` | Nötr açık gri | Huş/Çam/Dişbudak için düz İskandinav damar + hafif budak | **Eksik / uyumsuz** — kaynak ahşaplar kalas/panel desenli (§4.3) |
| `leather` | Nötr açık gri | Eyer, bot, kemer için pütürlü deri | **Eksik** — kaynak sette deri yok |
| `plastic` | Nötr çok açık gri | Mat/saten kalıp plastik için ultra ince mikro-pütür | **Eksik** — kaynak sette plastik yok |
| `velvet` | Nötr açık gri | Zümrüt/bordo kadife için yumuşak hav dokusu | **Eksik** — kaynak sette kadife yok |
| `marble` | Nötr açık gri | Beyaz mermer, traverten, granit için akışkan damar | **Eksik** — kaynak sette mermer yok |
| `bark` | Nötr açık gri | Ağaç gövdeleri için dikey yarıklı kabuk | **Eklendi** — `Stylized_Bark_001` (ort. %85) |
| `metal_matte` | Nötr açık gri | Dövme/toz boya demir için kumlanmış pütür | **Eksik** — kaynak sette metal yok |
| `metal_polished` | Nötr çok açık gri | Krom/pirinç/bakır için ince parlak çizgi | **Eksik** — kaynak sette metal yok |

## 4. Gerçek varlık envanteri

### 4.1 G2 üretim + CC0 doğa + G2 Part 2 dokuları — `app/src/main/assets/avlu_textures/` (aktif 22 dosya, 877.378 bayt = 856,8 KiB)

Tüm dosyalar **256×256, 8-bit nötr gri, tam opak (alpha=255), kayıpsız WebP (VP8L)**, dikişsiz (kenar farkı = 0). İlk 11 G2 dokusunun orijinal 4096×4096 kaynakları yerel `C:\Users\MHKun\Downloads\texture_sources\` klasöründe kaldığı için bu çalışma alanına yüklenmemiştir; 5 doğa yüzeyi `model_sources/Ultimate_Stylized_Nature/` (**CC0-1.0**) kaynaklarından, son 11 Tier 2/3 yüzeyi ise `texture_sources/` (`licenseState: unverified`) ham kaynaklarından türetilmiştir. **Not (30.12.2026, §11.2):** Aşağıdaki 27 satırdan 5 uyumsuz doku (`wood.webp`, `painted_wood.webp`, `metal.webp`, `ceramic.webp`, `wallpaper.webp`) APK'dan kaldırılıp prosedürel fallback'e döndürülmüştür; aktif toplam **22 `.webp` / `877.378 B`** (17 `unverified` + 5 `CC0-1.0`).

| Proje dosyası | Materyal (ID) | Kaynak dosya | Kaynak ort./ss parlaklık | Son ort./ss parlaklık (0–255 min–maks) | Lisans / kaynak | Durum |
|---|---|---|---|---|---|---|
| `wood.webp` (47.714 B) | `WOOD` (3) | `Stylized_Wood_Planks_002_basecolor.png` | 0,317 / 0,079 | **0,870** / 0,058 (152–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `grass.webp` (49.836 B) | `GRASS` (1) | `Stylized_Grass_002_color.png` | 0,358 / 0,038 | **0,860** / 0,062 (154–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `soil.webp` (49.690 B) | `SOIL` (2) | `Stylized_Dry_Mud_001_color.png` | 0,276 / 0,031 | **0,850** / 0,060 (138–253) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `stone.webp` (48.828 B) | `STONE` (4) | `Stylized_Stone_Wall_001_basecolor.png` | 0,287 / 0,026 | **0,860** / 0,060 (135–250) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `plaster.webp` (39.274 B) | `PLASTER` (8) | `Stylized_Bricks_002_color.png` | 0,416 / 0,020 | **0,920** / 0,030 (171–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `roof.webp` (40.074 B) | `ROOF` (6) | `Stylized_Roof_Tiles_001_basecolor.png` | 0,343 / 0,084 | **0,860** / 0,060 (152–251) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `brick.webp` (48.510 B) | `BRICK` (14) | `Stylized_Bricks_001_color.png` | 0,396 / 0,058 | **0,860** / 0,060 (141–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `tile.webp` (46.358 B) | `TILE` (5) | `Stylized_Tiles_001_basecolor.png` | 0,316 / 0,032 | **0,880** / 0,052 (151–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `flagstone.webp` (49.588 B) | `FLAGSTONE` (16) | `Stylized_Stone_Floor_005_basecolor.png` | 0,279 / 0,030 | **0,860** / 0,060 (146–253) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `wicker_straw.webp` (48.068 B) | `WICKER_STRAW` (20) | `Stylized_Thatched_Roof_003_basecolor.png` | 0,467 / 0,083 | **0,870** / 0,055 (150–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `bark.webp` (49.816 B) | `BARK` (21) | `Stylized_Bark_001_basecolor.png` | 0,387 / 0,113 | **0,850** / 0,062 (146–252) | Doğrulanmadı* | Entegre; Robolectric testi güncellendi |
| `rock.webp` (28.206 B) | `ROCK` (32) | `Ultimate_Stylized_Nature/.../Rocks.jpg` | Dikiş onarıldı (37/43→0) | **0,865** / 0,058 (172–252) | **CC0-1.0** (`License.txt`) | Entegre; `Doğa Dokuları` + çakıl + testler |
| `birch_bark.webp` (21.080 B) | `BIRCH_BARK` (33) | `Ultimate_Stylized_Nature/.../BirchTree_Bark.jpg` | Opak kabuk | **0,875** / 0,058 | **CC0-1.0** (`License.txt`) | Entegre; `Doğa Dokuları` + testler |
| `pine_bark.webp` (25.496 B) | `PINE_BARK` (34) | `Ultimate_Stylized_Nature/.../PineTree_Bark.jpg` | Opak kabuk | **0,855** / 0,056 | **CC0-1.0** (`License.txt`) | Entegre; `Doğa Dokuları` + selvi gövde + testler |
| `palm_bark.webp` (25.210 B) | `PALM_BARK` (35) | `Ultimate_Stylized_Nature/.../PalmTree_Trunk.jpg` | Opak gövde | **0,865** / 0,058 | **CC0-1.0** (`License.txt`) | Entegre; `Doğa Dokuları` + testler |
| `maple_bark.webp` (28.434 B) | `MAPLE_BARK` (36) | `Ultimate_Stylized_Nature/.../MapleTree_Bark.jpg` | Opak kabuk | **0,860** / 0,058 | **CC0-1.0** (`License.txt`) | Entegre; `Doğa Dokuları` + meşe gövde + testler |
| `fabric.webp` (40.894 B) | `FABRIC` (7) | `texture_sources/fabrics/Fabric087_1K-JPG_Color.jpg` | 0,688 / 0,071 | **0,880** / 0,048 (141–245) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `metal.webp` (36.480 B) | `METAL` (11) | `texture_sources/metals/metal_plate_diff_1k.jpg` | 0,199 / 0,044 | **0,880** / 0,046 (174–250) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `painted_wood.webp` (38.218 B) | `PAINTED_WOOD` (19) | `texture_sources/wood/PaintedWood008A_1K-JPG_Color.jpg` | 0,523 / 0,019 | **0,900** / 0,038 (119–253) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `ceramic.webp` (32.790 B) | `CERAMIC` (18) | `texture_sources/walls/rounded_square_tiled_wall_diff_1k.jpg` | 0,472 / 0,075 | **0,900** / 0,042 (192–250) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `concrete.webp` (45.934 B) | `CONCRETE` (22) | `texture_sources/walls/granular_concrete_diff_1k.jpg` | 0,404 / 0,022 | **0,870** / 0,048 (134–252) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `wallpaper.webp` (35.550 B) | `WALLPAPER` (15) | `texture_sources/fabrics/fabric_pattern_07_col_1_1k.jpg` | 0,403 / 0,182 | **0,910** / 0,036 (197–249) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `leather.webp` (46.374 B) | `LEATHER` (17) | `texture_sources/fabrics/brown_leather_albedo_1k.jpg` | 0,199 / 0,017 | **0,865** / 0,048 (168–250) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `velvet.webp` (43.450 B) | `VELVET` (27) | `texture_sources/fabrics/velour_velvet_diff_1k.jpg` | 0,292 / 0,010 | **0,870** / 0,038 (170–248) | Doğrulanmadı* | Entegre; G2 Part 2 + testler (`1024×985` merkez kırpımlı) |
| `marble.webp` (45.102 B) | `MARBLE` (28) | `texture_sources/marble/Marble016_1K-JPG_Color.jpg` | 0,245 / 0,067 | **0,910** / 0,046 (171–253) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `metal_matte.webp` (28.268 B) | `METAL_MATTE` (30) | `texture_sources/metals/Metal009_1K-JPG_Color.jpg` | 0,582 / 0,013 | **0,880** / 0,036 (181–247) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |
| `metal_polished.webp` (28.888 B) | `METAL_POLISHED` (31) | `texture_sources/metals/Metal011_1K-JPG_Color.jpg` | 0,627 / 0,018 | **0,920** / 0,032 (180–249) | Doğrulanmadı* | Entegre; G2 Part 2 + testler |

\* **Lisans doğrulanmadı:** İlk 11 `Stylized_*` kaynağı (`C:\Users\MHKun\Downloads\texture_sources\`) ile G2 Part 2 kapsamında eklenen 11 `texture_sources/` kaynağı (`licenseState: unverified`) için lisans dosyası/teyit bulunmamaktadır; toplam **22 doku** dış dağıtım/ticari yayın öncesi teyit edilmelidir. Ortadaki 5 doğa yüzeyi ise paketteki `License.txt` uyarınca **CC0-1.0**'dır.

**Atlas / bellek etkisi:** 27 tile `8×4` = `2048×1024` RGBA atlas içine yerleşir → **8 MiB VRAM** (`MAX_SLOTS = 32`, 5 boş slot kaldı; LUT `64` texel). APK varlık toplamı **1.068.130 bayt (1.043,1 KiB ≈ 1,02 MiB)** (+421.948 B).

**Çalışma alanında bulunup bilerek eklenmeyenler:** `Ultimate_Stylized_Nature` içindeki 9 şeffaf yaprak/çiçek sprite kartı (`*_Leaves.png`, `Flowers.png`, `Bush_Leaves.png` alpha-cutout GLB dokularıdır), `Grass.png` (dikey ot bıçağı gradyanı, düz zemin döşemesi için `grass.webp` kullanılıyor) ve `NormalTree_Bark.jpg` (`maple_bark.webp` ile benzer ve 17. tile `2048×1024` = 8 MiB VRAM sınırını aşacağı için 16 slotta bırakıldı).

**G2'de kaldırılan varlık:** G1'in debug-only teknik örneği `app/src/debug/assets/avlu_textures/wood.png` (G1-DEMO-WOOD) kaldırıldı; `docs/AVLU-G1-TEXTURES.md`'deki G2 planına uygun olarak üretim `wood.webp` dosyası onun yerini aldı.

**Durumlar:** Aday · İndirildi · Lisans doğrulandı · Optimize edildi · Entegre · Test edildi · Kullanılmayacak.

### 4.2 G2 dönüştürme hattı (özet)

1. **Okuma:** 4096×4096 (1 kaynak 2048×2048) orijinal PNG'ler yalnızca okunur, değiştirilmez.
2. **Ölçekleme:** 4 kademeli 2×2 box (average) indirme → `256×256` (periyodik sınırları korur; 4096→256 birebir 16× oran).
3. **Nötrleştirme:** BT.709 luminance → saf gri (R=G=B). Böylece `vColor.rgb * surface.rgb` çarpımında `MaterialFinishCatalog` tonları, mevsim/kar/gece tintleri ve mevcut vertex renkleri (örn. `ROOF_TERRA=0xB8593E`, wicker `0xDFBD68`) korunur.
4. **Dikiş onarımı:** Her dokuda kozinüs ağırlıklı periyodik gradyan düzeltmesi (satır/sütun) uygulanır; son 256 px haritada sol-sağ ve üst-alt kenar farkı **0**'dır. Kaynağında belirgin dikiş olanlar (`Tiles_001` 3,59/2,36; `Bricks_002` 0,67/3,54; `Stone_Wall_001` 0,80/2,32; `Roof_Tiles_001` 0,33/2,12; `Wood_Planks_002` 0,87/1,72) bu adımla giderilmiştir.
5. **Parlaklık/kontrast normalizasyonu:** Hedef ort./ss değerine ortalama-koruyan ölçekleme + yumuşak doygunluk (soft-knee; 0,30–0,992 aralığı, sert kırpma yok). Son ortalamalar %85–92, ss 0,030–0,062.
6. **Kodlama:** Headless Chrome canvas → **kayıpsız WebP (VP8L)**, 256×256. Chrome'da geri çözme doğrulaması: tüm dosyalarda maksimum piksel hatası 0, sapma yok.
7. **Görsel kontrol:** 2×2 döşeme önizlemeleri, kontrastı güçlendirilmiş dikiş önizlemeleri ve örnek vertex renkleriyle tint simülasyonu yapıldı (bkz. `docs/AVLU-G2-TEXTURES.md`).

### 4.3 Kalan eksik slotlar (3/25 — fallback prosedürel shader)

| Slot | Tier | Durum | Gerekçe / kaynaktaki durum | Öneri |
|---|---|---|---|---|
| `wood_cathedral` | 3 | Eksik | `texture_sources/wood/` içindeki `Planks005` kalaslı döşeme, kavisli ceviz/maun hareli damar vermiyor | TEX-03 CC0 ceviz/mahogany damar |
| `wood_pine` | 3 | Eksik | Düz İskandinav çam damarı veren temiz kaynak yok | TEX-03 CC0 çam/huş damar |
| `plastic` | 3 | Eksik | `texture_sources/` içinde plastik/mikro-pütür kaynağı yok | TEX-03 CC0 plastik |

G2 Part 2 ile doldurulan **11 eski eksik slot:** `fabric`, `painted_wood`, `metal`, `ceramic`, `concrete`, `wallpaper`, `leather`, `velvet`, `marble`, `metal_matte`, `metal_polished` (tümü `licenseState: unverified`).

**Kaynakta bulunup kullanılmayan diğer adaylar:** `Bricks_004` (yosunlu taş, dikiş oranı 1,89/8,65 → uyumsuz), `Stone_Wall_002_height` (height map, albedo değil), `Roof_Tiles_002` / `Stone_Column_001` / `Tiles_003` / `Wood_Tiles_001` / `Wood_Shingles_002` (mavi/yeşil tonlu, stil olarak daha uzak; nötr griye çevrilse bile `roof`/`tile` için seçilen adaylardan zayıf), `Crate_001` / `Wood_Fence_001` (sahne propu/çit paneli, tekrarlanamaz düzen), `Bricks_005` / `Substance_graph_basecolor` (alternatif tuğla; `Bricks_001` tercih edildi), `Grass_001/003`, `Ground_002`, `Stone_Floor_001–011` (çoğu `flagstone`/`stone` alternatifi olarak incelendi; `flagstone` için `Stone_Floor_005`, `stone` için `Stone_Wall_001` seçildi).

### 4.4 Harici 3D modeller (G3 + G4 Part 1) — `app/src/main/assets/avlu_models/` (ilk 8 model; güncel toplam 146 GLB)

Harici glTF 2.0 / GLB 2.0 modellerin konumu `app/src/main/assets/avlu_models/` klasörüdür (`Farm3DModelCatalog` üzerinden yönetilir). İlk 8 model (G3 + G4 Part 1, `796.280 B`) aşağıda listelenmiştir; **G4 Part 2a/2b (`68` GLB) için §7 ve §11.1**, **G5–G7 (`70` GLB) için §10** esas alınır (güncel toplam: **76 kök + 70 G5–G7 = 146 GLB, `32.135.832 B`**). Ham kaynaklar `model_sources/` altında tutulur ve APK'ya girmez.

| Dosya / Model ID | Türkçe Ad | Boyut / Geometri | Gömülü Doku | Ölçek / Pivot | Lisans / Kaynak | Durum |
|---|---|---|---|---|---|---|
| `anadolu_amphora.glb` (`anadolu_amphora`) | Anadolu Testisi | 24.652 B · 880 üçgen (513 köşe indeksi) | 1 × `64×64` RGBA PNG (sıcak pişmiş toprak şeritleri) | `BOTTOM_CENTER` · `targetHeightMeters = 0.84f` · `CERAMIC` | **CC0-1.0** (Avlu G3 için sıfırdan prosedürel olarak üretildi, üçüncü parti harici bağımlılık yok) | **Lisans doğrulandı · Entegre · Test edildi** |
| `maple_tree.glb` (`maple_tree`) | Kızıl Akçaağaç | 237.644 B · 3.848 üçgen | Kabuk `256²` JPEG + Yaprak `512²` PNG (`MASK` α=0,5) | `ORIGIN` · `TREE` · 3,80 m · iz 3,56×2,80 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `MapleTree_1` | **Lisans doğrulandı · Entegre · Test edildi** |
| `birch_tree.glb` (`birch_tree`) | Huş Ağacı | 253.900 B · 4.596 üçgen | Kabuk `256²` JPEG + Yaprak `512²` PNG (`MASK` α=0,5) | `ORIGIN` · `TREE` · 3,80 m · iz 1,89×1,35 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `BirchTree_1` | **Lisans doğrulandı · Entegre · Test edildi** |
| `dead_tree.glb` (`dead_tree`) | Kuru Ağaç | 61.884 B · 1.360 üçgen | Kabuk `512²` JPEG (opak) | `ORIGIN` · `TREE` · 2,30 m · iz 1,27×1,35 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `DeadTree_5` | **Lisans doğrulandı · Entegre · Test edildi** |
| `flowering_bush.glb` (`flowering_bush`) | Renkli Çiçekli Çalı | 98.156 B · 478 üçgen | Yaprak `256²` PNG + Çiçek `256²` PNG (2× `MASK` α=0,5) | `BOTTOM_CENTER` · `FOLIAGE` · 0,95 m · iz 1,36×1,39 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `Bush_Flowers` | **Lisans doğrulandı · Entegre · Test edildi** |
| `leafy_bush.glb` (`leafy_bush`) | Yapraklı Çalı | 36.296 B · 276 üçgen | Yaprak `256²` PNG (`MASK` α=0,5) | `BOTTOM_CENTER` · `FOLIAGE` · 1,05 m · iz 1,63×0,62 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `Bush_Large` | **Lisans doğrulandı · Entegre · Test edildi** |
| `wildflower_clump.glb` (`wildflower_clump`) | Kır Çiçeği Öbeği | 73.564 B · 620 üçgen | Çiçek `256²` PNG (`MASK` α=0,5) | `ORIGIN` · `FOLIAGE` · 0,55 m · iz 0,39×0,36 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `Flower_1_Clump` | **Lisans doğrulandı · Entegre · Test edildi** |
| `grass_tuft.glb` (`grass_tuft`) | Çim Öbeği | 10.184 B · 108 üçgen | Çim `256²` JPEG (opak) | `ORIGIN` · `FOLIAGE` · 0,45 m · iz 0,67×0,47 m | **CC0-1.0** · Quaternius Ultimate Stylized Nature · `Grass_Large` | **Lisans doğrulandı · Entegre · Test edildi** |

**G3 teknik notu:** `anadolu_amphora` `TesterGardenSeed` test bahçesinde başlangıç örneği (`test_anadolu_amphora`) olarak yerleştirildi; `Farm3DPropModels.buildAnadoluAmphora` prosedürel yedeği (fallback) her zaman hazırdır ve `ModelCustomizationCatalog` üzerinden seramik bitiş/renk özelleştirmesini destekler.

**G4 teknik notu:** 7 doğa modeli dekor olarak eklenmiştir (`isTree = false`, dikim/büyüme/hasat döngüsüne girmez). Normal map'ler ve kullanılmayan doku girdileri GLB'den çıkarıldı; yaprak/çiçek materyalleri `MASK` + `alphaCutoff = 0.5` + `doubleSided`; `allowMaterialTint = false` (doğal renkler korunur). Toplam 754 KiB yeni model; `Farm3DModelCatalog`, `GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`, `Farm3DMath.decorCollisionBox`, `TesterGardenSeed` ve prosedürel fallback'ler güncellendi. Ayrıntı ve test kanıtı: [docs/AVLU-G4-NATURE.md](docs/AVLU-G4-NATURE.md).

**Kaynak pakette kullanılmayanlar (G4 sonrası adaylar):** `PalmTree_*`, `PineTree_*`, `NormalTree_Leaves`, `Leaves_BW`; `Rocks.jpg` tek başına var, kaya glTF'i pakette yok. 4K master dokular ve normal map'ler depoya eklenmedi.

## 5. Varlık hazırlama notları

- İndirilecek paketlerden yalnızca **BaseColor / Albedo / Diffuse** görselleri alınır (Normal/Roughness/Height/AO haritaları G1/G2 renderer'da kullanılmadığı için APK'ya eklenmemelidir).
- Yeni doku eklenecekse **256×256 kare, tam opak, nötr açık gri (ort. ~%85–92, ss ~0,03–0,06), dikişsiz, kayıpsız WebP** hedeflenmeli; `AVLU_ASSETS.md` §3'teki renk kuralı ve `MaterialFinishCatalog` tint modeli korunmalıdır.
- Lisans metni ve kaynak URL her varlık eklendiğinde yukarıdaki envantere işlenmelidir. Doğrulanmamış lisansla yeni doku eklenmemelidir.
- Eksik Tier 2/3 yüzeyleri eklenirken yükleyici sırası (`Farm3DTextureAtlas.names`) slotları otomatik kompakt ızgaraya yerleştirir; 12–16 doku `1024×1024`, 17–32 doku `2048×1024` atlas kullanır.

## 6. Güncelleme ve devir

| Tarih | İşlem | Kaynak / varlık | Not |
|---|---|---|---|
| 26.12.2026 | Planlama | Paket adayları ve doku ihtiyaçları | İlk envanter oluşturuldu. |
| 27.12.2026 | G1 Denetimi & G2 Listesi | `G1-DEMO-WOOD` doğrulandı; Tier 1–3 G2 listesi eklendi | `wood.png` pixel/alfa/sarma analizi yapıldı; G2 için albedo parlaklık/tint kuralı netleştirildi. |
| 27.12.2026 | **G2 Entegrasyonu (kısmi)** | 50 orijinal PNG incelendi; 11 doku `app/src/main/assets/avlu_textures/*.webp` olarak eklendi; `G1-DEMO-WOOD` kaldırıldı | 8/8 Tier 1 + 2/8 Tier 2 (`flagstone`, `wicker_straw`) + 1/9 Tier 3 (`bark`). 14 slot eksik/uyumsuz → prosedürel fallback. Lisanslar **doğrulanmadı**. Toplam 505,6 KiB, atlas `1024×1024` (4 MiB VRAM). Ayrıntı: `docs/AVLU-G2-TEXTURES.md`. |
| 27.12.2026 | **G3 GLTF/GLB Altyapısı + İlk Örnek Model** | `app/src/main/assets/avlu_models/anadolu_amphora.glb` | Sıfır dış kütüphaneyle saf Kotlin GLB 2.0 / glTF 2.0 yükleyici, CPU LRU + GPU VBO önbelleği ve CC0 örnek Anadolu Testisi (24,1 KiB, 880 üçgen, `64×64` doku) eklendi. Ayrıntı: `docs/AVLU-G3-GLTF.md`. |
| 28.12.2026 | **G4 Çevresel 3D Asset Pack** | `model_sources/Ultimate_Stylized_Nature/` (CC0 1.0) → `app/src/main/assets/avlu_models/*.glb` (7 dosya) | Quaternius Ultimate Stylized Nature paketinden 7 model (`maple_tree`, `birch_tree`, `dead_tree`, `flowering_bush`, `leafy_bush`, `wildflower_clump`, `grass_tuft`; toplam 754 KiB) normal map'ler çıkarılıp doku bütçelerine küçültülüp `MASK` alfa kesmeyle paketlendi; dekor katalogları, özelleştirme, çarpışma, fallback ve testler eklendi. Kaya glTF'i pakette yok. Ayrıntı: `docs/AVLU-G4-NATURE.md`. |
| 28.12.2026 | **CC0 Doğa Dokuları + Düzenle Kategorisi** | `model_sources/Ultimate_Stylized_Nature/.../*.jpg` (CC0 1.0) → `app/src/main/assets/avlu_textures/{rock,birch_bark,pine_bark,palm_bark,maple_bark}.webp` | 5 dikişsiz nötr-gri WebP (toplam 125,4 KiB) 4×4 (4 MiB VRAM) atlas içine sığacak şekilde eklendi; LUT 32→64; `Düzenle -> Ekle -> Doğa Dokuları` (10 yüzey + `Temizle`) eklendi. Yerel masaüstü `texture_sources/` klasörü konteynerde olmadığı için eklenmedi. |
| 29.12.2026 | **G4 Part 2a — MegaKit Doğa/Kaya Paketi** | `model_sources/prepared_g4/` (`Stylized_Nature_MegaKit`, CC0 1.0) → `app/src/main/assets/avlu_models/` (22 seçili GLB) | 4 ağaç (`common_tree_3`, `pine_tree_1`, `pine_tree_5`, `twisted_tree_3`), 8 çalı/yer örtüsü, 5 kaya/çakıl, 3 kaya yolu ve 2 mantar (`3.616.668 B` = `3,45 MiB`); `Doğa -> Kaya & Taş` alt kategorisi, çarpışmalar, fallback, `48 MiB` CPU önbelleği ve `Farm3DG4Part2NatureTest` eklendi. `prepared_g4/` APK dışı tutuldu. |
| 29.12.2026 | **G4 Part 2b — Ultimate Crops Ekin/Meyve Ağacı Yaşam Döngüsü** | `model_sources/prepared_g4/crops/` (`Ultimate_Crops`, CC0 1.0) → `app/src/main/assets/avlu_models/` (42 seçili GLB) | 8 tarla ekini × 4 büyüme aşaması (`corn`, `wheat`, `rice`, `tomato`, `pumpkin`, `lettuce`, `watermelon`, `bush_berries`) + 2 meyve ağacı × 5 durum (`apple`/`orange` `_1.._4`, `_harvested`; toplam `2.679.328 B` = `2,56 MiB`). Genel toplam: **72 GLB (`7.092.276 B` ≈ `6,76 MiB`)**. 7 yeni tohum, `tree_orange`, 4 yeni mutfak tarifi, kuraklık tint/eğilme, kaydırılabilir tohum seçici ve `Farm3DG4Part2CropsTest` (4/4) eklendi. |


---

## 7. G4 Part 2 — MegaKit + Ultimate Crops envanteri ve Part 2a entegrasyonu (29.12.2026)

- **Hazırlanan havuz (`model_sources/prepared_g4/`, APK dışı):** `Stylized Nature MegaKit[Standard]` (68 model) ve `Ultimate Crops` (102 model) toplam 170 optimize GLB (`20.042.364 B`), `manifest.json` ve `VERIFY_REPORT.txt` (`ERRORS: 0`).
- **Part 2a APK'ya alınan alt küme (`app/src/main/assets/avlu_models/`, +22 model, +3.616.668 B = 3,45 MiB; toplam 30 GLB = 4.412.948 B):**
  - **Ağaçlar (4, `TREE`/`ORIGIN`):** `common_tree_3` (387.980 B, 3.505 ▲), `pine_tree_1` (319.020 B, 3.947 ▲), `pine_tree_5` (164.504 B, 1.646 ▲), `twisted_tree_3` (668.656 B, 6.350 ▲)
  - **Çalı & Yer Örtüsü (8, `FOLIAGE`/`BOTTOM_CENTER`):** `bush_common` (110.076 B, 900 ▲), `bush_common_flowers` (214.848 B, 1.368 ▲), `flower_3_group` (180.200 B, 755 ▲), `flower_4_group` (207.940 B, 1.450 ▲), `clover_1` (98.824 B, 379 ▲), `fern_1` (97.304 B, 288 ▲), `grass_wispy_tall` (34.908 B, 622 ▲), `plant_1` (91.372 B, 120 ▲)
  - **Kaya & Çakıl (5, `ROCK`/`BOTTOM_CENTER`):** `rock_medium_1` (60.688 B, 342 ▲), `rock_medium_2` (55.200 B, 244 ▲), `rock_medium_3` (70.412 B, 522 ▲), `pebble_round_1` (53.556 B, 136 ▲), `pebble_square_1` (49.716 B, 104 ▲)
  - **Kaya Yolu & Mantar (5, `PROP`/`BOTTOM_CENTER`):** `rock_path_round_small_1` (142.464 B, 998 ▲), `rock_path_square_small_2` (98.024 B, 559 ▲), `rock_path_square_wide` (278.464 B, 2.256 ▲), `mushroom_common` (79.216 B, 880 ▲), `mushroom_laetiporus` (153.296 B, 3.216 ▲)
- **Alfa eşiği ve renk kararı:** Part 1 (`0.5`) ve MegaKit (`0.2`) kaynak `alphaCutoff` değerleri korundu; `Farm3DGltfGpuStore` primitif başına materyalin gerçek `alphaCutoff` değerini `uAlphaCutoff`'a aktarır.
- **Part 2b APK'ya alınan alt küme (`app/src/main/assets/avlu_models/`, +42 model, +2.679.328 B = 2,56 MiB; genel toplam 72 GLB = 7.092.276 B ≈ 6,76 MiB):**
  - **8 tarla ekini × 4 aşama (`_1.._4`, `PROP`/`BOTTOM_CENTER`, 32 GLB):** `corn` (mevcut), `wheat`, `rice`, `tomato`, `pumpkin`, `lettuce`, `watermelon`, `bush_berries` (gömülü doku yok, vertex rengi `COLOR_0`, `OPAQUE`).
  - **2 meyve ağacı × 5 durum (`_1.._4`, `_harvested`, `TREE`/`ORIGIN`, 10 GLB):** `apple` (`tree_apple` / `apple_tree`) ve `orange` (yeni `tree_orange`).
  - **Geriye dönük uyumluluk:** Eski prosedürel ekinler (`lavender`, `daisy`, `strawberry`, `succulent`, `cherry_blossom`, `rosemary`, `sunflower`, `bonsai`) ve diğer ağaçlar (`tree_cherry`, `tree_lemon`, `tree_peach`, `cypress_tree`) ile mevcut Firestore kayıtları değişmeden korunur.

### 7.1 Paket adaylığı güncellemesi

| ID | Tür | Kaynak | Lisans | Durum |
|---|---|---|---|---|
| ENV-02 | Çevresel 3D modeller (part 2) | `model_sources/Stylized_Nature_MegaKit/` | CC0 1.0 (`License.txt`) | **Part 2a Entegre (22/68 seçili GLB)** · Test edildi · Emülatör kontrolü bekliyor |
| ENV-03 | Ekin/ağaç modelleri | `model_sources/Ultimate_Crops/` | CC0 1.0 (`License.txt`) | **Part 2b Entegre (42/102 seçili GLB)** · Test edildi (195/195) · Emülatör kontrolü bekliyor |


---

## 8. G4 Part 2 birleşik kayıt — hazır paket teslimi + AI Studio entegrasyonu (29.12.2026)

Bu bölüm, Kiro'nun Part 2 hazırlık teslimi ile AI Studio'nun Part 2a/2b entegrasyonunu tek noktada kaydeder.

- **Hazırlık teslimi (Kiro):** Quaternius CC0 paketlerinden (`Stylized Nature MegaKit`, `Ultimate Crops`) 170 doğrulanmış prepared GLB (20.042.364 bayt) `model_sources/prepared_g4/` altında; `manifest.json` ve `VERIFY_REPORT.txt` ile birlikte. Ham kaynak yığını main'de tutulmaz; paket klasörlerinde yalnız `License.txt` korunur. Dönüşüm betik zinciri `codex/avlu-g4-part2-megakit-crops` dalındaki `tools/g4/` altındadır.
- **Part 2a entegrasyonu (AI Studio):** MegaKit'ten seçilen 22 doğa modeli `app/src/main/assets/avlu_models/` altına alındı (4 ağaç, 8 çalı/yer örtüsü, 5 kaya/çakıl, 5 mantar/kaya-yolu). Katalog, özelleştirme (`UNIFORM_ONLY`), çarpışma (gövde/kaya dar iz, yer örtüsü geçilebilir), prosedürel fallback ve `Farm3DG4Part2NatureTest` bağlandı; 30 modelle tüm katalog CPU/LRU bütçe testi korundu.
- **Part 2b entegrasyonu (AI Studio):** Ekin/ürün ağacı yaşam döngüsü mevcut ekim-büyüme-hasat akışına bağlandı. Satır ekinleri (`corn`, `wheat`, `rice`, `tomato`, `pumpkin`, `lettuce`, `watermelon`, `bush_berries`) 1–4 aşama GLB'leriyle; `tree_apple`/`tree_orange` 4 büyüme aşaması + `harvested` durumlarıyla çözülür (`Farm3DModelCatalog.cropSpecForPlot` / `decorSpecForState`). Eski prosedürel ekinler (`lavender`, `daisy` vb.) bilinçli olarak GLB'ye bağlanmadı; kayıtlı eski bahçeler ve fallback'ler bozulmaz. Mutfak tarifleri/ingredient etiketleri yeni ekinlerle eşlendi.
- **Varlık bütünlüğü düzeltmesi (Kiro, birleştirme sırasında):** AI Studio ZIP'i 42 ekin/ürün-ağacı GLB'sini içermiyordu; bu dosyalar main'deki doğrulanmış `prepared_g4` kaynağından birebir kimlik adlarıyla `avlu_models/` altına tamamlandı. Birleşme sonrası APK içi model sayısı: 72 (8 G3/Part1 + 22 Part2a + 42 Part2b).
- **Doğrulama:** AI Studio yerel ortamında `compile_applet` ve 195/195 birim testi geçti (kanıt AI Studio oturumunda). Birleşik main'de Android CI'nin aynı testleri ve APK üretimini teyit etmesi gerekir. `alphaCutoff` yeniden paketlenmedi; ayrıştırıcı materyal başına 0.5/0.2 değerlerini okur.
- **Cihaz kabulü:** Bekliyor — Part 2a kontrol listesi (yaprak MASK kesimleri, kaya gölgeleri, seçim halkası, rüzgâr salınımı) ve Part 2b ekim→büyüme→hasat→tekrar ekim döngüsü, eski kayıtlı bahçe uyumu ve mutfak akışı gerçek/emülatör cihazda doğrulanmalı.


---

## 9. Doku paketi part 2 — ham kaynak teslimi (29.12.2026; ikinci parti 31.12.2026)

- **Kapsam:** `texture_sources/` altında **76** ham baseColor doku + `manifest.json` + `README.md`; aileler: `fabrics` 12, `metals` 7, `marble` 3, `wood` 37, `walls` 8, `tiles` 3, `ground` 1, `snow` 3, `leaves` 2. Bu klasör APK'ya girmez; AI Studio mevcut G2 kurallarıyla işleyip `avlu_textures/` altına alacaktır.
- **İkinci parti (31.12.2026):** `C:\Users\MHKun\Avlu ham` kökündeki **40 JPEG** (`*_diff_1k.jpg` ahşap/kabuk/parke/veneer ailesi 33 + `Metal010`, `PaintedWood007C`, `Plastic013A`, `Plastic_worn003`, `Plastic_worn010`, `Porcelain001`, `Wallpaper002A`) aile klasörlerine kopyalandı: wood +34, walls +4 (`Wallpaper002A` + 3 plastik yüzey), metals +1, tiles +1. `manifest.json`: `fileCount 36→76`, `totalBytes 75.245.702`; mevcut 36 girdi bayt bayt aynı; kare olmayan 2 yeni kaynak işaretli (`jolcham_oak_bark_01` 1024×2048, `wood_cabinet_worn_long` 1024×512).
- **Tier 3 eksikleri için birincil adaylar:** `velvet` ← `fabrics/velour_velvet_diff_1k.jpg`; `marble` ← `marble/Marble016_1K-JPG_Color.jpg` (alternatif `012/023`); `metal_matte` ← `metals/Metal009_1K-JPG_Color.jpg`; `metal_polished` ← `metals/Metal011_1K-JPG_Color.jpg`.
- **Karar bekleyen gruplar:** kumaş/deri desen ailesi ve boyalı ahşap/bambu/beton/metal sac-pas varyantları yeni slot veya model bazlı materyal seçeneği olarak değerlendirilecek; `snow` ailesi G10 kış zemin katmanı adayıdır (atlas tint slotu değildir); `leaves` ailesi 4K kaynak olup foliage/yaprak atlası için hedef çözünürlüğe küçültülecektir. İkinci partide `Wallpaper002A` (duvar kağıdı slotu) ve `Plastic*` (plastik slotu) eksik slot adaylarıdır; `Porcelain001` porselen/seramik alternatifi.
- **İşleme notları:** kare olmayan kaynaklar (`crepe_satin`, `curly_teddy_checkered`, `faux_fur`, `ribbed_corduroy`, `velour_velvet`, `waffle_pique` + ikinci parti `jolcham_oak_bark_01`, `wood_cabinet_worn_long`) merkez kırpımla karelenir; zengin desenli dokular nötr griye çevrilmez; yalnız tint atlasına girecek yüzeyler G2 normalize kurallarına tabidir.
- **Lisans:** `licenseState: unverified` — kaynak paketin lisans belgesi henüz yüklenmedi; APK'ya doku alınmadan her aile için lisans teyidi zorunludur (ad kalıpları Quaternius CC0 paketleriyle uyumlu). **İkinci parti 40 dosya için de lisans metni kullanıcı tarafından sağlanana kadar `unverified` korunur ve APK'ya alınmaz.**
- **Geçici ham yığın notu:** optimize oyun varlıkları (`avlu_textures/`) üretildikten sonra `texture_sources/` yığını önceki model kaynakları gibi main'den sadeleştirilebilir; manifest ve lisans kayıtları korunmalıdır.

---

## 10. G5–G7 hazır model teslimi — `model_sources/prepared_g5_g7/` (29.12.2026)

- **Kapsam:** G5 (iskelet/animasyon), G6 (karakter/kıyafet) ve G7 (animasyon paketi) için 6 CC0 1.0 paketinden üretilmiş **70 optimize GLB / 24.177.040 B**; APK'ya girmez, entegrasyon AI Studio'ya aittir (oyun kodu ve `avlu_models/` değişmedi). İçerik: `characters/body` 2, `characters/hair` 16 (8 stil × rig'li + `_origin0` statik), `outfits` 4 tam + `outfits/modular` 26 parça, `animations` 3 (`ual1_standard`, `ual2_standard` 43'er klipli + `mannequin_f`), `animals/animated` 12, `animals/farm` 7.
- **Lisans:** 6 kaynak paketin tamamı **CC0 1.0 Universal**; metinler `prepared_g5_g7/licenses/` altında (`verify_prepared.py` 6/6 doğruladı). Ham arşivler (`Universal Base Characters[Standard]`, `Modular Character Outfits - Fantasy[Standard]`, `Universal Animation Library[Standard]`, `Universal Animation Library 2[Standard]`, `farm animal pack`, `Ultimate Animated Animal Pack`) `Avlu ham\character models` altında tutulur; `.blend`, 4K doku ve dev glTF/GLB kaynakları depoya girmez.
- **Teknik özet:** 43 model ortak 65 eklemli kanonik iskelette, 19 hayvan kendi iskeletiyle (741 eklem; hedef boylara normalize); 280 in-place klip / 224.796 anahtar; 52 gömülü JPEG q85 baseColor (7 benzersiz); tüm materyaller `OPAQUE` + `metallicFactor 0` + `doubleSided`; 28 modelde `Size` morph hedefi; 8 model Blender decimate'lı; 70/70 bütçe uyumlu (≤ 12.000 üçgen / ≤ 512 px / ≤ 6 MiB CPU).
- **Kayıt:** `prepared_g5_g7/manifest.json` (70 kayıt; kimlik, kaynak, kategori, iskelet, materyal sRGB+lineer, doku, sınırlar, hedef boy, decimation, animasyon sıkıştırma, CPU tahmini, bütçe; `excluded`: 24 Legacy kıyafet kopyası + 2 `_RM` root-motion kütüphanesi), `VERIFY_REPORT.txt` (**`ERRORS: 0`**), kısa `README.md`. Ayrıntılı entegrasyon rehberi: [docs/AVLU-G5-G7-MODELLER.md](docs/AVLU-G5-G7-MODELLER.md); üretim hattı `tools/g5g7/` (`run_g5_g7.ps1`).
- **Dal:** `codex/avlu-g5-g7-model-prep`; kullanıcı onayıyla `main`'e merge edildi (merge `141d137`, 29.12.2026).

---

## 11. Yeni model paketleri — envanter ve lisans kaydı (31.12.2026)

- **Kapsam:** Kullanıcının `Avlu ham\model\yeni modeller` altına indirdiği 12 paket (~880 model): yiyecek/mutfak (Ultimate Food 103, Kenney Food Kit 200, Cooking Assets 130), mobilya/iç mekân (Furniture Pack 23, Ultimate Furniture 20, Ultimate House Interior 123 — küvet, fırın, buzdolabı dahil), çiftlik yapıları (Farm Buildings 13), fantasy/ortaçağ props (Fantasy Props MegaKit 94, Medieval Village 44), dış dekor/kamp (Outdoor Decorations 52, Survival Kit 43, Survival Pack 32). Ham arşivler depoya girmez; `model_sources/<paket>/` altında yalnız lisans metinleri ve unverified README'leri tutulur.
- **Lisans durumu:** **CC0 1.0 doğrulandı (7 paket / 597 model):** `farm_buildings`, `medieval_village`, `ultimate_food`, `ultimate_furniture`, `ultimate_house_interior` (Quaternius `License.txt`), `fantasy_props_megakit` (Quaternius `License_Standard.txt`, Standard bedava sürüm), `kenney_food_kit` (Kenney Food Kit 2.0). **`unverified` (5 paket / 280 model):** `furniture` (arşivde lisans dosyası yok), `cooking_assets`, `outdoor_decorations`, `survival_kit`, `survival_pack` (Sketchfab toplu GLB indirmeleri, lisans metni yok) — lisans metinleri hâlâ bekliyor. Kullanıcı kararı (31.12.2026): bu 5 paket **kapsam dışı değildir**; hazırlığa dahil edilir, lisans metni bulunmayanlar ayrı listede tutulur (`manifest.pendingLicenses`, `RAW_FILES.md`) ve **280 model oyun + APK'ya dahil edildi** (`app/src/main/assets/avlu_models/`, `PendingPackCatalog.kt` + `PendingPackModelSpecs.kt`, `AVLU_PROGRESS.md` §43) — kayıtlar lisans metni sağlanana kadar `unverified` bayrağını korur. Bu istisna yalnız bu 280 modele aittir.
- **Teknik ön bulgular:** Kenney Food Kit GLB'leri harici `Textures/colormap.png` (512²) referansı kullanır → hazırlıkta gömülmeli; GLB paketleri bütçe dostu (en yüksek `Mesh Strainer` 23.786 üçgen — decimation gerekir; kenney medyan 124 üçgen); Sketchfab rastgele sonekli kopyalar içerik-hash ile ayıklanacak.
- **Kayıt ve plan:** Envanter + 4 fazlı hazırlık/entegrasyon planı: [docs/AVLU-YENI-PAKETLER-PLANI.md](docs/AVLU-YENI-PAKETLER-PLANI.md) (Faz 1 yiyecek/mutfak → Faz 2 mobilya/iç mekân → Faz 3 çiftlik yapıları → Faz 4 dekor seçkisi). Envanter aracı: `tools/newpacks/` (`extract_packs.ps1`, `inspect_glb_packs.py`).
- **Dal:** `codex/avlu-new-packs-prep` — kullanıcı onayıyla `origin/main` (`6bee8d1`) ile birleştirilip push edildi (merge `b4628b3`); AI Studio'nun §38 çok katlı paketi korundu, yeni paketler bölümü §39 oldu.

---

## 13. Yeni paketler Faz 1 hazır model teslimi — `model_sources/prepared_packs_2026_12/` (yiyecek & mutfak, 31.12.2026; `cooking_assets` eklendi)

- **Kapsam:** Faz 1'in 3 paketinden (`ultimate_food` 103 `.blend` + `kenney_food_kit` 200 `.glb` + `cooking_assets` 130 `.glb`) üretilmiş **433 statik GLB / 10.941.808 B (10,43 MiB)**: `food/` 236, `kitchen/` 197. `model_sources/` klasörü APK'ya girmez; modeller `avlu_models/` altına kopyalanır. `cooking_assets` 130 modeli kullanıcı kararıyla (31.12.2026) oyun + APK'ya dahil edildi (`AVLU_PROGRESS.md` §43); 303 CC0 modelin katalog entegrasyonu AI Studio'ya aittir.
- **Lisans:** `ultimate_food` + `kenney_food_kit` **CC0 1.0 Universal**; metinler `prepared_packs_2026_12/licenses/` altında (`verify_packs.py` 2/2 doğruladı). `cooking_assets` **`unverified` — lisans metni bekliyor** (kapsamda; `manifest.pendingLicenses` + README listesinde; **kullanıcı kararıyla (31.12.2026) 130 model oyun + APK'da, lisansa kadar `unverified` bayrağı korunur**). Lisansı bekleyen 5 paketin tamamı: `cooking_assets` 130 (Faz 1, hazır), `furniture` 23 (Faz 2), `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32 (Faz 4) — 280 modelin tamamı oyun + APK'dadır.
- **Paket dağılımı:** `ultimate_food` 103 model / 43.795 üçgen / 2.491.880 B / tamamen düz renk / ×0.1 ölçek (elma 0,085 m, pizza 0,337 m). `kenney_food_kit` 200 model / 34.545 üçgen / 3.857.164 B / 200 dokulu (harici `colormap.png` her modele 512×512 JPEG q85 gömülü, 7.334 B) / ×1.0 metre (elma 0,191 m). `cooking_assets` 130 model / 121.637 üçgen / 4.592.764 B / 130/130 dokulu (`cook_ramp` 256×1 PNG, 755 B, sha256 `eba4c31150db…`; 150 materyal: 148 dokulu + 2 düz) / ×0.05 (5 cm birim; buzdolabı 1,664 m, ocak 0,66 m, bira bardağı 0,14 m). Toplam 199.977 üçgen, 249.677 köşe, 231 düz + 348 dokulu materyal.
- **Kurallar:** Tüm materyaller `OPAQUE` + `metallicFactor 0` + `doubleSided true`, yalnız baseColor; düz renkler lineer → sRGB `baseColorFactor` (manifestte `baseColorLinear` + `baseColorSrgb`); dokulu materyallerde `roughnessFactor 1.0`, düzlerde kaynak roughness (Quaternius 0.5, Kenney cam 0.5, CA 0.775). `colormap` JPEG q85 512² nearest (9728/9984); `cook_ramp` **PNG** 256×1 doğrusal+repeat (9729/9729/10497) — JPEG'e çevrilmedi. CA'nın 33 kaynak `BLEND` materyali (cam/bardak/parlak cihazlar) opak yapıldı (`sourceAlphaMode` manifestte); Kenney cam kapakları opak düz renge çevrildi. Nitelikler `POSITION` + `NORMAL` (+ dokulu primitive'lerde `TEXCOORD_0`); `TANGENT`/`COLOR_0` yok; düğüm dönüşümleri gömülü, tek kimlik kök + tek mesh (CA çok köklü sahneler dahil); tüm modeller `BOTTOM_CENTER` (`minY = 0`, XZ merkez), yükseklik 0,002–1,664 m. 433/433 PROP bütçesine uyar (≤ 12.000 üçgen, ≤ 512 px, ≤ 6 MiB CPU tahmini).
- **Decimation (2 model):** `kitchen/mesh_strainer.glb` 23.786 → 11.800 (oran 0,4961); `kitchen/strainer.glb` 12.512 → 11.799 (oran 0,9430) — Blender 4.2 `Decimate` COLLAPSE + triangulate (`tools/newpacks/blender_decimate.py`); manifestte `decimated`, `sourceTriangles`, `decimateRatio`.
- **Adlar:** Mevcut 303 id değişmedi; `uf_`/`kf_` 26 çakışma korunur. CA ile **11 yeni çakışma** (`chopsticks`, `cutting_board`, `fork`, `glass`, `mug`, `pan`, `pizza_cutter`, `plate_rectangle`, `rolling_pin`, `spoon`, `whisk`) — yalnız CA tarafı `ca_` öneki alır (`frying_pan` üç pakette: `uf_frying_pan`, `kf_frying_pan`, `ca_frying_pan`); toplam **37**. CA'nın 22 Sketchfab sonekli kopyası semantik içerik hash'iyle farklı çıktı → `_2`/`_3`/`_4` olarak korundu, hiçbiri atılmadı (`manifest.excluded.count = 0`).
- **Kayıt:** `prepared_packs_2026_12/manifest.json` (433 kayıt; kimlik, dosya, paket/kaynak, lisans, `PROP` + `food`/`kitchen`, `static`, üçgen/köşe/primitive/nitelik, materyaller, dokular, sınırlar, `scaleApplied`, `pivotMode`, `decimated`/`sourceTriangles`/`decimateRatio`, optimizasyonlar, CPU tahmini, bütçe; `renamedIds` `{collisions, legacy, new, prefixes, mapping}`, `pendingLicenses`, `sharedTextures.cook_ramp`, `excluded`), `VERIFY_REPORT.txt` (**`ERRORS: 0`**), `README.md`, `licenses/` (2 CC0 metni).
- **Araçlar:** `tools/newpacks/run_packs.ps1 -Phase faz1` (`blender_export_static.py` → `blender_decimate.py` → `prepare_packs.py` → `verify_packs.py`; `resize_textures.ps1` doku dönüşümü; `-SourceRoot` ile önce `extract_packs.ps1`, `-SkipExport` ile Blender/decimation çıktılarını yeniden kullanma). Blender 4.2.19 + gömülü Python `%TEMP%\opencode\g4prep\tools` altındadır; depoya girmez. Ayrıntı: `docs/AVLU-YENI-PAKETLER-PLANI.md` §8–§8.1, `AVLU_PROGRESS.md` §40–§41.
- **Doğrulama:** `run_packs.ps1 -Phase faz1` → `AVLU_DECIMATE_DONE files=2 before=36298 after=23599 time=0.7s`; `AVLU_NP_DONE models=433 bytes=10941808 tris=199977 collisions=37 decimated=2 excluded=0`; `verify_packs.py` **433/433 GLB, `ERRORS: 0`** (yapı/erişimci/indeks/normal/sınır/pivot/bütçe/manifest + 433/433 kaynak çapraz kontrolü; `colormap` JPEG 512² + `cook_ramp` PNG 256×1 + sampler; 37 çakışma eşlemesi; 2 decimated model; 2 CC0 lisans + 1 pending). Veri düzeyindedir; Android derlemesi/testleri ve emülatör görsel kontrolü çalıştırılmadı (oyun kodu değişmedi).
- **Dal:** `codex/avlu-newpacks-faz1` (303 CC0, merge edildi) → `codex/avlu-newpacks-faz1-ca` (`cooking_assets`, `main`'e merge + push). Sonraki hazırlık: Faz 2 (`ultimate_furniture` + `ultimate_house_interior` + lisansı bekleyen `furniture` → `furniture/`, `bathroom/`, `interior/`).

---

## 11. İndirilen paket tamamlama ve görsel doku denetimi (30.12.2026)

### 11.1 `model_sources/prepared_g4/` tamamlandı — 26/26 MegaKit GLB
Kalan son 4 doğrulanmış CC0 GLB `app/src/main/assets/avlu_models/` altına alındı ve kataloglara (`Farm3DModelCatalog`, `Farm3DPropModels`, `Farm3DRenderer`, `Farm3DMath`, `ModelCustomizationCatalog`, `FarmLifeCatalog`, `GardenCatalog`, `TesterGardenSeed`) bağlandı (**UI/simge/menü değiştirilmedi**):
- `common_tree_5.glb` (`TREE` / `ORIGIN`, 343.988 B, 3.182 ▲, 512 px kabuk JPG + 512 px yaprak PNG `MASK` α=0,2, 4,20 m, iz 2,20×2,53 m)
- `dead_tree_1.glb` (`TREE` / `ORIGIN`, 450.788 B, 6.169 ▲, 512 px kabuk JPG, 3,20 m, iz 2,07×1,94 m)
- `grass_common_tall.glb` (`FOLIAGE` / `BOTTOM_CENTER`, 19.496 B, 326 ▲, 256 px ot JPG, 0,58 m, yürünülebilir)
- `pebble_round_4.glb` (`ROCK` / `BOTTOM_CENTER`, 52.244 B, 126 ▲, 512 px çakıl JPG, 0,11 m, yürünülebilir)

**Güncel model toplamı:** `avlu_models/` altında **76 kök GLB (`7.958.792 B`)** + **70 G5–G7 GLB** = **146 GLB (`32.135.832 B`)**. İndirilen `prepared_g4/` ve `prepared_g5_g7/` havuzlarının tamamı (%100) entegredir.

### 11.2 Görsel doku denetimi ve prosedürel fallback'e alınan 5 uyumsuz doku (`avlu_textures/`: 22 `.webp`, `877.378 B`)
Tüm `avlu_textures/*.webp` ve `texture_sources/` adayları görsel olarak incelendi. Açıkça yanlış desen taşıyan **5 doku** APK'dan kaldırılarak temiz prosedürel shader'larına döndürüldü (8×4 atlas `2048×1024`, 8 MiB VRAM korunuyor):

| Kaldırılan dosya | Önceki kaynak | Sorun (görsel) | Şu anki durum |
|---|---|---|---|
| `wood.webp` | `Stylized_Wood_Planks_002` | Çivili/tuğla gibi yatay **kalas plakaları** ve dikey şeritler | Düz boyuna damarlı prosedürel `WOOD` shader'ına döndürüldü; **kalassız doğal ahşap damarı** gerekiyor |
| `painted_wood.webp` | `PaintedWood008A` | Budaklı/yıpranmış yatay **kalas derzleri** | Pürüzsüz saten prosedürel `PAINTED_WOOD` shader'ına döndürüldü |
| `metal.webp` | `metal_plate_diff_1k` | Endüstriyel **baklava dilimli sac (checker plate)** | Fırçalanmış prosedürel `METAL` shader'ına döndürüldü (`metal_matte`=`Metal009` ve `metal_polished`=`Metal011` temiz olduğu için korundu) |
| `ceramic.webp` | `rounded_square_tiled_wall` | Küçük derzli **kare mozaik duvar fayansı** | Derzsiz porselen prosedürel `CERAMIC` shader'ına döndürüldü |
| `wallpaper.webp` | `fabric_pattern_07_col_1` | Kırmızı-krem **pötikare (gingham) kumaş** | Yumuşak dikey çizgili prosedürel `WALLPAPER` shader'ına döndürüldü |

**Kullanıcının kategorize/lisans teyidi için korunan gözlemler:**
- `plaster.webp` (`Stylized_Bricks_002`): hafif dikdörtgen blok/tuğla derzleri var. `texture_sources/walls/plastered_wall_04_diff_1k.jpg` **düz malalanmış gerçek sıva** (lisans teyidi sonrası değiştirilebilir).
- `fabric.webp` (`Fabric087`): kareli pencere camı (windowpane) deseni var. `texture_sources/fabrics/Fabric036_1K-JPG_Color.jpg` **düz nötr keten dokuma** (lisans teyidi sonrası değiştirilebilir).
- `texture_sources/wood/` içindeki **3 dosyanın tamamı** (`Planks005`, `PaintedWood007B`, `PaintedWood008A`) yatay kalaslıdır; bu klasörde kalassız düz ahşap damarı yoktur.
- **G10 kar adayları (`texture_sources/snow/`):** `Snow004` (yumuşak temiz kar, en uygun), `Snow010A` (hafif buzlu temiz kar), `Snow014` (çim/toprak lekeli eriyen kar). Lisans `unverified` olduğu için APK'ya alınmadı; şimdilik prosedürel kar katmanı korunuyor.
- **Hâlâ eksik slotlar (8/30):** `wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper` (yenisi bekleniyor) + `wood_cathedral`, `wood_pine`, `plastic` (hiç kaynak yok).
- **Lisans notu:** Kalan 22 aktif WebP içindeki 17 dosya hâlâ `licenseState: unverified` durumundadır (5 doğa yüzeyi `rock`, `birch_bark`, `pine_bark`, `palm_bark`, `maple_bark` **CC0-1.0**).

---

## 12. Eksik Varlıklar ve Kullanıcı Teslim Kontrol Listesi (30.12.2026)

Kullanıcının temin edeceği tüm eksik 3D modeller, dokular, sesler ve arayüz varlıklarının güncel özeti:

### 12.1 Hayvan 3D Modelleri (`avlu_models/animals/`, glTF/GLB)
> **Not:** **`sheep` (`farm_sheep` ← `animals/farm/sheep.glb`) zaten projede mevcuttur** (0,85 m rig'li ve animasyonlu; çift ölçek hatası §35 ile düzeltildi). Mevcut toplam **19 hayvan GLB'si** şöyledir:
> - **`animals/animated/` (12):** `alpaca`, `bull`, `cow`, `deer`, `donkey`, `fox`, `horse`, `horse_white`, `husky`, `shiba_inu`, `stag`, `wolf`
> - **`animals/farm/` (7):** `cow`, `horse`, `llama`, `pig`, `pug`, `sheep`, `zebra` (`cow` ve `horse` her iki pakette ayrı model olarak mevcuttur).

- **Eksik (halen prosedürel):**
  - `cat` (evcil kedi — `Idle`, `Walk`, opsiyonel `Sit`/`Sleep`)
  - `chicken` (tavuk — `Idle`, `Walk`, `Peck`)
- **İsteğe bağlı çeşitler (şu an oyunda yok / eklenebilir):** horoz (`rooster`), ördek (`duck`), tavşan (`rabbit`).

### 12.2 Mutfak Malzemeleri, Yemekler ve Elde Tutulan Araç-Gereçler (`glTF/GLB` — kullanıcı paketi bekleniyor)
Şu an tamamı prosedürel `Farm3DActorModels` / `Farm3DPropModels` geometrisi ile çizilmektedir:
- **Çiftlik / bahçe el araçları:** `axe` (balta), `pickaxe` (kazma), `shovel` (kürek), `rake` (tırmık), `hammer` (çekiç), `broom` (süpürge), `watering_can` (sulama kabı), `water_bucket` (su kovası), `seed_pouch` (tohum kesesi), `paint_roller` (boya rulosu), `tv_remote` (TV kumandası).
- **Mutfak gereçleri ve servis eşyaları:** `chef_knife` (şef bıçağı), `ladle` (tahta kaşık/kepçe), `cup` (çay/kahve fincanı), `popcorn_bowl` (patlamış mısır kasesi), `meal_plate` (servis tabağı), tencere (`pot`), tava (`frying_pan`), kesme tahtası (`cutting_board`), çaydanlık/semaver (`kettle`).
- **Mutfak malzemeleri & yemek modelleri:** hasat ürünleri (buğday/un çuvalı, süt bakracı/şişesi, yumurta sepeti, domates/balkabağı/mısır/elma/portakal mutfak halleri) ve pişmiş yemek modelleri.

### 12.3 G8 Mobilya & Mimari Dekor Modelleri (`glTF/GLB` — hazırlanıyor)
- **İç/dış mekân mobilyaları (şimdilik prosedürel):** `double_bed`, `sleep_mat`, `cozy_sofa`, `kitchen_counter`, `kitchen_chair`, `kitchen_bar`, `dining_table`, `study_desk`, `wardrobe`, `tv_stand`, `fireplace`, `bathtub`, `toilet`, `bathroom_sink`, `bench`, `patio_sofa_set`, `lounge_set`, `coffee_table`, `gazebo`, `wishing_well`, `water_trough`, `wheelbarrow`, `birdbath`, `hay_bale`.
- **İsteğe bağlı G6 ek gardırop GLB'leri (şimdilik peşin/korucu setleri mevcut):** şapkalar (`hat_straw`, `hat_knit_beret`, `hat_pajama_cap`) ve pijama/günlük kıyafet çeşitleri.

### 12.4 Dokular (`avlu_textures/`, 256×256 nötr açık gri %85–92, dikişsiz WebP/PNG) & Lisans Teyitleri
- **Eksik 8/30 doku slotu** (yatay kalas plakası / çivi / baklava deseni **olmayan**, saf yüzey damarı):
  - `wood` (plakasız, saf doğal ahşap damarı)
  - `painted_wood` (pürüzsüz saten boyalı ahşap)
  - `metal` (ince fırçalanmış metal — baklava dilimli sac değil)
  - `ceramic` (derzsiz porselen/seramik mikro-doku)
  - `wallpaper` (dikey çizgili / dokulu duvar kağıdı)
  - `wood_cathedral` (kavisli ceviz/maun hareli damar)
  - `wood_pine` (düz İskandinav çam damarı)
  - `plastic` (mat/saten kalıp mikro-pütür)
- **`texture_sources/` içinde hazır aday (yalnızca lisans teyidi sonrası APK'ya alınacak):**
  - `plaster` ← `walls/plastered_wall_04_diff_1k.jpg` (düz sıva)
  - `fabric` ← `fabrics/Fabric036_1K-JPG_Color.jpg` (düz nötr keten)
  - `snow` (G10 kış zemini) ← `snow/Snow004_1K-JPG_Color.jpg`
- **Lisans doğrulaması bekleyen aktif 17 WebP:** `grass`, `soil`, `stone`, `plaster`, `roof`, `brick`, `tile`, `flagstone`, `wicker_straw`, `bark`, `fabric`, `concrete`, `leather`, `velvet`, `marble`, `metal_matte`, `metal_polished`.

### 12.5 Ses Efektleri (`farm_audio/`, 89 temel anahtar / 228 dosya aktif)
Mevcut `.zip` bankasında adım, su, ağaç kesme, ateş, uyku, kapı, UI ve **inek/köpek/at/koyun/kedi/tavuk** sesleri aktif durumdadır. İsteğe bağlı foley iyileştirme eksikleri:
- `concrete` zemin adımı (şimdilik `step_stone` yeniden kullanılıyor) ve `oak` (şimdilik `step_wood` yeniden kullanılıyor).
- Mutfak doğrama (`prep_chop` bıçak-tahta ritmi), tencere fokurtusu, çay dökme/fincan sesi.
- Kazma taş vuruşu, kürek toprak kazma, süpürge/tırmık sürtünme ve el arabası tekerlek sesi.
- Ek ortam çeşitliliği (dere akışı, gece böcek/kurbağa varyasyonları).

### 12.6 UI / İkon / Menü Varlıkları (G11–G12 — Kullanıcı talimatıyla bekletildi)
- Cottagecore 9-slice panel dokuları, özel düğme/rozet çerçeveleri, renkli envanter/mutfak/gardırop simge seti (`UI-01`, `ICON-01`) henüz başlanmadı; 3D model ve doku fazı tamamlandıktan sonra ele alınacak.

---

## 14. Yeni paketler Faz 2+3+4 hazır model teslimi — `model_sources/prepared_packs_2026_12/` (mobilya/iç mekân, yapılar, dekor/props; 31.12.2026)

- **Kapsam:** Kalan 9 paket (`ultimate_house_interior` 123→122 GLB, `ultimate_furniture` 20, `furniture` 23, `farm_buildings` 13, `medieval_village` 44, `fantasy_props_megakit` 94, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) `run_packs.ps1 -Phase faz2` ile hazırlandı: **+443 statik GLB / 26.082.716 B**. Toplam katalog **876 GLB / 37.024.524 B (35,31 MiB)** — `food/` 236, `kitchen/` 197, `furniture/` 43, `bathroom/` 11, `interior/` 111, `buildings/` 23, `decor/` 52, `props/` 203. `Drawer_4` boş sahne → `excluded` (kaynak 123, GLB 122). `model_sources/` klasörü APK'ya girmez; modeller `avlu_models/` altına kopyalanır. Bu paketlerden lisans metni bekleyen 150 model (faz2 kısmı; `cooking_assets` 130 ile toplam 280) kullanıcı kararıyla (31.12.2026) oyun + APK'ya dahil edildi (`AVLU_PROGRESS.md` §43); lisansı doğrulanmış CC0 modellerin katalog entegrasyonu AI Studio'ya aittir.
- **Lisans:** 5 CC0 paket daha doğrulandı → `licenses/` altında **7 CC0 metni** (yeni: `farm_buildings`, `medieval_village`, `ultimate_furniture`, `ultimate_house_interior`, `fantasy_props_megakit_License.txt`). **`unverified` 5 paket / 280 model** (`cooking_assets` 130, `furniture` 23, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) kapsamda; ham dosya isimleri kategori bazında `prepared_packs_2026_12/RAW_FILES.md` + `manifest.pendingLicenses.<paket>.rawFilesByCategory` listelerinde; **280 modelin tamamı kullanıcı kararıyla (31.12.2026) oyun + APK'dadır, lisans metni sağlanana kadar kayıtlar `unverified` bayrağını korur** (`AVLU_PROGRESS.md` §43).
- **Ölçek/pivot (kilitli tablo):** `ultimate_house_interior` ×0.5 (temel id'ler {chair, desk, night_stand, office_chair, stool, table, table2} ×1.0), `ultimate_furniture` ×0.5, `furniture`/`farm_buildings`/`fantasy_props_megakit`/`outdoor_decorations` ×1.0, `medieval_village` bina ×1.0 / prop ×3.0, `survival_kit` ×3.0, `survival_pack` ×0.15. Yükseklikler 0,002–14,643 m (ağaç); çadır 3,73 m, balta 0,49 m, yel değirmeni 11,20 m. Tümü `BOTTOM_CENTER` (`minY = 0`).
- **Fantasy kuralları:** 5 paylaşılan trim dokusu (`fpm_metal`/`fpm_furniture`/`fpm_props`/`fpm_cloth` 2048² + `fpm_page` 4096² → 512² JPEG q85, lineer + repeat) `manifest.sharedTextures` altında; `COLOR_0` float32 VEC4 korundu (Avlu shader `vColor × uModelTint × texel`); bir modelde çoklu doku destekli; `Chest_Wood` bind pozuyla statikleşti; normal/ORM atıldı.
- **Ad çakışmaları (32):** faz1'in 433 id'si/dosyası değişmedi; çakışan her faz2 tarafı paket öneki alır (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`). 24 çakışma faz2 paketleri arası, 11'i faz1 id'lerine karşı (`bag`/`barrel`/`knife`/`cup` vb.). Tam eşleme `manifest.json` → `renamedIds.phase2.mapping`.
- **Bütçe:** 876/876 PROP uyumlu (≤12.000 üçgen, ≤512 px, ≤6 MiB CPU); faz2'de decimation gerekmedi (en yüksek `buildings/` 11.799 üçgen). En büyük GLB `furniture/bookcase_books.glb` (534.620 B); en yüksek CPU `props/chandelier.glb` (4.372.608 B).
- **Dokular:** 424 modelde 482 gömülü harita (7 benzersiz): faz1 `colormap` (200) + `cook_ramp` (130) + faz2 `fpm_*` (152 modelde 5 paylaşılan trim). Toplam 7.475.565 B.
- **Doğrulama:** `run_packs.ps1 -Phase faz2` → `AVLU_NP_DONE models=876 (faz1=433 faz2=443) bytes=37024524 tris=636505 collisions2=32 excluded=1`; `verify_packs.py` → **876/876 GLB, `ERRORS: 0`** (876/876 kaynak çapraz kontrolü: blend work GLB / fantasy `.gltf+bin` / Sketchfab kaynak GLB; kategori+ölçek+çakışma+lisans+`RAW_FILES.md` kontrolleri). **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı.**
- **Doku ikinci parti:** 40 JPEG `texture_sources/` altına eklendi (bkz. §9) — `texture_sources/` artık 76 dosya / 75.245.702 B; hepsi `unverified`.
- **Kayıt:** `prepared_packs_2026_12/manifest.json` (876 kayıt; `renamedIds.phase1/phase2`, `pendingLicenses` rawFilesByCategory, `sharedTextures`, `excluded`, `totals`), `VERIFY_REPORT.txt`, `README.md`, `RAW_FILES.md`, `licenses/` (7 CC0). Ayrıntı: `docs/AVLU-YENI-PAKETLER-PLANI.md` §8.2, `AVLU_PROGRESS.md` §42.
- **Dal:** `codex/avlu-newpacks-faz2` → `main` merge + push. **Güncelleme (01.01.2027):** 280 bekleyen model kullanıcı kararıyla oyun + APK'ya alındı (`AVLU_PROGRESS.md` §43); AI Studio ayrıca 142 CC0 mobilya/banyo/iç mekân modelini entegre etti (498 kök + 70 aktör = 568 GLB). Kalan 454 CC0 modelin (`food/` 236, `kitchen/` 67, `buildings/` 23, `props/` 128) katalog entegrasyonu ve 280 model + 76 doku lisans metinleri bekliyor.

---

## 15. 142 CC0 Mobilya/Banyo/İç Mekân Entegrasyonu + 76/76 İşlenmiş G2 Doku (31.12.2026, AI Studio)

- **Entegre edilen 3D modeller (`app/src/main/assets/avlu_models/`):**
  - `ultimate_furniture` (20 GLB, **CC0-1.0**) + `ultimate_house_interior` (122 GLB: `bathroom/` 11 + `interior/` 111, **CC0-1.0**) = **+142 statik GLB (`4,38 MiB`)**.
  - Güncel APK içi toplam: **498 statik kök GLB + 70 G5–G7 aktör GLB = 568 GLB**.
  - `InteriorCc0PackCatalog` içinde 139 yeni oyun prop'u kataloglandı; çakışan 3 mevcut ID (`bathroom_sink`, `bookshelf`, `fireplace`) yalnız spec olarak eklendi ve `visualReplacementMap` üzerinden 24 mevcut mobilya/dekor ile 7 el aracı GLB görselleştirmeye bağlandı.
  - Kalan **454 CC0 model** (`food/` 236, `kitchen/` 67, `buildings/` 23, `props/` 128) `model_sources/prepared_packs_2026_12/` altında sonraki entegrasyon aşamasını bekliyor.
- **İşlenen G2 dokular (`tools/g2_process_all.py` → `texture_sources/processed_g2/`):**
  - `texture_sources/` altındaki **76/76** ham kaynak 256×256 nötr gri, tam opak, dikişsiz (`maxEdgeDiff = 0`), kayıpsız WebP formatına dönüştürüldü (`2.672.788 B` + `manifest_g2.json`).
  - **Aktif atlas (`app/src/main/assets/avlu_textures/`): 30/30 slot dolu** (`8×4 = 2048×1024 = 8 MiB VRAM`). Doldurulan 8 eksik slot: `wood` (`fine_grained_wood_col_1k`), `painted_wood` (`PaintedWood007C`), `metal` (`Metal010`), `ceramic` (`Porcelain001`), `wallpaper` (`Wallpaper002A`), `wood_cathedral` (`natural_walnut_veneer`), `wood_pine` (`coated_pine`), `plastic` (`Plastic013A`). Yükseltilen 2 slot: `plaster` (`plastered_wall_04`), `fabric` (`Fabric036`).
- **Lisans notu (korundu):** Eklenen 142 model **CC0-1.0** doğrulandı. `texture_sources/` ve `texture_sources/processed_g2/` altındaki **76 dokunun tamamı** ile atlasa alınan 10 yeni/güncel WebP **`unverified`** durumundadır (ticari dağıtım öncesi lisans metni teyidi gerekir).
- **Çam çeşitlendirmesi (`PineVarietyCatalog`):** `pine_tree_1.glb` ve `pine_tree_5.glb` ek dosya kopyalamadan boyut/orantı/iğne-kabuk tonu varyasyonlarıyla Batı Ormanı'ndaki 13 çamı değiştirir (eski konili prosedürel çam kaldırıldı) ve *Doğa → Ağaçlar* altına 4 yeni çam çeşidi (`pine_tree_silver`, `pine_tree_emerald`, `pine_tree_alpine`, `pine_tree_dwarf`) ekler.
- **Tüm yapraklı ağaç ve çalı çeşitlendirmesi (`NatureVarietyCatalog`):** Batı Ormanı'ndaki 11 yapraklı ağaç (`common_tree_3/5`, `maple_tree`, `birch_tree`, `twisted_tree_3`), 9 orman altı çalı/eğrelti (`bush_common`, `bush_common_flowers`, `flowering_bush`, `leafy_bush`, `fern_1`) ve avludaki eski prosedürel ağaç/çalılar (`oak_tree`, `cypress_tree`, `tree_cherry`, `tree_lemon`, `tree_peach`, `blossom_bush`) çift GLB kopyalamadan boyut, oran, mevsimsel yaprak/çiçek/meyve tonlarıyla hazır modellere taşındı; eski prosedürel küre-küme ağaç ve çalı kurucuları kaldırıldı ve kataloğa 6 yeni çeşit (`oak_tree_ancient`, `maple_tree_golden`, `birch_tree_silver`, `bush_rose`, `bush_lavender`, `bush_boxwood`) eklendi.

---

## 16. Yeni Paketler — Lisans Durumu ve Entegrasyon Faz 5 Doğrulaması (02.01.2027, OpenCode)

- **Bekleyen lisans (280 model, `unverified` — korundu):** `model_sources/prepared_packs_2026_12/manifest.json` → `pendingLicenses` 5 paket ve `README.md` "Lisans metni bekleyen paketler" tablosu birebir aynı:**

  | Paket | Model | Lisans durumu |
  |---|---|---|
  | `cooking_assets` | 130 | `unverified` |
  | `furniture` | 23 | `unverified` |
  | `outdoor_decorations` | 52 | `unverified` |
  | `survival_kit` | 43 | `unverified` |
  | `survival_pack` | 32 | `unverified` |
  | **Toplam** | **280** | **`pendingLicenses`** |

  - Kod tarafı tek doğruluk kaynağı `PendingPackCatalog.kt` (280 kayıt; oyunda 279 — `coffee_table` → `fur_coffee_table` spec-only alias, `inGameCatalog=false`) + `PendingPackModelSpecs.kt` (280 spec; **tümünde `allowMaterialTint = false`**, `allowProceduralFallback = true`). Faz 5'te `Phase5LicenseStatusTest` ile kilitlendi; lisans metni sağlandığında bilinçli güncellenir.
- **APK envanteri (02.01.2027 doğrulaması):** **498 kök statik GLB + 70 aktör GLB = 568 GLB**, `app/src/main/assets/avlu_models/` toplam **43,86 MiB** (142 CC0 iç mekân + 280 bekleyen + 76 önceki + 70 aktör). Kalan **454 CC0 model** (`food/` 236, `kitchen/` 67, `buildings/` 23, `props/` 128) sonraki katalog entegrasyonunu bekliyor.
- **Dokümanlar:** Entegrasyon faz durumu ve emülatör/cihaz görsel kabul listesi → `docs/AVLU-YENI-PAKETLER-PLANI.md` §9 durum özeti + §10; ortak takip → `docs/AVLU-FAZ-TAKIBI.md` (E5); ayrıntılı ilerleme → `AVLU_PROGRESS.md` §65.
- **Korunan kısıtlar:** 280 model `unverified`/`pendingLicenses`; prosedürel fallback'ler ve mevcut etkileşimler bozulmadı; bütçeler ≤12.000 üçgen / ≤512 px doku / 48 MiB CPU glTF LRU (HIGH).

