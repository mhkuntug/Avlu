# Avlu — M serisi: Mimari ve modüler yapı geliştirme planı

**Oluşturma:** 29.12.2026  
**Referans:** `main@5d4c668` (merdiven ve dikey geçiş düzenlemeleri).  
**Durum:** M1–M5 Helium ve Hydrogen yazılım aşamalarının tamamı tamamlandı (`239/239` birim/Compose Robolectric testi geçti, APK derlemesi temiz); canlı emülatör/gerçek cihaz görsel doğrulaması bekliyor.

Bu yol haritası görsel G1–G13 serisinden ve önceki oyun paketlerinden bağımsızdır; onları iptal etmez veya yeniden numaralandırmaz. Google AI Studio, GPT/Codex, Antigravity, Kiro, OpenCode veya başka bir geliştirici aynı dosyayı esas alarak sırayla devam edebilir. Amaç özgür ve tutarlı ev inşası/dekorasyonu, mevcut Kotlin/OpenGL motoru korunarak gerçekleştirilmesidir. Teknik yöntemler örnektir; güncel kaynak, testler ve daha verimli çözümler önceliklidir.

## Başlangıç durumu — son değişikliklerin incelemesi

- 29.12.2026 itibarıyla ana dalın referans commit'i `5d4c668` ve [Android CI #87](https://github.com/mhkuntug/Avlu/actions/runs/52483104204) başarılı. `AVLU_PROGRESS.md` §21, AI Studio'nun 212/212 JVM testini (29 paket) bildirdiğini kaydeder. Emülatör/gerçek cihaz doğrulaması ayrıca bekliyor.
- İki kat, kat bazlı duvar/zemin ve dekor bilgisi, merdiven/merdivenli geçişler, açıklıklar, kat değişimli yol bulma, kapı etkileşimlerinin kat izolasyonu, oda/bina seçimleri mevcut. Düz ve dönüşlü merdivenler ile dik merdiven inşa kataloğunda; dik merdivenin gerçek konumuna göre döşeme kesikleri de mevcut. Mevcut sistem en fazla iki katı destekliyor; M serisi tek başına üçüncü kat talebi değildir.
- `GardenScreen.kt` bina bazında seçilen katların duvar yüksekliğini ayarlayabiliyor (`setBuildingFloorWallsHeight`); ayrıca tek duvar yüksekliği ve iki uçtan yatay uzatma mevcut. Üstünde kat bulunan bir duvarın dikey uzatılması bazı giriş noktalarında engelleniyor. `Farm3DMath.kt` içindeki `floorBaseY` ise üst katı hâlâ sabit `WALL_HEIGHT` ile konumlandırıyor. M1 için somut başlangıç budur.
- `wallBaseY`, kat bazlı dekor/açıklık konumlandırması, özelleştirme okları, duvar açıklığı dinamik ölçüleri, kamera göreli düzenleme ve kesit görünümü mevcut. Bunlar M2/M3 ile tamamlanmalı; çalışan özellikleri sıfırdan yeniden yazmayın.
- Mevcut çatı seçim/taşıma/silme UI'ı dikdörtgen min/max sınırlarıyla çalışıyor. M4 şekil ve kapsama alanı davranışını geliştirir. Mevcut tezgâh/ocak etkileşimleri (örn. `kitchenCounterStoveOffsetX`) ve karakter eylemleri M5'e geçerken korunmalıdır.
- Bu değerlendirme kaynak ve CI durumuna dayanır, cihazda görsel kabul değildir. Başlanacak sırada yeni commit'ler varsa tekrar kontrol edin; tamamlanmış maddeleri yalnızca doğrulayın.

## Aşamalar

