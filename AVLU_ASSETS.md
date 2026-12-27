# Avlu — Varlık, Lisans ve Entegrasyon Kaydı

**Başlangıç:** 26 Aralık 2026  
**Güncelleme:** 27 Aralık 2026 (G1 denetimi & G2 somut doku ihtiyaç listesi)  
**Referanslar:** [Görsel gelişim rehberi](AVLU_GORSEL_GELISTIRME_README.md) · [İlerleme ve devir kaydı](AVLU_PROGRESS.md)

Bu dosya AI Studio, Antigravity ve GPT/Codex'in aynı varlıkları yanlışlıkla yeniden indirmesini veya farklı lisans/formatlarla tekrar eklemesini önlemek için ortak envanterdir. Proje içindeki gerçek dosyalar, güncel katalog ve lisans metinleri esas alınır.

## 1. Seçim ölçütleri

- Görsel öncelik **hand-painted**; uyum ve verimlilik gerektiğinde **soft stylized** veya uyumlu yarı gerçekçi varlık kullanılabilir.
- Doğal sıcak Anadolu/Akdeniz ve masalsı öğeler (`AVLU_GORSEL_GELISTIRME_README.md` §3), orta detay, mobil performans.
- Ücretsiz, ticari kullanıma ve oyun içinde dağıtıma izin veren lisans (**CC0 tercih edilir**; gerekirse atıf yapılabilir).
- Mevcut `vColor.rgb * surface.rgb` tint modeli nedeniyle `MaterialFinishCatalog` renkleriyle kullanılan dokuların **yüksek parlaklıklı nötr gri / açık nötr albedo** olması kritik gereksinimdir (koyu kahve/koyu renkli doku koyu boyayla çarpılınca aşırı kararır).
- Teknik format: Kare (`512x512` önerilen kaynak; yükleyici `248x248` + 4 px dikişsiz gutter olarak paketler), **tam opak (alpha=255)**, **seamless (dikişsiz)**, **WebP (kayıpsız/yüksek kalite) veya PNG**.

## 2. Paket adayları

