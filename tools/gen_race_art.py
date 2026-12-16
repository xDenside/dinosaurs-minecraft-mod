#!/usr/bin/env python3
"""Races: the race flag (a pole with a red pennant) and the start post (a tall post with a chequered flag).
Textures, icons, block models, block states, item models, loot, recipes and English lines. Needs Pillow.
     python3 tools/gen_race_art.py [preview.png]"""
import json, pathlib, random, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
B = 'dinosaurs:block/'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def blank(n=16): return Image.new('RGBA', (n, n), (0, 0, 0, 0))
def put(i, x, y, c): i.putpixel((x, y), tuple(c) + (255,))

# ---- textures --------------------------------------------------------------------------------------------------
RED = [(110, 22, 18), (150, 34, 26), (184, 50, 34), (212, 76, 52)]
def pennant():
    """A long red pennant in the top 13 x 9, pointing away from the pole: a light top edge, darker underneath, a pale band near the pole."""
    i = blank(); r = random.Random(3)
    for x in range(13):
        reach = 4.5 * (1 - x / 13.5)                     # half its height here
        for y in range(9):
            if abs(y - 4) > reach + 0.15: continue
            c = RED[2] if y < 4 else RED[1]
            if y <= 4 - reach + 0.9: c = RED[3]          # the light catches the top edge
            if y >= 4 + reach - 0.9: c = RED[0]
            if x in (1, 2, 3): c = (232, 220, 196) if abs(y - 4) <= reach - 0.6 else (200, 186, 160)
            if r.random() < 0.06 and c in RED[1:3]: c = RED[RED.index(c) - 1]       # a little weave
            put(i, x, y, c)
    return i

def checker():
    """Chequered cloth in the top 10 x 7, two pixel squares, the far end a little in shadow."""
    i = blank()
    for y in range(7):
        for x in range(10):
            black = (x // 2 + y // 2) % 2 == 1
            c = (30, 28, 30) if black else (232, 228, 218)
            if x >= 8: c = tuple(int(v * 0.85) for v in c)
            if y == 6: c = tuple(int(v * 0.9) for v in c)
            put(i, x, y, c)
    return i

def icon(rows, colours):
    i = blank()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.': put(i, x, y, colours[ch])
    return i

WOODC = {'w': (168, 124, 82), 'W': (124, 88, 56), 'k': (88, 60, 40)}
FLAG_ICON = icon([
    '...kk...........',
    '...wR4..........',
    '...wRr44........',
    '...wRrr334......',
    '...wRrrrr334....',
    '...wRrrrr22111..',
    '...wRrr2221.....',
    '...wR2211.......',
    '...w11..........',
    '...wW...........',
    '...wW...........',
    '...wW...........',
    '...wW...........',
    '...wW...........',
    '...wW...........',
    '...kk...........'], {**WOODC, 'R': (232, 220, 196), 'r': RED[2], '4': RED[3], '3': RED[3], '2': RED[1], '1': RED[0]})
# the post icon's cloth: black and white squares beside a two-tone post
POST_ICON = icon([
    '....kkkk........',
    '....wwWWbbccbb..',
    '....wwWWbbccbb..',
    '....wwWWccbbcc..',
    '....wwWWccbbcc..',
    '....wwWWbbccbb..',
    '....wwWW........',
    '....wwWW........',
    '....wwWW........',
    '....wwWW........',
    '....wwWW........',
    '....wwWW........',
    '....wwWW........',
    '....wwWW........',
    '...kwwWWk.......',
    '...kkkkkk.......'], {**WOODC, 'b': (30, 28, 30), 'c': (232, 228, 218)})

TEX = {'race_pennant': pennant(), 'race_checker': checker()}
for n, t in TEX.items(): t.save(A / f'textures/block/{n}.png')
FLAG_ICON.save(A / 'textures/item/race_flag.png'); POST_ICON.save(A / 'textures/item/start_post.png')

# ---- models ----------------------------------------------------------------------------------------------------
def face(u, v, w, h, tex): return {'uv': [u, v, u + w, v + h], 'texture': '#' + tex}
def box(f, t, tex, uvs):
    return {'from': f, 'to': t, 'faces': {s: face(*uv, tex) for s, uv in uvs.items()}}
def pole(x, z, w, h, tex, top):
    s = {k: (6, 0, w, min(h, 16)) for k in ('north', 'south', 'west', 'east')}
    e = box([x, 0, z], [x + w, h, z + w], tex, s)
    e['faces']['up'] = face(6, 6, w, w, top); e['faces']['down'] = face(6, 6, w, w, top)
    return e
def cloth(x0, y0, w, h, tex):
    """A flat piece of cloth on the middle line of the block, seen from both sides."""
    return {'from': [x0, y0, 8], 'to': [x0 + w, y0 + h, 8], 'shade': False,
            'faces': {'north': {'uv': [w, 0, 0, h], 'texture': '#' + tex}, 'south': {'uv': [0, 0, w, h], 'texture': '#' + tex}}}
def model(name, parts, tex): js(A / f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': tex, 'elements': parts})

model('race_flag', [pole(7.25, 7.25, 1.5, 30, 'pole', 'top'), box([7, 30, 7], [9, 31, 9], 'top', {k: (6, 6, 2, 1) for k in ('north', 'south', 'west', 'east', 'up')}),
                    cloth(8.75, 21, 13, 9, 'pennant')],
      {'pole': 'minecraft:block/stripped_spruce_log', 'top': 'minecraft:block/stripped_spruce_log_top', 'pennant': B + 'race_pennant', 'particle': B + 'race_pennant'})
model('start_post', [pole(6, 6, 4, 24, 'log', 'cut'), box([5.5, 24, 5.5], [10.5, 25, 10.5], 'cut', {k: (5, 5, 5, 1) for k in ('north', 'south', 'west', 'east')} | {'up': (5, 5, 5, 5)}),
                     cloth(10, 16, 10, 7, 'cloth')],
      {'log': B + 'redwood_log', 'cut': B + 'redwood_log_top', 'cloth': B + 'race_checker', 'particle': B + 'redwood_log'})
js(A / 'blockstates/race_flag.json', {'variants': {f'facing={f}': {'model': B + 'race_flag', **({'y': r} if r else {})}
                                                   for f, r in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
js(A / 'blockstates/start_post.json', {'variants': {'': {'model': B + 'start_post'}}})
for n in ('race_flag', 'start_post'):
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dinosaurs:item/{n}'}})
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}'}})

# ---- data ------------------------------------------------------------------------------------------------------
for n in ('race_flag', 'start_post'):
    js(D / f'loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:survives_explosion'},
        'entries': [{'type': 'minecraft:item', 'name': f'dinosaurs:{n}'}]}], 'random_sequence': f'dinosaurs:blocks/{n}'})