| Kod | Kapsam | Bağımlılık | Durum |
|---|---|---|---|
| M1 | Dinamik kat yüksekliği, duvar çekerken kenar kamera takibi | Mevcut çok kat sistemi | Tamamlandı (Helium çekirdeği ✓ + Hydrogen kenar kamera ✓) |
| M2 | Tek kenardan boyutlandırma, modüler tekrar ve bağlantı | Mevcut özelleştirme, M1'in dikey referansları | Tamamlandı (Hydrogen ✓) |
| M3 | Kat bazında iç/dış duvar sınıflandırması, pencere/kesit | M1; M2 ile uyum | Tamamlandı (Helium çekirdeği ✓ + Hydrogen topoloji/UI ✓; görsel kontrol bekliyor) |
| M4 | Duvar konturuna uyan otomatik çatı, düzenlenebilir veranda/teras örtüsü | M1, M3 | Tamamlandı (Helium çekirdeği ✓ + Hydrogen kırma çatı/veranda UI ✓; görsel kontrol bekliyor) |
| M5 | Modüler mutfak tezgâhı, cihazlar, Amerikan bar | M2; M1/M3 ile uyum | Tamamlandı (Helium veri/geometri ✓ + Hydrogen UI/L-U birleşim/bar oturma ✓; görsel kontrol bekliyor) |

M1→M2→M3→M4→M5 önerilen sıradır. M5, M2 sonrasında M4'ten bağımsız ilerleyebilir; çakışan kaynaklarda aynı anda düzenleme yapılmamalıdır. Mevcut G serisine devam edilmesine engel değildir.

## M1 — Dinamik kat yüksekliği ve duvar düzenleme kamerası

**Kullanıcı beklentisi:** Bir katın duvarları uzatıldığında/kısaltıldığında o katın yüksekliği değişsin; tavanı, üst katların tüm içeriği ve çatı buna göre yukarı/aşağı taşınsın. Katlar iç içe geçmesin. Duvar çizerken/uzatırken çekilen uç ekran sınırına geldiğinde kamera onu takip etsin.

- Tam kat yüksekliği ile bağımsız dekoratif/alçak duvar yüksekliğini ayırt edin. Önerilen davranış: aynı binanın tam boy duvarları ortak kat yüksekliğine tabi, yarım duvar/çit gibi öğeler bağımsız. Bir odanın tavanını ayrı kademelendirmek mevcut talep değildir.
- Kat başlangıcı, tavan, döşeme kalınlığı ve üst kat kotlarını aynı hesaplama kaynağından türetin. Sabit bir kat aralığına dayanan render, seçim, çarpışma, yol bulma, kapı/pencere, duvar dekoru, merdiven/boşlukları ve karakter animasyonu hesaplarını inceleyin. Alt kata göre üstteki katlar aynı fark kadar kaymalı; ayrı bir bina etkilenmemeli.
- Kat içindeki eşyalar, karakterler ve açıklıklar kendi katına göre konumlarını korur; tavan armatürleri tavanı izler. Kapı/pencereler gereksiz yere esnetilmez. Kısaltma nedeniyle sığmayan açıklık ya geçerli ölçüye düzenlenir ya da kayıp yaratmadan kullanıcıya gösterilir.
- Merdiven basamakları ve bağlantı noktaları yeni kat aralığına göre uyarlanmalı, gerçek açıklık kesimi korunmalı. Ulaşılamayan/çarpışan yerleşimde geçerli olmayan düzenleme kaydedilmemeli.
- Duvar çizme ve duvar ucu uzatma işlemlerinde ekran kenarına yaklaşıldığında sürükleme devam ederken kamera yumuşak biçimde kaymalı. Hız kenara yakınlığa bağlı olabilir; mevcut kamera dönüş/zoom davranışını bozmamalı. Parmağın işaret ettiği dünya konumu doğru izlenmeli, işlem tek kayıt/geri alma adımı olmalı.

**Kabul:** İki katlı bir evde alt katı örneğin 3,25 m'den 3,75 m'ye çıkarıp tekrar kısalt; ikinci katın zemini, mobilyaları, merdiven bağlantısı, çatısı ve çarpışmaları doğru hareket etmeli. Ayrı bina değişmemeli. Farklı kamera açılarında ekran kenarından uzun duvar çizilebilmeli, kayıt/yeniden açma/geri alma doğru çalışmalı.

## M2 — Tek kenardan özelleştirme ve modüler geometri

**Kullanıcı beklentisi:** Bir yatay ok çekildiğinde yalnız çekilen taraf uzayıp kısalsın, karşı taraf sabit kalsın. Nesne merkezi zorunlu sabitleme noktası olmasın. Bu mantık diğer boyutlandırma işlemlerinde de tutarlı kullanılmalı.

