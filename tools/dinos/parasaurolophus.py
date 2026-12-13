#!/usr/bin/env python3
"""Parasaurolophus: model, texture and preview.   python3 tools/dinos/parasaurolophus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp
import saddlery

M = Model(256); M.hip = 46
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 43, 2), (6, 0, 0), span=(-13, 14), along=0)
body.box(-10, -11, -14, 20, 23, 17).box(-11, -10, 1, 22, 22, 16).box(-8, -10, -25, 16, 19, 13).box(-9, -8, 15, 18, 18, 8)
body.box(-6, 11, -20, 12, 3, 38).box(-2, 13, -14, 4, 3, 30, 'ridge').box(-7, -13, -10, 14, 4, 22)
# A light racing saddle for two, hidden until someone puts it on.
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-7, 13, -15, 14, 2, 29, 'blanket').box(-12, 11, -14, 24, 3, 27, 'blanket').pair(12, 1, -11, 2, 12, 17, 'blanket')
saddle.box(-3, 15, -16, 6, 5, 2, 'wood').box(-4, 15, -14, 8, 3, 10, 'leather').box(-4, 15, -4, 8, 4, 2, 'wood').box(-4, 15, -2, 8, 3, 10, 'leather').box(-5, 15, 8, 10, 5, 2, 'wood')
saddle.box(-8, 14, 10, 16, 4, 4, 'roll').pair(2, 19, -17, 1, 3, 2, 'bone').pair(12, -12, -9, 1, 14, 3, 'strap').box(-13, -14, -9, 26, 2, 3, 'strap').pair(14, 2, -10, 1, 4, 5, 'bone')
neck = M.bone('neck', body, (0, 2, -23), (-34, 0, 0), (-8, 8), -23)
neck.box(-6, -8, -14, 12, 15, 17).box(-2, 6, -12, 4, 2, 12, 'ridge')
neck2 = M.bone('neck2', neck, (0, 0, -12), (-14, 0, 0), (-7, 7), -35); neck2.box(-5, -7, -12, 10, 13, 14).box(-1, 5, -10, 2, 2, 10, 'ridge')
head = M.bone('head', neck2, (0, 1, -10), (50, 0, 0), (-6, 6), -46)
head.box(-5, -6, -9, 10, 12, 11).box(-4, -5, -17, 8, 8, 9).box(-5, -5, -23, 10, 4, 8, 'bill').box(-4, -2, -20, 8, 3, 5, 'bill')
head.pair(4.3, 0, -7, 1, 4, 4, 'socket').pair(4.7, 1, -6, 1, 2, 2, 'eye').pair(3.2, -2, -20, 1, 1, 3, 'nostril')
c1 = M.bone('crest1', head, (0, 5, -6), (22, 0, 0), (-3, 3), 0); c1.box(-3, -3, -2, 6, 6, 14, 'crest')
c2 = M.bone('crest2', c1, (0, 0, 11), (-10, 0, 0), (-3, 3), 12); c2.box(-2.5, -2.5, -1, 5, 5, 12, 'crest')
c3 = M.bone('crest3', c2, (0, 0, 10), (-12, 0, 0), (-3, 3), 23); c3.box(-2, -2, -1, 4, 4, 9, 'crest')
jaw = M.bone('jaw', head, (0, -5, -1), (2, 0, 0), (-4, 2), -46); jaw.box(-3.5, -3, -16, 7, 4, 17).box(-4, -2, -21, 8, 2, 7, 'bill')
parent, pivot, along = body, (0, 2, 21), 21
for k, (w, h, ln, tilt) in enumerate(((14, 17, 14, -3), (10, 14, 14, -2), (7, 11, 14, 1), (5, 8, 14, 3), (3, 5, 13, 3))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along)
    t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k < 4: t.box(-1, h / 2 - 1, 0, 2, 3, ln - 1, 'ridge')
    parent, pivot, along = t, (0, 0.4, ln - 1), along + ln
leg(M, root, 'front', (7, 35, -15), 17, 16, 3, 1, 1, ((-3, -10, -4, 6, 16, 9), (-2.5, -18, -3, 5, 10, 6)), ((-2, -15, -2, 4, 16, 5),), ((-2.5, -3, -4, 5, 4, 6), (-2.5, -3, -5, 2, 2, 2, 'nail'), (0.5, -3, -5, 2, 2, 2, 'nail')))
leg(M, root, 'back', (8, 46, 8), 23, 22, 4, 3, -1, ((-5, -14, -8, 10, 24, 17), (-4, -24, -5, 8, 12, 11)), ((-3, -14, -4, 6, 16, 8), (-2.5, -22, -3, 5, 10, 6)),
    ((-4, -4, -8, 8, 6, 11), (-4, -4, -11, 2, 3, 4, 'nail'), (-1, -4, -12, 2, 3, 4, 'nail'), (2, -4, -11, 2, 3, 4, 'nail')))

HIDE = [(54, 40, 30), (76, 55, 38), (101, 74, 49), (127, 95, 62), (151, 118, 78), (174, 142, 97), (196, 168, 121), (214, 191, 148), (228, 210, 174)]
TEAL = [(22, 52, 60), (30, 74, 82), (42, 100, 104), (70, 130, 124)]
ROSE = [(112, 42, 34), (150, 62, 44), (184, 90, 58), (210, 126, 82)]
def pattern(t, along, n1, n2, x):
    wave = np.sin((along / 9.5 + (n1 - 0.5) * 0.5) * 2 * np.pi); reach = np.interp(t, (0.42, 0.65, 1), (1.3, 0.35, -0.25))
    return -1.9 * np.clip((wave - reach) * 3, 0, 1) - 0.6 * ((n2 > 0.74) & (t > 0.4))
def crest(bone, box, side, x, y, z, fine, n1, n2, up):
    d = bone.along + z; v = 1.4 + fine * 0.9 + n1 * 0.6
    c = ramp(ROSE, v); band = (np.sin(d / 4.4 * 2 * np.pi / 1.6 + n1) > 0.35) | (d > 28) | (up > 0.8); c[band] = ramp(TEAL, v)[band]; return c
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head': return (y > 1.5 + n2 * 2) & (z < 0), ramp(TEAL, 0.8 + fine * 1.2 + n1)
    if bone.name in ('neck', 'neck2'): return (t < 0.3 + n1 * 0.2) & (side != 'top'), ramp(ROSE, 2.0 + fine + n1 * 0.8)
def feathers(run, across):
    """Rust cloth with a cream zigzag between ochre lines."""
    band = (across - 28) % 9; zig = np.abs(run % 6 - 3); return np.where((band == 0) | (band == 7), 2, np.where(band - 2 == zig, 1, 0))
GROUND = [(104, 40, 28), (136, 54, 36), (160, 74, 48)]
CLOTH = saddlery.mats(GROUND, [(228, 212, 170), (198, 176, 130)], [(206, 150, 58), (172, 118, 42)], feathers)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((160, 92, 26), (226, 170, 60))), 'socket': [(34, 36, 36), (46, 46, 42)], 'nostril': [(40, 32, 28), (56, 44, 36)], 'crest': crest,
    'bill': [(84, 70, 54), (116, 98, 74), (146, 126, 96), (172, 152, 120)], 'ridge': [(48, 36, 30), (70, 50, 38), (98, 70, 48)], 'nail': [(58, 50, 44), (92, 82, 70)]}, special=face))
M.save_texture('parasaurolophus'); M.save_cloth('parasaurolophus', GROUND); M.save_java('ParasaurolophusGeometry', 'tools/dinos/parasaurolophus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (7.2, (0, 42, 8)), (7, (0, 42, 0)), (15, (0, 66, -46)))
