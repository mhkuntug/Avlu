#!/usr/bin/env python3
"""Avlu G4 Part 2 - single-model FBX repair (Blender 4.2 headless).

Re-exports one crop FBX whose prepared GLB carried a non-identity node transform
(bush_berries_1), baking object transforms into the mesh so the prepared GLB has a
single identity node. Reuses export_crops.py helpers for material cleanup, GLB JSON
patching (sRGB flat colours, OPAQUE) and measurement, then updates the matching
record in crops_stats.json.

Usage (inside Blender):
  blender -b --factory-startup --python repair_fbx_transform.py --
          <fbx_path> <out_glb> <stats_json> <model_id> <helpers_dir>
"""
import bpy
import importlib.util
import json
import os
import sys

argv = sys.argv[sys.argv.index("--") + 1:]
fbx_path, out_glb, stats_path, model_id, helpers_dir = argv

spec = importlib.util.spec_from_file_location(
    "export_crops", os.path.join(helpers_dir, "export_crops.py"))
export_crops = importlib.util.module_from_spec(spec)
spec.loader.exec_module(export_crops)

bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.fbx(filepath=fbx_path)
export_crops.dedupe_and_fix_materials()

mesh_objects = [o for o in bpy.context.scene.objects if o.type == "MESH"]
if not mesh_objects:
    raise SystemExit("no mesh objects imported: " + fbx_path)

bpy.ops.object.select_all(action="DESELECT")
for obj in mesh_objects:
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    if obj.parent is not None:
        bpy.ops.object.parent_clear(type="CLEAR_KEEP_TRANSFORM")
for obj in mesh_objects:
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
for obj in bpy.context.scene.objects:
    if obj.type != "MESH":
        obj.select_set(False)

os.makedirs(os.path.dirname(out_glb), exist_ok=True)
bpy.ops.export_scene.gltf(
    filepath=out_glb,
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

measured = export_crops.patch_and_measure(out_glb, {"id": model_id})

stats = json.load(open(stats_path, "r", encoding="utf-8"))
rec = None
for r in stats:
    if r.get("id") == model_id:
        rec = r
        break
if rec is None:
    raise SystemExit("stats record not found: " + model_id)
rec["triangles"] = measured["triangles"]
rec["vertices"] = measured["vertices"]
rec["primitives"] = measured["primitives"]
rec["attributes"] = measured["attributes"]
rec["materials"] = measured["materials"]
rec["bounds"] = measured["bounds"]
rec["glbBytes"] = measured["glbBytes"]
rec.setdefault("optimizations", []).append(
    "re-exported with object transforms baked (single identity node)")
with open(stats_path, "w", encoding="utf-8") as f:
    json.dump(stats, f, ensure_ascii=False, indent=1)

print("REPAIRED", model_id, "tris", measured["triangles"], "bytes", measured["glbBytes"])