- Yerel nesne/duvar eksenlerinde seçilen kenarı hareket ettirin; karşı kenar ve onun dünya konumu korunur. Köşe oku iki ilgili ekseni, dikey ok uygun nesnelerde ilgili üst/alt kenarı değiştirir. Nesnenin kayıt merkezi hesap gereği değişebilir; kullanıcının gördüğü sabit kenar hareket etmemelidir.
- Döndürülmüş nesneler, duvara sabit tablo/ayna/raf/pencere, tavana bağlı öğeler ve kat kotları bu davranışı doğru izlemeli. Yerçekimi/duvar bağı nedeniyle sabitlenmesi gereken kenarlara özel kısıtlar korunmalı.
- Önceki kategori kararları geçerli: her nesne her yönde gerilemez; çubuk biçimindeki öğeler yükseklik, genişletilebilir mobilyalar uygun eksen, sabit formlu heykel/ibrik/ağaç vb. mevcut mantıkla. Pencere yere kadar uzatılabilmeli; lambri sadece açıklıkla kesişen yerde kesilmeli.
- Kumaş/desen/ahşap dokular gereksiz esnememeli; pencere bölmeleri, koltuk kırlentleri, yatak yastıkları, raf/dolap bölümleri gibi anlamlı tekrar modülleri boyuta göre artıp azalmalı. Malzeme ve biçim korunmalı.
- Raycast, seçim kutuları, taşıma/saklama, çarpışma, oturma/yatma/tutma noktaları ve animasyonlar sonuç geometriye göre çalışmalı. Kamera büyük nesneleri ekrana sığdırmalı; mevcut tek parmak kamera ve zoom iyileştirmeleri gerilememeli.

**Kabul:** Döndürülmüş bir masa, duvardaki tablo, uzun pencere ve koltukta sırayla sağ/sol/uygun dikey okları çek; sabit kenar değişmemeli, doku ve modüller doğru, karakter etkileşimi ve geri alma tutarlı olmalı.

## M3 — Kat bazlı iç/dış duvar ve pencere görünümü

**Kullanıcı beklentisi:** İç duvar pencereleri iç kapılar gibi görünür; dış duvar kesitte kamera nedeniyle gizlendiğinde pencere de birlikte gizlenir. Üst katın sınırında, içbükey köşede bile dışarıya bakan yeni duvar dış duvar sayılmalıdır.

- Her katın kendi kapalı alanı ve topolojisi esas alınmalı. İç ve dış duvar sınıflaması yalnızca bina bounding box'ına veya ilk evin sabit duvar ID'lerine dayanmamalı. İki kapalı hacmi bölen duvar iç; dış mekâna bakan kenar dış duvardır. İçbükey girinti, açık teras/avlu, L ve U formu, ek bina/oda, üst katın alt kattan farklı sınırı doğru ele alınmalı.
- Duvarın bir kısmı iç, bir kısmı dış ise uygun segmentler olarak işlenebilmeli. Tamamlanmamış açık çizimlerde kararlı bir önizleme ve sonradan güncelleme sağlanmalı.
- İç pencere iki taraftan çerçevesi/açıklığı ile seçilebilir, özelleştirilebilir ve mevcut açılma tiplerini korur. Dış duvar kesitte gizlenirse bağlı pencere ve gerekli duvar parçaları da aynı görünürlük kuralını izler; hayalet açıklık, seçim kutusu veya çarpışma hatası oluşmasın.
- Kesit yalnız görsel bir moddur; fiziksel duvar ve kapı geçiş kurallarını değiştirmemeli. Kamera çaprazdayken ilgili iki dış yüz de mevcut kesit davranışıyla uyumlu gizlenebilmeli.

**Kabul:** L/U şekilli alt kat ve farklı konturlu ikinci kat oluştur; iç bölme penceresi görünür, üst kattaki içbükey dış duvar doğru sınıflanır. Kamera 360° çevrilince ev/ek bina kesitleri ve pencere seçimi tutarlı kalır.

