# Avlu — Görsel Yenileme ve Geliştirme Rehberi

**Tarih:** 26 Aralık 2026  
**Hedef kitle:** Google AI Studio, Google Antigravity ve projede çalışan diğer geliştiriciler/AI ajanları.  
**Durum:** Proje sahibinin onayladığı tasarım kararları ve aşamalı geliştirme planı. Tamamlanmış işlerin raporu değildir.

## 1. Bu belge nasıl kullanılmalı?

Avlu, Android üzerinde geliştirilen, bahçecilik, ev yaşamı, inşaat, dekorasyon ve karakter etkileşimlerini birleştiren özgün bir 3D yaşam simülasyonudur. Yeni hedef, mevcut oynanışın özgürlüğünü kaybetmeden oyunun görsel kalitesini ve sürdürülebilir geliştirme altyapısını yükseltmektir.

Bu belge, proje sahibiyle yapılan 40 maddelik tasarım görüşmesinin ve sonraki motor kararının sonucudur. **Bir kod uygulama reçetesi değildir.** Burada belirtilen kullanıcı tercihlerini hedef olarak kabul edin; teknik çözümü, sınıf/dosya yapısını, algoritmaları ve paketleri güncel projeyi inceleyerek belirleyin.

- **Karar:** Kullanıcının açıkça seçtiği yön veya korunması istenen özellik.
- **Öneri:** Daha verimli veya güvenilir sonuç için değerlendirilebilecek yaklaşım; gerektiğinde değiştirilebilir.
- **Sonraya bırakılan:** İlk görsel yenilemenin ön koşulu olmayan, ileride geliştirilebilecek özellik.
- **Güncel durum:** GitHub'daki son kod ve gerçek test sonuçlarıyla saptanır. Bu belge, bir özelliğin kesinlikle tamamlandığı veya eksik olduğu anlamına gelmez.

Mevcut kodla bu belge arasında çelişki varsa önce kodu ve davranışı inceleyin. Daha yaratıcı, daha kaliteli, daha az maliyetli ya da daha güvenilir bir yöntem bulursanız kullanıcının hedeflerine sadık kalarak önerin veya görev kapsamında uygulayın; önemli bir ürün kararı değişiyorsa gerekçesini açıklayın. Hata araştırma, test geliştirme, mimari iyileştirme ve alternatif çözüm üretme konusunda serbestsiniz. Bu plan, ilgisiz mevcut işlere müdahale etme veya tüm aşamaları tek seferde gerçekleştirme talimatı değildir.

## 2. Teknik ve iş akışı kararları

### 2.1. Oyun motoru

**Kesin karar: Motor değiştirilmeyecek.** Mevcut Kotlin/OpenGL tabanlı Android projesi geliştirilmeye devam edecek. Unity veya Godot'a geçiş bu planın kapsamında değil. Yeni bir motor kurulumu veya proje dönüşümü, yalnızca kullanıcı ileride bu kararı yeniden açarsa değerlendirilebilir.

Gerekçe: AI Studio'nun Android geliştirme ve emülatör deneyimini, Antigravity ile yerel geliştirmeyi, GitHub senkronizasyonunu ve mevcut Android APK/CI/CD iş akışını korumak istiyoruz. Motor değiştirmeden dokulu malzemeler, dış modeller, karakter iskeletleri ve animasyonlar için gerekli yetenekleri aşamalı kazanmak hedefleniyor.

Mevcut kodda zaten karşılanan ihtiyaçları tekrar yazmayın. Motor içindeki eksik veya sınırlı yetenekleri önce tespit edin. Uygun açık kaynak kütüphaneler veya mevcut Android/OpenGL yetenekleri kullanılabilir; seçimde lisans, bakım, performans ve entegrasyon maliyeti dikkate alınsın.

### 2.2. Mevcut proje bağlamı

- Google AI Studio ve Antigravity ile çalışma devam edecek; GitHub ortak kaynak noktasıdır. Birden fazla geliştirici/ajan aynı projede çalışabildiğinden güncel dalı ve bekleyen değişiklikleri kontrol edin, çakışan çalışmaları ezmeyin.
- Mevcut Android derleme, imzalama ve GitHub Actions üzerinden APK üretimi korunmalı. Gizli anahtarlar, imzalama bilgileri ve kimlik bilgileri kaynak koda eklenmemeli.
- Firebase, hesap/oturum, veri, hava durumu ve ses altyapısı bu görsel yenileme nedeniyle gereksiz yere değiştirilmemeli. Kullanıcı daha önce Firebase hava durumuna dokunulmamasını istemiştir; görsel hava efektleri mevcut hava verisini kullanabilir.
- Mevcut kullanıcıların bahçelerini yeni sisteme taşımak bir zorunluluk değil. Kullanıcı yeni görsel sürümde **sıfırdan bahçe kurmaya razı**. Bu karar, mevcut veritabanını veya kullanıcı hesaplarını izinsiz silme yetkisi değildir; gerekiyorsa kontrollü yeni başlangıç/test verisi veya uygun sürümleme yöntemi seçin.
- Oyun içi işlevsel davranışları, görsel katman değiştirilirken koruyun. Örneğin eski model kullanılamıyorsa işlevini ve etkileşim noktalarını yeni modelde yeniden sağlayın.

