#!/usr/bin/env python3
"""Avlu G4 Part 2 - prepared GLB normalizer (runs on the temp prepared tree).

For every GLB under the given prepared root:
  * ensures each mesh primitive has a COLOR_0 attribute (adds a white VEC4 float
    accessor per missing primitive; crops exports omit vertex colors and Avlu's
    G3 loader/shader expects COLOR_0 on prepared models),
  * collapses the node graph to a single mesh node without TRS/matrix/children
    (Blender exports may add wrapper nodes; verify_prepared.py requires one node),
  * merges primitives of multiple meshes into mesh 0 when Blender split them,
  * drops animations/skins/extensionsRequired leftovers defensively.

Idempotent: files already conforming are left byte-identical (skipped).
stdlib only. Exit code 1 on any hard structural problem.
"""
import json
import os
import struct
import sys


def read_glb(path):
    data = open(path, "rb").read()
    magic, version, length = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2:
        raise ValueError("bad header")
    if length != len(data):
        raise ValueError("header length mismatch")
    jlen, jtype = struct.unpack_from("<II", data, 12)
    if jtype != 0x4E4F534A:
        raise ValueError("first chunk not JSON")
    js = json.loads(data[20:20 + jlen].decode("utf-8"))
    off = 20 + jlen
    blen, btype = struct.unpack_from("<II", data, off)
    if btype != 0x004E4942:
        raise ValueError("second chunk not BIN")
    binc = data[off + 8: off + 8 + blen]
    if off + 8 + blen != len(data):
        raise ValueError("trailing bytes")
    return js, binc


def write_glb(path, js, binc):
    while len(binc) % 4:
        binc += b"\x00"
    js["buffers"] = [{"byteLength": len(binc)}]
    text = json.dumps(js, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    pad = (4 - (len(text) % 4)) % 4
    text += b" " * pad
    total = 12 + 8 + len(text) + 8 + len(binc)
    tmp = path + ".tmp"
    with open(tmp, "wb") as f:
        f.write(struct.pack("<4sII", b"glTF", 2, total))
        f.write(struct.pack("<II", len(text), 0x4E4F534A))
        f.write(text)
        f.write(struct.pack("<II", len(binc), 0x004E4942))
        f.write(binc)
    os.replace(tmp, path)


IDENT_T = [0.0, 0.0, 0.0]
IDENT_R = [0.0, 0.0, 0.0, 1.0]
IDENT_S = [1.0, 1.0, 1.0]
IDENT_M = [1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]


def node_transform_is_identity(n):
    if "translation" in n and any(abs(a - b) > 1e-9 for a, b in zip(n["translation"], IDENT_T)):
        return False
    if "rotation" in n and any(abs(a - b) > 1e-9 for a, b in zip(n["rotation"], IDENT_R)):
        return False
    if "scale" in n and any(abs(a - b) > 1e-9 for a, b in zip(n["scale"], IDENT_S)):
        return False
    if "matrix" in n and any(abs(a - b) > 1e-9 for a, b in zip(n["matrix"], IDENT_M)):
        return False
    return True


def normalize(path, changed):
    js, binc = read_glb(path)
    dirty = False

    for k in ("animations", "skins", "extensionsRequired"):
        if js.get(k):
            js.pop(k, None)
            dirty = True

    # --- meshes: merge primitives, keep mesh 0 only ---
    meshes = js.get("meshes", [])
    if len(meshes) > 1:
        prims = []
        for mesh in meshes:
            prims.extend(mesh.get("primitives", []))
        js["meshes"] = [{"name": meshes[0].get("name", "mesh"), "primitives": prims}]
        meshes = js["meshes"]
        dirty = True
    if not meshes or not meshes[0].get("primitives"):
        raise ValueError("no mesh primitives")

    # --- nodes: single mesh node, identity transforms only ---
    nodes = js.get("nodes", [])
    for n in nodes:
        if not node_transform_is_identity(n):
            raise ValueError("non-identity node transform (geometry would shift)")
    if len(nodes) != 1 or nodes[0].get("mesh") != 0 or "children" in nodes[0]:
        js["nodes"] = [{"name": nodes[0].get("name", "model") if nodes else "model", "mesh": 0}]
        dirty = True
    else:
        keep = {"name": nodes[0].get("name", "model"), "mesh": 0}
        if js["nodes"][0] != keep:
            js["nodes"] = [keep]
            dirty = True

    scene_nodes = js.get("scenes", [{}])[0].get("nodes")
    if js.get("scene") != 0 or scene_nodes != [0] or len(js.get("scenes", [])) != 1:
        js["scenes"] = [{"name": "Scene", "nodes": [0]}]
        js["scene"] = 0
        dirty = True

    # --- COLOR_0 for every primitive ---
    accessors = js["accessors"]
    views = js["bufferViews"]
    for prim in meshes[0]["primitives"]:
        attrs = prim.setdefault("attributes", {})
        if "COLOR_0" in attrs:
            continue
        pos_idx = attrs.get("POSITION")
        if pos_idx is None:
            raise ValueError("primitive without POSITION")
        count = accessors[pos_idx]["count"]
        while len(binc) % 4:
            binc += b"\x00"
        offset = len(binc)
        blob = struct.pack("<4f", 1.0, 1.0, 1.0, 1.0) * count
        binc += blob
        views.append({"buffer": 0, "byteOffset": offset, "byteLength": len(blob)})
        accessors.append({
            "bufferView": len(views) - 1,
            "componentType": 5126,
            "count": count,
            "type": "VEC4",
            "min": [1.0, 1.0, 1.0, 1.0],
            "max": [1.0, 1.0, 1.0, 1.0],
        })
        attrs["COLOR_0"] = len(accessors) - 1
        dirty = True

    if dirty:
        write_glb(path, js, bytes(binc))
        changed.append(path)
    return dirty


def main(root):
    changed = []
    errors = []
    files = 0
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames.sort()
        for fn in sorted(filenames):
            if not fn.lower().endswith(".glb"):
                continue
            files += 1
            p = os.path.join(dirpath, fn)
            try:
                normalize(p, changed)
            except Exception as e:
                errors.append(f"{p}: {e}")
    print("GLB_FILES", files)
    print("NORMALIZED", len(changed))
    for p in changed:
        print("  FIXED", os.path.relpath(p, root))
    print("ERRORS", len(errors))
    for e in errors:
        print("  !", e)
    return 0 if not errors else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