## M4 — Akıllı çatı konturu ve teras/veranda genişletmesi

**Kullanıcı beklentisi:** Çatı otomatik eklenirken duvarların kapattığı plan şekline uymalı. Dikdörtgen çevre sınırları içinde kalan ancak duvarla çevrilmemiş girintiler açık bırakılmalı. Oyuncu istediğinde çatı düzenleme oklarıyla bu açık alanları (veranda/teras) kapatabilmeli; uzatılan taraf ve piramit/mahya buna uyum sağlamalı.

- Otomatik çatı ilgili katın kapalı yapı alanından, M3 sınır bilgisini kullanarak üretilir. L/U formu ve açık avlu gibi boşluklar genel dikdörtgenle yanlışlıkla kapatılmaz. Bir üst katın kapladığı alan ve alt katın açık kalan bölümleri de dikkate alınır. Birbirinden bağımsız yapılar ayrı ele alınmalı.
- Çatı seçildiğinde mevcut düzenleme UI'ı ile uygun kenar/özellikle içbükey kenar okları gösterilmeli. Sürüklenen kenar genişler, karşı taraf gereksiz oynamaz. Kullanıcı bilerek açık alanın üzerine uzatabilir; otomatik kaplama ile manuel uzantı birbirinden ayrılmalı.
- Eğik/hip (piramit) çatı, mahya ve yüz eğimleri güncel kapsama göre uyarlanır; geometrinin dikişleri, su yönü görünümü, saçaklar ve kenar tutarlılığı korunur. Basit dikdörtgende tepe/mahya yeni alanın merkezine uyum sağlar; karmaşık konturda zorunlu tek piramit yerine görünüşü tutarlı çatı parçaları kullanılabilir. Düz dam, mevcut çatı tipleri ve malzeme seçimi korunmalı.
- Önerilen davranış: duvar planı sonradan değiştiğinde otomatik kısmı güncelle, kullanıcı tarafından düzenlenen örtü uzantılarını geçerli olduğu ölçüde koru. Çakışan/bozuk konturda önizleme uyarısı veya güvenli çözüm sun; kayıtlı manuel uzantıları sessizce silme. Uygun çatı seçimi, silmesi, üst kat yüksekliğiyle taşınması, kesit ve gölge/yağmur görselleri test edilmeli.
- Çatı arası yaşam alanı, yeni kat veya ileri yapısal statik simülasyon zorunlu değildir; ileride ayrı değerlendirilir.

**Kabul:** L şeklindeki evde otomatik çatı girintiyi örtmemeli; okla veranda üzeri kapatılabilmeli, çatının tepe/mahya geometrisi uyarlanmalı. Üst kat ve düz dam, kayıt-yükleme ve tek işlem geri alma doğru çalışmalı.

## M5 — Modüler mutfak tezgâhı, gömme cihazlar ve Amerikan bar

**Kullanıcı beklentisi:** Başlangıçta altı dolaplı düz tezgâh yerleştirilir, uzatma okuyla boyu ayarlanır; dik açıyla buluşan tezgâhlar duvarlar gibi birleşir. Ocak, fırın, çamaşır/bulaşık makinesi ve lavabo sonradan tezgâha eklenir. Amerikan bar, tezgâha eklenebilen ve uzadıkça sandalye sayısı artan modül; minimum iki sandalye.

