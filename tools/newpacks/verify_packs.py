#!/usr/bin/env python3
"""Avlu new model packs - independent verifier for prepared static GLBs (Phase 1 + Phase 2).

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
FANTASY_PACK = "fantasy_props_megakit"
EXPECTED_PACKS = {
    # faz1
    "ultimate_food": 103, "kenney_food_kit": 200, "cooking_assets": 130,
    # faz2
    "ultimate_house_interior": 122, "ultimate_furniture": 20, "furniture": 23,
    "farm_buildings": 13, "medieval_village": 44, FANTASY_PACK: 94,
    "outdoor_decorations": 52, "survival_kit": 43, "survival_pack": 32,
}
EXPECTED_SUB = {"food": 236, "kitchen": 197, "furniture": 43, "bathroom": 11,
                "interior": 111, "buildings": 23, "decor": 52, "props": 203}
PACK_SCALE = {"ultimate_food": 0.1, "kenney_food_kit": 1.0, "cooking_assets": 0.05,
              "ultimate_house_interior": 0.5, "ultimate_furniture": 0.5, "furniture": 1.0,
              "farm_buildings": 1.0, "medieval_village": 1.0, FANTASY_PACK: 1.0,
              "outdoor_decorations": 1.0, "survival_kit": 3.0, "survival_pack": 0.15}
# ultimate_furniture small items already sit at metre scale (per-file x1.0 override).
UF_SCALE_ONE = {"chair", "desk", "night_stand", "office_chair", "stool", "table", "table2"}
PACK_LICENSE = {
    "ultimate_food": "CC0-1.0",
    "kenney_food_kit": "CC0-1.0",
    "cooking_assets": "unverified",
    "ultimate_house_interior": "CC0-1.0",
    "ultimate_furniture": "CC0-1.0",
    "furniture": "unverified",
    "farm_buildings": "CC0-1.0",
    "medieval_village": "CC0-1.0",
    FANTASY_PACK: "CC0-1.0",
    "outdoor_decorations": "unverified",
    "survival_kit": "unverified",
    "survival_pack": "unverified",
}
PENDING_LICENSE_PACKS = ("cooking_assets", "furniture", "outdoor_decorations",
                         "survival_kit", "survival_pack")
# renamedIds.phase1 (faz1 contract, unchanged)
EXPECTED_COLLISIONS = 37
EXPECTED_LEGACY_COLLISIONS = 26
EXPECTED_NEW_COLLISIONS = 11
# renamedIds.phase2 (faz2 contract)
EXPECTED_COLLISIONS2 = 32
EXPECTED_NEWVNEW2 = 24
EXPECTED_NEWVSEXISTING2 = 11
EXPECTED_EXCLUDED2 = 1  # Drawer_4 empty scene
EXPECTED_DECIMATED = 2
TEXTURE_RULES = {
    "colormap": {"format": "jpg", "mimeType": "image/jpeg", "dims": (512, 512)},
    "cook_ramp": {"format": "png", "mimeType": "image/png", "dims": (256, 1)},
    "fpm_metal": {"format": "jpg", "mimeType": "image/jpeg", "dims": (512, 512)},
    "fpm_furniture": {"format": "jpg", "mimeType": "image/jpeg", "dims": (512, 512)},
    "fpm_props": {"format": "jpg", "mimeType": "image/jpeg", "dims": (512, 512)},
    "fpm_cloth": {"format": "jpg", "mimeType": "image/jpeg", "dims": (512, 512)},
    "fpm_page": {"format": "jpg", "mimeType": "image/jpeg", "dims": (512, 512)},
}
FPM_TEX_NAMES = ("fpm_metal", "fpm_furniture", "fpm_props", "fpm_cloth", "fpm_page")
EXPECTED_SAMPLERS = {
    "colormap": {"magFilter": 9728, "minFilter": 9984},
    "cook_ramp": {"magFilter": 9729, "minFilter": 9729, "wrapS": 10497, "wrapT": 10497},
    "fpm_metal": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_furniture": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_props": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_cloth": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_page": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
}
ID_RE = re.compile(r"^[a-z][a-z0-9_]*$")
# blend packs: prepared record -> (extract-relative source blend dir, work blender dir)
BLEND_WORK_DIRS = {
    "ultimate_house_interior": "ultimate_house_interior",
    "ultimate_furniture": "ultimate_furniture",
    "furniture": "furniture",
    "farm_buildings": "farm_buildings",
}


def snake(name):
    s = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name)
    s = re.sub(r"[^A-Za-z0-9]+", "_", s)
    s = re.sub(r"_+", "_", s).strip("_").lower()
    return s


def expected_scale(rec):
    """Per-file scale rules on top of PACK_SCALE (must mirror prepare_packs.scale_faz2)."""
    pack = rec["pack"]
    if pack == "ultimate_furniture" and snake(rec["sourceModel"]) in UF_SCALE_ONE:
        return 1.0
    if pack == "medieval_village" and rec["subcategory"] == "props":
        return 3.0
    return PACK_SCALE[pack]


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
    if rec["license"] != PACK_LICENSE.get(rec["pack"]):
        err("license %r != %r for pack %r" % (rec["license"], PACK_LICENSE.get(rec["pack"]), rec["pack"]))
    if rec["joints"] is not None or rec["animations"] is not None or rec["morphTargets"] is not None:
        err("static prop carries joints/animations/morphTargets")
    if rec["pivotMode"] != "BOTTOM_CENTER":
        err("pivotMode %r != BOTTOM_CENTER" % rec["pivotMode"])
    if rec["targetHeightMeters"] is not None:
        err("targetHeightMeters must be null")
    dec = rec["decimated"]
    if not isinstance(dec, bool):
        err("decimated must be a bool, got %r" % (dec,))
    elif dec:
        if not isinstance(rec["decimateRatio"], (int, float)):
            err("decimated model lacks numeric decimateRatio")
        elif rec["sourceTriangles"] > 0:
            exp_r = round(float(rec["triangles"]) / float(rec["sourceTriangles"]), 4)
            if abs(float(rec["decimateRatio"]) - exp_r) > 2e-4:
                err("decimateRatio %r != triangles/sourceTriangles %r" % (rec["decimateRatio"], exp_r))
        if rec["sourceTriangles"] <= rec["triangles"]:
            err("decimated sourceTriangles %r <= triangles %r" % (rec["sourceTriangles"], rec["triangles"]))
        if rec["sourceTriangles"] <= MAX_TRIANGLES:
            err("decimated model sourceTriangles %r <= %d threshold" % (rec["sourceTriangles"], MAX_TRIANGLES))
        if rec["pack"] != "cooking_assets":
            err("unexpected decimation for pack %r" % rec["pack"])
    else:
        if rec["decimateRatio"] is not None:
            err("non-decimated model has decimateRatio %r" % (rec["decimateRatio"],))
        if rec["sourceTriangles"] != rec["triangles"]:
            err("sourceTriangles %r != triangles %r" % (rec["sourceTriangles"], rec["triangles"]))
    if abs(float(rec["scaleApplied"]) - expected_scale(rec)) > 1e-9:
        err("scaleApplied %r != expected scale %r for pack %r" % (
            rec["scaleApplied"], expected_scale(rec), rec["pack"]))
    if not rec["optimizations"]:
        err("optimizations list empty")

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
                    err("textured material %r baseColorTexture keys %r (only index allowed)" % (mname, sorted(ref.keys())))
                tidx = ref.get("index")
                glb_texs = js.get("textures") or []
                if not isinstance(tidx, int) or tidx < 0 or tidx >= len(glb_texs):
                    err("textured material %r baseColorTexture index %r out of range (%d textures)" % (
                        mname, tidx, len(glb_texs)))
                elif mm.get("texture") != glb_texs[tidx].get("name"):
                    err("textured material %r texture %r != GLB texture %d name %r" % (
                        mname, mm.get("texture"), tidx, glb_texs[tidx].get("name")))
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
    allowed_tex = {
        "ultimate_food": (), "kenney_food_kit": ("colormap",), "cooking_assets": ("cook_ramp",),
        "ultimate_house_interior": (), "ultimate_furniture": (), "furniture": (),
        "farm_buildings": (), "medieval_village": (), FANTASY_PACK: FPM_TEX_NAMES,
        "outdoor_decorations": (), "survival_kit": (), "survival_pack": (),
    }.get(rec["pack"])
    if allowed_tex is not None:
        for t in mtexs:
            if t.get("name") not in allowed_tex:
                err("pack %s has unexpected texture %r" % (rec["pack"], t.get("name")))
        if rec["pack"] == "kenney_food_kit" and [t.get("name") for t in mtexs] != ["colormap"]:
            err("kenney_food_kit model must embed exactly one colormap")
        if rec["pack"] == FANTASY_PACK:
            fpm_names = [t.get("name") for t in mtexs]
            if len(set(fpm_names)) != len(fpm_names):
                err("%s model embeds duplicate texture names %r" % (FANTASY_PACK, fpm_names))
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
            if mi.get("mimeType") not in ("image/jpeg", "image/png"):
                err("image %d mimeType %r unsupported" % (i, mi.get("mimeType")))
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
            rule = TEXTURE_RULES.get(mt.get("name"))
            if rule is None:
                err("manifest texture name %r is not a known prepared texture" % mt.get("name"))
            else:
                if mi.get("mimeType") != rule["mimeType"]:
                    err("image %d mimeType %r != %s for %s" % (i, mi.get("mimeType"), rule["mimeType"], mt.get("name")))
                if (w, h) != rule["dims"]:
                    err("image %d dims %dx%d != %r for %s" % (i, w, h, rule["dims"], mt.get("name")))
                if mt.get("format") != rule["format"]:
                    err("manifest texture %s format %r != %r" % (mt.get("name"), mt.get("format"), rule["format"]))
            if mt.get("alpha") is not False:
                err("manifest texture %d alpha mismatch" % i)
        for ti, t in enumerate(texs):
            if not isinstance(t.get("source"), int) or t["source"] >= len(images):
                err("texture %d bad source" % ti)
            if t.get("sampler") != ti:
                err("texture %d sampler index %r != %d" % (ti, t.get("sampler"), ti))
            if "name" in t and ti < len(mtexs) and t["name"] != mtexs[ti].get("name"):
                err("texture %d name %r != manifest %r" % (ti, t.get("name"), mtexs[ti].get("name")))
        for si, s in enumerate(samplers):
            if set(s.keys()) - {"magFilter", "minFilter", "wrapS", "wrapT"}:
                err("sampler %d unexpected keys" % si)
            for k, allowed in (("magFilter", (9728, 9729)), ("minFilter", (9728, 9729, 9984, 9985, 9986, 9987))):
                if k in s and s[k] not in allowed:
                    err("sampler %d bad %s %r" % (si, k, s[k]))
        for ti, mt in enumerate(mtexs):
            exp_s = EXPECTED_SAMPLERS.get(mt.get("name"))
            if exp_s is not None and ti < len(samplers) and samplers[ti] != exp_s:
                err("sampler %d %r != expected %r for %s" % (ti, samplers[ti], exp_s, mt.get("name")))
    if work:
        for mt in mtexs:
            wpath = None
            tname = mt.get("name")
            if tname == "colormap":
                wpath = os.path.join(work, "textures", "colormap.jpg")
            elif tname == "cook_ramp":
                wpath = os.path.join(work, "textures", "cook_ramp.png")
            elif tname in FPM_TEX_NAMES:
                wpath = os.path.join(work, "textures", tname + ".jpg")
            if wpath and os.path.isfile(wpath):
                blob = open(wpath, "rb").read()
                if hashlib.sha256(blob).hexdigest() != mt.get("sha256"):
                    err("%s embedded sha256 != %s" % (tname, wpath))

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
        allowed_attrs = ALLOWED_ATTRS | ({"COLOR_0"} if rec["pack"] == FANTASY_PACK else set())
        if set(attrs.keys()) - allowed_attrs:
            err("primitive %d disallowed attributes %r" % (pi, sorted(set(attrs.keys()) - allowed_attrs)))
        if rec["pack"] != FANTASY_PACK and "COLOR_0" in attrs:
            err("primitive %d COLOR_0 outside %s" % (pi, FANTASY_PACK))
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
        for av in (attrs["POSITION"], attrs["NORMAL"]) + ((attrs["COLOR_0"],) if "COLOR_0" in attrs else ()):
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
        if "COLOR_0" in attrs:
            c0_a = accs[attrs["COLOR_0"]]
            if (c0_a.get("componentType"), c0_a.get("type")) != (5126, "VEC4"):
                err("primitive %d COLOR_0 accessor type mismatch" % pi)
            c0 = read_accessor(js, buf, attrs["COLOR_0"])
            if c0.shape != (len(pos), 4):
                err("primitive %d COLOR_0 shape mismatch" % pi)
            elif not np.all(np.isfinite(c0)):
                err("primitive %d COLOR_0 non-finite" % pi)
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
        "decimated": bool(rec.get("decimated")),
        "materials": [{"name": m.get("name"), "texture": m.get("texture")} for m in mmats],
    })
    return audit


def read_gltf_files(path):
    """Load an external-buffer glTF (fantasy source) as (js, bin_bytes)."""
    js = json.load(open(path, encoding="utf-8"))
    bufs = js.get("buffers") or []
    if len(bufs) != 1:
        raise ValueError("expected single buffer in %s, got %d" % (path, len(bufs)))
    uri = bufs[0].get("uri")
    if not uri or uri.startswith("data:"):
        raise ValueError("gltf buffer without file uri: %s" % path)
    bpath = os.path.join(os.path.dirname(path), uri.replace("\\", "/"))
    if not os.path.isfile(bpath):
        raise ValueError("gltf buffer missing: %s" % bpath)
    blob = open(bpath, "rb").read()
    if len(blob) < bufs[0].get("byteLength", len(blob)):
        raise ValueError("gltf buffer shorter than declared byteLength")
    return js, blob


def cross_check_source(rec, audit, extract, work, errors):
    rid = rec["id"]
    def err(msg):
        errors.append("[%s] source %s" % (rid, msg))
    src_path = os.path.join(extract, rec["sourceFile"])
    if not os.path.isfile(src_path):
        err("missing source file %s" % rec["sourceFile"])
        return
    work_dir = BLEND_WORK_DIRS.get(rec["pack"])
    if rec["pack"] == "ultimate_food":
        work_dir = "ultimate_food"
    elif rec["pack"] == "medieval_village":
        work_dir = ("medieval_village_buildings" if rec["subcategory"] == "buildings"
                    else "medieval_village_props")
    if work_dir:
        sglb = os.path.join(work, "blender", work_dir, rec["sourceModel"] + ".glb")
        if not os.path.isfile(sglb):
            err("missing Blender export %s" % sglb)
            return
        src_path = sglb
    elif rec["pack"] == "cooking_assets" and rec.get("decimated"):
        sglb = os.path.join(work, "decimated", "cooking_assets", rec["sourceModel"] + ".glb")
        if not os.path.isfile(sglb):
            err("missing decimated work GLB %s" % sglb)
            return
        src_path = sglb
    try:
        if src_path.lower().endswith(".gltf"):
            sjs, sbuf = read_gltf_files(src_path)
        else:
            sjs, sbuf, _ = read_glb(src_path)
    except Exception as exc:
        err("source GLB parse error: %s" % exc)
        return
    stats = scene_geometry_stats(sjs, sbuf)
    if rec.get("decimated"):
        try:
            ojs, obuf, _ = read_glb(os.path.join(extract, rec["sourceFile"]))
            ostats = scene_geometry_stats(ojs, obuf)
            if ostats["triangles"] != rec["sourceTriangles"]:
                err("sourceTriangles %r != original source triangles %d" % (rec["sourceTriangles"], ostats["triangles"]))
        except Exception as exc:
            err("original source GLB parse error: %s" % exc)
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
    if manifest.get("phase") != "faz1+faz2":
        errors.append("manifest phase %r != faz1+faz2" % manifest.get("phase"))
    if manifest.get("licenses") != PACK_LICENSE:
        errors.append("manifest licenses unexpected: %r" % manifest.get("licenses"))
    pend = manifest.get("pendingLicenses") or {}
    if sorted(pend) != sorted(PENDING_LICENSE_PACKS):
        errors.append("manifest.pendingLicenses keys %r != %r" % (sorted(pend), sorted(PENDING_LICENSE_PACKS)))
    else:
        pack_source_basenames = {}
        for r in records:
            pack_source_basenames.setdefault(r.get("pack"), set()).add(os.path.basename(r.get("sourceFile", "")))
        for p in PENDING_LICENSE_PACKS:
            info = pend.get(p) or {}
            if info.get("license") != PACK_LICENSE[p] or info.get("models") != EXPECTED_PACKS.get(p):
                errors.append("pendingLicenses[%s] unexpected: %r" % (p, info))
            rfc = info.get("rawFilesByCategory") or {}
            listed = set()
            for cat, names in rfc.items():
                if cat not in EXPECTED_SUB:
                    errors.append("pendingLicenses[%s] rawFilesByCategory unknown category %r" % (p, cat))
                for fn in names:
                    listed.add(fn)
            if listed != pack_source_basenames.get(p, set()):
                errors.append("pendingLicenses[%s] rawFilesByCategory lists %d files != %d record source files" % (
                    p, len(listed), len(pack_source_basenames.get(p, ()))))
    ex = manifest.get("excluded") or {}
    if ex.get("count") != len(ex.get("items") or []) or ex.get("count") != EXPECTED_EXCLUDED2:
        errors.append("manifest.excluded unexpected: count=%r items=%d (expected %d)" % (
            ex.get("count"), len(ex.get("items") or []), EXPECTED_EXCLUDED2))
    else:
        item = (ex.get("items") or [{}])[0]
        if item.get("pack") != "ultimate_house_interior" or item.get("sourceModel") != "Drawer_4":
            errors.append("manifest.excluded item unexpected: %r" % item)
    ramp_shas = {t.get("sha256") for r in records for t in r.get("textures", []) if t.get("name") == "cook_ramp"}
    st = (manifest.get("sharedTextures") or {}).get("cook_ramp")
    if (not isinstance(st, dict) or len(ramp_shas) != 1 or st.get("sha256") not in ramp_shas
            or st.get("sourceModels") != EXPECTED_PACKS.get("cooking_assets")
            or st.get("width") != 256 or st.get("height") != 1 or st.get("format") != "png"):
        errors.append("sharedTextures.cook_ramp missing/inconsistent: %r" % (st,))
    shared = manifest.get("sharedTextures") or {}
    for key in FPM_TEX_NAMES:
        stf = shared.get(key)
        fpm_shas = {t.get("sha256") for r in records for t in r.get("textures", []) if t.get("name") == key}
        if (not isinstance(stf, dict) or stf.get("format") != "jpg" or stf.get("width") != 512
                or stf.get("height") != 512 or stf.get("sourceModels") != EXPECTED_PACKS.get(FANTASY_PACK)
                or len(fpm_shas) != 1 or stf.get("sha256") not in fpm_shas):
            errors.append("sharedTextures.%s missing/inconsistent: %r" % (key, stf))
    ids = [r.get("id") for r in records]
    files = [r.get("file") for r in records]
    if len(set(ids)) != len(ids):
        errors.append("duplicate ids in manifest")
    if len(set(files)) != len(files):
        errors.append("duplicate files in manifest")
    disk_glbs = set()
    for area in EXPECTED_SUB:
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
    rid = manifest.get("renamedIds") or {}
    prefixes = rid.get("prefixes") or {}
    if set(prefixes) != set(EXPECTED_PACKS):
        errors.append("renamedIds.prefixes keys %r != 12 packs" % sorted(prefixes))
    p1 = rid.get("phase1") or {}
    coll = p1.get("collisions")
    if not isinstance(coll, list) or len(coll) != EXPECTED_COLLISIONS:
        errors.append("renamedIds.phase1.collisions should list %d collisions (got %r)" % (
            EXPECTED_COLLISIONS, len(coll) if isinstance(coll, list) else coll))
    else:
        legacy = p1.get("legacy") or []
        new = p1.get("new") or []
        if len(legacy) != EXPECTED_LEGACY_COLLISIONS or len(new) != EXPECTED_NEW_COLLISIONS:
            errors.append("renamedIds.phase1 legacy/new counts %d/%d != %d/%d" % (
                len(legacy), len(new), EXPECTED_LEGACY_COLLISIONS, EXPECTED_NEW_COLLISIONS))
        if set(legacy) | set(new) != set(coll) or (set(legacy) & set(new)):
            errors.append("renamedIds.phase1 legacy/new do not partition collisions")
        mapping = p1.get("mapping") or {}
        p1_prefixes = p1.get("prefixes") or {}
        if set(mapping) != set(coll):
            errors.append("renamedIds.phase1.mapping keys != collisions")
        for c in coll:
            mm = mapping.get(c) or {}
            if len(mm) < 2 or len(set(mm.values())) != len(mm):
                errors.append("phase1 collision %r mapping not distinct per pack: %r" % (c, mm))
            for p, mid in mm.items():
                if mid not in ids:
                    errors.append("phase1 collision id %s missing from manifest" % mid)
                if p == "cooking_assets":
                    want = "ca_%s" % c
                elif c in legacy:
                    want = "%s_%s" % (p1_prefixes.get(p), c)
                else:
                    want = c
                if mid != want:
                    errors.append("phase1 collision %r pack %s id %r != expected %r" % (c, p, mid, want))
    p2 = rid.get("phase2") or {}
    coll2 = p2.get("collisions")
    if not isinstance(coll2, list) or len(coll2) != EXPECTED_COLLISIONS2:
        errors.append("renamedIds.phase2.collisions should list %d collisions (got %r)" % (
            EXPECTED_COLLISIONS2, len(coll2) if isinstance(coll2, list) else coll2))
    else:
        n2 = p2.get("newVsNew") or []
        e2 = p2.get("newVsExisting") or []
        if len(n2) != EXPECTED_NEWVNEW2 or len(e2) != EXPECTED_NEWVSEXISTING2:
            errors.append("renamedIds.phase2 newVsNew/newVsExisting counts %d/%d != %d/%d" % (
                len(n2), len(e2), EXPECTED_NEWVNEW2, EXPECTED_NEWVSEXISTING2))
        if set(n2) | set(e2) != set(coll2):
            errors.append("renamedIds.phase2 newVsNew|newVsExisting != collisions")
        mapping2 = p2.get("mapping") or {}
        if set(mapping2) != set(coll2):
            errors.append("renamedIds.phase2.mapping keys != collisions")
        faz1_ids = {r["id"] for r in records
                    if r.get("pack") in ("ultimate_food", "kenney_food_kit", "cooking_assets")}
        for c in coll2:
            mm = mapping2.get(c) or {}
            if not mm or len(set(mm.values())) != len(mm):
                errors.append("phase2 collision %r mapping not distinct per pack: %r" % (c, mm))
            if c in n2 and len(mm) < 2:
                errors.append("phase2 newVsNew collision %r has fewer than 2 faz2 packs: %r" % (c, mm))
            for p, mid in mm.items():
                if mid not in ids:
                    errors.append("phase2 collision id %s missing from manifest" % mid)
                want = "%s_%s" % (prefixes.get(p), c)
                if mid != want:
                    errors.append("phase2 collision %r pack %s id %r != expected %r" % (c, p, mid, want))
            if c in e2 and c not in faz1_ids:
                errors.append("phase2 newVsExisting collision %r has no faz1 counterpart id" % c)
    # licenses
    lic_dir = os.path.join(prepared, "licenses")
    for p in EXPECTED_PACKS:
        lp = os.path.join(lic_dir, p + "_License.txt")
        if p in PENDING_LICENSE_PACKS:
            if os.path.isfile(lp):
                errors.append("license file should not be committed yet for pending pack %s: licenses/%s_License.txt" % (p, p))
            continue
        if not os.path.isfile(lp):
            errors.append("license file missing: licenses/%s_License.txt" % p)
        elif "CC0" not in open(lp, encoding="utf-8").read().upper():
            errors.append("license file %s does not mention CC0" % lp)
    if os.path.isdir(lic_dir):
        for f in sorted(os.listdir(lic_dir)):
            if not f.endswith(".txt"):
                continue
            if not f.endswith("_License.txt"):
                errors.append("unexpected file in licenses/: %s" % f)
                continue
            p = f[:-len("_License.txt")]
            if p not in EXPECTED_PACKS:
                errors.append("unexpected license file in licenses/: %s" % f)
    raw_md = os.path.join(prepared, "RAW_FILES.md")
    if not os.path.isfile(raw_md):
        errors.append("RAW_FILES.md missing")
    else:
        raw_text = open(raw_md, encoding="utf-8").read()
        for p in PENDING_LICENSE_PACKS:
            if p not in raw_text:
                errors.append("RAW_FILES.md does not mention pending pack %s" % p)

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
            "decimatedModels": sum(1 for a in audits.values() if a.get("decimated")),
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
        if totals.get("decimatedModels") != EXPECTED_DECIMATED:
            errors.append("totals.decimatedModels %r != %d" % (totals.get("decimatedModels"), EXPECTED_DECIMATED))

    # ---- report ------------------------------------------------------------------------------
    lines = []
    lines.append("Avlu new model packs (faz1+faz2: food, kitchen, furniture, bathroom, interior, buildings, decor, props) prepared verification")
    lines.append("root: model_sources/prepared_packs_2026_12/")
    lines.append("phase: %s" % manifest.get("phase"))
    found = len(disk_glbs)
    lines.append("GLBs: %d expected, %d found, %d validated" % (len(records), found, len(audits)))
    lines.append("bytes: %d" % sum(a["glbBytes"] for a in audits.values()))
    lines.append("licenses: %d/%d CC0 1.0 texts under licenses/; %d pending (%s - unverified, included in game + APK by user decision 31.12.2026, license text still pending)" % (
        len([p for p in EXPECTED_PACKS if p not in PENDING_LICENSE_PACKS]),
        len([p for p in EXPECTED_PACKS if p not in PENDING_LICENSE_PACKS]),
        len(PENDING_LICENSE_PACKS), ",".join(PENDING_LICENSE_PACKS)))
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
        tex_by_name = {}
        for r in records:
            for t in r.get("textures", []):
                tex_by_name.setdefault(t.get("name"), t)
        fmts = sorted({t.get("format") for t in tex_by_name.values()})
        names = sorted(tex_by_name)
        descr = ", ".join("%s %s %dx%d sha256 %s" % (
            n, str(tex_by_name[n].get("format")).upper(), tex_by_name[n].get("width"),
            tex_by_name[n].get("height"), str(tex_by_name[n].get("sha256"))[:12]) for n in names)
        lines.append("textures: %d embedded maps (%s) across %d models, %d bytes (%d unique: %s)" % (
            sum(a["textures"] for a in audits.values()), "/".join(fmts), len(tex_models),
            sum(a["textureBytes"] for a in audits.values()), len(tex_by_name), descr))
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
        dec_ids = sorted(a["id"] for a in audits.values() if a.get("decimated"))
        lines.append("decimated: %d models (%s)" % (len(dec_ids), ", ".join(dec_ids)))
    if args.extract and args.work:
        lines.append("source cross-check: %d/%d models vs source (triangles, vertices, primitives, material colours, bounds)" % (
            len(audits), len(records)))
    rid = manifest.get("renamedIds") or {}
    p1r = rid.get("phase1") or {}
    p2r = rid.get("phase2") or {}
    lines.append("collisions: phase1 %d names (%d legacy prefixed uf_/kf_ in both packs; %d new: cooking_assets side prefixed ca_ only)" % (
        len(p1r.get("collisions") or []), len(p1r.get("legacy") or []), len(p1r.get("new") or [])))
    lines.append("collisions: phase2 %d names (%d new-vs-new across faz2 packs, %d new-vs-existing vs faz1 ids; every faz2 side prefixed with its pack prefix; faz1 ids untouched)" % (
        len(p2r.get("collisions") or []), len(p2r.get("newVsNew") or []), len(p2r.get("newVsExisting") or [])))
    exm = manifest.get("excluded") or {}
    for item in (exm.get("items") or []):
        lines.append("excluded source: %s/%s - %s" % (item.get("pack"), item.get("sourceModel"), item.get("reason")))
    for p in PENDING_LICENSE_PACKS:
        lines.append("license pending: %s - %d models, license 'unverified'; raw file names listed per category in manifest.pendingLicenses + RAW_FILES.md; included in game + APK by user decision (31.12.2026), license 'unverified' preserved until the license text is verified" % (
            p, EXPECTED_PACKS.get(p, 0)))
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
