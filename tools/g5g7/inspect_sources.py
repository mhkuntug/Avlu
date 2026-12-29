#!/usr/bin/env python3
"""Avlu G5-G7 source inspector.

Walks the extracted character/animation/animal packs and emits a JSON stats
payload describing every model candidate: skeleton joint sets, animations
(with root-motion-suspect translation channels), morph targets, triangle and
vertex counts, texture usage (baseColor vs unused maps) and local bounds.

Usage: python inspect_sources.py <extract_root> <stats_out>
"""
import base64
import json
import os
import struct
import sys
import urllib.parse

ROOT_MOTION_NODE_RE = ("root", "armature", "hips", "pelvis")


def decode_data_uri(uri):
    """Decodes a data: URI (base64 or percent-encoded) into bytes."""
    header, sep, data = uri.partition(",")
    if not sep:
        raise ValueError("malformed data URI (no comma)")
    if ";base64" in header.lower():
        return base64.b64decode(data)
    return urllib.parse.unquote_to_bytes(data)


def read_gltf_or_glb(path):
    if path.lower().endswith(".glb"):
        data = open(path, "rb").read()
        if len(data) < 20:
            raise ValueError("short GLB")
        magic, version, length = struct.unpack_from("<4sII", data, 0)
        if magic != b"glTF" or version != 2 or length != len(data):
            raise ValueError("bad GLB header")
        jlen, jtype = struct.unpack_from("<II", data, 12)
        js = json.loads(data[20:20 + jlen].decode("utf-8"))
        off = 20 + jlen
        blen, btype = struct.unpack_from("<II", data, off)
        if btype != 0x004E4942:
            raise ValueError("missing BIN")
        binc = data[off + 8:off + 8 + blen]
        return js, binc, None
    js = json.load(open(path, "r", encoding="utf-8"))
    bin_path = None
    # glTF 2.0 allows a single buffer with an external file URI, a data: URI
    # (base64 or percent-encoded), or no URI at all (GLB). The Ultimate Animated
    # Animal Pack glTFs embed their binary buffer as a data: URI.
    if js.get("buffers"):
        uri = js["buffers"][0].get("uri")
        if uri and uri.startswith("data:"):
            binc = decode_data_uri(uri)
        elif uri:
            bin_path = os.path.normpath(os.path.join(os.path.dirname(path), uri))
            binc = open(bin_path, "rb").read()
        else:
            binc = b""
    else:
        binc = b""
    return js, binc, bin_path


def image_uri_blob(js, binc, img, base_dir):
    if "bufferView" in img:
        bv = js["bufferViews"][img["bufferView"]]
        start = bv.get("byteOffset", 0)
        return binc[start:start + bv["byteLength"]], None
    uri = img.get("uri", "")
    if uri.startswith("data:"):
        return decode_data_uri(uri), None
    p = os.path.normpath(os.path.join(base_dir, uri))
    return (open(p, "rb").read() if os.path.exists(p) else None), p


def analyze(path, group):
    js, binc, _ = read_gltf_or_glb(path)
    nodes = js.get("nodes", [])
    meshes = js.get("meshes", [])
    accessors = js.get("accessors", [])

    tris = verts = prims = morphs = 0
    attrs = set()
    mn = [1e30] * 3
    mx = [-1e30] * 3
    for mesh in meshes:
        for prim in mesh.get("primitives", []):
            prims += 1
            attrs.update(prim.get("attributes", {}).keys())
            pos_idx = prim.get("attributes", {}).get("POSITION")
            if pos_idx is None:
                continue
            acc = accessors[pos_idx]
            verts += acc["count"]
            for k in range(3):
                mn[k] = min(mn[k], acc["min"][k])
                mx[k] = max(mx[k], acc["max"][k])
            if "indices" in prim:
                tris += accessors[prim["indices"]]["count"] // 3
            else:
                tris += acc["count"] // 3
            morphs += len(prim.get("targets", []) or [])

    skins = []
    joint_names_all = set()
    for skin in js.get("skins", []):
        names = [nodes[j].get("name", "bone%d" % j) for j in skin.get("joints", [])]
        skins.append({"joints": len(names), "jointNames": names})
        joint_names_all.update(names)

    anims = []
    root_motion_hits = []
    for anim in js.get("animations", []):
        chans = anim.get("channels", [])
        paths = {}
        for ch in chans:
            tgt = ch.get("target", {})
            node_idx = tgt.get("node")
            path_name = tgt.get("path")
            paths[path_name] = paths.get(path_name, 0) + 1
            if path_name == "translation" and node_idx is not None:
                nname = (nodes[node_idx].get("name") or "").lower() if node_idx < len(nodes) else ""
                if any(r in nname for r in ROOT_MOTION_NODE_RE):
                    root_motion_hits.append({"animation": anim.get("name", "anim"),
                                             "node": nodes[node_idx].get("name")})
        anims.append({"name": anim.get("name", "anim"),
                      "channels": len(chans),
                      "samplers": len(anim.get("samplers", [])),
                      "paths": paths})
    # baseColor image ids
    base_images = set()
    for m in js.get("materials", []):
        bt = m.get("pbrMetallicRoughness", {}).get("baseColorTexture")
        if bt is not None:
            tex = js.get("textures", [])[bt["index"]]
            base_images.add(tex.get("source"))
    used_tex = len(base_images)
    all_images = len(js.get("images", []))
    image_exts = {}
    for idx, img in enumerate(js.get("images", [])):
        mime = img.get("mimeType", "")
        ext = "png" if "png" in mime else ("jpg" if "jpeg" in mime else ("uri" if "uri" in img else "emb"))
        image_exts[ext if idx in base_images else ("unused_" + ext)] = 1 + image_exts.get(ext if idx in base_images else ("unused_" + ext), 0)

    subgroup = group
    id_suffix = ""
    low = path.lower().replace("\\", "/")
    if "hairstyles" in low:
        subgroup = "characters_hair"
        if "rigged" in low:
            id_suffix = "_rigged"
        elif "origin" in low:
            id_suffix = "_origin0"
    elif group == "base_characters":
        subgroup = "characters_body"
    return {
        "group": subgroup,
        "id": os.path.splitext(os.path.basename(path))[0] + id_suffix,
        "file": os.path.abspath(path),
        "format": "glb" if path.lower().endswith(".glb") else "gltf",
        "triangles": tris,
        "vertices": verts,
        "primitives": prims,
        "morphTargets": morphs,
        "attributes": sorted(attrs),
        "skins": [{"joints": s["joints"]} for s in skins],
        "jointNames": sorted(joint_names_all),
        "skinCount": len(skins),
        "animations": anims,
        "rootMotionSuspects": root_motion_hits,
        "imagesTotal": all_images,
        "baseColorImages": used_tex,
        "imageExtCounts": image_exts,
        "localBounds": None if verts == 0 else {
            "min": [round(v, 4) for v in mn],
            "max": [round(v, 4) for v in mx],
        },
        "hasSkins": len(skins) > 0,
        "hasAnimations": len(anims) > 0,
        "hasMorphTargets": morphs > 0,
    }