- Düz tezgâh başlangıcına uygun modüler alt dolap ve kesintisiz tezgâh yüzeyi verin. Tek kenarlı M2 ölçü mantığı ve doku tekrarıyla çalışsın. L/U tezgâh veya dik açılı temaslarda köşe birleşimi dublike geometri, açıklık ve üst üste binen dolap üretmemeli. Ayrı kalan tezgâhlar yanlış biçimde birleştirilmemeli.
- Cihazlar, lavabo ve ocak sonradan seçilip uygun tezgâh bölümüne gömülür/bağlanır. Fırın/ocak üst-alt bileşimi, lavabo kesimi, cihaz için ön yüz boşluğu ve gerekli kullanım alanı doğal olmalı. Öneri: cihazlar uygun yuva/konum boyunca sürüklenip yer değiştirebilsin. Dolap ve çekmeceler otomatik çoğalabilir; tek tek kapak/çekmece özelleştirmesi öneridir, temel sürümün koşulu değildir.
- Tezgâh kısaltıldığında yerleşik cihazın kaybolmasına izin verilmemeli; çakışma çözülür ya da kullanıcıdan yer değişimi istenir. Mevcut kayıtlı eski tezgâh ve ocaklı model mümkünse geriye uyumlu biçimde yeni sisteme bağlanır, mevcut yemek/doğrama/yıkama etkileşimi, SFX, karakter konumu ve fiziksel erişim korunur.
- Amerikan bar modülü ana tezgâha bağlanır ve özgürce uzatılıp/kısaltılır. En kısa bar iki oturma yeri barındırmalı; uzunluk arttıkça kullanılabilir oturma aralığı üzerinden yeni sandalyeler oluşmalı. Sandalye geometrisi, oturma noktaları ve ulaşılabilirlik tezgâh dönüşü/zemin kotuyla uyumlu olmalı. Öneri: sandalyelerin stilini ve konumunu ayrı düzenlemek mümkün olsun; manuel sandalye kaldırma, barın minimum iki sandalye kapasitesi kuralıyla çelişmeyecek biçimde ayrıca değerlendirilsin. Oturan karakter varsa düzenleme güvenli gerçekleşmeli.
- Üst dolap, davlumbaz, duvar rayı gibi ek modüller sonraki isteğe bağlı genişletmelerdir; M5'in temel kabulünü geciktirmesin.

**Kabul:** Düz tezgâhı bir ucundan uzat, ikinci tezgâhla L forma birleştir, lavabo + ocak/fırın + makineler ekle ve yerlerini değiştir. Bar iki sandalye ile başlasın, uzarken yeni sandalye ve oturma noktaları oluşsun. Kısaltma/geri alma/yeniden açma eşya kaybettirmesin; yemek ve oturma etkileşimleri çalışsın.

## Uygulama ve ortak teslim koşulları

- Bu belge amaçları ve davranışları tanımlar; sınıf, veri şeması, mesh algoritması ve UI ayrıntılarında geliştiricinin mevcut kodu inceleme, daha iyi çözüm seçme ve hata düzeltme özgürlüğü vardır. İsteğe bağlı öneriler kullanıcı tarafından ayrıca kesinleştirilmiş karar değildir. Gerekli ve önemli bir tasarım çatışmasında soru sorulabilir.
- Eski kayıtlar, mevcut evler/dekorlar, Firestore eşitlemesi ve offline akış korunmalı. Yeni alan varsa geriye uyumlu varsayılanlar ve gerekirse kontrollü dönüşüm kullanın. Firebase hava durumu mantığına bu iş gerekmedikçe dokunmayın.
- Günlük inşa/dekor seçimi, kamera yönüne göre hareket, duvar bağlı nesneler, kat filtrelemesi, malzeme kataloğu, G serisi doku/GLB sistemi, düşük/orta grafik ayarları korunmalı. Hareket sırasında sürekli kalıcı mesh/kayıt üretmek yerine performanslı taslak güncellemesi ve işlem sonunda kesin kayıt tercih edin. Çok kat/köşe/karmaşık çatıda gerçek Android FPS ölçümü yapın.
- Her sürükleme, kat yüksekliği düzenlemesi veya modüler birleşim tek mantıksal geri alma adımı olmalı; ilgisiz eşyalar geri alınmamalı. Geçersiz işlemler kayıt üretmemeli.
- Her aşamadan önce güncel `main` ve `AVLU_PROGRESS.md` okunmalı; birbirini etkileyen işlerde eş zamanlı push önlenmeli. M aşamasını bağımsız commit/PR ile teslim edin; gerekiyorsa küçük ara commitler kullanılabilir.
- Geometri, kat koordinatları, çarpışma, eski veri ve geri alma için birim testleri; çok katlı ev, kesit, çatı, mobilya ve mutfak için cihaz/emülatör senaryoları. Derleme/CI kanıtı ile görsel kabul ayrı raporlanmalı. Gerçek cihaz görülmeden görsel kabul tamamlandı denmemeli. Yeni dış varlık kullanılacaksa `AVLU_ASSETS.md` lisans kaydı; görsel G planındaki işler kendi kayıtlarında sürdürülür.
- Aşama sonunda bu tablodaki durum güncellenir; `AVLU_PROGRESS.md` aktif devir notuna değişiklik, commit/PR, test kanıtı, kalan eksikler ve sıradaki M/G görevi yazılır. Önceki çalışan sistemi gözden geçirmeden tümden değiştirmeyin.

