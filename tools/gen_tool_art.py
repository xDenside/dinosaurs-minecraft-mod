#!/usr/bin/env python3
"""First tools, hide clothes, leaf hat, the second tier (plate shield, tooth axe, fur coat) and the heat-and-cold pictures: textures, models, recipes and tags. Needs Pillow.
     python3 tools/gen_tool_art.py [preview.png]"""
import json, math, pathlib, random, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
I = 'dinosaurs:item/'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def save(img, name): p = A / f'textures/{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); img.save(p)
def hexa(c): return tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)) + (255,)
INK = {k: hexa(v) for k, v in {
    'k': '2a1a14', 'K': '1c1b1f',                                                       # outlines
    '1': '8f7b58', '2': 'b8a278', '3': 'd9c59a', '4': 'efe2bf',                         # bone
    'a': '2f2c31', 'b': '474349', 'c': '656067', 'd': '918b8c',                         # claw
    'w': '5a3a24', 'W': '7d5433', 'X': '9c6f45',                                        # wood
    'h': '6b442b', 'H': '8c5c39', 'J': 'a9744a', 'L': 'c39260',                         # tanned hide
    'r': '7e2a20', 'R': 'a83c2b', 't': '1f4b5c', 'T': '2c6878',                         # the colours of the saddles
    'f': 'a39270', 'F': 'cdbd98', 'G': 'e6dabb'}.items()}                              # fur and string
def art(rows, mirror=False):
    rows = [r for r in rows.strip('\n').split('\n')]; i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        row = row + row[::-1] if mirror else row
        assert len(row) == 16, (len(row), row)
        for x, c in enumerate(row):
            if c != '.': i.putpixel((x, y), INK[c])
    return i

TEX = {}
TEX['dinosaur_claw'] = art('''
................
..kkkk..........
.k33bbkk........
.k32bcbbkk......
.k21bcccbbk.....
..kaabcdcbbk....
...kkabcdcbbk...
.....kabcdcbk...
......kabcdcbk..
.......kabcdbk..
........kabcbk..
.........kabbk..
.........kabk...
..........kbk...
..........kk....
................''')
TEX['claw_knife'] = art('''
.............kk.
............kck.
...........kcdk.
..........kbcdk.
.........kabdck.
.........kabcdk.
........kabcdk..
........kabcdk..
.......kkabck...
......kLkabk....
.....kRJLkk.....
....k3RrRk......
...k432kk.......
..k432k.........
..k32k..........
...kk...........''')
TEX['bone_whistle'] = art('''
................
...........kkk..
..........k443k.
.........k44332k
........k433k2k.
.......k443k2k..
......k443321k..
.....kRR3k2k....
....krRRR1k.....
...k44rRrk......
..k443k1kRk.....
..k4332k.kRk....
..k332k..k3bk...
...kkk...kabk...
..........kk....
................''')
TEX['sling'] = art('''
................
..FF............
.F..F.......FF..
.F..G........F..
..FG........Gf..
..Gf........F...
...F.......Gf...
...Gf......F....
....F.....Gf....
....Gf....F.....
.....kkkkkk.....
....kLJJJHHk....
...kLJRRRRHhk...
....kJJHHHhk....
.....kkkkkk.....
................''')
TEX['sling_swinging'] = art('''
...........kkk..
..........kcdck.
.........kkbdcLk
.........kJLJJHk
.........GkHHHhk
........GfFkkkk.
.......Gf.Ff....
......Gf.Ff.....
.....Gf.Ff......
....Gf.Ff.......
...Gf.Ff........
..GfFGf.........
..GFGf..........
.FfFf...........
.FFf............
................''')
TEX['hide_hood'] = art('''
........
.....kkk
....kJLL
...kJLLJ
..kJLJJJ
..kJJJHH
..kJHkkk
..kGk...
..kFk...
..kGk...
..kFGk..
..kHFGkk
...kHFGF
....kkkk
........
........''', True)
TEX['hide_coat'] = art('''
........
..kkk...
.kJJLkkk
kJLJJGFG
kJJJJJFG
kJHkJJJG
kHHkJJLJ
kHhkJJJG
kGFkJLJJ
.kkkTGTG
...kRRRR
...kJJJG
...kJHJJ
...kGFGF
...kkkkk
........''', True)
TEX['hide_trousers'] = art('''
........
...kkkkk
...kRTRT
...kJJJG
...kJLJJ
...kJLJJ
...kJJJk
...kJJHk
...kJLHk
...kGFhk
...kJJHk
...kJHHk
...kJHhk
...kGFGk
...kkkkk
........''', True)
TEX['hide_boots'] = art('''
........
........
........
........
.kkkkk..
.kGFGFk.
.kFGFGk.
.kJLJHk.
.kJJJHk.
.kJRRRk.
.kJJHHk.
kJLJHHk.
kJJJHhk.
khhhhhk.
.kkkkk..
........''', True)

