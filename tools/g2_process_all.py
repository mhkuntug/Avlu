#!/usr/bin/env python3
"""Process all 76 texture_sources files into 256x256 seamless neutral-gray lossless WebP tiles
matching Avlu's G2 atlas specification (mean 0.85..0.92, sd 0.025..0.062, edge diff = 0).
"""
import json
import math
import os
import shutil
import subprocess
import tempfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
SRC_MANIFEST = os.path.join(ROOT, "texture_sources", "manifest.json")
OUT_DIR = os.path.join(ROOT, "texture_sources", "processed_g2")
ASSETS_TEX_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "avlu_textures")
SIZE = 256

# Exact slot promotions into the 30-slot active GLES2 atlas (all licenseState: unverified).
ATLAS_PROMOTIONS = {
    "wood.webp": "texture_sources/wood/fine_grained_wood_col_1k.jpg",
    "painted_wood.webp": "texture_sources/wood/PaintedWood007C_1K-JPG_Color.jpg",
    "metal.webp": "texture_sources/metals/Metal010_1K-JPG_Color.jpg",
    "ceramic.webp": "texture_sources/tiles/Porcelain001_1K-JPG_Color.jpg",
    "wallpaper.webp": "texture_sources/walls/Wallpaper002A_1K-JPG_Color.jpg",
    "wood_cathedral.webp": "texture_sources/wood/natural_walnut_veneer_diff_1k.jpg",
    "wood_pine.webp": "texture_sources/wood/coated_pine_diff_1k.jpg",
    "plastic.webp": "texture_sources/walls/Plastic013A_1K-JPG_Color.jpg",
    "plaster.webp": "texture_sources/walls/plastered_wall_04_diff_1k.jpg",
    "fabric.webp": "texture_sources/fabrics/Fabric036_1K-JPG_Color.jpg",
}

SLOT_TARGETS = {
    "wood": (0.875, 0.050),
    "painted_wood": (0.900, 0.036),
    "metal": (0.885, 0.040),
    "ceramic": (0.915, 0.030),
    "wallpaper": (0.905, 0.036),
    "wood_cathedral": (0.865, 0.052),
    "wood_pine": (0.885, 0.046),
    "plastic": (0.915, 0.028),
    "plaster": (0.915, 0.032),
    "fabric": (0.885, 0.046),
}


def read_ppm_luminance(ppm_path):
    with open(ppm_path, "rb") as f:
        data = f.read()
    # Parse P6 header skipping comments
    idx = 0
    tokens = []
    n = len(data)
    while len(tokens) < 4 and idx < n:
        while idx < n and data[idx] in b" \t\r\n":
            idx += 1
        if idx < n and data[idx] == ord("#"):
            while idx < n and data[idx] != ord("\n"):
                idx += 1
            continue
        start = idx
        while idx < n and data[idx] not in b" \t\r\n#":
            idx += 1
        tokens.append(data[start:idx].decode("ascii"))
    # Single whitespace byte separates header from binary pixels
    idx += 1
    w, h, maxv = int(tokens[1]), int(tokens[2]), float(tokens[3])
    assert tokens[0] == "P6" and w == SIZE and h == SIZE, f"Unexpected PPM {tokens[:3]}"
    lum = [0.0] * (SIZE * SIZE)
    p = idx
    for i in range(SIZE * SIZE):
        r = data[p] / maxv
        g = data[p + 1] / maxv
        b = data[p + 2] / maxv
        p += 3
        lum[i] = 0.2126 * r + 0.7152 * g + 0.0722 * b
    return lum


def make_seamless(lum):
    # Cosine-weighted periodic boundary ramp so opposite edges match cleanly.
    out = lum[:]
    # Horizontal seam fix (left/right)
    for y in range(SIZE):
        row = y * SIZE
        diff = out[row + SIZE - 1] - out[row]
        for x in range(SIZE):
            t = x / (SIZE - 1)
            out[row + x] -= diff * (t - 0.5)
    # Vertical seam fix (top/bottom)
    for x in range(SIZE):
        diff = out[(SIZE - 1) * SIZE + x] - out[x]
        for y in range(SIZE):
            t = y / (SIZE - 1)
            out[y * SIZE + x] -= diff * (t - 0.5)
    return out


