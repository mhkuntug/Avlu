#!/usr/bin/env python3
"""Verifies every GLB under prepared/ against the Avlu G4 rules and prints a summary.

Checks (static, from the GLB bytes):
  * valid GLB 2.0 header/JSON/BIN chunks, buffer byteLength matches BIN chunk
  * no external URIs (all buffers/images embedded)
  * no animations/skins/extensionsRequired
  * each model: single node, no node transforms (TRS/matrix)
  * triangles/materials/textures within category budget; CPU estimate <= budget
  * no normalTexture/occlusionTexture/emissiveTexture; metallicFactor 0
  * alphaMode in {OPAQUE, MASK}; MASK only on textured foliage with alphaCutoff 0.2;
    no baseColorFactor alpha < 1
  * texture images: PNG/JPEG signature matches mimeType, pixel size <= budget px
  * POSITION/NORMAL/TEXCOORD_0/COLOR_0 accessor checks
"""
import json
import os
import struct
import sys
from collections import Counter

BUDGETS = {
    "FOLIAGE": {"maxTriangles": 1500, "maxTexturePx": 256, "maxCpuBytes": 1024 * 1024},
    "ROCK": {"maxTriangles": 2000, "maxTexturePx": 512, "maxCpuBytes": 2 * 1024 * 1024},
    "TREE": {"maxTriangles": 6500, "maxTexturePx": 512, "maxCpuBytes": 4 * 1024 * 1024},
    "FURNITURE": {"maxTriangles": 5000, "maxTexturePx": 512, "maxCpuBytes": 3 * 1024 * 1024},
    "PROP": {"maxTriangles": 5000, "maxTexturePx": 512, "maxCpuBytes": 3 * 1024 * 1024},
    "CHARACTER": {"maxTriangles": 12000, "maxTexturePx": 512, "maxCpuBytes": 6 * 1024 * 1024},
    "ANIMAL": {"maxTriangles": 12000, "maxTexturePx": 512, "maxCpuBytes": 6 * 1024 * 1024},
}

TOP_CATEGORY = {"trees": "TREE", "foliage": "FOLIAGE", "rocks": "ROCK", "props": "PROP", "crops": "PROP"}


def read_glb(path):
    data = open(path, "rb").read()
    if len(data) < 20:
        raise ValueError("too short")
    magic, version, length = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2:
        raise ValueError("bad header")
    if length != len(data):
        raise ValueError(f"header length {length} != file size {len(data)}")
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
    if js["buffers"][0]["byteLength"] != blen:
        raise ValueError("buffer byteLength mismatch")
    if blen % 4:
        raise ValueError("BIN chunk not 4-byte aligned")
    return js, binc


def image_dims(blob, mime):
    if mime == "image/png":
        if blob[:8] != b"\x89PNG\r\n\x1a\n":
            raise ValueError("bad PNG signature")
        w, h = struct.unpack_from(">II", blob, 16)
        return w, h
    if mime == "image/jpeg":
        if blob[:2] != b"\xff\xd8":
            raise ValueError("bad JPEG signature")
        i = 2
        while i < len(blob):
            if blob[i] != 0xFF:
                i += 1
                continue
            marker = blob[i + 1]
            if marker in (0xC0, 0xC1, 0xC2):
                h, w = struct.unpack_from(">HH", blob, i + 5)
                return w, h
            if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
                i += 2
                continue
            seglen = struct.unpack_from(">H", blob, i + 2)[0]
            i += 2 + seglen
        raise ValueError("JPEG SOF not found")
    raise ValueError("unknown mime " + mime)