def spear(size, hand):
    """Up to the right as an icon; the one for the hand is longer and leans the other way."""
    i = Image.new('RGBA', (size, size), (0, 0, 0, 0)); n = size - 1
    head = art('''
.............kkk
...........kk44k
..........k4443k
.........k4433k.
.......kkk433kk.
.......k443332k.
.......kk4321k..
........k321kk..
........kR1k....
................
................
................
................
................
................
................''')
    last = 8 if size == 16 else 24
    for x in range(last + 1):
        y = n - x
        for px, c in ((x, 'X' if x % 3 else 'W'), (x - 1, 'k'), (x + 1, 'w')):
            if 0 <= px < size: i.putpixel((px, y), INK[c])
        if x and y + 1 <= n: i.putpixel((x, y + 1), INK['k'])
    grip = range(last - 3, last + 1) if size == 16 else [*range(10, 15), *range(last - 3, last + 1)]
    for x in grip:
        i.putpixel((x, n - x), INK['R' if x % 2 else 'J'])
        if x + 1 < size: i.putpixel((x + 1, n - x), INK['r' if x % 2 else 'h'])
    i.alpha_composite(head.crop((7, 0, 16, 9)), (size - 9, 0))
    return i.transpose(Image.FLIP_LEFT_RIGHT) if hand else i
TEX['bone_spear'] = spear(16, False); TEX['bone_spear_in_hand'] = spear(32, True)
for n, t in TEX.items(): save(t, 'item/' + n)

