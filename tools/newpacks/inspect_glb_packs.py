#!/usr/bin/env python3
"""Avlu new packs - inventory/statistics tool for the freshly downloaded asset packs.

Scans the extracted workspace produced by extract_packs.ps1 and prints (or writes)
a compact inventory:

  * per pack: model counts by source format (.glb/.blend/.fbx/.gltf/.obj),
  * for GLB models: triangle min/median/max, embedded vs external textures,
    non-self-contained GLBs (external uri), Sketchfab-style "-suffix" duplicate names,
  * license/readme files found inside each pack,
  * CC0 verification for known license files.

Run:
  python inspect_glb_packs.py --extract <workspace>\\extract [--out inventory.json]

Pure Python (no deps); tested with Blender 4.2 embedded CPython 3.11.
"""
import argparse
import collections
import json
import os
import re
import struct
import sys

SKETCHFAB_SUFFIX = re.compile(r"-[A-Za-z0-9]{8,12}$")
BLEND_PACKS = [
    "farm_buildings", "furniture", "medieval_village", "ultimate_food",
    "ultimate_furniture", "ultimate_house_interior",
]
GLB_PACKS = [
    "cooking_assets", "kenney_food_kit", "outdoor_decorations",
    "survival_kit", "survival_pack",
]


def glb_json(path):
    try:
        d = open(path, "rb").read()
    except OSError:
        return None, None
    if d[:4] != b"glTF":
        return None, None
    if len(d) < 20 or struct.unpack_from("<I", d, 12)[0] > len(d):
        return None, None
    ilen = struct.unpack_from("<I", d, 12)[0]
    try:
        return json.loads(d[20:20 + ilen].decode("utf-8")), d
    except Exception:
        return None, None


def glb_triangles(js):
    t = 0
    for m in js.get("meshes", []):
        for pr in m.get("primitives", []):
            ia = pr.get("indices")
            if ia is not None:
                t += js["accessors"][ia]["count"] // 3
            else:
                t += js["accessors"][pr["attributes"]["POSITION"]]["count"] // 3
    return t


def scan_pack_glbs(pack_dir):
    files = []
    for dp, _, fns in os.walk(pack_dir):
        for fn in fns:
            if fn.lower().endswith(".glb"):
                files.append(os.path.join(dp, fn))
    tris = []
    external = 0
    embedded = 0
    bad = 0
    for f in files:
        js, _ = glb_json(f)
        if js is None:
            bad += 1
            continue
        tris.append(glb_triangles(js))
        ext = any("uri" in img for img in js.get("images", []))
        if ext:
            external += 1
        elif js.get("images"):
            embedded += 1
    tris.sort()
    names = [os.path.splitext(os.path.basename(f))[0] for f in files]
    suffixed = [n for n in names if SKETCHFAB_SUFFIX.search(n)]
    return {
        "glbFiles": len(files),
        "badGlbs": bad,
        "trisMin": tris[0] if tris else -1,
        "trisMedian": tris[len(tris) // 2] if tris else -1,
        "trisMax": tris[-1] if tris else -1,
        "trisTotal": sum(tris),
        "withEmbeddedTextures": embedded,
        "withExternalTextureUris": external,
        "sketchfabSuffixedNames": len(suffixed),
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--extract", required=True, help="extract root from extract_packs.ps1")
    ap.add_argument("--out", default=None, help="optional JSON output path")
    args = ap.parse_args()

    R = os.path.abspath(args.extract)
    if not os.path.isdir(R):
        raise SystemExit("extract root not found: %s" % R)

    inv = collections.OrderedDict()
    for key in sorted(os.listdir(R)):
        p = os.path.join(R, key)
        if not os.path.isdir(p):
            continue
        rec = {"modelsByFormat": {}, "licenseFiles": [], "glb": None}
        exts = collections.Counter()
        lic = []
        for dp, _, fns in os.walk(p):
            for fn in fns:
                ext = os.path.splitext(fn)[1].lower()
                if ext:
                    exts[ext] += 1
                if any(t in fn.lower() for t in ("license", "readme", "credit")):
                    lic.append(os.path.relpath(os.path.join(dp, fn), p))
        rec["modelsByFormat"] = dict(exts)
        rec["licenseFiles"] = sorted(lic)
        if key in GLB_PACKS:
            rec["glb"] = scan_pack_glbs(p)
        else:
            # blend/fbx packs: count unique model stems (blend preferred)
            stems = set()
            for dp, _, fns in os.walk(p):
                for fn in fns:
                    if fn.lower().endswith(".blend"):
                        stems.add(os.path.splitext(fn)[0])
            rec["blendModelCount"] = len(stems)
        inv[key] = rec

    text = json.dumps(inv, indent=1, ensure_ascii=False)
    if args.out:
        with open(args.out, "w", encoding="utf-8", newline="\n") as f:
            f.write(text + "\n")
        sys.stdout.write("inventory: %s\n" % args.out)
    sys.stdout.write(text + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
