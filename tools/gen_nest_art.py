#!/usr/bin/env python3
"""Nests, eggs, hide, meat and saddles: textures, block models, item models, loot and recipes. Needs Pillow and numpy.
     python3 tools/gen_nest_art.py [preview.png]"""
import json, math, pathlib, random, sys
import numpy as np
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
B = 'dinosaurs:block/'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def save(img, name): img.save(A / f'textures/{name}.png')
def blank(): return Image.new('RGBA', (16, 16), (0, 0, 0, 0))

# ---- textures --------------------------------------------------------------------------------------------------
def smooth(r, n=16, reach=1):
    f = np.array([[r.random() for _ in range(n)] for _ in range(n)]); out = np.zeros_like(f)
    for dx in range(-reach, reach + 1):
        for dy in range(-reach, reach + 1): out += np.roll(np.roll(f, dx, 0), dy, 1)
    out -= out.min(); return out / out.max()

def mud(tones=((58, 42, 31), (72, 53, 38), (87, 65, 46), (103, 78, 55), (121, 94, 67))):
    r = random.Random(21); f = smooth(r); g = smooth(r, reach=0)
    i = blank()
    for y in range(16):
        for x in range(16): i.putpixel((x, y), tones[min(4, int(f[y, x] * 3.4 + g[y, x] * 1.4))] + (255,))
    for x, y, l, c in ((2, 3, 5, (140, 122, 70)), (9, 6, 4, (118, 104, 60)), (4, 11, 6, (150, 132, 78)), (11, 13, 4, (128, 112, 62))):      # straw in the mud
        for k in range(l): i.putpixel(((x + k) % 16, (y + k // 3) % 16), c + (255,))
    return i

def litter(base=((66, 54, 32), (84, 68, 38), (98, 82, 46)), greens=((70, 96, 42), (92, 120, 52), (118, 142, 64), (146, 130, 66), (122, 98, 50))):
    """Ferns and dry leaves the eggs lie on."""
    r = random.Random(8); i = blank()
    for y in range(16):
        for x in range(16): i.putpixel((x, y), r.choice(base) + (255,))
    for _ in range(15):
        x, y, a = r.uniform(0, 16), r.uniform(0, 16), r.uniform(0, 6.28); c = r.choice(greens)
        for k in range(r.randint(4, 7)):
            q = tuple(max(0, v - (14 if k % 2 else 0)) for v in c); i.putpixel((int(x + math.cos(a) * k) % 16, int(y + math.sin(a) * k) % 16), q + (255,))
    return i

def twig(tones=((64, 46, 32), (84, 62, 42), (106, 80, 54), (126, 98, 68))):
    r = random.Random(3); i = blank()
    for y in range(16):
        for x in range(16): i.putpixel((x, y), tones[min(3, int((r.random() * 0.5 + (math.sin(y * 1.9) * 0.5 + 0.5) * 0.6) * 3.4))] + (255,))
    return i

# shell from shade to light, spots, what the spots look like
SHELLS = {'triceratops': ([(184, 168, 124), (205, 190, 146), (223, 210, 168), (236, 225, 188)], [(134, 82, 52), (112, 66, 44), (150, 100, 66)], 'blots'),
          'parasaurolophus': ([(112, 138, 112), (134, 160, 128), (158, 182, 146), (182, 202, 166)], [(84, 78, 52), (102, 92, 60), (70, 98, 84)], 'specks'),
          'ankylosaurus': ([(118, 106, 96), (142, 128, 114), (164, 150, 134), (186, 174, 156)], [(78, 62, 54), (94, 76, 64), (66, 54, 50)], 'bands'),
          'velociraptor': ([(38, 92, 98), (52, 116, 118), (70, 140, 136), (98, 166, 156)], [(22, 48, 52), (30, 60, 62), (18, 38, 44)], 'streaks'),
          'brachiosaurus': ([(146, 122, 92), (168, 144, 110), (188, 164, 128), (206, 184, 148)], [(92, 104, 84), (112, 122, 98), (120, 88, 62)], 'blots'),
          'pteranodon': ([(176, 184, 186), (198, 206, 204), (216, 222, 216), (232, 236, 228)], [(150, 74, 48), (118, 56, 40), (176, 104, 66)], 'specks'),
          'tyrannosaurus': ([(74, 46, 40), (98, 62, 50), (124, 82, 64), (152, 108, 82)], [(34, 22, 24), (48, 30, 28), (186, 130, 82)], 'streaks'),
          'gallimimus': ([(190, 176, 150), (212, 199, 174), (230, 219, 197), (242, 234, 216)], [(72, 92, 112), (98, 122, 142), (132, 72, 48)], 'specks'),
          'stegosaurus': ([(134, 128, 88), (158, 150, 104), (180, 172, 124), (200, 192, 148)], [(112, 62, 42), (136, 80, 50), (90, 52, 38)], 'bands'),
          'allosaurus': ([(62, 76, 58), (82, 97, 72), (104, 118, 88), (130, 141, 108)], [(36, 44, 36), (48, 58, 44), (156, 56, 42)], 'streaks'),
          'pachyrhinosaurus': ([(150, 136, 124), (174, 160, 146), (196, 184, 168), (216, 206, 192)], [(96, 74, 62), (118, 92, 76), (78, 60, 52)], 'blots'),
          'nanuqsaurus': ([(158, 176, 190), (184, 200, 211), (207, 219, 227), (228, 236, 241)], [(70, 82, 100), (96, 110, 130), (52, 62, 78)], 'specks'),
          'diplodocus': ([(160, 158, 136), (182, 180, 156), (202, 199, 174), (220, 217, 194)], [(104, 100, 84), (124, 118, 98), (136, 74, 48)], 'blots'),
          'compsognathus': ([(178, 172, 138), (198, 192, 158), (216, 211, 178), (232, 228, 198)], [(84, 78, 44), (104, 96, 56), (70, 64, 38)], 'specks'),
          'spinosaurus': ([(150, 136, 106), (172, 158, 126), (194, 180, 148), (214, 202, 172)], [(120, 48, 32), (150, 66, 40), (84, 70, 52)], 'streaks'),
          'quetzalcoatlus': ([(190, 192, 188), (210, 212, 206), (226, 226, 220), (240, 238, 232)], [(118, 36, 36), (90, 30, 32), (60, 62, 70)], 'specks'),
          # the river swamp, the badlands and the canyon
          'baryonyx': ([(176, 172, 150), (196, 192, 170), (214, 210, 190), (230, 227, 210)], [(86, 92, 70), (104, 110, 84), (70, 74, 58)], 'blots'),
          'protoceratops': ([(170, 150, 126), (192, 172, 146), (212, 194, 168), (228, 214, 192)], [(120, 84, 56), (140, 100, 66), (98, 68, 48)], 'specks'),
          'oviraptor': ([(62, 76, 86), (78, 94, 104), (96, 112, 120), (116, 130, 136)], [(40, 48, 56), (50, 60, 68), (130, 140, 140)], 'streaks'),
          'dilophosaurus': ([(196, 186, 150), (214, 204, 170), (228, 220, 190), (240, 234, 210)], [(150, 86, 40), (176, 112, 52), (120, 70, 36)], 'specks'),
          'pachycephalosaurus': ([(204, 190, 160), (220, 208, 180), (232, 222, 198), (242, 236, 218)], [(140, 92, 52), (112, 72, 42), (160, 110, 64)], 'bands'),
          # the forests by night and by day
          'therizinosaurus': ([(196, 188, 164), (214, 206, 182), (228, 222, 200), (240, 236, 220)], [(120, 80, 50), (146, 100, 62), (96, 66, 44)], 'blots'),
          'troodon': ([(150, 156, 142), (172, 178, 164), (192, 196, 184), (212, 214, 204)], [(62, 58, 52), (82, 76, 66), (46, 44, 40)], 'specks'),
          # more forest kinds and the canyon pack
          'iguanodon': ([(176, 178, 140), (196, 198, 162), (214, 214, 182), (230, 230, 204)], [(96, 104, 60), (118, 126, 74), (78, 84, 50)], 'blots'),
          'microraptor': ([(112, 140, 146), (132, 160, 164), (154, 180, 182), (176, 198, 198)], [(40, 48, 54), (56, 66, 72), (30, 36, 40)], 'specks'),
          'deinonychus': ([(194, 176, 148), (210, 194, 166), (224, 210, 184), (236, 226, 204)], [(110, 52, 30), (136, 70, 40), (86, 42, 26)], 'streaks'),
          'kentrosaurus': ([(206, 194, 160), (220, 210, 178), (232, 224, 196), (242, 236, 214)], [(122, 82, 44), (146, 102, 58), (98, 66, 38)], 'bands')}

def egg(kind, cracks):
    r = random.Random(17); f = smooth(r, reach=2); i = blank(); shell, spots, look = SHELLS[kind]
    for y in range(16):
        for x in range(16): i.putpixel((x, y), shell[min(3, max(0, int(f[y, x] * 2.2 + (1 - y / 15) * 1.8)))] + (255,))
    for _ in range({'blots': 13, 'specks': 30, 'bands': 9, 'streaks': 12}[look]):
        x, y, c = r.randrange(16), r.randrange(16), r.choice(spots)
        shape = {'blots': lambda: ((0, 0), (1, 0), (0, 1), (1, 1))[:r.choice((1, 2, 2, 4))], 'specks': lambda: ((0, 0),),
                 'bands': lambda: tuple((k, (k // 3) % 2) for k in range(r.randint(3, 6))), 'streaks': lambda: tuple((k // 2, k) for k in range(r.randint(2, 4)))}[look]()
        for dx, dy in shape: i.putpixel(((x + dx) % 16, (y + dy) % 16), c + (255,))
    dark = (44, 32, 26, 255)
    lines = [[(4, 6), (4, 7), (5, 7), (6, 7), (6, 8), (7, 8), (8, 8), (8, 7), (9, 7)]][:cracks]
    if cracks > 1: lines += [[(0, 8), (1, 8), (1, 7), (2, 7), (3, 7), (10, 7), (10, 8), (11, 8), (12, 8), (12, 7), (13, 7), (14, 7), (14, 8), (15, 8)], [(7, 9), (7, 10), (6, 10), (6, 11)], [(8, 6), (9, 6), (9, 5), (9, 4)], [(11, 9), (11, 10), (12, 10)]]
    for line in lines:
        for x, y in line: i.putpixel((x, y), dark)
    return i

def icon(rows, palette):
    i = blank()
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': i.putpixel((x, y), palette[c] + (255,))
    return i

HIDE = icon([
    '................',
    '..oo.......oo...',
    '.oaboo..ooobao..',
    '.oabbbooabbbbo..',
    '..obcbbabbcbo...',
    '..obbdbbbbdbo...',
    '...obbbccbbbo...',
    '...obbcddcbbo...',
    '...obbbddbbbo...',
    '...oebcbbcbbo...',
    '..oebbbbbbbbbo..',
    '..oebdbbcbbdbo..',
    '.oeebbooobbbbbo.',
    '.oebbo...oobbeo.',
    '..ooo......ooo..',
    '................'], dict(o=(42, 44, 38), a=(140, 137, 108), b=(100, 102, 83), c=(123, 123, 99), d=(66, 68, 58), e=(80, 82, 68)))
SADDLE_ROWS = [
    '................',
    '...n............',
    '..wn........n...',
    '..ww.......wn...',
    '..wllk....kww...',
    '..kllllwwlllw...',
    '..kmllllllllkrr.',
    '.ktmmmmmmmmmkrRr',
    '.ktttrrrrtttkrr.',
    '..ktctctctctk...',
    '..kctctctctck...',
    '..kttrrrrrttk...',
    '..kcccccccsck...',
    '...s.skks.s.....',
    '......kb........',
    '......kk........']
SADDLE_TONES = dict(n=(222, 208, 172), w=(98, 72, 48), l=(160, 112, 70), m=(120, 78, 46), k=(48, 30, 22), t=(33, 72, 88), r=(158, 58, 40), R=(116, 40, 32), c=(222, 208, 172), s=(188, 170, 134), b=(214, 200, 168))

DECK = icon([
    '................',
    '.n...........n..',
    '.kwwwwwwwwwwwk..',
    '.kw.........wk..',
    '.kw.llll.llllk..',
    '.kwllllllllllrr.',
    '.kwmmmmmmmmmmrr.',
    '.kwwwwwwwwwwwwk.',
    '.kkkkkkkkkkkkkk.',
    '..ccccccccccc...',
    '..tttottttott...',
    '..ttotottotot...',
    '..totttootttt...',
    '..ttotottotot...',
    '...s.s.s.s.s....',
    '................'], dict(n=(222, 208, 172), w=(110, 82, 56), k=(58, 40, 29), l=(150, 102, 62), m=(98, 60, 36), r=(204, 148, 62), c=(220, 206, 168), t=(52, 72, 45), o=(204, 148, 62), s=(186, 168, 130)))
TOWER = icon([
    '............o...',
    '............orr.',
    '............orcr',
    '............orr.',
    '.n..........n...',
    '.kwwwwwwwwwwk...',
    '.k...k...k..k...',
    '.kwwwwwwwwwwk...',
    '.klllll.eeeek...',
    '.kmmmmm.eeeek...',
    '.kkkkkkkkkkkk...',
    '..k..k..k..k....',
    '.ttcttttcttttt..',
    '.tcccttcccttct..',
    '.ttcttttcttttt..',
    '..s.s.s.s.s.s...'], dict(n=(222, 208, 172), o=(72, 52, 36), w=(122, 92, 62), k=(66, 46, 32), l=(150, 102, 62), m=(98, 60, 36), e=(134, 94, 56), r=(162, 62, 42), c=(226, 212, 172), t=(50, 78, 58), s=(126, 44, 34)))
BASKETS = icon([
    '................',
    '....ssssssss....',
    '...sttttttttts..',
    '..sttcttctttcts.',
    '..stcoctcoctcts.',
    '..sttcttctttcts.',
    '.nsnttttttttnsn.',
    '.wkwwttttttwwkw.',
    '.wllwkcttckwllw.',
    '.wllwkctckkwllw.',
    '.wewewk..kwewew.',
    '.kwewek..kewewk.',
    '.wewewk..kwewew.',
    '.kwewek..kewewk.',
    '..kkkk....kkkk..',
    '................'], dict(n=(222, 208, 172), w=(134, 100, 62), e=(104, 76, 48), k=(58, 40, 29), l=(150, 102, 62), s=(52, 30, 22), t=(46, 82, 86), c=(222, 186, 92), o=(232, 220, 188)))
MEAT_ROWS = [
    '................',
    '.........kkkk...',
    '.......kkaabbk..',
    '......kaabbbbbk.',
    '.....kabbbccbbk.',
    '....kabbbcwwcbk.',
    '....kabbbcwwcbk.',
    '...kabbbbbccbbk.',
    '...kabbbbbbbbdk.',
    '...kbbfbbbbbdk..',
    '...kbbbfbbbdk...',
    '....kbbbbddk....',
    '...nnkdddkk.....',
    '.nnenkkkk.......',
    '.nnn............',
    '..nn............']
RAW = icon(MEAT_ROWS, dict(k=(66, 24, 26), a=(214, 110, 98), b=(178, 62, 60), c=(226, 168, 150), d=(128, 40, 44), f=(220, 150, 134), w=(236, 226, 200), n=(232, 222, 196), e=(186, 170, 136)))
COOKED = icon(MEAT_ROWS, dict(k=(48, 26, 16), a=(190, 124, 70), b=(146, 84, 44), c=(172, 110, 64), d=(98, 54, 30), f=(88, 48, 28), w=(222, 206, 170), n=(222, 206, 170), e=(172, 152, 116)))
SADDLES = {'triceratops': icon(SADDLE_ROWS, SADDLE_TONES),
           'parasaurolophus': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (136, 54, 36), 'r': (206, 150, 58), 'R': (172, 118, 42), 'c': (228, 212, 170)}), 'ankylosaurus': DECK,
           'brachiosaurus': TOWER, 'pteranodon': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (52, 86, 114), 'r': (216, 150, 54), 'R': (178, 116, 40), 'c': (232, 220, 186)}),
           'tyrannosaurus': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (44, 39, 42), 'r': (158, 50, 38), 'R': (112, 32, 28), 'c': (230, 214, 178)}),
           'gallimimus': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (36, 76, 104), 'r': (178, 78, 40), 'R': (142, 56, 30), 'c': (232, 220, 186)}),
           'stegosaurus': BASKETS, 'allosaurus': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (78, 48, 30), 'r': (96, 132, 88), 'R': (70, 104, 68), 'c': (224, 204, 156)}),
           'pachyrhinosaurus': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (54, 68, 98), 'r': (196, 84, 52), 'R': (160, 60, 40), 'c': (236, 232, 220)}),
           'nanuqsaurus': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (136, 38, 42), 'r': (74, 84, 108), 'R': (54, 62, 84), 'c': (238, 232, 220)}),
           'dinosaur': icon(SADDLE_ROWS, {**SADDLE_TONES, 't': (128, 56, 38), 'r': (226, 210, 172), 'R': (196, 178, 136), 'c': (60, 40, 32)})}
