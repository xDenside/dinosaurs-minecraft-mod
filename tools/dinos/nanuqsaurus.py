#!/usr/bin/env python3
"""Nanuqsaurus, the polar bear lizard: a small tyrant in a white winter coat.   python3 tools/dinos/nanuqsaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import saddlery, theropod

M = Model(512); K = 0.67
b = theropod.body(M, 43, 18, 17, 11, 4, K, 1.06, tail=((16, 8, 10, 15), (13, 7, 9, 15), (11, 6, 7, 15), (8, 4, 5, 15), (5, 3, 3, 12)), neck_up=-30)
head = M.bone('head', b['neck2'], (0, 2, -8), (34, 0, 0), (-4, 9), -44)
head.box(-7, -4, -8, 14, 11, 10).box(-5.5, -3, -14, 11, 9, 7, 'face').box(-4.5, -3, -21, 9, 8, 8, 'face').box(-4, -3, -23, 8, 6, 3, 'face')
head.pair(3, 5.5, -11, 3, 2, 4, 'brow').box(-2, 4.5, -20, 4, 1, 8, 'brow').box(-6, 6, -6, 12, 3, 8)
head.pair(5, 2, -10, 1, 3, 4, 'socket').pair(5.4, 2.6, -9.4, 1, 2, 2, 'eye', 0.2).pair(3.7, 1.6, -22.4, 1, 1, 2, 'nostril')
head.pair(6, -5, -5, 2, 8, 7).pair(6, 1, 0, 3, 7, 3, 'ruff').box(-6, 7, 0, 12, 3, 3, 'ruff')                  # cheeks and a collar behind the skull
head.box(-4, -4, -22, 8, 1, 14, 'mouth')
for k, n in enumerate((2, 3, 3, 2, 2, 2)): head.pair(3.4 if k < 3 else 4.2, -3 - n, -22.4 + k * 2.3, 1, n, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -3, -2), (11, 0, 0), (-6, 1), -44)
jaw.box(-6, -5, -5, 12, 5, 7).box(-4.5, -4, -13, 9, 4, 9).box(-3.5, -4, -20, 7, 3, 8, 'face').box(-3.5, -1.4, -18, 7, 1, 13, 'mouth').box(-2, -0.8, -16, 4, 1, 10, 'tongue').box(-4, -8, -9, 8, 4, 9, 'ruff')
for k, n in enumerate((2, 2, 2, 1)): jaw.pair(2.6 if k < 2 else 3.4, -1, -20 + k * 2.6, 1, n, 1, 'tooth')
# the coat: loose overlapping tufts along the back, throat and tail
def tufts(bone, w, y, zs, h=3, d=6, lean=0):
    for n, z in enumerate(zs): bone.box(-w / 2 + (n % 2), y - (n % 2), z, w - 2 * (n % 2), h, d, 'ruff')
tufts(b['neck2'], 9, 5, (-9, -3)); tufts(b['neck'], 11, 6, (-10, -4, 2), 4); tufts(b['chest'], 13, 6, (-8, -2), 4); tufts(b['torso'], 12, 7, (-16, -10, -4), 3); tufts(b['hips'], 12, 8, (-6, 0, 6), 3)
b['neck'].box(-6, -12, -9, 12, 6, 12, 'ruff'); b['neck2'].box(-5, -10, -8, 10, 5, 11, 'ruff'); b['chest'].box(-6, -16, -8, 12, 5, 10, 'ruff').pair(7, -9, -8, 3, 12, 8, 'ruff')
for n, (w, y) in enumerate(((12, 7), (10, 6), (8, 5), (6, 3))): tufts(b[f'tail{n + 1}'], w, y, (2, 8), 3); b[f'tail{n + 1}'].pair(w / 2 + 1, -2, 4, 3, 4, 9, 'ruff')
b['tail5'].box(-5, 0, 3, 10, 2, 14, 'ruff').box(-3, -2, 8, 6, 3, 13, 'ruff')
theropod.saddle(M, b, K, 8, 9)
arm = M.bone('left_arm', b['chest'], (8, -9, -5), (38, 0, -8), (-7, 3), 0); arm.box(-2, -6, -2, 4, 8, 5).box(-0.5, -8, 0, 2, 8, 7, 'ruff')
fore = M.bone('left_forearm', arm, (0, -5, 0), (-78, 0, 0), (-6, 1), 0); fore.box(-1.5, -6, -1.5, 3, 7, 3).box(0, -7, 0, 2, 7, 5, 'ruff')
for x in (-1.5, 0.5): fore.box(x, -8.5, -2, 1, 3, 2, 'claw')
M.mirror(arm, b['chest'])
b['thigh'].box(-5, -10, 5, 8, 12, 5, 'ruff'); b['shin'].box(-3.5, -9, 3, 6, 9, 3, 'ruff'); b['meta'].box(-3, -5, -4, 6, 7, 8, 'ruff')
theropod.finish_legs(M, b)

COAT = [(58, 62, 74), (92, 98, 112), (128, 136, 150), (164, 172, 184), (194, 201, 210), (216, 222, 228), (232, 236, 239), (243, 245, 245), (250, 250, 248)]
FACE = [(26, 28, 36), (38, 41, 50), (54, 58, 68), (76, 81, 92), (104, 110, 120)]
def bars(along, n1, t): return np.clip((np.sin((along / 9 + (n1 - 0.5) * 0.8) * 2 * np.pi) - np.interp(t, (0.4, 0.7, 1), (1.1, 0.72, 0.35))) * 4, 0, 1)
def pattern(t, along, n1, n2, x): return -3.4 * bars(along, n1, t)              # an owl's dark bars, only on its back
def ruff(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y if side not in ('top', 'bottom') else z) / 4), 17)
    high = np.clip((y + box.y * 0) / 10, 0, 1); along = bone.along + z
    return ramp(COAT, 5.6 + strand * 1.7 - 1.3 * (1 - up) * (side not in ('top',)) - 3.2 * bars(along, n1, 0.55 + 0.45 * high) * (y > 2))
def face_(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(FACE, 1.2 + up * 1.2 + (fine - 0.5) * 1.1 + (n1 - 0.5) - 0.8 * (side == 'bottom'))
def special(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head': return (z < -5 + n2 * 3) & (y > -3), ramp(FACE, 1.6 + fine + n1)      # the dark mask runs back round the eyes
    if bone.name in ('left_foot', 'right_foot', 'left_meta', 'right_meta'): return np.ones_like(t, bool), ramp(FACE, 1.4 + fine * 1.2 + t)
def flakes(run, across):
    a, r = across % 10 - 5, run % 10 - 5; star = ((a == 0) & (np.abs(r) < 4)) | ((r == 0) & (np.abs(a) < 4)) | ((np.abs(a) == np.abs(r)) & (np.abs(a) < 3)); return np.where(star, 1, 0)
GROUND = [(104, 28, 34), (136, 38, 42), (164, 54, 54)]
CLOTH = saddlery.mats(GROUND, [(238, 232, 220), (208, 200, 188)], [(54, 62, 84), (74, 84, 108)], flakes)
M.pack()
M.paint(skin(COAT, pattern, {**CLOTH, 'eye': eye(((190, 150, 40), (250, 224, 110))), 'socket': [(16, 16, 22), (26, 26, 34)], 'nostril': [(12, 12, 16), (20, 20, 26)], 'brow': [(40, 42, 52), (70, 74, 86), (98, 102, 112)],
    'face': face_, 'ruff': ruff, 'mouth': [(96, 34, 40), (140, 56, 60)], 'tongue': [(150, 66, 70), (178, 88, 88)], 'tooth': [(206, 196, 168), (240, 234, 214)], 'claw': [(22, 22, 28), (44, 44, 52), (70, 70, 78)]},
    belly=(8, 7.8, 7.2, 6.6, 6.0, 5.6), limb=(5.0, 6.0, 6.8, 6.6), special=special, fur=5))
M.save_texture('nanuqsaurus'); M.save_cloth('nanuqsaurus', GROUND); M.save_java('NanuqsaurusGeometry', 'tools/dinos/nanuqsaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (7.6, (0, 34, 10)), (7.4, (0, 34, -10)), (15, (0, 54, -40)))
