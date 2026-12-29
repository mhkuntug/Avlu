#!/usr/bin/env python3
"""Avlu G5-G7 - prepared GLB packer (pure Python + numpy, no Blender needed).

Turns the six CC0 G5-G7 packs (base_characters, outfits_fantasy, anim_lib_1,
anim_lib_2, animated_animals, farm_animals) into self-contained, budget-fit GLBs under
model_sources/prepared_g5_g7/ and writes work/prepared_stats.json for build_manifest.py.

Inputs consumed (see build_jobs()):
  * base_characters  .gltf/.bin + PNG textures  (body, hair, eyebrows)
  * outfits_fantasy  .gltf/.bin + PNG textures  (4 full outfits, 26 modular parts)
  * anim_lib_1 / 2   .glb                       (UAL1_Standard, UAL2_Standard, Mannequin_F)
  * animated_animals .gltf with data-URI buffer (12 flat-coloured animated animals)
  * farm_animals     .glb exported from the .blend sources by blender_export_farm.py
  * work/blender/out/*.glb produced by blender_decimate.py (over-budget characters, outfits
    and the three mannequins)

What the packer does per model:
  * drops every texture except the material's baseColor map (normal / ORM / masks gone),
  * resizes baseColor maps to <= 512 px JPEG q85 (opaque) via resize_textures.ps1,
  * converts linear baseColorFactor of flat materials to sRGB (the Avlu shader multiplies
    COLOR_0 * baseColorFactor directly), sets metallicFactor 0, alphaMode OPAQUE,
  * keeps only POSITION / NORMAL / TEXCOORD_0 (textured models only) / JOINTS_0 / WEIGHTS_0;
    drops neutral white COLOR_0, unused COLOR_1+ and TEXCOORD_1+,
  * keeps morph targets (POSITION deltas only; NORMAL deltas dropped) and "Size" default weight 0,
  * bakes node transforms into the mesh for the static origin-0 hair files,
  * normalises animated animals / farm animals to real-world height on the skeleton's ROOT
    JOINTS (rest translation & scale * s, animation translation/scale outputs * s; rotation,
    inverse bind matrices and vertices untouched, so the Avlu rig parser - which ignores the
    Armature node - stays correct),
  * compresses animation channels: rest-equal constants dropped, other constants to 2 keys,
    redundant linear in-between keys removed, time/output accessors and samplers deduplicated,
  * rebuilds the GLB from scratch (compact binary, 4-byte aligned, embedded images only).

Every produced GLB is re-read and checked against the hard budget before the script exits:
  CHARACTER / ANIMAL: <= 12000 triangles, <= 512 px textures, <= 6 MiB CPU estimate
  CPU estimate = triangles * 3 * 72 + sum(texture w * h * 4)   (same formula as Avlu)
"""
import argparse
import base64
import copy
import json
import math
import os
import re
import shutil
import struct
import subprocess
import sys
import time
import zlib
from urllib.parse import unquote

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
COMP_SIZE = {5120: 1, 5121: 1, 5122: 2, 5123: 2, 5125: 4, 5126: 4}
TYPE_NCOMP = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}
ATTR_ORDER = ["POSITION", "NORMAL", "TEXCOORD_0", "JOINTS_0", "WEIGHTS_0"]
REST_DEFAULT = {"translation": [0.0, 0.0, 0.0], "rotation": [0.0, 0.0, 0.0, 1.0], "scale": [1.0, 1.0, 1.0]}

TARGET_HEIGHTS_ANIMATED = {
    "Alpaca": 1.15, "Bull": 1.60, "Cow": 1.45, "Deer": 1.25, "Donkey": 1.35, "Fox": 0.45,
    "Horse": 1.65, "Horse_White": 1.65, "Husky": 0.62, "ShibaInu": 0.42, "Stag": 1.55, "Wolf": 0.85,
}
TARGET_HEIGHTS_FARM = {
    "Cow": 1.45, "Horse": 1.65, "Llama": 1.75, "Pig": 0.85, "Pug": 0.32, "Sheep": 0.85, "Zebra": 1.55,
}
FARM_ACTIONS = ["Death", "Idle", "Jump", "Run", "Walk", "WalkSlow"]
FARM_JOINTS = {"Cow": 28, "Horse": 28, "Llama": 24, "Pig": 24, "Pug": 24, "Sheep": 24, "Zebra": 28}
HAIR_STYLES = ["Eyebrows_Female", "Eyebrows_Regular", "Hair_Beard", "Hair_Buns",
               "Hair_Buzzed", "Hair_BuzzedFemale", "Hair_Long", "Hair_SimpleParted"]
OUTFIT_FULL = ["Female_Peasant", "Female_Ranger", "Male_Peasant", "Male_Ranger"]
OUTFIT_DECIMATED = {"female_peasant": 13072, "female_ranger": 22712, "male_ranger": 26082}
BODY_DECIMATED = {"Superhero_Female_FullBody": 15060, "Superhero_Male_FullBody": 14318}
MODULAR_DECIMATED = {"ual1_standard": 13744, "ual2_standard": 13744, "mannequin_f": 14612}


# --------------------------------------------------------------------------------------
# GLB / glTF loading
# --------------------------------------------------------------------------------------
def load_doc(path):
    """Returns (json_dict, [buffer_bytes...]). Supports .glb and .gltf (external/data URI)."""
    with open(path, "rb") as f:
        raw = f.read()
    if path.lower().endswith(".glb"):
        if raw[:4] != b"glTF":
            raise ValueError("not a GLB: %s" % path)
        version, total = struct.unpack_from("<II", raw, 4)
        if version != 2 or total != len(raw):
            raise ValueError("bad GLB header: %s" % path)
        jlen, jtype = struct.unpack_from("<II", raw, 12)
        if jtype != 0x4E4F534A:
            raise ValueError("first GLB chunk is not JSON: %s" % path)
        js = json.loads(raw[20:20 + jlen].decode("utf-8"))
        off = 20 + jlen
        bufs = []
        while off + 8 <= len(raw):
            blen, btype = struct.unpack_from("<II", raw, off)
            off += 8
            if btype == 0x004E4942:
                bufs.append(raw[off:off + blen])
            off += blen
        if not bufs:
            bufs = [b""]
        return js, bufs
    js = json.loads(raw.decode("utf-8-sig"))
    base = os.path.dirname(path)
    bufs = []
    for b in js.get("buffers", []):
        uri = b.get("uri", "")
        if not uri:
            bufs.append(b"")
        elif uri.startswith("data:"):
            bufs.append(base64.b64decode(uri.partition(",")[2]))
        else:
            with open(os.path.join(base, unquote(uri)), "rb") as f:
                bufs.append(f.read())
    return js, bufs


def read_accessor(js, bufs, idx):
    """Returns a dense (count, ncomp) array of the accessor's raw component dtype.

    Handles byteStride, normalized-free raw values and sparse accessors (sparse values are
    overlaid on the base/zero array).
    """
    acc = js["accessors"][idx]
    ctype = acc["componentType"]
    dtype = np.dtype(COMP_DTYPE[ctype]).newbyteorder("<")
    ncomp = TYPE_NCOMP[acc["type"]]
    count = int(acc["count"])
    if "bufferView" in acc:
        bv = js["bufferViews"][acc["bufferView"]]
        buf = bufs[bv.get("buffer", 0)]
        start = bv.get("byteOffset", 0) + acc.get("byteOffset", 0)
        stride = bv.get("byteStride") or dtype.itemsize * ncomp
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
        ibv = js["bufferViews"][ind["bufferView"]]
        idt = np.dtype(COMP_DTYPE[ind["componentType"]]).newbyteorder("<")
        ioff = ibv.get("byteOffset", 0) + ind.get("byteOffset", 0)
        indices = np.frombuffer(bufs[ibv.get("buffer", 0)], dtype=idt, count=scount, offset=ioff).astype(np.int64)
        vals = sparse["values"]
        vbv = js["bufferViews"][vals["bufferView"]]
        voff = vbv.get("byteOffset", 0) + vals.get("byteOffset", 0)
        vdata = np.frombuffer(bufs[vbv.get("buffer", 0)], dtype=dtype, count=scount * ncomp, offset=voff).reshape(scount, ncomp)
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
    raise ValueError("unknown mime " + str(mime))


