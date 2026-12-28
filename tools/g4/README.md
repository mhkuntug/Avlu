# tools/g4 — Avlu G4 model hazırlık zinciri

OpenCode'ın yarım kalan G4 part 2 çalışmasını tamamlamak ve yeniden üretilebilir kılmak için kullanılan betikler. Oyun koduna, renderer'a ve mekaniklere dokunulmaz; çıktılar `model_sources/prepared_g4/` altına teslim edilir ve katalog/Firestore entegrasyonu AI Studio tarafından yapılır.

## Dosyalar

| Betik | Rol |
|---|---|
| `export_crops.py` | Blender 4.2 headless; Ultimate Crops FBX → GLB (102 model; sRGB düz renkler, OPAQUE, animasyonsuz). |
| `decimate_megakit.py` | Blender headless; bütçeyi aşan MegaKit modellerinde COLLAPSE decimation (`TREE ≤ 6500`, `FOLIAGE ≤ 1500` üçgen). |
| `resize_textures.ps1` | GDI+ doku küçültme/kodlama (512/256 px; JPEG q85 opak, PNG alfa). |
| `build_megakit.py` | MegaKit glTF → GLB yeniden paketleme: normal map'ler ve kullanılmayan dokular çıkar, baseColor gömülür, yaprak/çiçek `MASK` + `alphaCutoff=0.2`. |
| `normalize_prepared.py` | Tek-node/tek-mesh normalizasyonu ve eksik `COLOR_0` tamamlaması (beyaz VEC4). |
| `verify_prepared.py` | GLB 2.0 struct, gömülü varlık, bütçe (üçgen/doku/CPU), materyal ve alfa kuralları denetimi. |
| `build_manifest.py` | crops+megakit istatistiklerinden birleşik `manifest.json`; istatistik↔dosya çapraz kontrolü. |
| `analyze_color.py` | Kaynak doku alfa histogram analizi (opak/kesim sınıflandırması için). |
| `repair_fbx_transform.py` | Blender headless; tek bir FBX kaynağını düğüm dönüşümü geometriye pişirerek yeniden dışa aktarır ve istatistiğini günceller (`bush_berries_1` için kullanıldı). |
| `pad_square_texture.ps1` | Kare olmayan kesim dokusunu şeffaf tuvalde kare POT boyutuna tamamlar (`Flowers` 256×249 → 256×256 için kullanıldı). |
| `run_g4_part2.ps1` | Tek komutla orkestratör: doğrula → normalleştir → manifest → depoya taşı → belgeleri güncelle → dal aç, commit, push. |


## Çalıştırma

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools\g4\run_g4_part2.ps1
# yalnızca planı görmek için: -DryRun
# push'suz: -SkipPush
```

Gereksinimler: git, PowerShell 5.1+, Blender 4.2 taşınabilir (ZIP yerelde; depoya girmez) ve onun gömülü Python 3.11'i (stdlib yeterlidir). Betikler g4prep geçici çalışma klasörünü (`%TEMP%\opencode\g4prep`) kaynak olarak kullanır; klasör yoksa yeniden üretim için ham paket ZIP'lerinden `extract/` adımının önce yapılması gerekir.

## Bilinen notlar

- MegaKit yaprak/çiçek materyalleri kaynakta `alphaCutoff=0.2` ile gelir; part 1 Ultimate Stylized Nature paketinde kullanılan 0.5 değerinden farklıdır. Ayrıştırıcı GLB'deki değeri okur; AI Studio entegrasyonunda tek değer istenirse yeniden paketleme bu betikten yapılır.
- Ekin modelleri dokusuz/düz renklidir (`baseColorFactor` sRGB); `PROP` kategori bütçesine uyar.
- Decimation yalnızca 7 model için gerekliydi (TwistedTree 1–5, DeadTree_2, Flower_4_Group); diğerlerinde kaynak üçgen sayısı zaten bütçe içinde.