## Kullanıcı onayı ve açık konular

M1–M5'in oluşturulması ve yukarıda **kullanıcı beklentisi** olarak işaretlenen davranışlar istenmiştir. Tam kat yüksekliği/yarım duvar ayrımı, modüler dolap konfigürasyonu ve cihazların sürüklenmesi uygulama önerileridir. Üçüncü kat, çatı arası yaşam alanı ve üst mutfak modülleri ayrı kapsam kararı gerektirir.

- **Kesinleşen kullanıcı kararları (29.12.2026):**
  1. **M4 Çatı veranda/teras uzantıları:** Duvar planı sonradan değiştiğinde otomatik çatı kısmı güncellenir; oyuncunun oklarla yaptığı manuel veranda/teras uzantıları geçerli olduğu ölçüde **korunur** (sessizce silinmez).
  2. **M5 Amerikan bar sandalyeleri:** Tek tek bar sandalyelerinin stilini ve konumunu düzenleyebilme desteği **şimdiki M5 aşamasına dahil** edilmiştir (bar minimum iki sandalye kapasitesi kuralı korunarak).

## Helium / Hydrogen İş Bölümü (29.12.2026)

- **Helium (mimari çekirdek, geometri/koordinat matematiği, çok dosyalı değişmezler, birim testleri):**
  - **M1 Çekirdek (TAMAMLANDI — `217/217` test):** `Farm3DWorld` tek kaynak dinamik kat yüksekliği (`syncFloorHeights`, `storyHeight`, `floorBaseY`, `roofBaseYForRect`), tam boy vs yarım duvar ayrımı, bina bazlı bağımsız yükseklikler, `FarmWallGeometry.fitOpeningsToWallHeight`, merdiven/dik merdiven geometrisi ve tırmanma Y'si, 2. kat döşeme/duvar/dekor/çatı/ışık/kamera/raycast/cache digest bağlantıları, `M1DynamicFloorHeightTest` (5 test).
  - **M3, M4 ve M5 Çekirdek (TAMAMLANDI — `232/232` test):**
    - **M3 Topoloji:** `FarmWallTopology.kt` (0,5 m ızgara üzerinde kat bazlı kapalı alan BFS flood fill, L/U/içbükey köşe ve avlu ayrımı, karma iç+dış segmentler ve bağımsız 2. kat sınıflandırması), `Farm3DMath.customCutawayHeights` delegasyonu, `Farm3DWorldModels` (`windowExteriorFlags`/`windowOutwardSigns`) ve `Farm3DRenderer` önbellekli `wallTopologyFor` bağlantısı.
    - **M4 Poligon/L-U Çatı & Veranda Koruma:** `RoofRect` + `"hip"` + geriye uyumlu `isAutoContour`/`footprintRects`/`manualExtensionRects` (`FarmExpansionModels.kt`), `Farm3DMeshBuilder.addHipRoof`, `FarmRoofPolygon.kt` (otomatik dikdörtgen ayrıştırma, içbükey kenar/veranda uzatma, duvar değişiminde manuel veranda uzantılarını koruyan `reconcileRoofWithWalls`), `buildCustomRoofs`, `GardenExpansionActions.extendCustomRoofEdge` ve `GardenViewModel` tek geri alma adımı entegrasyonu.
    - **M5 Modüler Mutfak & Amerikan Bar:** `ModularKitchenModels.kt` (`KitchenApplianceKind`, `BarStoolStyle`, `BarStoolSpec`, `KitchenCustomSpec`, `ka`/`kba`/`kbs` kodlama, `OVEN`–`STOVE` dikey yığın, kısaltma engeli, min 2 / max 6 sandalye, dış kenar boşluğunu koruyan `syncBarStoolsForWidth`), `Farm3DKitchenGeometry.kt` (L/U köşe birleşim çözücü, dönüş/ölçek uyumlu `barStoolSeatAnchors`), `ModelCustomizationCatalog` bağlantısı ve `Farm3DPropModels` (`buildKitchenCounter`, `buildKitchenBarProp`). `M3M4M5ArchitectureCoreTest` (9/9 test).