# What each kind builds its nest from: river mud and ferns, green rushes, volcanic ash and dead wood, forest soil and old bones.
MUDS = {'triceratops': mud(), 'parasaurolophus': mud(((52, 48, 32), (66, 60, 40), (82, 74, 48), (98, 90, 58), (116, 106, 70))),
        'ankylosaurus': mud(((46, 43, 43), (58, 54, 53), (72, 67, 64), (88, 81, 76), (106, 98, 90))), 'velociraptor': mud(((40, 30, 24), (52, 39, 30), (64, 48, 36), (78, 59, 44), (94, 72, 54))),
        'brachiosaurus': mud(((58, 40, 28), (74, 52, 36), (92, 66, 45), (110, 81, 56), (130, 98, 70))), 'pteranodon': mud(((96, 94, 86), (116, 114, 104), (136, 133, 121), (156, 152, 138), (176, 172, 157))), 'tyrannosaurus': mud(((34, 26, 24), (46, 34, 30), (58, 43, 36), (72, 54, 44), (90, 68, 54))),
        'gallimimus': mud(((104, 80, 54), (126, 98, 68), (146, 116, 82), (166, 134, 98), (184, 154, 116))),
        'stegosaurus': mud(((46, 40, 28), (60, 52, 36), (76, 66, 46), (92, 81, 58), (110, 98, 72))), 'allosaurus': mud(((36, 32, 28), (48, 43, 36), (62, 55, 46), (76, 68, 56), (94, 84, 70))),
        'pachyrhinosaurus': mud(((92, 100, 112), (126, 136, 148), (168, 178, 190), (204, 213, 222), (232, 238, 243))), 'nanuqsaurus': mud(((104, 114, 128), (140, 151, 165), (180, 191, 203), (212, 221, 229), (238, 243, 247))),
        'diplodocus': mud(((62, 48, 34), (80, 62, 44), (98, 78, 56), (118, 96, 70), (138, 116, 88))),
        'compsognathus': mud(((58, 48, 32), (74, 62, 40), (90, 76, 50), (108, 92, 62), (126, 108, 74))),
        'spinosaurus': mud(((42, 40, 30), (54, 52, 38), (68, 66, 46), (84, 80, 56), (100, 96, 68))),
        'quetzalcoatlus': mud(((100, 96, 88), (120, 116, 106), (140, 136, 124), (160, 156, 142), (180, 176, 160))),
        'baryonyx': mud(((40, 40, 30), (52, 52, 38), (64, 64, 46), (78, 78, 56), (94, 92, 66))),
        'protoceratops': mud(((122, 70, 42), (144, 86, 52), (164, 104, 64), (184, 124, 80), (204, 148, 100))),
        'oviraptor': mud(((128, 80, 50), (150, 98, 62), (170, 118, 76), (190, 140, 94), (208, 162, 116))),
        'dilophosaurus': mud(((104, 52, 36), (126, 66, 44), (146, 82, 54), (166, 100, 66), (186, 122, 84))),
        'pachycephalosaurus': mud(((112, 62, 40), (134, 78, 50), (154, 96, 62), (174, 116, 78), (194, 138, 98))),
        'therizinosaurus': mud(((44, 34, 24), (58, 46, 32), (72, 58, 40), (88, 72, 50), (106, 88, 62))),
        'troodon': mud(((38, 34, 28), (50, 44, 36), (62, 56, 44), (76, 68, 54), (92, 84, 66))),
        'iguanodon': mud(((48, 38, 26), (62, 50, 34), (76, 62, 42), (92, 76, 52), (110, 92, 64))),
        'microraptor': mud(((40, 34, 26), (52, 46, 34), (66, 58, 44), (80, 72, 56), (96, 88, 70))),
        'deinonychus': mud(((110, 56, 36), (132, 72, 46), (152, 90, 58), (172, 110, 72), (192, 132, 90))),
        'kentrosaurus': mud(((42, 36, 28), (56, 48, 36), (70, 60, 46), (86, 74, 56), (102, 90, 68)))}
