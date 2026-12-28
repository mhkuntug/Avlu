

---

## 7. G4 Part 2 — MegaKit + Ultimate Crops hazır model envanteri (29.12.2026)

OpenCode'ın kotası dolmadan önce tamamladığı dönüşümler denetlendi, normalleştirildi ve teslim edildi. Oyun kodu/render/mekanik değişikliği yapılmadı; entegrasyon AI Studio'ya bırakıldı.

- **Kapsam:** `Stylized Nature MegaKit[Standard]` (Quaternius, CC0) ve `Ultimate Crops` (Quaternius, CC0) paketlerinden {{MODELS}} optimize GLB ({{CROPS}} ekin/ağaç modeli + {{MEGAKIT}} doğa modeli), toplam {{BYTES}} bayt.
- **Depo konumu:** hazır modeller `model_sources/prepared_g4/` (APK'ya girmez; AI Studio seçtiklerini `app/src/main/assets/avlu_models/` altına katalog/test entegrasyonuyla alır); ham kaynaklar `model_sources/Stylized_Nature_MegaKit/` ve `model_sources/Ultimate_Crops/`; betik zinciri `tools/g4/`.
- **Manifest ve kanıt:** `model_sources/prepared_g4/manifest.json` (kaynak model, kategori, üçgen/sürü sayısı, sınırlar, gömülü dokular, decimation oranı) ve `model_sources/prepared_g4/VERIFY_REPORT.txt` (bütçe/struct/doğrulama raporu).
- **Optimizasyon özeti:** normal map'ler çıkarıldı; yalnız baseColor dokuları kategori bütçesine küçültülerek gömüldü (512 px ağaç/kaya/prop, 256 px yaprak/çiçek/yer örtüsü); 7 MegaKit modeli üçgen bütçesine decimate edildi; ekinler düz renkli `OPAQUE`, yaprak/çiçek `MASK` + `alphaCutoff=0.2` (kaynak değeri); tüm prepared GLB'lere `COLOR_0` garantili tek-node/tek-mesh normalizasyonu uygulandı.
- **Kategori dağılımı:** ağaçlar `TREE`, yer örtüsü/çiçek/çalı `FOLIAGE`, kaya/çakıl `ROCK`, ekin ve mantar/kaya-yolu aksesuarları `PROP`. Katalog kimlikleri, çarpışma kutuları, prosedürel fallback'ler, tester tohumu ve testler AI Studio tarafından `manifest.json` verisiyle eşleştirilecek.
- **Ekin modeli notu:** büyüme (`1–4/crop`) ve `harvested` aşamaları ayrı GLB'ler olarak hazırlandı; dikilebilir ekin döngüsüne bağlanıp bağlanmayacağı AI Studio kararıdır (dekor olarak da kullanılabilir).
- **Kaynak ve lisans:** MegaKit ZIP'i ve Ultimate Crops FBX/Blend arşivleri masaüstündeki `Avlu ham/model` klasöründe korunur; depoya yalnızca glTF/FBX kaynak alt kümeleri, lisans ve önizleme alındı. `.blend`, `OBJ/`, `Textures-*/` ve normal map'ler Git dışında tutuldu.

### 7.1 Paket adaylığı güncellemesi

| ID | Tür | Kaynak | Lisans | Durum |
|---|---|---|---|---|
| ENV-02 | Çevresel 3D modeller (part 2) | `model_sources/Stylized_Nature_MegaKit/` | CC0 1.0 (`License.txt`) | **Hazır (prepared)** — {{MEGAKIT}} model doğrulandı; entegrasyon bekliyor |
| ENV-03 | Ekin/ağaç modelleri | `model_sources/Ultimate_Crops/` | CC0 1.0 (`License.txt`) | **Hazır (prepared)** — {{CROPS}} model doğrulandı; entegrasyon bekliyor |
