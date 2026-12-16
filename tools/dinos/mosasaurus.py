#!/usr/bin/env python3
"""Mosasaurus: model, texture and preview.   python3 tools/dinos/mosasaurus.py [preview.png]
The terror of the open sea: a long heavy body, a big head with a jaw full of hooked teeth, small flippers for steering and a
tail that bends down into a shark-like fluke. Dark slate above, white below, with faint bands."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp

M = Model(512); M.hip = 18
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 18, 0), (0, 0, 0), span=(-15, 15), along=0)
body.box(-15, -13, -22, 30, 27, 32).box(-14, -12, 8, 28, 25, 20).box(-13, -15, -18, 26, 3, 40).box(-11, 14, -20, 22, 2, 44)

neck = M.bone('neck', body, (0, 1, -21), (-2, 0, 0), (-12, 12), -21)
neck.box(-12, -11, -16, 24, 22, 18).box(-10, -13, -14, 20, 3, 14)
head = M.bone('head', neck, (0, 2, -15), (2, 0, 0), (-7, 8), -40)
head.box(-10, -6, -14, 20, 14, 16).box(-8, -6, -33, 16, 10, 20).box(-6, -6, -42, 12, 8, 9).box(-5, 8, -12, 10, 2, 11)
head.box(-6, 4, -32, 12, 3, 18).box(-4, 2, -41, 8, 3, 8)
head.pair(9.4, 2, -11, 1, 4, 5, 'socket').pair(9.8, 3, -10, 1, 2, 3, 'eye').pair(2, 3, -40, 1, 1, 2, 'nostril')
head.pair(8, -8, -32, 1, 2, 22, 'teeth').pair(6, -8, -41, 1, 2, 8, 'teeth')
jaw = M.bone('jaw', head, (0, -6, -10), (2, 0, 0), (-6, 1), -40)
jaw.box(-9, -6, -24, 18, 6, 27).box(-7, -5, -34, 14, 5, 10).box(-5, -4, -41, 10, 4, 7)
jaw.pair(6, 0, -30, 1, 2, 22, 'teeth').pair(4, 0, -40, 1, 2, 9, 'teeth').box(-7, -8, -18, 14, 2, 14)

parent, pivot, along = body, (0, 0, 27), 27
for k, (w, h, ln) in enumerate(((24, 21, 24), (18, 16, 24), (13, 12, 23), (9, 8, 22), (6, 5, 20))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (2 if k == 4 else 0, 0, 0), (-h / 2, h / 2), along)
    t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k < 3: t.box(-1, h / 2, 2, 2, 2, ln - 4, 'keel')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
# The fluke: the tail bends down into the big lower lobe; a smaller fleshy lobe stands up behind it.
fluke = M.bone('fluke', parent, pivot, (8, 0, 0), (-12, 8), along)
fluke.box(-2, -3, -1, 4, 4, 10).box(-1, -12, 3, 2, 10, 9, 'fin').box(-1, -18, 8, 2, 7, 8, 'fin').box(-1, -23, 13, 2, 6, 6, 'fin')
fluke.box(-1, 1, 5, 2, 5, 8, 'fin').box(-1, 6, 9, 2, 4, 6, 'fin')

def flipper(name, at, length, width, sweep):
    a = M.bone(f'left_{name}', body, at, (0, -sweep, -10), (-2, 2), 0)
    a.box(0, -2, -width / 2, length, 3, width, 'flip').box(-1, -2.5, -width / 2 + 1, 4, 4, width - 2, 'flip')
    b = M.bone(f'left_{name}_tip', a, (length - 1, 0, 0), (0, 0, -6), (-1, 1), 0)
    b.box(0, -1.5, -width / 2 + 1, length * 2 // 3, 2, width - 3, 'flip').box(length * 2 // 3, -1.5, -width / 2 + 2, length // 3, 2, width - 6, 'flip')
    M.mirror(a, body)
flipper('front', (14, -10, -12), 15, 10, 32)
flipper('back', (13, -10, 20), 12, 8, 38)

HIDE = [(22, 26, 30), (30, 35, 40), (40, 46, 52), (52, 58, 64), (68, 74, 78), (96, 100, 100), (140, 142, 136), (190, 190, 180), (224, 222, 212)]
def pattern(t, along, n1, n2, x):
    """Faint dark bands across the back that break up down the flanks, and a few pale scars."""
    wave = np.sin((along / 13 + (n1 - 0.5) * 0.8) * 2 * np.pi); reach = np.interp(t, (0.4, 0.75, 1), (1.4, 0.5, 0.1))
    return -0.8 * np.clip((wave - reach) * 2, 0, 1) + 0.9 * ((n2 > 0.86) & (t > 0.5))
def flip(bone, box, side, x, y, z, fine, n1, n2, up):
    base = 1.4 if side == 'top' else 6.6 if side == 'bottom' else 3.0
    return ramp(HIDE, base + (fine - 0.5) * 0.8 + (n1 - 0.5) * 0.5 + ((side == 'top') & (z > box.z + box.d - 2)) * 1.0)
def fin(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, 1.2 + (fine - 0.5) * 0.7 + (n1 - 0.5) * 0.6)
def keel(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, 0.8 + (fine - 0.5) * 0.6)
def teeth(bone, box, side, x, y, z, fine, n1, n2, up):
    """Hooked teeth with dark gaps, a little yellowed."""
    gap = np.floor(z + 60) % 3 == 2; return np.where(gap[..., None], (30, 26, 22), ramp([(178, 166, 132), (214, 204, 172), (236, 230, 206)], 0.6 + fine * 1.2))
M.pack()
M.paint(skin(HIDE, pattern, {'flip': flip, 'fin': fin, 'keel': keel, 'teeth': teeth, 'eye': eye(((150, 120, 30), (214, 182, 60))),
    'socket': [(16, 18, 20), (26, 28, 30), (36, 38, 40)], 'nostril': [(12, 12, 14), (22, 22, 24)]},
    belly=(8.2, 7.8, 6.2, 4.0, 2.4, 1.8), limb=(2.4, 2.8, 3.2, 3.0), cell=(3, 2)))
M.save_texture('mosasaurus'); M.save_java('MosasaurusGeometry', 'tools/dinos/mosasaurus.py')
print('same-plane faces', len(M.flicker()))
if len(sys.argv) > 1: preview(M, sys.argv[1], (2.6, (0, 18, 20)), (2.4, (0, 18, 10)), (6, (0, 22, -70)))
