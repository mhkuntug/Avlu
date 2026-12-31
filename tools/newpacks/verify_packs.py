#!/usr/bin/env python3
"""Avlu new model packs - independent verifier for prepared static GLBs (Phase 1).

Checks every GLB + manifest record + README/licenses, and (when --extract/--work are
given) cross-checks each prepared model against its source (triangles, material colours,
world bounds) so a broken rebuild cannot pass silently.

Run:
  python verify_packs.py --prepared model_sources/prepared_packs_2026_12 \
      --extract <extract> --work <work>
Writes <prepared>/VERIFY_REPORT.txt and exits 1 when any ERROR is found.
"""
import argparse
import hashlib
import json
import math
import os
import re
import struct
import sys

import numpy as np

MAX_TRIANGLES = 12000
MAX_TEXTURE_PX = 512
MAX_CPU_BYTES = 6 * 1024 * 1024
ARRAY_BUFFER = 34962
ELEMENT_ARRAY_BUFFER = 34963
COMP_DTYPE = {
    5120: np.int8, 5121: np.uint8, 5122: np.int16,
    5123: np.uint16, 5125: np.uint32, 5126: np.float32,
}
TYPE_NCOMP = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}
ALLOWED_ATTRS = {"POSITION", "NORMAL", "TEXCOORD_0"}
EXPECTED_PACKS = {"ultimate_food": 103, "kenney_food_kit": 200}
EXPECTED_SUB = {"food": 236, "kitchen": 67}
PACK_SCALE = {"ultimate_food": 0.1, "kenney_food_kit": 1.0}
ID_RE = re.compile(r"^[a-z][a-z0-9_]*$")


def srgb_encode(c):
    c = min(1.0, max(0.0, float(c)))
    if c <= 0.0031308:
        return 12.92 * c
    return 1.055 * (c ** (1.0 / 2.4)) - 0.055


def read_glb(path):
    data = open(path, "rb").read()
    if len(data) < 20:
        raise ValueError("file too short for GLB")
    magic, version, total = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2 or total != len(data):
        raise ValueError("bad GLB header/length")
    off = 12
    js = None
    bins = []
    while off + 8 <= len(data):
        clen, ctype = struct.unpack_from("<II", data, off)
        off += 8
        if off + clen > len(data):
            raise ValueError("chunk exceeds file")
        chunk = data[off:off + clen]
        off += clen
        if ctype == 0x4E4F534A:
            if js is not None:
                raise ValueError("duplicate JSON chunk")
            js = json.loads(chunk.decode("utf-8"))
        elif ctype == 0x004E4942:
            bins.append(chunk)
        else:
            raise ValueError("unexpected chunk type 0x%08X" % ctype)
    if off != len(data):
        raise ValueError("trailing bytes after chunks")
    if js is None:
        raise ValueError("no JSON chunk")
    if len(bins) != 1:
        raise ValueError("expected exactly one BIN chunk, got %d" % len(bins))
    return js, bins[0], len(data)


def read_accessor(js, buf, idx):
    acc = js["accessors"][idx]
    if "sparse" in acc:
        raise ValueError("sparse accessor not supported")
    view = js["bufferViews"][acc["bufferView"]]
    ctype = acc["componentType"]
    dtype = np.dtype(COMP_DTYPE[ctype]).newbyteorder("<")
    ncomp = TYPE_NCOMP[acc["type"]]
    count = acc["count"]
    esize = dtype.itemsize * ncomp
    stride = view.get("byteStride") or esize
    start = view.get("byteOffset", 0) + acc.get("byteOffset", 0)
    if stride == esize:
        arr = np.frombuffer(buf, dtype=dtype, count=count * ncomp, offset=start).reshape(count, ncomp)
    else:
        out = np.empty((count, ncomp), dtype=dtype)
        for i in range(count):
            out[i] = np.frombuffer(buf, dtype=dtype, count=ncomp, offset=start + i * stride)
        arr = out
    return arr.astype(np.float32) if ctype == 5126 else arr