# ---- clothes on the body ---------------------------------------------------------------------------------------
def hide(r, shade=0):
    """Patches of warm hide with a few scales in it."""
    tones = [hexa(c) for c in ('5c3a25', '6f472d', '835536', '966441', 'a9744c')]
    grain = [[r.random() for _ in range(40)] for _ in range(40)]
    def at(x, y):
        soft = (grain[y // 2 % 40][x // 2 % 40] * 2 + grain[y % 40][x % 40]) / 3
        return tones[max(0, min(4, int(1 + soft * 3.4) - shade))]
    return at
def part(img, r, x0, y0, w, h, d, paint, rows=None, shade=0):
    """The six sides of a box laid out the way armour textures are. paint(side, x, y, colour) -> colour, or nothing for a hole."""
    skin = hide(r, shade)
    for side, u, v, a, b in (('top', x0 + d, y0, w, d), ('bottom', x0 + d + w, y0, w, d), ('right', x0, y0 + d, d, h), ('front', x0 + d, y0 + d, w, h), ('left', x0 + d + w, y0 + d, d, h), ('back', x0 + 2 * d + w, y0 + d, w, h)):
        for y in range(b):
            for x in range(a):
                if rows and (side == 'top' and 0 not in rows or side == 'bottom' and h - 1 not in rows or side not in ('top', 'bottom') and y not in rows): continue
                c = skin(u + x, v + y)
                if side not in ('top', 'bottom') and (x in (0, a - 1)): c = tuple(int(q * 0.86) for q in c[:3]) + (255,)
                c = paint(side, x, y, c)
                if c: img.putpixel((u + x, v + y), c)
def fur(x, y): return INK['GFGfF'[(x * 3 + y * 2) % 5]]
def band(x, y): return INK[('TGTt' if y == 0 else 'RRrR')[x % 4]]
outer, legs = (Image.new('RGBA', (64, 32), (0, 0, 0, 0)) for _ in range(2)); r = random.Random(17)
def hood(side, x, y, c):
    if side == 'bottom': return None
    if side == 'front':
        if y > 1 and y < 7 and 0 < x < 7: return None
        return fur(x, y) if y in (1, 7) or y > 1 else c
    if side in ('left', 'right') and y == 7: return INK['h']
    if side == 'back' and y in (3, 4) and 1 < x < 6: return band(x, y - 3)
    return INK['L'] if side == 'top' and x in (3, 4) and y % 2 else c
part(outer, r, 0, 0, 8, 8, 8, hood)
def coat(side, x, y, c):
    if side in ('front', 'back', 'left', 'right'):
        if y in (8, 9): return band(x, y - 8)
        if y == 11: return fur(x, y)
        if y == 0: return fur(x, y)
    if side == 'front':
        if y == 1 and 1 < x < 6: return fur(x, y)
        if x in (3, 4) and y < 8: return INK['G'] if (y + x) % 3 == 0 else INK['h'] if x == 3 else c
        if y == 4 and x in (1, 6): return INK['3']         # two bone buttons
    if side == 'back' and 2 <= y <= 6 and x in (3, 4): return INK['J' if (y % 2) else 'h']
    return c
part(outer, r, 16, 16, 8, 12, 4, coat)
def sleeve(side, x, y, c):
    if side == 'bottom': return None
    if side != 'top' and y in (8, 9): return fur(x, y)
    if side != 'top' and y == 5: return INK['R' if x % 2 else 'r']
    return c
part(outer, r, 40, 16, 4, 12, 4, sleeve, range(0, 10))
def boot(side, x, y, c):
    if side == 'top': return None
    if side == 'bottom' or y == 11: return INK['k']
    if y in (6, 7): return fur(x, y)
    if y == 9 and side != 'back': return INK['R' if x % 2 else 'r']
    return c
part(outer, r, 0, 16, 4, 12, 4, boot, range(6, 12), 1)
def belt(side, x, y, c): return None if side == 'top' else INK['t' if x % 3 else 'G'] if y == 7 else INK['h'] if y == 8 else c
part(legs, r, 16, 16, 8, 12, 4, belt, range(7, 12))
def trouser(side, x, y, c):
    if side == 'bottom': return None
    if side != 'top' and y in (4, 5) and side == 'front' and x in (1, 2): return INK['L']        # patched knee
    if side in ('left', 'right') and x == 1 and y % 2: return INK['G']                           # laced down the side
    return INK['f'] if side != 'top' and y == 9 else c
part(legs, r, 0, 16, 4, 12, 4, trouser, range(0, 10), 1)
save(outer, 'entity/equipment/humanoid/hide'); save(legs, 'entity/equipment/humanoid_leggings/hide')
js(A / 'equipment/hide.json', {'layers': {'humanoid': [{'texture': 'dinosaurs:hide'}], 'humanoid_leggings': [{'texture': 'dinosaurs:hide'}]}})

# ---- leaf hat --------------------------------------------------------------------------------------------------
def leafy():
    r = random.Random(8); i = Image.new('RGBA', (16, 16)); g = [hexa(c) for c in ('2c5a2a', '356b2f', '3f7c36', '4c8d3e', '63a24a')]
    for y in range(16):
        for x in range(16):
            rib = x == 8 or (y + abs(x - 8)) % 5 == 0
            i.putpixel((x, y), g[4] if x == 8 else g[3] if rib and r.random() < 0.85 else g[0] if (y + abs(x - 8)) % 5 == 4 else g[r.choice((1, 1, 2, 2, 2, 3))])
    return i
def cord():
    i = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16): i.putpixel((x, y), band(x, y % 2) if y % 4 < 2 else INK['F' if (x + y) % 2 else 'G'])
    return i
save(leafy(), 'item/leaf_hat'); save(cord(), 'item/leaf_hat_band')
def slab(w, y, h, d, tex='leaf', yaw=0.0, at=(8, 8), tip=0.0):
    x, z = at[0] - w / 2, at[1] - d / 2; faces = {}
    for s in ('north', 'south', 'west', 'east', 'up', 'down'):
        a, b = (min(16, w), min(16, d)) if s in ('up', 'down') else (min(16, w if s in ('north', 'south') else d), min(16, h))
        faces[s] = {'uv': [round(8 - a / 2, 2), 0 if s in ('up', 'down') else 2, round(8 + a / 2, 2), round((0 if s in ('up', 'down') else 2) + b, 2)], 'texture': '#' + tex}
    e = {'from': [round(x, 3), y, round(z, 3)], 'to': [round(x + w, 3), round(y + h, 3), round(z + d, 3)], 'faces': faces}
    if yaw or tip: e['rotation'] = {'origin': [at[0], y, at[1]], 'x': tip, 'y': yaw, 'z': 0}
    return e
hat = [slab(13.6, 12.2, 1.6, 13.6, 'band')]
for k in range(8):                                          # eight leaves make the brim, every other one on top
    a = k * 45; out = 6.4; x, z = 8 + math.sin(math.radians(a)) * out, 8 + math.cos(math.radians(a)) * out
    hat.append(slab(9.4, 13.2 + (k % 2) * 0.45, 0.5, 11, 'leaf', a, (round(x, 2), round(z, 2)), 17))
hat += [slab(13, 14.2, 1.5, 13), slab(12.4, 14.1, 1.5, 12.4, yaw=45), slab(9.4, 15.6, 1.5, 9.4, yaw=22), slab(6, 17, 1.4, 6, yaw=50), slab(2.6, 18.3, 1.5, 2.6, yaw=20), slab(0.9, 19.6, 1.8, 0.9, 'band', 20)]
js(A / 'models/item/leaf_hat.json', {'parent': 'minecraft:block/block', 'textures': {'leaf': I + 'leaf_hat', 'band': I + 'leaf_hat_band', 'particle': I + 'leaf_hat'}, 'elements': hat, 'display': {
    'gui': {'rotation': [28, 225, 0], 'translation': [0, -3.6, 0], 'scale': [0.6, 0.6, 0.6]}, 'ground': {'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}, 'fixed': {'rotation': [-90, 0, 0], 'translation': [0, 0, -8], 'scale': [0.6, 0.6, 0.6]},
    'head': {'translation': [0, 0, 0], 'scale': [1, 1, 1]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 0, 0], 'scale': [0.375, 0.375, 0.375]}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -3, 0], 'scale': [0.4, 0.4, 0.4]}}})