## 3. Görsel kimlik ve sanat yönü (onaylı)

| Konu | Kullanıcı tercihi |
|---|---|
| Genel tarz | Öncelikle **hand-painted** estetiği; gerektiğinde soft stylized, ardından uyumlu yarı gerçekçi öğeler. Geçişler estetik bütünlük, performans ve verimlilik açısından değerlendirilir. |
| Palet | Önce doğal ve sıcak, ardından masalsı. Zeytin/adaçayı yeşili, krem, taş, ahşap, kiremit ve doğal tonlar uygun bir başlangıç örneğidir; kesin renk kodları belirlenmedi. |
| Mimari | Temelde Anadolu ve Akdeniz mimarisi, ardından masalsı kır evi ögeleri. Oyuncunun farklı mimari tarzlar oluşturabilmesi engellenmemeli. |
| Detay düzeyi | Orta detaylı, dengeli; ne çıplak geometrik görünüm ne de zorunlu fotogerçekçilik. |
| İç/dış tutarlılık | Karakter, bitki, eşya, yapı, ışık ve arayüz ortak bir görsel dille tasarlanmalı. |
| Atmosfer | Yumuşak ve sıcak ışıklandırma; ev ve bahçede yaşanmış, huzurlu bir dünya hissi. |

Hand-painted görünümlü her varlığın el ile boyanmış olması şart değildir; önemli olan oyunda ortaya çıkan estetik sonuçtur. Hazır paketlerin stilleri karışırsa malzeme, renk, ışık ve ölçek uyumu sağlanmalı; daha iyi varlıklar bulunursa önerilebilir.

## 4. Karakter tasarımı ve animasyon

Mevcut karakter modeline bağlı değiliz; yeni ve kaliteli bir karakter modeli kullanılabilir. Karakter paketi ile animasyon paketini birbirine uygun seçmek tekrar iş yapma maliyetini azaltır.

### Onaylı karakter kararları

- Hafif stilize, doğal insan vücut oranları; aşırı chibi görünümü ana hedef değil.
- Karakterin yüzü, boyu, kilosu ve vücut oranları özelleştirilebilmeli; saç, ten, göz, kıyafet ve aksesuar seçenekleri de bulunmalı.
- Göz kırpma, gülümseme, uyurken gözlerin kapanması gibi temel yüz animasyonları olmalı.
- Üst giyim, alt giyim, ayakkabı ve aksesuarlar ayrı seçilebilmeli.
- Kıyafet renk/doku özelleştirmesi ileride eklenebilir.
- Şimdilik saç, etek ve elbise gibi parçalarda hafif, basitleştirilmiş ikincil hareketler yeterli; gelişmiş kumaş simülasyonu zorunlu değil.
- Animasyonların karakteri eğlenceli, gerektiğinde abartılı ve canlı göstermesi tercih ediliyor.
- Karakterin ölçüleri farklılaştığında oturma, yatma, eşya tutma ve benzeri fiziksel etkileşimler doğru hizalanmalı. Çok yüksek kütleli oyun içi karakterlerde hafif hız farkı olabilir; bu bir dengeleme kararıdır, kapsamı ve alt/üst sınırları henüz belirlenmemiştir.

### Uygulama için değerlendirme konuları

Rigged (iskeletli) modeller, uygun skinning, animasyonların başka karakterlere uyarlanabilirliği, yüz/morph hedefleri, modüler kıyafetler, mümkünse el/parmak kemikleri ve GLTF/GLB uyumu avantajdır. Karakter paketinin tek başına tüm özelleştirmeleri sağladığını varsaymayın.

Farklı karakter ve mobilya ölçülerine göre el, ayak, kalça, yatış ve tutma noktalarının hesaplanması önemlidir. IK, etkileşim bağlantı noktaları, animasyon katmanlama veya daha iyi bir yöntem seçilebilir. Özellikle el arabası, balta, kova, bıçak, yatak, sandalye ve koltuk gibi mevcut etkileşimlerde modelin içinden geçme ve elin tutacağı kavramaması gibi hatalar tekrar oluşmamalı.

