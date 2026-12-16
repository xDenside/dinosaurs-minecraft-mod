#!/usr/bin/env python3
"""Hatchery and ranch: incubator, heat lamp, fossil lab, paddock gate, hitching post and the dugout canoe's icon.
Textures, block models, block states, item models, loot, recipes and tags. Needs Pillow.
     python3 tools/gen_ranch_art.py [preview.png]
The canoe itself is tools/dinos/canoe.py. Wood is the redwood's (its log, and the mangrove planks it makes), bone the ancient bone's."""
import json, pathlib, random, re, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
B = 'dinosaurs:block/'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def blank(n=16): return Image.new('RGBA', (n, n), (0, 0, 0, 0))
def put(i, x, y, c): i.putpixel((x, y), tuple(c) + (255,))

# ---- textures --------------------------------------------------------------------------------------------------
def coals():
    """Glowing coals: dark lumps with bright cracks between them, hottest at the middle."""
    r = random.Random(21); i = blank(); hot = [(122, 30, 14), (186, 62, 18), (232, 118, 30), (252, 186, 70), (255, 236, 150)]
    lumps = [(3, 3), (10, 2), (6, 8), (13, 9), (2, 12), (9, 13), (14, 14), (1, 6)]
    for y in range(16):
        for x in range(16):
            d = min(min(abs(x - a), 16 - abs(x - a)) + min(abs(y - b), 16 - abs(y - b)) for a, b in lumps)      # to the nearest lump, wrapping round
            heat = 4 - min(4, d) + (1 if abs(x - 7.5) + abs(y - 7.5) < 6 else 0) - (1 if r.random() < 0.2 else 0)
            put(i, x, y, (44, 30, 28) if d >= 3 and r.random() < 0.55 else hot[max(0, min(4, heat))])
    return i

def iron():
    """Dark wrought iron, hammer marks and a little rust."""
    r = random.Random(5); i = blank(); t = [(40, 40, 44), (52, 52, 58), (64, 64, 70), (80, 80, 86)]
    for y in range(16):
        for x in range(16):
            c = t[1 + (r.random() < 0.3) - (r.random() < 0.2)]
            if (x + y * 3) % 7 == 0: c = t[3]
            if r.random() < 0.05: c = (96, 58, 40)
            put(i, x, y, c)
    return i