def png_alpha_min(path):
    """Returns (width, height, min_alpha) for an 8-bit PNG (min_alpha 255 when opaque)."""
    with open(path, "rb") as f:
        d = f.read()
    if d[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG: %s" % path)
    pos = 8
    idat = []
    w = h = bd = ct = interlace = None
    while pos < len(d):
        ln, typ = struct.unpack_from(">I4s", d, pos)
        data = d[pos + 8:pos + 8 + ln]
        pos += 12 + ln
        if typ == b"IHDR":
            w, h, bd, ct, _, _, interlace = struct.unpack(">IIBBBBB", data)
        elif typ == b"IDAT":
            idat.append(data)
        elif typ == b"IEND":
            break
    if ct not in (4, 6):
        return w, h, 255
    if bd != 8 or interlace:
        raise ValueError("unsupported PNG layout %s" % path)
    bpp = {4: 2, 6: 4}[ct]
    raw = zlib.decompress(b"".join(idat))
    stride = w * bpp
    prev = bytearray(stride)
    cur = bytearray(stride)
    amin = 255
    for y in range(h):
        ft = raw[y * (stride + 1)]
        line = raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)]
        if ft == 0:
            cur[:] = line
        elif ft == 1:
            for i in range(stride):
                a = cur[i - bpp] if i >= bpp else 0
                cur[i] = (line[i] + a) & 255
        elif ft == 2:
            for i in range(stride):
                cur[i] = (line[i] + prev[i]) & 255
        elif ft == 3:
            for i in range(stride):
                a = cur[i - bpp] if i >= bpp else 0
                cur[i] = (line[i] + ((a + prev[i]) >> 1)) & 255
        elif ft == 4:
            for i in range(stride):
                a = cur[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                p = a + b - c
                pa = abs(p - a)
                pb = abs(p - b)
                pc = abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                cur[i] = (line[i] + pr) & 255
        else:
            raise ValueError("bad PNG filter %d" % ft)
        if y % 1 == 0:
            pore = min(cur[bpp - 1::bpp])
            if pore < amin:
                amin = pore
        prev, cur = cur, prev
    return w, h, int(amin)


# --------------------------------------------------------------------------------------
# math helpers
# --------------------------------------------------------------------------------------
def srgb_encode(c):
    c = max(0.0, min(1.0, float(c)))
    return 12.92 * c if c <= 0.0031308 else 1.055 * (c ** (1.0 / 2.4)) - 0.055


def node_local_matrix(n):
    if "matrix" in n:
        return np.array(n["matrix"], dtype=np.float64).reshape(4, 4).T
    t = np.array(n.get("translation", [0.0, 0.0, 0.0]), dtype=np.float64)
    q = np.array(n.get("rotation", [0.0, 0.0, 0.0, 1.0]), dtype=np.float64)
    q = q / np.linalg.norm(q)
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


def node_transform_is_identity(n):
    if "matrix" in n:
        return bool(np.allclose(np.array(n["matrix"], dtype=np.float64).reshape(4, 4).T, np.eye(4), atol=1e-7))
    t = np.array(n.get("translation", [0.0, 0.0, 0.0]), dtype=np.float64)
    r = np.array(n.get("rotation", [0.0, 0.0, 0.0, 1.0]), dtype=np.float64)
    s = np.array(n.get("scale", [1.0, 1.0, 1.0]), dtype=np.float64)
    return bool(np.allclose(t, 0.0, atol=1e-7) and np.allclose(r, [0, 0, 0, 1], atol=1e-7) and np.allclose(s, 1.0, atol=1e-7))


def node_parents(nodes):
    parent = {}
    for i, n in enumerate(nodes):
        for c in n.get("children", []):
            parent[c] = i
    return parent


def compute_bounds(js, bufs):
    """Rest-pose world bounds: linear-blend skinning for skinned nodes, node world for others."""
    nodes = js["nodes"]
    parent = node_parents(nodes)
    cache = {}

    def world(i):
        if i not in cache:
            m = node_local_matrix(nodes[i])
            if i in parent:
                m = world(parent[i]) @ m
            cache[i] = m
        return cache[i]

    skin_mats = None
    if js.get("skins"):
        if len(js["skins"]) != 1:
            raise ValueError("expected exactly one skin, found %d" % len(js["skins"]))
        skin = js["skins"][0]
        ibm = read_accessor(js, bufs, skin["inverseBindMatrices"]).astype(np.float64).reshape(-1, 4, 4)
        ibm = np.transpose(ibm, (0, 2, 1))
        mats = np.stack([world(j) @ ibm[k] for k, j in enumerate(skin["joints"])])
        skin_mats = mats
    mn = np.full(3, np.inf)
    mx = np.full(3, -np.inf)
    for i, n in enumerate(nodes):
        if "mesh" not in n:
            continue
        mesh = js["meshes"][n["mesh"]]
        for prim in mesh["primitives"]:
            pos = read_accessor(js, bufs, prim["attributes"]["POSITION"]).astype(np.float64)
            if "skin" in n:
                if n["skin"] != 0 or skin_mats is None:
                    raise ValueError("unsupported skin index on node %r" % n.get("name"))
                joints = read_accessor(js, bufs, prim["attributes"]["JOINTS_0"]).astype(np.int64)
                wacc = js["accessors"][prim["attributes"]["WEIGHTS_0"]]
                weights = read_accessor(js, bufs, prim["attributes"]["WEIGHTS_0"]).astype(np.float64)
                if wacc.get("normalized"):
                    weights = weights / float(np.iinfo(COMP_DTYPE[wacc["componentType"]]).max)
                ph = np.concatenate([pos, np.ones((len(pos), 1))], axis=1)
                out = np.zeros((len(pos), 3), dtype=np.float64)
                for k in range(joints.shape[1]):
                    mm = skin_mats[np.clip(joints[:, k], 0, len(skin_mats) - 1)]
                    out += weights[:, k:k + 1] * np.einsum("nij,nj->ni", mm, ph)[:, :3]
                p = out
            else:
                w = world(i)
                p = pos @ w[:3, :3].T + w[:3, 3]
            mn = np.minimum(mn, p.min(axis=0))
            mx = np.maximum(mx, p.max(axis=0))
    if not np.all(np.isfinite(mn)):
        raise ValueError("no geometry")
    return mn, mx


def world_bounds_from_accessors(js, bufs):
    """Simple node-world bounds (no skinning) - used only for diagnostic checks."""
    nodes = js["nodes"]
    parent = node_parents(nodes)
    cache = {}

    def world(i):
        if i not in cache:
            m = node_local_matrix(nodes[i])
            if i in parent:
                m = world(parent[i]) @ m
            cache[i] = m
        return cache[i]

    mn = np.full(3, np.inf)
    mx = np.full(3, -np.inf)
    for i, n in enumerate(nodes):
        if "mesh" not in n:
            continue
        w = world(i)
        for prim in js["meshes"][n["mesh"]]["primitives"]:
            pos = read_accessor(js, bufs, prim["attributes"]["POSITION"]).astype(np.float64)
            p = pos @ w[:3, :3].T + w[:3, 3]
            mn = np.minimum(mn, p.min(axis=0))
            mx = np.maximum(mx, p.max(axis=0))
    return mn, mx


# --------------------------------------------------------------------------------------
# Builder: compact accessors / bufferViews / GLB writer
# --------------------------------------------------------------------------------------
class Builder:
    def __init__(self):
        self.accessors = []
        self.views = []
        self.bin = bytearray()
        self.dedupe = {}

    def _align(self):
        while len(self.bin) % 4:
            self.bin.append(0)

    def add_blob(self, data):
        """Raw bytes (image) as its own bufferView; returns the bufferView index."""
        self._align()
        off = len(self.bin)
        self.bin += data
        self.views.append({"buffer": 0, "byteOffset": off, "byteLength": len(data)})
        return len(self.views) - 1

    def add_accessor(self, arr, atype, comp, target=None, normalized=None, with_minmax=False, dedupe_key=None):
        dtype = np.dtype(COMP_DTYPE[comp]).newbyteorder("<")
        arr = np.ascontiguousarray(arr)
        if arr.dtype != dtype:
            arr = arr.astype(dtype)
        if atype == "SCALAR":
            if arr.ndim == 2 and arr.shape[1] == 1:
                arr = arr.reshape(-1)
            if arr.ndim != 1:
                raise ValueError("SCALAR accessor must be 1-D")
        else:
            if arr.ndim != 2 or arr.shape[1] != TYPE_NCOMP[atype]:
                raise ValueError("bad accessor shape %r for %s" % (arr.shape, atype))
        if dedupe_key is not None:
            key = (dedupe_key[0], atype, comp, bool(normalized), arr.shape, arr.tobytes())
            if key in self.dedupe:
                return self.dedupe[key]
        self._align()
        off = len(self.bin)
        data = arr.tobytes()
        self.bin += data
        view = {"buffer": 0, "byteOffset": off, "byteLength": len(data)}
        if target is not None:
            view["target"] = target
        self.views.append(view)
        acc = {"bufferView": len(self.views) - 1, "componentType": comp, "count": int(arr.shape[0]), "type": atype}
        if normalized is not None:
            acc["normalized"] = bool(normalized)
        if with_minmax:
            if atype == "SCALAR":
                acc["min"] = [float(arr.min())]
                acc["max"] = [float(arr.max())]
            else:
                acc["min"] = [float(x) for x in arr.min(axis=0)]
                acc["max"] = [float(x) for x in arr.max(axis=0)]
        self.accessors.append(acc)
        idx = len(self.accessors) - 1
        if dedupe_key is not None:
            self.dedupe[key] = idx
        return idx


def write_glb(path, js, binc):
    binc = bytes(binc)
    while len(binc) % 4:
        binc += b"\x00"
    js = dict(js)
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


# --------------------------------------------------------------------------------------
# animation optimisation
# --------------------------------------------------------------------------------------
def quat_continuity(q):
    out = q.copy()
    for i in range(1, len(out)):
        if float(np.dot(out[i], out[i - 1])) < 0.0:
            out[i] = -out[i]
    return out


def _close(seq, value, eps):
    return float(np.abs(seq - value).max()) <= eps


def simplify_channel(times, values, rest, path, tol_rel=3e-4):
    """Returns (times, values) of the reduced linear channel, or None when rest-equal."""
    t = np.asarray(times, dtype=np.float64).reshape(-1)
    v = np.asarray(values, dtype=np.float64)
    if len(t) == 0:
        raise ValueError("empty animation channel")
    if path == "rotation":
        v = quat_continuity(v)
    mag = max(1.0, float(np.abs(v).max()), float(np.abs(rest).max()))
    eps = tol_rel * mag
    if _close(v, rest[None, :], eps):
        return None
    if len(t) == 1:
        return t.copy(), v.copy()
    if _close(v, v[0][None, :], eps):
        return np.array([t[0], t[-1]]), np.stack([v[0], v[-1]])
    n = len(t)
    keep = [0]
    a = 0
    b = 2
    while b < n:
        ta, tb = t[a], t[b]
        ok = False
        if tb > ta:
            w = (t[a + 1:b] - ta) / (tb - ta)
            pred = v[a][None, :] * (1.0 - w)[:, None] + v[b][None, :] * w[:, None]
            ok = float(np.abs(v[a + 1:b] - pred).max()) <= eps
        if ok:
            b += 1
        else:
            a = b - 1
            keep.append(a)
            b = a + 2
    if keep[-1] != n - 1:
        keep.append(n - 1)
    idx = np.array(keep, dtype=np.int64)
    return t[idx], v[idx]


def optimize_animations(animations, js, bufs, nodes_out, scaled_roots, scale_s, builder):
    """Rewrites every animation with constant channels pruned/compressed and deduplicated."""
    out_anims = []
    stats = []
    joint_set = set(js["skins"][0]["joints"]) if js.get("skins") else set()
    for anim in animations:
        name = anim.get("name", "anim")
        channels_out = []
        samplers_out = []
        sampler_idx = {}
        keys_before = 0
        keys_after = 0
        channels_before = len(anim["channels"])
        dropped = 0
        constant = 0
        duration = 0.0
        first_channel_source = None

        def emit(node_idx, path, t_keep, v_keep):
            nonlocal keys_after
            t32 = t_keep.astype(np.float32).reshape(-1)
            in_acc = builder.add_accessor(t32, "SCALAR", 5126, with_minmax=True, dedupe_key=("anim_in",))
            atype = "VEC4" if path == "rotation" else "VEC3"
            v32 = v_keep.astype(np.float32).reshape(-1, 4 if path == "rotation" else 3)
            out_acc = builder.add_accessor(v32, atype, 5126, dedupe_key=("anim_out",))
            skey = (in_acc, out_acc)
            if skey not in sampler_idx:
                sampler_idx[skey] = len(samplers_out)
                samplers_out.append({"input": in_acc, "output": out_acc, "interpolation": "LINEAR"})
            channels_out.append({"sampler": sampler_idx[skey], "target": {"node": int(node_idx), "path": path}})
            keys_after += len(t32)

        for ch in anim["channels"]:
            target = ch["target"]
            node_idx = int(target["node"])
            path = target["path"]
            if path not in REST_DEFAULT:
                raise ValueError("unsupported animation path %r in %s" % (path, name))
            if joint_set and node_idx not in joint_set:
                raise ValueError("animation %s targets non-joint node %d" % (name, node_idx))
            smp = anim["samplers"][ch["sampler"]]
            if js["accessors"][smp["input"]]["componentType"] != 5126 or js["accessors"][smp["output"]]["componentType"] != 5126:
                raise ValueError("non-float animation accessor in %s" % name)
            t_in = read_accessor(js, bufs, smp["input"]).astype(np.float64).reshape(-1)
            v_in = read_accessor(js, bufs, smp["output"]).astype(np.float64)
            keys_before += len(t_in)
            duration = max(duration, float(t_in.max()))
            if first_channel_source is None:
                first_channel_source = (node_idx, path, t_in, v_in)
            v = v_in
            if path in ("translation", "scale") and node_idx in scaled_roots:
                v = v * scale_s
            rest = np.array(nodes_out[node_idx].get(path, REST_DEFAULT[path]), dtype=np.float64)
            reduced = simplify_channel(t_in, v, rest, path)
            if reduced is None:
                dropped += 1
                continue
            t_keep, v_keep = reduced
            if len(t_keep) == len(t_in) and path != "rotation":
                pass
            elif len(t_keep) <= 2:
                constant += 1
            emit(node_idx, path, t_keep, v_keep)

        if not channels_out:
            # Pure rest-pose clip (e.g. A_TPose): keep one constant channel so the clip
            # keeps its name and duration.
            node_idx, path, t_in, v_raw = first_channel_source
            v = v_raw
            if path in ("translation", "scale") and node_idx in scaled_roots:
                v = v * scale_s
            if path == "rotation":
                v = quat_continuity(v)
            if len(t_in) == 1:
                t_keep, v_keep = t_in.copy(), v.copy()
            else:
                t_keep, v_keep = np.array([t_in[0], t_in[-1]]), np.stack([v[0], v[-1]])
            emit(node_idx, path, t_keep, v_keep)
            dropped -= 1
            constant += 1

        out_anims.append({"name": name, "channels": channels_out, "samplers": samplers_out})
        stats.append({
            "name": name,
            "duration": round(duration, 4),
            "channels": len(channels_out),
            "samplers": len(samplers_out),
            "keyframes": keys_after,
            "keyframesBefore": keys_before,
            "channelsBefore": channels_before,
            "droppedRestChannels": dropped,
            "constantChannels": constant,
        })
    return out_anims, stats


# --------------------------------------------------------------------------------------
# mesh donor merge (UAL1/UAL2: animated skeleton from source + decimated preview mesh)
# --------------------------------------------------------------------------------------
def merge_mesh_donor(js, bufs, donor_js, donor_bufs):
    """Replaces the meshes referenced by mesh nodes with donor-doc meshes (same skeleton).

    Donor accessors/bufferViews/buffers are appended to the main doc; JOINTS_0 values are
    remapped by joint name to the main skin's joint order; donor materials are mapped to the
    main doc's materials by name. Returns (js, bufs, unused_old_meshes).
    """
    js = copy.deepcopy(js)
    bufs = list(bufs)
    main_joints = js["skins"][0]["joints"]
    main_names = [js["nodes"][j].get("name") for j in main_joints]
    donor_joints = donor_js["skins"][0]["joints"]
    donor_names = [donor_js["nodes"][j].get("name") for j in donor_joints]
    name_to_main = {n: i for i, n in enumerate(main_names)}
    if sorted(donor_names) != sorted(main_names):
        raise ValueError("donor skeleton joint names differ from main skeleton")
    remap = np.array([name_to_main[n] for n in donor_names], dtype=np.int64)

    # 1) append donor buffers
    buf_offset = len(bufs)
    bufs.extend(donor_bufs)
    js.setdefault("buffers", []).extend([{"byteLength": len(b)} for b in donor_bufs])

    # 2) append donor bufferViews
    bv_map = {}
    for i, bv in enumerate(donor_js.get("bufferViews", [])):
        nb = dict(bv)
        nb["buffer"] = int(bv.get("buffer", 0)) + buf_offset
        bv_map[i] = len(js.setdefault("bufferViews", []))
        js["bufferViews"].append(nb)

    # 3) append donor accessors
    acc_map = {}
    for i, acc in enumerate(donor_js.get("accessors", [])):
        na = copy.deepcopy(acc)
        if "bufferView" in na:
            na["bufferView"] = bv_map[na["bufferView"]]
        if "sparse" in na:
            sp = na["sparse"]
            sp["indices"]["bufferView"] = bv_map[sp["indices"]["bufferView"]]
            sp["values"]["bufferView"] = bv_map[sp["values"]["bufferView"]]
        acc_map[i] = len(js.setdefault("accessors", []))
        js["accessors"].append(na)

    # 4) donor materials by name -> main material index
    main_mat = {m.get("name"): i for i, m in enumerate(js.get("materials", []))}

    # 5) donor meshes -> appended meshes
    mesh_map = {}
    for i, mesh in enumerate(donor_js.get("meshes", [])):
        nm = copy.deepcopy(mesh)
        for pi, prim in enumerate(nm["primitives"]):
            attrs = {}
            for k, v in prim["attributes"].items():
                if k == "JOINTS_0":
                    jarr = read_accessor(donor_js, donor_bufs, v).astype(np.int64)
                    mapped = remap[jarr].astype(np.uint8)
                    remapped_acc = len(js["accessors"])
                    js["accessors"].append({
                        "componentType": 5121, "count": int(mapped.shape[0]), "type": "VEC4",
                    })
                    bv_idx = len(js["bufferViews"])
                    # own tiny buffer for the remapped joints
                    bufs.append(mapped.tobytes())
                    js["buffers"].append({"byteLength": len(bufs[-1])})
                    js["bufferViews"].append({"buffer": len(bufs) - 1, "byteOffset": 0, "byteLength": len(bufs[-1])})
                    js["accessors"][remapped_acc]["bufferView"] = bv_idx
                    attrs[k] = remapped_acc
                else:
                    attrs[k] = acc_map[v]
            prim["attributes"] = attrs
            prim["indices"] = acc_map[prim["indices"]]
            if "targets" in prim:
                new_targets = []
                for tg in prim["targets"]:
                    new_targets.append({k: acc_map[v] for k, v in tg.items()})
                prim["targets"] = new_targets
            dmat_name = donor_js["materials"][prim["material"]].get("name")
            if dmat_name not in main_mat:
                raise ValueError("donor material %r not present in main doc" % dmat_name)
            prim["material"] = main_mat[dmat_name]
        mesh_map[i] = len(js.setdefault("meshes", []))
        js["meshes"].append(nm)

    # 6) re-point mesh nodes by node name
    donor_node_mesh = {}
    for n in donor_js["nodes"]:
        if "mesh" in n:
            donor_node_mesh[n.get("name")] = mesh_map[n["mesh"]]
    used = set()
    for n in js["nodes"]:
        if "mesh" in n:
            nm = n.get("name")
            if nm not in donor_node_mesh:
                raise ValueError("mesh node %r has no donor mesh" % nm)
            n["mesh"] = donor_node_mesh[nm]
            used.add(n["mesh"])
    return js, bufs, used


# --------------------------------------------------------------------------------------
# job table
# --------------------------------------------------------------------------------------
def snake(name):
    return "_".join(re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", tok).lower() for tok in name.split("_"))


def build_jobs(E, W):
    jobs = []
    blender_out = os.path.join(W, "blender", "out")
    blender_farm = os.path.join(W, "blender", "farm")

    # ---- characters/body -------------------------------------------------------------
    body_dir = os.path.join(E, "base_characters", "Base Characters", "Godot - UE")
    for src_name, job_id in (("Superhero_Female_FullBody", "body_female"), ("Superhero_Male_FullBody", "body_male")):
        orig = os.path.join(body_dir, src_name + ".gltf")
        jobs.append({
            "id": job_id, "dst": "characters/body/%s.glb" % job_id, "pack": "base_characters",
            "sourceModel": src_name, "sourceFile": "base_characters/Base Characters/Godot - UE/%s.gltf" % src_name,
            "docPath": os.path.join(blender_out, snake(src_name) + ".glb"), "matDocPath": orig,
            "category": "CHARACTER", "subcategory": "body", "decimated": True,
            "sourceTriangles": BODY_DECIMATED[src_name], "decimateRatio": None,
            "expectJoints": 65, "expectAnims": 0,
            "optimizations": ["decimated in Blender 4.2 (Decimate COLLAPSE, arms/eyes untouched) to fit 12000-triangle budget",
                              "baseColor texture re-attached by material name after Blender pass"],
        })

    # ---- characters/hair -------------------------------------------------------------
    hair_rig = os.path.join(E, "base_characters", "Hairstyles", "Rigged to Head Bone", "glTF (Godot -Unreal)")
    hair_zero = os.path.join(E, "base_characters", "Hairstyles", "Origin at 0", "glTF (Godot)")
    for style in HAIR_STYLES:
        sid = snake(style)
        jobs.append({
            "id": sid, "dst": "characters/hair/%s.glb" % sid, "pack": "base_characters",
            "sourceModel": style, "sourceFile": "base_characters/Hairstyles/Rigged to Head Bone/glTF (Godot -Unreal)/%s.gltf" % style,
            "docPath": os.path.join(hair_rig, style + ".gltf"),
            "category": "CHARACTER", "subcategory": "hair", "rigVariant": "rigged",
            "expectJoints": 65, "expectAnims": 0, "optimizations": [],
        })
        jobs.append({
            "id": sid + "_origin0", "dst": "characters/hair/%s_origin0.glb" % sid, "pack": "base_characters",
            "sourceModel": style, "sourceFile": "base_characters/Hairstyles/Origin at 0/glTF (Godot)/%s.gltf" % style,
            "docPath": os.path.join(hair_zero, style + ".gltf"), "bakeNodeTransform": True,
            "category": "CHARACTER", "subcategory": "hair", "rigVariant": "static_origin0",
            "expectJoints": 0, "expectAnims": 0, "optimizations": [],
        })

    # ---- outfits ----------------------------------------------------------------------
    outfit_dir = os.path.join(E, "outfits_fantasy", "Exports", "glTF (Godot-Unreal)", "Outfits")
    for name in OUTFIT_FULL:
        oid = name.lower()
        orig = os.path.join(outfit_dir, name + ".gltf")
        decimated = oid in OUTFIT_DECIMATED
        job = {
            "id": oid, "dst": "outfits/%s.glb" % oid, "pack": "outfits_fantasy",
            "sourceModel": name, "sourceFile": "outfits_fantasy/Exports/glTF (Godot-Unreal)/Outfits/%s.gltf" % name,
            "docPath": os.path.join(blender_out, oid + ".glb") if decimated else orig,
            "category": "CHARACTER", "subcategory": "outfit", "decimated": decimated,
            "sourceTriangles": OUTFIT_DECIMATED.get(oid), "decimateRatio": None,
            "expectJoints": 65, "expectAnims": 0, "expectMorph": "Size",
            "optimizations": [],
        }
        if decimated:
            job["matDocPath"] = orig
            job["optimizations"] = [
                "decimated in Blender 4.2 (uniform Decimate COLLAPSE to fit 12000-triangle budget; 'Size' shape key delta transferred by BVH barycentric interpolation)",
                "baseColor texture re-attached by material name after Blender pass"]
        jobs.append(job)

    modular_dir = os.path.join(E, "outfits_fantasy", "Exports", "glTF (Godot-Unreal)", "Modular Parts")
    for fn in sorted(os.listdir(modular_dir)):
        if not fn.lower().endswith(".gltf"):
            continue
        name = fn[:-5]
        mid = name.lower()
        jobs.append({
            "id": mid, "dst": "outfits/modular/%s.glb" % mid, "pack": "outfits_fantasy",
            "sourceModel": name, "sourceFile": "outfits_fantasy/Exports/glTF (Godot-Unreal)/Modular Parts/%s.gltf" % name,
            "docPath": os.path.join(modular_dir, fn),
            "category": "CHARACTER", "subcategory": "outfit_modular",
            "expectJoints": 65, "expectAnims": 0,
            "expectMorph": None if name.endswith("_Head_Hood") else "Size", "optimizations": [],
        })

    # ---- animation libraries ------------------------------------------------------------
    ual1 = os.path.join(E, "anim_lib_1", "Unreal-Godot", "UAL1_Standard.glb")
    ual2 = os.path.join(E, "anim_lib_2", "Unreal-Godot", "UAL2_Standard.glb")
    man_f = os.path.join(E, "anim_lib_2", "Female Mannequin", "Unreal-Godot", "Mannequin_F.glb")
    jobs.append({
        "id": "ual1_standard", "dst": "animations/ual1_standard.glb", "pack": "anim_lib_1",
        "sourceModel": "UAL1_Standard", "sourceFile": "anim_lib_1/Unreal-Godot/UAL1_Standard.glb",
        "docPath": ual1, "donorPath": os.path.join(blender_out, "ual1_standard.glb"), "matDocPath": ual1,
        "category": "CHARACTER", "subcategory": "animation_library", "decimated": True,
        "sourceTriangles": MODULAR_DECIMATED["ual1_standard"], "decimateRatio": None,
        "expectJoints": 65, "expectAnims": 43,
        "optimizations": ["preview mannequin mesh decimated in Blender 4.2 (0.80) to fit 12000-triangle budget; source skeleton + 43 clips kept",
                          "TEXCOORD_0 dropped (flat-coloured preview mesh)"],
    })
    jobs.append({
        "id": "ual2_standard", "dst": "animations/ual2_standard.glb", "pack": "anim_lib_2",
        "sourceModel": "UAL2_Standard", "sourceFile": "anim_lib_2/Unreal-Godot/UAL2_Standard.glb",
        "docPath": ual2, "donorPath": os.path.join(blender_out, "ual2_standard.glb"), "matDocPath": ual2,
        "category": "CHARACTER", "subcategory": "animation_library", "decimated": True,
        "sourceTriangles": MODULAR_DECIMATED["ual2_standard"], "decimateRatio": None,
        "expectJoints": 65, "expectAnims": 43,
        "optimizations": ["preview mannequin mesh decimated in Blender 4.2 (0.80) to fit 12000-triangle budget; source skeleton + 43 clips kept",
                          "TEXCOORD_0 dropped (flat-coloured preview mesh)"],
    })
    jobs.append({
        "id": "mannequin_f", "dst": "animations/mannequin_f.glb", "pack": "anim_lib_2",
        "sourceModel": "Mannequin_F", "sourceFile": "anim_lib_2/Female Mannequin/Unreal-Godot/Mannequin_F.glb",
        "docPath": os.path.join(blender_out, "mannequin_f.glb"), "matDocPath": man_f,
        "category": "CHARACTER", "subcategory": "animation_library", "decimated": True,
        "sourceTriangles": MODULAR_DECIMATED["mannequin_f"], "decimateRatio": None,
        "expectJoints": 65, "expectAnims": 0,
        "optimizations": ["decimated in Blender 4.2 (0.80) to fit 12000-triangle budget",
                          "flat colours taken from source Mannequin_F materials", "TEXCOORD_0 dropped (flat-coloured preview mesh)"],
    })

    # ---- animated animals ---------------------------------------------------------------
    anim_dir = os.path.join(E, "animated_animals", "gltf")
    for fn in sorted(os.listdir(anim_dir)):
        if not fn.lower().endswith(".gltf"):
            continue
        name = fn[:-5]
        sid = snake(name)
        jobs.append({
            "id": "animated_" + sid, "dst": "animals/animated/%s.glb" % sid, "pack": "animated_animals",
            "sourceModel": name, "sourceFile": "animated_animals/gltf/%s.gltf" % name,
            "docPath": os.path.join(anim_dir, fn), "scaleTarget": TARGET_HEIGHTS_ANIMATED[name],
            "category": "ANIMAL", "subcategory": "animated_animal", "expectAnims": "source",
            "optimizations": [],
        })

    # ---- farm animals (.blend -> GLB by blender_export_farm.py) ----------------------------
    for name, target in TARGET_HEIGHTS_FARM.items():
        lid = name.lower()
        jobs.append({
            "id": "farm_" + lid, "dst": "animals/farm/%s.glb" % lid, "pack": "farm_animals",
            "sourceModel": name, "sourceFile": "farm_animals/blends/%s.blend" % name,
            "docPath": os.path.join(blender_farm, lid + ".glb"), "scaleTarget": target,
            "category": "ANIMAL", "subcategory": "farm_animal",
            "expectJoints": FARM_JOINTS[name], "expectAnims": FARM_ACTIONS, "optimizations": [],
        })
    return jobs


# --------------------------------------------------------------------------------------
# material specs / textures
# --------------------------------------------------------------------------------------
def strip_mat_suffix(name):
    return re.sub(r"\.\d{3}$", "", name)


def build_mat_specs(spec_js, spec_dir):
    specs = {}
    for m in spec_js.get("materials", []):
        name = m.get("name")
        pbr = m.get("pbrMetallicRoughness", {})
        tex_path = None
        if "baseColorTexture" in pbr:
            tex = spec_js["textures"][pbr["baseColorTexture"]["index"]]
            img = spec_js["images"][tex["source"]]
            uri = img.get("uri")
            if not uri:
                raise ValueError("material %r: baseColor image has no uri" % name)
            tex_path = os.path.normpath(os.path.join(spec_dir, unquote(uri)))
        specs[name] = {
            "name": name,
            "texturePath": tex_path,
            "linear": [float(x) for x in pbr.get("baseColorFactor", [1.0, 1.0, 1.0, 1.0])[:3]],
            "roughness": float(pbr.get("roughnessFactor", 1.0)),
            "doubleSided": bool(m.get("doubleSided", False)),
        }
    return specs


def lookup_mat_spec(specs, geom_name):
    if geom_name in specs:
        return specs[geom_name]
    base = strip_mat_suffix(geom_name)
    if base in specs:
        return specs[base]
    raise KeyError("no material spec for %r (base %r)" % (geom_name, base))


def collect_textures(jobs, tex_dir):
    """Finds every baseColor texture needed by the jobs; returns {src_path: info}."""
    needed = {}
    needed_by_src = {}
    for job in jobs:
        geom_path = job.get("donorPath") or job["docPath"]
        js, _ = load_doc(geom_path)
        names = []
        for m in js.get("materials", []):
            nm = m.get("name")
            if nm not in names:
                names.append(nm)
        spec_path = job.get("matDocPath") or job["docPath"]
        sjs, _ = load_doc(spec_path)
        specs = build_mat_specs(sjs, os.path.dirname(spec_path))
        for nm in names:
            spec = lookup_mat_spec(specs, nm)
            tp = spec["texturePath"]
            if tp and tp not in needed:
                if not os.path.exists(tp):
                    raise FileNotFoundError("texture missing: %s" % tp)
                w, h, amin = png_alpha_min(tp)
                alpha = amin < 255
                fmt = "png" if alpha else "jpg"
                stem = os.path.splitext(os.path.basename(tp))[0]
                if stem in needed:
                    # The packs ship identical baseColor maps next to each glTF; keep one copy.
                    first = needed[stem]
                    if (first["srcWidth"], first["srcHeight"], first["alpha"]) != (w, h, alpha):
                        raise ValueError("texture %r has conflicting copies: %s vs %s" % (stem, first["src"], tp))
                    with open(first["src"], "rb") as fa, open(tp, "rb") as fb:
                        if fa.read() != fb.read():
                            raise ValueError("texture %r has differing copies: %s vs %s" % (stem, first["src"], tp))
                    needed_by_src[tp] = first
                    continue
                out = os.path.join(tex_dir, "%s_%d.%s" % (stem, TEXTURE_MAX_PX, fmt))
                info = {"src": tp, "out": out, "format": fmt, "alpha": alpha, "name": stem,
                        "srcWidth": w, "srcHeight": h, "srcAlphaMin": amin}
                needed[stem] = info
                needed_by_src[tp] = info
    return needed_by_src


def run_resize_script(needed, ps1_path, work_dir):
    os.makedirs(os.path.dirname(ps1_path), exist_ok=True)
    jobs = []
    seen_out = set()
    for info in needed.values():
        if info["out"] in seen_out:
            continue
        seen_out.add(info["out"])
        jobs.append({"src": info["src"], "out": info["out"], "maxPx": TEXTURE_MAX_PX,
                     "format": info["format"], "quality": TEXTURE_JPEG_QUALITY})
    jobs_path = os.path.join(work_dir, "texture_jobs.json")
    with open(jobs_path, "w", encoding="utf-8") as f:
        json.dump(jobs, f, indent=1)
    cmd = ["powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", ps1_path, "-JobsFile", jobs_path]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError("resize_textures.ps1 failed:\n%s\n%s" % (res.stdout[-2000:], res.stderr[-2000:]))
    lines = [ln for ln in res.stdout.splitlines() if ln.strip().startswith("RESIZED")]
    if len(lines) != len(jobs):
        raise RuntimeError("resize_textures.ps1 produced %d/%d outputs\n%s" % (len(lines), len(jobs), res.stdout[-2000:]))
    return len(lines)


# --------------------------------------------------------------------------------------
# model builder
# --------------------------------------------------------------------------------------
def build_model(job, ctx):
    t0 = time.time()
    tex_map = ctx["tex_map"]
    src_js, src_bufs = load_doc(job["docPath"])
    donor_used = None
    if job.get("donorPath"):
        djs, dbufs = load_doc(job["donorPath"])
        js, bufs, donor_used = merge_mesh_donor(src_js, src_bufs, djs, dbufs)
    else:
        js, bufs = src_js, src_bufs
    spec_path = job.get("matDocPath") or job["docPath"]
    spec_js, _ = load_doc(spec_path)
    mat_specs = build_mat_specs(spec_js, os.path.dirname(spec_path))

    src_mn, src_mx = compute_bounds(js, bufs)
    src_height = float(src_mx[1] - src_mn[1])
    scale_s = 1.0
    target = job.get("scaleTarget")
    if target:
        scale_s = float(target) / src_height

    nodes_out = []
    for n in js["nodes"]:
        nn = {}
        for k in ("name", "children", "translation", "rotation", "scale", "matrix", "mesh", "skin"):
            if k in n:
                nn[k] = copy.deepcopy(n[k])
        nodes_out.append(nn)
    parent = node_parents(js["nodes"])
    skins_src = js.get("skins", [])
    if len(skins_src) > 1:
        raise ValueError("multiple skins not supported")
    joints = list(skins_src[0]["joints"]) if skins_src else []
    joint_set = set(joints)

    # ---- rigorous checks on the rig we are about to ship --------------------------------
    for j in joints:
        p = parent.get(j)
        while p is not None and p not in joint_set:
            if not node_transform_is_identity(js["nodes"][p]):
                raise ValueError("joint %r has non-identity non-joint ancestor %r" % (js["nodes"][j].get("name"), js["nodes"][p].get("name")))
            p = parent.get(p)
    if skins_src:
        for i, n in enumerate(js["nodes"]):
            if "skin" in n and n["skin"] != 0:
                raise ValueError("unsupported skin index")

    # ---- 1) root-joint scale normalisation (animated + farm animals) ---------------------
    scaled_roots = set()
    if target and abs(scale_s - 1.0) > 1e-12:
        for j in joints:
            if parent.get(j) not in joint_set:
                n = nodes_out[j]
                if "matrix" in n:
                    raise ValueError("root joint uses matrix; TRS expected")
                t = n.get("translation", [0.0, 0.0, 0.0])
                s = n.get("scale", [1.0, 1.0, 1.0])
                n["translation"] = [float(x) * scale_s for x in t]
                n["scale"] = [float(x) * scale_s for x in s]
                scaled_roots.add(j)
        # unskinned mesh nodes scale through their own node TRS only when they hang directly
        # off the identity armature; meshes parented under a (scaled) joint inherit the scale
        # (e.g. Stag_Horns is a child of the Head joint).
        for i, n in enumerate(nodes_out):
            if "mesh" not in n or "skin" in n:
                continue
            if "matrix" in n:
                raise ValueError("unskinned mesh node %r uses matrix" % n.get("name"))
            p = parent.get(i)
            inherits_joint_scale = False
            while p is not None:
                if p in joint_set:
                    inherits_joint_scale = True
                    break
                if not node_transform_is_identity(js["nodes"][p]):
                    raise ValueError("unskinned mesh node %r has non-identity ancestor %r" % (n.get("name"), js["nodes"][p].get("name")))
                p = parent.get(p)
            if inherits_joint_scale:
                continue
            t = n.get("translation", [0.0, 0.0, 0.0])
            s = n.get("scale", [1.0, 1.0, 1.0])
            n["translation"] = [float(x) * scale_s for x in t]
            n["scale"] = [float(x) * scale_s for x in s]
    bounds_mn = src_mn * scale_s
    bounds_mx = src_mx * scale_s

    # ---- 2) optional node-transform bake (origin-0 hair) ----------------------------------
    bake_pos = {}
    bake_nrm = {}
    if job.get("bakeNodeTransform"):
        if skins_src:
            raise ValueError("bakeNodeTransform is only valid for static meshes")
        for i, n in enumerate(nodes_out):
            if "mesh" not in n or node_transform_is_identity(n):
                continue
            if n.get("children"):
                raise ValueError("cannot bake transform of node %r with children" % n.get("name"))
            if i in parent and not node_transform_is_identity(nodes_out[parent[i]]):
                raise ValueError("cannot bake transform of node %r with transformed parent" % n.get("name"))
            m = node_local_matrix(n)
            lin = m[:3, :3]
            nrm_mat = np.linalg.inv(lin).T
            for pi, prim in enumerate(js["meshes"][n["mesh"]]["primitives"]):
                pos = read_accessor(js, bufs, prim["attributes"]["POSITION"]).astype(np.float64)
                ph = np.concatenate([pos, np.ones((len(pos), 1))], axis=1)
                bake_pos[(n["mesh"], pi)] = (ph @ m.T)[:, :3].astype(np.float32)
                if "NORMAL" in prim["attributes"]:
                    nrm = read_accessor(js, bufs, prim["attributes"]["NORMAL"]).astype(np.float64)
                    n2 = nrm @ nrm_mat.T
                    ln = np.linalg.norm(n2, axis=1, keepdims=True)
                    ln[ln < 1e-20] = 1.0
                    bake_nrm[(n["mesh"], pi)] = (n2 / ln).astype(np.float32)
            for k in ("translation", "rotation", "scale", "matrix"):
                n.pop(k, None)

    # ---- 3) used meshes / material names ---------------------------------------------------
    mesh_order = []
    for n in nodes_out:
        if "mesh" in n and n["mesh"] not in mesh_order:
            mesh_order.append(n["mesh"])
    if not mesh_order:
        raise ValueError("model has no mesh nodes")
    has_textures = False
    used_mat_names = []
    for mi in mesh_order:
        for prim in js["meshes"][mi]["primitives"]:
            if "material" not in prim:
                raise ValueError("primitive without material")
            gname = js["materials"][prim["material"]].get("name")
            spec = lookup_mat_spec(mat_specs, gname)
            if spec["texturePath"]:
                has_textures = True
            if spec["name"] not in used_mat_names:
                used_mat_names.append(spec["name"])

    builder = Builder()
    out_materials = []
    out_textures = []
    out_images = []
    out_samplers = [{"magFilter": 9729, "minFilter": 9987}]
    mat_remap = {}
    manifest_materials = []
    manifest_textures = []
    seen_tex = {}
    for mname in used_mat_names:
        spec = mat_specs[mname]
        idx = len(out_materials)
        mat_remap[mname] = idx
        if spec["texturePath"]:
            tp = spec["texturePath"]
            if tp not in tex_map:
                raise KeyError("texture not resized: %s" % tp)
            tm = tex_map[tp]
            with open(tm["out"], "rb") as f:
                blob = f.read()
            mime = "image/png" if tm["format"] == "png" else "image/jpeg"
            tw, th = image_dims(blob, mime)
            if max(tw, th) > MAX_TEXTURE_PX or tw > th:
                raise ValueError("texture %s out of budget: %dx%d" % (tp, tw, th))
            if tp not in seen_tex:
                view_idx = builder.add_blob(blob)
                out_images.append({"name": tm["name"], "mimeType": mime, "bufferView": view_idx})
                out_textures.append({"source": len(out_images) - 1, "sampler": 0})
                seen_tex[tp] = len(out_textures) - 1
                manifest_textures.append({
                    "name": tm["name"], "format": tm["format"], "width": tw, "height": th,
                    "bytes": len(blob), "alpha": bool(tm["alpha"]), "source": os.path.basename(tp),
                })
            tex_index = seen_tex[tp]
            pbr = {
                "baseColorFactor": [1.0, 1.0, 1.0, 1.0],
                "baseColorTexture": {"index": tex_index},
                "metallicFactor": 0,
                "roughnessFactor": TEXTURED_ROUGHNESS,
            }
            out_materials.append({
                "name": mname, "doubleSided": spec["doubleSided"], "alphaMode": "OPAQUE",
                "pbrMetallicRoughness": pbr,
            })
            manifest_materials.append({
                "name": mname, "baseColorSrgb": [1.0, 1.0, 1.0], "baseColorLinear": [1.0, 1.0, 1.0],
                "roughness": TEXTURED_ROUGHNESS, "metallic": 0.0, "alphaMode": "OPAQUE",
                "texture": tm["name"],
            })
        else:
            lin = spec["linear"]
            srgb = [round(srgb_encode(c), 4) for c in lin]
            rough = round(spec["roughness"], 4)
            pbr = {
                "baseColorFactor": [srgb[0], srgb[1], srgb[2], 1.0],
                "metallicFactor": 0,
                "roughnessFactor": rough,
            }
            out_materials.append({
                "name": mname, "doubleSided": spec["doubleSided"], "alphaMode": "OPAQUE",
                "pbrMetallicRoughness": pbr,
            })
            manifest_materials.append({
                "name": mname, "baseColorSrgb": srgb, "baseColorLinear": [round(c, 4) for c in lin],
                "roughness": rough, "metallic": 0.0, "alphaMode": "OPAQUE", "texture": None,
            })

    # ---- 4) meshes --------------------------------------------------------------------------
    mesh_remap = {}
    out_meshes = []
    triangles = 0
    vertices = 0
    primitives = 0
    attrs_seen = set()
    morph_names = []
    morph_prims = 0
    for old_mi in mesh_order:
        mesh = js["meshes"][old_mi]
        target_names = (mesh.get("extras") or {}).get("targetNames")
        mesh_weights = mesh.get("weights")
        out_prims = []
        for pi, prim in enumerate(mesh["primitives"]):
            if prim.get("mode", 4) != 4:
                raise ValueError("primitive mode %r not supported" % prim.get("mode"))
            attrs = {}
            src_attrs = prim["attributes"]
            for attr in ATTR_ORDER:
                if attr not in src_attrs:
                    if attr == "TEXCOORD_0" and not has_textures:
                        continue
                    if attr == "TEXCOORD_0" and has_textures:
                        raise ValueError("textured model primitive lacks TEXCOORD_0 (%s)" % mesh.get("name"))
                    if attr in ("JOINTS_0", "WEIGHTS_0", "NORMAL"):
                        continue
                    continue
                if attr == "TEXCOORD_0" and not has_textures:
                    continue
                a_idx = src_attrs[attr]
                acc = js["accessors"][a_idx]
                ctype = acc["componentType"]
                atype = acc["type"]
                normalized = acc.get("normalized")
                arr = read_accessor(js, bufs, a_idx)
                if attr in ("POSITION", "NORMAL"):
                    if (old_mi, pi) in bake_pos:
                        arr = bake_pos[(old_mi, pi)] if attr == "POSITION" else bake_nrm[(old_mi, pi)]
                    arr = arr.astype(np.float32)
                    if attr == "POSITION":
                        attrs[attr] = builder.add_accessor(arr, "VEC3", 5126, target=ARRAY_BUFFER, with_minmax=True)
                    else:
                        attrs[attr] = builder.add_accessor(arr, "VEC3", 5126, target=ARRAY_BUFFER)
                elif attr == "TEXCOORD_0":
                    if ctype == 5126:
                        arr = arr.astype(np.float32)
                    attrs[attr] = builder.add_accessor(arr, "VEC2", ctype, target=ARRAY_BUFFER, normalized=normalized)
                elif attr == "JOINTS_0":
                    attrs[attr] = builder.add_accessor(arr, "VEC4", ctype, target=ARRAY_BUFFER, normalized=normalized)
                elif attr == "WEIGHTS_0":
                    attrs[attr] = builder.add_accessor(arr, "VEC4", ctype, target=ARRAY_BUFFER, normalized=normalized)
                else:
                    raise ValueError("unexpected attribute %s" % attr)
                attrs_seen.add(attr)
            if "POSITION" not in attrs:
                raise ValueError("primitive without POSITION")
            if "indices" not in prim:
                raise ValueError("non-indexed primitive not expected")
            idx_acc = js["accessors"][prim["indices"]]
            ictype = idx_acc["componentType"]
            if ictype not in (5121, 5123, 5125):
                raise ValueError("bad index component type")
            iarr = read_accessor(js, bufs, prim["indices"]).reshape(-1)
            out_idx = builder.add_accessor(iarr, "SCALAR", ictype, target=ELEMENT_ARRAY_BUFFER)
            gname = js["materials"][prim["material"]].get("name")
            mname = lookup_mat_spec(mat_specs, gname)["name"]
            out_prim = {"attributes": attrs, "indices": out_idx, "material": mat_remap[mname], "mode": 4}
            vcount = int(js["accessors"][src_attrs["POSITION"]]["count"])
            triangles += int(idx_acc["count"]) // 3
            vertices += vcount
            primitives += 1
            src_targets = prim.get("targets") or []
            if src_targets:
                out_targets = []
                for ti, tg in enumerate(src_targets):
                    if "POSITION" not in tg:
                        raise ValueError("morph target without POSITION")
                    tarr = read_accessor(js, bufs, tg["POSITION"]).astype(np.float32)
                    if tarr.shape != (vcount, 3):
                        raise ValueError("morph target vertex count mismatch")
                    out_targets.append({"POSITION": builder.add_accessor(tarr, "VEC3", 5126)})
                out_prim["targets"] = out_targets
                morph_prims += 1
            out_prims.append(out_prim)
        out_mesh = {"name": mesh.get("name", "mesh"), "primitives": out_prims}
        if any("targets" in p for p in out_prims):
            ntargets = len(next(p for p in out_prims if "targets" in p)["targets"])
            names = list(target_names) if target_names else ["target%d" % k for k in range(ntargets)]
            if len(names) != ntargets:
                raise ValueError("mesh %r targetNames %r != target count %d" % (mesh.get("name"), names, ntargets))
            weights = [float(w) for w in (mesh_weights or [0.0] * len(names))]
            out_mesh["weights"] = weights
            out_mesh["extras"] = {"targetNames": names}
            for nm in names:
                if nm not in morph_names:
                    morph_names.append(nm)
        mesh_remap[old_mi] = len(out_meshes)
        out_meshes.append(out_mesh)
    for n in nodes_out:
        if "mesh" in n:
            n["mesh"] = mesh_remap[n["mesh"]]

    # ---- 5) skins -----------------------------------------------------------------------------
    out_skins = []
    for skin in skins_src:
        ibm = read_accessor(js, bufs, skin["inverseBindMatrices"]).astype(np.float32)
        ibm_acc = builder.add_accessor(ibm.reshape(-1, 16), "MAT4", 5126)
        sk = {"name": skin.get("name", "Skin"), "joints": [int(j) for j in skin["joints"]], "inverseBindMatrices": ibm_acc}
        if "skeleton" in skin:
            sk["skeleton"] = int(skin["skeleton"])
        out_skins.append(sk)

    # ---- 6) animations --------------------------------------------------------------------------
    out_anims = []
    anim_stats = []
    if js.get("animations"):
        out_anims, anim_stats = optimize_animations(js["animations"], js, bufs, nodes_out, scaled_roots, scale_s, builder)

    scenes_src = js.get("scenes") or [{"nodes": []}]
    out_scene = {"nodes": [int(x) for x in scenes_src[js.get("scene", 0)].get("nodes", [])]}
    if scenes_src[0].get("name"):
        out_scene["name"] = scenes_src[0]["name"]

    out_js = {
        "asset": {"version": "2.0", "generator": "Avlu G5-G7 prep (tools/g5g7/prepare_g5_g7.py)"},
        "scene": 0,
        "scenes": [out_scene],
        "nodes": nodes_out,
    }
    if out_meshes:
        out_js["meshes"] = out_meshes
    if out_skins:
        out_js["skins"] = out_skins
    if out_anims:
        out_js["animations"] = out_anims
    if out_materials:
        out_js["materials"] = out_materials
    if out_textures:
        out_js["textures"] = out_textures
        out_js["images"] = out_images
        out_js["samplers"] = out_samplers
    out_js["accessors"] = builder.accessors
    out_js["bufferViews"] = builder.views

    dst = os.path.join(ctx["out_root"], job["dst"])
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    write_glb(dst, out_js, builder.bin)
    glb_bytes = os.path.getsize(dst)

    # ---- 7) verification (re-read the produced file) ----------------------------------------------
    vjs, vbufs = load_doc(dst)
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
    tex_dims = [image_dims(vbinc[vjs["bufferViews"][im["bufferView"]].get("byteOffset", 0):
                                    vjs["bufferViews"][im["bufferView"]].get("byteOffset", 0) + vjs["bufferViews"][im["bufferView"]]["byteLength"]],
                           im["mimeType"]) for im in vjs.get("images", [])]
    cpu_est = triangles * 3 * 72 + sum(w * h * 4 for w, h in tex_dims)
    if triangles > MAX_TRIANGLES:
        raise AssertionError("%s: %d triangles exceeds %d" % (job["id"], triangles, MAX_TRIANGLES))
    if cpu_est > MAX_CPU_BYTES:
        raise AssertionError("%s: cpu estimate %d exceeds %d" % (job["id"], cpu_est, MAX_CPU_BYTES))
    if any(max(w, h) > MAX_TEXTURE_PX or w > h for w, h in tex_dims):
        raise AssertionError("%s: texture dims out of budget %r" % (job["id"], tex_dims))
    v_anims = vjs.get("animations", [])
    v_joints = len(vjs["skins"][0]["joints"]) if vjs.get("skins") else 0
    if "expectJoints" in job and v_joints != job["expectJoints"]:
        raise AssertionError("%s: joints %d != expected %d" % (job["id"], v_joints, job["expectJoints"]))
    v_anim_names = [a["name"] for a in v_anims]
    if "expectAnims" in job:
        exp = job["expectAnims"]
        if exp == "source":
            exp = [a.get("name") for a in js.get("animations", [])]
        if isinstance(exp, int):
            if len(v_anims) != exp:
                raise AssertionError("%s: %d animations != expected %d" % (job["id"], len(v_anims), exp))
        else:
            if v_anim_names != exp:
                raise AssertionError("%s: animation names %r != expected %r" % (job["id"], v_anim_names, exp))
    if job.get("expectMorph"):
        for m in vjs["meshes"]:
            if "primitives" in m and any(p.get("targets") for p in m["primitives"]):
                tn = (m.get("extras") or {}).get("targetNames")
                if not tn or job["expectMorph"] not in tn:
                    raise AssertionError("%s: mesh %r lost morph target %r" % (job["id"], m.get("name"), job["expectMorph"]))
        if not any(nm == job["expectMorph"] for nm in morph_names):
            raise AssertionError("%s: model lost morph target %r" % (job["id"], job["expectMorph"]))
    if any(n.get("matrix") is not None for n in vjs["nodes"]):
        raise AssertionError("%s: node matrix left in output" % job["id"])

    # ---- 8) manifest record ---------------------------------------------------------------------
    opt = []
    if out_materials and all(m.get("texture") for m in manifest_materials):
        pass
    if manifest_textures:
        opt.append("normal / ORM / auxiliary textures removed")
        for t in manifest_textures:
            opt.append("%s %dx%d %s" % (t["name"], t["width"], t["height"], t["format"].upper()))
    else:
        opt.append("no textures embedded (flat baseColorFactor)")
    if any(m.get("texture") for m in manifest_materials):
        opt.append("baseColorFactor [1,1,1,1] + sRGB baseColor texture (JPEG q%d)" % TEXTURE_JPEG_QUALITY)
    flat_mats = [m for m in manifest_materials if not m.get("texture")]
    if flat_mats:
        opt.append("flat material colours sRGB-encoded into baseColorFactor for Avlu shader")
    opt.append("metallicFactor 0, alphaMode OPAQUE")
    opt.append("neutral white COLOR_0 / unused COLOR_1+ / TEXCOORD_1+ removed")
    if morph_names:
        opt.append("morph targets kept (POSITION deltas only; names %s, default weight 0)" % ",".join(morph_names))
    if job.get("bakeNodeTransform"):
        opt.append("node transform (rotation + scale) baked into POSITION/NORMAL; node is identity")
    if target:
        opt.append("scaled to %.2f m height on root joints (rest + animation translation/scale x %.4f; IBM/vertices untouched)" % (target, scale_s))
    if out_anims:
        kb = sum(s["keyframesBefore"] for s in anim_stats)
        ka = sum(s["keyframes"] for s in anim_stats)
        cb = sum(s["channelsBefore"] for s in anim_stats)
        ca = sum(s["channels"] for s in anim_stats)
        opt.append("animation channels optimised: %d -> %d channels, %d -> %d keys (rest-equal constants dropped, constants to 2 keys, linear collinear keys removed, shared time accessors/samplers)" % (cb, ca, kb, ka))
    opt.extend(job.get("optimizations", []))
    if job.get("decimated"):
        ratio = round(triangles / float(job["sourceTriangles"] or job["sourceTriangles"]), 4)
    else:
        ratio = None
    size = bounds_mx - bounds_mn
    record = {
        "id": job["id"],
        "file": job["dst"],
        "pack": job["pack"],
        "sourceModel": job["sourceModel"],
        "sourceFile": job["sourceFile"],
        "category": job["category"],
        "subcategory": job["subcategory"],
        "rigType": "animated" if out_anims else ("skinned" if out_skins else "static"),
        "triangles": triangles,
        "vertices": vertices,
        "primitives": primitives,
        "joints": v_joints if v_joints else None,
        "attributes": sorted(attrs_seen),
        "animations": [{"name": s["name"], "duration": s["duration"], "channels": s["channels"], "keyframes": s["keyframes"]} for s in anim_stats],
        "morphTargets": ([{"name": nm, "primitives": morph_prims, "defaultWeight": 0.0} for nm in morph_names] if morph_names else None),
        "materials": manifest_materials,
        "textures": manifest_textures,
        "bounds": {
            "min": [round(float(x), 4) for x in bounds_mn],
            "max": [round(float(x), 4) for x in bounds_mx],
            "size": [round(float(x), 4) for x in size],
        },
        "sourceBoundsHeight": round(src_height, 5),
        "targetHeightMeters": float(target) if target else None,
        "scaleApplied": round(scale_s, 6) if target else 1.0,
        "glbBytes": glb_bytes,
        "decimated": bool(job.get("decimated")),
        "sourceTriangles": int(job["sourceTriangles"]) if job.get("sourceTriangles") else triangles,
        "decimateRatio": ratio,
        "optimizations": opt,
        "cpuBytesEstimate": cpu_est,
        "budget": {
            "maxTriangles": MAX_TRIANGLES, "maxTexturePx": MAX_TEXTURE_PX, "maxCpuBytes": MAX_CPU_BYTES,
            "category": job["category"],
            "fits": bool(triangles <= MAX_TRIANGLES and cpu_est <= MAX_CPU_BYTES and all(max(w, h) <= MAX_TEXTURE_PX for w, h in tex_dims)),
        },
        "glbBytesVerified": glb_bytes,
        "animationCompression": anim_stats if anim_stats else None,
    }
    if job.get("rigVariant"):
        record["rigVariant"] = job["rigVariant"]
    if not record["morphTargets"]:
        record["morphTargets"] = None
    if not record["animations"]:
        record["animations"] = None
    if not record["animationCompression"]:
        record["animationCompression"] = None
    print("AVLU_BUILT %-24s tris=%5d verts=%6d joints=%3d anims=%2d tex=%d bytes=%8d scale=%.4f time=%.1fs" % (
        job["id"], triangles, vertices, v_joints, len(v_anims), len(manifest_textures), glb_bytes, scale_s, time.time() - t0))
    return record


# --------------------------------------------------------------------------------------
# main
# --------------------------------------------------------------------------------------
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--extract", required=True, help="extracted pack root (g5prep/extract)")
    ap.add_argument("--work", required=True, help="g5prep work dir (blender outputs, textures, stats)")
    ap.add_argument("--out", required=True, help="prepared_g5_g7 output root")
    ap.add_argument("--licenses", required=True, help="directory with the six CC0 license texts")
    ap.add_argument("--resize-script", required=True, help="tools/g5g7/resize_textures.ps1")
    args = ap.parse_args()

    work = os.path.abspath(args.work)
    out_root = os.path.abspath(args.out)
    E = os.path.abspath(args.extract)
    os.makedirs(work, exist_ok=True)
    if os.path.isdir(out_root) and os.listdir(out_root):
        # rebuild from a clean prepared tree (never touches anything outside out_root)
        for name in os.listdir(out_root):
            p = os.path.join(out_root, name)
            if os.path.isdir(p):
                shutil.rmtree(p)
            else:
                os.remove(p)
    os.makedirs(out_root, exist_ok=True)

    jobs = build_jobs(E, work)
    ids = [j["id"] for j in jobs]
    if len(set(ids)) != len(ids):
        raise SystemExit("duplicate job ids")
    print("AVLU_JOBS", len(jobs))
    for j in jobs:
        if not os.path.exists(j["docPath"]):
            raise SystemExit("missing input for %s: %s" % (j["id"], j["docPath"]))
        if j.get("donorPath") and not os.path.exists(j["donorPath"]):
            raise SystemExit("missing donor for %s: %s" % (j["id"], j["donorPath"]))

    tex_dir = os.path.join(work, "textures")
    os.makedirs(tex_dir, exist_ok=True)
    needed = collect_textures(jobs, tex_dir)
    n_tex = run_resize_script(needed, args.resize_script, work)
    unique_tex = {v["name"]: v for v in needed.values()}
    print("AVLU_TEXTURES", n_tex, "unique baseColor maps:", ", ".join(sorted(k + "." + v["format"] for k, v in unique_tex.items())))
    tex_map = {info["out"]: info for info in needed.values()}
    global_tex_map = {}
    for src, info in needed.items():
        global_tex_map[src] = info

    ctx = {"tex_map": global_tex_map, "out_root": out_root}
    records = []
    for j in jobs:
        records.append(build_model(j, ctx))

    # licenses
    lic_out = os.path.join(out_root, "licenses")
    os.makedirs(lic_out, exist_ok=True)
    for fn in sorted(os.listdir(args.licenses)):
        if fn.lower().endswith(".txt"):
            shutil.copyfile(os.path.join(args.licenses, fn), os.path.join(lic_out, fn))

    stats_path = os.path.join(work, "prepared_stats.json")
    with open(stats_path, "w", encoding="utf-8") as f:
        json.dump(records, f, ensure_ascii=False, indent=1)
    total_bytes = sum(r["glbBytes"] for r in records)
    print("AVLU_DONE models=%d bytes=%d stats=%s" % (len(records), total_bytes, stats_path))
    return 0


if __name__ == "__main__":
    sys.exit(main())