# ---- heat and cold ---------------------------------------------------------------------------------------------
def haze():
    """A warm glow that creeps in from the edges, in soft uneven tongues."""
    r = random.Random(5); n = 128; grid = [[r.random() for _ in range(17)] for _ in range(17)]; i = Image.new('RGBA', (n, n))
    def noise(x, y):
        gx, gy = x / 8, y / 8; x0, y0 = int(gx), int(gy); fx, fy = gx - x0, gy - y0; fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        return (grid[y0][x0] * (1 - fx) + grid[y0][x0 + 1] * fx) * (1 - fy) + (grid[y0 + 1][x0] * (1 - fx) + grid[y0 + 1][x0 + 1] * fx) * fy
    for y in range(n):
        for x in range(n):
            e = max(abs(x - 63.5), abs(y - 63.5)) / 64; e = e * 0.7 + math.hypot(x - 63.5, y - 63.5) / 90 * 0.3
            v = max(0, min(1, (e - 0.66 + (noise(x, y) - 0.5) * 0.2) / 0.36)); v = round(v * 10) / 10
            i.putpixel((x, y), (int(236 + 12 * v), int(146 - 40 * v), int(62 - 24 * v), int(150 * v ** 1.6)))
    return i.resize((256, 256), Image.NEAREST)
save(haze(), 'gui/heat_haze')
MARK = {'o': hexa('20323e'), 'i': hexa('8fc9de'), 'I': hexa('d8f2fa'), 'q': hexa('3b1c12'), 's': hexa('e5892f'), 'S': hexa('ffd05a'), 'z': hexa('fff0b0'), 'e': hexa('c9442a')}
FLAKE = '''
.......oo.......
....oo.oIo.oo...
...oIIooIooIIo..
....oIIoIoIIo...
.....ooIIIoo....
.ooo.ooIIIoo.ooo
oIIIoIIIIIIIoIIo
.oiiIIIIzIIIIio.
oIIIoIIIIIIIoIIo
.ooo.ooIIIoo.ooo
.....ooIIIoo....
....oIIoIoIIo...
...oIIooIooIIo..
....oo.oIo.oo...
.......oo.......
................'''
SUN = '''
.......qq.......
.......qsq......
..qq...qsq..qq..
..qsq.qqqq.qsq..
...qqqSSSSqqq...
....qSzzSSsq....
.qqqSzzSSSSsqqq.
qssqSzSSSSSsqssq
.qqqSSSSSSSsqqq.
...qSSSSSSssq...
....qSSSSssq....
...qqqssssqqq...
..qsq.qqqq.qsq..
..qq..qsq...qq..
......qsq.......
.......q........'''
def mark(rows, hard):
    i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows.strip('\n').split('\n')):
        for x, c in enumerate(row):
            if c == '.': continue
            c = {'I': 'i', 'z': 'I'}.get(c, c) if rows is FLAKE and not hard else {'S': 's', 's': 'e', 'z': 'S'}.get(c, c) if rows is SUN and hard else c
            i.putpixel((x, y), MARK[c])
    return i
marks = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
for x, rows in ((0, FLAKE), (16, SUN)):
    for y in (0, 16): marks.paste(mark(rows, y > 0), (x, y))
save(marks, 'gui/warmth')

# ---- second tier: trophies of the far lands -------------------------------------------------------------------
# Plate colours from tools/dinos/stegosaurus.py, fur from tools/dinos/pachyrhinosaurus.py.
INK.update({k: hexa(v) for k, v in {
    'p': '623022', 'P': '8e4430', 'q': 'b8623a', 'Q': 'd88e52', 'z': 'eab478',             # plate
    'n': '4c3628', 'm': '6e5240', 'M': '967a5c', 'N': 'b89a74', 'o': 'd2b994', 'O': 'e4d2b0',  # shaggy fur
    'e': 'bea883', 'E': 'e8dfc6'}.items()})                                               # tooth enamel
