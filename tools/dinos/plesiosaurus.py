#!/usr/bin/env python3
"""Plesiosaurus: model, texture and preview.   python3 tools/dinos/plesiosaurus.py [preview.png]
A broad flat body like a turtle without its shell, four long flippers, a long neck that it holds forward and a small head
full of needle teeth for catching fish. Dark above and pale below, like most things that swim. Two seats on its back."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp
import saddlery

M = Model(256); M.hip = 14
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 14, 0), (0, 0, 0), span=(-9, 10), along=0)
body.box(-14, -8, -22, 28, 17, 44).box(-12, -9, -16, 24, 2, 34).box(-11, 8, -18, 22, 3, 36).box(-10, -6, -27, 20, 13, 6).box(-9, -6, 21, 18, 12, 6)

# Two seats one behind the other, a strap round its middle. Hidden until someone puts it on.
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-10, 11, -16, 20, 1, 30, 'blanket').box(-12, 9, -15, 24, 2, 28, 'blanket').pair(13, -1, -14, 1, 10, 26, 'blanket')
saddle.box(-4, 12, -14, 8, 3, 2, 'wood').box(-4, 12, -12, 8, 1, 7, 'leather').box(-4, 12, -5, 8, 3, 2, 'wood')
saddle.box(-4, 12, -1, 8, 1, 7, 'leather').box(-4, 12, 6, 8, 3, 2, 'wood').box(-7, 12, 9, 14, 3, 3, 'roll')
saddle.pair(2, 15, -14, 1, 3, 1, 'bone').pair(2, 15, -1, 1, 3, 1, 'bone')
for z in (-9, 3): saddle.pair(14, -8, z, 1, 19, 3, 'strap').box(-14, -10, z, 28, 1, 3, 'strap')

# The neck: as long as the body, held out ahead and a little up.
parent, pivot, along = body, (0, 2, -26), -26
for k, (w, h, ln, tilt) in enumerate(((14, 12, 12, -8), (11, 10, 12, -3), (9, 8, 12, 0), (8, 7, 11, 2), (7, 6, 10, 3))):
    n = M.bone(f'neck{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along)
    n.box(-w / 2, -h / 2, -ln, w, h, ln + 3)
    parent, pivot, along = n, (0, 0, -ln + 1), along - ln
head = M.bone('head', parent, (0, 0, -8), (6, 0, 0), (-3, 4), -100)
head.box(-4, -2, -7, 8, 6, 8).box(-3, -2, -15, 6, 4, 8).box(-2, -2, -18, 4, 3, 3, 'lip')
head.pair(3.3, 1, -5, 1, 2, 3, 'socket').pair(3.7, 1.5, -4.5, 1, 1, 2, 'eye').pair(1, 2, -14, 1, 1, 1, 'nostril')
head.pair(2, -3, -16, 1, 1, 12, 'teeth')                                         # a row of needles that close outside the jaw
jaw = M.bone('jaw', head, (0, -2, -1), (2, 0, 0), (-3, 1), -100)
jaw.box(-3, -2, -15, 6, 2, 16).box(-2, -2, -17, 4, 2, 2, 'lip')

# A short tail with a small fin at the end.
parent, pivot, along = body, (0, 0, 26), 26
for k, (w, h, ln) in enumerate(((14, 11, 12), (10, 8, 12), (6, 5, 11), (3, 3, 9))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (-2 if k == 0 else 2, 0, 0), (-h / 2, h / 2), along)
    t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k == 3: t.box(-0.5, -4, 0, 1, 10, 9, 'fin')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln

# Four flippers, long and narrow like a wing, swept back. Each has an outer half that bends.
def flipper(name, at, length, width, sweep):
    a = M.bone(f'left_{name}', body, at, (0, -sweep, -6), (-2, 2), 0)
    a.box(0, -2, -width / 2, length, 3, width, 'flip').box(-1, -2.5, -width / 2 + 1, 4, 4, width - 2, 'flip')
    b = M.bone(f'left_{name}_tip', a, (length - 1, 0, 0), (0, 0, -4), (-1, 1), 0)
    b.box(0, -1.5, -width / 2 + 1, length * 2 // 3, 2, width - 3, 'flip').box(length * 2 // 3, -1.5, -width / 2 + 2, length // 3, 2, width - 6, 'flip')
    M.mirror(a, body)
flipper('front', (13, -5, -15), 18, 11, 28)
flipper('back', (12, -5, 15), 15, 10, 34)

HIDE = [(28, 36, 42), (36, 48, 56), (46, 60, 68), (58, 74, 80), (76, 92, 96), (104, 118, 116), (146, 154, 144), (192, 194, 176), (222, 220, 200)]
def pattern(t, along, n1, n2, x):
    """Pale dapples along the flanks, like light through water, thinning out on the back."""
    spot = (n2 > 0.72) & (t > 0.35) & (t < 0.85); return 1.3 * spot - 0.5 * ((n1 > 0.7) & (t > 0.8))
def flip(bone, box, side, x, y, z, fine, n1, n2, up):
    """Dark on top, pale underneath, with a paler trailing edge."""
    base = 1.6 if side == 'top' else 6.6 if side == 'bottom' else 3.4
    edge = (side == 'top') & (z > box.z + box.d - 2)
    return ramp(HIDE, base + (fine - 0.5) * 0.8 + (n1 - 0.5) * 0.6 + edge * 1.2 + ((n2 > 0.75) & (side == 'top')) * 1.4)
def teeth(bone, box, side, x, y, z, fine, n1, n2, up):
    """Needles with dark gaps between them."""
    gap = np.floor(z + 40) % 2 == 1; return np.where(gap[..., None], (40, 40, 36), ramp([(196, 190, 168), (236, 232, 214)], 0.5 + fine))
def fin(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, 1.5 + (fine - 0.5) * 0.7 + up * 0.8)
def stripes(run, across):
    """Sea-blue cloth with white waves."""
    band = across % 8; w = np.abs((run % 6) - 3); return np.where((band == 0) | (band == 7), 2, np.where(np.abs(band - 3.5 - (w - 1.5) * 0.8) < 0.9, 1, 0))
GROUND = [(30, 62, 96), (40, 78, 116), (52, 94, 136)]
CLOTH = saddlery.mats(GROUND, [(232, 226, 204), (206, 198, 172)], [(20, 34, 52), (32, 48, 70)], stripes)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'flip': flip, 'fin': fin, 'eye': eye(((30, 30, 26), (80, 76, 60))), 'socket': [(20, 26, 30), (30, 38, 44)],
    'nostril': [(14, 18, 20), (24, 30, 34)], 'lip': [(70, 84, 86), (100, 112, 110), (140, 148, 138)], 'teeth': teeth},
    belly=(8.2, 7.8, 6.4, 4.4, 2.6, 2.0), limb=(2.6, 3.0, 3.4, 3.2), cell=(2, 2)))
M.save_texture('plesiosaurus'); M.save_cloth('plesiosaurus', GROUND); M.save_java('PlesiosaurusGeometry', 'tools/dinos/plesiosaurus.py')
print('same-plane faces', len(M.flicker()))
if len(sys.argv) > 1: preview(M, sys.argv[1], (4.4, (0, 14, -10)), (4.0, (0, 14, -10)), (12, (0, 20, -80)))
