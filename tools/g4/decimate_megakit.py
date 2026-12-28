"""Blender (4.2 LTS) headless helper: decimate selected Stylized Nature MegaKit glTF
models so they fit the Avlu TREE / FOLIAGE triangle budgets, then export temp GLBs.

Usage:
  blender -b --factory-startup --python decimate_megakit.py -- jobs.json stats.json

jobs.json: [{"src": "path/Model.gltf", "out": "path/model.glb", "target": 6350, "limit": 6500}, ...]
"""
import bpy
import json
import os
import sys


def triangle_count():
    total = 0
    for o in bpy.context.scene.objects:
        if o.type == "MESH":
            m = o.data
            m.calc_loop_triangles()
            total += len(m.loop_triangles)
    return total


def load(path):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=path)


def strip_normal_maps():
    for mat in bpy.data.materials:
        if mat.use_nodes and mat.node_tree:
            for n in list(mat.node_tree.nodes):
                if n.type == "NORMAL_MAP":
                    mat.node_tree.nodes.remove(n)


def decimate(ratio):
    for o in list(bpy.context.scene.objects):
        if o.type != "MESH":
            continue
        mod = o.modifiers.new("G4Decimate", "DECIMATE")
        mod.decimate_type = "COLLAPSE"
        mod.ratio = ratio
        mod.use_collapse_triangulate = True
        bpy.context.view_layer.objects.active = o
        bpy.ops.object.modifier_apply(modifier=mod.name)


def export_glb(out):
    bpy.ops.export_scene.gltf(
        filepath=out,
        export_format="GLB",
        use_selection=False,
        export_apply=True,
        export_yup=True,
        export_image_format="AUTO",
        export_vertex_color="MATERIAL",
        export_all_vertex_colors=True,
        export_animations=False,
        export_skins=False,
        export_morph=False,
        export_tangents=False,
        export_cameras=False,
        export_lights=False,
        export_extras=False,
    )


argv = sys.argv[sys.argv.index("--") + 1:]
jobs = json.load(open(argv[0], "r", encoding="utf-8"))
stats = []
for job in jobs:
    load(job["src"])
    src_tris = triangle_count()
    ratio = float(job["target"]) / float(src_tris)
    out_tris = 0
    attempt = 0
    while True:
        attempt += 1
        load(job["src"])
        strip_normal_maps()
        decimate(ratio)
        out_tris = triangle_count()
        if out_tris <= job["limit"] or attempt >= 5:
            break
        ratio = ratio * (float(job["limit"]) / float(out_tris)) * 0.985
    os.makedirs(os.path.dirname(job["out"]), exist_ok=True)
    export_glb(job["out"])
    rec = {
        "src": os.path.basename(job["src"]),
        "out": os.path.basename(job["out"]),
        "srcTris": src_tris,
        "outTris": out_tris,
        "ratio": round(ratio, 4),
        "attempts": attempt,
        "limit": job["limit"],
        "bytes": os.path.getsize(job["out"]),
    }
    stats.append(rec)
    print("DECIMATED", json.dumps(rec))

os.makedirs(os.path.dirname(argv[1]) or ".", exist_ok=True)
with open(argv[1], "w", encoding="utf-8") as f:
    json.dump(stats, f, indent=1)
print("WROTE", argv[1])
