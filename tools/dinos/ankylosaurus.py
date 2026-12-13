#!/usr/bin/env python3
"""Ankylosaurus: model, texture and preview.   python3 tools/dinos/ankylosaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp
import saddlery

M = Model(512); M.hip = 26
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 24, 0), (3, 0, 0), span=(-13, 15), along=0)
body.box(-20, -9, -16, 40, 18, 34).box(-17, -9, -26, 34, 17, 12).box(-16, -8, 16, 32, 16, 10).box(-16, 8, -20, 32, 4, 40).box(-11, 11, -14, 22, 3, 28).box(-15, -13, -18, 30, 5, 36)
# Armour: five rows of keeled plates with a row of spikes along each flank.
for r, z in enumerate((-22, -14, -6, 2, 10, 18)):
    big = 1 if r in (2, 3) else 0
    body.pair(1, 13 - (abs(r - 2.5) > 2) * 3, z, 6, 2, 6, 'plate').pair(3, 14 - (abs(r - 2.5) > 2) * 3, z + 1, 2, 2 + big, 4, 'keel')
    body.pair(9, 11 - (abs(r - 2.5) > 2) * 2, z + 1, 6, 2, 6, 'plate').pair(11, 12 - (abs(r - 2.5) > 2) * 2, z + 2, 2, 2, 4, 'keel')
    body.pair(16 - (r in (0, 5)) * 2, 6, z, 5, 3, 6, 'plate')
    out = 19 - (r in (0, 5)) * 3
    body.pair(out, -1, z + 1, 4, 4, 5, 'plate').pair(out + 4, 0, z + 2, 4 + big, 3, 4, 'horn').pair(out + 8 + big, 1, z + 4, 3, 1, 2, 'horn')
# No saddle fits over those plates, so it carries a deck with a rail and two cushions. Hidden until someone puts it on.
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.pair(8, 12, -11, 2, 6, 3, 'wood').pair(8, 12, 8, 2, 6, 3, 'wood').box(-13, 17.5, -14, 26, 2, 28, 'wood').pair(13, 7, -11, 1, 12, 22, 'blanket')
saddle.pair(11, 19, -14, 2, 6, 2, 'wood').pair(11, 19, 12, 2, 6, 2, 'wood').pair(11.5, 23, -12, 1, 2, 24, 'wood').box(-11, 23, -13.5, 22, 2, 1, 'wood').pair(11, 25, -14, 2, 2, 2, 'bone')
saddle.box(-5, 19.5, -11, 10, 3, 10, 'leather').box(-5, 19.5, 1, 10, 3, 10, 'leather').box(-10, 19, 11, 20, 5, 4, 'roll')
saddle.pair(19.5, -12, 0.5, 1, 21, 2, 'strap').pair(13, 9, 0.5, 7, 1, 2, 'strap').box(-20, -14, 0.5, 40, 2, 2, 'strap')
neck = M.bone('neck', body, (0, -1, -25), (6, 0, 0), (-8, 8), -25)
neck.box(-10, -7, -9, 20, 14, 11).box(-9, 6, -7, 18, 3, 7, 'plate').pair(9, 1, -7, 4, 4, 6, 'plate').pair(13, 2, -5, 4, 2, 3, 'horn')
head = M.bone('head', neck, (0, 0, -8), (10, 0, 0), (-7, 7), -34)
head.box(-9, -6, -11, 18, 12, 13).box(-7, -6, -17, 14, 9, 7).box(-5, -6, -20, 10, 6, 4, 'beak').box(-8, 5, -10, 16, 3, 11, 'plate').box(-5, 2, -16, 10, 3, 6, 'plate')
head.pair(8, 3, -2, 5, 4, 5, 'horn').pair(12, 4, 1, 3, 2, 4, 'horn').pair(8, -5, -3, 4, 4, 5, 'horn').pair(11, -6, 0, 2, 2, 4, 'horn')
head.pair(8.3, -1, -9, 1, 4, 4, 'socket').pair(8.7, 0, -8, 1, 2, 2, 'eye')
jaw = M.bone('jaw', head, (0, -5, -2), (0, 0, 0), (-4, 2), -34); jaw.box(-6, -4, -13, 12, 4, 14).box(-4, -3, -17, 8, 3, 5, 'beak')
parent, pivot, along = body, (0, 0, 24), 24
for k, (w, h, ln, tilt) in enumerate(((22, 13, 13, -8), (16, 10, 13, -2), (11, 8, 13, 4), (8, 7, 13, 4), (6, 6, 12, 3))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2 - 1, h / 2 + 1), along)
    t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k < 4: t.box(-3 + k * 0.5, h / 2, 3, 6 - k, 2, 6, 'plate').pair(w / 2 - 1, -1, 3, 4, 2, 5, 'horn')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
club = M.bone('club', parent, (0, 0, 11), (0, 0, 0), (-5, 5), 88)
club.box(-6, -4, -2, 12, 8, 10, 'club').pair(5, -5, 0, 7, 9, 12, 'club').box(-5, -4, 7, 10, 7, 7, 'club').pair(3, 3, 2, 5, 3, 7, 'club')
def feet(w): return [(-w / 2, -5, -w / 2 - 1, w, 7, w + 1)] + [(-w / 2 + k * (w - 3) / 2, -5, -w / 2 - 3, 3, 3, 3, 'nail') for k in range(3)]
leg(M, root, 'front', (15, 22, -16), 10, 9, 5, 0, 1, ((-5, -11, -5, 9, 16, 11),), ((-4, -9, -4, 8, 11, 8),), feet(9))
leg(M, root, 'back', (14, 26, 15), 12, 11, 5, 1, -1, ((-5, -13, -7, 10, 18, 14),), ((-4, -11, -4, 8, 13, 9),), feet(9))

HIDE = [(38, 30, 26), (54, 43, 35), (72, 57, 45), (92, 74, 57), (112, 92, 70), (134, 112, 86), (156, 134, 105), (176, 156, 126), (194, 176, 146)]
PLATE = [(58, 48, 40), (84, 70, 56), (110, 94, 75), (136, 119, 96), (162, 145, 119), (184, 168, 141)]
HORN = [(66, 54, 44), (104, 88, 70), (146, 128, 102), (186, 168, 138), (216, 202, 174)]
def pattern(t, along, n1, n2, x):
    return -0.9 * (np.sin((along / 13 + n1 * 0.7) * 2 * np.pi) > 0.5) * (t > 0.35) - 0.6 * (n2 > 0.75)
def plate(bone, box, side, x, y, z, fine, n1, n2, up):
    ex = np.minimum(x - box.x, box.x + box.w - x); ez = np.minimum(z - box.z, box.z + box.d - z)
    edge = (np.minimum(ex, ez) < 1) if side in ('top', 'bottom') else (up < 0.3)
    return ramp(PLATE, 2.6 + (fine - 0.5) * 1.2 + (n1 - 0.5) * 1.6 + 1.0 * (side == 'top') - 1.5 * edge)
def keel(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(PLATE, 3.2 + up * 1.4 + (fine - 0.5))
def horn(bone, box, side, x, y, z, fine, n1, n2, up):
    d = np.clip((np.abs(x) - abs(box.x if box.x > 0 else box.x + box.w)) / box.w, 0, 1); tip = box.w <= 3 or box.h <= 2
    return ramp(HORN, (2.4 if tip else 1.0) + d * 1.6 + (fine - 0.5) * 0.9)
def club_(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(PLATE, 1.0 + up * 1.8 + (n1 - 0.5) * 1.8 + (fine - 0.5) * 1.1 - 0.8 * (n2 > 0.72))
def diamonds(run, across):
    """Moss green cloth with ochre diamonds and a cream line along the top."""
    a = (across - 21) % 11; d = np.abs(run % 8 - 4) + np.abs(a - 4); return np.where(a == 0, 2, np.where((d == 3) | (d == 0), 1, 0))
GROUND = [(38, 52, 34), (52, 70, 44), (70, 90, 56)]
CLOTH = saddlery.mats(GROUND, [(204, 148, 62), (166, 114, 44)], [(220, 206, 168), (186, 168, 130)], diamonds)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((150, 70, 26), (214, 132, 50))), 'socket': [(28, 24, 22), (40, 34, 30)], 'nostril': [(26, 22, 20), (36, 30, 26)], 'plate': plate, 'keel': keel, 'horn': horn,
    'club': club_, 'beak': [(48, 42, 36), (74, 64, 52), (100, 88, 72)], 'nail': [(58, 50, 42), (96, 84, 68)]}))
M.save_texture('ankylosaurus'); M.save_cloth('ankylosaurus', GROUND); M.save_java('AnkylosaurusGeometry', 'tools/dinos/ankylosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (8, (0, 28, 22)), (7.4, (0, 28, 10)), (12, (0, 26, -34)))
