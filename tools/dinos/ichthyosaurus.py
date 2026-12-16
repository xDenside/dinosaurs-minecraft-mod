#!/usr/bin/env python3
"""Ichthyosaurus: model, texture and preview.   python3 tools/dinos/ichthyosaurus.py [preview.png]
A dolphin-shaped reptile: a deep short body, a long thin snout, a huge eye, a fin on the back and a tail that bends down
into a half-moon fluke. Built with the Mosasaurus's bones, so the same moves fit it. Blue-grey above, cream below."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp

M = Model(256); M.hip = 9
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 9, 0), (0, 0, 0), span=(-7, 8), along=0)
body.box(-7, -7, -10, 14, 15, 16).box(-6, -6, 6, 12, 13, 6).box(-5, 8, -8, 10, 1, 14)
body.box(-1, 9, -4, 2, 4, 6, 'fin').box(-1, 13, -2, 2, 2, 4, 'fin').box(-1, 15, 0, 2, 1, 3, 'fin')
neck = M.bone('neck', body, (0, 1, -10), (0, 0, 0), (-6, 6), -10)
neck.box(-6, -6, -6, 12, 12, 7)
head = M.bone('head', neck, (0, 1, -6), (0, 0, 0), (-4, 5), -16)
head.box(-5, -4, -8, 10, 9, 9).box(-3, -3, -13, 6, 5, 6).box(-2, -2, -21, 4, 3, 9).box(-1, -2, -27, 2, 2, 7)
head.pair(4.4, 0, -7, 1, 5, 5, 'socket').pair(4.8, 1, -6.5, 1, 3, 4, 'eye').pair(1.6, 0, -15, 1, 1, 2, 'nostril')
head.pair(1.6, -3, -20, 1, 1, 7, 'teeth')
jaw = M.bone('jaw', head, (0, -4, -6), (0, 0, 0), (-2, 1), -16)
jaw.box(-4, -2, -6, 8, 2, 7).box(-2.5, -2, -15, 5, 2, 10).box(-1.5, -1.5, -22, 3, 2, 8).box(-1, -1, -27, 2, 1, 6)
jaw.pair(1.2, 0, -21, 1, 1, 7, 'teeth')
parent, pivot, along = body, (0, 0, 12), 12
for k, (w, h, ln) in enumerate(((10, 10, 7), (8, 8, 7), (6, 6, 7), (4, 5, 6), (3, 4, 5))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (0, 0, 0), (-h / 2, h / 2), along)
    t.box(-w / 2, -h / 2, -1, w, h, ln + 1)
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
fluke = M.bone('fluke', parent, pivot, (10, 0, 0), (-10, 10), along)
fluke.box(-1.5, -2, -1, 3, 3, 4).box(-1, -9, 1, 2, 8, 4, 'fin').box(-1, -13, 4, 2, 5, 4, 'fin').box(-1, 1, 1, 2, 6, 4, 'fin').box(-1, 6, 4, 2, 4, 4, 'fin')

def flipper(name, at, length, width, sweep):
    a = M.bone(f'left_{name}', body, at, (0, -sweep, -18), (-2, 2), 0)
    a.box(0, -1, -width / 2, length, 2, width, 'flip')
    b = M.bone(f'left_{name}_tip', a, (length - 1, 0, 0), (0, 0, -6), (-1, 1), 0)
    b.box(0, -1, -width / 2 + 1, length // 2 + 1, 1, width - 2, 'flip')
    M.mirror(a, body)
flipper('front', (6, -5, -6), 7, 4, 40)
flipper('back', (5, -5, 7), 4, 3, 46)

HIDE = [(26, 34, 46), (36, 48, 62), (50, 64, 80), (66, 82, 98), (88, 104, 116), (124, 136, 140), (172, 176, 166), (210, 208, 190), (232, 228, 210)]
def pattern(t, along, n1, n2, x): return -0.6 * ((n2 > 0.8) & (t > 0.55)) + 0.5 * ((n1 > 0.85) & (t > 0.3))
def flip(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, (1.6 if side == 'top' else 6.4 if side == 'bottom' else 3.0) + (fine - 0.5) * 0.7)
def fin(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, 1.4 + (fine - 0.5) * 0.7 + (n1 - 0.5) * 0.5)
def teeth(bone, box, side, x, y, z, fine, n1, n2, up):
    gap = np.floor(z + 60) % 2 == 1; return np.where(gap[..., None], (34, 30, 28), ramp([(196, 188, 160), (232, 226, 204)], 0.4 + fine))
M.pack()
M.paint(skin(HIDE, pattern, {'flip': flip, 'fin': fin, 'teeth': teeth, 'eye': eye(((40, 70, 110), (110, 160, 200))),
    'socket': [(18, 22, 28), (28, 32, 40)], 'nostril': [(14, 16, 20), (22, 24, 28)]},
    belly=(8.2, 7.8, 6.6, 4.6, 3.0, 2.2), limb=(2.6, 3.0, 3.4, 3.2), cell=(2, 2)))
M.save_texture('ichthyosaurus'); M.save_java('IchthyosaurusGeometry', 'tools/dinos/ichthyosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (9, (0, 9, 6)), (8, (0, 9, 2)), (14, (0, 10, -18)))
