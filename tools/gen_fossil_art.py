#!/usr/bin/env python3
"""The far lands and fossil digging: black sand, the smoking vent, fossil blocks in four brushing stages, the five fossil skulls,
the bone brush; their models, block states, loot, recipe and the sea cave chest. Needs Pillow and a built jar (for the vanilla rock).
     python3 tools/gen_fossil_art.py [preview.png]"""
import json, math, pathlib, random, sys, zipfile, io
from PIL import Image
TOP = pathlib.Path(__file__).resolve().parent.parent
ROOT = TOP / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
B = 'dinosaurs:block/'
jar = zipfile.ZipFile(next((TOP / 'build/moddev/artifacts').glob('minecraft-patched-*-merged.jar')))
def vanilla(name): return Image.open(io.BytesIO(jar.read(f'assets/minecraft/textures/block/{name}.png'))).convert('RGBA').crop((0, 0, 16, 16))
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def save(img, name): p = A / f'textures/{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); img.save(p)
def hexa(c): return tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)) + (255,)
def new(w=16, h=16): return Image.new('RGBA', (w, h), (0, 0, 0, 0))
SHEET = []

# ---- black sand: fine dark grains, a few glassy glints ---------------------------------------------------------
def black_sand():
    r = random.Random(61); i = new()
    tones = [hexa(c) for c in ('1f1e22', '29282c', '323136', '3c3a3f', '47454a')]
    for y in range(16):
        for x in range(16):
            v = r.random() * 0.7 + (0.3 if (x * 7 + y * 3) % 5 == 0 else 0)
            i.putpixel((x, y), tones[min(4, int(v * 4.2))])
    for x, y in ((3, 2), (12, 5), (6, 10), (14, 13), (1, 8), (9, 14)):      # glassy bits catch the light
        i.putpixel((x, y), hexa('6b6870')); i.putpixel(((x + 1) % 16, y), hexa('4f4d54'))
    return i
save(black_sand(), 'block/black_sand'); SHEET.append(black_sand())

# ---- the vent: basalt with a glowing crack ---------------------------------------------------------------------
GLOW = {'o': hexa('2a1410'), '1': hexa('8a2a10'), '2': hexa('d2561a'), '3': hexa('f79a2e'), '4': hexa('ffd36a')}
VENT_TOP = '''
................
......o.........
......1o........
.......1o.......
.......21o......
......o232o.....
.....o12432o....
....o123443o....
....o234432o....
.....o23421o....
......o1221o....
.......o21o.....
........o1o.....
.........1......
.........o......
................'''
VENT_SIDE = '''
................
.......o1o......
........2.......
........1.......
.......o........
................
................
................
................
................
................
................
................
................
................
................'''
def glowing(base, rows):
    i = base.copy()
    for y, row in enumerate(rows.strip('\n').split('\n')):
        for x, c in enumerate(row):
            if c != '.': i.putpixel((x, y), GLOW[c])
    return i
vent_top, vent_side = glowing(vanilla('basalt_top'), VENT_TOP), glowing(vanilla('basalt_side'), VENT_SIDE)
save(vent_top, 'block/vent_top'); save(vent_side, 'block/vent_side'); SHEET += [vent_top, vent_side]

# ---- fossils: bone set in the rock, more of it showing at each stage of brushing ---------------------------------
# o = the dark line round a bone, 1-4 = bone from shadow to light. A curved rib and three vertebrae of the spine.
BONES = '''
................
........oooo....
.......o3344o...
......o344oo....
.....o343o......
....o343o..ooo..
....o32o..o344o.
...o342o..o332o.
...o32o..oo21oo.
...o32o.o344o...
...o21o.o321o...
....oo.oo21oo...
......o344o.....
......o321o.....
.......ooo......
................'''
BONE = [hexa(c) for c in ('7a6248', 'a8916c', 'cbb68e', 'e6d7b2')]
def fossil(rock, stage, dust):
    """stage 0 shows a few bits of bone under the dust, stage 3 shows it clean."""
    i = rock.copy(); r = random.Random(77); show = (0.5, 0.68, 0.84, 1.01)[stage]
    for y, row in enumerate(BONES.strip('\n').split('\n')):
        for x, c in enumerate(row):
            if c == '.': continue
            seen = r.random() < show
            base = rock.getpixel((x, y))
            if c == 'o':
                k = 0.62 if seen or stage > 1 else 0.82
                i.putpixel((x, y), tuple(int(v * k) for v in base[:3]) + (255,))
            elif seen:
                i.putpixel((x, y), BONE[int(c) - 1])
            else:       # still under a crust of the rock's own dust, a little paler than the rock
                i.putpixel((x, y), tuple(min(255, int(v * 0.85 + d * 0.15 + 10)) for v, d in zip(base[:3], dust)) + (255,))
    return i
