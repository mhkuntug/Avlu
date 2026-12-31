"""Avlu new packs - Blender 4.2 headless static .blend -> .glb exporter.

Run (batch, one Blender process):
  blender -b --factory-startup --python-exit-code 1 --python blender_export_static.py -- \
      --src-dir <extract/ultimate_food/blends/Blends> --dst-dir <work/blender/ultimate_food> \
      --summary-dir <work/blender/ultimate_food>

For every .blend in --src-dir:
  * opens the file, keeps only mesh objects in the active scene,
  * clears animation data, vertex colours and UV layers (flat-colour props),
  * forces material use_nodes off (diffuse_color -> baseColorFactor) and copies the
    Principled BSDF Base Color into diffuse_color first when node materials are present,
  * applies object-level location / rotation / scale on the meshes,
  * exports a static GLB (no skins, no animations, no textures, no UVs, no tangents),
  * writes <summary-dir>/<stem>.json with triangles, bounds, material linear colours.

prepare_packs.py ingests these GLBs (sRGB conversion, grounding, budgets, manifest).
"""
import glob
import json
import os
import struct
import sys
import time

import bpy


def parse_args():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    opts = {}
    i = 0
    while i < len(argv):
        if argv[i].startswith("--") and i + 1 < len(argv):
            opts[argv[i][2:]] = argv[i + 1]
            i += 2
        else:
            raise SystemExit("unexpected argument: %r" % (argv[i],))
    for key in ("src-dir", "dst-dir", "summary-dir"):
        if key not in opts:
            raise SystemExit("usage: blender -b --factory-startup --python blender_export_static.py -- "
                             "--src-dir DIR --dst-dir DIR --summary-dir DIR [--only NAME]")
    return opts


def peek_glb(path):
    data = open(path, "rb").read()
    magic, version, total = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2 or total != len(data):
        raise RuntimeError("bad GLB header for %s" % path)
    json_len, _ = struct.unpack_from("<II", data, 12)
    doc = json.loads(data[20:20 + json_len].decode("utf-8"))
    tris = 0
    verts = 0
    for mesh in doc.get("meshes", []):
        for prim in mesh.get("primitives", []):
            attrs = prim.get("attributes", {})
            if "POSITION" in attrs:
                verts += doc["accessors"][attrs["POSITION"]]["count"]
            if "indices" in prim:
                tris += doc["accessors"][prim["indices"]]["count"] // 3
            else:
                tris += doc["accessors"][attrs["POSITION"]]["count"] // 3
    return {
        "glbBytes": len(data),
        "nodes": len(doc.get("nodes", [])),
        "meshes": len(doc.get("meshes", [])),
        "triangles": tris,
        "vertices": verts,
        "materials": [
            {
                "name": m.get("name"),
                "baseColorFactor": (m.get("pbrMetallicRoughness") or {}).get("baseColorFactor"),
                "roughnessFactor": (m.get("pbrMetallicRoughness") or {}).get("roughnessFactor"),
                "metallicFactor": (m.get("pbrMetallicRoughness") or {}).get("metallicFactor"),
                "alphaMode": m.get("alphaMode"),
            }
            for m in doc.get("materials", [])
        ],
        "hasSkins": bool(doc.get("skins")),
        "hasAnimations": bool(doc.get("animations")),
        "hasImages": bool(doc.get("images")),
        "attrs": sorted({a for mesh in doc.get("meshes", []) for p in mesh.get("primitives", [])
                         for a in p.get("attributes", {})}),
    }


def clean_material(mat):
    """Make the material export as a plain linear baseColorFactor (metallic 0, roughness 0.5).

    Reads color from the first unlinked node among BSDF_PRINCIPLED (Base Color),
    BSDF_DIFFUSE (Color), BSDF_TRANSPARENT (Color), or EMISSION (Color).
    Falls back to mat.diffuse_color when no node color is found.
    """
    base = None
    if mat.use_nodes and mat.node_tree is not None:
        for node in mat.node_tree.nodes:
            if node.type == "BSDF_PRINCIPLED":
                inp = node.inputs.get("Base Color")
                if inp is not None and not inp.is_linked and len(inp.default_value) >= 3:
                    base = [float(inp.default_value[i]) for i in range(3)]
                break
            if node.type == "BSDF_DIFFUSE":
                inp = node.inputs.get("Color")
                if inp is not None and not inp.is_linked and len(inp.default_value) >= 3:
                    base = [float(inp.default_value[i]) for i in range(3)]
                break
            if node.type == "BSDF_TRANSPARENT":
                inp = node.inputs.get("Color")
                if inp is not None and not inp.is_linked and len(inp.default_value) >= 3:
                    base = [float(inp.default_value[i]) for i in range(3)]
                break
            if node.type == "EMISSION":
                inp = node.inputs.get("Color")
                if inp is not None and not inp.is_linked and len(inp.default_value) >= 3:
                    base = [float(inp.default_value[i]) for i in range(3)]
                break
    if base is not None:
        mat.diffuse_color = (base[0], base[1], base[2], 1.0)
    mat.use_nodes = False
    mat.metallic = 0.0
    mat.roughness = 0.5
    mat.alpha_threshold = 0.5