LITTERS = {'triceratops': litter(), 'parasaurolophus': litter(((50, 64, 32), (62, 78, 38), (76, 92, 46)), ((84, 118, 54), (106, 140, 64), (132, 160, 80), (72, 100, 48))),
           'ankylosaurus': litter(((60, 54, 46), (74, 66, 54), (88, 78, 62)), ((128, 112, 78), (104, 92, 66), (142, 126, 92), (84, 92, 60))),
           'velociraptor': litter(((48, 38, 28), (60, 47, 33), (74, 58, 40)), ((206, 194, 160), (120, 82, 50), (92, 60, 40), (150, 106, 62))),
           'brachiosaurus': litter(((40, 56, 34), (52, 70, 40), (66, 86, 48)), ((96, 124, 58), (74, 104, 52), (134, 112, 62), (116, 146, 72))),
           'pteranodon': litter(((104, 98, 84), (122, 116, 98), (140, 133, 112)), ((206, 202, 186), (168, 152, 118), (148, 134, 104), (224, 222, 210))),
           'tyrannosaurus': litter(((40, 32, 26), (52, 41, 31), (66, 52, 38)), ((214, 202, 170), (96, 40, 32), (84, 66, 44), (128, 98, 62))),
           'gallimimus': litter(((112, 94, 54), (132, 112, 64), (150, 130, 78)), ((188, 166, 100), (206, 186, 122), (48, 44, 50), (164, 86, 48))),
           'stegosaurus': litter(((62, 50, 32), (78, 63, 40), (96, 78, 50)), ((136, 104, 58), (158, 126, 74), (84, 98, 56), (116, 84, 50))),
           'allosaurus': litter(((46, 44, 30), (58, 56, 38), (72, 68, 46)), ((206, 194, 160), (112, 92, 58), (74, 84, 50), (134, 60, 42))),
           'pachyrhinosaurus': litter(((60, 45, 35), (78, 59, 45), (96, 74, 56)), ((126, 99, 73), (150, 122, 92), (66, 50, 40), (176, 152, 122))),
           'nanuqsaurus': litter(((168, 178, 190), (190, 199, 209), (210, 218, 225)), ((236, 240, 243), (250, 250, 248), (128, 136, 150), (92, 98, 112))),
           'diplodocus': litter(((54, 60, 36), (68, 76, 44), (84, 92, 54)), ((112, 132, 62), (136, 154, 76), (124, 96, 58), (92, 112, 56))),
           'compsognathus': litter(((60, 54, 34), (74, 66, 42), (90, 80, 50)), ((196, 186, 150), (150, 138, 84), (112, 100, 60), (176, 120, 70))),
           'spinosaurus': litter(((44, 52, 34), (56, 66, 40), (70, 82, 48)), ((206, 196, 166), (96, 120, 64), (134, 150, 80), (150, 140, 110))),
           'quetzalcoatlus': litter(((108, 102, 88), (126, 120, 104), (144, 138, 120)), ((214, 210, 196), (176, 162, 130), (150, 140, 112), (232, 230, 220))),
           'baryonyx': litter(((44, 52, 32), (56, 66, 40), (70, 80, 48)), ((96, 122, 66), (120, 140, 76), (206, 200, 178), (140, 120, 72))),
           'protoceratops': litter(((140, 90, 56), (160, 106, 66), (178, 124, 80)), ((190, 172, 120), (158, 140, 90), (210, 200, 170), (120, 112, 70))),
           'oviraptor': litter(((146, 96, 60), (166, 114, 72), (184, 132, 88)), ((60, 50, 44), (40, 34, 30), (208, 196, 168), (176, 120, 70))),
           'dilophosaurus': litter(((118, 62, 42), (138, 78, 52), (158, 96, 64)), ((214, 200, 168), (132, 120, 80), (96, 104, 62), (180, 140, 90))),
           'pachycephalosaurus': litter(((126, 72, 46), (146, 90, 58), (166, 108, 72)), ((190, 170, 120), (150, 132, 86), (110, 116, 70), (214, 202, 172))),
           'therizinosaurus': litter(((46, 56, 34), (58, 70, 42), (72, 86, 50)), ((78, 110, 56), (98, 132, 64), (150, 104, 60), (190, 160, 110))),
           'troodon': litter(((40, 38, 30), (52, 48, 38), (64, 60, 46)), ((80, 96, 60), (62, 72, 48), (206, 200, 186), (120, 104, 80))),
           'iguanodon': litter(((48, 58, 34), (60, 72, 42), (74, 88, 52)), ((86, 116, 56), (104, 136, 66), (140, 110, 64), (176, 150, 100))),
           'microraptor': litter(((42, 40, 32), (54, 50, 40), (66, 62, 48)), ((56, 82, 60), (44, 66, 50), (24, 26, 28), (110, 96, 72))),
           'deinonychus': litter(((124, 66, 44), (144, 82, 54), (164, 100, 66)), ((200, 184, 150), (140, 124, 84), (100, 104, 64), (60, 44, 34))),
           'kentrosaurus': litter(((44, 50, 36), (56, 62, 44), (70, 76, 54)), ((60, 86, 64), (76, 104, 74), (130, 104, 70), (164, 140, 100)))}