SECOND = {}
SECOND['stegosaurus_plate'] = art('''
.......kk.......
......kzQk......
.....kzQqqk.....
.....kQqPqk.....
....kzQqPqqk....
....kQqqPqPk....
...kzQqPqqPpk...
...kQqqPqPqpk...
..kzQqPqqPqqpk..
..kQqqPqPqqPpk..
..kQqPqqPqqPpk..
...kqqPqPqPpk...
...kpqPqqPppk...
....kkp21pkk....
......k12k......
.......kk.......''')
SECOND['allosaurus_tooth'] = art('''
................
................
............kk..
...........kEk..
..........kEek..
.........kEEek..
........kEEeek..
.......kEEee3k..
......kEEee33k..
.....kEEee33Kk..
....kEEe3333k...
....kEe33332k...
....khhHHHhkk...
.....khHHhk.....
......kkkk......
................''')
SECOND['shaggy_fur'] = art('''
................
................
....k..k...k....
...kOk.kO.kOk...
..kOoNkOokoNk.k.
..koNoMoNoMoNkOk
.kONoNMNoNMoNMok
.koMNoMoNMNoMNk.
kONMNMNoMNMoNMok
.kMNmNMMmNMNmMk.
.kmMnmMmnMmMnmk.
..kmkmnkmMknmk..
...k.knk.kmk.k..
......k...k.....
................
................''')
SECOND['tooth_axe'] = art('''
................
.........kk.....
........kEEk....
.......kEEEekk..
......kEEeeKk3k.
......kEeekRkk..
.....kEee3kRrk..
.....kEe3kXkk...
....kEe3kXwk....
.....kkkXwk.....
.......kXwk.....
......kXwk......
.....kXwk.......
....k4wk........
...k43k.........
....kk..........''')
SECOND['fur_coat'] = art('''
........
..kkk...
.kOoNkkk
kONoNOoO
kNoMNoNO
kMNkoMNo
kNMkNoMN
kMmkMNoN
kOokNMNo
.kkkhJhJ
...kHJHJ
...kNoMN
...kMNoM
...kOoNo
...kkkkk
........''', True)
for n, t in SECOND.items(): save(t, 'item/' + n)
THIRD = {}
THIRD['dinosaur_cart'] = art('''
................
................
................
.........kkkkk..
.........kWXWk..
.........k1W1k..
....kkkkkkkkkkk.
....kXXXXXXXXXk.
kkkkkWWWWWWWWWk.
kwwwkkkkkkkkkkk.
kkkk..kkkkk.....
.....kdkWkdk....
.....kkWbWkk....
.....kdkWkdk....
......kkkkk.....
................''')
THIRD['dinosaur_armour'] = art('''
................
................
.....kkkkkk.....
...kk344443kk...
..k3442kk2443k..
.k34kk3443kk43k.
.k3k34444443k3k.
k32k3kk22kk3k23k
k2k2344444432k2k
khk2kkk22kkk2khk
khhk22222222khhk
.kHhkkkkkkkkhHk.
..kHHhhhhhhHHk..
...kkHJLLJHkk...
.....kkkkkk.....
................''')
for n, t in THIRD.items(): save(t, 'item/' + n)


STRANDS = [random.Random(31 + k).random() for k in range(64)]
def coat_fur(x, y):
    """Long strands hanging down: each column keeps its tone, with a darker tip every few pixels and a light one now and then."""
    h = STRANDS[x % 64]; tone = 'MNNo'[int(h * 4)]
    if (y + int(h * 5)) % 5 == 4: tone = {'M': 'm', 'N': 'M', 'o': 'N'}[tone]
    elif (y + int(h * 7)) % 7 == 0 and h > 0.6: tone = 'O'
    return INK[tone]
furcoat = Image.new('RGBA', (64, 32), (0, 0, 0, 0)); r = random.Random(23)
def fcoat(side, x, y, c):
    if side == 'bottom': return None
    if side in ('front', 'back', 'left', 'right') and y in (8, 9): return INK['h' if (x + y) % 3 else 'J'] if y == 8 else INK['H']   # a hide belt
    if side == 'front' and x in (3, 4) and y < 8: return INK['h'] if x == 3 else coat_fur(x, y)
    if side == 'front' and y in (3, 6) and x in (2, 5): return INK['3']                     # bone toggles
    return coat_fur(x, y)
part(furcoat, r, 16, 16, 8, 12, 4, fcoat)
def fsleeve(side, x, y, c):
    if side == 'bottom': return None
    if side != 'top' and y == 9: return INK['n']
    return coat_fur(x + 1, y)
part(furcoat, r, 40, 16, 4, 12, 4, fsleeve, range(0, 10))
save(furcoat, 'entity/equipment/humanoid/fur')
js(A / 'equipment/fur.json', {'layers': {'humanoid': [{'texture': 'dinosaurs:fur'}]}})

