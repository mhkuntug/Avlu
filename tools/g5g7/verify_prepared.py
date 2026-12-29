#!/usr/bin/env python3
"""Avlu G5-G7 - independent verification of the prepared GLBs and manifest.

Runs on the prepared tree only (stdlib + numpy) and adds source cross-checks when
--stats/--extract/--work are supplied:

  * 70 expected GLBs, GLB 2.0 header/chunks, single embedded buffer, no URIs,
    no extensions, dense accessors, 4-byte alignment
  * scene roots: identity Armature / AnimalArmature, single static node for
    origin-0 hair, no matrices, skinned mesh nodes identity
  * skins: canonical 65-joint order for characters/outfits/mannequins, expected
    joint counts, valid inverseBindMatrices, root-joint scale rule
  * geometry: allowed attributes only (POSITION/NORMAL/TEXCOORD_0/JOINTS_0/
    WEIGHTS_0), no COLOR/TEXCOORD_1, weights normalised, indices in range,
    triangle budget 12000, CPU estimate <= 6 MiB
  * morphs: "Size" target with POSITION deltas only + weight 0 on outfits /
    modular parts (the 2 Head_Hood modular parts have no shape key and stay morph-free)
  * materials: alphaMode OPAQUE, metallic 0, doubleSided, textured roughness 1.0
    with sRGB baseColor + JPEG 512 (eye 256), flat colours sRGB factors
  * bounds: rest-pose skinned bounds (Avlu rig-parser rules), target heights,
    grounding offset before runtime BOTTOM_CENTER pivot
  * animations: LINEAR, valid accessors, monotonic times, expected clip counts
    (UAL1/UAL2 43, farm 6, animated 12-13), clip names, keyframe stats
  * with source inputs: material sRGB/roughness/texture names vs source,
    source triangle/vertex counts, joint order, rest TRS + root scaling,
    origin-0 bake, and semantic animation equivalence vs source (all channels
    sampled at source+output key times, dropped channels must be rest-equal)
  * with --manifest: schema/records/totals/excluded cross-checked vs the bytes

Exit code 1 on any error. Writes a concise ASCII report (--report or stdout).
"""
import argparse
import json
import os
import struct
import sys
from collections import Counter, defaultdict
from urllib.parse import unquote

import numpy as np

ARRAY_BUFFER = 34962
ELEMENT_ARRAY_BUFFER = 34963
MAX_TRIANGLES = 12000
MAX_TEXTURE_PX = 512
MAX_CPU_BYTES = 6 * 1024 * 1024
COMP_DTYPE = {
    5120: np.int8, 5121: np.uint8, 5122: np.int16,
    5123: np.uint16, 5125: np.uint32, 5126: np.float32,
}
TYPE_NCOMP = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}
ALLOWED_ATTRS = {"POSITION", "NORMAL", "TEXCOORD_0", "JOINTS_0", "WEIGHTS_0"}
REST_DEFAULT = {"translation": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0, 1.0], "scale": [1.0, 1.0, 1.0]}
COMPONENT_N = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4}

EXPECTED_TEX_DIMS = {
    "T_Eye_Brown": (256, 256),
    "T_Hair_1_BaseColor": (512, 512),
    "T_Hair_2_BaseColor": (512, 512),
    "T_Peasant_BaseColor": (512, 512),
    "T_Ranger_BaseColor": (512, 512),
    "T_Superhero_Female_Dark_BaseColor": (512, 512),
    "T_Superhero_Male_Dark": (512, 512),
}
EXPECTED_LICENSES = [
    "animated_animals_License.txt",
    "anim_lib_1_License.txt",
    "anim_lib_2_License.txt",
    "base_characters_License.txt",
    "farm_animals_License.txt",
    "outfits_License.txt",
]
FARM_ACTIONS = ["Death", "Idle", "Jump", "Run", "Walk", "WalkSlow"]
ANIMATED_ROOT_JOINTS = {"Body", "IKBackLeg.L", "IKFrontLeg.L", "IKBackLeg.R", "IKFrontLeg.R"}

