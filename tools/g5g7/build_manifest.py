#!/usr/bin/env python3
"""Avlu G5-G7 - builds model_sources/prepared_g5_g7/manifest.json.

Cross-checks the packer statistics (prepared_stats.json) against the prepared
tree before writing:

  * exactly the 70 expected GLBs exist (no missing / extra .glb files)
  * glbBytes == glbBytesVerified == real file size on disk
  * every record fits the CHARACTER/ANIMAL budget (12000 tris / 512 px / 6 MiB)
  * texture bytes / model counts / triangle sums are recomputed from the records

The manifest keeps the G4 top-level shape (generatedFor, preparedRoot, packs,
totals, models) and adds `excluded` (Legacy outfit duplicates and the _RM
root-motion animation libraries that are intentionally not prepared).
"""
import argparse
import json
import os
import sys
from collections import Counter, OrderedDict

EXPECTED_MODELS = 70
MAX_TRIANGLES = 12000
MAX_TEXTURE_PX = 512
MAX_CPU_BYTES = 6 * 1024 * 1024

PACK_ORDER = [
    "base_characters",
    "outfits_fantasy",
    "anim_lib_1",
    "anim_lib_2",
    "farm_animals",
    "animated_animals",
]

LEGACY_MODULAR = [
    "Female_Peasant_Arms", "Female_Peasant_Body", "Female_Peasant_Feet", "Female_Peasant_Legs",
    "Female_Ranger_Acc_Pauldrons", "Female_Ranger_Arms", "Female_Ranger_Body",
    "Female_Ranger_Feet", "Female_Ranger_Head_Hood", "Female_Ranger_Legs",
    "Male_Peasant_Arms", "Male_Peasant_Body", "Male_Peasant_Feet", "Male_Peasant_Legs",
    "Male_Ranger_Acc_Pauldron", "Male_Ranger_Arms", "Male_Ranger_Body",
    "Male_Ranger_Feet_Boots", "Male_Ranger_Head_Hood", "Male_Ranger_Legs",
]
LEGACY_OUTFITS = ["Female_Peasant", "Female_Ranger", "Male_Peasant", "Male_Ranger"]
LEGACY_GLTF = (["outfits_fantasy/Legacy/Exports/glTF (Godot-Unreal)/Modular Parts/%s.gltf" % n for n in LEGACY_MODULAR]
               + ["outfits_fantasy/Legacy/Exports/glTF (Godot-Unreal)/Outfits/%s.gltf" % n for n in LEGACY_OUTFITS])
LEGACY_FBX = (["outfits_fantasy/Legacy/Exports/FBX (Unity)/Modular Parts/%s.fbx" % n for n in LEGACY_MODULAR]
              + ["outfits_fantasy/Legacy/Exports/FBX (Unity)/Outfits/%s.fbx" % n for n in LEGACY_OUTFITS])
ROOT_MOTION_LIBS = [
    {
        "name": "UAL1_Standard_RM",
        "pack": "anim_lib_1",
        "files": [
            "anim_lib_1/Unreal-Godot/UAL1_Standard_RM.glb",
            "anim_lib_1/Unity/UAL1_Standard_RM.fbx",
        ],
    },
    {
        "name": "UAL2_Standard_RM",
        "pack": "anim_lib_2",
        "files": [
            "anim_lib_2/Unreal-Godot/UAL2_Standard_RM.glb",
            "anim_lib_2/Unity/UAL2_Standard_RM.fbx",
        ],
    },
]


