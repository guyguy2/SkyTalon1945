#!/usr/bin/env python3
"""
Alpha-cut, interior cutout, 2px magenta despill, tight-crop/resize, and dark
checkerboard contact-sheet generator for Sky Talon 1945 sprites and backdrops.
"""

from __future__ import annotations

import argparse
import glob
import math
import os
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

DEFAULT_ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/39364f1f-b750-4fea-ab66-44eba79ad77e"
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sprites")

BACKDROPS = [
    "bg_sector_pacific",
    "bg_sector_foundry",
    "bg_sector_citadel",
    "bg_carrier_deck",
]

SCROLLING_BACKDROPS = {
    "bg_sector_pacific",
    "bg_sector_foundry",
    "bg_sector_citadel",
}

# name -> (dimension_mode, target_px) where dimension_mode is 'h' or 'w'
SPRITES: dict[str, tuple[str, int]] = {
    # Playable Aircraft & Wingmen (7)
    "player_valkyrie": ("h", 52),
    "player_valkyrie_roll": ("h", 52),
    "player_corsair": ("h", 52),
    "player_corsair_roll": ("h", 52),
    "player_tempest": ("h", 52),
    "player_tempest_roll": ("h", 52),
    "ally_wingman": ("h", 30),
    # Aerial Enemies (7)
    "enemy_scout": ("h", 38),
    "enemy_red_ace": ("h", 40),
    "enemy_interceptor": ("h", 44),
    "enemy_heavy_bomber": ("h", 76),
    "enemy_gunship": ("h", 64),
    "enemy_stealth": ("h", 48),
    "enemy_midboss_clipper": ("h", 96),
    # Ground & Naval Targets (6)
    "ground_flak_turret": ("h", 42),
    "ground_radar_dome": ("h", 44),
    "ground_fuel_silo": ("h", 44),
    "ground_gunboat": ("h", 68),
    "ground_rail_car": ("h", 62),
    "ground_depot": ("h", 56),
    # 3 Transforming Sector Bosses - Phase 1 + Phase 2 (6)
    "boss_leviathan_p1": ("h", 192),
    "boss_leviathan_p2": ("w", 176),
    "boss_railtrain_p1": ("h", 184),
    "boss_railtrain_p2": ("w", 176),
    "boss_citadel_p1": ("w", 196),
    "boss_citadel_p2": ("w", 180),
    # Pickups & Ordnance (7)
    "pickup_pow": ("h", 32),
    "pickup_gold_bar": ("h", 30),
    "pickup_gold_glint": ("h", 34),
    "pickup_shield": ("h", 30),
    "pickup_bomb": ("h", 30),
    "pickup_repair": ("h", 30),
    "prop_missile": ("h", 24),
    # Explosions & FX (5)
    "fx_explosion_1": ("h", 48),
    "fx_explosion_2": ("h", 60),
    "fx_explosion_3": ("h", 68),
    "fx_shield_bubble": ("h", 64),
    "fx_cloud_wisp": ("h", 140),
}

# Explicit orientation corrections verified from contact-sheet inspection
# Player aircraft must face UP; enemy aircraft/bosses/gunboat must face DOWN.
ROTATE_TRANSPOSE: dict[str, Image.Transpose] = {
    "player_valkyrie": Image.Transpose.ROTATE_90,
    "player_valkyrie_roll": Image.Transpose.ROTATE_90,
    "player_corsair": Image.Transpose.ROTATE_270,
    "player_corsair_roll": Image.Transpose.ROTATE_270,
    "boss_citadel_p1": Image.Transpose.ROTATE_180,
}


def find_latest(art_dir: str, name: str) -> str:
    matches = glob.glob(os.path.join(art_dir, f"{name}_*.jpg"))
    if not matches:
        matches = glob.glob(os.path.join(art_dir, f"{name}.jpg"))
    if not matches:
        matches = glob.glob(os.path.join(art_dir, f"{name}_*.png"))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {art_dir}")
    matches.sort(key=os.path.getmtime)
    return matches[-1]