Yorgan ve battaniye, mevcut karakter pozuna göre doğal görünmeli; boş taraf kabarmamalı ve baş kapanmamalı. Görsel deformasyonlar ve animasyonlar için maliyet/kalite dengesi gözetilsin.

## 5. Doğa, çevre ve hayvanlar

- Bitkilerde öncelik yumuşak stilize, ikinci tercih uyumlu yarı gerçekçi görünüm. Ağaçların biçimi doğal ve sıcak olmalı.
- Zemin: çim dokusu ile birlikte seyrek 3D çimenler kullanılmalı; her alanı yoğun geometriyle kaplamak gerekmez.
- Çimenler ve küçük bitkiler karakter geçerken eğilebilmeli. Çimen geometrisinin oyun kamerasında ayakları doğal şekilde kısmen örtmesi istenir.
- Rüzgâr, çimenleri, çiçekleri ve ağaç yapraklarını hareket ettirmeli.
- Mevsimsel görseller: yaprak dökülmesi, çiçeklenme, kar birikmesi ve mevsime uygun bitki görünümü/modelleri.
- Hayvanlar doğal oranlarda stilize olmalı; modeller ve animasyonlar mümkün olduğunca aynı sanat yönüne uygun seçilsin.
- Hazır bitki modelleri kullanılırken ağaç büyüklüğü, mevsim, meyve, hasat ve kesme gibi mevcut oyun davranışları dikkate alınsın.
- Tekrarlanan bitkiler için instancing, mesafeye göre detay azaltma (LOD), görünürlük ayıklaması, hafif shader tabanlı hareket gibi yöntemler değerlendirilebilir. Hangi yöntemin mevcut renderer ile daha verimli olduğu ölçülerek seçilsin.

## 6. Yapılar, mobilyalar ve malzemeler

### Onaylı tercihler

- Rustik/köy evi, modern/minimalist, klasik/vintage ve başka uyumlu mobilya tarzları ayrı koleksiyonlar halinde sunulabilsin.
- Kaliteli mevcut modeller korunsun; görsel olarak yetersiz kalanlar yenilensin. Her şeyi baştan yapmak gerekmiyor.
- Ahşap, metal, kumaş, taş ve benzeri aileler için ortak malzeme katalogları oluşturulsun. Malzeme seçimi nesnenin doğasına uygun olmalı: görsel yapı, renk, damar/desen, parlaklık ve yüzey hissi malzemeye göre değişebilir.
- Kumaşlarda düz renklerin yanı sıra çiçekli, çizgili, kareli ve geometrik gibi hazır desenler bulunmalı. Oyuncunun kendi görselini yükleyebilmesi sonraki aşamaya bırakıldı.
- Temiz, yeni, eskitilmiş, rustik ve yıpranmış görünüm alternatifleri bulunabilir. Zamanla gerçek kirlenme/eskime sistemi şu an talep edilmiş değil.
- Küçük dekorlar (kitap, saksı, mutfak eşyası vb.) ayrı ayrı yerleştirilebilir ve uygun olduklarında özelleştirilebilir olmalı.

### Avlu'nun dinamik dekorasyon sistemi korunmalı

Avlu'nun ayırt edici yönü hazır, sabit boyutlu nesnelerden ibaret olmaması. Dinamik inşa ve özelleştirme sistemleri korunmalı, görsel yenileme bunların yerine geçmemeli.

- Duvar, döşeme, çatı, kapı ve pencere ölçüleri değiştirilebilir; doku boyutla birlikte doğal şekilde tekrar etmeli, gereksiz yere gerilmemeli.
- Kapı ve pencere açıklıkları, duvar kesikleri, kanat hareketleri ve kesit görünümü gerçek ölçülerle uyumlu olmalı. Pencere yere kadar uzayabilmeli; kanatlı, sürgülü, katlanır ve panoramik pencere seçenekleri dahil mevcut tasarım/işlevler dikkate alınmalı.
- Nesne uzatılırken desteklenen ölçüler, nesnenin doğasına göre değişmeli. Örneğin bir lamba direğinin yüksekliği değişebilir ancak yatay yönde biçimsiz şekilde uzamamalı.
- Koltuk büyüdüğünde kırlentler ve yatak genişlediğinde yastıklar gerektiğinde çoğalmalı. Pencere ara bölmeleri ve diğer tekrar eden modüller gerçek ölçülere göre düzenlenebilmeli.
- Duvar nesneleri duvara yapışık kalmalı; yer taşıma ve özelleştirme davranışları korunmalı.
- Boyutlandırma yalnızca görsel ölçeği değil, seçim alanını, fiziksel etkileşimleri, çarpışma geometrisini, gerekirse kamera mesafesini ve diğer ilgili davranışları da doğru etkilemeli.