TWIGS = {'triceratops': twig(), 'parasaurolophus': twig(((62, 78, 38), (82, 100, 48), (104, 124, 60), (126, 146, 76))), 'ankylosaurus': twig(((82, 74, 66), (104, 95, 84), (126, 116, 102), (148, 138, 122))),
         'velociraptor': twig(((148, 134, 104), (176, 162, 130), (202, 190, 156), (222, 212, 180))),
         'brachiosaurus': twig(((72, 50, 34), (94, 66, 44), (118, 86, 58), (140, 106, 74))), 'pteranodon': twig(((142, 134, 118), (166, 158, 140), (188, 181, 162), (208, 202, 184))), 'tyrannosaurus': twig(((154, 140, 110), (182, 168, 136), (208, 196, 162), (228, 218, 188))), 'gallimimus': twig(((136, 114, 64), (164, 140, 82), (188, 166, 104), (208, 190, 130))),
         'stegosaurus': twig(((70, 52, 36), (92, 69, 47), (114, 88, 60), (136, 108, 76))), 'allosaurus': twig(((142, 130, 102), (170, 158, 126), (196, 185, 152), (216, 207, 176))),
         'pachyrhinosaurus': twig(((62, 52, 46), (82, 70, 61), (104, 90, 78), (126, 111, 97))), 'nanuqsaurus': twig(((150, 144, 128), (178, 172, 154), (202, 197, 180), (222, 218, 204))),
         'diplodocus': twig(((76, 56, 38), (98, 74, 50), (122, 94, 64), (144, 114, 80))),
         'compsognathus': twig(((94, 78, 52), (116, 98, 66), (138, 120, 84), (160, 142, 104))),
         'spinosaurus': twig(((70, 82, 46), (92, 104, 58), (114, 126, 72), (136, 148, 88))),
         'quetzalcoatlus': twig(((150, 142, 124), (172, 164, 146), (194, 186, 168), (214, 208, 190))),
         'baryonyx': twig(((150, 140, 118), (176, 166, 142), (200, 192, 168), (220, 214, 194))),
         'protoceratops': twig(((92, 70, 48), (114, 88, 60), (136, 108, 76), (158, 130, 94))),
         'oviraptor': twig(((84, 64, 44), (106, 82, 56), (128, 102, 72), (150, 124, 90))),
         'dilophosaurus': twig(((164, 150, 124), (188, 176, 150), (210, 200, 176), (228, 220, 200))),
         'pachycephalosaurus': twig(((96, 74, 50), (118, 92, 64), (140, 112, 80), (162, 134, 98))),
         'therizinosaurus': twig(((72, 52, 34), (94, 70, 46), (116, 90, 60), (138, 110, 76))),
         'troodon': twig(((60, 52, 42), (80, 70, 56), (100, 88, 70), (122, 108, 86))),
         'iguanodon': twig(((74, 56, 36), (96, 74, 48), (118, 94, 62), (140, 114, 78))),
         'microraptor': twig(((58, 50, 40), (78, 68, 54), (98, 86, 68), (120, 106, 84))),
         'deinonychus': twig(((154, 138, 110), (180, 164, 134), (204, 190, 160), (224, 212, 184))),
         'kentrosaurus': twig(((62, 54, 42), (82, 72, 56), (104, 92, 72), (126, 112, 90)))}
