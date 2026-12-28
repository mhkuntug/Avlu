# Avlu — Doku paketi part 2 (ham kaynak teslimi)

**Kaynak klasör:** `C:\Users\MHKun\Avlu ham\doku` (36 dosya, ~42 MB).  
**Bu teslimin amacı:** AI Studio'nun G2/G10 dokü ihtiyaçlarına ham baseColor kaynaklarını düzenli, ailelerine ayrılmış ve manifestli biçimde ulaştırmak. Bu klasör APK'ya girmez; oyun varlıkları AI Studio tarafından mevcut G2 kurallarına göre işlenip `app/src/main/assets/avlu_textures/` altına alınır.

## Klasör düzeni

| Aile | Dosya sayısı | Önerilen kullanım |
|---|---:|---|
| `fabrics/` | 12 | Kumaş/deri desen ailesi: velvet (`velour_velvet`) Tier 3 eksik slotunun birincil adayı; korduroy, saten, checkered, faux fur, waffle, Fabric036/087 ve `fabric_pattern_07` renk varyantları kumaş kataloğu/yeni slot kararı için aday. Özgün desenler nötr griye çevrilmez. |
| `marble/` | 3 | Tier 3 eksik `marble` slotu; birincil aday önerisi `Marble016`, alternatifler `012`/`023`. |
| `metals/` | 6 | Tier 3 eksik `metal_matte` (`Metal009`) ve `metal_polished` (`Metal011`) birincil adayları; metal plaka, kutu profili ve paslı metal varyantları yeni slot/eskime görünümü kararı için aday. |
| `wood/` | 3 | `Planks005` parke/tahta alternatifi; `PaintedWood007B/008A` boyalı ahşap yüzeyler için yeni slot kararı. |
| `walls/` | 4 | `plastered_wall_04` mevcut `plaster` alternatifi; kare duvar fayansı, bambu duvar ve beton yüzeyi yeni slot adayları. |
| `tiles/` | 2 | Mevcut `tile` slotu için alternatif adaylar (`Tiles071/081`). |
| `ground/` | 1 | `Ground103` mevcut `soil` slotu için alternatif aday. |
| `snow/` | 3 | Kış zemin katmanı/kar birikimi görselleri; G10 mevsim efekti kararı bekler, atlas tint slotu değildir. |
| `leaves/` | 2 | 4096×4096 yaprak kaynakları; foliage/yaprak atlası için 512 px'e küçültme hedefi. |

## İşleme kuralları (mevcut G2 sözleşmesi)

- Yalnız baseColor/albedo kullanılır; normal/roughness/height/AO haritası yok ve eklenmez.
- Tint atlasına girecek yüzeyler 256×256 kare, tam opak, dikişsiz, kayıpsız WebP ve nötr açık gri olacak biçimde normalize edilir (`AVLU_ASSETS.md` §5).
- Özgün renkli desenler (kumaş/deri, mermer, metal, boya ahşap, yaprak) nötrleştirilmez; bunlar ya ayrı zengin doku slotları ya da model bazlı materyal seçenekleri olarak değerlendirilir — slot/kimlik kararı AI Studio'dadır.
- Kare olmayan kaynaklar (`crepe_satin`, `curly_teddy_checkered`, `faux_fur`, `ribbed_corduroy`, `velour_velvet`, `waffle_pique`) işlenirken merkez kırpımla karelenir; manifest bu dosyaları işaretler.
- 4K yaprak PNG'leri hedef çözünürlüğe küçültülür; orijinaller depoya girmez.

## Lisans durumu (önemli)

Bu teslim **lisans doğrulaması olmadan** hazırlanmıştır: kaynak klasörde lisans belgesi bulunmuyordur. Dosya adı kalıpları Quaternius CC0 dokü paketleriyle uyumlu görünüyor; ancak APK'ya hiçbir doku, paketin `License.txt`'i (`Avlu ham` klasörüne) yüklenip CC0 (veya eşdeğer dağıtım izni) teyit edilmeden alınmamalıdır. AI Studio, kullanacağı her aile için lisans dosyasını istemeli ve `AVLU_ASSETS.md` envanterine işlemelidir.

## Manifest

`manifest.json` her dosya için şunları içerir: teslim içi yol, aile, önerilen kullanım, bayt, genişlik/yükseklik, karelik bayrağı, SHA-256 ve işleme notu; `licenseState: unverified` alanı lisans teyidi tamamlanana kadar korunur.