# The plate shield: a Stegosaurus plate on a bone frame, with a hide grip. Same size and place as the wooden shield's model, so the vanilla poses fit;
# the outside faces south. The wooden shield's model is drawn turned round in first person, so there the poses are turned 180 degrees
# about the plate's middle: the same place, the outside towards you.
ROWS = [(-11, -9, 2), (-9, -7, 6), (-7, -3, 10), (-3, 5, 12), (5, 8, 10), (8, 10, 6), (10, 11, 2)]      # bottom, top, width
def shield_tex():
    i = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); g = random.Random(41)
    for y0, y1, w in ROWS:
        for y in range(y0, y1):
            for x in range(-w // 2, w // 2):
                py = 10 - y; e = min(x + w // 2, w // 2 - 1 - x) / 6 + 0.25 * (y - y0 > 0)
                vein = (x == -1 or x == 0) or (abs(abs(x) - (py - 4) // 2.2) < 0.6 and py > 4)
                t = 'QqPpz'[max(0, min(4, int(0.8 + (1 - min(1, e)) * 2.6 + g.random() * 0.8)))] if not vein else 'P'
                if e < 0.12: t = 'p'
                if abs(x + 0.5) > w / 2 - 1.5 and g.random() < 0.3: t = 'z'
                i.putpixel((x + 6, py), INK[t])                      # outside
                b = 'XWwX'[(x + 7) % 4] if abs(y) > 1 else 'J'       # inside: the plate's grain and the frame
                if abs(x + 0.5) < 1.5 or abs(y) < 1: b = '3' if (x + y) % 2 else '2'
                i.putpixel((19 - x, py), INK[b if abs(x + 0.5) < 1.5 or abs(y) < 1 else 'p' if (x * 3 + y) % 5 == 0 else 'P'])
    for y in range(22):
        for x in range(26, 28): i.putpixel((x, y), INK['p' if y % 3 else 'P'])
    for y in range(24, 32):
        for x in range(24, 32): i.putpixel((x, y), INK['H' if (x + y) % 3 else 'h'] if x < 30 else INK['R' if y % 2 else 'r'])
    return i
save(shield_tex(), 'item/plate_shield')
def shield_model():
    px = lambda v: round(v / 2, 3)
    els = []
    for y0, y1, w in ROWS:
        x0, x1 = -w / 2, w / 2
        f = {'south': {'uv': [px(x0 + 6), px(10 - y1 + 1), px(x1 + 6), px(10 - y0 + 1)], 'texture': '#t'},
             'north': {'uv': [px(19 - x1 + 1), px(10 - y1 + 1), px(19 - x0 + 1), px(10 - y0 + 1)], 'texture': '#t'},
             'east': {'uv': [13, px(10 - y1 + 1), 13.5, px(10 - y0 + 1)], 'texture': '#t'}, 'west': {'uv': [13, px(10 - y1 + 1), 13.5, px(10 - y0 + 1)], 'texture': '#t'},
             'up': {'uv': [13, 0, 13.5, 1], 'texture': '#t'}, 'down': {'uv': [13, 0, 13.5, 1], 'texture': '#t'}}
        els.append({'from': [x0, y0, 1], 'to': [x1, y1, 2], 'faces': f})
    # a bone across the inside, and the grip
    bone = {k: {'uv': [6, 0, 7, 4], 'texture': '#t'} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
    els.append({'from': [-5, -0.5, 0.2], 'to': [5, 0.5, 1], 'faces': bone})
    grip = {k: {'uv': [12, 12, 15, 15], 'texture': '#t'} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
    els.append({'from': [-1, -3, -5], 'to': [1, 3, 1], 'faces': grip})
    return els
vanilla = json.loads('''{
 "plain": {"thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [10, 6, -4], "scale": [1, 1, 1]}, "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [10, 6, 12], "scale": [1, 1, 1]},
  "firstperson_righthand": {"rotation": [0, 180, 5], "translation": [-10, 1.75, -10], "scale": [1.25, 1.25, 1.25]}, "firstperson_lefthand": {"rotation": [0, 180, 5], "translation": [10, 0, -10], "scale": [1.25, 1.25, 1.25]},
  "gui": {"rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65]}, "fixed": {"rotation": [0, 180, 0], "translation": [-4.5, 4.5, -5], "scale": [0.55, 0.55, 0.55]},
  "on_shelf": {"rotation": [0, 0, 0], "translation": [11, 18.5, 8.7], "scale": [1.4, 1.4, 1.4]}, "ground": {"rotation": [0, 0, 0], "translation": [2, 4, 2], "scale": [0.25, 0.25, 0.25]}},
 "blocking": {"thirdperson_righthand": {"rotation": [45, 155, 0], "translation": [-3.49, 11, -2], "scale": [1, 1, 1]}, "thirdperson_lefthand": {"rotation": [45, 155, 0], "translation": [11.51, 7, 2.5], "scale": [1, 1, 1]},
  "firstperson_righthand": {"rotation": [0, 180, -5], "translation": [-15, 3.25, -11], "scale": [1.25, 1.25, 1.25]}, "firstperson_lefthand": {"rotation": [0, 180, -5], "translation": [5, 5, -11], "scale": [1.25, 1.25, 1.25]},
  "gui": {"rotation": [15, -25, -5], "translation": [2, 3, 0], "scale": [0.65, 0.65, 0.65]}}}''')
for d in vanilla.values():
    for hand, side in (('firstperson_righthand', 1), ('firstperson_lefthand', -1)):
        t = d[hand]; t['rotation'][1] -= 180; t['translation'] = [round(t['translation'][0] + side * 20, 2), t['translation'][1], round(t['translation'][2] + 16.25, 2)]
for n, d in (('plate_shield', 'plain'), ('plate_shield_blocking', 'blocking')):
    js(A / f'models/item/{n}.json', {'gui_light': 'front', 'textures': {'t': I + 'plate_shield', 'particle': I + 'plate_shield'}, 'elements': shield_model(), 'display': vanilla[d]})

# ---- the alpha's tooth and the saddlebags ----------------------------------------------------------------------
INK.update({k: hexa(v) for k, v in {'y': 'a8802c', 'Y': 'e2c25a', 'v': '5c1a14'}.items()})      # brass, dried blood
FOURTH = {}
FOURTH['alpha_tooth'] = art('''
................
............kk..
...........kEk..
..........kEek..
.........kEe3k..
........kEEe3kk.
.......kEEe32k..
......kEEee32kk.
.....kEEee332k..
....kEEee332kk..
....kEEe3322k...
...kEEee3322k...
...kRrRrRrRrRk..
...krRrRrRrRrk..
....kv2e3e2vk...
.....kkkkkkk....''')
FOURTH['saddlebags'] = art('''
........
.....kkk
....kJLL
...kJkkk
..kHk...
kkkHkkk.
kJLLLJk.
kJJJJJk.
khhYhhk.
kHHyHHk.
kHHyHHk.
kHHHHHk.
khHHHhk.
.khhhk..
..kkk...
........''', True)
for n, t in FOURTH.items(): save(t, 'item/' + n)

# ---- item models -----------------------------------------------------------------------------------------------
def item(name, parent='minecraft:item/generated'): js(A / f'models/item/{name}.json', {'parent': parent, 'textures': {'layer0': I + name}})
def use(name): return {'type': 'minecraft:model', 'model': I + name}
for n in ('dinosaur_cart', 'dinosaur_armour', 'dinosaur_claw', 'bone_whistle', 'hide_hood', 'hide_coat', 'hide_trousers', 'hide_boots', 'bone_spear', 'stegosaurus_plate', 'allosaurus_tooth', 'shaggy_fur', 'fur_coat', 'alpha_tooth', 'saddlebags'): item(n)
item('tooth_axe', 'minecraft:item/handheld')
item('claw_knife', 'minecraft:item/handheld'); item('sling'); item('sling_swinging', 'minecraft:item/handheld'); item('bone_spear_in_hand', 'minecraft:item/spear_in_hand')
for n in ('dinosaur_cart', 'dinosaur_armour', 'dinosaur_claw', 'claw_knife', 'hide_hood', 'hide_coat', 'hide_trousers', 'hide_boots', 'leaf_hat', 'stegosaurus_plate', 'allosaurus_tooth', 'shaggy_fur', 'tooth_axe', 'fur_coat', 'alpha_tooth', 'saddlebags'): js(A / f'items/{n}.json', {'model': use(n)})
js(A / 'models/item/bone_whistle_blown.json', {'parent': 'minecraft:item/tooting_goat_horn', 'textures': {'layer0': I + 'bone_whistle'}})
for n, other in (('sling', 'sling_swinging'), ('bone_whistle', 'bone_whistle_blown'), ('plate_shield', 'plate_shield_blocking')):
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_true': use(other), 'on_false': use(n)}})
js(A / 'items/bone_spear.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': ['gui', 'ground', 'fixed', 'on_shelf'], 'model': use('bone_spear')}], 'fallback': use('bone_spear_in_hand')}, 'swap_animation_scale': 1.95})

# ---- recipes and tags ------------------------------------------------------------------------------------------
def shaped(name, rows, category='equipment', **key):
    names = {'P': 'dinosaurs:stegosaurus_plate', 'A': 'dinosaurs:allosaurus_tooth', 'F': 'dinosaurs:shaggy_fur', 'H': 'dinosaurs:dinosaur_hide', 'B': 'minecraft:bone', 'S': 'minecraft:string', 'C': 'dinosaurs:dinosaur_claw', 'T': 'minecraft:stick', 'L': 'dinosaurs:giant_leaf'}
    js(D / f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': category, 'key': {k: v for k, v in names.items() if k in ''.join(rows)}, 'pattern': rows, 'result': {'id': f'dinosaurs:{name}'}})
shaped('bone_spear', ['  B', ' TH', 'T  ']); shaped('claw_knife', ['C', 'H', 'B']); shaped('sling', ['S S', ' H ']); shaped('bone_whistle', [' B', 'S '])
shaped('plate_shield', ['BPB', ' H ']); shaped('tooth_axe', ['AH', 'AB', ' B']); shaped('fur_coat', ['F F', 'FHF', 'FFF'])
js(D / 'recipe/dinosaur_cart.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'C': 'minecraft:chest', 'P': '#minecraft:planks', 'T': 'minecraft:stick', 'R': 'minecraft:lead'},
                                    'pattern': ['R C', 'PPP', 'T T'], 'result': {'id': 'dinosaurs:dinosaur_cart'}})
js(D / 'recipe/dinosaur_armour.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': {'B': 'minecraft:bone_block', 'H': 'dinosaurs:dinosaur_hide', 'I': 'minecraft:iron_ingot'},
                                      'pattern': ['BIB', 'HHH', 'BIB'], 'result': {'id': 'dinosaurs:dinosaur_armour'}})
js(D / 'recipe/saddlebags.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'L': 'minecraft:leather', 'C': 'minecraft:chest'},
                                 'pattern': ['LCL'], 'result': {'id': 'dinosaurs:saddlebags'}})