def fail(errors):
    sys.stderr.write("build_manifest: %d error(s)\n" % len(errors))
    for e in errors[:60]:
        sys.stderr.write("  ! %s\n" % e)
    return 1


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--stats", required=True, help="prepared_stats.json written by prepare_g5_g7.py")
    ap.add_argument("--prepared", required=True, help="model_sources/prepared_g5_g7 directory")
    ap.add_argument("--out", default=None, help="output manifest path (default: <prepared>/manifest.json)")
    ap.add_argument("--generated-for", default=None)
    args = ap.parse_args()

    prepared = os.path.abspath(args.prepared)
    out_path = os.path.abspath(args.out) if args.out else os.path.join(prepared, "manifest.json")
    errors = []

    try:
        with open(args.stats, "r", encoding="utf-8-sig") as f:
            records = json.load(f)
    except Exception as ex:
        return fail(["cannot load stats %s: %s" % (args.stats, ex)])
    if not isinstance(records, list):
        return fail(["stats root is %s, expected list" % type(records).__name__])

    # ---- records <-> disk cross-check ---------------------------------------------------
    if len(records) != EXPECTED_MODELS:
        errors.append("stats has %d records, expected %d" % (len(records), EXPECTED_MODELS))
    seen_ids, seen_files = Counter(), Counter()
    for r in records:
        for key in ("id", "file", "pack", "category", "subcategory", "glbBytes", "glbBytesVerified",
                    "triangles", "vertices", "materials", "textures", "bounds", "budget"):
            if key not in r:
                errors.append("record %r missing key %r" % (r.get("file"), key))
        seen_ids[r.get("id")] += 1
        seen_files[r.get("file")] += 1
    for v, c in seen_ids.items():
        if c > 1:
            errors.append("duplicate id %r (%d records)" % (v, c))
    for v, c in seen_files.items():
        if c > 1:
            errors.append("duplicate file %r (%d records)" % (v, c))

    actual_glbs = []
    other_files = []
    for dp, dns, fns in os.walk(prepared):
        for fn in fns:
            rel = os.path.relpath(os.path.join(dp, fn), prepared).replace("\\", "/")
            if fn.lower().endswith(".glb"):
                actual_glbs.append(rel)
            else:
                other_files.append(rel)
    stats_files = {r.get("file") for r in records}
    for rel in sorted(stats_files - set(actual_glbs)):
        errors.append("GLB listed in stats but missing on disk: %s" % rel)
    for rel in sorted(set(actual_glbs) - stats_files):
        errors.append("GLB on disk but not in stats: %s" % rel)
    if len(actual_glbs) != EXPECTED_MODELS:
        errors.append("%d .glb files on disk, expected %d" % (len(actual_glbs), EXPECTED_MODELS))

    for r in records:
        rel = r.get("file")
        path = os.path.join(prepared, *str(rel).split("/"))
        if not os.path.exists(path):
            continue
        real = os.path.getsize(path)
        if r.get("glbBytes") != real:
            errors.append("%s: glbBytes %r != file size %d" % (rel, r.get("glbBytes"), real))
        if r.get("glbBytesVerified") != real:
            errors.append("%s: glbBytesVerified %r != file size %d" % (rel, r.get("glbBytesVerified"), real))
        budget = r.get("budget") or {}
        if budget.get("fits") is not True:
            errors.append("%s: budget.fits is not true" % rel)
        for k, v in (("maxTriangles", MAX_TRIANGLES), ("maxTexturePx", MAX_TEXTURE_PX), ("maxCpuBytes", MAX_CPU_BYTES)):
            if budget.get(k) != v:
                errors.append("%s: budget.%s %r != %r" % (rel, k, budget.get(k), v))
        if r.get("category") != budget.get("category"):
            errors.append("%s: budget.category %r != category %r" % (rel, budget.get("category"), r.get("category")))
        if r.get("triangles", 0) > MAX_TRIANGLES:
            errors.append("%s: %d triangles > %d" % (rel, r.get("triangles", 0), MAX_TRIANGLES))
        if r.get("cpuBytesEstimate", 0) > MAX_CPU_BYTES:
            errors.append("%s: cpuBytesEstimate %d > %d" % (rel, r.get("cpuBytesEstimate", 0), MAX_CPU_BYTES))
        for t in r.get("textures") or []:
            if max(t.get("width", 0), t.get("height", 0)) > MAX_TEXTURE_PX:
                errors.append("%s: texture %s exceeds %d px" % (rel, t.get("name"), MAX_TEXTURE_PX))
        if not r.get("optimizations"):
            errors.append("%s: optimizations list is empty" % rel)
        if r.get("animations"):
            if not isinstance(r.get("animationCompression"), list) or len(r["animationCompression"]) != len(r["animations"]):
                errors.append("%s: animationCompression does not match animations" % rel)
        else:
            if r.get("animations") is not None or r.get("animationCompression") is not None:
                errors.append("%s: non-animated record carries animation fields" % rel)

    if errors:
        return fail(errors)

    # ---- derived totals ------------------------------------------------------------------
    models = records
    packs = Counter(r["pack"] for r in records)
    for p in packs:
        if p not in PACK_ORDER:
            errors.append("unknown pack %r" % p)
    packs_sorted = {p: packs[p] for p in PACK_ORDER if p in packs}
    if len(packs_sorted) != len(packs):
        errors.append("pack count %d != expected %d" % (len(packs_sorted), len(packs)))

    pack_breakdown = OrderedDict()
    for p in PACK_ORDER:
        rs = [r for r in records if r["pack"] == p]
        if not rs:
            continue
        pack_breakdown[p] = {
            "models": len(rs),
            "glbBytes": sum(r["glbBytes"] for r in rs),
            "triangles": sum(r["triangles"] for r in rs),
            "vertices": sum(r["vertices"] for r in rs),
        }

    tex_entries = [(r["file"], t) for r in records for t in (r.get("textures") or [])]
    unique_tex = OrderedDict()
    for _, t in tex_entries:
        prev = unique_tex.get(t["name"])
        if prev is None:
            unique_tex[t["name"]] = {
                "name": t["name"], "format": t.get("format"), "width": t.get("width"), "height": t.get("height"),
                "bytes": t.get("bytes"), "alpha": t.get("alpha"), "source": t.get("source"),
                "usedBy": 1,
            }
        else:
            prev["usedBy"] += 1
            for k in ("format", "width", "height", "bytes", "alpha", "source"):
                if prev[k] != t.get(k):
                    errors.append("texture %s metadata mismatch across models (%s)" % (t["name"], k))

    anim_models = [r for r in records if r.get("animations")]
    clips = sum(len(r["animations"]) for r in anim_models)
    keyframes = sum(a["keyframes"] for r in anim_models for a in r["animations"])
    channels = sum(a["channels"] for r in anim_models for a in r["animations"])
    morph_models = [r for r in records if r.get("morphTargets")]
    j65 = [r for r in records if r.get("joints") == 65]
    animals = [r for r in records if r["category"] == "ANIMAL"]

    biggest_glb = max(records, key=lambda r: r["glbBytes"])
    biggest_tris = max(records, key=lambda r: r["triangles"])
    biggest_cpu = max(records, key=lambda r: r["cpuBytesEstimate"])

    generated_for = args.generated_for or (
        "Avlu G5-G7 (Base Characters, Outfits Fantasy, Animation Library 1/2, "
        "Farm Animals, Animated Animals - CC0 packs)")

    manifest = OrderedDict()
    manifest["generatedFor"] = generated_for
    manifest["preparedRoot"] = "model_sources/prepared_g5_g7/"
    manifest["packs"] = packs_sorted
    manifest["totals"] = OrderedDict([
        ("models", len(models)),
        ("glbBytes", sum(r["glbBytes"] for r in records)),
        ("packs", len(packs_sorted)),
        ("categories", dict(Counter(r["category"] for r in records))),
        ("triangles", sum(r["triangles"] for r in records)),
        ("vertices", sum(r["vertices"] for r in records)),
        ("decimatedModels", sum(1 for r in records if r.get("decimated"))),
        ("morphModels", len(morph_models)),
        ("riggedModels", sum(1 for r in records if r.get("joints"))),
        ("canonical65JointModels", len(j65)),
        ("animalModels", len(animals)),
        ("animatedModels", len(anim_models)),
        ("animationClips", clips),
        ("animationChannels", channels),
        ("animationKeyframes", keyframes),
        ("texturedModels", sum(1 for r in records if r.get("textures"))),
        ("embeddedTextures", len(tex_entries)),
        ("uniqueTextures", len(unique_tex)),
        ("embeddedTextureBytes", sum(t[1].get("bytes", 0) for t in tex_entries)),
        ("budget", OrderedDict([
            ("maxTriangles", MAX_TRIANGLES), ("maxTexturePx", MAX_TEXTURE_PX),
            ("maxCpuBytes", MAX_CPU_BYTES), ("allFit", True),
        ])),
        ("largestGlb", {"file": biggest_glb["file"], "bytes": biggest_glb["glbBytes"]}),
        ("maxTriangles", {"file": biggest_tris["file"], "triangles": biggest_tris["triangles"]}),
        ("maxCpuBytesEstimate", {"file": biggest_cpu["file"], "bytes": biggest_cpu["cpuBytesEstimate"]}),
        ("packBreakdown", pack_breakdown),
        ("uniqueTextureList", list(unique_tex.values())),
    ])
    manifest["excluded"] = OrderedDict([
        ("legacyOutfits", OrderedDict([
            ("count", 24),
            ("reason", "outfits_fantasy/Legacy duplicates of the current Exports (old rig/export); "
                       "current glTF (Godot-Unreal) exports are used instead"),
            ("gltf", LEGACY_GLTF),
            ("fbx", LEGACY_FBX),
            ("note", "24 legacy assets = 20 modular parts + 4 full outfits, each shipped as .gltf and .fbx (48 files + 24 .bin)"),
        ])),
        ("rootMotionAnimationLibraries", OrderedDict([
            ("count", len(ROOT_MOTION_LIBS)),
            ("reason", "root-motion (_RM) animation libraries excluded; in-place UAL1_Standard / UAL2_Standard "
                       "libraries are prepared instead"),
            ("libraries", ROOT_MOTION_LIBS),
        ])),
        ("ignoredSourceFormats", [
            "anim_lib_1/Unity/*.fbx, anim_lib_2/Unity/*.fbx (FBX duplicates of the UAL glTF/GLB export)",
            "farm_animals FBX + PNG texture sources (Blender .blend exports used; flat materials carry no textures)",
            "animated_animals Unity/FBX duplicates (glTF exports used)",
            "base_characters normal/ORM/auxiliary texture maps and 2K/4K sources (only baseColor JPEG <= 512 px embedded)",
            "outfits_fantasy 4K source textures and normal/ORM maps (same policy)",
            "README/setup images and non-model source files",
        ]),
    ])
    manifest["models"] = records

    if errors:
        return fail(errors)

    with open(out_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=1)
        f.write("\n")
    size = os.path.getsize(out_path)
    sys.stdout.write(
        "manifest: %s (%d bytes, %d models, %d packs, %d glb bytes, %d clips, %d embedded textures)\n" % (
            out_path, size, len(models), len(packs_sorted), manifest["totals"]["glbBytes"], clips, len(tex_entries)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
