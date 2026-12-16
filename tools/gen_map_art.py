#!/usr/bin/env python3
"""The fossil map: an old sheet of field paper with a skull drawn on it and a red cross. Texture, model and item file. Needs Pillow.
     python3 tools/gen_map_art.py [preview.png]"""
import json, pathlib, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A = ROOT / 'assets/dinosaurs'
I = 'dinosaurs:item/'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
def hexa(c): return tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)) + (255,)
INK = {k: hexa(v) for k, v in {
    'k': '3d2817',                                                  # outline
    'p': 'e8d7a5', 'P': 'd5bf85', 'q': 'b59a5e', 'Q': '977b45',     # paper, light to the turned-over edges
    'b': '7a5630',                                                  # sepia ink: the trail
    's': 'f4ecd4', 'S': 'cdbd95', 'e': '3a2716',                    # the skull
    'R': 'b8331f', 'r': '83231a'}.items()}                          # the red cross
def art(rows):
    rows = rows.strip('\n').split('\n'); i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    assert len(rows) == 16, len(rows)
    for y, row in enumerate(rows):
        assert len(row) == 16, (len(row), row)
        for x, c in enumerate(row):
            if c != '.': i.putpixel((x, y), INK[c])
    return i

# The sheet, darker towards its edges. A skull drawn at the top, a trail of ink dashes from the bottom left to the red cross.
MAP = art('''
................
..kkkkkkkkkkkk..
.kPppPpppPppPqk.
.kppkkkkkkkppqk.
.kpkssssssSkpqk.
.kpkseeseeSkpqk.
.kpkseeseeSkpqk.
.kpksssbSSSkpqk.
.kppksSsSskppqk.
.kpppkkkkkpppqk.
.kpbpppPpRpRpqk.
.kppbpbbpPrppqk.
.kpppppbpRpRpqk.
.kQqPppppPpqQqk.
..kkkkkkkkkkkk..
................''')

def save(img, name): p = A / f'textures/{name}.png'; p.parent.mkdir(parents=True, exist_ok=True); img.save(p)
save(MAP, 'item/fossil_map')
js(A / 'models/item/fossil_map.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': I + 'fossil_map'}})
js(A / 'items/fossil_map.json', {'model': {'type': 'minecraft:model', 'model': I + 'fossil_map'}})

if len(sys.argv) > 1:
    sheet = Image.new('RGB', (420, 210), (139, 139, 139))
    big = MAP.resize((200, 200), Image.NEAREST); sheet.paste(big, (5, 5), big)
    for k, s in enumerate((1, 2, 4)):
        t = MAP.resize((16 * s, 16 * s), Image.NEAREST); sheet.paste(t, (230 + k * 60, 80), t)
    sheet.save(sys.argv[1])

# Nobody left maps lying about: you draw your own, once a tooth tells you what rock to look for.
D = A.parent.parent / 'data/dinosaurs'
js(D / 'recipe/fossil_map.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
   'ingredients': ['minecraft:map', 'dinosaurs:fossil_tooth', 'minecraft:bone'], 'result': {'id': 'dinosaurs:fossil_map'}})