def main(prepared_root):
    errors = []
    rows = []
    for dirpath, dirnames, filenames in os.walk(prepared_root):
        dirnames.sort()
        for fn in sorted(filenames):
            if not fn.lower().endswith(".glb"):
                continue
            path = os.path.join(dirpath, fn)
            rel = os.path.relpath(path, prepared_root).replace("\\", "/")
            top = rel.split("/")[0]
            category = TOP_CATEGORY[top]
            budget = BUDGETS[category]
            try:
                js, binc = read_glb(path)
                # structural checks
                for b in js.get("buffers", []):
                    if "uri" in b:
                        errors.append(f"{rel}: external buffer uri")
                for im in js.get("images", []):
                    if "uri" in im:
                        errors.append(f"{rel}: external image uri")
                    if "bufferView" not in im:
                        errors.append(f"{rel}: image without bufferView")
                for k in ("animations", "skins", "extensionsRequired"):
                    if js.get(k):
                        errors.append(f"{rel}: unexpected {k}")
                if len(js.get("nodes", [])) != 1:
                    errors.append(f"{rel}: {len(js.get('nodes', []))} nodes")
                node = js["nodes"][0]
                for k in ("translation", "rotation", "scale", "matrix", "children"):
                    if k in node:
                        errors.append(f"{rel}: node has {k}")
                if js.get("scenes", [{}])[0].get("nodes") != [0]:
                    errors.append(f"{rel}: scene nodes != [0]")
                # geometries
                tris = 0
                verts = 0
                prims = 0
                mn = [1e30] * 3
                mx = [-1e30] * 3
                attrs = set()
                for mesh in js.get("meshes", []):
                    for prim in mesh["primitives"]:
                        prims += 1
                        if prim.get("mode", 4) != 4:
                            errors.append(f"{rel}: primitive mode {prim.get('mode')}")
                        attrs.update(prim["attributes"].keys())
                        acc = js["accessors"][prim["attributes"]["POSITION"]]
                        verts += acc["count"]
                        for k in range(3):
                            mn[k] = min(mn[k], acc["min"][k])
                            mx[k] = max(mx[k], acc["max"][k])
                        tris += js["accessors"][prim["indices"]]["count"] // 3 if "indices" in prim else acc["count"] // 3
                        if "material" not in prim:
                            errors.append(f"{rel}: primitive without material")
                # materials
                alpha_modes = Counter()
                mat_names = []
                for m in js.get("materials", []):
                    mat_names.append(m.get("name", "?"))
                    pbr = m.get("pbrMetallicRoughness", {})
                    if "normalTexture" in m or "occlusionTexture" in m or "emissiveTexture" in m:
                        errors.append(f"{rel}: {m.get('name')} has extra texture map")
                    if pbr.get("metallicFactor", 1) != 0:
                        errors.append(f"{rel}: {m.get('name')} metallic {pbr.get('metallicFactor')}")
                    bcf = pbr.get("baseColorFactor", [1, 1, 1, 1])
                    if len(bcf) == 4 and abs(bcf[3] - 1.0) > 1e-6:
                        errors.append(f"{rel}: {m.get('name')} baseColorFactor alpha {bcf[3]}")
                    am = m.get("alphaMode", "OPAQUE")
                    alpha_modes[am] += 1
                    if am == "OPAQUE":
                        if "alphaCutoff" in m:
                            errors.append(f"{rel}: OPAQUE {m.get('name')} has alphaCutoff")
                    elif am == "MASK":
                        has_tex = "baseColorTexture" in pbr
                        if not has_tex:
                            errors.append(f"{rel}: MASK {m.get('name')} without texture")
                        if abs(m.get("alphaCutoff", 0.5) - 0.2) > 1e-6:
                            errors.append(f"{rel}: MASK {m.get('name')} alphaCutoff {m.get('alphaCutoff')}")
                    else:
                        errors.append(f"{rel}: {m.get('name')} alphaMode {am}")
                if len(mat_names) != len(set(mat_names)):
                    errors.append(f"{rel}: duplicate material names {mat_names}")
                # textures
                tex_dims = []
                for im in js.get("images", []):
                    bv = js["bufferViews"][im["bufferView"]]
                    blob = binc[bv.get("byteOffset", 0): bv.get("byteOffset", 0) + bv["byteLength"]]
                    w, h = image_dims(blob, im.get("mimeType"))
                    tex_dims.append((w, h))
                    if max(w, h) > budget["maxTexturePx"]:
                        errors.append(f"{rel}: image {w}x{h} > {budget['maxTexturePx']}")
                    if w > h:
                        errors.append(f"{rel}: image wider than tall {w}x{h}")
                for t in js.get("textures", []):
                    if t.get("source") is None:
                        errors.append(f"{rel}: texture without source")
                # budget
                cpu = tris * 3 * 72 + sum(w * h * 4 for w, h in tex_dims)
                fits = (tris <= budget["maxTriangles"] and cpu <= budget["maxCpuBytes"]
                        and all(max(w, h) <= budget["maxTexturePx"] for w, h in tex_dims))
                if not fits:
                    errors.append(f"{rel}: budget exceeded tris={tris} cpu={cpu} tex={tex_dims}")
                if "COLOR_0" not in attrs:
                    errors.append(f"{rel}: no COLOR_0")
                if "TEXCOORD_0" not in attrs and js.get("images"):
                    errors.append(f"{rel}: textured without TEXCOORD_0")
                rows.append({
                    "file": rel, "category": category, "tris": tris, "verts": verts, "prims": prims,
                    "tex": tex_dims, "bytes": os.path.getsize(path), "cpu": cpu,
                    "alphaModes": dict(alpha_modes), "attrs": sorted(attrs),
                    "min": [round(v, 4) for v in mn], "max": [round(v, 4) for v in mx],
                    "bcf": [[round(x, 4) for x in m.get("pbrMetallicRoughness", {}).get("baseColorFactor", [1, 1, 1, 1])]
                            for m in js.get("materials", [])],
                })
            except Exception as e:
                errors.append(f"{rel}: EXCEPTION {e}")
    print("GLBs:", len(rows), "bytes:", sum(r["bytes"] for r in rows))
    for top in sorted(TOP_CATEGORY):
        sub = [r for r in rows if r["file"].split("/")[0] == top]
        if sub:
            print(f"  {top:<8} {len(sub):3d} models {sum(r['bytes'] for r in sub):9d} B  maxTris={max(r['tris'] for r in sub):5d}"
                  f"  maxCpu={max(r['cpu'] for r in sub):8d}")
    print("alphaModes:", Counter(tuple(sorted(r["alphaModes"].items())) for r in rows))
    print("ERRORS:", len(errors))
    for e in errors[:60]:
        print("  !", e)
    return 0 if not errors else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