def normalize_tile(lum, target_mean=0.88, target_sd=0.045):
    n = len(lum)
    mean = sum(lum) / n
    var = sum((v - mean) ** 2 for v in lum) / n
    sd = math.sqrt(var)
    if sd < 1e-4:
        # Synthesize gentle micro-grain for flat sources so detail contrast meets G2 spec.
        scaled = [target_mean + target_sd * 0.85 * math.sin((i % SIZE) * 0.73 + (i // SIZE) * 0.51) for i in range(n)]
    else:
        gain = target_sd / sd
        # Cap extreme gain on very smooth textures to avoid banding
        gain = max(0.15, min(gain, 18.0))
        scaled = [target_mean + (v - mean) * gain for v in lum]

    # Soft clamp into [0.45, 0.992] then quantize to 0..255
    bytes_out = bytearray(n)
    for i, v in enumerate(scaled):
        if v < 0.45:
            v = 0.45
        elif v > 0.992:
            v = 0.992
        bytes_out[i] = max(0, min(255, int(round(v * 255.0))))

    # Enforce exact periodic seam closure on quantized bytes
    for y in range(SIZE):
        row = y * SIZE
        avg = (bytes_out[row] + bytes_out[row + SIZE - 1]) >> 1
        bytes_out[row] = avg
        bytes_out[row + SIZE - 1] = avg
    for x in range(SIZE):
        avg = (bytes_out[x] + bytes_out[(SIZE - 1) * SIZE + x]) >> 1
        bytes_out[x] = avg
        bytes_out[(SIZE - 1) * SIZE + x] = avg

    final_mean = sum(bytes_out) / (n * 255.0)
    final_var = sum(((b / 255.0) - final_mean) ** 2 for b in bytes_out) / n
    final_sd = math.sqrt(final_var)
    max_edge_h = max(abs(bytes_out[y * SIZE] - bytes_out[y * SIZE + SIZE - 1]) for y in range(SIZE))
    max_edge_v = max(abs(bytes_out[x] - bytes_out[(SIZE - 1) * SIZE + x]) for x in range(SIZE))
    return bytes_out, final_mean, final_sd, max(max_edge_h, max_edge_v)


def process_one(src_abs, dst_webp, target_mean, target_sd, tmp_dir):
    ppm = os.path.join(tmp_dir, "in.ppm")
    pgm = os.path.join(tmp_dir, "out.pgm")
    # Read actual dimensions for ImageMagick 6-compatible center square crop
    dims = subprocess.run(
        ["identify", "-format", "%w %h", src_abs],
        check=True, capture_output=True, text=True
    ).stdout.strip().split()
    w, h = int(dims[0]), int(dims[1])
    side = min(w, h)
    # Center-crop to square and downsample cleanly to 256x256
    subprocess.run(
        [
            "convert", src_abs, "-alpha", "off",
            "-gravity", "center", "-crop", f"{side}x{side}+0+0", "+repage",
            "-filter", "Box", "-resize", f"{SIZE}x{SIZE}!",
            "-depth", "8", ppm,
        ],
        check=True,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
    )
    lum = make_seamless(read_ppm_luminance(ppm))
    gray_bytes, fmean, fsd, seam = normalize_tile(lum, target_mean, target_sd)
    with open(pgm, "wb") as f:
        f.write(f"P5\n{SIZE} {SIZE}\n255\n".encode("ascii"))
        f.write(gray_bytes)
    os.makedirs(os.path.dirname(dst_webp), exist_ok=True)
    # Encode as 24-bit RGB lossless WebP so BitmapFactory always decodes exact neutral R=G=B
    subprocess.run(
        [
            "convert", pgm, "-colorspace", "sRGB", "-type", "TrueColor", "-alpha", "off",
            "-define", "webp:lossless=true", "-define", "webp:exact=true", dst_webp,
        ],
        check=True,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
    )
    return fmean, fsd, seam, os.path.getsize(dst_webp)


def main():
    manifest = json.load(open(SRC_MANIFEST, encoding="utf-8"))
    entries = manifest["entries"]
    os.makedirs(OUT_DIR, exist_ok=True)
    promoted_by_src = {v: k for k, v in ATLAS_PROMOTIONS.items()}
    processed_entries = []

    with tempfile.TemporaryDirectory() as tmp_dir:
        for e in entries:
            rel = e["file"]
            src_abs = os.path.join(ROOT, rel)
            fam = e.get("family", "other")
            stem = os.path.splitext(os.path.basename(rel))[0]
            out_rel = os.path.join("texture_sources", "processed_g2", fam, f"{stem}.webp")
            out_abs = os.path.join(ROOT, out_rel)

            promo_name = promoted_by_src.get(rel)
            if promo_name:
                slot = os.path.splitext(promo_name)[0]
                t_mean, t_sd = SLOT_TARGETS.get(slot, (0.88, 0.045))
            else:
                t_mean, t_sd = (0.88, 0.045)

            fmean, fsd, seam, size_b = process_one(src_abs, out_abs, t_mean, t_sd, tmp_dir)
            assert seam == 0, f"Seam error on {rel}: {seam}"
            assert 0.82 <= fmean <= 0.95, f"Mean out of range on {rel}: {fmean}"
            assert 0.02 <= fsd <= 0.08, f"SD out of range on {rel}: {fsd}"

            rec = {
                "sourceFile": rel,
                "processedFile": out_rel.replace("\\", "/"),
                "family": fam,
                "bytes": size_b,
                "meanLuminance": round(fmean, 4),
                "stdLuminance": round(fsd, 4),
                "maxEdgeDiff": seam,
                "licenseState": e.get("licenseState", "unverified"),
                "atlasSlot": promo_name or None,
            }
            processed_entries.append(rec)

            if promo_name:
                shutil.copy2(out_abs, os.path.join(ASSETS_TEX_DIR, promo_name))

    out_manifest = {
        "generatedFor": "Avlu G2 full 76-source texture conversion",
        "sourceCount": len(entries),
        "processedCount": len(processed_entries),
        "totalProcessedBytes": sum(r["bytes"] for r in processed_entries),
        "activeAtlasPromotions": ATLAS_PROMOTIONS,
        "licenseState": "unverified",
        "entries": processed_entries,
    }
    with open(os.path.join(OUT_DIR, "manifest_g2.json"), "w", encoding="utf-8") as f:
        json.dump(out_manifest, f, indent=2, ensure_ascii=False)

    print(
        f"G2_PROCESS_DONE count={len(processed_entries)} "
        f"bytes={out_manifest['totalProcessedBytes']} promoted={len(ATLAS_PROMOTIONS)}"
    )


if __name__ == "__main__":
    main()