- **Hydrogen (dokunma/jest, kamera, Compose UI, görsel cilalama ve etkileşim akışları):**
  - **M1 Kamera/Jest (TAMAMLANDI — `223/223` test):** `FarmCustomizeHandles.EdgeAutoPanMath`, `Farm3DView.edgeAutoPanRunnable` (duvar çizimi, `START`/`END` yatay uzatma ve dekor sürükleme sırasında ekran kenarında yumuşak kamera kaydırması; 2-parmak zoom/yaw korunur; tek `ACTION_UP` geri alma adımı) ve `Farm3DRenderer` uç önizlemesi (`buildWallDragPreview`).
  - **M2 Tamamı (TAMAMLANDI — `223/223` test):** `ModelCustomizationCatalog`, `FarmCustomizeHandles` (`buildFrameForSession`, `applyDragDelta` ile karşı kenarı sabit tutan tek kenarlı boyutlandırma + duvar/açıklık kayması, `EdgeAutoPanMath`), `Farm3DView`, `Farm3DRenderer` (sürükleme sırasında `pendingCustomizeFraming` kamera donması + bırakmada büyük nesne sığdırma), `GardenExpansionActions` (`updateWallOpeningCustomSpec` atomik offset+spec), `GardenScreen` ve `Farm3DPropModels` modüler geometri (dolap çoklu kapakları, tablo paspartu/motifleri, havlu rafı katı, perde pileleri, uzun masa orta ayakları, bar tabure aralığı). `M1EdgeCameraAndM2SingleEdgeTest` (5 test) + güncellenen `FarmCustomizeHandlesTest` geçti.
  - **M3, M4, M5 UI/Etkileşim + Direkt Merdiven (TAMAMLANDI — `239/239` test):**
    - **M3:** `Farm3DMath.customWallsToBoxes` ve `GardenCustomizeBarHost` kat bazlı `FarmWallTopology` ile bağlandı (iç/dış pencere görünümü, açıklık geçişleri ve kesit gizlenmesi uyumlu).
    - **M4:** `BuildToolMode.HIP_ROOF` (`build_hip_roof_chip`), `CustomRoofSpec.translated` (manuel veranda `manualExtensionRects` koruma), `Farm3DRenderer` 3D seçili çatı kontur/veranda kılavuz rayları (içbükey yeşil), `StructureEditTransformBar` çatı tür (`gable_x`/`gable_z`/`hip`/`flat`), renk (`brick`/`slate`/`wood`/`moss`) ve kenar/veranda uzatma (`roof_extend_*`) kontrolleri + `GardenScreen` bağlantısı.
    - **M5:** `ModularKitchenRules.addBarStool` + dar tezgâh `coerceIn` koruması, `Farm3DPropModels` + `Farm3DRenderer` `CounterJoinInfo` L/U köşe birleşimi ve dinamik `STOVE` yuva yemek balonu, `ModularKitchenCustomizeControls` (tezgâha cihaz ekleme/taşıma/silme ve bar tabure ekleme/stili/konumu/min-2 + dolu kontrolü), `CustomizeSectionTabs` (`Cihazlar` / `Tabureler` / `Malzeme`), `bar_sit` / `sitAtKitchenBar` / `occupiedBarStoolIdsFor` ve `GardenScreen` kısaltma engelleyicisi (`validateCounterResize`, `syncBarStoolsForWidth`).
    - **Ek:** Merdivenlere (`u_turn_stairs`, `straight_stairs`, `climb_ladder`) tıklandığında onay penceresi açmadan doğrudan 1. ↔ 2. kat geçişi sağlandı. `HydrogenM3M4M5AndStairsTest` (7/7 test).

