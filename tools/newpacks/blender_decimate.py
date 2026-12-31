"""Avlu new packs - Blender 4.2 headless decimator for static source GLBs.

Scans every .glb in --src-dir, and for each file whose triangle count exceeds
--over-tris (default 12000), applies a COLLAPSE Decimate modifier targeting
--target-tris (default 11800) and exports a GLB into --dst-dir (textures kept
in the work GLB; prepare_packs.py replaces them with the shared ramp texture).
Files at or below the threshold are skipped (not copied).

Run (batch, one Blender process):
  blender -b --factory-startup --python-exit-code 1 --python blender_decimate.py -- \
      --src-dir <extract/cooking_assets> --dst-dir <work/decimated/cooking_assets> \
      --over-tris 12000 --target-tris 11800 [--summary <work/decimated/cooking_assets/summary.json>]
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
    for key in ("src-dir", "dst-dir"):
        if key not in opts:
            raise SystemExit("usage: blender -b --factory-startup --python blender_decimate.py -- "
                             "--src-dir DIR --dst-dir DIR [--over-tris N --target-tris N --summary FILE]")
    opts["over-tris"] = int(opts.get("over-tris", 12000))
    opts["target-tris"] = int(opts.get("target-tris", 11800))
    return opts


def peek_tris(path):
    data = open(path, "rb").read()
    magic, version, total = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2 or total != len(data):
        raise RuntimeError("bad GLB header for %s" % path)
    json_len, _ = struct.unpack_from("<II", data, 12)
    doc = json.loads(data[20:20 + json_len].decode("utf-8"))
    tris = 0
    for mesh in doc.get("meshes", []):
        for prim in mesh.get("primitives", []):
            attrs = prim.get("attributes", {})
            if "indices" in prim:
                tris += doc["accessors"][prim["indices"]]["count"] // 3
            elif "POSITION" in attrs:
                tris += doc["accessors"][attrs["POSITION"]]["count"] // 3
    return tris, doc


def decimate_one(src, dst, target_tris):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.import_scene.gltf(filepath=src, import_shading="NORMALS", merge_vertices=False)
    scene = bpy.context.scene
    scene.frame_set(0)
    meshes = [o for o in scene.objects if o.type == "MESH"]
    if not meshes:
        raise RuntimeError("%s: no mesh objects" % src)
    tris_before = 0
    for ob in meshes:
        ob.data.calc_loop_triangles()
        tris_before += len(ob.data.loop_triangles)
    ratio = min(1.0, float(target_tris) / float(tris_before))
    for ob in sorted(meshes, key=lambda o: o.name):
        bpy.ops.object.select_all(action="DESELECT")
        ob.select_set(True)
        bpy.context.view_layer.objects.active = ob
        for mod in list(ob.modifiers):
            if mod.type == "DECIMATE":
                ob.modifiers.remove(mod)
        mod = ob.modifiers.new(name="AvluDecimate", type="DECIMATE")
        mod.decimate_type = "COLLAPSE"
        mod.ratio = ratio
        mod.use_collapse_triangulate = True
        mod.use_symmetry = False
        bpy.ops.object.modifier_apply(modifier=mod.name)
    tris_after = 0
    for ob in meshes:
        ob.data.calc_loop_triangles()
        tris_after += len(ob.data.loop_triangles)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    bpy.ops.object.select_all(action="DESELECT")
    bpy.ops.export_scene.gltf(
        filepath=dst,
        export_format="GLB",
        use_selection=False,
        export_apply=True,
        export_animations=False,
        export_skins=False,
        export_morph=False,
        export_texcoords=True,
        export_normals=True,
        export_tangents=False,
        export_materials="EXPORT",
        export_image_format="AUTO",
        export_yup=True,
        export_cameras=False,
        export_lights=False,
        export_extras=False,
        export_vertex_color="NONE",
        export_all_vertex_colors=False,
        export_attributes=False,
    )
    return tris_before, tris_after, ratio


def main():
    opts = parse_args()
    src_dir = opts["src-dir"]
    dst_dir = opts["dst-dir"]
    os.makedirs(dst_dir, exist_ok=True)
    files = sorted(glob.glob(os.path.join(src_dir, "*.glb")))
    if not files:
        raise SystemExit("no .glb files in %s" % src_dir)
    t0 = time.time()
    results = []
    for src in files:
        stem = os.path.splitext(os.path.basename(src))[0]
        tris, _ = peek_tris(src)
        if tris <= opts["over-tris"]:
            continue
        dst = os.path.join(dst_dir, stem + ".glb")
        before, after, ratio = decimate_one(src, dst, opts["target-tris"])
        results.append({
            "sourceModel": stem, "src": src, "dst": dst,
            "trisBefore": before, "trisAfter": after, "ratio": round(float(ratio), 5),
            "glbBytes": os.path.getsize(dst),
        })
        print("AVLU_DECIMATED %-24s tris %6d -> %6d (ratio %.5f, bytes %d)" % (
            stem, before, after, ratio, os.path.getsize(dst)))
    summary = {
        "srcDir": src_dir, "dstDir": dst_dir,
        "overTris": opts["over-tris"], "targetTris": opts["target-tris"],
        "files": results,
    }
    if opts.get("summary"):
        os.makedirs(os.path.dirname(opts["summary"]), exist_ok=True)
        with open(opts["summary"], "w", encoding="utf-8") as fh:
            json.dump(summary, fh, indent=1, ensure_ascii=False)
    print("AVLU_DECIMATE_DONE files=%d before=%d after=%d time=%.1fs" % (
        len(results), sum(r["trisBefore"] for r in results), sum(r["trisAfter"] for r in results),
        time.time() - t0))


if __name__ == "__main__":
    main()
