#!/usr/bin/env python3
"""Pteranodon: model, texture and preview.   python3 tools/dinos/pteranodon.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, skin, eye, ramp, rot
from PIL import Image
import saddlery

M = Model(256); M.hip = 14
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 14, 0), span=(-6, 6), along=0)
body.box(-5, -5, -9, 10, 11, 12).box(-4, -4, 2, 8, 8, 9).box(-3, 5, -7, 6, 2, 12).box(-3, -6, -7, 6, 2, 8)
neck = M.bone('neck', body, (0, 2, -8), (-16, 0, 0), (-4, 4), -8); neck.box(-2.5, -4, -8, 5, 7, 10)
neck2 = M.bone('neck2', neck, (0, 0, -7), (-8, 0, 0), (-3, 3), -16); neck2.box(-2, -3, -7, 4, 6, 9)
head = M.bone('head', neck2, (0, 1, -6), (24, 0, 0), (-3, 4), -23)
head.box(-2.5, -3, -6, 5, 7, 7).box(-2, -2, -12, 4, 5, 7).box(-1.5, -2, -19, 3, 4, 8, 'bill').box(-1, -2, -26, 2, 3, 8, 'bill').box(-0.5, -2, -31, 1, 2, 6, 'bill')
head.pair(1.9, 0, -5, 1, 3, 3, 'socket').pair(2.2, 1, -4.5, 1, 2, 2, 'eye')
crest = M.bone('crest', head, (0, 3, -3), (-30, 0, 0), (-2, 4), 0); crest.box(-1, -1, -3, 2, 5, 10, 'crest').box(-0.5, 0, 6, 1, 4, 8, 'crest').box(-0.5, 1, 13, 1, 2, 6, 'crest')
jaw = M.bone('jaw', head, (0, -2, -3), (2, 0, 0), (-2, 1), -23); jaw.box(-1.5, -2, -13, 3, 2, 14, 'bill').box(-1, -1.5, -25, 2, 1, 13, 'bill')
tail = M.bone('tail', body, (0, 1, 10), (4, 0, 0), (-2, 2), 10); tail.box(-1, -1, 0, 2, 2, 6)
# A slim saddle, two riders close behind each other, held by belts in front of and behind the wings.
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-4, 5, -8, 8, 3, 18, 'blanket').pair(4, 3, -8, 1, 4, 18, 'blanket').box(-3, 8, -7, 6, 1, 7, 'leather').box(-3, 8, 2, 6, 1, 7, 'leather').box(-3, 8, 0, 6, 3, 2, 'wood').box(-3, 8, 9, 6, 4, 1, 'wood')
saddle.box(-3, 8, -9, 6, 3, 1, 'wood').pair(2, 11, -9, 1, 2, 1, 'bone').pair(5, -6, -9, 1, 13, 1, 'strap').box(-5, -6, -9, 10, 1, 1, 'strap').pair(4, -5, 10, 1, 10, 1, 'strap').box(-4, -5, 10, 8, 1, 1, 'strap')
# Wings: arm, forearm and the endless finger. The skin hangs behind the bones and is one pixel thick; it has bones of its
# own because it draws together when the wings fold.
def skinned(k, parent, pivot, along, *webs):
    name = 'left_wing' + (str(k) if k > 1 else ''); w = M.bone(name, parent, pivot, (0, 0, 0), (-1, 1), along)
    skin_ = M.bone(f'left_wing_web{k}', w, (0, 0, 0), (0, 0, 0), (-1, 1), along)
    for b in webs: skin_.box(*b, 'web')
    return w
w1 = skinned(1, body, (4, 4, -5), 0, (0, -0.5, 0, 14, 1, 17)); w1.box(0, -1.5, -2, 14, 3, 3, 'bone')
w2 = skinned(2, w1, (14, 0, 0), 14, (0, -0.5, 0, 18, 1, 16)); w2.box(0, -1, -2, 18, 2, 3, 'bone').box(15, -2, -5, 1, 1, 4, 'claw').box(17, -2, -5, 1, 1, 4, 'claw')
w3 = skinned(3, w2, (18, 0, 0), 32, (0, -0.5, -0.5, 16, 1, 13)); w3.box(0, -1, -2, 16, 2, 2, 'bone')
w4 = skinned(4, w3, (16, 0, 0), 48, (0, -0.5, -0.5, 8, 1, 9), (8, -0.5, -0.5, 6, 1, 5)); w4.box(0, -0.5, -2, 14, 1, 2, 'bone')
M.mirror(w1, body)
leg = M.bone('left_leg', body, (3, -1, 8), (62, 0, 0), (-9, 1), 0); leg.box(-1.5, -7, -1.5, 3, 8, 3)
shin = M.bone('left_shin', leg, (0, -6, 0), (14, 0, 0), (-9, 1), 0); shin.box(-1, -9, -1, 2, 10, 2)
foot = M.bone('left_foot', shin, (0, -9, 0), (10, 0, 0), (-4, 1), 0); foot.box(-1.5, -4, -1, 3, 4, 1, 'claw')
M.mirror(leg, body)

HIDE = [(52, 46, 44), (72, 62, 56), (96, 82, 70), (122, 105, 87), (148, 130, 107), (172, 154, 129), (194, 178, 153), (214, 200, 177), (230, 219, 200)]
WEB = [(66, 44, 36), (92, 60, 46), (120, 80, 58), (146, 102, 74), (170, 126, 94), (190, 150, 116)]
CREST = [(120, 34, 24), (164, 52, 30), (204, 84, 40), (230, 134, 66)]
def web(bone, box, side, x, y, z, fine, n1, n2, up):
    """Warm skin with long fibres, darker towards the trailing edge and paler where the light comes through."""
    far = np.clip((z - box.z) / 17, 0, 1); reach = bone.along + np.abs(x)
    v = 3.7 - far * 1.5 - reach / 62 * 1.3 + (n1 - 0.5) * 0.9 + (fine - 0.5) * 0.5 - 0.9 * ((np.floor(z + reach * 0.35) % 4) < 1) * (far > 0.12)
    v = np.where(z > box.z + box.d - 1.2, v - 1.0, v)
    return ramp(WEB, v + (0.7 if side == 'bottom' else 0))
def bone_(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, 2.2 + up * 1.2 + (fine - 0.5) - 1.4 * (n2 > 0.7))
def crest_(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(CREST, 0.6 + (z + 3) / 22 * 2.3 + (fine - 0.5) * 0.8)
def bill(bone, box, side, x, y, z, fine, n1, n2, up): return ramp([(86, 66, 44), (134, 104, 62), (178, 144, 88), (206, 176, 116)], np.interp(z, (-31, -20, -6), (0.4, 1.6, 2.5)) + up * 0.5 + (fine - 0.5) * 0.7)
def waves(run, across): return np.where(across % 5 == 0, 2, np.where((across + np.abs(run % 6 - 3)) % 5 == 2, 1, 0))
GROUND = [(40, 70, 96), (52, 86, 114), (66, 102, 130)]
CLOTH = saddlery.mats(GROUND, [(232, 220, 186), (204, 188, 150)], [(216, 150, 54), (178, 116, 40)], waves)
M.pack()
M.paint(skin(HIDE, lambda t, along, n1, n2, x: -1.1 * (n2 > 0.66) * (t > 0.5), {**CLOTH, 'eye': eye(((190, 110, 30), (240, 190, 80))), 'socket': [(34, 28, 26), (48, 40, 36)], 'web': web, 'bone': bone_, 'crest': crest_, 'bill': bill,
    'claw': [(44, 38, 34), (70, 60, 52)]}))
M.save_texture('pteranodon'); M.save_cloth('pteranodon', GROUND); M.save_java('PteranodonGeometry', 'tools/dinos/pteranodon.py')

# ---- standing on folded wings; PteranodonModel.java uses the same numbers ----------------------------------------
def unit(v): v = np.array(v, float); return v / np.linalg.norm(v)
def stand(low=20.0, pitch=-24):
    """Works out the turns that fold the wings, from where each part should point (x out, y DOWN, z back)."""
    names = {b.name: b for b in M.bones}; parent = rot(pitch, 0, 0); turns = {'body': (pitch, 0, 0)}
    for n, to, hang in (('left_wing', (0.36, 0.56, 0.62), (0.1, 0.8, -0.5)), ('left_wing2', (0.1, 0.9, -0.5), (-0.1, 0.3, 1)), ('left_wing3', (0.16, -0.66, 0.74), (0, 0.8, 0.6)), ('left_wing4', (-0.06, -0.3, 0.95), (0, 0.95, 0.3))):
        x = unit(to); z = np.array(hang, float); z = unit(z - x * (z @ x)); y = np.cross(z, x); R = np.column_stack([x, y, z]); L = parent.T @ R
        turns[n] = tuple(float(np.degrees(v)) for v in (np.arctan2(L[2, 1], L[2, 2]), np.arcsin(-L[2, 0]), np.arctan2(L[1, 0], L[0, 0]))); parent = R
    turns.update({'left_leg': (2 - pitch, 0, 0), 'left_shin': (16, 0, 0), 'left_foot': (-100, 0, 0), 'neck': (-20, 0, 0), 'neck2': (-6, 0, 0), 'head': (58, 0, 0), 'tail': (10, 0, 0)})
    keep = [(b, b.r, b.pivot) for b in M.bones]
    for n, (a, b, c) in turns.items():
        names[n].r = (a, b, c)
        if 'left' in n: names[n.replace('left', 'right')].r = (a, -b, -c)
    names['body'].pivot = (0, low, 0)
    for n in ('left_wing3', 'left_foot', 'right_wing3'): print(n, 'height', round(24 - names[n].matrix()[1, 3], 2), 'z', round(names[n].matrix()[2, 3], 1))
    print({k: tuple(round(v, 1) for v in t) for k, t in turns.items()}); return keep
if len(sys.argv) > 1:
    out = Image.new('RGB', (1500, 1860))
    out.paste(M.render(0, 88, 10, (1500, 620), (0, 14, 0)), (0, 0)); out.paste(M.render(35, 24, 6.5, (760, 620), (0, 14, 0)), (0, 620)); out.paste(M.render(60, 4, 13, (740, 620), (0, 18, -20)), (760, 620))
    stand(); names = {b.name: b for b in M.bones}
    for side in ('left', 'right'):
        for k, narrow in ((1, 0.35), (2, 0.4), (3, 0.3), (4, 0.4)):
            for b in names[f'{side}_wing_web{k}'].boxes: b.d = max(2, round(b.d * narrow))          # only for the picture
    out.paste(M.render(90, 0, 11, (760, 620), (0, 18, 0)), (0, 1240)); out.paste(M.render(35, 14, 11, (740, 620), (0, 18, 0)), (760, 1240)); out.save(sys.argv[1])
