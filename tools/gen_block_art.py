#!/usr/bin/env python3
"""Draws the 16x16 block textures and writes the block models, loot tables and tags. Needs Pillow.
     python3 tools/gen_block_art.py"""
import json, math, pathlib, random
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data'
def save(img, name): (A / 'textures/block').mkdir(parents=True, exist_ok=True); img.save(A / f'textures/block/{name}.png')
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def new(): return Image.new('RGBA', (16, 16), (0, 0, 0, 0))
def put(i, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16: i.putpixel((x, y), c + (255,))

def ash():
    r = random.Random(4); i = new()
    tones = [(58, 54, 55), (66, 62, 62), (74, 69, 68), (84, 78, 76)]
    field = [[r.random() for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            v = sum(field[(y + dy) % 16][(x + dx) % 16] for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0))) / 4
            put(i, x, y, tones[min(3, max(0, int((v - 0.25) * 8)))])
    for x, y in ((3, 4), (11, 2), (7, 9), (13, 12), (2, 13)):
        put(i, x, y, (104, 96, 92)); put(i, (x + 1) % 16, y, (93, 86, 83)); put(i, x, (y + 1) % 16, (48, 45, 46))
    return i

def magnolia():
    r = random.Random(11); i = new()
    dark, mid, light = (38, 74, 36), (54, 98, 44), (77, 124, 56)
    for y in range(16):
        for x in range(16):
            if r.random() > 0.17: put(i, x, y, r.choice((dark, dark, mid, mid, light)))
    for x, y in ((1, 3), (9, 0), (13, 7), (5, 8), (2, 13), (10, 12)):      # glossy oval leaves
        for k, c in enumerate((light, mid, dark)): put(i, (x + k) % 16, (y + k // 2) % 16, c)
    cream, pink, deep, heart = (252, 226, 226), (243, 178, 196), (216, 124, 156), (232, 196, 92)
    for x, y in ((4, 4), (12, 3), (8, 10), (14, 13), (1, 9)):
        for dx, dy, c in ((0, -2, cream), (-1, -1, cream), (1, -1, pink), (-2, 0, cream), (2, 0, pink), (-1, 0, cream), (1, 0, pink),
                          (-1, 1, pink), (1, 1, deep), (0, 1, deep), (0, -1, cream), (0, 0, heart)):
            put(i, (x + dx) % 16, (y + dy) % 16, c)
    return i

def horsetail(top):
    i = new(); stalk, shade, joint = (110, 148, 70), (82, 118, 56), (58, 66, 40)
    for x, height, phase in ((4, 13, 0), (8, 16, 2), (12, 11, 1)):
        y0 = 16 - height if top else 0
        for y in range(y0, 16):
            put(i, x, y, stalk); put(i, x + 1, y, shade) if not top or y > y0 + 3 else None
            if (y + phase) % 4 == 0:
                put(i, x, y, joint)
                reach = max(1, min(3, (y - y0) // 3 + 1)) if top else 3
                for k in range(1, reach + 1):
                    c = (128, 170, 78) if k < reach else (156, 192, 96)
                    put(i, x - k, y - (k + 1) // 2, c); put(i, x + k + (0 if top else 1), y - (k + 1) // 2, c)
        if top: put(i, x, y0, (170, 138, 84)); put(i, x, y0 + 1, (146, 112, 66)); put(i, x + 1, y0 + 1, (122, 92, 54))
    return i

def cycad():
    i = new(); greens = ((44, 92, 44), (66, 122, 52), (98, 154, 66))
    for tip_x, tip_y, lift in ((0, 11, 9), (15, 11, 9), (1, 5, 7), (14, 5, 7), (4, 1, 3), (11, 1, 3)):      # arching fronds
        for k in range(15):
            t = k / 14; x = 7.5 + (tip_x - 7.5) * t; y = 12 + (tip_y - 12) * t - lift * math.sin(t * math.pi) * 0.5
            put(i, round(x), round(y), greens[2] if k % 3 else greens[1])
            if k % 2 and 0.2 < t < 0.95: put(i, round(x), round(y) + 1, greens[0])
    for x in range(6, 10):
        for y in range(12, 16): put(i, x, y, ((96, 70, 44), (122, 90, 56), (80, 58, 38))[(x * 3 + y * 2) % 3])
    return i

# ---- table mountain rock: pale limestone in thin beds, ochre beds between them, moss on the wet parts ----
def wrapnoise(seed, sx, sy):
    """Smooth noise that repeats after 16 pixels; sx, sy = size of its blotches."""
    r = random.Random(seed); gx, gy = 16 // sx, 16 // sy; g = [[r.random() for _ in range(gx)] for _ in range(gy)]
    def at(x, y):
        fx, fy = x / sx, y / sy; i, j = int(fx), int(fy); tx, ty = fx - i, fy - j; tx = tx * tx * (3 - 2 * tx); ty = ty * ty * (3 - 2 * ty)
        v = lambda a, b: g[b % gy][a % gx]
        return (v(i, j) * (1 - tx) + v(i + 1, j) * tx) * (1 - ty) + (v(i, j + 1) * (1 - tx) + v(i + 1, j + 1) * tx) * ty
    return at
def shade(tones, v): return tones[max(0, min(len(tones) - 1, int(v)))]
STONE = [(88, 84, 78), (106, 101, 93), (122, 117, 107), (136, 131, 120), (149, 144, 132), (163, 158, 145)]
OCHRE = [(106, 82, 64), (124, 98, 76), (141, 114, 90), (155, 129, 103), (168, 144, 118), (181, 159, 133)]
MOSS = [(50, 66, 32), (63, 82, 38), (78, 99, 45), (95, 117, 54), (113, 135, 64)]
def rock(tones, seed, beds, cracks=3):
    """beds = rows where a bed ends: a dark gap with a lit edge under it."""
    i = new(); a, b, r = wrapnoise(seed, 8, 4), wrapnoise(seed + 1, 4, 2), random.Random(seed)
    wob = [round(wrapnoise(seed + 2, 4, 16)(x, 0) * 1.6) for x in range(16)]
    for y in range(16):
        for x in range(16):
            v = 1.2 + a(x, y) * 2.2 + b(x, y) * 1.6
            for bed in beds:
                d = (y - bed - wob[x]) % 16
                if d == 0: v -= 2.0 if b(x, 3) > 0.28 else 0.7
                elif d == 1: v += 1.2
                elif d == 15: v -= 0.5
            put(i, x, y, shade(tones, v))
    for _ in range(cracks):                                              # short cracks down from a bed
        x, y = r.randrange(16), r.choice(beds) + 2
        for k in range(r.randint(2, 4)): put(i, x % 16, (y + k) % 16, tones[1]); x += r.choice((0, 0, 1, -1))
    return i
def mossy(base, seed, amount):
    a, b = wrapnoise(seed, 8, 8), wrapnoise(seed + 1, 4, 4); r = random.Random(seed); i = base.copy()
    cover = {(x, y) for x in range(16) for y in range(16) if a(x, y) * 0.6 + b(x, y) * 0.4 > amount}
    for x, y in cover:
        v = 1.0 + b(x, y) * 2.6 + r.random() * 1.2
        if (x, (y - 1) % 16) not in cover: v += 1.0
        if (x, (y + 1) % 16) not in cover: v -= 1.4
        put(i, x, y, shade(MOSS, v))
    return i

# ---- wood ----
RED = [(62, 38, 30), (80, 49, 37), (99, 61, 45), (117, 74, 54), (135, 89, 65), (152, 105, 78)]
GREY = [(58, 53, 48), (74, 68, 61), (91, 84, 75), (108, 100, 89), (124, 116, 104), (140, 132, 118)]
def fibrous():
    """Redwood: deep furrows that split and join, long peeling strips between them."""
    i = new(); r = random.Random(21); n = wrapnoise(22, 4, 16); m = wrapnoise(23, 2, 8)
    for y in range(16):
        for x in range(16):
            s = math.sin((x + 0.55 * math.sin((y + 2) / 16 * math.tau)) / 16 * math.tau * 4) + 0.7 * (n(x, y) - 0.5)
            v = 2.6 + s * 1.5 + (m(x, y) - 0.5) * 1.6
            put(i, x, y, shade(RED, v))
    for x, y, l in ((2, 3, 5), (7, 10, 4), (10, 1, 6), (14, 8, 5)):
        for k in range(l): put(i, x, (y + k) % 16, RED[5] if k < l - 1 else RED[0])
    return i
def ringed():
    """Araucaria: grey bark with uneven rings where branches once sat."""
    i = new(); n = wrapnoise(31, 4, 4); m = wrapnoise(32, 2, 2)
    for y in range(16):
        for x in range(16):
            d = (y + round(math.sin(x / 16 * math.tau) * 0.8)) % 5
            put(i, x, y, shade(GREY, 2.2 + n(x, y) * 1.5 + m(x, y) * 0.9 + (-1.8 if d == 0 else 0.8 if d == 1 else 0)))
    for x, y in ((3, 6), (11, 11), (7, 1)):
        for dx, dy, c in ((0, 0, 0), (1, 0, 0), (-1, 0, 4), (0, -1, 5), (1, -1, 4), (2, 0, 2), (0, 1, 1), (1, 1, 1)): put(i, (x + dx) % 16, (y + dy) % 16, GREY[c])
    return i
def rings(bark, wood):
    i = new(); n = wrapnoise(41, 4, 4); r = random.Random(42)
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y); d = math.hypot(x - 7.5, y - 7.5) * 0.55 + max(abs(x - 7.5), abs(y - 7.5)) * 0.45 + n(x, y) * 0.9
            if edge == 0: put(i, x, y, bark[1 + r.randrange(3)])
            else: put(i, x, y, shade(wood, 3.2 + (1 if int(d) % 2 else -0.4) - (1.2 if edge == 1 else 0) + (r.random() - 0.5) * 0.6))
    return i
REDWOOD_IN = [(116, 58, 42), (134, 70, 50), (152, 84, 60), (168, 99, 72), (184, 116, 86), (198, 132, 100)]
PALE_IN = [(142, 118, 84), (158, 133, 96), (174, 149, 110), (188, 164, 124), (202, 179, 139), (214, 193, 154)]

# ---- leaves ----
def sprays(seed, tones, size, holes):
    """Conifer foliage: little drooping twigs, each one lit along its top."""
    i = new(); r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            if r.random() > holes: put(i, x, y, tones[0] if r.random() < 0.6 else tones[1])
    for k in range(13):
        x, y = r.randrange(16), (k * 5 + r.randrange(3)) % 16; way = r.choice((-1, 1))
        for d in range(size):
            cx, cy = (x + d * way) % 16, (y + d // 2) % 16
            put(i, cx, cy, tones[3] if d < size - 1 else tones[4])
            put(i, cx, (cy + 1) % 16, tones[2 if d % 2 else 1]); put(i, cx, (cy - 1) % 16, tones[2]) if d % 2 else None
    return i

# ---- forest floor: rotting needles and fern bits over dark soil ----
SOIL = [(44, 33, 25), (56, 42, 31), (69, 52, 38), (83, 63, 45), (98, 75, 53), (114, 88, 62)]
def litter():
    i = new(); a, b, r = wrapnoise(51, 4, 4), wrapnoise(52, 2, 2), random.Random(53)
    for y in range(16):
        for x in range(16): put(i, x, y, shade(SOIL, 1.0 + a(x, y) * 1.8 + b(x, y) * 1.4))
    for _ in range(15):
        x, y, dx, dy = r.randrange(16), r.randrange(16), *r.choice(((1, 0), (0, 1), (1, 1), (1, -1)))
        c = r.choice((SOIL[4], SOIL[5], (128, 84, 50), (92, 98, 52)))
        for k in range(r.randint(2, 4)): put(i, (x + dx * k) % 16, (y + dy * k) % 16, c)
    return i
def litter_side():
    i = new(); a, b = wrapnoise(54, 4, 4), wrapnoise(55, 2, 2); top = litter(); r = random.Random(56)
    for y in range(16):
        for x in range(16): put(i, x, y, shade([(96, 68, 48), (110, 79, 55), (124, 90, 63), (138, 102, 72)], a(x, y) * 2 + b(x, y) * 1.9))
    for x in range(16):
        for y in range(r.randint(2, 4)): put(i, x, y, top.getpixel((x, y))[:3])
    return i

# ---- big ferns and giant leaves: 32x32 sheets used by the bent planes of their models ----
def frond_sheet():
    """Two fronds side by side, root at the top, 16 wide and 30 long."""
    i = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = [(30, 62, 26), (41, 82, 32), (56, 103, 39), (76, 126, 48), (102, 150, 60)]
    def dot(x, y, c):
        if 0 <= x < 32 and 0 <= y < 32: i.putpixel((x, y), c + (255,))
    for n, hue in ((0, 0), (1, 1)):
        cx = 8 + 16 * n; r = random.Random(61 + n)
        for y in range(2, 31, 2):                                        # pairs of leaflets, longest a third of the way along
            t = y / 30; reach = round(7.4 * min(1, (t + 0.12) * 2.6) * (1 - max(0, t - 0.35) / 0.68) ** 0.8)
            for side in (-1, 1):
                off = side > 0
                for d in range(1, max(1, reach) + 1):
                    c = g[min(4, 2 + (d > reach * 0.55) + (r.random() < 0.25) - (off and hue == 0))]
                    dot(cx + side * d - (side > 0), y + d // 3 + off % 2, c)
                    if d < reach and d % 2: dot(cx + side * d - (side > 0), y + d // 3 + off % 2 + 1, g[1 if d > 2 else 0])
        for y in range(0, 30): dot(cx - 1, y, (94, 104, 48) if y < 20 else g[3]); dot(cx, y, g[0]) if y < 16 else None
    return i
def giant_leaf():
    i = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = [(33, 66, 34), (44, 84, 40), (57, 103, 47), (73, 122, 55), (96, 143, 68)]; r = random.Random(71)
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 14.5; a = math.atan2(dx, -dy); d = math.hypot(dx, dy)
            rim = 14.6 + 1.5 * math.sin(a * 9) - (6.5 * max(0, 1 - abs(abs(a) - math.pi) * 5))      # lobed edge, notch at the stalk
            if d > rim: continue
            vein = min(abs(((a / (math.tau / 9)) % 1) - 0.5) * 2, 1); v = 2.2 + (d / 15) * 0.9 - (d > rim - 1.4) * 1.1 + (r.random() - 0.5) * 0.7
            c = g[4] if vein > 0.93 - 0.25 / max(d, 1) and d > 1 else shade(g, v - 0.9 * (0.72 < vein <= 0.9))
            i.putpixel((x, y), c + (255,))
    return i
def stalk():
    i = new()
    for x in range(16):
        for y in range(16): put(i, x, y, [(92, 62, 48), (116, 82, 60), (104, 108, 58), (80, 88, 46)][(x + (y // 3)) % 4])
    return i

save(rock(STONE, 81, (3, 9, 13)), 'delta_limestone'); save(rock(OCHRE, 97, (2, 7, 10), 1), 'banded_limestone')
save(mossy(rock(STONE, 81, (3, 9, 13)), 95, 0.47), 'mossy_limestone')
save(fibrous(), 'redwood_log'); save(rings(RED, REDWOOD_IN), 'redwood_log_top'); save(ringed(), 'araucaria_log'); save(rings(GREY, PALE_IN), 'araucaria_log_top')
save(sprays(101, [(28, 52, 30), (38, 68, 36), (52, 88, 42), (72, 112, 52), (100, 138, 66)], 4, 0.2), 'redwood_leaves')
save(sprays(111, [(20, 42, 34), (27, 55, 42), (37, 72, 50), (52, 92, 60), (80, 118, 74)], 3, 0.16), 'araucaria_leaves')
save(sprays(121, [(17, 34, 33), (24, 46, 41), (34, 62, 52), (50, 84, 66), (84, 120, 92)], 4, 0.14), 'fir_leaves')
def ginkgo():
    """Small fans, each with a notch, in every yellow of October."""
    i = new(); r = random.Random(131); gold = [(150, 104, 24), (184, 132, 30), (214, 162, 40), (236, 190, 62), (250, 218, 104)]
    for y in range(16):
        for x in range(16):
            if r.random() > 0.16: put(i, x, y, gold[0] if r.random() < 0.55 else gold[1])
    for x, y in ((2, 2), (9, 1), (13, 6), (5, 7), (0, 11), (10, 11), (14, 14), (6, 14)):
        for dx, dy, c in ((0, 2, 1), (0, 1, 2), (-1, 0, 2), (0, 0, 3), (1, 0, 3), (-2, -1, 3), (-1, -1, 4), (1, -1, 4), (2, -1, 3), (0, -1, 2)):
            put(i, (x + dx) % 16, (y + dy) % 16, gold[c])
    return i
save(ginkgo(), 'ginkgo_leaves')
save(rock([(146, 132, 116), (172, 158, 140), (196, 184, 166), (214, 205, 190), (228, 222, 210), (240, 236, 228)], 141, (2, 6, 11), 1), 'sinter')
def darker(i, f): return Image.merge('RGBA', [c.point(lambda v: int(v * f)) for c in i.split()[:3]] + [i.split()[3]])
save(darker(mossy(rock(STONE, 81, (3, 9, 13)), 97, 0.6), 0.72), 'wet_limestone')
def puff(seed):
    """A soft cloud for mist and smoke: 32 pixels, white, blocky edges, faint at the rim."""
    i = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); r = random.Random(seed); n = wrapnoise(seed, 4, 4)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) / 15.5; edge = d + (n(x / 2, y / 2) - 0.5) * 0.55
            a = max(0, 1 - edge) ** 1.3 * 1.25; a = 0 if d >= 0.99 else min(1, a)
            lit = 255 - int(34 * max(0, min(1, (y - 8) / 22))) - int(18 * n(x / 2 + 5, y / 2 + 3))
            i.putpixel((x, y), (lit, lit, lit, int(215 * a)))
    return i
P = A / 'textures/particle'; P.mkdir(parents=True, exist_ok=True)
for k in range(3): puff(200 + k).save(P / f'puff_{k}.png')
mote = Image.new('RGBA', (4, 4), (0, 0, 0, 0))
for x, y, a in ((1, 1, 255), (2, 1, 200), (1, 2, 200), (2, 2, 140)): mote.putpixel((x, y), (255, 255, 255, a))
mote.save(P / 'mote.png')
for n, t in (('mist', [f'puff_{k}' for k in range(3)]), ('volcano_smoke', [f'puff_{k}' for k in range(3)]), ('pollen', ['mote'])): js(A / f'particles/{n}.json', {'textures': [f'dinosaurs:{x}' for x in t]})
save(litter(), 'forest_floor_top'); save(litter_side(), 'forest_floor_side'); save(frond_sheet(), 'giant_fern'); save(giant_leaf(), 'giant_leaf'); save(stalk(), 'giant_leaf_stalk')
save(ash(), 'volcanic_ash'); save(magnolia(), 'magnolia_leaves'); save(horsetail(False), 'horsetail_bottom'); save(horsetail(True), 'horsetail_top'); save(cycad(), 'cycad')
B = 'dinosaurs:block/'
def model(name, parent, **tex): js(A / f'models/block/{name}.json', {'parent': f'minecraft:block/{parent}', 'textures': {k: B + v for k, v in tex.items()}})
model('volcanic_ash', 'cube_all', all='volcanic_ash'); model('magnolia_leaves', 'leaves', all='magnolia_leaves')
model('horsetail_bottom', 'cross', cross='horsetail_bottom'); model('horsetail_top', 'cross', cross='horsetail_top'); model('cycad', 'cross', cross='cycad')
for n in ('volcanic_ash', 'magnolia_leaves', 'cycad'): js(A / f'blockstates/{n}.json', {'variants': {'': {'model': B + n}}})
js(A / 'blockstates/horsetail.json', {'variants': {'half=lower': {'model': B + 'horsetail_bottom'}, 'half=upper': {'model': B + 'horsetail_top'}}})
for n in ('volcanic_ash', 'magnolia_leaves'): js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': B + n}})
for n, t in (('horsetail', 'horsetail_top'), ('cycad', 'cycad')):
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': B + t}})
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}'}})
for n in ('delta_limestone', 'banded_limestone', 'mossy_limestone', 'wet_limestone', 'sinter'): model(n, 'cube_all', all=n)
model('forest_floor', 'cube_bottom_top', top='forest_floor_top', side='forest_floor_side', bottom='forest_floor_side')
js(A / 'models/block/forest_floor.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': B + 'forest_floor_top', 'side': B + 'forest_floor_side', 'bottom': 'minecraft:block/dirt'}})
for n in ('fir', 'ginkgo'): model(f'{n}_leaves', 'leaves', all=f'{n}_leaves')
for n in ('redwood', 'araucaria'):
    model(f'{n}_log', 'cube_column', side=f'{n}_log', end=f'{n}_log_top'); model(f'{n}_wood', 'cube_column', side=f'{n}_log', end=f'{n}_log'); model(f'{n}_leaves', 'leaves', all=f'{n}_leaves')
    for k in ('log', 'wood'):
        m = B + f'{n}_{k}'; js(A / f'blockstates/{n}_{k}.json', {'variants': {'axis=x': {'model': m, 'x': 90, 'y': 90}, 'axis=y': {'model': m}, 'axis=z': {'model': m, 'x': 90}}})

def turned(yaw, pitch, length):
    a, b = math.radians(yaw), math.radians(pitch); return (math.sin(a) * math.cos(b) * length, math.sin(b) * length, math.cos(a) * math.cos(b) * length)
def plane(at, yaw, pitch, width, length, uv, tex):
    x, y, z = at; face = {'uv': uv, 'texture': tex}
    return {'from': [x - width / 2, y, z], 'to': [x + width / 2, y, z + length], 'rotation': {'origin': [x, y, z], 'x': -pitch, 'y': yaw, 'z': 0},
            'shade_direction_override': 'up', 'faces': {'up': face, 'down': {'uv': [uv[0], uv[3], uv[2], uv[1]], 'texture': tex}}}
def fern_model(name, seed, fronds, size):
    r = random.Random(seed); parts = []
    for k in range(fronds):
        yaw = k * 360 / fronds + r.uniform(-14, 14); long = size * r.uniform(0.85, 1.1); half = k % 2 * 8; at = [8, 1 + r.random(), 8]; v = 0
        for pitch, share in ((r.uniform(58, 70), 0.36), (r.uniform(22, 34), 0.32), (r.uniform(-28, -12), 0.32)):      # up, over and down
            l = long * share; parts.append(plane([round(c, 3) for c in at], round(yaw, 2), round(pitch, 2), 14, round(l, 3), [half, v * 15, half + 8, (v + share) * 15], '#frond'))
            at = [c + d for c, d in zip(at, turned(yaw, pitch, l * 0.985))]; v += share
    js(A / f'models/block/{name}.json', {'ambientocclusion': False, 'textures': {'frond': B + 'giant_fern', 'particle': B + 'giant_fern'}, 'elements': parts})
def leaf_model(name, seed, leaves):
    r = random.Random(seed); parts = []
    for k in range(leaves):
        yaw = k * 360 / leaves + r.uniform(-20, 20); lean = r.uniform(62, 74); tall = r.uniform(11, 21) if k else 23; end = turned(yaw, lean, tall); w = r.uniform(15, 19)
        parts.append({'from': [7.5, 0, 7.5], 'to': [8.5, round(tall, 2), 8.5], 'rotation': {'origin': [8, 0, 8], 'x': round(90 - lean, 2), 'y': round(yaw, 2), 'z': 0},
                      'faces': {f: {'uv': [4, 0, 5, 16], 'texture': '#stalk'} for f in ('north', 'south', 'east', 'west')}})
        tilt = -r.uniform(8, 24); back = turned(yaw, tilt, -w * 0.28); at = [round(8 + end[0] + back[0], 3), round(end[1] + back[1], 3), round(8 + end[2] + back[2], 3)]
        parts.append(plane(at, round(yaw, 2), round(tilt, 2), w, w, [16, 16, 0, 0], '#leaf'))
    js(A / f'models/block/{name}.json', {'ambientocclusion': False, 'textures': {'leaf': B + 'giant_leaf', 'stalk': B + 'giant_leaf_stalk', 'particle': B + 'giant_leaf'}, 'elements': parts})
fern_model('giant_fern_a', 1, 9, 29); fern_model('giant_fern_b', 2, 8, 25); fern_model('giant_fern_c', 5, 7, 20); leaf_model('giant_leaf_a', 3, 5); leaf_model('giant_leaf_b', 4, 4)
for n, v in (('giant_fern', 'abc'), ('giant_leaf', 'ab')):
    js(A / f'blockstates/{n}.json', {'variants': {'': [{'model': f'{B}{n}_{k}', **({'y': y} if y else {})} for k in v for y in (0, 90, 180, 270)]}})
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': B + n}}); js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}'}})
# ---- places: tar that bubbles, old bone, a loose page, fossils
def tar_frames():
    frames = 16; img = Image.new('RGBA', (16, 16 * frames)); r = random.Random(8); tones = [(13, 11, 14), (19, 16, 20), (26, 22, 27), (35, 30, 36)]
    ph = [[r.random() * 6.28 for _ in range(3)] for _ in range(3)]
    bubbles = [(4, 5, 0), (11, 11, 7), (12, 3, 11)]
    for f in range(frames):
        a = f / frames * 2 * math.pi
        for y in range(16):
            for x in range(16):
                u, v = x / 16 * 2 * math.pi, y / 16 * 2 * math.pi
                h = math.sin(u + 2 * v + ph[0][0] + a) + math.sin(2 * u - v + ph[0][1] - a) + 0.6 * math.sin(3 * u + v + ph[0][2] + a)
                c = tones[min(3, max(0, int(1.2 + h * 0.55)))]
                if h > 2.05: c = (62, 56, 66)            # a slick of light
                img.putpixel((x, y + 16 * f), c + (255,))
        for bx, by, start in bubbles:
            age = (f - start) % frames
            if age > 6: continue
            ring = {0: [(0, 0)], 1: [(0, 0), (1, 0), (0, 1), (1, 1)], 2: None, 3: None, 4: None, 5: 'pop', 6: 'gone'}[age]
            if isinstance(ring, list):
                for dx, dy in ring: img.putpixel((bx + dx, by + dy + 16 * f), (48, 42, 50, 255))
            elif ring is None:
                for dy in range(-1, 3):
                    for dx in range(-1, 3):
                        if (dx in (-1, 2)) and (dy in (-1, 2)): continue
                        rim = dx in (-1, 2) or dy in (-1, 2); c = (70, 62, 72) if rim and dx + dy < 1 else (8, 7, 9) if rim else (40, 35, 42)
                        if (dx, dy) == (0, 0): c = (128, 118, 130)
                        img.putpixel((bx + dx, by + dy + 16 * f), c + (255,))
            elif ring == 'pop':
                for dx, dy in ((-1, 0), (2, 1), (0, -1), (1, 2), (-1, 1), (2, 0)): img.putpixel((bx + dx, by + dy + 16 * f), (58, 51, 60, 255))
    return img
save(tar_frames(), 'tar'); js(A / 'textures/block/tar.png.mcmeta', {'animation': {'frametime': 7}})
def old_bone(end):
    r = random.Random(21); i = new(); tones = [(150, 128, 94), (172, 150, 112), (190, 169, 130), (205, 186, 148), (217, 201, 166)]
    col = [r.random() for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if end:
                d = max(abs(x - 7.5), abs(y - 7.5)); v = 3.4 if d > 6 else 2.4 if d > 5 else 0.2 + r.random() * 1.9
            else: v = 2.6 + (col[x] - 0.5) * 2.2 + (r.random() - 0.5) * 0.9 - (1.2 if x in (0, 15) else 0)
            put(i, x, y, tones[min(4, max(0, int(round(v))))])
    if not end:
        for x, y0, n in ((3, 2, 5), (9, 8, 6), (13, 1, 3), (6, 12, 3)):      # cracks along the bone
            for k in range(n): put(i, x + (k // 3) % 2, (y0 + k) % 16, (112, 92, 66))
        for x, y in ((11, 4), (5, 9), (1, 13)): put(i, x, y, (126, 128, 82)); put(i, x + 1, y, (142, 142, 92))      # a little moss
    return i
save(old_bone(False), 'ancient_bone_side'); save(old_bone(True), 'ancient_bone_top')
def loose():
    i = new(); r = random.Random(2)
    for y in range(1, 15):
        for x in range(2, 14):
            if (x, y) in ((2, 1), (13, 14), (13, 13), (12, 14), (2, 14)): continue
            put(i, x, y, [(236, 222, 186), (228, 211, 172), (216, 197, 156)][0 if r.random() < 0.6 else 1 if r.random() < 0.8 else 2] if x not in (2, 13) and y not in (1, 14) else (190, 167, 124))
    for y, n in ((3, 8), (5, 7), (7, 4), (9, 3)):
        for x in range(4, 4 + n): put(i, x, y, (84, 62, 46)) if (x * 7 + y) % 5 else None
    for x, y in ((9, 11), (10, 10), (11, 9), (10, 11), (11, 10), (9, 9), (10, 8), (8, 12), (11, 11)): put(i, x, y, (150, 62, 42))      # a small sketch
    for x, y in ((5, 11), (6, 12), (4, 12)): put(i, x, y, (204, 178, 130))
    return i
save(loose(), 'loose_page')
js(A / 'models/block/tar.json', {'parent': 'minecraft:block/block', 'textures': {'all': B + 'tar', 'particle': B + 'tar'}, 'elements': [{'from': [0, 0, 0], 'to': [16, 14, 16],
   'faces': {f: {'texture': '#all', 'uv': [0, 0, 16, 16] if f in ('up', 'down') else [0, 2, 16, 16], **({} if f == 'up' else {'cullface': f})} for f in ('up', 'down', 'north', 'south', 'east', 'west')}}]})
js(A / 'models/block/loose_page.json', {'ambientocclusion': False, 'textures': {'p': B + 'loose_page', 'particle': B + 'loose_page'}, 'elements': [
   {'from': [0, 0.25, 0], 'to': [16, 0.25, 16], 'shade_direction_override': 'up', 'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#p'}, 'down': {'uv': [0, 16, 16, 0], 'texture': '#p'}}}]})
model('ancient_bone', 'cube_column', side='ancient_bone_side', end='ancient_bone_top')
m = B + 'ancient_bone'; js(A / 'blockstates/ancient_bone.json', {'variants': {'axis=x': {'model': m, 'x': 90, 'y': 90}, 'axis=y': {'model': m}, 'axis=z': {'model': m, 'x': 90}}})
js(A / 'blockstates/tar.json', {'variants': {'': {'model': B + 'tar'}}}); js(A / 'blockstates/loose_page.json', {'variants': {'': [{'model': B + 'loose_page', **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}})
for n in ('tar', 'ancient_bone'): js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': B + n}})
def rows_icon(rows, pal):
    i = new()
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': put(i, x, y, pal[c])
    return i
FOSSILS = {
 'ammonite_fossil': (['................', '.....kkkkk......', '...kkaAbAakk....', '..kaAbaAbaAbk...', '..kAbkkkkkaAbk..', '.kabkcCcCckkAk..', '.kAkcCkkkCcCkbk.', '.kbkCkdDdkCckAk.', '.kAkckDkdkcCkak.', '.kakCckkdkCckbk.', '..kkcCcdkcCkkAk.', '..kbkkCckkkaAbk.', '...kAbkkkAbaAk..', '....kkaAbaAkk...', '......kkkkk.....', '................'],
   {'k': (66, 48, 38), 'a': (176, 138, 96), 'A': (206, 172, 126), 'b': (146, 108, 74), 'c': (188, 152, 108), 'C': (218, 188, 142), 'd': (160, 122, 84), 'D': (230, 204, 160)}),
 'fossil_tooth': (['................', '..kkkk..........', '.kddeek.........', '.kdeeffk........', '.kdeefggk.......', '..keffggwk......', '..kefggwwk......', '...kfggwwwk.....', '...kfggwwwwk....', '....kggwwwwk....', '....kfggwwwwk...', '.....kgggwwwk...', '......kfggwwk...', '.......kkfgwk...', '.........kkkk...', '................'],
   {'k': (52, 36, 28), 'd': (92, 64, 46), 'e': (118, 86, 60), 'f': (150, 116, 78), 'g': (186, 154, 108), 'w': (218, 194, 150)}),
 'insect_amber': (['................', '.....kkkkk......', '...kkooOOOkk....', '..koooOOyyOOk...', '..kooOyywyyOOk..', '.kooOyybyybyOk..', '.koOyyyybbyyOok.', '.koObyybbbbyOok.', '.koOybbbbyybook.', '.koObbbbybyOook.', '..koybybyyboook.', '..krobOybOoork..', '...krroooorrk...', '....kkrrrrkk....', '......kkkk......', '................'],
   {'k': (92, 44, 16), 'r': (164, 78, 22), 'o': (206, 112, 30), 'O': (232, 150, 46), 'y': (248, 190, 84), 'w': (255, 240, 190), 'b': (66, 34, 18)})}
for n, (rows, pal) in FOSSILS.items(): rows_icon(rows, pal).save(A / f'textures/item/{n}.png')
for n, t in (*((n, 'dinosaurs:item/' + n) for n in FOSSILS), ('loose_page', B + 'loose_page')):
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': t}}); js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}'}})
def loot(name, weight=1, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight}
    if hi > 1: e['modifier'] = {'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}
    return e
def rolls(lo, hi): return {'type': 'minecraft:uniform', 'min': lo, 'max': hi}
js(D / 'dinosaurs/loot_table/archaeology/tar_pit.json', {'type': 'minecraft:archaeology', 'pools': [{'rolls': 1, 'entries': [loot('dinosaurs:ammonite_fossil', 4), loot('dinosaurs:fossil_tooth', 4), loot('dinosaurs:insect_amber', 2),
   loot('dinosaurs:ancient_bone', 4), loot('bone', 4), loot('coal', 2), loot('flint', 2)]}]})
js(D / 'dinosaurs/loot_table/chests/research_camp.json', {'type': 'minecraft:chest', 'pools': [
   {'rolls': rolls(1, 2), 'entries': [loot('brush', 6), loot('spyglass', 4), loot('lead', 4, 1, 2), loot('shears', 3), loot('compass', 2), loot('name_tag', 3), loot('saddle', 1), loot('clock', 1)]},
   {'rolls': rolls(2, 4), 'entries': [loot('dinosaurs:dinosaur_hide', 5, 2, 5), loot('iron_ingot', 5, 1, 4), loot('string', 4, 2, 5), loot('lantern', 2), loot('campfire', 2), loot('orange_wool', 2, 1, 3), loot('paper', 3, 1, 4), loot('bone', 3, 2, 4)]},
   {'rolls': rolls(1, 3), 'entries': [loot('bread', 5, 1, 4), loot('dinosaurs:cooked_dinosaur_meat', 4, 1, 3), loot('apple', 4, 1, 4), loot('cooked_cod', 3, 1, 3), loot('glow_berries', 2, 2, 5)]}]})
FULL = ('delta_limestone', 'banded_limestone', 'mossy_limestone', 'forest_floor', 'wet_limestone', 'redwood_leaves', 'araucaria_leaves', 'fir_leaves', 'ginkgo_leaves', 'sinter')
for n in FULL: js(A / f'blockstates/{n}.json', {'variants': {'': {'model': B + n}}})
WOODS = ('redwood_log', 'redwood_wood', 'araucaria_log', 'araucaria_wood')
for n in FULL + WOODS: js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': B + n}})
def drop(name, cond='minecraft:survives_explosion'):
    entry = {'type': 'minecraft:item', 'name': f'dinosaurs:{name}'}
    js(D / f'dinosaurs/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [entry],
        **({'condition': {'type': cond}} if cond == 'minecraft:survives_explosion' else {'condition': cond})}], 'random_sequence': f'dinosaurs:blocks/{name}'})
for n in ('volcanic_ash', 'cycad', 'horsetail', 'giant_fern', 'giant_leaf', *FULL[:5], *WOODS, 'sinter', 'tar', 'ancient_bone', 'loose_page', 'trough'): drop(n)
for n in ('magnolia_leaves', 'redwood_leaves', 'araucaria_leaves', 'fir_leaves', 'ginkgo_leaves'): drop(n, 'minecraft:tool/can_silk_touch')
for n, planks in (('redwood', 'mangrove_planks'), ('araucaria', 'spruce_planks')):      # until the mod has its own planks
    js(D / f'dinosaurs/recipe/{n}_to_planks.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'planks',
        'ingredients': ['#dinosaurs:' + n + '_logs'], 'result': {'id': 'minecraft:' + planks, 'count': 4}})
    for kind in ('item', 'block'): js(D / f'dinosaurs/tags/{kind}/{n}_logs.json', {'values': [f'dinosaurs:{n}_log', f'dinosaurs:{n}_wood']})
for kind in ('item', 'block'): js(D / f'minecraft/tags/{kind}/logs_that_burn.json', {'values': [f'#dinosaurs:{n}_logs' for n in ('redwood', 'araucaria')]})
def tag(path, *v): js(D / f'minecraft/tags/block/{path}.json', {'values': [f'dinosaurs:{x}' for x in v]})
LEAVES = ('magnolia_leaves', 'redwood_leaves', 'araucaria_leaves', 'fir_leaves', 'ginkgo_leaves')
tag('leaves', *LEAVES); tag('mineable/hoe', *LEAVES, 'nest_bed'); tag('mineable/shovel', 'tar', 'volcanic_ash', 'forest_floor', *(k + '_nest' for k in ('triceratops', 'parasaurolophus', 'ankylosaurus', 'velociraptor', 'brachiosaurus', 'pteranodon', 'tyrannosaurus', 'gallimimus', 'stegosaurus', 'allosaurus', 'pachyrhinosaurus', 'nanuqsaurus', 'diplodocus', 'compsognathus', 'spinosaurus', 'quetzalcoatlus', 'baryonyx', 'protoceratops', 'oviraptor', 'dilophosaurus', 'pachycephalosaurus', 'therizinosaurus', 'troodon')), 'black_sand'); tag('supports_vegetation', 'volcanic_ash', 'forest_floor', 'mossy_limestone')
tag('mineable/axe', *WOODS, 'trough', 'incubator', 'fossil_lab', 'paddock_gate', 'hitching_post'); tag('mineable/pickaxe', *FULL[:3], 'sinter', 'heat_lamp', 'wet_limestone', 'ancient_bone', 'vent', 'fossil_stone', 'fossil_tuff', 'fossil_terracotta',
    *(k + '_skull' for k in ('tyrannosaurus', 'triceratops', 'spinosaurus', 'velociraptor', 'mosasaurus'))); tag('dirt', 'forest_floor')
