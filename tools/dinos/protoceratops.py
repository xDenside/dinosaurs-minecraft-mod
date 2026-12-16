#!/usr/bin/env python3
"""Protoceratops: model, texture and preview.   python3 tools/dinos/protoceratops.py [preview.png]
Built at twice its size; ProtoceratopsModel shrinks it by half. A big beaked head and a broad frill on a pig-sized body.
Bone names are the Triceratops' (TriceratopsModel moves it); the cheek bumps stand in for horns and the saddle is empty."""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp, hash2

M = Model(256); M.hip = 22
# TriceratopsModel.Build.PROTOCERATOPS uses the same numbers: shoulder 18, 8, 7; hip 22, 10, 9.
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 20, 0), span=(-8, 8), along=0)
body.box(-8, -7, -8, 16, 14, 17).box(-7, -6, -14, 14, 12, 7).box(-7, -6, 8, 14, 12, 6).box(-5, 6, -12, 10, 3, 24).box(-6, -9, -7, 12, 3, 14)
M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
neck = M.bone('neck', body, (0, 1, -13), (6, 0, 0), (-6, 6), -13); neck.box(-5, -5, -5, 10, 10, 6)
head = M.bone('head', neck, (0, 1, -4), (14, 0, 0), (-6, 6), -18)
head.box(-5, -5, -8, 10, 10, 9).box(-4, -5, -13, 8, 8, 6).box(-1.5, 3, -14, 3, 2, 6).box(-2.5, -5, -16, 5, 7, 3, 'beak').box(-1.5, -7, -17, 3, 6, 2, 'beak')
head.pair(4.2, 0, -7, 1, 3, 3, 'socket').pair(4.5, 0.8, -6.5, 1, 2, 2, 'eye').pair(2.5, -1, -13.5, 1, 2, 2, 'nostril').pair(3, 2, -9, 2, 2, 5)
for side, s in (('left', 1), ('right', -1)):            # the cheek bumps; the model calls them horns
    h = M.bone(f'{side}_horn', head, (4.5 * s, -4, -4), (0, 0, -20 * s), (0, 1), 0)
    if s > 0: h.box(-1, -2, -2, 3, 3, 4, 'horn'); cheek = h
    else:
        for o in cheek.boxes: t = type(o)(-o.x - o.w, o.y, o.z, o.w, o.h, o.d, o.mat, o.grow, mirror=True); t.twin = o; h.boxes.append(t)
jaw = M.bone('jaw', head, (0, -4, -2), (0, 0, 0), (-4, 2), -18); jaw.box(-4, -4, -10, 8, 4, 11).box(-2, -3, -14, 4, 4, 4, 'beak')
frill = M.bone('frill', head, (0, 4, 0), (-64, 0, 0), (-4, 14), 0)
frill.box(-8, -4, -1, 16, 9, 2, 'frill').box(-9, 5, -1.2, 18, 6, 2, 'frill').box(-6, 11, -1, 12, 3, 2, 'frill').box(-5, -4, 1, 10, 8, 3)
parent, pivot = body, (0, 2, 13)
for k, (w, up, down, ln, tilt) in enumerate(((10, 5, 5, 7, -12), (7, 6, 3, 7, -4), (5, 5, 3, 7, 4), (3, 3, 2, 7, 6))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 1), 13 + k * 7); t.box(-w / 2, -down, -1, w, up + down, ln + 1)
    parent, pivot = t, (0, 0, ln - 1)
def feet(w): return [(-w / 2, -4, -w / 2 - 1, w, 5, w + 1)] + [(-w / 2 + k * (w - 2) / 2, -4, -w / 2 - 2, 2, 2, 2, 'nail') for k in range(3)]
leg(M, root, 'front', (6, 18, -10), 8, 7, 4, 0, 1, ((-3, -7, -3.5, 6, 11, 7),), ((-2.5, -7, -2.5, 5, 8, 5),), feet(6))
leg(M, root, 'back', (6, 22, 8), 10, 9, 4, 1, -1, ((-3.5, -8, -5, 7, 13, 9),), ((-2.5, -9, -2.5, 5, 10, 5),), feet(6))

# Sand and ochre with dark blotches ringed in pale, like a desert horned lizard. A dark rim round the frill.
HIDE = [(46, 34, 24), (66, 50, 34), (90, 68, 46), (116, 90, 60), (142, 112, 76), (166, 136, 94), (190, 160, 116), (210, 184, 140), (228, 206, 168)]
def blotches(t, along, n1, n2, x):
    a = np.abs(x); w = np.sin(along / 2.2 + n1 * 1.5) * np.sin(a / 1.8 + t * 6 + n2) 
    spot = (w > 0.42) & (t > 0.45); ring = (w > 0.2) & ~spot & (t > 0.45)
    return -2.6 * spot + 1.0 * ring
def frill_(bone, box, side, x, y, z, fine, n1, n2, up):
    if side == 'back': return ramp(HIDE, 3.6 + (fine - 0.5))
    ax = np.abs(x); rim = (np.minimum(9 - ax, 14 - y) < 1.6); hole = np.hypot(ax - 4, (y - 4) * 0.8) < 2.2
    c = ramp([(96, 52, 34), (138, 82, 50), (172, 112, 70), (200, 146, 98), (222, 182, 134)], 2.6 + (n1 - 0.5) * 1.2 + (fine - 0.5) * 0.8 - hole * 1.1 + (y > 8) * 0.6)
    return np.where(rim[..., None], ramp(HIDE, 1.2 + fine), c)
M.pack()
M.paint(skin(HIDE, blotches, {'eye': eye(((140, 90, 30), (206, 156, 66))), 'socket': [(30, 22, 16), (44, 32, 24)], 'nostril': [(28, 20, 14), (38, 28, 20)],
    'frill': frill_, 'horn': [(92, 74, 56), (130, 108, 82), (168, 146, 112)], 'beak': [(52, 42, 32), (78, 64, 48), (108, 92, 70), (136, 120, 94)], 'nail': [(52, 44, 36), (88, 78, 64)]},
    belly=(7.2, 6.8, 5.6, 4.4, 3.4, 2.8), limb=(2.6, 3.4, 4.2, 4.0)))
M.save_texture('protoceratops'); M.save_java('ProtoceratopsGeometry', 'tools/dinos/protoceratops.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (13, (0, 18, -2)), (12, (0, 18, -4)), (22, (0, 22, -20)))
