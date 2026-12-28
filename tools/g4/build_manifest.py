#!/usr/bin/env python3
"""Avlu G4 Part 2 - merged prepared-model manifest builder.

Inputs:
  --crops     work/crops_stats.json     (102 records, Ultimate_Crops)
  --megakit   work/megakit_stats.json   (68 records, Stylized_Nature_MegaKit)
  --prepared  out/prepared root         (170 GLBs)
  --out       manifest.json path

Cross-checks, in both directions, stats records <-> actual GLB files, then writes a
single sorted manifest and prints one "SUMMARY <json>" line for the orchestrator.
"""
import argparse
import json
import os
import sys


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--crops", required=True)
    ap.add_argument("--megakit", required=True)
    ap.add_argument("--prepared", required=True)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()

    crops = json.load(open(args.crops, "r", encoding="utf-8"))
    mega = json.load(open(args.megakit, "r", encoding="utf-8"))
    for name, recs in (("crops", crops), ("megakit", mega)):
        if not isinstance(recs, list) or not recs:
            raise SystemExit("bad stats payload: " + name)
        ids = [r.get("id") for r in recs]
        if None in ids or len(set(ids)) != len(ids):
            raise SystemExit("duplicate or missing ids in " + name)

    models = sorted(crops + mega, key=lambda r: r["file"])
    stat_files = {r["file"].replace("\\", "/") for r in models}

    disk_files = {}
    for dirpath, dirnames, filenames in os.walk(args.prepared):
        dirnames.sort()
        for fn in sorted(filenames):
            if fn.lower().endswith(".glb"):
                rel = os.path.relpath(os.path.join(dirpath, fn), args.prepared).replace("\\", "/")
                disk_files[rel] = os.path.getsize(os.path.join(dirpath, fn))

    orphan_glbs = sorted(set(disk_files) - stat_files)
    missing_glbs = sorted(stat_files - set(disk_files))
    if orphan_glbs or missing_glbs:
        for f in missing_glbs:
            print("MISSING_GLB", f)
        for f in orphan_glbs:
            print("ORPHAN_GLB", f)
        raise SystemExit("stats <-> prepared tree mismatch")

    for r in models:
        path = os.path.join(args.prepared, r["file"])
        r["glbBytesVerified"] = os.path.getsize(path)
        # normalize_prepared.py may append COLOR_0 / collapse nodes after stats were
        # written; triangle counts and bounds are unaffected, file bytes can grow.
        if r.get("glbBytes") and r["glbBytes"] != r["glbBytesVerified"]:
            r["glbBytesStale"] = r["glbBytes"]
            r["glbBytes"] = r["glbBytesVerified"]

    manifest = {
        "generatedFor": "Avlu G4 Part 2 (Stylized Nature MegaKit + Ultimate Crops, CC0)",
        "preparedRoot": "model_sources/prepared_g4/",
        "packs": {
            "Ultimate_Crops": len(crops),
            "Stylized_Nature_MegaKit": len(mega),
        },
        "totals": {
            "models": len(models),
            "glbBytes": sum(disk_files.values()),
        },
        "models": models,
    }
    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    with open(args.out, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=1)

    summary = {
        "models": len(models),
        "bytes": sum(disk_files.values()),
        "crops": len(crops),
        "megakit": len(mega),
    }
    print("SUMMARY", json.dumps(summary))
    print("WROTE", args.out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
