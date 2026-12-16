#!/usr/bin/env python3
"""Small life and tracks: the Meganeura and Zalambdalestes skins, the footprint textures, models and blockstate. Needs Pillow.
     python3 tools/gen_life_art.py [preview.png]
The box layout of each skin is the one in client/life/LifeModels.java: change both together."""
import json, math, pathlib, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A = ROOT / 'assets/dinosaurs'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')

def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height: img.putpixel((x, y), tuple(c) if len(c) == 4 else tuple(c) + (255,))

def box(img, u, v, w, h, d, face):
    """Paints one box's skin the way the game lays it out: face(name, x, y, w, h) gives the colour of a pixel of a face."""
    faces = {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
             'east': (u + d + w, v + d, d, h), 'south': (u + d + w + d, v + d, w, h)}
    for name, (x0, y0, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                c = face(name, x, y, fw, fh)
                if c is not None: put(img, x0 + x, y0 + y, c)

def shade(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + tuple(c[3:])

# ---- Meganeura -------------------------------------------------------------------------------------------------
TEAL, DEEP, GLINT, GREEN = (38, 142, 146), (30, 74, 132), (128, 224, 206), (58, 138, 88)
def meganeura():
    i = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    def thorax(name, x, y, w, h):
        if name == 'up': return GLINT if x == w // 2 and y % 2 == 0 else GREEN
        if name == 'down': return shade(GREEN, 0.55)
        return (GREEN if y < h - 1 else shade(GREEN, 0.7)) if (x + y) % 3 else shade(TEAL, 1.1)
    box(i, 0, 0, 3, 3, 4, thorax)
    def head(name, x, y, w, h):
        eye = (20, 92, 84)
        if name in ('west', 'east'): return (150, 236, 214) if (x, y) == (1, 0) else eye      # the big eyes wrap round the sides
        if name == 'up': return eye if y < 2 else GREEN
        if name == 'north': return eye if y == 0 or x in (0, w - 1) else (62, 76, 52) if y == h - 1 else (92, 112, 70)
        return shade(GREEN, 0.6)
    box(i, 0, 8, 4, 3, 3, head)
    # the abdomen runs along z: its side faces are d (7) wide, so rings are the x of those faces
    def rings(first):
        def f(name, x, y, w, h):
            along = x if name in ('west', 'east') else y
            if name in ('north', 'south'): return shade(DEEP, 0.8)
            band = (along + (0 if first else 2)) % 3 == 0
            c = DEEP if band else TEAL
            if name == 'up' and not band and along % 3 == 1: c = GLINT
            if name == 'down': c = shade(c, 0.6)
            if name in ('west', 'east') and y == 1: c = shade(c, 0.8)
            return c
        return f
    box(i, 16, 0, 2, 2, 7, rings(True))
    box(i, 16, 10, 2, 2, 7, rings(False))
    box(i, 36, 0, 1, 1, 2, lambda n, x, y, w, h: (24, 40, 46))
    box(i, 44, 0, 3, 1, 2, lambda n, x, y, w, h: (30, 34, 30))
    # Wings: clear membrane, dark veins along their length, a brown spot near the tip, a faint amber at the root.
    def wing(tip_at_end):
        def f(name, x, y, w, h):
            if name not in ('up', 'down'): return None
            t = x / (w - 1) if tip_at_end else 1 - x / (w - 1)
            if 0.78 < t < 0.92 and y == 0: return (58, 44, 30, 235)
            if y == 0: return (70, 96, 104, 200)                       # the leading edge
            if t < 0.15: return (176, 150, 96, 120)
            if (y == 1 and int(t * 9) % 3 == 0): return (96, 120, 128, 150)
            return (206, 232, 240, 72)
        return f
    for k, (u, v) in enumerate(((0, 20), (0, 23), (0, 26), (0, 29))):
        box(i, u, v, 9, 0, 3, wing(k % 2 == 0))
    i.save(A / 'textures/entity/meganeura.png')
    return i

# ---- Zalambdalestes --------------------------------------------------------------------------------------------
FUR = [(72, 54, 40), (100, 76, 54), (130, 100, 70), (158, 126, 90)]
CREAM, PINK, NOSE = (196, 176, 146), (196, 140, 124), (176, 104, 96)
def zalambdalestes():
    i = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    def fur(x, y, dark=0):
        return FUR[max(0, min(3, 2 - dark + ((x * 5 + y * 3) % 11 == 0) - ((x * 3 + y * 7) % 13 == 0)))]
    def body(name, x, y, w, h):
        if name == 'up': return fur(x, y, 1 if x == 2 else 0)            # a darker line down the spine
        if name == 'down': return CREAM
        if name in ('west', 'east'): return CREAM if y == h - 1 else fur(x, y, 1 if y == 0 else 0)
        return fur(x, y)
    box(i, 0, 0, 5, 4, 8, body)
    def head(name, x, y, w, h):
        if name in ('west', 'east') and (x, y) == (1, 1): return (18, 14, 12)          # a beady eye
        if name in ('west', 'east') and (x, y) == (1, 0): return fur(x, y, 1)
        if name == 'down': return CREAM
        if name in ('west', 'east') and y == h - 1: return CREAM
        return fur(x, y, 1 if name == 'up' else 0)
    box(i, 28, 0, 4, 4, 4, head)
    def snout(name, x, y, w, h):
        if name == 'north': return NOSE if y == 0 else PINK
        if name == 'down': return PINK
        return fur(x, y, 0) if y == 0 or name == 'up' else shade(PINK, 0.9)
    box(i, 46, 0, 2, 2, 3, snout)
    box(i, 46, 6, 2, 2, 0, lambda n, x, y, w, h: PINK if n == 'north' else FUR[2])
    box(i, 50, 6, 2, 2, 0, lambda n, x, y, w, h: PINK if n == 'north' else FUR[2])
    def tail(name, x, y, w, h):
        along = x if name in ('west', 'east') else y
        return shade(PINK, 0.78) if along % 2 else shade(PINK, 0.7)
    box(i, 0, 14, 1, 1, 9, tail)
    box(i, 22, 14, 2, 2, 2, lambda n, x, y, w, h: shade(PINK, 0.85) if y == h - 1 or n in ('down',) else FUR[1])
    i.save(A / 'textures/entity/zalambdalestes.png')
    return i

# ---- tracks ----------------------------------------------------------------------------------------------------
FADE = (1.0, 0.62, 0.34)
def print_mask(cx, cy, s, angle=0.0):
    """A three-toed print of size s (8 = a whole block), toes forward (up the picture): {(x, y): 2 deep, 1 the edge}."""
    ca, sa = math.cos(angle), math.sin(angle)
    def seg(px, py, ax, ay, bx, by):
        dx, dy = bx - ax, by - ay; t = max(0, min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
        return math.hypot(px - ax - t * dx, py - ay - t * dy), t
    toes = []
    for toe in (-40, 0, 40):
        a = math.radians(toe); n = s * (0.9 if toe == 0 else 0.72)
        toes.append((0, 0.05 * s, math.sin(a) * n, 0.05 * s - math.cos(a) * n))
    out = {}
    for y in range(16):
        for x in range(16):
            # into the print's own frame
            px, py = (x + 0.5 - cx) * ca + (y + 0.5 - cy) * sa, -(x + 0.5 - cx) * sa + (y + 0.5 - cy) * ca
            heel = math.hypot(px / 1.15, (py - 0.32 * s) / 1.1) - 0.2 * s
            best = heel
            for ax, ay, bx, by in toes:
                d, t = seg(px, py, ax, ay, bx, by)
                best = min(best, d - s * (0.12 - 0.06 * t))
            if best < -0.35: out[(x, y)] = 2
            elif best < 0.35: out[(x, y)] = 1
    return out

def track(big, age):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    pits = [print_mask(8, 8.5, 8)] if big else [print_mask(5, 11.5, 4, -0.12), print_mask(11, 4.5, 4, 0.12)]
    fade = FADE[age]
    for mask in pits:
        for (x, y), depth in mask.items():
            put(img, x, y, (30, 21, 12, int((215 if depth == 2 else 140) * fade)))
        for (x, y), depth in mask.items():                   # the pushed-up rim catches the light on the far side
            if depth == 2 and (x, y - 1) not in mask and age == 0: put(img, x, y - 1, (238, 226, 200, 34))
    img.save(A / f'textures/block/track_{"big" if big else "small"}_{age}.png')
    return img

def track_models():
    states = {}
    for big in (True, False):
        for age in range(3):
            name = f'track_{"big" if big else "small"}_{age}'
            js(A / f'models/block/{name}.json', {
                'ambientocclusion': False,
                'textures': {'p': f'dinosaurs:block/{name}', 'particle': f'dinosaurs:block/{name}'},
                'elements': [{'from': [0, 0.1, 0], 'to': [16, 0.1, 16], 'shade_direction_override': 'up',
                              'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#p'}}}]})
            for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
                v = {'model': f'dinosaurs:block/{name}'}
                if y: v['y'] = y
                states[f'age={age},big={"true" if big else "false"},facing={facing}'] = v
    js(A / 'blockstates/track.json', {'variants': states})

def main():
    (A / 'textures/entity').mkdir(parents=True, exist_ok=True)
    m, z = meganeura(), zalambdalestes()
    prints = [track(big, age) for big in (True, False) for age in range(3)]
    track_models()
    if len(sys.argv) > 1:                                    # a sheet to look at: both skins and every track over grass and sand
        sheet = Image.new('RGBA', (64 * 2 + 16 * 6 + 20, 64), (120, 120, 120, 255))
        sheet.alpha_composite(m, (0, 0)); sheet.alpha_composite(z, (64, 0))
        for k, p in enumerate(prints):
            for row, ground in enumerate(((92, 132, 60, 255), (214, 196, 148, 255))):
                tile = Image.new('RGBA', (16, 16), ground); tile.alpha_composite(p); sheet.alpha_composite(tile, (130 + k * 16, 2 + row * 18))
        sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save(sys.argv[1])

main()