def quat_matrix(q):
    x, y, z, w = [float(v) for v in q]
    return np.array([
        [1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
        [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
        [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)],
    ], dtype=np.float64)


def node_matrix(n):
    if "matrix" in n:
        return np.array(n["matrix"], dtype=np.float64).reshape(4, 4).T
    m = np.eye(4)
    if "translation" in n:
        m[:3, 3] = [float(v) for v in n["translation"]]
    if "rotation" in n:
        r = np.eye(4)
        r[:3, :3] = quat_matrix(n["rotation"])
        m = m @ r
    if "scale" in n:
        s = np.eye(4)
        s[0, 0], s[1, 1], s[2, 2] = [float(v) for v in n["scale"]]
        m = m @ s
    return m


def scene_geometry_stats(js, buf):
    """World-space triangle/vertex counts and bounds of all mesh nodes in the scene."""
    nodes = js.get("nodes", [])
    scene = (js.get("scenes") or [{}])[js.get("scene", 0)]
    stats = {"triangles": 0, "vertices": 0, "primitives": 0,
             "min": np.full(3, np.inf), "max": np.full(3, -np.inf)}

    def visit(idx, parent):
        n = nodes[idx]
        m = parent @ node_matrix(n)
        if "mesh" in n:
            for prim in js["meshes"][n["mesh"]].get("primitives", []):
                pos = read_accessor(js, buf, prim["attributes"]["POSITION"]).astype(np.float64)
                pos_w = pos @ m[:3, :3].T + m[:3, 3]
                cnt = len(pos)
                if "indices" in prim:
                    idx_acc = js["accessors"][prim["indices"]]
                    tris = idx_acc["count"] // 3
                else:
                    tris = cnt // 3
                stats["triangles"] += tris
                stats["vertices"] += cnt
                stats["primitives"] += 1
                stats["min"] = np.minimum(stats["min"], pos_w.min(axis=0))
                stats["max"] = np.maximum(stats["max"], pos_w.max(axis=0))
        for c in n.get("children", []):
            visit(c, m)

    for r in scene.get("nodes", []):
        visit(r, np.eye(4))
    return stats


def image_dims(blob, mime):
    if mime == "image/png":
        if blob[:8] != b"\x89PNG\r\n\x1a\n":
            raise ValueError("bad PNG signature")
        return struct.unpack(">II", blob[16:24])
    if mime == "image/jpeg":
        if blob[:2] != b"\xff\xd8":
            raise ValueError("bad JPEG signature")
        off = 2
        while off + 4 <= len(blob):
            if blob[off] != 0xFF:
                off += 1
                continue
            marker = blob[off + 1]
            if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
                off += 2
                continue
            seglen = struct.unpack(">H", blob[off + 2:off + 4])[0]
            if marker in (0xC0, 0xC1, 0xC2, 0xC3, 0xC5, 0xC6, 0xC7, 0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF):
                h, w = struct.unpack(">HH", blob[off + 5:off + 9])
                return w, h
            off += 2 + seglen
        raise ValueError("JPEG SOF not found")
    raise ValueError("unsupported mime %r" % mime)


def close_list(a, b, tol):
    if not isinstance(a, (list, tuple)) or not isinstance(b, (list, tuple)) or len(a) != len(b):
        return False
    return all(abs(float(x) - float(y)) <= tol for x, y in zip(a, b))


def validate_model(rec, prepared_root, errors, work=None):
    """Structural validation of one prepared GLB + manifest record. Returns audit dict."""
    rid = rec.get("id", "?")
    def err(msg):
        errors.append("[%s] %s" % (rid, msg))

    audit = {}
    req = [
        "id", "file", "pack", "sourceModel", "sourceFile", "license", "category", "subcategory",
        "rigType", "triangles", "vertices", "primitives", "joints", "attributes", "animations",
        "morphTargets", "materials", "textures", "bounds", "sourceBoundsHeight",
        "targetHeightMeters", "scaleApplied", "pivotMode", "glbBytes", "decimated",
        "sourceTriangles", "decimateRatio", "optimizations", "cpuBytesEstimate", "budget",
        "glbBytesVerified",
    ]
    missing_fields = [k for k in req if k not in rec]
    for k in missing_fields:
        err("manifest record missing field %r" % k)
    if missing_fields:
        return audit
    if not isinstance(rid, str) or not ID_RE.match(rid):
        err("id %r is not snake_case" % rid)
    if rec["pack"] not in EXPECTED_PACKS:
        err("unknown pack %r" % rec["pack"])
    if rec["subcategory"] not in EXPECTED_SUB:
        err("unknown subcategory %r" % rec["subcategory"])
    if rec["file"] != "%s/%s.glb" % (rec["subcategory"], rid):
        err("file %r does not match subcategory/id pattern" % rec["file"])
    if rec["category"] != "PROP":
        err("category %r != PROP" % rec["category"])
    if rec["rigType"] != "static":
        err("rigType %r != static" % rec["rigType"])
    if rec["license"] != "CC0-1.0":
        err("license %r != CC0-1.0" % rec["license"])
    if rec["joints"] is not None or rec["animations"] is not None or rec["morphTargets"] is not None:
        err("static prop carries joints/animations/morphTargets")
    if rec["pivotMode"] != "BOTTOM_CENTER":
        err("pivotMode %r != BOTTOM_CENTER" % rec["pivotMode"])
    if rec["targetHeightMeters"] is not None:
        err("targetHeightMeters must be null")
    if rec["decimated"] is not False or rec["decimateRatio"] is not None:
        err("unexpected decimation fields")
    if abs(float(rec["scaleApplied"]) - PACK_SCALE.get(rec["pack"], 1.0)) > 1e-9:
        err("scaleApplied %r != pack scale %r" % (rec["scaleApplied"], PACK_SCALE.get(rec["pack"])))
    if not rec["optimizations"]:
        err("optimizations list empty")
    if rec["sourceTriangles"] != rec["triangles"]:
        err("sourceTriangles %r != triangles %r" % (rec["sourceTriangles"], rec["triangles"]))

    path = os.path.join(prepared_root, rec["file"])
    if not os.path.isfile(path):
        err("file missing on disk")
        return audit
    file_size = os.path.getsize(path)
    if rec["glbBytes"] != file_size or rec["glbBytesVerified"] != file_size:
        err("glbBytes %r / verified %r != on-disk %d" % (rec["glbBytes"], rec["glbBytesVerified"], file_size))
    try:
        js, buf, total = read_glb(path)
    except Exception as exc:
        err("GLB parse error: %s" % exc)
        return audit

    # ---- document level -----------------------------------------------------------------
    if (js.get("asset") or {}).get("version") != "2.0":
        err("asset.version != 2.0")
    gen = (js.get("asset") or {}).get("generator", "")
    if "newpacks prep" not in gen:
        err("unexpected generator %r" % gen)
    for bad in ("extensionsUsed", "extensionsRequired", "skins", "animations", "cameras", "KHR_lights_punctual"):
        if bad in js:
            err("forbidden top-level key %r present" % bad)
    buffers = js.get("buffers") or []
    if len(buffers) != 1 or "uri" in buffers[0]:
        err("buffers must be a single embedded buffer without uri")
    if not buffers or buffers[0].get("byteLength") != len(buf):
        err("buffer byteLength %r != BIN chunk %d" % (buffers[0].get("byteLength") if buffers else None, len(buf)))
    if "buffers" in js and set(buffers[0].keys()) != {"byteLength"}:
        err("unexpected buffer keys %r" % sorted(buffers[0].keys()))
    scenes = js.get("scenes") or []
    if js.get("scene", 0) != 0 or len(scenes) != 1:
        err("expected single scene 0")
    nodes = js.get("nodes") or []
    if len(nodes) != 1:
        err("expected single root node, got %d" % len(nodes))
    else:
        n = nodes[0]
        extra = set(n.keys()) - {"name", "mesh"}
        if extra:
            err("root node has unexpected keys %r (transforms not allowed)" % sorted(extra))
        if n.get("mesh") != 0:
            err("root node must reference mesh 0")
    if scenes and scenes[0].get("nodes") != [0]:
        err("scene root nodes %r != [0]" % scenes[0].get("nodes"))
    meshes = js.get("meshes") or []
    if len(meshes) != 1:
        err("expected single mesh, got %d" % len(meshes))
        return audit
    mesh = meshes[0]

    # ---- views/accessors sanity -----------------------------------------------------------
    views = js.get("bufferViews") or []
    accs = js.get("accessors") or []
    for vi, v in enumerate(views):
        if set(v.keys()) - {"buffer", "byteOffset", "byteLength", "byteStride", "target"}:
            err("bufferView %d unexpected keys" % vi)
            break
        if v.get("buffer", 0) != 0:
            err("bufferView %d buffer != 0" % vi)
        off = v.get("byteOffset", 0)
        if off < 0 or v.get("byteLength", -1) < 0 or off + v.get("byteLength", 0) > len(buf):
            err("bufferView %d out of BIN bounds" % vi)
    for ai, a in enumerate(accs):
        extra = set(a.keys()) - {"bufferView", "byteOffset", "componentType", "count", "type", "min", "max", "normalized"}
        if extra:
            err("accessor %d unexpected keys %r" % (ai, sorted(extra)))
        if a.get("bufferView", -1) < 0 or a.get("bufferView", 0) >= len(views):
            err("accessor %d bad bufferView" % ai)
            continue
        view = views[a["bufferView"]]
        esize = np.dtype(COMP_DTYPE.get(a.get("componentType"), np.uint8)).itemsize * TYPE_NCOMP.get(a.get("type"), 1)
        needed = a.get("count", 0) * esize + a.get("byteOffset", 0)
        stride = view.get("byteStride")
        if stride is not None:
            needed = a.get("byteOffset", 0) + max(0, a.get("count", 1) - 1) * stride + esize
        if needed > view.get("byteLength", 0):
            err("accessor %d overflows its bufferView" % ai)

    # ---- materials -----------------------------------------------------------------------
    mats = js.get("materials") or []
    mmats = rec["materials"]
    if len(mats) != len(mmats):
        err("material count %d != manifest %d" % (len(mats), len(mmats)))
    for i, m in enumerate(mats):
        mm = mmats[i] if i < len(mmats) else None
        mname = m.get("name")
        if mm is None:
            err("material %r has no manifest entry" % mname)
            continue
        if mname != mm.get("name"):
            err("material %d name %r != manifest %r" % (i, mname, mm.get("name")))
        extra = set(m.keys()) - {"name", "doubleSided", "alphaMode", "pbrMetallicRoughness"}
        if extra:
            err("material %r unexpected keys %r" % (mname, sorted(extra)))
        if m.get("alphaMode") != "OPAQUE":
            err("material %r alphaMode %r != OPAQUE" % (mname, m.get("alphaMode")))
        if m.get("doubleSided") is not True:
            err("material %r doubleSided != true" % mname)
        pbr = m.get("pbrMetallicRoughness") or {}
        extra = set(pbr.keys()) - {"baseColorFactor", "baseColorTexture", "metallicFactor", "roughnessFactor"}
        if extra:
            err("material %r pbr unexpected keys %r" % (mname, sorted(extra)))
        metallic = pbr.get("metallicFactor")
        if not isinstance(metallic, (int, float)) or abs(float(metallic)) > 1e-9:
            err("material %r metallicFactor %r != 0" % (mname, metallic))
        if mm.get("metallic") != 0.0:
            err("manifest material %r metallic %r != 0" % (mname, mm.get("metallic")))
        if mm.get("alphaMode") != "OPAQUE":
            err("manifest material %r alphaMode != OPAQUE" % mname)
        bcf = pbr.get("baseColorFactor")
        if mm.get("texture") is None:
            if "baseColorTexture" in pbr:
                err("flat material %r has baseColorTexture" % mname)
            if not isinstance(bcf, (list, tuple)) or len(bcf) != 4:
                err("material %r baseColorFactor %r" % (mname, bcf))
                continue
            if abs(float(bcf[3]) - 1.0) > 1e-9 or any(not (0.0 <= float(c) <= 1.0) for c in bcf[:3]):
                err("material %r baseColorFactor out of range %r" % (mname, bcf))
            if not close_list(mm.get("baseColorSrgb"), bcf[:3], 2e-4):
                err("manifest material %r baseColorSrgb %r != GLB %r" % (mname, mm.get("baseColorSrgb"), bcf[:3]))
            lin = mm.get("baseColorLinear")
            if not isinstance(lin, (list, tuple)) or len(lin) != 3:
                err("manifest material %r baseColorLinear missing" % mname)
            else:
                exp = [round(srgb_encode(c), 4) for c in lin]
                if not close_list(mm.get("baseColorSrgb"), exp, 2e-3):
                    err("manifest material %r baseColorSrgb %r != srgb(linear %r)" % (mname, mm.get("baseColorSrgb"), exp))
            rough = pbr.get("roughnessFactor")
            if not isinstance(rough, (int, float)) or abs(float(rough) - float(mm.get("roughness", -1))) > 1e-4:
                err("material %r roughnessFactor %r != manifest %r" % (mname, rough, mm.get("roughness")))
            if not (0.0 <= float(mm.get("roughness", -1)) <= 1.0):
                err("manifest material %r roughness out of range" % mname)
        else:
            if "baseColorTexture" not in pbr:
                err("textured material %r lacks baseColorTexture" % mname)
            else:
                ref = pbr["baseColorTexture"]
                if set(ref.keys()) != {"index"}:
                    err("textured material %r baseColorTexture keys %r (only index 0 allowed)" % (mname, sorted(ref.keys())))
                if ref.get("index") != 0:
                    err("textured material %r baseColorTexture index %r != 0" % (mname, ref.get("index")))
            if not close_list(bcf, [1.0, 1.0, 1.0, 1.0], 1e-6):
                err("textured material %r baseColorFactor %r != [1,1,1,1]" % (mname, bcf))
            if abs(float(pbr.get("roughnessFactor", -1)) - 1.0) > 1e-6:
                err("textured material %r roughnessFactor %r != 1.0" % (mname, pbr.get("roughnessFactor")))
            if mm.get("baseColorSrgb") != [1.0, 1.0, 1.0] or mm.get("baseColorLinear") != [1.0, 1.0, 1.0]:
                err("manifest textured material %r base colours must be white" % mname)
            if abs(float(mm.get("roughness", -1)) - 1.0) > 1e-6:
                err("manifest textured material %r roughness != 1.0" % mname)

    # ---- textures/images -----------------------------------------------------------------
    texs = js.get("textures") or []
    images = js.get("images") or []
    samplers = js.get("samplers") or []
    mtexs = rec["textures"]
    tex_dims = []
    if not mtexs:
        if texs or images or samplers:
            err("GLB has textures/images/samplers but manifest textures is empty")
    else:
        for k in ("textures", "images", "samplers"):
            if k not in js:
                err("GLB missing %r block" % k)
        if len(images) != len(mtexs):
            err("image count %d != manifest textures %d" % (len(images), len(mtexs)))
        if len(texs) > len(images) or (texs and len(texs) != len(images)):
            err("texture/image count mismatch (%d/%d)" % (len(texs), len(images)))
        for i, mi in enumerate(images):
            mt = mtexs[i] if i < len(mtexs) else None
            if "uri" in mi:
                err("image %d uses external uri" % i)
            if mi.get("mimeType") != "image/jpeg":
                err("image %d mimeType %r != image/jpeg" % (i, mi.get("mimeType")))
            extra = set(mi.keys()) - {"name", "mimeType", "bufferView"}
            if extra:
                err("image %d unexpected keys %r" % (i, sorted(extra)))
            bv = mi.get("bufferView")
            if not isinstance(bv, int) or bv < 0 or bv >= len(views):
                err("image %d bad bufferView" % i)
                continue
            v = views[bv]
            blob = buf[v.get("byteOffset", 0):v.get("byteOffset", 0) + v["byteLength"]]
            try:
                w, h = image_dims(blob, mi.get("mimeType"))
            except Exception as exc:
                err("image %d decode error: %s" % (i, exc))
                continue
            tex_dims.append((w, h))
            if max(w, h) > MAX_TEXTURE_PX:
                err("image %d dims %dx%d exceed %d" % (i, w, h, MAX_TEXTURE_PX))
            if mt is None:
                continue
            if mi.get("name") != mt.get("name"):
                err("image %d name %r != manifest %r" % (i, mi.get("name"), mt.get("name")))
            if w != mt.get("width") or h != mt.get("height"):
                err("image %d dims %dx%d != manifest %rx%r" % (i, w, h, mt.get("width"), mt.get("height")))
            if len(blob) != mt.get("bytes"):
                err("image %d bytes %d != manifest %r" % (i, len(blob), mt.get("bytes")))
            if hashlib.sha256(blob).hexdigest() != mt.get("sha256"):
                err("image %d sha256 mismatch manifest" % i)
            if mt.get("format") != "jpg" or mt.get("alpha") is not False:
                err("manifest texture %d format/alpha mismatch" % i)
        for ti, t in enumerate(texs):
            if not isinstance(t.get("source"), int) or t["source"] >= len(images):
                err("texture %d bad source" % ti)
            if "sampler" in t:
                if not isinstance(t["sampler"], int) or t["sampler"] >= len(samplers):
                    err("texture %d bad sampler" % ti)
            if "name" in t and mtexs and t["name"] != mtexs[0].get("name"):
                err("texture %d name %r != manifest %r" % (ti, t.get("name"), mtexs[0].get("name")))
        for si, s in enumerate(samplers):
            if set(s.keys()) - {"magFilter", "minFilter", "wrapS", "wrapT"}:
                err("sampler %d unexpected keys" % si)
            for k, allowed in (("magFilter", (9728, 9729)), ("minFilter", (9728, 9729, 9984, 9985, 9986, 9987))):
                if k in s and s[k] not in allowed:
                    err("sampler %d bad %s %r" % (si, k, s[k]))
    if work:
        for mt in mtexs:
            if mt.get("name") == "colormap":
                wpath = os.path.join(work, "textures", "colormap.jpg")
                if os.path.isfile(wpath):
                    blob = open(wpath, "rb").read()
                    if hashlib.sha256(blob).hexdigest() != mt.get("sha256"):
                        err("colormap embedded sha256 != work/textures/colormap.jpg")

    # ---- mesh primitives -----------------------------------------------------------------
    prims = mesh.get("primitives") or []
    triangles = 0
    vertices = 0
    attrs_used = set()
    gmin = np.full(3, np.inf)
    gmax = np.full(3, -np.inf)
    for pi, prim in enumerate(prims):
        extra = set(prim.keys()) - {"attributes", "indices", "material", "mode"}
        if extra:
            err("primitive %d unexpected keys %r" % (pi, sorted(extra)))
        if prim.get("mode", 4) != 4:
            err("primitive %d mode %r != 4" % (pi, prim.get("mode")))
        attrs = prim.get("attributes") or {}
        if set(attrs.keys()) - ALLOWED_ATTRS:
            err("primitive %d disallowed attributes %r" % (pi, sorted(set(attrs.keys()) - ALLOWED_ATTRS)))
        for need in ("POSITION", "NORMAL"):
            if need not in attrs:
                err("primitive %d lacks %s" % (pi, need))
        if "POSITION" not in attrs or "NORMAL" not in attrs:
            continue
        mat_i = prim.get("material")
        if not isinstance(mat_i, int) or mat_i < 0 or mat_i >= len(mats):
            err("primitive %d bad material index %r" % (pi, mat_i))
            continue
        mat = mats[mat_i]
        mman = mmats[mat_i] if mat_i < len(mmats) else {}
        textured = mman.get("texture") is not None
        if textured and "TEXCOORD_0" not in attrs:
            err("primitive %d textured but lacks TEXCOORD_0" % pi)
        if not textured and "TEXCOORD_0" in attrs:
            err("primitive %d flat material but keeps TEXCOORD_0" % pi)
        attrs_used.update(attrs.keys())
        pos_a = accs[attrs["POSITION"]]
        if (pos_a.get("componentType"), pos_a.get("type")) != (5126, "VEC3"):
            err("primitive %d POSITION accessor type mismatch" % pi)
        if "min" not in pos_a or "max" not in pos_a:
            err("primitive %d POSITION accessor lacks min/max" % pi)
        for av in (attrs["POSITION"], attrs["NORMAL"]):
            if views[accs[av]["bufferView"]].get("target") != ARRAY_BUFFER:
                err("primitive %d attribute accessor %d view target != 34962" % (pi, av))
        pos = read_accessor(js, buf, attrs["POSITION"]).astype(np.float64)
        nrm = read_accessor(js, buf, attrs["NORMAL"]).astype(np.float64)
        if len(pos) == 0:
            err("primitive %d has 0 vertices" % pi)
            continue
        if not np.all(np.isfinite(pos)):
            err("primitive %d POSITION non-finite" % pi)
        if "min" in pos_a and "max" in pos_a:
            if not close_list(pos_a["min"], [float(x) for x in pos.min(axis=0)], 1e-5):
                err("primitive %d POSITION accessor min mismatch" % pi)
            if not close_list(pos_a["max"], [float(x) for x in pos.max(axis=0)], 1e-5):
                err("primitive %d POSITION accessor max mismatch" % pi)
        nrm_a = accs[attrs["NORMAL"]]
        if (nrm_a.get("componentType"), nrm_a.get("type")) != (5126, "VEC3"):
            err("primitive %d NORMAL accessor type mismatch" % pi)
        if nrm.shape != pos.shape:
            err("primitive %d NORMAL shape mismatch" % pi)
        else:
            if not np.all(np.isfinite(nrm)):
                err("primitive %d NORMAL non-finite" % pi)
            else:
                ln = np.linalg.norm(nrm, axis=1)
                if float(ln.min()) < 0.98 or float(ln.max()) > 1.02:
                    err("primitive %d NORMAL length out of range %.3f..%.3f" % (pi, float(ln.min()), float(ln.max())))
        if "TEXCOORD_0" in attrs:
            uv_a = accs[attrs["TEXCOORD_0"]]
            if (uv_a.get("componentType"), uv_a.get("type")) != (5126, "VEC2"):
                err("primitive %d TEXCOORD_0 accessor type mismatch" % pi)
            uv = read_accessor(js, buf, attrs["TEXCOORD_0"])
            if uv.shape != (len(pos), 2):
                err("primitive %d TEXCOORD_0 shape mismatch" % pi)
            elif not np.all(np.isfinite(uv)):
                err("primitive %d TEXCOORD_0 non-finite" % pi)
            elif not (np.abs(uv[:, 0]).max() > 1e-5 or np.abs(uv[:, 1]).max() > 1e-5):
                err("primitive %d TEXCOORD_0 all zero" % pi)
        if "indices" not in prim:
            err("primitive %d lacks indices" % pi)
            continue
        idx_acc = accs[prim["indices"]]
        if idx_acc.get("componentType") not in (5123, 5125) or idx_acc.get("type") != "SCALAR":
            err("primitive %d bad index accessor type" % pi)
        if views[idx_acc["bufferView"]].get("target") != ELEMENT_ARRAY_BUFFER:
            err("primitive %d index view target != 34963" % pi)
        idx = read_accessor(js, buf, prim["indices"]).reshape(-1)
        if len(idx) == 0 or len(idx) % 3 != 0:
            err("primitive %d bad index count %d" % (pi, len(idx)))
        if int(idx.max()) >= len(pos) or int(idx.min()) < 0:
            err("primitive %d index out of range" % pi)
        triangles += len(idx) // 3
        vertices += len(pos)
        gmin = np.minimum(gmin, pos.min(axis=0))
        gmax = np.maximum(gmax, pos.max(axis=0))

    if triangles != rec["triangles"]:
        err("triangles %d != manifest %r" % (triangles, rec["triangles"]))
    if vertices != rec["vertices"]:
        err("vertices %d != manifest %r" % (vertices, rec["vertices"]))
    if len(prims) != rec["primitives"]:
        err("primitives %d != manifest %r" % (len(prims), rec["primitives"]))
    if sorted(attrs_used) != sorted(rec["attributes"] or []):
        err("attributes %r != manifest %r" % (sorted(attrs_used), rec["attributes"]))
    if triangles > MAX_TRIANGLES:
        err("triangle budget exceeded: %d > %d" % (triangles, MAX_TRIANGLES))

    # ---- bounds / grounding ---------------------------------------------------------------
    bounds = rec["bounds"]
    size = gmax - gmin
    if not close_list(bounds.get("min"), [round(float(x), 4) for x in gmin], 1.1e-3):
        err("bounds.min %r != GLB %r" % (bounds.get("min"), [round(float(x), 4) for x in gmin]))
    if not close_list(bounds.get("max"), [round(float(x), 4) for x in gmax], 1.1e-3):
        err("bounds.max %r != GLB %r" % (bounds.get("max"), [round(float(x), 4) for x in gmax]))
    if not close_list(bounds.get("size"), [round(float(x), 4) for x in size], 1.1e-3):
        err("bounds.size %r != GLB %r" % (bounds.get("size"), [round(float(x), 4) for x in size]))
    if abs(float(gmin[1])) > 0.002:
        err("BOTTOM_CENTER not grounded: minY %.5f" % float(gmin[1]))
    if abs((gmin[0] + gmax[0]) * 0.5) > 0.002:
        err("BOTTOM_CENTER X not centred: %.5f" % float((gmin[0] + gmax[0]) * 0.5))
    if abs((gmin[2] + gmax[2]) * 0.5) > 0.002:
        err("BOTTOM_CENTER Z not centred: %.5f" % float((gmin[2] + gmax[2]) * 0.5))
    if bool(np.all(size < 0.005)) or bool(np.any(size <= 0.0)):
        err("DEGENERATE_BOUNDS size %r" % [round(float(x), 5) for x in size])

    # ---- budget ------------------------------------------------------------------------------
    cpu = triangles * 3 * 72 + sum(w * h * 4 for w, h in tex_dims)
    if cpu != rec["cpuBytesEstimate"]:
        err("cpuBytesEstimate %r != %d" % (rec["cpuBytesEstimate"], cpu))
    if cpu > MAX_CPU_BYTES:
        err("cpu budget exceeded: %d > %d" % (cpu, MAX_CPU_BYTES))
    budget = rec["budget"] or {}
    exp_b = {"maxTriangles": MAX_TRIANGLES, "maxTexturePx": MAX_TEXTURE_PX, "maxCpuBytes": MAX_CPU_BYTES, "category": "PROP"}
    for k, v in exp_b.items():
        if budget.get(k) != v:
            err("budget.%s %r != %r" % (k, budget.get(k), v))
    fits = bool(triangles <= MAX_TRIANGLES and cpu <= MAX_CPU_BYTES and all(max(w, h) <= MAX_TEXTURE_PX for w, h in tex_dims))
    if budget.get("fits") is not True or not fits:
        err("budget.fits %r (computed %r)" % (budget.get("fits"), fits))

    audit.update({
        "id": rid, "file": rec["file"], "pack": rec["pack"], "subcategory": rec["subcategory"],
        "triangles": triangles, "vertices": vertices, "primitives": len(prims),
        "glbBytes": file_size, "cpuBytesEstimate": cpu, "textured": bool(mtexs),
        "textureBytes": sum(t.get("bytes", 0) for t in mtexs), "textures": len(mtexs),
        "bounds": {"min": [float(x) for x in gmin], "max": [float(x) for x in gmax],
                   "size": [float(x) for x in size]},
        "height": float(size[1]),
        "materials": [{"name": m.get("name"), "texture": m.get("texture")} for m in mmats],
    })
    return audit


def cross_check_source(rec, audit, extract, work, errors):
    rid = rec["id"]
    def err(msg):
        errors.append("[%s] source %s" % (rid, msg))
    src_path = os.path.join(extract, rec["sourceFile"])
    if not os.path.isfile(src_path):
        err("missing source file %s" % rec["sourceFile"])
        return
    if rec["pack"] == "ultimate_food":
        sglb = os.path.join(work, "blender", "ultimate_food", rec["sourceModel"] + ".glb")
        if not os.path.isfile(sglb):
            err("missing Blender export %s" % sglb)
            return
        src_path = sglb
    try:
        sjs, sbuf, _ = read_glb(src_path)
    except Exception as exc:
        err("source GLB parse error: %s" % exc)
        return
    stats = scene_geometry_stats(sjs, sbuf)
    if stats["triangles"] != rec["triangles"]:
        err("triangles %d != source %d" % (rec["triangles"], stats["triangles"]))
    if stats["vertices"] != rec["vertices"]:
        err("vertices %d != source %d" % (rec["vertices"], stats["vertices"]))
    if stats["primitives"] != rec["primitives"]:
        err("primitives %d != source %d" % (rec["primitives"], stats["primitives"]))
    src_size = stats["max"] - stats["min"]
    scale = float(rec["scaleApplied"])
    exp_size = [round(float(x * scale), 4) for x in src_size]
    if not close_list(rec["bounds"]["size"], exp_size, 2.0e-3):
        err("bounds.size %r != source size x scale %r" % (rec["bounds"]["size"], exp_size))
    if abs(float(rec["sourceBoundsHeight"]) - float(src_size[1])) > 1e-3:
        err("sourceBoundsHeight %r != source %.5f" % (rec["sourceBoundsHeight"], float(src_size[1])))

    # material colours: compare by manifest material name against used source materials
    used_src_mats = []
    nodes = sjs.get("nodes", [])
    scene = (sjs.get("scenes") or [{}])[sjs.get("scene", 0)]
    def visit(i):
        n = nodes[i]
        if "mesh" in n:
            for prim in sjs["meshes"][n["mesh"]].get("primitives", []):
                if "material" in prim and prim["material"] not in used_src_mats:
                    used_src_mats.append(prim["material"])
        for c in n.get("children", []):
            visit(c)
    for r in scene.get("nodes", []):
        visit(r)
    if len(used_src_mats) != len(rec["materials"]):
        err("material count %d != source used materials %d" % (len(rec["materials"]), len(used_src_mats)))
        return
    used_names = set()
    for smi, mm in zip(used_src_mats, rec["materials"]):
        sm = sjs["materials"][smi]
        sname = sm.get("name") or ("material_%d" % smi)
        if sname in used_names:
            continue
        used_names.add(sname)
        pbr = sm.get("pbrMetallicRoughness") or {}
        if "baseColorTexture" in pbr:
            if mm.get("texture") is None:
                err("source material %r is textured but prepared is flat" % sname)
            continue
        if mm.get("texture") is not None:
            err("source material %r is flat but prepared is textured" % sname)
            continue
        lin = [float(x) for x in (pbr.get("baseColorFactor") or [1.0, 1.0, 1.0, 1.0])[:3]]
        if not close_list(mm.get("baseColorLinear"), lin, 6e-4):
            err("material %r linear %r != source %r" % (mm.get("name"), mm.get("baseColorLinear"), [round(x, 4) for x in lin]))
        srough = float(pbr.get("roughnessFactor", 1.0))
        if abs(float(mm.get("roughness", -1)) - srough) > 1e-4:
            err("material %r roughness %r != source %r" % (mm.get("name"), mm.get("roughness"), srough))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--prepared", required=True)
    ap.add_argument("--extract")
    ap.add_argument("--work")
    ap.add_argument("--report")
    args = ap.parse_args()

    prepared = args.prepared
    report_path = args.report or os.path.join(prepared, "VERIFY_REPORT.txt")
    errors = []
    manifest_path = os.path.join(prepared, "manifest.json")
    if not os.path.isfile(manifest_path):
        raise SystemExit("manifest missing: %s" % manifest_path)
    with open(manifest_path, encoding="utf-8") as fh:
        manifest = json.load(fh)
    records = manifest.get("models") or []
    print("verify: manifest records=%d" % len(records))

    # ---- global checks ---------------------------------------------------------------------
    if manifest.get("phase") != "faz1":
        errors.append("manifest phase %r != faz1" % manifest.get("phase"))
    if manifest.get("licenses") != {"ultimate_food": "CC0-1.0", "kenney_food_kit": "CC0-1.0"}:
        errors.append("manifest licenses unexpected: %r" % manifest.get("licenses"))
    ids = [r.get("id") for r in records]
    files = [r.get("file") for r in records]
    if len(set(ids)) != len(ids):
        errors.append("duplicate ids in manifest")
    if len(set(files)) != len(files):
        errors.append("duplicate files in manifest")
    disk_glbs = set()
    for area in ("food", "kitchen"):
        d = os.path.join(prepared, area)
        if os.path.isdir(d):
            for f in os.listdir(d):
                if f.lower().endswith(".glb"):
                    disk_glbs.add("%s/%s" % (area, f))
    if disk_glbs != set(files):
        missing = sorted(set(files) - disk_glbs)
        extra = sorted(disk_glbs - set(files))
        if missing:
            errors.append("manifest files missing on disk: %d (e.g. %s)" % (len(missing), missing[0]))
        if extra:
            errors.append("extra GLB files on disk not in manifest: %d (e.g. %s)" % (len(extra), extra[0]))
    packs = {}
    subcats = {}
    for r in records:
        packs[r.get("pack")] = packs.get(r.get("pack"), 0) + 1
        subcats[r.get("subcategory")] = subcats.get(r.get("subcategory"), 0) + 1
    if packs != EXPECTED_PACKS:
        errors.append("pack counts %r != expected %r" % (packs, EXPECTED_PACKS))
    if subcats != EXPECTED_SUB:
        errors.append("subcategory counts %r != expected %r" % (subcats, EXPECTED_SUB))
    if manifest.get("packs") != packs:
        errors.append("manifest.packs %r != computed %r" % (manifest.get("packs"), packs))
    if manifest.get("renamedIds", {}).get("collisions") is None or len(manifest.get("renamedIds", {}).get("collisions", [])) != 26:
        errors.append("renamedIds.collisions should list 26 collisions")
    else:
        coll = manifest["renamedIds"]["collisions"]
        for c in coll:
            for p, pref in manifest["renamedIds"].get("prefixes", {}).items():
                want = "%s_%s" % (pref, c)
                if want not in ids:
                    errors.append("collision id %s missing from manifest" % want)
    # licenses
    lic_dir = os.path.join(prepared, "licenses")
    for p in EXPECTED_PACKS:
        lp = os.path.join(lic_dir, p + "_License.txt")
        if not os.path.isfile(lp):
            errors.append("license file missing: licenses/%s_License.txt" % p)
        elif "CC0" not in open(lp, encoding="utf-8").read().upper():
            errors.append("license file %s does not mention CC0" % lp)

    # ---- per-model checks -------------------------------------------------------------------
    audits = {}
    for rec in records:
        audit = validate_model(rec, prepared, errors, work=args.work if args.extract else None)
        if audit:
            audits[rec["id"]] = audit
            if args.extract and args.work:
                cross_check_source(rec, audit, args.extract, args.work, errors)

    # ---- totals consistency ------------------------------------------------------------------
    totals = manifest.get("totals") or {}
    txt = {k: len(audits) for k in ("x",)}
    if audits:
        calc = {
            "models": len(audits),
            "glbBytes": sum(a["glbBytes"] for a in audits.values()),
            "triangles": sum(a["triangles"] for a in audits.values()),
            "vertices": sum(a["vertices"] for a in audits.values()),
            "texturedModels": sum(1 for a in audits.values() if a["textured"]),
            "embeddedTextures": sum(a["textures"] for a in audits.values()),
            "embeddedTextureBytes": sum(a["textureBytes"] for a in audits.values()),
            "decimatedModels": 0,
        }
        for k, v in calc.items():
            if totals.get(k) != v:
                errors.append("totals.%s %r != recomputed %r" % (k, totals.get(k), v))
        if totals.get("subcategories") != subcats:
            errors.append("totals.subcategories %r != %r" % (totals.get("subcategories"), subcats))
        if totals.get("categories") != {"PROP": len(audits)}:
            errors.append("totals.categories unexpected %r" % (totals.get("categories"),))
        uniq = len({(t.get("name"), t.get("sha256")) for r in records for t in r.get("textures", [])})
        if totals.get("uniqueTextures") != uniq:
            errors.append("totals.uniqueTextures %r != %d" % (totals.get("uniqueTextures"), uniq))

    # ---- report ------------------------------------------------------------------------------
    lines = []
    lines.append("Avlu new model packs (faz1) prepared verification")
    lines.append("root: model_sources/prepared_packs_2026_12/")
    lines.append("phase: %s" % manifest.get("phase"))
    found = len(disk_glbs)
    lines.append("GLBs: %d expected, %d found, %d validated" % (len(records), found, len(audits)))
    lines.append("bytes: %d" % sum(a["glbBytes"] for a in audits.values()))
    lines.append("licenses: 2/2 CC0 1.0 texts under licenses/")
    for area in sorted(subcats):
        sub = [a for a in audits.values() if a["subcategory"] == area]
        if not sub:
            continue
        lines.append("  %-18s %4d models %10d B  maxTris=%5d  maxCpu=%8d  maxHeight=%.3f" % (
            area, len(sub), sum(a["glbBytes"] for a in sub), max(a["triangles"] for a in sub),
            max(a["cpuBytesEstimate"] for a in sub), max(a["height"] for a in sub)))
    for pack in sorted(packs):
        sub = [a for a in audits.values() if a["pack"] == pack]
        lines.append("  pack %-13s %4d models %10d B  tris=%6d  textured=%d" % (
            pack, len(sub), sum(a["glbBytes"] for a in sub), sum(a["triangles"] for a in sub),
            sum(1 for a in sub if a["textured"])))
    tex_models = [a for a in audits.values() if a["textured"]]
    if tex_models:
        names = sorted({t.get("name") for r in records for t in r.get("textures", [])})
        shas = sorted({t.get("sha256") for r in records for t in r.get("textures", [])})
        dims = sorted({(t.get("width"), t.get("height")) for r in records for t in r.get("textures", [])})
        lines.append("textures: %d embedded JPEG maps across %d models, %d bytes (%s %s, %d unique, sha256 %s)" % (
            sum(a["textures"] for a in audits.values()), len(tex_models),
            sum(a["textureBytes"] for a in audits.values()), ",".join(names),
            "x".join(str(x) for d in dims for x in d), len(shas), ",".join(s[:12] for s in shas)))
    flat = sum(1 for r in records for m in r.get("materials", []) if m.get("texture") is None)
    textd = sum(1 for r in records for m in r.get("materials", []) if m.get("texture") is not None)
    lines.append("materials: %d flat + %d textured across %d models (OPAQUE, metallic 0, doubleSided true)" % (
        flat, textd, len(audits)))
    if audits:
        lines.append("budget: max triangles %d, max texture %d px, max CPU %d; %d/%d fit (max tris=%d, max cpu=%d)" % (
            MAX_TRIANGLES, MAX_TEXTURE_PX, MAX_CPU_BYTES,
            sum(1 for r in records if r.get("budget", {}).get("fits") is True), len(records),
            max(a["triangles"] for a in audits.values()), max(a["cpuBytesEstimate"] for a in audits.values())))
        heights = [a["height"] for a in audits.values()]
        lines.append("bounds: BOTTOM_CENTER grounded minY=0, XZ centred; heights %.3f..%.3f m" % (min(heights), max(heights)))
    if args.extract and args.work:
        lines.append("source cross-check: %d/%d models vs source (triangles, vertices, primitives, material colours, bounds)" % (
            len(audits), len(records)))
    lines.append("collisions: 26 names prefixed uf_/kf_ in both packs")
    lines.append("ERRORS: %d" % len(errors))
    for e in errors:
        lines.append("  ERROR " + e)
    report = "\n".join(lines) + "\n"
    with open(report_path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(report)
    print("verify: validated=%d errors=%d report=%s" % (len(audits), len(errors), report_path))
    if errors:
        for e in errors[:40]:
            print("  ERROR " + e)
        if len(errors) > 40:
            print("  ... %d more errors in report" % (len(errors) - 40))
        sys.exit(1)


if __name__ == "__main__":
    main()