def export_one(src, dst, summary_path):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.wm.open_mainfile(filepath=src)
    if bpy.context.object is not None and bpy.context.object.mode != "OBJECT":
        bpy.ops.object.mode_set(mode="OBJECT")
    scene = bpy.context.scene
    scene.frame_set(1)
    meshes = [o for o in scene.objects if o.type == "MESH"]
    non_mesh = [o for o in scene.objects if o.type != "MESH"]
    if not meshes:
        # Empty scene (e.g. Drawer_4): write a summary marker, skip GLB export.
        info = {
            "id": os.path.splitext(os.path.basename(src))[0],
            "src": src, "dst": dst,
            "triangles": 0, "vertices": 0, "glbBytes": 0,
            "nodes": 0, "meshes": 0, "materials": [],
            "hasSkins": False, "hasAnimations": False, "hasImages": False,
            "attrs": [], "empty": True,
            "nonMeshObjects": [{"name": o.name, "type": o.type} for o in non_mesh],
        }
        os.makedirs(os.path.dirname(summary_path), exist_ok=True)
        with open(summary_path, "w", encoding="utf-8") as fh:
            json.dump(info, fh, indent=1, ensure_ascii=False)
        return info
    for ob in meshes:
        if ob.data is None:
            raise RuntimeError("%s: mesh object %r has no data" % (src, ob.name))
        me = ob.data
        if ob.animation_data is not None:
            ob.animation_data_clear()
        for mod in list(ob.modifiers):
            ob.modifiers.remove(mod)
        while len(me.color_attributes) > 0:
            me.color_attributes.remove(me.color_attributes[len(me.color_attributes) - 1])
        while len(me.uv_layers) > 0:
            me.uv_layers.remove(me.uv_layers[len(me.uv_layers) - 1])
        if me.shape_keys is not None:
            ob.shape_key_clear()
        ob.hide_set(False)
        ob.hide_viewport = False
        ob.hide_render = False
    for mat in bpy.data.materials:
        clean_material(mat)
    for ob in bpy.data.objects:
        if ob.type != "MESH" and ob in scene.objects:
            bpy.data.objects.remove(ob, do_unlink=True)
    # keep only mesh objects selected, apply transforms
    for ob in scene.objects:
        ob.select_set(False)
    for ob in meshes:
        ob.select_set(True)
    bpy.context.view_layer.objects.active = meshes[0]
    bpy.context.view_layer.update()
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    bpy.ops.export_scene.gltf(
        filepath=dst,
        export_format="GLB",
        use_selection=True,
        export_apply=False,
        export_animations=False,
        export_skins=False,
        export_morph=False,
        export_texcoords=False,
        export_normals=True,
        export_tangents=False,
        export_materials="EXPORT",
        export_image_format="NONE",
        export_yup=True,
        export_cameras=False,
        export_lights=False,
        export_extras=False,
        export_vertex_color="NONE",
        export_all_vertex_colors=False,
        export_attributes=False,
    )
    info = peek_glb(dst)
    info["id"] = os.path.splitext(os.path.basename(src))[0]
    info["src"] = src
    info["dst"] = dst
    info["nonMeshObjects"] = [{"name": o.name, "type": o.type} for o in non_mesh]
    info["materialColorsLinear"] = {
        m.name: [round(float(c), 6) for c in m.diffuse_color[:3]] for m in bpy.data.materials
    }
    info["materialRoughness"] = {m.name: round(float(m.roughness), 4) for m in bpy.data.materials}
    info["materialMetallic"] = {m.name: round(float(m.metallic), 4) for m in bpy.data.materials}
    with open(summary_path, "w", encoding="utf-8") as fh:
        json.dump(info, fh, indent=1, ensure_ascii=False)
    return info


def main():
    opts = parse_args()
    src_dir = opts["src-dir"]
    dst_dir = opts["dst-dir"]
    summary_dir = opts["summary-dir"]
    os.makedirs(dst_dir, exist_ok=True)
    os.makedirs(summary_dir, exist_ok=True)
    files = sorted(glob.glob(os.path.join(src_dir, "*.blend")))
    only = opts.get("only")
    if only:
        files = [f for f in files if os.path.splitext(os.path.basename(f))[0] == only]
    if not files:
        raise SystemExit("no .blend files in %s" % src_dir)
    t0 = time.time()
    total_tris = 0
    skipped = 0
    for f in files:
        stem = os.path.splitext(os.path.basename(f))[0]
        dst = os.path.join(dst_dir, stem + ".glb")
        summary = os.path.join(summary_dir, stem + ".json")
        info = export_one(f, dst, summary)
        if info.get("empty"):
            skipped += 1
            print("AVLU_STATIC_SKIPPED_EMPTY %-24s (no mesh objects in source)" % stem)
            continue
        total_tris += info["triangles"]
        print("AVLU_STATIC_EXPORTED %-24s tris=%5d verts=%6d bytes=%7d mats=%d" % (
            stem, info["triangles"], info["vertices"], info["glbBytes"], len(info["materials"])))
    print("AVLU_STATIC_DONE files=%d exported=%d skipped_empty=%d tris=%d time=%.1fs" % (
        len(files), len(files) - skipped, skipped, total_tris, time.time() - t0))


if __name__ == "__main__":
    main()