# The eggs of the creative menu: hide and markings of the animal. Older ones were drawn by hand.
def spawn_egg(hide, mark, seed):
    i = blank(); r = random.Random(seed); widths = [4, 6, 8, 10, 10, 10, 10, 10, 10, 10, 10, 8, 6, 4]
    for y, w in enumerate(widths, 2):
        for x in range(8 - w // 2, 8 + w // 2): i.putpixel((x, y), hide + (255,))
    for _ in range(7):
        x, y = r.randint(4, 10), r.randint(4, 13)
        for dx, dy in ((0, 0), r.choice(((1, 0), (0, 1))), r.choice(((1, 1), (0, 0), (-1, 1)))):
            if i.getpixel((x + dx, y + dy))[3]: i.putpixel((x + dx, y + dy), mark + (255,))
    return i
for k, (hide, mark) in enumerate((('stegosaurus', ((97, 82, 51), (196, 108, 58))), ('allosaurus', ((76, 87, 65), (176, 60, 42))), ('pachyrhinosaurus', ((80, 60, 45), (146, 131, 122))), ('nanuqsaurus', ((222, 227, 232), (54, 58, 68))), ('diplodocus', ((96, 96, 82), (140, 66, 42))), ('plesiosaurus', ((48, 66, 74), (214, 210, 186))), ('mosasaurus', ((32, 38, 44), (214, 182, 60))), ('compsognathus', ((150, 140, 88), (66, 60, 34))), ('spinosaurus', ((132, 116, 88), (168, 66, 40))), ('quetzalcoatlus', ((210, 210, 204), (126, 38, 36))), ('ichthyosaurus', ((60, 78, 96), (214, 208, 188))), ('archelon', ((44, 54, 48), (190, 182, 152))),
                                 ('sarcosuchus', ((70, 74, 44), (24, 26, 18))), ('baryonyx', ((96, 104, 74), (196, 190, 160))), ('protoceratops', ((176, 146, 104), (90, 66, 44))),
                                 ('oviraptor', ((42, 34, 28), (100, 122, 150))), ('dilophosaurus', ((96, 86, 56), (222, 150, 50))), ('pachycephalosaurus', ((146, 98, 58), (214, 204, 176))),
                                 ('therizinosaurus', ((128, 82, 46), (220, 210, 184))), ('troodon', ((88, 80, 66), (198, 226, 120))), ('carnotaurus', ((150, 64, 44), (52, 36, 30))),
                                 ('iguanodon', ((104, 112, 66), (206, 200, 160))), ('microraptor', ((30, 34, 38), (70, 150, 150))), ('deinonychus', ((86, 74, 60), (160, 84, 46))), ('kentrosaurus', ((150, 124, 80), (130, 70, 40))))):
    save(spawn_egg(*mark, 40 + k), f'item/{hide}_spawn_egg')
    (A / f'models/item/{hide}_spawn_egg.json').write_text(json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dinosaurs:item/{hide}_spawn_egg'}}, indent=2) + '\n')
    (A / f'items/{hide}_spawn_egg.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{hide}_spawn_egg'}}, indent=2) + '\n')
