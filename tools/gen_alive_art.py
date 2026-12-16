#!/usr/bin/env python3
"""The carcass a hunt leaves (alive/CarcassBlock): textures, the three stage models, blockstate and loot. Needs Pillow.
     python3 tools/gen_alive_art.py [preview.png]
The model lies head to the north (-z) and is turned by FACING. Stage 0 fresh, 1 picked over, 2 bare bones."""
import json, pathlib, random, sys
from PIL import Image
ROOT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
A = ROOT / 'assets/dinosaurs'
D = ROOT / 'data/dinosaurs'
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')

def mix(a, b, t): return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)

# ---- textures --------------------------------------------------------------------------------------------------
BONE, BONE_DARK, BONE_LIGHT = (222, 212, 186), (170, 156, 128), (242, 236, 218)
MEAT, MEAT_DARK, MEAT_LIGHT, FAT = (150, 34, 36), (96, 18, 24), (190, 64, 58), (226, 196, 170)

def bone(stain):
    """Old bone: pale, a little darker along the grain every few rows, a few pits; stain > 0 tints it with blood."""
    r = random.Random(11 + int(stain * 10))
    img = Image.new('RGBA', (16, 16))
    blots = [(r.randrange(16), r.randrange(10), r.choice((3, 5, 8))) for _ in range(3)] if stain else []
    for y in range(16):
        for x in range(16):
            c = BONE
            if y % 5 == 0: c = mix(BONE, BONE_DARK, 0.35)                # the grain runs along every piece
            elif y % 5 == 1: c = mix(BONE, BONE_LIGHT, 0.5)
            if r.random() < 0.06: c = mix(c, BONE_DARK, 0.6)             # pits
            if stain:
                blood = max(0, (y - 9) / 7) + sum(max(0, 1 - ((x - bx) ** 2 + (y - by) ** 2) / rr) for bx, by, rr in blots)
                if blood > 0.25: c = mix(c, MEAT_DARK if blood > 0.7 else MEAT, min(0.75, 0.25 + blood * 0.4))
            img.putpixel((x, y), c)
    return img

