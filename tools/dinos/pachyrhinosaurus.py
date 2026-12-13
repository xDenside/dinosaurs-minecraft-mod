#!/usr/bin/env python3
"""Pachyrhinosaurus: model, texture and preview.   python3 tools/dinos/pachyrhinosaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp, hash2
import saddlery

M = Model(512); M.hip = 31
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 29, 0), span=(-17, 17), along=0)
body.box(-14, -13, -13, 28, 26, 27).box(-13, -12, -23, 26, 26, 12).box(-12, -10, 12, 24, 23, 12).box(-9, 12, -21, 18, 4, 30).box(-7, 15, -19, 14, 3, 16).box(-11, -16, -11, 22, 4, 25)
# The coat hangs down its sides in loose skirts.
for k, z in enumerate((-22, -14, -6, 2, 10)): body.pair(13 - (k in (0, 4)), -15 - k % 2, z, 2, 17 + k % 2, 8, 'shag')
body.box(-10, -20, -20, 20, 6, 10, 'shag').box(-9, -18, -9, 18, 4, 20, 'shag').pair(8, 10, -19, 5, 4, 14, 'shag').pair(7, 10, -4, 5, 3, 15, 'shag')
neck = M.bone('neck', body, (0, 2, -21), (6, 0, 0), (-13, 12), -21)
neck.box(-10, -11, -7, 20, 19, 10).box(-8, -17, -7, 16, 7, 9, 'shag').pair(9, -12, -6, 2, 14, 8, 'shag')
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-9, 14, -13, 18, 3, 27, 'blanket').box(-14, 12, -12, 28, 3, 25, 'blanket').pair(15, -2, -10, 2, 15, 18, 'blanket')
saddle.box(-4, 17, -13, 8, 5, 3, 'wood').box(-5, 17, -10, 10, 3, 9, 'leather').box(-5, 17, -1, 10, 4, 2, 'wood').box(-5, 17, 1, 10, 3, 9, 'leather').box(-6, 17, 10, 12, 6, 2, 'wood').box(-10, 16, 12, 20, 5, 5, 'roll')
saddle.pair(2, 21, -14, 2, 4, 2, 'bone').pair(5, 22, 10, 2, 3, 2, 'bone').pair(15, -18, -4, 1, 17, 4, 'strap').box(-15, -19, -4, 30, 2, 4, 'strap')
head = M.bone('head', neck, (0, 1, -8), (18, 0, 0), (-9, 9), -31)
head.box(-8, -8, -10, 16, 15, 12).box(-6, -8, -18, 12, 12, 9).box(-3, -7, -23, 6, 10, 6, 'beak').box(-2, -9, -24, 4, 5, 3, 'beak')
# No horns: a huge pad of rough horn from the nose to the brow.
head.box(-5.5, 3, -20, 11, 6, 12, 'boss').box(-6.5, 5, -17, 13, 5, 9, 'boss').box(-7, 6, -9, 14, 4, 7, 'boss').box(-4, 9, -16, 8, 2, 9, 'boss').box(-4.5, 1, -21, 9, 5, 4, 'boss')
head.pair(7.2, -0.5, -8, 1, 4, 4, 'socket').pair(7.6, 0.4, -7.4, 1, 2, 2, 'eye').pair(5.2, -3, -17, 1, 2, 3, 'nostril').pair(7, -10, -5, 3, 8, 6).pair(8, -13, -4, 2, 4, 4, 'horn')
head.pair(7, -8, 0, 3, 13, 4, 'shag')
jaw = M.bone('jaw', head, (0, -6, -2), (0, 0, 0), (-8, 3), -31); jaw.box(-5, -6, -14, 10, 6, 15).box(-2, -5, -19, 4, 4, 6, 'beak').box(-4, -11, -8, 8, 6, 8, 'shag').box(-2.5, -14, -6, 5, 4, 5, 'shag')
frill = M.bone('frill', head, (0, 4, 1), (-42, 0, 0), (-8, 24), 0)
frill.box(-13, -7, -1, 26, 10, 3, 'frill').box(-15, 2, -1.2, 30, 11, 3, 'frill').box(-12, 12, -1, 24, 5, 3, 'frill').box(-10, -7, 1, 20, 13, 4).box(-2, 2, -2.2, 4, 7, 2, 'frill')
frill.box(-1.5, 8, -5, 3, 3, 5, 'horn')                                     # one spike like a unicorn's, from the middle of the frill
for x, y in ((14.2, 0), (14.6, 4.5), (14.4, 9)): frill.pair(x, y, -0.6, 3, 3, 2, 'horn')
frill.box(-1.5, 16, -0.6, 3, 2, 2, 'horn').pair(4, 16, -0.6, 3, 2, 2, 'horn')
for side, s in (('left', 1), ('right', -1)):                               # the big pair sweeps out sideways; the name is what the model class knows
    h1 = M.bone(f'{side}_horn', frill, (10 * s, 14, 0), (0, 0, 44 * s), (0, 1), 0); h2 = M.bone(f'{side}_horn2', h1, (0, 8, 0), (8, 0, 22 * s), (0, 1), 8); h3 = M.bone(f'{side}_horn3', h2, (0, 7, 0), (10, 0, -34 * s), (0, 1), 15)
    if s > 0: h1.box(-2.5, -2, -1.5, 5, 11, 4, 'horn'); h2.box(-2, -1, -1.2, 4, 9, 3, 'horn'); h3.box(-1.5, -1, -0.9, 3, 5, 2, 'horn').box(-1, 3, -0.8, 2, 4, 2, 'horn'); left = (h1, h2, h3)
    else:
        for a, b in zip(left, (h1, h2, h3)):
            for o in a.boxes: t = type(o)(-o.x - o.w, o.y, o.z, o.w, o.h, o.d, o.mat, o.grow, mirror=True); t.twin = o; b.boxes.append(t)
parent, pivot, along = body, (0, 2, 22), 22
for k, (w, up, down, ln, tilt) in enumerate(((17, 8, 10, 11, -18), (12, 6, 7, 11, -8), (8, 4, 5, 10, 2), (5, 3, 3, 10, 6))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 1), along); t.box(-w / 2, -down, -1, w, up + down, ln + 1)
    if k < 3: r = 2 * round(w / 4); t.box(-r / 2, up - 1, 0, r, 2, ln - 1, 'shag').pair(w / 2 - 1, -down - 2, 1, 2, down + 2, ln - 2, 'shag')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
t.box(-1.5, -5, 6, 3, 7, 9, 'shag')
def feet(w): return [(-w / 2, -4, -w / 2 - 1, w, 6, w + 1)] + [(-w / 2 + k * (w - 3) / 2, -4, -w / 2 - 3, 3, 3, 3, 'nail') for k in range(3)]
leg(M, root, 'front', (10.5, 27, -16), 13, 12, 4, 0, 1, ((-5, -12, -6, 9, 20, 12), (-4.5, -15, -5, 8, 6, 10, 'shag')), ((-3.5, -12, -4, 7, 13, 8),), feet(9))
leg(M, root, 'back', (10, 31, 13), 16, 14, 4, 1, -1, ((-5, -13, -8, 10, 22, 16), (-4.5, -18, -6, 8, 7, 12, 'shag')), ((-3.5, -14, -4, 7, 16, 8),), feet(9))

HIDE = [(32, 24, 21), (45, 33, 27), (61, 45, 35), (80, 60, 45), (102, 78, 57), (126, 99, 73), (152, 124, 94), (180, 154, 122), (206, 184, 154)]
BOSS = [(48, 42, 44), (70, 61, 61), (94, 82, 79), (120, 106, 100), (146, 131, 122), (168, 153, 142)]
FRILL = [(60, 30, 28), (100, 46, 36), (146, 70, 44), (186, 104, 60), (214, 148, 96), (230, 190, 146)]
HORN = [(72, 62, 54), (112, 98, 82), (156, 140, 118), (198, 184, 158), (228, 218, 196)]
def pattern(t, along, n1, n2, x): return -0.8 * ((n1 > 0.6) & (t > 0.4)) + 1.6 * ((along > -18) & (along < -3) & (t > 0.78 + n2 * 0.1))      # a pale saddle behind the shoulders, like a musk ox
def shag(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y + hash2(column, column * 0, 3) * 6) / 6), 23); tip = hash2(column, column * 0 + 1, 5) * 0.35
    return ramp(HIDE, 1.9 + strand * 2.0 + 1.9 * up - 1.2 * (up < tip) * (side not in ('top', 'bottom')) + (fine - 0.5) * 0.4)
def boss(bone, box, side, x, y, z, fine, n1, n2, up):
    pit = hash2(np.floor((x + 300) / 2), np.floor((z + y + 300) / 2), 9); return ramp(BOSS, 1.5 + up * 1.6 + (pit - 0.5) * 2.4 + (fine - 0.5) * 0.9 - 0.9 * (side == 'bottom'))
def frill_(bone, box, side, x, y, z, fine, n1, n2, up):
    ax = np.abs(x); v = 2.7 + (n1 - 0.5) * 1.2 + (fine - 0.5) * 0.8 - 1.2 * (np.abs(np.hypot(ax - 8, y - 6) - 4.2) < 1.1) + 1.6 * (np.hypot(ax - 8, y - 6) < 2.6) - 1.3 * (np.minimum(15.5 - ax, 17 - y) < 2)
    return ramp(HIDE, 2.4 + (fine - 0.5)) if side == 'back' else ramp(FRILL, v)
def horn(bone, box, side, x, y, z, fine, n1, n2, up):
    d = bone.along + y if 'horn' in bone.name else 8 + y - box.y; return ramp(HORN, np.interp(d, (0, 5, 20, 24), (1.2, 2.8, 4.1, 3.2)) + (fine - 0.5) * 0.9 - (np.floor(d) % 3 == 0) * 0.4)
def peaks(run, across): a = across % 9; return np.where(a == np.abs(run % 10 - 5) + 1, 1, np.where(a == 8, 2, 0))
GROUND = [(40, 50, 76), (54, 68, 98), (74, 90, 122)]
CLOTH = saddlery.mats(GROUND, [(236, 232, 220), (204, 200, 188)], [(196, 84, 52), (160, 60, 40)], peaks)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((120, 66, 30), (190, 124, 60))), 'socket': [(24, 20, 18), (36, 30, 26)], 'nostril': [(22, 18, 16), (30, 25, 22)], 'shag': shag, 'boss': boss, 'frill': frill_, 'horn': horn,
    'beak': [(44, 39, 37), (64, 56, 50), (92, 80, 70)], 'nail': [(56, 48, 42), (92, 82, 70)]}, belly=(5.0, 4.9, 4.6, 4.2, 3.6, 3.2), limb=(2.4, 3.2, 4.0, 3.9), fur=6))
M.save_texture('pachyrhinosaurus'); M.save_cloth('pachyrhinosaurus', GROUND); M.save_java('PachyrhinosaurusGeometry', 'tools/dinos/pachyrhinosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (9, (0, 30, -2)), (8.6, (0, 30, -12)), (13, (0, 36, -40)))