Hazır 3D modeller, ağaçlar, hayvanlar, heykeller, aksesuarlar gibi sabit biçimli nesnelerde doğrudan kullanılabilir. Modüler veya parametrik yapı elemanları ve mobilyalarda mevcut prosedürel geometrinin korunması, hazır varlığın parçalara ayrılması veya karma bir çözüm tercih edilebilir. Uygulama yöntemi kodun güncel yapısına ve varlığın özelliklerine göre seçilmeli.

## 7. Işıklandırma, hava ve atmosfer

- Yumuşak, sıcak ışıklandırma; doğal gün ışığı ile evin içindeki ışık uyumlu görünmeli.
- Dinamik gölgeler grafik kalitesine göre ayarlanabilir olmalı.
- Yağmur ve kar etkilerinin yanında ıslak yüzeyler, su birikintileri, kar birikmesi ve sis hedefleniyor.
- Her lamba ayrı açılıp kapatılabilmeli. Işık rengi seçenekleri ve mum alevleri de olmalı; ışık sıcaklığı/parlaklığı için mevcut kontrol yapısı ve kullanım kolaylığı dikkate alınabilir.
- Mevcut gün/gece, hava durumu ve mevsim verilerini görsel sistemlerle ilişkilendirin. Firebase hava verisi veya mevcut zaman/oyun kuralları, yalnızca görsel efekt eklemek için yeniden tasarlanmasın.
- Çok maliyetli yansıma, ileri seviye parçacık ve gölge efektleri ilk sürümün şartı değil. Uygunsa kalite kademeleri için seçenek olabilir.

## 8. UI / GUI ve Icon Pack

### Kullanıcının onayladığı tasarım

- Tek bir Avlu teması: doğal, sıcak, krem ve yeşil ağırlıklı; cottagecore estetiği uygun.
- Menü panelleri hafif şeffaf olup oyunun görünmesine izin vermeli.
- Simgeler renkli çizim (hand-painted/illüstratif) tarzında olmalı.
- Mevcut menü açılma/kapanma animasyonları ve kullanıcı tarafından beğenilen genel form korunmalı.
- Açılır kapanır kayan yan çubuk ve üstteki göz simgeli görünüm modları çubuğu özellikle korunmalı.
- Kataloglarda, 3D modellerden otomatik oluşturulan ön izleme görselleri tercih ediliyor. Her ürün için ayrı canlı 3D render zorunlu değil.
- Kullanıcı farklı UI temaları istemiyor; ileride isterse değerlendirilebilir.
- İnşa/dekor/özelleştirme gibi menüler okunabilir, pratik ve gerektiğinde tek elle kullanılabilir olmalı. Dekor taşıma için uzun basış gibi mevcut kolaylıklar korunmalı. Kullanıcı akışını iyileştiren gerekçeli düzenlemeler önerilebilir.

Bir GUI paketinin tüm panel biçimlerini aynen kopyalamak zorunlu değildir; mevcut Compose/UI yapısına uygun renk, font, köşe, dokulu yüzey, simge ve görsel paneller halinde uyarlanabilir. Tekrarlanan komponentlere ortak tema uygulamak, her menüyü ayrı geliştirmekten daha sürdürülebilir olabilir.

## 9. Performans, cihaz hedefi ve lisans

| Alan | Karar |
|---|---|
| Hedef telefonlar | Orta segment ve üzeri Android telefonlar. |
| Kare hızı | 30/60 FPS seçenekleri, desteklenen cihazlarda daha yüksek FPS. Bunlar hedeflerdir, cihazlarda ölçülmeli. |
| Grafik kalitesi | Kullanıcı tarafından seçilebilir düşük, orta, yüksek ve ultra düzeyler. |
| APK boyutu | Kesin üst sınır yok. Görsel kaliteyi gereksiz yere düşürmeden boyut, RAM, GPU ve yükleme süreleri optimize edilmeli. |
| Varlık lisansı | Ücretsiz, ticari kullanıma ve oyun içinde dağıtıma izin veren lisanslar. CC0 tercih edilir; gerektiğinde kaynak gösterme koşulları kabul edilir. |

Öneriler: Görsel kaliteyi bozmadan uygun doku boyutu ve sıkıştırma, mipmap, GPU bellek kullanımını göz önünde bulunduran doku formatları, ortak malzeme/doku kullanımı, model/animasyon önbelleği, LOD ve batching/instancing değerlendirilebilir. 256–512 px dokular sık kullanılan yüzeyler için iyi bir başlangıç hedefi olabilir; büyük/detaylı yüzeylerde daha yüksek çözünürlük gerekebilir. WebP, APK/depolama boyutunu küçültebilir ancak tek başına GPU bellek tüketimini azaltacağının garantisi yoktur. Ölçüme göre karar verin.

