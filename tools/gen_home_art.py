#!/usr/bin/env python3
"""Feeding trough and nest bed: textures, block models, item models, loot and recipes. Needs Pillow.
     python3 tools/gen_home_art.py [preview.png]"""
import json, math, pathlib, random, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
B = 'dinosaurs:block/'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def blank(): return Image.new('RGBA', (16, 16), (0, 0, 0, 0))
def save(img, name): img.save(A / f'textures/block/{name}.png')

# ---- textures --------------------------------------------------------------------------------------------------
def carved():
    """Inside of the log: pale wood, with the marks of the tool that hollowed it."""
    r = random.Random(4); i = blank(); tones = [(112, 78, 54), (132, 94, 66), (150, 110, 78), (166, 126, 92)]
    rows = [r.random() for _ in range(16)]
    for y in range(16):
        for x in range(16): i.putpixel((x, y), tones[min(3, int((rows[y] * 0.62 + rows[(y + 5) % 16] * 0.12 + r.random() * 0.26) * 4))] + (255,))
    for x, y, n in ((2, 3, 4), (9, 1, 3), (6, 7, 5), (12, 9, 3), (1, 11, 4), (8, 13, 5)):
        for k in range(n): i.putpixel(((x + k) % 16, y), (94, 64, 44, 255)); i.putpixel(((x + k) % 16, y + 1), (178, 138, 102, 255))
    return i

def greens():
    r = random.Random(12); i = blank(); base = [(46, 68, 34), (56, 82, 38), (66, 94, 44)]; leaf = [(88, 122, 54), (104, 142, 62), (124, 160, 74), (148, 178, 92), (92, 116, 60)]
    for y in range(16):
        for x in range(16): i.putpixel((x, y), r.choice(base) + (255,))
    for _ in range(20):                                     # fronds lying over each other, light along the rib
        x, y, a = r.uniform(0, 16), r.uniform(0, 16), r.uniform(0, 6.28); c = r.choice(leaf); dx, dy = math.cos(a), math.sin(a)
        for k in range(r.randint(4, 7)):
            px, py = x + dx * k, y + dy * k; i.putpixel((int(px) % 16, int(py) % 16), c + (255,))
            if k % 2: i.putpixel((int(px - dy) % 16, int(py + dx) % 16), tuple(int(v * 0.82) for v in c) + (255,))
    for x, y in ((4, 5), (11, 10), (13, 3)): i.putpixel((x, y), (186, 62, 48, 255)); i.putpixel((x + 1, y), (150, 42, 38, 255))       # a few berries
    return i

def meat():
    r = random.Random(9); i = blank()
    for y in range(16):
        for x in range(16): i.putpixel((x, y), (70, 26, 26, 255))
    for k, (x, y, w, h) in enumerate(((0, 0, 7, 6), (8, 1, 7, 5), (2, 7, 6, 6), (9, 7, 7, 5), (0, 13, 7, 3), (8, 13, 8, 3))):           # cuts side by side
        a, b, c = [((168, 62, 56), (146, 48, 46), (204, 108, 92)), ((178, 70, 60), (152, 54, 50), (214, 120, 100))][k % 2]
        for v in range(h):
            for u in range(w):
                if (u in (0, w - 1)) and (v in (0, h - 1)): continue
                i.putpixel(((x + u) % 16, (y + v) % 16), (c if v == 0 or u == 0 else b if r.random() < 0.3 or v == h - 1 else a) + (255,))
        for t in range(2, w - 2): i.putpixel(((x + t) % 16, (y + 1 + (t * 2) % max(1, h - 2)) % 16), (226, 178, 158, 255))      # fat
        i.putpixel((x + w - 2, y + 1), (236, 226, 200, 255))
    return i