HAIR_SPECS = [
    ("Eyebrows_Female", "eyebrows_female", "MI_Hair_2", "T_Hair_2_BaseColor"),
    ("Eyebrows_Regular", "eyebrows_regular", "MI_Hair_1", "T_Hair_1_BaseColor"),
    ("Hair_Beard", "hair_beard", "MI_Hair_1", "T_Hair_1_BaseColor"),
    ("Hair_Buns", "hair_buns", "MI_Hair_2", "T_Hair_2_BaseColor"),
    ("Hair_Buzzed", "hair_buzzed", "MI_Hair_1", "T_Hair_1_BaseColor"),
    ("Hair_BuzzedFemale", "hair_buzzed_female", "MI_Hair_1", "T_Hair_1_BaseColor"),
    ("Hair_Long", "hair_long", "MI_Hair_2", "T_Hair_2_BaseColor"),
    ("Hair_SimpleParted", "hair_simple_parted", "MI_Hair_1", "T_Hair_1_BaseColor"),
]
OUTFIT_SPECS = [
    ("Female_Peasant", "female_peasant", "MI_Peasant", "T_Peasant_BaseColor", True),
    ("Female_Ranger", "female_ranger", "MI_Ranger", "T_Ranger_BaseColor", True),
    ("Male_Peasant", "male_peasant", "MI_Peasant", "T_Peasant_BaseColor", False),
    ("Male_Ranger", "male_ranger", "MI_Ranger", "T_Ranger_BaseColor", True),
]
MODULAR_SPECS = [
    ("Female_Peasant_Arms", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Female_Peasant_Body", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Female_Peasant_Feet", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Female_Peasant_Legs", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Female_Ranger_Acc_Pauldrons", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Arms", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Arms_Bracer", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Body", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Body_Belts", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Feet_Boots", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Feet_Kneepads", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Head_Hood", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Female_Ranger_Legs", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Peasant_Arms", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Male_Peasant_Body", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Male_Peasant_Feet", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Male_Peasant_Legs", "MI_Peasant", "T_Peasant_BaseColor"),
    ("Male_Ranger_Acc_Pauldron", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Arms", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Arms_Bracer", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Body", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Body_Belts", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Feet_Boots", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Feet_Kneepads", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Head_Hood", "MI_Ranger", "T_Ranger_BaseColor"),
    ("Male_Ranger_Legs", "MI_Ranger", "T_Ranger_BaseColor"),
]
ANIMATED_SPECS = {
    "Alpaca": ("alpaca", 46, 13, 1.15),
    "Bull": ("bull", 42, 13, 1.60),
    "Cow": ("cow", 42, 13, 1.45),
    "Deer": ("deer", 46, 13, 1.25),
    "Donkey": ("donkey", 50, 13, 1.35),
    "Fox": ("fox", 51, 12, 0.45),
    "Horse": ("horse", 50, 13, 1.65),
    "Horse_White": ("horse_white", 50, 13, 1.65),
    "Husky": ("husky", 49, 12, 0.62),
    "ShibaInu": ("shiba_inu", 46, 12, 0.42),
    "Stag": ("stag", 38, 13, 1.55),
    "Wolf": ("wolf", 51, 12, 0.85),
}
FARM_SPECS = {
    "Cow": ("cow", 28, 1.45),
    "Horse": ("horse", 28, 1.65),
    "Llama": ("llama", 24, 1.75),
    "Pig": ("pig", 24, 0.85),
    "Pug": ("pug", 24, 0.32),
    "Sheep": ("sheep", 24, 0.85),
    "Zebra": ("zebra", 28, 1.55),
}
FLAT_SRGB_EXPECTED = {
    "ual1_standard": {"M_Main": [0.9059, 0.6667, 0.2275], "M_Joints": [0.6667, 0.4000, 0.8588]},
    "ual2_standard": {"M_Main": [0.9067, 0.6674, 0.2292], "M_Joints": [0.6655, 0.3982, 0.8582]},
    "mannequin_f": {"M_Main": [0.6632, 0.4675, 0.8590], "M_Joints": [0.9059, 0.6667, 0.2275]},
}


def build_expected():
    """Returns an ordered dict rel_path -> expected model metadata."""
    metas = {}

    def add(meta):
        meta.setdefault("textures", None)
        meta.setdefault("materials", None)
        meta.setdefault("flat_srgb", None)
        meta.setdefault("target_height", None)
        meta.setdefault("anims", None)
        meta.setdefault("morph", False)
        meta.setdefault("decimated", False)
        metas[meta["file"]] = meta

    for style, sid, mat, tex in HAIR_SPECS:
        add({"id": sid, "file": "characters/hair/%s.glb" % sid, "pack": "base_characters",
             "category": "CHARACTER", "subcategory": "hair", "kind": "hair_rigged",
             "joints": 65, "root_name": "Armature", "materials": [mat],
             "textures": {mat: tex}})
        add({"id": sid + "_origin0", "file": "characters/hair/%s_origin0.glb" % sid,
             "pack": "base_characters", "category": "CHARACTER", "subcategory": "hair",
             "kind": "hair_origin0", "joints": 0, "materials": [mat], "textures": {mat: tex}})
    for src_name, sid, mat, tex in (("Superhero_Female_FullBody", "body_female", None, None),
                                    ("Superhero_Male_FullBody", "body_male", None, None)):
        if sid == "body_female":
            mats = {"MI_Hair_2": "T_Hair_2_BaseColor", "MI_Eyes": "T_Eye_Brown",
                    "MI_Superhero_Female": "T_Superhero_Female_Dark_BaseColor"}
        else:
            mats = {"MI_Hair_1": "T_Hair_1_BaseColor", "MI_Eyes": "T_Eye_Brown",
                    "MI_Superhero_Male": "T_Superhero_Male_Dark"}
        add({"id": sid, "file": "characters/body/%s.glb" % sid, "pack": "base_characters",
             "category": "CHARACTER", "subcategory": "body", "kind": "body", "joints": 65,
             "root_name": "Armature", "decimated": True, "textures": mats})
    for src_name, sid, mat, tex, dec in OUTFIT_SPECS:
        add({"id": sid, "file": "outfits/%s.glb" % sid, "pack": "outfits_fantasy",
             "category": "CHARACTER", "subcategory": "outfit", "kind": "outfit", "joints": 65,
             "root_name": "Armature", "decimated": dec, "morph": True,
             "materials": [mat], "textures": {mat: tex}})
    for src_name, mat, tex in MODULAR_SPECS:
        sid = src_name.lower()
        add({"id": sid, "file": "outfits/modular/%s.glb" % sid, "pack": "outfits_fantasy",
             "category": "CHARACTER", "subcategory": "outfit_modular",
             "kind": "outfit_modular", "joints": 65, "root_name": "Armature",
             "morph": not src_name.endswith("_Head_Hood"), "materials": [mat],
             "textures": {mat: tex}})
    for sid, pack, anims, dec, flat in (
            ("ual1_standard", "anim_lib_1", 43, True, FLAT_SRGB_EXPECTED["ual1_standard"]),
            ("ual2_standard", "anim_lib_2", 43, True, FLAT_SRGB_EXPECTED["ual2_standard"]),
            ("mannequin_f", "anim_lib_2", None, True, FLAT_SRGB_EXPECTED["mannequin_f"])):
        add({"id": sid, "file": "animations/%s.glb" % sid, "pack": pack,
             "category": "CHARACTER", "subcategory": "animation_library",
             "kind": "mannequin" if sid == "mannequin_f" else "anim_lib",
             "joints": 65, "root_name": "Armature", "decimated": dec, "anims": anims,
             "materials": ["M_Main", "M_Joints"], "flat_srgb": flat})
    for src_name, (stem, joints, nanims, height) in ANIMATED_SPECS.items():
        add({"id": "animated_" + stem, "file": "animals/animated/%s.glb" % stem,
             "pack": "animated_animals", "category": "ANIMAL", "subcategory": "animated_animal",
             "kind": "animated", "joints": joints, "root_name": "AnimalArmature",
             "anims": nanims, "target_height": height})
    for src_name, (stem, joints, height) in FARM_SPECS.items():
        add({"id": "farm_" + stem, "file": "animals/farm/%s.glb" % stem, "pack": "farm_animals",
             "category": "ANIMAL", "subcategory": "farm_animal", "kind": "farm",
             "joints": joints, "root_name": "Armature", "anims": list(FARM_ACTIONS),
             "target_height": height})
    if len(metas) != 70:
        raise RuntimeError("expected table has %d models" % len(metas))
    return metas


# --------------------------------------------------------------------------------------
# GLB / glTF byte helpers
# --------------------------------------------------------------------------------------
def read_glb(path):
    data = open(path, "rb").read()
    if len(data) < 20:
        raise ValueError("too short")
    magic, version, length = struct.unpack_from("<4sII", data, 0)
    if magic != b"glTF" or version != 2:
        raise ValueError("bad GLB header")
    if length != len(data):
        raise ValueError("header length %d != file size %d" % (length, len(data)))
    jlen, jtype = struct.unpack_from("<II", data, 12)
    if jtype != 0x4E4F534A:
        raise ValueError("first chunk not JSON")
    if jlen % 4:
        raise ValueError("JSON chunk length not 4-byte aligned")
    js = json.loads(data[20:20 + jlen].decode("utf-8"))
    off = 20 + jlen
    if off + 8 > len(data):
        raise ValueError("missing BIN chunk")
    blen, btype = struct.unpack_from("<II", data, off)
    if btype != 0x004E4942:
        raise ValueError("second chunk not BIN")
    if blen % 4:
        raise ValueError("BIN chunk length not 4-byte aligned")
    if off + 8 + blen != len(data):
        raise ValueError("trailing bytes or truncated BIN chunk")
    if len(js.get("buffers", [])) != 1 or js["buffers"][0].get("byteLength") != blen:
        raise ValueError("buffer byteLength mismatch")
    return js, data[off + 8:off + 8 + blen]


def load_source_doc(path):
    raw = open(path, "rb").read()
    if path.lower().endswith(".glb"):
        magic, version, length = struct.unpack_from("<4sII", raw, 0)
        if magic != b"glTF" or version != 2 or length != len(raw):
            raise ValueError("bad source GLB %s" % path)
        jlen, jtype = struct.unpack_from("<II", raw, 12)
        js = json.loads(raw[20:20 + jlen].decode("utf-8"))
        off = 20 + jlen
        blen, btype = struct.unpack_from("<II", raw, off)
        return js, [raw[off + 8:off + 8 + blen]]
    js = json.loads(raw.decode("utf-8-sig"))
    base = os.path.dirname(path)
    bufs = []
    for b in js.get("buffers", []):
        uri = b.get("uri", "")
        if not uri:
            bufs.append(b"")
        elif uri.startswith("data:"):
            import base64
            bufs.append(base64.b64decode(uri.partition(",")[2]))
        else:
            bufs.append(open(os.path.join(base, unquote(uri)), "rb").read())
    return js, bufs


def _buf(bufs, i):
    if isinstance(bufs, (bytes, bytearray, memoryview)):
        if i != 0:
            raise ValueError("only buffer 0 present")
        return bufs
    return bufs[i]


def read_accessor(js, bufs, idx):
    """Dense raw-component array (count, ncomp); supports byteStride and sparse."""
    acc = js["accessors"][idx]
    ctype = acc["componentType"]
    dtype = np.dtype(COMP_DTYPE[ctype]).newbyteorder("<")
    ncomp = TYPE_NCOMP[acc["type"]]
    count = int(acc["count"])
    if "bufferView" in acc:
        bv = js["bufferViews"][acc["bufferView"]]
        buf = _buf(bufs, bv.get("buffer", 0))
        start = bv.get("byteOffset", 0) + acc.get("byteOffset", 0)
        stride = bv.get("byteStride") or dtype.itemsize * ncomp
        if start < 0 or count < 0 or (count and start + (count - 1) * stride + dtype.itemsize * ncomp > len(buf)):
            raise ValueError("accessor %d out of buffer bounds" % idx)
        if stride == dtype.itemsize * ncomp:
            arr = np.frombuffer(buf, dtype=dtype, count=count * ncomp, offset=start).reshape(count, ncomp).copy()
        else:
            raw = np.frombuffer(buf, dtype=np.uint8, count=stride * count, offset=start)
            rows = np.stack([raw[i * stride:i * stride + dtype.itemsize * ncomp].view(dtype) for i in range(count)])
            arr = rows.reshape(count, ncomp).copy()
    else:
        arr = np.zeros((count, ncomp), dtype=dtype)
    sparse = acc.get("sparse")
    if sparse:
        scount = int(sparse["count"])
        ind = sparse["indices"]
        vals = sparse["values"]
        ibv = js["bufferViews"][ind["bufferView"]]
        vbv = js["bufferViews"][vals["bufferView"]]
        idt = np.dtype(COMP_DTYPE[ind["componentType"]]).newbyteorder("<")
        ioff = ibv.get("byteOffset", 0) + ind.get("byteOffset", 0)
        voff = vbv.get("byteOffset", 0) + vals.get("byteOffset", 0)
        indices = np.frombuffer(_buf(bufs, ibv.get("buffer", 0)), dtype=idt, count=scount, offset=ioff).astype(np.int64)
        vdata = np.frombuffer(_buf(bufs, vbv.get("buffer", 0)), dtype=dtype, count=scount * ncomp,
                              offset=voff).reshape(scount, ncomp)
        arr[indices] = vdata
    return arr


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
        while i + 4 <= len(blob):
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
            if i + 4 > len(blob):
                break
            seglen = struct.unpack_from(">H", blob, i + 2)[0]
            i += 2 + seglen
        raise ValueError("JPEG SOF not found")
    raise ValueError("unknown mime " + str(mime))


def srgb_encode(c):
    c = max(0.0, min(1.0, float(c)))
    return 12.92 * c if c <= 0.0031308 else 1.055 * (c ** (1.0 / 2.4)) - 0.055


def node_local_matrix(n):
    if "matrix" in n:
        return np.array(n["matrix"], dtype=np.float64).reshape(4, 4).T
    t = np.array(n.get("translation", [0.0, 0.0, 0.0]), dtype=np.float64)
    q = np.array(n.get("rotation", [0.0, 0.0, 0.0, 1.0]), dtype=np.float64)
    ln = np.linalg.norm(q)
    if ln > 0:
        q = q / ln
    s = np.array(n.get("scale", [1.0, 1.0, 1.0]), dtype=np.float64)
    x, y, z, w = q
    r = np.array([
        [1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
        [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
        [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)],
    ])
    m = np.eye(4)
    m[:3, :3] = r * s[None, :]
    m[:3, 3] = t
    return m


def node_parents(nodes):
    parent = {}
    for i, n in enumerate(nodes):
        for c in n.get("children", []):
            parent[c] = i
    return parent


def node_has_transform(n):
    return any(k in n for k in ("translation", "rotation", "scale", "matrix"))


def compute_avlu_bounds(js, binc):
    """Rest-pose world bounds with Avlu's rig rules.

    Skinned joints only inherit transforms from joint parents (non-joint ancestors
    such as Armature/AnimalArmature are ignored, matching Farm3DGltfRigParser).
    Non-skinned mesh nodes use their full node hierarchy world transform.
    """
    nodes = js["nodes"]
    parent = node_parents(nodes)
    skins = js.get("skins") or []
    skin_mats = None
    if skins:
        skin = skins[0]
        ibm = read_accessor(js, binc, skin["inverseBindMatrices"]).astype(np.float64).reshape(-1, 4, 4)
        ibm = np.transpose(ibm, (0, 2, 1))
        jset = set(skin["joints"])
        memo = {}

        def jworld(j):
            if j in memo:
                return memo[j]
            local = node_local_matrix(nodes[j])
            p = parent.get(j)
            m = jworld(p) @ local if p in jset else local
            memo[j] = m
            return m

        skin_mats = np.stack([jworld(j) @ ibm[k] for k, j in enumerate(skin["joints"])])
    wmemo = {}

    def fworld(i):
        if i not in wmemo:
            m = node_local_matrix(nodes[i])
            if i in parent:
                m = fworld(parent[i]) @ m
            wmemo[i] = m
        return wmemo[i]

    mn = np.full(3, np.inf)
    mx = np.full(3, -np.inf)
    for i, n in enumerate(nodes):
        if "mesh" not in n:
            continue
        for prim in js["meshes"][n["mesh"]]["primitives"]:
            pos = read_accessor(js, binc, prim["attributes"]["POSITION"]).astype(np.float64)
            if "skin" in n:
                if skin_mats is None or n["skin"] != 0:
                    raise ValueError("mesh node %r uses missing skin" % n.get("name"))
                joints = read_accessor(js, binc, prim["attributes"]["JOINTS_0"]).astype(np.int64)
                wacc = js["accessors"][prim["attributes"]["WEIGHTS_0"]]
                weights = read_accessor(js, binc, prim["attributes"]["WEIGHTS_0"]).astype(np.float64)
                if wacc.get("normalized"):
                    weights = weights / float(np.iinfo(COMP_DTYPE[wacc["componentType"]]).max)
                ph = np.concatenate([pos, np.ones((len(pos), 1))], axis=1)
                out = np.zeros((len(pos), 3), dtype=np.float64)
                for k in range(joints.shape[1]):
                    jj = np.clip(joints[:, k], 0, len(skin_mats) - 1)
                    out += weights[:, k:k + 1] * np.einsum("nij,nj->ni", skin_mats[jj], ph)[:, :3]
                p = out
            else:
                w = fworld(i)
                p = pos @ w[:3, :3].T + w[:3, 3]
            mn = np.minimum(mn, p.min(axis=0))
            mx = np.maximum(mx, p.max(axis=0))
    if not np.all(np.isfinite(mn)):
        raise ValueError("no geometry")
    return mn, mx


# --------------------------------------------------------------------------------------
# structural validation of one prepared GLB
# --------------------------------------------------------------------------------------
def validate_model(meta, js, binc, canonical_joints, add_error):
    rel = meta["file"]
    errors = []

    def err(msg):
        errors.append("%s: %s" % (rel, msg))

    audit = {"file": rel, "id": meta["id"], "kind": meta["kind"], "errors": errors}

    # ---- asset / json envelope ---------------------------------------------------------
    asset = js.get("asset") or {}
    if asset.get("version") != "2.0":
        err("asset.version %r != 2.0" % asset.get("version"))
    if not str(asset.get("generator", "")).startswith("Avlu G5-G7 prep"):
        err("unexpected generator %r" % asset.get("generator"))
    if js.get("extensionsUsed") or js.get("extensionsRequired"):
        err("extensionsUsed/extensionsRequired present")
    if "extensions" in js:
        err("top-level extensions present")
    b = js.get("buffers") or []
    if len(b) != 1 or "uri" in b[0]:
        err("expected single embedded buffer")
    bvs = js.get("bufferViews") or []
    for i, bv in enumerate(bvs):
        off = bv.get("byteOffset", 0)
        ln = bv.get("byteLength", -1)
        if bv.get("buffer") != 0 or off < 0 or ln <= 0 or off + ln > len(binc):
            err("bufferView %d out of bounds" % i)
        elif off % 4:
            err("bufferView %d offset %d not 4-byte aligned" % (i, off))
    accs = js.get("accessors") or []
    for i, acc in enumerate(accs):
        if "sparse" in acc:
            err("accessor %d is sparse" % i)
        if "bufferView" not in acc:
            err("accessor %d has no bufferView" % i)

    # ---- images / textures -------------------------------------------------------------
    expected_tex = meta.get("textures") or {}
    images = js.get("images") or []
    textures = js.get("textures") or []
    img_info = {}
    if expected_tex:
        if not images:
            err("expected embedded textures, none found")
    else:
        if images or textures or js.get("samplers"):
            err("flat model embeds textures/samplers")
    for i, im in enumerate(images):
        if "uri" in im:
            err("image %d has uri" % i)
        if im.get("mimeType") != "image/jpeg":
            err("image %d mimeType %r != image/jpeg" % (i, im.get("mimeType")))
        if "bufferView" not in im:
            err("image %d has no bufferView" % i)
            continue
        bv = bvs[im["bufferView"]]
        blob = binc[bv.get("byteOffset", 0): bv.get("byteOffset", 0) + bv["byteLength"]]
        w, h = image_dims(blob, im.get("mimeType"))
        name = im.get("name", "")
        exp_dims = EXPECTED_TEX_DIMS.get(name)
        if exp_dims is None:
            err("unexpected texture name %r" % name)
        elif (w, h) != exp_dims:
            err("texture %s is %dx%d, expected %dx%d" % (name, w, h, exp_dims[0], exp_dims[1]))
        if max(w, h) > MAX_TEXTURE_PX:
            err("texture %s exceeds %d px" % (name, MAX_TEXTURE_PX))
        img_info[i] = {"name": name, "width": w, "height": h, "bytes": len(blob), "format": "jpg"}
    tex_names = {}
    if expected_tex and len(textures) != len(images):
        err("texture count %d != image count %d" % (len(textures), len(images)))
    if textures and not js.get("samplers"):
        err("textures without sampler")
    for ti, tx in enumerate(textures):
        if "uri" in tx:
            err("texture %d has uri" % ti)
        src = tx.get("source")
        if not isinstance(src, int) or src not in img_info:
            err("texture %d bad source %r" % (ti, src))
        else:
            tex_names[ti] = img_info[src]["name"]
        if "sampler" in tx and not (isinstance(tx["sampler"], int) and 0 <= tx["sampler"] < len(js.get("samplers", []))):
            err("texture %d bad sampler" % ti)
    if expected_tex:
        want = set(expected_tex.values())
        got = {v["name"] for v in img_info.values()}
        if got != want or len(images) != len(want):
            err("embedded textures %r != expected %r" % (sorted(got), sorted(want)))

    # ---- materials ---------------------------------------------------------------------
    mats = js.get("materials") or []
    if not mats:
        err("no materials")
    mat_names = []
    mat_audit = []
    mat_by_name = {}
    for mi, m in enumerate(mats):
        extra = set(m.keys()) - {"name", "doubleSided", "alphaMode", "pbrMetallicRoughness"}
        if extra:
            err("material %r has extra keys %r" % (m.get("name"), sorted(extra)))
        name = m.get("name")
        if not isinstance(name, str) or not name:
            err("material %d without name" % mi)
            name = "?"
        mat_names.append(name)
        if name in mat_by_name:
            err("duplicate material name %r" % name)
        if m.get("alphaMode") != "OPAQUE":
            err("material %r alphaMode %r != OPAQUE" % (name, m.get("alphaMode")))
        if "alphaCutoff" in m:
            err("material %r has alphaCutoff" % name)
        if m.get("doubleSided") is not True:
            err("material %r doubleSided != true" % name)
        if "extensions" in m:
            err("material %r has extensions" % name)
        pbr = m.get("pbrMetallicRoughness")
        if not isinstance(pbr, dict):
            err("material %r has no pbrMetallicRoughness" % name)
            continue
        extra = set(pbr.keys()) - {"baseColorFactor", "baseColorTexture", "metallicFactor", "roughnessFactor"}
        if extra:
            err("material %r pbr has extra keys %r" % (name, sorted(extra)))
        metallic = pbr.get("metallicFactor")
        if not isinstance(metallic, (int, float)) or abs(float(metallic)) > 1e-9:
            err("material %r metallicFactor %r != 0" % (name, metallic))
        rough = pbr.get("roughnessFactor")
        if not isinstance(rough, (int, float)) or not (0.0 <= float(rough) <= 1.0):
            err("material %r bad roughnessFactor %r" % (name, rough))
            rough = 1.0
        bcf = pbr.get("baseColorFactor")
        if not (isinstance(bcf, list) and len(bcf) == 4 and all(isinstance(x, (int, float)) for x in bcf)):
            err("material %r bad baseColorFactor %r" % (name, bcf))
            bcf = [1.0, 1.0, 1.0, 1.0]
        if abs(float(bcf[3]) - 1.0) > 1e-6:
            err("material %r baseColorFactor alpha %r" % (name, bcf[3]))
        if any(not (-1e-6 <= float(x) <= 1.000001) for x in bcf[:3]):
            err("material %r baseColorFactor out of range %r" % (name, bcf[:3]))
        tex_ref = pbr.get("baseColorTexture")
        tex_name = None
        if tex_ref is not None:
            if not isinstance(tex_ref, dict) or not isinstance(tex_ref.get("index"), int):
                err("material %r bad baseColorTexture" % name)
            else:
                ti = tex_ref["index"]
                if not (0 <= ti < len(textures)):
                    err("material %r baseColorTexture index %r out of range" % (name, ti))
                else:
                    tex_name = tex_names.get(ti)
        is_textured = bool(expected_tex)
        if is_textured:
            if name not in expected_tex:
                err("unexpected textured material %r" % name)
            elif tex_name != expected_tex[name]:
                err("material %r texture %r != expected %r" % (name, tex_name, expected_tex[name]))
            if tex_name is None:
                err("textured material %r lacks baseColorTexture" % name)
            if any(abs(float(x) - 1.0) > 1e-6 for x in bcf[:3]):
                err("textured material %r baseColorFactor %r != white" % (name, bcf[:3]))
            if abs(float(rough) - 1.0) > 1e-6:
                err("textured material %r roughnessFactor %r != 1.0" % (name, rough))
        else:
            if tex_name is not None:
                err("flat material %r has baseColorTexture" % name)
            if abs(float(rough) - 0.5) > 1e-4:
                err("flat material %r roughnessFactor %r != 0.5" % (name, rough))
            if meta.get("flat_srgb") is not None:
                exp = meta["flat_srgb"].get(name)
                if exp is None:
                    err("unexpected flat material %r" % name)
                elif any(abs(float(a) - float(e)) > 4e-4 for a, e in zip(bcf[:3], exp)):
                    err("material %r baseColorFactor %r != sRGB expected %r" % (name, [round(float(x), 4) for x in bcf[:3]], exp))
        rec = {
            "name": name,
            "baseColorSrgb": [round(float(x), 4) for x in bcf[:3]],
            "baseColorLinear": [round(float(x), 4) for x in bcf[:3]],
            "roughness": round(float(rough), 4),
            "metallic": 0.0,
            "alphaMode": "OPAQUE",
            "texture": tex_name,
        }
        mat_audit.append(rec)
        mat_by_name[name] = rec
    if expected_tex and set(mat_names) != set(expected_tex.keys()):
        err("material names %r != expected %r" % (sorted(mat_names), sorted(expected_tex.keys())))
    if meta.get("materials") is not None and mat_names != meta["materials"]:
        err("material order/names %r != expected %r" % (mat_names, meta["materials"]))
    audit["materials"] = mat_audit

    # ---- nodes / scene / skins ---------------------------------------------------------
    nodes = js.get("nodes") or []
    if not nodes:
        err("no nodes")
        return audit
    scenes = js.get("scenes") or []
    if len(scenes) != 1 or js.get("scene", 0) != 0:
        err("expected exactly one scene (index 0)")
    roots = (scenes[0].get("nodes") if scenes else None) or []
    if len(roots) != 1 or not isinstance(roots[0], int) or not (0 <= roots[0] < len(nodes)):
        err("expected exactly one valid scene root, got %r" % (roots,))
        return audit
    root_idx = roots[0]
    root = nodes[root_idx]
    node_names = [n.get("name", "") for n in nodes]
    if len(set(node_names)) != len(node_names):
        err("duplicate node names present")
    parent = {}
    for i, n in enumerate(nodes):
        for c in n.get("children", []):
            if not isinstance(c, int) or not (0 <= c < len(nodes)):
                err("node %d has invalid child %r" % (i, c))
            elif c in parent:
                err("node %d has multiple parents" % c)
            else:
                parent[c] = i
    seen = set([root_idx])
    stack = [root_idx]
    while stack:
        cur = stack.pop()
        for c in nodes[cur].get("children", []):
            if isinstance(c, int) and 0 <= c < len(nodes) and c not in seen:
                seen.add(c)
                stack.append(c)
    if len(seen) != len(nodes):
        err("%d unreachable nodes" % (len(nodes) - len(seen)))
    for i, n in enumerate(nodes):
        if "matrix" in n:
            err("node %r uses matrix" % n.get("name"))
    if meta["kind"] == "hair_origin0":
        if len(nodes) != 1 or root_idx != 0 or "mesh" not in root or root.get("children"):
            err("origin-0 hair must be one mesh node at scene root")
        if node_has_transform(root):
            err("origin-0 hair root still has transform")
    else:
        if root.get("name") != meta["root_name"] or root.get("mesh") is not None:
            err("scene root %r != expected %r" % (root.get("name"), meta["root_name"]))
        if node_has_transform(root):
            err("scene root %r has transform" % root.get("name"))

    skins = js.get("skins") or []
    joints_idx = []
    jset = set()
    joint_names = []
    root_joints = []
    if meta["joints"] == 0:
        if skins:
            err("static model has %d skins" % len(skins))
    else:
        if len(skins) != 1:
            err("expected 1 skin, got %d" % len(skins))
        if skins:
            skin = skins[0]
            joints_idx = skin.get("joints") or []
            if len(joints_idx) != meta["joints"]:
                err("skin joints %d != expected %d" % (len(joints_idx), meta["joints"]))
            if any(not isinstance(j, int) or not (0 <= j < len(nodes)) for j in joints_idx):
                err("skin has invalid joint index")
            else:
                jset = set(joints_idx)
                if len(jset) != len(joints_idx):
                    err("duplicate joint indices in skin")
                joint_names = [nodes[j].get("name", "?") for j in joints_idx]
                if meta["joints"] == 65:
                    if canonical_joints is None:
                        err("no canonical 65-joint reference available")
                    elif joint_names != canonical_joints:
                        err("joint order/names differ from canonical 65-joint list")
                root_joints = [nodes[j].get("name", "?") for j in joints_idx if parent.get(j) not in jset]
                if meta["kind"] == "animated":
                    if set(root_joints) != ANIMATED_ROOT_JOINTS or len(root_joints) != 5:
                        err("animated animal root joints %r != expected 5" % (root_joints,))
                if meta["kind"] == "farm":
                    if len(root_joints) != 1:
                        err("farm animal expected 1 root joint, got %r" % (root_joints,))
                for j in joints_idx:
                    p = parent.get(j)
                    while p is not None and p not in jset:
                        if node_has_transform(nodes[p]):
                            err("joint %r has transformed non-joint ancestor %r" % (nodes[j].get("name"), nodes[p].get("name")))
                        p = parent.get(p)
            ibm_ref = skin.get("inverseBindMatrices")
            if not isinstance(ibm_ref, int) or not (0 <= ibm_ref < len(accs)):
                err("skin lacks valid inverseBindMatrices")
            else:
                iacc = accs[ibm_ref]
                if iacc.get("type") != "MAT4" or iacc.get("componentType") != 5126 or iacc.get("count") != len(joints_idx):
                    err("inverseBindMatrices accessor shape/type/count wrong")
                else:
                    ibm = read_accessor(js, binc, ibm_ref)
                    if not np.all(np.isfinite(ibm)):
                        err("inverseBindMatrices contains non-finite values")
    audit["joint_names"] = joint_names
    audit["root_joints"] = root_joints

    # ---- mesh nodes and geometry -------------------------------------------------------
    meshes = js.get("meshes") or []
    if not meshes:
        err("no meshes")
    mesh_nodes = [i for i, n in enumerate(nodes) if "mesh" in n]
    if not mesh_nodes:
        err("no mesh nodes")
    mesh_to_node = {}
    unskinned = []
    for i in mesh_nodes:
        n = nodes[i]
        mi = n.get("mesh")
        if not isinstance(mi, int) or not (0 <= mi < len(meshes)):
            err("mesh node %r bad mesh index %r" % (n.get("name"), mi))
            continue
        if mi in mesh_to_node:
            err("mesh %d referenced by multiple nodes" % mi)
        mesh_to_node[mi] = i
        if n.get("children"):
            err("mesh node %r has children" % n.get("name"))
        if meta["kind"] == "hair_origin0":
            if "skin" in n:
                err("origin-0 hair mesh node has skin")
            if node_has_transform(n):
                err("origin-0 hair mesh node has transform")
        elif meta["kind"] == "animated" and n.get("name") == "Stag_Horns":
            unskinned.append(i)
            if "skin" in n:
                err("Stag_Horns unexpectedly skinned")
            if parent.get(i) not in jset:
                err("Stag_Horns must be parented to a joint")
        else:
            if "skin" not in n:
                err("mesh node %r is not skinned" % n.get("name"))
            elif n["skin"] != 0:
                err("mesh node %r bad skin index %r" % (n.get("name"), n["skin"]))
            if node_has_transform(n):
                err("skinned mesh node %r has transform" % n.get("name"))
    for mi in range(len(meshes)):
        if mi not in mesh_to_node:
            err("mesh %d (%r) is not referenced by any node" % (mi, meshes[mi].get("name")))
    if meta["kind"] == "body" and len(mesh_nodes) != 3:
        err("body expected 3 mesh nodes, got %d" % len(mesh_nodes))
    if meta["kind"] in ("hair_rigged", "hair_origin0", "outfit_modular", "anim_lib", "mannequin", "farm") and len(mesh_nodes) != 1:
        err("%s expected 1 mesh node, got %d" % (meta["kind"], len(mesh_nodes)))
    if meta["kind"] == "animated":
        want_mesh_nodes = 2 if meta["id"] == "animated_stag" else 1
        if len(mesh_nodes) != want_mesh_nodes:
            err("animated expected %d mesh nodes, got %d" % (want_mesh_nodes, len(mesh_nodes)))

    tris = 0
    verts = 0
    prims = 0
    attrs_seen = set()
    morph_prims = 0
    morph_names = set()
    acc_cache = {}

    def cached_read(aidx):
        if aidx not in acc_cache:
            acc_cache[aidx] = read_accessor(js, binc, aidx)
        return acc_cache[aidx]

    for mi, mesh in enumerate(meshes):
        node_idx = mesh_to_node.get(mi)
        skinned = bool(node_idx is not None and "skin" in nodes[node_idx])
        mesh_weight_meta = False
        mesh_target_counts = []
        for pi, prim in enumerate(mesh.get("primitives") or []):
            prims += 1
            tag = "mesh %r prim %d" % (mesh.get("name"), pi)
            if prim.get("mode", 4) != 4:
                err("%s mode %r != 4" % (tag, prim.get("mode")))
            if not isinstance(prim.get("material"), int) or not (0 <= prim["material"] < len(mats)):
                err("%s bad material index" % tag)
                mat_name = None
            else:
                mat_name = mats[prim["material"]].get("name")
            attrs = prim.get("attributes") or {}
            extra_attrs = set(attrs.keys()) - ALLOWED_ATTRS
            if extra_attrs:
                err("%s has disallowed attributes %r" % (tag, sorted(extra_attrs)))
            if "POSITION" not in attrs or "NORMAL" not in attrs:
                err("%s lacks POSITION/NORMAL" % tag)
                continue
            attrs_seen.update(attrs.keys())
            if skinned:
                if "JOINTS_0" not in attrs or "WEIGHTS_0" not in attrs:
                    err("%s skinned primitive lacks JOINTS_0/WEIGHTS_0" % tag)
            else:
                if "JOINTS_0" in attrs or "WEIGHTS_0" in attrs:
                    err("%s unskinned primitive has JOINTS/WEIGHTS" % tag)
            if expected_tex and "TEXCOORD_0" not in attrs:
                err("%s textured primitive lacks TEXCOORD_0" % tag)
            if not expected_tex and "TEXCOORD_0" in attrs:
                err("%s flat primitive keeps TEXCOORD_0" % tag)

            pos_acc = accs[attrs["POSITION"]]
            if pos_acc.get("type") != "VEC3" or pos_acc.get("componentType") != 5126:
                err("%s POSITION not VEC3/float32" % tag)
                continue
            vcount = int(pos_acc["count"])
            if vcount <= 0:
                err("%s POSITION has 0 vertices" % tag)
                continue
            pos = cached_read(attrs["POSITION"]).astype(np.float64)
            if not np.all(np.isfinite(pos)):
                err("%s POSITION non-finite" % tag)
            if "min" not in pos_acc or "max" not in pos_acc or len(pos_acc["min"]) != 3 or len(pos_acc["max"]) != 3:
                err("%s POSITION lacks min/max" % tag)
            else:
                amin = pos.min(axis=0)
                amax = pos.max(axis=0)
                for k in range(3):
                    if abs(pos_acc["min"][k] - amin[k]) > 2e-4 + 1e-5 * abs(amin[k]) or abs(pos_acc["max"][k] - amax[k]) > 2e-4 + 1e-5 * abs(amax[k]):
                        err("%s POSITION min/max mismatch" % tag)
                        break
            n_acc = accs[attrs["NORMAL"]]
            if n_acc.get("type") != "VEC3" or n_acc.get("componentType") != 5126 or n_acc.get("count") != vcount:
                err("%s NORMAL accessor mismatch" % tag)
            else:
                nrm = cached_read(attrs["NORMAL"]).astype(np.float64)
                if not np.all(np.isfinite(nrm)):
                    err("%s NORMAL non-finite" % tag)
                else:
                    nl = np.linalg.norm(nrm, axis=1)
                    if np.any((nl < 0.9) | (nl > 1.1)):
                        err("%s NORMAL not unit length (min %.3f max %.3f)" % (tag, nl.min(), nl.max()))
            if "TEXCOORD_0" in attrs:
                t_acc = accs[attrs["TEXCOORD_0"]]
                if t_acc.get("type") != "VEC2" or t_acc.get("componentType") != 5126 or t_acc.get("count") != vcount:
                    err("%s TEXCOORD_0 accessor mismatch" % tag)
                elif not np.all(np.isfinite(cached_read(attrs["TEXCOORD_0"]))):
                    err("%s TEXCOORD_0 non-finite" % tag)
            if skinned and "JOINTS_0" in attrs and "WEIGHTS_0" in attrs:
                j_acc = accs[attrs["JOINTS_0"]]
                w_acc = accs[attrs["WEIGHTS_0"]]
                if j_acc.get("type") != "VEC4" or j_acc.get("componentType") not in (5121, 5123) or j_acc.get("normalized"):
                    err("%s JOINTS_0 accessor type wrong" % tag)
                elif j_acc.get("count") != vcount:
                    err("%s JOINTS_0 count mismatch" % tag)
                else:
                    jarr = cached_read(attrs["JOINTS_0"]).astype(np.int64)
                    if np.any(jarr < 0) or (jarr.size and int(jarr.max()) >= len(joints_idx)):
                        err("%s JOINTS_0 index out of range" % tag)
                if w_acc.get("type") != "VEC4" or w_acc.get("componentType") != 5126 or w_acc.get("normalized"):
                    err("%s WEIGHTS_0 accessor type wrong" % tag)
                elif w_acc.get("count") != vcount:
                    err("%s WEIGHTS_0 count mismatch" % tag)
                else:
                    warr = cached_read(attrs["WEIGHTS_0"]).astype(np.float64)
                    if not np.all(np.isfinite(warr)) or np.any(warr < -1e-5):
                        err("%s WEIGHTS_0 invalid values" % tag)
                    else:
                        wsum = warr.sum(axis=1)
                        if np.any(np.abs(wsum - 1.0) > 2e-3):
                            err("%s WEIGHTS_0 sums not 1 (min %.4f max %.4f)" % (tag, wsum.min(), wsum.max()))
                        if np.any(warr.max(axis=1) <= 0):
                            err("%s has zero-weight vertices" % tag)
            if "indices" not in prim:
                err("%s not indexed" % tag)
                continue
            i_acc = accs[prim["indices"]]
            if i_acc.get("type") != "SCALAR" or i_acc.get("componentType") not in (5121, 5123, 5125):
                err("%s bad index accessor" % tag)
                continue
            icount = int(i_acc["count"])
            if icount == 0 or icount % 3:
                err("%s index count %d not a positive multiple of 3" % (tag, icount))
                continue
            iarr = cached_read(prim["indices"]).reshape(-1).astype(np.int64)
            if iarr.min() < 0 or iarr.max() >= vcount:
                err("%s index out of range [%d,%d] for %d verts" % (tag, iarr.min(), iarr.max(), vcount))
            tris += icount // 3
            verts += vcount
            # morph targets
            targets = prim.get("targets") or []
            mesh_target_counts.append(len(targets))
            if targets:
                mesh_weight_meta = True
                for ti, tg in enumerate(targets):
                    extra_k = set(tg.keys()) - {"POSITION"}
                    if extra_k:
                        err("%s morph target %d has extra attributes %r" % (tag, ti, sorted(extra_k)))
                    if "POSITION" not in tg:
                        err("%s morph target %d lacks POSITION" % (tag, ti))
                        continue
                    ta = accs[tg["POSITION"]]
                    if ta.get("type") != "VEC3" or ta.get("componentType") != 5126 or ta.get("count") != vcount:
                        err("%s morph target %d POSITION accessor mismatch" % (tag, ti))
                    else:
                        td = cached_read(tg["POSITION"]).astype(np.float64)
                        if not np.all(np.isfinite(td)):
                            err("%s morph target %d non-finite" % (tag, ti))
                        if float(np.abs(td).max()) <= 1e-8:
                            err("%s morph target %d is all-zero" % (tag, ti))
                morph_prims += 1
        if mesh_target_counts and any(c > 0 for c in mesh_target_counts):
            if len(set(mesh_target_counts)) != 1:
                err("mesh %r primitives have inconsistent morph target counts %r" % (mesh.get("name"), mesh_target_counts))
            ntargets = mesh_target_counts[0]
            weights = mesh.get("weights")
            if not isinstance(weights, list) or len(weights) != ntargets or any(abs(float(w)) > 1e-6 for w in weights):
                err("mesh %r morph weights %r not zero" % (mesh.get("name"), weights))
            tn = (mesh.get("extras") or {}).get("targetNames")
            if not isinstance(tn, list) or len(tn) != ntargets or any(x != "Size" for x in tn):
                err("mesh %r targetNames %r != ['Size']" % (mesh.get("name"), tn))
            else:
                morph_names.update(tn)
        elif mesh_target_counts and any(c == 0 for c in mesh_target_counts):
            err("mesh %r mixes morph and non-morph primitives" % mesh.get("name"))
        else:
            if "weights" in mesh or (mesh.get("extras") or {}).get("targetNames"):
                err("mesh %r has orphan morph metadata" % mesh.get("name"))

    if meta["morph"]:
        if morph_prims == 0 or morph_names != {"Size"}:
            err("expected morph target 'Size' present, found prims=%d names=%r" % (morph_prims, sorted(morph_names)))
    else:
        if morph_prims or morph_names:
            err("unexpected morph targets (prims=%d names=%r)" % (morph_prims, sorted(morph_names)))
    audit["triangles"] = tris
    audit["vertices"] = verts
    audit["primitives"] = prims
    audit["attributes"] = sorted(attrs_seen)
    audit["joints"] = len(joints_idx) if meta["joints"] else 0
    audit["morphTargets"] = ([{"name": "Size", "primitives": morph_prims, "defaultWeight": 0.0}] if morph_prims else None)
    audit["textures"] = [img_info[i] for i in sorted(img_info)]
    # cpu budget
    tex_dims = [(t["width"], t["height"]) for t in audit["textures"]]
    cpu = tris * 3 * 72 + sum(w * h * 4 for w, h in tex_dims)
    audit["cpuBytesEstimate"] = cpu
    if tris > MAX_TRIANGLES:
        err("%d triangles exceeds %d" % (tris, MAX_TRIANGLES))
    if cpu > MAX_CPU_BYTES:
        err("cpu estimate %d exceeds %d" % (cpu, MAX_CPU_BYTES))
    if any(max(w, h) > MAX_TEXTURE_PX for w, h in tex_dims):
        err("texture exceeds %d px" % MAX_TEXTURE_PX)

    # ---- bounds + target/grounding -----------------------------------------------------
    try:
        mn, mx = compute_avlu_bounds(js, binc)
        size = mx - mn
        audit["bounds"] = {
            "min": [round(float(x), 4) for x in mn],
            "max": [round(float(x), 4) for x in mx],
            "size": [round(float(x), 4) for x in size],
        }
        audit["boundsRaw"] = (mn, mx)
        if not np.all(np.isfinite(mn)) or not np.all(np.isfinite(mx)):
            err("non-finite bounds")
        if size[1] < 0.005 and size[0] < 0.005 and size[2] < 0.005:
            err("degenerate bounds")
        if meta.get("target_height"):
            th = float(meta["target_height"])
            h = float(mx[1] - mn[1])
            if abs(h - th) > 0.003:
                err("rest-pose height %.4f != target %.2f" % (h, th))
            if abs(float(mn[1])) > max(0.02, 0.03 * h):
                err("raw rest minY %.4f ungrounded for height %.2f" % (float(mn[1]), h))
            if meta["joints"] and jset:
                rs = []
                for j in joints_idx:
                    if parent.get(j) not in jset:
                        sc = nodes[j].get("scale", [1.0, 1.0, 1.0])
                        if max(sc) - min(sc) > 1e-4 * max(1.0, abs(sc[0])):
                            err("root joint %r scale %r not uniform" % (nodes[j].get("name"), sc))
                        rs.append(float(sc[0]))
                if rs:
                    if max(rs) - min(rs) > 1e-4 * max(1.0, abs(rs[0])):
                        err("root joints have inconsistent scale %r" % rs)
                    audit["root_scale"] = round(float(sum(rs) / len(rs)), 6)
    except Exception as e:
        err("bounds computation failed: %s" % e)

    # ---- animations (structural) -------------------------------------------------------
    anims = js.get("animations") or []
    exp_anims = meta.get("anims")
    if exp_anims is None:
        if anims:
            err("unexpected %d animations" % len(anims))
    elif isinstance(exp_anims, int):
        if len(anims) != exp_anims:
            err("%d animations != expected %d" % (len(anims), exp_anims))
    else:
        names = [a.get("name") for a in anims]
        if names != exp_anims:
            err("animation names %r != expected %r" % (names, exp_anims))
    anim_audit = []
    anim_names_seen = set()
    for ai, anim in enumerate(anims):
        tag = "animation %r" % anim.get("name")
        name = anim.get("name")
        if not isinstance(name, str) or not name:
            err("animation %d without name" % ai)
            name = "?"
        if name in anim_names_seen:
            err("duplicate animation name %r" % name)
        anim_names_seen.add(name)
        if name.endswith("_RM") or "_RM_" in name:
            err("%s is a root-motion variant" % tag)
        extra = set(anim.keys()) - {"name", "channels", "samplers"}
        if extra:
            err("%s has extra keys %r" % (tag, sorted(extra)))
        channels = anim.get("channels") or []
        samplers = anim.get("samplers") or []
        if not channels:
            err("%s has no channels" % tag)
        if not samplers:
            err("%s has no samplers" % tag)
        smp_rows = []
        for si, smp in enumerate(samplers):
            if set(smp.keys()) - {"input", "output", "interpolation"}:
                err("%s sampler %d extra keys" % (tag, si))
            if smp.get("interpolation", "LINEAR") != "LINEAR":
                err("%s sampler %d interpolation %r != LINEAR" % (tag, si, smp.get("interpolation")))
            ia = accs[smp.get("input", -1)] if isinstance(smp.get("input"), int) and 0 <= smp["input"] < len(accs) else None
            oa = accs[smp.get("output", -1)] if isinstance(smp.get("output"), int) and 0 <= smp["output"] < len(accs) else None
            if ia is None or oa is None:
                err("%s sampler %d bad accessor refs" % (tag, si))
                smp_rows.append(None)
                continue
            if ia.get("type") != "SCALAR" or ia.get("componentType") != 5126:
                err("%s sampler %d input not SCALAR float32" % (tag, si))
            if oa.get("componentType") != 5126 or oa.get("type") not in ("VEC3", "VEC4"):
                err("%s sampler %d output not float32 VEC3/VEC4" % (tag, si))
            t = cached_read(smp["input"]).astype(np.float64).reshape(-1)
            if len(t) == 0 or not np.all(np.isfinite(t)):
                err("%s sampler %d empty/non-finite times" % (tag, si))
            else:
                if t[0] < -1e-7:
                    err("%s sampler %d negative start time" % (tag, si))
                if len(t) > 1 and np.any(np.diff(t) <= 0):
                    err("%s sampler %d times not strictly increasing" % (tag, si))
                if "min" not in ia or "max" not in ia or abs(ia["min"][0] - t.min()) > 2e-4 or abs(ia["max"][0] - t.max()) > 2e-4:
                    err("%s sampler %d input min/max missing or wrong" % (tag, si))
            srow = {"times": t, "output": cached_read(smp["output"]).astype(np.float64), "type": oa.get("type")}
            if srow["output"].shape[0] != len(t):
                err("%s sampler %d output count %d != input count %d" % (tag, si, srow["output"].shape[0], len(t)))
            smp_rows.append(srow)
        seen_targets = set()
        used_samplers = set()
        keyframes = 0
        duration = 0.0
        for ci, ch in enumerate(channels):
            tgt = ch.get("target") or {}
            if set(ch.keys()) - {"sampler", "target"}:
                err("%s channel %d extra keys" % (tag, ci))
            if set(tgt.keys()) - {"node", "path"}:
                err("%s channel %d target extra keys" % (tag, ci))
            path = tgt.get("path")
            ni = tgt.get("node")
            si = ch.get("sampler")
            if path not in REST_DEFAULT:
                err("%s channel %d bad path %r" % (tag, ci, path))
                continue
            if not isinstance(ni, int) or ni not in jset:
                err("%s channel %d targets non-joint node %r" % (tag, ci, ni))
                continue
            if (ni, path) in seen_targets:
                err("%s duplicate channel for %s.%s" % (tag, nodes[ni].get("name"), path))
            seen_targets.add((ni, path))
            if not isinstance(si, int) or not (0 <= si < len(smp_rows)) or smp_rows[si] is None:
                err("%s channel %d bad sampler %r" % (tag, ci, si))
                continue
            used_samplers.add(si)
            row = smp_rows[si]
            want_type = "VEC4" if path == "rotation" else "VEC3"
            if row["type"] != want_type:
                err("%s channel %d output type %s != %s" % (tag, ci, row["type"], want_type))
            if not np.all(np.isfinite(row["output"])):
                err("%s channel %d non-finite values" % (tag, ci))
            if path == "rotation":
                qnorm = np.linalg.norm(row["output"], axis=1)
                if np.any(np.abs(qnorm - 1.0) > 0.02):
                    err("%s channel %d rotation not unit (%.4f..%.4f)" % (tag, ci, qnorm.min(), qnorm.max()))
            keyframes += len(row["times"])
            if len(row["times"]):
                duration = max(duration, float(row["times"][-1]))
        for si in range(len(smp_rows)):
            if si not in used_samplers:
                err("%s sampler %d is unused" % (tag, si))
        if duration <= 0:
            err("%s duration %.5f not positive" % (tag, duration))
        anim_audit.append({"name": name, "duration": round(duration, 4), "channels": len(channels), "keyframes": keyframes})
    audit["animations"] = anim_audit
    audit["animation_names"] = [a["name"] for a in anim_audit]
    return audit


# --------------------------------------------------------------------------------------
# source cross-checks (optional: --stats/--extract/--work)
# --------------------------------------------------------------------------------------
def quat_continuity(q):
    out = q.copy()
    for i in range(1, len(out)):
        if float(np.dot(out[i], out[i - 1])) < 0.0:
            out[i] = -out[i]
    return out


def eval_piecewise(times, vals, query):
    n = len(times)
    if n == 1:
        return np.repeat(vals[:1], len(query), axis=0)
    idx = np.searchsorted(times, query, side="right") - 1
    idx = np.clip(idx, 0, n - 2)
    t0 = times[idx]
    t1 = times[idx + 1]
    w = np.clip((query - t0) / np.maximum(t1 - t0, 1e-30), 0.0, 1.0)[:, None]
    return vals[idx] * (1.0 - w) + vals[idx + 1] * w


def source_tri_vert_counts(sjs, sbufs):
    tris = 0
    verts = 0
    for m in sjs.get("meshes", []):
        for pr in m.get("primitives", []):
            attrs = pr.get("attributes", {})
            vc = int(sjs["accessors"][attrs["POSITION"]]["count"])
            verts += vc
            if "indices" in pr:
                tris += int(sjs["accessors"][pr["indices"]]["count"]) // 3
            else:
                tris += vc // 3
    return tris, verts


def source_material_specs(sjs, sbufs):
    specs = {}
    for m in sjs.get("materials", []):
        name = m.get("name")
        pbr = m.get("pbrMetallicRoughness") or {}
        tex_name = None
        if "baseColorTexture" in pbr:
            tx = sjs["textures"][pbr["baseColorTexture"]["index"]]
            im = sjs["images"][tx["source"]]
            if im.get("uri"):
                tex_name = os.path.splitext(os.path.basename(unquote(im["uri"])))[0]
            elif "name" in im:
                tex_name = im["name"]
        specs[name] = {
            "linear": [float(x) for x in pbr.get("baseColorFactor", [1.0, 1.0, 1.0, 1.0])[:3]],
            "roughness": float(pbr.get("roughnessFactor", 1.0)),
            "doubleSided": bool(m.get("doubleSided", False)),
            "texture": tex_name,
        }
    return specs


def cross_check_source(meta, audit, js, binc, record, sjs, sbufs, add_error):
    """Verifies prepared content against the original source doc and stats record."""
    rel = meta["file"]
    stats = {"animChannelsChecked": 0, "animChannelsDropped": 0, "originBaked": False, "sourceName": ""}

    def err(msg):
        add_error("%s: %s" % (rel, msg))

    s_tris, s_verts = source_tri_vert_counts(sjs, sbufs)
    stats["sourceName"] = meta.get("kind", "")
    rec_src_tris = record.get("sourceTriangles")
    if rec_src_tris != s_tris:
        err("record sourceTriangles %r != source %d" % (rec_src_tris, s_tris))
    if record.get("decimated") != bool(meta["decimated"]):
        err("record decimated %r != expected %r" % (record.get("decimated"), bool(meta["decimated"])))
    if meta["decimated"]:
        if not (0 < audit["triangles"] <= s_tris):
            err("decimated triangles %d not in (0, source %d]" % (audit["triangles"], s_tris))
        exp_ratio = round(audit["triangles"] / float(s_tris), 4)
        if record.get("decimateRatio") is None or abs(float(record["decimateRatio"]) - exp_ratio) > 1e-4:
            err("decimateRatio %r != %.4f" % (record.get("decimateRatio"), exp_ratio))
    else:
        if audit["triangles"] != s_tris:
            err("triangles %d != source %d" % (audit["triangles"], s_tris))
        if audit["vertices"] != s_verts:
            err("vertices %d != source %d" % (audit["vertices"], s_verts))
        if record.get("decimateRatio") is not None:
            err("non-decimated record has decimateRatio %r" % record.get("decimateRatio"))

    # ---- materials vs source ------------------------------------------------------------
    src_mats = source_material_specs(sjs, sbufs)
    prep_names = [m["name"] for m in audit["materials"]]
    if set(prep_names) != set(src_mats.keys()):
        err("material names %r != source %r" % (sorted(prep_names), sorted(src_mats.keys())))
    textured = bool(meta.get("textures"))
    for pm in audit["materials"]:
        sm = src_mats.get(pm["name"])
        if sm is None:
            continue
        if not sm["doubleSided"]:
            err("source material %r is not doubleSided" % pm["name"])
        if textured:
            if not sm["texture"]:
                err("source material %r has no baseColorTexture" % pm["name"])
            elif pm["texture"] != sm["texture"]:
                err("material %r texture %r != source baseColor %r" % (pm["name"], pm["texture"], sm["texture"]))
        else:
            if sm["texture"]:
                err("source material %r unexpectedly has baseColorTexture" % pm["name"])
                continue
            exp_srgb = [round(srgb_encode(c), 4) for c in sm["linear"]]
            if any(abs(float(a) - float(e)) > 4e-4 for a, e in zip(pm["baseColorSrgb"], exp_srgb)):
                err("material %r baseColorFactor %r != sRGB of source linear %r -> %r" % (
                    pm["name"], pm["baseColorSrgb"], [round(x, 4) for x in sm["linear"]], exp_srgb))
            exp_rough = round(sm["roughness"], 4)
            if abs(float(pm["roughness"]) - exp_rough) > 1e-4:
                err("material %r roughness %r != source %r" % (pm["name"], pm["roughness"], exp_rough))

    # ---- skeleton vs source -------------------------------------------------------------
    if meta["joints"]:
        sskins = sjs.get("skins") or []
        if len(sskins) != 1:
            err("source has %d skins" % len(sskins))
        else:
            snames = [sjs["nodes"][j].get("name", "?") for j in sskins[0].get("joints", [])]
            if snames != audit["joint_names"]:
                err("joint names/order differ from source")
            sn_by = {n.get("name"): n for n in sjs["nodes"]}
            pn_by = {n.get("name"): n for n in js["nodes"]}
            s = float(record.get("scaleApplied", 1.0))
            roots = set(audit["root_joints"])
            scaled_job = bool(meta.get("target_height"))
            for name in audit["joint_names"]:
                sn = sn_by.get(name)
                pn = pn_by.get(name)
                if sn is None or pn is None:
                    continue
                sr = np.array(sn.get("rotation", REST_DEFAULT["rotation"]), dtype=np.float64)
                pr = np.array(pn.get("rotation", REST_DEFAULT["rotation"]), dtype=np.float64)
                if not np.allclose(sr, pr, atol=1e-5):
                    err("joint %r rest rotation differs from source" % name)
                for key in ("translation", "scale"):
                    sv = np.array(sn.get(key, REST_DEFAULT[key]), dtype=np.float64)
                    pv = np.array(pn.get(key, REST_DEFAULT[key]), dtype=np.float64)
                    if scaled_job and name in roots:
                        sv = sv * s
                    if float(np.abs(sv - pv).max()) > 3e-5 + 1e-5 * float(np.abs(sv).max()):
                        err("joint %r rest %s %r != source rule %r (s=%.6f)" % (
                            name, key, [round(float(x), 5) for x in pv], [round(float(x), 5) for x in sv], s))
    if meta["id"] == "animated_stag":
        sn = next((n for n in sjs["nodes"] if n.get("name") == "Stag_Horns"), None)
        pn = next((n for n in js["nodes"] if n.get("name") == "Stag_Horns"), None)
        if sn is None or pn is None:
            err("Stag_Horns node missing in source or prepared")
        else:
            for key in ("translation", "rotation", "scale"):
                sv = np.array(sn.get(key, REST_DEFAULT[key]), dtype=np.float64)
                pv = np.array(pn.get(key, REST_DEFAULT[key]), dtype=np.float64)
                if float(np.abs(sv - pv).max()) > 1e-5:
                    err("Stag_Horns %s changed (should inherit scaled Head joint)" % key)

    # ---- origin-0 hair bake vs source ---------------------------------------------------
    if meta["kind"] == "hair_origin0":
        snodes = [n for n in sjs["nodes"] if "mesh" in n]
        if len(snodes) != 1:
            err("source origin-0 has %d mesh nodes" % len(snodes))
        else:
            sn = snodes[0]
            smesh = sjs["meshes"][sn["mesh"]]
            pmesh = js["meshes"][0]
            if len(smesh["primitives"]) != len(pmesh["primitives"]):
                err("origin-0 primitive count differs from source")
            else:
                m = node_local_matrix(sn)
                lin = m[:3, :3]
                nrm_mat = np.linalg.inv(lin).T
                non_identity = not np.allclose(m, np.eye(4), atol=1e-7)
                for spi, ppi in enumerate(zip(smesh["primitives"], pmesh["primitives"])):
                    sprim, pprim = ppi
                    spos = read_accessor(sjs, sbufs, sprim["attributes"]["POSITION"]).astype(np.float64)
                    ppos = read_accessor(js, binc, pprim["attributes"]["POSITION"]).astype(np.float64)
                    if spos.shape != ppos.shape:
                        err("origin-0 primitive %d vertex count differs from source" % spi)
                        continue
                    exp_pos = spos @ lin.T + m[:3, 3]
                    tol = 2e-4 * max(1.0, float(np.abs(exp_pos).max()))
                    if float(np.abs(exp_pos - ppos).max()) > tol:
                        err("origin-0 primitive %d POSITION not baked from source transform (max diff %.6f)" % (
                            spi, float(np.abs(exp_pos - ppos).max())))
                    if non_identity and float(np.abs(spos - ppos).max()) <= 1e-5:
                        err("origin-0 primitive %d positions unchanged despite non-identity node transform" % spi)
                    snrm = read_accessor(sjs, sbufs, sprim["attributes"]["NORMAL"]).astype(np.float64)
                    pnrm = read_accessor(js, binc, pprim["attributes"]["NORMAL"]).astype(np.float64)
                    exp_n = snrm @ nrm_mat.T
                    ln = np.linalg.norm(exp_n, axis=1, keepdims=True)
                    exp_n = exp_n / np.maximum(ln, 1e-20)
                    if pnrm.shape != exp_n.shape or float(np.abs(exp_n - pnrm).max()) > 2e-3:
                        err("origin-0 primitive %d NORMAL not correctly baked" % spi)
                stats["originBaked"] = non_identity

    # ---- animations vs source -----------------------------------------------------------
    p_anims = js.get("animations") or []
    s_anims = sjs.get("animations") or []
    if [a.get("name") for a in s_anims] != [a.get("name") for a in p_anims]:
        err("animation names/order differ from source (%r vs %r)" % (
            [a.get("name") for a in p_anims], [a.get("name") for a in s_anims]))
        return stats
    if not p_anims:
        return stats

    def channel_map(jsx, bufsx):
        names = [n.get("name", "?") for n in jsx["nodes"]]
        out = {}
        for anim in jsx.get("animations", []):
            cm = {}
            for ch in anim["channels"]:
                tgt = ch["target"]
                key = (names[tgt["node"]], tgt["path"])
                smp = anim["samplers"][ch["sampler"]]
                t = read_accessor(jsx, bufsx, smp["input"]).astype(np.float64).reshape(-1)
                v = read_accessor(jsx, bufsx, smp["output"]).astype(np.float64)
                if key[1] == "rotation":
                    v = quat_continuity(v)
                cm[key] = (t, v)
            out[anim.get("name")] = cm
        return out

    pmaps = channel_map(js, binc)
    smaps = channel_map(sjs, sbufs)
    pnode_by_name = {n.get("name"): n for n in js["nodes"]}
    s_scale = float(record.get("scaleApplied", 1.0))
    roots = set(audit["root_joints"])
    scaled_job = bool(meta.get("target_height"))

    for anim in p_anims:
        name = anim.get("name")
        pcm = pmaps.get(name, {})
        scm = smaps.get(name, {})
        for key, (pt, pv) in pcm.items():
            tname, path = key
            if key not in scm:
                err("animation %r output channel %s.%s not in source" % (name, tname, path))
                continue
            st, sv = scm[key]
            if scaled_job and tname in roots and path in ("translation", "scale"):
                sv = sv * s_scale
            if abs(float(pt[0]) - float(st[0])) > 1e-4 or abs(float(pt[-1]) - float(st[-1])) > 1e-4:
                err("animation %r %s.%s time range [%.4f,%.4f] != source [%.4f,%.4f]" % (
                    name, tname, path, float(pt[0]), float(pt[-1]), float(st[0]), float(st[-1])))
            q = np.unique(np.concatenate([st, pt]))
            se = eval_piecewise(st, sv, q)
            pe = eval_piecewise(pt, pv, q)
            if path == "rotation":
                diff = float(np.minimum(np.abs(pe - se), np.abs(pe + se)).max())
                tol = 3e-3 * max(1.0, float(np.abs(sv).max()))
            else:
                diff = float(np.abs(pe - se).max())
                tol = 3e-3 * max(1.0, float(np.abs(sv).max()), float(np.abs(pv).max()))
            if diff > tol:
                err("animation %r channel %s.%s drift %.6f > %.6f" % (name, tname, path, diff, tol))
            stats["animChannelsChecked"] += 1
        for key, (st, sv) in scm.items():
            if key in pcm:
                continue
            tname, path = key
            if scaled_job and tname in roots and path in ("translation", "scale"):
                sv = sv * s_scale
            node = pnode_by_name.get(tname)
            if node is None:
                err("animation %r source node %r missing in prepared" % (name, tname))
                continue
            rest = np.array(node.get(path, REST_DEFAULT[path]), dtype=np.float64)
            mag = max(1.0, float(np.abs(sv).max()), float(np.abs(rest).max()))
            if path == "rotation":
                diff = float(np.minimum(np.abs(sv - rest), np.abs(sv + rest)).max())
            else:
                diff = float(np.abs(sv - rest).max())
            if diff > 3e-3 * mag:
                err("animation %r dropped channel %s.%s is not rest-equal (diff %.6f)" % (name, tname, path, diff))
            stats["animChannelsDropped"] += 1
    return stats


# --------------------------------------------------------------------------------------
# stats record / manifest cross-checks
# --------------------------------------------------------------------------------------
def srgb_decode(c):
    c = max(0.0, min(1.0, float(c)))
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def _close(a, b, tol):
    return isinstance(a, (int, float)) and isinstance(b, (int, float)) and abs(float(a) - float(b)) <= tol


def _close_list(a, b, tol):
    return isinstance(a, list) and isinstance(b, list) and len(a) == len(b) and all(_close(x, y, tol) for x, y in zip(a, b))


def check_record(meta, audit, rec, file_size, add_error):
    rel = meta["file"]
    prefix = rel + " (manifest): "

    def e(msg):
        add_error(prefix + msg)

    required = ["id", "file", "pack", "sourceModel", "sourceFile", "category", "subcategory",
                "triangles", "vertices", "primitives", "attributes", "materials", "textures",
                "bounds", "glbBytes", "decimated", "sourceTriangles", "decimateRatio",
                "optimizations", "cpuBytesEstimate", "budget", "glbBytesVerified"]
    missing = [k for k in required if k not in rec]
    if missing:
        e("missing required fields %r" % missing)
        return
    if rec["id"] != meta["id"]:
        e("id %r != expected %r" % (rec["id"], meta["id"]))
    if rec["file"] != rel:
        e("file %r != expected %r" % (rec["file"], rel))
    for key, want in (("pack", meta["pack"]), ("category", meta["category"]), ("subcategory", meta["subcategory"])):
        if rec[key] != want:
            e("%s %r != expected %r" % (key, rec[key], want))
    for key in ("sourceModel", "sourceFile"):
        if not isinstance(rec[key], str) or not rec[key]:
            e("%s missing/empty" % key)
    if not isinstance(rec["optimizations"], list) or not rec["optimizations"] or any(not isinstance(x, str) for x in rec["optimizations"]):
        e("optimizations must be a non-empty list of strings")
    if rec["glbBytes"] != file_size:
        e("glbBytes %r != file size %d" % (rec["glbBytes"], file_size))
    if rec["glbBytesVerified"] != file_size:
        e("glbBytesVerified %r != file size %d" % (rec["glbBytesVerified"], file_size))
    if "triangles" in audit:
        if rec["triangles"] != audit["triangles"]:
            e("triangles %r != %d" % (rec["triangles"], audit["triangles"]))
        if rec["vertices"] != audit["vertices"]:
            e("vertices %r != %d" % (rec["vertices"], audit["vertices"]))
        if rec["primitives"] != audit["primitives"]:
            e("primitives %r != %d" % (rec["primitives"], audit["primitives"]))
        if rec["attributes"] != audit["attributes"]:
            e("attributes %r != %r" % (rec["attributes"], audit["attributes"]))
        if rec["cpuBytesEstimate"] != audit["cpuBytesEstimate"]:
            e("cpuBytesEstimate %r != %d" % (rec["cpuBytesEstimate"], audit["cpuBytesEstimate"]))
    exp_joints = audit.get("joints") or None
    if rec.get("joints") != exp_joints:
        e("joints %r != %r" % (rec.get("joints"), exp_joints))
    exp_rig = "animated" if audit.get("animations") else ("skinned" if audit.get("joints") else "static")
    if rec.get("rigType") != exp_rig:
        e("rigType %r != %r" % (rec.get("rigType"), exp_rig))
    # morph
    if rec.get("morphTargets") != audit.get("morphTargets"):
        e("morphTargets %r != %r" % (rec.get("morphTargets"), audit.get("morphTargets")))
    # textures
    rec_tex = sorted(rec.get("textures") or [], key=lambda x: x.get("name", ""))
    aud_tex = sorted(audit.get("textures") or [], key=lambda x: x.get("name", ""))
    if len(rec_tex) != len(aud_tex):
        e("texture count %d != %d" % (len(rec_tex), len(aud_tex)))
    else:
        for rt, at in zip(rec_tex, aud_tex):
            for key in ("name", "format", "width", "height", "bytes"):
                if rt.get(key) != at.get(key):
                    e("texture %r %s %r != %r" % (at.get("name"), key, rt.get(key), at.get(key)))
            if rt.get("alpha") is not False or at.get("format") != "jpg":
                e("texture %r alpha/format unexpected (%r/%r)" % (at.get("name"), rt.get("alpha"), at.get("format")))
    # materials
    rec_mats = rec.get("materials") or []
    aud_mats = audit.get("materials") or []
    if [m.get("name") for m in rec_mats] != [m.get("name") for m in aud_mats]:
        e("material names %r != %r" % ([m.get("name") for m in rec_mats], [m.get("name") for m in aud_mats]))
    else:
        for rm, am in zip(rec_mats, aud_mats):
            nm = am["name"]
            if not _close_list(rm.get("baseColorSrgb"), am["baseColorSrgb"], 2e-4):
                e("material %r baseColorSrgb %r != %r" % (nm, rm.get("baseColorSrgb"), am["baseColorSrgb"]))
            if not _close(rm.get("roughness"), am["roughness"], 2e-4):
                e("material %r roughness %r != %r" % (nm, rm.get("roughness"), am["roughness"]))
            if not _close(rm.get("metallic"), 0.0, 1e-9):
                e("material %r metallic %r != 0" % (nm, rm.get("metallic")))
            if rm.get("alphaMode") != "OPAQUE":
                e("material %r alphaMode %r != OPAQUE" % (nm, rm.get("alphaMode")))
            if rm.get("texture") != am.get("texture"):
                e("material %r texture %r != %r" % (nm, rm.get("texture"), am.get("texture")))
            lin = rm.get("baseColorLinear")
            if not (isinstance(lin, list) and len(lin) == 3):
                e("material %r baseColorLinear missing/malformed" % nm)
            else:
                dec = [round(srgb_decode(c), 4) for c in (rm.get("baseColorSrgb") or [1, 1, 1])]
                if not _close_list(lin, dec, 2e-3):
                    e("material %r baseColorLinear %r inconsistent with sRGB %r (decode %r)" % (
                        nm, lin, rm.get("baseColorSrgb"), dec))
    # bounds
    rb = rec.get("bounds") or {}
    ab = audit.get("bounds") or {}
    for key in ("min", "max", "size"):
        if not _close_list(rb.get(key), ab.get(key), 2e-4):
            e("bounds.%s %r != %r" % (key, rb.get(key), ab.get(key)))
    # animations
    rec_an = rec.get("animations")
    aud_an = audit.get("animations") or []
    if not aud_an:
        if rec_an is not None:
            e("animations %r != None" % (rec_an,))
        if rec.get("animationCompression") is not None:
            e("animationCompression present without animations")
    else:
        if not isinstance(rec_an, list) or len(rec_an) != len(aud_an):
            e("animation count %r != %d" % (len(rec_an) if isinstance(rec_an, list) else rec_an, len(aud_an)))
        else:
            for ra, aa in zip(rec_an, aud_an):
                if ra.get("name") != aa["name"] or ra.get("channels") != aa["channels"] or ra.get("keyframes") != aa["keyframes"]:
                    e("animation record %r != %r" % (ra, aa))
                if not _close(ra.get("duration"), aa["duration"], 1e-4):
                    e("animation %r duration %r != %r" % (aa["name"], ra.get("duration"), aa["duration"]))
        ac = rec.get("animationCompression")
        if not isinstance(ac, list) or len(ac) != len(aud_an):
            e("animationCompression missing or wrong length")
    # scale / height
    th = rec.get("targetHeightMeters")
    if meta.get("target_height") is not None:
        if not _close(th, meta["target_height"], 1e-6):
            e("targetHeightMeters %r != expected %.2f" % (th, meta["target_height"]))
        if not _close(rec.get("scaleApplied"), audit.get("root_scale"), 5e-5):
            e("scaleApplied %r != root joint scale %r" % (rec.get("scaleApplied"), audit.get("root_scale")))
        s = rec.get("scaleApplied")
        if isinstance(s, (int, float)) and s > 0:
            exp_src_h = float(meta["target_height"]) / float(s)
            if not _close(rec.get("sourceBoundsHeight"), round(exp_src_h, 5), 2e-4):
                e("sourceBoundsHeight %r != target/scale %.5f" % (rec.get("sourceBoundsHeight"), exp_src_h))
    else:
        if th is not None:
            e("targetHeightMeters %r should be None" % (th,))
        if not _close(rec.get("scaleApplied"), 1.0, 1e-9):
            e("scaleApplied %r != 1.0" % (rec.get("scaleApplied"),))
        if not isinstance(rec.get("sourceBoundsHeight"), (int, float)) or rec["sourceBoundsHeight"] <= 0:
            e("sourceBoundsHeight missing/invalid")
    if rec.get("decimated") != bool(meta["decimated"]):
        e("decimated %r != %r" % (rec.get("decimated"), bool(meta["decimated"])))
    src_tris = rec.get("sourceTriangles")
    if not isinstance(src_tris, int) or src_tris <= 0:
        e("sourceTriangles invalid %r" % (src_tris,))
    if meta["decimated"]:
        if not isinstance(src_tris, int) or src_tris <= 0 or not _close(rec.get("decimateRatio"), round(rec["triangles"] / float(src_tris), 4), 1e-4):
            e("decimateRatio %r invalid" % (rec.get("decimateRatio"),))
    else:
        if rec.get("decimateRatio") is not None:
            e("decimateRatio %r should be None" % (rec.get("decimateRatio"),))
        if src_tris != rec.get("triangles"):
            e("sourceTriangles %r != triangles %r" % (src_tris, rec.get("triangles")))
    # budget
    budget = rec.get("budget") or {}
    for key, val in (("maxTriangles", MAX_TRIANGLES), ("maxTexturePx", MAX_TEXTURE_PX),
                     ("maxCpuBytes", MAX_CPU_BYTES), ("category", meta["category"]), ("fits", True)):
        if budget.get(key) != val:
            e("budget.%s %r != %r" % (key, budget.get(key), val))


def verify_manifest_file(manifest_path, stats_records, expected, audits, file_sizes, add_error):
    try:
        with open(manifest_path, "r", encoding="utf-8") as f:
            manifest = json.load(f)
    except Exception as ex:
        add_error("manifest: cannot read %s: %s" % (manifest_path, ex))
        return None
    required = ["generatedFor", "preparedRoot", "packs", "totals", "models"]
    for k in required:
        if k not in manifest:
            add_error("manifest: missing top-level %r" % k)
    if manifest.get("preparedRoot") != "model_sources/prepared_g5_g7/":
        add_error("manifest: preparedRoot %r unexpected" % manifest.get("preparedRoot"))
    if not isinstance(manifest.get("generatedFor"), str) or "G5" not in str(manifest.get("generatedFor")):
        add_error("manifest: generatedFor missing/unexpected")
    models = manifest.get("models") or []
    if len(models) != len(expected):
        add_error("manifest: %d records != expected %d" % (len(models), len(expected)))
    files = [r.get("file") for r in models]
    ids = [r.get("id") for r in models]
    if len(set(files)) != len(files):
        add_error("manifest: duplicate file entries")
    if len(set(ids)) != len(ids):
        add_error("manifest: duplicate id entries")
    if set(files) != set(expected.keys()):
        add_error("manifest: file set differs from expected 70 GLBs")
    packs = Counter(m["pack"] for m in expected.values())
    if manifest.get("packs") != dict(packs):
        add_error("manifest: packs %r != %r" % (manifest.get("packs"), dict(packs)))
    totals = manifest.get("totals") or {}
    if totals.get("models") != len(expected):
        add_error("manifest: totals.models %r != %d" % (totals.get("models"), len(expected)))
    if totals.get("glbBytes") != sum(file_sizes.values()):
        add_error("manifest: totals.glbBytes %r != %d" % (totals.get("glbBytes"), sum(file_sizes.values())))
    excl = manifest.get("excluded")
    if not isinstance(excl, dict):
        add_error("manifest: excluded summary missing")
    else:
        lo = excl.get("legacyOutfits") or {}
        rm = excl.get("rootMotionAnimationLibraries") or {}
        if lo.get("count") != 24:
            add_error("manifest: excluded.legacyOutfits.count %r != 24" % (lo.get("count"),))
        if rm.get("count") != 2:
            add_error("manifest: excluded.rootMotionAnimationLibraries.count %r != 2" % (rm.get("count"),))
    # every record vs actual GLB audit
    for rec in models:
        rel = rec.get("file")
        meta = expected.get(rel)
        if meta is None:
            continue
        aud = audits.get(rel)
        if aud is None:
            add_error("manifest: no audit available for %s" % rel)
            continue
        if rel not in file_sizes:
            continue
        check_record(meta, aud, rec, file_sizes[rel], add_error)
    # stats <-> manifest identity
    if stats_records is not None:
        by_manifest = {r.get("file"): r for r in models}
        if set(stats_records.keys()) != set(by_manifest.keys()):
            add_error("manifest: stats file set differs from manifest models")
        else:
            for f, srec in stats_records.items():
                if by_manifest[f] != srec:
                    add_error("manifest: record %s differs from prepared_stats.json" % f)
    return manifest


# --------------------------------------------------------------------------------------
# main
# --------------------------------------------------------------------------------------
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--prepared", required=True)
    ap.add_argument("--manifest", default=None)
    ap.add_argument("--stats", default=None)
    ap.add_argument("--extract", default=None)
    ap.add_argument("--work", default=None)
    ap.add_argument("--report", default=None)
    args = ap.parse_args()

    prepared = os.path.abspath(args.prepared)
    expected = build_expected()
    errors = []

    def add_error(msg):
        errors.append(msg)

    audits = {}
    file_sizes = {}
    stats_records = None
    stats_by_file = {}
    if args.stats:
        try:
            recs = json.load(open(args.stats, "r", encoding="utf-8"))
            if not isinstance(recs, list):
                raise ValueError("stats root is not a list")
            stats_records = {}
            for r in recs:
                stats_records[r.get("file")] = r
            stats_by_file = stats_records
            if len(stats_records) != len(expected):
                add_error("stats: %d records != expected %d" % (len(stats_records), len(expected)))
            miss = sorted(set(expected.keys()) - set(stats_records.keys()))
            extra = sorted(set(stats_records.keys()) - set(expected.keys()))
            for f in miss:
                add_error("stats: missing record for %s" % f)
            for f in extra:
                add_error("stats: unexpected record for %s" % f)
        except Exception as ex:
            add_error("stats: cannot load %s: %s" % (args.stats, ex))

    manifest_path = args.manifest
    if manifest_path is None:
        cand = os.path.join(prepared, "manifest.json")
        if os.path.exists(cand):
            manifest_path = cand

    actual = []
    for dp, dns, fns in os.walk(prepared):
        dns.sort()
        for fn in sorted(fns):
            if fn.lower().endswith(".glb"):
                rel = os.path.relpath(os.path.join(dp, fn), prepared).replace("\\", "/")
                actual.append(rel)
    actual_set = set(actual)
    expected_set = set(expected.keys())
    for rel in sorted(expected_set - actual_set):
        add_error("%s: missing GLB" % rel)
    for rel in sorted(actual_set - expected_set):
        add_error("%s: unexpected GLB" % rel)

    # license texts copied by the packer
    lic_dir = os.path.join(prepared, "licenses")
    lic_found = sorted(fn for fn in os.listdir(lic_dir)) if os.path.isdir(lic_dir) else []
    lic_ok = 0
    for fn in EXPECTED_LICENSES:
        p = os.path.join(lic_dir, fn)
        if fn not in lic_found:
            add_error("licenses/%s: missing license text" % fn)
            continue
        try:
            txt = open(p, "r", encoding="utf-8-sig", errors="replace").read()
        except Exception as ex:
            add_error("licenses/%s: unreadable: %s" % (fn, ex))
            continue
        if "CC0" not in txt:
            add_error("licenses/%s: does not mention CC0" % fn)
        else:
            lic_ok += 1
    for fn in sorted(set(lic_found) - set(EXPECTED_LICENSES)):
        add_error("licenses/%s: unexpected file" % fn)

    # canonical 65-joint order from body_female
    canonical_joints = None
    body_path = os.path.join(prepared, "characters", "body", "body_female.glb")
    if os.path.exists(body_path):
        try:
            bjs, _ = read_glb(body_path)
            canonical_joints = [bjs["nodes"][j].get("name", "?") for j in bjs["skins"][0]["joints"]]
        except Exception as ex:
            add_error("body_female: cannot read canonical joint list: %s" % ex)

    source_ran = 0
    anim_channels_checked = 0
    anim_channels_dropped = 0
    origin_baked = 0
    source_enabled = bool(args.stats and args.extract and args.work)

    for rel, meta in expected.items():
        path = os.path.join(prepared, *rel.split("/"))
        if not os.path.exists(path):
            continue
        file_sizes[rel] = os.path.getsize(path)
        try:
            js, binc = read_glb(path)
        except Exception as ex:
            add_error("%s: GLB read failed: %s" % (rel, ex))
            continue
        try:
            audit = validate_model(meta, js, binc, canonical_joints, add_error)
            audits[rel] = audit
        except Exception as ex:
            add_error("%s: validation exception: %s" % (rel, ex))
            continue
        rec = stats_by_file.get(rel)
        if rec is not None:
            try:
                check_record(meta, audit, rec, file_sizes[rel], add_error)
            except Exception as ex:
                add_error("%s: record check exception: %s" % (rel, ex))
            if source_enabled:
                try:
                    if meta["pack"] == "farm_animals":
                        stem = meta["id"][len("farm_"):]
                        src_path = os.path.join(args.work, "blender", "farm", stem + ".glb")
                    else:
                        src_path = os.path.join(args.extract, *str(rec.get("sourceFile", "")).split("/"))
                    if not os.path.exists(src_path):
                        add_error("%s: source doc missing: %s" % (rel, src_path))
                    else:
                        sjs, sbufs = load_source_doc(src_path)
                        st = cross_check_source(meta, audit, js, binc, rec, sjs, sbufs, add_error)
                        source_ran += 1
                        anim_channels_checked += st["animChannelsChecked"]
                        anim_channels_dropped += st["animChannelsDropped"]
                        if st["originBaked"]:
                            origin_baked += 1
                except Exception as ex:
                    add_error("%s: source cross-check exception: %s" % (rel, ex))

    manifest = None
    if manifest_path is not None:
        if os.path.exists(manifest_path):
            # ensure stats records exist for manifest identity check
            stats_for_manifest = stats_records
            if stats_for_manifest is None:
                try:
                    recs = json.load(open(os.path.join(args.work or "", "prepared_stats.json"), "r", encoding="utf-8"))
                except Exception:
                    recs = None
                stats_for_manifest = None
            manifest = verify_manifest_file(manifest_path, stats_records, expected, audits, file_sizes, add_error)
        elif args.manifest is not None:
            add_error("manifest: file not found: %s" % manifest_path)

    # ---- report --------------------------------------------------------------------------
    lines = []
    lines.append("Avlu G5-G7 prepared verification")
    lines.append("root: model_sources/prepared_g5_g7/")
    lines.append("GLBs: %d expected, %d found, %d validated" % (len(expected), len(actual), len(audits)))
    lines.append("bytes: %d" % sum(file_sizes.values()))
    lines.append("licenses: %d/%d CC0 1.0 texts under licenses/" % (lic_ok, len(EXPECTED_LICENSES)))
    groups = defaultdict(list)
    for rel, aud in audits.items():
        top = "/".join(rel.split("/")[:-1])
        groups[top].append(aud)
    for top in sorted(groups):
        sub = groups[top]
        bytes_g = sum(file_sizes[r["file"]] for r in sub)
        max_t = max(r.get("triangles", 0) for r in sub)
        max_c = max(r.get("cpuBytesEstimate", 0) for r in sub)
        max_h = max([r.get("bounds", {}).get("size", [0, 0, 0])[1] for r in sub] or [0])
        lines.append("  %-18s %2d models %9d B  maxTris=%5d  maxCpu=%8d  maxHeight=%.2f" % (
            top, len(sub), bytes_g, max_t, max_c, max_h))
    tex_models = [r for r in audits.values() if r.get("textures")]
    tex_count = sum(len(r.get("textures") or []) for r in audits.values())
    tex_bytes = sum(t.get("bytes", 0) for r in audits.values() for t in (r.get("textures") or []))
    lines.append("textures: %d embedded JPEG maps across %d models, %d bytes (512px, T_Eye_Brown 256px)" % (
        tex_count, len(tex_models), tex_bytes))
    anim_models = [r for r in audits.values() if r.get("animations")]
    clip_count = sum(len(r.get("animations") or []) for r in audits.values())
    key_count = sum(a.get("keyframes", 0) for r in audits.values() for a in (r.get("animations") or []))
    lines.append("animations: %d clips in %d models, %d output keys (UAL1=43, UAL2=43, farm=7x6, animated=8x13+4x12)" % (
        clip_count, len(anim_models), key_count))
    morph_models = [r for r in audits.values() if r.get("morphTargets")]
    hood_free = sum(1 for r in audits.values()
                    if r.get("file", "").startswith("outfits/modular/") and "head_hood" in r.get("file", "")
                    and not r.get("morphTargets"))
    lines.append("morphs: %d models keep 'Size' (POSITION-only, weight 0); %d Head_Hood modular parts morph-free (source has no Size key)" % (
        len(morph_models), hood_free))
    j65 = [r for r in audits.values() if r.get("joints") == 65]
    animal_models = [r for r in audits.values() if r.get("file", "").startswith("animals/")]
    lines.append("skins: %d assets on canonical 65-joint rig; %d animals with %d joints total" % (
        len(j65), len(animal_models), sum(r.get("joints", 0) for r in animal_models)))
    grounded = [r for r in audits.values() if r.get("file", "").startswith("animals/") and r.get("bounds")]
    if grounded:
        min_ys = [r["bounds"]["min"][1] for r in grounded]
        heights = [r["bounds"]["size"][1] for r in grounded]
        lines.append("bounds: 19 animal heights at target (%.2f-%.2f m); raw rest minY %.4f..%.4f m; runtime BOTTOM_CENTER minY=0" % (
            min(heights), max(heights), min(min_ys), max(min_ys)))
    if manifest is not None:
        lines.append("manifest: %d records, packs %s, excluded legacyOutfits=24, rootMotionAnimationLibraries=2" % (
            len(manifest.get("models") or []), manifest.get("packs")))
    else:
        lines.append("manifest: not present (structural + record checks only)")
    if source_enabled:
        lines.append("source cross-check: %d/70 models vs source (materials, joint order/rest TRS, counts, bake); animation channels checked=%d, dropped-rest=%d; origin0 baked transforms=%d" % (
            source_ran, anim_channels_checked, anim_channels_dropped, origin_baked))
    else:
        lines.append("source cross-check: skipped (pass --stats --extract --work to enable)")
    lines.append("ERRORS: %d" % len(errors))
    for e in errors[:80]:
        lines.append("  ! " + e)
    if len(errors) > 80:
        lines.append("  ... %d more errors" % (len(errors) - 80))
    report = "\n".join(lines) + "\n"
    if args.report:
        with open(args.report, "w", encoding="utf-8", newline="\n") as f:
            f.write(report)
    sys.stdout.write(report)
    return 0 if not errors else 1


if __name__ == "__main__":
    sys.exit(main())



