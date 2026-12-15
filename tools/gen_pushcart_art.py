#!/usr/bin/env python3
"""Generate the push cart art (stdlib only, deterministic): entity texture + item icon.

Texture layout (128x128) -- four tileable 128x32 zones so any cube unwrap placed inside a zone reads as that material:
  y  0..31  oak planks     (bed, sides)       texOffs (0, 0)
  y 32..63  dark oak       (wheels, spokes)   texOffs (0, 32)
  y 64..95  iron           (axle, hub, bands) texOffs (0, 64)
  y 96..127 spruce         (handle)           texOffs (0, 96)
Run from anywhere:  python3 gen_pushcart_art.py   (writes into ../src/main/resources/assets/tradewind_wagons/textures)
"""
import os, random, struct, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "src", "main", "resources", "assets", "tradewind_wagons", "textures"))


def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in px[y * w:(y + 1) * w] for c in p) for y in range(h))
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(data)


def clamp(v): return max(0, min(255, int(v)))


def zone(px, w, y0, h, base, seed, plank=8, grain=15, seam=0.62, nails=False, rivets=False):
    rng = random.Random(seed)
    for y in range(y0, y0 + h):
        row = (y - y0) // plank
        shade = 1.0 + (random.Random(seed * 31 + row).random() - 0.5) * 0.16  # each plank slightly different
        n = rng.random()
        for x in range(w):
            n = 0.72 * n + 0.28 * rng.random()  # horizontal streaks = wood grain
            v = shade * (1.0 + (n - 0.5) * grain / 50.0)
            r, g, b = (clamp(c * v) for c in base)
            if (y - y0) % plank == 0:  # plank seam
                r, g, b = (clamp(c * seam) for c in (r, g, b))
            elif (y - y0) % plank == 1:  # light bevel under the seam
                r, g, b = (clamp(c * 1.06) for c in (r, g, b))
            px[y * w + x] = (r, g, b, 255)
        if nails:
            for x in range(3, w, 16):
                if (y - y0) % plank == 3:
                    px[y * w + x] = (60, 56, 52, 255)
                    px[y * w + x + 1] = (150, 146, 140, 255)
        if rivets:
            for x in range(4, w, 12):
                if (y - y0) % plank == 4:
                    px[y * w + x] = (60, 62, 68, 255)
                    px[y * w + x + 1] = (170, 172, 178, 255)


def entity_texture():
    w = h = 128
    px = [(0, 0, 0, 0)] * (w * h)
    zone(px, w, 0, 32, (178, 140, 86), 1, plank=8, nails=True)
    zone(px, w, 32, 32, (104, 72, 44), 2, plank=8, grain=12)
    zone(px, w, 64, 32, (112, 114, 120), 3, plank=6, grain=8, seam=0.8, rivets=True)
    zone(px, w, 96, 32, (128, 92, 56), 4, plank=8, grain=14)
    png(os.path.join(OUT, "entity", "push_cart.png"), w, h, px)


def icon():
    w = h = 16
    px = [(0, 0, 0, 0)] * (w * h)
    pal = {"O": (46, 32, 22), "W": (190, 150, 92), "D": (140, 104, 62), "S": (132, 96, 58), "I": (128, 130, 136),
           "L": (214, 178, 118), "K": (84, 58, 36)}
    art = [  # side view: tailboard left, bed + wall, handle to the right; wheel is drawn on top below
        "................",
        "................",
        "................",
        ".OO.............",
        ".OLO............",
        ".OWOOOOOOOOO....",
        ".OWWLLLLLLLWO...",
        ".OWWWWWWWWWDO...",
        ".ODDDDDDDDDDOSSO",
        ".OOOOOOOOOOOOOSO",
        "..............OO",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch in pal: px[y * w + x] = pal[ch] + (255,)
    cx, cy = 6, 11
    for y in range(h):
        for x in range(w):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 3.4: px[y * w + x] = pal["D"] + (255,)
            elif d <= 4.5: px[y * w + x] = pal["O"] + (255,)
    for dx, dy in ((0, -2), (0, 2), (-2, 0), (2, 0), (-1, -1), (1, 1), (-1, 1), (1, -1)):
        px[(cy + dy) * w + cx + dx] = pal["L"] + (255,)
    for dx, dy in ((0, 0),): px[(cy + dy) * w + cx + dx] = pal["I"] + (255,)
    png(os.path.join(OUT, "item", "push_cart.png"), w, h, px)


if __name__ == "__main__":
    entity_texture(); icon()
    print("wrote", os.path.join(OUT, "entity", "push_cart.png"), "and item icon")