# Fir twigs for the nests in the snow, on the part of the picture the frond faces use.
i = blank(); r = random.Random(3); NEEDLE = [(38, 66, 56), (52, 84, 68), (70, 104, 82), (206, 218, 226)]
for left in (0, 8):
    for y in range(6, 16):
        i.putpixel((left + 3 + (y // 4) % 2, y), (74, 56, 42, 255))
        for x in range(8):
            d = abs(x - 3.5 - (y // 4) % 2); reach = 1.2 + (y - 5) % 4
            if 0.5 < d < reach and y < 15: i.putpixel((left + x, y), NEEDLE[3 if r.random() < 0.16 else min(2, int(r.random() * 1.4 + d * 0.5))] + (255,))
save(i, 'block/nest_fir')
KINDS = tuple(SHELLS); SLIM = ('velociraptor', 'pteranodon', 'compsognathus', 'oviraptor', 'dilophosaurus', 'troodon', 'microraptor', 'deinonychus'); STAGES = ('', '_cracked', '_hatching')
def part(kind, what): return f'nest_{what}' if kind == 'triceratops' else f'{kind}_nest_{what}'
for kind in KINDS:
    save(MUDS[kind], 'block/' + part(kind, 'mud')); save(LITTERS[kind], 'block/' + part(kind, 'litter')); save(TWIGS[kind], 'block/' + part(kind, 'twig'))
    for n, stage in enumerate(STAGES): save(egg(kind, n), f'block/{kind}_egg{stage}')
for t, n in ((HIDE, 'dinosaur_hide'), (RAW, 'dinosaur_meat'), (COOKED, 'cooked_dinosaur_meat'), *((t, k + '_saddle') for k, t in SADDLES.items())): save(t, 'item/' + n)

# ---- models ----------------------------------------------------------------------------------------------------
SIDES = ('north', 'south', 'west', 'east', 'up', 'down')
def cube(x, y, z, w, h, d, tex, yaw=0.0, tip=0.0, origin=None, seed=0):
    """Each face takes a piece of the texture of its own size, so nothing is stretched."""
    r = random.Random(seed * 7 + int(x * 31 + y * 17 + z * 13)); faces = {}
    for s in SIDES:
        a, b = (w, h) if s in ('north', 'south') else (d, h) if s in ('west', 'east') else (w, d)
        a, b = min(a, 16), min(b, 16); u, v = round(r.uniform(0, 16 - a) * 2) / 2, round(r.uniform(0, 16 - b) * 2) / 2
        faces[s] = {'uv': [u, v, round(u + a, 2), round(v + b, 2)], 'texture': '#' + tex}
    e = {'from': [round(v, 3) for v in (x, y, z)], 'to': [round(v, 3) for v in (x + w, y + h, z + d)], 'faces': faces}
    if yaw or tip: e['rotation'] = {'origin': [round(v, 3) for v in (origin or (x + w / 2, y + h / 2, z + d / 2))], 'x': 0, 'y': round(yaw, 2), 'z': round(tip, 2)}
    return e

def egg_parts(cx, y, cz, size, yaw=0.0, tip=0.0, slim=False):
    """Stacked slabs, widest below the middle. size 1 = the egg standing by itself: 8 wide, 11 tall; a raptor's is slim, 6 by 9."""
    out = []; o = (cx, y + 4.5 * size, cz)
    for w, lo, hi in ((4, 0, 1), (6, 1, 5), (4, 5, 8), (2, 8, 9)) if slim else ((6, 0, 1), (8, 1, 7), (6, 7, 10), (4, 10, 11)):
        e = cube(cx - w * size / 2, y + lo * size, cz - w * size / 2, w * size, (hi - lo) * size, w * size, 'egg', yaw, tip, o)
        for s in ('north', 'south', 'west', 'east'): e['faces'][s]['uv'] = [round(8 - w / 2, 2), round(13 - hi, 2), round(8 + w / 2, 2), round(13 - lo, 2)]
        for s in ('up', 'down'): e['faces'][s]['uv'] = [round(8 - w / 2, 2), round(5 - w / 2, 2) if w < 9 else 0, round(8 + w / 2, 2), round(5 + w / 2, 2)]
        out.append(e)
    return out

def nest(eggs, kind):
    """A mound of mud almost two blocks across, with a bowl of ferns in it."""
    slim = kind in SLIM
    r = random.Random(5); parts = []
    for k in range(14):                                     # the wall, in lumps
        a = k * 2 * math.pi / 14 + r.uniform(-0.06, 0.06); far = 11.2 + r.uniform(-0.5, 0.5); tall = r.uniform(5.2, 8.0)
        x, z = 8 + math.sin(a) * far, 8 + math.cos(a) * far; w, d = r.uniform(5.2, 6.4), r.uniform(4.6, 6.0)
        parts.append(cube(x - w / 2, -0.2 - k * 0.013, z - d / 2, w, tall, d, 'mud', math.degrees(a) + r.uniform(-9, 9), seed=k))
    for k in range(12):                                     # its foot, spreading out
        a = (k + 0.5) * 2 * math.pi / 12 + r.uniform(-0.1, 0.1); far = 14 + r.uniform(-0.6, 0.5); tall = r.uniform(1.6, 3.4)
        x, z = 8 + math.sin(a) * far, 8 + math.cos(a) * far; w, d = r.uniform(5.5, 7), r.uniform(3.6, 5)
        parts.append(cube(x - w / 2, -0.5 - k * 0.013, z - d / 2, w, tall, d, 'mud', math.degrees(a) + r.uniform(-14, 14), seed=40 + k))
    for k, (yaw, high) in enumerate(((0, 2.4), (45, 2.63), (22, 2.87))): parts.append(cube(-0.2 + k * 0.3, -0.1 - k * 0.02, -0.2 + k * 0.3, 16.4 - k * 0.6, high, 16.4 - k * 0.6, 'litter', yaw, seed=70 + k))
    for k in range(13):                                     # twigs across the rim
        a = r.uniform(0, 6.28); far = r.uniform(9, 12.5); x, z = 8 + math.sin(a) * far, 8 + math.cos(a) * far; l = r.uniform(6, 11)
        parts.append(cube(x - l / 2, 5.2 + k * 0.17, z - 0.45, l, 0.9, 0.9, 'twig', math.degrees(a) + r.uniform(-35, 35), r.uniform(-16, 16), seed=90 + k))
    for k in range(9):                                      # fern tips hanging over it
        a = k * 2 * math.pi / 9 + r.uniform(-0.2, 0.2); far = 8.6; x, z = 8 + math.sin(a) * far, 8 + math.cos(a) * far; l = r.uniform(7, 10); u = 8 * (k % 2)
        face = {'uv': [u, 6, u + 8, 15], 'texture': '#frond'}
        parts.append({'from': [round(x - 2.6, 2), round(6.4 + k * 0.11, 2), round(z, 2)], 'to': [round(x + 2.6, 2), round(6.4 + k * 0.11, 2), round(z + l, 2)],
                      'rotation': {'origin': [round(x, 2), round(6.4 + k * 0.11, 2), round(z, 2)], 'x': round(r.uniform(8, 26), 1), 'y': round(math.degrees(a), 2), 'z': 0},
                      'shade_direction_override': 'up', 'faces': {'up': face, 'down': face}})
    for cx, cz, yaw, tip in ((5.6, 5.4, 12, 8), (10.9, 7.0, 40, -9), (6.8, 11.0, 71, -6))[:eggs]: parts += egg_parts(cx, 2.4, cz, 0.8 if slim else 0.66, yaw, tip, slim)
    if kind in ('tyrannosaurus', 'allosaurus'):             # the biggest of them all
        big = 1.32 if kind == 'tyrannosaurus' else 1.14
        wide = lambda p: [round(min(32, max(-16, 8 + (p[0] - 8) * big)), 3), round(p[1] * big, 3), round(min(32, max(-16, 8 + (p[2] - 8) * big)), 3)]
        for e in parts:
            e['from'], e['to'] = wide(e['from']), wide(e['to'])
            if 'rotation' in e: e['rotation']['origin'] = wide(e['rotation']['origin'])
    return parts

FRONDS = {'spinosaurus': 'giant_fern', 'quetzalcoatlus': 'cycad', 'triceratops': 'giant_fern', 'parasaurolophus': 'giant_fern', 'ankylosaurus': 'cycad', 'velociraptor': 'giant_fern', 'brachiosaurus': 'giant_leaf', 'pteranodon': 'cycad', 'tyrannosaurus': 'giant_fern', 'gallimimus': 'cycad', 'stegosaurus': 'giant_fern', 'allosaurus': 'giant_fern', 'pachyrhinosaurus': 'nest_fir', 'nanuqsaurus': 'nest_fir', 'diplodocus': 'giant_fern', 'compsognathus': 'giant_fern',
          'baryonyx': 'giant_leaf', 'protoceratops': 'cycad', 'oviraptor': 'cycad', 'dilophosaurus': 'giant_fern', 'pachycephalosaurus': 'cycad',
          'therizinosaurus': 'giant_leaf', 'troodon': 'giant_fern', 'iguanodon': 'giant_leaf', 'microraptor': 'nest_fir', 'deinonychus': 'cycad', 'kentrosaurus': 'nest_fir'}
def nest_textures(kind): return {'mud': B + part(kind, 'mud'), 'litter': B + part(kind, 'litter'), 'twig': B + part(kind, 'twig'), 'frond': B + FRONDS[kind], 'egg': f'{B}{kind}_egg', 'particle': B + part(kind, 'mud')}
SMALL = {'gui': {'rotation': [30, 225, 0], 'scale': [0.42, 0.42, 0.42]}, 'ground': {'translation': [0, 2, 0], 'scale': [0.2, 0.2, 0.2]},
         'fixed': {'scale': [0.35, 0.35, 0.35]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.25, 0.25, 0.25]},
         'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.28, 0.28, 0.28]}}
for kind in KINDS:
    for n in range(4): js(A / f'models/block/{kind}_nest_{n}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': nest_textures(kind), 'elements': nest(n, kind), 'display': SMALL})
    js(A / f'blockstates/{kind}_nest.json', {'variants': {f'eggs={n}': {'model': f'{B}{kind}_nest_{n}'} for n in range(4)}})
    js(A / f'items/{kind}_nest.json', {'model': {'type': 'minecraft:model', 'model': f'{B}{kind}_nest_3'}})

HOLD = {'gui': {'rotation': [20, 30, 0], 'translation': [0, 2, 0], 'scale': [1.15, 1.15, 1.15]}, 'ground': {'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]}, 'fixed': {'translation': [0, 3, 0], 'scale': [0.9, 0.9, 0.9]},
        'thirdperson_righthand': {'rotation': [60, 0, 0], 'translation': [0, 4, 1], 'scale': [0.6, 0.6, 0.6]}, 'firstperson_righthand': {'rotation': [0, 20, 0], 'translation': [0, 5, 0], 'scale': [0.6, 0.6, 0.6]}}
for kind in KINDS:
    variants = {}
    for k, stage in enumerate(STAGES):
        n = f'{kind}_egg{stage}'
        js(A / f'models/block/{n}.json', {'parent': 'minecraft:block/block', 'textures': {'egg': B + n, 'particle': B + n}, 'elements': egg_parts(8, 0, 8, 1, slim=kind in SLIM), 'display': HOLD})
        variants[f'hatch={k}'] = [{'model': B + n, **({'y': y} if y else {})} for y in (0, 90, 180, 270)]
    js(A / f'blockstates/{kind}_egg.json', {'variants': variants})
    js(A / f'items/{kind}_egg.json', {'model': {'type': 'minecraft:model', 'model': f'{B}{kind}_egg'}})
for n in ('dinosaur_hide', 'dinosaur_meat', 'cooked_dinosaur_meat'):
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dinosaurs:item/{n}'}}); js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}'}})

for kind, (rows, tones) in {'triceratops': (SADDLE_ROWS, SADDLE_TONES['t']), 'parasaurolophus': (SADDLE_ROWS, (136, 54, 36)), 'ankylosaurus': (None, (52, 72, 45)), 'brachiosaurus': (None, (50, 78, 58)),
                            'pteranodon': (SADDLE_ROWS, (52, 86, 114)), 'tyrannosaurus': (SADDLE_ROWS, (44, 39, 42)), 'gallimimus': (SADDLE_ROWS, (36, 76, 104)), 'stegosaurus': (None, (46, 82, 86)),
                            'allosaurus': (SADDLE_ROWS, (78, 48, 30)), 'pachyrhinosaurus': (SADDLE_ROWS, (54, 68, 98)), 'nanuqsaurus': (SADDLE_ROWS, (136, 38, 42)), 'dinosaur': (SADDLE_ROWS, (128, 56, 38))}.items():      # the cloth is a layer of its own that takes a dye
    n = f'{kind}_saddle'; cloth = blank()
    for y in range(16):
        for x in range(16):
            if SADDLES[kind].getpixel((x, y))[:3] == tones and SADDLES[kind].getpixel((x, y))[3]: cloth.putpixel((x, y), (255, 255, 255, 255))
    save(cloth, f'item/{n}_cloth')
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dinosaurs:item/{n}', 'layer1': f'dinosaurs:item/{n}_cloth'}})
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}', 'tints': [{'type': 'minecraft:constant', 'value': -1},
        {'type': 'minecraft:dye', 'default': (0xFF000000 | tones[0] << 16 | tones[1] << 8 | tones[2]) - (1 << 32)}]}})
    if kind != 'dinosaur':       # the old saddles of each kind are no longer made, nor dyed
        (D / f'recipe/{n}_dyed.json').unlink(missing_ok=True); continue
    js(D / f'recipe/{n}_dyed.json', {'type': 'minecraft:crafting_dye', 'dye': '#minecraft:dyes', 'group': 'dyed_saddle', 'result': {'id': f'dinosaurs:{n}'}, 'target': f'dinosaurs:{n}'})
