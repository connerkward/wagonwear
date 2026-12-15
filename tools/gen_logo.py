#!/usr/bin/env python3
"""Generate the wagonwear logo (stdlib only, deterministic): broken-down wagon, missing wheel, smoke, spare wheel.
Draws on a 64x64 logical grid, upscales 8x nearest to 512x512.
Writes src/main/resources/logo.png and publish/icon-512.png.  Run: /usr/bin/python3 gen_logo.py"""
import math, os, shutil, struct, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, ".."))
N, S = 64, 8

def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in px[y * w:(y + 1) * w] for c in p) for y in range(h))
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(data)

# palette
OUT = (30, 22, 24, 255)
OAK, OAK_D, OAK_L = (190, 146, 84, 255), (150, 108, 58, 255), (222, 182, 112, 255)
DOAK, DOAK_L = (84, 58, 34, 255), (118, 84, 50, 255)
IRON, IRON_D, IRON_L = (132, 136, 144, 255), (80, 84, 92, 255), (190, 194, 200, 255)
SPR = (110, 78, 46, 255)
SMK = [(62, 60, 66, 255), (88, 86, 92, 255), (122, 120, 126, 255)]
GR, GR_D, GR_L = (86, 140, 66, 255), (58, 102, 52, 255), (118, 176, 82, 255)
SPARK = (255, 190, 80, 255)

def sky(y):
    stops = [(0, (52, 44, 96)), (24, (150, 80, 120)), (44, (244, 150, 90))]
    for (y0, c0), (y1, c1) in zip(stops, stops[1:]):
        if y <= y1:
            t = (y - y0) / (y1 - y0)
            return tuple(round(c0[i] + (c1[i] - c0[i]) * t) for i in range(3)) + (255,)
    return stops[-1][1] + (255,)

bg = [[sky(y) for x in range(N)] for y in range(N)]
GY = 49  # ground top row
for y in range(GY, N):
    for x in range(N):
        bg[y][x] = GR_L if y == GY else (GR if y < GY + 3 else GR_D)
# sun glow disc on horizon
for y in range(N):
    for x in range(N):
        if (x - 50) ** 2 + (y - 46) ** 2 <= 49 and y < GY:
            bg[y][x] = (252, 196, 110, 255)

fg = [[None] * N for _ in range(N)]
def put(x, y, c):
    if 0 <= x < N and 0 <= y < N: fg[y][x] = c
def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1): put(x, y, c)
def circle(cx, cy, r, c):
    for y in range(int(cy - r - 1), int(cy + r + 2)):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r + 0.5: put(x, y, c)
def ring(cx, cy, r0, r1, c):
    for y in range(int(cy - r1 - 1), int(cy + r1 + 2)):
        for x in range(int(cx - r1 - 1), int(cx + r1 + 2)):
            d = (x - cx) ** 2 + (y - cy) ** 2
            if r0 * r0 <= d <= r1 * r1 + 0.5: put(x, y, c)
def line(x0, y0, x1, y1, c):
    n = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for i in range(n + 1):
        put(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)
def inpoly(x, y, pts):
    ins = False
    for i in range(len(pts)):
        (ax, ay), (bx, by) = pts[i], pts[i - 1]
        if (ay > y) != (by > y) and x < (bx - ax) * (y - ay) / (by - ay) + ax: ins = not ins
    return ins
def poly(pts, f):
    for y in range(N):
        for x in range(N):
            if inpoly(x + .5, y + .5, pts):
                c = f(x, y)
                if c: put(x, y, c)

def wheel(cx, cy, r, spokes_rot=0.0):
    circle(cx, cy, r, DOAK)
    ring(cx, cy, r - 1.6, r, DOAK_L)           # rim highlight
    circle(cx, cy, r - 2.6, (0, 0, 0, 0)) if False else None
    for k in range(4):
        a = spokes_rot + k * math.pi / 4
        line(cx - math.cos(a) * (r - 2), cy - math.sin(a) * (r - 2), cx + math.cos(a) * (r - 2), cy + math.sin(a) * (r - 2), DOAK_L)
    circle(cx, cy, 2, IRON); put(int(cx), int(cy), IRON_L)

