# G1 — İsteğe bağlı bitmap yüzey dokuları

Mevcut OpenGL ES 2.0 renderer, vertex malzeme kimlikleri ve MaterialFinishCatalog korunur. Bu ek yol yalnızca geçerli bitmap bulunursa kullanılır; normal dünya, skin/saç/cam/su ve yüklenmemiş malzemeler mevcut shader görünümünü sürdürür.

## Dosya yerleşimi

- Üretim/oyun varlıkları: `app/src/main/assets/avlu_textures/`
- Debug örnek: `app/src/debug/assets/avlu_textures/wood.png` — özgün, nötr gri teknik test deseni; seçilmiş nihai hand-painted doku değildir. Release APK'ya dahil edilmez. G2'de gerçek wood dokusu eklendiğinde debug örneğini kaldırın veya debug önceliğini bilinçli yönetin.
- Kare, dikişsiz, opak PNG/WebP. Aynı adın her iki uzantısı varsa WebP tercih edilir. Albedo, mevcut vertex rengiyle çarpılır. Renkli desen ve ayrı UV ölçekleri ileride gerektiği gibi genişletilebilir.
- Filtreleme ve boyut sınırlarını göz önüne alarak yükleyici resmi önce en fazla yaklaşık 512 px olacak şekilde örnekler; atlas iç bölgesi 248 px. Eksik/bozuk/uyumsuz varlık eski prosedürel görünümü korur.

Geçerli dosya adları (uzantı hariç): grass, soil, wood, stone, tile, roof, fabric, plaster, metal, brick, wallpaper, flagstone, leather, ceramic, painted_wood, wicker_straw, bark, concrete, wood_cathedral, wood_pine, plastic, velvet, marble, metal_matte, metal_polished.

## Teknik yaklaşım ve sınırlar

- Tek 2048 × 1024 RGBA atlas (8 MiB GPU ham piksel boyutu), 32 sabit 256 px slot; her slotta 248 px içerik ve 4 px karşı kenardan sarılmış dolgu. Atlas yalnızca geçerli aday dosya bulunduğunda oluşturulur ve EGL context başına bir kez yüklenir.
- Bir sampler, mevcut batch yapısı ve dominant düzlem/dünya bazlı UV. Doku yerinde tekrar eder; dünya koordinatlı olduğu için taşınan/döndürülen objede desenin dünyaya bağlı kalması bu ilk yaklaşımın bilinen sınırıdır.
- Alfa kanalı atlas slotu bulunup bulunmadığını belirtir; model alfası/gloss/ışık/kar ve diğer işlemler korunur. Mevcut malzeme tanımları değiştirilmez.
- Bilerek mipmap yok (atlas tile'ları arasında uzak LOD taşmasını önlemek için). G2'de uzak mesafe aliasing, maksimum atlas çözünürlüğü, mip-safe atlas veya başka GPU çözümü gerçek cihazda değerlendirilmelidir.
- Shader'ın dokulu varyantı derlenemezse orijinal prosedürel shader yeniden denenir. Doku bulunmayan release'de özgün shader yolu kullanılır.
- G1 yalnızca albedo prototipidir; normal/roughness, özel doku yoğunluğu, model-local UV ve gerçek PBR malzeme desteği bu adımda tamamlanmış sayılmaz.

## Test

1. CI'da Kotlin derlemesi ve Farm3DTextureAtlasLayoutTest.
2. Debug APK'da normal bahçe/test bahçesinde ahşap test desenini gör. Ahşap rengi değiştiğinde desen kalmalı; taş/çim gibi örneksiz alanlarda mevcut görünüm sürmeli.
3. Büyük duvar ve mobilya boyutlandırmada, kamera çevirmede ve gece/kar görünümünde regresyon olup olmadığını kontrol et.
4. Arka plana alıp geri dönerek EGL context yeniden yaratıldığında doğru yükleme olup olmadığını dene.
5. Düşük ve yüksek grafik ayarlarında ve gerçek cihazda FPS/frame time, görüntü kalitesi ve bellek ölç.
6. Release APK'da test deseninin paketlenmediğini ve doku yokken önceki görünümün korunduğunu doğrula.

Uygulama hazır paket seçimini G2'ye bırakır. Bu rehber teknik seçenekleri tanımlar; sonraki ajanlar gerekçeli alternatifler önerebilir.
