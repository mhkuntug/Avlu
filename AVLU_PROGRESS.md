# Avlu — Görsel Geliştirme İlerleme ve Devir Kaydı

**Başlangıç:** 26 Aralık 2026  
**Kapsam:** Görsel yenileme (G1–G13) ve ayrı mimari M1–M5 devir kaydı. Eski geliştirme paketlerini değiştirmez.  
**Tasarım referansı:** [AVLU_GORSEL_GELISTIRME_README.md](AVLU_GORSEL_GELISTIRME_README.md)  
**Varlık referansı:** [AVLU_ASSETS.md](AVLU_ASSETS.md)  
**Mimari referansı:** [AVLU_MIMARI_GELISTIRME_PLANI.md](AVLU_MIMARI_GELISTIRME_PLANI.md)

Bu dosya AI Studio, Antigravity, GPT/Codex ve diğer geliştiriciler arasında bağlamı korumak içindir. Bir teknik uygulama reçetesi değildir. Güncel proje kodu, Git geçmişi ve test sonuçları esas alınır. Tasarım rehberindeki kullanıcı kararları korunarak daha verimli uygulama yöntemleri seçilebilir.

## 1. Güncel durum

- **Son doğrulanan karar:** Kotlin/OpenGL motoru korunacak; Unity/Godot geçişi yapılmayacak.
- **Öncelikli sıradaki iş:**
  1. Kullanıcının kategorize edeceği / sağlayacağı temiz dokuları (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`, `wood_cathedral`, `wood_pine`, `plastic`) ve `unverified` lisans teyitlerini (17 aktif doku + `snow/`/`plastered_wall_04`/`Fabric036`) işlemek.
  2. Kullanıcının hazırladığı eksik 3D modeller ve mobilyalar (`cat`, `chicken`, el eşyaları, mobilya GLB'leri) geldiğinde katalog eşlemesiyle bağlamak (prosedürel model çizilmeyecek).
  3. G11/G12 (simge, ikon, menü, UI) aşamasına kullanıcı onay verdiğinde geçmek ve fiziksel cihaz/emülatörde **G4/G5–G7/G9/G10/G13** görsel/FPS doğrulamasını tamamlamak.
  4. Yeni paket hazırlık fazlarının **tamamı bitti** (§39, `docs/AVLU-YENI-PAKETLER-PLANI.md`): Faz 1 yiyecek/mutfak 433 GLB (§40–§41) + Faz 2+3+4 mobilya/iç mekân/yapılar/dekor-props 443 GLB (§42) → birleşik katalog **876 GLB** (`model_sources/prepared_packs_2026_12/`, `VERIFY_REPORT.txt` `ERRORS: 0`). **5 `unverified` paketin 280 modeli kullanıcı kararıyla (31.12.2026) oyun + APK'ya dahil edildi** (§43): lisans metni yine de bekliyor; `manifest.pendingLicenses`, `RAW_FILES.md`, `AVLU_ASSETS.md` ve katalog kayıtlarında `unverified` bayrağı korunuyor. Kalan 596 CC0 hazır modelin (gıda/mobilya/iç mekân/yapı/dekor) katalog entegrasyonu AI Studio'ya ait. **OpenCode main'e onaysız push/merge yapmaz (kullanıcı talimatı, 31.12.2026).**
- **G2 + Doğa Dokuları + Part 2 durumu (30.12.2026):** Görsel denetimde uyumsuz çıkan **5 doku** (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`) APK'dan kaldırılarak temiz prosedürel shader'larına döndürüldü (§34). Aktif set **22 dosya / `877.378 B`** (`8×4` = `2048×1024` / **8 MiB VRAM**; 5 CC0 doğa yüzeyi + **17 `unverified`** doku). `plaster` ve `fabric` için `texture_sources/` içindeki daha temiz adaylar (`plastered_wall_04`, `Fabric036`) lisans teyidi bekliyor.
- **G3 durumu (27.12.2026):** Sıfır dış bağımlılıkla saf Kotlin GLB 2.0 / glTF 2.0 yükleyici, arka plan ön-yükleme + CPU LRU (`96 MiB` + sabitlenmiş varlık koruması) + OpenGL ES 2.0 VBO/doku önbelleği (`AVLU_MODEL_UV_TEX` shader varyantı, `FarmPickMesh` dünya seçimi, EGL context/dispose yönetimi ve prosedürel fallback izolasyonu) entegre edildi (§10, §33).
- **G4 durumu (30.12.2026):**
  - **Part 1 (7 model, 754 KiB):** `maple_tree`, `birch_tree`, `dead_tree`, `flowering_bush`, `leafy_bush`, `wildflower_clump`, `grass_tuft`.
  - **Part 2a (26/26 MegaKit modeli — tamamlandı):** `Stylized_Nature_MegaKit` (CC0) paketindeki son 4 model (`common_tree_5`, `dead_tree_1`, `grass_common_tall`, `pebble_round_4`) de eklendi (§34).
  - **Part 2b (42 Ultimate_Crops modeli, 2.679.328 B = 2,56 MiB):** 8 tarla ekini × 4 büyüme aşaması (`corn`, `wheat`, `rice`, `tomato`, `pumpkin`, `lettuce`, `watermelon`, `bush_berries`) + 2 meyve ağacı × 5 durum (`apple`, `orange` `_1.._4`, `_harvested`) gerçek parsel ve ağaç yaşam döngüsüne bağlandı (toplam **76 kök GLB / 7.958.792 B**, genel toplam **146 GLB / 32.135.832 B**).
- **G5–G7 durumu (30.12.2026):** 70 CC0 GLB `app/src/main/assets/avlu_models/` altında entegre edildi (§29); retargeting/çift kütüphane/gömülü dokular (§30), G6 modüler kıyafet/saç/kaş/sakal/`Size` morph ve G7 çoklu soket/IK (§31), önbellek tahliyesi + tam aksiyon eşlemesi (§33), kıyafet örtme/yürüme temposu/hayvan boyu-yürüyüş/mutfak-balta soket düzeltmeleri (§35) ve fiziksel cihaz 14 aksiyon/etkileşim/kıyafet/yorgan/merdiven düzeltmesi (§36) tamamlandı. Eksik türler (`cat`, `chicken`) ve beklenen mobilya/el eşyası GLB'leri prosedürel çizilmedi; kullanıcı sağladığında eklenecek.
- **G11–G13 durumu (30.12.2026):** Önceki turda (§32) yapılan `AvluSurfaceTokens`, `AutoMirrored` simgeler ve G13 kalite/FPS/tanılama özellikleri korundu; kullanıcının talebi üzerine **yeni simge/ikon/menü/UI çalışması yapılmadı**.
- **Yeni paket envanteri (31.12.2026, OpenCode):** Kullanıcının indirdiği 12 yeni paket (~880 model: yiyecek/mutfak, mobilya/iç mekân — küvet/fırın/buzdolabı dahil, çiftlik yapıları, fantasy/ortaçağ props, dış dekor/kamp) açıldı, envanteri ve lisans taraması tamamlandı: **7 paket / 597 model CC0 1.0 doğrulandı**, **5 paket / 280 model `unverified`** (arşivlerde lisans yok). 4 fazlı hazırlık + oyun entegrasyon planı `docs/AVLU-YENI-PAKETLER-PLANI.md`'ye yazıldı; `model_sources/<paket>/` altına lisans metinleri/unverified README'leri, `tools/newpacks/` altına açma + envanter araçları eklendi; dal `codex/avlu-new-packs-prep` üzerinde hazırlandı; kullanıcı onayıyla (31.12.2026) `origin/main` (`6bee8d1`) ile birleştirildi (§39). **Faz 1 (yiyecek & mutfak) 31.12.2026'da hazırlanıp doğrulandı** (`prepared_packs_2026_12/`, önce 303 CC0 GLB §40, sonra `cooking_assets` +130 = **433 GLB**, §41); **Faz 2+3+4 (mobilya/iç mekân, çiftlik yapıları, dekor/props) aynı gün tamamlandı** (+443 GLB → birleşik katalog **876 GLB**, §42); oyun entegrasyonu henüz yapılmadı (AI Studio). Kullanıcı kararı (31.12.2026): 5 `unverified` paket kapsam dışı değil; **280 model oyun + APK'ya dahil edildi (§43)**, kayıtlar lisans metni sağlanana kadar `unverified` bayrağını korur (`RAW_FILES.md` + `manifest.pendingLicenses`). **İkinci parti 40 doku da aynı gün `texture_sources/` altına eklendi (toplam 76 dosya); hepsi `unverified`.**
- **En son derleme / test kanıtı:** **Yeni Paket Faz 1 — kapı/pencere açılış stilleri (§55, 01.01.2027, OpenCode):** `:app:assembleDebug` -> **BUILD SUCCESSFUL** (APK `app-debug.apk` = 67.005.639 bayt; 568 GLB envanteri değişmedi). Faz 1 saf mantığı düz JUnit ile doğrulandı: `:app:testDebugUnitTest --tests com.example.OpeningStyleCatalogLogicTest` -> **3/3 geçti** (`failures=0 errors=0 skipped=0`). Tam `:app:testDebugUnitTest` tüm Robolectric sınıflarında ortam kaynaklı `UnsatisfiedLinkError: no conscrypt_openjdk_jni-windows-x86_64` ile engellendi (kod ile ilgisi yok; §54'te 41 suite / 289 test / 0 hata). Kullanıcı onayıyla `main`'e merge (`80f8b1e`, `--no-ff`) + `origin/main` push edildi. Conscrypt test ortam düzeltmesi (§56, `robolectric.properties` → `conscryptMode=off`) sonrası **tam `:app:testDebugUnitTest` yeşil: 42 suite / 292 test / 0 failure / 0 error / 0 skipped**. Önceki §54 kanıtı (01.01.2027, `c99d14d`: `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` -> BUILD SUCCESSFUL, `SUITES=41 TESTS=289 FAIL=0 ERR=0 SKIP=0`, APK 568 GLB) tarihsel kayıt olarak §54'te korunur; §44–§53 AI Studio kanıtları geçerlidir.
- **Bilinen engeller:** 17 aktif dokunun lisansı doğrulanmadı (`unverified`); 8 doku slotu eksik/yenisi bekleniyor (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`, `wood_cathedral`, `wood_pine`, `plastic`); eksik 3D modeller ve mobilyalar kullanıcıdan bekleniyor; görsel/FPS doğrulaması ADB/emülatör erişimi olmadığı için fiziksel cihazda/streaming emülatörde kullanıcıya bırakıldı.

### Durum işaretleri

- **İncelenecek:** Güncel kodla karşılaştırılmadı.
- **Hazır:** Kapsam ve bağımlılıklar belirlendi.
- **Devam ediyor:** Aktif çalışma var.
- **Test bekliyor:** Uygulama var, belirtilen kontroller tamamlanmadı.
- **Engelli:** İlerlemek için bağımlılık, karar veya erişim gerekli.
- **Tamamlandı:** Aşama kapsamı ve gerekli testler doğrulandı; kanıt kayıtlı.
- **Ertelendi:** Gerekçesi ve devam koşulu kayıtlı.

## 2. Aşama tablosu

Tercih edilen ortamlar esnektir; kota, erişim, mevcut iş ve uzmanlığa göre herhangi bir geliştirici devralabilir.

| ID | Hedef | Önerilen ortam | Durum | Devralınacak iş / doğrulama |
|---|---|---|---|---|
| G1 | Doku, shader, ortak malzeme altyapısı | AI Studio / Antigravity | Test bekliyor (görsel) | Bağımsız denetim + bellek/shader/UV optimizasyonları uygulandı; CI/JVM/Robolectric geçti. Canlı emülatör ve gerçek cihaz görsel/FPS testi bekleniyor. |
| G2 | Texture Pack entegrasyonu | AI Studio / Antigravity | Devam ediyor (22/30 tile; uyumsuzlar ayrıldı, lisans/eksik bekliyor) | Uyumsuz 5 doku (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`) prosedürel fallback'e alındı (§34). Kalan: **17 aktif `unverified` dokunun lisans teyidi**, 8 slot (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`, `wood_cathedral`, `wood_pine`, `plastic`), `plaster`/`fabric` iyileştirme kararı ve emülatör görsel kontrolü. |
| G3 | GLTF/GLB yükleme ve önbellek | AI Studio / Antigravity | Test bekliyor (görsel) | GLB 2.0 / glTF 2.0 ayrıştırıcı, **96 MiB CPU LRU + sabitlenmiş (pinned) varlık koruması** + GPU VBO/doku önbelleği (`skinnedList` trim korumalı), `AVLU_MODEL_UV_TEX` shader (`uAlphaCutoff` + `depthMask`), `FarmPickMesh` seçimi, EGL lifecycle/thread shutdown, hata/NaN/mirror sertleştirmesi ve birim testleri geçti (§10, §33). |
| G4 | Çevresel 3D Asset Pack | AI Studio / Antigravity | Test bekliyor (görsel) | **Part 1 (7 GLB)** + **Part 2a (`26/68` MegaKit GLB)** + **Part 2b (`42/102` Ultimate_Crops GLB)** entegre edildi (`avlu_models/` = **76 kök GLB, 7,96 MB**; toplam **146 GLB**; `prepared_g4/` içinde **102 GLB** kullanılmadan bekliyor). **253/253 birim testi geçti.** Streaming emülatör görsel kontrolü bekleniyor. |
| G5 | İskelet, skinning, animasyon, IK | Antigravity / GPT / AI Studio | Test bekliyor (görsel) | 70 GLB entegre (§29); retargeting, çift UAL1+UAL2 kütüphanesi, gömülü JPEG dokular ve `modelLitProgram` akışı düzeltildi (§30); doğrudan varlık tutma (cache tahliyesinde geri dönmeme) ve GPU trim koruması eklendi (§33). |
| G6 | Character Pack ve özelleştirme | Antigravity / AI Studio | Test bekliyor (görsel) | `Size` morph hedefi parser+skinning'e eklendi; 26 modüler kıyafet, 8 saç stili, kaş, sakal ve `Kıyafet Ölçüsü` kaydırıcısı DataStore ve `WardrobeHangerSheet` ile bağlandı (§31). Doğrudan parça/saç/aksesuar referansları ile önbellek kaynaklı titreme engellendi (§33). |
| G7 | Animation Pack ve fiziksel etkileşim | AI Studio / Antigravity | Test bekliyor (görsel) | Tüm gerçek oynanış eylemleri UAL1+UAL2 kliplerine + karakter uzayı kinematik overlay'lere (`push_wheelbarrow`, merdiven, `harvest_tree`, `chop_wood`, `wash`, `rake`, `sweep`, `dig`, `load_logs`, `woodshed_unload`, `flush_toilet`, `open_door`, `bath` soyunma, `cow_girl`/`cow_boy` pijama, `double_bed` yorgan örtmesi, 2. kattan merdivenle iniş) bağlandı (§33, §35, §36; **253/253 test**). `cat`/`chicken` prosedürel bırakıldı (GLB kullanıcıdan bekleniyor). |
| G8 | Mobilya ve dekor modellerinin iyileştirilmesi | AI Studio / Antigravity | Test bekliyor (görsel) | Katalog denetiminde meşe ağacı fallback'ine düşen `study_desk` ve `sleep_mat` için özel 3D modeller eklendi; eksik 9 `ModelCustomizationCatalog` kaydı (`study_desk`, `sleep_mat`, `blossom_bush`, `sprinkler`, `corner_feed_bowl`, `corner_water_bowl`, `tree_cherry`, `tree_lemon`, `tree_peach`) ve gölge ayarları tamamlandı (`G8CatalogAuditTest` 3/3; §20). |
| G9 | Işıklandırma ve gölgeler | AI Studio / Antigravity | Test bekliyor (görsel) | Altın saat/mevsimsel gökyüzü-güneş geçişleri, `fairy_lights` dâhil dış lamba seçici, çok harmonikli şömine titremesi, alacakaranlık/fırtına yumuşak dış lamba rampası ve **yumuşak kenarlı güneşe göre yönlü/uzayan gölgeler (`addProjectedShadow`)** eklendi (§15, §17, §18; 203/203 test geçti). Kalan: emülatör görsel kontrolü. |
| G10 | Mevsim, doğa hareketi, hava efektleri | AI Studio / Antigravity | Test bekliyor (görsel) | Yağmurda dış mekân ıslaklığı/su birikintisi (`uWetness`), fırtına/rüzgâr hızına bağlı 3D salınım, dinamik sis, ilkbahar/sonbahar yaprak-taçyaprağı parçacıkları ve **oyuncu yürürken alçak çimen/çiçek/çalı/ekinlerin dünya uzayında yana eğilmesi (`uPlayerBend`)** eklendi (§15, §17). Kalan: emülatör görsel kontrolü. |
| G11 | UI / GUI Pack | AI Studio | Test bekliyor (görsel) | Mevcut sevilen menü düzeni korunarak `AvluSurfaceTokens` yarı saydam cottagecore krem/adaçayı yüzey token'ları ve semantik palet renkleri (`SparkleGoldLight`, `WaterBlueLight`, `StatusOnlineLight`, `colorScheme.error`) uygulandı (§32). |
| G12 | Icon Pack | AI Studio / Antigravity | Test bekliyor (görsel) | Kullanımdan kaldırılan `DirectionsRun`, `MenuBook` ve `Undo` simgeleri `Icons.AutoMirrored.Rounded.*` sürümlerine taşındı, kullanılmayan import temizlendi (§32). |
| G13 | Grafik seçenekleri ve kapsamlı optimizasyon | Tüm ortamlar | Test bekliyor (cihaz) | `Farm3DQualityProfile` + `actorCullDistanceMeters` (uzak partner/hayvan kırpma; oyuncu ve binekli at hariç), DataStore FPS sınırı (`Otomatik`/`30`/`60 FPS`), doku-only GPU bellek muhasebesi ve `GraphicsQualityDialog` canlı tanılama kartı eklendi (§32; 249/249 test geçti). Gerçek cihaz FPS/bellek ölçümü bekleniyor. |

## 3. Ajanlar arası çalışma ve devir

**Kalıcı protokol (bütün ajanlar için bağlayıcı):** Kullanıcıya yapılan her rapordan önce bu dosyaya yeni bölüm ve güncellenmiş “Aktif devir notu” yazılır; varlık/lisans değişiyorsa `AVLU_ASSETS.md` ve ilgili klasör README'si aynı commit içinde güncellenir. Bu yazım tamamlanmadan push/merge başlatılmaz; sohbet raporu yazılı kaydın özeti olarak verilir. **Kullanıcı talimatı (31.12.2026): OpenCode, kullanıcı onayı olmadan `main` dalına push veya merge yapmaz** — iş ayrı dalda/çalışma ağacında hazırlanır, rapordan sonra merge/push kullanıcı onayıyla yapılır.

- Başlamadan önce GitHub'ın güncel kodunu, aktif dalını, bu dosyayı ve tasarım rehberini birlikte incele. Yerel/AI Studio'daki push edilmemiş değişiklikler olup olmadığını dikkate al.
- Çalışılan aşamayı ve varsa eşzamanlı işleri not et. İlgisiz değişiklikleri ezme; gerekirse ayrı dal ve PR kullan.
- Derleme, birim test, emülatör/cihaz ve manuel görsel doğrulama birbirinden ayrıdır. Çalıştırılmayan testleri geçmiş gösterme.
- Yeni varlık eklendiyse `AVLU_ASSETS.md` dosyasındaki gerçek varlık kaydını güncelle. Lisans/dağıtım kontrolünü unutma.
- **Kalıcı model ayrımı kuralı (01.01.2027, kullanıcı talimatı):** Çok ufak değişiklikler dışındaki her görevde derin 3D/render/skinning/fizik/durum makinesi işleri **Helium**'a, katalog eşleme/varsayılan model geri getirme/etiket/ikon/preset/küçük UI cilası işleri **Hydrogen**'e ayrılır. Bir model kendi paketini doğrulayıp bu dosyayı güncelledikten sonra işlemi **duraklatır** ve kullanıcı modeli değiştirip devam ettirir.

## 4. Aktif devir notu

> **Ortak faz takip dosyası:** Faz planı + aşama raporları tek yerde — `docs/AVLU-FAZ-TAKIBI.md` (OpenCode/AI Studio/GPT ortak referansı; detay bu dosyada kalır).

| Alan | Son bilgi |
|---|---|
| Tarih ve çalışan ortam | 02.01.2027 / OpenCode (Yeni Paket Faz 5 — doküman/lisans doğrulaması/cihaz kabul listesi — §65; Faz 4 `main`'de, AI Studio §58–§62 ve önceki kayıtlar korunur) |
| Aşama ve alt görev | **Yeni Paket Faz 5 — dokümantasyon + lisans + cihaz doğrulama listesi (§65):** 280 bekleyen lisans modelinin `unverified` durumu doğrulandı ve `Phase5LicenseStatusTest` ile kilitlendi (5 paket dağılımı 130/23/52/43/32, `allowMaterialTint=false`, fallback açık); plan dokümanına §9 durum özeti (Faz 1–5) + §10 emülatör/cihaz görsel kabul listesi (10.1–10.4) eklendi; `AVLU_ASSETS.md` §16 + `AVLU_PROGRESS.md` §65 + takip dosyası güncellendi. Kod değişikliği yok — son entegrasyon fazı. |
| Dal / commit | Faz 4 `main`'de (`a572c8f` merge + `daa3661` doc-sync); Faz 5 **merge + push edildi** — `main` = `69880d0` (merge; kod `f33bae2` + doküman `6a52478`, dal `codex/avlu-phase5-docs-checklist`, taban `daa3661`). |
| Uygulanan işler | §65: yeni `Phase5LicenseStatusTest.kt` (2 düz JUnit); `docs/AVLU-YENI-PAKETLER-PLANI.md` (§9 durum özeti + §10 kabul listesi), `AVLU_ASSETS.md` (§16), `AVLU_PROGRESS.md` (§65 + §4 + §5), `docs/AVLU-FAZ-TAKIBI.md` (E5). |
| Kalan işler | (1) plan §10 cihaz görsel kabul listesi (10.1–10.4) emülatör/gerçek cihazda tiklenmeli — ADB/emülatör erişimi yok; (2) takip: GLB primitive bölme (Faz 2), çoklu oturma noktası (Faz 3), GLB malzeme-bölge tint (per-primitive); (3) 280 model + 76 doku lisans metinleri (gelene kadar `unverified`); (4) kalan 454 CC0 modelin (`food/` 236, `kitchen/` 67, `buildings/` 23, `props/` 128) katalog entegrasyonu (AI Studio). |
| Derleme ve birim testleri | **Derleme + tam suite yeşil (02.01.2027, OpenCode):** `:app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **53 suite / 345 test / 0 failure / 0 error / 0 skipped** (§64 baseline 52/343 + `Phase5LicenseStatusTest` 2 test). |
| Emülatör / gerçek cihaz kontrolü | Yapılmadı (ADB/emülatör erişimi yok). Plan §10 kabul listesi (kapı/pencere, cihaz kapakları, perde/lamba, mobilya oturma/yatma/özelleştirme, sandık/kutu/fıçı kapağı, FPS/bellek) cihazda/streaming emülatörde bekliyor. |
| Bilinen hata veya engel | Bilinen kod engeli yok. `firestore.indexes.json` deploy HTTP `403` (eski). 280 model + 76 doku lisans metni bekliyor (`unverified`). |
| Sonraki somut adım | Faz 5 `main`'de (`69880d0`); Yeni Paketler programı (H1–H4 + E0–E5) kod/doküman tarafında tamamlandı. Kalan işler: plan §10 cihaz kabul listesi, 280 model + 76 doku lisans metinleri, kalan 454 CC0 modelin katalog entegrasyonu. |

**Paralel M serisi (29.12.2026):** M1 ve M2 tamamlandı; M3, M4 ve M5 çekirdekleri Helium tarafından tamamlandı (§26). Ayrıntılar [AVLU_MIMARI_GELISTIRME_PLANI.md](AVLU_MIMARI_GELISTIRME_PLANI.md) içinde. Mevcut G serisi ve emülatör doğrulama işleri bağımsız olarak sürer.

**Paralel G5–G7 hazırlık (29.12.2026, OpenCode):** 6 CC0 paketten 70 optimize GLB üretildi ve `model_sources/prepared_g5_g7/` altında belgelendi (§28). Çalışma kullanıcı onayıyla `main`'e merge edildi; AI Studio entegrasyonu başlayabilir. Oyun kodu, kataloglar, renderer ve mevcut `avlu_models/` (30 dosya, G3 + G4) değişmedi.

## 5. Kısa değişiklik geçmişi

| Tarih | Aşama | Ortam | Özet | Commit / PR / kanıt |
|---|---|---|---|---|
| 26.12.2026 | Planlama | GPT | Görsel gelişim rehberi, ilerleme ve varlık takibi düzeni hazırlandı. | Yerel dokümantasyon |
| 26.12.2026 | G1 | GPT | Sabit `2048x1024` harici doku atlası prototipi, debug `wood.png` ve temel layout testi eklendi. | `codex/avlu-g1-texture-atlas` -> `main` |
| 27.12.2026 | G1 Denetim | AI Studio | Bağımsız denetimde shader boşta gürültü hesabı, 8 MiB bitmap israfı, GL-thread blokajı ve fp16 `mediump` UV hassasiyet riski giderildi; POT kompakt atlas + 32x1 LUT + arka plan decode + Robolectric testi eklendi. | `compile_applet` OK, `testDebugUnitTest` 146/146 geçti |
| 27.12.2026 | G2 (kısmi) | OpenCode | 50 kaynak PNG incelendi; 11/25 doku (`wood, grass, soil, stone, plaster, roof, brick, tile, flagstone, wicker_straw, bark`) nötr gri, dikişsiz 256×256 kayıpsız WebP olarak eklendi; G1 debug `wood.png` kaldırıldı; `Farm3DTextureAtlasTest` üretim setine göre güncellendi; `AVLU_ASSETS.md`, `AVLU_PROGRESS.md`, `docs/AVLU-G1-TEXTURES.md` ve `docs/AVLU-G2-TEXTURES.md` güncellendi. | `codex/avlu-g2-texture-pack` (`f63f7bf`) → `main` merge `4eeb2ba`; yerel `assembleDebug` + 146/146 test geçti (§8) |
| 27.12.2026 | G2 doğrulama + 2. Kat/Duvar/Bina/Ocak | AI Studio | G2 üretim WebP seti (`11/25`) ve debug `wood.png` temizliği konteynerde doğrulandı. Kat ekleme, 2. kat kesit/yürüme/etkileşim izolasyonu, pencere camı & özelleştirme yüksekliği, kapı seçimi, duvar ekle/seç/taşı/uzat/yükseklik/kenetlenme/birleştirme, `Bina` (Oda Seç / Bina Seç / kat duvar boyu), 2. kat merdiven yerleşimi, koltuk minderi/yatak tarafı oturma ve ocak hazır bildirimi eklendi. | `compile_applet` OK, `testDebugUnitTest` 156/156 geçti (§9) |
| 27.12.2026 | G3 | AI Studio | Sıfır ek bağımlılıkla GLB 2.0 / glTF 2.0 yükleyici, CPU LRU (16 MiB) + GPU VBO/doku önbelleği, `AVLU_MODEL_UV_TEX` shader, `FarmPickMesh` dünya seçimi, prosedürel fallback ve CC0 `anadolu_amphora.glb` örneği eklendi (`docs/AVLU-G3-GLTF.md`). | `compile_applet` OK, `testDebugUnitTest` 162/162 geçti (§10) |
| 27.12.2026 | G3 Denetim & G4/G5 Hazırlık | AI Studio | Thread sızıntısı (`shutdown`), `floorLevel` cache hash eksikliği, kare başı LRU/cacheHit kirliliği ve `activeModelIds` tahsisi, `uAlphaCutoff`/`depthMask` (G4 yaprak/cam), göreli yol/traversal/NaN/indeks/ayna-düğüm sertleştirmeleri, `symmetricFootprint`, `validate()` ve G5 `JOINTS_0`/`WEIGHTS_0`/çoklu-skin meta verisi eklendi. | `compile_applet` OK, `testDebugUnitTest` 166/166 geçti (§10.3) |
| 27.12.2026 | G4/G5/G8/G13 İleri Hazırlık | AI Studio | `ModelCategory` + `Farm3DQualityProfile` (`Farm3DRenderer` FPS/fastShader/sis/GPU bütçesi bağlantısı), `Farm3DFoliagePrep`, `Farm3DSkeleton` (birim testin yakaladığı `localMat` ezilme hatası düzeltildi) ve `Farm3DGltfManifest` ön-uçuş varlık denetçisi eklendi. | `compile_applet` OK, `testDebugUnitTest` 172/172 geçti (§10.4) |
| 28.12.2026 | G4 (doğa paketi) | OpenCode | Quaternius Ultimate Stylized Nature (CC0) kaynağından 7 optimize GLB (`maple_tree`, `birch_tree`, `dead_tree`, `flowering_bush`, `leafy_bush`, `wildflower_clump`, `grass_tuft`) eklendi; dekor katalogları, özelleştirme, çarpışma, fallback'ler, `Farm3DG4NaturePackTest` (8 test) ve `docs/AVLU-G4-NATURE.md` yazıldı. | Yerel `assembleDebug` + 180/180 test geçti (§11) |
| 28.12.2026 | G4 Denetim & Cilalama | AI Studio | Çift yüzlü `MASK` yaprak/çiçeklerde arka yüz normal çevirme (`!gl_FrontFacing`), kalite profiline bağlı hafif vertex rüzgâr salınımı (`uWindSway`/`uWindTime`), uzun ağaçlarda erken görünüm kesilme (base/mid/top + `maxDrawDistanceMeters`) düzeltmesi ve G4 blob gölge boyutlandırması (yer örtüsü gölgesiz) uygulandı. | `compile_applet` OK, `testDebugUnitTest` 180/180 geçti (§11.5) |
| 28.12.2026 | CC0 Doğa Dokuları + Düzenle Kategorisi | AI Studio | `Ultimate_Stylized_Nature` içindeki 5 opak yüzey (`rock`, `birch_bark`, `pine_bark`, `palm_bark`, `maple_bark`) 256×256 nötr gri dikişsiz WebP olarak eklendi (16/16 slot → 4×4, 4 MiB VRAM); LUT `32→64`; `Düzenle -> Ekle -> Doğa Dokuları` (10 yüzey + `Temizle`) ve ses yüzeyi eşlemeleri eklendi. | `compile_applet` OK, `testDebugUnitTest` 183/183 geçti |
| 29.12.2026 | G4 Part 2a (MegaKit Doğa/Kaya) | AI Studio | `Stylized_Nature_MegaKit` (CC0) paketinden seçili 22 GLB (`3,45 MiB`; 4 ağaç, 8 çalı/yer örtüsü, 5 kaya/çakıl, 3 kaya yolu, 2 mantar) katalog/özelleştirme/çarpışma/fallback/gölge/`48 MiB` önbellek ve `Doğa -> Kaya & Taş` alt kategorisine entegre edildi; `TesterGardenSeed` ve `Farm3DG4Part2NatureTest` (7/7) eklendi. | `compile_applet` OK, `testDebugUnitTest` 191/191 geçti |
| 29.12.2026 | G4 Part 2b (Ultimate Crops) | AI Studio | `Ultimate_Crops` (CC0) paketinden 42 büyüme/hasat GLB'si (`2,56 MiB`; 8 tarla ekini × 4 aşama + `apple`/`orange` ağacı × 5 durum) parsel ve ağaç döngüsüne bağlandı; 7 yeni tohum, `tree_orange`, 4 yeni tarif, kuraklık tint/eğilme, kaydırılabilir tohum seçici ve `Farm3DG4Part2CropsTest` (4/4) eklendi (eski kayıtlar/prosedürel fallback korundu). | `compile_applet` OK, `testDebugUnitTest` 195/195 geçti |
| 28.12.2026 | G9 / G10 (Atmosfer, Islaklık, Rüzgâr) | AI Studio | `Farm3DEnvironment.kt`, `uWetness` dış mekân ıslaklığı/su birikintisi, rüzgâr/fırtına hızına bağlı 3D salınım, altın saat ışık/sis geçişleri, `fairy_lights` dış lamba seçimi, sonbahar/ilkbahar yaprak-taçyaprağı parçacıkları ve `Farm3DEnvironmentTest` (4/4) eklendi (§15). | `compile_applet` OK, `testDebugUnitTest` 199/199 geçti |
| 28.12.2026 | G2 Part 2 (11 Tier 2/3 Dokusu) | AI Studio | `texture_sources/` içinden 11 eksik slot (`fabric`, `metal`, `painted_wood`, `ceramic`, `concrete`, `wallpaper`, `leather`, `velvet`, `marble`, `metal_matte`, `metal_polished`) 256×256 nötr gri dikişsiz kayıpsız WebP olarak eklendi (27 dosya, `8×4` = 8 MiB VRAM; `unverified` lisans korundu; §16). | `compile_applet` OK, `testDebugUnitTest` 199/199 geçti |
| 28.12.2026 | G9 / G10 Part 2 (Çimen Eğilmesi & Işık) | AI Studio | Dünya uzayında oyuncu yaklaşınca eğilen alçak bitki/ekinler (`uPlayerBend`), çok harmonikli `hearthFlicker`, alacakaranlık/fırtına yumuşak dış lamba rampası (`exteriorLampStrength` + `fairy_lights` parıltısı) ve 3 yeni birim testi eklendi (§17). | `compile_applet` OK, `testDebugUnitTest` 202/202 geçti |
| 28.12.2026 | G9 Part 3 (Yönlü Yumuşak Gölgeler) | AI Studio | Radyal yumuşatılmış (`alpha→0` kenar) ve güneş yönünün tersine kayıp gün batımında uzayan gölgeler (`addProjectedShadow`, ev/ahır içi ve 2. kat sabit) eklendi (§18). | `compile_applet` OK, `testDebugUnitTest` 203/203 geçti |
| 28.12.2026 | G5 Ön Hazırlık (Rig Parser & Skinning) | AI Studio | `Farm3DGltfRigParser` (`skins`/`inverseBindMatrices`/animasyon/rol eşleme), `Farm3DSkinning` (4-kemik LBS CPU skinning, SLERP crossfade `AnimationPlayer`, soketler) ve sentetik 2 kemikli GLB testi eklendi (§19). | `compile_applet` OK, `testDebugUnitTest` 207/207 geçti |
| 28.12.2026 | G8 Katalog Denetimi & Mobilya Modelleri | AI Studio | Meşe ağacına düşen `study_desk` ve `sleep_mat` için özel 3D modeller, 9 eksik `ModelCustomizationCatalog` kaydı, gölge ayarları ve `G8CatalogAuditTest` (3/3) eklendi (§20). | `compile_applet` OK, `testDebugUnitTest` 210/210 geçti |
| 29.12.2026 | Çok Katlı / Merdiven / Kapı / Bank Düzeltmeleri | AI Studio | Kapı kat izolasyonu, `u_turn_stairs` kat seçimi penceresi (2 kat sınırı notlu), merdivenlerin `Dekor` -> `İnşa -> Merdiven` taşınması, `climb_ladder` tam alt-hücre kesiti, katlar arası merdivenli yönlendirme (`PendingArrivalAction` + `targetFloor`) ve ahşap bankta `sofa_sit` sesinin kapatılması tamamlandı (§21). | `compile_applet` OK, `testDebugUnitTest` 212/212 geçti |
| 29.12.2026 | Sürüm Yükseltme (Play yayını sonrası) | AI Studio | `app/build.gradle.kts` içinde varsayılan `versionCode` `3 → 4`, `versionName` `"3.0" → "4.0"` yapıldı; paket adı, `namespace` ve imzalama ayarları değişmedi (§23). | `compile_applet` OK |
| 29.12.2026 | M1 Çekirdek (Dinamik Kat Yüksekliği) | AI Studio (Helium) | Tek kaynak `syncFloorHeights` / `storyHeight` / `floorBaseY` / `roofBaseYForRect`, tam boy vs yarım duvar ayrımı, açıklık doğrulaması (`fitOpeningsToWallHeight`), merdiven/çatı/kamera/raycast/ışık bağlantıları ve `M1DynamicFloorHeightTest` (5 test) tamamlandı (§24). Sıradaki: Hydrogen (M1 kenar kamera + M2). | `compile_applet` OK, `testDebugUnitTest` 217/217 geçti |
| 29.12.2026 | M1 Kenar Kamera + M2 Tamamı | AI Studio (Hydrogen) | `EdgeAutoPanMath` ve `edgeAutoPanRunnable` duvar/uç kenar kamera kaydırması + yarı saydam uç önizlemesi, karşı kenarı sabit tutan tek kenarlı `applyDragDelta` + duvar/açıklık kaydırması, sürükleme sırasında kamera sıçrama koruması ve modüler dolap/tablo/raf/perde/masa/bar geometrisi (`M1EdgeCameraAndM2SingleEdgeTest` 5 test) tamamlandı (§25). Sıradaki: Helium (M3/M4/M5 çekirdek). | `compile_applet` OK, `testDebugUnitTest` 223/223 geçti |
| 29.12.2026 | M3, M4 ve M5 Çekirdeği | AI Studio (Helium) | `FarmWallTopology` kapalı alan/iç-dış duvar sınıflaması ve önbellekli `wallTopologyFor`, `FarmRoofPolygon` + `addHipRoof` + veranda uzantı korumalı `reconcileRoofWithWalls`, `ModularKitchenModels` + `Farm3DKitchenGeometry` L/U birleşim/cihaz yığını/kısaltma engeli ve `STOOL_MIN_SPACING_M` boşluğunu koruyan Amerikan bar sandalyeleri (`M3M4M5ArchitectureCoreTest` 9/9) tamamlandı (§26). Sıradaki: Hydrogen (M3/M4/M5 UI ve etkileşimler). | `compile_applet` OK, `testDebugUnitTest` 232/232 geçti |
| 29.12.2026 | G5–G7 Model Hazırlığı | OpenCode | 6 CC0 1.0 paketten 70 optimize GLB (`model_sources/prepared_g5_g7/`: 2 gövde, 16 saç, 4 tam + 26 modüler kıyafet, 3 animasyon/manken, 19 hayvan) + `manifest.json` + `VERIFY_REPORT.txt` + `licenses/` + `docs/AVLU-G5-G7-MODELLER.md` + `tools/g5g7/` hattı; tüm modeller bütçe içinde, 280 in-place klip, Legacy 24 + `_RM` 2 kütüphane dışlandı (§28). Oyun kodu/kataloglar değiştirilmedi; kullanıcı onayıyla `main`'e merge edildi (`141d137`). | `run_g5_g7.ps1` uçtan uca `EXIT=0` (Blender + packer + manifest + verify + README); `verify_prepared.py` **`ERRORS: 0`**; Android testi çalıştırılmadı (kod değişmedi) |
| 30.12.2026 | G5–G7 Entegrasyon & Düzeltmeler | AI Studio | 70 GLB entegre (§29); retargeting, çift UAL1+UAL2 kütüphanesi, gömülü JPEG dokular ve `modelLitProgram` akışıyla büyük el/yeşil doku/geçiş sorunları çözüldü (§30); G6 `Size` morph/saç/kaş/sakal/26 modüler kıyafet ve G7 5 soket/IK tamamlandı (§31). | `compile_applet` OK, `testDebugUnitTest` 248/248 geçti |
| 30.12.2026 | G11–G13 (Tema, Simge, Kalite & Optimizasyon) | AI Studio | `AvluSurfaceTokens`, semantik ihtiyaç çubuğu renkleri, `AutoMirrored` simgeler, FPS sınırı (`Otomatik`/`30`/`60 FPS`), uzak aktör kırpma, doku-only GPU bellek muhasebesi ve canlı tanılama kartı eklendi (§32). | `compile_applet` OK, `testDebugUnitTest` 249/249 geçti |
| 30.12.2026 | G5–G7 Animasyon Tamamlama & Model Geri Dönüş Çözümü | AI Studio | `Farm3DGltfCache` `96 MiB` + `pinnedIds`, `Farm3DRenderer` GPU trim + ekin/dekor GLB tutma, `Farm3DSkinnedActorRenderer` doğrudan asset tutma, tüm 70+ oynanış eyleminin UAL1+UAL2 eşlemesi, `LayToIdle` `holdAtStart` yatar uyuma, yürüyüş/el eşyası düzeltmeleri ve 2 regresyon testi eklendi (§33). | `compile_applet` OK, `testDebugUnitTest` 251/251 geçti |
| 30.12.2026 | İndirilen Paket Tamamlama & Görsel Doku Denetimi | AI Studio | Kalan 4 `prepared_g4` GLB (`common_tree_5`, `dead_tree_1`, `grass_common_tall`, `pebble_round_4`) entegre edilerek indirilen tüm model paketleri %100 tamamlandı (**76 kök / 146 toplam GLB**). Uyumsuz 5 doku (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`) temiz prosedürel shader'larına döndürüldü (22 aktif `.webp`) ve `texture_sources/` görsel kategorileme denetimi `AVLU_ASSETS.md` §11'e yazıldı (§34). | `compile_applet` OK, `testDebugUnitTest` 251/251 geçti |
| 30.12.2026 | G5–G7 Fiziksel Cihaz Düzeltmeleri (İlk Grup) | AI Studio | Kıyafet örtme/üçgen kırpma ve `peasant` çıplak el koruması, yürüme hızının adım sesiyle senkronizasyonu, iskeletli yatak/uyku matı hizalaması, hayvan `appliedScale` çift ölçeklemesinin kaldırılması, at yürüyüş (`Walk`) / dörtnal (`Gallop`) ayrımı ve balta/bıçak/kepçe el soketi matris bağlantısı (§35). | `compile_applet` OK, `testDebugUnitTest` 252/252 geçti |
| 30.12.2026 | G5–G7 14 Aksiyon, Küvet/Pijama, Yorgan & 2. Kat Merdiven İnişi | AI Studio | El arabası dik tutuş, merdiven doğal yürüyüş, ağaç silkeleme/kontrollü balta, küvet soyunma, `cow_girl`/`cow_boy` pijama, iki elle yıkama, odun yükleme/boşaltma, kapı uzanma, tuvalet 180° sifon, ayrı çapa/süpürme/kazma, yorgan örtmesi ve 2. kattan merdiven tıklamasıyla iniş (§36). | `compile_applet` OK, `testDebugUnitTest` 253/253 geçti |
| 31.12.2026 | Çok Katlı (1–5), Mimari, Düzenleme & Etkileşim/Animasyon Paketi | AI Studio | 5 kat ekleme/silme (onaylı), üst kattan bahçeye tıklayıp merdivenle inme, pencereye kilitli perde & yetim temizliği, merdiven hedef katı & boy uyarlaması, X-çapraz duvar kenetlenme/yükseklik yayılımı, 3D çatı ok sürükleme, yazısız Undo/Redo, el arabası durağan tutuş, kova/kuyu döngüsü, yemek doğrama/karıştırma/kapak/tabak/buzdolabından servis, oturma hizası, at sevme/binme/eylem kilidi ve kar küreme (§38). | `compile_applet` OK, `testDebugUnitTest` 259/259 geçti |
| 31.12.2026 | Yeni Paket Envanteri & Entegrasyon Planı | OpenCode | 12 yeni paket (~880 model) açıldı/enventerlendi: 7 paket/597 model CC0 doğrulandı, 5 paket/280 model `unverified`; Kenney harici colormap bulgusu ve bütçe ölçümleriyle 4 fazlı hazırlık + AI Studio entegrasyon planı `docs/AVLU-YENI-PAKETLER-PLANI.md`'ye yazıldı; `model_sources/`'a 12 paket klasörü (lisanslar + unverified README'leri) ve `tools/newpacks/` açma/inceleme araçları eklendi (§39). GLB hazırlığı ve oyun entegrasyonu yapılmadı; dal `codex/avlu-new-packs-prep`, kullanıcı onayıyla `main` ile birleştirildi. | `extract_packs.ps1` + `inspect_glb_packs.py` koşuldu (envanter JSON üretildi); Android testi yok (oyun kodu değişmedi) |
| 31.12.2026 | Yeni Paketler Faz 1 Hazırlığı (Yiyecek & Mutfak) | OpenCode | `model_sources/prepared_packs_2026_12/`: `ultimate_food` 103 + `kenney_food_kit` 200 = **303 GLB / 6.349.044 B** (`food/` 236, `kitchen/` 67) + `manifest.json` + `VERIFY_REPORT.txt` + `README.md` + `licenses/` (2 CC0 metni). 26 çakışan ad `uf_`/`kf_` ön ekiyle ayrıştırıldı; UF ×0.1 ölçek, Kenney colormap her modele 512² JPEG q85 gömülü; 303/303 bütçe içinde (§40). Hat: `tools/newpacks/` (`blender_export_static.py`, `prepare_packs.py`, `verify_packs.py`, `resize_textures.ps1`, `run_packs.ps1`). Oyun kodu/kataloglar değiştirilmedi; dal `codex/avlu-newpacks-faz1`, kullanıcı onayıyla `main`'e merge + push. | `run_packs.ps1 -Phase faz1 -SkipExport` → `AVLU_NP_DONE models=303`; `verify_packs.py` **303/303 doğrulandı, `ERRORS: 0`** (yapısal + 303 kaynak çapraz kontrolü); Android testi yok (kod değişmedi) |
| 31.12.2026 | Faz 1'e `cooking_assets` Eklendi (Lisansı Bekleyenler Listesi) | OpenCode | Kullanıcı kararı (5 `unverified` paket kapsam dışı değil, lisans metni bekleyenler listede) üzerine `cooking_assets` 130 GLB Faz 1'e eklendi: `prepared_packs_2026_12/` **433 GLB / 10.941.808 B** (`food/` 236, `kitchen/` 197), `cook_ramp` 256×1 PNG, ×0.05 ölçek, 37 ad çakışması (26 legacy + 11 yeni `ca_`), 2 decimation (`mesh_strainer` 23.786→11.800, `strainer` 12.512→11.799), `pendingLicenses` + README listesi, `licenses/` 2 CC0 (§41). Yeni `tools/newpacks/blender_decimate.py`; `prepare_packs.py` / `verify_packs.py` / `run_packs.ps1` güncellendi. Dal `codex/avlu-newpacks-faz1-ca`, `main`'e merge + push. | `run_packs.ps1 -Phase faz1` → `AVLU_DECIMATE_DONE files=2 before=36298 after=23599`; `AVLU_NP_DONE models=433 bytes=10941808 tris=199977 collisions=37 decimated=2 excluded=0`; `verify_packs.py` **433/433 doğrulandı, `ERRORS: 0`** (yapısal + 433 kaynak çapraz kontrolü; Android testi yok, kod değişmedi) |
| 31.12.2026 | Faz 2+3+4 Hazırlığı (9 paket) + Doku İkinci Parti | OpenCode | Kalan 9 paket `run_packs.ps1 -Phase faz2` ile hazırlandı: **+443 GLB / 26.082.716 B** (`furniture/` 43, `bathroom/` 11, `interior/` 111, `buildings/` 23, `decor/` 52, `props/` 203) → birleşik katalog **876 GLB / 37.024.524 B**; faz1 id'leri değişmedi, 32 çakışma `uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp` önekleriyle ayrıldı; fantasy 5 trim dokusu 512² JPEG + `COLOR_0` korundu; `Drawer_4` `excluded`; 5 lisanssız paketin ham dosya listesi `RAW_FILES.md`'de; `licenses/` 7 CC0 (§42). Doku: 40 JPEG `texture_sources/`'a eklendi (76 dosya, hepsi `unverified`). Araçlar faz2 güncellendi; `.gitignore` `__pycache__`. Dal `codex/avlu-newpacks-faz2`, `main`'e merge `5d4b53d` + push. | `AVLU_NP_DONE models=876 (faz1=433 faz2=443) bytes=37024524 tris=636505 collisions2=32 excluded=1`; `verify_packs.py` **876/876 doğrulandı, `ERRORS: 0`** (876 kaynak çapraz kontrolü; Android testi yok, kod değişmedi) |
| 01.01.2027 | Yeni Paket Faz 1 (kapı/pencere stilleri) | OpenCode | 21 CC0 kapı/pencere modeli inşa modu duvar açıklığı **stili** olarak entegre edildi: `OpeningStyleCatalog` + `ModelCustomSpec` `os=` token + inşa/özelleştirme UI + renderer menteşeli GLB çizimi (çift kapı primitive bölme, parametrik fallback); varsayılan `""` stili korundu (§55). | `codex/avlu-pending-packs-integration` `8b25480` → `main` `--no-ff` `80f8b1e` + push; `OpeningStyleCatalogLogicTest` 3/3 |
| 01.01.2027 | Conscrypt test düzeltmesi | OpenCode | `robolectric.properties` → `conscryptMode=off`: Robolectric testleri Conscrypt 2.5.2 Windows DLL'i (JVM `0xC0000409` crash) yüklemeden çalışır; uygulama kodu Conscrypt kullanmıyor (§56). | `codex/avlu-conscrypt-test-fix` `f3fd5d5` → `main` `--no-ff` `6a51c85` + push; **42 suite / 292 test / 0 hata** |
| 02.01.2027 | Yeni Paket Faz 2 (açılabilir cihazlar) | OpenCode | Öğe bazlı `ChatRoom.openPropIds` + 35 `OpenPropCatalog` spec'i (buzdolabı/dolap/fırın/mikrodalga/soğutucu kutusu/çekmece/perde/lamba); runtime kapak bindirme görselleri + GLB perde rod/drape per-frame bunch çizimi + `prop_toggle`/`curtain_toggle` etkileşim akışı; `retro_fridge` eski global `fridgeOpen` akışında korundu (§57). | `codex/avlu-phase2-openable-appliances` `978028c` + `e592fdd` → `main` `--no-ff` `8d3e510` + push; **43 suite / 299 test / 0 hata** |
| 02.01.2027 | §58 Helium Paketi (Duvar, Çit/Kapı, Koyun Kaçışı, Devrik Ağaç) | AI Studio (Helium) | Çakışan duvar silinme bug'ı (`mergeCollinearWalls` + `hw_*` koruması + `editableWallList`), L/T/+ kenetlenen çitler ve açılır `fence_gate` (3D kanat/çarpışma/tıklama), sağ alt koyun otlağı (`pen_sheep_*` + 2 koyun) + kaçış/ekin yeme AI + ısırık izli ekinler (`bitten`, `"Yenmiş <ekin>"`), devrik ağaç yeniden-devrilme bug'ı + dikey `chop_fallen_tree` animasyonu + türe özel sabit kök kütüğü/odun yığını tamamlandı (§58). Sıradaki: Hydrogen (§59 UI/etiket/balon cilası). | `compile_applet` OK, `testDebugUnitTest` **310/310** geçti |
| 02.01.2027 | §59 Hydrogen Cilası (Çit Kapısı UI, Yenmiş Ekin Akışı & Testler) | AI Studio (Hydrogen) | `BuildToolsOverlayBar` çit kapısı ipucu, `StructureEditTransformBar` açık/kapalı durum başlığı + aç/kapa düğmesi (`fence_gate_toggle_btn`) + `MeetingRoom` bariyer ikonu, `handlePlotTap` içinde yenmiş ekine el/sulama/gübreleme korumaları, `PlotInspectorDialog` `"Kazmayla Temizle"` düğmesi, `till`/`tillPlot` yenmiş ekin mesajı ve `HydrogenSection59Test` (4 UI/VM testi) tamamlandı (§59). | `compile_applet` OK, `testDebugUnitTest` **314/314** geçti |
| 02.01.2027 | §60–§61 Helium Çatı Paketi (Birleşik Çatı, Canlı Önizleme, Mıknatıs, 3 Seviye Detay, Kalkan Hiza) | AI Studio (Helium) | Minimal dikdörtgen ayrıştırma, `addCompoundHipRoof` birleşik kırma çatı, çatı oku kamera kilidi (§60); canlı 3D sürükleme önizlemesi, `0.45m` mıknatıslı hizalama + zümrüt çizgi + tek parçaya birleşme, `CustomRoofSpec.detailLevel` + 3 seviyeli kontur basitleştirme, kayık duvar köşe kurtarma (`FarmWallTopology`) ve duvara hizalı `addGabledRoof` kalkan duvarları (`HeliumSection60RoofTest` + `HeliumSection61RoofPolishTest`) tamamlandı. | `compile_applet` OK, `testDebugUnitTest` **324/324** geçti |
| 02.01.2027 | §62 Hydrogen Çatı Detay Seçicisi UI & Testler | AI Studio (Hydrogen) | `BuildToolsOverlayBar` (ekleme modunda hızlı ayar + dinamik ipucu) ve `StructureEditTransformBar` (mevcut otomatik-konturlu çatıda anlık değiştirme) içine `1 · Kaba`, `2 · Dengeli`, `3 · Detaylı` çipleri, `GardenScreen` durum/güncelleme bağlantısı (`addCustomRoofAt`, `updateCustomRoofDetailLevel`) ve `HydrogenSection62Test` (3 UI/VM testi) tamamlandı (§62). | `compile_applet` OK, `testDebugUnitTest` **327/327** (49 suite) geçti |
| 02.01.2027 | Yeni Paket Faz 3 (oturma/yatma + mobilya özelleştirme) | OpenCode | `SeatingFurnitureCatalog` (50 GLB-native kimlik: 15 SEAT + 14 CHAIR + 10 BED + 11 TABLE) + aile bazlı gerçek özelleştirme eksenleri (oturma/yatak W+D, masa W+H+D; aile dışı UNIFORM_ONLY, 280 pending lisans bayrağı değişmedi); GLB sandalye/kanepe/yataklar `sit_bench`/`sleep` akışlarına + balon "Otur"/"Uyu"/yorgan pill'lerine bağlandı; GLB yataklara runtime yorgan drape bindirmesi (`SeatingFurnitureOverlayModels`); `chair_sit` anchor'ı katalog derinliğiyle orantılı (§63). | `main` = `a8f9a3c` (merge + push edildi); **50 suite / 335 test / 0 hata** |
| 02.01.2027 | Yeni Paket Faz 4 (survival konteyner etkileşimi + kapsam envanteri + bütçe denetimi) | OpenCode | `chest`/`box`/`sk_barrel` LID akışına bağlandı (`cooler_box` deseni, spec-driven — ek renderer değişimi yok); kapsam envanteri kilidi: 139 CC0 + 279 pending kaydın her biri dinamik veya bilinçli statik dekor sınıfında (59 CC0 + 209 pending listesi `Phase4CoverageInventoryTest`'te); bütçe/culling denetim testleri (48 MiB CPU LRU HIGH kilidi, GPU≥CPU, manifest ≤12k tri/≤512 px) — culling/GLB paylaşımı/cache dengesi zaten yerindeydi, kalıcı kilit olarak testlendi (§64). | `codex/avlu-phase4-interactions-perf` `3b1ab74`; merge + push edildi (`main` = `a572c8f`); **52 suite / 343 test / 0 hata** |
| 02.01.2027 | Yeni Paket Faz 5 (doküman + lisans doğrulaması + cihaz kabul listesi) | OpenCode | 280 bekleyen lisans modeli `unverified` kilidi (`Phase5LicenseStatusTest`: 5 paket 130/23/52/43/32 = 280, 279 oyun kaydı + `coffee_table` alias, `allowMaterialTint=false`, fallback açık); plan dokümanı §9 durum özeti + §10 emülatör/cihaz görsel kabul listesi (10.1–10.4); `AVLU_ASSETS.md` §16; kod değişikliği yok (§65). | `codex/avlu-phase5-docs-checklist` `f33bae2`; merge + push edildi (`main` = `69880d0`); **53 suite / 345 test / 0 hata** |

## 6. Açık kararlar ve engeller

- **G2 Renk / Tint Stratejisi (karar — 27.12.2026):** Tintlenen yüzeylerde `MaterialFinishCatalog` renkleri, mevsim/kar/gece tonları ve mevcut vertex renkleri korunacak. Bu nedenle kaynak albedo dokuları BT.709 luminance ile nötr griye çevrilip ortalama %85–92 / ss 0,030–0,062 aralığına normalize edildi; vertex renkleri değiştirilmedi. Renkli albedo + nötr vertex alternatifi kullanılmadı; `roof`, `brick`, `grass` gibi yüzeyler de mevcut `vColor` değerleriyle tintlenmeye devam ediyor (ör. `ROOF_TERRA=0xB8593E`, wicker `0xDFBD68`).
- **G2 Lisans Doğrulaması (engel):** Kaynak 50 PNG'de lisans dosyası veya metadata yoktur; dosya adları StylizedTextures adlandırmasındadır. İndirme kaynağı/koşulu (ücretsiz katalog / Patreon vb.) kullanıcı tarafından teyit edilene kadar 11 varlık **"lisans doğrulanmadı"** sayılır; dış dağıtım öncesi teyit zorunludur.
- **Yeni paket lisansları (engel — 31.12.2026):** 5 yeni paket (`furniture` 23, `cooking_assets` 130, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32 model) arşivlerinde lisans metni yok → `unverified` (§39). **Faz 4 stil onayı alındı (31.12.2026):** ortaçağ/fantasy parçalar (`medieval_village`, `fantasy_props_megakit`) seçkiye dahil edilecek. 5 paketin lisans metinlerini kullanıcı bulup yükleyecek; kayıtlar `unverified` bayrağını korur. **Kullanıcı kararı (31.12.2026):** bu 5 paket **kapsam dışı değil**; hazırlığa dahil edilir, lisans metni bekleyenler listede gösterilir (`cooking_assets` §41'de Faz 1'e eklendi). **Güncelleme (§43/§54):** 280 modelin tamamı oyun + APK'ya dahil edildi; lisans metni sağlanana kadar `unverified` bayrağı korunur.
- **UV Tekrar Ölçeği:** Şu an tüm atlas tile'ları `1.0` dünya birimi (`fract(uv)`) başına 1 kez tekrar ediyor. G2'de 11 tile için 4×4 atlas kullanılıyor (4 MiB VRAM); ileride büyük zemin/duvar yüzeyleri için malzeme bazlı UV ölçeği (`0.5x..2.0x`) LUT'un boş `B` kanalından veya uniform'dan eklenebilir.
- Grafik kalite kademelerinin gerçek eşikleri cihaz ölçümleriyle G13'e kadar netleştirilecek.

## 7. G1 — Denetim Bulguları (27.12.2026)

1. **Shader ALU israfı (`Farm3DShaders.kt`):** Önceki sürümde `uMaterialAtlas` aktifken bile tüm `if/else if (mat == 1..31)` prosedürel `fbm`/`vnoise` zinciri her pikselde çalışıyor, ardından atlas örneği `baseColor` ve `bumpShade`'i eziyordu. Ayrıca atlas uygulandığında `TILE`, `CERAMIC`, `METAL*`, `VELVET` gibi malzemelerin `effGloss` ve Fresnel tepkileri kayboluyordu. **Çözüldü:** `uMaterialLut` erken kontrolü prosedürel zincirin önüne taşındı; dokulu malzemeler yalnızca hafif optik parlaklık/Fresnel bloğunu çalıştırıyor.
2. **GPU/CPU bellek israfı (`Farm3DTextureAtlas.kt`):** Yalnızca 1 (`wood.png`, `64x64`) doku varken bile Java/native tarafta `2048x1024 ARGB_8888` Bitmap (8 MiB CPU + 8 MiB GPU) ayrılıyordu. **Çözüldü:** Kompakt POT ızgara (`256x256` -> 256 KiB; %96.9 VRAM tasarrufu) + `32x1` LUT + tek `256 KiB` direct buffer ile `glTexSubImage2D`.
3. **GL thread blokajı ve çift decode (`Farm3DTextureAtlas.kt` + `Farm3DRenderer.kt`):** Asset akışı dosya başına iki kez açılıp GL thread'inde decode ediliyordu. **Çözüldü:** Tek `readBytes()` okuması + `image.hasAlpha()` kontrolü + `avlu-texture-preload` arka plan ön-çözümlemesi.
4. **`mediump` fp16 UV kayma riski (`Farm3DShaders.kt`):** Mobil Mali/Adreno GPU'larda `mediump` (10-bit mantissa) ile dünya koordinatı/atlas UV kırılması oluşabiliyordu. **Çözüldü:** `#ifdef GL_FRAGMENT_PRECISION_HIGH` altında `AVLU_HIGHP` yalnızca `vWorldPos`, `triUV`, `uv` ve `atlasUV` için aktif edildi.
5. **Debug `wood.png` analizi:** `64x64` saf gri PNG (min `209`, max `249`, ort. `229`, opak), T-B sarması çok temiz (`1.3`), L-R kenar farkı (`9.31`) hafif dikey test şeridi görünümü veriyor — debug test deseni olarak işlevsel, G2'de gerçek dikişsiz ahşap ile değiştirilecek. **G2'de kaldırıldı.**

## 8. G2 — Texture Pack entegrasyonu (27.12.2026)

**Dal:** `codex/avlu-g2-texture-pack` (`main @ a612ecf` üzerinden; 27.12.2026'da kullanıcı talebiyle `main`'e merge edildi — merge commit `4eeb2ba`, `origin/main`'e push edildi). Ayrıntılı teknik kayıt: [docs/AVLU-G2-TEXTURES.md](docs/AVLU-G2-TEXTURES.md), varlık envanteri: [AVLU_ASSETS.md](AVLU_ASSETS.md) §4.

### 8.1 Yapılanlar

- `C:\Users\MHKun\Downloads\texture_sources\` içindeki **50 orijinal PNG** (49 × 4096², 1 × 2048²) değiştirilmeden incelendi: tür, alpha, ortalama RGB/parlaklık/doygunluk, seam oranı, PNG metadata (lisans metni yok), 2×2 tile görsel inceleme.
- **11 doku** entegre edildi — 8/8 Tier 1 (`wood, grass, soil, stone, plaster, roof, brick, tile`), 2/8 Tier 2 (`flagstone, wicker_straw`), 1/9 Tier 3 (`bark`). Dosyalar `app/src/main/assets/avlu_textures/*.webp`: `256×256`, saf gri (`R=G=B`), tam opak, dikişsiz (`seamH=seamV=0`), **kayıpsız WebP (VP8L)**, ort. parlaklık %85–92, ss 0,030–0,062, toplam **517.756 B (505,6 KiB)**.
- **14 slot** (`fabric, painted_wood, metal, ceramic, concrete, wallpaper, wood_cathedral, wood_pine, leather, plastic, velvet, marble, metal_matte, metal_polished`) kaynakta bulunmadığı veya karakter olarak uyuşmadığı için **eklenmedi**; prosedürel shader fallback'i sürüyor. Gerekçeler `AVLU_ASSETS.md` §4.3'te.
- Dönüştürme hattı: 4096→256 wrap-safe 2×2 box indirme → BT.709 luminance → periyodik gradyan dikiş onarımı → hedef ortalama/ss'ye yumuşak normalizasyon → son dikiş/kenar eşitleme → Chrome headless canvas kayıpsız WebP (geri okumada maksimum hata 0). Görsel doğrulama: gri, kontrastı güçlendirilmiş dikiş ve temsili vertex renkleriyle tintlenmiş 2×2 önizlemeler.
- G1 debug `app/src/debug/assets/avlu_textures/wood.png` kaldırıldı (üretim `wood.webp` tarafından gölgeleniyordu).
- `app/src/test/java/com/example/Farm3DTextureAtlasTest.kt` güncellendi: `@GraphicsMode(NATIVE)` eklendi (Robolectric legacy bitmap shadow'u WebP'yi çözemiyor, boş `100×100` bitmap dönüyor; testin gerçek çözücüyü çalıştırması için zorunlu) ve 11 tile'ın yüklendiği, her tile'ın `256×256×4` bayt, opak ve nötr gri olduğu, iç `248×248` ort. parlaklığın `0.82..0.95` ve ss'in `0.02..0.08` aralığında kaldığı, `compactGridFor(11)` = `4×4` / `1024×1024` olduğu doğrulanıyor. Üretim kodu (shader, loader, atlas, tint kataloğu, oynanış, auth/Firebase) değiştirilmedi.
- **Atlas / APK etkisi:** `4×4` = `1024×1024` RGBA atlas = **4 MiB VRAM** (+ 32×1 LUT); APK varlık artışı **~0,51 MB** (WebP kayıpsız; 32-bit PNG karşılığı 732,6 KiB olurdu).

### 8.2 Doğrulama kanıtları (yalnızca gerçekten çalıştırılanlar)

| Tür | Ne çalıştırıldı | Sonuç |
|---|---|---|
| Veri / dönüşüm ölçümleri | 50 kaynak envanteri; 11 final çıktı için boyut, alpha, chroma, ortalama/ss, min–maks, seamH/seamV, WebP geri okuma hatası | 11/11: `256×256`, `alpha=255`, `chroma=0`, `seamH=seamV=0`, WebP `maxAbsErr=0` |
| Görsel (statik önizleme) | 50 kaynak + 11 final için 2×2 tile gri / yüksek kontrast / tintli önizleme incelemesi | Dikiş çizgisi/tekrar bozulması yok; tintli görünüm doğal |
| JVM / Robolectric birim testleri | Yerel (Windows 11, Temurin JDK 21.0.13 + geçici Android SDK 37.0/build-tools 36.0.0 + geçici fake `app/google-services.json` ve `debug.keystore`): `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` | **BUILD SUCCESSFUL — 146/146 test geçti** (19 suite, 0 hata, 0 atlanan). Atlas testleri: `Farm3DTextureAtlasTest` 1/1, `Farm3DTextureAtlasLayoutTest` 5/5. Robolectric native çözücü `wood.webp`'yi `256×256 ARGB_8888`, `hasAlpha=false`, `image/webp` olarak çözdü; örnek pikseller 256 px PNG referansıyla birebir aynı (`FFE2E2E2`, `FFE1E1E1`, …) |
| Android derleme (`assembleDebug`) | Yerel (aynı komut) | **Başarılı** — `app/build/outputs/apk/debug/app-debug.apk` (41,62 MB); `jar tf` ile `assets/avlu_textures/` altında 11 `.webp` paketlenmiş, `wood.png` yok |
| CI (GitHub Actions) | `main`'e push sonrası `Android CI` workflow'u tetiklenir (`assembleDebug` + `testDebugUnitTest`) | Bu oturumda yerel olarak çalıştırılmadı; sonuç GitHub Actions'tan kontrol edilmeli |
| Emülatör / gerçek cihaz | Yapılmadı (bu ortamda bağlı ADB cihazı/emülatör yok) | Görsel/FPS/bellek/EGL yeniden yükleme kontrolü kullanıcıya kaldı |

**Yerel test ortamı notu:** Android SDK sistemde kurulu değildi; doğrulama için `C:\Users\MHKun\AppData\Local\Temp\opencode\android-sdk` altına geçici cmdline-tools + `platforms;android-37.0` + `build-tools;36.0.0` + `platform-tools` kuruldu. `local.properties`, `app/google-services.json` ve `debug.keystore` yalnızca yerel doğrulama içindir, `.gitignore` kapsamındadır ve commit'e girmez. Kaynaklara/bağımlılık listesine dokunulmadı. Windows'a özgü iki yerel çalıştırma ayarı (proje değişikliği değil, CI Linux'ta gerekmez): (1) JVM'de Türkçe yerel ayar Conscrypt'in native kütüphane adını bozduğundan (`conscrypt_openjdk_jni-wındows-x86_64`) testler `JAVA_TOOL_OPTIONS="-Duser.language=en -Duser.country=US"` ile çalıştırıldı; (2) Robolectric Windows'ta varsayılan olarak legacy bitmap shadow kullandığından `Farm3DTextureAtlasTest`'e `@GraphicsMode(NATIVE)` eklendi (legacy shadow WebP'yi çözemiyor, boş `100×100` bitmap dönüyordu; native DLL'de libwebp desteği mevcut).

### 8.3 Açık işler / engeller

- **Lisans teyidi (kullanıcı):** 11 dokunun tamamı "lisans doğrulanmadı". Dosya adları StylizedTextures adlandırması (`Stylized_*_<map>.png`) ve sitenin ücretsiz dokuları CC0 olarak belgelenmiş olsa da indirme kaynağı/koşulu (ücretsiz katalog mu, Patreon/özel paket mi) teyit edilmedi. Teyit edilemezse 11 yüzey TEX-02 (Poly Haven / AmbientCG, CC0) ile değiştirilmeli.
- **Eksik 14 yüzey:** Tier 2/3 kumaş, metal, seramik, beton, duvar kağıdı, deri, plastik, kadife, mermer, boyalı ahşap, ahşap damar türleri, metal varyantları. Öneri: CC0 kaynaklardan aynı 256 px nötr gri hattıyla tamamlama (12–16 doku `1024×1024`, 17+ doku `2048×1024` atlas).
- **Cihaz doğrulaması:** 11 malzemenin oyunda görünümü, renk özelleştirme tintleri, gece/kar/mevsim, 14 eksik malzemede prosedürel fallback, EGL context yeniden yükleme, FPS/frame time ve bellek.
- **Dal:** `codex/avlu-g2-texture-pack` → `main`'e merge edildi (`4eeb2ba`) ve `origin/main`'e push edildi; CI doğrulaması GitHub Actions'ta yapılacak.

## 9. G2 Doğrulama + 2. Kat / Duvar Düzenleme / Bina / Ocak Paketi (27.12.2026)

### 9.1 G2 son doğrulama
- `app/src/main/assets/avlu_textures/` altındaki **11 kayıpsız WebP** doku doğrulandı, debug `wood.png` kaldırılmış durumda.
- `Farm3DTextureAtlas*` ve tüm test paketi konteynerde tekrar doğrulandı.
- **Kalan G2 işleri:** 14 Tier 2/3 doku (prosedürel fallback aktif), StylizedTextures lisans teyidi ve streaming emülatör/cihaz üzerinde görsel doğrulama.

### 9.2 Tamamlanan işlevsel düzeltmeler ve özellikler
- **Kat Ekleme:** Zemin sekmesine boş 2. kat döşemesi ekleyen **Kat Ekle** butonu eklendi.
- **2. Kat Kesit ve İzolasyon:** Bağımsız/iç 2. kat duvarlarının kamera dönüşünde her iki yönden görünür kalması sağlandı; yürüme sınırları 2. kat döşemesine sabitlendi ve 2. kattayken alt kat eşyaları/evcil hayvanlar/zeminle yanlış etkileşim engellendi.
- **Kapı Seçimi, Pencere Camları ve Özelleştirme:** Kesitli kapıların seçilebilmesi düzeltildi; 2. kat pencere camı hizası `wallBaseY(wall)` ile düzeltildi; özelleştirme kamerası ve yönlendirme okları eşyanın/duvarın gerçek kat yüksekliğine hizalandı.
- **Duvar Modu ve Düzenleme:** Duvar sekmesine **Ekle** anahtarı eklendi. Kapalıyken uzun basarak duvar seçme, taşıma, silme, yatay uç oklarıyla uzatma ve üzerinde üst kat yoksa dikey okla boy yükseltme aktif. Çizimde otomatik kenetlenme, köşe birleştirme direkleri, bağlı duvar yüksekliği devralma ve aynı çizgideki paralel duvarların otomatik tek duvara birleşmesi (açıklıklar korunarak) eklendi.
- **Üst Katta Eşya Sıçraması:** `inferWallMount` yalnızca eşyanın kendi katındaki duvarları arayacak şekilde sınırlandı; `hasUpperFloorAbove` ise duvarın oturduğu 2. kat döşeme kenarını tam dikdörtgen kesişimiyle algılıyor.
- **Bina Menüsü:** `Taşı/Sil` sekmesi **Bina** olarak yenilendi (**Oda Seç**, **Bina Seç**, **Kaldır**). Seçilen oda veya bina duvarları, çatısı ve içindeki eşyalarıyla bütün olarak taşınabiliyor/silinebiliyor; binada kat seçilip o katın duvar yüksekliği ayarlanabiliyor.
- **2. Kat Merdiven ve Oturma:** 2. kata merdiven koyma engeli kaldırıldı; koltuk ve çift kişilik yatakta tıklanan mindere/tarafa gidip oturma-yatma eklendi.
- **Ocak Bildirimi:** Ocakta birden fazla yemek pişerken herhangi biri bittiği anda **"Hazır! Servis Et"** kartı ve canlı geri sayımlar gösteriliyor.

### 9.3 Doğrulama kanıtı
- **Derleme:** `compile_applet` başarılı.
- **Birim testleri:** `./gradlew :app:testDebugUnitTest --no-daemon` -> **156/156 geçti** (20 suite, 0 hata, 0 atlanan; `WallAndFloor2RegressionTest` 10/10, `Farm3DTextureAtlas*` 6/6 dahil).
- **Canlı emülatör / ADB:** Bu ortamda erişim yok; görsel ve etkileşim testleri streaming emülatörde kullanıcı tarafından doğrulanmalı.

## 10. G3 — GLTF/GLB Yükleme ve Önbellek Altyapısı (27.12.2026)

Ayrıntılı teknik belge: [docs/AVLU-G3-GLTF.md](docs/AVLU-G3-GLTF.md), varlık kaydı: [AVLU_ASSETS.md](AVLU_ASSETS.md) §4.4.

### 10.1 Yapılanlar
- **Saf Kotlin glTF 2.0 / GLB 2.0 hattı (sıfır yeni Gradle bağımlılığı):** `Farm3DGltfModels.kt`, `Farm3DModelCatalog.kt`, `Farm3DGltfParser.kt`, `Farm3DGltfCache.kt`, `Farm3DGltfGpuStore.kt` oluşturuldu. TRS/matris sahne düğümleri düzleştiriliyor, eksik normaller otomatik üretiliyor, `BASE_COLOR` dokular `512 px` sınırı ile arka planda çözülüyor ve `BOTTOM_CENTER` / `CENTER` / `ORIGIN` pivot + metre cinsinden yükseklik normalizasyonu uygulanıyor.
- **Paylaşılan önbellek ve EGL yaşam döngüsü:** `16 MiB` CPU LRU önbelleği (`Farm3DGltfCache`) tekil arka plan thread'i ile yüklemeyi yinelenen isteklerden arındırıyor. `Farm3DGltfGpuStore` tek VBO/`GL_TEXTURE2` kümesini birden fazla nesne örneği arasında paylaşıyor, `onContextLost()` ve `Farm3DView` `onDispose` içinden `releaseGpuResources()` ile VRAM temizliği yapıyor.
- **Shader, seçim ve prosedürel güvence:** `Farm3DShaders.kt` içindeki `#ifdef AVLU_MODEL_UV_TEX` varyantı G1/G2 aydınlatma, sis, kar, nokta ışık ve `MaterialFinishCatalog` renk özelleştirmesi (`uModelTint`) ile birebir uyumlu. `Farm3DGltfGpuStore.buildWorldPickMesh` tam üçgen ışın seçimini koruyor; eksik/bozuk dosyalarda çökme yerine `GltfLoadStatus` tanılaması kaydedilip otomatik prosedürel fallback (`Farm3DPropModels`) çiziliyor.
- **CC0 ilk örnek varlık (`anadolu_amphora`):** `app/src/main/assets/avlu_models/anadolu_amphora.glb` (24.652 B, 880 üçgen, `64×64` PNG doku, CC0-1.0) eklendi; `GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`, `Farm3DMath.decorCollisionBox` ve test bahçesine (`test_anadolu_amphora`) entegre edildi.

### 10.2 Doğrulama kanıtı
- **Derleme:** `compile_applet` başarılı.
- **Birim / Robolectric testleri:** `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **166/166 geçti** (21 suite, 0 hata, 0 atlanan). `Farm3DGltfLoaderTest` (**10/10**): gerçek `.glb` + `64×64` PNG doku/normalizasyon doğrulaması, dünya uzayı `FarmPickMesh` seçimi, `.gltf` `data:` URI + TRS hiyerarşi/normal üretimi, `encodeGlb` + indeksli `COLOR_0`/PBR/rig meta veri gidiş-dönüşü, CPU LRU isabet/bellek sınırı tahliyesi, bozuk/eksik asset fallback izolasyonu, katalog doğrulama, `./` normalleştirme + traversal/NaN/indeks reddi, aynalı düğüm sarım düzeltmesi + çoklu skin `JOINTS_0`/`WEIGHTS_0` tespiti ve `invalidate`/`shutdown` yeniden kullanımı.
- **Canlı emülatör / ADB:** Konteyner ortamında erişim yok; görsel kalite, shader tint ve etkileşim streaming emülatörde kullanıcı tarafından doğrulanmalı.

### 10.3 Geçmişe yönelik hata denetimi ve G4/G5 hazırlıkları (27.12.2026)
- **Thread & GPU yaşam döngüsü düzeltmesi:** `Farm3DGltfCache` artık tembel (lazy) yeniden oluşturulabilen executor kullanıyor ve `releaseGpuResources()` sırasında `shutdown()` çağrılarak yüzey kapatıldığında OS thread sızıntısı önleniyor. `invalidate()`/`clear()` için nesil (generation) anahtarı eklendi; `releaseGpuResources()` ve `onSurfaceCreated()` tüm uniform handle'larını ve `initStage = 0` durumunu sıfırlıyor; `preparedAtlasFuture.get(2000ms)` ile açılışta olası ANR riski kapatıldı.
- **Kat/Önbellek ve kare-başı performans düzeltmeleri:** `propsDigest` içine eksik olan `decor.floorLevel` eklendi (kat değişiminde eski mesh/pick önbelleğini önler). Kare başı gereksiz LRU/`cacheHits` güncellemesi `loadedDigest(...)` ile kaldırıldı ve `activeModelIdsScratch` ile `onDrawFrame` içi `HashSet` tahsisi sıfırlandı.
- **glTF ayrıştırıcı sertleştirmeleri:** `resolveSafeRelativePath` (`./` normalleştirme, `..`/mutlak yol reddi), aralık dışı indeks reddi, `NaN`/`Infinity` köşe engeli, pozitif ölçek kontrolü, negatif determinantlı (aynalı) düğümlerde üçgen sarım yönü düzeltmesi ve çok satırlı Base64 (`getMimeDecoder`) yedeği eklendi.
- **G4/G5/G8 hazırlıkları:** `uAlphaCutoff` uniformu (`OPAQUE`=-1, `MASK`=`alphaCutoff`, `BLEND`=0.01 + `glDepthMask(false)` + `try/finally` GL durum kurtarma), `ExternalModelSpec.symmetricFootprint` + `Farm3DModelCatalog.isSymmetric`/`validate()`, `Farm3DGltfGpuStore.hasUploaded()`, `Farm3DGltfCache.diagnosticsSummary()` ve G5 için çoklu-skin (`skinCount`, `totalJointCount`) + `JOINTS_0`/`WEIGHTS_0` algılaması eklendi.

### 10.4 İleriye dönük hazırlık modülleri — G4 / G5 / G8 / G13 (27.12.2026)
- **G13 Merkezi Kalite Profili (`Farm3DQualityProfile.kt`):** `LOW`, `BALANCED`, `HIGH` ve `AUTO` (yazılım GL için otomatik `LOW` bütçesine düşer) kademeleri tek kaynakta toplandı ve `Farm3DRenderer.kt` içine bağlandı (aktif/boşta FPS hedefleri, `useFastShader`, `uFogStart`/`uFogEnd` ve `gltfGpuStore.trimUnused` GPU bütçesi).
- **G4/G10 Doğa ve Çimen Hazırlığı (`Farm3DFoliagePrep.kt`):** `Farm3DWorld.WallBox` engelleme kutularına ve yoğunluk çarpanına uyan deterministik seyrek foliage dağıtımı (`scatterSparseFoliage`) ile rüzgâr salınımı + karakter geçerken eğilme/yükseklik düşme matematiği (`computeGrassBendAndSway`) eklendi.
- **G5/G6/G7 İskelet ve IK Çekirdeği (`Farm3DSkeleton.kt`):** Android native stub bağımlılığı olmadan saf Kotlin en kısa yol `slerp`, klip örnekleme/döngüleme/crossfade, topolojik `world * inverseBind` matris paleti, boy/en ölçekli etkileşim soket çözümü (`resolveScaledSocket`) ve analitik 2 kemik IK (`solveTwoBoneIk`) eklendi. Birim test (`Farm3DNextStagePrepTest`) sırasında `computeSkinMatrices` içindeki ortak `localMat` ezilme hatası yakalanıp üst kemik önce çözülecek şekilde düzeltildi.
- **G3/G4/G8 Ön-Uçuş Varlık Denetçisi (`Farm3DGltfManifest.kt` + `ModelCategory`):** Kategori bazlı üçgen/doku/CPU bellek bütçeleri, `BOTTOM_CENTER` zemin pivot kontrolü, bozuk sınır/UV ve eksik `JOINTS_0`/`WEIGHTS_0` uyarıları ile eksik dosya listeleme (`findMissingAssets`) eklendi. Mevcut `anadolu_amphora.glb` denetimden sıfır uyarıyla geçti.
- **Doğrulama:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **172/172 geçti (22 suite, 0 hata, 0 atlanan; `Farm3DNextStagePrepTest` 6/6 dahil)**.

## 11. G4 — Çevresel 3D Asset Pack: Quaternius Ultimate Stylized Nature (28.12.2026)

Teknik ayrıntı ve doğrulama listesi: [docs/AVLU-G4-NATURE.md](docs/AVLU-G4-NATURE.md).

### 11.1 Kaynak ve paketleme
- **Kaynak:** `model_sources/Ultimate_Stylized_Nature/` (ham kaynak, APK dışı; `License.txt` → **CC0 1.0 Universal**; metinde "Ultimate Platformer Pack by @Quaternius" geçiyor). glTF dosyaları `glTF-20261228T115723Z-1-001/glTF/` altından seçildi.
- **Optimizasyon:** Normal map'ler (`normalTexture` / `Normal` attribute) ve kullanılmayan texture/image girdileri GLB'den çıkarıldı; dokular kategori bütçelerine küçültüldü (`TREE` ≤ 512 px, `FOLIAGE` ≤ 256 px); yaprak/çiçek/çalı materyalleri `BLEND` → `MASK` (`alphaCutoff = 0.5`, `doubleSided = true`), çim `OPAQUE`; normal map'ler ve 4K master'lar depoya eklenmedi.
- **Kaya yok:** Kaynak pakette `Rocks.jpg` var, kaya glTF'i yok — kaya modeli eklenmedi.

### 11.2 Eklenen modeller (7 GLB, toplam 771.628 B ≈ 754 KiB)
| Model ID | Kaynak | Boyut | Üçgen | Kategori / Pivot | Hedef yükseklik | İz (G×D) |
|---|---|---|---:|---|---|---|
| `maple_tree` | `MapleTree_1` | 237.644 B | 3.848 | `TREE` / `ORIGIN` | 3,80 m | 3,56 × 2,80 m |
| `birch_tree` | `BirchTree_1` | 253.900 B | 4.596 | `TREE` / `ORIGIN` | 3,80 m | 1,89 × 1,35 m |
| `dead_tree` | `DeadTree_5` | 61.884 B | 1.360 | `TREE` / `ORIGIN` | 2,30 m | 1,27 × 1,35 m |
| `flowering_bush` | `Bush_Flowers` | 98.156 B | 478 | `FOLIAGE` / `BOTTOM_CENTER` | 0,95 m | 1,36 × 1,39 m |
| `leafy_bush` | `Bush_Large` | 36.296 B | 276 | `FOLIAGE` / `BOTTOM_CENTER` | 1,05 m | 1,63 × 0,62 m |
| `wildflower_clump` | `Flower_1_Clump` | 73.564 B | 620 | `FOLIAGE` / `ORIGIN` | 0,55 m | 0,39 × 0,36 m |
| `grass_tuft` | `Grass_Large` | 10.184 B | 108 | `FOLIAGE` / `ORIGIN` | 0,45 m | 0,67 × 0,47 m |

### 11.3 Entegrasyon özeti
- **Katalog/özelleştirme:** 7 `ExternalModelSpec` (`allowMaterialTint = false`, `allowProceduralFallback = true`, `snowMask` 0,32–0,68) ve `ModelCustomizationCatalog.capabilityForDecor` (gerçek GLB ölçüleri, `centerYOffset = height/2`, `UNIFORM_ONLY`, ağaçlarda `WOOD`, bitkilerde `SURFACE`).
- **Dekor katalogları:** 7 `GardenAccessory` (`spriteCol = -1`, `spriteRow = -1`; `FarmSpriteManager` 2D dilimlemeyi atlar) ve 7 `IsometricPropDef` (`category = "garden"`, **`isTree = false`** — dikim/büyüme/hasat döngüsüne girmez).
- **Çarpışma:** gövde koruması `maple_tree`/`birch_tree` 0,34×0,34 m, `dead_tree` 0,30×0,30 m; `flowering_bush` 0,64×0,64 m; `leafy_bush` 0,80×0,34 m; `wildflower_clump`/`grass_tuft` `null` (geçilebilir yer örtüsü). `decorTopHeightEstimate`: ağaçlar 2,10 m / 1,30 m.
- **Fallback:** `Farm3DPropModels.buildDecorProp` GLB yüklenemezse yeni prosedürel karşılıkları çizer (`maple_tree`→meşe, `birch_tree`→limon, diğer 5 için yeni `buildDeadTreeFallback`, `buildFloweringBushFallback`, `buildLeafyBushFallback`, `buildWildflowerClumpFallback`, `buildGrassTuftFallback`).
- **Test bahçesi:** `TesterGardenSeed.createDecor` 7 örnek ekler (`test_maple_tree` 0,935/0,720; `test_birch_tree` 0,045/0,700; `test_dead_tree` 0,720/0,900; `test_flowering_bush` 0,335/0,545; `test_leafy_bush` 0,700/0,550; `test_wildflower_clump` 0,270/0,610; `test_grass_tuft` 0,440/0,600).

### 11.4 Doğrulama kanıtı
- **Yerel derleme + test (28.12.2026, OpenCode):** `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **180/180 test geçti** (23 suite, 0 hata, 0 atlanan); `app-debug.apk` 44.505.669 B.
- **`Farm3DG4NaturePackTest` (8/8):** katalog `validate()` + eksik asset kontrolü; tüm katalog `parseFromAssets` + `inspectPreparedAsset().isClean` + bütçe/pivot kontrolü; 7 modelin üçgen/doku/`MASK`/`normalTexture` yokluğu/alka doku içeriği/capability ölçüleri; katalog-capability-seed-zone bağlantıları; çarpışma kutuları + 90° dönüş; tüm mevsimlerde ve seçimli fallback geometrisi; tüm kataloğun CPU LRU'da `LOADED` olması ve doğa paketinin ≤ 8 MiB CPU kullanımı; seed konumlarının dünya içinde ve ev dışında olması.
- **Mevcut testler:** `Farm3DGltfLoaderTest` 10/10, `Farm3DNextStagePrepTest` 6/6, `Farm3DMathTest` 13/13 ve diğer tüm suite'ler geçti.
- **Canlı emülatör / ADB:** Yapılmadı (ortamda emülatör yok). Kullanıcı streaming emülatörde yaprak `MASK` kesimini, iki yüzlü yaprakları, ölçek/pivot ve seçim halkasını, gece/kar görünümünü ve 7 modelin performansını doğrulamalı (`docs/AVLU-G4-NATURE.md` §5).

### 11.5 AI Studio G4 entegrasyon denetimi ve düzeltmeler (28.12.2026)
- **Çift yüzlü yaprak/çiçek aydınlatması (`Farm3DShaders.kt`):** `GL_CULL_FACE` kapalı olduğundan `MASK`/`BLEND` yaprak ve çiçek kartlarının arka yüzleri ters normal yüzünden kararıyordu; `uAlphaCutoff >= 0.0 && !gl_FrontFacing` durumunda `n = -n;` uygulanarak yaprakların iki yönden de doğal gün ışığı alması sağlandı.
- **Rüzgâr salınımı (`Farm3DShaders.kt`, `Farm3DModelCatalog.kt`, `Farm3DGltfGpuStore.kt`, `Farm3DRenderer.kt`):** `AVLU_MODEL_UV_TEX` vertex shader'ına `uWindSway` ve çapraz aşama hassasiyet uyuşmazlığı riski taşımayan `uWindTime` (`animTime % 628.3185f`) eklendi. `maple_tree`/`birch_tree`/çalı/çiçek/çim modelleri kökü yere sabit (`aPos.y > 0.02`) hafifçe sallanır; `dead_tree` ve `anadolu_amphora` sabit kalır; `LOW` ve yazılım GL'de `qualityProfile.enableWindSway = false` ile otomatik kapanır.
- **Erken ağaç kaybolması & mesafe elemesi (`Farm3DRenderer.kt`):** Yalnızca `fy + 0.5f` noktasını kontrol ettiği için 3,8 m boyundaki ağaçların taçları ekran kenarında aniden kaybolabiliyordu; artık taban/orta/tepe noktaları kontrol ediliyor ve `qualityProfile.maxDrawDistanceMeters` uygulanıyor.
- **Doğal temas gölgeleri (`Farm3DRenderer.kt`):** `wildflower_clump` ve `grass_tuft` üzerindeki gereksiz koyu yuvarlak blob gölgeler kaldırıldı; `maple_tree` (1,55×1,35 m), `birch_tree` (1,05×0,95 m), `dead_tree` (0,72 m), `flowering_bush` (0,68 m) ve `leafy_bush` (0,80×0,36 m) için orantılı gölgeler tanımlandı.
- **Doğrulama:** `compile_applet` başarılı + `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **180/180 test geçti (23 suite, 0 hata, 0 atlanan)**. Canlı görsel/FPS doğrulaması hâlen streaming emülatörde yapılmalıdır.


---

## 12. G4 Part 2 — MegaKit + Ultimate Crops dönüşümünün tamamlanması ve teslimi (29.12.2026, Kiro)

**Bağlam:** OpenCode, G4 kaynaklarını dönüştürürken kullanım kotası dolduğu için işi yarıda bıraktı. Kalan iş tek orkestratör betiğiyle (`tools/g4/run_g4_part2.ps1`) tamamlandı; oyun kodu, renderer ve mekaniklere dokunulmadı.

- **Devralınan durum (denetlendi):** ekin FBX→GLB dönüşümü 102/102, MegaKit glTF→GLB paketleme 68/68, decimation işi 7/7, doku küçültme işi 14/14 tamamdı; doğrulama, normalizasyon, manifest, depoya taşıma, belge güncellemesi, dal ve push adımları kalmıştı.
- **Yapılan işler:** (1) prepared GLB'lere tek-node/tek-mesh normalizasyonu ve eksik `COLOR_0` beyaz vertex rengi tamamlaması (`tools/g4/normalize_prepared.py`); (2) tam bütçe/struct doğrulaması ve raporu (`verify_prepared.py` → `model_sources/prepared_g4/VERIFY_REPORT.txt`); (3) birleşik istatistik↔dosya çapraz kontrollü manifest (`tools/g4/build_manifest.py` → `model_sources/prepared_g4/manifest.json`); (4) ham kaynakların depoya alınması: `model_sources/Stylized_Nature_MegaKit/` (glTF alt kümesi + lisans/önizleme; OBJ/FBX kopyaları ve normal map'ler hariç) ve `model_sources/Ultimate_Crops/` (102 FBX + lisans/önizleme; Blend arşivi hariç); (5) prepared GLB'lerin `model_sources/prepared_g4/` altına taşınması; (6) tüm dönüşüm betiklerinin `tools/g4/` altına kaydedilmesi ve bu bölümün `AVLU_ASSETS.md` §7 güncellemesi.
- **Teslim ölçüleri:** 170 model, 20042364 bayt (102 Ultimate Crops + 68 Stylized Nature MegaKit), hepsi kategori bütçelerine uygun ve doğrulamadan geçti.
- **AI Studio'ya kalan entegrasyon işleri:** manifest'ten seçilecek modellerin `app/src/main/assets/avlu_models/` altına alınması; `Farm3DModelCatalog`, `GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`, çarpışma/etkileşim geometrisi, prosedürel fallback'ler ve tester tohumu kayıtları; yeni JVM testleri; MASK `alphaCutoff=0.2` (MegaKit kaynak değeri) ile part 1'deki 0.5 arasında tekilleştirme kararı; ekin büyüme/hasat aşamalarının dikilebilir ekin döngüsüne bağlanıp bağlanmayacağı.
- **Cihaz/emülatör görsel doğrulaması:** yapılmadı (bu ortamda emülatör yok); part 1 kontrol listesiyle birlikte kullanıcıya bırakıldı.
- **Dal / push:** `codex/avlu-g4-part2-megakit-crops` dalı üzerinden GitHub'a push edildi; main ile birleştirme yalnızca kullanıcı onayıyla yapılır.


---

## 13. G4 Part 2 birleşik devir notu — teslim + entegrasyon + main birleşmesi (29.12.2026, Kiro/AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortamlar | 29.12.2026 / Kiro (hazırlık + birleştirme) + AI Studio (Part 2a/2b entegrasyonu) |
| Aşama | G4 Part 2 tamamlandı: hazırlık teslimi, MegaKit doğa ve ekin/ağaç yaşam döngüsü entegrasyonu |
| Dal / commit | Hazırlık: `codex/avlu-g4-part2-megakit-crops` (`47793e1`). Entegrasyon: `codex/g4-part2-integration` üzerinden main'e birleştirildi (FF). |
| Uygulanan işler | (1) Kiro: 170 prepared GLB doğrulandı, manifest/rapor üretildi, ham kaynak sadeleştirmesi sonrası main'de paket korundu. (2) AI Studio: 22 MegaKit doğa modeli katalog/çarpışma/fallback/test bağı; 42 ekin/ürün-ağacı GLB'siyle ekim-aşama-hasat çözümleyicileri, eski kayıt uyumu, mutfak eşlemeleri, `Farm3DG4Part2NatureTest` + `Farm3DG4Part2CropsTest`. (3) Kiro: AI Studio ZIP'inde eksik 42 ekin GLB'si `prepared_g4`'ten `avlu_models/` altına tamamlandı (72/72) ve belge kayıtları birleştirildi. |
| Derleme ve testler | AI Studio yerel: `compile_applet` + 195/195 birim testi geçti. Kiro ortamında Gradle yok; birleşik main CI sonucu doğrulanmalı ve buraya işlenmelidir. |
| Emülatör / gerçek cihaz | Yapılmadı. Part 2a görsel liste + Part 2b ekim/hasat döngüsü ve eski bahçe uyumu kullanıcı testine bırakıldı. |
| Bilinen engel | AI Studio ZIP dışa aktarımı ekin GLB'lerini içermedi; bu akışta ZIP birincil kaynak sayılmamalı. |
| Sonraki somut adım | main CI sonucunu teyit; ardından cihaz kabulü ve gerekirse kalan MegaKit/Crops modellerinin ilerideki partilerde (kalan 98 prepared GLB) seçimi. |

---

## 14. Doku paketi part 2 devir notu (29.12.2026, Kiro)

| Alan | Son bilgi |
|---|---|
| Aşama | G2/G10 destek teslimi: ham doku kaynakları depoya alındı |
| Dal / commit | `codex/g4-textures-part2` üzerinden main'e hızlı ileri birleştirme |
| Uygulanan işler | `Avlu ham\doku` içindeki 36 baseColor doku aile klasörlerine ayrılarak `texture_sources/` altına taşındı; her dosya için yol/ölçü/SHA-256/önerilen kullanım içeren `manifest.json` ve Türkçe `README.md` üretildi; Tier 3 eksik slot adayları (velvet/marble/metal_matte/metal_polished) ve karar bekleyen gruplar belgelendi. |
| Kalan işler | AI Studio: seçim + G2 işleme kurallarıyla `avlu_textures/` üretimi, kareleme/küçültme, yeni slot kararları, lisans belgesi temini ve envanter durum güncellemesi; ardından ham yığın için sadeleştirme değerlendirmesi. |
| Doğrulama | Kaynak bütünlüğü SHA-256 ile manifestte kayıtlı; oyun kodu/asset değişmedi; derleme etkisi yok. |
| Bilinen engel | Lisans metni yok → APK entegrasyonu öncesi zorunlu teyit. |

---

## 15. G9 / G10 — Sıcak Atmosfer, Yağmur Islaklığı, Su Birikintisi, Hava Bağlı Rüzgâr ve Mevsimsel Yaprak/Taçyaprağı (28.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 28.12.2026 / AI Studio |
| Aşama | G9 (ışık/atmosfer) + G10 (mevsim, doğa hareketi, ıslaklık/su birikintisi, sis) — harici asset gerektirmeyen ilk uygulama paketi |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) `Farm3DEnvironment.kt`: yağmur ıslaklık hedefi (`rain`=0,65, `heavy_rain`=0,90, `storm`=1,0) ve asimetrik ıslanma/kuruma geçişi (`stepWetness`), hava/rüzgâr hızına bağlı 3D salınım çarpanı (`windSwayMultiplier`), yumuşak şafak/gün batımı altın saat + mevsimsel gökyüzü/güneş geçişi ve sis sıkılaştırma (`resolveAtmosphereColors`), `fairy_lights` dâhil dış lamba seçici (`pickExteriorLamp` / `lampEmitterHeight`); (2) `Farm3DShaders.kt`: `uWetness` uniformu (sıfır maliyetli kapalı durum; yalnızca dış mekân `vSnowMask > 0.01`, kar altında bastırılmış koyulaşma + ıslak parlaklık + `uFastShader < 0.5` ve `n.y > 0.90` düz zeminlerde yansımalı yağmur su birikintisi parıltısı); (3) `Farm3DParticles.kt`: yağışsız günlerde sonbaharda süzülen sıcak tonlu yapraklar ve ilkbaharda pembe/krem çiçek taçyaprakları; (4) `Farm3DRenderer.kt`: `uWetness`/`mUWetness` bağlantısı, context-lost/dispose temizliği, dinamik sis/gökyüzü/güneş, `weatherWindScale` (tüm 72 GLB ağaç/çalı/ekin üzerinde canlı rüzgâr) ve mevsim parametreli parçacık güncellemesi; (5) `Farm3DEnvironmentTest.kt` (4 JVM testi) eklendi. Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişikliği gerekmedi). |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **199/199 test geçti (27 suite, 0 hata, 0 atlanan)** (`Farm3DEnvironmentTest` 4/4 dahil). |
| Emülatör / gerçek cihaz | ADB/emülatör erişimi olmadığı için yapılmadı; streaming emülatörde yağmurda ıslak zemin/su birikintisi, gün batımı sıcaklığı, `fairy_lights` gece ışığı, fırtınada rüzgâr salınımı ve ilkbahar/sonbahar yaprak-taçyaprağı efektleri görsel olarak kontrol edilmelidir. |
| Bilinen engel | Bilinen derleme/test hatası yok; G5/G6/G7 (rigged karakter & animasyon) aşamaları hâlen harici iskeletli `.glb` varlıklarını bekliyor; `texture_sources/` lisans teyidi eksik. |
| Sonraki somut adım | GitHub panelinden push edip `main` CI sonucunu teyit etmek; ardından emülatörde G4 + G9/G10 görsel kontrolü ve lisans teyidi sonrası `texture_sources/` işlemesi. |

---

## 16. G2 Part 2 — `texture_sources/` İçinden 11 Yeni Tier 2/3 Dokusunun Entegrasyonu (28.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 28.12.2026 / AI Studio |
| Aşama | G2 Part 2 — eksik Tier 2/3 yüzeylerin doldurulması (`docs/AVLU-G2-TEXTURES.md` §9) |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) `texture_sources/` (36 dosya, `licenseState: unverified`) içinden eksik 14 slottan 11'i (`fabric`, `metal`, `painted_wood`, `ceramic`, `concrete`, `wallpaper`, `leather`, `velvet`, `marble`, `metal_matte`, `metal_polished`) seçildi; `256×256` merkez kırpımlı kare, BT.709 nötr gri, `seam=0/0`, soft-knee normalizasyon (`0,865–0,920` / `0,032–0,048`) ve kayıpsız WebP (`maxAbsErr=0`) ile `app/src/main/assets/avlu_textures/` altına eklendi (`+421.948 B` → toplam **27 dosya / 1.068.130 B** = `1.043,1 KiB`, `8×4` = `2048×1024` / **8 MiB VRAM**; 5 boş slot kaldı); (2) `Farm3DTextureAtlasTest.kt` 27 tile ve `8×4` (`2048×1024`) olarak güncellendi; (3) `AVLU_ASSETS.md` §4.1/§4.3, `texture_sources/README.md` ve `docs/AVLU-G2-TEXTURES.md` §9 güncellendi. |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **199/199 test geçti (27 suite, 0 hata, 0 atlanan)** (`Farm3DTextureAtlasTest` 27/27 tile native WebP decode doğrulaması dahil). |
| Emülatör / gerçek cihaz | ADB/emülatör erişimi olmadığı için yapılmadı; streaming emülatörde yeni 11 malzemenin görünümü, `8×4` atlas bellek/FPS etkisi ve renk tint uyumu kontrol edilmelidir. |
| Bilinen engel | **Lisans teyidi eksik:** Eklenen 11 dokunun tamamı (ilk 11 G2 dokusuyla birlikte toplam 22 WebP + 25 arşivli ham kaynak) **`licenseState: unverified`** durumundadır; dış dağıtım öncesi lisans belgesi/teyidi zorunludur. 3 slot (`wood_cathedral`, `wood_pine`, `plastic`) kaynakta uygun doku olmadığı için eksik bırakıldı. |
| Sonraki somut adım | GitHub panelinden push edip `main` CI sonucunu teyit etmek; ardından emülatörde G2 (27 doku) + G4 (72 GLB) + G9/G10 görsel kabulünü yapmak ve lisans teyitlerini tamamlamak. |

---

## 17. G9 / G10 Part 2 — Etkileşimli Çimen/Ekin Eğilmesi, Şömine Titremesi ve Alacakaranlık Dış Lamba Rampası (28.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 28.12.2026 / AI Studio |
| Aşama | G9 (sıcak ışıklandırma) + G10 (karakter etkileşimli doğa hareketi) |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) `Farm3DEnvironment.kt`: çok harmonikli `hearthFlicker`, gün batımı/şafak/fırtına yumuşak dış lamba rampası `exteriorLampStrength` (`fairy_lights` hafif parıltısı dahil) ve `foliageBendRadius` (`≤ 2,35 m`, yüksek ağaç/kaya/LOW kalitede kapalı) eklendi; (2) `Farm3DShaders.kt` (`AVLU_MODEL_UV_TEX`): `uVP` ve `uPlayerBend` uniformları ile oyuncu yürürken çimen, çiçek, alçak çalı ve ekinlerin dünya uzayında yana eğilip hafifçe basılması eklendi (2. kat yükseklik kapısı dahil); (3) `Farm3DGltfGpuStore.kt` ve `Farm3DRenderer.kt` bağlantıları, `onContextLost`/`releaseGpuResources` temizliği ve `Farm3DEnvironmentTest.kt` (4→7 test) güncellendi. Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişikliği gerekmedi). |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **202/202 test geçti (27 suite, 0 hata, 0 atlanan)** (`Farm3DEnvironmentTest` 7/7 dahil). |
| Emülatör / gerçek cihaz | ADB/emülatör erişimi olmadığı için yapılmadı; streaming emülatörde çimen/ekinlerden geçerken eğilme, gün batımında yumuşak yanan dış lambalar ve şömine titremesi kontrol edilmelidir. |
| Bilinen engel | Bilinen derleme/test hatası yok; 22 dokunun lisans teyidi eksik; G5/G6/G7 iskeletli `.glb` bekliyor. |
| Sonraki somut adım | GitHub panelinden push edip `main` CI sonucunu teyit etmek; ardından emülatörde G2 (27 doku), G4 (72 GLB) ve G9/G10 görsel kabulünü tamamlamak. |

---

## 18. G9 Part 3 — Yumuşak Kenarlı Güneş Yönlü Gölgeler (28.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 28.12.2026 / AI Studio |
| Aşama | G9 (dinamik yönlü gölge projeksiyonu — ek framebuffer/VRAM maliyeti yok) |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) `Farm3DEnvironment.kt`: `ShadowProjection` ve `resolveShadowProjection` (güneşin tersine yön, altın saatte uzama, fırtına/gecede yumuşama, saatlik hafif gölge tonu); (2) `Farm3DShaders.kt`: `uIsShadowPass` içinde `vColor.rgb` gölge tonu desteği; (3) `Farm3DMeshBuilder.kt`: radyal yumuşatılmış (`alpha→0`) `addBlobShadow` ve yönlü elips `addProjectedShadow`; (4) `Farm3DRenderer.kt`: ağaç/kaya/dekor, oyuncu, partner ve evcil hayvan gölgeleri (ev/ahır içi ve 2. kat `heightScale = 0f`); (5) `Farm3DEnvironmentTest.kt` (7→8 test). Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişikliği gerekmedi). |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **203/203 test geçti (27 suite, 0 hata, 0 atlanan)** (`Farm3DEnvironmentTest` 8/8 dahil). |
| Emülatör / gerçek cihaz | ADB/emülatör erişimi olmadığı için yapılmadı; streaming emülatörde gün ortası vs gün batımı gölge uzaması, yumuşak kenarlar ve ev/ahır içi temas gölgeleri kontrol edilmelidir. |
| Bilinen engel | Bilinen derleme/test hatası yok; 22 dokunun lisans teyidi eksik; G5/G6/G7 iskeletli `.glb` bekliyor. |
| Sonraki somut adım | GitHub panelinden push edip `main` CI sonucunu teyit etmek; ardından emülatörde G2 (27 doku), G4 (72 GLB) ve G9/G10 görsel kabulünü yapmak. |

---

## 19. G5 Ön Hazırlık — glTF/GLB 2.0 İskelet/Animasyon Ayrıştırıcı ve CPU Skinning Katmanı (28.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 28.12.2026 / AI Studio |
| Aşama | G5 (rigged `.glb` karakterler gelmeden önce çalışma zamanı iskelet, skinning ve crossfade altyapısı) |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) `Farm3DGltfRigParser.kt`: `skins[0]`, ebeveyn hiyerarşisi, `inverseBindMatrices`, rest TRS ve `animations[]` (`translation`/`rotation`/`scale`) ayrıştırması, NaN/bozuk veri koruması, rol eşleme (`idle`/`walk`/`run`/`sit`/`sleep`/`work`/`wave`/`hold`) ve ortak eklem adı arama (`RightHand`, `Hand_R` vb.); (2) `Farm3DSkinning.kt`: GLES 2.0 güvenli 4-kemik LBS CPU skinning (`SkinnedVertexData` ağırlık normalizasyonu + eklem indeksi sınırlama), `AnimationPlayer` SLERP crossfade oynatıcısı ve boy/en ölçekli soket çözümleyici; (3) `Farm3DGltfRigAndSkinningTest.kt`: sentetik 2 kemikli GLB 2.0 ile 4 uçtan uca Robolectric testi. Mevcut statik `Farm3DGltfParser` ve `Farm3DRenderer` akışlarına dokunulmadı. Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişikliği gerekmedi). |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **207/207 test geçti (28 suite, 0 hata, 0 atlanan)**. |
| Emülatör / gerçek cihaz | Yeni kod saf çalışma zamanı hazırlığıdır; ilk gerçek rigged karakter `.glb` dosyası eklendiğinde emülatörde animasyon/soket doğrulaması yapılacaktır. |
| Bilinen engel | Bilinen derleme/test hatası yok; G5–G7 için iskeletli `.glb` karakterler, kalan 3 doku ve 22 dokunun lisans teyidi bekleniyor. |
| Sonraki somut adım | Rigged `.glb` karakterleri eklendiğinde `Farm3DGltfRigParser` + `Farm3DSkinning` katmanını karakter çizimine bağlamak; bu arada mevcut değişiklikleri GitHub panelinden push edip emülatör kabul testini yürütmek. |

---

## 20. G8 — Mobilya/Dekor Katalog Denetimi ve Eksik Modeller (`study_desk`, `sleep_mat`) (28.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 28.12.2026 / AI Studio |
| Aşama | G8 (mobilya ve dekor ölçü/model/özelleştirme bütünlük denetimi) |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) `GardenCatalog.accessories` (38 öğe) ve `FarmLifeCatalog.placeableProps` (110 öğe) tarandı; `study_desk` ve `sleep_mat` eşyalarının `Farm3DPropModels`'de `else -> buildTree("oak")` fallback'ine düştüğü tespit edildi; (2) `Farm3DPropModels.kt`: çekmeceli, kitaplı, kalemlikli ve gece parlayan lambalı `buildStudyDesk` ile adaçayı yeşili kapitone yastıklı/battaniyeli `buildSleepMat` eklendi; (3) `ModelCustomizationCatalog.kt`: `study_desk`, `sleep_mat`, `blossom_bush`, `sprinkler`, `corner_feed_bowl`, `corner_water_bowl`, `tree_cherry`, `tree_lemon`, `tree_peach` için açık ölçü/eksen/etiket + `study_desk` bacak oranı eklendi; (4) `Farm3DRenderer.kt`: `sleep_mat` yüksek gölgeden muaf tutuldu ve `study_desk` masa gölgesine bağlandı; (5) `G8CatalogAuditTest.kt` (3 test) eklendi. Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişikliği gerekmedi). |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **210/210 test geçti (29 suite, 0 hata, 0 atlanan)** (`G8CatalogAuditTest` 3/3 dahil). |
| Emülatör / gerçek cihaz | ADB/emülatör erişimi olmadığı için yapılmadı; streaming emülatörde `study_desk` (gündüz/gece lamba) ve `sleep_mat` yerleşimi kontrol edilmelidir. |
| Bilinen engel | Bilinen derleme/test hatası yok; G5–G7 için rigged `.glb` karakterler, kalan 3 doku ve 22 dokunun lisans teyidi bekleniyor. |
| Sonraki somut adım | Eksik dış varlıklar/lisans teyitleri gelene kadar bu değişiklikleri GitHub panelinden ayrı dala push edip emülatör görsel testini yürütmek. |

---

## 21. Çok Katlı Hareket, Merdivenler, Kapı İzolasyonu ve Ahşap Bank Sesi Düzeltmeleri (29.12.2026, AI Studio)

| Alan | Son bilgi |
|---|---|
| Tarih ve ortam | 29.12.2026 / AI Studio |
| Aşama | Oynanış ve çok katlı mimari hata düzeltmeleri (6 kullanıcı maddesi) |
| Dal / commit | Yerel AI Studio çalışma alanı (`.git` CLI yok; `main` referansı `35e8af9`, GitHub paneli üzerinden dal push edilmeyi bekliyor) |
| Uygulanan işler | (1) **Kapı kat izolasyonu (`Farm3DRenderer.kt`):** Kapı yakınlık kontrolü, `door` sesi ve uzanma animasyonu yalnızca karakterin bulunduğu katla eşleşen duvarlarda (`selfCurFloor == wallFloor`) tetiklenecek şekilde kısıtlandı; partner kontrolü alt kata (`wallFloor == 1`) bağlandı. (2) **Dönüşlü merdiven (`u_turn_stairs`) kat seçimi (`GardenScreen.kt`):** Doğrudan geçiş yerine mevcut katı gösteren, `2. Kata Çık` / `1. Kata İn` seçenekli `AlertDialog` eklendi. Proje veri/render katmanı şu an en fazla 2 katı desteklediği için (`f2_`), 2. kattayken 3. katın henüz desteklenmediği açıkça yazıldı (sahte/işlevsiz buton konmadı). (3) **Merdivenler `İnşa` bölümüne taşındı (`FarmLifeCatalog.kt`, `FarmExpansionModels.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`):** `straight_stairs`, `u_turn_stairs` ve `climb_ladder` `sheet = "structure"` olarak işaretlenip `Dekor` altından çıkarıldı (`Duvar Dekoru` başlığı güncellendi) ve `İnşa -> Merdiven` sekmesine yerleştirme araçları eklendi. (4) **Tırmanma merdiveni kesiti (`Farm3DMath.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`):** `climb_ladder` için kayma yapan 1×1 tam hücre atlaması kaldırılıp merdivenin gerçek dünya konumu, genişliği, kanca derinliği, ölçeği ve dönüşüne göre alt-hücre kesit (`stairLadderOpeningRects` + `subtractRectsFromCell`) ve çerçeve ahşap trim'i eklendi. (5) **Katlar arası merdivenli yönlendirme (`GardenScreen.kt`):** `sendAvatarAction`, `walkAndRunAtArrival` ve `PendingArrivalAction` hedef katı (`targetFloor`) taşıyacak şekilde güncellendi; `garden`/`barn` eylemleri 1. kata, dekor balon eylemleri (`wardrobe_open`, `fire_warm`, `fire_load`, `barrel_pour_kitchen`, `watch_tv`, `light_toggle`, `bench` vb.) kendi `floorLevel`'ına yönlenir ve varış aksiyonu yalnızca doğru kata ulaşınca tetiklenir; `onSelfFloorChanged` kat görünümünü karaktere göre geçirir. (6) **Ahşap bank sesi (`GardenScreen.kt`):** `bench` oturumunda çalınan `sofa_sit` sesi kaldırıldı; özel bank sesi verilene kadar sessiz bırakıldı. Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişikliği gerekmedi). |
| Derleme ve testler | `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **212/212 test geçti (29 suite, 0 hata, 0 atlanan)** (`MultiFloorTest` +2 yeni regresyon testi ve `NatureTextureCatalogTest` güncellendi). |
| Emülatör / gerçek cihaz | ADB/emülatör erişimi olmadığı için yapılmadı; streaming emülatörde 2. kat kapı izolasyonu, `İnşa -> Merdiven`, `climb_ladder` kesit hizası, `u_turn_stairs` penceresi, 2→1 kat merdiven inişi ve bankın sessiz oturumu doğrulanmalıdır. |
| Bilinen engel | **Kısmi kapsam notu:** Gerçek **3. kat (`f3_`)** desteği mevcut 2 katlı mimari dışında olduğundan henüz uygulanmadı. **Lisans engeli:** 22 doku `licenseState: unverified`. |
| Sonraki somut adım | Kullanıcı emülatör testini tamamladıktan sonra istenirse gerçek 3. kat mimarisini ve yeni ahşap bank sesini ayrı adımda eklemek; değişiklikleri GitHub panelinden push etmek. |


## 22. M1–M5 — Mimari ve modüler yapı planı (29.12.2026, GPT/Codex)

- Kullanıcının kat yüksekliği, duvar kenar kamera takibi, tek taraflı boyutlandırma, iç/dış duvar ve pencere kesiti, kontura uygun çatı ve modüler mutfak talepleri [AVLU_MIMARI_GELISTIRME_PLANI.md](AVLU_MIMARI_GELISTIRME_PLANI.md) içinde ayrıntılandırıldı.
- Başlangıç incelemesi: `main@5d4c668`, [CI #87 başarılı](https://github.com/mhkuntug/Avlu/actions/runs/52483104204); mevcut iki kat ve merdiven mekanizmaları korunacak. `floorBaseY` üst kat kotunda hâlâ sabit `WALL_HEIGHT` kullanıyor; M1 bu boşluğu hedefliyor.
- M1–M5 hazır, uygulama başlamadı. Sıradaki M adımı: M1; G serisinin kalan işleri ve cihaz doğrulaması bağımsız sürer. Yalnızca dokümantasyon değişti; yeni derleme, cihaz veya birim testi yürütülmedi.

---

## 23. Google Play yayını sonrası sürüm artışı (`versionCode 3 → 4`) (29.12.2026, AI Studio)

- Google Play yayını tamamlandığı için `app/build.gradle.kts` içinde varsayılan `versionCode` değeri `3`'ten `4`'e (`AVLU_VERSION_CODE` ortam değişkeni desteği korunarak) ve `versionName` değeri `"3.0"`'dan `"4.0"`'a yükseltildi.
- `applicationId` (`com.aistudio.avlu.krmxzt`), `namespace` (`com.example`), `signingConfigs`, `buildTypes` ve oyun kodu değiştirilmedi. Yeni varlık/lisans eklenmedi (`AVLU_ASSETS.md` değişmedi).
- **Doğrulama:** `compile_applet` -> **Build succeeded** (yalnızca sürüm alanları değiştiği için birim testleri yeniden çalıştırılmadı; son tam test koşusu §21: 212/212 geçti).

---

## 24. M1 Çekirdek — Dinamik Kat Yüksekliği (29.12.2026, AI Studio / Helium)

- **Kapsam:** M1–M5 planı Helium (mimari çekirdek/geometri) ve Hydrogen (kamera/jest/UI/etkileşim) olarak ayrıldı; ilk Helium bloğu olarak **M1 Dinamik Kat Yüksekliği Çekirdeği** uygulandı.
- **Değişen dosyalar:** `Farm3DMath.kt`, `FarmWallGeometry.kt`, `FarmInteractionGeometry.kt`, `Farm3DPropModels.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`, `GardenExpansionActions.kt`, `GardenScreen.kt`, `M1DynamicFloorHeightTest.kt` (yeni), `AVLU_MIMARI_GELISTIRME_PLANI.md`.
- **Özet:** Kat yüksekliği artık sabit `WALL_HEIGHT` yerine bina bazlı tam boy duvarlardan (`>= 2.0 m`) hesaplanıyor; alçak/yarım duvarlar tavanı aşağı çekmiyor. Ana ev ve bağımsız 2 katlı binalar birbirini etkilemiyor; 2. kat döşeme, duvarlar, mobilyalar, düz/dönüşlü merdiven, tırmanma merdiveni, çatı kotu, tavan ışığı, raycast ve 2. kat kamera yüksekliği birlikte hareket ediyor. Kapı/pencere çakışma doğrulaması (`fitOpeningsToWallHeight`) eklendi.
- **Doğrulama:** `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=30 TESTS=217 FAIL=0 ERR=0 SKIP=0`**.
- **Açık doğrulama / Hydrogen'a devir:** M1'in ekran kenarında otomatik kamera kaydırma jesti ve M2 tek kenardan boyutlandırma okları/modüler tekrar **Hydrogen**'a bırakıldı. Canlı emülatör görsel kontrolü henüz yapılmadı.

---

## 25. M1 Kenar Kamera Takibi ve M2 Tek Kenardan Boyutlandırma / Modüler Geometri (29.12.2026, AI Studio / Hydrogen)

- **Kapsam:** `AVLU_MIMARI_GELISTIRME_PLANI.md` planındaki **Hydrogen M1 (duvar çizerken/uzatırken ekran kenarı kamera takibi)** ve **M2 (tek kenardan özelleştirme okları, duvar/açıklık bağlantıları, modüler tekrar ve kamera sığdırma)** bölümü tamamlandı; onaylanan M4 veranda ve M5 bar sandalyesi kararları planda korundu.
- **Değişen dosyalar:** `ModelCustomizationCatalog.kt`, `FarmCustomizeHandles.kt`, `Farm3DRenderer.kt`, `Farm3DView.kt`, `GardenExpansionActions.kt`, `GardenScreen.kt`, `Farm3DPropModels.kt`, `Farm3DMath.kt`, `FarmCustomizeHandlesTest.kt`, `M1EdgeCameraAndM2SingleEdgeTest.kt` (yeni), `AVLU_MIMARI_GELISTIRME_PLANI.md`, `AVLU_PROGRESS.md`.
- **Özet:**
  - **M1 Kenar Kamera Takibi & Önizleme:** `EdgeAutoPanMath.computeStep` ve `Farm3DView.edgeAutoPanRunnable` duvar çizimi, `START`/`END` duvar ucu uzatma ve dekor sürükleme esnasında parmak ekran kenarına yaklaştığında kamera açısına göre yumuşak kaydırma yapıyor; 2-parmak zoom/yaw korunuyor ve `ACTION_UP` tek geri alma adımı üretiyor. `Farm3DRenderer` uç uzatırken yarı saydam `buildWallDragPreview` gösteriyor.
  - **M2 Tek Kenarlı Boyutlandırma:** `FarmCustomizeHandles.buildFrameForSession` ve `applyDragDelta` seçilen yatay/dikey ok tarafını hareket ettirip karşı kenarı dünyada sabit tutuyor; serbest/döndürülmüş eşyalar (`draftPosX`/`draftPosY`), duvara bağlı öğeler (`draftWallMount`), ve duvar açıklıkları (`draftOffset` + `updateWallOpeningCustomSpec`) aynı anda güncelleniyor. `Farm3DRenderer.pendingCustomizeFraming` sürükleme sırasında kamerayı dondurup bırakmada büyük nesneyi ekrana sığdırıyor.
  - **M2 Modüler Geometri:** `Farm3DPropModels` üzerinde geniş dolap kapak bölünmesi, tablo paspartu/motif tekrarı, havlu rafı ikinci katı, `0.14 m` perde pileleri, uzun masa orta ayakları ve bar tabure sayısı iyileştirildi; `study_desk` ve `sleep_mat` çarpışma kutuları eklendi.
- **Doğrulama:** `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=31 TESTS=223 FAIL=0 ERR=0 SKIP=0`**.
- **Açık doğrulama / Helium'a devir:** Canlı emülatör/cihaz görsel kabulü henüz yapılmadı (ADB/emülatör erişimi yok). Sıradaki adım için top **Helium**'a devredildi: M3 kapalı alan ve iç/dış duvar topoloji çekirdeği → M4 poligon/L-U çatı geometrisi → M5 mutfak/Amerikan bar veri-geometri çekirdeği.

---

## 26. M3, M4 ve M5 Çekirdeği — Topoloji, Poligon Çatı/Veranda ve Modüler Mutfak/Bar (29.12.2026, AI Studio / Helium)

- **Kapsam:** `AVLU_MIMARI_GELISTIRME_PLANI.md` planındaki **Helium M3 (kat bazlı kapalı alan ve iç/dış duvar topolojisi)**, **M4 (poligon/L-U otomatik çatı, `hip` piramit geometri ve manuel veranda uzantılarını koruma)** ve **M5 (modüler mutfak tezgâhı, gömme cihazlar, L/U köşe birleşimi ve tek tek özelleştirilebilir Amerikan bar sandalyeleri)** çekirdekleri tamamlandı.
- **Değişen/yeni dosyalar:** `FarmWallTopology.kt` (yeni), `Farm3DMath.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`, `FarmExpansionModels.kt`, `Farm3DMeshBuilder.kt`, `FarmRoofPolygon.kt` (yeni), `GardenExpansionActions.kt`, `GardenViewModel.kt`, `ModularKitchenModels.kt` (yeni), `Farm3DKitchenGeometry.kt` (yeni), `ModelCustomizationCatalog.kt`, `Farm3DPropModels.kt`, `M3M4M5ArchitectureCoreTest.kt` (yeni), `AVLU_MIMARI_GELISTIRME_PLANI.md`, `AVLU_PROGRESS.md`.
- **Özet:**
  - **M3 Topoloji Çekirdeği:** `FarmWallTopology` 0,5 m ızgarada kenar geçişli BFS ile her katı bağımsız sınıflandırır (L/U/içbükey köşeler, avlular, karma iç+dış duvar segmentleri). `customCutawayHeights`, `buildThickWall` ve `Farm3DRenderer.wallTopologyFor` (kare başı BFS maliyeti olmadan önbellekli) bu sonuca bağlandı.
  - **M4 Çatı & Veranda Çekirdeği:** `CustomRoofSpec` geriye uyumlu `isAutoContour`, `footprintRects`, `manualExtensionRects` ve `"hip"` stiliyle genişletildi (`addHipRoof`). `FarmRoofPolygon` otomatik dikdörtgen ayrıştırma, içbükey kenar/veranda uzatma (`extendCustomRoofEdge`) ve duvarlar değiştiğinde manuel veranda uzantılarını sessizce silmeden koruyan `reconcileRoofWithWalls` işlevlerini sağladı; `GardenViewModel` güncellemeleri tek geri alma adımında işliyor.
  - **M5 Mutfak & Amerikan Bar Çekirdeği:** `ModularKitchenModels` geriye uyumlu `ka`/`kba`/`kbs` token kodlaması, `OVEN`–`STOVE` dikey yığını, güvenli olmayan kısaltmayı engelleyen `validateCounterResize`, minimum 2 / maksimum 6 sandalye kuralı ve dış kenarda `STOOL_MIN_SPACING_M` boşluğunu koruyarak yeni sandalye yerleştiren `syncBarStoolsForWidth` düzeltmesini içerir. `Farm3DKitchenGeometry` L/U köşe birleşimlerini (`solveCounterJoins`) ve dönüş/ölçek uyumlu `barStoolSeatAnchors` koordinatlarını hesaplar; `buildKitchenCounter` ve `buildKitchenBarProp` bunu 3D'ye yansıtır.
- **Doğrulama:** `compile_applet` -> **Build succeeded**; `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=32 TESTS=232 FAIL=0 ERR=0 SKIP=0`** (`M3M4M5ArchitectureCoreTest` Robolectric 9/9 dahil).
- **Açık doğrulama / Hydrogen'a devir:** Canlı emülatör/cihaz görsel kabulü henüz yapılmadı (ADB/emülatör erişimi yok). Sıradaki adım için top **Hydrogen**'a devredildi: M3 iç pencere çift yüz görünüm/kesit ve seçim cilası, M4 çatı veranda/içbükey uzatma okları ve düzenleme UI'ı, M5 cihaz ekleme/sürükleme UI ve Amerikan bar tek tek sandalye stili/konumu UI.

---

## 27. M3/M4/M5 Hydrogen UI & Etkileşimleri + Direkt Merdiven Geçişi (29.12.2026, AI Studio / Hydrogen)

- **Kapsam:** `AVLU_MIMARI_GELISTIRME_PLANI.md` planındaki **Hydrogen M3 (iç/dış duvar-pencere topolojisi ve özelleştirme bağlantısı)**, **M4 (`HIP_ROOF`, 3D veranda kontur kılavuzları, çatı stil/renk/veranda uzatma UI ve taşınmada manuel uzantıların korunması)**, **M5 (L/U köşe tezgâh 3D birleşimi, modüler cihaz/tabure UI paneli, güvenli kısaltma engeli, dinamik ocak konumu ve Amerikan bar oturma/doluluk akışı)** ve **merdivene tıklandığında diyalogsuz doğrudan kat geçişi** tamamlandı.
- **Değişen/yeni dosyalar:** `ModularKitchenCustomizeControls.kt` (yeni), `ModelMaterialCustomizeControls.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`, `ModularKitchenModels.kt`, `FarmExpansionModels.kt`, `GardenExpansionActions.kt`, `Farm3DMath.kt`, `Farm3DView.kt`, `Farm3DPropModels.kt`, `Farm3DRenderer.kt`, `HydrogenM3M4M5AndStairsTest.kt` (yeni), `AVLU_MIMARI_GELISTIRME_PLANI.md`, `AVLU_PROGRESS.md`.
- **Özet:**
  - **Direkt Merdiven Çıkışı:** `u_turn_stairs` tıklamasında açılan onay diyaloğu kaldırıldı; tüm merdivenler doğrudan 1. ↔ 2. kat arasında geçiş yapıyor.
  - **M3 Topoloji Bağlantısı:** `Farm3DMath.customWallsToBoxes` ve `GardenCustomizeBarHost`, `FarmWallTopology` üzerinden kat bazlı iç/dış pencere durumunu (`isOpeningExterior`) kullanıyor.
  - **M4 Kırma Çatı & Veranda UI:** `BuildToolMode.HIP_ROOF`, `CustomRoofSpec.translated` (manuel veranda `manualExtensionRects` koruyarak taşıma), `Farm3DRenderer` 3D içbükey yeşil veranda kılavuz rayları ve `StructureEditTransformBar` üzerinde çatı türü, renk ve kenar/veranda uzatma (`roof_extend_*`) kontrolleri eklendi.
  - **M5 Modüler Mutfak & Amerikan Bar:** `solveCounterJoins` sonucu `Farm3DPropModels` / `Farm3DRenderer` içinde L/U birleşimine bağlandı; `ModularKitchenCustomizeControls` ile tezgâha ocak/fırın/lavabo/makine ekleme-taşıma-silme ve bar tabure ekleme-stili-konumu-silme UI'ı kuruldu. `resolveCounterAppliances` dar tezgâh aralık çökmesi düzeltildi, uyarı bandı kaydırma alanının üstüne sabitlendi, dinamik `STOVE` yuva konumu ve `occupiedBarStoolIdsFor` / `sitAtKitchenBar` bağlandı.
- **Doğrulama:** `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`suites=33 tests=239 failures=0 errors=0 skipped=0`** (`HydrogenM3M4M5AndStairsTest` Compose UI + geometri 7/7 dahil).
- **Kalan görsel doğrulama:** Bu ortamda ADB/canlı emülatör erişimi olmadığı için cihaz/emülatör üzerinde 3D görsel kontrol henüz yapılmadı.

---

## 28. G5–G7 Hazır Model Seti — 70 GLB Paketleme ve Doğrulama (29.12.2026, OpenCode)

- **Kapsam:** Kiro'nun yarım bıraktığı G5–G7 model hazırlığı tamamlandı: 6 CC0 1.0 paketinden (`Universal Base Characters[Standard]`, `Modular Character Outfits - Fantasy[Standard]`, `Universal Animation Library[Standard]`, `Universal Animation Library 2[Standard]`, `farm animal pack`, `Ultimate Animated Animal Pack`) `Farm3DGltfRigParser` / `Farm3DSkeleton` çalışma zamanı kurallarına ve CHARACTER/ANIMAL bütçelerine (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini) uyan **70 GLB** üretildi.
- **Değişen/yeni dosyalar:** `model_sources/prepared_g5_g7/` (70 GLB + `manifest.json` + `VERIFY_REPORT.txt` + `README.md` + `licenses/` altında 6 CC0 1.0 metni), `tools/g5g7/` (`prepare_g5_g7.py`, `verify_prepared.py`, `build_manifest.py`, `write_readme.py`, `run_g5_g7.ps1`, `blender_decimate.py`, `blender_export_farm.py`; Kiro'nun `extract_packs.ps1`, `inspect_sources.py`, `resize_textures.ps1`, `pad_square_texture.ps1` betikleri korundu), `docs/AVLU-G5-G7-MODELLER.md` (yeni entegrasyon rehberi), `model_sources/README.md`, `AVLU_ASSETS.md` (§10), `AVLU_PROGRESS.md`.
- **Özet:**
  - **Set:** 51 `CHARACTER` + 19 `ANIMAL` = 70 GLB, 24.177.040 B (≈ 23,06 MiB), 228.995 üçgen. Kategoriler: `characters/body` 2, `characters/hair` 16 (8 stil × rig'li + `_origin0` statik), `outfits` 4 tam, `outfits/modular` 26 parça, `animations` 3 (`ual1_standard`, `ual2_standard`, `mannequin_f`), `animals/animated` 12, `animals/farm` 7.
  - **İskelet:** 43 model ortak 65 eklemli kanonik sıradadır (gövde/saç/kıyafet/UAL/manken üst üste giydirilebilir); 19 hayvan kendi iskeletiyle (toplam 741 eklem). Kök düğümler (`Armature`/`AnimalArmature`) kimlik dönüşümlüdür; hayvan boyları kök joint rest/animasyon ölçeğiyle hedef metreye normalize edildi (`scaleApplied`); `Stag_Horns` tek skin'siz mesh düğümü olarak `Head` joint'ine bağlıdır.
  - **Animasyon:** 21 modelde **280 in-place klip** (UAL1/UAL2 43'er, animated 8×13 + 4×12, farm 7×6), 224.796 anahtar (kaynakta 2.169.131; rest kanalları atıldı, sabitler 2 anahtara indi, lineer ara değerler seyreltildi, özdeş sampler'lar paylaşıldı). `_RM` root-motion kütüphaneleri kapsam dışı.
  - **Materyal/doku:** 48 modelde 52 gömülü JPEG q85 baseColor (7 benzersiz; biri 256², diğerleri 512²); 22 düz renkli modelde `baseColorFactor` sRGB'ye çevrilmiş kaynak rengi. Tüm materyaller `OPAQUE`, `metallicFactor 0`, `doubleSided true`; `COLOR_0` ve `TEXCOORD_1+` atıldı.
  - **Morph:** 4 tam kıyafet + 24 modüler parçada `Size` hedefi (yalnız POSITION delta, varsayılan ağırlık 0); 2 `*_head_hood` parçası kaynakta shape key taşımadığı için morph'suz.
  - **Decimation:** 8 model Blender 4.2 Collapse ile bütçeye indirildi (gövde 2, tam kıyafet 3, UAL1, UAL2, Mannequin_F); oranlar manifestte.
  - **Dışlamalar:** `outfits_fantasy/Legacy` 24 varlık (güncel `Exports` kullanıldı) ve `UAL1/UAL2_Standard_RM` kütüphaneleri `manifest.json` `excluded` altında gerekçeleriyle listelendi.
- **Doğrulama:** `tools/g5g7/run_g5_g7.ps1` uçtan uca koşuldu: ayrı bir çalışma klasöründe tam akış (Blender decimate 8 + farm 7 + packer + manifest + verify + README) **`EXIT=0`**, ardından gerçek `model_sources/prepared_g5_g7/` hedefine yeniden üretim **`EXIT=0`** (deterministik: iki koşu da aynı 24.177.040 B). `verify_prepared.py` (70 GLB yapısal + kaynak çapraz kontrol + manifest + lisans) **`ERRORS: 0`**; 70/70 model bütçeye uyuyor. Oyun kodu, kataloglar ve Gradle değişmediği için Android derlemesi ve birim testleri bu değişiklikte çalıştırılmadı; ADB/emülatör görsel kontrolü de yapılmadı (veri düzeyinde doğrulama).
- **Açık doğrulama / devir:** Çalışma kullanıcı onayıyla (29.12.2026) `main`'e merge edildi (merge commit `141d137`; birleşik ağaçta `verify_prepared.py` yeniden koşuldu: **`ERRORS: 0`**). AI Studio: (1) seçilen GLB'leri `app/src/main/assets/avlu_models/` altına `manifest.json` verisiyle kopyalar, (2) `Farm3DModelCatalog` + özelleştirme/kıyafet-saç kayıtlarını ekler, (3) `Size` morph okuma (mevcut `Farm3DGltfParser` morph hedeflerini okumaz) ve rol eşleme/IK entegrasyonunu yapar, (4) cihaz/emülatörde görsel doğrular. Veri sözleşmesi ve öneriler: `docs/AVLU-G5-G7-MODELLER.md`.

---

## 29. G5–G7 İskeletli Karakter/Hayvan Entegrasyonu ve `Farm3DSkinnedActorRenderer` (29.12.2026, AI Studio / Helium)

- **Kapsam:** OpenCode tarafından hazırlanan 70 CC0 GLB modeli (`model_sources/prepared_g5_g7/`) `app/src/main/assets/avlu_models/` altına alındı; katalog, CPU skinning/animasyon hattı, `Farm3DRenderer` bağlantısı ve Robolectric doğrulama testleri tamamlandı.
- **Değişen/yeni dosyalar:** `Farm3DActorCatalog.kt` (yeni/güncellendi), `Farm3DModelCatalog.kt`, `Farm3DGltfModels.kt`, `Farm3DGltfParser.kt`, `Farm3DGltfCache.kt`, `Farm3DMeshBuilder.kt`, `Farm3DSkinnedActorRenderer.kt` (yeni/güncellendi), `Farm3DRenderer.kt`, `Farm3DActorCatalogTest.kt` (yeni), `Farm3DGltfRigAndSkinningTest.kt`, `Farm3DG4NaturePackTest.kt`, `Farm3DG4Part2CropsTest.kt`, `Farm3DG4Part2NatureTest.kt`, `AVLU_PROGRESS.md`.
- **Özet:**
  - **Katalog & Preload Ayrımı:** 70 model `Farm3DActorCatalog` üzerinden `Farm3DModelCatalog` içine eklendi (toplam 142 kayıt: 72 statik sahne + 70 G5–G7 aktör). `Farm3DModelCatalog.entries` parantez sözdizimi düzeltildi; `staticSceneSpecs()` ve `Farm3DActorCatalog.corePreloadSpecs` (2 gövde + `ual1_standard` + `ual2_standard` + `animated_horse`/`animated_husky`/`farm_sheep`) ile açılış ön yüklemesi 48 MiB bütçesi içinde tutuldu.
  - **Kanonik 65 Eklem ve Tür Eşleme:** `CANONICAL_65_JOINTS`, `body_female.glb` içindeki gerçek 65 eklem adı ve sırasıyla birebir güncellendi. `resolvePetModelId(...)` `String?` döndürecek şekilde düzenlendi; GLB karşılığı olmayan `cat` ve `chicken` gibi türler prosedürel modellere düşüyor.
  - **Skinning & Render Bağlantısı:** `Farm3DGltfCache.get(modelId)` eklendi. `Farm3DSkinnedActorRenderer`, önbellekli iskelet/matris çalışma tamponları, eksik parçalarda `getOrRequestAsync` isteği, asenkron yükleme sonrası `ual1_standard` rig yükseltmesi ve `Farm3DMaterial` (`SKIN`, `HAIR`, `FABRIC`) desteğiyle güncellendi. `Farm3DRenderer` içinde oyuncu, diğer avatarlar ve binilmemiş evcil hayvanlar (tüy rengi `FarmLifeCatalog.petColorById` ile) `Farm3DSkinnedActorRenderer`'a bağlandı; yükleme, özel aksesuar/biniş/merdiven/el arabası ve eşlenmemiş tür durumlarında %100 prosedürel fallback korundu.
- **Doğrulama:** `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`244/244` test geçti (0 hata, 0 atlama)**; `compile_applet` -> **Build succeeded**.
- **Kalan sonraki adım / açık doğrulama:** G6 tam özelleştirme UI'ından 16 saç + 30 kıyafet parçasının ve `Size` morph hedefinin seçilmesi sonraki iterasyona bırakıldı; ADB/canlı emülatör erişimi olmadığı için 3D görsel kontrol henüz yapılmadı.

---

### §30 — Fiziksel Cihaz G5–G7 Hata Düzeltmeleri: Retargeting, Çift Animasyon Kütüphanesi, Gerçek Dokular ve Model Geçişlerinin Kaldırılması
- **Tarih / Tur:** 2026-12-30
- **Teşhis Edilen 4 Kök Neden:**
  1. **Orantısız büyük eller:** `Farm3DSkinnedActorRenderer`, `ual1_standard` kemik dünyası/IBM matrislerini doğrudan `body_female`, `hair_buns` ve `female_peasant` meshlerine uyguluyordu. `ual1_standard` parmak kemikleri `body_female`'e göre %35–55 daha uzun (örn. `index_01_l`: `0.120` vs `0.088`, `middle_01_l`: `0.122` vs `0.086`).
  2. **Yeşil karakter bölgeleri:** Varsayılan `outfitColor = 0x5B8C63` (adaçayı yeşili) dokusuz `Farm3DMeshBuilder.addSkinnedMesh(...)` yolundan çizildiği için gömülü JPEG dokular (`T_Superhero_Female_Dark_BaseColor`, `T_Hair_2_BaseColor`, `T_Peasant_BaseColor`, `T_Ranger_BaseColor`) ve UV koordinatları atılıyordu.
  3. **Çalışmayan / eksik animasyonlar:** Yalnızca `ual1_standard` sorgulanıyordu; `ual2_standard` içindeki 43 klip (`Farm_Watering`, `Farm_PlantSeed`, `Farm_Harvest`, `TreeChopping_Loop`, `Walk_Carry_Loop`, `ClimbUp_1m`, `Consume`, `LayToIdle`, `Chest_Open`, `Idle_FoldArms_Loop`, `Idle_TalkingPhone_Loop`, `Yes`) hiç yüklenmiyor/oynatılmıyordu.
  4. **Eski/yeni model arasında gidip gelme:** `Farm3DRenderer` içindeki `selfHasSpecialPropOrPose` / `otherHasSpecialProp` / `!isMountedHorse` koşulları kova, odun, el arabası, at binme, merdiven, titreme veya kumanda durumlarında anında eski prosedürel modele geçiyordu.
- **Uygulanan Düzeltmeler:**
  - `Farm3DSkeleton.kt`: Dünya uzayı rotasyon deltalarını (`srcWorldCurr * inv(srcWorldRest) * tgtWorldRest`) uygulayıp her hedef iskeletin kendi dinlenme pozundaki kemik uzunluk/ölçeklerini koruyan `RigRestCache` ve `retargetPose(...)` eklendi.
  - `Farm3DGltfGpuStore.kt`: Yalnızca doku yükleyen `ensureTexturesUploaded(...)` ve `GL_DYNAMIC_DRAW` VBO ile `modelLitProgram` (`#define AVLU_MODEL_UV_TEX`) üzerinden 15-float CPU-skinned akış yapan `drawDynamicSkinnedPrimitive(...)` (`BLEND`/`MASK` alfa desteğiyle) eklendi.
  - `Farm3DActorCatalog.kt`: Nötr beyaz tint (`1, 1, 1, 1`) varsayılanlı `CharacterAppearance` ve Avlu preset/gardırop yuvalarını eşleyen `resolveAppearance(...)` eklendi.
  - `Farm3DSkinnedActorRenderer.kt`: `ual1_standard` + `ual2_standard` (toplam 86 klip) çift kütüphane `ClipBinding` çözümlemesi, hedef iskelet başına retargeted skinning, `SkinnedDrawPrimitive` havuzlu doku akışı (`buildTexturedAvatarDraws`, `buildTexturedPetDraws`), asenkron kıyafet/saç değişiminde önceki parçayı koruma ve hayvanlarda `animalAsset.appliedScale` ölçeklemesi eklendi.
  - `Farm3DRenderer.kt` & `Farm3DActorModels.kt`: `buildHeldProp` `internal` yapıldı; oyuncu, diğer avatarlar ve binilen at dahil tüm desteklenen hayvanlar `modelLitProgram` dokulu iskelet hattına bağlandı. Eski modele düşen özel eylem anahtarları kaldırıldı; kova, sulama kabı, balta, kumanda, tohum kesesi, fincan, patlamış mısır, süpürge ve el arabası G7 el soketine/karakter pozuna bağlandı (`cat`/`chicken` prosedürel fallback olarak kaldı).
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` (246/247 geçti; tek başarısız olan `Walk_Loop` testi `body_female` en büyük gövde primitifinde 12×0.033s kare ölçecek şekilde düzeltildi) -> ardından `Farm3DActorCatalogTest` **7/7 geçti** (toplam **247/247**, 0 hata). Retargeted el/parmak oranı (`hand_l -> middle_04_leaf_l`) tolerans içinde `< 0.005m`, nötr poz `rest * IBM` sapması `< 0.005m`, `Walk_Loop` yer değiştirme `> 0.15m`, UAL1+UAL2 klip eşlemeleri ve dokulu nötr tint doğrulandı.
  - `compile_applet` ile derleme doğrulanıyor.
- **Kalan sonraki adım:** Fiziksel cihazda yeni derleme ile temel duruş, bekleme, yürüme, G6 kıyafet görünümü ve G7 kova/balta/el arabası/at binme görsel doğrulaması; ardından gerekirse gardırop arayüzünde genişletilmiş modüler saç/kıyafet seçici.

---

### §31 — G6 Tam Modüler Özelleştirme (`Size` Morph + Saç/Kaş/Sakal/Parça Kombinasyonu) ve G7 Çoklu Soket / IK
- **Tarih / Tur:** 2026-12-30
- **Kapsam Kısıtı:** Kullanıcının talebi üzerine eksik olan modeller (`cat`, `chicken` ve harici el aksesuarı GLB'leri) için **hiçbir yeni prosedürel model çizilmedi**; mevcut eşleşmeyen türler dokunulmadan bırakıldı.
- **Uygulanan İşler:**
  - `Farm3DSkinning.kt` & `Farm3DGltfParser.kt`: glTF `targets[0].POSITION` (`Size` morph hedefi) deltaları okunup dünya/ayna üçgen sarımına uyarlandı ve `SkinnedVertexData.morphSizeDeltas` üzerinden sıfır ek tahsisle (`sizeMorphWeight = 0..1`) vertex skinning öncesinde uygulanır hale getirildi.
  - `Farm3DActorCatalog.kt`: `hairOptionsFor(isFemale)`, `outfitPartModelIds`, `accessoryModelIds` ve `sizeMorphWeight` eklendi. Mevcut `WardrobeCatalog` yuvaları 26 modüler kıyafet parçasına (`*_peasant_*`, `*_ranger_*`, kemer, kolluk, omuzluk, dizlik, çizme, kapüşon), kaşlara (`eyebrows_female` / `eyebrows_regular`) ve sakala (`hair_beard`) bağlandı.
  - `Farm3DSkinnedActorRenderer.kt`: `ResolvedActorSockets` (`rightHand`, `leftHand`, `head`, `pelvis`, `rightShoulder`), atomik modüler parça değişimi (yükleme tamamlanana kadar önceki tam seti/kıyafeti koruyarak titreme önleme), kaş/sakal çizimi ve `sizeMorphWeight` iletimi eklendi.
  - `AvluPreferences.kt`, `Farm3DRenderer.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`: `avatarHairOverride`, `avatarBeardEnabled` ve `avatarBodySize` DataStore tercihlerinde saklandı (Firestore şema/kural değişikliği olmadan). Gardırop penceresine (`WardrobeHangerSheet`) erişilebilir (`48.dp` dokunma hedefli) saç stili, sakal (erkek avatar için) ve `Kıyafet Ölçüsü` (`Size` morph) kontrolleri eklendi. `Farm3DRenderer` içinde G7 `onSocketsResolved` ve evcil hayvan sevme/besleme sırasında `Farm3DSkeleton.solveTwoBoneIk` erişim hesabı bağlandı.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL** (**248/248 test**, `sizeMorphTargetParsesFromOutfitGlbAndShiftsVerticesAndG7SocketsResolve` dahil 0 hata).
  - `compile_applet` ile son derleme doğrulanıyor.
- **Kullanıcıdan beklenen / sonraki adım:** Fiziksel cihazda G6 saç/sakal/`Kıyafet Ölçüsü` ve modüler kıyafet görünümleri ile G7 el/IK etkileşimlerini doğrulama; kullanıcı eksik türler (`cat`, `chicken`, el eşyaları vb.) için hazır GLB sağladığında katalog eşlemesiyle anında devreye alınabilir.

---

### §32 — G11 Cottagecore Yüzey Token'ları, G12 Simge Tutarlılığı ve G13 FPS/Kırpma/Canlı Tanılama
- **Tarih / Tur:** 2026-12-30
- **Kapsam Kısıtı:** Mevcut sevilen menü yapısı korundu; eksik 3D modeller (`cat`, `chicken`, harici el eşyaları) için yeni prosedürel model çizilmedi; Firestore şema/kuralları ve imzalama/sürüm ayarları değiştirilmedi.
- **Uygulanan İşler:**
  - **G11 (`Theme.kt`, `FarmWardrobeAndBubbles.kt`):** `AvluSurfaceTokens` (`hudSurfaceColor`, `floatingBubbleColor`, `cardBorderColor`) `MaterialTheme.colorScheme` üzerinden tanımlanarak yüzen etkileşim balonu ve grafik diyaloğu yüzeylerinde birleştirildi. `MiniNeedBar` sabit renkleri tema palet sabitlerine (`SparkleGoldLight`, `WaterBlueLight`, `StatusOnlineLight`, `MaterialTheme.colorScheme.error`) taşındı; `GraphicsQualityDialog` seçenek kartlarına `48.dp` minimum yükseklik verildi.
  - **G12 (`FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`, `GardenSheets.kt`, `FarmWorldComponents.kt`):** Kullanımdan kaldırılan `Icons.Rounded.DirectionsRun`, `Icons.Rounded.MenuBook` ve `Icons.Rounded.Undo` simgeleri `Icons.AutoMirrored.Rounded.*` sürümleriyle değiştirildi; kullanılmayan `Icons.Rounded.Undo` import'u temizlendi.
  - **G13 (`Farm3DQualityProfile.kt`, `AvluPreferences.kt`, `Farm3DGltfGpuStore.kt`, `Farm3DRenderer.kt`, `Farm3DView.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`):**
    - `Farm3DQualityProfile` içine `actorCullDistanceMeters` (`LOW=20m`, `BALANCED=30m`, `AUTO=32m`, `HIGH=48m`, yazılım GL=`LOW`), `normalizeFpsCap`, `effectiveTargetFps` ve `shouldCullActor` eklendi.
    - `AvluPreferences` DataStore'da `graphicsFpsCap` (`0=Otomatik`, `30`, `60`) saklandı ve `Farm3DRenderer.desiredFrameIntervalNs()` içine bağlandı.
    - `Farm3DRenderer` içinde kamera uzaklığına göre uzak partner ve binilmemiş hayvan aktörlerinin CPU skinning çizimi kırpıldı (oyuncu avatarı ve binekli at her zaman çizilir).
    - `Farm3DGltfGpuStore.totalGpuBytes()` artık doku-only iskelet dokularını (`uploadedTexturesOnlyBytes`) ve dinamik VBO kapasitesini içeriyor; `Farm3DRenderer.renderStats()` gerçek FPS EMA, hedef FPS, yazılım/donanım GL durumu, CPU/GPU bellek ve çizilen/gizlenen aktör sayılarını `GraphicsQualityDialog` içine canlı tanılama kartı olarak aktarıyor.
    - `Farm3DActorCatalogTest.kt` içindeki gereksiz `!!` uyarıları temizlendi; `Farm3DNextStagePrepTest.kt` içine `actorCullingAndFpsCapBehavePredictably` testi ve `actorCullDistanceMeters` doğrulaması eklendi.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=34 TESTS=249 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` -> **Build succeeded - the applet is compiled**.
- **Kullanıcıdan beklenen / sonraki adım:** Fiziksel cihazda G5–G7 görünümü, `Grafik Kalitesi` penceresindeki `Kare Hızı (FPS)` seçimi, canlı tanılama değerleri ve G11–G12 arayüz tutarlılığı test edilmeli; eksik modeller (GLB) ve 22 `unverified` doku lisansı teyidi bekliyor.

---

### §33 — Karakter Animasyonlarının Tamamlanması ve Eski Modele Geri Dönüş/Titreme Hatasının Çözümü
- **Tarih / Tur:** 30.12.2026
- **Kullanıcı Geri Bildirimi:** *"Karakter animasyonları hala tamamlanmamış onu tamamlayalım. BAzı modeller de hala eski haline dönüp geri geliyor."*
- **Teşhis Edilen Kök Nedenler:**
  1. **Eski modele geri dönüş (LRU tahliye döngüsü):** `Farm3DGltfCache` CPU sınırı (`48 MiB`), ön-yüklenen tüm sahne + karakter/animasyon/hayvan GLB'lerinden küçüktü ve sabitlenmiş (pinned) varlık koruması yoktu. Tahliye edilen gövde, animasyon kütüphanesi, hayvan, ağaç ve ekin GLB'leri tekrar yüklenene kadar prosedürel eski modele veya T-poza dönüyordu. Ayrıca `Farm3DRenderer` içinde `gltfGpuStore.trimUnused(...)` öncesi `skinnedList` model ID'leri aktif kümeye eklenmiyordu ve `Farm3DSkinnedActorRenderer` önceki saç/kıyafetleri yalnızca ID dizesiyle `gltfCache.get(...)` üzerinden arıyordu.
  2. **Eksik/hatalı animasyonlar:** `Farm3DRenderer` yürürken yalnızca `effectiveSelfAction == "idle"` iken `walk` oynatıyor, hedef eyleme giderken karakteri eylem pozunda kaydırıyordu. Gerçek `sendAvatarAction` eylemlerinin büyük bölümü `Idle_Loop`'a düşüyordu. `sleep` için kullanılan `LayToIdle` (`loop = false`) klibi `t=0`'da yatar, `t=1.53s`'de ayakta durduğu için uyuyan karakteri ayakta bırakıyordu.
- **Uygulanan İşler:**
  - `Farm3DGltfCache.kt`: `DEFAULT_MAX_MEMORY_BYTES` `48 MiB -> 96 MiB` yapıldı; `pinnedIds` ve `pin`/`pinAll`/`unpin`/`setPinnedModels`/`isPinned` eklendi; `putWithBudgetLocked` tahliye sırasında sabitli varlıkları atlıyor.
  - `Farm3DSkinning.kt`: `AnimationPlayer`'a `holdAtStart` desteği eklendi (`playbackTimeSec = 0f` tutulurken yumuşak crossfade devam eder; aynı klip üzerinde `sleep` <-> `get_up_bed` geçişi desteklenir).
  - `Farm3DSkinnedActorRenderer.kt`: `ual1_standard`/`ual2_standard`, gövde, saç, aksesuar, modüler parça, tam kıyafet ve hayvanlar için doğrudan `PreparedGltfAsset` referans tutma + otomatik `gltfCache.pin(...)` eklendi; `clear()` tüm referansları temizliyor. `resolveAvatarClipBinding` tüm gerçek oynanış eylemlerini (`sit_bench`, `sit_gazebo`, `sit_patio`, `sit_toilet`, `cozy_tv`, `cook`, `stir_pot`, `prep_pot`, `prep_chop`, `chop_tree`, `harvest_tree`, `plant_tree`, `pour_water`, `fill_corner_bowl`, `draw_water`, `wash`, `dig`, `rake`, `sweep`, `clean_mess`, `warm_fire`, `tea`, `sip_eat_combo`, `study`, `tend_prop`, `inspect_prop`, `kiss`, `heart`, `angry`, `pull_quilt`, `pull_blanket`, `get_up_bed`, `stand_up_seat`, `step_out_tub`, `carry_meal`, `carry_water`, `pickaxe`, `stair_climb_up`, `stair_climb_down`, `ladder_climb`) UAL1+UAL2 kliplerine bağladı. `sleep`/`bed_sleep` artık `LayToIdle` (`holdAtStart = true`) ile yatar pozda kalıyor.
  - `Farm3DRenderer.kt`: Başlangıçta `corePreloadSpecs` sabitlendi; `activeModelIdsScratch` içine `skinnedList` model ID'leri eklendi; `lastCropGltfBySlot` ve `lastDecorGltfById` ile ekin/dekor GLB'leri önbellek yenilenirken korundu (silinenler temizlendi); yürüyüş sırasında her zaman `walk`/`walk_carry` (binme/el arabası/merdiven hariç) oynatıldı ve self/partner için eksik el eşyası bağlantıları (`watering_can`, `water_bucket`, `axe`, `seed_pouch`, `cup`, `broom`) tamamlandı.
  - Testler: `Farm3DActorCatalogTest.allGameplayActionsMapToNonIdleClipsSleepHoldsLyingPoseAndAssetsSurviveEviction` (70+ aksiyon, yatar uyuma pelvis yüksekliği `< 0.45m`, `get_up_bed` geçişi ve tam `cache.invalidate` sonrası aktör/hayvan sürekliliği) ile `Farm3DGltfLoaderTest.pinnedModelsSurviveHeavyLruEvictionPressure` eklendi.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=34 TESTS=251 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` -> **Build succeeded - the applet is compiled**.
- **Kullanıcıdan beklenen / sonraki adım:** Fiziksel cihazda yeni sürümle yürüme, uyuma, çiftlik/mutfak eylemleri ve karakter/hayvan/ağaç/ekin modellerinin eski sürüme dönmeden sabit kaldığının doğrulanması; eksik GLB'ler (`cat`, `chicken`, el eşyaları) kullanıcıdan bekleniyor.

---

### §34 — İndirilen Paketlerin Tamamlanması (G4 26/26) ve Görsel Doku Denetimi
- **Tarih / Tur:** 30.12.2026
- **Kullanıcı Talimatı:** Simge/ikon/menü/UI kısmına henüz geçmeden ve eksik mobilya/modellere dokunmadan indirilen paketlere kadar olan aşamaların tamamlanması; kalaslı `wood` dokusunun uygunsuz olduğunun belirtilmesi ve gerekirse kategorileme/eksik doku desteği teklifi.
- **Uygulanan İşler:**
  1. **G4 MegaKit seçili parti tamamlandı (`26/68` MegaKit):** `model_sources/prepared_g4/` altında kalan son 4 hedeflenen CC0 GLB (`common_tree_5`, `dead_tree_1`, `grass_common_tall`, `pebble_round_4`) `app/src/main/assets/avlu_models/` altına kopyalanarak `Farm3DModelCatalog`, `Farm3DPropModels`, `Farm3DRenderer`, `Farm3DMath`, `ModelCustomizationCatalog`, `FarmLifeCatalog`, `GardenCatalog` ve `TesterGardenSeed` içine eklendi. Güncel entegrasyon: `prepared_g4/` **68/170** (`26/68` MegaKit + `42/102` Ultimate Crops; **102 GLB** kullanılmadan bekliyor) ve `prepared_g5_g7/` **70/70 (%100)** (**76 kök / 146 toplam GLB**).
  2. **Görsel doku denetimi ve 5 uyumsuz dokunun kaldırılması:** Tüm aktif `.webp` ve `texture_sources/` görselleri incelendi. Açıkça yanlış desen taşıyan 5 doku (`wood.webp` çivili kalas, `painted_wood.webp` budaklı kalas, `metal.webp` baklava dilimli sac, `ceramic.webp` kare mozaik fayans, `wallpaper.webp` pötikare kumaş) APK'dan silinerek temiz prosedürel shader'larına (`WOOD`, `PAINTED_WOOD`, `METAL`, `CERAMIC`, `WALLPAPER`) döndürüldü (`avlu_textures/`: **22 `.webp`, `877.378 B`**). `metal_matte` (`Metal009`) ve `metal_polished` (`Metal011`) temiz fırçalanmış metal olduğu için korundu.
  3. **Kalan kaynak gözlemleri (`AVLU_ASSETS.md` §11):** `plaster.webp` (`Stylized_Bricks_002`) hafif blok derzli, `fabric.webp` (`Fabric087`) kareli desenli; `texture_sources/` içindeki `plastered_wall_04_diff_1k.jpg` ve `Fabric036_1K-JPG_Color.jpg` çok daha temiz adaylar, `snow/Snow004` ise en temiz kış karı adayıdır — ancak `licenseState: unverified` olduğu için yeni dosya eklenmedi. `texture_sources/wood/` içindeki 3 dosyanın tamamı kalaslıdır.
  4. **Test güncellemeleri:** `Farm3DG4Part2NatureTest`, `Farm3DG4Part2CropsTest`, `Farm3DActorCatalogTest`, `NatureTextureCatalogTest` ve `Farm3DTextureAtlasTest` güncellendi. Geçici `.tmp_inspect/` klasörü temizlendi.
- **Kapsam Kısıtı:** UI, simge, ikon, menü (G11/G12) ve eksik mobilya/modeller (`cat`, `chicken`, el eşyaları) değiştirilmedi.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=34 TESTS=251 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` -> **Build succeeded - the applet is compiled**.

---

### §35 — G5–G7 Fiziksel Cihaz Düzeltmeleri (Kıyafet Örtme/Çakışma, Yürüme Hızı, Yatak Uyuma, Hayvan Boyut/Yürüyüş, Mutfak/Balta Soketi)
- **Tarih / Tur:** 30.12.2026
- **Kullanıcı Geri Bildirimi ve Kök Nedenler:**
  1. **Karakter giysilerinin tam görünmemesi & mavi süperkahraman alt gövde sızması:** `corePreloadSpecs` başlangıçta gardırop/saç/kaş parçalarını yüklemiyordu, modüler parçalarda tek eksik parçada tüm kıyafet atlanıyordu (`allReady`) ve `body_female`/`body_male` altındaki `MI_Superhero_*` üçgenleri kıyafetin dışına taşıyordu. Ayrıca `male_peasant` eldivensiz (yalnızca kol yenli) olduğu için çıplak ellerin korunması gerekiyordu.
  2. **Yürüme adım kayması (sesle uyumlu tempo):** `Farm3DRenderer` `4.6 m/s` hızla (`1.15m` adım sesi = `4.0 adım/sn` -> `0.50s` döngü) ilerlerken `ual1` `Walk_Loop` (`1.3333s` döngü, `~0.96 m/s`) `1.0x` hızda oynatıldığı için ayaklar yere göre `4.8×` kayıyordu.
  3. **Yatarken yatağın üzerinde olmama:** İskeletli `LayToIdle` (`t=0`) yerel `Y = -0.091..+0.206m`, baş `Z = -1.086m`'de yatarken `furniturePoseLift` eski prosedürel `double_bed` (`originalHip = 0.62f`) farkından `0f` döndürüyor ve `sleep_mat` için hiç kaldırma/Z kayması uygulamıyordu; bu nedenle karakter şiltenin altında ve başlığa gömülü kalıyordu.
  4. **At, koyun ve köpeğin küçücük görünmesi:** `Farm3DGltfParser` köşeleri/kemikleri zaten hedef metreye normalize ettiği halde `Farm3DSkinnedActorRenderer.buildTexturedPetDraws` çizim ölçeğine ikinci kez `animalAsset.appliedScale` (`0.342f`, `0.195f`) veriyordu (`farm_sheep` ve `animated_*` hayvanları 1/3–1/5 boyuta iniyordu). Ayrıca tam boy `1.65m` atta binici oturma yüksekliği `0.56f -> 0.78f` olarak ayarlandı.
  5. **At yürürken 4 nala koşma (`Gallop`) animasyonu:** `buildTexturedPetDraws` ve `renderSkinnedPet` yürüyen hayvanlarda `"Walk"` yerine ilk olarak `"Gallop"` klibini seçiyordu.
  6. **Yemek yaparken (`prep_chop`) eline balta alma:** `resolveAvatarClipBinding` `"prep_chop"` eylemini `"TreeChopping_Loop"`'a, `Farm3DRenderer` el eşyası eşlemesi de `"axe"`'ye bağlıyordu (`"chef_knife"` ve `"ladle"` yerine).
  7. **Ağaç keserken baltayı aşağı doğru tutma:** Tutulan aletler yalnızca düz el dünya pozisyonu + `rotateY(yaw)` ile çizildiği için `hand_r` kemik rotasyonu yok sayılıyor ve `-Y` eksenindeki balta sap/başı yere sarkıyordu.
- **Uygulanan İşler:**
  - `Farm3DActorCatalog.kt` & `Farm3DRenderer.kt`: Başlangıç ön-yüklemesine ve cache sabitlemesine (`96 MiB` bütçe içinde) `defaultWardrobePreloadSpecs` (kaşlar, varsayılan saçlar, `peasant` & `ranger` modüler parçaları) eklendi.
  - `Farm3DSkinnedActorRenderer.kt`:
    - Modüler parça yüklemesi parça bazlı kademeli hale getirildi (`actorLastOutfitPartMap`).
    - `buildOccludedJointMask(...)` ve üçgen bazlı eklem kırpması eklendi: giyili gövde/bacak/ayak/kol üçgenleri `body_female`/`body_male` üzerinde gizlenirken gözler, kaşlar, baş/boyun ve `male_peasant`'ın eldivensiz çıplak elleri (`hand_l`, `hand_r`) korundu.
    - `ResolvedActorSockets.rightHandMatrix` (orthonormalize kemik dünya matrisi), `playbackRate` desteği, `"prep_chop"` -> `"PickUp_Table"` düzeltmesi, `isFast` ile yürüyen hayvanlarda `"Walk"` / binili hızlı atlarda `"Gallop"` seçimi ve hayvanlarda çift `appliedScale` yerine `scale = 1.0f` kullanımı uygulandı.
  - `Farm3DMeshBuilder.kt` & `Farm3DActorModels.kt`: `multiplyMatrix(FloatArray)` eklendi; `buildHeldProp(..., isSkinnedSocket)` ile iskelet el soketi kullanıldığında `chef_knife`/`ladle`'ın eski ek X eğimleri devre dışı bırakıldı (prosedürel fallback korundu).
  - `Farm3DMath.kt` & `Farm3DRenderer.kt`: `Farm3DWorld.computeFurniturePoseOffset(...)` ile iskeletli uykuda `double_bed` (`+0.71m` Y, `+0.26m` yastık Z) ve `sleep_mat` (`+0.203m` Y, `+0.22m` Z) hizalama eklendi; binili at oturumu `0.78f`'e çıkarıldı; avatar yürüme/taşıma/el arabası ve hayvan yürüme/dörtnal `playbackRate` hızları (`2.667f`, `3.0f`, `2.4f`; at yürüyüş `1.25f`, dörtnal `2.40f`, köpek `2.10f`, koyun `2.35f`) ayak sesi/zemin hızıyla senkronize edildi; `"prep_chop" -> "chef_knife"`, `"cook"/"stir_pot"/"prep_pot" -> "ladle"`, `"pickaxe" -> "pickaxe"`, ağaç kesme `"axe"` olarak ayrıldı ve tutulan aletler (`axe`, `pickaxe`, `chef_knife`, `ladle`, `hammer`) `rightHandMatrix * R_y(180) * R_x(135)` yönelimine bağlandı.
  - `Farm3DActorCatalogTest.kt`: Yeni regresyon doğrulama testleri (`outfitOcclusionProgressivePartsAnimalGaitsAndToolBedFixesHold`) ve güncellenmiş yürüme/hayvan ölçek testleri eklendi.
  - `AVLU_ASSETS.md`: §12 "Eksik Varlıklar ve Kullanıcı Teslim Kontrol Listesi" (`cat`, `chicken`, `sheep`'in zaten mevcut olduğu notu, malzeme/mutfak/el aleti GLB'leri, G8 mobilya GLB'leri, 8 eksik doku + 17 `unverified` WebP lisansı, ses notları ve bekletilen G11–G12 UI/ikon paketleri) eklendi.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=34 TESTS=252 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` ile son derleme doğrulanıyor.

---

### §36 — G5–G7 Fiziksel Cihaz 14 Aksiyon, Kıyafet (Küvet/Pijama), Sifon, Odun Yükleme/Boşaltma, Yorgan & Üst Kat Merdiven İnişi Düzeltmeleri
- **Tarih / Tur:** 30.12.2026
- **Kullanıcı Geri Bildirimleri ve Çözümler:**
  1. **El arabası (`push_wheelbarrow`):** Çömelerek ağır itme (`Push_Loop`) yerine dik `Walk_Loop` + kolları öne ve saplara kavratan karakter uzayı kinematik overlay'e taşındı (`pelvis.y > 0.78m`, eller saplara doğru ileri uzanır).
  2. **Merdiven çıkma/inme (`stair_climb_up`, `stair_climb_down`, `climb_stair`):** Basamaklı merdivende diz/kol yukarı `ClimbUp_1m` kaldırıldı; basamaklar için `Walk_Loop` (+ iniş/çıkış hafif gövde eğimi) kullanılırken dikey tırmanma merdiveni (`climb_ladder`, `ladder_climb`) `ClimbUp_1m` olarak korundu.
  3. **Ağaç silkeleme (`harvest_tree`):** Ekin toplamayla aynı çömelme (`Farm_Harvest`) yerine dik `Farm_Watering` temeli üzerinde iki kolu baş/taç yüksekliğine kaldırıp yan-dikey sallayan özel kinematik eklendi.
  4. **Ağaç kesme (`chop_wood`, `chop_tree`, `axe`):** `TreeChopping_Loop` kurma tepesindeki baş arkası aşırı kaldırma (`1.66m`) omuz/gövde hizasına indirildi (`maxChopY < 1.54m`, bıçak doğrultusu testle doğrulandı).
  5. **Küvete girerken soyunma (`bath` -> `step_out_tub`):** `Farm3DActorCatalog.resolveAppearance(..., isBathing = true)` kıyafetleri geçici kaldırarak temel mayo gövdesini (`body_female`/`body_male` + saç + yüz) bırakır, küvetten çıkınca giysileri geri giyer; `Farm3DMath.computeFurniturePoseOffset` ve `Farm3DSkinnedActorRenderer` iskeletli oturma kalçasını su teknesinin içine yerleştirir.
  6. **Gece uyurken pijama (`cow_girl` / `cow_boy` + `sleep` / `get_up_bed`):** Pijama yuvası (`top_pajama_*`/`bot_pajama_*`) aktifken ranger zırhı/omuzluk/çizme geçersiz kılınarak (`female_peasant`/`male_peasant` + `female_ranger` olmaksızın) yumuşak mavi pijama tint'i uygulandı; `GardenScreen.kt` içinde `"get_up_bed"` de pijama durumuna eklendi.
  7. **El yıkama (`wash`):** İşaret etme (`Interact`) yerine lavabo önünde hafif eğilip iki eli orta çizgide öne uzatarak ovar hareket yapan `wash` overlay'i yazıldı.
  8. **Odun yükleme ve boşaltma (`load_logs`, `woodshed_unload`, `unload_logs`):** `load_logs` yerden kaldırma (`Farm_Harvest` + kol kaldırma) ve `woodshed_unload` odunluğa uzatma (`PickUp_Table` + ön kaldırma) olarak eşlendi; `Farm3DRenderer` içinde el arabası tutulurken durağan yükleme/boşaltma animasyonları ezilmiyor, `FarmInteractionGeometry.carriedActionAllowed` `"woodshed_unload"` kabul ediyor ve `GardenScreen.kt` gerçek zamanlı `"wood_pick"` / `"wood_unload"` seslerini çalıyor.
  9. **Kapı açma (`open_door`, `wardrobe_open`):** Yürürken kapıdan geçerken `doorReachProgress01` (`overlayDoorReach01`) sağ kolu `Walk_Loop` üzerine uzatır; dururken `open_door` dik kol uzatma animasyonu oynatır.
  10. **Tuvalet sifonu (`flush_toilet`):** `GardenScreen.kt` içinde `leaveActiveFurnitureIfNeeded` `"toilet"` kalkışından hemen sonra karakteri 180° rezervuar yönüne çevirip `620 ms` `"flush_toilet"` tuşa basma animasyonu + `"toilet_flush"` sesi/dokunsal geri bildirimi oynatır; `Farm3DRenderer` `exemptDecorId` içinde `"flush_toilet"` klozet çarpışmasından muaf tutulur.
  11. **Çapalama (`rake`) ve süpürme (`sweep`, `clean_mess`):** İkisi de `Push_Loop`'tan çıkarılarak ayrıştırıldı (`rake` öne-geri çapa çekişi; `sweep` sağa-sola gövde dönüşlü süpürge süpürmesi).
  12. **Toprağı kazma (`dig`):** `Farm_Harvest` çömelmesinden kazma vuruşuna (`TreeChopping_Loop` + eğimli kazma vuruşu) alındı ve hem oyuncu hem partner için `"pickaxe"` el aleti soketine bağlandı.
  13. **Yorganla üzerini örtme (`double_bed`):** `Farm3DPropModels.buildDoubleBed` drape edilmiş yorgan kemeri yükseltilip genişletildi (yatan kişi yuvası üstü `>= 0.87m`), `Farm3DMath` uyku kaldırması/Z kayması ve kolları gövdeye çeken `sleep` overlay'i uyarlandı.
  14. **2. kattan merdivene tıklayarak aşağı inme:** `Farm3DRenderer.visibleDecorItemsForFloorPick` `selectedFloor >= 2 && !showingRoof` iken `isStairProp(it.accessoryId)` merdivenlerini seçilebilir tutacak şekilde düzeltildi.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=34 TESTS=253 FAIL=0 ERR=0 SKIP=0`** (`Farm3DActorCatalogTest.deviceActionOverlaysBathPajamasBedQuiltAndUpstairsStairPickHold` dahil tüm testler geçti).
  - `compile_applet` -> **Build succeeded - the applet is compiled**.

---

## 37. G planı denetimi ve belge/envanter tutarsızlıklarının giderilmesi (30.12.2026, Antigravity)
- **Kapsam:** GitHub `main` (`6e60a9c`) üzerindeki tüm G planı belgeleri, gerçek `app/src/main/assets/` dosyaları, `model_sources/prepared_g4/` ve `model_sources/prepared_g5_g7/` envanterleriyle çapraz kontrol edildi; tespit edilen sayısal/tarihsel tutarsızlıklar düzeltildi. Oyun mantığı ve varlık dosyaları değiştirilmedi.
- **Tespit edilen ve düzeltilen sorunlar:**
  1. **`README.md` güncelliğini yitirmişti (29.12 / `1e42fda`):** Başlık ve `§9`, G2 (`11/25`), G4 (`72 GLB`), M1–M5 (`uygulama başlamadı`) ve `195/195` test durumunu gösteriyordu. Güncel `main` (`6e60a9c`: `22/30` aktif WebP, `146 GLB`, G5–G7 + §35–§36, G8–G13, M1–M5, `253/253` test) ile eşitlendi.
  2. **`prepared_g4/` için hatalı "%100 entegre" ifadesi (`AVLU_ASSETS.md` §11.1, `AVLU_PROGRESS.md` §2/§34):** Gerçekte `prepared_g4/` **170 GLB** (`68` MegaKit + `102` Ultimate Crops) içeriyor; **68/170 (%40)** entegredir (`26/68` MegaKit + `42/102` Crops), **102 GLB** kullanılmadan bekliyor. Yalnızca `prepared_g5_g7/` **70/70 (%100)** entegredir.
  3. **`AVLU_ASSETS.md` eski başlık/statüleri:** Üst başlık (`72 GLB`), §2 (`TEX-01`, `CHAR-01`, `ANIM-01`), §3 (`25` yerine gerçek `30` atlas slotu notu), §4.1 (`27` yerine aktif `22` `.webp` / `877.378 B`), §4.4 (`30` yerine `146 GLB` referansı) ve §12.1 (eksik listelenen `19` hayvan: `12` animated + `7` farm, `horse_white` ve çift `cow`/`horse` ayrımı eklendi) düzeltildi.
  4. **`Farm3DTextureAtlasTest.kt` yorum satırı:** `// 27 tiles` yorumu aktif **22** tile ile eşitlendi (yalnızca yorum satırı).
- **Doğrulama:** Dosya/GLB/WebP sayıları ve kırık link taraması Python betiğiyle doğrulandı (`76` kök + `70` G5–G7 = `146` GLB, `32.135.832 B`; `22` WebP, `877.378 B`; `prepared_g4` `68/170`; `prepared_g5_g7` `70/70`; `0` kırık yerel bağlantı). Oyun kodu değişmediği için yeni Gradle testi koşulmadı (`§36` CI run `#99` devam ediyor).

---

### §38 — Çok Katlı (1–5), Mimari, Düzenleme ve Etkileşim/Animasyon Paketi (31.12.2026, AI Studio)
- **Kapsam:** Kullanıcının 14 maddelik mimari, çok katlılık, düzenleme modu ve fiziksel etkileşim/animasyon geri bildirimleri onaylanan plana göre uygulandı. Çıplak banyo (mayo yok), uykuda kapalı gözler ve eksik GLB'ler için prosedürel model üretmeme kuralları korundu.
- **Mimari & Düzenleme:**
  1. **5 kat desteği:** `MAX_HOUSE_FLOORS = 5`, `+` / `−` kat ekleme/silme kontrolleri ve dolu üst kat silinirken onay penceresi eklendi; `parseFloorTileKey` geriye dönük `_` ve `,` ayırıcılarını destekleyecek şekilde genişletildi.
  2. **Üst kattan bahçeye erişim:** Üst kat görünürken zemin olmayan alana veya bahçeye tıklanınca ışın alt kata/bahçeye düşer; karakter merdiven zinciriyle otomatik aşağı iner.
  3. **Pencereye bağlı perde:** Perdeler yalnızca pencere açıklıklarına yerleştirilebilir; mevcut pencere dışı perdeler otomatik temizlenir.
  4. **Merdivenler & kesişen duvarlar:** Merdiven hedef katı (`stairTargetFloor`) 1–5 arasında ayarlanabilir; üst kat merdivenleri duvar yüksekliğine uyarlanır ve doğru katlar arasında iniş-çıkış yapar. `findConnectedWallClusterIds` X-çapraz segment kesişimlerini de yakalayarak bağlı duvarlarda yükseklik yayılımını düzeltir.
  5. **Çatı sürükleme okları & Undo/Redo:** Çatı kenarlarında doğrudan sürüklenebilir 3D uzatma/kısaltma okları (`adjustRoofEdge`) eklendi. Düzenleme moduna yazısız simge-only İleri Al (`Redo`) ve Geri Al (`Undo`) düğmeleri eklendi.
- **Etkileşim & Animasyon:**
  6. **El arabası & su kovası:** Durağan el arabası tutuşu (`hold_wheelbarrow`) yürüme döngüsünden ayrıldı. Su kovası arkaya eğilmeden dik sap tutuşuyla taşınır, fıçıya ibrik olmadan doğrudan `water_bucket` ile boşaltılır; kuyudaki ipe bağlı kova alınınca gizlenir ve oyuncu `>= 2.6m` uzaklaşınca yenilenir.
  7. **Yemek & buzdolabı servisi:** Doğrama (`prep_chop`) ve tencere/tava karıştırma (`stir_pot`, `stir_pan`, `PickUp_Table` taban + kinematik kol overlay'i) ocak/kesme tahtasına hizalandı; tencere kapağı karıştırırken açılır. Servis sırasında elde `meal_plate` görünür; buzdolabındaki yemekler `fridge_serve_table` ile alınıp masaya servis edilir.
  8. **Oturma, at ve kar küreme:** Oturma ofsetleri koltuk/bank/sandalye/bar/tuvalet için kalibre edildi. At sevme (`pet_horse`) ayakta yapılır; at binişinde (`ride_horse`) `Sitting_Idle_Loop` + dizgin overlay'i ve `0.56f + gaitBob` yüksekliği kullanılır, at üzerindeyken tarım/iç mekan eylemleri engellenir. Kar küreme (`shovel`) kürek nesnesi ve savurma hareketiyle bağlandı.
- **Doğrulama:**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` -> **BUILD SUCCESSFUL**, **`SUITES=35 TESTS=259 FAIL=0 ERR=0 SKIP=0`** (`BuildingAndInteractionPolishTest` dâhil tüm testler geçti; `findConnectedWallClusterIds` X-çapraz kesişim hatası ve `parseFloorTileKey` virgüllü eski anahtar hatası testler sırasında yakalanıp giderildi).
  - `compile_applet` -> **Build succeeded - the applet is compiled**.

---

## 39. Yeni Model Paketleri — Envanter, Lisans Taraması ve 4 Fazlı Entegrasyon Planı (31.12.2026, OpenCode)

- **Kapsam:** Kullanıcının `C:\Users\MHKun\Avlu ham\model\yeni modeller` altına indirdiği **12 paket / ~880 model / 190 MB** açıldı, envanteri çıkarıldı ve lisansları tarandı. Ayrıntılı envanter tabloları, hazırlık hattı teknik sözleşmesi ve oyun eşlemesi: **`docs/AVLU-YENI-PAKETLER-PLANI.md`**. Oyun kodu, kataloglar ve mevcut `avlu_models/` **değiştirilmedi**.
- **Değişen/yeni dosyalar:** `model_sources/{farm_buildings, furniture, medieval_village, ultimate_food, ultimate_furniture, ultimate_house_interior, fantasy_props_megakit, kenney_food_kit}/` (CC0 lisans metinleri) + `model_sources/{furniture, cooking_assets, outdoor_decorations, survival_kit, survival_pack}/README.md` (unverified kayıtları), `tools/newpacks/extract_packs.ps1` + `inspect_glb_packs.py`, `docs/AVLU-YENI-PAKETLER-PLANI.md`, `model_sources/README.md`, `AVLU_ASSETS.md` §11, `AVLU_GORSEL_GELISTIRME_README.md` §10/§15, `AVLU_PROGRESS.md`.
- **Envanter ve lisans sonucu:**
  - **CC0 1.0 doğrulandı (7 paket / 597 model):** `farm_buildings` 13 (Barn ×4, ChickenCoop, Silo, Windmill ×2, WaterTower, Well, Fence ×2), `medieval_village` 44 (10 bina + 34 prop), `ultimate_food` 103 (ham/pişmiş/yanmış varyantlar dahil), `ultimate_furniture` 20, `ultimate_house_interior` 123 (Bathroom ×11 — **Bathtub**, Kitchen ×10 — **Fridge/Oven/Sink**, Couch ×8, Light ×20), `fantasy_props_megakit` 94 (Quaternius Standard; `.gltf`+`.bin`), `kenney_food_kit` 200 (Kenney Food Kit 2.0).
  - **`unverified` (5 paket / 280 model — o tarihte APK'ya alınmıyordu; 31.12.2026 kullanıcı kararıyla oyun + APK'ya dahil edildi, §43):** `furniture` 23 (arşivde lisans yok), `cooking_assets` 130 / `outdoor_decorations` 52 / `survival_kit` 43 / `survival_pack` 32 (Sketchfab toplu GLB indirmeleri, lisans metni yok).
  - **Teknik ön bulgular:** Kenney GLB'leri **harici** `Textures/colormap.png` (512²) referansı kullanıyor → hazırlıkta gömülmeli; GLB paketleri bütçe dostu (medyan 124–450 üçgen; tek aşan `Mesh Strainer` 23.786 → decimation); Sketchfab rastgele sonekli kopyalar (52 ad) içerik-hash ile ayıklanacak; `.blend` kaynaklı 326 model için Blender export gerekecek.
- **Plan (özet; ayrıntı `docs/AVLU-YENI-PAKETLER-PLANI.md`):**
  - **Faz 1 — Yiyecek/mutfak** (~303 CC0 model): `ultimate_food` + `kenney_food_kit` (+`cooking_assets` lisans sonrası). AI Studio: tarif ↔ yemek modeli eşlemesi (raw/cooked/burned), tabak/tencere üstü 3D yemek sunumu, dolap/buzdolabı dolgusu.
  - **Faz 2 — Mobilya/iç mekân (G8)** (~143 CC0 model): `ultimate_furniture` + `ultimate_house_interior` (+`furniture` lisans sonrası). AI Studio: `Bathroom_Bathtub` ile küvet görsel yükseltmesi, M5 cihaz GLB'leri, oturma/çarpışma/tint, kitaplık dolguları.
  - **Faz 3 — Çiftlik yapıları** (13 model): `farm_buildings`. AI Studio: dekor/yapı kataloğu, çit sistemiyle uyum denetimi.
  - **Faz 4 — Dekor seçkisi** (~290 aday): `fantasy_props_megakit` + `medieval_village` + outdoor/survival paketleri; **kullanıcının stil onayı ve unverified lisans teyidi öncesi hazırlanmaz**.
  - **Hazırlık hattı (OpenCode, sonraki adım):** `tools/newpacks/prepare_packs.py` + `verify_packs.py` + `run_packs.ps1` (G5–G7 hattı deseni: OPAQUE/metallic 0/doubleSided, baseColor-only, ≤512 px JPEG q85, metre + BOTTOM_CENTER grounding, ≤12.000 üçgen/6 MiB CPU önerisi, manifest + `VERIFY_REPORT.txt`, çıktı `model_sources/prepared_packs_2026_12/`).
- **Doğrulama (yapılan):** `tools/newpacks/extract_packs.ps1` 12 paketi `%TEMP%\opencode\newpacks\extract` altına açtı (2.290 dosya); `inspect_glb_packs.py` GLB paketlerinin üçgen/doku/duplicate istatistiklerini `inventory.json` olarak üretti; 5 CC0 `License.txt` + `License_Standard.txt` + Kenney `License.txt` içerikleri okunup CC0 ifadeleri doğrulandı. **GLB hazırlığı, Android derlemesi/testleri ve emülatör görsel kontrolü bu aşamada yapılmadı** (plan aşaması).
- **Dal / birleştirme:** Çalışma `codex/avlu-new-packs-prep` dalında hazırlandı; kullanıcı onayıyla (31.12.2026) `origin/main` (`6bee8d1`, AI Studio §38 çok katlı paketi) ile birleştirilip `main`'e push edildi. AI Studio entegrasyonu GLB'ler hazırlandığında (Faz 1 sonrası) başlayacak.
- **Kullanıcı kararları (31.12.2026):** (1) **Faz 4 stil onayı** — ortaçağ/fantasy parçalar (`medieval_village` 44, `fantasy_props_megakit` 94) dekor seçkisine dahil edilecek; (2) 5 `unverified` paketin lisans metinlerini **kullanıcı bulup yükleyecek** — metinler geldiğinde `model_sources/<paket>/` altına alınır, CC0 doğrulanır ve paket hazırlık kuyruğuna girer.

---

## 40. Yeni Paketler Faz 1 — Yiyecek & Mutfak Hazır GLB Teslimi (`model_sources/prepared_packs_2026_12/`, 31.12.2026, OpenCode)

- **Kapsam:** Faz 1'in iki CC0 1.0 paketi — `ultimate_food` (103 `.blend`) ve `kenney_food_kit` (200 `.glb`) — hazırlanıp doğrulandı: **303 statik GLB / 6.349.044 B (6,05 MiB)**, `food/` **236**, `kitchen/` **67**. Oyun kodu, kataloglar, `avlu_models/` ve renderer **değiştirilmedi**; entegrasyon AI Studio'ya aittir. `model_sources/` APK'ya girmez. `cooking_assets` (130) bu turda lisans teyidi gelmediği için alınmamıştı; kullanıcı kararı üzerine kapsam dışı bırakılmayıp §41'de (2. tur) Faz 1'e eklendi.
- **Değişen/yeni dosyalar:**
  - `model_sources/prepared_packs_2026_12/` — `food/*.glb` (236), `kitchen/*.glb` (67), `manifest.json` (303 kayıt + `renamedIds`), `VERIFY_REPORT.txt`, `README.md`, `licenses/ultimate_food_License.txt` + `licenses/kenney_food_kit_License.txt`.
  - `tools/newpacks/` — `blender_export_static.py` (Blender 4.2 headless, toplu `.blend` → work GLB), `prepare_packs.py` (`--phase faz1`: sınıflandırma, ölçek/grounding, materyal/sRGB, doku gömme, GLB yazımı, manifest + README + lisanslar), `verify_packs.py` (bağımsız GLB/manifest/kaynak doğrulayıcı → `VERIFY_REPORT.txt`, hata varsa çıkış 1), `resize_textures.ps1` (GDI+ 512 px JPEG q85), `run_packs.ps1` (uçtan uca hat: extract → Blender → packer → verify).
  - Belgeler: `docs/AVLU-YENI-PAKETLER-PLANI.md` (Durum, Faz 1 tamamlandı, §8 sonuç), `AVLU_ASSETS.md` §13, `AVLU_GORSEL_GELISTIRME_README.md` §15, `model_sources/README.md`; küçük yazım düzeltmeleri (`saksular`→`saksılar`, `ardındİndan`→`ardından`, `rafta`→`raft`, `benzensiz`→`benzersiz`).
- **Paket sonuçları:**

| Paket | Model | Üçgen | GLB bayt | Doku | Ölçek |
|---|---:|---:|---:|---:|---|
| `ultimate_food` | 103 | 43.795 | 2.491.880 | 0 (tamamen düz renk) | ×0.1 (kaynak 10× desimetre → metre; elma 0,085 m, pizza 0,337 m) |
| `kenney_food_kit` | 200 | 34.545 | 3.857.164 | 200 gömülü `colormap` | ×1.0 (kaynak metre; elma 0,191 m) |
| **Toplam** | **303** | **78.340** | **6.349.044** | **200 (1 benzersiz, 7334 B JPEG)** | — |

- **Adlandırma:** `snake_case` id (ör. `CookingPot2`→`cooking_pot2`, `bacon-raw`→`bacon_raw`; Kenney yazımları `bottle_musterd`, `advocado_half` korunur). İki pakette de bulunan **26 ad** her iki tarafta ön ekle ayrıştırıldı (`uf_` = ultimate_food, `kf_` = kenney_food_kit; ör. `food/uf_apple.glb` + `food/kf_apple.glb`); çakışmayanlar ön eksiz. Paket içi/içi çakışma yoktur, 303 id benzersizdir.
- **Sınıflandırma (`food/` 236, `kitchen/` 67):** `kitchen/` = mutfak araçları, pişirme kapları, boş sofra eşyaları, saklama/ambalaj/servis. `ultimate_food` 10 mutfak modeli (`chopsticks`, `cooking_pot`, `cooking_pot2`, `fork`, `uf_frying_pan`, `knife`, `uf_plate`, `plate2`, `plate_square`, `spoon`) + Kenney 57 alet/boş kap (`bowl*`, `cup*`, `mug`, `glass*`, `plate*`, `pan`, `pot*`, `*_lid`, `utensil_*`, `cooking_*`, `cutting_board*`, `whisk`, `steamer`, `tajine*`, `pizza_box`, `fries_empty`, `styrofoam*`, `barrel`, `bag*` vb.) → `kitchen/`. Ürün olan şişe/kavanozlar (`Bottle1`, `Bottle2`, `Jar_Large`, `KetchupBottle`, `MayoBottle`, `MustardBottle`, `SoySauce`), `CookingPot_Soup` / `CookingPot2_Soup` ve ham/pişmiş/yanmış varyantlar → `food/`. Kural + açık override listeleri `prepare_packs.py` başında; `verify_packs.py` 236/67 ve 26 çakışmayı kilitler.
- **Materyal kuralları (G5–G7 geleneği):** Tüm materyaller `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor (229 düz + 200 dokulu materyal). Düz renkler kaynak lineer değerden **sRGB `baseColorFactor`**'a çevrildi (manifestte `baseColorLinear` + `baseColorSrgb`); düz renkli materyallerde kaynak `roughnessFactor` korundu (Quaternius 0.5; Kenney cam 0.5). Kenney'nin harici `Textures/colormap.png` (512², alfa yok, 10.715 B) her modele **512×512 JPEG q85** (7.334 B, sha256 `c743b1b8c8ed…`) olarak gömüldü; `baseColorFactor [1,1,1,1]` + `roughnessFactor 1.0`; sampler nearest (9728/9984) korundu; kimlik `KHR_texture_transform` atıldı. Kenney cam kapakları (`frying_pan_lid`, `pot_stew_lid`; kaynak `BLEND`, `metallicFactor 0.5`, `emissiveFactor`) opak düz renge çevrildi (alfa 1, metalik 0).
- **Geometri/grounding:** Tüm modeller tek kimlik kök düğüm + tek mesh (1–12 primitive, en fazla 6 materyal); düğüm dönüşümleri POSITION/NORMAL'e gömüldü; Kenney'nin çok köklü (7 dosya) ve çocuk düğümlü (29 dosya) sahneleri primitive olarak birleştirildi. Nitelikler yalnız `POSITION` + `NORMAL` (Kenney dokulu modellerde `TEXCOORD_0`); `TANGENT`, `COLOR_0`, fazla UV'ler atıldı. Tüm modeller `BOTTOM_CENTER` (XZ sınır merkezi orijinde, `minY = 0`); yükseklikler 0,002–0,882 m. Negatif determinant/sıfır normal düzeltmesi gerekmedi.
- **Bütçe:** 303/303 model PROP bütçesine uyar (≤ 12.000 üçgen, ≤ 512 px doku, ≤ 6 MiB CPU tahmini = `üçgen×3×72 + Σ w×h×4`): en çok üçgen `food/ice_cream_4.glb` 1.498; en büyük GLB `food/burger_large.glb` 88.256 B; en yüksek CPU tahmini `food/watermelon.glb` 1.345.792 B (dokulu modellerde 512² doku 1 MiB). Decimation gerekmedi (`decimatedModels = 0`).
- **Doğrulama (çalıştırılan):**
  - Blender headless toplu export (`blender_export_static.py`, tek süreç): **103/103 `.blend` → 103 GLB**, 43.795 üçgen, 6,5 s; `glbBytes` toplamı 2.491.052 B (work çıktısı; hazırlıkta yeniden yazılır).
  - `tools/newpacks/run_packs.ps1 -Phase faz1 -SkipExport` → `AVLU_NP_DONE models=303 bytes=6349044 tris=78340 collisions=26`; `verify_packs.py` → **303/303 GLB doğrulandı, `ERRORS: 0`** (`VERIFY_REPORT.txt`: 236/67 dağılımı, 200 gömülü JPEG, 229 düz + 200 dokulu materyal, 303/303 bütçe, 26 çakışma, 303/303 kaynak çapraz kontrolü). Çapraz kontrol: `ultimate_food` için Blender work GLB (üçgen/köşe/primitive/malzeme lineer rengi/roughness + ×0.1 sınırlar), `kenney_food_kit` için kaynak GLB (aynı alanlar + düz materyal renkleri).
  - Örnek görsel inceleme: `Jar_Large`, `Bottle1`, `Bottle2`, `KetchupBottle`, `SoySauce`, `Pepper_Green` kaynak `.blend`'leri Cycles ile render edilip sınıflandırma gözle doğrulandı (şişe/kavanoz ürünleri `food/`).
  - **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).
- **Dal / birleştirme:** `codex/avlu-newpacks-faz1` dalında hazırlandı; kullanıcı onayıyla `main`'e merge edilip push edildi. AI Studio yeni commit'i varsa önce `fetch`/merge edilip `AVLU_PROGRESS.md` bölüm numarası çakışması önlenir.
- **Sonraki adım:** AI Studio Faz 1 entegrasyonu (katalog + tarif/yemek eşlemesi + testler); OpenCode Faz 2 hazırlığı (`ultimate_furniture` 20 + `ultimate_house_interior` 123 → `furniture/`, `bathroom/`, `interior/`). `unverified` 5 paket lisans teyidi gelene kadar kapsam dışı değil, listede bekler (§41).

---

## 41. Faz 1'e `cooking_assets` eklenmesi — 433 GLB, 37 çakışma, 2 decimation, lisansı bekleyenler listesi (31.12.2026, OpenCode)

- **Kullanıcı kararı:** *"Lisansları bulurum ben sen dahil et ama lisansı bulunmayanları liste yap sadece. Kapsam dışı bırakma."* → 5 `unverified` paket (`furniture`, `cooking_assets`, `outdoor_decorations`, `survival_kit`, `survival_pack`) **kapsam dışı değil**; hazırlığa dahil edilir, lisans metni bulunmayanlar yalnız **liste** olarak işaretlenir. (O tarihte APK'ya alınmıyordu; 31.12.2026 kullanıcı kararıyla 280 modelin tamamı oyun + APK'ya dahil edildi, §43.) Bu turda `cooking_assets` (130 GLB) Faz 1'e eklendi; diğer 4 paket Faz 2/4'te hazırlanacak. Oyun kodu, kataloglar, `avlu_models/` ve renderer **değiştirilmedi**; `model_sources/` APK'ya girmez.
- **Değişen/yeni dosyalar:**
  - `model_sources/prepared_packs_2026_12/` — `kitchen/*.glb` +130 (toplam 433 GLB, `food/` 236 + `kitchen/` 197), `manifest.json` (433 kayıt; yeni `pendingLicenses`, `sharedTextures`, `excluded`, `renamedIds` 37 eşleme, `decimated`/`sourceTriangles`/`decimateRatio`, `generatedFor`), `README.md` (lisansı bekleyen 5 paket tablosu), `VERIFY_REPORT.txt`; `licenses/` yalnız 2 CC0 metni (CA lisans dosyası konmaz).
  - `tools/newpacks/` — `prepare_packs.py` (CA sınıflandırma `kitchen/`, `ca_` öneki, sonek gruplama + semantik içerik hash'i, `cook_ramp` PNG gömme, `pendingLicenses`/`sharedTextures`/`excluded`, README), `verify_packs.py` (433/197/37/2 bekleme, PNG/JPEG + sampler + `cook_ramp` sha256, pending lisans kontrolleri, decimated alanları + orijinal kaynak üçgeni, `cross_check_source` decimated work GLB), `run_packs.ps1` (CA packDirs, pending lisans WARN, adım 1b `blender_decimate.py`, `-SkipExport`'ta decimation çıktısı zorunlu), **yeni** `blender_decimate.py` (Blender 4.2 `Decimate` COLLAPSE + triangulate, hedef 11.800).
  - Belgeler: `docs/AVLU-YENI-PAKETLER-PLANI.md` (§1, §3, §4, §5, §6, §7, §8.1), `AVLU_ASSETS.md` §13, `AVLU_GORSEL_GELISTIRME_README.md` §15, `model_sources/README.md`, `model_sources/cooking_assets/README.md`.
- **Sonuç (çalıştırılan):** `run_packs.ps1 -Phase faz1` → `AVLU_STATIC_DONE files=103 tris=43795 time=6.4s`; `AVLU_DECIMATE_DONE files=2 before=36298 after=23599 time=0.7s`; `AVLU_NP_DONE models=433 bytes=10941808 tris=199977 collisions=37 decimated=2 excluded=0`; `verify_packs.py` → **433/433 GLB doğrulandı, `ERRORS: 0`**. `-SkipExport` ile aynı sonuç (decimation yeniden çalışmadan). **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).

| Paket | Model | Üçgen | GLB bayt | Doku | Lisans | Ölçek |
|---|---:|---:|---:|---|---|---|
| `ultimate_food` | 103 | 43.795 | 2.491.880 | 0 (düz renk) | CC0-1.0 | ×0.1 |
| `kenney_food_kit` | 200 | 34.545 | 3.857.164 | 200 `colormap` JPEG q85 512² | CC0-1.0 | ×1.0 |
| `cooking_assets` | 130 | 121.637 | 4.592.764 | 130 `cook_ramp` **PNG 256×1** (755 B) | **`unverified`** (lisans metni bekliyor) | ×0.05 |
| **Toplam** | **433** | **199.977** | **10.941.808** | **330 gömülü (2 benzersiz, 1.564.950 B)** | 2 CC0 + 1 pending | — |

- **`cooking_assets` ayrıntıları:** 130 modelin tümü `kitchen/` altında; 121.637 üçgen (2 decimation sonrası), 150 materyal (148 dokulu + 2 düz: `electric_oven`, `rice_cooker`), 33 kaynak `BLEND` materyal sözleşme gereği opak (alfa 1) yapıldı (cam/bardak/parlak cihazlar; manifestte `sourceAlphaMode`), dokulularda `roughnessFactor 1.0`, düzlerde 0.775 + sRGB `baseColorFactor`. Tüm kaynak görseller aynı 256×1 RGB PNG rampa (sha256 `eba4c31150db…`): JPEG'e çevrilmeden paylaşılan `cook_ramp` **PNG** olarak gömüldü (`manifest.sharedTextures.cook_ramp`), örnekleyici doğrusal + repeat (9729/9729/10497). Ölçek ×0.05 (buzdolabı 1,664 m, ocak 0,66 m, bira bardağı 0,14 m); çok köklü sahneler tek kök + tek mesh'e birleştirildi; yükseklikler 0,002–1,664 m; `BOTTOM_CENTER`.
- **Ad çakışmaları (37 = 26 legacy + 11 yeni):** Mevcut 303 modelin id'leri değişmedi. CA ile 11 yeni çakışma (`chopsticks`, `cutting_board`, `fork`, `glass`, `mug`, `pan`, `pizza_cutter`, `plate_rectangle`, `rolling_pin`, `spoon`, `whisk`) yalnız CA tarafında `ca_` öneki alır; `frying_pan` üç pakette: `uf_frying_pan`, `kf_frying_pan`, `ca_frying_pan`. `renamedIds` = `{collisions, legacy, new, prefixes, mapping}`. 22 Sketchfab sonekli kopya semantik içerik hash'iyle (geometri + normal + UV + indeks + materyal + doku) karşılaştırıldı; hepsi farklı → hiçbiri atılmadı (`_2`/`_3`/`_4` olarak korundu, `excluded.count = 0`).
- **Decimation (2 model):** `mesh_strainer` 23.786 → **11.800** (oran 0,4961); `strainer` 12.512 → **11.799** (oran 0,9430). Blender 4.2 `Decimate` COLLAPSE + triangulate (`tools/newpacks/blender_decimate.py`, hedef 11.800); çalışma çıktıları `%TEMP%\opencode\newpacks\work\decimated\cooking_assets\` (`summary.json`: `before=36298 after=23599`). Manifestte `decimated: true`, `sourceTriangles`, `decimateRatio`; `verify_packs.py` `sourceTriangles`'ı orijinal kaynak GLB'den, üretilen GLB'yi decimated work GLB'sinden doğrular.
- **Bütçe:** 433/433 uyumlu (≤ 12.000 üçgen, ≤ 512 px, ≤ 6 MiB CPU); en büyük GLB/üçgen/CPU `kitchen/mesh_strainer.glb` (457.104 B / 11.800 ▲ / 2.549.824 B); `maxTris` `kitchen/` 11.800, `food/` 1.498.
- **Lisans metni bekleyen paketler (kapsamda; 31.12.2026 kullanıcı kararıyla 280 model oyun + APK'da, §43 — kullanıcı lisans metinlerini bulup yükleyecek):**

| Paket | Model | Durum |
|---|---:|---|
| `cooking_assets` | 130 | Hazır (Faz 1), `unverified` — lisans metni bekliyor; oyun + APK'da (§43) |
| `furniture` | 23 | Faz 2'de hazırlandı, `unverified` — lisans metni bekliyor; oyun + APK'da (§43) |
| `outdoor_decorations` | 52 | Faz 4'te hazırlandı, `unverified` — lisans metni bekliyor; oyun + APK'da (§43) |
| `survival_kit` | 43 | Faz 4'te hazırlandı, `unverified` — lisans metni bekliyor; oyun + APK'da (§43) |
| `survival_pack` | 32 | Faz 4'te hazırlandı, `unverified` — lisans metni bekliyor; oyun + APK'da (§43) |

- **Dal / birleştirme:** `codex/avlu-newpacks-faz1-ca` → `main` merge + `origin/main` push. Sonraki adım: AI Studio Faz 1 entegrasyonu (APK'ya lisansı doğrulanmış 303 CC0 model; `cooking_assets` lisans teyidinden sonra); OpenCode Faz 2 hazırlığı (`ultimate_furniture` 20 + `ultimate_house_interior` 123 + lisansı bekleyen `furniture` 23 → `furniture/`, `bathroom/`, `interior/`).

---

## 42. Faz 2+3+4 — 9 paketlik hazır GLB teslimi (443 GLB) + doku ikinci parti (40 dosya) (31.12.2026, OpenCode)

- **Kapsam:** Kullanıcı talimatı (*"Her şey dahil edilsin. Lisansı olmayanlar da dahil edilsin ancak lisansı net değil denerek ham dosya isimleri kategori içerisinde listelensin."*) gereği kalan **9 paket** tek turda (`run_packs.ps1 -Phase faz2`) hazırlandı: `ultimate_house_interior` 122 (`Drawer_4` boş sahne → `excluded`), `ultimate_furniture` 20, `furniture` 23 (`unverified`), `farm_buildings` 13, `medieval_village` 44, `fantasy_props_megakit` 94, `outdoor_decorations` 52 (`unverified`), `survival_kit` 43 (`unverified`), `survival_pack` 32 (`unverified`) → **+443 GLB / 26.082.716 B**; birleşik katalog **876 GLB / 37.024.524 B (35,31 MiB)**, 636.505 üçgen. **Faz 1'in 433 id'si/dosyası değişmedi** (manifest kayıtları birebir korundu). Oyun kodu, kataloglar, `avlu_models/` ve renderer **değiştirilmedi**; entegrasyon AI Studio'ya aittir. `model_sources/` APK'ya girmez.
- **Değişen/yeni dosyalar:**
  - `model_sources/prepared_packs_2026_12/` — `furniture/` 43, `bathroom/` 11, `interior/` 111, `buildings/` 23, `decor/` 52, `props/` 203 (443 yeni GLB); `manifest.json` (876 kayıt; `renamedIds.phase1/phase2`, `pendingLicenses` + `rawFilesByCategory`, `sharedTextures` 6, `excluded` 1, `totals`), yeni `RAW_FILES.md` (5 lisanssız paketin ham dosya listesi, kategori bazında), `VERIFY_REPORT.txt` (`ERRORS: 0`), `README.md` (yeniden yazıldı), `licenses/` +5 CC0 metni (`farm_buildings`, `medieval_village`, `ultimate_furniture`, `ultimate_house_interior`, `fantasy_props_megakit_License.txt` → toplam 7).
  - `texture_sources/` — ikinci parti **40 JPEG** kopyalandı (wood +34, walls +4, metals +1, tiles +1 → **76 dosya**, `totalBytes: 75.245.702`); `manifest.json` 76 girdi (mevcut 36 girdi bayt bayt aynı, PS formatı/BOM yok/CRLF korundu); `README.md` güncellendi.
  - `tools/newpacks/` — `prepare_packs.py` (`--phase faz2`: 9 paket prefix/ölçek/lisans tabloları, `classify_faz2` 8 alt kategori, çoklu doku materyali + `COLOR_0` bake, `collect_textures` extra dokular, `LICENSE_FILE` eşlemesi, faz1-manifest birleştirmesi, `RAW_FILES.md` + birleşik README), `verify_packs.py` (faz1+faz2: 12 paket/8 kategori/ölçek override/`COLOR_0`+çoklu doku+sampler/çakışma eşleme/pending lisans/`RAW_FILES.md` kontrolleri), `run_packs.ps1` (`-Phase faz2` dalı: blend work GLB yeniden kullanımı, faz2'de decimation yok), `blender_export_static.py` (boş sahne atlama + çok düğümlü renk).
  - `.gitignore` — `__pycache__/` + `*.pyc` eklendi.
  - Belgeler: `docs/AVLU-YENI-PAKETLER-PLANI.md` (Durum, §4 faz 2-4 TAMAMLANDI, §6, §7, §8.2), `AVLU_ASSETS.md` §9 + §14, `AVLU_GORSEL_GELISTIRME_README.md` §15, `model_sources/README.md` + 7 paket README'si (yeni), `texture_sources/README.md`.
- **Kategori dağılımı (birleşik):** `food/` 236, `kitchen/` 197 (Faz 1) + `furniture/` 43, `bathroom/` 11, `interior/` 111 (Faz 2) + `buildings/` 23 (Faz 3) + `decor/` 52, `props/` 203 (Faz 4) = **876**. Alt kategori kuralları: UHI `Bathroom_*` → `bathroom/`, geri kalanı → `interior/`; UF+furniture → `furniture/`; farm+MV bina → `buildings/`; MV prop+fantasy+sk+sp → `props/`; outdoor → `decor/`.
- **Ölçek (kilitli):** UHI ×0.5 (temel 7 id ×1.0 override: chair/desk/night_stand/office_chair/stool/table/table2); UF ×0.5; furniture/farm_buildings/fantasy/outdoor ×1.0; MV bina ×1.0 / prop ×3.0; survival_kit ×3.0; survival_pack ×0.15. Faz2 dağılımı {0.5: 135, 1.0: 199, 0.15: 32, 3.0: 77}; yükseklikler 0,002–14,643 m (ağaç), çadır 3,73 m, balta 0,49 m, yel değirmeni 11,20 m.
- **Ad çakışmaları (32):** faz1 id'leri korunur; çakışan faz2 tarafı paket öneki alır (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`) — 24 faz2-içi + 11 faz1'e karşı (`bag`/`barrel`/`knife`/`cup` vb.); 63 önekli id, faz1 id'leriyle sıfır örtüşme. Sketchfab sonekli kopyalar (od/sk/sp) içerik-hash'te farklı → sıfır eleme.
- **Fantasy:** 5 paylaşılan trim dokusu 2048/4096² → 512² JPEG q85 (lineer + repeat; `manifest.sharedTextures.fpm_*`); `COLOR_0` float32 VEC4 korundu (shader `vColor × uModelTint × texel` çarpımı oyun kodunda doğrulandı); `Chest_Wood` bind pozu statik (skin/anim atıldı); 94 glTF işi harici buffer'dan birleştirildi.
- **Doku ikinci parti:** `Avlu ham` kökündeki 40 JPEG (`*_diff_1k.jpg` ahşap/kabuk/parke/veneer 33 + Metal010, PaintedWood007C, Plastic013A, Plastic_worn003/010, Porcelain001, Wallpaper002A) aile klasörlerine kopyalandı; kare olmayan 2 dosya manifestte işaretli (`jolcham_oak_bark_01` 1024×2048, `wood_cabinet_worn_long` 1024×512); 40 dosyanın tamamı `licenseState: unverified` — lisans metni kullanıcı tarafından sağlanana kadar APK'ya alınmaz.
- **Lisans durumu:** CC0 doğrulanan 7 paket (597 kaynak model / 596 GLB); **`unverified` 5 paket / 280 model** (`cooking_assets` 130, `furniture` 23, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) — ham dosya isimleri `RAW_FILES.md` + `manifest.pendingLicenses` listelerinde. (O tarihte APK'ya alınmıyordu; **31.12.2026 kullanıcı kararıyla 280 model oyun + APK'ya dahil edildi, §43**; kayıtlar `unverified` bayrağını korur.) 40 yeni doku de `unverified`.
- **Doğrulama (çalıştırılan):** `run_packs.ps1 -Phase faz2` → 6 blend paketi work GLB yeniden kullanımı (122/20/23/13/10/34); `AVLU_NP_START phase=faz2 jobs=443 textures=5 excluded=1`; `AVLU_NP_DONE models=876 (faz1=433 faz2=443) bytes=37024524 tris=636505 collisions2=32 excluded=1`; `verify_packs.py` → **876/876 GLB doğrulandı, `ERRORS: 0`** (876/876 kaynak çapraz kontrolü; 8 kategori sayısı; ölçek override'ları; `COLOR_0`/çoklu doku/sampler; faz1+faz2 çakışma eşlemeleri 37+32; 7 CC0 + 5 pending; `RAW_FILES.md`; `excluded=1`). Doku manifesti Python ile doğrulandı: 76 girdi, disk↔manifest birebir (74 JPG + 2 yaprak PNG), 3 dosyada sha256+bayt spot kontrolü, BOM yok, Türkçe karakterler korunuyor. **Android derlemesi/testleri ve emülatör görsel kontrolü yapılmadı** (oyun kodu değişmedi; entegrasyon AI Studio'da).
- **Yarım kalan işler / engeller (31.12.2026 itibarıyla; güncelleme 01.01.2027):** OpenCode varlık hazırlık hattında bekleyen iş yok. Bekleyenler: (1) **kullanıcı** — 5 `unverified` paketin (280 model) + 76 `texture_sources/` dokusunun lisans metinleri (o tarihte 40 ikinci parti olarak eklendi); (2) **AI Studio** — 876 GLB katalog/test entegrasyonu (o tarihte APK'ya yalnız CC0 596 model planlanıyordu; 31.12.2026 kararıyla 280 bekleyen model oyun + APK'da, §43; ayrıca 142 CC0 model §44'te entegre edildi, kalan 454 CC0 model bekliyor), `texture_sources/` 76 dokunun G2 işlenmesi, emülatör görsel/FPS doğrulamaları; (3) önceki devirlerden — 8 doku slotu, 17 aktif `unverified` doku lisansı, `cat`/`chicken` + el eşyası GLB'leri, G11/G12 onayı. Bu turdaki eksikler: hiçbiri (tüm planlanan çıktılar üretildi ve doğrulandı).
- **Dal / birleştirme:** `codex/avlu-newpacks-faz2` → `main` merge `5d4b53d` + `origin/main` push (Faz 2 teslimi, bu turdaki iş akışıyla tamamlandı). **Kullanıcı talimatı (31.12.2026) sonrası: bundan sonraki her push/merge kullanıcı onayı gerektirir** (§3 protokolü). Sonraki adım: AI Studio entegrasyonu (o tarihte APK'ya yalnız lisansı doğrulanmış CC0 596 model + lisans teyitli dokular planlanıyordu; **31.12.2026 kullanıcı kararıyla 280 bekleyen model oyun + APK'ya alındı, §43**); kullanıcı lisans metinlerini yükleyince ilgili varlıkların `unverified` kayıtları güncellenir.

---

## 43. Bekleyen Lisans Paketlerinin Oyun Entegrasyonu — 280 Model APK'da, Lisans Bayrağı Korundu (31.12.2026, OpenCode)

- **Kullanıcı kararı (31.12.2026):** *"devam et yarım kaldı"* bağlamında 5 `unverified` paketin (280 model) **oyuna ve APK'ya dahil edilmesi** onaylandı. Bu, önceki *"unverified lisans teyit edilene kadar APK'ya girmez"* kuralını (§41/§42) **yalnızca bu paketler için değiştirir**; lisans metni hâlâ bekliyor ve tüm kayıtlarda (`manifest.pendingLicenses`, `RAW_FILES.md`, `AVLU_ASSETS.md`, `PendingPackCatalog`) `unverified` bayrağı korunuyor. Kalan 596 CC0 hazır model (gıda/mobilya/iç mekân/yapı/dekor) bu turda entegre edilmedi — AI Studio'ya ait.
- **Varlık teslimi:** 280 hazır GLB (`model_sources/prepared_packs_2026_12/` — `cooking_assets` 130, `furniture` 23, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32) `app/src/main/assets/avlu_models/` altına baz adıyla kopyalandı → kök GLB **76 → 356** (aktor GLB'leri dahil toplam **426**). Sıfır ad çakışması; tüm bekleyen modeller metre ölçekli + `BOTTOM_CENTER` grounded (minY=0) hazırlandığından runtime yeniden ölçekleme yok (`targetHeightMeters = null`).
- **Tek doğruluk kaynağı:** Yeni `app/src/main/java/com/example/data/model/PendingPackCatalog.kt` — 280 `PendingPackRecord` (Türkçe ad, paket, oyun kategorisi/alt kategorisi, model kategorisi, hazırlık sınırları, üçgen sayısı, yürünebilirlik + çarpışma yarı-eksenleri, emoji/maliyet/isı, oyun kataloğu bayrağı, açıklama) + yardımcı API (`zoneForProp`, `isWalkableProp`, `halfExtentsFor`, `topHeightFor`, `idsIn`, `capabilityFor`, `gardenAccessories`, `placeablePropDefs`). Yeni `ui/farm3d/PendingPackModelSpecs.kt` bu kayıtlardan 280 `ExternalModelSpec` türetir (TREE/FOLIAGE/ROCK/FURNITURE/PROP kategorileri, kar maskesi, rüzgâr sallanması, simetrik ayak izi; `allowMaterialTint=false` — lisansı doğrulanmadan doku renklendirme yok, `allowProceduralFallback=true`).
- **Katalog bağlamaları:**
  - `Farm3DModelCatalog.entries` +280 spec (**146 → 426**; statik sahne spec'leri **76 → 356**); `Farm3DGltfManifest.budgetForCategory` PROP/FURNITURE **5.000 → 12.000** üçgen (rendeler 10,5k), FOLIAGE **1.500 → 2.000** (çiçek 1,6k) — CPU/doku bütçeleri değişmedi.
  - `FarmLifeCatalog.placeableProps` +279 (`PendingPackCatalog.placeablePropDefs()`, hepsi `sheet="custom"`, col/row −1 → guard'sız `nature`/`furniture` sheet dilimlerinden kaçınır); 10 dekor kategori seti `idsIn(...)` ile genişletildi (nature trees/plants/rocks, garden furniture/pots/lighting/utility, house living/kitchen/bedroom) → dekor menüleri bekleyen props'ları otomatik listeler.
  - `GardenCatalog.accessories` +279 (`spriteCol/Row = -1`, DECOR sheet dilimi guard'ı atlar); `FarmSpriteManager.loadCoreInternal` customIds +279 → prosedürel ikonlar.
  - `ModelCustomizationCatalog.capabilityForDecor` bekleyen kancası: genel "Dekor"/"Ağaç" fallback'i yerine gerçek Türkçe ad + hazırlık sınırları + `UNIFORM_ONLY` + kategoriye göre malzeme bölgeleri (ağaç→AHŞAP, kaya→TAŞ, bitki→YÜZEY, mobilya→AHŞAP/KUMAŞ/METAL, mutfak→METAL/PLASTİK/YÜZEY).
  - `Farm3DMath.allowedZonesForProp`: ev kategorisi bekleyen props (mutfak 130 + salon 19 + yatak odası 4) yalnız `"house"`; doğa/bahçe props'ları `"garden"`. `decorCollisionBox`: yürünebilir bekleyen props (yassı çini/tabak/merdane, tüm FOLIAGE, alçak kayalar, ince mutfak gereçleri, `floor`) → `null`; katı props'lar hazırlık yarı-eksenleriyle (+ ağaç gövdeleri min(en,der)×0,16 → [0,30; 0,55]).
  - `Farm3DRenderer.decorTopHeightEstimate`: bekleyen props'lar gerçek hazırlık yükseklikleriyle (od_tree 14,64 m kırpılmaz). `Farm3DPropModels.buildDecorProp`: bekleyen props'lar için kategori biçimli jenerik prosedürel fallback (ağaç→gövde+taj, bitki→ellipsoid, kaya→ellipsoid, mobilya/diğer→kutu) — meşe fallback'ine düşme yok.
- **`coffee_table` istisnası:** Mobilya paketinin `coffee_table` id'si mevcut prosedürel oyun prop'u (`coffee_table`, ev içi dekor) ile çakışır. Oyun prop'u değişmeden korundu; paket GLB'si yalnız `fur_coffee_table` model spec takma adıyla (`avlu_models/coffee_table.glb`) ve `inGameCatalog=false` kaydıyla exist eder — oyun kataloglarına eklenmez.
- **Testler:** Yeni `Farm3DNewPacksTest` (8 test: 280 varlık/spec/pending-provenance, politika bayrakları + bütçe denetimi, katalog tekilliği + sheet guard'ları, dekor kategori yönlendirmesi, açık Türkçe yetenekler, bölgeler, çarpışma/yürünebilirlik, prosedürel fallback). Güncellenen: `Farm3DActorCatalogTest` (426 spec), `Farm3DG4Part2CropsTest` (356 statik model, önbellek testi yeniden adlandırıldı), `NatureTextureCatalogTest` (23 ağaç / 20 bitki / 20 kaya), `Farm3DG4Part2NatureTest` (önbellek testi yeniden adlandırıldı). Bekleyen 280 model `TesterGardenSeed`'e **toplu eklenmedi** (dekor menülerinden yerleştirilebilirler).
- **Doğrulama (çalıştırılan, 31.12.2026, OpenCode):**
  - `./gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --no-daemon` → **BUILD SUCCESSFUL**.
  - Hedefli testler: `Farm3DNewPacksTest` (8/8), `NatureTextureCatalogTest` (4/4), `Farm3DActorCatalogTest` (11/11), `G8CatalogAuditTest` (3/3), `Farm3DG4Part2CropsTest` (4/4), `Farm3DG4NaturePackTest` (8/8), `Farm3DG4Part2NatureTest` (7/7) → hepsi geçti.
  - Tam suite: `./gradlew :app:testDebugUnitTest --no-daemon` → **BUILD SUCCESSFUL**, **`SUITES=36 TESTS=267 FAIL=0 ERR=0 SKIP=0`**.
  - `./gradlew :app:assembleDebug --no-daemon` → **BUILD SUCCESSFUL**; APK envanteri doğrulandı: `assets/avlu_models/*.glb` = **426** (146 mevcut + 280 bekleyen).
  - Önbellek: 356 statik model 96 MiB CPU LRU'buna **sıfır tahliye** ile sığıyor (test assert'i; bekleyen partinin çözülmüş CPU ≈ 42 MiB).
  - **Emülatör/gerçek cihaz görsel kontrolü yapılmadı** (ADB erişimi yok).
- **Lisans durumu (değişmedi):** 280 model `unverified` — `model_sources/prepared_packs_2026_12/manifest.json` `pendingLicenses` + `RAW_FILES.md` listeleri, paket README'leri ve `AVLU_ASSETS.md` kaydında lisans metni bekleyen olarak işaretli. Lisans metinleri kullanıcı tarafından sağlanınca (veya teyit edilemeyince) ilgili kayıtlar güncellenecek.
- **Dal / birleştirme:** `codex/avlu-pending-packs-integration` (main `7818935` üstünde). **Commit/merge/push kullanıcı onayını bekliyor** (§3 protokolü; kullanıcı onayı olmadan main'e push/merge yok).

## 44. 142 CC0 Mobilya/Banyo/İç Mekân GLB + Hibrit Değişim + El Araçları GLB + 76/76 G2 Doku (31.12.2026, AI Studio)

- **Onaylı kapsam (kullanıcı kararları):**
  1. **142 CC0 1.0 model** (`ultimate_furniture` 20 + `ultimate_house_interior` 122: `bathroom/` 11 + `interior/` 111) oyuna ve kataloğa entegre edildi. Kalan 454 CC0 model (`food/`, `kitchen/`, `buildings/`, `props/`) sonraki aşamada işlenecek.
  2. **Hibrit görsel değişim:** Eşleşen **24 mevcut mobilya/dekor** GLB ile çiziliyor (`visualReplacementMap`: `double_bed→bed_double`, `cozy_sofa→sofa2`, `patio_sofa_set→couch_medium1`, `lounge_set→sofa3`, `bathtub→bathroom_bathtub`, `toilet→bathroom_toilet`, `bathroom_sink→bathroom_sink`, `bathroom_mirror→bathroom_mirror1`, `wardrobe→ufn_closet`, `study_desk→desk`, `dining_table→table2`, `kitchen_chair→ufn_chair`, `fireplace→fireplace`, `bookshelf→bookshelf`, `retro_fridge→kitchen_fridge`, `nightstand→night_stand`, `floor_lamp→light_stand1`, `lamp_post→light_stand2`, `bench→od_bench`, `sleep_mat→bedroll`, `gazebo→od_gazebo`, `rug_living→carpet_1`, `rug_bedroom→carpet_2`, `rug_bathroom→carpet_round`). Etkileşim ID'leri, Firestore verisi, çarpışmalar, dinamik su/ateş/yorgan/lamba/TV/buzdolabı efektleri ve modüler `kitchen_counter`/`kitchen_bar`/`curtain`/`tv_stand`/`coffee_table` korundu. Yön/boy hizalaması (`visualReplacementTransforms`) hem çizime hem `buildWorldPickMesh` seçimine uygulanır.
  3. **Eldeki GLB araçlar:** **7 el aracı** (`axe→axe`, `pickaxe→pickaxe`, `shovel→sk_shovel`, `chef_knife→chef_knife`, `ladle→laddle`, `cup→od_cup_tea`, `meal_plate→plate_oval`) `Farm3DGltfGpuStore.drawInstanceWithMatrix` + `tryQueueHeldToolGlb` üzerinden karakter el soketlerine bağlandı; yüklenmemiş/eksik araçlarda prosedürel `buildHeldProp` fallback'i çalışır.
  4. **76/76 G2 doku işleme (`tools/g2_process_all.py`):** `texture_sources/` altındaki tüm **76 ham kaynak** `texture_sources/processed_g2/<aile>/<stem>.webp` (256×256, dikişsiz `maxEdgeDiff=0`, nötr gri, kayıpsız WebP, toplam `2.672.788 B`) ve `manifest_g2.json` (`licenseState: unverified`) olarak işlendi. Aktif `app/src/main/assets/avlu_textures/` atlası **22/30 → 30/30** tam dolu slota çıktı (`8×4 = 2048×1024 = 8 MiB VRAM`): 8 eksik slot dolduruldu (`wood`, `painted_wood`, `metal`, `ceramic`, `wallpaper`, `wood_cathedral`, `wood_pine`, `plastic`), 2 slot yükseltildi (`plaster`, `fabric`).
- **Uygulanan kod değişiklikleri:**
  - Yeni `InteriorCc0PackCatalog.kt` (142 kayıt, 139 yeni oyun prop'u; çakışan `bathroom_sink`/`bookshelf`/`fireplace` yalnız spec).
  - Yeni `InteriorCc0ModelSpecs.kt` (142 `ExternalModelSpec`, 24 `visualReplacementMap`, 11 `visualReplacementTransforms`, 10 `dynamicOverlayProps`, 7 `heldToolModelMap`).
  - Bağlanan dosyalar: `Farm3DModelCatalog.kt`, `FarmLifeCatalog.kt`, `GardenCatalog.kt`, `FarmSpriteManager.kt`, `ModelCustomizationCatalog.kt`, `Farm3DMath.kt`, `Farm3DPropModels.kt`, `Farm3DGltfGpuStore.kt` (`drawInstanceWithMatrix`, tek paylaşımlı `stagingByteBuf` ve doku trim'i), `Farm3DRenderer.kt` (`tryQueueHeldToolGlb`, `activeHeldToolDraws`, `visualTransformFor`, `topHeightFor`; açılışta 498 statik GLB yerine yalnız çekirdek karakter/kıyafet/hayvan + 7 el aracı ön-yüklendi, yerleşik sahne modelleri isteğe bağlı yüklenir), `Farm3DGltfCache.kt` (`DEFAULT_MAX_MEMORY_BYTES = 48 MiB`), `AndroidManifest.xml` (`android:largeHeap="true"`).
  - Yeni test: `InteriorCc0AndToolsTest.kt` (4/4 — `48 MiB` mobil önbellek üst sınırı dahil). Güncellenen testler: `Farm3DTextureAtlasTest.kt` (30/30 tile), `Farm3DActorCatalogTest.kt` (568 toplam spec), `Farm3DG4Part2CropsTest.kt` (498 statik spec, testte açık `128 MiB`), `Farm3DG4NaturePackTest.kt` ve `Farm3DG4Part2NatureTest.kt`.
- **Doğrulama (31.12.2026, AI Studio):**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=37 TESTS=271 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` → **Build succeeded**.
  - Toplam GLB envanteri: **498 kök + 70 G5–G7 aktör = 568 GLB**.
  - **OOM düzeltmesi:** Emülatörde açılışta tüm 498 statik GLB'nin aynı anda çözümlenip `192 MiB` heap sınırını doldurarak `Farm3DGltfGpuStore.ensureTexturesUploaded` içinde `OutOfMemoryError` vermesi, açılış ön-yüklemesini yalnızca çekirdek aktör/el araçlarıyla sınırlayarak, `DEFAULT_MAX_MEMORY_BYTES`'ı `48 MiB` seviyesinde tutarak, tek tekrar kullanılabilir `DirectByteBuffer` kullanarak ve `android:largeHeap="true"` ekleyerek giderildi.
- **Lisans durumu (değişmedi):** 142 yeni model **CC0-1.0** (`licenses/ultimate_furniture`, `ultimate_house_interior`). `texture_sources/` altındaki tüm **76 kaynak doku** ve aktif atlasa alınan 10 yeni/güncel WebP **`unverified`** olarak işaretli kalmaya devam eder.

---

## 45. Orman ve Katalog Çam Çeşitlendirmesi + Eski Prosedürel Çamların Kaldırılması (31.12.2026, AI Studio)

- **Kapsam:** Mevcut 2 hazır çam GLB'si (`pine_tree_1.glb` Kızılçam, `pine_tree_5.glb` İnce Orman Çamı) boyut, gövde/taç oranı, yatay aynalama (`flipX`), hafif X/Z eğimi ve iğne/kabuk renk tonu varyasyonlarıyla çeşitlendirildi; Batı Ormanı'ndaki 13 çam ağacı (`ft_*`, `species == "pine"`) bu modellerle değiştirildi ve eski konili prosedürel çam modelleri kaldırıldı.
- **Uygulanan değişiklikler:**
  - Yeni `PineVarietyCatalog.kt`: Batı Ormanı için deterministik `pine_tree_1` / `pine_tree_5` seçimi, bağımsız `scaleY` (`×0,91–1,13`) ve `scaleXZ` (`×0,87–1,10`), `flipX`, 6 iğne tonu (mevsimsel kış donu adaptasyonlu) + 4 kabuk tonu; ayrıca Doğa → Ağaçlar kataloğuna 4 yeni varyant (`pine_tree_silver` Mavi Ladin Çamı, `pine_tree_emerald` Karaçam Ağacı, `pine_tree_alpine` Dağ Çamı, `pine_tree_dwarf` Bodur Fıstık Çamı).
  - `Farm3DGltfGpuStore.kt`: `drawInstance` ve `buildWorldPickMesh` için `leanXDeg`/`leanZDeg` desteği (orman eğimi ve kesilme/devrilme animasyonu) ve yalnız yaprak/iğne primitiflerine (`MASK` / `Leaves_*`) etki eden `foliageTint` (gövde `Bark_NormalTree` doğal rengini korur).
  - `Farm3DWorldModels.kt` & `Farm3DPropModels.kt`: Eski konili/saçaklı orman çamı blokları ve `buildPineTreeFallback` tamamen silindi; GLB yüklenirken geçici kompakt stand-in (`buildPineLoadingStandIn`) bırakıldı.
  - `Farm3DRenderer.kt`: `pine_tree_1` ve `pine_tree_5` başlangıç ön-yüklemesine alındı; orman çamları (normal, büyüyen ve devrilen) gölge, `FarmPickMesh` tıklama/kesme ve `minDrawDistanceMeters = 58f` uzaklık korumasıyla bağlandı.
  - `InteriorCc0ModelSpecs.kt`, `FarmLifeCatalog.kt`, `GardenCatalog.kt`, `ModelCustomizationCatalog.kt`, `Farm3DMath.kt`: 4 yeni katalog çamının görsel yönlendirmesi (çift `assetPath` olmadan), özelleştirme yetenekleri ve gövde çarpışmaları eklendi.
- **Doğrulama (31.12.2026, AI Studio):**
  - Yeni/güncel testler: `PineVarietyCatalogTest` (3/3), `NatureTextureCatalogTest` (4/4 — 27 ağaç).
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`274/274` test geçti, 0 hata**.
  - `compile_applet` → **Build succeeded**.

---

## 46. Tüm Eski Prosedürel Ağaç ve Çalıların Hazır GLB'lerle Değiştirilmesi & Çeşitlendirilmesi (31.12.2026, AI Studio)

- **Kapsam:** Çamlardan (§45) sonra Batı Ormanı'ndaki kalan tüm yapraklı ağaçlar (`11` meşe), orman altı çalılıkları (`9` çalı/eğrelti) ve avlu/mağazadaki eski prosedürel ağaçlar ile çalılar (`oak_tree`, `cypress_tree`, `tree_cherry`, `tree_lemon`, `tree_peach`, `blossom_bush`) hazır CC0 GLB modellerine geçirildi; boyut, gövde/taç oranı, döndürme, aynalama ve yaprak/çiçek/meyve renk tonlarıyla çeşitlendirildi ve eski küme-ağaç prosedürel kurucuları silindi.
- **Uygulanan değişiklikler:**
  - Yeni `NatureVarietyCatalog.kt`: Batı Ormanı'ndaki 11 `"oak"` ağacı `5` yapraklı GLB (`common_tree_3`, `common_tree_5`, `maple_tree`, `birch_tree`, `twisted_tree_3`) arasında, orman altı örtüsü (`forestUndergrowthBushes`) ise `5` çalı/eğrelti GLB'si (`bush_common`, `bush_common_flowers`, `flowering_bush`, `leafy_bush`, `fern_1`) arasında rastgele/deterministik boyut, eğim/yön (`yaw`), aynalama (`flipX`), gövde/yaprak/çiçek tonu ve mevsim adaptasyonuyla dağıtıldı.
  - Mağaza/avlu mirası ve yeni çeşitler: `oak_tree→common_tree_5`, `cypress_tree→pine_tree_5` (ince uzun oran + büyüme ölçeği), `blossom_bush→bush_common_flowers`, `tree_cherry→apple_1..4`/`apple_harvested` (bahar pembe çiçek & parlak kiraz tonu), `tree_lemon→orange_1..4`/`orange_harvested` (limon sarısı meyve & canlı yeşil taç), `tree_peach→orange_1..4`/`orange_harvested` (şeftali meyvesi & bahar çiçeği tonu) bağlandı. Ayrıca kataloğa `6` yeni çeşit eklendi (`oak_tree_ancient` Anıt Meşe, `maple_tree_golden` Altın Akçaağaç, `birch_tree_silver` Gümüş Yapraklı Huş, `bush_rose` Gül Çalısı, `bush_lavender` Mor Çiçekli Çalı, `bush_boxwood` Şimşir Çalısı) — çift `assetPath` olmadan.
  - `Farm3DGltfGpuStore.kt`: Çiçek ve meyve materyallerini (`Flowers`, `DarkRed`, `Orange`) yapraklardan (`alphaMode=MASK` dahil) ayıran `accentTint` desteği eklendi.
  - `Farm3DWorldModels.kt` & `Farm3DPropModels.kt`: `drawOakCanopy`, prosedürel orman çalılıkları, `buildTree`, `buildCypressTree`, `buildBlossomBush` ve eski ağır prosedürel ağaç/çalı fallback'leri kaldırıldı; yalnızca GLB yüklenene kadar kullanılan kompakt stand-in geometrileri (`buildDeciduousTreeLoadingStandIn`, `buildBushLoadingStandIn`, `buildCypressLoadingStandIn`, `buildDeadTreeLoadingStandIn`) bırakıldı.
  - `InteriorCc0ModelSpecs.kt`, `Farm3DModelCatalog.kt`, `Farm3DRenderer.kt`, `FarmLifeCatalog.kt`, `GardenCatalog.kt`, `ModelCustomizationCatalog.kt`, `Farm3DMath.kt`: Orman yapraklı/çalı ön-yüklemesi, 58 m çizim sınırı, gölge, seçilebilir pick mesh, sahne içi büyüme/meyve aşaması yönlendirmesi ve gövde/çalı çarpışmaları bağlandı.
- **Doğrulama (31.12.2026, AI Studio):**
  - Yeni/güncel testler: `NatureVarietyCatalogTest` (4/4), `Farm3DG4Part2CropsTest` (4/4), `NatureTextureCatalogTest` (4/4 — 30 ağaç, 23 bitki).
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=39 TESTS=278 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` → **Build succeeded**.

---

## 47. Banyo ve Duş İçin Google Play Creator Program Uyumlu Havlu, Köpük ve Duş Spreyi İyileştirmesi (31.12.2026, AI Studio)

- **Politika uyumu (`play-creator-track-policy`):** Tamamen çıplak/mayosuz vücut gösterimi Google Play Creator Program'ın PG-13 içerik kuralları gereği yasak olduğundan, ilk istekte uyumlu alternatif uygulandı ve kullanıcıya takip mesajında onay seçeneği sunuldu.
- **Uygulanan değişiklikler:**
  - `Farm3DSkinnedActorRenderer.kt`: `ResolvedActorSockets` yapısına `chest`, `upperChest` ve `leftShoulder` soketleri eklendi.
  - `Farm3DActorModels.kt`: İskeletli GLB karakterler (`buildSkinnedBathTowelAndSuds`) ve prosedürel yedek çizim için siyah süper kahraman mayosu görüntüsünü örten, vücut eğimi ve beden ölçeğiyle uyumlu krem/turkuaz spa bornoz-havlu sarımı (`bath` ve `step_out_tub` durumlarına göre kadın göğüs-kalça sarımı + omuz havlusu/sabun köpüğü, erkek bel havlusu + boyun havlusu) eklendi.
  - `Farm3DPropModels.kt` & `Farm3DRenderer.kt`: Küvet doluyken yoğun köpük kümesi (`22` baloncuk), aktif `shower_head` altından süzülen duş suyu damlacıkları (`buildShowerSprayDynamic`), ve aktif banyo/duş sırasında `bath` + `steam` parçacıkları bağlandı.
  - `Farm3DActorCatalogTest.kt`: Yeni banyo soketleri, kadın/erkek havlu geometrisi ve aktif `shower_head` sprey testleri eklendi.
- **Doğrulama (31.12.2026, AI Studio):**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=39 TESTS=278 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` → **Build succeeded**.

---

## 48. Havlu Yerine Asgari PG-13 Köpük Örtüsü Güncellemesi (31.12.2026, AI Studio)

- **Kapsam:** Kullanıcının talebi üzerine banyo ve duş (`bath`, `step_out_tub`) sırasındaki tüm havlu ve mayo katmanları kaldırılarak yalnızca Google Play Creator Program PG-13 alt sınırına denk gelen bölgelerde yoğun sabun köpüğü örtüsüne geçildi.
- **Uygulanan değişiklikler:**
  - `Farm3DActorModels.kt` (`buildSkinnedBathTowelAndSuds` & prosedürel `isBathing` dalı): Havlu/bornoz geometrisi tamamen kaldırıldı; `addFoamBandRing` ile kadın karakterlerde yalnızca göğüs ve kalça/kasık bölgeleri, erkek karakterlerde ise yalnızca kalça/kasık bölgesi çok katmanlı inci beyazı köpük bulutuyla kapatıldı (omuzlar, karın/bel, erkek üst gövdesi, kollar ve bacaklar doğal ten bırakıldı).
  - `Farm3DActorCatalogTest.kt`: Kadın göğüs+kalça köpüğü ve erkek kalça köpüğü hacim/geometri kontrolleri güncellendi.
- **Doğrulama (31.12.2026, AI Studio):**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=39 TESTS=278 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` → **Build succeeded**.

---

## 49. Banyo Sırasında Gömülü Koyu Mayo İzlerinin Çalışma Zamanında Temizlenmesi (01.01.2027, AI Studio)

- **Kapsam:** Diskteki orijinal GLB varlıklarını değiştirmeden ve PG-13 sabun köpüğü örtüsünü (`buildSkinnedBathTowelAndSuds` + prosedürel köpük halkaları) koruyarak, banyo/duş sırasında gömülü karakter dokusundaki koyu süper kahraman mayo/askı/yaka çizgilerinin köpüğün altından ve kenarlarından görünmesi tamamen giderildi.
- **Uygulanan değişiklikler:**
  - `Farm3DGltfGpuStore.kt`: `sanitizeBathSkinRgba` (yüz/göz/dudak UV bölgesine dokunmadan koyu mayo pikselleri ve 2 px kenar halesini çevre ten renginden doldurup 3 geçişli yumuşatma uygular) ve tembel olarak yüklenip `releaseAll`/`trimUnused`/`onContextLost` ile temizlenen `ensureBathSkinTextureUploaded` eklendi.
  - `Farm3DActorCatalog.kt` & `Farm3DSkinnedActorRenderer.kt` & `Farm3DRenderer.kt`: `CharacterAppearance.isBathing` ve `SkinnedDrawPrimitive.sanitizeBathSkin` eklendi; banyo dokusu yalnızca `isBathing == true` iken `MI_Superhero_*` gövde materyallerine bağlandı.
  - `Farm3DActorCatalogTest.kt`: `body_female` ve `body_male` üzerinde yüz piksellerinin korunduğu ve yüz dışında sıfır koyu mayo pikseli kaldığı, giyinik karakterlerde bu bayrağın kapalı olduğu testlerle doğrulandı.
- **Doğrulama (01.01.2027, AI Studio):**
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=39 TESTS=278 FAIL=0 ERR=0 SKIP=0`**.
  - `compile_applet` → **Build succeeded**.

---

## 50. Firestore Veri Modeli, Sorgu/Batch Optimizasyonu, Sayfalama ve Güvenlik Kuralları Sertleştirmesi (01.01.2027, AI Studio)

- **Kapsam:** Firestore şeması, sorgu sınırları, imleç tabanlı sayfalama (**50 sohbet, 50 mesaj, 50 arama** + "Daha fazla yükle"), atomik toplu yazmalar/transaction'lar ve sıkılaştırılmış güvenlik kuralları (ortak odalarda tüm üyeler düzenleyebilir / herhangi bir üye mesaj silebilir, kişisel veriler sahip özelinde, tepkiler yalnızca `reactions[uid]` anahtarında).
- **Uygulanan değişiklikler:**
  - `firestore.indexes.json`, `firebase.json`, `firebase-blueprint.json`: 5 bileşik indeks (`chats`, `messages`, `calls` ×2, `gardenPlots`) tanımlandı ve şema aktif alanlarla eşitlendi.
  - `firestore.rules`: `isValidSha256Hex`, `isChatMember`, `matchesChatMembersAfter`, `isValidReactionUpdate` ve `isValidMemberChange` eklendi; `resource == null` açıkları kapatıldı; 60 alanlı `chats` dokümanlarının 1000 ifade sınırına takılmaması için `isValidChat` ve `isValidChatUpdate` alt fonksiyonlara ayrıldı.
  - `AvluRepository.kt`: `FirestorePage<T>` ile `observeChatsPage`/`fetchOlderChats`, `observeMessagesPage`/`fetchOlderMessages`, `observeCallsPage`/`fetchOlderCalls`; sınırlı bahçe dinleyicileri (`256/500/50/100`); `saveProfileAndPhone`, `ensureStarterCourtyardChat`, `updateSharedChatTheme`, `sendMessage`, `deleteMessage`, `syncPetRoutine` ve `updateWeatherAndAutoWater` için `WriteBatch`; ekin/hayvan/hasat işlemleri için `runTransaction`; `toggleReaction` için tek alan güncellemesi; `resetChatMessages` ve `deleteChat` için `deleteQueryInBatches`.
  - `MainViewModel.kt`, `ConversationViewModel.kt`, `ChatsListScreen.kt`, `CallsScreen.kt`, `ConversationScreen.kt`, `MainActivity.kt`: canlı ilk 50 + eski sayfalar birleştirilip "Daha fazla yükle" düğmeleri bağlandı; eski mesajlar yüklenirken alta sıçrama `LaunchedEffect(latestMessageId)` ile engellendi.
  - `firestore.test.js`: 13 teste çıkarıldı (atomik başlangıç batch'i, üye yönetimi, tepki izolasyonu, üye silme, SHA-256 `phoneIndex`, dışarıdan müdahale engeli, sıralı/sayfalı sorgular).
- **Doğrulama ve canlı dağıtım (01.01.2027, AI Studio):**
  - `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` → **13/13 pass**; 60 alanlı tam sohbet stres testi → **`FULL_CHAT_STRESS_OK`**.
  - `compile_applet` → **Build succeeded**.
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=39 TESTS=278 FAIL=0`**.
  - **`firestore.rules` canlıya deploy edildi:** `rpc_action fax.DeployRules` → `{}`.
  - **`firestore.indexes.json` deploy engeli:** `firebase deploy --only firestore:indexes --project gen-lang-client-0975383836` → HTTP `403` (`roles/serviceusage.serviceUsageConsumer` eksik). Kullanıcı yetkili bir ortamdan bu komutu çalıştırarak 5 bileşik indeksi yüklemeli.

---

## 51. Helium Paketi: 3D Karakter/Araç, Mevsimsel Yaprak Döngüsü, Orman Devirme, Duvar/Çit Çekirdeği ve At/Hayvan Fiziği (01.01.2027, AI Studio / Helium)

- **Kapsam:** Kullanıcı talimatındaki kalıcı Helium/Hydrogen ayrımına göre derin 3D, skinning, shader, çarpışma ve durum makinesi değişiklikleri tamamlandı; katalog/varsayılan model geri getirme ve UI preset cilası Hydrogen'e bırakılarak işlem **duraklatıldı**. §49 ve §50 korundu; `firestore.rules` değişikliği gerekmedi (`forestCutData` negatif zaman damgası ve `houseWallsData` opsiyonel `|style` alanı mevcut kurallarla uyumlu).
- **Tamamlanan Helium maddeleri:**
  1. **Karakter kolları (`Farm3DSkinnedActorRenderer.kt`):** `buildOccludedJointMask` içinde `coverSleeves` -> `coverUpperArms` / `coverForearms` olarak ayrıldı; `male_peasant` kısa kol altında önkol ve eller görünür bırakıldı.
  2. **El soketi tutuşları (`InteriorCc0ModelSpecs.kt`):** `axe`, `pickaxe`, `shovel`, `chef_knife`, `ladle` ofsetleri avuç içine oturacak şekilde yeniden kalibre edildi.
  3. **Sulama ibriği (`Farm3DActorModels.kt`, `Farm3DRenderer.kt`):** `watering_can` geometrisi/akış efekti güçlendirildi; `resolveHeldPropName` ile `water_crop`, `water`, `fill_corner_bowl` eylemleri hem kendinde hem partnerde `hasWaterBucket` ve hareket kontrolünün önüne alındı.
  4. **Banyo köpüğü temizliği (`Farm3DActorModels.kt`):** Eski bel/sırt saran `addFoamBandRing` kaldırıldı; hem iskeletli hem prosedürel banyo yolunda yalnızca ön yüz PG-13 `addFrontFoamCluster` kullanıldı.
  5. **Mevsimsel yaprak rengi ve dökülme döngüsü (`NatureVarietyCatalog.kt`, `Farm3DGltfGpuStore.kt`, `Farm3DRenderer.kt`):** `maple_tree_golden` ilkbahar/yazda yeşil, yalnızca sonbaharda sıcak altın-kırmızı tonuna geçer; yaprak döken ağaç ve çalılar `seasonalLeafDensity`/`forestBushLeafDensity` ile sonbaharda seyrelir (`0.46–0.48`), kışın yapraksız kalır (`0f`), baharda büyür (`0.66–0.78`), yazın tam olur (`1f`). Herdem yeşil türler (`pine_*`, `cypress_tree`, `bush_boxwood`, `fern_1`) `1f` sabit kalır.
  6. **Ağaç silkeleme sarsıntısı (`Farm3DRenderer.kt`):** `harvest_tree` sırasında `2.65f` yakındaki ağaç örneklerinde sönümlü `shakeLeanX`/`shakeLeanZ` dal/taç salınımı eklendi.
  7. **Orman ağaçları, 2 aşamalı devirme, kütük, 8 m el arabası menzili ve odunluk yanı park (`Farm3DMath.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`, `FarmInteractionGeometry.kt`, `GardenExpansionActions.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`):** Orman ağaç ölçekleri `1.00..1.74` aralığına büyütüldü; kesim süresi (`2700..6300ms`) ve odun verimi (`3..7`, yığın üst sınırı `8`) boyuta göre ölçeklendi. İlk kesim ağacı devirir (`fellForestTree`, `forestCutData[id] = -nowMs`), devrik gövdeye tıklayınca oduna kesilir; kütük boyutu yeni modellere küçültüldü. `WHEELBARROW_LOAD_RANGE` `5.0f` -> `8.0f` artırıldı. Boşaltmada `findWoodshedUnloadSpot` el arabasını odunluğun veya çitlerin içine girmeden yan tarafa park eder.
  8. **Duvar arkası etkileşim engeli (`Farm3DMath.kt`, `GardenScreen.kt`):** `isLineBlockedByWall` (Liang-Barsky) ile `DecorHit` ve `PetHit` dolu duvar arkasından engellendi; açık kapı ve alçak çit/çalı çit etkileşimi engellemez.
  9. **Doğrusal çit / bahçe duvarı / çalı çit çekirdeği (`FarmExpansionModels.kt`, `FarmWallGeometry.kt`, `Farm3DMath.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`, `GardenExpansionActions.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`):** `BuildToolMode` içine `FENCE_WOOD`, `GARDEN_WALL`, `HEDGE_FENCE` ve `HouseWallSegment.style` eklendi; duvar çeker gibi doğrusal sürükleme/önizleme/birleştirme desteklenir, iç mekân beton/çatı/kat yüksekliği flood-fill hesaplarından hariç tutulur.
  10. **At sürüşü & hayvan çarpışma/avlu kuralı (`Farm3DMath.kt`, `Farm3DRenderer.kt`, `GardenScreen.kt`):** Ata binili zemin dokunuşları `ride_horse` hareketine yönlendirildi; otonom hayvanlar duvar/nesne çarpışmasında eksen kaydırmasıyla durur; `canHorseEnterDestination` atın çatılı ev içine girmesini engellerken iç duvarlı/çatısız açık avluya geçişe izin verir.
- **Doğrulama (01.01.2027, Helium):**
  - `compile_applet` → **Build succeeded**.
  - Güncellenen testler: `NatureVarietyCatalogTest.kt` & `PineVarietyCatalogTest.kt` (büyütülmüş orman ölçek aralığı), `FarmInteractionGeometryTest.kt` (`8.0f` el arabası menzili).
  - Yeni test suite: `HeliumCoreMechanicsTest.kt` (8 test: `male_peasant` kol/el maskesi, `watering_can` önceliği, ön yüz köpük ışın kontrolü, mevsimsel yaprak yoğunluğu & akçaağaç tonu, dış engel encode/decode & flood-fill dışlaması, duvar LOS engeli, orman devirme/park yardımcıları, at açık avlu kuralı).
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=40 TESTS=286 FAIL=0 ERR=0 SKIP=0`**.
- **Hydrogen devir listesi (TAMAMLANDI → §52):**
  1. Eski buzdolabı modelini varsayılan olarak geri getir, yeni `kitchen_fridge` modelini katalogda bırak.
  2. Eski lavabo modelini varsayılan olarak geri getir (`kitchen_sink` / `bathroom_sink`).
  3. Eski banyo küveti + köpüklü su modelini varsayılan olarak geri getir, yeni `bathroom_bathtub` modelini katalogda bırak.
  4. Helium'un doğrusal çit/bahçe duvarı/çalı çit sistemi üzerine ek stil presetleri, katalog etiketleri, ikonlar ve ufak UI cilası ekle.
  5. Bu katalog değişikliklerine ait test ve doküman kayıtlarını güncelle.

---

## 52. Hydrogen Paketi: Klasik Buzdolabı/Lavabo/Küvet Varsayılanları ve Doğrusal Çit/Duvar/Çalı Preset Cilası (01.01.2027, AI Studio / Hydrogen)

- **Kapsam:** §51'de Hydrogen'e devredilen 5 maddelik katalog, varsayılan prosedürel model dönüşü ve doğrusal dış bariyer preset/UI cilası paketi eksiksiz tamamlandı. §49, §50 ve §51 korundu.
- **Uygulanan değişiklikler:**
  1. **Varsayılan prosedürel modellerin geri getirilmesi & modern GLB seçeneklerinin korunması (`InteriorCc0ModelSpecs.kt`, `Farm3DModelCatalog.kt`, `InteriorCc0PackCatalog.kt`):**
     - `proceduralDefaultIds = setOf("retro_fridge", "bathroom_sink", "bathtub")` eklendi; `visualReplacementMap` `24 → 21` girdiye düşürülerek `retro_fridge`, `bathroom_sink` ve `bathtub` için GLB eşlemesi kaldırıldı (`dynamicOverlayProps` 7 girdi).
     - `Farm3DModelCatalog.decorSpecForState(...)` girişinde `proceduralDefaultIds` erken `null` dönüşü eklendi; böylece oyuk porselen lavabo + su (`buildBathroomSink`), yarı saydam su + 22 köpük kabarcığı + ördekli ayaklı küvet (`buildBathtub`) ve animasyonlu kapılı retro buzdolabı (`buildRetroFridgeProp` / `buildRetroFridgeDoorDynamic`) doğrudan varsayılan olarak çizilir. Parametrik `kitchen_counter` korundu.
     - Yeni CC0 GLB modeller `Modern Küvet` (`bathroom_bathtub`) ve `Modern Buzdolabı` (`kitchen_fridge`) Türkçe etiketleriyle `inGameCatalog = true` olarak katalogda bırakıldı (`142` toplam / `139` oyun kataloğu kaydı korundu).
  2. **Doğrusal çit / bahçe duvarı / çalı çit presetleri & mevsimsel çalılar (`FarmExpansionModels.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`):**
     - `BuildToolMode` içine `FENCE_WHITE("fence_white", "Beyaz Çit")`, `FENCE_IRON("fence_iron", "Ferforje Çit")` ve `HEDGE_FLOWER("hedge_flower", "Çiçekli Çit")` eklendi (`FENCE_WOOD` → `"Ahşap Çit"`).
     - `HouseWallSegment.SUPPORTED_STYLES` 7 stile genişletildi; `OUTDOOR_BARRIER_PRESETS`, `barrierStyleLabel` ve `barrierLabel` eklendi; doğal yükseklikler (`fence_white = 0.98f`, `fence_iron = 1.18f`, `hedge_flower = 1.25f`) tanımlandı.
     - `Farm3DWorldModels.buildCustomWallsAndFloors(..., season = snap.season)` içine beyaz kazıklı çit, taş kaideli ferforje çit ve mevsimsel renklere/kış dökülmesine uyup kış dışında çiçek açan `hedge_flower` 3D geometrisi eklendi.
  3. **Düzenleme araç çubuğu & canlı stil değiştirici (`GardenExpansionActions.kt`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`):**
     - `GardenViewModel.setOutdoorBarrierStyle` eklendi ve `setWallHeight` seçili dış bariyer için `0.6f..2.2f` aralığına serbest bırakıldı.
     - `BuildToolsOverlayBar` (`BuildCategory.STRUCTURE`) tüm 6 dış bariyer çipi, Material 3 ikonları (`Icons.Rounded.LocalFlorist` dahil), `testTag` etiketleri ve bariyere özel Türkçe maliyet/kullanım ipuçlarıyla güncellendi.
     - Seçili dış bariyer düzenlemesinde `StructureEditTransformBar` üzerinde doğrudan yatay preset değiştirme şeridi (`barrier_style_<id>`) açıldı.
- **Doğrulama (01.01.2027, Hydrogen):**
  - `compile_applet` → **Build succeeded**.
  - Güncellenen test: `InteriorCc0AndToolsTest.kt` (`21` görsel değiştirme, `proceduralDefaultIds` null çözümlemesi, `kitchen_fridge` = `"Modern Buzdolabı"` & `bathroom_bathtub` = `"Modern Küvet"` kontrolleri).
  - Yeni test suite: `HydrogenCatalogAndFencesTest.kt` (2 Robolectric testi: prosedürel buzdolabı/lavabo/küvet su+köpük+ördek mesh doğrulaması + katalog korunumu; tüm 6 doğrusal bariyer presetinin encode/decode, 3D mesh üretimi, beton flood-fill/LOS izolasyonu ve `hedge_flower` bahar/kış farkı).
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=41 TESTS=288 FAIL=0 ERR=0 SKIP=0`**.

---

## 53. Duvar Kenarı Etkileşimi & Kapıdan Oda İçi Erişim Düzeltmesi (01.01.2027, AI Studio / Hydrogen)

- **Kapsam:** Kullanıcı geri bildirimi üzerine `"duvarın arkasındaki eşya/hayvan"` kuralı düzeltildi. Oyuncu evin dışında veya başka bir odada dururken iç mekândaki nesne/hayvanlara tıkladığında artık peşinen engellenmez; açık kapı/merdiven varsa içeriden yürür. Buna karşılık duvar kenarındaki bir eşyanın etkileşim noktası duvarın dış/karşı tarafına itiliyorsa veya oda tamamen kapalıysa karakter evin dışına çıkıp duvarın arkasından etkileşime geçmeden işlem baştan (veya varışta geometri değiştiyse varış anında) reddedilir.
- **Uygulanan değişiklikler:**
  1. **Hedef tarafı ankraj & yol doğrulama (`Farm3DMath.kt`):**
     - `isLineBlockedByWall`: duvar dibine yaslı eşyaların (`retro_fridge`, `double_bed`, `bathroom_sink`, `toilet`, perde/dolap) oda içindeki etkileşim noktalarında kendini bloklamaması için yakın mesafe eşiği `0.14f` ve segment kesişim aralığı `[0.05f, 0.88f]` olarak ayarlandı; canlı `hw_*` duvarları varken `staticNonHouseWalls` temel alınarak eski varsayılan kapı/duvar hayaletlerinin müdahalesi önlendi.
     - `ReachableAnchorResult` ve `resolveReachableTargetAnchor`: aday etkileşim noktalarını duvar/2. kat zeminine göre kısıtladıktan sonra hedefle aynı duvar tarafında kaldığını (`!isLineBlockedByWall`), `findPathTwoFloors` ile iki kat arasında geçerli kapı/merdiven rotası bulunduğunu, varış sapmasının `<= 0.65f` olduğunu ve varış noktasından hedefe görüş hattının duvarla kesilmediğini doğrular; radyal hedeflerde açık açılara otomatik geçiş yapar.
  2. **Dokunma, baloncuk & varış korumaları (`GardenScreen.kt`):**
     - `DecorHit` ve `PetHit` içindeki ön `isLineBlockedByWall` engelleri kaldırıldı; dışarıdan dokunulan iç eşyalarda baloncuk/yürüme akışı kapılardan içeri yönlendirilir.
     - `resolveTargetAnchor`, `resolveDecorAnchor`, `decorMultiSideStandAnchors` ve `rejectWallBlockedInteraction` yardımcıları eklendi; çok taraflı mobilyalar (`double_bed`, `cozy_sofa`, `dining_table`, `coffee_table`, `kitchen_bar` tabureleri) açık oda tarafını seçer.
     - `handleBubbleAction`, `handleFurnitureInteraction`, `PetMessHit` ve ocak/tezgâh yemek hazırlama (`onCookRecipe` / `onCook`) akışları `resolveDecorAnchor` / `resolveTargetAnchor` ile bağlandı; `walkAndRunAtArrival` (`blockedFromHere` kontrolü dahil) ve `onAvatarWalked` varış anında hedef dünya koordinatına son duvar kontrolü uygular.
- **Doğrulama (01.01.2027, Hydrogen):**
  - `compile_applet` → **Build succeeded**.
  - `HydrogenCatalogAndFencesTest.kt`: `doorwayCrossRoomAnchorResolvesWhileSealedOrWallBlockedSideRejectsBeforeWalking` testi eklendi (açık kapıdan ev içi buzdolabına erişim, mühürlü odada yürümeden ret, Batı duvarına yaslı yatakta açık Doğu kenarının seçimi, duvara dönük tek önlü buzdolabının reddi, açık/kapalı odada hayvan erişimi ve 2. kat merdiven doğrulaması).
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL**, **`SUITES=41 TESTS=289 FAIL=0 ERR=0 SKIP=0`**.

---

## 54. Bekleyen Lisans Paketleri Dokümantasyon Senkronizasyonu + Güncel HEAD Doğrulaması (01.01.2027, OpenCode)

- **Amaç ve kullanıcı kararı:** §43'te 5 `unverified` paketin 280 modeli kullanıcı kararıyla oyun + APK'ya alınmıştı; ancak `origin/main` üzerindeki AI Studio çalışmalarından (§44–§53) sonra birçok belge, üretici betik ve `manifest.json` notu hâlâ eski *"lisans teyidine kadar APK'ya alınmaz"* kuralını anlatıyordu. Bu turda **yalnız bu 280 model** için geçerli kullanıcı kararı tüm kayıtlara işlendi: **280 model oyun + APK'da kalır, `unverified` / `pendingLicenses` bayrağı korunur, lisans metni hâlâ bekler.** Diğer lisansı doğrulanmamış varlıklar (ör. 76 `texture_sources/` dokusu) bu istisnanın dışındadır.
- **Senkronize edilen belgeler ve betikler:**
  - `model_sources/prepared_packs_2026_12/`: `README.md` (kullanıcı kararı + güncel APK envanteri 568 GLB), `RAW_FILES.md` (başlık notu), `VERIFY_REPORT.txt` (lisans özeti ve 5 pending satırı), `manifest.json` (yalnız 5 `pendingLicenses` girdisinin `note` + `reason` metinleri; `license: "unverified"`, `models`, `rawFilesByCategory` ve tüm model kayıtları değişmedi — 876 kayıt / 5 pending paket doğrulandı).
  - `tools/newpacks/`: `prepare_packs.py` (pending lisans notu, faz1+birleşik README/RAW_FILES üretici metinleri, `reason`), `verify_packs.py` (rapor satırları), `run_packs.ps1` (yorum ve WARN metni) — üretim mantığı ve doğrulama kontrolleri değişmedi; yalnız metinler kullanıcı kararına uyarlandı.
  - `model_sources/README.md` ve 5 bekleyen paket README'si (`cooking_assets`, `furniture`, `outdoor_decorations`, `survival_kit`, `survival_pack`): `unverified` lisans notu korunarak 280 modelin oyun + APK'da olduğu yazıldı.
  - `docs/AVLU-YENI-PAKETLER-PLANI.md` (durum, özet, APK boyutu notu, faz 4, AI Studio görev 7, açık kararlar, §8.1/§8.2 güncelleme notları), `AVLU_ASSETS.md` §11/§13/§14, `AVLU_GORSEL_GELISTIRME_README.md` §10, `AVLU_PROGRESS.md` (§1 güncel durum, §4 aktif devir notu, §39/§41/§42 tarihsel notlar, bu §54).
- **Kod durumu:** Entegrasyon kodu (`PendingPackCatalog.kt`, `PendingPackModelSpecs.kt`, `Farm3DModelCatalog.kt`, `Farm3DPropModels.kt`, katalog/çarpışma/renderer bağlantıları, `Farm3DNewPacksTest.kt`) ve §44–§53 değişiklikleri **değiştirilmedi**. 280 bekleyen model `TesterGardenSeed`'e eklenmedi; dekor kataloglarından yerleştirilebilir. `coffee_table` takma adı (`fur_coffee_table`, `inGameCatalog=false`) korunur.
- **Güncel HEAD ve APK envanteri:** Çalışma dalı `codex/avlu-pending-packs-integration`, `origin/main` ile aynı ağaçta **`c99d14d`** (`c99d14d` ← `d85a97b` ← `c6ecdba` [§43 merge] ← `980fc37`). APK içindeki `assets/avlu_models/*.glb`: **568** = **498 kök statik** (76 önceki + 142 CC0 iç mekân + 280 bekleyen) + **70 aktör** (G5–G7). Bekleyen 280 model APK'dadır; lisans kayıtları `unverified`'dır.
- **Doğrulama (gerçekten çalıştırılan, 01.01.2027, `c99d14d` üzerinde):**
  - Git bash `run_full.sh` → `./gradlew --no-daemon --no-configuration-cache :app:assembleDebug :app:testDebugUnitTest` → **`GRADLE_EXIT=0`**, **BUILD SUCCESSFUL** (4 dk 44 sn; `assembleDebug` ve `testDebugUnitTest` ve bağımlı derleme görevleri dahil).
  - Test XML toplamı: **`SUITES=41 TESTS=289 FAIL=0 ERR=0 SKIP=0`**.
  - APK zip envanteri: `assets/avlu_models/*.glb` = **568** (kök 498, yuvalanmış 70); 280 bekleyen model sayımı önceki §43 kapsamıyla uyumlu.
  - Doküman/veri kontrolü: Blender gömülü Python ile `manifest.json` JSON ayrıştırma (876 model, 5 pending paket, güncel `note`/`reason`) ve `prepare_packs.py` / `verify_packs.py` sözdizimi (`ast.parse`) doğrulandı.
  - **Çalıştırılmayanlar:** `verify_packs.py` tam GLB/source çapraz doğrulaması yeniden çalıştırılmadı (GLB ve manifest verisi değişmedi; yalnız `note`/`reason` metni değişti; son tam doğrulama §42'de `876/876, ERRORS: 0` idi). Emülatör/gerçek cihaz görsel kontrolü yapılmadı (ADB/emülatör erişimi yok).
- **Dal / birleştirme:** `codex/avlu-pending-packs-integration` üzerinde `c99d14d` tabanlı yerel commit olarak kaydedildi; **push/merge yapılmadı** — kullanıcı onayı bekliyor (§3 protokolü). `main` dalına onaysız push/merge yapılmaz.

---

## 55. Yeni Paket Faz 1 — Kapı/Pencere Açılış Stilleri Entegrasyonu (01.01.2027, OpenCode)

- **Amaç:** `docs/AVLU-YENI-PAKETLER-PLANI.md` §9 Faz 1 kapsamındaki 21 CC0 kapı/pencere modelini (`ultimate_furniture` 3 kapı + `ultimate_house_interior` 10 kapı + 8 pencere) inşa modu duvar açıklığı **stili** olarak entegre etmek. Varsayılan `""` stili mevcut parametrik kapı/pencere modelini korur (geriye dönük uyumluluk).
- **Yeni dosyalar:**
  - `app/src/main/java/com/example/data/model/OpeningStyleCatalog.kt`: 21 stil (13 kapı, 8 pencere); her stil için tür, Türkçe etiket, GLB `modelId`, gerçek model ölçüleri (`InteriorCc0PackCatalog` kayıtlarından), kanat sayısı (`door_double` = 2). `validStyleId(kind, id)` yanlış tür/bilinmeyen stil için `""` döner.
  - `app/src/main/java/com/example/ui/screens/OpeningStyleCustomizeControls.kt`: Özelleştirme çubuğunda "Klasik" + türün GLB stilleri pill satırı; seçim `ModelCustomizationCatalog.withOpeningStyle` ile uygulanır.
  - `app/src/test/java/com/example/OpeningStyleCatalogLogicTest.kt`: Açılış stili saf mantık testleri (21 stil kapsamı + GLB spec doğrulaması, `os=` token round-trip + yanlış tür reddi + `wid` koruma, stilli açıklık doğal ölçü çözümü); **düz JUnit** olarak tutulur (Robolectric/Conscrypt gerektirmez) — ortam engeline bağımsız çalışır.
- **Değiştirilen dosyalar:**
  - `ModelCustomizationCatalog.kt`: `ModelCustomSpec`'e `openingStyle` alanı (son constructor parametresi); `encode` `os=<stil>` token'ı; `decode` güvenli+bilinen stil token'ı kabul eder; `isDefault` stili içerir; `clampedTo` tür eşleşmeyen stili temizler. `capabilityForOpening(kind, styleId)` stil doğal ölçülerini kullanır. `withOpeningStyle(raw, kind, styleId)` ölçekleri 1'e sıflar, `wid`/malzeme korur. `applyOpeningDraft` ve `resolvedOpeningDimensions` stil-farkındalıklı cap kullanır. `openingStyleIdFor(opening)` yardımcı.
  - `InteriorCc0PackCatalog.kt`: `decorCatalogRecords()` = `gameRecords` minus `OpeningStyleCatalog.allIds`; `gardenAccessories()` ve `placeablePropDefs()` bu filtrelenmiş listeden üretir. 21 stil statik dekor kataloglarından çıkarılır; `gameRecords` 139 sayısı ve `house` bölgesi korunur.
  - `GardenExpansionActions.kt`: `addOpeningToWall(..., styleId: String = "")` yeni açıklamaya stil tohumlar (pencere `wid` üretimi korunur).
  - `FarmWardrobeAndBubbles.kt`: `BuildToolsOverlayBar`'a `selectedOpeningStyle` / `onSelectOpeningStyle` parametreleri; ADD_DOOR/ADD_WINDOW modunda stil pill satırı; mod geçişinde tür eşleşmiyorsa stil sıfırlanır; ipucu metni stil etiketini gösterir.
  - `GardenScreen.kt`: `selectedOpeningStyle` state; `onAddWallOpeningAtTap` doğrulanmış stili geçirir; `BuildToolsOverlayBar` çağrısı stil parametrelerini bağlar; `GardenCustomizeBarHost` Opening oturumlarında stil satırı + stil aktifken bilgi notu gösterir; `resetCustomize` stili varsayılan parametrik görünüme döndürür (`wid` korunur).
  - `Farm3DRenderer.kt`: `OpeningGltfDraw` listesi + `tryQueueOpeningGlb` (kapı menteşe dönüşü `p*100°`, çift kapı kanat başına primitive bölme, pencere tek panel dış kenardan `outwardSign` yönünde); GLB yüklenene kadar parametrik fallback; `activeOpeningDraws` tüm reset noktalarında temizlenir; GLB pass koşuluna/`ensureUploaded`/`activeModelIdsScratch`'a eklenir; `drawInstanceWithMatrix` ile çizilir.
  - `Farm3DGltfGpuStore.kt`: `drawInstanceWithMatrix`'e `primitiveIndices: IntArray? = null` filtresi (çift kapı kanat ayrımı için).
  - `FarmCustomizeHandles.kt`: Opening oturumunda stil-farkındalıklı `capabilityForOpening` çağrısı.
  - `InteriorCc0AndToolsTest.kt`: Önceki turda bu Robolectric sınıfına eklenen 3 açılış stili testi **saf mantık olduğu için düz `OpeningStyleCatalogLogicTest` sınıfına taşındı** (orphan import'lar kaldırıldı; test sınıfı 4 teste indi). Mevcut katalog testi (`allNewGamePropsAreUniqueInCatalogsWithZonesCollisionsAndLabels`) stil ID'leri için statik katalog üyeliği reddini doğrulamaya devam eder.
  - `docs/AVLU-YENI-PAKETLER-PLANI.md`: §9 Faz 1 kapsam sayısı 13 kapı + 8 pencere = 21 olarak düzeltildi; reset özelleştirme ifadesi güncellendi.
- **Derleme durumu:** `:app:assembleDebug` → **BUILD SUCCESSFUL** (yeniden çalıştırıldı; APK `app-debug.apk` = **67.005.639 bayt**, baseline 65.491.009'dan Faz 1 koduyla büyüdü). 568 GLB envanteri değişmedi — stiller mevcut GLB'leri yeniden kullanır.
- **Test durumu (Faz 1 mantığı doğrulandı + bilinen ortam engeli):** Faz 1 saf mantığı **düz JUnit ile doğrulandı**: `./gradlew --no-daemon --no-configuration-cache :app:testDebugUnitTest --tests com.example.OpeningStyleCatalogLogicTest` → **BUILD SUCCESSFUL**, `OpeningStyleCatalogLogicTest` **3/3 test geçti** (`tests=3 failures=0 errors=0 skipped=0`). Tam `:app:testDebugUnitTest` yine **tüm Robolectric sınıflarında** (ilgisiz `Farm3DActorCatalogTest` dahil) `java.lang.UnsatisfiedLinkError: no conscrypt_openjdk_jni-windows-x86_64` ile çökmektedir; hata `AndroidTestEnvironment.setUpApplicationState` → Conscrypt OpenSSL provider native kütüphane yüklenmesinde gerçekleşir, kod değişiklikleriyle ilgisi yoktur (Conscrypt/Robolectric bağımlılık zinciri + JVM/OS ortamı kaynaklıdır; §54'te aynı komut 41 suite / 289 test / 0 hata vermişti). Saf mantık testleri Robolectric gerektirmediği için bu engelden bağımsız geçti; diğer Robolectric sınıflarının tam suite çalışması ortam Conscrypt sorunu giderildiğinde yeniden alınmalıdır.
- **Dal / birleştirme:** §55 değişiklikleri `codex/avlu-pending-packs-integration` üzerinde (`8c3faa2` taban) `8b25480` commit'i olarak kaydedildi; kullanıcı onayıyla (01.01.2027) **`main`'e `--no-ff` merge `80f8b1e` + `origin/main` push edildi**. Sonraki fazlar için her push/merge yine kullanıcı onayı gerektirir (§3 protokolü).

## 56. Conscrypt Test Ortam Düzeltmesi — Tam Unit Test Suite'i Yeşile Alındı (01.01.2027, OpenCode)

- **Sorun (§55 devamı):** Tam `:app:testDebugUnitTest`, tüm Robolectric sınıflarında `java.lang.UnsatisfiedLinkError: no conscrypt_openjdk_jni-windows-x86_64` ile çöküyordu. Kök neden: Conscrypt 2.5.2'nin Windows x86_64 native kütüphanesi (`conscrypt_openjdk_jni-windows-x86_64.dll`; jar içinde `META-INF/native/` altında mevcut, 2.744.832 bayt) bu JDK 21 / Windows ortamında yüklenince JVM hard-crash veriyor — doğrudan `System.load` denemesi `0xC0000409` (STATUS_STACK_BUFFER_OVERRUN) ile çözüyor; Conscrypt yükleyicisi de kaynağı bulamadığı durumda `UnsatisfiedLinkError`'a düşüyor. Robolectric 4.16.1 `ConscryptMode` varsayılanı Windows x86_64'te **ON** (`ConscryptModeConfigurer.defaultValue` yalnızca Mac aarch64'te OFF döner), bu yüzden her Robolectric suite `AndroidTestEnvironment.setUpApplicationState` → `new OpenSSLProvider()` sırasında çöküyordu.
- **Analiz:** Uygulama kodunda (`app/src/main`) Conscrypt/OpenSSLProvider/`Security.*Provider` kullanımı yok (grep ile doğrulandı); birim testler oyun mantığı/katalog/render testleri olduğu için Conscrypt sağlayıcısını gerektirmiyor. Robolectric `ConscryptMode`'u resmi olarak OFF yapmayı destekler: `robolectric.properties` anahtarı `conscryptMode` (`SingleValueConfigurer.propertyName` = annotation adının ilk harfi küçültülmüşü), değer `valueFrom` ile enum adına case-insensitive eşleşir (`off` → `Mode.OFF`).
- **Çözüm:** `app/src/test/resources/robolectric.properties` dosyasına `conscryptMode=off` eklendi (kök neden açıklayıcı yorumla). Böylece Robolectric testleri Conscrypt native kütüphanesini hiç yüklemiyor; ortam engeli tüm suite'ten kaldırıldı. Oyun kodu / GLB envanteri / gameplay değişmedi.
- **Doğrulama:** Hedefli `--tests com.example.InteriorCc0AndToolsTest` → 4/4 geçti (crash yok). Tam `./gradlew --no-daemon --no-configuration-cache :app:testDebugUnitTest` → **BUILD SUCCESSFUL**, **SUITES=42 TESTS=292 FAIL=0 ERR=0 SKIP=0 (ALL GREEN)** — §54 baseline (41 suite / 289 test) + yeni `OpeningStyleCatalogLogicTest` (3 test) ile tam örtüşüyor.
- **Not / takip:** Bu düzeltme test ortamını Conscrypt'siz çalıştırır; Conscrypt'i gerçekten yüklenebilir hale getirmek (uyumlu JDK/Conscrypt sürümü veya ortam değişikliği) ayrı bir iştir ve yalnızca birim testlerin Conscrypt sağlayıcı gerektirdiği bir durumda gündeme gelmelidir (şu an gereksinim yok). Bu oturumda JDK 21 dışında kurulu JDK yoktu ve web araması kullanılamadı.
- **Dal / birleştirme:** Değişiklikler `codex/avlu-conscrypt-test-fix` dalında (`80f8b1e` taban) `f3fd5d5` commit'i; kullanıcı onayıyla (01.01.2027) **`main`'e `--no-ff` merge `6a51c85` + `origin/main` push edildi**.

## 57. Yeni Paket Faz 2 — Öğe Bazlı Açılabilir Cihaz/Kapak/Çekmece/Lamba/Perde Dinamikleri (02.01.2027, OpenCode)

- **Amaç:** `docs/AVLU-YENI-PAKETLER-PLANI.md` §9 Faz 2 kapsamı — global `ChatRoom.fridgeOpen` bayrağının yerini öğe bazlı `ChatRoom.openPropIds` (dekor örnek kimliği) listesi alırken `retro_fridge` eski global akışıyla geriye dönük uyumlu kalır; GLB cihaz kapakları, çekmeceler, kutu kapakları, perdeler ve lambalar açılıp kapanabilir; her öğenin etkileşim balonunda kendi aç/kapa pill'i vardır.
- **Yeni dosyalar:**
  - `app/src/main/java/com/example/data/model/OpenPropCatalog.kt`: `OpenPropKind` (DOOR / OVEN_DOOR / LID / DRAWER / CURTAIN / LAMP) + `OpenPropSpec` (kanat sayısı, menteşe yönü, salınım derecesi, kapak bölgesi oranları, kayma/glow parametreleri) + 35 spec — buzdolabı: `kitchen_fridge`/`refrigerator`; dolaplar: `ufn_closet`/`short_closet`/`closet2`/`fur_closet`/`upper_cabinet`/`kitchen_cabinet1/2`/`kitchen_cabinet_small`; fırınlar: `electric_oven`/`kitchen_oven`/`kitchen_oven_large`/`stove_oven`/`toaster_oven`; `microwave`; `cooler_box`; çekmeceler: `drawer_1/2/3/5` + `kitchen_1/2/3_drawers`; perdeler: `curtains_single`/`curtains_double`; lambalar: `light_stand1/2`, `lamp2`, `floor_lamp`, `lamp_post`. `toggleMembership` (cap 48; `openCurtainIds` deseni), `messageFor`/`bubbleLabelFor` (Türkçe), `tintHexFor` (CC0/pending katalog tonu). Perdeler `openCurtainIds` mekanizmasına yönlendirilir; `retro_fridge` katalogda YOKTUR (eski global akışta kalır); ocak üstleri (`stove`/`stovetop`) kapaksız pişirme istasyonlarıdır.
  - `app/src/main/java/com/example/ui/farm3d/OpenPropOverlayModels.kt`: runtime kapak bindirme geometrisi — koyu iç mekân paneli GLB'nin kapalı kapak yüzeyini örter; menteşeli kapak kanatları (tek/sol-sağ çift/sağ menteşe), fırın kapağı (alt menteşe + koyu cam + tutamak), kutu kapağı (arka menteşe), öne kayan çekmece yüzeyi, lamba glow küresi (gece sıcak / gündüz açık sarı). Kapalı durumda (progress ≤ 0.004) hiçbir geometri çizilmez — GLB gövdesi görünür kalır.
  - `app/src/test/java/com/example/OpenPropCatalogLogicTest.kt`: 7 **düz JUnit** testi — spec alan doğrulaması + katalog kayıt çapraz kontrolü, Faz 2 kapsam aileleri + `retro_fridge`'in eski akışta kalması, perde yönlendirmesi, `toggleMembership` ekle/kaldır/cap, mesaj/etiket, tint çözümü, `ChatRoom` varsayılanları + geriye dönük uyum.
- **Değiştirilen dosyalar:**
  - `Models.kt`: `ChatRoom.openPropIds: List<String>` (varsayılan boş; Firestore `toObject` serileştirmesi otomatik).
  - `GardenExpansionActions.kt`: `GardenViewModel.togglePropOpen` — tester modunda `mutateLocalChat`, sunucuda `updateRoomExpansionFields("openPropIds" + gardenLastAction)`.
  - `FarmExpansionModels.kt`: `resolveSingleBubbleActionKey` else dalı — `OpenPropCatalog` kapsamındaki öğeler tek eylemli hedef olarak çözümlenir (perde → `curtain_toggle`, diğerleri → `prop_toggle`).
  - `FarmWardrobeAndBubbles.kt`: `FloatingAnchoredBubbleOverlay`'e `openPropIds` parametresi; else dalında Faz 2 pill'leri (katalog Türkçe etiketleri; LAMP → Lightbulb, kapaklar → DoorFront ikonu; perde durumu `openCurtainIds`'ten okunur).
  - `GardenScreen.kt`: renderer remember anahtarı + `Farm3DSceneState` + balon `openPropIds` bağlantısı; `prop_toggle` handler (yürü + `togglePropOpen` + lambada `FarmSfx.INTERACT` / kapakta `cabinet` sesi + haptik + `targetFloor`); `togglePropOpen` import'u.
  - `Farm3DRenderer.kt`: `Farm3DSceneState.openPropIds`; `propOpenProgress` haritası (`advanceDoorProgress` animasyon + `boostFps`); statik GLB pass'inde perdeler instance listesinden atlanır (pick mesh + seçim halkası korunur) ve `queueCurtainGlbDraw` açılış pipeline'ına kuyruklanır — `curtainRodAndDrapePrimitiveIndices` primitive'leri Y-aralığı ile rod/drape ayrır, drape açıkken yukarı toplanır (scaleY `1−0.72p` + üst kenar hizası offset), `activeOpeningDraws` + `primitiveIndices` + `ensureUploaded` hattıyla çizilir; Faz 2 cihaz overlay'i `resolveWallDecor` ile duvar-mount uyumlu (upper_cabinet), boyutlar GLB `normalizedBounds` veya `resolvedDecorDimensions`; söndürülmüş lambalar `pickExteriorLamp` aday listesinden çıkarılır (Point Light 2).
- **Görsel yaklaşım notu:** hazırlık hattındaki GLB'ler (kitchen_fridge, closet2, fur_closet, kitchen_cabinet* vb.) gövde+kapak birleşik (fused) olduğundan Faz 2 kapakları plan §9 gereği **runtime bindirme çözümüyle** döner/kayar; gerçek GLB primitive bölme (ufn_closet gibi temiz ayrılmış modellerde) ayrı bir takip işidir.
- **Davranış notu:** lambalar öğe bazlıdır — `openPropIds`'te olan lamba açıktır; dokunulmamış lambalar varsayılan kapalı başlar (eskiden gece otomatik yanan dış lamba point-light davranışı öğe bazlı kontrole geçti; `lamp_post`/`floor_lamp` parametrik gece glow'u geriye dönük korunur).
- **Derleme / test durumu:** `:app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **43 suite / 299 test / 0 failure / 0 error / 0 skipped (ALL GREEN)** — §56 baseline 42/292 + yeni `OpenPropCatalogLogicTest` 7 test. Ortam notu: oturum ortasında Temp altındaki Android SDK'nın `build-tools;36.0.0` (aapt2/d8) ve `platforms;android-37.0` (build.prop) dosyaları Temp temizliğiyle kısmen silindi; cmdline-tools 13114758 (`sdkmanager --sdk_root`) ile kırık klasörler silinip yeniden kuruldu, derleme/test normal döndü.
- **Dal / birleştirme:** Faz 2 kodu `codex/avlu-phase2-openable-appliances` dalında (`6a51c85` taban) **`978028c`** + dokümantasyon **`e592fdd`** commit'leri; kullanıcı onayıyla (02.01.2027) **`main`'e `--no-ff` merge `8d3e510` + `origin/main` push edildi**. Merge sonrası main üzerinde tam suite yeniden doğrulandı (BUILD SUCCESSFUL, 33 task UP-TO-DATE — dalda test edilen ağaçla birebir aynı).

---

## 58. Duvar Çakışması, Kenetlenen Çit & Çit Kapısı, Koyun Kaçışı / Ekin Yeme ve Devrik Ağaç Düzeltmesi — Görev Ayrımı (02.01.2027, Hydrogen → Helium Devri)

- **Durum:** §3 kalıcı model ayrımı kuralı uyarınca Hydrogen kodu inceleyip görevleri **Helium (§58)** ve **Hydrogen (§59)** olarak böldü; çekirdek 3D/render/skinning/fizik/AI/bug fix paketi için **Helium**'un başlaması üzere işlem duraklatıldı. Kod dosyalarında değişiklik yapılmadı (§57 baseline: `43 suite / 299 test / 0 failure`).
- **Paket 1 — Helium (Çekirdek 3D, Fizik/Çarpışma, Skinning, AI & Durum Makinesi):**
  1. **Duvar çakışması silinmesi (`FarmWallGeometry.kt`, `GardenExpansionActions.kt`):**
     - `commitCustomWall` içinde `editableWallList(chat)` yerine ham `chat.houseWallsData` okunması, kısmi çakışmada `mergeCollinearWalls`'ın mevcut bir segmenti beklenmedik şekilde yutması veya `dedupedOpenings`/eksen hizalamasında segment kaybına yol açan kenar durumlarının giderilmesi (+ saf JUnit testi).
  2. **Çit kenetlenmesi + Çit Kapısı 3D/Fizik (`HouseWallSegment`, `FarmWallGeometry.kt`, `Farm3DMath.kt`, `Farm3DWorldModels.kt`, `Farm3DRenderer.kt`):**
     - Dış bariyerlerin (`fence_wood`, `fence_white`, `fence_iron`, `garden_wall`, `hedge_fence`, `hedge_flower`) duvar gibi sürüklenerek çekilip kesişim (`L`/`T`/`+`) noktalarında ortak köşe direği ve hizalanmış kazık/kayıt/çalı adımlarıyla desen bozulmadan kenetlenmesi.
     - Çit kapısı açıklığı/stili + açık/kapalı 3D menteşeli kanat animasyonu, tıklayınca aç/kapa etkileşimi ve açıkken yürünür / kapalıyken kapalı çarpışma kutusu üretmesi.
  3. **Sağ alt köşe koyunlu çitli alan + kaçış + ekin yeme AI + 3D ısırık izli ekinler (`TesterGardenSeed.kt`, `Models.kt`, `Farm3DRenderer.kt`, `Farm3DWorldModels.kt`, `GardenExpansionActions.kt`):**
     - Sağ alt köşeye koyunların bulunduğu çitli ve çit kapılı alan yerleşimi (`TesterGardenSeed` + canlı alan).
     - Kapı kapalıyken koyunların (ve çitli alan içindeki hayvanların) çit dışına çıkamaması; kapı açık kalırsa kapıdan çıkıp bahçede dolaşmaları ve bir süre sonra ekinlere gidip yemeleri.
     - `GardenPlot` üzerinde yenmiş/ısırık izli durum desteği (`bitten`/`bittenAt` vb.) ve 3D tarla ekinlerinde (GLB + prosedürel) ısırık izli / yenmiş görsel varyantı.
  4. **Devrik ağaç bug'ı + Dikey vuruş + Türe uygun kök kütüğü (`Farm3DMath.kt`, `Farm3DRenderer.kt`, `Farm3DWorldModels.kt`, `Farm3DSkinnedActorRenderer.kt`, `GardenScreen.kt`):**
     - **Kök neden:** `Farm3DWorld.forestTreeLivePos(tree, cutData)` `gen` konumunu kullanırken, `Farm3DRenderer.kt` içindeki devrilme ve `isFallen` blokları `forestTreeStumpPos(tree, cutData)` (`(gen + 3) and 3`!) kullandığı için ağaç kesilirken farklı koordinata zıplıyor; ayrıca `prevCutIds`/`activeCutSet` ve tıklama `isFallen` akışında devrilmiş ağaca tıklanınca tekrar devrilme hissi oluşuyor ve devrik gövdenin oduna bölünüp kaldırılması düzgün tamamlanmıyor. Kütük sabit olarak o kesimin `livePos` konumunda kalmalı, `chopForestTree` çağrısı sonraki büyüme için jenerasyonu güncellerken eski kütük yerinden oynamamalıdır.
     - `buildForestGrove` içindeki `drawStumpBase()`'in tüm ağaçlarda aynı `WOOD_DARK` yerine kesilen ağacın türüne (`pine`, `birch`, `maple`, `oak`) uygun kabuk rengi/dokusu ve kesik üst yüzeyi ile çizilmesi.
     - `Farm3DSkinnedActorRenderer.kt` ve `GardenScreen.kt`'de `isFallen == true` iken karakterin dikey olarak yere doğru balta vurduğu ayrı aksiyon (`chop_fallen_tree` veya dikey overlay) uygulanması.
- **Paket 2 — Hydrogen (Helium doğrulandıktan sonra — §59):**
  - İnşa/Düzenleme barına `"Çit Kapısı"` çipi/ikonu/etiketi eklenmesi (`BuildToolMode`, `FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`).
  - `PlotInspectorDialog` ve ekin baloncuklarında `"yenmiş <ekin adı>"` (ör. `"yenmiş bal kabağı"`) metinlerinin bağlanması.
  - Katalog/etiket/seed ince ayarları ve UI/etiket birim testleri.

### §58 Helium Uygulama ve Doğrulama Sonucu (02.01.2027)

- **1. Duvar çakışması silinmesi:** `FarmWallGeometry.kt` içinde `COLLINEAR_TOL = 0.08f` ve `MERGE_GAP_TOL = 0.10f` sıkılaştırıldı; `snapWallEndpoints` eksen hizası düzeltildi; `mergeCollinearWalls(..., preferExistingId = false)` eklendi (`fence_gate` birleştirilmez, `hw_*` ana ev duvarları özel duvarlar tarafından yutulmaz, `keepOther == true` iken mevcut duvarın `id`, `colorId`, eksen çizgisi ve `isExterior` değeri korunur). `GardenExpansionActions.kt` içinde `commitCustomWall` artık `editableWallList(chat)` üzerinden `preferExistingId = true` ve `.take(260)` ile yazar.
- **2. Kenetlenen çitler ve Çit Kapısı (`fence_gate`):** `HouseWallSegment.isFenceGate`, `BuildToolMode.FENCE_GATE` ve `ChatRoom.openGateIds` eklendi. `computeBarrierTopology` (`BarrierNode`, `BarrierSpan`, `BarrierTopology`) L/T/+ kesişimlerini tek ortak köşe direğiyle ve desen bozulmadan ayrıştırır (içten kesişen `+` düğümleri 4 kol olarak sayılır). `Farm3DWorldModels.kt` içinde `buildInterlockingOutdoorBarriers` ve `buildFenceGateLeaf`, `Farm3DRenderer.kt` içinde menteşeli açılış animasyonu (`gateOpenProgress`), `FenceGateHit` raycast ve açıkken çarpışma atlaması bağlandı. `GardenExpansionActions.kt` içine `toggleFenceGate`, `FarmWardrobeAndBubbles.kt` içine `Çit Kapısı` inşa çipi eklendi.
- **3. Sağ alt koyun otlağı, kaçış AI ve ısırık izli ekinler:** `TesterGardenSeed.kt` sağ alt köşeye (`X[8.2..13.6], Z[6.0..11.8]`) `pen_sheep_gate` kapılı çitli alanı ve 2 koyunu (`Bulut`, `Yünlü`) yerleştirir; çakışan nesneler alan dışına taşındı. `Farm3DMath.kt` (`findGatedEnclosures`) ve `Farm3DRenderer.kt` (`PetEscapeState`) kapı kapalıyken hayvanları içerde tutar, açıkken kapıdan çıkarıp dolaştırır ve ekinleri yemelerini sağlar (`onPetAteCrop` → `markCropBitten`). `GardenPlot.bitten`/`bittenAt`, `buildBittenCropOverlay`, GLB/prosedürel ısırık görünümü, `plotDisplayName`/`plotDisplayTitleWithEmoji` (`"Yenmiş <ekin adı>"`) ve kazmayla temizleme desteği eklendi.
- **4. Devrik ağaç kesim düzeltmesi, dikey vuruş ve türe özel kütük:** `forestTreeStumpPos` devrilmiş ağaçta (`isForestTreeFallen`) kütüğü `forestTreeLivePos` konumunda sabit tutar. `Farm3DRenderer.kt` düşüş (`:F`) ve kütük (`:S`) durumlarını ayırıp kütük aşamasında `treeFallStartNs` animasyonunu anında iptal eder. `Farm3DSkinnedActorRenderer.kt` ve `Farm3DActorModels.kt` içine dikey başüstü balta indirme aksiyonu (`chop_fallen_tree`, balta SFX ve talaş parçacığı) bağlandı; `GardenScreen.kt` içinde `startChopTree` canlı `isCurrentlyFallen` kontrolüyle çalışıp kesimde `localFallTriggers`'ı temizler. `forestTreeBarkAndHeartwood` ile kütük ve odun yığınları ağaç türüne (`pine`, `birch`, `maple`, `oak`) uygun kabuk ve öz odunu renkleriyle çizilir.
- **Doğrulama:**
  - Yeni `HeliumSection58Test.kt` (6 Robolectric testi) eklendi; `HydrogenCatalogAndFencesTest.kt` (7 dış bariyer preset'i) ve `MultiFloorTest.kt` (dış bariyer hariç `WALL_HEIGHT` kontrolü) güncellendi.
  - `compile_applet` → **Build succeeded**.
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL (`310/310` test geçti, 0 hata, 0 atlama)**.
- **Devir (Pause → Hydrogen §59):** §3 kuralı gereği işlem burada duraklatıldı. Kullanıcı modeli **Hydrogen**'e geçirip §59 kapsamında çit kapısı durum rozeti/balon cilası, ısırılmış ekin için dünya baloncuk/ipucu ve ek UI/etiket birim testlerini tamamlayabilir.

---

## 59. Çit Kapısı UI/Durum Cilası, Yenmiş Ekin Etkileşimleri ve Compose UI Testleri (02.01.2027, Hydrogen)

- **Durum:** §58 Helium çekirdek paketi üzerine §59 Hydrogen UI, etiket, ipucu, etkileşim koruması ve test cilası tamamlandı ve doğrulandı.
- **Uygulanan işler:**
  1. **Çit Kapısı (`fence_gate`) UI ve İpuçları (`FarmWardrobeAndBubbles.kt`, `GardenScreen.kt`):**
     - `BuildToolsOverlayBar` içinde `BuildToolMode.FENCE_GATE` seçiliyken özel yerleşim ve oynama modu aç/kapa ipucu eklendi (`"build_tools_row"` testTag'i ile araç satırı kaydırmalı test edilebilir hale getirildi).
     - `StructureEditTransformBar` üzerinde `isFenceGate`, `isFenceGateOpen` ve `onToggleFenceGate` desteği eklendi: seçili çit kapısında `"Çit Kapısı · Açık"` / `"Çit Kapısı · Kapalı"` başlığı, hayvan kaçışı uyarılı alt başlık, `"Açık · Kapat"` / `"Kapalı · Aç"` (`fence_gate_toggle_btn`) düğmesi ve bariyer tür seçicide `fence_gate -> Icons.Rounded.MeetingRoom` ikonu bağlandı.
  2. **Yenmiş Ekin Etkileşim Koruması ve İnceleme Akışı (`GardenScreen.kt`, `GardenViewModel.kt`, `AvluRepository.kt`):**
     - `handlePlotTap` içinde `FarmTool.HAND` artık `existing.bitten == true` iken olgun hasat veya sulama yapmadan doğrudan `PlotInspectorDialog`'u açar (`"Yenmiş <Ekin>"`).
     - `FarmTool.WATERING_CAN` ve `FarmTool.FERTILIZER` yenmiş ekine tıklandığında su/gübre harcamadan `"Yenmiş <Ekin> — önce Kazma ile temizle!"` uyarısı verir.
     - `PlotInspectorDialog` içinde `onClearBitten` (`plot_clear_bitten_btn` — `"Kazmayla Temizle"`) ve `plot_inspector_title` eklendi; `GardenViewModel.till` ve `AvluRepository.tillPlot` yenmiş ekin temizliğinde `"Yenmiş ekin kazmayla temizlendi."` mesajını üretir.
  3. **Doğrulama (`HydrogenSection59Test.kt`):**
     - 4 yeni Robolectric + Compose UI testi eklendi (`buildToolsOverlayBar_showsFenceGateChipAndTailoredPlacementHint`, `structureEditTransformBar_showsFenceGateStatusAndToggleChip`, `plotInspectorDialog_displaysBittenPumpkinTitleAndClearAction`, `testerViewModel_toggleFenceGateAndClearBittenCropUpdatesStateAndMessages`).
     - `compile_applet` → **Build succeeded**.
     - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL (`314/314` test geçti, 0 hata, 0 atlama)**.

---

## 60. Birleşik Kırma Çatı, Minimal Çatı Parçası / Genişletme ve Çatı Oku Ekran Kilidi (02.01.2027, Helium)

- **Durum:** Kullanıcının bildirdiği 3 çatı ve kontrol sorunu giderildi ve doğrulandı. (Küçük UI/etiket işi gerekmediği için doğrudan tamamlandı.)
- **Uygulanan işler:**
  1. **Gereksiz çok parçalı çatı oluşumu ve genişletme birleştirme (`FarmWallTopology.kt`, `FarmRoofPolygon.kt`, `GardenExpansionActions.kt`, `Farm3DWorldModels.kt`):**
     - `FarmWallTopology.classifyFloor` dış bariyerleri (`fence_*`, `fence_gate`, `garden_wall`, `hedge_*`) hariç tutarak eve bitişik çitlerin bina çatısına sızmasını engelledi.
     - `FarmRoofPolygon.mergeAdjacentRects` eklendi; `decomposeCellsToRects` artık X-öncelikli ve Z-öncelikli açgözlü ayrıştırmayı karşılaştırıp en az dikdörtgen sayısını döndürür.
     - `extendRoofEdge` aynı kenarda art arda uzatmalarda yeni şerit yığmak yerine `manualExtensionRects` içinde birleştirir; `adjustRoofEdge` hem uzatma hem taban dikdörtgeninin ortak dış kenarını eşzamanlı daraltır; `computeContourEdges` birleştirilmiş dikdörtgenler üzerinde çalışıp aynı doğrultudaki kenarları tek oka indirger.
     - `addCustomRoofAt` çok parçalı binanın bir kanadına tıklandığında ikinci çakışan `CustomRoofSpec` oluşturmak yerine mevcut çatıyı günceller.
  2. **Birleşik Kırma Çatı (`FarmRoofPolygon.kt`, `Farm3DMeshBuilder.kt`, `Farm3DWorldModels.kt`):**
     - `buildCompoundHipSurface` (Minkowski genişletilmiş birleşim + dış kenar çıkarımı + L-infinity doğrusal iskelet yükseklik alanı) eklendi; iç birleşim dikişleri dış sınır listesinden tamamen çıkarıldığı için iki kanat arasında alçak saçak/eğim kalmaz.
     - `Farm3DMeshBuilder.addCompoundHipRoof` çok dikdörtgenli kırma çatıları tek eğimli sürekli yüzey, 45° gönye dereler, geometrik yapıyı takip eden mahya kapakları ve dış saçak alınlıklarıyla çizer; tüm çatı stilleri çizim öncesinde `mergeAdjacentRects` ile birleştirilir.
  3. **Çatı oklarını tutarken ekran kaymasının kilitlenmesi (`Farm3DView.kt`, `Farm3DRenderer.kt`):**
     - `onScroll` korumasına `activeRoofHandle != null` eklendi, `ACTION_MOVE` sırasında `activeRoofHandle` aktifken `scaleDetector`/`gestureDetector` öncesinde dokunuş yakalanarak kamera sabitlendi; çoklu dokunmada veya ok bırakıldığında (`ACTION_UP`/`ACTION_CANCEL`) normal ekran kaydırma geri döner.
     - `hitTestRoofEdgeHandle` ok ucuna ek olarak gövde orta noktasını da kabul eder.
- **Doğrulama:**
  - Yeni `HeliumSection60RoofTest.kt` (5 Robolectric testi) eklendi; mevcut `M3M4M5ArchitectureCoreTest` dahil tüm testler değişmeden geçti.
  - `compile_applet` → **Build succeeded**.
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL (`319/319` test geçti, 0 hata, 0 atlama)**.

---

## 61. Çatı Canlı Sürükleme Önizlemesi, Mıknatıslı Birleşme, 3 Seviyeli Detay, Boş Köşe ve Kalkan Duvar Hizalaması — Görev Ayrımı (02.01.2027, Hydrogen → Helium Devri)

- **Durum:** §3 kalıcı model ayrımı kuralı uyarınca Hydrogen kodu inceleyip görevleri **Helium (§61)** ve **Hydrogen (§62)** olarak böldü; çekirdek 3D/geometri/topoloji/render paketi için **Helium**'un başlaması üzere işlem duraklatıldı. Kod dosyalarında değişiklik yapılmadı (§60 baseline: `319/319` test yeşil).
- **Paket 1 — Helium (§61: Çekirdek 3D, Geometri, Topoloji, Canlı Önizleme):**
  1. **Çatı oku sürüklerken canlı önizleme (`Farm3DView.kt`, `Farm3DRenderer.kt`):**
     - **Kök neden:** `Farm3DView.kt:327–333` (`updateRoofHandleAt`) yalnızca `roofHandleLastParam` güncelliyor ve `renderer`'a canlı delta/önizleme iletmiyor; çatı yalnızca `ACTION_UP` anında güncelleniyor.
     - **İş:** `setActiveRoofEdgeHandle(edgeIndex, deltaM)` ve canlı çatı önizlemesi (`adjustRoofEdge` sonucuyla anlık kontur/şeffaf veya doğrudan çatı geometrisi + okun parmakla hareketi) eklensin; `ACTION_CANCEL` / çoklu dokunmada sıfırlansın.
  2. **Mıknatıslı hizalama ve kolay birleşme (`FarmRoofPolygon.kt`, `Farm3DRenderer.kt`):**
     - **İş:** `adjustRoofEdge`/`extendRoofEdge` içinde taşınan kenar koordinatı aynı çatıdaki diğer dikdörtgenlerin (ve gerekirse yakındaki duvarların) aynı yönlü kenarlarına yakınken (~`0.40–0.45m` tolerans) mıknatıslansın; böylece hizaya gelen parçalar `mergeAdjacentRects` ile tek parça olarak birleşsin. Canlı önizlemede yapışma anında görsel işaret/renk geri bildirimi verilebilir.
  3. **3 seviyeli çatı detay algoritması + veri modeli (`FarmExpansionModels.kt`, `FarmRoofPolygon.kt`, `GardenExpansionActions.kt`):**
     - **Seviye 1 (Kaba):** En uzak köşeler baz alınarak tek genel dikdörtgen (`boundingRectOf`).
     - **Seviye 2 (Orta / Dengeli):** Küçük girinti ve çıkıntıları kapatan/düzleyen morfolojik kapanma (1–2m ufak girinti doldurma) + `mergeAdjacentRects`.
     - **Seviye 3 (Detaylı):** Mevcut tam duvar konturu.
     - `CustomRoofSpec.detailLevel` (varsayılan `3`, geriye dönük `encode`/`decode` uyumlu) eklensin; `addCustomRoofAt` ve `reconcileRoofWithWalls` seçili `detailLevel`'ı kullansın (+ detay seviyesi değiştiren `ViewModel` yardımcısı).
  4. **3. seviye boş köşe algılama düzeltmesi (`FarmWallTopology.kt`, `FarmRoofPolygon.kt`):**
     - **Kök neden:** `FarmWallTopology.kt:110–130` (`enclosedUnitCells`) 4 alt-hücreden `insideCount >= 2` istiyor ve satır `235` `HALF_WALL_PAD` (`0.14f`) içinde kalan alt-hücreleri `enclosed = false` yapıyor. Tam sayı ızgaraya oturmayan veya köşe kalınlığına denk gelen gerçek kapalı köşe hücreleri `0–1` alt-hücrede kalarak boş bırakılabiliyor.
     - **İş:** Kapalı hücre tespitini alt-hücre/duvar-içi köşe kurtarma (komşu iki eksende kapalı + `!exterior` olan köşeleri koruma veya `enclosed` ile köşe örneklemesini sertleştirme) ile düzelt (+ köşe duvar testi).
  5. **Çatı duvar kısmının alttaki duvara tam hizalanması (`Farm3DMeshBuilder.kt`, `Farm3DWorldModels.kt`):**
     - **Kök neden:** `Farm3DMeshBuilder.kt:640–641` (`addGabledRoof`) üçgen alçı kalkan duvarlarını saçak taşması dahil `x0`/`x1` konumunda çiziyor (`halfOver = 0.525m / 0.35m`). Bu nedenle çatı seviyesinde alttaki duvarın dışına taşan bağımsız duvar çıkıntıları oluşuyor.
     - **İş:** `addGabledRoof` içine kalkan duvarlarının oturacağı gerçek duvar aralığı (`gableX0/gableX1` veya `wallInsetX` / `wallInsetZ`) eklensin; çatı yüzeyi ve mahya saçağa kadar taşarken alçı kalkan üçgenleri tam alttaki duvar hizasında bitsin (hiçbir dış çıkıntı oluşmasın; varsa saçak altını kapatan çok parçalı geçişleri kontrol et).
  6. **Testler:** Yukarıdaki 5 madde için yeni `HeliumSection61RoofPolishTest.kt` + mevcut `M3M4M5ArchitectureCoreTest` ve `HeliumSection60RoofTest` yeşil tutulacak.
- **Paket 2 — Hydrogen (§62 — Helium doğrulandıktan sonra):**
  - `FarmWardrobeAndBubbles.kt` (`BuildToolsOverlayBar` satır ~1078–1079 ve `StructureEditTransformBar` satır ~1371–1390) ile `GardenScreen.kt` (satır ~4653–4660 ve ~6849) içine **3 seviyeli hızlı çatı detay seçicisi** (`1 · Kaba`, `2 · Dengeli`, `3 · Detaylı`) eklenecek.
  - Seçici ipuçları, `testTag`'ler ve Compose UI testleri (`HydrogenSection62Test.kt`) eklenecek.

### §61 Helium Uygulama ve Doğrulama Sonucu (02.01.2027)

- **1. Canlı çatı oku sürükleme önizlemesi (`Farm3DView.kt`, `Farm3DRenderer.kt`):** `setActiveRoofEdgeHandle(edgeIndex, previewDeltaM)` eklendi; `updateRoofHandleAt` her hareket karesinde canlı deltayı renderer'a gönderir. Seçili çatı sürüklenirken yarı saydam canlı çatı önizlemesi, parmakla kayan aktif ok ve güncellenen kontur çizgileri anında görünür. `ACTION_CANCEL` ve çoklu dokunmada temizlenir.
- **2. Mıknatıslı hizalama ve kolay birleşme (`FarmRoofPolygon.kt`, `Farm3DRenderer.kt`):** `RoofEdgeDragResult` ve `computeAdjustedRoofEdge(..., snapToleranceM = 0.45f)` eklendi; taşınan kenar aynı çatıdaki diğer dikdörtgen kenarlarına yaklaştığında otomatik hizalanıp `mergeAdjacentRects` ile tek parçaya birleşir. Hizalama anında önizleme yeşile döner ve hiza ekseninde parlayan çizgi gösterilir.
- **3. 3 seviyeli çatı detay algoritması (`FarmExpansionModels.kt`, `FarmRoofPolygon.kt`, `GardenExpansionActions.kt`):** `CustomRoofSpec.detailLevel` (varsayılan `3`, geriye dönük `encode`/`decode` uyumlu) ve `simplifyCellsForDetailLevel` eklendi (Seviye 1: en uzak köşelerden tek dikdörtgen; Seviye 2: 1–2m ufak girinti ve dar yarıkları düzleyen orta detay, büyük L/U avlular korunur; Seviye 3: tam duvar konturu). `addCustomRoofAt(..., detailLevel)` ve `updateCustomRoofDetailLevel(chat, roofId, detailLevel)` bağlandı.
- **4. 3. seviye boş köşe algılama düzeltmesi (`FarmWallTopology.kt`):** `FloorTopologyResult` içine `exteriorMask` eklendi; `enclosedUnitCells()` artık `insideCount >= 2 || (insideCount >= 1 && nonExteriorCount >= 3)` koşuluyla duvar kalınlığının alt-hücre merkezlerine denk geldiği gerçek köşeleri de eksiksiz yakalar.
- **5. Kalkan duvar hizalaması (`Farm3DMeshBuilder.kt`, `Farm3DWorldModels.kt`):** `addGabledRoof` içine `gableMinX`/`gableMaxX`/`gableMinZ`/`gableMaxZ` ve `showWestGable`/`showEastGable` eklendi; çatı eğimleri saçağa kadar taşarken alçı kalkan üçgenleri tam alttaki duvar hizasında kalır (başlangıç evi + `gable_x` + `gable_z` dahil) ve bitişik kanatların iç birleşiminde gizli iç duvar çıkıntısı çizilmez.
- **Doğrulama:**
  - Yeni `HeliumSection61RoofPolishTest.kt` (5 Robolectric testi) eklendi; mevcut `M3M4M5ArchitectureCoreTest` ve `HeliumSection60RoofTest` dahil tüm testler geçti.
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL (`324/324` test geçti, 0 hata, 0 atlama)**.
  - `compile_applet` → **Build succeeded**.
- **Devir (Pause → Hydrogen §62):** §3 kuralı gereği işlem burada duraklatıldı. Kullanıcı modeli **Hydrogen**'e geçirip `BuildToolsOverlayBar` (`ROOF`/`HIP_ROOF`) ve `StructureEditTransformBar` içine `1 · Kaba`, `2 · Dengeli`, `3 · Detaylı` hızlı seçici UI çiplerini (`detailLevel` + `updateCustomRoofDetailLevel`) ve `HydrogenSection62Test.kt` Compose UI testlerini tamamlatabilir.

### §62 Hydrogen Uygulama ve Doğrulama Sonucu (02.01.2027)

- **1. Çatı Ekleme Hızlı Detay Seçicisi (`FarmWardrobeAndBubbles.kt` — `BuildToolsOverlayBar`):**
  - `BuildCategory.ROOF` altında `ROOF`, `HIP_ROOF` veya `FLAT_ROOF` araçları seçiliyken `"Detay:"` satırında (`build_roof_detail_row`) 3 adet `CompactOptionPill` (`build_roof_detail_1` = `"1 · Kaba"`, `build_roof_detail_2` = `"2 · Dengeli"`, `build_roof_detail_3` = `"3 · Detaylı"`) gösterilir.
  - Alt ipucu satırı seçili detay seviyesine göre (`1·Kaba (en uzak köşelerden genel şekil)`, `2·Dengeli (ufak girintileri düzler)`, `3·Detaylı (tüm duvar konturu)`) dinamik olarak güncellenir.
- **2. Seçili Çatı Düzenleme Barı (`FarmWardrobeAndBubbles.kt` — `StructureEditTransformBar`):**
  - `canAdjustRoofDetail` (`rf.isAutoContour`) etkinken stil/renk satırının altında `"Detay:"` seçici satırı (`roof_detail_row`, `roof_detail_1` / `roof_detail_2` / `roof_detail_3`) açılır; seçili otomatik-konturlu çatının detayı tek dokunuşla güncellenir.
- **3. Ekran Durum ve Güncelleme Bağlantısı (`GardenScreen.kt`):**
  - `selectedRoofDetailLevel` durumu eklendi; yeni çatı eklemede (`addCustomRoofAt(..., detailLevel = selectedRoofDetailLevel)`) ve çatı düzenlemede (`updateCustomRoofDetailLevel(chat, rf.id, nextDetail)`) doğrudan kullanılır.
- **Doğrulama:**
  - Yeni `HydrogenSection62Test.kt` (3 Robolectric/Compose UI + ViewModel testi) eklendi: `buildToolsOverlayBar_showsRoofDetailSelectorAndUpdatesHint`, `structureEditTransformBar_showsRoofDetailPillsWhenAutoContourEnabled`, `testerViewModel_addCustomRoofWithDetailAndSwitchDetailLevelUpdatesFootprint`.
  - `compile_applet` → **Build succeeded**.
  - `./gradlew :app:testDebugUnitTest --no-daemon --console=plain` → **BUILD SUCCESSFUL (`49 suite / 327 test` geçti, 0 hata, 0 atlama)**.

## 63. Yeni Paket Faz 3 — Oturma/Yatma Mobilyaları + Tam Mobilya Özelleştirme (02.01.2027, OpenCode)

- **Amaç:** `docs/AVLU-YENI-PAKETLER-PLANI.md` §9 Faz 3 kapsamı — GLB-native kanepeler/kouchlar, sandalyeler/tabureler/banklar, yataklar ve masalar/sehpalar (a) özelleştirmede sabit `UNIFORM_ONLY` yerine gerçek eksenler, (b) oturma/yatlama etkileşimleri (`sit_bench`/`sleep` akışları), (c) GLB yataklarda yorgan örtüsü. AI Studio §58–§62 değişiklikleri (çit kapısı, kuyu kovası, çatı işleri; `main` = `ab51673`, 49/327 yeşil) üzerine inşa edildi.
- **Yeni dosyalar:**
  - `app/src/main/java/com/example/data/model/SeatingFurnitureCatalog.kt`: 4 aile + **50 GLB-native kimlik** — SEAT 15 (couch_l/large1-3/medium1-2/small1-2, sofa2/3/individual, ufn_sofa, fur_sofa, sofa_double/long), CHAIR 14 (chair_2-4, office_chair, ufn_chair/stool, uhi_chair_1/stool, chair_cushioned/handle, fur_chair/stool, od_bench/chair), BED 10 (bed_bunk/double/single/twin, uhi_bed_king, bed, fur_bed_king, bedroll/2/frame), TABLE 11 (desk, table2, table_round_large/small/small2, ufn_table, coffee_table_2, fur_table, od_table, table_2/3). Aile başına eksenler: SEAT/CHAIR/BED → `{WIDTH, DEPTH}`, TABLE → `{WIDTH, HEIGHT, DEPTH}` (GLB'de bacaklar ayrılamadığından HEIGHT tüm gövdeyi ölçekler — dokümanlı trade-off). Oturma yüzey sabitleri SEAT 0.42 m / CHAIR 0.45 m; yatak yüzeyi = katalog yüksekliği × 0.82 (clamp [0.28, 0.72] m). Bilinçli kapsam dışı: `double_bed`/`sleep_mat`/`kitchen_chair`/`bench`/`cozy_sofa`/`lounge_set` (parametric ayarlanmış dallar), `coffee_table` (inGame=false alias), `sleepbed` (dış mekân PROP), `od_gazebo` (yapı).
  - `app/src/main/java/com/example/ui/farm3d/SeatingFurnitureOverlayModels.kt`: GLB yatak **yorgan drape bindirmesi** — Faz 2 kapak bindirmesi deseniyle (push/translate/rotateY/scale + per-frame `dynamicActorsBatch`); örtü ayak kenarına sabit, progress ile üst kenar −Z (yastık) yönüne kayar (parametric `buildDoubleBed` 0.37→−0.43 konvansiyonu); ana plaka + krem manşet + ayak/yan sarkmalar; `progress ≤ 0.004`'te geometri yok.
  - `app/src/test/java/com/example/SeatingFurnitureCatalogTest.kt`: **8 düz JUnit** testi — aile sınıflandırması, parametric/kapsam-dışı kimliklerin ailesiz kalması, iki katalogda aile eksenleri + aile dışı UNIFORM_ONLY regresyonu, `clampedTo` eksen koruması, yatak yüzey clamp'ları, 50 kimliğin oyun kataloglarında varlığı (envanter kilidi), balon çözümlleyici Otur/Uyu/yorgan yönlendirmesi.
- **Değiştirilen dosyalar:**
  - `InteriorCc0PackCatalog.kt` / `PendingPackCatalog.kt`: `capabilityFor` — `allowedAxes = SeatingFurnitureCatalog.axesFor(rec.id) ?: UNIFORM_ONLY`. **280 pending lisans bayrağı (`unverified`) değişmedi**; yalnız eksen seti genişledi. Renderer'ın non-uniform GLB ölçek zinciri (sx/sy/sz) eksenleri zaten uyguluyordu — kısıt yalnız capability katmanındaydı.
  - `Farm3DMath.kt`: `computeFurniturePoseOffset` — `sit_bench` tür setine CHAIR, sleep/bed_sleep/pull_quilt tür setine BED ailesi eklendi; skinned sleep dalında GLB yatak mattress yüzeyi (`bedSurfaceMeters × scale + 0.045`, kayma `0.15·ds·scale`) ve oturma dalında GLB SEAT/CHAIR yüzeyi (`seatSurface + 0.20`, hip 0.54, fwd `0.10·ds`) parametric konvansiyonla.
  - `Farm3DRenderer.kt`: `inferYawForAvatar` (`sit_bench` + CHAIR; `sleep` + BED + eksik `sleep_mat`) ve engel muafiyeti `matchTypes` listeleri GLB aileleriyle genişledi; dinamik pass'e **GLB yorgan bindirmesi** eklendi — `resolveVisualModelId` ile çözümlenen kimlik BED ailesinde ve GLB asset çözülmüşse (parametric `buildDecorProp` yorganı GLB dalında `continue` ile atlandığı için kayboluyordu) `bedQuiltProgress > 0.004` iken yorgan çizilir; statik pass'le aynı symmetric-footprint/visualTransform ölçek zinceri.
  - `FarmExpansionModels.kt`: `resolveSingleBubbleActionKey` else dalı — SEAT/CHAIR → `chair_sit`, BED → `bed_sleep` / uyurken `bed_quilt_cover`/`uncover` (double_bed parametrik dalı kendi akışını korur); Faz 2 `prop_toggle`/`curtain_toggle` dalı aile dışına taşınmadan korundu.
  - `FarmWardrobeAndBubbles.kt`: balon else dalı — GLB oturma "Otur" (Check), GLB yatak "Uyu"/"Yorganı Ört/Aç" pill'leri; Faz 2 pill'leri else-else olarak korundu.
  - `GardenScreen.kt`: `chair_sit` handler — GLB mobilyada oturma anchor'ı katalog derinliğiyle orantılı (`refDepth × 0.18`, clamp [0.05, 0.30]); parametric sabit 0.08 m yalnız parametric/bilinmeyen kimliklerde.
  - `Farm3DNewPacksTest.kt`: eksen doğrulaması aile-farkındalıklı güncellendi (`axesFor(rec.id) ?: UNIFORM_ONLY`) — Faz 1/2'deki bilinçli test güncelleme deseni.
- **Davranış notları:** (1) GLB kanepe/sandalyeler `sit_bench` oturma pozuyla oturur (skinned renderer'da sit_bench/sit_sofa aynı pozu ailesi); çoklu oturma noktası (cozy_sofa sol/sağ ofsetleri gibi) kapsam dışı — takip işi. (2) GLB yorganı global `bedQuiltCovered` bayrağıyla sürülür (parametric double_bed semantiğiyle birebir); yastık/ayak yönü −Z başlık konvansiyonuna göre çizilir — cihaz doğrulamasında flip ihtiyalı not edildi. (3) `sleep` yaw çıkarımına eksik `sleep_mat` parametrik dahil edildi (mevcut boşluk kapatıldı).
- **Derleme / test durumu:** `:app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **50 suite / 335 test / 0 failure / 0 error / 0 skipped** (§62 baseline 49/327 + `SeatingFurnitureCatalogTest` 8 test). İlk çalıştırmada `Farm3DNewPacksTest` eksen doğrulaması kırıldı → bilinçli güncellemeyle yeşile alındı.
- **Dal / birleştirme:** Faz 3 kodu `codex/avlu-phase3-seating-furniture` dalında (`ab51673` = AI Studio §58–§62 taban) **`7a410b7`** + doküman `46ff174`; kullanıcı onayıyla `main`'e merge + push edildi — **`main` = `a8f9a3c`** (doc-sync `7673fd3`).

## 64. Yeni Paket Faz 4 — Survival Konteyner Etkileşimi + Kapsam Envanteri + Bütçe Denetimi (02.01.2027, OpenCode)

- **Amaç:** `docs/AVLU-YENI-PAKETLER-PLANI.md` §9 Faz 4 kapsamı — (a) kalan etkileşim boşlukları (survival/dekoratif konteynerler), (b) optimizasyon doğrulaması (culling/GLB paylaşımı/bütçe sabitleri), (c) kapsam envanteri kilidi (142+280 modelin her biri en az bir dinamiğe veya bilinçli "dekor" sınıfına bağlı). Faz 3 merge tabanı `main` = `a8f9a3c` (50/335 yeşil) üzerine inşa edildi.
- **Keşif bulguları (uygulamayı şekillendirdi):** (1) Mesafe + NDC culling tüm GLB/prosedürel çizimlerde zaten mevcut (`ExternalGltfInstance.cullDistanceMeters` + `isWorldPointNearView` + quality profil `maxDrawDistanceMeters`); (2) aynı `modelId`'in birden çok örneği CPU decode + GPU VBO/doku paylaşımını zaten kullanıyor (`Farm3DGltfCache`/`Farm3DGltfGpuStore`); (3) 48 MiB CPU LRU sabiti + pin/trim dengesi yerinde (`Farm3DGltfCache.DEFAULT_MAX_MEMORY_BYTES`, kalite profili GPU bütçeleri 20/36/56 MiB). Bu nedenle Faz 4 optimizasyon tarafı **yeni kod değil, kalıcı test kilitleri** olarak teslim edildi.
- **Yapılan işler:**
  - `OpenPropCatalog.kt`: **survival kit konteynerleri LID akışına bağlandı** — `chest` ("Hazine Sandığı"), `box` ("Sandık"), `sk_barrel` ("Fıçı") `cooler_box` deseniyle (arka menteşeli kapak runtime bindirmesi, `openPropIds` persist, balon "…Aç/Kapat" pill'i). Yeni `lidSpec` helper'ı eklendi; `cooler_box` aynı değerlerle helper'a taşındı (DRY). `box_open`/`barrel_open` açık varyant GLB'leri bilinçli statik dekor kalır. Balon/persist/overlay zinciri tamamen spec-driven (`OpenPropCatalog.specFor` + `OpenPropOverlayModels.buildOverlay` LID dalı) olduğu için **ek renderer/GardenScreen değişimi gerekmedi**.
  - `Phase4CoverageInventoryTest.kt` (**2 düz JUnit**): kapsam envanteri kilidi — her oyun kaydı (`InteriorCc0PackCatalog.gameRecords` 139 + `PendingPackCatalog.gameRecords` 279) altı dinamik bağlamadan en az birini taşımalı: `openProp` (OpenPropCatalog spec), `nightLight` (`emitsLightAtNight`), `walkableSurface`, `seatingFamily` (Faz 3), `visualReplacement` (parametric prop görseli), `heldTool` (el aleti GLB'leri). Taşımayan kalıntı **bilinçli statik dekor envanteri** olarak testte açıkça listelenir: **59 CC0** (banyo aksesuarları, kapı/pencere/sütun GLB gövdeleri, raf/bookcase, houseplant, çöp kutusu, geceambar) + **209 pending** (cooking küçük takımları ~107, furniture/outdoor süsleri ~74, survival ekipmanı ~28; `sleepbed`/`stove`/`stovetop`/`induction_stove`/Faz 2 açık-varyantları dahil). Kataloglara yeni model ekleyen değişiklik envanter kilidini kırar — kayıt ya dinamiğe bağlanır ya da bilinçli listelenir.
  - `Phase4PerfBudgetTest.kt` (**5 düz JUnit**): bütçe/culling denetimi — HIGH profil CPU LRU **48 MiB plan kilidi**, CPU bütçesi LOW<BALANCED<HIGH sıralı, AUTO aralıkta, GPU ≥ CPU her profil, actor cull ≤ çizim mesafesi, sis/fps/ışık aralıkları, FPS tavanı daraltması (30/60), `shouldCullActor` kare-mesafe + sıfır-cap davranışı, manifest kategori bütçeleri plân sınırlarında (≤12k üçgen / ≤512 px / ≤6 MiB), CC0 GLB spec cull mesafeleri pozitif (0..120 m].
  - `OpenPropCatalogLogicTest.kt`: Faz 4 LID yönlendirme testi — chest/box/sk_barrel spec+kind+isToggleProp, mesaj/balon etiketleri, `box_open`/`barrel_open` spec'siz kalması.
- **Davranış notları:** (1) Sandık/kutu/fıçılar Faz 2 cihaz kapaklarıyla birebir akışta: dokunuş → balon "Hazine Sandığını Aç" → `togglePropOpen` → runtime kapak bindirmesi (iç mekân paneli + arka menteşeli kanat). (2) Mutfak/banyo aksesuarları (kitchen_sink, bathroom_shower1, washing_machine, teacup/kettle vb.) bu fazda bilinçli statik dekor sınıfına alındı — lavabo/ayna/toilet dinamikleri parametric eski kimliklerde GLB visual replacement ile zaten çözümlü; yeni etkileşim isterse envanter kilidi üzerinden bilinçli genişletilir. (3) Variety tabanlı doğa GLB'leri (pine/maple/birch…) bu iki katalogda değil — envanter kapsamı CC0+pending ile sınırlı.
- **Derleme / test durumu:** `:app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **52 suite / 343 test / 0 failure / 0 error / 0 skipped** (§63 baseline 50/335 + Phase4CoverageInventoryTest 2 + Phase4PerfBudgetTest 5 + OpenPropCatalogLogicTest +1). Envanter listeleri tek döküm turunda (assertion failure message) üretildi ve birebir doğrulandı.
- **Dal / birleştirme:** Faz 4 kodu `codex/avlu-phase4-interactions-perf` dalında (`main` = `7673fd3` taban) **`3b1ab74`** + doküman `65dfd77`; kullanıcı onayıyla `main`'e merge + push edildi — **`main` = `a572c8f`** (doc-sync `daa3661`).

## 65. Yeni Paket Faz 5 — Dokümantasyon, Lisans Durumu Doğrulaması ve Cihaz Kabul Listesi (02.01.2027, OpenCode)

- **Amaç:** `docs/AVLU-YENI-PAKETLER-PLANI.md` §9 Faz 5 (son entegrasyon fazı) — (a) doküman güncellemeleri (`AVLU_PROGRESS.md`, `AVLU_ASSETS.md`, plan dokümanı), (b) 280 bekleyen lisans modelinin `unverified` durumunun doğrulanması/kilitlenmesi, (c) emülatör/cihaz görsel kabul listesi. Faz 4 merge tabanı `main` = `daa3661` (52/343 yeşil) üzerine `codex/avlu-phase5-docs-checklist` dalı açıldı.
- **Lisans durumu doğrulaması:**
  - `model_sources/prepared_packs_2026_12/manifest.json` → `pendingLicenses` 5 paket: **`cooking_assets` 130, `furniture` 23, `outdoor_decorations` 52, `survival_kit` 43, `survival_pack` 32 = 280 model**, `license = "unverified"`. `README.md` "Lisans metni bekleyen paketler" tablosu ve `RAW_FILES.md` aynı sayıları verir.
  - Kod: `PendingPackCatalog.records` 280 (paket dağılımı birebir), oyunda 279 (`coffee_table` → `fur_coffee_table` spec-only alias, `inGameCatalog=false`); `PendingPackModelSpecs` 280 spec'in tamamında `allowMaterialTint = false` (lisans gelene kadar dokular yeniden renklendirilmez) + `allowProceduralFallback = true`.
  - APK envanteri: **498 kök statik GLB + 70 aktör GLB = 568 GLB** (142 CC0 iç mekân + 280 bekleyen + 76 önceki + 70 aktör); `app/src/main/assets/avlu_models/` toplam **43,86 MiB**.
- **Yapılan işler:**
  - `Phase5LicenseStatusTest.kt` (**2 düz JUnit**): (1) paket dağılımı + 280 toplam + 279 oyun kaydı + spec-only `coffee_table` alias kilidi; (2) 280 spec'te `allowMaterialTint = false` ve `allowProceduralFallback = true` kilidi. Lisans metni sağlandığında bu test bilinçli güncellenir.
  - `docs/AVLU-YENI-PAKETLER-PLANI.md`: §9 altına **durum özeti tablosu** (Faz 1–5, kanıt commit'leri, korunan kısıt doğrulaması) + yeni **§10 Emülatör / cihaz görsel kabul listesi** (10.1 kapı/pencere, 10.2 cihaz kapakları+perde+lamba, 10.3 mobilya oturma/yatma/özelleştirme, 10.4 genel/performans; kabul kuralı).
  - `AVLU_ASSETS.md` §16: Faz 5 lisans durumu özeti + kabul listesi referansı.
  - `AVLU_PROGRESS.md` §65 + §4 devir tablosu + §5 geçmiş satırı; `docs/AVLU-FAZ-TAKIBI.md` E5 satırı + takip işi.
- **Davranış notları:** (1) Kod tarafında değişiklik yok — Faz 5 doküman + doğrulama testi fazıdır; önceki fazların davranışı/testleri aynen korunur. (2) Cihaz kabul listesi maddeleri (plan §10) emülatör/gerçek cihaz erişimi olmadığı için işaretlenmedi; bulunan görsel sapmalar ilgili faz commit'ine atıfla yeni § kaydı açar.
- **Derleme / test durumu:** `:app:testDebugUnitTest` → **BUILD SUCCESSFUL**; **53 suite / 345 test / 0 failure / 0 error / 0 skipped** (§64 baseline 52/343 + `Phase5LicenseStatusTest` 2 test).
- **Dal / birleştirme:** Faz 5 kodu `codex/avlu-phase5-docs-checklist` dalında (`main` = `daa3661` taban) **`f33bae2`** + doküman `6a52478`; kullanıcı onayıyla `main`'e merge + push edildi — **`main` = `69880d0`**. Yeni Paketler programının (H1–H4 hazırlık + E0–E5 entegrasyon) kod/doküman aşaması tamamlandı; kalan işler cihaz görsel kabul listesi (plan §10) ve lisans metinleridir.
