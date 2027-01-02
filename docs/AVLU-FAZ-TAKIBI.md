# Avlu — Faz Planı ve Aşama Raporları (Ortak Dosya)

**Amaç:** Yeni Paketler programının tüm fazlarının (hazırlık + entegrasyon) plan özetini ve tamamlanan fazların aşama raporlarını tek dosyada tutmak. Bu dosya OpenCode, AI Studio ve GPT oturumları arasında **ortak referans**tır; her faz kapandığında buraya rapor satırı/ bölümü eklenir.

- **Kaynak plan:** `docs/AVLU-YENI-PAKETLER-PLANI.md` (§9 entegrasyon fazlarının tam kapsamı burada).
- **Detaylı ilerleme kaydı:** `AVLU_PROGRESS.md` (§ numaralı faz kayıtları + §4 aktif devir tablosu).
- **Protokol (§3):** Her dal yalnızca **kullanıcı onayıyla** `main`'e merge edilir ve `origin/main`'e push edilir. Her faz kendi birim testleriyle yeşile alınmadan kapatılmaz.
- **Korunan kısıtlar:** 280 lisans metni bekleyen model `unverified`/`pendingLicenses` bayrağını korur; prosedürel fallback'ler ve mevcut etkileşimler bozulmaz; bütçe ≤12k üçgen / ≤512 px doku / 48 MiB CPU glTF LRU.

**Son güncelleme:** 02.01.2027 (OpenCode) — Entegrasyon Faz 5 kod + doküman tamamlandı (`codex/avlu-phase5-docs-checklist`, taban `daa3661`; merge/push onayı bekliyor). Faz 4 `main`'de (`a572c8f`).

---

## 1. Faz Haritası (özet)

