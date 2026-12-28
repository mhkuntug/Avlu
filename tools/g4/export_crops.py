"""Avlu G4 - Ultimate_Crops (Quaternius, CC0) FBX -> prepared GLB exporter.

Run inside Blender 4.2 LTS (headless):
  blender -b --factory-startup --python export_crops.py -- --fbx-dir <FBX dir> --prepared-dir <prepared dir> --stats-out <json>

The source pack is flat-coloured low-poly (no textures, no UVs on most models; materials
only). Each FBX is imported, identical duplicate material slots are merged, the GLB is
exported with the original linear PBR base colours, then the GLB JSON is patched:
  * baseColorFactor RGB is sRGB-encoded (Avlu's legacy GLES2 model shader displays the
    factor as-is without linear->sRGB conversion; procedural props use sRGB floats too),
  * alpha forced to 1.0, alphaMode OPAQUE (Blender FBX import left Alpha=0/HASHED),
  * doubleSided kept true, metallicFactor 0, roughness preserved.
"""
import bpy
import json
import os
import struct
import sys

FAMILIES = [
    # (prefix source, out prefix, group, family, suffixes)
    ("Apple", "apple", "fruit_trees", "apple", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Orange", "orange", "fruit_trees", "orange", ["1", "2", "3", "4", "crop", "harvested"]),
    ("PalmTree", "palm_tree", "fruit_trees", "palm_tree", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Watermelon", "watermelon", "fruits", "watermelon", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Beet", "beet", "vegetables", "beet", ["1", "2", "3", "4", "crop"]),
    ("Carrot", "carrot", "vegetables", "carrot", ["1", "2", "3", "4", "crop"]),
    ("Lettuce", "lettuce", "vegetables", "lettuce", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Pumpkin", "pumpkin", "vegetables", "pumpkin", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Tomato", "tomato", "vegetables", "tomato", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Cactus", "cactus", "cacti", "cactus", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Corn", "corn", "grains", "corn", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Rice", "rice", "grains", "rice", ["1", "2", "3", "4", "crop"]),
    ("Wheat", "wheat", "grains", "wheat", ["1", "2", "3", "4", "crop"]),
    ("Bamboo", "bamboo", "stalks", "bamboo", ["1", "2", "3", "4", "crop"]),
    ("BushBerries", "bush_berries", "berries", "bush_berries", ["1", "2", "3", "4", "crop", "harvested"]),
    ("Grass", "grass", "grass", "grass", ["1", "2", "3", "4"]),
    ("Mushroom", "mushroom", "mushrooms", "mushroom", ["1", "2", "3", "4", "crop", "harvested"]),
]


def build_tasks():
    tasks = []
    for prefix, out_prefix, group, family, suffixes in FAMILIES:
        for s in suffixes:
            src = f"{prefix}_{s.capitalize()}" if s.isalpha() else f"{prefix}_{s}"
            out_id = f"{out_prefix}_{s}"
            tasks.append({
                "id": out_id,
                "src": src + ".fbx",
                "out": f"crops/{group}/{out_id}.glb",
                "group": group,
                "family": family,
                "stage": s,
            })
    # Flower_1..4 + Flowers_Crop / Flowers_Harvested (source naming switches singular/plural)
    for s in ["1", "2", "3", "4"]:
        tasks.append({"id": f"flower_{s}", "src": f"Flower_{s}.fbx", "out": f"crops/flowers/flower_{s}.glb",
                      "group": "flowers", "family": "flower", "stage": s})
    tasks.append({"id": "flowers_crop", "src": "Flowers_Crop.fbx", "out": "crops/flowers/flowers_crop.glb",
                  "group": "flowers", "family": "flower", "stage": "crop"})
    tasks.append({"id": "flowers_harvested", "src": "Flowers_Harvested.fbx", "out": "crops/flowers/flowers_harvested.glb",
                  "group": "flowers", "family": "flower", "stage": "harvested"})
    tasks.append({"id": "coconut_half", "src": "Coconut_Half.fbx", "out": "crops/fruits/coconut_half.glb",
                  "group": "fruits", "family": "coconut", "stage": "half"})
    tasks.sort(key=lambda t: t["out"])
    return tasks


def linear_to_srgb(c):
    c = max(0.0, min(1.0, float(c)))
    if c <= 0.0031308:
        return 12.92 * c
    return 1.055 * (c ** (1.0 / 2.4)) - 0.055


def read_glb(path):
    data = open(path, "rb").read()
    magic, version, length = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2:
        raise ValueError("Not GLB: " + path)
    jlen, jtype = struct.unpack_from("<II", data, 12)
    js = json.loads(data[20:20 + jlen].decode("utf-8"))
    off = 20 + jlen
    blen, btype = struct.unpack_from("<II", data, off)
    binc = data[off + 8: off + 8 + blen]
    return js, binc


def write_glb(path, js, binc):
    while len(binc) % 4:
        binc += b"\x00"
    js["buffers"] = [{"byteLength": len(binc)}]
    text = json.dumps(js, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    text += b" " * ((4 - (len(text) % 4)) % 4)
    total = 12 + 8 + len(text) + 8 + len(binc)
    with open(path, "wb") as f:
        f.write(struct.pack("<4sII", b"glTF", 2, total))
        f.write(struct.pack("<II", len(text), 0x4E4F534A))
        f.write(text)
        f.write(struct.pack("<II", len(binc), 0x004E4942))
        f.write(binc)


def mat_key(mat):
    r = g = b = 1.0
    rough = 0.5
    metal = 0.0
    if mat.use_nodes and mat.node_tree:
        for n in mat.node_tree.nodes:
            if n.type == "BSDF_PRINCIPLED":
                c = n.inputs["Base Color"].default_value
                r, g, b = round(float(c[0]), 4), round(float(c[1]), 4), round(float(c[2]), 4)
                rough = round(float(n.inputs["Roughness"].default_value), 3)
                metal = round(float(n.inputs["Metallic"].default_value), 3)
    return (r, g, b, rough, metal)


def dedupe_and_fix_materials():
    """Merges identical duplicate material slots and clears FBX-import alpha artifacts."""
    for obj in bpy.context.scene.objects:
        if obj.type != "MESH":
            continue
        seen = {}
        for slot in obj.material_slots:
            mat = slot.material
            if mat is None:
                continue
            key = mat_key(mat)
            if key in seen:
                slot.material = seen[key]
            else:
                seen[key] = mat
    for mat in bpy.data.materials:
        if mat.use_nodes and mat.node_tree:
            for n in mat.node_tree.nodes:
                if n.type == "BSDF_PRINCIPLED":
                    n.inputs["Alpha"].default_value = 1.0
                    n.inputs["Metallic"].default_value = 0.0
        mat.blend_method = "OPAQUE"
        mat.use_backface_culling = False


def patch_and_measure(path, task):
    js, binc = read_glb(path)
    mats_out = []
    for m in js.get("materials", []):
        pbr = m.setdefault("pbrMetallicRoughness", {})
        bcf = pbr.get("baseColorFactor", [1.0, 1.0, 1.0, 1.0])
        sr = [round(linear_to_srgb(bcf[0]), 4), round(linear_to_srgb(bcf[1]), 4), round(linear_to_srgb(bcf[2]), 4), 1.0]
        pbr["baseColorFactor"] = sr
        pbr["metallicFactor"] = 0.0
        pbr.setdefault("roughnessFactor", 0.69)
        # remove accidental texture refs if any
        for k in ("baseColorTexture", "metallicRoughnessTexture"):
            pbr.pop(k, None)
        for k in ("normalTexture", "occlusionTexture", "emissiveTexture", "emissiveFactor", "alphaCutoff"):
            m.pop(k, None)
        m["alphaMode"] = "OPAQUE"
        m["doubleSided"] = True
        mats_out.append({
            "name": m.get("name", "mat"),
            "baseColorSrgb": sr[:3],
            "baseColorLinear": [round(float(bcf[0]), 4), round(float(bcf[1]), 4), round(float(bcf[2]), 4)],
            "roughness": round(float(pbr["roughnessFactor"]), 4),
            "metallic": 0.0,
            "alphaMode": "OPAQUE",
        })
    # make sure no images/textures/extensions remain
    js.pop("images", None)
    js.pop("textures", None)
    js.pop("samplers", None)
    js.pop("animations", None)
    js.pop("skins", None)
    js["asset"]["generator"] = "Avlu G4 prepared (Quaternius Ultimate Crops, CC0)"
    write_glb(path, js, binc)

    # measure
    tris = 0
    verts = 0
    prim_count = 0
    mn = [1e30, 1e30, 1e30]
    mx = [-1e30, -1e30, -1e30]
    attrs = set()
    for mesh in js["meshes"]:
        for prim in mesh["primitives"]:
            prim_count += 1
            attrs.update(prim["attributes"].keys())
            acc = js["accessors"][prim["attributes"]["POSITION"]]
            verts += acc["count"]
            for k in range(3):
                mn[k] = min(mn[k], acc["min"][k])
                mx[k] = max(mx[k], acc["max"][k])
            if "indices" in prim:
                tris += js["accessors"][prim["indices"]]["count"] // 3
            else:
                tris += acc["count"] // 3
    return {
        "triangles": tris,
        "vertices": verts,
        "primitives": prim_count,
        "attributes": sorted(attrs),
        "materials": mats_out,
        "textures": [],
        "bounds": {
            "min": [round(v, 4) for v in mn],
            "max": [round(v, 4) for v in mx],
            "size": [round(mx[k] - mn[k], 4) for k in range(3)],
        },
        "glbBytes": os.path.getsize(path),
        "hasImages": "images" in js,
        "hasTextures": "textures" in js,
        "hasNormalMap": any("normalTexture" in m for m in js.get("materials", [])),
    }


def main():
    argv = sys.argv[sys.argv.index("--") + 1:]
    fbx_dir = argv[0]
    prepared_dir = argv[1]
    stats_out = argv[2]

    tasks = build_tasks()
    missing = [t["src"] for t in tasks if not os.path.exists(os.path.join(fbx_dir, t["src"]))]
    if missing:
        raise SystemExit("Missing FBX sources: " + ", ".join(missing))

    stats = []
    for t in tasks:
        bpy.ops.wm.read_factory_settings(use_empty=True)
        bpy.ops.import_scene.fbx(filepath=os.path.join(fbx_dir, t["src"]))
        dedupe_and_fix_materials()
        out_path = os.path.join(prepared_dir, t["out"])
        os.makedirs(os.path.dirname(out_path), exist_ok=True)
        bpy.ops.export_scene.gltf(
            filepath=out_path,
            export_format="GLB",
            use_selection=False,
            export_apply=True,
            export_yup=True,
            export_materials="EXPORT",
            export_texcoords=True,
            export_normals=True,
            export_tangents=False,
            export_vertex_color="NONE",
            export_animations=False,
            export_skins=False,
            export_morph=False,
            export_cameras=False,
            export_lights=False,
            export_extras=False,
        )
        m = patch_and_measure(out_path, t)
        rec = {
            "id": t["id"],
            "file": t["out"],
            "pack": "Ultimate_Crops",
            "sourceModel": os.path.splitext(t["src"])[0],
            "sourceFile": "FBX/" + t["src"],
            "category": "PROP",
            "subcategory": t["group"],
            "cropFamily": t["family"],
            "growthStage": t["stage"],
            "triangles": m["triangles"],
            "vertices": m["vertices"],
            "primitives": m["primitives"],
            "attributes": m["attributes"],
            "materials": m["materials"],
            "textures": m["textures"],
            "bounds": m["bounds"],
            "glbBytes": m["glbBytes"],
            "decimated": False,
            "sourceTriangles": m["triangles"],
            "decimateRatio": None,
            "optimizations": [
                "FBX imported in Blender 4.2, duplicate identical material slots merged",
                "flat material colours sRGB-encoded into baseColorFactor for Avlu shader",
                "alphaMode OPAQUE, alpha=1 (FBX HASHED/alpha=0 artifact fixed)",
                "no textures embedded (source has none)",
            ],
        }
        stats.append(rec)
        print(f"EXPORTED {t['out']:<46} tris={m['triangles']:5d} mats={m['primitives']} bytes={m['glbBytes']:6d}")

    with open(stats_out, "w", encoding="utf-8") as f:
        json.dump(stats, f, ensure_ascii=False, indent=1)
    print("MODELS", len(stats), "TOTAL_BYTES", sum(s["glbBytes"] for s in stats))
    print("WROTE", stats_out)


if __name__ == "__main__":
    main()
