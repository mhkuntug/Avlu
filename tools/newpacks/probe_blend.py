"""Avlu new packs - quick .blend probe (Blender 4.x headless).

Run: blender -b --factory-startup --python probe_blend.py -- --src <file.blend>
Prints objects, materials, diffuse colors, vertex colors, UV layers, dimensions.
"""
import json
import sys

import bpy


def main():
    argv = sys.argv[sys.argv.index("--") + 1:]
    src = argv[argv.index("--src") + 1]
    bpy.ops.wm.open_mainfile(filepath=src)
    info = {"file": src, "objects": []}
    for ob in bpy.data.objects:
        if ob.type != "MESH":
            info["objects"].append({"name": ob.name, "type": ob.type})
            continue
        me = ob.data
        rec = {
            "name": ob.name,
            "verts": len(me.vertices),
            "polys": len(me.polygons),
            "dim": [round(v, 4) for v in ob.dimensions],
            "loc": [round(v, 4) for v in ob.location],
            "rot": [round(v, 4) for v in ob.rotation_euler],
            "scale": [round(v, 4) for v in ob.scale],
            "vcolors": [c.name for c in me.vertex_colors],
            "uvlayers": [u.name for u in me.uv_layers],
            "materials": [],
            "images": [],
        }
        for slot in ob.material_slots:
            if slot.material is None:
                continue
            m = slot.material
            b = None
            if m.use_nodes:
                for n in m.node_tree.nodes:
                    if n.type == "BSDF_PRINCIPLED":
                        c = n.inputs["Base Color"]
                        if not c.is_linked and len(c.default_value) >= 3:
                            b = [round(c.default_value[i], 4) for i in range(3)]
                        break
            if b is None:
                b = [round(m.diffuse_color[i], 4) for i in range(min(3, len(m.diffuse_color)))]
            rec["materials"].append({"name": m.name, "base": b, "metallic": round(m.metallic, 3) if hasattr(m, "metallic") else None, "rough": round(m.roughness, 3) if hasattr(m, "roughness") else None})
            if m.use_nodes:
                for n in m.node_tree.nodes:
                    if n.type == "TEX_IMAGE" and n.image:
                        rec["images"].append({"name": n.image.name, "size": list(n.image.size), "filepath": n.image.filepath[:120]})
        info["objects"].append(rec)
    info["actions"] = [a.name for a in bpy.data.actions]
    print("AVLU_PROBE " + json.dumps(info))


main()