def process_backdrop(art_dir: str, name: str) -> Image.Image:
    img = Image.open(find_latest(art_dir, name)).convert("RGB")
    img = img.resize((576, 1024), Image.Resampling.LANCZOS)
    # Attenuate brightness (~0.72x) so bright bullets and sprites pop
    img = ImageEnhance.Brightness(img).enhance(0.72)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape

    if name in SCROLLING_BACKDROPS:
        # Seamless vertical tiling: mirror-blend top & bottom bands toward identical edge row
        seam = 64
        top = arr[:seam].copy()
        bot = arr[-seam:].copy()
        mid = 0.5 * (top[0:1] + bot[-1:])
        w_top = np.linspace(0.0, 1.0, seam, dtype=np.float32)[:, None, None]
        w_bot = np.linspace(1.0, 0.0, seam, dtype=np.float32)[:, None, None]
        arr[:seam] = mid * (1.0 - w_top) + top * w_top
        arr[-seam:] = mid * (1.0 - w_bot) + bot * w_bot
        # Subtle horizontal-only edge vignette so vertical scroll has zero horizontal bands
        xx = np.arange(w, dtype=np.float32)[None, :]
        nx = (xx / w - 0.5) * 2.0
        vig = np.clip(1.0 - 0.22 * (nx * nx), 0.72, 1.0)[..., None]
        arr *= vig
    else:
        yy, xx = np.mgrid[0:h, 0:w]
        nx = (xx / w - 0.5) * 2.0
        ny = (yy / h - 0.5) * 2.0
        vig = np.clip(1.0 - 0.26 * (nx * nx * 0.55 + ny * ny * 0.45), 0.62, 1.0)[..., None]
        arr *= vig

    out = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), mode="RGB")
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(art_dir: str, name: str, mode: str, target_px: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(art_dir, name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()

    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    # Interior pure-magenta pass for enclosed cutouts (P-38 tail gap, mech limbs, shield rings)
    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0)
        | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1)
        | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    # 2px edge despill to remove pink JPEG anti-aliasing halos
    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated
            | np.roll(dilated, -1, axis=0)
            | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1)
            | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if name in ROTATE_TRANSPOSE:
        out = out.transpose(ROTATE_TRANSPOSE[name])
    if mode == "h" and out.height > 0:
        nw = max(1, int(round(out.width * (target_px / float(out.height)))))
        out = out.resize((nw, target_px), Image.Resampling.LANCZOS)
    elif mode == "w" and out.width > 0:
        nh = max(1, int(round(out.height * (target_px / float(out.width)))))
        out = out.resize((target_px, nh), Image.Resampling.LANCZOS)

    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def build_contact_sheet(
    backdrops: dict[str, Image.Image],
    sprites: dict[str, Image.Image],
    contact_path: str,
) -> None:
    cols = 6
    cell_w = 220
    cell_h = 200
    bg_row_h = 250
    sprite_rows = math.ceil(len(sprites) / cols)
    sheet_w = cols * cell_w
    sheet_h = bg_row_h + sprite_rows * cell_h + 24

    sheet = Image.new("RGB", (sheet_w, sheet_h), (28, 20, 18))
    draw = ImageDraw.Draw(sheet)

    # Dark checkerboard across sprite section
    tile = 16
    for y in range(bg_row_h, sheet_h, tile):
        for x in range(0, sheet_w, tile):
            c = (28, 20, 18) if ((x // tile + y // tile) % 2 == 0) else (44, 32, 28)
            draw.rectangle([x, y, x + tile - 1, y + tile - 1], fill=c)

    # Top row: 4 portrait backdrop thumbnails
    for idx, (name, img) in enumerate(backdrops.items()):
        thumb = img.copy()
        thumb.thumbnail((130, 210), Image.Resampling.LANCZOS)
        cx = idx * (sheet_w // 4) + (sheet_w // 8)
        sheet.paste(thumb, (cx - thumb.width // 2, 12))
        draw.text((cx - 60, 226), name, fill=(248, 250, 252))

    # Grid: 38 sprites scaled to fit inside cell for crystal-clear inspection
    for idx, (name, img) in enumerate(sprites.items()):
        r = idx // cols
        c = idx % cols
        x0 = c * cell_w
        y0 = bg_row_h + r * cell_h
        draw.rectangle([x0, y0, x0 + cell_w - 1, y0 + cell_h - 1], outline=(70, 56, 52))
        preview = img.copy()
        max_dim = 152
        scale = min(max_dim / max(1, preview.width), max_dim / max(1, preview.height))
        if scale > 1.0 or scale < 1.0:
            pw = max(1, int(round(preview.width * scale)))
            ph = max(1, int(round(preview.height * scale)))
            preview = preview.resize((pw, ph), Image.Resampling.NEAREST if scale > 1.5 else Image.Resampling.LANCZOS)
        px = x0 + (cell_w - preview.width) // 2
        py = y0 + (cell_h - 28 - preview.height) // 2
        sheet.paste(preview, (px, py), preview)
        draw.text((x0 + 8, y0 + cell_h - 22), f"{name} ({img.width}x{img.height})", fill=(248, 250, 252))

    os.makedirs(os.path.dirname(contact_path), exist_ok=True)
    sheet.save(contact_path, optimize=True)
    print(f"Contact sheet saved to {contact_path} ({sheet_w}x{sheet_h})")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--art-dir", default=DEFAULT_ART_DIR)
    parser.add_argument("--only", nargs="*", help="Optional subset of asset names to process")
    args = parser.parse_args()

    os.makedirs(OUT_DIR, exist_ok=True)
    only_set = set(args.only) if args.only else None

    bgs: dict[str, Image.Image] = {}
    for name in BACKDROPS:
        if only_set and name not in only_set:
            existing = os.path.join(OUT_DIR, f"{name}.png")
            if os.path.exists(existing):
                bgs[name] = Image.open(existing).convert("RGB")
            continue
        bgs[name] = process_backdrop(args.art_dir, name)
        print(f"Processed backdrop {name}.png")

    sps: dict[str, Image.Image] = {}
    for name, (mode, target_px) in SPRITES.items():
        if only_set and name not in only_set:
            existing = os.path.join(OUT_DIR, f"{name}.png")
            if os.path.exists(existing):
                sps[name] = Image.open(existing).convert("RGBA")
            continue
        sps[name] = process_sprite(args.art_dir, name, mode, target_px)
        print(f"Processed sprite {name}.png -> {sps[name].size}")

    contact_path = os.path.join(args.art_dir, "scratch", "sprite_contact_sheet.png")
    build_contact_sheet(bgs, sps, contact_path)


if __name__ == "__main__":
    main()