Yeni varlıkların tek tek lisansı ve gerçek indirme koşulları kontrol edilmeli. Kaynak adresi, varlık adı, üretici ve lisans/atıf bilgilerini sürdürülebilir şekilde kaydetmek yararlıdır. Üçüncü taraf paketin tamamını GitHub'a yüklemekle oyun içerisinde kullanmak aynı izin olmayabilir; dağıtım koşulları ayrıca doğrulanmalı.

## 10. Varlık seçimi ve paket adayları

Bunlar kesinleşmiş satın alma/entegrasyon kararları değil; ilk araştırma için adaylardır. Kullanıcı ücretsiz ve ticari kullanıma uygun paketler istiyor. Daha kaliteli ve uyumlu bir kaynak bulunursa önerilebilir.

- **Texture Pack:** [StylizedTextures](https://stylizedtextures.com/browse). Ücretsiz dokular aksi belirtilmedikçe CC0; lisans: [Terms](https://stylizedtextures.com/terms). İlk aşamada gerekli yüzeyler için aday: çim, toprak, taş, ahşap, sıva, tuğla, kiremit, seramik, kumaş, metal, plastik vb. Kaynak/Premium dosyalarına ihtiyaç olduğu varsayılmamalı; onların koşulları farklı olabilir.
- **Çevresel 3D Asset Pack:** Uyumlu ağaç, çalı, çiçek, ekin, kaya, seyrek çimen ve hayvan modelleri araştırılacak. Henüz kesin paket yok.
- **Character Pack:** [Quaternius Universal Base Characters](https://quaternius.com/packs/universalbasecharacters.html) araştırma için aday. Ücretsiz sürümün kapsamı ile yüz/vücut özelleştirme olanakları ayrıca doğrulanmalı; görsel tarzı beğenilirse kullanılabilir.
- **Animation Pack:** [Quaternius Universal Animation Library](https://quaternius.com/packs/universalanimationlibrary.html) uyumlu humanoid iskeletler için aday. Karakter seçimi ve oyun ihtiyaçlarıyla birlikte değerlendirilmeli.
- **UI / GUI Pack ve Icon Pack:** Cottagecore, krem/yeşil, sıcak ve renkli çizimli varlıklar araştırılacak. Kesin paket seçimi henüz yapılmadı.
- **Yeni paket teslimi (31.12.2026):** Kullanıcının indirdiği 12 paket (~880 model: yiyecek/mutfak, mobilya/iç mekân, çiftlik yapıları, fantasy/ortaçağ props, dış dekor) envanteri çıkarıldı; 7'si CC0 doğrulandı, 5'inin lisans metni bekliyor (kapsam dışı değil; `manifest.pendingLicenses` + `RAW_FILES.md` listesinde). **Faz 1 (yiyecek & mutfak) hazırlanıp doğrulandı:** 433 GLB (`model_sources/prepared_packs_2026_12/`, `food/` 236 + `kitchen/` 197, `ERRORS: 0`) — 303 CC0 + 130 `cooking_assets` (`unverified`). **Kullanıcı kararıyla (31.12.2026) 5 `unverified` paketin 280 modeli oyun + APK'ya dahil edildi** (`unverified` bayrağı korunur, `AVLU_PROGRESS.md` §43); kalan CC0 modellerin katalog entegrasyonu AI Studio'ya aittir. Envanter, 4 fazlı hazırlık ve oyun entegrasyon planı: [§15](#15-yeni-model-paketleri-31122026--envanter-hazırlık-ve-entegrasyon-planı) ve `docs/AVLU-YENI-PAKETLER-PLANI.md`.

Tüm varlıkları topluca indirip oyuna eklemek zorunlu değildir. İlk örnekleri oyun içinde test etmek, görsel uyum ve teknik yeterliliği kontrol etmek, ardından seçimi genişletmek daha az tekrar iş çıkarabilir.

## 11. Güncel aşamalandırma

Aşağıdaki sıralama motoru koruma kararından sonra belirlendi. Eski geliştirme paketlerinin numaralandırmasını değiştirmez; bu, **görsel yenileme için ayrı bir yol haritasıdır**. Aşamalar bağımlılık sırasını belirtir; gerekli yerde küçük prototipler, paralel araştırmalar veya gerekçeli sıra değişiklikleri yapılabilir. Her aşamada mevcut yetenekleri yeniden kullanın.

| Aşama | Hedef | Beklenen sonuç |
|---:|---|---|
| G1 | Doku yükleme, shader ve ortak malzeme altyapısı | Ortak yüzey tanımları, yeniden kullanılabilir doku kaynakları ve geometriyle uyumlu doku tekrarları. İlk örnek doku görünür ve doğrulanabilir. |
| G2 | Texture Pack entegrasyonu | Seçilen yüzeylerin Avlu'nun sanat yönüne uygun şekilde oyuna eklenmesi; mevcut renk ve malzeme kataloğu ile uyum. |
| G3 | GLTF/GLB model yükleme ve önbellek altyapısı | Dış model varlıklarının güvenilir biçimde kullanılabilmesi; uygun format dönüştürme, materyal, ölçek ve kaynak yönetimi. |
| G4 | Çevresel 3D Asset Pack | Ağaç, bitki, ekin, kaya, seyrek 3D çimen gibi varlıklarla görsel çevreyi iyileştirme. Hayvan modelleri, animasyon altyapısına bağlı olarak daha sonra tamamlanabilir. |
| G5 | İskelet, skinning, animasyon ve etkileşim altyapısı | Karakter rig/animasyon desteği, geçişler ve uygun konumlandırma/IK çözümü. |
| G6 | Character Pack ve karakter özelleştirme | Onaylı karakter tarzı; modüler giyim, farklı görünüm ve vücut özellikleri. |
| G7 | Animation Pack ve fiziksel etkileşimler | Eğlenceli karakter hareketleri; alet, mobilya, uyuma ve diğer eylemlerde uygun hizalama. |
| G8 | Mobilya ve dekor modellerinin iyileştirilmesi | Zayıf modellerin yenilenmesi; başarılı modellerin korunması; dinamik boyutlandırma, modüler tekrarlar ve küçük dekorlar. |
| G9 | Işıklandırma ve dinamik gölgeler | Sıcak ve yumuşak atmosfer, kaliteye bağlı gölge maliyeti, bağımsız lambalar, renkli ışıklar ve mumlar. |
| G10 | Mevsimler, doğa hareketi ve hava efektleri | Rüzgâr, yaprak/çiçek değişimi, kar, ıslak yüzey, su birikintileri, sis ve uygun bitki etkileşimleri. |
| G11 | UI / GUI Pack | Mevcut kullanılabilir düzenin üzerinde tek, sıcak, hafif şeffaf Avlu teması. |
| G12 | Icon Pack | Renkli çizim simgeleri ve katalog görsel bütünlüğü. UI ile birlikte örneklenebilir. |
| G13 | Grafik kalite seçenekleri ve kapsamlı optimizasyon | Düşük/orta/yüksek/ultra, FPS seçenekleri, gerçek cihaz testleri, son regresyon ve APK doğrulaması. |

**Not:** Performans, hata kontrolü ve regresyon testleri G13'e ertelenmemeli; ilk prototipten itibaren her aşamada yapılmalı. G13, son kapsamlı iyileştirme ve doğrulama aşamasıdır. G1–G5'in altyapı işleri, modellere yönelik küçük gerçek örneklerle doğrulanarak geliştirilebilir. Hazır karakter ve animasyon paketi araştırması G5–G7 başlamadan önce birlikte yapılabilir.

## 12. Yeniden kullanılabilir altyapı ve token verimliliği

Amaç, her doku/model/animasyon için tek tek kapsamlı kod değişiklikleri yapılması yerine, yeni içeriklerin çoğunlukla varlık dosyaları ve merkezi katalog tanımlarıyla eklenebilmesidir. Altyapının mevcut mimariyle çelişmeyen en küçük güvenilir sürümünü kurup gerçek varlıklarla ilerletmek faydalıdır; henüz ihtiyaç duyulmayan karmaşık genelleştirmeler gerekli değildir.

Örneğin aşağıdaki konular, mevcut karşılıkları bulunarak ve ihtiyaç doğrulanarak geliştirilebilir:

- Ortak malzeme/doku kataloğu: renk ve kaplama seçeneklerinin tekrarsız, malzemeye uygun yönetimi.
- Model kataloğu: varlık kimliği, ölçek/pivot ve uygun fiziksel/etkileşim bilgileri.
- Merkezi animasyon ve geçiş yönetimi, model/rig uyumluluğu.
- Sessizce hata üretmek yerine eksik varlıklar için uygun alternatif/güvenli davranış ve tanılama.
- Grafik kaynaklarının yaşam döngüsü ve önbellek yönetimi.
- Uygun dokularda renk tint'i ve tekrarlanabilen UV/triplanar yaklaşımı; ancak özgün çok renkli desenleri ve malzemelerin doğal görsel farklarını silmemeli.

Bunların adları veya teknik uygulama biçimi zorunlu değil. Token maliyetini azaltmak, hata denetimini kısaltmak anlamına gelmez.

## 13. Test, kalite ve geliştirme iletişimi

Her görevde güncel kodu inceleyin ve ilgili durumları tespit edin. Uygulanabilir testleri çalıştırın; sonuçlarını kaydedin. Derleme veya emülatör doğrulaması mümkün değilse bunu açıkça belirtin. Sadece derlemenin geçmesi, üç boyutlu davranışın doğru olduğu anlamına gelmez.

Görsel yenilemenin regresyon kontrollerinde özellikle şunlar değerlidir:

- İnşa/dekor modları, uzun basarak taşıma, nesne seçimi, kamera yönü ve kesit görünümü.
- Kapı/pencere açıklıkları ve animasyonları, duvar üzerinde dekor, doku tekrarı, dinamik boyutlandırma.
- Karakterin farklı boy/beden ölçülerinde mobilya, el arabası, araç gereç, yorgan/battaniye ve diğer fiziksel etkileşimler.
- Tarla, bitki, hayvan, zaman ve mevsim davranışları.
- Yüzeye, iç/dış mekâna ve havaya bağlı mevcut SFX sistemi.
- Firebase oturum/veri işlemleri ve mevcut hava verisi ile uyum; yeni başlangıç tercihinin kayıt kaybına istemeden yol açmaması.
- Android gerçek cihazlarda FPS/frame time, RAM/GPU kaynak tüketimi, ısınma, pil, yükleme süresi ve APK boyutu.
- Lisans, derleme, CI/CD ve üretilen APK doğrulaması.

Görevin sonunda kısa bir özet yeterlidir: yapılan değişiklik, gerekçesi, çalıştırılan testler ve sonuçları, varsa eksik/şüpheli noktalar, kullanıcı tarafından test edilmesi gereken davranışlar ve sonraki adım. Gerekirse estetik veya teknik seçenekleri karşılaştırın. Bir sorun fark edildiğinde sadece bu rehberde listelenmediği için göz ardı etmeyin.

## 14. Sonraya bırakılmış özellikler ve açık kararlar

- Kıyafet renk ve doku özelleştirmesi.
- Oyuncunun kendi kumaş/desen görselini yüklemesi.
- Daha gelişmiş saç/kıyafet fiziği, ayrıntılı yüz mimikleri ve ileri seviye yansıma efektleri.
- Kesin varlık listelerinin, ücretsiz sürüm kapsamlarının ve stil uyumunun araştırılması.
- Her yüzey için gerekli çözünürlük, render yöntemleri ve cihazlara göre kalite eşiklerinin ölçülerek belirlenmesi.
- Karakter ölçü aralıkları, hareket hızı dengelemesi, katalogdaki kesin malzeme/renk seçenekleri gibi detayların prototiplere göre belirlenmesi.

Bu açık konular, ilk aşamada yeni bir soru listesi çıkarılmasını zorunlu kılmaz. Gerçek bir ürün kararı veya önemli maliyet farkı oluştuğunda kullanıcıya seçenek sunulabilir. Küçük teknik seçimler, kaliteli sonuç ve mevcut işlevleri koruma hedefiyle geliştiriciye bırakılmıştır.

## 15. Yeni model paketleri (31.12.2026) — envanter, hazırlık ve entegrasyon planı

Kullanıcının `Avlu ham\model\yeni modeller` altına indirdiği 12 paket (~880 model) tarandı; envanter, lisans taraması ve **tüm fazların hazırlığı tamamlandı (876 GLB)**. **Ayrıntılar: `docs/AVLU-YENI-PAKETLER-PLANI.md`** (veri sözleşmesi + AI Studio görev listesi). Özet:

| Paket grubu | Paketler (model) | Hedef oyun sistemi | G aşaması |
|---|---|---|---|
| Yiyecek / mutfak | Ultimate Food (103), Kenney Food Kit (200), Cooking Assets (130, `unverified` — kapsamda) | Tarif/pişirme döngüsü, tabak sunumu, mutfak dolgusu (`FarmLifeCatalog`, M5 tezgah) | Faz 1 (hazır: 433 GLB) |
| Mobilya / iç mekân | Ultimate Furniture (20), Ultimate House Interior (123 — **küvet, fırın, buzdolabı**), Furniture Pack (23, `unverified`) | Mobilya kataloğu, banyo/mutfak görsel yükseltme, oturma/çarpışma | Faz 2 (hazır: 165 GLB) |
| Çiftlik yapıları | Farm Buildings (13: Barn ×4, ChickenCoop, Silo, Windmill, Well...) | Dış sahne dekor/yapı kataloğu; çit sistemiyle uyum denetimi | Faz 3 (hazır: 13 GLB) |
| Dekor / props | Fantasy Props MegaKit (94), Medieval Village (44), Outdoor Decorations (52, `unverified`), Survival Kit/Pack (75, `unverified`) | `GardenCatalog` dekor seçkisi (stil uyumu kullanıcı onayına bağlı) | Faz 4 (hazır: 265 GLB) |

- **Lisans:** 7 paket / 597 model **CC0 1.0 doğrulandı**; 5 paket / 280 model **`unverified`** (arşivlerde lisans metni yok). **Kullanıcı kararı (31.12.2026):** bu 5 paket kapsam dışı değil; hazırlığa dahil edildi, ham dosya isimleri `prepared_packs_2026_12/RAW_FILES.md` + `manifest.pendingLicenses` listelerinde (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32); **280 model oyun + APK'ya dahil edildi** (`PendingPackCatalog.kt`, `AVLU_PROGRESS.md` §43), kayıtlar lisans metni sağlanana kadar `unverified` bayrağını korur. İkinci parti 40 doku da `unverified` (kullanıcı lisans metnini sağlayacak; bu istisna dokuları kapsamaz).
- **Hazırlık (OpenCode):** G5–G7 hattı deseniyle `tools/newpacks/` altında `blender_export_static.py`, `blender_decimate.py`, `prepare_packs.py`, `verify_packs.py`, `run_packs.ps1` yazıldı; **Faz 1 tamamlandı (31.12.2026):** `model_sources/prepared_packs_2026_12/` — **433 GLB** (`food/` 236, `kitchen/` 197), 10.941.808 B, 330 gömülü doku (`colormap` 512² JPEG q85 ×200; `cooking_assets` için paylaşılan `cook_ramp` 256×1 PNG ×130), `cooking_assets` ×0.05, 37 ad çakışması (26 legacy `uf_`/`kf_` + 11 yeni `ca_`), 2 decimated model (`mesh_strainer` 23.786→11.800, `strainer` 12.512→11.799), `manifest.json` + `VERIFY_REPORT.txt` (`ERRORS: 0`) + `licenses/` (2 CC0 metni; CA lisans metni bekliyor); `run_packs.ps1 -Phase faz1`. Kenney harici `colormap.png` gömüldü; CA'da 12.000 üçgen üstü 2 model Blender 4.2 `Decimate` ile indirildi. **Faz 2+3+4 tamamlandı (31.12.2026):** `run_packs.ps1 -Phase faz2` → **+443 GLB** (`furniture/` 43, `bathroom/` 11, `interior/` 111, `buildings/` 23, `decor/` 52, `props/` 203), 26.082.716 B; birleşik katalog **876 GLB / 37.024.524 B**; faz1 id'leri değişmedi, 32 yeni çakışma faz2 paket önekleriyle (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`) ayrıldı; fantasy trim dokuları 512² JPEG q85 + `COLOR_0` korundu; `Drawer_4` boş sahne eleldi; decimation gerekmedi (max 11.799 üçgen); `VERIFY_REPORT.txt` **`ERRORS: 0`** (876/876 + kaynak çapraz kontrolü).
- **Doku ikinci parti (31.12.2026):** `Avlu ham` kökündeki 40 JPEG `texture_sources/` altına eklendi (76 dosya; wood 37, walls 8, metals 7, tiles 3...); mevcut 36 dosya değişmedi; 40 dosya `unverified`.
- **Entegrasyon (AI Studio):** katalog kayıtları, pişirme durumu modelleri, küvet/cihaz görsel yükseltmeleri, oturma/çarpışma, bütçe/LRU izleme, her faz için birim + emülatör görsel testleri.
- **Sıra:** Tüm fazların hazırlığı tamam; entegrasyon sırası AI Studio'da (öneri: Faz 1 yemek → Faz 2 mobilya → Faz 3 yapılar → Faz 4 dekor). APK'ya normalde lisansı doğrulanmış (CC0) modeller girer; **kullanıcı kararı istisnasıyla 5 lisanssız paketin 280 modeli oyun + APK'ya dahil edildi** (§43, kayıtlar `unverified`). AI Studio 142 CC0 mobilya/banyo/iç mekân modelini entegre etti; kalan 454 CC0 model entegrasyon bekliyor. 76 `texture_sources/` dokusu lisans metni gelene kadar APK'ya alınmaz.

**Özet:** Avlu'nun temel amacı; özgürce inşa/dekor yapılabilen, doğal ve sıcak Anadolu/Akdeniz esintili, hand-painted ağırlıklı, canlı ve performanslı bir mobil yaşam simülasyonu oluşturmaktır. Mevcut Kotlin/OpenGL iş akışında kalınacak; hazır varlıklar ve ortak altyapı geliştirmeyi hızlandıracak, ancak oyunun dinamik özelleştirme ve etkileşimlerini sınırlamayacaktır. Bu rehber bir tasarım pusulasıdır; güncel kod incelemesi, yaratıcılık ve doğrulanabilir mühendislik kararlarıyla birlikte kullanılmalıdır.
