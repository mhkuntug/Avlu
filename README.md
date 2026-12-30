# Avlu — AI Studio geliştirme rehberi ve yol haritası

**Güncelleme:** 30 Aralık 2026  
**Durum:** Paket 1–13.1, 2. kat / dikey yaşam mimarisi ve M1–M5 çekirdek/UI özellikleri kaynakta mevcuttur. Görsel yol haritasında G1 (doku atlası altyapısı), G2 (**22/30** aktif WebP atlas dokusu; 5 uyumsuz doku prosedürel fallback'e alındı, 3 slot kaynak bekliyor, 17 aktif doku `unverified` lisanslı), G3 (GLB/glTF 2.0 yükleyici + `96 MiB` sabitli LRU önbellek), G4 (**76 kök GLB**: 8 G3/Part 1 + `26/68` MegaKit + `42/102` Ultimate Crops; `prepared_g4/` içinde 102 kullanılmayan GLB duruyor), G5–G7 (**70/70** CC0 karakter/kıyafet/animasyon/hayvan GLB'si entegre, toplam **146 GLB / 32.135.832 B**; §35–§36 fiziksel cihaz düzeltmeleri tamam), G8 (`study_desk`/`sleep_mat` ve katalog denetimi), G9–G10 (ışık, ıslaklık, yönlü yumuşak gölgeler, rüzgâr, bitki eğilmesi), G11–G13 (temel tema token'ları, `AutoMirrored` simgeler, FPS sınırı/kırpma/canlı tanılama; ek UI/ikon paketleri kullanıcı onayı bekliyor) kaynakta mevcuttur. Güncel test kanıtı (`§36`): `253/253` birim testi geçti. CI/APK akışı (`latest` release) çalışmaktadır; cihaz görsel kabul testleri, lisans teyitleri ve canlı Firestore kural dağıtımı ayrıca doğrulanmalıdır.
**Referans oyun sürümü:** `6e60a9c` (banyo/soyunma + G5–G7 §36 cihaz düzeltmeleri) — öncesinde `cd08ead`, `ea4be1b`, `24e73c2` ve `141d137`. Bu belge sonraki değişikliklerle güncellenmelidir; daima güncel kaynak kodu esas alın.

> Bu dosya Google AI Studio, ChatGPT/Codex ve projeye daha sonra katkı verecek geliştiriciler için ortak hafızadır. Kullanıcı onaylı davranışlar, daha önce yaşanan regresyonlar, teknik sözleşmeler ve gelecek planı birlikte açıklanır. Bu rehberi okumadan kapsamlı refaktör veya özellik geliştirmesi yapmayın. Birleştirilmiş olması, her özelliğin gerçek cihazda veya canlı Firebase'de test edildiği anlamına gelmez.

**Mimari yol haritası:** [AVLU_MIMARI_GELISTIRME_PLANI.md](AVLU_MIMARI_GELISTIRME_PLANI.md) — M1–M5 (dinamik katlar, tek kenardan boyutlandırma, iç/dış duvarlar, akıllı çatı ve modüler mutfak). G serisinden bağımsızdır; M1–M5 çekirdek ve UI uygulaması tamamlandı (`AVLU_PROGRESS.md` §24–§27). Ortak devir için [AVLU_PROGRESS.md](AVLU_PROGRESS.md) ve varlık/lisans kaydı için [AVLU_ASSETS.md](AVLU_ASSETS.md) okunmalıdır.

## 1. Avlu nedir?

Avlu, Google AI Studio'da oluşturulmuş, Android'e yönelik özgün bir 3B yaşam ve bahçe simülasyonudur. Oyuncu kendi veya ortak bahçesinde tarım yapar, ağaç yetiştirir, odun ve su taşır, evini ve bahçesini inşa eder/dekore eder, evcil/çiftlik hayvanları ile ilgilenir, yemek hazırlar ve gündelik ev içi eylemler gerçekleştirir. Ev, ahır, bahçe, mevsimler ve hava durumu aynı oyun dünyasının parçalarıdır. Oyun gerçekçi, sakin ve doğal bir gündelik yaşam hissi vermelidir; yalnızca görsel bir dekor maketi değildir.

Oyuncu karakterleri ve nesneler arasındaki fiziksel/görsel ilişki önemlidir: oturulan koltuk, yatak, el arabası tutacakları, elde taşınan araçlar, su/odun, kapı ve pencere, duvar dekoru ve gelecekteki özel boyutlu modeller işlevlerini sürdürmelidir.

### Teknik temel

- Android, Kotlin, Jetpack Compose; özel OpenGL ES 3B çizim/mesh sistemi (`GLSurfaceView`).
- Firebase Authentication ve Cloud Firestore ile ortak bahçe durumu. `ChatRoom` aynı zamanda bahçenin ortak durumunu içerir.
- Ayrı **Test Bahçesi** modu çevrimdışı yerel veriyle emülatörde hızlı test sağlar. Değişiklikleri yalnızca Test Bahçesi'nde çalışacak şekilde yazmayın; gerçek ortak bahçe akışını da uyarlayın.
- Uygulama kimliği `com.aistudio.avlu.krmxzt`, kaynak namespace'i `com.example`. Mevcut Gradle, SDK, AI Studio imzalama yapılandırması, Firebase bağlantısı ve kimlikleri sebepsiz değiştirilmemelidir.
- Görünen Türkçe oyun metinleri doğal, kısa ve tutarlı olmalıdır. Kod tanımlayıcıları teknik olarak İngilizce kalabilir.

## 2. Kullanıcı tarafından belirlenmiş kurallar (değiştirmeyin)

| Konu | Beklenen davranış |
| --- | --- |
| Boş kazılı toprak | Ekin yoksa 6 gerçek saat sonra normal bahçe toprağına döner; verimli/kazılmış boş kareler de kapsama girer. Ekili kareye dokunulmaz. Bu süreyi oyun içi takvimle karıştırmayın. |
| Bina taşıma | Boş kazılı tarla üzerine taşınabilir; canlı veya ekili tarla üzerine taşınamaz. Çit sınırları, diğer yapılar, kuyu vb. engeller korunur. |
| Yeni bahçe | Kuyu çitli bahçenin sol alt köşesindedir, evin dibinde değildir. Mevcut oyuncu yerleşimi sıfırlanmaz. |
| İnşa | Çatı ve döşemeler silinebilir/değiştirilebilir; eğimli çatı yerine düz dam eklenebilir. Seçili yapı kategorisiyle etkileşim kurulur. |
| Düzenleme | Yan çubukta tek **Düzenleme** butonu; bu menü altında **İnşa** ve **Dekor**. Modlar birbirini kapatır. Dekor'da **Taşı** modu açıksa basılı tutup sürükle; normal oyun dokunuşu taşıma başlatmaz. İnşa alt menüsünde yapı malzemesi kategorileri bulunur. |
| Dokunma | Ekranda görünen/geometrik olarak önde olan nesne seçilir. Yatak altındaki halı veya kapı arkasındaki bütün bina yanlış seçilmez. Gereksiz “Nesne incelendi” mesajları yok. |
| Kamera | Harita döndürülebilir (iki parmakla); taşıma yönleri ekrana/kameraya göredir. Çapraz bakışta kamera tarafındaki iki duvar da kesitte gizlenebilir; ana ev, ahır ve özel yapılarda çalışır. |
| Geri al | Her işlem tek tek, en son işlemden geriye doğru alınır. Bir pencere değişikliğini geri almak ağacı/bütün bahçeyi önceki hale döndürmemelidir. Bir bütün bina hareketi tek mantıksal işlemdir. “Sonunu sil” gibi belirsiz ve yıkıcı bir işlem geri al yerine kullanılamaz. |
| El arabası | Bırakıldığında tam bırakıldığı konumda kalır; yüklenen odunlar içinde kalır. Kayıt başarısızsa yük kaybolmaz ve sahte başarı gösterilmez. Tutacaklar karakterin ellerine denk gelir. |
| Su kovası | Kuyudan alınır, fıçılara/uygun kaplara su taşır. Su bitince veya oyuncu bırakınca kova kaybolur; yeniden kuyudan alınabilir. Kalıcı yerde duran boş kova oluşturulmaz. |
| Eller doluyken | El arabası/kova taşırken alakasız eylemlere geçilmez (ağaç kesme, uyuma, yemek vb.). Gerekirse kenarda **Bırak** eylemi görünür. |
| Animasyon | Ağaç kesme balta vuruşu yatay/yandan; mutfakta doğrama sırasında bıçak elde görünür. Kapı karakter yaklaşınca animasyonla açılır, uzaklaşınca kapanır. Kapı deliği tavana kadar kesilmez. |
| Örtü | Koltuğa oturunca otomatik battaniye örtülmez; koltuğa tekrar dokununca seçenek gelir. Yatak/koltuk örtüsü kumaş gibi kıvrılır; kafayı kapatmaz, boş tarafta ikinci kişi varmış gibi kabarmaz. |
| Ağaçlar | Yetişkin başlangıç elma ağacının taşınması ağacı küçültmez veya büyüme yaşını sıfırlamaz. |
| Duvar dekoru | Ayna, tablo, duvar rafı ve benzeri nesneler duvar düzlemine yapışık kalır; sağa/sola ve yukarı/aşağı sınır içinde taşınır. Pencere dikey taşınabilir; kapı zemine bağlı kalır. |
| Model özelleştirme | Kullanıcının kararı: **ücretsiz**; boyutlandırma sonucu tüm fiziksel etkileşimler yeni geometriye uyarlanır. Bu karar normal eşya satın alma/inşaat ekonomisini kaldırmak anlamına gelmez. |
| Hava durumu | **Firebase hava durumu sistemine şu aşamada dokunmayın.** Mevcut hava verilerini okuyup görsel ve ses tepkilerini kullanın. Kendi kendinize yeni bir hava senkronizasyonu/şehir sistemi kurmayın. |

## 3. Tamamlanan paketler ve neden yapıldıkları

Aşağıdaki geçmiş, GitHub Pull Request açıklamalarına dayanır. Bilinen açık noktalar birtakım sonraki paketlerde giderilmiş olabilir; regresyon test listesi olarak da kullanın.

| Paket | GitHub | İçerik ve korunması gereken değişiklikler |
| --- | --- | --- |
| 1 – İnşa, dekor, kayıt temeli | [#1](https://github.com/mhkuntug/Avlu/pull/1) | Varsayılan çatı/döşeme düzenleme ve düz dam, boş tarla üzerine bina taşıma, 6 saat sonra boş toprağın yenilenmesi, el arabası yük/konum kaydı, itme animasyonu ve düzenleme menüsü. |
| 2 – Seçim, kamera, geri alma | [#2](https://github.com/mhkuntug/Avlu/pull/2) | Görünür mesh üçgenlerine göre dekor seçimi; gereksiz inceleme mesajları kaldırıldı. Manuel battaniye, ince örtü, başlangıç ağacı ölçeği, kuyu başlangıç konumu, doğru kapı/pencere kaldırma, kapı lentosu, kamera döndürme, yönlü ev kesiti ve ilk sıralı geri alma temeli. |
| 3 – Regresyon düzeltmeleri | [#3](https://github.com/mhkuntug/Avlu/pull/3) | Tek/çift kişi örtü şekli, el arabası ve odunların aynı ortak oda işleminde kaydı, yakınlığa bağlı kapı kanadı animasyonu, iki taraflı pencere boşluğu, işlem sıralı geri alma. |
| 4 – Kamera, kesit, taşıma, animasyon | [#4](https://github.com/mhkuntug/Avlu/pull/4) | Düzenleme okları kamera yönüne bağlandı; ahır ve özel yapılara yönlü kesit; elde kova/el arabası taşırken uygun eylem kısıtları; kova bırakma/alma; yatay balta ve mutfak bıçağı. |
| 5 – Hydrogen sonrası regresyonlar | [#5](https://github.com/mhkuntug/Avlu/pull/5) | AI Studio'daki değişiklikleri koruyarak ortak bahçe ekonomisi ve düzenlemeler transaction/geri alma güvencesine alındı. Çoklu açıklık seçimi, taşıma, ahır zemini, kütük/ağaç ve çatı raycast düzeltmeleri. |
| 6 – Bağlamsal SFX sistemi | [#6](https://github.com/mhkuntug/Avlu/pull/6) | 97 optimize Ogg klip; gerçek konuma göre halı, ahşap, taş, kuru/ıslak toprak, kar adım sesleri; iç/dış ve hava ortamları arasında yumuşak geçiş; kapı, balta, çapa animasyon anına bağlı ses; mutfak ve kumaş etkileri. İleride pencere/perde/çekmece etkileşimine ayrılan sesler mevcut olabilir; dosya/manifesti kontrol edin. |
| 7 – Senkronizasyon çakışmalarını birleştirme | [#7](https://github.com/mhkuntug/Avlu/pull/7) | AI Studio ZIP'inden gelen değişiklikler üç yönlü birleştirildi. SFX callback'leri/dosyaları, iki parmak kamera dönüşü, kesit, oda stilleri ve duvar dekor kodu korundu. Kamera açısının sıfırlanması ve silinmiş/otomatik döşeme algılama riski düzeltildi. |
| 8 – SFX iyileştirmeleri | [#8](https://github.com/mhkuntug/Avlu/pull/8) | Su/odun çift tetikleme giderildi; hayvanlar hedef kaba ulaştığında ses; TV/kumanda durumu ayrıldı; bahar/yaz çiçeksiz alanda da nadir arı, şafakta sık ve gündüz seyrek horoz; yakınlık seslerinde fade ve önbellek manifesti/CRC doğrulaması. Hava durumu ve Firebase kuralları değiştirilmedi. |
| 9 – Duvara bağlı dekor/pencere | [#9](https://github.com/mhkuntug/Avlu/pull/9) | Göreli duvar bağlantısı, basılı tutarak düzlemde taşıma, yatay/dikey sınır hesaplama, pencere pervaz yüksekliği, kapı zemine bağlı hareket, canlı önizleme, duvarla beraber dekor ve atomik geri alma. Yeni isteğe bağlı `wallMount` alanı için yalnızca dekor Firestore kuralları genişletildi. |

Paket 8 sonrasında kullanıcı ses davranışlarını test edip tamam olduğunu belirtti. Paket 9 CI başarılıdır ve birleştirilmiştir; cihaz kabul testi ayrı yapılmalıdır.

## 4. Kod haritası ve önemli veri sözleşmeleri

Tüm Kotlin yolları aksi belirtilmedikçe `app/src/main/java/com/example/` altındadır. İsimleri kaynakta arayarak güncel işlevi doğrulayın; büyük tek dosyaları bütünüyle yeniden üretmeyin.

| Dosya / bileşen | Sorumluluk |
| --- | --- |
| `ui/screens/GardenScreen.kt` | Compose oyun ekranı, mod/araç seçimi, dokunma ve taşıma callback'leri, yerel önizleme, kamera, avatar eylemleri, kalıcı kayıt çağrıları, ses bağlamı. |
| `ui/farm3d/Farm3DView.kt` | GLSurfaceView, pan/zoom/iki parmak dönüşü, basılı tutma, drag/cancel/commit davranışı. |
| `ui/farm3d/Farm3DRenderer.kt` | Dünya ve dekor mesh'leri, görünür geometri raycast/picking, kamera, section/cutaway, animasyon, ses tetikleyicileri ve mesh önbelleği. |
| `ui/farm3d/Farm3DMath.kt` / `FarmInteractionGeometry.kt` | Normalize ↔ dünya koordinatı, duvar/yüzey/çarpışma, yol bulma, kamera yönü, seçim, güvenli ankraj ve açıklık hesapları. Dünya düşey ekseni Y, yatay düzlem X/Z'dir. |
| `ui/farm3d/Farm3DWorldModels.kt` | Bina, duvar, çatı, döşeme, kapı/pencere açıklığı ve modelleri; duvar dokusunu dünya boyutuna göre tekrar etme yaklaşımı. |
| `ui/farm3d/Farm3DPropModels.kt` / `Farm3DActorModels.kt` | Mobilya/dekor/araç modelleri, kumaş mesh'leri, karakter animasyonu ve araçların fiziksel görünümü. |
| `ui/farm3d/Farm3DMeshBuilder.kt` / `Farm3DShaders.kt` | Mesh ve malzeme/aydınlatma temeli; özel boyutlar ve malzemeler bu pipeline ile uyumlu olmalıdır. |
| `ui/farm3d/FarmAudioContext.kt`, `FarmAudioManager.kt`, `RecordedFarmAudio.kt` | Bağlamsal zemin/ortam/aksiyon sesleri ve oynatma. SFX varlıkları `app/src/main/assets/farm_audio/` altında, mevcut dosya eşlemeleriyle kullanılır. |
| `viewmodel/GardenExpansionActions.kt` | İnşa, açıklık, duvar/bina/çatı/zemin hareketleri, yapı geometri doğrulaması. |
| `viewmodel/GardenViewModel.kt` | Çevrimdışı/test ve gerçek bahçe eylemleri, ekonomi ve işlem sıralı undo; `beginTrackedEdit`, `finishTrackedEdit`, `rememberDecorUndo`, `rememberStructureUndo`, `commitCompositeBuildingMove`, `undoLastEdit`. |
| `data/model/Models.kt`, `FarmExpansionModels.kt`, `FarmLifeCatalog.kt` | `ChatRoom`, `GardenDecor`, `GardenPlot`, `GardenAvatar`, duvar/açıklık/çatı formatları, katalog/kurallar, büyüme ve miktarlar. |
| `data/repository/AvluRepository.kt` | Firestore transaction, güncelleme, restore, ortak durum, starter/promote ve eşya kaydı. |
| `firestore.rules`, `firebase.json`, mevcut Firebase blueprint | Firebase erişim/şema sözleşmesi; yeni alan eklenirse gerekli yerleri tutarlı güncelleyin ama onay olmadan canlı Firebase'e deploy etmeyin. |
| `app/src/test/java/com/example/` | Geometri, etkileşim, ses ve önceki regresyon testleri. `FarmInteractionGeometryTest.kt`, `FarmAudioContextTest.kt` dahil. |

### Paket 9 veri ayrıntıları

- `GardenDecor.wallMount: String = ""` geriye uyumlu, opsiyonel alan. `WallMount` biçimi: `wallId|offset|side|bottom`. Offset duvar boyunca 0–1, side ±1 (hangi yüz), bottom duvar tabanından modelin alt yüksekliğidir. `posX/posY` normalleştirilmiş X/Z konumudur, düşey yükseklik değildir. `rotationDeg`/model boyutu duvar yüzeyiyle uyumlu hesaplanır; duvara bağlı nesneyi serbest zemine düşürmeyin.
- `mountBounds`, `clampMount`, `attachDecor`, `inferWallMount`, `resolveWallDecor`, `wallPlanePoint` mevcut geometri yardımcılarıdır. Taşıma sırasında ekran ray'i duvar düzlemiyle kesişir. Tam model sınırları duvar içine sığmalı ve açıklıklar kapatılmamalıdır. Bağlı dekor duvar hareketinden sonra göreli yerini korur.
- Şu anki açıkça sınıflandırılmış duvar dekorları: `wall_art_botanical`, `wall_art_landscape`, `bathroom_mirror`, `shower_head`, `towel_shelf`, `upper_cabinet`, `range_hood`, `light_switch`. Yeni duvar rafı/perde vb. modeller eklendiğinde sınıflandırma ve sınırları genişletin. Mevcut bazı perdeler pencere geometrisinin parçasıdır, bağımsız dekor değildir.
- `HouseWallSegment.effectiveOpenings` eski, tek açıklık verisini de okur. `WallOpening.sillHeight` pencere tabanını saklar; eski pencere default'u 1.15, kapı 0. Yeni pencere yüksekliği mevcut duvar string formatının ek alanında saklanır. Eski kayıtları yok etmeyin.
- `BASE_WALLS_INIT_MARKER = "__base_v1__"` varsayılan duvarların dinamik düzenlenebilir listeye geçişini belirtir; eski kayıtlar çalışmalıdır. `REMOVED_FLOOR_STYLE = "ground"` açıkça kaldırılmış döşemedir, varsayılan/otomatik zeminle karıştırmayın.
- `houseWallsData`, `houseFloorsData`, `houseRoofsData`, bina offsetleri ve dekorlar ayrı fakat ilişkili durumlar. Bütün yapı hareketi ya da geri alma, ilişkili parçaları tek mantıksal işlemde taşır. Yerel sunucu gözlemlerinin değişikliği üstüne yazmasına dikkat edin.
- El arabası konumu ve yükü `forestCutData` içindeki mevcut tekerlekli araba veri anahtarlarıyla birlikte yönetilir. Sıradan dekor taşıma akışıyla el arabası yük kaydını ayırmayın; mevcut atomik helper'ları kullanın.
- Undo yerel oturumda işlem sırasını korur ve ortak bahçede karşı tarafın sonradan yaptığı değişiklikleri ezmemek için beklenen durumu kontrol eder. Yeni özelliğin undo'su da bu yola bağlanmalıdır.

**Açık noktalar:** Eski ve duvardan uzak bazı dekorlar otomatik bağlanamayabilir; gerektiğinde oyuncu yeniden duvara yerleştirebilir. Ahırın sabit duvarları (`bw_north`, `bw_west`, `bw_east`) duvar dekor ankrajına eklendi; ahır hareketinde ve kesit/açık mod gizlemelerinde birlikte güncellenir (cihaz kabulü bekliyor). Gerçek ortak bahçede `wallMount` için değişen Firestore kuralı yayımlanmadan yeni bağlantı kaydı çalışmayabilir. Canlı kural dağıtımı yapılmış varsayılmamalıdır; önce kullanıcıya bildirip onay alın.

## 5. SFX ve ortam sesi sözleşmesi

Paket 6–8 ile kullanıcı tarafından sağlanan ve AI Studio'da eklenen ses varlıkları korunmalıdır. Yeni özellik geliştirirken sesleri silmeyin, yeniden adlandırmayın veya ses callback'lerini kaybetmeyin. Önce katalog/manifest ve mevcut asset dosyalarını kontrol edin.

- Adım sesi, karakterin gerçek konumu ve üzerinde yürüdüğü en üst geçerli yüzeye göre seçilir: halı, parke/ahşap, taş (beton sesi taş için de kullanılabilir), kuru/ıslak toprak, kar. Karakter evdeyken yağmur var diye parke adımı dışarı sesine dönüşmez.
- İç/dış ortam, mevsim, yağmur, kar, rüzgâr ve barınak durumu sesin seviyesini/karışımını etkiler; kaynak Firebase hava durumu değiştirilmez.
- Arı sesi bahar/yaz mevsiminde çiçek olmasa da **seyrek** duyulabilir; çiçek varsa daha uygun bağlam. Horoz şafakta sık, gündüz de arada seyrek ötebilir. Hayvan sesi gerçek rutin/konuma göre tetiklenir; yürümeye başlaması yem yediği anlamına gelmez.
- Ağaç kesme, çapa, kapı, su doldurma, odun yükleme, doğrama, kumaş ve diğer sesleri animasyonun/eylemin doğru anına bağlayın. Başarısız işlem için başarılı işlem sesi çıkarmayın. Çift tetikleme yapmayın.
- Pencereler/çekmeceler/perdeler gibi gelecek model etkileşimleri için mevcut uygun SFX'i, animasyon gerçekten eklenince bağlayın; var olmayan efekti kullanılmış saymayın.
- Yeni ses gerekiyorsa önce varlığın eksik olduğunu raporlayın; kullanıcı tarafından eklenmesi/onaylanması için İngilizce SFX açıklaması ve önerilen dosya adı verin.

## 6. Sıradaki paketler: ücretsiz model özelleştirme

Kullanıcının esas bekleyen isteği, modelin yalnızca genel ölçeğini ayarlamak değil, işlevsel ve gerçekçi parça bazlı özelleştirme yapabilmektir. Model özelleştirme **ücretsizdir**. Mevcut katalog satın alma parıltısı/XP ekonomisi ayrı kalır.

**Paket 10 kesin sıradaki aşamadır.** Paket 11–13 numara/iş bölümü aşağıda öneri olarak tanımlanmıştır; kullanıcı ihtiyaçlarına göre sırayı belirleyebilir. Bunlar tamamlanmış ya da uygulanmış sayılmamalıdır. Yeni alanlar ve model katalog tasarımında belirsizlik varsa önce kullanıcıya soru sorun.

### Paket 10 — Model özelleştirme modu ve altyapısı (bekliyor)

- İnşa modunda kapı/pencere seçildiğinde **Yapıyı Özelleştir**; Dekor modunda dekor seçildiğinde **Dekoru Özelleştir**. Modlar birbiriyle çakışmamalıdır.
- Seçilen nesneye kamera yaklaşır, nesneyi tamamen gösterecek otomatik kadraj. Düzlemsel modelde kamerayı düzleme neredeyse dik, hafif çapraz açıyla konumlandır; 3B model için anlaşılır perspektif. Önceki kamera durumuna güvenli dönüş.
- Mevcut nesneye ait geçerli düzenleme seçenekleri ve boyutlandırma tutamaçları; seçili model dışında diğer nesneler/karakter yanlışlıkla hareket etmemeli.
- Nesne türüne göre özelleştirme kabiliyetleri tablosu: izinli eksenler, parça boyutları, malzeme bölgeleri, ölçek sınırları, özgün default değerler. Tek, her objeye aynı esnetme algoritması uygulanmamalıdır.
- Yerel önizleme, uygula/iptal ve tek işlem geri alma. Önizleme her frame'de Firebase yazımı veya ödül üretmemeli. Seçim/kamera/undo/SFX korunmalı.
- Kalıcı özelleştirmelerin eski kayıtlarla uyumlu, varsayılan değerli ve sürümlenebilir veri tasarımı. Alan adları, geçerli boyut aralıkları, Firestore doğrulamaları ve gerçek/test bahçesi eşitliği kodlanmadan önce tasarlansın. Model render'ı, raycast ve etkileşimlerin aynı veriyi kullanması için ortak hesaplama katmanı oluşturulsun.
- Bu aşamanın kabulü: mevcut varsayılan bir pencere/kapı ve bir dekor seçilebilir; kamera geçişi çalışır; özelleştirme aç/kapat ve iptal kayıp yapmaz. Diğer oyun eylemleri veya SFX bozulmaz.

### Paket 11 — Boyutlandırma, parametrik modeller ve tutamaçlar (önerilen)

Ekrandaki yatay, dikey, çapraz ve gerekiyorsa derinlik okları/tutamaçlar gerçek nesne eksenlerinde çalışmalı. Bir kenardan sürükleme yalnızca ilgili boyutu; köşe çapraz sürükleme ilgili iki ekseni değiştirir. Boyut değişikliği sırasında nesne görsel olarak doğal kalır.

| Nesne grubu | İzinli boyutlar / parametrik yaklaşım |
| --- | --- |
| Pencere, ayna, tablo, halı, kilim, perde, duvar süsü | Yerel düzlemde yatay/dikey; halı zeminde uzunluk/genişlik, duvardaki modelde genişlik/yükseklik. Uyumlu çerçeve/kenarlık kalınlığı korunur; duvar düzleminden ayrılmaz. |
| Kapı | Genişlik/yükseklik, zemine bağlı taban, duvar açıklığı ve menteşe/kanat aynı değişiklikle uyarlanır. Yüksekliği duvarı aşamaz; karakter geçiş ölçüsü mantıklı kalır. |
| Dolap, üst dolap, çekmece, tezgâh | Genişlik/yükseklik/uygun derinlik; raf, kapak, çekmece, kulp ve bölmeler yeni boyuta göre tekrar yerleştirilir. Üst dolap duvara ankrajlı kalır. |
| Masa, sehpa, sandalye, bank, küvet | Uygun yatay eksenlerde uzunluk/genişlik; yükseklik ve varsa **bacak boyu** ayrı kontrol. Bacaklar, tabla, oturma/yatma konumu, su yüzeyi ve çarpışma birlikte uyarlanır. |
| Abajur, direk, direkli lamba | Esas olarak dikey boy; yatay uzatma oku gösterilmez. Lamba başlığı mantıksızca ezilmez/esnemez; ışık kaynağı yeni konuma taşınır. |
| Duvar tipi LED veya şerit lamba | Yerel duvar düzleminde uygun uzunluk/genişlik/yükseklik; yüzeye bağlı kalır. |
| Kuyu | Mantıklı olan dikey yükseklik ayarı; su çekme / kova / animasyon erişim noktaları uyarlanır. |
| Ağaç, ibrik, el arabası, heykel ve sabit biçimli nesneler | Orantısız yatay uzatma yok. Mevcut orantılı ölçek veya türün doğal büyümesi (uygunsa) korunabilir; işlevi bozacak eksen tutamaçları gösterilmez. Heykelin biçimini uzatmak zorunlu değildir. |

Yukarıdaki sınıflandırma kullanıcı örneklerini somutlaştırır. Her katalog öğesi için mantıklı izinler belirlenir; anlamsız bir ekseni yalnızca kodu genelleştirmek için açmayın.

**Doku ve geometri şartı:** Dokular esnetilmesin. Ahşap damarı, halı deseni, fayans gibi tekrarlanan desenler, duvardaki mevcut dünya ölçeğine bağlı doku tekrarına benzer şekilde, büyüyen yüzeyde doğal ölçüsünde tekrar etsin. Çerçeve, kenar, kulp, kapı/pencere pervazı, masa bacağı, lamba başlığı, heykel detayı kendi doğal biçimini korusun. Parametrik parçaları yeniden inşa etmek gerektiğinde yalnızca tüm modele anisotropik `scale` uygulayarak geçiştirmeyin. Geometrik sınırlar ve desen tekrarları gerçek boyutla hesaplanmalıdır.

### Paket 12 — Renk ve malzeme kataloğu (önerilen)

- Ahşap nesnelerde farklı ağaç dokuları ve renkleri (ör. açık/koyu, meşe, ceviz, çam). Desen gerçek ahşap karakterini korur.
- Metal seçildiğinde farklı metal yüzey/doku ve renkler; uygun parlaklık/pürüzlülük farkı.
- Plastik seçildiğinde plastik yüzeye uygun renk/doku kataloğu; yalnızca renk değiştirmek materyal değiştirmek sayılmamalıdır.
- Model düzeyinde veya uygun malzeme bölgelerinde seçilebilir seçenekler. Tüm nesnelere her malzeme zorunlu olarak açılmaz; cam, kumaş, ayna yüzeyi gibi bölümler anlamlı biçimde korunur.
- Küçük önizleme, mevcut seçim, varsayılanı geri yükleme, iptal/uygula; ücretsiz işlem. Kullanıcının onayladığı katalog görsel ve oynanışla uyumlu olmalıdır. Mevcut `Farm3DMaterial`/shader sistemini donanım performansına dikkat ederek genişletin.
- Materyal ve boyut seçimleri yeniden açınca bulunmalı; karşı oyuncu gerçek bahçede aynı özelleştirilmiş modeli görmeli.

### Paket 13 — Bütünleşik fizik, etkileşim ve son kalite kontrolü (kısmen uygulandı; cihaz kabulü bekliyor)

Fiziksel uyarlama en baştan her paketin zorunlu parçasıdır; bu paket sonunda kapsamlı bütünleşik kontrolleri toplar.

- `kitchen_counter`, `double_bed`, `cozy_sofa`, `patio_sofa_set`, `lounge_set`, `bathtub` ve `bench` çarpışma kutuları seviye ve özel boyutlarla (`widthScale`/`depthScale`) eşitlendi.
- Mutfak ocağı konumu (`kitchenCounterStoveOffsetX`) mesh, hazır yemek küresi projeksiyonu ve karakter etkileşim ankrajlarında ortak kaynaktan hesaplanır; `standingInteractionAnchor` daraltılmış/derinleştirilmiş mobilyalarda sabit insan duruş mesafesini korur.
- Genişletilmiş yatak ve koltuklarda `findSafeExitAnchor` ve `furniturePoseLift` mesafe eşikleri gerçek çarpışma kutusuna bağlandı.
- Ev (`hw_*`), ahır sabit duvarları (`bw_north`, `bw_west`, `bw_east`) ve sonradan inşa edilen tüm özel duvar/binalar (`w_*`) aynı duvar dekor ankraj, yönlü kesit/açık mod gizleme, odaklama ve yapı taşıma kurallarını kullanır (ahır duvarları düzenleme/yıkma araçlarından ayrı tutulur).
- **2. Kat ve Dikey Yaşam (cihaz kabulü bekliyor):** Ana ev ve kapalı tüm özel binalar üzerine İnşa → Zemin → **2. Kat Zemini** (`SECOND_FLOOR`) ile boş inşa edilebilir 2. kat döşemesi (`f2_gx_gz`) eklenebilir; mevcut çatı otomatik 2. kata yükselir. Oyuncu 2. katta duvar (`HouseWallSegment.floor`), pencere/kapı ve dekor (`ModelCustomSpec.floor`) ekleyebilir. Katalogda **Düz Merdiven** (`straight_stairs`) ve **Tırmanma Merdiveni** (`climb_ladder`) bulunur; katlar arası geçiş gerçek merdiven/tırmanma animasyonu ve merdiven boşluğu kesimiyle çalışır. 1. kat görünümünde 2. kat yapı, duvar, dekor ve çatıları tamamen gizlenir. Mevcut canlı Firestore kurallarıyla geriye uyumlu ek alanlar kullanılmıştır; yeni alan ayrımı gerektiğinde canlı kural dağıtımı için ayrıca onay alınır.
- Açık kalan cihaz/kabul maddeleri: eş zamanlı ortak bahçe doğrulaması, mobil FPS/görsel kontrol, eski duvar dekor geçişi ve 2. kat cihaz kabul testi.

### Paket 13.1 — Menü düzeni ve kullanım kolaylığı

- Sağdaki kayan/açılır araç çubuğu ve üstteki göz simgeli görünüm çubuğunun genel formu korunur. Tarım araçları tek kategori altında; seçili araç kapanmış çubukta kalır ve yeniden dokunularak bırakılır.
- Düzenleme ayrı alt çalışma alanıdır: İnşa / Dekor geçişi, aktif moda uygun katalog ve tek çıkış. İnşa kategorileri yatay kayar; taşıma/silme araçları mevcut Taşı/Sil kategorisindedir. Geri alma üstteki tek kontroldür. Nesne seçimi ve özelleştirme sırasında mod şeridi gizlenir; bitince ilgili moda dönülür.
- Dekor taşıma uzun basıp sürükleme ile çalışır. Özelleştir ve hızlı döndür önceliklidir; hassas yön, dönüş ve ölçek kontrolleri isteğe bağlı açılır. Duvara bağlı nesnelerde dönme kontrolleri gösterilmez. Mevcut yükseltme/hasat işlevleri korunur.
- Ses ve grafik kalitesi üstteki Ayarlar açılır menüsünde; hava durumu bağlantısı ve avatar erişimi korunur. Göz menüsündeki kat anahtarı 1. Kat, 2. Kat (varsa) ve Çatı arasında geçiş yapar.
- Cihaz kabulü: mod değiştirme/geri/çıkış, katalog aç-kapat, nesne seçme-taşıma-özelleştirme, duvar boyası kaydet/iptal, bina/çatı/zemin taşıma ve silme, tarım aracını bırakma, ses/grafik, kova/el arabası bırakma, küçük ekran ve yatay/dikey kullanım. Bu değişiklik Firebase şemasına veya hava durumuna dokunmaz; cihaz testi gereklidir.

## 7. Geliştirme iş akışı (AI Studio + ChatGPT + GitHub)

1. **Kod yazmadan önce eşitle:** AI Studio'da kullanıcı değişikliği varsa önce GitHub'a push et/ettir. Sonra GitHub `main` güncel commit'ini kontrol et. Yerel eski ZIP'i veya AI Studio'daki eski bir sürümü son kaynak kabul etme.
2. Paket bazında kapsamı belirle. Önceki biten paketleri yeniden yazma; yalnızca ilgili dosyalarda küçük, anlaşılır değişiklikler yap. Kullanıcının onayladığı davranışlar korunmalı.
3. Kapsam belirsizliği ve yeni tasarım kararı (model eksenleri, boyut sınırı, malzeme, şema, maliyet vb.) varsa gerekçeli teklif ve gerektiğinde soru ile ilerle.
4. GitHub tarafında geliştirmeyi ayrı dalda hazırla, PR aç. `main` üzerine rastgele/force push yapma. Branch veya dosya değişikliği sırasında kullanıcı/diğer geliştiricinin çalışmasını ezme.
5. Android CI'da Debug APK ve JVM unit testleri çalıştır. Mevcut workflow Java 21/Android SDK kurar, canlı Firebase yerine izole sahte CI yapılandırması kullanır. Yerel Gradle indirme/ağ engeli varsa sonucu dürüstçe bildir; çalıştırılmamış teste başarılı deme.
6. Kod birleştirmeden önce son head SHA ve güncel `main` kontrolü; kullanıcının “birleştir” onayı. Birleştirme sonrası yeni commit'i doğrula.
7. AI Studio'da GitHub → **Check sync status** → **Pull**. İki tarafta da değişiklik varsa dosya seçiminde otomatik “Keep GitHub” veya “Keep AI Studio” ile karşı tarafı kaybetme. Özellikle `Farm3DRenderer.kt`, `GardenScreen.kt` gibi SFX ve oyun değişikliklerinin ortak dosyalarında üç yönlü karşılaştırma yap.
8. Emülatörde Test Bahçesi ve gerektiğinde gerçek Android cihazda görsel/işitsel kabul testi. Gerçek ortak bahçe için eş zamanlı iki hesap, kaydet/yeniden aç ve ilgili Firestore kuralı kontrolleri.
9. Gerekli Firestore kuralı/şema değişikliğini PR'da açıkça göster. **GitHub merge, AI Studio pull veya APK kurma tek başına canlı Firestore rules dağıtımı değildir.** Canlı Firebase değişikliği ayrı işlem ve kullanıcı onayı gerektirir. Hava durumu özel olarak kilitli kapsamdır.
10. README'yi güncelle: paket, PR/commit referansı, test durumu, açık kusur, yeni veri formatı, kalan işler. “Tamamlandı” ile “cihazda doğrulandı” ayrımını koru.
11. **Ortak hafıza protokolü (kalıcı kural):** Her geliştirici/ajan, işini kullanıcıya yalnızca sohbetle rapor etmez; rapordan **önce** şu dosyalara yazar: (a) `AVLU_PROGRESS.md` — yeni bölüm + son “Aktif devir notu”nun güncellenmesi (tarih, aşama, dal/commit, yapılanlar, çalıştırılan testler ve sonuçları, cihaz durumu, bilinen engel, sonraki somut adım); (b) `AVLU_ASSETS.md` — yeni/lemlenen varlık, lisans ve durum kaydı (`unverified` durumu doğrulanmadıkça “doğrulandı” yazılmaz); (c) varlık klasörlerinde ilgili README/teknik doküman (`docs/AVLU-*.md`, `model_sources/README.md`, `texture_sources/README.md`); (d) kök `README.md` başlığı yalnızca büyük eşiklerde (yeni aşama/paket teslimi veya entegrasyon) güncellenir ve referans commit değişir. Push/merge işlemi bu yazım yapılmadan başlatılmaz; kota biterse yarım iş “tamamlandı” olarak işaretlenmez, kalan iş açıkça bırakılır.

## 8. Kabul ve regresyon kontrol listesi

### Paket 9 — bir sonraki cihaz testi

- [ ] Ayna/tablo/raf/üst dolabı seç; Dekor → Taşı modunda basılı tutup sağa, sola, yukarı ve aşağı sürükle. Duvar yüzeyine yapışık ve doğru yönde kalsın.
- [ ] Aynı testi kamerayı döndürerek yap; zemine düşmesin, duvar sınırını aşmasın, pencere/kapı üstüne binmesin. Uygun bir başka duvara dokunarak taşıma ve iptal davranışını dene.
- [ ] İnşa'da mevcut kapı/pencereyi seç; yatay kaydır, pencereyi yükselt/alçalt, kapıyı zeminden ayırma. Karakterin kapıdan geçişini ve animasyonu dene. Bir duvarda birden fazla açıklık varsa doğru olanı seç.
- [ ] Pencerenin camı, boşluğu, çerçevesi ve mevcut perdesi birlikte taşınmalı. İç ve dış tarafından kontrol et.
- [ ] Duvarı taşırken bağlı dekorlarla birlikte hareket etsin. Duvara bağlı dekor varken silme kontrolünü dene. Tek **Geri Al** sadece son hareketi döndürsün. 2–3 farklı işlemle işlem geçmişini doğrula.
- [ ] Bahçeyi kapat/aç; konum ve pencere yüksekliği korunmuş mu? Canlı bahçe için Firestore kuralı ve iki cihaz senkronu ayrıca doğrulanmalı.
- [ ] Önceki yerleşimlerden duvara otomatik bağlanamayan dekor varsa not al; tüm bahçeyi sıfırlamayın.

### Önceki paketlerde kritik regresyonlar

- [ ] Halı üzerindeki yatak/koltuk görünür mesh tıklaması doğru; inceleme mesajı yok.
- [ ] Koltuğa oturma → manuel örtü; tek kişi/iki kişi kumaş şekli ve açık kafa.
- [ ] Başlangıç elma ağacı taşıma sonrası boyutunu koruyor; kuyu yeni bahçede sol alt köşede.
- [ ] Düz dam, silinmiş döşeme, boş kazılı tarla ve ekili tarla kontrolleri; 6 gerçek saatlik boş toprak yenilenmesi.
- [ ] Ev, ahır, ek duvar ve kamera açısına göre kesit; kamera döndürülmüşken hareket okları.
- [ ] El arabasına odun yükle → bırak → yeniden al; konum/yük kalıcı. Kova bitince/bırakınca kaybolur. Eller doluyken alakasız eylem yok.
- [ ] Balta yatay vuruş, mutfak bıçağı, kapı açılış/kapanış; yeni kesitte kapı/pencere geometrisi.
- [ ] Halı/parke/taş/bahçe toprağı/kar adımları, iç-dış yağmur geçişi, arı/horoz ve su/odun tek tetikleme.
- [ ] Yapı ve dekor hareketleri, öğe ekleme/silme ve uygun ekonomi işlemlerinde sıralı geri alma; ortak bahçede başkasının değişikliğini ezmeme.
- [ ] Yeni model özelleştirme eklendiğinde kabul listesine boyut, materyal, kamera, undo, çarpışma ve yeniden yükleme testlerini ekle.
- [ ] G4 part 2a: yeni MegaKit ağaç/kaya/mantar modellerinde yaprak MASK kesimleri, seçim halkası merkezi, gölge boyutu ve rüzgâr salınımı; kaya/çakıl çarpışmaları ve geçilebilir yer örtüsü.
- [ ] G4 part 2b: ekim→büyüme (1–4 aşama)→hasat→tekrar ekim döngüsü; elma/portakal ağacı `harvested` durumları; eski kayıtlı bahçede ekin görünümü ve mutfak tarif eşlemeleri bozulmadan kalmalı.
- [ ] G9/G10 atmosfer: yağmur sonrası ıslak yüzeyler, mevsimsel geçişler ve partikül efektleri; iç/dış ve hava kaynaklı SFX geçişleriyle uyum.

## 9. AI Studio için hemen sonraki görev

Güncel devir kaydı daima `AVLU_PROGRESS.md`'nin son bölümü ve varlık envanteri `AVLU_ASSETS.md`'nin son bölümleridir; bu README yalnızca özet düzeyde güncel tutulur.

Sıradaki işler (30.12.2026 itibarıyla):

1. **Doku eksikleri ve lisans teyitleri (G2):** Kalan **8/30** slot için (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`, `wood_cathedral`, `wood_pine`, `plastic`) plakasız/temiz nötr gri doku temini ve **17 aktif `unverified` WebP** dokusu ile `texture_sources/` adaylarının (`plastered_wall_04`, `Fabric036`, `Snow004`) lisans teyidi.
2. **Eksik 3D modeller ve mobilyalar:** `AVLU_ASSETS.md` §12'deki `cat`, `chicken`, elde tutulan mutfak/çiftlik araçları ve G8 mobilya GLB'leri sağlandığında katalog eşlemesiyle bağlamak. İstenirse `model_sources/prepared_g4/` içinde kullanılmayan **102 GLB** (`42` MegaKit + `60` Ultimate Crops) arasından ek seçim yapmak.
3. **Cihaz / emülatör kabulü:** G4 (ağaç/kaya/ekin/hasat), G5–G7 (§35–§36: 14 aksiyon, küvet soyunma, pijama, yorgan, 2. kat merdiven inişi, hayvan boyu/yürüyüşü), G9/G10 (ıslaklık, gölge, rüzgâr, bitki eğilmesi), G13 (FPS sınırı/canlı tanılama) ve M1–M5 görsel doğrulamaları.
4. **G11/G12 UI ve ikon paketleri:** Kullanıcı onay verdiğinde özel cottagecore 9-slice panel ve renkli illüstratif ikon paketlerinin (`UI-01`, `ICON-01`) entegrasyonu.
5. **Canlı Firestore kuralları / CI takibi:** Yeni alan değişiklikleri için onaylı canlı rules dağıtımı ve `main` CI (`latest` release APK) kontrolleri.

**Kural:** Avlu'nun mevcut işlevlerini koru, yeni özellikleri gerçek oyun davranışına bağla, emin olmadığın değişikliği bildir ve test durumunu doğru yaz.
