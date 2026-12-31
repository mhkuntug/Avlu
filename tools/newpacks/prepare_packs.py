#!/usr/bin/env python3
"""Avlu new model packs - static prop GLB preparation (Phase 1: food & kitchen).

Ingests two CC0 1.0 packs from the prep workspace:
  * ultimate_food   103 Blender saves -> GLBs exported beforehand by
                    tools/newpacks/blender_export_static.py into
                    <work>/blender/ultimate_food/<Model>.glb
  * kenney_food_kit 200 source GLBs (Models/GLB format/*.glb) with an EXTERNAL
                    Textures/colormap.png that is embedded as 512x512 JPEG q85
                    (via tools/newpacks/resize_textures.ps1 / GDI+).

Rules (same contract as G4/G5-G7, see docs/AVLU-YENI-PAKETLER-PLANI.md section 3):
  * materials: alphaMode OPAQUE, metallicFactor 0, doubleSided true, baseColor only;
    flat colours linear -> sRGB baseColorFactor (Avlu shader convention), textured
    materials baseColorFactor [1,1,1,1] + embedded JPEG q85 (<= 512 px);
  * attributes: POSITION + NORMAL (+ TEXCOORD_0 only on textured primitives);
    TANGENT / vertex colours / extra UV sets / KHR_texture_transform dropped;
  * uniform scale (ultimate_food x0.1: source authored at decimetre scale),
    BOTTOM_CENTER pivot (XZ bounds centre at origin, minY = 0);
  * single identity root node, single mesh, one primitive per source primitive;
  * ids snake_case; cross-pack collisions get a pack prefix (uf_ / kf_);
  * budget (PROP): <= 12000 triangles, <= 512 px textures, <= 6 MiB CPU estimate;
  * output: <out>/food|kitchen/<id>.glb + manifest.json + README.md + licenses/.

Run:
  python prepare_packs.py --phase faz1 --extract <extract> --work <work> --out <out> \
      --licenses-dir <repo/model_sources> --resize-script tools/newpacks/resize_textures.ps1
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import time

import numpy as np

TEXTURE_MAX_PX = 512
TEXTURE_JPEG_QUALITY = 85
TEXTURED_ROUGHNESS = 1.0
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
ATTR_ORDER = ["POSITION", "NORMAL", "TEXCOORD_0"]

PHASES = {
    "faz1": ["ultimate_food", "kenney_food_kit"],
}
PACK_PREFIX = {"ultimate_food": "uf", "kenney_food_kit": "kf"}
PACK_LICENSE = {"ultimate_food": "CC0-1.0", "kenney_food_kit": "CC0-1.0"}
PACK_SCALE = {"ultimate_food": 0.1, "kenney_food_kit": 1.0}

# --- classification (food/ vs kitchen/) ------------------------------------------------
# kitchen/ = tools, cookware, empty tableware, storage containers, packaging, serving tools.
# food/    = edible/drinkable items, pantry/condiment products and plated/served dishes.
UF_KITCHEN = {
    "chopsticks", "cooking_pot", "cooking_pot2", "fork", "frying_pan",
    "knife", "plate", "plate2", "plate_square", "spoon",
}
# Empty bottles/jars do not occur: Bottle1/2 (labelled wine/oil bottles with cork) and
# Jar_Large (jar with red preserve content) are products and stay in food/.
KF_KITCHEN = {
    "bag", "bag_flat", "barrel", "bowl", "cake_slicer", "can_open", "cheese_slicer",
    "chopstic_decorative", "chopstick", "cooking_fork", "cooking_knife",
    "cooking_knife_chopping", "cooking_spatula", "cooking_spoon", "cup", "cup_saucer",
    "cutting_board", "cutting_board_japanese", "cutting_board_round", "egg_cup",
    "fries_empty", "frying_pan", "frying_pan_lid", "ginger_bread_cutter", "glass",
    "glass_wine", "knife_block", "meat_tenderizer", "mortar", "mortar_pestle", "mug",
    "pan", "pepper_mill", "pizza_box", "pizza_cutter", "plate", "plate_broken",
    "plate_deep", "plate_dinner", "plate_rectangle", "popsicle_stick", "pot", "pot_lid",
    "pot_stew_lid", "rolling_pin", "shaker_pepper", "shaker_salt", "skewer", "steamer",
    "styrofoam", "styrofoam_dinner", "tajine", "tajine_lid", "utensil_fork",
    "utensil_knife", "utensil_spoon", "whisk",
}


def snake(name):
    s = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name)
    s = re.sub(r"[^A-Za-z0-9]+", "_", s)
    s = re.sub(r"_+", "_", s).strip("_").lower()
    return s


def srgb_encode(c):
    c = min(1.0, max(0.0, float(c)))
    if c <= 0.0031308:
        return 12.92 * c
    return 1.055 * (c ** (1.0 / 2.4)) - 0.055


def classify(pack, base_id):
    if pack == "ultimate_food":
        return "kitchen" if base_id in UF_KITCHEN else "food"
    if pack == "kenney_food_kit":
        return "kitchen" if base_id in KF_KITCHEN else "food"
    raise ValueError("unknown pack %r" % pack)


# --- GLB I/O ---------------------------------------------------------------------------
def load_glb(path):
    data = open(path, "rb").read()
    if len(data) < 20:
        raise ValueError("too short for GLB: %s" % path)
    magic, version, total = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2 or total != len(data):
        raise ValueError("bad GLB header: %s" % path)
    off = 12
    js = None
    bins = []
    while off + 8 <= len(data):
        clen, ctype = struct.unpack_from("<II", data, off)
        off += 8
        chunk = data[off:off + clen]
        off += clen
        if ctype == 0x4E4F534A:
            js = json.loads(chunk.decode("utf-8"))
        elif ctype == 0x004E4942:
            bins.append(chunk)
    if js is None:
        raise ValueError("no JSON chunk: %s" % path)
    for b in js.get("buffers", []):
        if "uri" in b:
            raise ValueError("external buffer not supported: %s" % path)
    return js, bins


def read_accessor(js, bufs, idx):
    acc = js["accessors"][idx]
    if "sparse" in acc:
        raise ValueError("sparse accessor not supported")
    view = js["bufferViews"][acc["bufferView"]]
    buf = bufs[view.get("buffer", 0)]
    ctype = acc["componentType"]
    if ctype not in COMP_DTYPE:
        raise ValueError("unknown componentType %r" % ctype)
    dtype = np.dtype(COMP_DTYPE[ctype]).newbyteorder("<")
    ncomp = TYPE_NCOMP[acc["type"]]
    count = acc["count"]
    elem_size = dtype.itemsize * ncomp
    stride = view.get("byteStride") or elem_size
    start = view.get("byteOffset", 0) + acc.get("byteOffset", 0)
    if stride == elem_size:
        arr = np.frombuffer(buf, dtype=dtype, count=count * ncomp, offset=start).reshape(count, ncomp)
    else:
        out = np.empty((count, ncomp), dtype=dtype)
        for i in range(count):
            out[i] = np.frombuffer(buf, dtype=dtype, count=ncomp, offset=start + i * stride)
        arr = out
    if ctype == 5126:
        return arr.astype(np.float32)
    return arr


def quat_matrix(q):
    x, y, z, w = [float(v) for v in q]
    return np.array([
        [1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
        [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
        [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)],
    ], dtype=np.float64)


def node_local_matrix(n):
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


class Builder:
    def __init__(self):
        self.bin = bytearray()
        self.views = []
        self.accessors = []

    def add_blob(self, data):
        while len(self.bin) % 4:
            self.bin.append(0)
        offset = len(self.bin)
        self.bin.extend(data)
        self.views.append({"buffer": 0, "byteOffset": offset, "byteLength": len(data)})
        return len(self.views) - 1

    def add_accessor(self, arr, atype, comp, target=None, with_minmax=False, normalized=False):
        arr = np.ascontiguousarray(arr)
        while len(self.bin) % 4:
            self.bin.append(0)
        offset = len(self.bin)
        raw = arr.tobytes()
        self.bin.extend(raw)
        view = {"buffer": 0, "byteOffset": offset, "byteLength": len(raw)}
        if target is not None:
            view["target"] = target
        self.views.append(view)
        acc = {
            "bufferView": len(self.views) - 1,
            "componentType": comp,
            "count": int(arr.shape[0]),
            "type": atype,
        }
        if normalized:
            acc["normalized"] = True
        if with_minmax:
            acc["min"] = [float(x) for x in arr.min(axis=0)]
            acc["max"] = [float(x) for x in arr.max(axis=0)]
        self.accessors.append(acc)
        return len(self.accessors) - 1


def write_glb(path, js, binc):
    bbytes = bytearray(binc)
    while len(bbytes) % 4:
        bbytes.append(0)
    bbytes = bytes(bbytes)
    js = dict(js)
    js["buffers"] = [{"byteLength": len(bbytes)}]
    jbytes = json.dumps(js, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    while len(jbytes) % 4:
        jbytes += b" "
    total = 12 + 8 + len(jbytes) + 8 + len(bbytes)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tmp = path + ".tmp"
    with open(tmp, "wb") as fh:
        fh.write(struct.pack("<4sII", b"glTF", 2, total))
        fh.write(struct.pack("<II", len(jbytes), 0x004E4F534A))
        fh.write(jbytes)
        fh.write(struct.pack("<II", len(bbytes), 0x004E4942))
        fh.write(bbytes)
    os.replace(tmp, path)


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


# --- texture preparation ---------------------------------------------------------------
def collect_textures(jobs, work, resize_script):
    """Returns {texture_key: {path, name, format, width, height, bytes, source, sha256}}."""
    tex_dir = os.path.join(work, "textures")
    os.makedirs(tex_dir, exist_ok=True)
    wanted = {}
    for job in jobs:
        key = job.get("textureKey")
        if key and key not in wanted:
            wanted[key] = job["textureSourcePath"]
    out = {}
    ps_jobs = []
    for key, src in sorted(wanted.items()):
        if not os.path.isfile(src):
            raise FileNotFoundError("texture source missing: %s" % src)
        dst = os.path.join(tex_dir, key + ".jpg")
        ps_jobs.append({"src": src, "out": dst, "maxPx": TEXTURE_MAX_PX, "format": "jpg", "quality": TEXTURE_JPEG_QUALITY})
        out[key] = {"path": dst, "name": key, "format": "jpg", "source": os.path.basename(src)}
    if not ps_jobs:
        return {}
    jobs_file = os.path.join(tex_dir, "resize_jobs.json")
    with open(jobs_file, "w", encoding="utf-8") as fh:
        json.dump(ps_jobs, fh, indent=1)
    cmd = ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", resize_script, "-JobsFile", jobs_file]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError("resize_textures.ps1 failed:\n%s\n%s" % (res.stdout[-2000:], res.stderr[-2000:]))
    lines = [ln for ln in res.stdout.splitlines() if ln.startswith("RESIZED ")]
    if len(lines) != len(ps_jobs):
        raise RuntimeError("resize_textures.ps1 produced %d/%d outputs\n%s" % (len(lines), len(ps_jobs), res.stdout[-2000:]))
    for key, info in out.items():
        if not os.path.isfile(info["path"]):
            raise RuntimeError("resized texture missing: %s" % info["path"])
        blob = open(info["path"], "rb").read()
        w, h = image_dims(blob, "image/jpeg")
        info.update({"width": w, "height": h, "bytes": len(blob), "sha256": hashlib.sha256(blob).hexdigest()})
    return out


# --- job list --------------------------------------------------------------------------
def build_jobs(phase, extract, work):
    packs = PHASES[phase]
    jobs = []
    for pack in packs:
        if pack == "ultimate_food":
            src_dir = os.path.join(extract, "ultimate_food", "blends", "Blends")
            stems = sorted(os.path.splitext(f)[0] for f in os.listdir(src_dir) if f.endswith(".blend"))
            for stem in stems:
                base = snake(stem)
                glb = os.path.join(work, "blender", "ultimate_food", stem + ".glb")
                if not os.path.isfile(glb):
                    raise FileNotFoundError("Blender export missing (run blender_export_static.py first): %s" % glb)
                jobs.append({
                    "pack": pack, "sourceModel": stem, "baseId": base,
                    "sourceFile": "ultimate_food/blends/Blends/%s.blend" % stem,
                    "srcGlb": glb,
                    "scale": PACK_SCALE[pack],
                    "textureKey": None,
                })
        elif pack == "kenney_food_kit":
            src_dir = os.path.join(extract, "kenney_food_kit", "Models", "GLB format")
            stems = sorted(os.path.splitext(f)[0] for f in os.listdir(src_dir) if f.lower().endswith(".glb"))
            colormap = os.path.join(src_dir, "Textures", "colormap.png")
            for stem in stems:
                base = snake(stem)
                jobs.append({
                    "pack": pack, "sourceModel": stem, "baseId": base,
                    "sourceFile": "kenney_food_kit/Models/GLB format/%s.glb" % stem,
                    "srcGlb": os.path.join(src_dir, stem + ".glb"),
                    "scale": PACK_SCALE[pack],
                    "textureKey": "colormap",
                    "textureSourcePath": colormap,
                })
        else:
            raise ValueError("unsupported pack %r" % pack)
    # cross-pack collision detection -> prefix every colliding id with its pack prefix
    counts = {}
    for job in jobs:
        counts.setdefault(job["baseId"], set()).add(job["pack"])
    collisions = sorted(k for k, v in counts.items() if len(v) > 1)
    collision_set = set(collisions)
    seen_final = {}
    for job in jobs:
        base = job["baseId"]
        job["id"] = (PACK_PREFIX[job["pack"]] + "_" + base) if base in collision_set else base
        if job["id"] in seen_final:
            raise RuntimeError("duplicate id %r from %r and %r" % (job["id"], seen_final[job["id"]], job["sourceFile"]))
        seen_final[job["id"]] = job["sourceFile"]
        job["subcategory"] = classify(job["pack"], base)
        job["dst"] = "%s/%s.glb" % (job["subcategory"], job["id"])
    # sanity for classification sets: every override id must be a real base id of its pack
    for pack, override in (("ultimate_food", UF_KITCHEN), ("kenney_food_kit", KF_KITCHEN)):
        pack_ids = {j["baseId"] for j in jobs if j["pack"] == pack}
        bad = override - pack_ids
        if bad:
            raise RuntimeError("%s classification override has unknown ids: %r" % (pack, sorted(bad)))
    jobs.sort(key=lambda j: j["dst"])
    return jobs, collisions


# --- model build -----------------------------------------------------------------------
def build_model(job, ctx):
    t0 = time.time()
    src_js, src_bufs = load_glb(job["srcGlb"])
    nodes = src_js.get("nodes", [])
    scenes = src_js.get("scenes") or [{"nodes": []}]
    scene = scenes[src_js.get("scene", 0)]
    entries = []

    def walk(idx, parent):
        n = nodes[idx]
        m = parent @ node_local_matrix(n)
        if "mesh" in n:
            entries.append((n["mesh"], m))
        for c in n.get("children", []):
            walk(c, m)

    for r in scene.get("nodes", []):
        walk(r, np.eye(4))
    if not entries:
        raise ValueError("%s: no mesh nodes" % job["sourceFile"])

    prims = []
    for mi, world in entries:
        mesh = src_js["meshes"][mi]
        for prim in mesh.get("primitives", []):
            if prim.get("mode", 4) != 4:
                raise ValueError("%s: primitive mode %r unsupported" % (job["sourceFile"], prim.get("mode")))
            if "material" not in prim:
                raise ValueError("%s: primitive without material" % job["sourceFile"])
            prims.append((prim, world, prim["material"]))
    if not prims:
        raise ValueError("%s: no primitives" % job["sourceFile"])

    # ---- output materials (first-use order) -------------------------------------------
    out_materials = []
    manifest_materials = []
    src_to_out = {}
    used_mat_names = {}
    has_texture_out = False
    tex_key = job.get("textureKey")
    for prim, world, smi in prims:
        if smi in src_to_out:
            continue
        sm = src_js["materials"][smi]
        pbr = sm.get("pbrMetallicRoughness") or {}
        src_name = sm.get("name") or ("material_%d" % smi)
        name = src_name
        if name in used_mat_names:
            used_mat_names[name] += 1
            name = "%s_%d" % (src_name, used_mat_names[name])
        else:
            used_mat_names[name] = 1
        if "baseColorTexture" in pbr:
            if not tex_key:
                raise ValueError("%s: material %r has a texture but no texture override" % (job["sourceFile"], src_name))
            has_texture_out = True
            tex_name = ctx["textures"][tex_key]["name"]
            out_materials.append({
                "name": name, "doubleSided": True, "alphaMode": "OPAQUE",
                "pbrMetallicRoughness": {
                    "baseColorFactor": [1.0, 1.0, 1.0, 1.0],
                    "baseColorTexture": {"index": 0},
                    "metallicFactor": 0,
                    "roughnessFactor": TEXTURED_ROUGHNESS,
                },
            })
            manifest_materials.append({
                "name": name, "baseColorSrgb": [1.0, 1.0, 1.0], "baseColorLinear": [1.0, 1.0, 1.0],
                "roughness": TEXTURED_ROUGHNESS, "metallic": 0.0, "alphaMode": "OPAQUE",
                "texture": tex_name,
            })
        else:
            lin = [float(x) for x in (pbr.get("baseColorFactor") or [1.0, 1.0, 1.0, 1.0])[:3]]
            rough = float(pbr.get("roughnessFactor", 1.0))
            srgb = [round(srgb_encode(c), 4) for c in lin]
            out_materials.append({
                "name": name, "doubleSided": True, "alphaMode": "OPAQUE",
                "pbrMetallicRoughness": {
                    "baseColorFactor": [srgb[0], srgb[1], srgb[2], 1.0],
                    "metallicFactor": 0,
                    "roughnessFactor": round(rough, 4),
                },
            })
            manifest_materials.append({
                "name": name, "baseColorSrgb": srgb, "baseColorLinear": [round(c, 4) for c in lin],
                "roughness": round(rough, 4), "metallic": 0.0, "alphaMode": "OPAQUE", "texture": None,
            })
        src_to_out[smi] = len(out_materials) - 1

    # ---- bake geometry (world transforms) ---------------------------------------------
    baked = []
    raw_min = np.full(3, np.inf)
    raw_max = np.full(3, -np.inf)
    zero_normals = 0
    flipped = 0
    for prim, world, smi in prims:
        src_attrs = prim["attributes"]
        if "POSITION" not in src_attrs or "NORMAL" not in src_attrs:
            raise ValueError("%s: primitive lacks POSITION/NORMAL" % job["sourceFile"])
        pos = read_accessor(src_js, src_bufs, src_attrs["POSITION"]).astype(np.float64)
        if pos.ndim != 2 or pos.shape[1] != 3:
            raise ValueError("%s: POSITION shape %r" % (job["sourceFile"], pos.shape))
        nrm = read_accessor(src_js, src_bufs, src_attrs["NORMAL"]).astype(np.float64)
        if nrm.shape != pos.shape:
            raise ValueError("%s: NORMAL shape %r != POSITION %r" % (job["sourceFile"], nrm.shape, pos.shape))
        lin = world[:3, :3]
        det = float(np.linalg.det(lin))
        if abs(det) < 1e-12:
            raise ValueError("%s: degenerate node matrix" % job["sourceFile"])
        pos_w = pos @ lin.T + world[:3, 3]
        nrm_mat = np.linalg.inv(lin).T
        nrm_w = nrm @ nrm_mat.T
        ln = np.linalg.norm(nrm_w, axis=1)
        zero = ln < 1e-12
        zero_normals += int(zero.sum())
        ln[zero] = 1.0
        nrm_w = nrm_w / ln[:, None]
        if zero.any():
            nrm_w[zero] = [0.0, 1.0, 0.0]
        is_textured = manifest_materials[src_to_out[smi]]["texture"] is not None
        uv = None
        if is_textured:
            if "TEXCOORD_0" not in src_attrs:
                raise ValueError("%s: textured primitive lacks TEXCOORD_0" % job["sourceFile"])
            uv = read_accessor(src_js, src_bufs, src_attrs["TEXCOORD_0"]).astype(np.float32)
            if uv.shape != (len(pos), 2):
                raise ValueError("%s: TEXCOORD_0 shape %r" % (job["sourceFile"], uv.shape))
        if "indices" in prim:
            idx = read_accessor(src_js, src_bufs, prim["indices"]).reshape(-1).astype(np.int64)
        else:
            idx = np.arange(len(pos), dtype=np.int64)
        if len(idx) == 0 or len(idx) % 3 != 0:
            raise ValueError("%s: bad index count %d" % (job["sourceFile"], len(idx)))
        if int(idx.min()) < 0 or int(idx.max()) >= len(pos):
            raise ValueError("%s: index out of range" % job["sourceFile"])
        if det < 0:
            idx = idx.reshape(-1, 3)[:, [0, 2, 1]].reshape(-1)
            flipped += 1
        raw_min = np.minimum(raw_min, pos_w.min(axis=0))
        raw_max = np.maximum(raw_max, pos_w.max(axis=0))
        baked.append({"pos": pos_w, "nrm": nrm_w, "uv": uv, "idx": idx,
                      "mat": src_to_out[smi], "textured": is_textured})

    scale = float(job["scale"])
    pivot = np.array([(raw_min[0] + raw_max[0]) * 0.5, raw_min[1], (raw_min[2] + raw_max[2]) * 0.5])
    src_size = raw_max - raw_min

    # ---- output JSON ------------------------------------------------------------------
    builder = Builder()
    out_prims = []
    triangles = 0
    vertices = 0
    out_min = np.full(3, np.inf)
    out_max = np.full(3, -np.inf)
    for b in baked:
        new_pos = ((b["pos"] - pivot) * scale).astype(np.float32)
        pos_acc = builder.add_accessor(new_pos, "VEC3", 5126, target=ARRAY_BUFFER, with_minmax=True)
        nrm_acc = builder.add_accessor(b["nrm"].astype(np.float32), "VEC3", 5126, target=ARRAY_BUFFER)
        attrs = {"POSITION": pos_acc, "NORMAL": nrm_acc}
        if b["textured"]:
            attrs["TEXCOORD_0"] = builder.add_accessor(b["uv"], "VEC2", 5126, target=ARRAY_BUFFER)
        idx = b["idx"]
        if int(idx.max()) <= 65535:
            idx_arr = idx.astype(np.uint16)
            icomp = 5123
        else:
            idx_arr = idx.astype(np.uint32)
            icomp = 5125
        idx_acc = builder.add_accessor(idx_arr, "SCALAR", icomp, target=ELEMENT_ARRAY_BUFFER)
        out_prims.append({"attributes": attrs, "indices": idx_acc, "material": b["mat"], "mode": 4})
        triangles += len(idx) // 3
        vertices += len(new_pos)
        out_min = np.minimum(out_min, new_pos.min(axis=0).astype(np.float64))
        out_max = np.maximum(out_max, new_pos.max(axis=0).astype(np.float64))

    out_textures = []
    out_images = []
    out_samplers = []
    manifest_textures = []
    if has_texture_out:
        tinfo = ctx["textures"][tex_key]
        blob = open(tinfo["path"], "rb").read()
        w, h = image_dims(blob, "image/jpeg")
        if w > TEXTURE_MAX_PX or h > TEXTURE_MAX_PX or w != h:
            raise ValueError("texture %s out of budget: %dx%d" % (tinfo["name"], w, h))
        view_idx = builder.add_blob(blob)
        out_images.append({"name": tinfo["name"], "mimeType": "image/jpeg", "bufferView": view_idx})
        out_textures.append({"source": 0, "sampler": 0, "name": tinfo["name"]})
        out_samplers.append({"magFilter": 9728, "minFilter": 9984})
        manifest_textures.append({
            "name": tinfo["name"], "format": "jpg", "width": w, "height": h, "bytes": len(blob),
            "alpha": False, "source": tinfo["source"], "sha256": tinfo["sha256"],
        })

    out_js = {
        "asset": {"version": "2.0", "generator": "Avlu newpacks prep (tools/newpacks/prepare_packs.py)"},
        "scene": 0,
        "scenes": [{"name": job["id"], "nodes": [0]}],
        "nodes": [{"name": job["id"], "mesh": 0}],
        "meshes": [{"name": job["id"], "primitives": out_prims}],
        "materials": out_materials,
        "accessors": builder.accessors,
        "bufferViews": builder.views,
        "buffers": [{"byteLength": len(builder.bin)}],
    }
    if out_textures:
        out_js["textures"] = out_textures
        out_js["images"] = out_images
        out_js["samplers"] = out_samplers

    dst = os.path.join(ctx["out_root"], job["dst"])
    write_glb(dst, out_js, builder.bin)
    glb_bytes = os.path.getsize(dst)

    # ---- re-read verification ---------------------------------------------------------
    vjs, vbufs = load_glb(dst)
    vbinc = vbufs[0]
    if vjs["buffers"][0]["byteLength"] != len(vbinc):
        raise AssertionError("buffer byteLength mismatch in %s" % dst)
    if any("uri" in b for b in vjs.get("buffers", [])):
        raise AssertionError("external buffer in %s" % dst)
    if any("uri" in im for im in vjs.get("images", [])):
        raise AssertionError("external image in %s" % dst)
    v_tris = sum(vjs["accessors"][p["indices"]]["count"] // 3 for m in vjs["meshes"] for p in m["primitives"])
    v_verts = sum(vjs["accessors"][p["attributes"]["POSITION"]]["count"] for m in vjs["meshes"] for p in m["primitives"])
    if v_tris != triangles or v_verts != vertices:
        raise AssertionError("triangle/vertex recount mismatch in %s" % dst)
    tex_dims = [image_dims(vbinc[vjs["bufferViews"][im["bufferView"]]["byteOffset"]:
                                   vjs["bufferViews"][im["bufferView"]]["byteOffset"] +
                                   vjs["bufferViews"][im["bufferView"]]["byteLength"]],
                           im["mimeType"]) for im in vjs.get("images", [])]
    cpu_est = triangles * 3 * 72 + sum(w * h * 4 for w, h in tex_dims)
    if triangles > MAX_TRIANGLES:
        raise AssertionError("%s: %d triangles exceeds %d" % (job["id"], triangles, MAX_TRIANGLES))
    if cpu_est > MAX_CPU_BYTES:
        raise AssertionError("%s: cpu estimate %d exceeds %d" % (job["id"], cpu_est, MAX_CPU_BYTES))
    if any(max(w, h) > MAX_TEXTURE_PX for w, h in tex_dims):
        raise AssertionError("%s: texture dims out of budget %r" % (job["id"], tex_dims))
    for n in vjs["nodes"]:
        for k in ("translation", "rotation", "scale", "matrix"):
            if k in n:
                raise AssertionError("%s: node transform %s left in output" % (job["id"], k))

    # ---- manifest record --------------------------------------------------------------
    size = out_max - out_min
    area = job["subcategory"]
    opt = []
    if manifest_textures:
        opt.append("external Textures/colormap.png embedded as %dx%d JPEG q%d" % (
            manifest_textures[0]["width"], manifest_textures[0]["height"], TEXTURE_JPEG_QUALITY))
        opt.append("baseColorFactor [1,1,1,1] + sRGB baseColor texture (JPEG q%d)" % TEXTURE_JPEG_QUALITY)
        opt.append("TANGENT, COLOR_0, TEXCOORD_1+ and identity KHR_texture_transform removed")
    else:
        opt.append("no textures embedded (flat baseColorFactor)")
        opt.append("flat material colours sRGB-encoded into baseColorFactor for Avlu shader")
    opt.append("metallicFactor 0, alphaMode OPAQUE, doubleSided true")
    if manifest_textures:
        flat_mats = [m for m in manifest_materials if m["texture"] is None]
        if flat_mats:
            opt.append("flat overlay material(s) %s: alpha dropped to opaque (source BLEND)" % ",".join(m["name"] for m in flat_mats))
        opt.append("TEXCOORD_0 kept on textured primitives only")
    opt.append("node transforms baked into POSITION/NORMAL; single identity root node")
    if abs(scale - 1.0) > 1e-12:
        opt.append("uniform scale x%.4g applied (source decimetre scale -> metres)" % scale)
    opt.append("BOTTOM_CENTER pivot: geometry recentred on X/Z and grounded at Y=0")
    if flipped:
        opt.append("negative-determinant node matrix(es) re-wound (%d)" % flipped)
    if zero_normals:
        opt.append("%d zero-length normal(s) replaced with +Y" % zero_normals)
    aux_notes = []
    src_ext = src_js.get("extensionsUsed") or []
    if src_ext:
        aux_notes.append("source extensions stripped: %s" % ",".join(sorted(src_ext)))
    if src_js.get("materials") and any("emissiveFactor" in m for m in src_js["materials"]):
        aux_notes.append("source emissiveFactor dropped (baseColor only)")
    opt.extend(aux_notes)

    record = {
        "id": job["id"],
        "file": job["dst"],
        "pack": job["pack"],
        "sourceModel": job["sourceModel"],
        "sourceFile": job["sourceFile"],
        "license": PACK_LICENSE[job["pack"]],
        "category": "PROP",
        "subcategory": area,
        "rigType": "static",
        "triangles": triangles,
        "vertices": vertices,
        "primitives": len(out_prims),
        "joints": None,
        "attributes": sorted({a for p in out_prims for a in p["attributes"]}),
        "animations": None,
        "morphTargets": None,
        "materials": manifest_materials,
        "textures": manifest_textures,
        "bounds": {
            "min": [round(float(x), 4) for x in out_min],
            "max": [round(float(x), 4) for x in out_max],
            "size": [round(float(x), 4) for x in size],
        },
        "sourceBoundsHeight": round(float(src_size[1]), 5),
        "targetHeightMeters": None,
        "scaleApplied": scale,
        "pivotMode": "BOTTOM_CENTER",
        "glbBytes": glb_bytes,
        "decimated": False,
        "sourceTriangles": triangles,
        "decimateRatio": None,
        "optimizations": opt,
        "cpuBytesEstimate": cpu_est,
        "budget": {
            "maxTriangles": MAX_TRIANGLES, "maxTexturePx": MAX_TEXTURE_PX, "maxCpuBytes": MAX_CPU_BYTES,
            "category": "PROP",
            "fits": bool(triangles <= MAX_TRIANGLES and cpu_est <= MAX_CPU_BYTES and all(max(w, h) <= MAX_TEXTURE_PX for w, h in tex_dims)),
        },
        "glbBytesVerified": glb_bytes,
    }
    print("AVLU_NP_BUILT %-26s tris=%5d verts=%5d mats=%d tex=%d bytes=%7d scale=%.3g time=%.2fs" % (
        job["id"], triangles, vertices, len(out_materials), len(manifest_textures), glb_bytes, scale, time.time() - t0))
    return record


# --- manifest / README / licenses ------------------------------------------------------
def build_totals(records):
    totals = {
        "models": len(records),
        "glbBytes": sum(r["glbBytes"] for r in records),
        "packs": len({r["pack"] for r in records}),
        "categories": {},
        "subcategories": {},
        "triangles": sum(r["triangles"] for r in records),
        "vertices": sum(r["vertices"] for r in records),
        "decimatedModels": sum(1 for r in records if r["decimated"]),
        "texturedModels": sum(1 for r in records if r["textures"]),
        "embeddedTextures": sum(len(r["textures"]) for r in records),
        "uniqueTextures": len({(t["name"], t["sha256"]) for r in records for t in r["textures"]}),
        "embeddedTextureBytes": sum(t["bytes"] for r in records for t in r["textures"]),
    }
    for r in records:
        totals["categories"][r["category"]] = totals["categories"].get(r["category"], 0) + 1
        totals["subcategories"][r["subcategory"]] = totals["subcategories"].get(r["subcategory"], 0) + 1
    totals["budget"] = {
        "maxTriangles": MAX_TRIANGLES, "maxTexturePx": MAX_TEXTURE_PX, "maxCpuBytes": MAX_CPU_BYTES,
        "allFit": all(r["budget"]["fits"] for r in records),
    }
    largest = max(records, key=lambda r: r["glbBytes"])
    totals["largestGlb"] = {"file": largest["file"], "bytes": largest["glbBytes"]}
    maxtri = max(records, key=lambda r: r["triangles"])
    totals["maxTriangles"] = {"file": maxtri["file"], "triangles": maxtri["triangles"]}
    maxcpu = max(records, key=lambda r: r["cpuBytesEstimate"])
    totals["maxCpuBytesEstimate"] = {"file": maxcpu["file"], "bytes": maxcpu["cpuBytesEstimate"]}
    totals["packBreakdown"] = {}
    totals["subcategoryBreakdown"] = {}
    for r in records:
        for key, target in ((r["pack"], totals["packBreakdown"]), (r["subcategory"], totals["subcategoryBreakdown"])):
            d = target.setdefault(key, {"models": 0, "glbBytes": 0, "triangles": 0, "vertices": 0, "texturedModels": 0})
            d["models"] += 1
            d["glbBytes"] += r["glbBytes"]
            d["triangles"] += r["triangles"]
            d["vertices"] += r["vertices"]
            if r["textures"]:
                d["texturedModels"] += 1
    return totals


def write_readme(out_root, manifest, phase, collisions):
    t = manifest["totals"]
    models = manifest["models"]
    def mib(n):
        return ("%.2f MiB" % (n / (1024.0 * 1024.0))).replace(".", ",")
    def fmt(n):
        return format(int(n), ",").replace(",", ".")
    sub = t["subcategoryBreakdown"]
    lines = []
    lines.append("# Yeni model paketleri — Faz 1 (Yiyecek & Mutfak) hazır kaynakları")
    lines.append("")
    lines.append("Bu klasör, 2 CC0 1.0 paketten üretilmiş **%d GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu ve `licenses/` altındaki 2 lisans metnini içerir. Modeller henüz oyuna eklenmemiştir; `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri `app/src/main/assets/avlu_models/` altına katalog ve test entegrasyonuyla alır." % t["models"])
    lines.append("")
    lines.append("## İçerik")
    lines.append("")
    lines.append("| Klasör | Model | İçerik |")
    lines.append("|---|---:|---|")
    lines.append("| `food/` | %d | Yenilebilir/içilebilir ürünler, hazır yemekler, tabak/tencere içinde servis edilen çanaklar, baharat/kavanoz ürünleri |" % sub.get("food", {}).get("models", 0))
    lines.append("| `kitchen/` | %d | Mutfak aletleri, pişirme kapları, boş sofra eşyaları, saklama kapları, ambalaj ve servis araçları |" % sub.get("kitchen", {}).get("models", 0))
    lines.append("")
    lines.append("Paket dağılımı:")
    lines.append("")
    lines.append("| Paket | Model | Lisans | Üçgen | GLB bayt | Doku |")
    lines.append("|---|---:|---|---:|---:|---:|")
    for pk, d in manifest["packs"].items():
        pb = t["packBreakdown"][pk]
        lines.append("| `%s` | %d | %s | %s | %s | %d |" % (
            pk, d, manifest["licenses"][pk], fmt(pb["triangles"]), fmt(pb["glbBytes"]), pb["texturedModels"]))
    lines.append("")
    lines.append("- **Toplam:** %d GLB, %s bayt (%s); %s üçgen, %s köşe." % (
        t["models"], fmt(t["glbBytes"]), mib(t["glbBytes"]), fmt(t["triangles"]), fmt(t["vertices"])))
    lines.append("- **Dokular:** %d modelde %d gömülü JPEG (`colormap`, 512×512 q85; %d benzersiz, toplam %s bayt). Yalnız `kenney_food_kit` modelleri dokuludur; `ultimate_food` tamamen düz renktir." % (
        t["texturedModels"], t["embeddedTextures"], t["uniqueTextures"], fmt(t["embeddedTextureBytes"])))
    lines.append("- **Ad çakışmaları (%d):** İki pakette de bulunan adlar her iki tarafta paket ön ekiyle ayrıştırıldı (`uf_` = ultimate_food, `kf_` = kenney_food_kit; ör. `food/uf_apple.glb`, `food/kf_apple.glb`). Çakışmayan adlar ön eksizdir. Tam liste `manifest.json` → `renamedIds`." % len(collisions))
    lines.append("- **Ölçek:** `ultimate_food` kaynak dosyaları 10× desimetre ölçeğinde olduğundan ×0.1 ile metreye çevrildi (elma ≈ 0.085 m, pizza ≈ 0.337 m); `kenney_food_kit` kaynak metre ölçeğini korur (elma ≈ 0.191 m). `scaleApplied` her kayıtta yazılıdır; hedef boy normalizasyonu yoktur (`targetHeightMeters = null`).")
    lines.append("- **Pivot:** Tüm modeller `BOTTOM_CENTER` — geometri X/Z sınır merkezine taşınır, zemin `minY = 0`'dır (`Farm3DGltfManifest` kurallarına uygun).")
    lines.append("")
    lines.append("## Materyal ve optimizasyon kuralları")
    lines.append("")
    lines.append("- `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor. Düz renkler kaynak lineer değerden sRGB `baseColorFactor`'a çevrilir (Avlu shader geleneği); kaynak lineer değer manifestte `baseColorLinear` olarak da kayıtlıdır.")
    lines.append("- Dokulu materyaller `baseColorFactor [1,1,1,1]` + gömülü **JPEG q85** `colormap` (512×512) kullanır; `roughnessFactor 1.0`. Kenney'nin harici `Textures/colormap.png` dosyası (palet PNG, alfasız) her modele gömüldü; örnekleyici kaynaktaki gibi nearest (`magFilter 9728`, `minFilter 9984`).")
    lines.append("- Düz renkli materyallerde kaynak `roughnessFactor` korunur (Quaternius 0.5; Kenney cam kapları 0.5). Kaynak `emissiveFactor` alanları atılır.")
    lines.append("- `frying_pan_lid` ve `pot_stew_lid` (Kenney) kaynakta yarı saydam cam (`alphaMode BLEND`, `metallicFactor 0.5`) kullanır; sözleşme gereği **opak** düz renge çevrildi (alfa 1, metalik 0).")
    lines.append("- Nitelikler: yalnız `POSITION`, `NORMAL` ve yalnız dokulu primitive'lerde `TEXCOORD_0`. `TANGENT`, `COLOR_0`, `TEXCOORD_1+` ve kimlik amaçlı `KHR_texture_transform` atıldı; düz renkli modellerde UV katmanı yoktur.")
    lines.append("- Düğüm dönüşümleri geometriye gömüldü; sahne tek kimlik kök düğüm + tek mesh'tir (Kenney'nin çok köklü ve çocuk düğümlü sahneleri tek mesh'te primitive'lere birleştirildi).")
    lines.append("")
    lines.append("## Bütçe")
    lines.append("")
    b = t["budget"]
    lines.append("- PROP bütçesi: **≤ %d üçgen**, **≤ %d px doku**, **≤ %d MiB CPU tahmini**; %d/%d model uyumludur (`budget.fits = true`)." % (
        b["maxTriangles"], b["maxTexturePx"], b["maxCpuBytes"] // (1024 * 1024), t["models"], t["models"]))
    lines.append("- En büyük GLB: `%s` (%s bayt); en çok üçgen: `%s` (%d); en yüksek CPU tahmini: `%s` (%s bayt)." % (
        t["largestGlb"]["file"], fmt(t["largestGlb"]["bytes"]), t["maxTriangles"]["file"], t["maxTriangles"]["triangles"],
        t["maxCpuBytesEstimate"]["file"], fmt(t["maxCpuBytesEstimate"]["bytes"])))
    lines.append("- Decimation uygulanmadı (Faz 1'de eşiği aşan model yok; `decimatedModels = 0`).")
    lines.append("")
    lines.append("## Dosyalar")
    lines.append("")
    lines.append("- `manifest.json` — %d modelin kayıtları: kimlik, dosya, paket/kaynak, lisans, kategori/alt kategori, üçgen/köşe/nitelik, materyaller (sRGB + lineer renk, roughness, doku), dokular (boyut/sha256), sınırlar, ölçek, optimizasyonlar, CPU tahmini, bütçe, `renamedIds`." % t["models"])
    lines.append("- `VERIFY_REPORT.txt` — `tools/newpacks/verify_packs.py` özet raporu (yapısal + kaynak çapraz kontrolü).")
    lines.append("- `licenses/` — 2 kaynak paketin CC0 1.0 lisans metinleri.")
    lines.append("")
    lines.append("## Kapsam dışı / sonraki fazlar")
    lines.append("")
    lines.append("- `cooking_assets` (130 GLB, Tekken/Sketchfab toplu indirme) lisans metni beklediği için Faz 1'e alınmadı; lisans teyidinden sonra `kitchen/` altına eklenebilir.")
    lines.append("- Faz 2: `ultimate_furniture` + `ultimate_house_interior` (mobilya, banyo, mutfak cihazları) → `furniture/`, `bathroom/`, `interior/`.")
    lines.append("- Faz 3: `farm_buildings` → `buildings/`. Faz 4: `fantasy_props_megakit`, `medieval_village` (stil onayı alındı) + lisans teyidi sonrası `outdoor_decorations`, `survival_kit`, `survival_pack` → `decor/`, `props/`.")
    lines.append("")
    lines.append("## Yeniden üretim")
    lines.append("")
    lines.append("```powershell")
    lines.append("powershell -NoProfile -ExecutionPolicy Bypass -File tools/newpacks/run_packs.ps1 -Phase faz1")
    lines.append("```")
    lines.append("")
    lines.append("Ara adımlar: `extract_packs.ps1` (arşivleri `%TEMP%\\opencode\\newpacks\\extract` altına açar) → `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → çalışma GLB'leri) → `prepare_packs.py` (bu klasör) → `verify_packs.py` (`VERIFY_REPORT.txt`). Blender + gömülü Python depoya girmez; sabit yollar `run_packs.ps1` parametreleridir.")
    lines.append("")
    path = os.path.join(out_root, "README.md")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines))


def copy_licenses(out_root, licenses_dir, packs):
    lic_out = os.path.join(out_root, "licenses")
    os.makedirs(lic_out, exist_ok=True)
    for pack in sorted(packs):
        src = os.path.join(licenses_dir, pack, "License.txt")
        if not os.path.isfile(src):
            raise FileNotFoundError("license text missing: %s" % src)
        text = open(src, encoding="utf-8").read()
        if "CC0" not in text.upper():
            raise RuntimeError("license text for %s does not mention CC0" % pack)
        shutil.copyfile(src, os.path.join(lic_out, pack + "_License.txt"))


def clean_stale(out_root, keep_files):
    for area in ("food", "kitchen"):
        d = os.path.join(out_root, area)
        if not os.path.isdir(d):
            continue
        for f in os.listdir(d):
            if f.lower().endswith(".glb"):
                rel = "%s/%s" % (area, f)
                if rel not in keep_files:
                    os.remove(os.path.join(d, f))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--phase", default="faz1", choices=sorted(PHASES))
    ap.add_argument("--extract", required=True, help="extracted pack root (<workspace>/extract)")
    ap.add_argument("--work", required=True, help="prep work dir (blender outputs, textures)")
    ap.add_argument("--out", required=True, help="prepared output root (model_sources/prepared_packs_2026_12)")
    ap.add_argument("--licenses-dir", required=True, help="repo model_sources dir holding <pack>/License.txt")
    ap.add_argument("--resize-script", required=True, help="tools/newpacks/resize_textures.ps1")
    args = ap.parse_args()

    t0 = time.time()
    jobs, collisions = build_jobs(args.phase, args.extract, args.work)
    ctx = {
        "out_root": args.out,
        "textures": collect_textures(jobs, args.work, args.resize_script),
    }
    print("AVLU_NP_START phase=%s jobs=%d textures=%d" % (args.phase, len(jobs), len(ctx["textures"])))
    records = []
    for job in jobs:
        records.append(build_model(job, ctx))

    packs = PHASES[args.phase]
    os.makedirs(args.out, exist_ok=True)
    clean_stale(args.out, {r["file"] for r in records})
    copy_licenses(args.out, args.licenses_dir, packs)

    totals = build_totals(records)
    pack_counts = {}
    for r in records:
        pack_counts[r["pack"]] = pack_counts.get(r["pack"], 0) + 1
    manifest = {
        "generatedFor": "Avlu new model packs - Phase 1 (Food & Kitchen, CC0 packs)",
        "phase": args.phase,
        "preparedRoot": "model_sources/prepared_packs_2026_12/",
        "packs": pack_counts,
        "licenses": {p: PACK_LICENSE[p] for p in sorted(packs)},
        "totals": totals,
        "renamedIds": {
            "collisions": collisions,
            "prefixes": PACK_PREFIX,
            "mapping": {c: {p: "%s_%s" % (PACK_PREFIX[p], c) for p in sorted(packs)} for c in collisions},
        },
        "excluded": {
            "count": 0,
            "reason": "none in phase 1; Kenney FBX/OBJ copies and alternate formats are not ingested",
        },
        "models": records,
    }
    with open(os.path.join(args.out, "manifest.json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump(manifest, fh, indent=1, ensure_ascii=False)
        fh.write("\n")
    write_readme(args.out, manifest, args.phase, collisions)
    print("AVLU_NP_DONE models=%d bytes=%d tris=%d collisions=%d time=%.1fs" % (
        totals["models"], totals["glbBytes"], totals["triangles"], len(collisions), time.time() - t0))


if __name__ == "__main__":
    main()