js(D / 'recipe/race_flag.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'W': 'minecraft:red_wool', 'S': 'minecraft:stick'},
                                 'pattern': ['SW', 'S ', 'S '], 'result': {'id': 'dinosaurs:race_flag', 'count': 4}})
js(D / 'recipe/start_post.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'L': '#minecraft:logs', 'W': 'minecraft:white_wool', 'B': 'minecraft:black_wool'},
                                  'pattern': ['LW', 'LB', 'L '], 'result': {'id': 'dinosaurs:start_post'}})

LANG = {
    'block.dinosaurs.race_flag': 'Race Flag',
    'block.dinosaurs.start_post': 'Start Post',
    'hint.dinosaurs.race_flag.1': 'Put them down in the order you want to ride them.',
    'hint.dinosaurs.race_flag.2': 'Click one to change its number.',
    'hint.dinosaurs.start_post.1': 'Click it to count everyone close by in, then ride the flags and come back.',
    'hint.dinosaurs.start_post.2': 'Sneak and click to read the best times.',
    'race.dinosaurs.flag': 'Flag %s',
    'race.dinosaurs.go': 'Go!',
    'race.dinosaurs.next': 'Flag %s of %2$s  ·  %3$s',
    'race.dinosaurs.home': 'Back to the post!  ·  %3$s',
    'race.dinosaurs.off': 'Race called off.',
    'race.dinosaurs.gave_up': 'Ten minutes is long enough. Race called off.',
    'race.dinosaurs.no_flags': 'No race flags within %s blocks. Put some down in order first.',
    'race.dinosaurs.finish': '%s rode the %3$s flags in %2$s.',
    'race.dinosaurs.finish.best': '%s rode the %3$s flags in %2$s, a new best!',
    'race.dinosaurs.board': 'Best times round %s flags:',
    'race.dinosaurs.board.empty': 'No times yet. %s flags in this course. Click the post to race.',
}
lang = A / 'lang/en_us.json'; words = json.loads(lang.read_text()); words.update(LANG)
lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')

if len(sys.argv) > 1:
    pics = [*TEX.values(), FLAG_ICON, POST_ICON]
    sheet = Image.new('RGB', (len(pics) * 180, 180), (139, 139, 139))
    for k, t in enumerate(pics): sheet.paste(t.resize((160, 160), Image.NEAREST), (10 + k * 180, 10), t.resize((160, 160), Image.NEAREST))
    sheet.save(sys.argv[1])
