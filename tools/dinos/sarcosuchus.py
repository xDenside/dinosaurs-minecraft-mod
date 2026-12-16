#!/usr/bin/env python3
"""Sarcosuchus: model, texture and preview.   python3 tools/dinos/sarcosuchus.py [preview.png]
A crocodile twelve metres long: a low armoured body, legs out to the sides, and a long snout ending in a bony bowl."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2

M = Model(256); M.hip = 11
# SarcosuchusModel.java uses the same numbers: body 11 up, legs out at 60 degrees.
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 11, 0), span=(-5, 5), along=0)
body.box(-11, -5, -14, 22, 10, 28).box(-9, -4, -22, 18, 9, 9).box(-9, -4, 14, 18, 9, 6).box(-7, 4, -20, 14, 2, 38)
SCUTES = lambda bone, zs, xs, y: [bone.pair(x, y, z, 2, 1, 3, 'scute') for z in zs for x in xs]
SCUTES(body, range(-20, 18, 4), (1, 4, 7), 5.5)
neck = M.bone('neck', body, (0, 0, -21), (0, 0, 0), (-4, 4), -21); neck.box(-7, -4, -8, 14, 8, 9).box(-5, 3, -7, 10, 2, 7)
SCUTES(neck, (-7, -3), (1, 4), 4.5)
head = M.bone('head', neck, (0, 0, -7), (0, 0, 0), (-3, 4), -28)
head.box(-7, -3, -10, 14, 7, 11).box(-5, -3, -24, 10, 5, 15).box(-4, -3, -38, 8, 4, 15).box(-4.5, -3, -44, 9, 5, 7, 'bulla')
head.pair(3.5, 3.5, -9, 3, 2, 5, 'brow').pair(4, 4, -8.5, 2, 2, 3, 'eye').pair(1, 1.5, -43, 2, 1, 2, 'nostril')
for k in range(11): head.pair(3.2 + (k < 2) * 1 + (k > 7) * 1.4, -4.5, -42.5 + k * 3.4, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -3, -2), (0, 0, 0), (-3, 1), -28)
jaw.box(-6.5, -3, -9, 13, 3, 10).box(-4.5, -3, -24, 9, 3, 16).box(-3.5, -3, -42, 7, 3, 19).box(-3, -0.4, -40, 6, 1, 34, 'mouth')
for k in range(9): jaw.pair(2.6 + (k > 6) * 1.2, 0, -41 + k * 3.6, 1, 2, 1, 'tooth')
parent, pivot, along = body, (0, 0, 19), 19
for k, (w, h, ln, tilt) in enumerate(((16, 8, 14, 0), (12, 7, 14, 0), (9, 6, 14, 0), (7, 5, 13, 0), (5, 4, 12, 0), (3, 3, 11, 0))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along); t.box(-w / 2, -h / 2, -1, w, h, ln + 1)
    for z in range(1, ln - 1, 4):
        if k < 2: t.pair(1, h / 2, z, 2, 2 - (z % 8 == 1), 3, 'scute')                       # two rows of crests, joining into one down the tail
        else: t.box(-1, h / 2, z, 2, 3 - k // 3, 3, 'scute')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
def limb(name, at, up, low, foot):
    u = M.bone(f'left_{name}', body, at, (0, 0, 60), (-up, 2), 0); u.box(-1.5, -up, -2, 3 + (up > 7), up + 1, 4)
    l = M.bone(f'left_{name}_low', u, (0, -up, 0), (0, 0, -60), (-low, 2), 0); l.box(-1.5, -low, -1.5, 3, low + 1, 3)
    f = M.bone(f'left_{name}_foot', l, (0, -low, 0), (0, 0, 0), (-1, 1), 0); f.box(-2.5, -0.5, -foot, 5, 1, foot + 2)
    for x in (-2.5, -0.5, 1.5): f.box(x, -0.5, -foot - 2, 1, 1, 2, 'claw')
    M.mirror(u, body)
limb('front', (10, -3, -16), 7, 4, 4)
limb('back', (10, -2, 12), 8, 5, 5)

# Dark olive above with black cross bands down the tail, a yellowish cream flank and belly, like a Nile crocodile.
HIDE = [(20, 22, 16), (30, 34, 22), (44, 48, 30), (62, 66, 40), (84, 86, 52), (108, 108, 66), (138, 134, 88), (170, 164, 116), (200, 192, 146)]
def bands(t, along, n1, n2, x):
    wave = np.sin((along / 9 + (n1 - 0.5) * 0.6) * 2 * np.pi); reach = np.interp(t, (0.3, 0.6, 1), (1.3, 0.4, 0.15)) - (along > 20) * 0.35
    return -1.9 * np.clip((wave - reach) * 2.4, 0, 1)
def scute(bone, box, side, x, y, z, fine, n1, n2, up):
    return ramp(HIDE, 1.6 + up * 1.4 + (fine - 0.5) * 1.1 + (n1 - 0.5) * 0.9 - (side == 'top') * 0.3)
def bulla(bone, box, side, x, y, z, fine, n1, n2, up):
    pit = hash2(np.floor(x + 100), np.floor(z + y + 100), 13); return ramp(HIDE, 3.4 + up * 1.4 + (pit - 0.5) * 1.8)
M.pack()
M.paint(skin(HIDE, bands, {'eye': eye(((150, 140, 50), (206, 196, 92))), 'brow': [(36, 38, 26), (54, 58, 38), (74, 78, 50)], 'nostril': [(16, 16, 12), (24, 24, 18)],
    'scute': scute, 'bulla': bulla, 'tooth': [(212, 204, 172), (236, 230, 206)], 'mouth': [(150, 104, 86), (178, 128, 104), (198, 150, 124)], 'claw': [(26, 24, 20), (48, 44, 36)]},
    belly=(7.6, 7.4, 6.4, 4.2, 2.6, 2.2), limb=(4.6, 4.0, 3.4, 3.2), cell=(2, 2)))
M.save_texture('sarcosuchus'); M.save_java('SarcosuchusGeometry', 'tools/dinos/sarcosuchus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (5.2, (0, 10, 12)), (5, (0, 10, 4)), (12, (0, 12, -40)))
