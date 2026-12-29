"""Avlu G5-G7 - Blender 4.2 headless decimator for rigged characters, outfits and mannequins.

Run:
  blender -b --factory-startup --python blender_decimate.py -- --job job.json

job.json:
  {
    "id": "superhero_female_full_body",
    "src": "...Superhero_Female_FullBody.gltf",   # .gltf (external bin/images) or .glb
    "dst": ".../work/blender/superhero_female_full_body.glb",
    "plan": [{"object": "Superhero_Female", "ratio": 0.7222}],   # object name -> collapse ratio
    "all": 0.5063,                                   # optional: uniform ratio for every mesh object
    "morph": true,                                   # preserve/transfer shape keys ("Size") on decimated meshes
    "summary": ".../work/blender/superhero_female_full_body.json"
  }

Exports geometry + armature/skin (+ shape keys) only: materials are reduced to plain
Principled BSDF stubs with the original material names (the pure-Python packer in
prepare_g5_g7.py re-attaches resized baseColor textures and sRGB flat colours), all
vertex-colour layers and extra UV sets are dropped, and no animations are exported.

Shape keys survive Decimate (which cannot run on a mesh that owns shape keys) by:
  1. storing the basis + delta of every key,
  2. clearing the keys and applying DECIMATE (COLLAPSE, triangulate),
  3. re-creating each key on the decimated mesh and transferring its delta from the
     nearest surface point of the original mesh (BVH + barycentric interpolation).
"""
import json
import math
import os
import sys

import bmesh
import bpy
import numpy as np
from mathutils import Vector
from mathutils.bvhtree import BVHTree


def parse_args():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    if len(argv) != 2 or argv[0] != "--job":
        raise SystemExit("usage: blender ... --python blender_decimate.py -- --job job.json")
    return json.load(open(argv[1], "r", encoding="utf-8-sig"))


def select_only(obj):
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj


def strip_material_textures():
    """Keep one plain material slot per source material so names survive export."""
    for m in bpy.data.materials:
        try:
            m.use_nodes = True
            nt = m.node_tree
            nt.nodes.clear()
            out = nt.nodes.new("ShaderNodeOutputMaterial")
            bsdf = nt.nodes.new("ShaderNodeBsdfPrincipled")
            bsdf.inputs["Base Color"].default_value = (1.0, 1.0, 1.0, 1.0)
            bsdf.inputs["Roughness"].default_value = 0.5
            bsdf.inputs["Metallic"].default_value = 0.0
            nt.links.new(bsdf.outputs["BSDF"], out.inputs["Surface"])
            m.blend_method = "OPAQUE"
        except Exception as exc:  # pragma: no cover - defensive
            print("AVLU_WARN material strip failed", m.name, exc)


def clean_mesh_layers(obj):
    """Drop every vertex-colour layer and keep exactly one UV set (TEXCOORD_0).

    Blender 4.2 invalidates the remaining collection entries when a colour attribute is
    removed through a cached reference (a following remove() silently deletes the UV
    layer), so attributes are always removed by fresh name lookup.
    """
    me = obj.data
    for name in [ca.name for ca in me.color_attributes]:
        ca = me.color_attributes.get(name)
        if ca is not None:
            me.color_attributes.remove(ca)
    for name in [a.name for a in me.attributes if a.name.startswith("COLOR_") or a.name.startswith("TEXCOORD_")]:
        attr = me.attributes.get(name)
        if attr is not None:
            try:
                me.attributes.remove(attr)
            except Exception:
                pass


def prune_extra_uvs(obj):
    me = obj.data
    while len(me.uv_layers) > 1:
        me.uv_layers.remove(me.uv_layers[len(me.uv_layers) - 1])


def clear_custom_normals(obj):
    select_only(obj)
    try:
        bpy.ops.mesh.customdata_custom_splitnormals_clear()
    except Exception:
        pass
    for poly in obj.data.polygons:
        poly.use_smooth = True