def brass():
    """Polished brass: bands of light along the metal."""
    r = random.Random(8); i = blank(); t = [(98, 70, 28), (142, 104, 40), (184, 142, 58), (220, 182, 88), (246, 222, 140)]
    for y in range(16):
        for x in range(16):
            band = [1, 2, 3, 4, 3, 2, 2, 1][(x + y // 4) % 8]
            put(i, x, y, t[max(0, band - (r.random() < 0.15))])
    return i

def skull():
    """Old bone, with two dark eye holes and a row of teeth at the front (the top left 6 x 5 corner is the face)."""
    r = random.Random(13); i = blank(); t = [(150, 128, 94), (172, 150, 112), (190, 169, 130), (205, 186, 148), (217, 201, 166)]
    for y in range(16):
        for x in range(16): put(i, x, y, t[2 + (r.random() < 0.3) - (r.random() < 0.3) - (r.random() < 0.08) * 2])
    for x, y in ((1, 1), (1, 2), (2, 1), (2, 2), (4, 1), (4, 2), (5, 1), (5, 2)): put(i, x, y, (44, 34, 28))
    for x, y in ((2, 3), (4, 3)): put(i, x, y, (110, 92, 68))
    for x in range(1, 6): put(i, x, 4, (236, 226, 200) if x % 2 else (96, 80, 60))
    return i

def amber():
    """Honey-coloured amber with a dark insect caught inside."""
    i = blank(); t = [(150, 70, 14), (196, 104, 22), (228, 144, 40), (248, 190, 80)]
    for y in range(16):
        for x in range(16): put(i, x, y, t[min(3, max(0, 1 + (x + y < 10) + (x + y < 5) - (x + y > 22)))])
    for x, y in ((7, 7), (8, 7), (8, 8), (9, 8), (6, 6), (10, 9), (7, 9), (9, 6)): put(i, x, y, (48, 26, 14))
    return i

def rope():
    """Twisted plant-fibre rope: diagonal strands."""
    i = blank(); t = [(92, 74, 46), (128, 104, 66), (160, 134, 88), (184, 160, 110)]
    for y in range(16):
        for x in range(16): put(i, x, y, t[(x + y) % 4 if (x + y) % 4 != 3 else 1])
    return i

CANOE_ICON = [                                          # hand placed: the hull from the side and a little above, a paddle resting in it
    '................',
    '..........pp....',
    '.........pPp....',
    '.........pp.....',
    '........ps......',
    '.e.....s.....e..',
    'eRr...s.....rRe.',
    'RIIrrrsrrrrrIIR.',
    'RIIIIIsIIIIIIIR.',
    'BRiiiiiiiiiiiRB.',
    'BLRRRRRRRRRRRLBd',
    '.BLLBBBLBBBLLBd.',
    '..dBBBBBBBBBBd..',
    '...dddddddddd...',
    '................',
    '................']
ICON = {'e': (198, 154, 108), 'R': (150, 106, 70), 'r': (126, 88, 58), 'I': (176, 132, 90), 'i': (156, 114, 76), 'B': (92, 54, 36), 'L': (118, 72, 48),
        'd': (58, 34, 24), 'p': (150, 108, 68), 'P': (190, 146, 98), 's': (122, 86, 54)}
def canoe_icon():
    i = blank()
    for y, row in enumerate(CANOE_ICON):
        for x, c in enumerate(row):
            if c != '.': put(i, x, y, ICON[c])
    return i

TEX = {'heat_lamp_coals': coals(), 'ranch_iron': iron(), 'lab_brass': brass(), 'lab_skull': skull(), 'lab_amber': amber(), 'ranch_rope': rope()}
for n, t in TEX.items(): t.save(A / f'textures/block/{n}.png')
canoe_icon().save(A / 'textures/item/dugout_canoe.png')

# ---- models ----------------------------------------------------------------------------------------------------
SIDES = ('north', 'south', 'west', 'east', 'up', 'down')
def cube(x, y, z, w, h, d, tex, rot=None, uv=None, skip=(), only=None, seed=0):
    """Each face takes a piece of the texture of its own size, so nothing is stretched. rot = (axis, angle, origin) or None."""
    r = random.Random(seed * 7 + int(x * 31 + y * 17 + z * 13)); faces = {}
    for s in SIDES:
        if s in skip or (only and s not in only): continue
        a, b = (w, h) if s in ('north', 'south') else (d, h) if s in ('west', 'east') else (w, d)
        a, b = min(a, 16), min(b, 16); u, v = uv if uv else (round(r.uniform(0, 16 - a) * 2) / 2, round(r.uniform(0, 16 - b) * 2) / 2)
        u, v = min(u, 16 - a), min(v, 16 - b)
        faces[s] = {'uv': [round(u, 2), round(v, 2), round(u + a, 2), round(v + b, 2)], 'texture': '#' + (tex if isinstance(tex, str) else tex.get(s, tex['all']))}
    e = {'from': [round(v, 3) for v in (x, y, z)], 'to': [round(v, 3) for v in (x + w, y + h, z + d)], 'faces': faces}
    if rot:
        axis, angle, origin = rot; e['rotation'] = {'origin': [round(v, 3) for v in origin], 'axis': axis, 'angle': angle}
    return e
def model(name, parts, tex, **more): js(A / f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': tex, 'elements': parts, **more})
def shifted(parts, dy):
    out = json.loads(json.dumps(parts))
    for e in out:
        e['from'][1] += dy; e['to'][1] += dy
        if 'rotation' in e: e['rotation']['origin'][1] += dy
    return out
WOOD = {'planks': 'minecraft:block/mangrove_planks', 'log': B + 'redwood_log', 'cut': B + 'redwood_log_top', 'bone': B + 'ancient_bone_side', 'bone_top': B + 'ancient_bone_top',
        'iron': B + 'ranch_iron', 'rope': B + 'ranch_rope'}
ITEM = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}, 'ground': {'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
        'fixed': {'scale': [0.5, 0.5, 0.5]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.4, 0.4, 0.4]}}
def item(name, target): js(A / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': target}})

# The incubator: a straw bed in a plank tray, four bone posts, glass on every side and on top. The egg is the egg's own model.
inc = [cube(1, 0, 1, 14, 1, 14, 'planks', skip=('up',)), cube(2, 0.9, 2, 12, 1.2, 12, 'straw', only=('up',), uv=(2, 2))]
for z in (1, 13.5): inc.append(cube(3, 0, z, 10, 3, 1.5, 'planks'))
for x in (1, 13.5): inc.append(cube(x, 0, 3, 1.5, 3, 10, 'planks'))
for x in (1, 13):
    for z in (1, 13): inc.append(cube(x, 0, z, 2, 15, 2, {'all': 'bone', 'up': 'bone_top', 'down': 'bone_top'}, seed=x + z))
for z in (1, 13): inc.append(cube(3, 13, z, 10, 2, 2, 'bone', seed=z))
for x in (1, 13): inc.append(cube(x, 13, 3, 2, 2, 10, 'bone', seed=x + 5))
inc += [cube(3, 3, 1.75, 10, 10, 0, 'glass', only=('north', 'south'), uv=(3, 3)), cube(3, 3, 14.25, 10, 10, 0, 'glass', only=('north', 'south'), uv=(3, 3)),
        cube(1.75, 3, 3, 0, 10, 10, 'glass', only=('west', 'east'), uv=(3, 3)), cube(14.25, 3, 3, 0, 10, 10, 'glass', only=('west', 'east'), uv=(3, 3)),
        cube(3, 14.5, 3, 10, 0, 10, 'glass', only=('up', 'down'), uv=(3, 3))]
inc += [cube(6.5, 15, 7.5, 3, 0.6, 1, 'iron'), cube(6.5, 15, 7.5, 0.6, 1.4, 1, 'iron'), cube(8.9, 15, 7.5, 0.6, 1.4, 1, 'iron')]      # a handle to lift the cover
INC = {**WOOD, 'straw': 'minecraft:block/hay_block_top', 'glass': 'minecraft:block/glass', 'particle': B + 'ancient_bone_side'}
model('incubator', inc, INC)
src = (pathlib.Path(__file__).resolve().parent.parent / 'src/main/java/com/xdenside/dinosaurs/registry/ModBlocks.java').read_text()
loop = re.search(r'for \(DinosaurSpecies species : List\.of\((.*?)\)\) \{', src, re.S).group(1)
EGGS = [name.lower() for name in re.findall(r'Species\.([A-Z_]+)', loop)]          # the order of ModBlocks.EGGS, which the block state counts in
assert len(EGGS) <= 32, 'IncubatorBlock.KINDS is 32'
parts = [{'apply': {'model': B + 'incubator'}}]
for k, kind in enumerate(EGGS):
    for c, stage in enumerate(('', '_cracked', '_hatching')): parts.append({'when': {'egg': str(k + 1), 'cracks': str(c)}, 'apply': {'model': f'{B}{kind}_egg{stage}'}})
js(A / 'blockstates/incubator.json', {'multipart': parts})
item('incubator', B + 'incubator')

# The heat lamp, standing or hung: coals in an iron cage between two bone plates.
def lamp(hanging):
    p = [cube(5, 0, 5, 6, 1, 6, {'all': 'bone', 'up': 'bone_top', 'down': 'bone_top'}), cube(6, 1, 6, 4, 4.5, 4, 'coals', uv=(6, 5))]
    for x in (5, 10):
        for z in (5, 10): p.append(cube(x, 1, z, 1, 5.5, 1, 'iron', seed=x * 3 + z))
    p += [cube(5.5, 3, 5.5, 5, 0.6, 5, 'iron', skip=('up', 'down')), cube(5, 6.5, 5, 6, 1, 6, {'all': 'bone', 'up': 'bone_top', 'down': 'bone_top'}, seed=4),
          cube(6, 7.5, 6, 4, 1, 4, 'iron'), cube(6.5, 8.5, 7.5, 1, 2, 1, 'iron'), cube(8.5, 8.5, 7.5, 1, 2, 1, 'iron'), cube(6.5, 10.5, 7.5, 3, 1, 1, 'iron')]
    if hanging: p = shifted(p, 1) + [cube(7.5, 12.5, 7.5, 1, 3.5, 1, 'iron', seed=9)]
    return p
LAMP = {**WOOD, 'coals': B + 'heat_lamp_coals', 'particle': B + 'heat_lamp_coals'}
model('heat_lamp', lamp(False), LAMP); model('heat_lamp_hanging', lamp(True), LAMP)
js(A / 'blockstates/heat_lamp.json', {'variants': {'hanging=false': {'model': B + 'heat_lamp'}, 'hanging=true': {'model': B + 'heat_lamp_hanging'}}})
item('heat_lamp', B + 'heat_lamp')

# The fossil lab faces north: a plank bench on bone legs, a brass microscope at the back, bone tools at the side.
lab = [cube(0, 11, 0, 16, 3, 16, 'planks'), cube(2, 3, 2, 12, 1, 12, 'planks', seed=2)]
for x in (1, 13):
    for z in (1, 13): lab.append(cube(x, 0, z, 2, 11, 2, {'all': 'bone', 'down': 'bone_top'}, seed=x + z))
lab += [cube(9.5, 14, 10, 4, 1, 4, 'brass', seed=1), cube(12, 15, 11, 1.5, 5.5, 2, 'brass', seed=2), cube(9.5, 17, 10.5, 3, 0.6, 3, 'iron'),
        cube(10, 17.6, 11.5, 2, 5, 2, 'brass', rot=('x', -22.5, (11, 17.6, 12.5)), seed=3), cube(9.75, 22, 12.6, 2.5, 1.5, 2.5, 'iron', rot=('x', -22.5, (11, 17.6, 12.5))),
        cube(10.5, 20, 12, 3, 1, 1, 'brass', seed=4)]
lab += [cube(1.5, 14, 2.5, 5, 0.6, 0.8, 'bone', rot=('y', 22.5, (4, 14.3, 2.9))), cube(0.8, 14, 2.2, 1.2, 1, 1.4, 'straw', rot=('y', 22.5, (4, 14.3, 2.9))),
        cube(1.5, 14, 5.5, 5.5, 0.5, 0.5, 'iron', rot=('y', -22.5, (4.2, 14.25, 5.75))), cube(6, 14, 5.2, 1, 0.8, 1.1, 'iron', rot=('y', -22.5, (4.2, 14.25, 5.75)))]
LAB = {**WOOD, 'brass': B + 'lab_brass', 'straw': 'minecraft:block/hay_block_side', 'skull': B + 'lab_skull', 'amber': B + 'lab_amber', 'bone_block': 'minecraft:block/bone_block_side',
       'coals': B + 'heat_lamp_coals', 'particle': 'minecraft:block/mangrove_planks'}
model('fossil_lab', lab, LAB)
model('fossil_lab_skull', [cube(5.5, 14, 2, 5, 3.5, 4.5, 'skull', uv=(0.5, 0.5), seed=1), cube(6, 14, 1.2, 4, 1.4, 0.8, 'skull', uv=(1, 4)),
                           cube(5, 15, 5, 1, 2, 1.5, 'skull', seed=2), cube(10, 15, 5, 1, 2, 1.5, 'skull', seed=3)], LAB)
model('fossil_lab_amber', [cube(11.5, 14, 2.5, 2.5, 2, 2, 'amber', uv=(5, 5))], LAB)
model('fossil_lab_bone', [cube(1.5, 14, 8.5, 4, 4, 4, {'all': 'bone_block', 'up': 'bone_block_top'})], {**LAB, 'bone_block_top': 'minecraft:block/bone_block_top'})
model('fossil_lab_working', [cube(13.5, 14, 6, 1.5, 1.5, 1.5, 'coals', uv=(7, 7)), cube(13.25, 15.5, 5.75, 2, 0.5, 2, 'iron'), cube(13.75, 16, 6.25, 1, 1.5, 1, 'iron')], LAB)
TURN = {'north': 0, 'east': 90, 'south': 180, 'west': 270}; parts = []
for facing, y in TURN.items():
    use = lambda m: {'model': B + m, **({'y': y} if y else {})}
    parts.append({'when': {'facing': facing}, 'apply': use('fossil_lab')})
    for what in ('skull', 'amber', 'bone', 'working'): parts.append({'when': {'facing': facing, what: 'true'}, 'apply': use('fossil_lab_' + what)})
js(A / 'blockstates/fossil_lab.json', {'multipart': parts})
item('fossil_lab', B + 'fossil_lab')

# The paddock gate faces north and runs along x: the left piece is the western one. Each leaf is a post, three rails and a brace.
GATE = {**WOOD, 'particle': 'minecraft:block/mangrove_planks'}
POST = {'all': 'log', 'up': 'cut', 'down': 'cut'}
def leaf_closed(side):
    """side = 1: the left piece, post at its west end; -1: the right one, mirrored."""
    m = (lambda x, w: x) if side > 0 else (lambda x, w: 16 - x - w)
    p = [cube(m(0, 4), 0, 6, 4, 22, 4, POST, seed=side + 2)]
    for y in (3, 9, 15): p.append(cube(m(4, 12), y, 7, 12, 2, 2, 'planks', seed=y))
    p.append(cube(m(3, 13), 8.5, 7.5, 13, 1.6, 1, 'planks', rot=('z', 45 * side, (10 if side > 0 else 6, 9.5, 8)), seed=7))
    for y in (2.5, 14.5): p.append(cube(m(3.5, 1.2), y, 6.6, 1.2, 3, 2.8, 'rope', seed=int(y)))
    return p
def leaf_open(side):
    """Swung a quarter turn north, away from whoever built it, about the post."""
    m = (lambda x, w: x) if side > 0 else (lambda x, w: 16 - x - w)
    p = [cube(m(0, 4), 0, 6, 4, 22, 4, POST, seed=side + 2)]
    for y in (3, 9, 15): p.append(cube(m(1, 2), y, -14, 2, 2, 20, 'planks', seed=y))
    p.append(cube(m(1.5, 1), 8.5, -12, 1, 1.6, 13, 'planks', rot=('x', -45 * 1, (2 if side > 0 else 14, 9.5, -6)), seed=7))
    p.append(cube(m(0.75, 2.5), 2, -15.5, 2.5, 16, 1.5, 'planks', seed=5))
    for y in (2.5, 14.5): p.append(cube(m(0.6, 2.8), y, 3.5, 2.8, 3, 1.2, 'rope', seed=int(y)))
    return p
middle = [cube(0, y, 7, 16, 2, 2, 'planks', seed=y) for y in (3, 9, 15)] + [cube(6.4, 2, 6.5, 1.6, 16, 3, 'planks', seed=1), cube(8, 2, 6.5, 1.6, 16, 3, 'planks', seed=2),
          cube(7, 11, 5.8, 2, 1, 0.8, 'iron'), cube(7, 11, 9.4, 2, 1, 0.8, 'iron')]
model('paddock_gate_left', leaf_closed(1), GATE); model('paddock_gate_right', leaf_closed(-1), GATE); model('paddock_gate_middle', middle, GATE)
model('paddock_gate_left_open', leaf_open(1), GATE); model('paddock_gate_right_open', leaf_open(-1), GATE); model('paddock_gate_middle_open', [], GATE)
variants = {}
for facing, y in TURN.items():
    for part in ('left', 'middle', 'right'):
        for opened in ('false', 'true'):
            variants[f'facing={facing},open={opened},part={part}'] = {'model': f'{B}paddock_gate_{part}' + ('_open' if opened == 'true' else ''), **({'y': y} if y else {}), 'uvlock': False}
js(A / 'blockstates/paddock_gate.json', {'variants': variants})
def third(e, dx):
    """A third of the size, the three pieces side by side in one block."""
    q = lambda p: [round(8 + (p[0] + dx - 8) / 3, 3), round(p[1] / 3 + 4, 3), round(8 + (p[2] - 8) / 3, 3)]
    e = json.loads(json.dumps(e)); e['from'], e['to'] = q(e['from']), q(e['to'])
    if 'rotation' in e: e['rotation']['origin'] = q(e['rotation']['origin'])
    return e
whole = [third(e, -16) for e in leaf_closed(1)] + [third(e, 0) for e in middle] + [third(e, 16) for e in leaf_closed(-1)]
model('paddock_gate_item', whole, GATE, display={'gui': {'rotation': [20, 200, 0], 'scale': [1.5, 1.5, 1.5]}, 'ground': {'translation': [0, 2, 0], 'scale': [0.7, 0.7, 0.7]},
    'fixed': {'rotation': [0, 180, 0], 'scale': [1.4, 1.4, 1.4]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.8, 0.8, 0.8]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 1, 0], 'scale': [0.9, 0.9, 0.9]}})
