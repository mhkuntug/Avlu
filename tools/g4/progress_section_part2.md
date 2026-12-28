

---

## 12. G4 Part 2 — MegaKit + Ultimate Crops dönüşümünün tamamlanması ve teslimi (29.12.2026, Kiro)

**Bağlam:** OpenCode, G4 kaynaklarını dönüştürürken kullanım kotası dolduğu için işi yarıda bıraktı. Kalan iş tek orkestratör betiğiyle (`tools/g4/run_g4_part2.ps1`) tamamlandı; oyun kodu, renderer ve mekaniklere dokunulmadı.

- **Devralınan durum (denetlendi):** ekin FBX→GLB dönüşümü 102/102, MegaKit glTF→GLB paketleme 68/68, decimation işi 7/7, doku küçültme işi 14/14 tamamdı; doğrulama, normalizasyon, manifest, depoya taşıma, belge güncellemesi, dal ve push adımları kalmıştı.
- **Yapılan işler:** (1) prepared GLB'lere tek-node/tek-mesh normalizasyonu ve eksik `COLOR_0` beyaz vertex rengi tamamlaması (`tools/g4/normalize_prepared.py`); (2) tam bütçe/struct doğrulaması ve raporu (`verify_prepared.py` → `model_sources/prepared_g4/VERIFY_REPORT.txt`); (3) birleşik istatistik↔dosya çapraz kontrollü manifest (`tools/g4/build_manifest.py` → `model_sources/prepared_g4/manifest.json`); (4) ham kaynakların depoya alınması: `model_sources/Stylized_Nature_MegaKit/` (glTF alt kümesi + lisans/önizleme; OBJ/FBX kopyaları ve normal map'ler hariç) ve `model_sources/Ultimate_Crops/` (102 FBX + lisans/önizleme; Blend arşivi hariç); (5) prepared GLB'lerin `model_sources/prepared_g4/` altına taşınması; (6) tüm dönüşüm betiklerinin `tools/g4/` altına kaydedilmesi ve bu bölümün `AVLU_ASSETS.md` §7 güncellemesi.
- **Teslim ölçüleri:** {{MODELS}} model, {{BYTES}} bayt ({{CROPS}} Ultimate Crops + {{MEGAKIT}} Stylized Nature MegaKit), hepsi kategori bütçelerine uygun ve doğrulamadan geçti.
- **AI Studio'ya kalan entegrasyon işleri:** manifest'ten seçilecek modellerin `app/src/main/assets/avlu_models/` altına alınması; `Farm3DModelCatalog`, `GardenCatalog`, `FarmLifeCatalog`, `ModelCustomizationCatalog`, çarpışma/etkileşim geometrisi, prosedürel fallback'ler ve tester tohumu kayıtları; yeni JVM testleri; MASK `alphaCutoff=0.2` (MegaKit kaynak değeri) ile part 1'deki 0.5 arasında tekilleştirme kararı; ekin büyüme/hasat aşamalarının dikilebilir ekin döngüsüne bağlanıp bağlanmayacağı.
- **Cihaz/emülatör görsel doğrulaması:** yapılmadı (bu ortamda emülatör yok); part 1 kontrol listesiyle birlikte kullanıcıya bırakıldı.
- **Dal / push:** `{{BRANCH}}` dalı üzerinden GitHub'a push edildi; main ile birleştirme yalnızca kullanıcı onayıyla yapılır.