shaped('hide_hood', ['HHH', 'H H']); shaped('hide_coat', ['H H', 'HHH', 'HHH']); shaped('hide_trousers', ['HHH', 'H H', 'H H']); shaped('hide_boots', ['H H', 'H H']); shaped('leaf_hat', [' L ', 'LSL'])
def tag(name, *values, space='dinosaurs'): js(D.parent / space / f'tags/item/{name}.json', {'values': list(values)})
HIDES = ['dinosaurs:hide_hood', 'dinosaurs:hide_coat', 'dinosaurs:hide_trousers', 'dinosaurs:hide_boots']
tag('bone_tool_materials', 'minecraft:bone'); tag('tooth_tool_materials', 'dinosaurs:allosaurus_tooth'); tag('repairs_fur_clothing', 'dinosaurs:shaggy_fur'); tag('repairs_plate_shield', 'dinosaurs:stegosaurus_plate')
tag('fur_clothes', 'dinosaurs:fur_coat'); tag('repairs_hide_clothing', 'dinosaurs:dinosaur_hide')
tag('sling_stones', 'minecraft:flint', 'minecraft:cobblestone', 'minecraft:clay_ball', 'minecraft:brick')
tag('sling_bait', '#minecraft:meat', '#minecraft:fishes', *(f'#dinosaurs:{k}_food' for k in ('triceratops', 'parasaurolophus', 'ankylosaurus', 'brachiosaurus', 'pteranodon', 'tyrannosaurus', 'velociraptor', 'gallimimus', 'stegosaurus', 'allosaurus', 'pachyrhinosaurus', 'nanuqsaurus', 'diplodocus', 'compsognathus')))
tag('warm_clothes', *HIDES, 'minecraft:leather_helmet', 'minecraft:leather_chestplate', 'minecraft:leather_leggings', 'minecraft:leather_boots'); tag('sun_hats', 'dinosaurs:leaf_hat')
for name, value in (('spears', ['dinosaurs:bone_spear']), ('swords', ['dinosaurs:claw_knife']), ('head_armor', HIDES[:1]), ('chest_armor', [*HIDES[1:2], 'dinosaurs:fur_coat']), ('axes', ['dinosaurs:tooth_axe']), ('leg_armor', HIDES[2:3]), ('foot_armor', HIDES[3:]), ('freeze_immune_wearables', [*HIDES, 'dinosaurs:fur_coat']),
                    ('enchantable/durability', ['dinosaurs:sling', 'dinosaurs:plate_shield'])): tag(name, *value, space='minecraft')
tag('tools/shield', 'dinosaurs:plate_shield', space='c')

if len(sys.argv) > 1:
    show = [*TEX.values(), *SECOND.values(), *FOURTH.values(), shield_tex(), furcoat, leafy(), cord(), outer, legs, marks, haze()]
    sheet = Image.new('RGB', (6 * 210, -(-len(show) // 6) * 210), (139, 139, 139))
    for k, t in enumerate(show): s = 200 / max(t.size); t = t.resize((int(t.width * s), int(t.height * s)), Image.NEAREST); sheet.paste(t, (5 + k % 6 * 210, 5 + k // 6 * 210), t)
    sheet.save(sys.argv[1])