def decimate_object(obj, ratio, preserve_morph):
    me = obj.data
    me.calc_loop_triangles()
    tris_before = len(me.loop_triangles)
    verts_before = len(me.vertices)
    key_names = []
    shape_names_after = []

    basis = None
    deltas = []
    if me.shape_keys and preserve_morph:
        n = len(me.vertices)
        blocks = list(me.shape_keys.key_blocks)
        coords = []
        for kb in blocks:
            arr = np.empty(n * 3, dtype=np.float32)
            kb.data.foreach_get("co", arr)
            coords.append(arr.reshape(n, 3))
        basis = coords[0].copy()
        key_names = [kb.name for kb in blocks]
        for kb, co in zip(blocks[1:], coords[1:]):
            deltas.append((kb.name, co - basis))
        obj.shape_key_clear()
        me.vertices.foreach_set("co", basis.ravel())
        me.update()
        me.calc_loop_triangles()
    elif me.shape_keys:
        obj.shape_key_clear()

    bvh = None
    orig_verts = None
    orig_tris = None
    if basis is not None and deltas:
        orig_verts = [tuple(float(c) for c in v) for v in basis.tolist()]
        orig_tris = [tuple(t.vertices) for t in me.loop_triangles]
        bvh = BVHTree.FromPolygons(orig_verts, orig_tris)

    select_only(obj)
    for mod in list(obj.modifiers):
        if mod.type == "DECIMATE":
            obj.modifiers.remove(mod)
    mod = obj.modifiers.new(name="AvluDecimate", type="DECIMATE")
    mod.decimate_type = "COLLAPSE"
    mod.ratio = float(ratio)
    mod.use_collapse_triangulate = True
    mod.use_symmetry = False
    # Put decimate before the Armature modifier so it acts on the rest mesh.
    try:
        bpy.ops.object.modifier_move_to_index(modifier=mod.name, index=0)
    except Exception:
        pass
    bpy.ops.object.modifier_apply(modifier=mod.name)
    me = obj.data
    me.calc_loop_triangles()

    if basis is not None and deltas and bvh is not None:
        nn = len(me.vertices)
        new_co = np.empty(nn * 3, dtype=np.float32)
        me.vertices.foreach_get("co", new_co)
        new_co = new_co.reshape(nn, 3)

        def bary(p, a, b, c):
            v0 = b - a
            v1 = c - a
            v2 = p - a
            d00 = float(np.dot(v0, v0))
            d01 = float(np.dot(v0, v1))
            d11 = float(np.dot(v1, v1))
            d20 = float(np.dot(v2, v0))
            d21 = float(np.dot(v2, v1))
            den = d00 * d11 - d01 * d01
            if abs(den) < 1e-20:
                return (1.0, 0.0, 0.0)
            v = (d11 * d20 - d01 * d21) / den
            w = (d00 * d21 - d01 * d20) / den
            u = 1.0 - v - w
            u = min(1.0, max(0.0, u))
            v = min(1.0, max(0.0, v))
            w = min(1.0, max(0.0, w))
            s = u + v + w
            return (u / s, v / s, w / s)

        # locate every new vertex on the original surface once
        hits = []
        for i in range(nn):
            p = Vector(new_co[i].tolist())
            loc, nor, ti, dist = bvh.find_nearest(p)
            if ti is None:
                hits.append(None)
                continue
            tri = orig_tris[ti]
            a = np.array(orig_verts[tri[0]], dtype=np.float64)
            b = np.array(orig_verts[tri[1]], dtype=np.float64)
            c = np.array(orig_verts[tri[2]], dtype=np.float64)
            w = bary(np.array(loc, dtype=np.float64), a, b, c)
            hits.append((tri, w))

        obj.shape_key_add(name="Basis", from_mix=False)
        for name, delta in deltas:
            kb = obj.shape_key_add(name=name, from_mix=False)
            out = new_co.astype(np.float64).copy()
            for i in range(nn):
                hit = hits[i]
                if hit is None:
                    continue
                tri, w = hit
                d = (w[0] * delta[tri[0]] + w[1] * delta[tri[1]] + w[2] * delta[tri[2]])
                out[i] += d
            kb.data.foreach_set("co", out.astype(np.float32).ravel())
        for kb in obj.data.shape_keys.key_blocks:
            kb.value = 0.0
        obj.data.shape_keys.key_blocks[0].value = 0.0
        shape_names_after = [kb.name for kb in obj.data.shape_keys.key_blocks]

    clear_custom_normals(obj)
    me = obj.data
    me.calc_loop_triangles()
    return {
        "object": obj.name,
        "ratio": round(float(ratio), 5),
        "trisBefore": tris_before,
        "trisAfter": len(me.loop_triangles),
        "vertsBefore": verts_before,
        "vertsAfter": len(me.vertices),
        "shapeKeysBefore": key_names,
        "shapeKeysAfter": shape_names_after,
    }


