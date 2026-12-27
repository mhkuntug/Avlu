# G1 — İsteğe bağlı bitmap yüzey dokuları

Mevcut OpenGL ES 2.0 renderer, vertex malzeme kimlikleri ve `MaterialFinishCatalog` korunur. Bu ek yol yalnızca geçerli bitmap bulunursa kullanılır; normal dünya, foliage/su/cam/skin/saç ve yüklenmemiş malzemeler mevcut prosedürel shader görünümünü sürdürür.

## Dosya yerleşimi

- Üretim/oyun varlıkları: `app/src/main/assets/avlu_textures/`
- ~~Debug örnek: `app/src/debug/assets/avlu_textures/wood.png`~~ — G1'in özgün, nötr gri (`64 × 64`, ort. parlaklık `229/255`) teknik test deseniydi. **G2'de (27.12.2026) kaldırıldı:** üretim `app/src/main/assets/avlu_textures/wood.webp` dosyası eklendiğinden debug örneği işlevsiz ve yanıltıcıydı.
- Kare, dikişsiz, opak PNG/WebP. Aynı adın her iki uzantısı varsa WebP tercih edilir. Albedo, mevcut vertex rengiyle çarpılır (`vColor.rgb * surface.rgb`); bu nedenle renk paleti seçilen malzemelerde (ahşap, kumaş, sıva, plastik, seramik vb.) parlak nötr albedo kullanılmalıdır.
- Yükleyici varlık akışını tek seferde okur, en fazla ~512 px olacak şekilde örnekler; her tile `248 × 248` iç alan + `4 px` karşı kenardan sarılmış dikişsiz dolgu ile `256 × 256` RGBA'ya hazırlanır. Eksik/bozuk/yarı saydam varlık eski prosedürel görünümü korur.
- **G2 üretim seti (27.12.2026):** `256 × 256`, nötr gri, opak, kayıpsız WebP (VP8L) 11 dosya: `wood`, `grass`, `soil`, `stone`, `plaster`, `roof`, `brick`, `tile`, `flagstone`, `wicker_straw`, `bark` (toplam 505,6 KiB; yükleyicide `4 × 4` = `1024 × 1024` / 4 MiB VRAM atlas). Kalan 14 slot (`fabric`, `metal`, `painted_wood`, `ceramic`, `concrete`, `wallpaper`, `wood_cathedral`, `wood_pine`, `leather`, `plastic`, `velvet`, `marble`, `metal_matte`, `metal_polished`) kaynak sette uyumlu doku bulunmadığından **bilinçli olarak boş** bırakıldı ve prosedürel shader'ı kullanır. Ayrıntılar: [AVLU-G2-TEXTURES.md](AVLU-G2-TEXTURES.md) ve [AVLU_ASSETS.md](../AVLU_ASSETS.md).

Geçerli dosya adları (uzantı hariç): `wood`, `grass`, `soil`, `stone`, `plaster`, `roof`, `brick`, `tile`, `fabric`, `metal`, `painted_wood`, `ceramic`, `flagstone`, `wicker_straw`, `concrete`, `wood_cathedral`, `wood_pine`, `wallpaper`, `leather`, `plastic`, `velvet`, `marble`, `bark`, `metal_matte`, `metal_polished`.

## Teknik yaklaşım ve sınırlar (G1 denetimi sonrası)

- **Arka plan ön-çözümleme + sıkı güç-2 (POT) atlas + 32×1 LUT:** PNG/WebP decode ve `256 × 256` gutter sarma işlemi `avlu-texture-preload` arka plan iş parçacığında `GLSurfaceView` açılışını bloklamadan yapılır. GL thread'inde yalnızca yüklü dokular kadar en küçük POT ızgara ayrılır (ör. 1 doku için `256 × 256` = 256 KiB VRAM; 8 doku için `1024 × 512` = 2 MiB; 16 doku için `1024 × 1024` = 4 MiB; tam 25 doku için `2048 × 1024` = 8 MiB) ve tek yeniden kullanılabilir `256 KiB` direct `ByteBuffer` ile `glTexSubImage2D` üzerinden yüklenir. `32 × 1` `GL_NEAREST` LUT (`uMaterialLut`) hangi `matId` değerinin hangi hücrede olduğunu tutar.
- **Shader erken-çıkış ve `highp` UV:** Fragment shader önce `uMaterialLut` ile aktif tile olup olmadığını kontrol eder. Aktifse prosedürel `fbm`/`vnoise` dalı tamamen atlanır ve yalnızca malzemenin hafif parlaklık/Fresnel tepkisi (`TILE`, `METAL*`, `CERAMIC`, `VELVET`, `PAINTED_WOOD`, `LEATHER`, `PLASTIC`) korunur. `vWorldPos`, `uv` ve `atlasUV` destekleyen GPU'larda `highp` (`AVLU_HIGHP`) olarak hesaplanır; bu sayede Adreno/Mali GPU'larda `mediump` fp16 texel kayması önlenir.
- **Bilinen G1 sınırları:** Triplanar dünya koordinatları (`fract(uv)` = 1 m tekrar) kullanılır; taşınan/döndürülen objelerde desenin dünya koordinatına bağlı kalması, normal/roughness PBR haritaları, malzeme bazlı UV ölçeği ve mipmap/anizotropik mesafe yumuşatması G2/G3 kapsamında değerlendirilir.
- **Fallback:** Shader'ın dokulu varyantı derlenemezse atlas ve LUT dokuları silinir ve özgün prosedürel shader yeniden derlenir. Doku bulunmayan release'de özgün shader yolu kullanılır.

## Test

1. JVM + Robolectric testleri: `Farm3DTextureAtlasLayoutTest` (5 test) ve `Farm3DTextureAtlasTest` (1 test; G2'de 11 üretim tile'ı, opaklık, nötr gri ve `4 × 4` kompakt atlas beklentisiyle güncellendi).
2. Cihaz/emülatörde (henüz yapılmadı): `wood.webp` ve diğer 10 üretim dokusunun görünümünü, ahşap rengi değiştiğinde desenin tint ile korunduğunu, doku bulunmayan 14 malzemede (kumaş, metal, seramik vb.) prosedürel görünümün sürdüğünü doğrula.
3. Büyük duvar ve mobilya boyutlandırmada, kamera çevirmede ve gece/kar görünümünde regresyon olup olmadığını kontrol et.
4. Arka plana alıp geri dönerek EGL context yeniden yaratıldığında doğru yükleme olup olmadığını dene.
5. Düşük ve yüksek grafik ayarlarında ve gerçek cihazda FPS/frame time, görüntü kalitesi ve belleği ölç.
6. Release APK'da atlasın `avlu_textures/*.webp` (11 dosya, ~506 KiB) olarak paketlendiğini, artık debug test deseni bulunmadığını ve lisans teyidi tamamlanana kadar dış dağıtım yapılmaması gerektiğini doğrula.
