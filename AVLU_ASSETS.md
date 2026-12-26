# Avlu — Varlık, Lisans ve Entegrasyon Kaydı

**Başlangıç:** 26 Aralık 2026  
**Referanslar:** [Görsel gelişim rehberi](AVLU_GORSEL_GELISTIRME_README.md) · [İlerleme ve devir kaydı](AVLU_PROGRESS.md)

Bu dosya AI Studio, Antigravity ve GPT/Codex'in aynı varlıkları yanlışlıkla yeniden indirmesini veya farklı lisans/formatlarla tekrar eklemesini önlemek için ortak envanterdir. Proje içindeki gerçek dosyalar, güncel katalog ve lisans metinleri esas alınır. İlk kayıt planlama niteliğindedir; varlıkların indirilmiş veya entegre edilmiş olduğunu göstermez.

## 1. Seçim ölçütleri

- Görsel öncelik hand-painted; uyum ve verimlilik gerektiğinde soft stylized veya yarı gerçekçi varlık kullanılabilir.
- Doğal sıcak Anadolu/Akdeniz ve masalsı öğeler, orta detay, mobil performans.
- Ücretsiz, ticari kullanıma ve oyun içinde dağıtıma izin veren lisans; CC0 tercih edilir. Gerekiyorsa atıf yapılabilir.
- Paket sayısından çok gerçek ihtiyacın karşılanması önemli. Aynı malzeme/modelin gereksiz varyantları eklenmemeli.
- Parametrik boyutlandırma, etkileşim noktaları, bitki/mevsim, ses ve mevcut nesne davranışları dikkate alınmalı.
- Hazır paket adları bir satın alma veya kullanma talimatı değildir; daha iyi adaylar araştırılabilir.

## 2. Paket adayları