| # | Faz | Tür | Durum | Kanıt (main) |
|---|---|---|---|---|
| H1 | Hazırlık Faz 1 — Yiyecek & mutfak (433 GLB) | Hazırlık | ✅ TAMAM | `codex/avlu-new-packs-prep` → `main` (`6bee8d1` taban, 31.12.2026) |
| H2 | Hazırlık Faz 2 — Mobilya & iç mekân | Hazırlık | ✅ TAMAM | `codex/avlu-newpacks-faz2` → `main` `5d4b53d` |
| H3 | Hazırlık Faz 3 — Çiftlik yapıları | Hazırlık | ✅ TAMAM | H2 ile birlikte (`5d4b53d`) |
| H4 | Hazırlık Faz 4 — Dekor & props seçkisi | Hazırlık | ✅ TAMAM | H2 ile birlikte (`5d4b53d`); **toplam 876 GLB, `verify_packs.py` ERRORS: 0** |
| E0 | Bekleyen lisans entegrasyonu (280 model) | Entegrasyon | ✅ TAMAM | `codex/avlu-pending-packs-integration` (APK'ya dahil, `unverified` korundu) |
| E1 | Entegrasyon Faz 1 — Kapı/pencere açılış stilleri (21 CC0) | Entegrasyon | ✅ TAMAM | `8b25480` → `main` `--no-ff` `80f8b1e` + push |
| E-fix | Conscrypt test ortam düzeltmesi | Altyapı | ✅ TAMAM | `f3fd5d5` → `main` `--no-ff` `6a51c85` + push |
| E2 | Entegrasyon Faz 2 — Açılabilir cihaz/kapak/çekmece/lamba/perde | Entegrasyon | ✅ TAMAM | `978028c`+`e592fdd` → `main` `--no-ff` `8d3e510` + push; doc-sync `c439f82` → `4852709` |
| E3 | Entegrasyon Faz 3 — Oturma/yatma + tam mobilya özelleştirme | Entegrasyon | ✅ TAMAM (merge + push edildi) | `main` = `a8f9a3c` (merge; kod `7a410b7`, doküman `46ff174`; taban `ab51673`) |
| E4 | Entegrasyon Faz 4 — Kalan etkileşimler + optimizasyon/performans | Entegrasyon | ✅ TAMAM (merge + push edildi) | `main` = `a572c8f` (merge; kod `3b1ab74`, doküman `65dfd77`; taban `7673fd3`) |
| E5 | Entegrasyon Faz 5 — Dokümantasyon + lisans + cihaz doğrulama | Entegrasyon | ✅ KOD TAMAM (merge/push onayı bekliyor) | `codex/avlu-phase5-docs-checklist` (taban `daa3661`; `AVLU_PROGRESS.md` §65, plan §9 durum + §10 kabul listesi) |

---

## 2. Hazırlık Fazları — Aşama Raporları

### H1 — Yiyecek & mutfak (31.12.2026)
- **Kapsam:** 433 GLB (`food/` 236 + `kitchen/` 197); 303 CC0 + 130 `cooking_assets` (`unverified`, kullanıcı kararıyla listelendi — `RAW_FILES.md` + `manifest.pendingLicenses`).
- **Araçlar:** `tools/newpacks/prepare_packs.py` + `verify_packs.py` + `run_packs.ps1`; decimation yalnız eşiği aşanlarda (`mesh_strainer` 23.786 → 11.800 üçgen).
- **Kayıt:** `AVLU_PROGRESS.md` §40–§41.

### H2+H3+H4 — Mobilya/iç mekân + yapılar + dekor/props (31.12.2026)
- **Kapsam:** +443 GLB (`furniture/` 43, `bathroom/` 11, `interior/` 111, `buildings/` 23, `decor/` 52, `props/` 203); birleşik katalog **876 GLB / 37.024.524 B**; 32 çakışma önekle ayrıldı (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`); `Drawer_4` `excluded`.
- **Doğrulama:** `verify_packs.py` **876/876, ERRORS: 0**; en yüksek üçgen 11.799 < 12.000 (decimation gerekmedi).
- **Lisans:** `licenses/` 7 CC0; 5 bekleyen paketin ham dosya listesi `RAW_FILES.md`'de.
- **Kayıt:** `AVLU_PROGRESS.md` §42; merge `5d4b53d`.

### E0 — 280 bekleyen modelin oyun entegrasyonu (31.12.2026)
- **Kapsam:** 5 `unverified` paket (furniture 23, cooking_assets 130, outdoor_decorations 52, survival_kit 43, survival_pack 32) oyun + APK'ya `PendingPackCatalog.kt` ile dahil edildi; **lisans bayrağı korundu**.
- **Kayıt:** `AVLU_PROGRESS.md` §43–§44.

---

## 3. Entegrasyon Fazları — Aşama Raporları

### E1 — Kapı/Pencere Açılış Stilleri (01.01.2027) ✅
- **Kapsam:** 21 CC0 açılış stili (13 kapı + 8 pencere) inşa modu duvar açıklığı **stili** olarak.
- **Yapılan:** `OpeningStyleCatalog` + `ModelCustomSpec` `os=` token + inşa/özelleştirme UI (`OpeningStyleCustomizeControls`) + renderer menteşeli GLB çizimi (çift kapı primitive bölme, parametrik fallback); 21 model statik dekor kataloglarından filtrelendi (142/139 sayıları korundu).
- **Test:** `OpeningStyleCatalogLogicTest` 3 test; tam suite yeşildi.
- **Commit:** `8b25480` → `main` `--no-ff` **`80f8b1e`** + push.
- **Kayıt:** `AVLU_PROGRESS.md` §55.

### E-fix — Conscrypt Test Ortam Düzeltmesi (01.01.2027) ✅
- **Sorun:** Conscrypt 2.5.2 Windows DLL'i JDK 21'de yüklenemiyordu (JVM `0xC0000409` crash) → Robolectric testleri kırıktı.
- **Çözüm:** `robolectric.properties` → `conscryptMode=off` (testler Conscrypt gerektirmiyor; uygulama kodu kullanmıyor).
- **Test:** Tam suite **42 suite / 292 test / 0 hata**.
- **Commit:** `f3fd5d5` → `main` `--no-ff` **`6a51c85`** + push.
- **Kayıt:** `AVLU_PROGRESS.md` §56.

### E2 — Açılabilir Cihaz/Kapak/Çekmece/Lamba/Perde (02.01.2027) ✅
- **Kapsam:** Öğe bazlı `ChatRoom.openPropIds` (cap 48; `retro_fridge` eski global `fridgeOpen` akışında korundu) + `OpenPropCatalog` **35 spec / 6 tür**: buzdolabı ×2, dolap ×7, fırın ×5 (alt menteşe), mikrodalga, soğutucu kutusu, çekmece ×7 (öne kayar), perde ×2, lamba ×5. Ocak üstleri bilinçli olarak kapaksız pişirme istasyonları.
- **Görsel:** `OpenPropOverlayModels` runtime kapak bindirmesi (koyu iç panel + menteşeli kanat / fırın kapağı / kutu kapağı / kayan çekmece / lamba glow küresi; gece-gündüz renk); kapalıyken geometri çizilmez. GLB perdeler statik çizimden ayrıldı: rod statik matrisle, drape açıkken yukarı toplanarak (bunch) per-frame çizim (`primitiveIndices` hattı). Duvar-mount cihazlar (upper_cabinet) `resolveWallDecor` ile hizalı.
- **Etkileşim:** `prop_toggle`/`curtain_toggle` balon pill'leri + `resolveSingleBubbleActionKey` + `GardenScreen` yürüme/toggle/ses/haptik handler; söndürülmüş lambalar dış point-light adayından çıkarılır.
- **Test:** `OpenPropCatalogLogicTest` 7 düz JUnit; **43 suite / 299 test / 0 hata**.
- **Commit:** `978028c` + `e592fdd` → `main` `--no-ff` **`8d3e510`** + push; doc-sync `c439f82` → **`4852709`**.
- **Ortam notu:** Temp altındaki Android SDK (`build-tools;36.0.0`, `platforms;android-37.0`) Temp temizliğiyle bozuldu; cmdline-tools 13114758 ile onarıldı.
- **Kayıt:** `AVLU_PROGRESS.md` §57.

---

## 4. Sıradaki Fazlar (plan özeti — başlatma kullanıcı onayıyla)

### E3 — Oturma/Yatma Mobilyaları + Tam Mobilya Özelleştirme ✅
- **Kapsam:** Kanepeler (`ufn_sofa`, `fur_sofa`, `sofa_long/double`, `couch_*`), koltuk/sandalye (`uhi_chair_*`, `ufn_chair`, `fur_chair`, `chair_cushioned`, `fur_stool`, `od_chair/bench`), yataklar (`uhi_bed_king`, `fur_bed_king`, `bed`, `bedroll`, `bedroll_frame`, `sleepbed`), masalar/sehpalar.
- **Dinamikler:** `sofa_sit`/`sit_bench`/`bed_sleep`/örtü akışlarına bağlama; oturma noktası/yonü; çoklu oturma + yatak örtüsü overlay'leri.
- **Özelleştirme:** İç mekân CC0/pending kayıtlarında `UNIFORM_ONLY` kısıtını gerçek eksenlere açma (kanepede genişlik/derinlik, masada bacak yüksekliği, yatakta ölçü); desen/kumaş malzeme bölgeleri + renk varyasyonları (`capabilityForDecor` + `MaterialFinishCatalog` + `Farm3DMaterialOverrides`).
- **Testler:** Eksen sınırları, bölge malzemeleri, oturma/yatma noktası, fallback.

### E4 — Kalan Etkileşimler + Optimizasyon/Performans
- **Kapsam:** Mutfak/banyo aksesuarları (bathtub→küvet alternatif akışı, lavabo/ayna), dekoratif/oyuncak/çiftlik öğeleri (`chest`, `box`, `campfire`, `od_*`, `survival_*`), yemek/kitchen eşyaları.
- **Optimizasyon:** Görünürlük/mesafe far culling, GLB örnekleme paylaşımı, cache pin/trim dengesi, gerekirse decimation; APK boyutu + 48 MiB CPU LRU bütçe ölçümü.
- **Testler:** Kapsam envanteri (142+280 modelin her biri en az bir dinamiğe veya bilinçli "dekor" sınıfına bağlı), bütçe/pivot denetimi, regresyon paketi.

### E5 — Dokümantasyon + Lisans + Cihaz Doğrulama ✅ (kod + doküman tamam; merge/push onayı bekliyor)
- `AVLU_PROGRESS.md`, `AVLU_ASSETS.md`, plan dokümanı güncellemeleri; 280 modelin `unverified` korunduğunun doğrulanması.
- Emülatör/cihaz görsel kabul listesi: kapı/pencere ekleme-açma-özelleştirme, cihaz kapakları, mobilya oturma/yatma, FPS/bellek.
- **Tamamlanan (02.01.2027):** 280 bekleyen lisans modeli doğrulandı (`manifest.json` `pendingLicenses`: cooking_assets 130 + furniture 23 + outdoor_decorations 52 + survival_kit 43 + survival_pack 32; `license="unverified"`), `Phase5LicenseStatusTest` (2 düz JUnit) paket dağılımı + 279 oyun kaydı + `coffee_table` alias + `allowMaterialTint=false`/fallback açık kilidi; plan dokümanı §9 durum özeti + **§10 cihaz görsel kabul listesi** (10.1–10.4); `AVLU_ASSETS.md` §16; `AVLU_PROGRESS.md` §65. Test: **53 suite / 345 test / 0 hata**. Dal: `codex/avlu-phase5-docs-checklist` (taban `daa3661`).

---

## 5. Açık Takip İşleri

| İş | Nereden geldiği | Not |
|---|---|---|
| GLB primitive bölme (ufn_closet temiz sol/sağ kapaklarını gerçek kanatlara taşıma) | E2 | Runtime bindirme çözüyor; GLB bölme ayrı iş |
| Lambalar artık varsayılan kapalı başlıyor (`lamp_post`/`floor_lamp` eski gece-otomatik davranışı öğe bazlı kontrole geçti) | E2 | Bilinçli davranış değişikliği |
| Emülatör/cihazda E1+E2 görsel kontrolü (kapak hizaları, perde bunch, lamba glow) | E1/E2 | ADB/emülatör erişimi yoktu |
| 280 model + 76 `texture_sources/` dokusunun lisans metinleri | Kullanıcı | Gelene kadar `unverified` |
| Mutfak/banyo aksesuarları + cooking takımları bilinçli statik dekor sınıfında (kitchen_sink, bathroom_shower1, washing_machine, kettle/teacup vb.) | E4 | Etkileşim isterse `Phase4CoverageInventoryTest` envanteri üzerinden bilinçli genişletilir |
| Emülatör/cihazda E4 görsel kontrolü (sandık/kutu/fıçı kapak bindirmesi hizaları) | E4 | ADB/emülatör erişimi yoktu |
| Emülatör/cihaz görsel kabul listesi (plan §10: 10.1 kapı/pencere, 10.2 cihaz kapakları/perde/lamba, 10.3 mobilya oturma-yatma-özelleştirme, 10.4 performans/fallback) | E5 | Cihazda/streaming emülatörde tiklenmeden lisans/cihaz doğrulaması kapanmış sayılmaz |
| `firestore.indexes.json` deploy HTTP 403 | Eski | Altyapı takip işi |

---

## 6. Ortak Notlar (AI Studio / diğer oturumlar için)

1. **Push/merge sadece kullanıcı onayıyla** (§3). Bu dosyada "TAMAM" yazan fazlar `main`'e push edilmiştir; diğer fazlara başlamadan önce kullanıcı onayı alın.
2. **Test kapısı:** Her faz `./gradlew :app:testDebugUnitTest` ile tam suite yeşil olmadan kapatılmaz (son bilinen: **43 suite / 299 test / 0 hata**, `main` = `4852709`).
3. **Detay her zaman `AVLU_PROGRESS.md`'dedir:** Bu dosya özet + rapor katmanıdır; çelişki durumunda `AVLU_PROGRESS.md` ve plan dokümanı esastır.
4. **Ortam:** Android SDK `C:\Users\MHKun\AppData\Local\Temp\opencode\android-sdk` (Temp temizliğine karşı `cmdline-tools` 13114758 `%TEMP%\opencode\clt2` altında yedek olarak hazır; bozulursa `sdkmanager --sdk_root` ile kırık klasörler silinip `platforms;android-37.0` + `build-tools;36.0.0` yeniden kurulur).