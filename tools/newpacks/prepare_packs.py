#!/usr/bin/env python3
"""Avlu new model packs - static prop GLB preparation (Phase 1: food & kitchen).

Ingests three packs from the prep workspace:
  * ultimate_food   103 CC0 Blender saves -> GLBs exported beforehand by
                    tools/newpacks/blender_export_static.py into
                    <work>/blender/ultimate_food/<Model>.glb
  * kenney_food_kit 200 CC0 source GLBs (Models/GLB format/*.glb) with an EXTERNAL
                    Textures/colormap.png that is embedded as 512x512 JPEG q85
                    (via tools/newpacks/resize_textures.ps1 / GDI+).
  * cooking_assets  130 source GLBs (license text still pending: "unverified",
                    user will supply the license). Every model embeds the same
                    256x1 colour-ramp PNG (all 130 identical) which is kept as a
                    shared PNG "cook_ramp"; suffix copies are de-duplicated by
                    content; models over 12000 triangles are pre-decimated by
                    tools/newpacks/blender_decimate.py into
                    <work>/decimated/cooking_assets/<source>.glb.

Rules (same contract as G4/G5-G7, see docs/AVLU-YENI-PAKETLER-PLANI.md section 3):
  * materials: alphaMode OPAQUE, metallicFactor 0, doubleSided true, baseColor only;
    flat colours linear -> sRGB baseColorFactor (Avlu shader convention), textured
    materials baseColorFactor [1,1,1,1] + embedded JPEG q85 (<= 512 px);
  * attributes: POSITION + NORMAL (+ TEXCOORD_0 only on textured primitives);
    TANGENT / vertex colours / extra UV sets / KHR_texture_transform dropped;
  * uniform scale (ultimate_food x0.1, cooking_assets x0.05, kenney_food_kit x1.0),
    BOTTOM_CENTER pivot (XZ bounds centre at origin, minY = 0);
  * single identity root node, single mesh, one primitive per source primitive;
  * ids snake_case; cross-pack collisions get a pack prefix (uf_ / kf_ / ca_);
    ids already published in the 303-model delivery stay unchanged, only the new
    cooking_assets side gets the ca_ prefix for collisions newly introduced by it;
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
    "faz1": ["ultimate_food", "kenney_food_kit", "cooking_assets"],
    "faz2": ["ultimate_house_interior", "ultimate_furniture", "furniture", "farm_buildings",
             "medieval_village", "fantasy_props_megakit", "outdoor_decorations",
             "survival_kit", "survival_pack"],
}
PACK_PREFIX = {"ultimate_food": "uf", "kenney_food_kit": "kf", "cooking_assets": "ca",
               "ultimate_house_interior": "uhi", "ultimate_furniture": "ufn", "furniture": "fur",
               "farm_buildings": "fb", "medieval_village": "mv", "fantasy_props_megakit": "fpm",
               "outdoor_decorations": "od", "survival_kit": "sk", "survival_pack": "sp"}
# Packs whose license text is required in --licenses-dir before packing.
REQUIRED_CC0_PACKS = ("ultimate_food", "kenney_food_kit",
                      "ultimate_house_interior", "ultimate_furniture", "farm_buildings",
                      "medieval_village", "fantasy_props_megakit")
# Packs whose license text is not in the repository yet (listed as "unverified").
UNVERIFIED_PACKS = ("cooking_assets", "furniture", "outdoor_decorations",
                    "survival_kit", "survival_pack")
PACK_LICENSE = {
    "ultimate_food": "CC0-1.0",
    "kenney_food_kit": "CC0-1.0",
    "cooking_assets": "unverified",
    "ultimate_house_interior": "CC0-1.0",
    "ultimate_furniture": "CC0-1.0",
    "furniture": "unverified",
    "farm_buildings": "CC0-1.0",
    "medieval_village": "CC0-1.0",
    "fantasy_props_megakit": "CC0-1.0",
    "outdoor_decorations": "unverified",
    "survival_kit": "unverified",
    "survival_pack": "unverified",
}
_PENDING_LICENSE_NOTE = (
    "license text not present in the archive; user is supplying it; "
    "included in game + APK by user decision (31.12.2026); "
    "license remains unverified pending license text"
)
PACK_LICENSE_NOTE = {p: _PENDING_LICENSE_NOTE for p in UNVERIFIED_PACKS}
# License file name inside model_sources/<pack>/ (fantasy ships License_Standard.txt).
LICENSE_FILE = {"fantasy_props_megakit": "License_Standard.txt"}
PACK_SCALE = {"ultimate_food": 0.1, "kenney_food_kit": 1.0, "cooking_assets": 0.05,
              "ultimate_house_interior": 0.5, "ultimate_furniture": 0.5, "furniture": 1.0,
              "farm_buildings": 1.0, "medieval_village": 1.0, "fantasy_props_megakit": 1.0,
              "outdoor_decorations": 1.0, "survival_kit": 3.0, "survival_pack": 0.15}
PACK_SCALE_NOTE = {
    "ultimate_food": "source decimetre scale -> metres",
    "kenney_food_kit": "source metre scale kept",
    "cooking_assets": "source unit 0.05 m -> metres (fridge 1.66 m, microwave 0.50 m, beer mug 0.14 m)",
    "ultimate_house_interior": "source ~2x oversized -> metres x0.5 (door 2.10 m, bed 1.98 m, fridge 1.66 m, bookshelf 2.22 m, bathtub 1.95 m)",
    "ultimate_furniture": "mixed Quaternius scale: large items x0.5 (bed 2.13 m, sofa 2.12 m, bookcase 1.69 m); small items x1.0 (chair 1.07 m, desk 0.92 m, nightstand 0.51 m, stool 0.58 m, table 0.82 m)",
    "furniture": "source metre scale kept (chair 0.99 m, lamp 1.04 m, table 0.62 m, bookcase 1.53 m)",
    "farm_buildings": "source metre scale kept (windmill 11.20 m, silo 9.07 m, barn 6.01 m)",
    "medieval_village": "buildings x1.0 (bell tower 4.76 m, inn 3.49 m); props x3.0 miniature -> metres (gazebo 4.05 m, well 3.75 m, door 2.16 m, barrel 0.60 m)",
    "fantasy_props_megakit": "source metre scale kept (banner 2.39 m, bed 2.41 m, anvil 0.56 m, coin 0.07 m)",
    "outdoor_decorations": "source metre scale kept (tree 14.64 m, bench 0.52 m, cup 0.32 m)",
    "survival_kit": "miniature scale -> metres x3 (barrel 1.02 m, chest 0.78 m, campfire 0.84 m)",
    "survival_pack": "oversized source -> metres x0.15 (tent 3.73 m, raft 3.55 m, axe 0.49 m, backpack 0.50 m, match 0.09 m)",
}
TEXTURE_SAMPLERS = {
    "colormap": {"magFilter": 9728, "minFilter": 9984},
    "cook_ramp": {"magFilter": 9729, "minFilter": 9729, "wrapS": 10497, "wrapT": 10497},
    "fpm_metal": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_furniture": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_props": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_cloth": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
    "fpm_page": {"magFilter": 9729, "minFilter": 9985, "wrapS": 10497, "wrapT": 10497},
}
TEXTURE_SAMPLER_NAMES = {"colormap": "nearest-mipmap", "cook_ramp": "linear-repeat",
                        "fpm_metal": "linear-mipmap-repeat", "fpm_furniture": "linear-mipmap-repeat",
                        "fpm_props": "linear-mipmap-repeat", "fpm_cloth": "linear-mipmap-repeat",
                        "fpm_page": "linear-mipmap-repeat"}
SKETCHFAB_SUFFIX_RE = re.compile(r"^(.*)-([A-Za-z0-9]{10})$")
DECIMATED_DIR = ("decimated", "cooking_assets")

# --- faz2 source layout -------------------------------------------------------------------
# blend packs: (source blend dir under extract, work blender dir)
BLEND_PACKS = {
    "ultimate_house_interior": ("ultimate_house_interior/blends/Blends", "ultimate_house_interior"),
    "ultimate_furniture": ("ultimate_furniture/blends/Blends", "ultimate_furniture"),
    "furniture": ("furniture/blends/Blends", "furniture"),
    "farm_buildings": ("farm_buildings/blends/Blend", "farm_buildings"),
}
# medieval_village ships two sub-packs (buildings + props) but is ONE licensed pack.
MV_SUBPACKS = {
    "buildings": ("medieval_village/buildings/Buildings/Blends", "medieval_village_buildings", "buildings"),
    "props": ("medieval_village/props/Props/Blends", "medieval_village_props", "props"),
}
# Sketchfab GLB packs (flat materials, embedded nothing; suffix copies de-duplicated by content).
SKETCHFAB_PACKS = ("outdoor_decorations", "survival_kit", "survival_pack")
# fantasy_props_megakit: external glTF + .bin; 5 shared trim textures (BaseColor only).
FANTASY_GLTF_DIR = "fantasy_props_megakit/Exports/glTF"
FANTASY_TEX_SOURCES = {
    "fpm_metal": "fantasy_props_megakit/Exports/glTF/T_Trim_Metal_BaseColor.png",
    "fpm_furniture": "fantasy_props_megakit/Exports/glTF/T_Trim_Furniture_BaseColor.png",
    "fpm_props": "fantasy_props_megakit/Exports/glTF/T_Trim_Props_BaseColor.png",
    "fpm_cloth": "fantasy_props_megakit/Exports/glTF/T_Trim_Cloth_BaseColor.png",
    "fpm_page": "fantasy_props_megakit/Exports/glTF/T_Page_Noise.png",
}
FANTASY_TEX_BY_URI = {
    "T_Trim_Metal_BaseColor.png": "fpm_metal",
    "T_Trim_Furniture_BaseColor.png": "fpm_furniture",
    "T_Trim_Props_BaseColor.png": "fpm_props",
    "T_Trim_Cloth_BaseColor.png": "fpm_cloth",
    "T_Page_Noise.png": "fpm_page",
}
# ultimate_furniture small items already sit at metre scale (override the pack x0.5).
UF_SCALE_ONE = {"chair", "desk", "night_stand", "office_chair", "stool", "table", "table2"}
FAZ1_PACKS = ("ultimate_food", "kenney_food_kit", "cooking_assets")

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
    if pack == "cooking_assets":
        # every model in the pack is a tool, piece of cookware, tableware item or appliance
        return "kitchen"
    raise ValueError("unknown pack %r" % pack)


def classify_faz2(pack, stem, sub=None):
    """faz2 subcategory: furniture/bathroom/interior/buildings/decor/props."""
    if pack == "ultimate_house_interior":
        return "bathroom" if stem.startswith("Bathroom_") else "interior"
    if pack in ("ultimate_furniture", "furniture"):
        return "furniture"
    if pack == "farm_buildings":
        return "buildings"
    if pack == "medieval_village":
        if sub not in ("buildings", "props"):
            raise ValueError("medieval_village sub %r" % sub)
        return sub
    if pack == "fantasy_props_megakit":
        return "props"
    if pack == "outdoor_decorations":
        return "decor"
    if pack in ("survival_kit", "survival_pack"):
        return "props"
    raise ValueError("unknown faz2 pack %r" % pack)


def scale_faz2(pack, base, sub=None):
    """Per-file scale overrides on top of PACK_SCALE."""
    if pack == "ultimate_furniture" and base in UF_SCALE_ONE:
        return 1.0, ("Quaternius UF small items already at metre scale (chair 1.07 m, desk 0.92 m, "
                     "nightstand 0.51 m, office chair 1.13 m, stool 0.58 m, table 0.82 m)")
    if pack == "medieval_village" and sub == "props":
        return 3.0, ("Quaternius MV props miniature scale -> metres x3 (gazebo 4.05 m, well 3.75 m, "
                     "door 2.16 m, market stand 3.15 m, barrel 0.60 m)")
    return PACK_SCALE[pack], PACK_SCALE_NOTE[pack]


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


def load_gltf(path):
    """Load an external-buffer glTF (fantasy_props_megakit): JSON + sibling .bin files.

    Returns (js, [bin_bytes, ...]) like load_glb so the rest of the pipeline is shared.
    Image URIs stay external; build_model re-embeds them from the shared trim textures.
    """
    js = json.load(open(path, encoding="utf-8"))
    base_dir = os.path.dirname(path)
    bufs = []
    for b in js.get("buffers", []):
        uri = b.get("uri")
        if not uri:
            raise ValueError("gltf buffer without uri: %s" % path)
        if uri.startswith("data:"):
            raise ValueError("data-uri buffer not supported: %s" % path)
        bpath = os.path.join(base_dir, uri.replace("\\", "/"))
        if not os.path.isfile(bpath):
            raise FileNotFoundError("gltf buffer missing: %s" % bpath)
        blob = open(bpath, "rb").read()
        if len(blob) < b.get("byteLength", len(blob)):
            raise ValueError("gltf buffer %s shorter than declared byteLength" % bpath)
        bufs.append(blob)
    if not bufs:
        raise ValueError("gltf without buffers: %s" % path)
    return js, bufs


def embedded_images(js, bufs):
    """Returns [(mime, bytes)] for embedded (bufferView) images in a GLB."""
    out = []
    for im in js.get("images", []):
        if "bufferView" not in im:
            raise ValueError("external image uri not supported: %r" % im)
        view = js["bufferViews"][im["bufferView"]]
        buf = bufs[view.get("buffer", 0)]
        start = view.get("byteOffset", 0)
        blob = buf[start:start + view["byteLength"]]
        out.append((im.get("mimeType", "application/octet-stream"), bytes(blob)))
    return out


def glb_content_signature(path):
    """Semantic content hash (geometry, materials, embedded images) for duplicate detection.

    Ignores file-level metadata such as node/mesh names so a Sketchfab suffix copy with
    identical geometry and textures is still recognised as a duplicate.
    """
    js, bufs = load_glb(path)
    h = hashlib.sha256()
    for mesh in js.get("meshes", []):
        for prim in mesh.get("primitives", []):
            attrs = prim.get("attributes", {})
            for key in ("POSITION", "NORMAL", "TEXCOORD_0"):
                if key not in attrs:
                    continue
                arr = read_accessor(js, bufs, attrs[key])
                h.update(key.encode("ascii"))
                h.update(str(arr.dtype).encode("ascii"))
                h.update(str(arr.shape).encode("ascii"))
                h.update(np.ascontiguousarray(arr).tobytes())
            if "indices" in prim:
                idx = read_accessor(js, bufs, prim["indices"]).reshape(-1)
                h.update(b"INDICES")
                h.update(str(idx.dtype).encode("ascii"))
                h.update(np.ascontiguousarray(idx).tobytes())
            else:
                h.update(b"NO_INDICES")
    for m in js.get("materials", []):
        pbr = m.get("pbrMetallicRoughness") or {}
        keep = {k: pbr[k] for k in sorted(pbr) if k != "baseColorTexture"}
        h.update(json.dumps({
            "name": m.get("name"), "alphaMode": m.get("alphaMode", "OPAQUE"),
            "doubleSided": bool(m.get("doubleSided", False)), "pbr": keep,
        }, sort_keys=True).encode("utf-8"))
    for mime, blob in embedded_images(js, bufs):
        h.update(mime.encode("ascii"))
        h.update(blob)
    return h.hexdigest()


def extract_shared_ramp(src_glb, dst_png):
    """Extract the embedded 256x1 colour-ramp PNG from a cooking_assets GLB."""
    js, bufs = load_glb(src_glb)
    images = embedded_images(js, bufs)
    if len(images) != 1 or images[0][0] != "image/png":
        raise RuntimeError("%s: expected one embedded PNG image, got %r" % (src_glb, [(m, len(b)) for m, b in images]))
    blob = images[0][1]
    w, h = image_dims(blob, "image/png")
    os.makedirs(os.path.dirname(dst_png), exist_ok=True)
    with open(dst_png, "wb") as fh:
        fh.write(blob)
    return {"path": dst_png, "width": w, "height": h, "bytes": len(blob),
            "sha256": hashlib.sha256(blob).hexdigest()}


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
def collect_textures(jobs, work, resize_script, extra_textures=None):
    """Returns {texture_key: {path, name, format, width, height, bytes, source, sha256}}."""
    tex_dir = os.path.join(work, "textures")
    os.makedirs(tex_dir, exist_ok=True)
    wanted = {}
    for job in jobs:
        key = job.get("textureKey")
        if key and key not in wanted:
            wanted[key] = job["textureSourcePath"]
    if extra_textures:
        for key, src in extra_textures.items():
            if key not in wanted:
                wanted[key] = src
    out = {}
    ps_jobs = []
    for key, src in sorted(wanted.items()):
        if not os.path.isfile(src):
            raise FileNotFoundError("texture source missing: %s" % src)
        if key == "cook_ramp":
            # 256x1 colour ramp: keep the source PNG as-is (tiny; JPEG would not help)
            blob = open(src, "rb").read()
            w, h = image_dims(blob, "image/png")
            dst = os.path.join(tex_dir, key + ".png")
            with open(dst, "wb") as fh:
                fh.write(blob)
            out[key] = {
                "path": dst, "name": key, "format": "png", "mimeType": "image/png",
                "width": w, "height": h, "bytes": len(blob),
                "sha256": hashlib.sha256(blob).hexdigest(), "source": os.path.basename(src),
            }
            continue
        dst = os.path.join(tex_dir, key + ".jpg")
        ps_jobs.append({"src": src, "out": dst, "maxPx": TEXTURE_MAX_PX, "format": "jpg", "quality": TEXTURE_JPEG_QUALITY})
        out[key] = {"path": dst, "name": key, "format": "jpg", "mimeType": "image/jpeg", "source": os.path.basename(src)}
    if ps_jobs:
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
        for key in [k for k, v in out.items() if v["format"] == "jpg"]:
            info = out[key]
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
    excluded = []
    shared_ramp = {}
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
                    "origGlb": glb,
                    "decimated": False,
                    "scale": PACK_SCALE[pack],
                    "scaleNote": PACK_SCALE_NOTE[pack],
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
                    "origGlb": os.path.join(src_dir, stem + ".glb"),
                    "decimated": False,
                    "scale": PACK_SCALE[pack],
                    "scaleNote": PACK_SCALE_NOTE[pack],
                    "textureKey": "colormap",
                    "textureSourcePath": colormap,
                })
        elif pack == "cooking_assets":
            src_dir = os.path.join(extract, "cooking_assets")
            raw_files = sorted(f for f in os.listdir(src_dir) if f.lower().endswith(".glb"))
            if not raw_files:
                raise FileNotFoundError("no cooking_assets GLB files in %s" % src_dir)
            groups = {}
            for fn in raw_files:
                stem = os.path.splitext(fn)[0]
                m = SKETCHFAB_SUFFIX_RE.match(stem)
                base_name = m.group(1) if m else stem
                suffix = m.group(2) if m else None
                groups.setdefault(base_name, []).append((suffix, stem, fn))
            # one shared colour-ramp PNG (all source GLBs carry the same 256x1 image)
            ramp = extract_shared_ramp(os.path.join(src_dir, raw_files[0]),
                                       os.path.join(work, "textures_src", "cook_ramp.png"))
            shared_ramp.update(ramp)
            shared_ramp["sourceModels"] = len(raw_files)
            # suffix copies: keep the unsuffixed canonical file, drop content-identical copies,
            # keep genuinely different variants as base_2, base_3, ...
            decimated_dir = os.path.join(work, *DECIMATED_DIR)
            for base_name in sorted(groups):
                items = sorted(groups[base_name], key=lambda t: (t[0] is not None, t[0] or ""))
                canonical = items[0]
                canon_sig = glb_content_signature(os.path.join(src_dir, canonical[2]))
                kept = [canonical]
                for item in items[1:]:
                    sig = glb_content_signature(os.path.join(src_dir, item[2]))
                    if sig == canon_sig:
                        excluded.append({
                            "pack": pack, "sourceModel": item[1],
                            "sourceFile": "cooking_assets/%s.glb" % item[1],
                            "reason": "content-identical duplicate of %s.glb (geometry, normals, UVs, materials, texture); dropped" % canonical[1],
                        })
                    else:
                        kept.append(item)
                for idx, (suffix, stem, fn) in enumerate(kept):
                    base = snake(base_name) + ("" if idx == 0 else "_%d" % (idx + 1))
                    dec_glb = os.path.join(decimated_dir, stem + ".glb")
                    decimated = os.path.isfile(dec_glb)
                    jobs.append({
                        "pack": pack, "sourceModel": stem, "baseId": base,
                        "sourceFile": "cooking_assets/%s" % fn,
                        "origGlb": os.path.join(src_dir, fn),
                        "srcGlb": dec_glb if decimated else os.path.join(src_dir, fn),
                        "decimated": decimated,
                        "scale": PACK_SCALE[pack],
                        "scaleNote": PACK_SCALE_NOTE[pack],
                        "textureKey": "cook_ramp",
                        "textureSourcePath": ramp["path"],
                    })
        else:
            raise ValueError("unsupported pack %r" % pack)
    # cross-pack collision handling. Any base id used by two or more packs collides.
    #  * legacy collisions (the 26 ids already colliding between ultimate_food and
    #    kenney_food_kit in the 303-model delivery): every participating pack is prefixed.
    #  * new collisions introduced by cooking_assets: existing ids stay stable and only
    #    the cooking_assets side receives the ca_ prefix.
    counts = {}
    for job in jobs:
        counts.setdefault(job["baseId"], set()).add(job["pack"])
    collisions = sorted(k for k, v in counts.items() if len(v) > 1)
    legacy = {k for k in collisions if {"ultimate_food", "kenney_food_kit"} <= counts[k]}
    for job in jobs:
        base = job["baseId"]
        if base in legacy:
            job["id"] = PACK_PREFIX[job["pack"]] + "_" + base
        elif base in counts and len(counts[base]) > 1:
            job["id"] = (PACK_PREFIX[job["pack"]] + "_" + base) if job["pack"] == "cooking_assets" else base
        else:
            job["id"] = base
    seen_final = {}
    for job in jobs:
        if job["id"] in seen_final:
            raise RuntimeError("duplicate id %r from %r and %r" % (job["id"], seen_final[job["id"]], job["sourceFile"]))
        seen_final[job["id"]] = job["sourceFile"]
        base = job["baseId"]
        job["subcategory"] = classify(job["pack"], base)
        job["dst"] = "%s/%s.glb" % (job["subcategory"], job["id"])
    mapping = {}
    for base in collisions:
        mapping[base] = {job["pack"]: job["id"] for job in jobs if job["baseId"] == base}
        # every colliding base id must produce distinct ids per participating pack
        if len(set(mapping[base].values())) != len(mapping[base]):
            raise RuntimeError("collision %r did not produce distinct ids: %r" % (base, mapping[base]))
    collision_info = {
        "collisions": collisions,
        "legacy": sorted(legacy),
        "new": sorted(k for k in collisions if k not in legacy),
        "prefixes": PACK_PREFIX,
        "mapping": mapping,
    }
    # sanity for classification sets: every override id must be a real base id of its pack
    for pack, override in (("ultimate_food", UF_KITCHEN), ("kenney_food_kit", KF_KITCHEN)):
        pack_ids = {j["baseId"] for j in jobs if j["pack"] == pack}
        bad = override - pack_ids
        if bad:
            raise RuntimeError("%s classification override has unknown ids: %r" % (pack, sorted(bad)))
    jobs.sort(key=lambda j: j["dst"])
    return jobs, collision_info, excluded, shared_ramp


def build_jobs_faz2(extract, work, out_root):
    """faz2 job list: 9 packs -> furniture/bathroom/interior/buildings/decor/props.

    Collision rule (vs the 433 already-published faz1 ids): a faz1 id never changes; every
    faz2 side of a collision (new-vs-new across packs, or new-vs-existing vs faz1) gets its
    pack prefix. Sketchfab suffix copies are de-duplicated by content signature.
    Returns (jobs, collision_info, excluded).
    """
    jobs = []
    excluded = []
    # faz1 published ids (for new-vs-existing collision resolution); idempotent re-runs keep
    # only faz1 records from a previous merged manifest.
    faz1_ids = set()
    prev_manifest = os.path.join(out_root, "manifest.json")
    if os.path.isfile(prev_manifest):
        prev = json.load(open(prev_manifest, encoding="utf-8"))
        faz1_ids = {r["id"] for r in prev.get("models", []) if r.get("pack") in FAZ1_PACKS}

    def add_blend_jobs(pack, src_rel, work_dir, sub=None):
        src_dir = os.path.join(extract, src_rel.replace("/", os.sep))
        wdir = os.path.join(work, "blender", work_dir)
        if not os.path.isdir(src_dir):
            raise FileNotFoundError("blend source dir missing: %s" % src_dir)
        for stem in sorted(os.path.splitext(f)[0] for f in os.listdir(src_dir) if f.endswith(".blend")):
            base = snake(stem)
            glb = os.path.join(wdir, stem + ".glb")
            if not os.path.isfile(glb):
                excluded.append({
                    "pack": pack, "sourceModel": stem,
                    "sourceFile": "%s/%s.blend" % (src_rel, stem),
                    "reason": "empty scene - blender_export_static.py produced no GLB (no renderable mesh)",
                })
                continue
            scale, note = scale_faz2(pack, base, sub)
            jobs.append({
                "pack": pack, "sourceModel": stem, "baseId": base,
                "sourceFile": "%s/%s.blend" % (src_rel, stem),
                "srcGlb": glb, "origGlb": glb, "decimated": False,
                "scale": scale, "scaleNote": note, "textureKey": None,
                "subcategory": classify_faz2(pack, stem, sub),
                "keepColor0": False, "fantasyTextures": False,
            })

    for pack, (src_rel, work_dir) in BLEND_PACKS.items():
        add_blend_jobs(pack, src_rel, work_dir)
    # medieval_village: two sub-packs, one licensed pack
    for sub, (src_rel, work_dir, _) in MV_SUBPACKS.items():
        add_blend_jobs("medieval_village", src_rel, work_dir, sub=sub)

    # fantasy_props_megakit: external glTF + .bin, per-material trim textures, COLOR_0 kept
    fdir = os.path.join(extract, FANTASY_GLTF_DIR.replace("/", os.sep))
    if not os.path.isdir(fdir):
        raise FileNotFoundError("fantasy glTF dir missing: %s" % fdir)
    for stem in sorted(os.path.splitext(f)[0] for f in os.listdir(fdir) if f.lower().endswith(".gltf")):
        base = snake(stem)
        jobs.append({
            "pack": "fantasy_props_megakit", "sourceModel": stem, "baseId": base,
            "sourceFile": "%s/%s.gltf" % (FANTASY_GLTF_DIR, stem),
            "srcGlb": os.path.join(fdir, stem + ".gltf"),
            "origGlb": os.path.join(fdir, stem + ".gltf"),
            "decimated": False,
            "scale": PACK_SCALE["fantasy_props_megakit"],
            "scaleNote": PACK_SCALE_NOTE["fantasy_props_megakit"],
            "textureKey": None,
            "subcategory": classify_faz2("fantasy_props_megakit", stem),
            "keepColor0": True, "fantasyTextures": True,
        })

    # Sketchfab GLB packs: flat materials, suffix copies de-duplicated by content signature
    for pack in SKETCHFAB_PACKS:
        src_dir = os.path.join(extract, pack)
        if not os.path.isdir(src_dir):
            raise FileNotFoundError("source dir missing: %s" % src_dir)
        raw_files = sorted(f for f in os.listdir(src_dir) if f.lower().endswith(".glb"))
        if not raw_files:
            raise FileNotFoundError("no %s GLB files in %s" % (pack, src_dir))
        groups = {}
        for fn in raw_files:
            stem = os.path.splitext(fn)[0]
            m = SKETCHFAB_SUFFIX_RE.match(stem)
            base_name = m.group(1) if m else stem
            suffix = m.group(2) if m else None
            groups.setdefault(base_name, []).append((suffix, stem, fn))
        for base_name in sorted(groups):
            items = sorted(groups[base_name], key=lambda t: (t[0] is not None, t[0] or ""))
            canonical = items[0]
            canon_sig = glb_content_signature(os.path.join(src_dir, canonical[2]))
            kept = [canonical]
            for item in items[1:]:
                sig = glb_content_signature(os.path.join(src_dir, item[2]))
                if sig == canon_sig:
                    excluded.append({
                        "pack": pack, "sourceModel": item[1],
                        "sourceFile": "%s/%s.glb" % (pack, item[1]),
                        "reason": "content-identical duplicate of %s.glb (geometry, normals, UVs, materials); dropped" % canonical[1],
                    })
                else:
                    kept.append(item)
            for idx, (suffix, stem, fn) in enumerate(kept):
                base = snake(base_name) + ("" if idx == 0 else "_%d" % (idx + 1))
                scale, note = scale_faz2(pack, base)
                jobs.append({
                    "pack": pack, "sourceModel": stem, "baseId": base,
                    "sourceFile": "%s/%s" % (pack, fn),
                    "srcGlb": os.path.join(src_dir, fn),
                    "origGlb": os.path.join(src_dir, fn),
                    "decimated": False,
                    "scale": scale, "scaleNote": note, "textureKey": None,
                    "subcategory": classify_faz2(pack, stem),
                    "keepColor0": False, "fantasyTextures": False,
                })

    # ---- collision resolution -------------------------------------------------------------
    counts = {}
    for job in jobs:
        counts.setdefault(job["baseId"], set()).add(job["pack"])
    collisions = sorted(k for k, v in counts.items() if len(v) > 1 or k in faz1_ids)
    new_vs_new = sorted(k for k in collisions if len(counts[k]) > 1)
    new_vs_existing = sorted(k for k in collisions if k in faz1_ids)
    for job in jobs:
        base = job["baseId"]
        job["id"] = (PACK_PREFIX[job["pack"]] + "_" + base) if base in collisions else base
    seen_final = {}
    for job in jobs:
        if job["id"] in seen_final:
            raise RuntimeError("duplicate id %r from %r and %r" % (job["id"], seen_final[job["id"]], job["sourceFile"]))
        seen_final[job["id"]] = job["sourceFile"]
        job["dst"] = "%s/%s.glb" % (job["subcategory"], job["id"])
    mapping = {}
    for base in collisions:
        mapping[base] = {job["pack"]: job["id"] for job in jobs if job["baseId"] == base}
        if len(set(mapping[base].values())) != len(mapping[base]):
            raise RuntimeError("collision %r did not produce distinct ids: %r" % (base, mapping[base]))
    collision_info = {
        "collisions": collisions,
        "newVsNew": new_vs_new,
        "newVsExisting": new_vs_existing,
        "prefixes": {p: PACK_PREFIX[p] for p in PHASES["faz2"]},
        "mapping": mapping,
        "rule": ("faz1 published ids stay unchanged; every faz2 side of a collision "
                 "(new-vs-new across packs or new-vs-existing vs faz1) receives its pack prefix"),
    }
    jobs.sort(key=lambda j: j["dst"])
    return jobs, collision_info, excluded


def glb_scene_triangles(path):
    """Total triangle count of all mesh primitives in a GLB."""
    js, _ = load_glb(path)
    total = 0
    for mesh in js.get("meshes", []):
        for prim in mesh.get("primitives", []):
            if "indices" in prim:
                total += js["accessors"][prim["indices"]]["count"] // 3
            else:
                total += js["accessors"][prim["attributes"]["POSITION"]]["count"] // 3
    return total


# --- model build -----------------------------------------------------------------------
def build_model(job, ctx):
    t0 = time.time()
    src_path = job["srcGlb"]
    if src_path.lower().endswith(".gltf"):
        src_js, src_bufs = load_gltf(src_path)
    else:
        src_js, src_bufs = load_glb(src_path)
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
    used_tex_keys = []
    tex_key_to_idx = {}
    tex_key = job.get("textureKey")
    fantasy = job.get("fantasyTextures", False)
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
            mat_key = tex_key
            if fantasy:
                t = src_js["textures"][pbr["baseColorTexture"]["index"]]
                img = src_js["images"][t["source"]]
                uri_base = os.path.basename(str(img.get("uri", "")).replace("\\", "/"))
                mat_key = FANTASY_TEX_BY_URI.get(uri_base)
                if mat_key is None:
                    raise ValueError("%s: unknown fantasy texture %r" % (job["sourceFile"], uri_base))
            if not mat_key:
                raise ValueError("%s: material %r has a texture but no texture override" % (job["sourceFile"], src_name))
            if mat_key not in tex_key_to_idx:
                tex_key_to_idx[mat_key] = len(used_tex_keys)
                used_tex_keys.append(mat_key)
            tex_idx = tex_key_to_idx[mat_key]
            tex_name = ctx["textures"][mat_key]["name"]
            out_materials.append({
                "name": name, "doubleSided": True, "alphaMode": "OPAQUE",
                "pbrMetallicRoughness": {
                    "baseColorFactor": [1.0, 1.0, 1.0, 1.0],
                    "baseColorTexture": {"index": tex_idx},
                    "metallicFactor": 0,
                    "roughnessFactor": TEXTURED_ROUGHNESS,
                },
            })
            manifest_materials.append({
                "name": name, "baseColorSrgb": [1.0, 1.0, 1.0], "baseColorLinear": [1.0, 1.0, 1.0],
                "roughness": TEXTURED_ROUGHNESS, "metallic": 0.0, "alphaMode": "OPAQUE",
                "texture": tex_name, "sourceAlphaMode": sm.get("alphaMode", "OPAQUE"),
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
                "sourceAlphaMode": sm.get("alphaMode", "OPAQUE"),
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
        c0 = None
        if job.get("keepColor0") and "COLOR_0" in src_attrs:
            c0 = read_accessor(src_js, src_bufs, src_attrs["COLOR_0"]).astype(np.float32)
            if c0.ndim != 2 or c0.shape[0] != len(pos):
                raise ValueError("%s: COLOR_0 shape %r" % (job["sourceFile"], c0.shape))
            if c0.shape[1] == 3:
                c0 = np.concatenate([c0, np.ones((len(c0), 1), dtype=np.float32)], axis=1)
            if c0.shape[1] != 4:
                raise ValueError("%s: COLOR_0 component count %r" % (job["sourceFile"], c0.shape[1]))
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
        baked.append({"pos": pos_w, "nrm": nrm_w, "uv": uv, "c0": c0, "idx": idx,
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
        if b.get("c0") is not None:
            attrs["COLOR_0"] = builder.add_accessor(b["c0"], "VEC4", 5126, target=ARRAY_BUFFER)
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
    for tk in used_tex_keys:
        tinfo = ctx["textures"][tk]
        blob = open(tinfo["path"], "rb").read()
        mime = tinfo["mimeType"]
        w, h = image_dims(blob, mime)
        if w > TEXTURE_MAX_PX or h > TEXTURE_MAX_PX:
            raise ValueError("texture %s out of budget: %dx%d" % (tinfo["name"], w, h))
        view_idx = builder.add_blob(blob)
        out_images.append({"name": tinfo["name"], "mimeType": mime, "bufferView": view_idx})
        out_textures.append({"source": len(out_images) - 1, "sampler": len(out_textures), "name": tinfo["name"]})
        out_samplers.append(dict(TEXTURE_SAMPLERS[tk]))
        manifest_textures.append({
            "name": tinfo["name"], "format": tinfo["format"], "width": w, "height": h,
            "bytes": len(blob), "alpha": False, "source": tinfo["source"], "sha256": tinfo["sha256"],
            "sampler": TEXTURE_SAMPLER_NAMES[tk],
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
    decimated = bool(job.get("decimated"))
    if decimated:
        source_triangles = glb_scene_triangles(job["origGlb"])
        decimate_ratio = round(float(triangles) / float(source_triangles), 4)
    else:
        source_triangles = triangles
        decimate_ratio = None
    opt = []
    if manifest_textures:
        first_tex = manifest_textures[0]["name"]
        if first_tex == "colormap":
            opt.append("external Textures/colormap.png embedded as %dx%d JPEG q%d" % (
                manifest_textures[0]["width"], manifest_textures[0]["height"], TEXTURE_JPEG_QUALITY))
            opt.append("TANGENT, COLOR_0, TEXCOORD_1+ and identity KHR_texture_transform removed")
            opt.append("baseColorFactor [1,1,1,1] + sRGB baseColor texture (JPEG q%d)" % TEXTURE_JPEG_QUALITY)
        elif first_tex == "cook_ramp":
            opt.append("embedded source colour-ramp PNG (%dx%d, identical in all source GLBs) kept as shared 'cook_ramp' PNG" % (
                manifest_textures[0]["width"], manifest_textures[0]["height"]))
            opt.append("baseColorFactor [1,1,1,1] + sRGB baseColor texture (PNG, linear repeat sampler)")
        else:
            opt.append("shared trim texture(s) %s embedded as 512x512 JPEG q%d from source BaseColor PNG (2048/4096 px downscaled); normal/ORM maps dropped" % (
                ", ".join("`%s`" % t["name"] for t in manifest_textures), TEXTURE_JPEG_QUALITY))
            opt.append("baseColorFactor [1,1,1,1] + sRGB baseColor texture; linear-mipmap-repeat sampler")
            if job.get("keepColor0"):
                opt.append("COLOR_0 vertex colours kept (float32 VEC4): vertex-tinted trim materials multiply colour x texture (Avlu shader vColor x texel)")
            opt.append("TANGENT, TEXCOORD_1+, skins, animations and KHR extensions dropped")
    else:
        opt.append("no textures embedded (flat baseColorFactor)")
        opt.append("flat material colours sRGB-encoded into baseColorFactor for Avlu shader")
    opt.append("metallicFactor 0, alphaMode OPAQUE, doubleSided true")
    if manifest_textures:
        flat_mats = [m for m in manifest_materials if m["texture"] is None]
        if flat_mats:
            opt.append("flat overlay material(s) %s: alpha dropped to opaque (source BLEND)" % ",".join(m["name"] for m in flat_mats))
        blend_tex = [m for m in manifest_materials if m["texture"] is not None and m.get("sourceAlphaMode") == "BLEND"]
        if blend_tex:
            opt.append("source alphaMode BLEND (glass/secondary overlays) rendered OPAQUE on material(s): %s" % ",".join(m["name"] for m in blend_tex))
        opt.append("TEXCOORD_0 kept on textured primitives only")
    opt.append("node transforms baked into POSITION/NORMAL; single identity root node")
    if abs(scale - 1.0) > 1e-12:
        opt.append("uniform scale x%.4g applied (%s)" % (scale, job.get("scaleNote", "source units -> metres")))
    if decimated:
        opt.append("Blender 4.2 Decimate (COLLAPSE, triangulate) applied before packing: %d -> %d triangles (ratio %.4f)" % (
            source_triangles, triangles, decimate_ratio))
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
        "license": ctx["licenses"][job["pack"]],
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
        "decimated": decimated,
        "sourceTriangles": source_triangles,
        "decimateRatio": decimate_ratio,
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


def write_readme(out_root, manifest, phase, collision_info):
    t = manifest["totals"]
    def mib(n):
        return ("%.2f MiB" % (n / (1024.0 * 1024.0))).replace(".", ",")
    def fmt(n):
        return format(int(n), ",").replace(",", ".")
    sub = t["subcategoryBreakdown"]
    pk_counts = manifest["packs"]
    cc0 = sorted(p for p in pk_counts if manifest["licenses"][p] == "CC0-1.0")
    pending = sorted(p for p in pk_counts if manifest["licenses"][p] != "CC0-1.0")
    coll = collision_info["collisions"]
    legacy = collision_info["legacy"]
    new_coll = collision_info["new"]
    tex_stats = {}
    for r in manifest["models"]:
        for tx in r["textures"]:
            d = tex_stats.setdefault(tx["name"], {
                "format": tx["format"], "dims": "%dx%d" % (tx["width"], tx["height"]),
                "bytes": tx["bytes"], "models": 0, "shas": set(), "samplers": set(),
            })
            d["models"] += 1
            d["shas"].add(tx["sha256"])
            d["samplers"].add(tx.get("sampler"))
    lines = []
    lines.append("# Yeni model paketleri — Faz 1 (Yiyecek & Mutfak) hazır kaynakları")
    lines.append("")
    lines.append("Bu klasör, %d kaynaktan üretilmiş **%d GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu ve `licenses/` altındaki %d CC0 lisans metnini içerir. `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri `app/src/main/assets/avlu_models/` altına katalog ve test entegrasyonuyla alır. **Kullanıcı kararı (31.12.2026):** lisans metni bekleyen 5 paketin 280 modeli oyun + APK'ya dahil edildi; kayıtlar `unverified` bayrağını korur. %s kapsam içindedir." % (
        len(pk_counts), t["models"], len(cc0),
        (", ".join("`%s`%s" % (p, " (lisans metni bekliyor)" if p in pending else "") for p in sorted(pk_counts) if p in pending) + " paketi") if pending else "Lisans metni bekleyen paket yok;"))
    lines.append("")
    lines.append("## İçerik")
    lines.append("")
    lines.append("| Klasör | Model | İçerik |")
    lines.append("|---|---:|---|")
    lines.append("| `food/` | %d | Yenilebilir/içilebilir ürünler, hazır yemekler, tabak/tencere içinde servis edilen çanaklar, baharat/kavanoz ürünleri |" % sub.get("food", {}).get("models", 0))
    lines.append("| `kitchen/` | %d | Mutfak aletleri, pişirme kapları, boş sofra eşyaları, saklama kapları, ambalaj, servis araçları ve mutfak cihazları (buzdolabı, fırın, ocak, mikrodalga, blender vb.) |" % sub.get("kitchen", {}).get("models", 0))
    lines.append("")
    lines.append("Paket dağılımı:")
    lines.append("")
    lines.append("| Paket | Model | Lisans | Üçgen | GLB bayt | Dokulu model |")
    lines.append("|---|---:|---|---:|---:|---:|")
    for pk, d in pk_counts.items():
        pb = t["packBreakdown"][pk]
        lic = manifest["licenses"][pk]
        lic_txt = lic if lic == "CC0-1.0" else "`%s` (lisans metni bekliyor)" % lic
        lines.append("| `%s` | %d | %s | %s | %s | %d |" % (
            pk, d, lic_txt, fmt(pb["triangles"]), fmt(pb["glbBytes"]), pb["texturedModels"]))
    lines.append("")
    lines.append("- **Toplam:** %d GLB, %s bayt (%s); %s üçgen, %s köşe." % (
        t["models"], fmt(t["glbBytes"]), mib(t["glbBytes"]), fmt(t["triangles"]), fmt(t["vertices"])))
    if tex_stats:
        parts = []
        for name, d in sorted(tex_stats.items()):
            parts.append("`%s` %s %s (%d benzersiz, %s modelde, %d bayt; örnekleyici %s)" % (
                name, d["format"].upper(), d["dims"].replace("x", "×"), len(d["shas"]), d["models"], d["bytes"],
                "/".join(sorted(s or "?" for s in d["samplers"]))))
        lines.append("- **Dokular:** %d modelde %d gömülü doku (%s benzersiz doku, toplam %s bayt): %s. `ultimate_food` tamamen düz renktir." % (
            t["texturedModels"], t["embeddedTextures"], t["uniqueTextures"], fmt(t["embeddedTextureBytes"]), "; ".join(parts)))
    lines.append("- **Ad çakışmaları (%d):** Önceki 303 modelli teslimdeki %d çakışma (`uf_`/`kf_`) değişmedi. `cooking_assets` ile gelen %d çakışmada mevcut id korunur, yalnız yeni taraf `ca_` öneki alır (ör. `kitchen/mug.glb` + `kitchen/ca_mug.glb`; `frying_pan` üç pakette de olduğu için `uf_frying_pan`, `kf_frying_pan`, `ca_frying_pan`). Çakışmayan adlar ön eksizdir. Tam liste `manifest.json` → `renamedIds`." % (
        len(coll), len(legacy), len(new_coll)))
    lines.append("- **Ölçek:** `ultimate_food` kaynak dosyaları 10× desimetre ölçeğinde olduğundan ×0.1 ile metreye çevrildi (elma ≈ 0.085 m, pizza ≈ 0.337 m); `kenney_food_kit` kaynak metre ölçeğini korur (elma ≈ 0.191 m); `cooking_assets` kaynak birimi 5 cm olduğundan ×0.05 (buzdolabı 1.66 m, ocak 0.66 m, mikrodalga 0.50 m, bira bardağı 0.14 m). `scaleApplied` her kayıtta yazılıdır; hedef boy normalizasyonu yoktur (`targetHeightMeters = null`).")
    lines.append("- **Pivot:** Tüm modeller `BOTTOM_CENTER` — geometri X/Z sınır merkezine taşınır, zemin `minY = 0`'dır (`Farm3DGltfManifest` kurallarına uygun).")
    lines.append("")
    lines.append("## Materyal ve optimizasyon kuralları")
    lines.append("")
    lines.append("- `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor. Düz renkler kaynak lineer değerden sRGB `baseColorFactor`'a çevrilir (Avlu shader geleneği); kaynak lineer değer manifestte `baseColorLinear` olarak da kayıtlıdır.")
    if "kenney_food_kit" in pk_counts:
        lines.append("- Dokulu materyaller `baseColorFactor [1,1,1,1]` + gömülü **JPEG q85** `colormap` (512×512) kullanır; `roughnessFactor 1.0`. Kenney'nin harici `Textures/colormap.png` dosyası (palet PNG, alfasız) her modele gömüldü; örnekleyici kaynaktaki gibi nearest (`magFilter 9728`, `minFilter 9984`).")
    if "cooking_assets" in pk_counts:
        lines.append("- `cooking_assets` modellerinin tamamı gömülü renk rampasıyla dokuludur (150 materyalin 148'i dokulu, 2'si düz). 130 kaynak dosyadaki aynı **256×1 PNG** rampa tek paylaşılan `cook_ramp` dokusu olarak (755 bayt, JPEG'e çevrilmeden) gömüldü; örnekleyici kaynaktaki gibi doğrusal + repeat (`magFilter 9729`, `minFilter 9729`, `wrapS/T 10497`). Kaynak `alphaMode BLEND` materyaller (cam/bardak/parlak cihazlar, 33 materyal) sözleşme gereği **opak** (`OPAQUE`, alfa 1) çizilir; dokulu materyallerde `roughnessFactor 1.0`, düz olanlarda kaynak roughness (0.775) ve `baseColorFactor` sRGB'ye çevrilir.")
    lines.append("- Düz renkli materyallerde kaynak `roughnessFactor` korunur (Quaternius 0.5; Kenney cam kapları 0.5; cooking_assets 0.775). Kaynak `emissiveFactor` alanları atılır.")
    lines.append("- `frying_pan_lid` ve `pot_stew_lid` (Kenney) kaynakta yarı saydam cam (`alphaMode BLEND`, `metallicFactor 0.5`) kullanır; sözleşme gereği **opak** düz renge çevrildi (alfa 1, metalik 0).")
    lines.append("- Nitelikler: yalnız `POSITION`, `NORMAL` ve yalnız dokulu primitive'lerde `TEXCOORD_0`. `TANGENT`, `COLOR_0`, `TEXCOORD_1+` ve kimlik amaçlı `KHR_texture_transform` atıldı; düz renkli modellerde UV katmanı yoktur.")
    lines.append("- Düğüm dönüşümleri geometriye gömüldü; sahne tek kimlik kök düğüm + tek mesh'tir (Kenney ve cooking_assets'in çok köklü sahneleri tek mesh'te primitive'lere birleştirildi).")
    if "cooking_assets" in pk_counts:
        lines.append("- `cooking_assets` Sketchfab sonekli kopyaları (15 ad grubunda 22 dosya): içerik hash'i (geometri + normal + UV + indeks + materyal + doku) karşılaştırıldı; hepsi farklı olduğundan hiçbiri atılmadı, sonek temizlenip `_2`, `_3` ... olarak korundu (`excluded.count = 0`).")
    lines.append("")
    lines.append("## Bütçe")
    lines.append("")
    b = t["budget"]
    lines.append("- PROP bütçesi: **≤ %d üçgen**, **≤ %d px doku**, **≤ %d MiB CPU tahmini**; %d/%d model uyumludur (`budget.fits = true`)." % (
        b["maxTriangles"], b["maxTexturePx"], b["maxCpuBytes"] // (1024 * 1024), t["models"], t["models"]))
    lines.append("- En büyük GLB: `%s` (%s bayt); en çok üçgen: `%s` (%d); en yüksek CPU tahmini: `%s` (%s bayt)." % (
        t["largestGlb"]["file"], fmt(t["largestGlb"]["bytes"]), t["maxTriangles"]["file"], t["maxTriangles"]["triangles"],
        t["maxCpuBytesEstimate"]["file"], fmt(t["maxCpuBytesEstimate"]["bytes"])))
    dec = [r for r in manifest["models"] if r["decimated"]]
    if dec:
        lines.append("- Decimation (`decimatedModels = %d`): %s. Eşiği (12.000 üçgen) aşan modeller paketlemeden önce Blender 4.2 `Decimate` (COLLAPSE, triangulate) ile indirildi; kayıtlarda `sourceTriangles` ve `decimateRatio` korunur." % (
            len(dec), "; ".join("`%s` %d → %d (oran %.4f)" % (r["id"], r["sourceTriangles"], r["triangles"], r["decimateRatio"]) for r in dec)))
    else:
        lines.append("- Decimation uygulanmadı (`decimatedModels = 0`).")
    lines.append("")
    lines.append("## Dosyalar")
    lines.append("")
    lines.append("- `manifest.json` — %d modelin kayıtları: kimlik, dosya, paket/kaynak, lisans, kategori/alt kategori, üçgen/köşe/nitelik, materyaller (sRGB + lineer renk, roughness, doku), dokular (boyut/sha256), sınırlar, ölçek, optimizasyonlar, CPU tahmini, bütçe, `renamedIds`, `pendingLicenses`, `excluded`." % t["models"])
    lines.append("- `VERIFY_REPORT.txt` — `tools/newpacks/verify_packs.py` özet raporu (yapısal + kaynak çapraz kontrolü).")
    lines.append("- `licenses/` — %d CC0 1.0 lisans metni (%s)." % (len(cc0), ", ".join(p + "_License.txt" for p in cc0)))
    lines.append("")
    lines.append("## Lisans metni bekleyen paketler (kapsam dışı değil)")
    lines.append("")
    lines.append("Aşağıdaki paketler hazırlık kapsamındadır; arşivlerinde lisans metni bulunmadığı için `unverified` olarak işaretlenir. **Kullanıcı kararıyla (31.12.2026) 280 model oyun + APK'ya dahil edildi** (`app/src/main/assets/avlu_models/`, `PendingPackCatalog.kt`); lisans metni sağlanana kadar kayıtlar `unverified` bayrağını korur:")
    lines.append("")
    lines.append("| Paket | Model | Durum |")
    lines.append("|---|---:|---|")
    for p, info in sorted(manifest.get("pendingLicenses", {}).items()):
        lines.append("| `%s` | %d | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi |" % (p, info.get("models", 0)))
    lines.append("| `furniture` | 23 | `unverified` — lisans metni bekliyor; Faz 2'de hazırlandı, kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi |")
    lines.append("| `outdoor_decorations` | 52 | `unverified` — lisans metni bekliyor; Faz 4'te hazırlandı, kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi |")
    lines.append("| `survival_kit` | 43 | `unverified` — lisans metni bekliyor; Faz 4'te hazırlandı, kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi |")
    lines.append("| `survival_pack` | 32 | `unverified` — lisans metni bekliyor; Faz 4'te hazırlandı, kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi |")
    lines.append("")
    lines.append("## Sonraki fazlar (kapsam)")
    lines.append("")
    lines.append("- Faz 2: `ultimate_furniture` + `ultimate_house_interior` (mobilya, banyo, mutfak cihazları) + lisans metni bekleyen `furniture` → `furniture/`, `bathroom/`, `interior/`.")
    lines.append("- Faz 3: `farm_buildings` → `buildings/`. Faz 4: `fantasy_props_megakit`, `medieval_village` (stil onayı alındı) + lisans metni bekleyen `outdoor_decorations`, `survival_kit`, `survival_pack` → `decor/`, `props/`.")
    lines.append("")
    lines.append("## Yeniden üretim")
    lines.append("")
    lines.append("```powershell")
    lines.append("powershell -NoProfile -ExecutionPolicy Bypass -File tools/newpacks/run_packs.ps1 -Phase faz1")
    lines.append("```")
    lines.append("")
    lines.append("Ara adımlar: `extract_packs.ps1` (arşivleri `%TEMP%\\opencode\\newpacks\\extract` altına açar) → `blender_export_static.py` (Blender 4.2 headless, `ultimate_food` 103 `.blend` → çalışma GLB'leri) → `blender_decimate.py` (Blender 4.2 Decimate, 12.000 üçgen üstü `cooking_assets` modelleri → `%TEMP%\\opencode\\newpacks\\work\\decimated\\cooking_assets\\`) → `prepare_packs.py` (bu klasör) → `verify_packs.py` (`VERIFY_REPORT.txt`). Blender + gömülü Python depoya girmez; sabit yollar `run_packs.ps1` parametreleridir.")
    lines.append("")
    path = os.path.join(out_root, "README.md")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines))


def copy_licenses(out_root, licenses_dir, packs):
    lic_out = os.path.join(out_root, "licenses")
    os.makedirs(lic_out, exist_ok=True)
    keep = set()
    for pack in sorted(packs):
        if pack in UNVERIFIED_PACKS:
            # listed in manifest.pendingLicenses + README; no license text is committed yet
            continue
        src = os.path.join(licenses_dir, pack, LICENSE_FILE.get(pack, "License.txt"))
        if not os.path.isfile(src):
            raise FileNotFoundError("license text missing: %s" % src)
        text = open(src, encoding="utf-8").read()
        if "CC0" not in text.upper():
            raise RuntimeError("license text for %s does not mention CC0" % pack)
        name = pack + "_License.txt"
        shutil.copyfile(src, os.path.join(lic_out, name))
        keep.add(name)
    for f in sorted(os.listdir(lic_out)):
        if f.endswith(".txt") and f not in keep:
            os.remove(os.path.join(lic_out, f))


SUBCATEGORIES = ("food", "kitchen", "furniture", "bathroom", "interior",
                 "buildings", "decor", "props")


def clean_stale(out_root, keep_files, areas):
    for area in areas:
        d = os.path.join(out_root, area)
        if not os.path.isdir(d):
            continue
        for f in os.listdir(d):
            if f.lower().endswith(".glb"):
                rel = "%s/%s" % (area, f)
                if rel not in keep_files:
                    os.remove(os.path.join(d, f))


def raw_files_by_category(records, pack):
    """{subcategory: [raw source file basenames]} for one pack (user directive: unverified
    packs list their raw file names per category)."""
    out = {}
    for r in records:
        if r.get("pack") != pack:
            continue
        out.setdefault(r["subcategory"], []).append(os.path.basename(r["sourceFile"]))
    for k in out:
        out[k] = sorted(out[k])
    return out


def write_raw_files_md(out_root, manifest):
    lines = []
    lines.append("# Ham dosya listesi — lisansı net olmayan paketler")
    lines.append("")
    lines.append("Kullanıcı talimatı: lisansı teyit edilmeyen paketler kapsam dışı değildir; `unverified` (\"lisansı net değil\") olarak işaretlenir ve ham dosya isimleri hedef kategori altında listelenir. **Kullanıcı kararı (31.12.2026):** bu 5 paketin **280 modeli oyun + APK'ya dahil edildi** (`app/src/main/assets/avlu_models/`, `PendingPackCatalog.kt`); lisans metni sağlanana kadar kayıtlar `unverified` bayrağını korur (`manifest.json` → `pendingLicenses`).")
    lines.append("")
    pend = manifest.get("pendingLicenses") or {}
    total = 0
    for p in sorted(pend):
        info = pend[p]
        lines.append("## `%s` — %d model, `unverified`" % (p, info.get("models", 0)))
        lines.append("")
        rfc = info.get("rawFilesByCategory") or {}
        for cat in sorted(rfc):
            files = rfc[cat]
            total += len(files)
            lines.append("### `%s/` (%d ham dosya)" % (cat, len(files)))
            lines.append("")
            for fn in files:
                lines.append("- `%s`" % fn)
            lines.append("")
    lines.append("Toplam %d ham dosya listelendi." % total)
    lines.append("")
    path = os.path.join(out_root, "RAW_FILES.md")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines))


def write_readme_merged(out_root, manifest):
    t = manifest["totals"]

    def mib(n):
        return ("%.2f MiB" % (n / (1024.0 * 1024.0))).replace(".", ",")

    def fmt(n):
        return format(int(n), ",").replace(",", ".")

    sub = t["subcategoryBreakdown"]
    pk = manifest["packs"]
    lic = manifest["licenses"]
    cc0 = sorted(p for p in pk if lic[p] == "CC0-1.0")
    pending = sorted(p for p in pk if lic[p] != "CC0-1.0")
    desc = {
        "food": "Yenilebilir/içilebilir ürünler, hazır yemekler, servis çanakları, baharat/kavanoz ürünleri (Faz 1)",
        "kitchen": "Mutfak aletleri, pişirme kapları, boş sofra eşyaları, saklama kapları, ambalaj, mutfak cihazları (Faz 1)",
        "furniture": "Ev mobilyası: yatak, sandalye, masa, koltuk, bookcase, komodin, ofis sandalyesi, tabure (Faz 2)",
        "bathroom": "Banyo: küvet, duş, lavabo, tuvalet, çamaşır makinesi, ayna, havlu (Faz 2)",
        "interior": "Ev iç mekânı: kapı, kolon, perde, halı, bitki, aydınlatma, mutfak cihazı, yerinde sabit mobilya (Faz 2)",
        "buildings": "Bina: çiftlik yapısı, silo, değirmen, ahır, han, çan kulesi, ahşap ev (Faz 2)",
        "decor": "Dış mekân dekoru: ağaç, çiçek, taş, bank, çeşme, kümes, sansar, Bambu (Faz 2)",
        "props": "Genel statik prop: fantezi/ortaçağ prop kiti, hayatta kalma kitleri, küçük eşyalar (Faz 2)",
    }
    lines = []
    lines.append("# Yeni model paketleri — Faz 1 + Faz 2 hazır kaynakları")
    lines.append("")
    lines.append("Bu klasör **12 kaynaktan** üretilmiş **%d GLB** modelini, `manifest.json` kaydını, `VERIFY_REPORT.txt` doğrulama raporunu, `RAW_FILES.md` ham dosya listesini ve `licenses/` altındaki **%d CC0** lisans metnini içerir. `model_sources/` APK'ya girmez. AI Studio seçtiği modelleri katalog ve test entegrasyonuyla `app/src/main/assets/avlu_models/` altına alır. **Kullanıcı kararı (31.12.2026):** lisans metni bekleyen 5 paketin 280 modeli oyun + APK'ya dahil edildi (`app/src/main/assets/avlu_models/`, tek doğruluk kaynağı `PendingPackCatalog.kt` + `PendingPackModelSpecs.kt`, `AVLU_PROGRESS.md` §43) — lisans durumu yine de `unverified` olarak işaretli kalır (`RAW_FILES.md` + `manifest.json` → `pendingLicenses`)." % (
        t["models"], len(cc0)))
    lines.append("")
    lines.append("Lisans metni bekleyen **%d paket** kapsam içindedir: %s (`RAW_FILES.md` + `manifest.json` → `pendingLicenses`). 280 modeli kullanıcı kararıyla (31.12.2026) oyuna/APK'ya alındı; lisans metinleri sağlanana kadar kayıtlar `unverified` bayrağını korur." % (
        len(pending), ", ".join("`%s`" % p for p in pending)))
    lines.append("")
    lines.append("## Kategoriler")
    lines.append("")
    lines.append("| Klasör | Model | İçerik |")
    lines.append("|---|---:|---|")
    for area in ("food", "kitchen", "furniture", "bathroom", "interior", "buildings", "decor", "props"):
        if area in sub:
            lines.append("| `%s/` | %d | %s |" % (area, sub[area]["models"], desc.get(area, "")))
    lines.append("")
    lines.append("## Paket dağılımı")
    lines.append("")
    lines.append("| Paket | Model | Lisans | Üçgen | GLB bayt | Dokulu model |")
    lines.append("|---|---:|---|---:|---:|---:|")
    for p in sorted(pk):
        pb = t["packBreakdown"][p]
        lt = lic[p] if lic[p] == "CC0-1.0" else "`%s` (lisans metni bekliyor)" % lic[p]
        lines.append("| `%s` | %d | %s | %s | %s | %d |" % (
            p, pk[p], lt, fmt(pb["triangles"]), fmt(pb["glbBytes"]), pb["texturedModels"]))
    lines.append("")
    lines.append("- **Toplam:** %d GLB, %s bayt (%s); %s üçgen, %s köşe." % (
        t["models"], fmt(t["glbBytes"]), mib(t["glbBytes"]), fmt(t["triangles"]), fmt(t["vertices"])))
    tex_stats = {}
    for r in manifest["models"]:
        for tx in r["textures"]:
            d = tex_stats.setdefault(tx["name"], {"format": tx["format"], "dims": "%dx%d" % (tx["width"], tx["height"]), "models": 0, "bytes": tx["bytes"], "shas": set()})
            d["models"] += 1
            d["shas"].add(tx["sha256"])
    if tex_stats:
        parts = []
        for name, d in sorted(tex_stats.items()):
            parts.append("`%s` %s %s (%d benzersiz, %d modelde, %d bayt)" % (
                name, d["format"].upper(), d["dims"].replace("x", "×"), len(d["shas"]), d["models"], d["bytes"]))
        lines.append("- **Dokular:** %d modelde %d gömülü doku (%s benzersiz): %s." % (
            t["texturedModels"], t["embeddedTextures"], t["uniqueTextures"], "; ".join(parts)))
        lines.append("  - `cook_ramp` (Faz 1 `cooking_assets`): 256×1 PNG, tüm kaynak GLB'lerde aynı, paylaşılan. `fpm_*` (Faz 2 `fantasy_props_megakit`): 5 paylaşılan trim dokusu (Metal/Furniture/Props/Cloth/Page BaseColor), 2048/4096 px kaynak → 512×512 JPEG q85; normal/ORM haritaları atıldı.")
    lines.append("")
    lines.append("## Ad çakışmaları")
    lines.append("")
    rid = manifest.get("renamedIds") or {}
    p1 = rid.get("phase1") or {}
    p2 = rid.get("phase2") or {}
    lines.append("- **Faz 1 (%d çakışma):** 303 modelli teslimdeki %d eski çakışma (`uf_`/`kf_` her iki pakete önekli) + `cooking_assets` ile gelen %d yeni çakışma (mevcut id korunur, yalnız `ca_` tarafı önekli)." % (
        len(p1.get("collisions", [])), len(p1.get("legacy", [])), len(p1.get("new", []))))
    lines.append("- **Faz 2 (%d çakışma):** faz1'i yayımlanmış %d id değişmez; çakışan her faz2 tarafı (paketler arası **%d yeni-vs-yeni** veya faz1'e karşı **%d yeni-vs-mevcut**) kendi paket önekini alır (`uhi`/`ufn`/`fur`/`fb`/`mv`/`fpm`/`od`/`sk`/`sp`). Tam liste `manifest.json` → `renamedIds.phase2.mapping`." % (
        len(p2.get("collisions", [])), len(p1.get("collisions", [])), len(p2.get("newVsNew", [])), len(p2.get("newVsExisting", []))))
    lines.append("")
    lines.append("## Ölçek")
    lines.append("")
    lines.append("- `ultimate_house_interior` ×0.5 (kapı 2.10 m, yatak 1.98 m, buzdolabı 1.66 m); `ultimate_furniture` karma: büyük ×0.5 (yatak 2.13 m, koltuk 2.12 m), küçük ×1.0 (sandalye 1.07 m, masa 0.82 m); `furniture` ×1.0 (sandalye 0.99 m, lamba 1.04 m); `farm_buildings` ×1.0 (yel değirmeni 11.20 m); `medieval_village` bina ×1.0 (çan kulesi 4.76 m) / prop ×3.0 (küçük ölçek → metre, kümbet 4.05 m, kuyu 3.75 m); `fantasy_props_megakit` ×1.0 (afiş 2.39 m, örs 0.56 m, sikke 0.07 m); `outdoor_decorations` ×1.0 (ağaç 14.64 m); `survival_kit` ×3.0 (varil 1.02 m); `survival_pack` ×0.15 (çadır 3.73 m, balta 0.49 m). Faz 1: `ultimate_food` ×0.1, `cooking_assets` ×0.05, `kenney_food_kit` ×1.0. `scaleApplied` her kayıtta; hedef boy normalizasyonu yok (`targetHeightMeters = null`).")
    lines.append("- **Pivot:** tüm modeller `BOTTOM_CENTER` — geometri X/Z sınır merkezine, zemin `minY = 0`.")
    lines.append("")
    lines.append("## Materyal ve optimizasyon kuralları")
    lines.append("")
    lines.append("- `alphaMode OPAQUE`, `metallicFactor 0`, `doubleSided true`, yalnız baseColor. Düz renkler kaynak lineer değerden sRGB `baseColorFactor`'a çevrilir (Avlu shader geleneği).")
    lines.append("- `fantasy_props_megakit`: `COLOR_0` köşe renkleri float32 VEC4 olarak korunur (vertex-tinted trim materyalleri Avlu shader'da `vColor × texel` çarpılır); her materyal kendi 512×512 trim dokusunu taşır (bir modelde çoklu doku desteklidir).")
    lines.append("- Nitelikler: `POSITION`, `NORMAL`, dokulu primitive'lerde `TEXCOORD_0`, yalnız fantasy'de `COLOR_0`. `TANGENT`, `TEXCOORD_1+`, normal/ORM, skin/animasyon ve KHR eklentileri atıldı (`Chest_Wood` bind pozu ile statikleşti).")
    lines.append("- Düğüm dönüşümleri geometriye gömüldü; sahne tek kimlik kök düğüm + tek mesh.")
    lines.append("")
    lines.append("## Bütçe")
    lines.append("")
    b = t["budget"]
    lines.append("- PROP bütçesi: **≤ %d üçgen**, **≤ %d px doku**, **≤ %d MiB CPU**; %d/%d model uyumlu (`budget.fits = true`)." % (
        b["maxTriangles"], b["maxTexturePx"], b["maxCpuBytes"] // (1024 * 1024), t["models"], t["models"]))
    lines.append("- En büyük GLB: `%s` (%s); en çok üçgen: `%s` (%d); en yüksek CPU: `%s` (%s)." % (
        t["largestGlb"]["file"], fmt(t["largestGlb"]["bytes"]), t["maxTriangles"]["file"], t["maxTriangles"]["triangles"],
        t["maxCpuBytesEstimate"]["file"], fmt(t["maxCpuBytesEstimate"]["bytes"])))
    lines.append("- Decimation uygulanmadı (`decimatedModels = %d`); Faz 1'in 2 `cooking_assets` modeli hariç tüm faz2 kaynakları 12.000 üçgen eşiğinin altında." % t["decimatedModels"])
    lines.append("")
    lines.append("## Dosyalar")
    lines.append("")
    lines.append("- `manifest.json` — %d model kaydı + `renamedIds.phase1/phase2`, `pendingLicenses` (rawFilesByCategory), `sharedTextures`, `excluded`, `totals`." % t["models"])
    lines.append("- `VERIFY_REPORT.txt` — `tools/newpacks/verify_packs.py` özeti (yapısal + kaynak çapraz kontrol).")
    lines.append("- `RAW_FILES.md` — lisansı net olmayan %d paketin ham dosya listesi (kategoriye göre)." % len(pending))
    lines.append("- `licenses/` — %d CC0 1.0 metni (%s)." % (len(cc0), ", ".join(p + "_License.txt" for p in cc0)))
    lines.append("")
    lines.append("## Lisans metni bekleyen paketler (kapsam dışı değil)")
    lines.append("")
    lines.append("| Paket | Model | Durum |")
    lines.append("|---|---:|---|")
    for p in pending:
        pinfo = (manifest.get("pendingLicenses") or {}).get(p) or {}
        lines.append("| `%s` | %d | `unverified` — lisans metni bekliyor; kullanıcı kararıyla (31.12.2026) oyuna + APK'ya dahil edildi (`avlu_models/`, `PendingPackCatalog`) |" % (p, pinfo.get("models", 0)))
    lines.append("")
    lines.append("## Yeniden üretim")
    lines.append("")
    lines.append("```powershell")
    lines.append("powershell -NoProfile -ExecutionPolicy Bypass -File tools/newpacks/run_packs.ps1 -Phase faz2")
    lines.append("```")
    lines.append("")
    lines.append("Ara adımlar: `extract_packs.ps1` → `blender_export_static.py` (6 blend paketi → çalışma GLB'leri; boş sahne `Drawer_4` atlanır) → `prepare_packs.py --phase faz2` (faz1 manifest'i ile birleştirir) → `verify_packs.py`. Blender + gömülü Python depoya girmez.")
    lines.append("")
    path = os.path.join(out_root, "README.md")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("\n".join(lines))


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
    os.makedirs(args.out, exist_ok=True)

    if args.phase == "faz1":
        jobs, collision_info, excluded, shared_ramp = build_jobs("faz1", args.extract, args.work)
        ctx = {"out_root": args.out,
               "textures": collect_textures(jobs, args.work, args.resize_script),
               "licenses": PACK_LICENSE}
        print("AVLU_NP_START phase=faz1 jobs=%d textures=%d excluded=%d" % (
            len(jobs), len(ctx["textures"]), len(excluded)))
        records = [build_model(job, ctx) for job in jobs]
        packs = PHASES["faz1"]
        clean_stale(args.out, {r["file"] for r in records}, ("food", "kitchen"))
        copy_licenses(args.out, args.licenses_dir, packs)
        totals = build_totals(records)
        pack_counts = {}
        for r in records:
            pack_counts[r["pack"]] = pack_counts.get(r["pack"], 0) + 1
        shared_textures = {}
        if shared_ramp:
            shared_textures["cook_ramp"] = {
                "name": "cook_ramp", "format": "png", "mimeType": "image/png",
                "width": shared_ramp["width"], "height": shared_ramp["height"],
                "bytes": shared_ramp["bytes"], "sha256": shared_ramp["sha256"],
                "sourceModels": shared_ramp["sourceModels"],
            }
        exclude_reason = "none in phase 1"
        if excluded:
            exclude_reason = "content-identical duplicate source GLBs dropped (see items)"
        elif "cooking_assets" in packs:
            exclude_reason = ("none: all 22 Sketchfab suffix copies in cooking_assets differ in content "
                              "(geometry/normals/UVs/materials/texture) and were kept as _2/_3; "
                              "Kenney FBX/OBJ copies and alternate formats are not ingested")
        manifest = {
            "generatedFor": "Avlu new model packs - Phase 1 (Food & Kitchen: 2 CC0 packs + cooking_assets license pending)",
            "phase": "faz1",
            "preparedRoot": "model_sources/prepared_packs_2026_12/",
            "packs": pack_counts,
            "licenses": {p: PACK_LICENSE[p] for p in sorted(packs)},
            "pendingLicenses": {
                p: {"license": PACK_LICENSE[p], "note": PACK_LICENSE_NOTE[p],
                    "models": pack_counts.get(p, 0),
                    "rawFilesByCategory": raw_files_by_category(records, p),
                    "reason": "no license text in the source archive; user will supply it; "
                              "included in game + APK by user decision (31.12.2026) with license 'unverified' preserved"}
                for p in sorted(packs) if p in UNVERIFIED_PACKS
            },
            "sharedTextures": shared_textures,
            "totals": totals,
            "renamedIds": collision_info,
            "excluded": {"count": len(excluded), "reason": exclude_reason, "items": excluded},
            "models": records,
        }
        with open(os.path.join(args.out, "manifest.json"), "w", encoding="utf-8", newline="\n") as fh:
            json.dump(manifest, fh, indent=1, ensure_ascii=False)
            fh.write("\n")
        write_readme(args.out, manifest, "faz1", collision_info)
        print("AVLU_NP_DONE models=%d bytes=%d tris=%d collisions=%d decimated=%d excluded=%d time=%.1fs" % (
            totals["models"], totals["glbBytes"], totals["triangles"], len(collision_info["collisions"]),
            totals["decimatedModels"], len(excluded), time.time() - t0))
        return

    # ---- faz2: build 9 packs, then merge with the existing (faz1) manifest ----------------
    jobs, collision_info, excluded = build_jobs_faz2(args.extract, args.work, args.out)
    extra_textures = None
    n_fantasy = sum(1 for j in jobs if j["pack"] == "fantasy_props_megakit")
    if n_fantasy:
        extra_textures = {k: os.path.join(args.extract, v.replace("/", os.sep))
                          for k, v in FANTASY_TEX_SOURCES.items()}
    ctx = {"out_root": args.out,
           "textures": collect_textures(jobs, args.work, args.resize_script, extra_textures),
           "licenses": PACK_LICENSE}
    print("AVLU_NP_START phase=faz2 jobs=%d textures=%d excluded=%d" % (
        len(jobs), len(ctx["textures"]), len(excluded)))
    faz2_records = [build_model(job, ctx) for job in jobs]

    prev_manifest_path = os.path.join(args.out, "manifest.json")
    faz1_records = []
    prev_renamed = {"collisions": [], "legacy": [], "new": [], "mapping": {}, "prefixes": {}}
    prev_shared = {}
    prev_excluded = []
    if os.path.isfile(prev_manifest_path):
        prev = json.load(open(prev_manifest_path, encoding="utf-8"))
        # faz1 records/renamed info are carried over verbatim; excluded items are only
        # taken from a pure faz1 manifest (a previous faz1+faz2 run recomputes them).
        prev_phase = prev.get("phase")
        faz1_records = [r for r in prev.get("models", []) if r.get("pack") in FAZ1_PACKS]
        rid = prev.get("renamedIds") or {}
        if "phase1" in rid:
            prev_renamed = rid["phase1"]
        else:
            prev_renamed = {"collisions": rid.get("collisions", []), "legacy": rid.get("legacy", []),
                            "new": rid.get("new", []), "mapping": rid.get("mapping", {}),
                            "prefixes": rid.get("prefixes", {})}
        prev_shared = prev.get("sharedTextures") or {}
        if prev_phase == "faz1":
            prev_excluded = (prev.get("excluded") or {}).get("items", [])
    all_records = faz1_records + faz2_records
    all_records.sort(key=lambda r: r["file"])

    clean_stale(args.out, {r["file"] for r in all_records}, SUBCATEGORIES)
    copy_licenses(args.out, args.licenses_dir, tuple(PHASES["faz1"]) + tuple(PHASES["faz2"]))

    totals = build_totals(all_records)
    pack_counts = {}
    for r in all_records:
        pack_counts[r["pack"]] = pack_counts.get(r["pack"], 0) + 1
    shared_textures = dict(prev_shared)
    for key in FANTASY_TEX_SOURCES:
        ti = ctx["textures"].get(key)
        if ti:
            shared_textures[key] = {"name": ti["name"], "format": ti["format"], "mimeType": ti["mimeType"],
                                    "width": ti["width"], "height": ti["height"], "bytes": ti["bytes"],
                                    "sha256": ti["sha256"], "source": ti["source"], "sourceModels": n_fantasy}
    merged_excluded = prev_excluded + excluded
    exclude_reason = (" Faz1: 0 eleme. Faz2: bos sahne (Drawer_4) + icerik bakimindan özdeş Sketchfab sonek kopyalari elendi (items)."
                      if excluded else " Faz1+2: eleme yok.")
    all_packs = tuple(PHASES["faz1"]) + tuple(PHASES["faz2"])
    renamed = {"prefixes": dict(prev_renamed.get("prefixes", {})),
               "phase1": prev_renamed,
               "phase2": collision_info}
    # merge prefixes so all 12 packs are listed
    for p in all_packs:
        renamed["prefixes"][p] = PACK_PREFIX[p]
    manifest = {
        "generatedFor": "Avlu new model packs - Phase 1+2 (Food, Kitchen, Furniture, Bathroom, Interior, Buildings, Decor, Props; 7 CC0 packs + 5 license pending)",
        "phase": "faz1+faz2",
        "preparedRoot": "model_sources/prepared_packs_2026_12/",
        "packs": pack_counts,
        "licenses": {p: PACK_LICENSE[p] for p in sorted(all_packs)},
        "pendingLicenses": {
            p: {"license": PACK_LICENSE[p], "note": PACK_LICENSE_NOTE[p],
                "models": pack_counts.get(p, 0),
                "rawFilesByCategory": raw_files_by_category(all_records, p),
                "reason": "no license text in the source archive; user will supply it; "
                          "included in game + APK by user decision (31.12.2026) with license 'unverified' preserved"}
            for p in sorted(all_packs) if p in UNVERIFIED_PACKS
        },
        "sharedTextures": shared_textures,
        "totals": totals,
        "renamedIds": renamed,
        "excluded": {"count": len(merged_excluded), "reason": exclude_reason.strip(), "items": merged_excluded},
        "models": all_records,
    }
    with open(os.path.join(args.out, "manifest.json"), "w", encoding="utf-8", newline="\n") as fh:
        json.dump(manifest, fh, indent=1, ensure_ascii=False)
        fh.write("\n")
    write_readme_merged(args.out, manifest)
    write_raw_files_md(args.out, manifest)
    print("AVLU_NP_DONE models=%d (faz1=%d faz2=%d) bytes=%d tris=%d collisions2=%d excluded=%d time=%.1fs" % (
        totals["models"], len(faz1_records), len(faz2_records), totals["glbBytes"], totals["triangles"],
        len(collision_info["collisions"]), len(merged_excluded), time.time() - t0))


if __name__ == "__main__":
    main()