# smoke column (behind cart): rising puffs from body, drifting right
for (cx, cy, r, ci) in [(18, 28, 3.0, 0), (20, 22, 3.6, 0), (16, 16, 4.2, 1), (19, 9, 4.6, 1), (16, 3, 4.2, 2)]:
    circle(cx, cy, r, SMK[ci])
    circle(cx - 1, cy - 1, r * 0.55, SMK[min(ci + 1, 2)])

# spare wheel leaning at right (behind it, a short spruce plank prop)
wheel(55, 41, 8, 0.3)
line(59, 49, 57, 44, SPR); line(60, 49, 58, 44, SPR)

# cart body: tilted, left end rolled down onto the ground (no left wheel)
body = [(6, 36), (36, 26), (36, 38), (6, 47)]
def body_c(x, y):
    # distance along tilt for plank lines
    t = y - (x - 6) * (-10 / 30.0)
    k = int(t) % 6
    if k == 0: return OAK_D
    if k == 1: return OAK_L
    return OAK
poly(body, body_c)
# iron bands
for bx in (11, 29):
    for x in (bx, bx + 1):
        for y in range(N):
            if inpoly(x + .5, y + .5, body): put(x, y, IRON if x == bx else IRON_D)
# rivets
for bx in (11, 29):
    ty = 36 - (bx - 6) / 3.0
    put(bx, round(ty) + 3, IRON_L)
# splintered broken rear edge: jagged left end
for (x, y) in [(5, 38), (4, 41), (5, 44)]:
    put(x, y, OAK_D)
# bare axle stub: iron bar from body underside down-left to the dirt, with end cap, no wheel
rect(2, 45, 9, 46, IRON); rect(2, 47, 9, 47, IRON_D); rect(1, 44, 2, 48, IRON_L)
line(10, 52, 17, 53, DOAK); line(14, 51, 19, 54, DOAK_L)
# tongue/handle on the right, spruce, pointing up-right
line(37, 35, 46, 48, SPR); line(38, 35, 47, 48, SPR); line(39, 35, 48, 48, DOAK)
# intact right wheel (in front of body)
wheel(31, 40, 9, 0.0)

# spark/splinter dots near the break
for (x, y, c) in [(4, 40, OAK_L), (2, 51, OAK), (6, 50, OAK_D)]:
    put(x, y, c)

# outline pass: dark 1px border around everything in fg
comp = [[fg[y][x] for x in range(N)] for y in range(N)]
for y in range(N):
    for x in range(N):
        if fg[y][x] is None:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < N and 0 <= ny < N and fg[ny][nx] is not None:
                    comp[y][x] = OUT; break
# ground shadow under wheels / cart
for y in (GY + 1,):
    for x in range(1, 44):
        if comp[y][x] is None: bg[y][x] = GR_D

# rounded-square alpha mask
R = 7
def inside(x, y):
    cx = min(max(x, R - .5), N - R - .5); cy = min(max(y, R - .5), N - R - .5)
    return (x - cx) ** 2 + (y - cy) ** 2 <= (R - .5) ** 2 + 0.5

img = []
for y in range(N):
    for x in range(N):
        c = comp[y][x] if comp[y][x] is not None else bg[y][x]
        img.append(c if inside(x, y) else (0, 0, 0, 0))
big = [img[(y // S) * N + (x // S)] for y in range(N * S) for x in range(N * S)]
dst = os.path.join(ROOT, "src", "main", "resources", "logo.png")
png(dst, N * S, N * S, big)
pub = os.path.join(ROOT, "publish", "icon-512.png")
os.makedirs(os.path.dirname(pub), exist_ok=True)
shutil.copyfile(dst, pub)
print("wrote", dst, os.path.getsize(dst), "bytes")
