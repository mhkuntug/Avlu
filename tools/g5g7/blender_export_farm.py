"""Avlu G5-G7 - Blender 4.2 headless farm-animal exporter (.blend -> animated .glb).

Run (one Blender process per .blend):
  blender -b --factory-startup --python blender_export_farm.py -- \
      --src <farm_animals/blends/Cow.blend> --dst <work/blender/farm/cow.glb> --summary <work/blender/farm/cow.json>

For the given .blend:
  * opens the file in a clean factory scene,
  * keeps all armature actions (Death, Idle, Jump, Run, Walk, WalkSlow), puts each one
    on its own NLA track so the glTF exporter's ACTIONS mode emits all of them (in the
    source files only some actions were stashed in NLA and the rest were skipped),
  * strips vertex colours / UV layers / image references (materials are plain
    diffuse_color -> baseColorFactor, exported as metallic 0, roughness 0.5),
  * applies object-level location / rotation / scale on the armature and meshes so the
    exported 'Armature' node and mesh node are identity (scale normalisation to real
    metres happens later in prepare_g5_g7.py on the root joint, never on the node),
  * exports a GLB with skins and sampled LINEAR animations.

The output GLB still carries Blender's redundant constant animation channels and linear
(not sRGB) flat colours; prepare_g5_g7.py compresses the channels and converts colours.
"""
import json
import os
import struct
import sys

import bpy

EXPECTED_ACTIONS = ["Death", "Idle", "Jump", "Run", "Walk", "WalkSlow"]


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
    for key in ("src", "dst", "summary"):
        if key not in opts:
            raise SystemExit("usage: blender -b --factory-startup --python blender_export_farm.py -- "
                             "--src FILE.blend --dst OUT.glb --summary FILE.json")
    return opts


def peek_glb(path):
    data = open(path, "rb").read()
    magic, version, total = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2 or total != len(data):
        raise RuntimeError("bad GLB header for %s" % path)
    json_len, _ = struct.unpack_from("<II", data, 12)
    doc = json.loads(data[20:20 + json_len].decode("utf-8"))
    skin = doc.get("skins", [{}])[0]
    anims = []
    for anim in doc.get("animations", []):
        dur = 0.0
        for sampler in anim["samplers"]:
            acc = doc["accessors"][sampler["input"]]
            dur = max(dur, float((acc.get("max") or [0])[0]))
        anims.append({"name": anim.get("name"), "channels": len(anim["channels"]), "duration": round(dur, 4)})
    nodes = doc.get("nodes", [])

    def node_brief(idx):
        n = nodes[idx]
        return {"name": n.get("name"), "translation": n.get("translation"), "rotation": n.get("rotation"),
                "scale": n.get("scale"), "mesh": n.get("mesh"), "skin": n.get("skin")}

    scene = doc.get("scenes", [{}])[doc.get("scene", 0)]
    roots = [node_brief(i) for i in scene.get("nodes", [])]
    mesh_nodes = [node_brief(i) for i, n in enumerate(nodes) if "mesh" in n]
    return {
        "glbBytes": len(data),
        "nodes": len(nodes),
        "joints": len(skin.get("joints", [])),
        "skins": len(doc.get("skins", [])),
        "meshes": [m.get("name") for m in doc.get("meshes", [])],
        "materials": [m.get("name") for m in doc.get("materials", [])],
        "roots": roots,
        "meshNodes": mesh_nodes,
        "animations": anims,
    }


def reset_animation_data(arm):
    if arm.animation_data is None:
        arm.animation_data_create()
    ad = arm.animation_data
    ad.action = None
    for track in list(ad.nla_tracks):
        ad.nla_tracks.remove(track)
    for obj in bpy.context.scene.objects:
        if obj is not arm and obj.animation_data is not None:
            obj.animation_data_clear()


def stash_all_actions(arm, wanted):
    ad = arm.animation_data
    for name in wanted:
        act = bpy.data.actions.get(name)
        if act is None:
            raise RuntimeError("missing action %r" % name)
        act.use_fake_user = True
        start, end = float(act.frame_range[0]), float(act.frame_range[1])
        track = ad.nla_tracks.new()
        track.name = name
        strip = track.strips.new(name, int(round(start)), act)
        strip.name = name
        strip.action_frame_start = start
        strip.action_frame_end = end
        strip.frame_start = start
        strip.frame_end = end
        strip.blend_type = "REPLACE"
        strip.extrapolation = "NOTHING"
        strip.blend_in = 0.0
        strip.blend_out = 0.0
        track.mute = False
    # drop every other action so the exporter cannot emit extras
    for act in list(bpy.data.actions):
        if act.name not in wanted:
            bpy.data.actions.remove(act)