item('paddock_gate', B + 'paddock_gate_item')

# The hitching post: a peeled redwood post, two turns of rope and an iron ring on the south side.
post = [cube(5, 0, 5, 6, 15, 6, POST), cube(4.5, 15, 4.5, 7, 1, 7, {'all': 'planks'}, seed=3), cube(4.7, 12, 4.7, 6.6, 1.2, 6.6, 'rope', seed=1), cube(4.7, 3, 4.7, 6.6, 1.2, 6.6, 'rope', seed=2),
        cube(7.5, 10.5, 11, 1, 1, 0.8, 'iron'), cube(6.2, 6.4, 11.6, 0.7, 4, 0.7, 'iron', seed=1), cube(9.1, 6.4, 11.6, 0.7, 4, 0.7, 'iron', seed=2),
        cube(6.2, 6, 11.6, 3.6, 0.7, 0.7, 'iron', seed=3), cube(6.2, 10, 11.6, 3.6, 0.7, 0.7, 'iron', seed=4)]
model('hitching_post', post, {**WOOD, 'particle': B + 'redwood_log'})
js(A / 'blockstates/hitching_post.json', {'variants': {'': {'model': B + 'hitching_post'}}})
item('hitching_post', B + 'hitching_post')

js(A / 'models/item/dugout_canoe.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'dinosaurs:item/dugout_canoe'}})
item('dugout_canoe', 'dinosaurs:item/dugout_canoe')

# ---- data ------------------------------------------------------------------------------------------------------
def one(name, when=None):
    entry = {'type': 'minecraft:item', 'name': f'dinosaurs:{name}'}
    if when: entry['condition'] = {'type': 'minecraft:match_block', 'blocks': f'dinosaurs:{name}', 'state': when}
    js(D / f'loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [entry]}],
                                              'random_sequence': f'dinosaurs:blocks/{name}'})
