#!/usr/bin/env python3
"""The field camera and the photograph: icons, item models, the camera's recipe and English lines. Needs Pillow.
     python3 tools/gen_camera_art.py [preview.png]"""
import json, pathlib, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A, D = ROOT / 'assets/dinosaurs', ROOT / 'data/dinosaurs'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')

def icon(rows, colours):
    i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.': i.putpixel((x, y), colours[ch] + (255,))
    return i

# An old field camera: dark hide over a wooden box, a brass viewfinder on top, a big round lens.
CAMERA = icon([
    '................',
    '................',
    '..bbbb..........',
    '..bBBb..........',
    '.kkkkkkkkkkkkkk.',
    '.khhhhhhhhhhhhk.',
    '.khHHHkkkkkHHhk.',
    '.khHHkgggggkHhk.',
    '.khHHkgGGGgkHhk.',
    '.khHHkgGwGgkHhk.',
    '.khHHkgggggkHhk.',
    '.khHHHkkkkkHHhk.',
    '.khhhhhhhhhhhhk.',
    '.kkkkkkkkkkkkkk.',
    '................',
    '................'],
    {'k': (34, 26, 22), 'h': (92, 60, 40), 'H': (70, 46, 32), 'b': (176, 138, 64), 'B': (222, 186, 98), 'g': (56, 70, 82), 'G': (88, 112, 128), 'w': (220, 236, 240)})
# A print with a white border: sky, a far ridge, and a long-necked shape against it.
PHOTO = icon([
    '................',
    '.wwwwwwwwwwwwww.',
    '.wsssssssssssSw.',
    '.wssssssssdssSw.',
    '.wsssssssdDssSw.',
    '.wssssssdDsssSw.',
    '.wrrsssdDrrssSw.',
    '.wrrrrdDDDDrrrw.',
    '.wgggDDDDDDDggw.',
    '.wgggDgDggDgggw.',
    '.wGGgDgDGgDgGGw.',
    '.wGGGGGGGGGGGGw.',
    '.wwwwwwwwwwwwww.',
    '.wwwwwwwwwwwwww.',
    '.vvvvvvvvvvvvvv.',
    '................'],
    {'w': (236, 230, 214), 'v': (176, 168, 150), 's': (186, 206, 214), 'S': (164, 186, 196), 'r': (128, 142, 140), 'g': (110, 136, 76), 'G': (86, 110, 60),
     'd': (60, 54, 48), 'D': (44, 40, 36)})

CAMERA.save(A / 'textures/item/field_camera.png'); PHOTO.save(A / 'textures/item/photograph.png')
for n in ('field_camera', 'photograph'):
    js(A / f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dinosaurs:item/{n}'}})
    js(A / f'items/{n}.json', {'model': {'type': 'minecraft:model', 'model': f'dinosaurs:item/{n}'}})
js(D / 'recipe/field_camera.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment',
   'key': {'I': 'minecraft:iron_ingot', 'H': 'dinosaurs:dinosaur_hide', 'G': 'minecraft:glass_pane', 'C': 'minecraft:copper_ingot'},
   'pattern': ['C  ', 'HHH', 'IGI'], 'result': {'id': 'dinosaurs:field_camera'}})

LANG = {
    'item.dinosaurs.field_camera': 'Field Camera',
    'item.dinosaurs.photograph': 'Photograph',
    'item.dinosaurs.photograph.of': 'Photograph of %s',
    'hint.dinosaurs.field_camera.1': 'Hold use to raise it and close in; let go to take the picture.',
    'hint.dinosaurs.field_camera.2': 'Each picture uses a sheet of paper.',
    'camera.dinosaurs.empty': 'Nothing in the picture.',
    'camera.dinosaurs.no_paper': 'No paper to print on.',
    'camera.dinosaurs.taken': 'Day %s, taken by %s',
    'camera.dinosaurs.moment.alpha': 'An alpha!',
    'camera.dinosaurs.moment.young': 'Only a youngster',
    'camera.dinosaurs.moment.rare': 'A rare coat',
    'camera.dinosaurs.moment.flying': 'On the wing',
    'camera.dinosaurs.moment.hunting': 'On the hunt',
    'camera.dinosaurs.moment.water': 'In the water',
    'camera.dinosaurs.moment.storm': 'In a thunderstorm',
    'camera.dinosaurs.moment.night': 'At night',
    'camera.dinosaurs.moment.ridden': 'With %s aboard',
    'journal.dinosaurs.photo': 'Photo',
    'journal.dinosaurs.photo.new': 'Photo in the journal',
}
lang = A / 'lang/en_us.json'; words = json.loads(lang.read_text()); words.update(LANG)
lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')

if len(sys.argv) > 1:
    sheet = Image.new('RGB', (2 * 180, 180), (139, 139, 139))
    for k, t in enumerate((CAMERA, PHOTO)): sheet.paste(t.resize((160, 160), Image.NEAREST), (10 + k * 180, 10), t.resize((160, 160), Image.NEAREST))
    sheet.save(sys.argv[1])