| ID | Tür | Aday / kaynak | Lisans veya kapsam notu | Durum |
|---|---|---|---|---|
| TEX-01 | Texture Pack | [StylizedTextures](https://stylizedtextures.com/browse) | [Koşullar](https://stylizedtextures.com/terms): ücretsiz dokular aksi belirtilmedikçe CC0; Patreon kaynak dosyaları ayrı koşullarda olabilir. Yalnızca temel albedo (`BaseColor`/`Diffuse`) haritaları yeterlidir. | Aday |
| TEX-02 | Texture Pack (alternatif/ek) | [Poly Haven](https://polyhaven.com/textures) / [AmbientCG](https://ambientcg.com/) | Tamamı **CC0**, yüksek kaliteli dikişsiz dokular. Soft-stylized/hand-painted uyumu için renk/kontrast yumuşatılarak Avlu'ya uyarlanabilir. | Aday |
| ENV-01 | Çevresel 3D modeller | Henüz seçilmedi | Ağaç/bitki/kaya/hayvan; ücretsiz ticari kullanım, görsel ve teknik uyum. | Araştırılacak |
| CHAR-01 | Character Pack | [Quaternius Universal Base Characters](https://quaternius.com/packs/universalbasecharacters.html) | CC0 olarak sunulan aday; ücretsiz sürüm kapsamını, rig, yüz/vücut değişimi ve kıyafet olanaklarını doğrula. | Aday |
| ANIM-01 | Animation Pack | [Quaternius Universal Animation Library](https://quaternius.com/packs/universalanimationlibrary.html) | Ücretsiz sürüm, lisans ve seçilen rig ile gerçek uyumu kontrol et. | Aday |
| PROP-01 | Mobilya / dekor | Henüz seçilmedi | Dinamik boyutlandırmaya uygun mevcut, modüler veya hazır modeller. | Araştırılacak |
| UI-01 | UI / GUI Pack | Henüz seçilmedi | Krem/yeşil cottagecore, hafif şeffaf; mevcut menü biçimine uyarlanabilir. | Araştırılacak |
| ICON-01 | Icon Pack | Henüz seçilmedi | Renkli çizim; GUI ve kataloglarla uyum. | Araştırılacak |

## 3. G2 Doku İhtiyaç Listesi ve İndirme Gereksinimleri

Hedef klasör: `app/src/main/assets/avlu_textures/`  
Dosya adı kuralı: Aşağıdaki **tam dosya adı** + `.webp` (tercih edilen) veya `.png`.

> **Not:** `PLAIN`, `FOLIAGE`, `WATER`, `SKIN`, `HAIR`, `GLASS`, `FROSTED_GLASS` malzemeleri şeffaflık, animasyon ve Fresnel nedeniyle G2 atlasında doku gerektirmez; shader-tabanlı kalır.

### Öncelik 1 (Tier 1 — Sahne ve Yapı Omurgası: 8 doku -> `1024x512` atlas, 2 MiB VRAM)
Oyunda en sık görülen ve dünyayı hemen dönüştürecek 8 temel yüzey:

| Dosya adı (`.webp`/`.png`) | Kod içi kullanım | Renk / Albedo kuralı | İstenen görsel karakter |
|---|---|---|---|
| `wood` | 130+ yer (mobilya, kapı, çit, kiriş) | **Nötr açık gri (ort. %82–90 parlaklık)** — tüm `MaterialFinishCatalog` ahşap renkleriyle çarpılır | Yumuşak hand-painted doğal ahşap damarı |
| `grass` | Tüm bahçe/orman zemini | Açık nötr gri veya G2'de vertex yeşili nötrlenirse zeytin/adaçayı hand-painted | Çimen öbekleri, yumuşak çayır dokusu |
| `soil` | Tarla parselleri, dikim yatakları | Açık-orta nötr (veya kahve albedo + nötr vertex) | Hafif kesekli, sıcak verimli bahçe toprağı |
| `stone` | Duvarlar, bahçe yolları, temel | **Nötr açık gri** (`MaterialFinishCatalog` taş tonlarıyla uyumlu) | Anadolu/Akdeniz yontma/kırma taş örgü |
| `plaster` | Ev dış ve iç duvarları (Anadolu/Akdeniz sıva) | **Nötr beyaz/açık gri** (duvar boyası renklerini bozmaz) | Sıcak el sıvası, hafif mala dokusu |
| `roof` | Ev ve ahır kiremit çatıları | Açık nötr veya sıcak kiremit (vertex rengi ile uyumlu) | Akdeniz oluklu / balık sırtı kiremit |
| `brick` | Şömine, bahçe duvarı, fırın, çatı/cephe | Açık nötr veya sıcak pişmiş tuğla | Derzli sıcak kil tuğla örgü |
| `tile` | Banyo, mutfak, veranda zemini | **Nötr açık gri** (seramik/zemin renk seçimleri için) | Hafif derzli kare seramik/karo |

### Öncelik 2 (Tier 2 — İç Mekân ve Mobilya Zenginliği: +8 doku -> toplam 16, `1024x1024`, 4 MiB VRAM)

| Dosya adı (`.webp`/`.png`) | Kod içi kullanım | Renk / Albedo kuralı | İstenen görsel karakter |
|---|---|---|---|
| `fabric` | Koltuk, yatak, perde, halı, kıyafet (50+ yer) | **Nötr açık gri** | Yumuşak dokuma keten / pamuk kumaş |
| `painted_wood` | Dolaplar, pencere çerçeveleri, boyalı mobilya (26 yer) | **Nötr çok açık gri (%88–95)** | İnce fırça izli saten boyalı ahşap |
| `metal` | Menteşe, kulp, lamba, fener, boru (126 yer) | **Nötr açık gri** | İnce fırçalanmış metal yüzeyi |
| `ceramic` | Küvet, lavabo, saksı, kupa (34 yer) | **Nötr çok açık gri (%90–96)** | Pürüzsüz sırlı seramik mikrodoku |
| `flagstone` | Bahçe yürüyüş taşları | Açık nötr gri | Yosunlu/doğal kayrak bahçe taşı |
| `wicker_straw` | Sepet, veranda mobilyası, saman balyası | Açık sıcak nötr | Örgü hasır / saman lifi |
| `concrete` | İç mekân temel döşemesi | Nötr açık gri | Pürüzsüz malalanmış beton |
| `wallpaper` | Oda duvar kağıdı | **Nötr açık gri** | İnce dokulu çizgili / keten duvar kağıdı |

### Öncelik 3 (Tier 3 — Özelleştirme Kataloğu İnce Detayları: +9 doku -> toplam 25, `2048x1024`, 8 MiB VRAM)
`MaterialFinishCatalog` alt türlerini birbirinden iyice ayırmak için:

- `wood_cathedral` (Ceviz/Maun/Bal meşe için kavisli hareli ahşap damarı — nötr açık gri)
- `wood_pine` (Huş/Çam/Dişbudak için düz İskandinav damar + hafif budak — nötr açık gri)
- `leather` (Eyer, bot, kemer için pütürlü deri — nötr açık gri)
- `plastic` (Mat/saten kalıp plastik için ultra ince mikro-pütür — nötr çok açık gri)
- `velvet` (Zümrüt/bordo kadife için yumuşak hav dokusu — nötr açık gri)
- `marble` (Beyaz mermer, traverten, granit için akışkan damar — nötr açık gri)
- `bark` (Ağaç gövdeleri için dikey yarıklı kabuk)
- `metal_matte` (Dövme/toz boya demir için kumlanmış pütür — nötr açık gri)
- `metal_polished` (Krom/pirinç/bakır için ince parlak çizgi — nötr çok açık gri)

## 4. Gerçek varlık envanteri

G1 dalında yalnızca özgün, debug-only teknik örnek eklendi; henüz seçilmiş üçüncü taraf üretim dokusu entegre edilmedi.

| Kimlik | Varlık / paket | Projedeki dosya yolu | Lisans / kaynak | Ölçü / format | Kullanım | Durum |
|---|---|---|---|---|---|---|
| G1-DEMO-WOOD | Özgün gri test deseni | `app/src/debug/assets/avlu_textures/wood.png` | Proje için üretilmiş teknik örnek; dış kaynak yok | 64 × 64 PNG, 8-bit RGB opak (ort. 229/255) | Yalnızca debug, `WOOD` (ID 3); çalışma anında `256x256` POT atlasa sarılır | Denetlendi & Robolectric ile test edildi; canlı emülatör/cihaz görsel testi bekliyor |

**Durumlar:** Aday · İndirildi · Lisans doğrulandı · Optimize edildi · Entegre · Test edildi · Kullanılmayacak.

## 5. Varlık hazırlama notları

- İndirilecek paketlerden yalnızca **BaseColor / Albedo / Diffuse** görsellerini almak yeterlidir (Normal/Roughness/Height/AO haritaları G1/G2 renderer'da kullanılmadığı için APK'ya eklenmemelidir).
- İlk aşamada **Öncelik 1 (8 doku)** indirilip `256x256` veya `512x512` WebP/PNG formatında `app/src/main/assets/avlu_textures/` altına konduğunda tüm oyun tek bir `1024x512` (`2 MiB` VRAM) atlasla dramatik biçimde yenilenir; Öncelik 2–3 aşamalı eklenebilir.
- Lisans metni ve kaynak URL her varlık eklendiğinde yukarıdaki envantere işlenmelidir.

## 6. Güncelleme ve devir

| Tarih | İşlem | Kaynak / varlık | Not |
|---|---|---|---|
| 26.12.2026 | Planlama | Paket adayları ve doku ihtiyaçları | İlk envanter oluşturuldu. |
| 27.12.2026 | G1 Denetimi & G2 Listesi | `G1-DEMO-WOOD` doğrulandı; Tier 1–3 G2 listesi eklendi | `wood.png` pixel/alfa/sarma analizi yapıldı; G2 için albedo parlaklık/tint kuralı netleştirildi. |