| ID | Tür | Aday / kaynak | Lisans veya kapsam notu | Durum |
|---|---|---|---|---|
| TEX-01 | Texture Pack | [StylizedTextures](https://stylizedtextures.com/browse) | [Koşullar](https://stylizedtextures.com/terms): ücretsiz dokular aksi belirtilmedikçe CC0; Patreon kaynak dosyaları ayrı koşullarda olabilir. Her seçilen varlığı doğrula. | Aday |
| ENV-01 | Çevresel 3D modeller | Henüz seçilmedi | Ağaç/bitki/kaya/hayvan; ücretsiz ticari kullanım, görsel ve teknik uyum. | Araştırılacak |
| CHAR-01 | Character Pack | [Quaternius Universal Base Characters](https://quaternius.com/packs/universalbasecharacters.html) | CC0 olarak sunulan aday; ücretsiz sürüm kapsamını, rig, yüz/vücut değişimi ve kıyafet olanaklarını doğrula. | Aday |
| ANIM-01 | Animation Pack | [Quaternius Universal Animation Library](https://quaternius.com/packs/universalanimationlibrary.html) | Ücretsiz sürüm, lisans ve seçilen rig ile gerçek uyumu kontrol et. | Aday |
| PROP-01 | Mobilya / dekor | Henüz seçilmedi | Dinamik boyutlandırmaya uygun mevcut, modüler veya hazır modeller. | Araştırılacak |
| UI-01 | UI / GUI Pack | Henüz seçilmedi | Krem/yeşil cottagecore, hafif şeffaf; mevcut menü biçimine uyarlanabilir. | Araştırılacak |
| ICON-01 | Icon Pack | Henüz seçilmedi | Renkli çizim; GUI ve kataloglarla uyum. | Araştırılacak |

## 3. İlk doku ihtiyaçları

Bu tablo ihtiyaç gruplarını gösterir. Her grubun kesin varlık adları seçim sırasında kaydedilecek. Mevcut yeterli bir doku varsa yeni dosya gerekmeyebilir.

| Malzeme ailesi | Kullanım örnekleri | Öncelik |
|---|---|---|
| Çim ve toprak | Bahçe, yollar, kazılmış tarla | Yüksek |
| Ahşap | Mobilya, çit, kapı, pencere, döşeme, yapı | Yüksek |
| Taş | Taş yol, duvar, kuyu, dış mekân | Yüksek |
| Sıva ve boya | Anadolu/Akdeniz ev duvarları, iç mekân | Yüksek |
| Tuğla ve kiremit | Duvar, çatı | Yüksek |
| Kumaş ve halı | Koltuk, yatak, perde, kilim, yorgan | Yüksek |
| Seramik ve terracotta | Saksı, banyo, mutfak, zemin | Orta |
| Metal | Alet, tutacak, aydınlatma, dekor | Orta |
| Plastik | Uygun mobilya/kaplama ve eşya | Orta |
| Cam ve ayna | Pencere, ayna, cam nesne | İhtiyaca bağlı; shader ile de sağlanabilir |
| Özel yüzeyler | Hasır, deri, mermer vb. | İhtiyaca bağlı |

Bir malzeme ailesi için dikişsiz nötr doku + uygun renk çeşitlendirme kullanılabilir; özgün çok renkli desen veya ağaç damarı gerekiyorsa farklı doku gerekebilir. Normal, roughness, AO, metallic, height gibi PBR haritaları yalnızca renderer ve görsel hedef gerçekten gerektiriyorsa paketlenmeli.

## 4. Gerçek varlık envanteri

G1 dalında yalnızca özgün, debug-only teknik örnek eklendi; henüz seçilmiş üçüncü taraf üretim dokusu entegre edilmedi. Mevcut proje varlıklarını bu durumla karıştırmayın. Envanter doldurulurken her bağımsız varlığa veya ortak lisanslı ve birlikte kullanılan sete kısa bir kimlik verilebilir.

| Kimlik | Varlık / paket | Projedeki dosya yolu | Lisans / kaynak | Ölçü / format | Kullanım | Durum |
|---|---|---|---|---|---|---|
| G1-DEMO-WOOD | Özgün gri test deseni | app/src/debug/assets/avlu_textures/wood.png | Proje için üretilmiş teknik örnek; dış kaynak yok | 64 × 64 PNG, opak | Yalnızca debug, WOOD ID 3 | Entegre; gerçek cihaz testi bekliyor |

**Durumlar:** Aday · İndirildi · Lisans doğrulandı · Optimize edildi · Entegre · Test edildi · Kullanılmayacak.

Varlıkları indirdikten sonra gerekirse aşağıdaki ayrıntılardan ilgili olanları kaydet. Her şey için uzun kayıt zorunlu değil; lisans ve gerçek dosya konumu özellikle önemli.

- Tam varlık adı, üretici, kaynak URL, indirme tarihi, varsa sürüm.
- Lisans adı ve metninin adresi veya lisans dosyası; zorunlu atıf; ham varlığın GitHub'da yeniden dağıtım izni.
- Orijinal format/boyut ve optimize edilen format/boyut; doku haritaları, çözünürlük, yaklaşık poligon sayısı gerekli olduğunda.
- Proje içindeki gerçek yol, malzeme/model/animasyon katalog kimliği.
- Model için ölçek, pivot, yön, rig/iskelet, kemik veya morf uyumu, gerekiyorsa fiziksel bağlantı noktaları/LOD.
- Entegrasyon durumu; hangi G aşamasında ve hangi nesnelerde kullanıldığı.
- Görsel ve performans sorunları, test durumu, alternatif veya değiştirme gerekçesi.

## 5. Varlık hazırlama notları

- Önce az sayıda örnek varlıkla gerçek sahnede görsel uyum ve teknik maliyeti doğrula. Tüm paketi APK'ya katmak zorunlu değil.
- Orijinal kaynaklar ile optimize edilmiş oyun içi varlıkları ayırt etmek iyi olur. Kullanılmayan 4K/8K haritaları veya model kaynakları mobil APK'ya yanlışlıkla eklenmesin.
- Uygun çözünürlük, sıkıştırma, mipmap, tekrar ve GPU bellek tüketimi ihtiyaca göre belirlenir. 256–512 px yüzey dokuları başlangıç için değerlendirilebilir; kesin limit değildir.
- Mevcut parametrik modellerde desen esnemesi, ölçek değişimi, raycast/selection, çarpışma ve fiziksel bağlantılar kontrol edilmeli. Sabit biçimli nesnelerde dış model uygun olabilir.
- Model ve animasyon seçimi birlikte değerlendirilmeli. Karakterin yeni görünüm/ölçülerinde animasyon ve mobilya hizalaması ayrıca test edilmeli.
- Lisans koşulları belirsiz veya oyun/GitHub dağıtımına uymayan varlığı entegrasyona hazır kabul etme. Uygun alternatif öner ya da kullanıcı kararını iste.
- Mevcut, iyi çalışan ses efektleri ve diğer varlıklar korunmalı; bu dosya bütün eski varlıkları yeniden indirme talimatı değildir.

## 6. Güncelleme ve devir

Bir varlık değiştiğinde veya eklendiğinde gerçek envanter kaydını güncelle; varsa önemli teknik kararları AVLU_PROGRESS.md dosyasına kısa biçimde geçir. Bir ajan başka paketi tercih ederse önceki adayı silmek zorunda değil, karar ve gerekçesini yazabilir. Böylece farklı ortamlar arasında aynı araştırma ve dönüştürme işlerini tekrar yapmayız.

| Tarih | İşlem | Kaynak / varlık | Not |
|---|---|---|---|
| 26.12.2026 | Planlama | Paket adayları ve doku ihtiyaçları | Dosyalar henüz indirilmiş/entegre edilmiş olarak doğrulanmadı. |
