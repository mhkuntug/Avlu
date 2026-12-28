#!/usr/bin/env python3
"""Avlu G4 - Stylized Nature MegaKit (Standard) -> prepared GLB builder.

* Reads the original Quaternius glTF files (geometry/normals/UV/vertex colors untouched).
* Strips normal maps and any texture not used as baseColor (engine only samples baseColor).
* Embeds only the baseColor textures referenced by that model, resized/encoded to the
  category budget (TREE/ROCK/PROP 512 px, FOLIAGE 256 px; PNG for alpha cutout, JPEG q85
  for opaque textures).
* Opaque materials -> OPAQUE; cutout foliage -> MASK with authored alphaCutoff (0.2).
* Decimated models (TwistedTree_1..5, DeadTree_2, Flower_4_Group) are read from the
  temp GLBs produced by decimate_megakit.py (Blender), compacted and re-packed here.
* Writes prepared GLBs + a JSON stats fragment used by build_inventory.py.

Requires: Python 3.9+ (stdlib only) and Windows PowerShell (for resize_textures.ps1).
"""
import argparse
import json
import os
import struct
import subprocess
import sys
import urllib.parse

# (out_rel, source_name, category, subcategory)
MODELS = [
    # --- trees (TREE, <=6500 tris, <=512 px) ---
    ("trees/common_tree_1.glb", "CommonTree_1", "TREE", "common"),
    ("trees/common_tree_2.glb", "CommonTree_2", "TREE", "common"),
    ("trees/common_tree_3.glb", "CommonTree_3", "TREE", "common"),
    ("trees/common_tree_4.glb", "CommonTree_4", "TREE", "common"),
    ("trees/common_tree_5.glb", "CommonTree_5", "TREE", "common"),
    ("trees/dead_tree_1.glb", "DeadTree_1", "TREE", "dead"),
    ("trees/dead_tree_2.glb", "DeadTree_2", "TREE", "dead"),
    ("trees/dead_tree_3.glb", "DeadTree_3", "TREE", "dead"),
    ("trees/dead_tree_4.glb", "DeadTree_4", "TREE", "dead"),
    ("trees/dead_tree_5.glb", "DeadTree_5", "TREE", "dead"),
    ("trees/pine_tree_1.glb", "Pine_1", "TREE", "pine"),
    ("trees/pine_tree_2.glb", "Pine_2", "TREE", "pine"),
    ("trees/pine_tree_3.glb", "Pine_3", "TREE", "pine"),
    ("trees/pine_tree_4.glb", "Pine_4", "TREE", "pine"),
    ("trees/pine_tree_5.glb", "Pine_5", "TREE", "pine"),
    ("trees/twisted_tree_1.glb", "TwistedTree_1", "TREE", "twisted"),
    ("trees/twisted_tree_2.glb", "TwistedTree_2", "TREE", "twisted"),
    ("trees/twisted_tree_3.glb", "TwistedTree_3", "TREE", "twisted"),
    ("trees/twisted_tree_4.glb", "TwistedTree_4", "TREE", "twisted"),
    ("trees/twisted_tree_5.glb", "TwistedTree_5", "TREE", "twisted"),
    # --- foliage (FOLIAGE, <=1500 tris, <=256 px) ---
    ("foliage/bushes/bush_common.glb", "Bush_Common", "FOLIAGE", "bushes"),
    ("foliage/bushes/bush_common_flowers.glb", "Bush_Common_Flowers", "FOLIAGE", "bushes"),
    ("foliage/flowers/flower_3_group.glb", "Flower_3_Group", "FOLIAGE", "flowers"),
    ("foliage/flowers/flower_3_single.glb", "Flower_3_Single", "FOLIAGE", "flowers"),
    ("foliage/flowers/flower_4_group.glb", "Flower_4_Group", "FOLIAGE", "flowers"),
    ("foliage/flowers/flower_4_single.glb", "Flower_4_Single", "FOLIAGE", "flowers"),
    ("foliage/flowers/petal_1.glb", "Petal_1", "FOLIAGE", "flowers"),
    ("foliage/flowers/petal_2.glb", "Petal_2", "FOLIAGE", "flowers"),
    ("foliage/flowers/petal_3.glb", "Petal_3", "FOLIAGE", "flowers"),
    ("foliage/flowers/petal_4.glb", "Petal_4", "FOLIAGE", "flowers"),
    ("foliage/flowers/petal_5.glb", "Petal_5", "FOLIAGE", "flowers"),
    ("foliage/ground_cover/clover_1.glb", "Clover_1", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/clover_2.glb", "Clover_2", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/fern_1.glb", "Fern_1", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/grass_common_short.glb", "Grass_Common_Short", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/grass_common_tall.glb", "Grass_Common_Tall", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/grass_wispy_short.glb", "Grass_Wispy_Short", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/grass_wispy_tall.glb", "Grass_Wispy_Tall", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/plant_1.glb", "Plant_1", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/plant_1_big.glb", "Plant_1_Big", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/plant_7.glb", "Plant_7", "FOLIAGE", "ground_cover"),
    ("foliage/ground_cover/plant_7_big.glb", "Plant_7_Big", "FOLIAGE", "ground_cover"),
    # --- rocks (ROCK, <=2000 tris, <=512 px) ---
    ("rocks/boulders/rock_medium_1.glb", "Rock_Medium_1", "ROCK", "boulders"),
    ("rocks/boulders/rock_medium_2.glb", "Rock_Medium_2", "ROCK", "boulders"),
    ("rocks/boulders/rock_medium_3.glb", "Rock_Medium_3", "ROCK", "boulders"),
    ("rocks/pebbles/pebble_round_1.glb", "Pebble_Round_1", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_round_2.glb", "Pebble_Round_2", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_round_3.glb", "Pebble_Round_3", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_round_4.glb", "Pebble_Round_4", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_round_5.glb", "Pebble_Round_5", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_square_1.glb", "Pebble_Square_1", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_square_2.glb", "Pebble_Square_2", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_square_3.glb", "Pebble_Square_3", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_square_4.glb", "Pebble_Square_4", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_square_5.glb", "Pebble_Square_5", "ROCK", "pebbles"),
    ("rocks/pebbles/pebble_square_6.glb", "Pebble_Square_6", "ROCK", "pebbles"),
    # --- props (PROP, <=5000 tris, <=512 px) ---
    ("props/mushrooms/mushroom_common.glb", "Mushroom_Common", "PROP", "mushrooms"),
    ("props/mushrooms/mushroom_laetiporus.glb", "Mushroom_Laetiporus", "PROP", "mushrooms"),
    ("props/rock_paths/rock_path_round_small_1.glb", "RockPath_Round_Small_1", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_round_small_2.glb", "RockPath_Round_Small_2", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_round_small_3.glb", "RockPath_Round_Small_3", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_round_thin.glb", "RockPath_Round_Thin", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_round_wide.glb", "RockPath_Round_Wide", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_square_small_1.glb", "RockPath_Square_Small_1", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_square_small_2.glb", "RockPath_Square_Small_2", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_square_small_3.glb", "RockPath_Square_Small_3", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_square_thin.glb", "RockPath_Square_Thin", "PROP", "rock_paths"),
    ("props/rock_paths/rock_path_square_wide.glb", "RockPath_Square_Wide", "PROP", "rock_paths"),
]

# Mirrors Farm3DGltfManifest.budgetForCategory (kept in sync by build_inventory.py check).
BUDGETS = {
    "FOLIAGE": {"maxTriangles": 1500, "maxTexturePx": 256, "maxCpuBytes": 1024 * 1024},
    "ROCK": {"maxTriangles": 2000, "maxTexturePx": 512, "maxCpuBytes": 2 * 1024 * 1024},
    "TREE": {"maxTriangles": 6500, "maxTexturePx": 512, "maxCpuBytes": 4 * 1024 * 1024},
    "FURNITURE": {"maxTriangles": 5000, "maxTexturePx": 512, "maxCpuBytes": 3 * 1024 * 1024},
    "PROP": {"maxTriangles": 5000, "maxTexturePx": 512, "maxCpuBytes": 3 * 1024 * 1024},
    "CHARACTER": {"maxTriangles": 12000, "maxTexturePx": 512, "maxCpuBytes": 6 * 1024 * 1024},
    "ANIMAL": {"maxTriangles": 12000, "maxTexturePx": 512, "maxCpuBytes": 6 * 1024 * 1024},
}

# Texture classification derived from source alpha histograms (see TECHNICAL_NOTES.md).
OPAQUE_TEXTURES = {
    "Bark_DeadTree", "Bark_NormalTree", "Bark_TwistedTree",
    "Grass", "Mushrooms", "PathRocks_Diffuse", "Rocks_Diffuse",
}
CUTOUT_TEXTURES = {
    "Leaf_Pine_C", "Leaves", "Leaves_NormalTree_C", "Leaves_TwistedTree_C", "Flowers",
}
AUTHORED_CUTOFF = 0.2  # matches the source glTF alphaCutoff for Quaternius foliage materials


def read_glb(path):
    data = open(path, "rb").read()
    magic, version, length = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2:
        raise ValueError("Not a GLB 2.0 file: " + path)
    off = 12
    jlen, jtype = struct.unpack_from("<II", data, off)
    if jtype != 0x4E4F534A:
        raise ValueError("Missing JSON chunk: " + path)
    js = json.loads(data[off + 8: off + 8 + jlen].decode("utf-8"))
    off += 8 + jlen
    blen, btype = struct.unpack_from("<II", data, off)
    if btype != 0x004E4942:
        raise ValueError("Missing BIN chunk: " + path)
    binc = data[off + 8: off + 8 + blen]
    return js, binc


def write_glb(path, js, binc):
    while len(binc) % 4:
        binc += b"\x00"
    js["buffers"] = [{"byteLength": len(binc)}]
    text = json.dumps(js, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    pad = (4 - (len(text) % 4)) % 4
    text += b" " * pad
    total = 12 + 8 + len(text) + 8 + len(binc)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(struct.pack("<4sII", b"glTF", 2, total))
        f.write(struct.pack("<II", len(text), 0x4E4F534A))
        f.write(text)
        f.write(struct.pack("<II", len(binc), 0x004E4942))
        f.write(binc)


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(32)
    if head[:8] == b"\x89PNG\r\n\x1a\n":
        w, h = struct.unpack_from(">II", head, 16)
        return w, h
    # JPEG (not expected for sources)
    data = open(path, "rb").read()
    i = 2
    while i < len(data):
        if data[i] != 0xFF:
            i += 1
            continue
        marker = data[i + 1]
        if marker in (0xC0, 0xC1, 0xC2):
            h, w = struct.unpack_from(">HH", data, i + 5)
            return w, h
        i += 2 + struct.unpack_from(">H", data, i + 2)[0]
    raise ValueError("Unknown image: " + path)


def derive_texture_spec(model, input_kind, gltf_dir, dec_dir):
    """Returns (json, bin, kind-specific info): list of (material_name, tex_name, alpha_mode, cutoff)
    plus a function that produces geometry bufferViews/accessors."""
    if input_kind == "gltf":
        src_path = os.path.join(gltf_dir, model["src"] + ".gltf")
        js = json.load(open(src_path, "r", encoding="utf-8"))
        binc = open(os.path.join(gltf_dir, js["buffers"][0]["uri"]), "rb").read()
        textures = js.get("textures", [])
        images = js.get("images", [])
        mats = []
        for m in js.get("materials", []):
            pbr = m.get("pbrMetallicRoughness", {})
            bt = pbr.get("baseColorTexture")
            tex_name = None
            if bt is not None:
                img = images[textures[bt["index"]]["source"]]
                tex_name = os.path.splitext(os.path.basename(urllib.parse.unquote(img["uri"])))[0]
            mats.append((m["name"], tex_name, m.get("alphaMode", "OPAQUE"), m.get("alphaCutoff", 0.5)))
        return js, binc, mats

    src_path = os.path.join(dec_dir, model["src"] + ".glb")
    js, binc = read_glb(src_path)
    # compact geometry bufferViews: keep only views referenced by accessors (+ morph targets)
    accessors = js["accessors"]
    used = []
    for acc in accessors:
        if "bufferView" in acc and acc["bufferView"] not in used:
            used.append(acc["bufferView"])
    used.sort()
    remap = {old: i for i, old in enumerate(used)}
    new_views = []
    new_bin = bytearray()
    for old in used:
        bv = js["bufferViews"][old]
        start = bv.get("byteOffset", 0)
        chunk = binc[start:start + bv["byteLength"]]
        while len(new_bin) % 4:
            new_bin.append(0)
        nbv = dict(bv)
        nbv["buffer"] = 0
        nbv["byteOffset"] = len(new_bin)
        nbv["byteLength"] = len(chunk)
        new_views.append(nbv)
        new_bin.extend(chunk)
    for acc in accessors:
        if "bufferView" in acc:
            acc["bufferView"] = remap[acc["bufferView"]]
    js["bufferViews"] = new_views
    textures = js.get("textures", [])
    images = js.get("images", [])
    mats = []
    for m in js.get("materials", []):
        pbr = m.get("pbrMetallicRoughness", {})
        bt = pbr.get("baseColorTexture")
        tex_name = None
        if bt is not None:
            img = images[textures[bt["index"]]["source"]]
            tex_name = img.get("name")
            if not tex_name:
                raise ValueError("Decimated image has no name: " + src_path)
        mats.append((m["name"], tex_name, m.get("alphaMode", "OPAQUE"), m.get("alphaCutoff", 0.5)))
    return js, bytes(new_bin), mats


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--gltf-dir", required=True)
    ap.add_argument("--decimated-dir", required=True)
    ap.add_argument("--decimate-stats", required=True)
    ap.add_argument("--textures-dir", required=True)
    ap.add_argument("--prepared-dir", required=True)
    ap.add_argument("--stats-out", required=True)
    ap.add_argument("--resize-script", required=True)
    ap.add_argument("--jobs-out", required=True)
    ap.add_argument("--skip-resize", action="store_true")
    args = ap.parse_args()

    dec_stats = {}
    if os.path.exists(args.decimate_stats):
        for rec in json.load(open(args.decimate_stats, "r", encoding="utf-8")):
            dec_stats[os.path.splitext(rec["src"])[0]] = rec

    # ---- Pass 1: inspect each model source, decide texture jobs ----
    plan = []
    tex_jobs = {}
    for out_rel, src, category, sub in MODELS:
        model = {"out_rel": out_rel, "src": src, "category": category, "subcategory": sub}
        kind = "glb" if src in dec_stats else "gltf"
        js, binc, mats = derive_texture_spec(model, kind, args.gltf_dir, args.decimated_dir)
        max_px = BUDGETS[category]["maxTexturePx"]
        tex_entries = []
        seen = set()
        for (mname, tname, alpha_mode, cutoff) in mats:
            if tname is None:
                continue
            is_cutout = tname in CUTOUT_TEXTURES
            if tname in OPAQUE_TEXTURES:
                is_cutout = False
            elif tname not in CUTOUT_TEXTURES:
                raise ValueError("Unclassified texture: " + tname)
            fmt = "png" if is_cutout else "jpg"
            key = (tname, max_px, fmt)
            out_tex = os.path.join(args.textures_dir, f"{tname}_{max_px}.{fmt}")
            if key not in tex_jobs:
                tex_jobs[key] = {
                    "src": os.path.join(args.gltf_dir, tname + ".png"),
                    "out": out_tex,
                    "maxPx": max_px,
                    "format": fmt,
                    "quality": 85,
                }
            tex_entries.append({
                "material": mname, "name": tname, "cutout": is_cutout, "fmt": fmt,
                "path": out_tex, "key": f"{tname}_{max_px}.{fmt}",
            })
        plan.append({"model": model, "kind": kind, "js": js, "bin": binc, "mats": mats, "textures": tex_entries})

    # ---- Texture resize/encode (single PowerShell batch) ----
    os.makedirs(args.textures_dir, exist_ok=True)
    jobs = list(tex_jobs.values())
    # stable order: size desc then name
    jobs.sort(key=lambda j: (-j["maxPx"], os.path.basename(j["out"])))
    with open(args.jobs_out, "w", encoding="utf-8") as f:
        json.dump(jobs, f, indent=1)
    if not args.skip_resize:
        cmd = ["powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", args.resize_script, "-JobsFile", args.jobs_out]
        res = subprocess.run(cmd, capture_output=True, text=True)
        if res.returncode != 0:
            sys.stderr.write(res.stdout + "\n" + res.stderr + "\n")
            raise SystemExit("Texture resize failed")
        for line in res.stdout.splitlines():
            if line.startswith("RESIZED"):
                print(line)
    for j in jobs:
        if not os.path.exists(j["out"]):
            raise SystemExit("Missing resized texture: " + j["out"])

    # ---- Pass 2: pack GLBs ----
    stats = []
    for p in plan:
        model = p["model"]
        js = p["js"]
        src_name = model["src"]
        category = model["category"]
        budget = BUDGETS[category]
        out_path = os.path.join(args.prepared_dir, model["out_rel"])
        tex_by_name = {}
        for te in p["textures"]:
            tex_by_name.setdefault(te["material"], te)

        new_views = []
        for bv in js["bufferViews"]:
            nbv = {"buffer": 0, "byteOffset": bv.get("byteOffset", 0), "byteLength": bv["byteLength"]}
            if "byteStride" in bv:
                nbv["byteStride"] = bv["byteStride"]
            if "target" in bv:
                nbv["target"] = bv["target"]
            new_views.append(nbv)
        binc = bytearray(p["bin"])
        while len(binc) % 4:
            binc.append(0)

        # Build new materials/textures/images/samplers
        new_materials = []
        new_textures = []
        new_images = []
        tex_info = []
        mat_info = []
        image_tex_index = {}
        for (mname, tname, alpha_mode, cutoff) in p["mats"]:
            mat = {"name": mname}
            pbr = {"metallicFactor": 0}
            if tname is not None:
                te = tex_by_name[mname]
                # one texture/image per (material texture key)
                if te["key"] in image_tex_index:
                    tex_idx = image_tex_index[te["key"]]
                else:
                    encoded = open(te["path"], "rb").read()
                    nw, nh = png_size(te["path"])
                    off = len(binc)
                    binc.extend(encoded)
                    while len(binc) % 4:
                        binc.append(0)
                    view_idx = len(new_views)
                    new_views.append({"buffer": 0, "byteOffset": off, "byteLength": len(encoded)})
                    img_idx = len(new_images)
                    new_images.append({
                        "name": te["name"],
                        "mimeType": "image/png" if te["fmt"] == "png" else "image/jpeg",
                        "bufferView": view_idx,
                    })
                    tex_idx = len(new_textures)
                    new_textures.append({"sampler": 0, "source": img_idx})
                    image_tex_index[te["key"]] = tex_idx
                    tex_info.append({
                        "name": te["name"], "format": te["fmt"], "width": nw, "height": nh,
                        "bytes": len(encoded), "alpha": bool(te["cutout"]),
                    })
                pbr["baseColorTexture"] = {"index": tex_idx}
                mat["pbrMetallicRoughness"] = pbr
                if te["cutout"]:
                    mat["alphaMode"] = "MASK"
                    mat["alphaCutoff"] = AUTHORED_CUTOFF
                    mat["doubleSided"] = True
                else:
                    mat["alphaMode"] = "OPAQUE"
                    mat["doubleSided"] = True
            else:
                mat["pbrMetallicRoughness"] = pbr
                mat["alphaMode"] = "OPAQUE"
            new_materials.append(mat)
            mat_info.append({
                "name": mname, "alphaMode": mat.get("alphaMode", "OPAQUE"),
                "texture": tex_by_name[mname]["name"] if mname in tex_by_name else None,
            })

        # Meshes / nodes / scenes (keep geometry accessors untouched; drop names bloat)
        new_meshes = []
        total_tris = 0
        total_verts = 0
        prim_count = 0
        for mesh in js["meshes"]:
            prims = []
            for prim in mesh["primitives"]:
                if prim.get("mode", 4) != 4:
                    raise ValueError("Non-triangle primitive in " + src_name)
                np_ = {"attributes": prim["attributes"], "material": prim["material"]}
                if "indices" in prim:
                    np_["indices"] = prim["indices"]
                    total_tris += js["accessors"][prim["indices"]]["count"] // 3
                else:
                    total_tris += js["accessors"][prim["attributes"]["POSITION"]]["count"] // 3
                total_verts += js["accessors"][prim["attributes"]["POSITION"]]["count"]
                prims.append(np_)
                prim_count += 1
            new_meshes.append({"name": src_name, "primitives": prims})

        # Bounds from POSITION accessors (glTF Y-up)
        mn = [1e30, 1e30, 1e30]
        mx = [-1e30, -1e30, -1e30]
        for mesh in new_meshes:
            for prim in mesh["primitives"]:
                acc = js["accessors"][prim["attributes"]["POSITION"]]
                for k in range(3):
                    mn[k] = min(mn[k], acc["min"][k])
                    mx[k] = max(mx[k], acc["max"][k])

        out_js = {
            "asset": {"version": "2.0", "generator": "Avlu G4 prepared (Quaternius Stylized Nature MegaKit, CC0)"},
            "scene": 0,
            "scenes": [{"name": "Scene", "nodes": [0]}],
            "nodes": [{"name": src_name, "mesh": 0}],
            "materials": new_materials,
            "meshes": new_meshes,
            "textures": new_textures,
            "images": new_images,
            "samplers": [{"magFilter": 9729, "minFilter": 9987}],
            "accessors": js["accessors"],
            "bufferViews": new_views,
            "buffers": [{"byteLength": len(binc)}],
        }
        write_glb(out_path, out_js, bytes(binc))

        tex_cpu = sum(t["width"] * t["height"] * 4 for t in tex_info)
        geo_cpu = total_tris * 3 * 72  # PreparedGltfPrimitive: 15 floats pos/normal/color + 3 pick floats
        cpu_bytes = tex_cpu + geo_cpu
        fits = (total_tris <= budget["maxTriangles"]
                and all(max(t["width"], t["height"]) <= budget["maxTexturePx"] for t in tex_info)
                and cpu_bytes <= budget["maxCpuBytes"])
        dec = dec_stats.get(src_name)
        ops = []
        if dec:
            ops.append(f"decimated {dec['srcTris']}->{dec['outTris']} tris (ratio {dec['ratio']})")
        ops.append("normal maps removed")
        for t in tex_info:
            ops.append(f"{t['name']} {t['width']}x{t['height']} {t['format'].upper()}")
        if any(t["alpha"] for t in tex_info):
            ops.append(f"cutout MASK alphaCutoff={AUTHORED_CUTOFF}")

        stats.append({
            "id": os.path.splitext(os.path.basename(model["out_rel"]))[0],
            "file": model["out_rel"],
            "pack": "Stylized_Nature_MegaKit",
            "sourceModel": src_name,
            "sourceFile": ("glTF/" + src_name + ".gltf"),
            "category": category,
            "subcategory": model["subcategory"],
            "triangles": total_tris,
            "vertices": total_verts,
            "primitives": prim_count,
            "materials": mat_info,
            "textures": tex_info,
            "bounds": {
                "min": [round(v, 4) for v in mn],
                "max": [round(v, 4) for v in mx],
                "size": [round(mx[k] - mn[k], 4) for k in range(3)],
            },
            "glbBytes": os.path.getsize(out_path),
            "decimated": bool(dec),
            "sourceTriangles": dec["srcTris"] if dec else total_tris,
            "decimateRatio": dec["ratio"] if dec else None,
            "optimizations": ops,
            "cpuBytesEstimate": cpu_bytes,
            "budget": {**budget, "category": category, "fits": fits},
        })
        print(f"PACKED {model['out_rel']:<52} tris={total_tris:5d} bytes={os.path.getsize(out_path):7d} fits={fits} tex={[t['name']+':'+t['format']+':'+str(t['width']) for t in tex_info]}")

    os.makedirs(os.path.dirname(args.stats_out), exist_ok=True)
    with open(args.stats_out, "w", encoding="utf-8") as f:
        json.dump(stats, f, ensure_ascii=False, indent=1)
    print("MODELS", len(stats), "TOTAL_BYTES", sum(s["glbBytes"] for s in stats), "ALL_FIT", all(s["budget"]["fits"] for s in stats))


if __name__ == "__main__":
    main()