for name, rock, dust in (('fossil_stone', 'stone', (200, 190, 170)), ('fossil_tuff', 'tuff', (210, 205, 185)), ('fossil_terracotta', 'terracotta', (220, 170, 130))):
    for stage in range(4):
        t = fossil(vanilla(rock), stage, dust); save(t, f'block/{name}_{stage}'); SHEET.append(t)
        js(A / f'models/block/{name}_{stage}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{B}{name}_{stage}'}})
    js(A / f'blockstates/{name}.json', {'variants': {f'dusted={k}': {'model': f'{B}{name}_{k * 4 // 12}'} for k in range(12)}})
    js(A / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'{B}{name}_0'}})

for n, model in (('black_sand', {'parent': 'minecraft:block/cube_all', 'textures': {'all': B + 'black_sand'}}),
                 ('vent', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': B + 'vent_top', 'side': B + 'vent_side', 'bottom': 'minecraft:block/basalt_top'}})):
    js(A / f'models/block/{n}.json', model)
    js(A / f'blockstates/{n}.json', {'variants': {'': {'model': B + n}}})
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': B + n}})

# ---- fossil skulls ---------------------------------------------------------------------------------------------
# One 32x32 sheet for all five, two pixels to a model unit. Regions in model units: bone, stained bone, a skull side with its
# holes, a tooth strip, darkness for sockets, a horn, a jaw side with its tooth row.
R = {'bone': (0, 0, 8, 8), 'stain': (8, 0, 16, 8), 'side': (0, 8, 10, 14), 'teeth': (10, 8, 13, 11), 'dark': (13, 8, 16, 11), 'horn': (10, 11, 16, 16), 'jaw': (0, 14, 10, 16)}
FOSSIL = [hexa(c) for c in ('5a4632', '76604a', '927a5c', 'ad9672', 'c4ae88', 'd8c6a0')]      # mineral brown to pale
def skull_sheet():
    i = new(32, 32); r = random.Random(5)
    streak = [r.random() for _ in range(32)]
    def bone(x0, y0, w, h, dark=0):
        """Old bone: an even tone, a lit top edge, a shaded bottom, the grain running across in short dashes, and a few cracks."""
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                v = 4 - dark
                if (x * 3 + y * 7) % 13 == 0 or (x * 5 + y * 2) % 19 == 0: v -= 1          # grain
                if y == y0: v += 1
                if y == y0 + h - 1: v -= 1
                i.putpixel((x, y), FOSSIL[max(0, min(5, v))])
        for k in range(2):                                         # hairline cracks, three pixels on a slant
            x, y = x0 + 2 + (k * 7 + w) % max(1, w - 4), y0 + 2 + k * (h // 3)
            for step in range(3):
                if y + step < y0 + h: i.putpixel((x + step // 2, y + step), FOSSIL[2 - min(1, dark)])
    def hole(cx, cy, rx, ry):
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - rx - 1), int(cx + rx + 2)):
                d = ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2
                if d < 1: i.putpixel((x, y), hexa('1e1712') if d < 0.55 else hexa('33271d'))
                elif d < 1.5 and y < cy: i.putpixel((x, y), FOSSIL[5])     # a lit rim over the hole
                elif d < 1.5: i.putpixel((x, y), FOSSIL[1])
    bone(0, 0, 16, 16); bone(16, 0, 16, 16, 1)
    bone(0, 16, 20, 12)
    hole(4.5, 21, 2.2, 2.6); hole(10.5, 22, 3.6, 2.4); hole(16.5, 20.5, 1.6, 1.4)      # eye, the big opening in front of it, the nostril
    for y in range(16, 22):                                                          # teeth: pale with a brown root
        for x in range(20, 26):
            i.putpixel((x, y), hexa('ece0c0') if y < 20 and x % 2 == 0 else hexa('d2c29c') if y < 20 else hexa('8a7354'))
    for y in range(16, 22):
        for x in range(26, 32): i.putpixel((x, y), hexa('1e1712') if (x + y) % 5 else hexa('2a2018'))
    for y in range(22, 32):                                                          # horn: grooved along its length
        for x in range(20, 32): i.putpixel((x, y), FOSSIL[[1, 2, 3, 2, 4, 2][x % 6] - (1 if y > 28 else 0)])
    bone(0, 28, 20, 4, 1)
    for x in range(1, 20, 2): i.putpixel((x, 28), hexa('ece0c0')); i.putpixel((x, 29), hexa('d2c29c'))      # the jaw's tooth row
    return i
skull_tex = skull_sheet(); save(skull_tex, 'block/fossil_skull'); SHEET.append(skull_tex)

def box(frm, to, look='bone', faces=None, salt=0):
    """A box whose faces take a piece of a region the size of the face (cut down if the region is smaller)."""
    faces = faces or {}; f = {}
    size = {'north': (to[0] - frm[0], to[1] - frm[1]), 'south': (to[0] - frm[0], to[1] - frm[1]), 'east': (to[2] - frm[2], to[1] - frm[1]),
            'west': (to[2] - frm[2], to[1] - frm[1]), 'up': (to[0] - frm[0], to[2] - frm[2]), 'down': (to[0] - frm[0], to[2] - frm[2])}
    for k, (w, h) in size.items():
        x0, y0, x1, y1 = R[faces.get(k, look)]
        w, h = min(w, x1 - x0), min(h, y1 - y0)
        ox = ((salt * 3 + len(k)) % max(1, int(x1 - x0 - w) + 1)) if x1 - x0 > w else 0
        f[k] = {'uv': [x0 + ox, y0, x0 + ox + w, y0 + h], 'texture': '#t'}
    return {'from': list(frm), 'to': list(to), 'faces': f}
SIDE = {'east': 'side', 'west': 'side'}
JAW = {'east': 'jaw', 'west': 'jaw'}
SKULLS = {
    # big head, deep snout, heavy jaw and a row of teeth: snout to the north
    'tyrannosaurus': [box((3, 3, 7), (13, 12, 17), faces=SIDE), box((4, 3, -2), (12, 9, 7), faces=SIDE, salt=1), box((5, 3, -5), (11, 7, -2), 'stain', salt=2),
                      box((3, 0, -4), (5, 2, 15), faces=JAW, salt=3), box((11, 0, -4), (13, 2, 15), faces=JAW, salt=4), box((5, 0, -5), (11, 2, -3), salt=5),
                      box((4, 12, 9), (12, 13, 15), 'stain', salt=6), *[box((x, 2, z), (x + 1, 3, z + 1), 'teeth') for x in (4, 11) for z in range(-3, 6, 2)]],
    # a beak, two long brow horns and a nose horn, and the wide frill behind
    'triceratops': [box((4, 1, 4), (12, 8, 12), faces=SIDE), box((5, 1, -1), (11, 6, 4), 'stain', salt=1), box((6, 0, -3), (10, 4, -1), salt=2),
                    box((6, 6, 0), (10, 8, 2), 'horn'), box((4, 8, 5), (6, 16, 7), 'horn'), box((10, 8, 5), (12, 16, 7), 'horn'),
                    box((1, 4, 12), (15, 15, 14), 'stain', {'north': 'bone', 'south': 'stain'}, salt=3), box((3, 0, 3), (13, 2, 11), salt=4)],
    # long and low like a crocodile's, with a sail-crest bump and a notch near the tip
    'spinosaurus': [box((4, 2, 6), (12, 9, 14), faces=SIDE), box((5, 2, -5), (11, 6, 6), faces=SIDE, salt=1), box((6, 2, -9), (10, 6, -5), 'stain', salt=2),
                    box((7, 6, 0), (9, 8, 6), 'stain', salt=3), box((5, 0, -8), (11, 2, 12), faces=JAW, salt=4),
                    *[box((x, 2, z), (x + 1, 3, z + 1), 'teeth') for x in (5, 10) for z in range(-8, 4, 3)]],
    # small and slender
    'velociraptor': [box((5, 1, 7), (11, 7, 12), faces=SIDE), box((6, 1, 1), (10, 5, 7), faces=SIDE, salt=1), box((6, 0, 1), (10, 1, 11), faces=JAW, salt=2),
                     *[box((x, 0, z), (x + 1, 1, z + 1), 'teeth') for x in (6, 9) for z in (2, 4)]],
    # a long narrow jaw full of teeth, no crest
    'mosasaurus': [box((4, 2, 8), (12, 8, 16), faces=SIDE), box((5, 2, -6), (11, 6, 8), faces=SIDE, salt=1), box((6, 2, -10), (10, 5, -6), 'stain', salt=2),
                   box((5, 0, -9), (11, 2, 14), faces=JAW, salt=3), *[box((x, 2, z), (x + 1, 3, z + 1), 'teeth') for x in (5, 10) for z in range(-9, 8, 2)]],
}
DISPLAY = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.45, 0.45, 0.45]}, 'ground': {'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
           'fixed': {'scale': [0.45, 0.45, 0.45]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.3, 0.3, 0.3]},
           'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.35, 0.35, 0.35]}, 'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.35, 0.35, 0.35]}}