js(D.parent / 'minecraft/tags/item/cauldron_can_remove_dye.json', {'values': [f'dinosaurs:{k}_saddle' for k in SADDLES]})

# ---- data ------------------------------------------------------------------------------------------------------
def one(name): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': name}], 'condition': {'type': 'minecraft:survives_explosion'}}
old_nest = (D / 'loot_table/blocks/triceratops_nest.json').read_text()
for kind in KINDS:
    js(D / f'loot_table/blocks/{kind}_egg.json', {'type': 'minecraft:block', 'pools': [one(f'dinosaurs:{kind}_egg')], 'random_sequence': f'dinosaurs:blocks/{kind}_egg'})
    if kind != 'triceratops': (D / f'loot_table/blocks/{kind}_nest.json').write_text(old_nest.replace('triceratops', kind))
def some(name, least, most):
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': name, 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': least, 'max': most}},
            {'type': 'minecraft:enchanted_count_increase', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}, 'enchantment': 'minecraft:looting'}]}]}
CLAWS = {'spinosaurus': (2, 3), 'quetzalcoatlus': (0, 1), 'tyrannosaurus': (2, 4), 'velociraptor': (0, 2), 'pteranodon': (0, 1), 'gallimimus': (0, 1), 'allosaurus': (1, 3), 'nanuqsaurus': (1, 2), 'baryonyx': (1, 2), 'dilophosaurus': (0, 1), 'therizinosaurus': (2, 4), 'carnotaurus': (1, 2), 'deinonychus': (1, 2)}
for n, hide, bone, meat in (('tyrannosaurus', (4, 7), (3, 6), (4, 8)), ('triceratops', (3, 5), (1, 3), (4, 7)), ('brachiosaurus', (7, 11), (4, 8), (9, 14)), ('parasaurolophus', (2, 4), (1, 2), (3, 5)),
                            ('ankylosaurus', (3, 5), (2, 4), (3, 6)), ('velociraptor', (0, 2), (0, 2), (1, 2)), ('pteranodon', (0, 1), (0, 2), (1, 2)), ('gallimimus', (1, 2), (1, 2), (1, 3)),
                            ('stegosaurus', (3, 6), (2, 4), (4, 7)), ('allosaurus', (3, 5), (2, 4), (3, 6)), ('pachyrhinosaurus', (4, 6), (1, 3), (4, 7)), ('nanuqsaurus', (2, 4), (2, 3), (2, 5)), ('diplodocus', (6, 10), (4, 7), (8, 12)),
                            ('plesiosaurus', (2, 4), (2, 4), (3, 6)), ('mosasaurus', (5, 8), (4, 7), (6, 10)),
                            ('spinosaurus', (4, 6), (3, 5), (4, 7)), ('quetzalcoatlus', (1, 3), (1, 3), (2, 4)), ('ichthyosaurus', (1, 2), (1, 2), (2, 3)), ('archelon', (3, 5), (2, 4), (3, 6)),
                            ('sarcosuchus', (3, 5), (2, 4), (3, 6)), ('baryonyx', (2, 3), (1, 3), (2, 4)), ('protoceratops', (0, 1), (0, 1), (1, 2)),
                            ('dilophosaurus', (1, 2), (1, 2), (1, 3)), ('pachycephalosaurus', (1, 3), (1, 2), (2, 4)),
                            ('therizinosaurus', (4, 7), (3, 5), (5, 8)), ('carnotaurus', (2, 4), (2, 3), (3, 5)),
                            ('iguanodon', (3, 5), (2, 4), (4, 7)), ('deinonychus', (1, 3), (1, 2), (2, 3)), ('kentrosaurus', (2, 4), (1, 3), (2, 4))):
    js(D / f'loot_table/entities/{n}.json', {'type': 'minecraft:entity', 'pools': [some('dinosaurs:dinosaur_hide', *hide), some('minecraft:bone', *bone), some('dinosaurs:dinosaur_meat', *meat), *([some('dinosaurs:dinosaur_claw', *CLAWS[n])] if n in CLAWS else [])], 'random_sequence': f'dinosaurs:entities/{n}'})
# One saddle for every kind that can be ridden; it takes that kind's shape once it is on.
js(D / 'recipe/dinosaur_saddle.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': {'H': 'dinosaurs:dinosaur_hide', 'P': '#minecraft:planks', 'B': 'minecraft:bone'},
    'pattern': ['BPB', 'HHH', 'H H'], 'result': {'id': 'dinosaurs:dinosaur_saddle'}})
for kind in SADDLES:
    if kind != 'dinosaur': (D / f'recipe/{kind}_saddle.json').unlink(missing_ok=True)
for way, ticks in (('smelting', 200), ('smoking', 100), ('campfire_cooking', 600)):
    js(D / f'recipe/cooked_dinosaur_meat_{way}.json', {'type': f'minecraft:{way}', 'category': 'food', 'cookingtime': ticks, 'experience': 0.35, 'ingredient': 'dinosaurs:dinosaur_meat', 'result': {'id': 'dinosaurs:cooked_dinosaur_meat'}})