def meat(old):
    """Raw meat in long fibres, with streaks of fat and sinew; picked-over meat is darker and drier, with less fat."""
    r = random.Random(23 if old else 5)
    base, dark, light = (MEAT, MEAT_DARK, MEAT_LIGHT) if not old else ((116, 34, 30), (70, 22, 20), (142, 58, 46))
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        row = r.random()
        for x in range(16):
            band = (x + y // 3) % 4
            c = light if band == 0 else dark if band == 3 else base       # fibres, slanting a little
            if row < 0.18 and r.random() < 0.7: c = mix(c, FAT, 0.75 if not old else 0.35)   # a streak of fat across
            if r.random() < 0.05: c = mix(c, dark, 0.7)
            img.putpixel((x, y), c)
    return img

# ---- models ----------------------------------------------------------------------------------------------------
def el(f, t, tex, rot=None):
    e = {'from': list(f), 'to': list(t), 'faces': {d: {'texture': tex} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}
    if rot: e['rotation'] = rot
    return e

# rib arches along the back, tallest at the chest; (z, height)
RIBS = [(1, 5), (3.5, 5.5), (6, 5.5), (8.5, 5), (11, 4)]

def skeleton(rib_tex):
    parts = [el((7.25, 0, -3), (8.75, 1.5, 19), '#bone'),                        # spine, out over the tail
             el((5.75, 0, -7), (10.25, 3, -2.5), '#bone'),                        # skull
             el((6.5, 0, -9.5), (9.5, 1.5, -7), '#bone'),                         # snout
             el((6, 0, -2.5), (10, 1, 0), '#bone'),                               # jaw hinge, neck
             el((2.5, 0, 13), (4.5, 1.25, 18.5), '#bone'),                        # thigh bones splayed out
             el((11.5, 0, 13), (13.5, 1.25, 18.5), '#bone'),
             el((6.5, 1.25, 14), (9.5, 2.5, 16), '#bone')]                        # hip
    for z, h in RIBS:
        parts += [el((4, 0, z), (5, h - 1, z + 1), rib_tex),                      # left and right post
                  el((11, 0, z), (12, h - 1, z + 1), rib_tex),
                  el((4.5, h - 1, z), (11.5, h, z + 1), rib_tex)]                 # over the top
    return parts

def models():
    tex = lambda b: {'bone': f'dinosaurs:block/{b}', 'stained': 'dinosaurs:block/carcass_bone_stained',
                     'meat': 'dinosaurs:block/carcass_meat', 'old': 'dinosaurs:block/carcass_meat_old', 'particle': 'dinosaurs:block/carcass_meat'}
    fresh = skeleton('#stained') + [el((5, 0, 0), (11, 4, 12), '#meat'),          # the torso, still full
                                    el((4.25, 0, 12), (11.75, 3, 17), '#meat'),   # haunches
                                    el((6.5, 0, -2.5), (9.5, 2, 0.5), '#meat'),   # neck
                                    el((7, 1.5, 17), (9, 2.5, 21), '#meat')]      # tail stump
    picked = skeleton('#stained') + [el((5.5, 0, 2), (10.5, 2.5, 10), '#old'),
                                     el((5, 0, 12.5), (8.5, 2, 16), '#old'),
                                     el((6.75, 0, -2), (9.25, 1.25, 0.5), '#old')]
    bones = skeleton('#bone')
    for name, parts, bone_tex in (('carcass_fresh', fresh, 'carcass_bone_stained'), ('carcass_picked', picked, 'carcass_bone_stained'),
                                  ('carcass_bones', bones, 'carcass_bone')):
        t = tex(bone_tex)
        t['bone'] = 'dinosaurs:block/carcass_bone' if name == 'carcass_bones' else 'dinosaurs:block/carcass_bone_stained'
        if name == 'carcass_bones': t['particle'] = 'dinosaurs:block/carcass_bone'
        js(A / f'models/block/{name}.json', {'textures': t, 'elements': parts})
    states = {}
    for stage, name in enumerate(('carcass_fresh', 'carcass_picked', 'carcass_bones')):
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v = {'model': f'dinosaurs:block/{name}'}
            if y: v['y'] = y
            states[f'facing={facing},stage={stage}'] = v
    js(A / 'blockstates/carcass.json', {'variants': states})

def loot():
    def stage(n): return {'condition': 'minecraft:block_state_property', 'block': 'dinosaurs:carcass', 'properties': {'stage': str(n)}}
    def count(lo, hi): return [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    js(D / 'loot_table/blocks/carcass.json', {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'conditions': [stage(0)], 'entries': [{'type': 'minecraft:item', 'name': 'dinosaurs:dinosaur_meat', 'functions': count(1, 2)}]},
        {'rolls': 1, 'conditions': [stage(1)], 'entries': [{'type': 'minecraft:item', 'name': 'dinosaurs:dinosaur_meat'}]},
        {'rolls': 1, 'conditions': [{'condition': 'minecraft:inverted', 'term': stage(0)}],
         'entries': [{'type': 'minecraft:item', 'name': 'minecraft:bone', 'functions': count(1, 3)}]}],
        'random_sequence': 'dinosaurs:blocks/carcass'})

def main():
    out = A / 'textures/block'
    images = {'carcass_bone': bone(0), 'carcass_bone_stained': bone(1), 'carcass_meat': meat(False), 'carcass_meat_old': meat(True)}
    for name, img in images.items():
        img.save(out / f'{name}.png')
    models()
    loot()
    if len(sys.argv) > 1:
        sheet = Image.new('RGBA', (16 * 4 + 6, 16), (90, 90, 90, 255))
        for k, img in enumerate(images.values()):
            sheet.alpha_composite(img, (k * 18, 0))
        sheet.resize((sheet.width * 8, sheet.height * 8), Image.NEAREST).save(sys.argv[1])

main()