def clean_meshes(meshes, arm):
    for obj in meshes:
        me = obj.data
        for attr in list(me.color_attributes):
            me.color_attributes.remove(attr)
        while len(me.uv_layers) > 0:
            me.uv_layers.remove(me.uv_layers[len(me.uv_layers) - 1])
        for mod in list(obj.modifiers):
            if mod.type == "ARMATURE":
                mod.object = arm
            elif mod.type in ("SUBSURF", "MULTIRES"):
                obj.modifiers.remove(mod)
        if obj.animation_data is not None:
            obj.animation_data_clear()
        if obj.data.shape_keys is not None:
            obj.shape_key_clear()


def apply_object_transforms(objects):
    view_layer = bpy.context.view_layer
    for obj in view_layer.objects:
        obj.select_set(False)
    for obj in objects:
        obj.hide_set(False)
        obj.hide_viewport = False
        obj.select_set(True)
    view_layer.objects.active = objects[0]
    view_layer.update()
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    for obj in objects:
        obj.select_set(False)


def export_one(src, dst):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.ops.wm.open_mainfile(filepath=src)
    # Some source files were saved while the armature was in POSE mode; object-mode
    # operators (transform_apply) refuse to run in that state.
    if bpy.context.object is not None and bpy.context.object.mode != "OBJECT":
        bpy.ops.object.mode_set(mode="OBJECT")
    scene = bpy.context.scene
    scene.frame_set(1)
    armatures = [o for o in scene.objects if o.type == "ARMATURE"]
    meshes = [o for o in scene.objects if o.type == "MESH"]
    if len(armatures) != 1:
        raise RuntimeError("%s: expected 1 armature, found %d" % (src, len(armatures)))
    arm = armatures[0]
    wanted = [n for n in EXPECTED_ACTIONS if bpy.data.actions.get(n) is not None]
    if wanted != EXPECTED_ACTIONS:
        raise RuntimeError("%s: actions %r do not match %r" % (src, sorted(a.name for a in bpy.data.actions), EXPECTED_ACTIONS))
    reset_animation_data(arm)
    stash_all_actions(arm, wanted)
    clean_meshes(meshes, arm)
    for mat in bpy.data.materials:
        mat.use_nodes = False
        mat.alpha_threshold = 0.5
    apply_object_transforms([arm] + meshes)
    reset_animation_data_frames = arm.animation_data
    reset_animation_data_frames.action = None
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    bpy.ops.export_scene.gltf(
        filepath=dst,
        export_format="GLB",
        use_selection=False,
        export_apply=False,
        export_animations=True,
        export_animation_mode="ACTIONS",
        export_frame_range=False,
        export_force_sampling=True,
        export_optimize_animation_size=False,
        export_anim_slide_to_zero=True,
        export_anim_single_armature=True,
        export_rest_position_armature=True,
        export_skins=True,
        export_def_bones=False,
        export_influence_nb=4,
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
    names = [a["name"] for a in info["animations"]]
    if names != EXPECTED_ACTIONS:
        raise RuntimeError("%s: exported animations %r != %r" % (src, names, EXPECTED_ACTIONS))
    for node in info["roots"] + info["meshNodes"]:
        for key in ("translation", "rotation", "scale"):
            val = node.get(key)
            if val is not None and any(abs(v - (0.0 if key != "scale" else 1.0)) > 1e-5 for v in val):
                # keep it visible in the summary; the packer asserts identity again
                node["nonIdentity" + key.capitalize()] = val
    info["id"] = os.path.splitext(os.path.basename(src))[0]
    info["src"] = src
    info["dst"] = dst
    info["actions"] = wanted
    info["materialColors"] = {m.name: [round(float(c), 6) for c in m.diffuse_color] for m in bpy.data.materials}
    return info


def main():
    opts = parse_args()
    info = export_one(opts["src"], opts["dst"])
    with open(opts["summary"], "w", encoding="utf-8") as f:
        json.dump(info, f, indent=1, ensure_ascii=False)
    print("AVLU_FARM_EXPORTED", info["id"], info["glbBytes"], "bytes", "joints", info["joints"],
          "anims", [a["name"] for a in info["animations"]])


if __name__ == "__main__":
    main()