GROUP_DIRS = [
    ("base_characters", "**/*.gltf"),
    ("outfits_fantasy", "**/*.gltf"),
    ("anim_lib_1", "**/*.glb"),
    ("anim_lib_2", "**/*.glb"),
    ("animated_animals", "**/*.gltf"),
]


def iter_group(root, group, pattern):
    prefix, suffix = pattern.split("**/")
    base = os.path.join(root, group, prefix.rstrip("/")) if prefix.strip("/") else os.path.join(root, group)
    if not os.path.isdir(base):
        return []
    ext = "." + suffix.split(".")[-1]
    out = []
    for dirpath, dirnames, filenames in os.walk(base):
        dirnames.sort()
        for fn in sorted(filenames):
            if fn.lower().endswith(ext):
                out.append(os.path.join(dirpath, fn))
    return out


def main(root, out_path):
    entries = []
    errors = []
    for group, pattern in GROUP_DIRS:
        for path in iter_group(root, group, pattern):
            try:
                entries.append(analyze(path, group))
            except Exception as e:
                errors.append({"file": os.path.abspath(path), "error": str(e)})
    farm_fbx = []
    farm_base = os.path.join(root, "farm_animals", "fbx")
    if os.path.isdir(farm_base):
        for dirpath, dirnames, filenames in os.walk(farm_base):
            dirnames.sort()
            for fn in sorted(filenames):
                if fn.lower().endswith(".fbx"):
                    farm_fbx.append(os.path.join(dirpath, fn))
    base_fbx = []
    base_root = os.path.join(root, "base_characters")
    if os.path.isdir(base_root):
        for dirpath, dirnames, filenames in os.walk(base_root):
            dirnames.sort()
            for fn in sorted(filenames):
                if fn.lower().endswith(".fbx"):
                    base_fbx.append(os.path.join(dirpath, fn))
    payload = {
        "models": entries,
        "farmFbxFiles": farm_fbx,
        "baseFbxFiles": base_fbx,
        "errors": errors,
        "totals": {
            "models": len(entries),
            "withSkins": sum(1 for e in entries if e["hasSkins"]),
            "withAnimations": sum(1 for e in entries if e["hasAnimations"]),
            "withMorphTargets": sum(1 for e in entries if e["hasMorphTargets"]),
        },
    }
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    json.dump(payload, open(out_path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print("MODELS", len(entries), "FARM_FBX", len(farm_fbx), "ERRORS", len(errors))
    for group in sorted({e["group"] for e in entries}):
        sub = [e for e in entries if e["group"] == group]
        print("GROUP", group, "count", len(sub),
              "skins", sum(1 for e in sub if e["hasSkins"]),
              "anims", sum(1 for e in sub if e["hasAnimations"]),
              "morphs", sum(1 for e in sub if e["hasMorphTargets"]),
              "maxTris", max(e["triangles"] for e in sub))
    jointsigs = {}
    for e in entries:
        if e["jointNames"]:
            key = "|".join(e["jointNames"])
            jointsigs.setdefault(key, []).append(e["group"] + "/" + e["id"])
    print("SKELETON_SIGNATURES", len(jointsigs))
    for i, (k, v) in enumerate(sorted(jointsigs.items(), key=lambda kv: -len(kv[1]))[:8]):
        print("SIG", i, "bones", len(k.split("|")), "models", len(v), "sample", v[:4])
    anim_names = sorted({a["name"] for e in entries for a in e["animations"]})
    print("ANIM_NAMES", len(anim_names))
    for n in anim_names[:200]:
        print("ANIM", n)
    for e in errors[:20]:
        print("ERR", e["file"], e["error"])
    print("WROTE", out_path)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
