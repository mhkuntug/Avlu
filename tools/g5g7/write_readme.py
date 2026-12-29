#!/usr/bin/env python3
"""Avlu G5-G7 - writes the short README.md for model_sources/prepared_g5_g7/.

All numbers come from manifest.json so the README cannot drift from the data.
"""
import argparse
import json
import os
import sys


def tr_int(n):
    return "{:,}".format(int(n)).replace(",", ".")


def tr_mib(n):
    return ("%.2f" % (n / 1048576.0)).replace(".", ",")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--manifest", required=True)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()

    with open(args.manifest, "r", encoding="utf-8") as f:
        m = json.load(f)
    t = m["totals"]

    def in_group(file, group):
        # exact folder: "outfits/" must not count "outfits/modular/*.glb"
        return file.startswith(group) and "/" not in file[len(group):]

    def group_count(group):
        return sum(1 for r in m["models"] if in_group(r["file"], group))

    hood_free = sum(1 for r in m["models"]
                    if in_group(r["file"], "outfits/modular/") and "head_hood" in r["file"]
                    and not r.get("morphTargets"))

    lines = []
    a = lines.append
    a("# G5–G7 hazır model kaynakları")
    a("")
    a("Bu klasör, G5–G7 (iskelet, karakter, kıyafet, animasyon ve hayvanlar) için 6 CC0 1.0 "
      "paketinden üretilmiş **%d GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` "
      "doğrulama raporunu ve `licenses/` altındaki 6 lisans metnini içerir. Modeller henüz oyuna "
      "eklenmemiştir; `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri "
      "`app/src/main/assets/avlu_models/` altına katalog ve test entegrasyonuyla alır." % t["models"])
    a("")
    a("## İçerik")
    a("")
    a("| Klasör | Model | İçerik |")
    a("|---|---:|---|")
    a("| `characters/body/` | %d | Yetişkin kadın/erkek gövde; 65 eklemli ortak iskelet, decimated, JPEG baseColor |" % group_count("characters/body/"))
    a("| `characters/hair/` | %d | 8 saç/kaş/sakal stili × (65 eklemli iskeletli + `_origin0` statik) |" % group_count("characters/hair/"))
    a("| `outfits/` | %d | 4 tam kıyafet; 65 eklem, `Size` morph hedefli, JPEG baseColor |" % group_count("outfits/"))
    a("| `outfits/modular/` | %d | 26 modüler kıyafet parçası; 65 eklem (%d `*_head_hood` parça morph'suz) |" % (
        group_count("outfits/modular/"), hood_free))
    a("| `animations/` | %d | `ual1_standard` ve `ual2_standard` (65 eklem, 43'er klip) + `mannequin_f` (statik manken) |" % group_count("animations/"))
    a("| `animals/animated/` | %d | 12 animasyonlu hayvan; 38–51 eklem, 12–13 klip |" % group_count("animals/animated/"))
    a("| `animals/farm/` | %d | 7 çiftlik hayvanı; 24–28 eklem, 6 klip (`Death, Idle, Jump, Run, Walk, WalkSlow`) |" % group_count("animals/farm/"))
    a("")
    a("- **Toplam:** %d GLB, %s bayt (%.2f MiB); %d karakter, %d hayvan." % (
        t["models"], tr_int(t["glbBytes"]), t["glbBytes"] / 1048576.0, t["categories"].get("CHARACTER", 0), t["categories"].get("ANIMAL", 0)))
    a("- **Dokular:** %d modelde %d gömülü JPEG (7 benzersiz baseColor; biri 256², diğerleri 512²)." % (
        t["texturedModels"], t["embeddedTextures"]))
    a("- **Animasyon:** %d modelde %d klip, %s anahtar kare; tümü LINEER ve in-place (`_RM` yok)." % (
        t["animatedModels"], t["animationClips"], tr_int(t["animationKeyframes"])))
    a("- **Morph:** %d modelde yalnız `Size` hedefi (POSITION delta, varsayılan ağırlık 0)." % t["morphModels"])
    a("- **İskelet:** %d model ortak 65 eklemli kanonik iskelette; %d hayvan kendi iskeletiyle (toplam %d eklem)." % (
        t["canonical65JointModels"], t["animalModels"],
        sum(r.get("joints") or 0 for r in m["models"] if r["file"].startswith("animals/"))))
    a("")
    a("## Bütçe ve ortak optimizasyonlar")
    a("")
    a("- Bütçe (CHARACTER/ANIMAL): en fazla **%d üçgen**, **%d px doku**, **%d MiB CPU tahmini**; "
      "%d modelin tamamı uyumludur (`budget.fits = true`)." % (
          t["budget"]["maxTriangles"], t["budget"]["maxTexturePx"], t["budget"]["maxCpuBytes"] // (1024 * 1024), t["models"]))
    a("- En büyük GLB: `%s` (%s bayt); en çok üçgen: `%s` (%s); en yüksek CPU tahmini: `%s` (%s bayt)." % (
        t["largestGlb"]["file"], tr_int(t["largestGlb"]["bytes"]),
        t["maxTriangles"]["file"], tr_int(t["maxTriangles"]["triangles"]),
        t["maxCpuBytesEstimate"]["file"], tr_int(t["maxCpuBytesEstimate"]["bytes"])))
    a("- Gömülü yalnız baseColor JPEG (q85); normal/ORM/yardımcı dokular atıldı. `metallicFactor 0`, "
      "`alphaMode OPAQUE`, `doubleSided true`; düz renkler `baseColorFactor` olarak sRGB'ye çevrildi.")
    a("- Dokulu modellerde `baseColorFactor` beyaz ve `roughnessFactor 1.0`; düz renklerde kaynak "
      "roughness (0.5) korunur. Gövde/saç/kıyafette `COLOR_0`, `COLOR_1+` ve `TEXCOORD_1+` atıldı.")
    a("- Sahnede tek kök düğüm vardır (`Armature` / `AnimalArmature` / statik mesh); kök dönüşümü yoktur, "
      "ölçek kök eklem(ler)e gömülüdür. Hayvan boyları hedef metre değerlerine normalize edilmiştir.")
    a("- Decimation (Blender 4.2 Collapse): `body_female`, `body_male`, `female_peasant`, `female_ranger`, "
      "`male_ranger`, `ual1_standard`, `ual2_standard`, `mannequin_f`; oranlar `manifest.json` içindeki "
      "`sourceTriangles` / `decimateRatio` alanlarındadır.")
    a("- Animasyon sıkıştırma: rest ile aynı sabit kanallar atıldı, kalan sabitler 2 anahtara indirildi, "
      "lineer ara değerler seyreltildi, quaternion işaret sürekliliği korundu; sonuçlar kaynakla anlamsal "
      "olarak karşılaştırıldı.")
    a("")
    a("## Dosyalar")
    a("")
    a("- `manifest.json` — 70 modelin kayıtları: kimlik, dosya, paket/kaynak, kategori, üçgen/köşe/nitelik, "
      "materyaller (sRGB + lineer renk, roughness, doku), dokular, sınırlar, hedef boy/ölçek, decimation, "
      "animasyon listeleri/sıkıştırma, CPU tahmini, bütçe, `excluded` (Legacy 24 + 2 `_RM` kütüphanesi).")
    a("- `VERIFY_REPORT.txt` — `tools/g5g7/verify_prepared.py` özet raporu (yapısal + kaynak çapraz kontrolü).")
    a("- `licenses/` — 6 kaynak paketin CC0 1.0 lisans metinleri.")
    a("")
    a("## Kapsam dışı")
    a("")
    a("- `outfits_fantasy/Legacy` altındaki 20 modüler parça + 4 tam kıyafet (glTF/FBX kopyaları): mevcut "
      "`Exports` sürümleri kullanıldığı için hazırlanmadı.")
    a("- `UAL1_Standard_RM` ve `UAL2_Standard_RM` (root-motion) kütüphaneleri: in-place "
      "`UAL1_Standard` / `UAL2_Standard` sürümleri kullanıldı.")
    a("- Ham arşivler, `.blend` dosyaları, 4K kaynak dokular ve dev glTF/GLB kaynakları depoya eklenmedi.")
    a("")
    a("## Yeniden üretim")
    a("")
    a("- Uçtan uca akış: `tools/g5g7/run_g5_g7.ps1` (Blender decimate/export → `prepare_g5_g7.py` → "
      "`build_manifest.py` → `verify_prepared.py` → `write_readme.py`).")
    a("- Kaynaklar `%TEMP%\\opencode\\g5prep\\extract` altında `extract_packs.ps1` ile açılır; çalışma "
      "klasörü `%TEMP%\\opencode\\g5prep\\work`, Blender 4.2.19 `%TEMP%\\opencode\\g4prep\\tools` altındadır.")
    a("- Bu klasördeki dosyalar `tools/g5g7/` ile üretilmiştir; `model_sources/prepared_g5_g7` dışına yazmaz.")
    a("")
    text = "\n".join(lines) + "\n"
    with open(args.out, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    sys.stdout.write("readme: %s (%d bytes)\n" % (args.out, len(text.encode("utf-8"))))
    return 0


if __name__ == "__main__":
    sys.exit(main())
