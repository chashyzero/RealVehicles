#!/usr/bin/env python3
"""Generates entity texture (128x128) and item icons (16x16). Stdlib only.
Usage: gen_texture.py <assets/motorcycle/textures dir>
Bands (y): black 0-24, chrome 24-48, tire 48-66, spokes 66-72, frame 72-96,
red 96-104, lamp 104-112, glass 112-120. MotorcycleModel uses these as texOffs(0, y)."""
import os, struct, sys, zlib


def write_png(path, w, h, px):
    raw = b"".join(b"\x00" + b"".join(struct.pack("4B", *p) for p in row) for row in px)

    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(data)


def canvas(w, h):
    return [[(0, 0, 0, 0)] * w for _ in range(h)]


def rect(px, x, y, w, h, c):
    for j in range(y, min(y + h, len(px))):
        for i in range(x, min(x + w, len(px[0]))):
            px[j][i] = c


def metal(px, x, y, w, h, hi, lo):
    for j in range(h):
        for i in range(w):
            t = 1 - abs(i / max(1, w - 1) - 0.3) * 1.4
            c = tuple(max(0, min(255, int(lo[k] + (hi[k] - lo[k]) * t))) for k in range(3))
            if (i + j) % 7 == 0:
                c = tuple(max(0, v - 12) for v in c)
            px[y + j][x + i] = c + (255,)


def entity():
    px = canvas(128, 128)
    rect(px, 0, 0, 128, 24, (22, 22, 26, 255))
    for k in range(8):
        rect(px, k * 16 + 6, 3, 2, 2, (60, 60, 70, 255))
    metal(px, 0, 24, 128, 24, (235, 238, 245), (80, 84, 95))
    rect(px, 0, 48, 128, 18, (38, 38, 40, 255))
    for i in range(0, 128, 4):
        rect(px, i, 48, 2, 18, (28, 28, 30, 255))
    metal(px, 0, 66, 128, 6, (205, 208, 218), (110, 114, 125))
    rect(px, 0, 72, 128, 24, (50, 50, 55, 255))
    rect(px, 0, 96, 128, 8, (200, 20, 20, 255))
    rect(px, 0, 104, 128, 8, (255, 245, 200, 255))
    rect(px, 0, 112, 128, 8, (110, 130, 150, 255))
    return px


def icon_bike():
    px = canvas(16, 16)
    K = (22, 22, 26, 255)
    C = (225, 228, 235, 255)
    R = (200, 20, 20, 255)
    for cx in (4, 12):
        for a, b in [(-2, 0), (-1, -1), (0, -2), (1, -1), (2, 0), (1, 1), (0, 2), (-1, 1)]:
            px[11 + b][cx + a] = K
        px[11][cx] = C
    rect(px, 5, 7, 6, 2, K)
    rect(px, 6, 5, 4, 2, K)
    rect(px, 7, 8, 3, 3, C)
    rect(px, 3, 4, 3, 1, C)
    px[5][3] = C
    px[6][2] = K
    rect(px, 11, 6, 2, 1, K)
    px[7][13] = R
    rect(px, 8, 10, 5, 1, C)
    return px


def icon_can():
    px = canvas(16, 16)
    R = (190, 30, 30, 255)
    D = (120, 15, 15, 255)
    rect(px, 3, 5, 10, 9, R)
    rect(px, 3, 5, 10, 1, D)
    rect(px, 3, 13, 10, 1, D)
    rect(px, 3, 5, 1, 9, D)
    rect(px, 12, 5, 1, 9, D)
    rect(px, 4, 2, 3, 3, (200, 200, 205, 255))
    rect(px, 7, 3, 5, 1, (200, 200, 205, 255))
    rect(px, 6, 8, 4, 3, (240, 220, 60, 255))
    return px


base = sys.argv[1]
write_png(os.path.join(base, "entity", "motorcycle.png"), 128, 128, entity())
write_png(os.path.join(base, "item", "motorcycle.png"), 16, 16, icon_bike())
write_png(os.path.join(base, "item", "fuel_can.png"), 16, 16, icon_can())
