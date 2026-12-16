#!/usr/bin/env python3
"""The coast's small life and the weather moods: Rhamphorhynchus, fish school, ammonite and horseshoe crab skins, the ammonite
bucket, the shimmer particle and the particle files. Needs Pillow.
     python3 tools/gen_sky_art.py [preview.png]
The box layout of each skin is the one in client/life/SkyModels.java: change both together.
Faces, as the game lays them out (see box()): 'up' is the top as seen, its first row the BACK (+z) and its last row the FRONT;
'down' the same for the underside; x runs with the model's x. On 'west' the left column is the back, on 'east' the front."""
import json, math, pathlib, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A = ROOT / 'assets/dinosaurs'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')

def put(img, x, y, c):
    if c is None: return
    if 0 <= x < img.width and 0 <= y < img.height: img.putpixel((x, y), tuple(c) if len(c) == 4 else tuple(c) + (255,))

def box(img, u, v, w, h, d, face):
    """Paints one box's skin: face(name, x, y, w, h) gives the colour of a pixel of a face (None leaves it clear)."""
    faces = {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
             'east': (u + d + w, v + d, d, h), 'south': (u + d + w + d, v + d, w, h)}
    for name, (x0, y0, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                put(img, x0 + x, y0 + y, face(name, x, y, fw, fh))

def shade(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + tuple(c[3:])
def mix(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))
def front(name, x, w):
    """How far towards the front a column of a side face is: 0 at the back, 1 at the front."""
    if w <= 1: return 1
    return x / (w - 1) if name == 'west' else 1 - x / (w - 1)

# ---- Rhamphorhynchus -------------------------------------------------------------------------------------------
BACK, FLANK, BELLY = (92, 74, 60), (126, 102, 80), (206, 190, 160)
BONE, SKIN, SKIN_UNDER = (64, 48, 38), (134, 98, 74), (176, 140, 108)
HORN, HORN_DARK, TOOTH = (210, 190, 140), (96, 76, 52), (236, 228, 206)
VANE, VANE_EDGE = (196, 88, 46), (92, 44, 30)
SILVER, SILVER_BACK = (214, 224, 230), (92, 122, 140)

def rhamphorhynchus():
    i = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    def body(name, x, y, w, h):
        if name == 'up': return shade(BACK, 1.15) if x == 1 and y % 2 == 0 else BACK
        if name == 'down': return BELLY if 0 < x < w - 1 else shade(BELLY, 0.85)
        if name in ('west', 'east'): return BACK if y == 0 else FLANK if y == 1 else BELLY
        if name == 'north': return FLANK if y < 2 else BELLY
        return BACK if y == 0 else FLANK
    box(i, 0, 0, 3, 3, 6, body)
    def head(name, x, y, w, h):
        if name in ('west', 'east'):
            if (x, y) == (1, 0): return (20, 16, 14)                               # the eye
            if y == 0: return BACK
            return FLANK if front(name, x, w) < 0.6 else BELLY
        if name == 'up': return BACK
        if name == 'down': return BELLY
        if name == 'north': return HORN if y == 1 else FLANK
        return BACK
    box(i, 20, 0, 2, 2, 3, head)
    def beak(name, x, y, w, h):
        if name == 'north': return HORN_DARK
        if name in ('up', 'down'): return HORN_DARK if y == h - 1 else HORN if name == 'up' else shade(HORN, 0.85)
        if name in ('west', 'east'):
            f = front(name, x, w)
            if f > 0.9: return HORN_DARK
            return TOOTH if x % 2 == 0 else shade(HORN, 0.9)                      # needle teeth along the jaw
        return HORN
    box(i, 32, 0, 1, 1, 5, beak)
    def fish(name, x, y, w, h):
        if name == 'up': return SILVER_BACK
        if name == 'down': return shade(SILVER, 1.05)
        if name in ('north', 'south'): return SILVER if x not in (0, w - 1) else (shade(SILVER_BACK, 0.8) if x == w - 1 else (30, 30, 34))
        return SILVER
    box(i, 46, 6, 3, 1, 1, fish)
    box(i, 46, 0, 3, 1, 2, lambda n, x, y, w, h: (58, 46, 38))
    def tail(dark):
        def f(name, x, y, w, h):
            c = shade(BACK, 0.95 - 0.12 * dark)
            if name == 'down': c = shade(FLANK, 0.9 - 0.1 * dark)
            if name in ('west', 'east') and (x % 3 == 0): c = shade(c, 0.85)
            return c
        return f
    box(i, 0, 10, 1, 1, 8, tail(0))
    box(i, 18, 10, 1, 1, 6, tail(1))
    def vane(name, x, y, w, h):
        if name not in ('west', 'east'): return None
        d = abs(x - 1.5) + abs(y - 1.5)
        if d > 2.2: return None
        return VANE_EDGE if d > 1.4 else VANE
    box(i, 34, 10, 0, 4, 4, vane)
    # Wings: the leading edge is the long fourth finger (dark), the membrane behind it brown above and paler below.
    def inner(right):
        def f(name, x, y, w, h):
            if name not in ('up', 'down'): return None
            base = w - 1 - x if right else x                                   # 0 at the body
            if y == h - 1: return BONE
            c = SKIN if name == 'up' else SKIN_UNDER
            c = mix(c, BACK if name == 'up' else FLANK, max(0, 1 - base / 2.5))
            if y == 0 and base > 2: c = shade(c, 0.86)                          # the trailing edge
            if (base + y) % 4 == 0 and y > 0: c = shade(c, 0.92)                # stiffening fibres
            return c
        return f
    def outer(right):
        def f(name, x, y, w, h):
            if name not in ('up', 'down'): return None
            out = w - 1 - x if right else x                                    # 0 at the wrist
            if y == h - 1: return BONE if out < w - 1 else shade(BONE, 1.3)
            reach = {1: 7, 0: 4}[y]                                           # the wing narrows to the finger tip
            if out > reach: return None
            c = SKIN if name == 'up' else SKIN_UNDER
            if out == reach: c = shade(c, 0.85)
            if (out + y) % 4 == 1: c = shade(c, 0.92)
            return c
        return f
    box(i, 0, 22, 7, 0, 4, inner(False))
    box(i, 22, 22, 9, 0, 3, outer(False))
    box(i, 0, 26, 7, 0, 4, inner(True))
    box(i, 22, 26, 9, 0, 3, outer(True))
    i.save(A / 'textures/entity/rhamphorhynchus.png')
    return i

# ---- fish school -----------------------------------------------------------------------------------------------
def fish_school():
    i = Image.new('RGBA', (32, 16), (0, 0, 0, 0))
    def body(name, x, y, w, h):
        if name == 'up': return SILVER_BACK if 0 < y else shade(SILVER_BACK, 0.8)
        if name == 'down': return (226, 232, 234)
        if name in ('west', 'east'):
            f = front(name, x, w)
            if y == 0: return (20, 22, 26) if f > 0.9 else shade(SILVER_BACK, 1.1) if f > 0.3 else SILVER_BACK
            return (226, 232, 234) if f > 0.2 else SILVER
        if name == 'north': return SILVER_BACK if y == 0 else SILVER
        return shade(SILVER_BACK, 0.9)
    box(i, 0, 0, 1, 2, 5, body)
    box(i, 0, 8, 0, 2, 2, lambda n, x, y, w, h: (152, 168, 178) if n in ('west', 'east') else None)
    i.save(A / 'textures/entity/fish_school.png')
    return i

# ---- ammonite --------------------------------------------------------------------------------------------------
SHELL, RIB, SUTURE, CORE = (218, 196, 152), (172, 132, 88), (112, 76, 48), (78, 54, 38)
INNER = (196, 168, 122)
# The flank, back (left) to front (right): ribbed outer whorl, the suture line curling in (open at the bottom left, so it reads
# as a coil, not a ring), the inner whorl and the dark navel.
FLANK_ROWS = ['.rOrO.',
              'Ossssr',
              'rsiisO',
              'Osicsr',
              'rOsssO',
              '.rOrO.']
FLANK_COLOURS = {'O': SHELL, 'r': RIB, 's': SUTURE, 'i': INNER, 'c': CORE}
def flank(row, col):
    k = FLANK_ROWS[row][col]
    return None if k == '.' else FLANK_COLOURS[k]

def ammonite():
    i = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    def big(name, x, y, w, h):
        if name in ('west', 'east'):
            return flank(y + 1, x if name == 'west' else w - 1 - x)
        if name in ('up', 'down'): return RIB if y % 2 == 0 else SHELL                 # the keel, ribbed
        if name == 'north': return (64, 44, 34) if y >= 2 else SHELL                    # the opening the head comes out of
        return shade(SHELL, 0.9) if y % 2 else RIB
    box(i, 0, 0, 3, 4, 6, big)
    def tall(name, x, y, w, h):
        if name in ('west', 'east'):
            return flank(y, (x if name == 'west' else w - 1 - x) + 1)
        return RIB if (x + y) % 2 == 0 else SHELL
    box(i, 0, 10, 2, 6, 4, tall)
    FLESH, HOOD = (176, 124, 112), (122, 80, 70)
    def head(name, x, y, w, h):
        if name in ('west', 'east'):
            if y == 0 and front(name, x, w) > 0.5: return (16, 14, 18)
            return HOOD if y == 0 else FLESH
        if name == 'up': return HOOD
        return FLESH
    box(i, 18, 0, 2, 2, 2, head)
    def arms(name, x, y, w, h):
        if name in ('up', 'down'):
            tip = y == h - 1
            if x == 1 and tip: return None
            return (214, 166, 150) if tip else FLESH
        if name in ('west', 'east'):
            f = front(name, x, w)
            if y == 1 and f > 0.9: return None
            return (214, 166, 150) if f > 0.9 else shade(FLESH, 0.95)
        return None
    box(i, 18, 6, 3, 0, 4, arms)
    box(i, 18, 12, 0, 3, 4, arms)
    i.save(A / 'textures/entity/ammonite.png')
    return i

# ---- horseshoe crab --------------------------------------------------------------------------------------------
CARA, CARA_EDGE, CARA_HI, UNDER, GILL = (108, 90, 56), (72, 58, 36), (148, 126, 84), (192, 168, 116), (126, 88, 58)
def horseshoe_crab():
    i = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    def shell(name, x, y, w, h):
        corner = lambda fx: fx in (0, w - 1)
        if name == 'up':
            if y == h - 1 and corner(x): return None                              # the front of the horseshoe is rounded
            if x in (0, w - 1) or y == h - 1: return CARA_EDGE
            if y == 0: return shade(CARA, 0.9)
            return CARA_HI if (x + y) % 5 == 0 else CARA
        if name == 'down':
            if y == h - 1 and corner(x): return None
            if x in (0, w - 1) or y == h - 1: return shade(UNDER, 0.9)
            return GILL if 1 < x < w - 2 and y < h - 1 else UNDER
        if name in ('west', 'east'):
            return None if front(name, x, w) > 0.9 else CARA_EDGE
        if name == 'north': return None if corner(x) else CARA_EDGE
        return CARA_EDGE
    box(i, 0, 0, 6, 1, 5, shell)
    def dome(name, x, y, w, h):
        if name == 'up':
            if (x, y) in ((0, 1), (w - 1, 1)): return (34, 30, 24)                 # the compound eyes on the ridges
            if x in (1, 2) and y < h - 1: return CARA_HI if y % 2 == 0 else shade(CARA_HI, 0.9)
            return CARA
        if name == 'down': return GILL
        return shade(CARA, 0.85)
    box(i, 0, 7, 4, 1, 4, dome)
    def back(name, x, y, w, h):
        if name == 'up':
            if x in (0, w - 1): return CARA_EDGE if y % 2 == 0 else shade(CARA_EDGE, 0.8)   # the spines along its edge
            return CARA_HI if x in (1, 2) and y == 1 else CARA
        if name == 'down': return GILL if 0 < x < w - 1 else UNDER
        return CARA_EDGE if x % 2 == 0 else shade(CARA_EDGE, 0.8)
    box(i, 22, 0, 4, 1, 3, back)
    def tail(name, x, y, w, h):
        if name in ('up', 'down'): return shade(CARA_EDGE, 1 - 0.05 * (h - y)) if name == 'up' else shade(UNDER, 0.75)
        if name in ('west', 'east'): return shade(CARA_EDGE, 0.7 + 0.04 * x) if name == 'east' else shade(CARA_EDGE, 0.98 - 0.04 * x)
        return CARA_EDGE
    box(i, 0, 13, 1, 1, 7, tail)
    box(i, 36, 0, 1, 1, 1, lambda n, x, y, w, h: (124, 72, 52) if n != 'down' else (98, 56, 40))
    i.save(A / 'textures/entity/horseshoe_crab.png')
    return i

# ---- the bucket ------------------------------------------------------------------------------------------------
def bucket():
    i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    METAL = [(68, 68, 72), (118, 118, 124), (160, 160, 166), (204, 204, 210)]
    WATER = [(36, 66, 160), (52, 92, 196), (84, 128, 222)]
    # the pail: a rim at rows 5-6, walls narrowing to the base at row 14
    for y in range(5, 15):
        inset = (y - 5) // 4
        x0, x1 = 2 + inset, 13 - inset
        for x in range(x0, x1 + 1):
            edge = x in (x0, x1) or y == 14
            if y in (5, 6):
                c = METAL[3] if y == 5 and x0 < x < x1 else METAL[0] if edge else METAL[2]
                if y == 6 and x0 < x < x1: c = WATER[1] if (x + y) % 3 else WATER[2]     # water just under the rim
            else:
                c = METAL[0] if edge else METAL[2] if x < x0 + 3 else METAL[1] if x > x1 - 3 else (METAL[2] if (x + y) % 5 else METAL[3])
            put(i, x, y, c)
    for x in range(3, 13):
        put(i, x, 7, METAL[1] if x in (3, 12) else shade(METAL[2], 0.9))
    # an ammonite peeking over the rim: its flank, the same pixels as on the animal
    for row in range(6):
        for col in range(6):
            put(i, 5 + col, row, flank(row, col))
    put(i, 11, 3, (176, 124, 112)); put(i, 11, 4, (176, 124, 112)); put(i, 12, 4, (214, 166, 150))  # its arms
    i.save(A / 'textures/item/ammonite_bucket.png')
    js(A / 'items/ammonite_bucket.json', {'model': {'type': 'minecraft:model', 'model': 'dinosaurs:item/ammonite_bucket'}})
    js(A / 'models/item/ammonite_bucket.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'dinosaurs:item/ammonite_bucket'}})
    return i

# ---- particles -------------------------------------------------------------------------------------------------
def shimmer(k):
    """A few faint wavy streaks of brighter air, strongest in the middle."""
    i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    rows = (5, 8, 11) if k == 0 else (6, 10)
    for row in rows:
        for x in range(1, 15):
            y = row + round(math.sin(x * 0.5 + row + k * 1.7) * 0.7)
            a = int(190 * math.sin(math.pi * x / 15) ** 1.5)
            put(i, x, y, (255, 255, 255, a))
            put(i, x, y + 1, (255, 255, 255, a // 3))
    i.save(A / f'textures/particle/shimmer_{k}.png')
    return i

def fog(k):
    """A soft, flat bank of fog: a wide ellipse fading smoothly to nothing, each of the three a little flatter or fuller."""
    n = 32
    i = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    tall = (0.36, 0.44, 0.52)[k]
    for y in range(n):
        for x in range(n):
            dx = (x + 0.5 - n / 2) / (n / 2)
            dy = (y + 0.5 - n * 0.55) / (n / 2) / tall
            r = dx * dx + dy * dy
            if r >= 1: continue
            a = int(160 * (1 - r) ** 2)
            if a > 0: put(i, x, y, (255, 255, 255, a))
    i.save(A / f'textures/particle/fog_{k}.png')
    return i

def particles():
    puffs = [f'dinosaurs:puff_{k}' for k in range(3)]
    js(A / 'particles/ground_fog.json', {'textures': [f'dinosaurs:fog_{k}' for k in range(3)]})
    for k in range(3): fog(k)
    js(A / 'particles/dust_devil.json', {'textures': puffs})
    js(A / 'particles/shimmer.json', {'textures': [f'dinosaurs:shimmer_{k}' for k in range(2)]})
    return [shimmer(k) for k in range(2)]

def main():
    for d in ('textures/entity', 'textures/item', 'textures/particle'): (A / d).mkdir(parents=True, exist_ok=True)
    skins = [rhamphorhynchus(), ammonite(), horseshoe_crab()]
    small = [fish_school(), bucket()] + particles()
    if len(sys.argv) > 1:                                    # a sheet to look at
        sheet = Image.new('RGBA', (64 * 3 + 16 * 2 + 8 + 40, 34), (120, 150, 170, 255))
        for k, s in enumerate(skins): sheet.alpha_composite(s, (k * 66, 0))
        for k, s in enumerate(small): sheet.alpha_composite(s, (200 + (k % 2) * 34, (k // 2) * 17) if k else (200, 0))
        sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save(sys.argv[1])

main()