js(D / 'recipe/leather_from_dinosaur_hide.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ['dinosaurs:dinosaur_hide'], 'result': {'id': 'minecraft:leather', 'count': 2}})
js(D / 'tags/item/triceratops_food.json', {'values': ['dinosaurs:cycad', 'dinosaurs:horsetail', 'dinosaurs:giant_fern', 'dinosaurs:giant_leaf', 'minecraft:fern', 'minecraft:large_fern']})
PLANTS = ['dinosaurs:cycad', 'dinosaurs:horsetail', 'dinosaurs:giant_fern', 'dinosaurs:giant_leaf', 'minecraft:fern', 'minecraft:large_fern']
js(D / 'tags/item/parasaurolophus_food.json', {'values': PLANTS + ['minecraft:apple', 'minecraft:sweet_berries', 'minecraft:melon_slice', 'minecraft:seagrass', '#minecraft:leaves']})
js(D / 'tags/item/gallimimus_food.json', {'values': PLANTS + ['#minecraft:villager_plantable_seeds', 'minecraft:sweet_berries', 'minecraft:glow_berries', 'minecraft:apple', 'minecraft:wheat']})
js(D / 'tags/item/ankylosaurus_food.json', {'values': PLANTS + ['minecraft:carrot', 'minecraft:potato', 'minecraft:beetroot', 'minecraft:brown_mushroom', 'minecraft:red_mushroom']})
js(D / 'tags/item/brachiosaurus_food.json', {'values': PLANTS + ['#minecraft:leaves', 'minecraft:apple']})
js(D / 'tags/item/pteranodon_food.json', {'values': ['#minecraft:fishes', '#minecraft:meat', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/tyrannosaurus_food.json', {'values': ['#minecraft:meat', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'loot_table/entities/compsognathus.json', {'type': 'minecraft:entity', 'pools': [some('dinosaurs:dinosaur_meat', 0, 1)], 'random_sequence': 'dinosaurs:entities/compsognathus'})      # too small for hide or bones
js(D / 'tags/item/compsognathus_food.json', {'values': ['#minecraft:meat', '#minecraft:fishes', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/velociraptor_food.json', {'values': ['#minecraft:meat', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/stegosaurus_food.json', {'values': PLANTS + ['#minecraft:leaves', 'minecraft:brown_mushroom', 'minecraft:red_mushroom', 'minecraft:apple', 'minecraft:moss_block']})
js(D / 'tags/item/pachyrhinosaurus_food.json', {'values': PLANTS + ['minecraft:sweet_berries', 'minecraft:wheat', 'minecraft:hay_block', 'minecraft:carrot', 'minecraft:potato', 'minecraft:beetroot', 'dinosaurs:fir_leaves', 'minecraft:spruce_leaves']})
js(D / 'tags/item/allosaurus_food.json', {'values': ['#minecraft:meat', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/plesiosaurus_food.json', {'values': ['#minecraft:fishes']})
js(D / 'tags/item/spinosaurus_food.json', {'values': ['#minecraft:fishes', '#minecraft:meat', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/quetzalcoatlus_food.json', {'values': ['#minecraft:fishes', '#minecraft:meat', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/ichthyosaurus_food.json', {'values': ['#minecraft:fishes']})
# the river swamp, the badlands and the canyon; the Sarcosuchus cannot be won, so it has no food
js(D / 'loot_table/entities/oviraptor.json', {'type': 'minecraft:entity', 'pools': [some('dinosaurs:dinosaur_meat', 0, 1), some('minecraft:feather', 0, 2)], 'random_sequence': 'dinosaurs:entities/oviraptor'})
js(D / 'tags/item/baryonyx_food.json', {'values': ['#minecraft:fishes']})
js(D / 'tags/item/protoceratops_food.json', {'values': PLANTS + ['minecraft:sweet_berries', 'minecraft:dead_bush', 'minecraft:cactus', 'minecraft:carrot', 'minecraft:beetroot']})
js(D / 'tags/item/oviraptor_food.json', {'values': ['#minecraft:eggs', 'minecraft:sweet_berries', 'minecraft:glow_berries', '#minecraft:villager_plantable_seeds']})
js(D / 'tags/item/dilophosaurus_food.json', {'values': ['#minecraft:meat', '#minecraft:fishes', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/pachycephalosaurus_food.json', {'values': PLANTS + ['minecraft:sweet_berries', 'minecraft:apple', 'minecraft:melon_slice', 'minecraft:carrot', 'minecraft:wheat']})
js(D / 'tags/item/archelon_food.json', {'values': ['minecraft:kelp', 'minecraft:dried_kelp', 'minecraft:seagrass', '#minecraft:fishes']})
js(D / 'tags/item/diplodocus_food.json', {'values': PLANTS + ['minecraft:short_grass', 'minecraft:tall_grass', 'minecraft:wheat', 'minecraft:hay_block', 'minecraft:sweet_berries', 'minecraft:kelp']})
js(D / 'tags/item/nanuqsaurus_food.json', {'values': ['#minecraft:meat', '#minecraft:fishes', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
# the forests by night and by day; the Carnotaurus cannot be won, so it has no food
js(D / 'loot_table/entities/troodon.json', {'type': 'minecraft:entity', 'pools': [some('dinosaurs:dinosaur_meat', 0, 1), some('minecraft:feather', 0, 2)], 'random_sequence': 'dinosaurs:entities/troodon'})
js(D / 'tags/item/therizinosaurus_food.json', {'values': PLANTS + ['#minecraft:leaves', 'minecraft:apple', 'minecraft:sweet_berries', 'minecraft:glow_berries', 'minecraft:melon_slice']})
js(D / 'tags/item/troodon_food.json', {'values': ['#minecraft:meat', '#minecraft:fishes', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
# more forest kinds and the canyon pack; the Deinonychus is won only from the egg, so it has no food
js(D / 'loot_table/entities/microraptor.json', {'type': 'minecraft:entity', 'pools': [some('dinosaurs:dinosaur_meat', 0, 1), some('minecraft:feather', 0, 2)], 'random_sequence': 'dinosaurs:entities/microraptor'})
js(D / 'tags/item/iguanodon_food.json', {'values': PLANTS + ['#minecraft:leaves', 'minecraft:apple', 'minecraft:sweet_berries', 'minecraft:melon_slice', 'minecraft:wheat']})
js(D / 'tags/item/microraptor_food.json', {'values': ['#minecraft:meat', '#minecraft:fishes', '#minecraft:eggs', 'dinosaurs:dinosaur_meat', 'dinosaurs:cooked_dinosaur_meat']})
js(D / 'tags/item/kentrosaurus_food.json', {'values': PLANTS + ['#minecraft:leaves', 'minecraft:brown_mushroom', 'minecraft:red_mushroom', 'minecraft:apple', 'minecraft:sweet_berries']})
js(D / 'tags/block/warms_eggs.json', {'values': ['#minecraft:campfires', '#minecraft:fire', 'minecraft:lava', 'minecraft:magma_block', 'minecraft:furnace', 'minecraft:blast_furnace', 'minecraft:smoker']})

if len(sys.argv) > 1:
    names = [f'block/{k}_egg{s}' for k in KINDS for s in STAGES] + [f'block/{part(k, w)}' for k in KINDS for w in ('mud', 'litter', 'twig')] + ['item/' + n for n in ('dinosaur_hide', 'dinosaur_meat', 'cooked_dinosaur_meat', *(k + '_saddle' for k in SADDLES))]
    sheet = Image.new('RGB', (8 * 180, -(-len(names) // 8) * 180), (139, 139, 139))
    for k, n in enumerate(names):
        t = Image.open(A / f'textures/{n}.png').convert('RGBA').resize((160, 160), Image.NEAREST); sheet.paste(t, (10 + k % 8 * 180, 10 + k // 8 * 180), t)
    sheet.save(sys.argv[1])