for n in ('incubator', 'heat_lamp', 'fossil_lab', 'hitching_post'): one(n)
one('paddock_gate', {'part': 'middle'})
def shaped(name, rows, **key): js(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': key, 'pattern': rows, 'result': {'id': f'dinosaurs:{name}'}})
shaped('incubator', ['GGG', 'BHB', 'PPP'], G='minecraft:glass', B='minecraft:bone', H='minecraft:hay_block', P='#minecraft:planks')
shaped('heat_lamp', [' N ', 'BCB', 'NBN'], N='minecraft:iron_nugget', B='minecraft:bone', C='#minecraft:coals')
shaped('fossil_lab', ['CGB', 'PPP', 'B B'], C='minecraft:copper_ingot', G='minecraft:glass_pane', B='minecraft:bone', P='#minecraft:planks')
shaped('paddock_gate', ['LPL', 'LPL'], L='#minecraft:logs', P='#minecraft:planks')
shaped('hitching_post', ['N', 'L', 'L'], N='minecraft:iron_nugget', L='#minecraft:logs')
shaped('dugout_canoe', ['SBS', 'LLL'], S='minecraft:stick', B='minecraft:bone', L='dinosaurs:redwood_log')
js(ROOT / 'data/minecraft/tags/block/wooden_fences.json', {'values': ['dinosaurs:hitching_post']})      # fences join it, and leads tie to it

if len(sys.argv) > 1:
    sheet = Image.new('RGB', ((len(TEX) + 1) * 180, 180), (139, 139, 139))
    for k, t in enumerate([*TEX.values(), canoe_icon()]): sheet.paste(t.resize((160, 160), Image.NEAREST), (10 + k * 180, 10), t.resize((160, 160), Image.NEAREST))
    sheet.save(sys.argv[1])