for kind, els in SKULLS.items():
    n = f'{kind}_skull'
    js(A / f'models/block/{n}.json', {'textures': {'t': B + 'fossil_skull', 'particle': B + 'fossil_skull'}, 'elements': els, 'display': DISPLAY})
    js(A / f'blockstates/{n}.json', {'variants': {f'facing={f}': {'model': B + n, **({'y': y} if y else {})} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': B + n}})

# ---- the bone brush --------------------------------------------------------------------------------------------
INK = {k: hexa(v) for k, v in {'k': '2a1a14', '1': '8f7b58', '2': 'b8a278', '3': 'd9c59a', '4': 'efe2bf',
       'h': '6b442b', 'H': '8c5c39', 'J': 'a9744a', 'L': 'c39260', 'f': 'a39270', 'F': 'cdbd98', 'G': 'e6dabb', 'r': '7e2a20', 'R': 'a83c2b'}.items()}
BRUSH = '''
..........kkk...
.........kGFGk..
........kFGFGFk.
.......kGFfFGFk.
......kFGfFfGk..
......kGFfFGk...
.....kRRGFGk....
....kJLRRkk.....
...kHJLJk.......
...khHJk........
..k42kk.........
.k431k..........
k431k...........
k31k............
.kk.............
................'''
def rows_art(rows):
    i = new()
    for y, row in enumerate(rows.strip('\n').split('\n')):
        for x, c in enumerate(row):
            if c != '.': i.putpixel((x, y), INK[c])
    return i
brush = rows_art(BRUSH); save(brush, 'item/bone_brush'); SHEET.append(brush)
js(A / 'models/item/bone_brush.json', {'parent': 'minecraft:item/brush', 'textures': {'layer0': 'dinosaurs:item/bone_brush'}})
js(A / 'items/bone_brush.json', {'model': {'type': 'minecraft:model', 'model': 'dinosaurs:item/bone_brush'}})
js(D / 'recipe/bone_brush.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['S', 'H', 'B'],
    'key': {'S': 'minecraft:string', 'H': 'dinosaurs:dinosaur_hide', 'B': 'minecraft:bone'}, 'result': {'id': 'dinosaurs:bone_brush'}})

# ---- loot ------------------------------------------------------------------------------------------------------
SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
def drops(name, otherwise=None):
    entries = [{'type': 'minecraft:item', 'name': f'dinosaurs:{name}'}]
    if otherwise: entries = [{'type': 'minecraft:alternatives', 'children': [{**entries[0], 'conditions': [SILK]}, {'type': 'minecraft:item', 'name': otherwise}]}]
    js(D / f'loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': entries, 'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        'random_sequence': f'dinosaurs:blocks/{name}'})
drops('black_sand'); drops('vent', 'minecraft:blackstone')
for n, plain in (('fossil_stone', 'minecraft:cobblestone'), ('fossil_tuff', 'minecraft:tuff'), ('fossil_terracotta', 'minecraft:terracotta')): drops(n, plain)
for kind in SKULLS: drops(f'{kind}_skull')
def item(name, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight}
    if hi > 1: e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e
def rolls(lo, hi): return {'type': 'minecraft:uniform', 'min': lo, 'max': hi}
js(D / 'loot_table/chests/sea_cave.json', {'type': 'minecraft:chest', 'pools': [
    {'rolls': rolls(2, 4), 'entries': [item('dinosaurs:ammonite_fossil', 5, 1, 3), item('dinosaurs:fossil_tooth', 5, 1, 3), item('dinosaurs:insect_amber', 2), item('bone', 4, 2, 5),
                                       item('nautilus_shell', 3), item('gold_nugget', 4, 3, 9), item('iron_ingot', 3, 1, 3), item('emerald', 1, 1, 2)]},
    {'rolls': rolls(1, 2), 'entries': [item('dinosaurs:bone_brush', 4), item('spyglass', 2), item('compass', 2), item('name_tag', 3), item('lead', 3), item('dinosaurs:mosasaurus_skull', 1)]},
    {'rolls': 1, 'entries': [item('cooked_cod', 4, 2, 5), item('dried_kelp', 4, 3, 8), item('dinosaurs:cooked_dinosaur_meat', 2, 1, 3)]}]})

if len(sys.argv) > 1:
    sheet = Image.new('RGB', (8 * 130, -(-len(SHEET) // 8) * 130), (139, 139, 139))
    for k, t in enumerate(SHEET): s = 120 / max(t.size); t = t.resize((int(t.width * s), int(t.height * s)), Image.NEAREST); sheet.paste(t, (5 + k % 8 * 130, 5 + k // 8 * 130), t)
    sheet.save(sys.argv[1])
print('ok')