def patchwork():
    """A blanket of four hides sewn together."""
    r = random.Random(31); i = blank()
    hides = [[(104, 98, 72), (120, 114, 86), (136, 130, 100)], [(134, 74, 46), (154, 90, 56), (174, 108, 70)], [(150, 122, 82), (170, 142, 98), (188, 160, 114)], [(78, 92, 78), (94, 108, 90), (110, 126, 104)]]
    for y in range(16):
        for x in range(16):
            h = hides[(x > 7) + 2 * (y > 7)]; scale = ((x + (y // 2 % 2)) % 3 == 0) and y % 2 == 0
            i.putpixel((x, y), (h[0] if scale or r.random() < 0.12 else h[2] if r.random() < 0.22 else h[1]) + (255,))
    for k in range(16):                                     # sewn edge to edge, with a stitch now and then
        for x, y in ((7, k), (k, 7)): i.putpixel((x, y), (70, 52, 40, 255))
    for k in (1, 4, 10, 13):
        for x, y in ((6, k), (7, k), (8, k), (k, 6), (k, 7), (k, 8)): i.putpixel((x, y), (190, 170, 130, 255))
    return i

def pillow():
    r = random.Random(6); i = blank(); t = [(196, 182, 146), (212, 198, 162), (226, 214, 180)]
    for y in range(16):
        for x in range(16): i.putpixel((x, y), (t[2] if (x // 2 + y // 2) % 2 else t[1] if r.random() < 0.8 else t[0]) + (255,))
    for x in range(16):
        for y in (0, 15): i.putpixel((x, y), (158, 60, 42, 255) if x % 2 else (126, 44, 34, 255))
    return i
TEX = {'trough_inside': carved(), 'trough_greens': greens(), 'trough_meat': meat(), 'nest_bed_hides': patchwork(), 'nest_bed_pillow': pillow()}
for n, t in TEX.items(): save(t, n)

# ---- models ----------------------------------------------------------------------------------------------------
SIDES = ('north', 'south', 'west', 'east', 'up', 'down')
def cube(x, y, z, w, h, d, tex, yaw=0.0, tip=0.0, seed=0, uv=None, skip=()):
    """Each face takes a piece of the texture of its own size, so nothing is stretched. tex: one name, or one for each side."""
    r = random.Random(seed * 7 + int(x * 31 + y * 17 + z * 13)); faces = {}
    for s in SIDES:
        if s in skip: continue
        a, b = (w, h) if s in ('north', 'south') else (d, h) if s in ('west', 'east') else (w, d)
        a, b = min(a, 16), min(b, 16); u, v = (uv[0], uv[1]) if uv else (round(r.uniform(0, 16 - a) * 2) / 2, round(r.uniform(0, 16 - b) * 2) / 2)
        u, v = min(u, 16 - a), min(v, 16 - b)
        faces[s] = {'uv': [round(u, 2), round(v, 2), round(u + a, 2), round(v + b, 2)], 'texture': '#' + (tex if isinstance(tex, str) else tex.get(s, tex['all']))}
    e = {'from': [round(v, 3) for v in (x, y, z)], 'to': [round(v, 3) for v in (x + w, y + h, z + d)], 'faces': faces}
    if yaw or tip: e['rotation'] = {'origin': [round(x + w / 2, 2), round(y + h / 2, 2), round(z + d / 2, 2)], 'x': 0, 'y': round(yaw, 2), 'z': round(tip, 2)}
    return e
def model(name, parts, tex, **more): js(A / f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': tex, 'elements': parts, **more})

# The trough lies along x: half a redwood log on two forked feet.
def turned(e):
    """Bark runs along the log."""
    for s in ('north', 'south', 'up', 'down'):
        if s in e['faces']:
            f = e['faces'][s]; w = e['to'][0] - e['from'][0]; b = (e['to'][1] - e['from'][1]) if s in ('north', 'south') else (e['to'][2] - e['from'][2])
            f['uv'] = [0, 0, round(min(16, b), 2), round(min(16, w), 2)]; f['rotation'] = 90
    return e
BARK = {'all': 'bark', 'west': 'cut', 'east': 'cut'}
body = [turned(cube(0, 2, 4, 16, 2, 8, BARK)), turned(cube(0, 3, 2, 16, 4, 2, BARK)), turned(cube(0, 3, 12, 16, 4, 2, BARK)), turned(cube(0, 6, 1, 16, 4, 2, BARK)), turned(cube(0, 6, 13, 16, 4, 2, BARK)),
        cube(0, 3.02, 3.98, 16, 1, 8.04, 'inside', skip=('down', 'west', 'east')), cube(0, 4, 3.5, 16, 3, 0.52, 'inside', skip=('down', 'west', 'east', 'north')), cube(0, 4, 11.98, 16, 3, 0.52, 'inside', skip=('down', 'west', 'east', 'south')),
        cube(0, 6.9, 2.5, 16, 3.06, 0.52, 'inside', skip=('down', 'west', 'east', 'north')), cube(0, 6.9, 12.98, 16, 3.06, 0.52, 'inside', skip=('down', 'west', 'east', 'south'))]
def end(x):
    foot = x + 0.6 if x < 8 else x - 0.1
    return [cube(x, 3.5, 3.6, 1.5, 5.4, 8.8, {'all': 'inside', 'west': 'cut', 'east': 'cut'}), cube(foot, 0, 2.2, 1.6, 4.4, 1.6, 'twig', 0, 0, 3), cube(foot, 0, 12.2, 1.6, 4.4, 1.6, 'twig', 0, 0, 4), cube(foot + 0.2, 1.2, 3.4, 1.2, 1.2, 9.2, 'twig', seed=5)]
WOODEN = {'bark': B + 'redwood_log', 'cut': B + 'redwood_log_top', 'inside': B + 'trough_inside', 'twig': B + 'nest_twig', 'particle': B + 'redwood_log'}
model('trough', body, WOODEN); model('trough_before', end(0), WOODEN); model('trough_after', end(14.5), WOODEN)
def filling(n, what):
    r = random.Random(n * 5); top = (5.2, 7.1, 8.9)[n - 1]; wide = (8, 8.9, 9.9)[n - 1]
    parts = [cube(0.02, 3.9, 8 - wide / 2, 15.96, top - 3.9, wide, 'food', uv=(0, 0), skip=('down', 'west', 'east'))]
    for k in range(5 if what == 'greens' else 4):           # some of it sticks out
        x, z = 2 + k * 2.9 + r.uniform(-0.4, 0.4), 8 + (-1) ** k * r.uniform(0.6, wide / 2 - 2.2)
        if what == 'greens':
            face = {'uv': [0, 2, 16, 16], 'texture': '#sprig'}
            for yaw in (45, -45): parts.append({'from': [round(x - 3, 2), round(top - 1, 2), round(z, 2)], 'to': [round(x + 3, 2), round(top + 3.6, 2), round(z, 2)], 'shade_direction_override': 'up',
                'rotation': {'origin': [round(x, 2), round(top, 2), round(z, 2)], 'axis': 'y', 'angle': yaw}, 'faces': {'north': face, 'south': face}})
        else:
            parts.append(cube(x - 1.6, top - 0.5, z - 1.3, 3.4, 1.3, 2.6, 'food', r.uniform(-30, 30), r.uniform(-7, 7), seed=k))
            if k % 2: parts.append(cube(x + 1.2, top + 0.1, z - 0.4, 3, 0.8, 0.8, 'bone', r.uniform(-40, 40), seed=k))
    return parts
for n in (1, 2, 3):
    model(f'trough_greens_{n}', filling(n, 'greens'), {'food': B + 'trough_greens', 'sprig': B + 'giant_fern', 'particle': B + 'trough_greens'})
    model(f'trough_meat_{n}', filling(n, 'meat'), {'food': B + 'trough_meat', 'bone': B + 'ancient_bone_side', 'particle': B + 'trough_meat'})
parts = []
for axis, y in (('x', 0), ('z', 90)):                       # a turn of 90 brings west to the north
    use = lambda m: {'model': B + m, **({'y': y} if y else {})}
    parts.append({'when': {'axis': axis}, 'apply': use('trough')})
    for side in ('before', 'after'): parts.append({'when': {'axis': axis, side: 'false'}, 'apply': use('trough_' + side)})
    for what, flag in (('greens', 'false'), ('meat', 'true')):
        for n in (1, 2, 3): parts.append({'when': {'axis': axis, 'meat': flag, 'fill': str(n)}, 'apply': use(f'trough_{what}_{n}')})
js(A / 'blockstates/trough.json', {'multipart': parts})
model('trough_item', body + end(0) + end(14.5) + filling(2, 'greens'), {**WOODEN, 'food': B + 'trough_greens', 'sprig': B + 'giant_fern'})
js(A / 'items/trough.json', {'model': {'type': 'minecraft:model', 'model': B + 'trough_item'}})

# The nest bed points north: the foot is the southern block. cz = where the middle of this half is, seen from the whole nest.
MUD = {'mud': B + 'nest_mud', 'litter': B + 'nest_litter', 'twig': B + 'nest_twig', 'frond': B + 'giant_fern', 'hides': B + 'nest_bed_hides', 'pillow': B + 'nest_bed_pillow', 'particle': B + 'nest_mud'}
def lump(x, z, w, d, h, yaw, k, r): return cube(x - w / 2, -0.1 - k * 0.011, z - d / 2, w, h, d, 'mud', yaw, seed=k)
def twig(x, z, l, y, yaw, tip, k): return cube(x - l / 2, y, z - 0.45, l, 0.9, 0.9, 'twig', yaw, tip, seed=90 + k)
def leaf(x, y, z, l, yaw, dip, k):
    face = {'uv': [8 * (k % 2), 6, 8 * (k % 2) + 8, 15], 'texture': '#frond'}
    return {'from': [round(x - 2.4, 2), round(y, 2), round(z, 2)], 'to': [round(x + 2.4, 2), round(y, 2), round(z + l, 2)], 'shade_direction_override': 'up',
            'rotation': {'origin': [round(x, 2), round(y, 2), round(z, 2)], 'x': dip, 'y': round(yaw, 1), 'z': 0}, 'faces': {'up': face, 'down': face}}
def floor(part):
    out = [cube(0, 0, 0, 16, 3.1, 16, 'litter', uv=(0, 0), skip=('down', 'north', 'south', 'west', 'east'))]
    if part == 'head': out += [cube(2.6, 3.0, 2.2, 10.8, 2.3, 5.2, 'pillow', 2, seed=1), cube(1.6, 3.05, 8.5, 12.8, 1.5, 7.5, 'hides', uv=(1.6, 8.5), skip=('south',)), cube(1.2, 3.2, 8.0, 13.6, 2.0, 2.2, 'fold', seed=2)]
    else: out += [cube(1.6, 3.05, 0, 12.8, 1.5, 12.4, 'hides', uv=(1.6, 0), skip=('north',))]
    return out
def across(part):
    """The wall at the head or at the foot."""
    r = random.Random(3 if part == 'head' else 8); s = -1 if part == 'head' else 1; z = 8 + s * 7.4; out = []
    for k in range(4): out.append(lump(2 + k * 4, z + s * r.uniform(-0.3, 0.5), 5.3, r.uniform(4.4, 5.4), r.uniform(5.6, 7.6) + (0.8 if part == 'head' else 0), r.uniform(-9, 9), k, r))
    for k in range(3): out.append(lump(3 + k * 5, z + s * 3.1, 6, 3.6, r.uniform(1.8, 3.2), r.uniform(-12, 12), 10 + k, r))
    out += [twig(5, z, 9, 6.1, 12, 6, 1), twig(11, z + s * 0.6, 8, 6.6, -16, -8, 2)]
    for k, x in enumerate((2.5, 8, 13.4)): out.append(leaf(x, 7.2 + k * 0.12, z, 7, (180 if s < 0 else 0) + r.uniform(-24, 24), 17, k))
    return out
def along(part, side):
    """The wall at the left or at the right of the sleeper, with its corner."""
    r = random.Random({'head': 1, 'foot': 2}[part] * 10 + (side == 'left')); s = -1 if side == 'left' else 1; x = 8 + s * 7.6; out = []; far = -1 if part == 'head' else 1
    for k in range(4): out.append(lump(x + s * r.uniform(-0.3, 0.5), 2 + k * 4, r.uniform(4.2, 5.2), 5.3, r.uniform(5.2, 7.2), r.uniform(-9, 9), 20 + k, r))
    for k in range(3): out.append(lump(x + s * 3.1, 3 + k * 5, 3.6, 6, r.uniform(1.6, 3.0), r.uniform(-12, 12), 30 + k, r))
    out += [lump(x + s * 0.2, 8 + far * 7.2, 5.6, 5.6, 7.1, 45, 40, r), lump(x + s * 2.2, 8 + far * 9.4, 4.6, 4.6, 2.6, 40, 41, r)]
    out += [twig(x, 5 + far, 9, 5.7, 80, 6, 3 + (side == 'left')), twig(x + s * 0.5, 11, 8, 6.2, 104, -7, 5)]
    for k, z in enumerate((3.5, 12)): out.append(leaf(x, 6.9 + k * 0.12, z, 7, s * 90 + r.uniform(-24, 24), 17, k + 1))
    return out
MUD['fold'] = B + 'nest_bed_hides'
TURN = {'north': 0, 'east': 90, 'south': 180, 'west': 270}; parts = []
for part in ('head', 'foot'):
    model(f'nest_bed_{part}', floor(part) + across(part), MUD)
    for side in ('left', 'right'): model(f'nest_bed_{part}_{side}', along(part, side), MUD)
    for facing, y in TURN.items():
        use = lambda m: {'model': B + m, **({'y': y} if y else {})}
        parts.append({'when': {'facing': facing, 'part': part}, 'apply': use(f'nest_bed_{part}')})
        for side in ('left', 'right'): parts.append({'when': {'facing': facing, 'part': part, side: 'false'}, 'apply': use(f'nest_bed_{part}_{side}')})
js(A / 'blockstates/nest_bed.json', {'multipart': parts})
def small(e, dz):
    """Half the size, with both halves inside one block."""
    q = lambda p: [round(8 + (p[0] - 8) * 0.5, 3), round(p[1] * 0.5 + 4, 3), round(8 + (p[2] + dz - 8) * 0.5, 3)]
    e = json.loads(json.dumps(e)); e['from'], e['to'] = q(e['from']), q(e['to'])
    if 'rotation' in e: e['rotation']['origin'] = q(e['rotation']['origin'])
    return e
whole = [small(e, dz) for part, dz in (('head', -8), ('foot', 8)) for e in floor(part) + across(part) + along(part, 'left') + along(part, 'right')]
model('nest_bed_item', whole, MUD, display={'gui': {'rotation': [34, 135, 0], 'translation': [0, 1, 0], 'scale': [0.84, 0.84, 0.84]}, 'ground': {'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]}, 'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -4], 'scale': [0.8, 0.8, 0.8]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.45, 0.45, 0.45]}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]}})
js(A / 'items/nest_bed.json', {'model': {'type': 'minecraft:model', 'model': B + 'nest_bed_item'}})

# ---- data ------------------------------------------------------------------------------------------------------
js(D / 'loot_table/blocks/nest_bed.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': 'dinosaurs:nest_bed',
    'condition': {'type': 'minecraft:match_block', 'blocks': 'dinosaurs:nest_bed', 'state': {'part': 'head'}}}]}], 'random_sequence': 'dinosaurs:blocks/nest_bed'})
js(D / 'tags/item/nest_lining.json', {'values': ['dinosaurs:cycad', 'dinosaurs:horsetail', 'dinosaurs:giant_fern', 'dinosaurs:giant_leaf', 'minecraft:fern', 'minecraft:large_fern', '#minecraft:leaves']})
def shaped(name, rows, count=1, of=None, **key): js(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': key, 'pattern': rows, 'result': {'id': of or f'dinosaurs:{name}', **({'count': count} if count > 1 else {})}})
shaped('nest_bed', ['HHH', 'LLL', 'SSS'], H='dinosaurs:dinosaur_hide', L='#dinosaurs:nest_lining', S='minecraft:stick')
shaped('trough', ['L L', 'LLL'], L='#minecraft:logs')
shaped('name_tag_from_hide', [' S', 'H '], of='minecraft:name_tag', H='dinosaurs:dinosaur_hide', S='minecraft:string')

if len(sys.argv) > 1:
    sheet = Image.new('RGB', (len(TEX) * 180, 180), (139, 139, 139))
    for k, t in enumerate(TEX.values()): sheet.paste(t.resize((160, 160), Image.NEAREST), (10 + k * 180, 10))
    sheet.save(sys.argv[1])
