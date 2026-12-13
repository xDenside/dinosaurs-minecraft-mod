#!/usr/bin/env python3
"""Allosaurus: model, texture and preview.   python3 tools/dinos/allosaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp
import saddlery, theropod

M = Model(512); K = 0.74
b = theropod.body(M, 48, 20, 19, 13, 4, K, 0.86, tail=((14, 8, 10, 17), (11, 6, 8, 18), (8, 5, 6, 18), (5, 3, 4, 18), (3, 2, 2, 18)))
head = M.bone('head', b['neck2'], (0, 2, -9), (38, 0, 0), (-4, 9), -50)
# A long narrow skull, low at the nose, with a horn in front of each eye and two thin crests down the snout.
head.box(-6, -4, -9, 12, 11, 11).box(-5, -3, -17, 10, 10, 9).box(-4, -3, -26, 8, 8, 10).box(-3.5, -3, -29, 7, 6, 4).box(-4, 6, -8, 8, 2, 9)
head.pair(3, 5, -15, 3, 5, 5, 'crest').pair(3.5, 9, -14, 2, 3, 3, 'crest').pair(2, 4.4, -26, 2, 2, 12, 'crest').box(-1, 8, -6, 2, 2, 6, 'crest')
head.pair(5.3, 2, -10, 1, 4, 4, 'socket').pair(5.6, 3, -9.5, 1, 2, 2, 'eye', 0.2).pair(3.6, 2, -28, 1, 1, 2, 'nostril').pair(5, -5, -5, 2, 7, 7)
head.box(-3.5, -4, -27, 7, 1, 17, 'mouth')
for k, n in enumerate((2, 3, 3, 3, 2, 2, 2)): head.pair(2.8 if k < 4 else 3.7, -3.4 - n + k % 2 * 0.3, -28 + k * 2.4, 1, n, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -3, -2), (11, 0, 0), (-6, 1), -50)
jaw.box(-5.5, -5, -6, 11, 5, 8).box(-4, -4.4, -16, 8, 4, 11).box(-3, -4, -25, 6, 3, 10).box(-3, -1.4, -23, 6, 1, 17, 'mouth').box(-2, -0.8, -20, 4, 1, 13, 'tongue')
for k, n in enumerate((2, 2, 2, 2, 1)): jaw.pair(1.8 if k < 4 else 2.8, -1.2 + k % 2 * 0.3, -24.6 + k * 2.6, 1, n, 1, 'tooth')
# a low frill of scales from the neck to the tail
def keels(bone, y, zs, h=2):
    for z in zs: bone.box(-1, y, z, 2, h, 3, 'crest')
keels(b['neck2'], 6, (-8, -3)); keels(b['neck'], 7, (-9, -4, 1)); keels(b['chest'], 7, (-8, -3), 3); keels(b['torso'], 8, (-17, -12, -7, -2), 3); keels(b['hips'], 9, (-5, 0, 6), 3)
for n, (h, zs) in enumerate(((8, (2, 8, 13)), (6, (3, 9, 14)), (5, (3, 10)))): keels(b[f'tail{n + 1}'], h, zs)
theropod.saddle(M, b, K, 9, 9)
# strong arms, three hooked claws
arm = M.bone('left_arm', b['chest'], (7, -10, -6), (34, 0, -8), (-9, 3), 0); arm.box(-2, -9, -3, 4, 11, 5)
fore = M.bone('left_forearm', arm, (0, -8, 0), (-72, 0, 0), (-9, 1), 0); fore.box(-1.5, -8, -2, 3, 9, 4).box(-2, -10, -2.5, 4, 3, 5)
for x, z in ((-2, -2.5), (-0.5, -2.8), (1, -2.5)): fore.box(x, -15, z, 1, 5, 2, 'claw')
M.mirror(arm, b['chest']); theropod.finish_legs(M, b)

HIDE = [(27, 32, 30), (39, 47, 41), (55, 65, 52), (76, 87, 65), (102, 111, 80), (132, 136, 98), (163, 160, 121), (191, 183, 146), (212, 204, 172)]
CREST = [(70, 22, 24), (112, 32, 30), (156, 46, 36), (196, 74, 46), (226, 122, 72)]
def pattern(t, along, n1, n2, x):
    """Broken dark bands, like light through branches, with a pale edge behind each."""
    wave = np.sin((along / 12 + (n1 - 0.5) * 0.9 + (1 - t) * 0.3) * 2 * np.pi); reach = np.interp(t, (0.25, 0.5, 1), (1.2, 0.45, -0.05))
    return -2.0 * np.clip((wave - reach) * 4, 0, 1) + 0.8 * np.clip((-wave - 0.8) * 6, 0, 1) * (t > 0.4) - 0.6 * (n2 > 0.78)
def special(bone, box, face, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head':                                              # a red wash from the horns down to the nose
        return (y > 3.4 + n2 * 2) & (z < -4) & (face != 'bottom'), ramp(CREST, 1.1 + fine + n1)
    if bone.name in ('neck', 'neck2', 'chest') and face in ('west', 'east', 'front'):
        return (t < 0.16 + n2 * 0.12), ramp(CREST, 2.6 + fine * 1.2)
def slashes(run, across): d = (run + across) % 9; return np.where(d < 2, 1, np.where(d == 5, 2, 0))
GROUND = [(58, 34, 22), (78, 48, 30), (98, 64, 42)]
CLOTH = saddlery.mats(GROUND, [(96, 132, 88), (70, 104, 68)], [(224, 204, 156), (194, 170, 122)], slashes)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((196, 148, 30), (250, 212, 84))), 'socket': [(24, 22, 22), (34, 30, 28)], 'nostril': [(22, 20, 20), (30, 26, 24)], 'crest': CREST,
    'mouth': [(96, 34, 40), (140, 56, 60)], 'tongue': [(150, 66, 70), (178, 88, 88)], 'tooth': [(190, 176, 142), (232, 224, 198)], 'claw': [(30, 26, 26), (62, 54, 48), (90, 80, 68)]}, special=special))
M.save_texture('allosaurus'); M.save_cloth('allosaurus', GROUND); M.save_java('AllosaurusGeometry', 'tools/dinos/allosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (7.2, (0, 38, 12)), (7, (0, 38, -12)), (14, (0, 62, -46)))