def main():
    job = parse_args()
    src, dst = job["src"], job["dst"]
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    bpy.ops.wm.read_factory_settings(use_empty=True)
    ext = os.path.splitext(src)[1].lower()
    if ext == ".gltf":
        bpy.ops.import_scene.gltf(filepath=src, import_shading="NORMALS", merge_vertices=False)
    else:
        bpy.ops.import_scene.gltf(filepath=src, import_shading="NORMALS", merge_vertices=False)
    scene = bpy.context.scene
    scene.frame_set(0)
    armatures = [o for o in scene.objects if o.type == "ARMATURE"]
    # The glTF importer adds a hidden bone custom-shape mesh (e.g. "Icosphere"); it is not
    # part of the asset and must never be exported.
    custom_shapes = set()
    for arm in armatures:
        for pb in arm.pose.bones:
            if pb.custom_shape is not None:
                custom_shapes.add(pb.custom_shape)
    for obj in list(scene.objects):
        if obj.type != "MESH":
            continue
        is_helper = obj in custom_shapes or (
            obj.parent is None and len(obj.vertex_groups) == 0 and len(obj.material_slots) == 0
            and obj.name.split(".")[0] == "Icosphere")
        if is_helper:
            bpy.data.objects.remove(obj, do_unlink=True)
    meshes = [o for o in scene.objects if o.type == "MESH"]
    strip_material_textures()
    for obj in meshes:
        clean_mesh_layers(obj)
        prune_extra_uvs(obj)
    plan = {}
    for entry in job.get("plan", []):
        plan[entry["object"]] = float(entry["ratio"])
    all_ratio = job.get("all")
    morph = bool(job.get("morph", True))
    results = []
    for obj in sorted(meshes, key=lambda o: o.name):
        ratio = None
        if all_ratio:
            ratio = float(all_ratio)
        elif obj.name in plan:
            ratio = plan[obj.name]
        if ratio is None:
            obj.data.calc_loop_triangles()
            results.append({
                "object": obj.name, "ratio": None,
                "trisBefore": len(obj.data.loop_triangles), "trisAfter": len(obj.data.loop_triangles),
                "vertsBefore": len(obj.data.vertices), "vertsAfter": len(obj.data.vertices),
                "shapeKeysBefore": [kb.name for kb in obj.data.shape_keys.key_blocks] if obj.data.shape_keys else [],
                "shapeKeysAfter": [kb.name for kb in obj.data.shape_keys.key_blocks] if obj.data.shape_keys else [],
            })
            continue
        results.append(decimate_object(obj, ratio, morph))

    for mat in bpy.data.materials:
        mat.use_nodes = True
    bpy.ops.object.select_all(action="DESELECT")
    bpy.ops.export_scene.gltf(
        filepath=dst,
        export_format="GLB",
        use_selection=False,
        export_apply=False,
        export_animations=False,
        export_skins=True,
        export_def_bones=False,
        export_influence_nb=4,
        export_morph=morph,
        export_morph_normal=morph,
        export_morph_tangent=False,
        export_texcoords=True,
        export_normals=True,
        export_tangents=False,
        export_materials="EXPORT",
        export_image_format="NONE",
        export_yup=True,
        export_extras=False,
        export_vertex_color="NONE",
        export_all_vertex_colors=False,
        export_attributes=False,
        export_cameras=False,
        export_lights=False,
        export_anim_single_armature=True,
        export_rest_position_armature=True,
    )
    summary = {
        "id": job.get("id"),
        "src": src,
        "dst": dst,
        "objects": results,
        "armatures": [o.name for o in armatures],
        "trisBefore": sum(r["trisBefore"] for r in results),
        "trisAfter": sum(r["trisAfter"] for r in results),
    }
    if job.get("summary"):
        with open(job["summary"], "w", encoding="utf-8") as f:
            json.dump(summary, f, indent=1, ensure_ascii=False)
    print("AVLU_JSON " + json.dumps(summary))


if __name__ == "__main__":
    main()
