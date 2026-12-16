#!/usr/bin/env python3
"""The cart a Triceratops pulls: a plank bed on two big wheels, a bench for two, a chest behind it and two shafts out
front.   python3 tools/dinos/cart.py [preview.png]"""
import sys
from dinokit import Model, skin, preview
import saddlery

M = Model(256); M.hip = 12
root = M.bone('root', None, (0, 0, 0))
bed = M.bone('bed', root, (0, 11, 0))
bed.box(-11, 0, -14, 22, 2, 28, 'wood').pair(10, 2, -14, 1, 6, 28, 'wood').box(-10, 2, -14, 20, 5, 1, 'wood').box(-10, 2, 13, 20, 5, 1, 'wood')
bed.box(-9, 6, -7, 18, 2, 5, 'beam').pair(8, 2, -6, 1, 4, 3, 'beam').box(-9, 8, -3, 18, 4, 1, 'beam')
bed.box(-8, 2, 3, 16, 8, 9, 'chest').box(-12, -4, -1, 24, 2, 2, 'beam')
def wheel(side):
    w = M.bone(f'{side}_wheel', root, (13 if side == 'left' else -13, 8, 0))
    x = 0 if side == 'left' else -2
    w.box(x, -8, -3, 2, 16, 6, 'rim').box(x, -3, -8, 2, 6, 16, 'rim').box(x, -6, -6, 2, 12, 12, 'rim').box(x - 1 if side == 'left' else x, -1, -1, 3, 2, 2, 'beam')
wheel('left'); wheel('right')
shaft = M.bone('shaft', root, (0, 12, -14), (-6, 0, 0))
shaft.pair(6, -1, -26, 2, 2, 26, 'beam').box(-8, -1, -28, 16, 2, 2, 'beam').box(-3, 0, -28, 6, 3, 2, 'leather')

import numpy as np
from dinokit import ramp, hash2
GROUND = [(60, 46, 40), (74, 58, 48), (88, 70, 58)]
MATS = saddlery.mats(GROUND, GROUND, GROUND, lambda run, across: run * 0)
OAK = [(70, 48, 28), (98, 70, 42), (128, 94, 58), (156, 118, 74), (180, 142, 92)]
def plank(bone, box, side, x, y, z, fine, n1, n2, up):
    """Pale oak boards with dark seams between them and a darker grain."""
    long = z if box.d >= box.w else x; cross = x if box.d >= box.w else z
    if side in ('west', 'east'): cross = y
    seam = np.floor(cross + 300) % 4 == 0; grain = hash2(np.floor(cross + 300), np.floor(long / 5 + 300), 9) - 0.5
    return ramp(OAK, 2.5 + grain * 1.0 + (fine - 0.5) * 0.5 - seam * 1.6)
def rim(bone, box, side, x, y, z, fine, n1, n2, up):
    """A wheel: an iron-dark rim, pale spokes, a dark hub."""
    r = np.hypot(y, z); spoke = (np.abs(y) < 1) | (np.abs(z) < 1) | (np.abs(np.abs(y) - np.abs(z)) < 0.8)
    c = np.where((r > 6.2)[..., None], ramp([(40, 36, 34), (60, 54, 50), (78, 72, 66)], 1 + fine), ramp(OAK, 2.8 + (fine - 0.5) * 0.6))
    hollow = (r <= 6.2) & ~spoke & (r > 1.6) & (side in ('west', 'east'))
    return np.where(hollow[..., None], ramp(OAK, 0.3 + fine * 0.4), c)
MATS = {**MATS, 'wood': plank, 'rim': rim}
M.pack()
M.paint(skin([(90, 70, 50)] * 3, None, MATS))
M.save_texture('cart'); M.save_java('CartGeometry', 'tools/dinos/cart.py', public=True)
if len(sys.argv) > 1: preview(M, sys.argv[1], (10, (0, 10, 0)), (9, (0, 10, 0)), (9, (0, 10, -10)))
