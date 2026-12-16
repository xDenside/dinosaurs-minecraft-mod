#!/usr/bin/env python3
"""Spinosaurus: a river hunter with a sail and a crocodile's snout.   python3 tools/dinos/spinosaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import saddlery, theropod

M = Model(512); K = 0.86
# a deep, narrow tail like a paddle
b = theropod.body(M, 54, 21, 20, 14, 5, K, 0.84, tail=((13, 10, 12, 17), (10, 10, 11, 18), (7, 9, 10, 18), (4, 8, 8, 18), (3, 6, 6, 16)), neck_up=-26)
head = M.bone('head', b['neck2'], (0, 2, -9), (30, 0, 0), (-4, 9), -55)
# a long low snout, a little wider at the tip, nostrils set far back, a small crest between the eyes
head.box(-6, -4, -9, 12, 10, 10).box(-4, -3, -18, 8, 8, 10).box(-3, -3, -30, 6, 6, 13).box(-4, -3, -36, 8, 6, 6)
head.box(-1, 5, -17, 2, 3, 9, 'crest').box(-1, 6, -10, 2, 3, 5, 'crest')
head.pair(5.3, 2, -9, 1, 4, 4, 'socket').pair(5.6, 3, -8.5, 1, 2, 2, 'eye', 0.2).pair(2.4, 3, -23, 1, 1, 3, 'nostril').pair(5, -5, -5, 2, 6, 6)
head.box(-3, -4, -35, 6, 1, 24, 'mouth')
for k in range(9): head.pair(2.2 if k < 6 else 3.2, -5 + (k % 2) * 0.4, -35 + k * 2.6, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -3, -2), (10, 0, 0), (-5, 1), -55)
jaw.box(-5.5, -4, -6, 11, 4, 8).box(-3.5, -3.6, -18, 7, 3, 12).box(-2.5, -3.4, -31, 5, 3, 13).box(-3.5, -3.6, -36, 7, 3, 5)
jaw.box(-2.5, -1.4, -34, 5, 1, 26, 'mouth').box(-1.5, -0.8, -24, 3, 1, 15, 'tongue')
for k in range(8): jaw.pair(1.8 if k < 6 else 2.8, -1 + (k % 2) * 0.3, -34 + k * 2.8, 1, 2, 1, 'tooth')
# the sail: a skin membrane held up by long spines, highest over the hips
def sail(bone, y, parts):
    for z, d, h in parts:
        bone.box(-1, y, z, 2, h, d, 'sail')
        for s in range(z + 1, z + d, 4): bone.box(-1.5, y + h - 1, s, 3, 2, 1, 'spine')
sail(b['torso'], 10, ((-11, 4, 17), (-7, 4, 23), (-3, 4, 28)))
sail(b['hips'], 10, ((-9, 5, 31), (-4, 5, 33), (1, 5, 32), (6, 5, 29)))
sail(b['tail1'], 9, ((0, 5, 25), (5, 5, 20), (10, 6, 15)))
sail(b['tail2'], 9, ((0, 6, 10), (6, 6, 6), (12, 5, 3)))
# a saddle on the shoulders, in front of the sail: two seats one behind the other
s = M.bone('saddle', b['torso'], (0, 0, 0), (0, 0, 0), (0, 1), 0)
s.box(-5, 9, -27, 10, 2, 16, 'blanket').box(-8, 6, -26, 16, 3, 14, 'blanket').pair(7, -4, -25, 2, 10, 12, 'blanket')
s.box(-3, 11, -28, 6, 4, 3, 'wood').box(-4, 11, -25, 8, 3, 6, 'leather').box(-4, 11, -19, 8, 4, 2, 'wood').box(-4, 11, -17, 8, 3, 5, 'leather').box(-4, 11, -12, 8, 5, 2, 'wood')
s.pair(1.5, 15, -29, 2, 3, 2, 'bone').pair(8, -12, -22, 1, 18, 3, 'strap')
# strong arms with a big hooked thumb claw, for fish
arm = M.bone('left_arm', b['chest'], (7, -10, -6), (30, 0, -8), (-9, 3), 0); arm.box(-2, -10, -3, 5, 12, 6)
fore = M.bone('left_forearm', arm, (0, -9, 0), (-60, 0, 0), (-10, 1), 0); fore.box(-2, -10, -2, 4, 11, 5).box(-2.5, -12, -2.5, 5, 3, 5)
fore.box(-2, -18, -3, 1, 6, 2, 'claw').box(-0.5, -16, -2.8, 1, 4, 2, 'claw').box(1, -16, -2.5, 1, 4, 2, 'claw')
M.mirror(arm, b['chest']); theropod.finish_legs(M, b)

HIDE = [(34, 30, 26), (52, 46, 38), (72, 64, 50), (96, 84, 64), (122, 106, 80), (148, 130, 98), (174, 156, 120), (198, 182, 146), (218, 206, 174)]
SAIL = [(62, 24, 20), (98, 36, 26), (138, 54, 32), (176, 84, 44), (206, 126, 70), (228, 170, 108)]
def pattern(t, along, n1, n2, x):
    """Uneven dark blotches down the back, fading on the flanks, like a crocodile's."""
    spot = hash2(np.floor(along / 5), np.floor(x / 4 + 50), 31); return -1.6 * (spot > 0.62) * (t > 0.45) - 0.5 * (n2 > 0.8)
def sail_(bone, box, side, x, y, z, fine, n1, n2, up):
    """Dark red at the root, warm bands up the spines, a pale rim."""
    h = np.clip((y - box.y) / max(box.h, 1), 0, 1); band = (np.floor(z + 200) % 4 == 0) & (side in ('west', 'east'))
    return ramp(SAIL, 0.6 + h * 3.6 + (fine - 0.5) * 0.7 - band * 0.9)
def special(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head': return (y > 3 + n2 * 2) & (side != 'bottom'), ramp(HIDE, 2.4 + fine + n1)
def waves(run, across): d = (run * 2 + across) % 10; return np.where(d < 2, 1, np.where(across % 7 == 0, 2, 0))
GROUND = [(36, 70, 72), (48, 88, 90), (62, 106, 106)]
CLOTH = saddlery.mats(GROUND, [(214, 196, 150), (186, 166, 120)], [(150, 60, 36), (122, 46, 28)], waves)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((170, 140, 40), (232, 204, 80))), 'socket': [(24, 22, 20), (34, 30, 26)], 'nostril': [(20, 18, 16), (30, 26, 22)], 'crest': SAIL[2:],
    'sail': sail_, 'spine': [(120, 46, 30), (180, 120, 80), (222, 196, 160)],
    'mouth': [(96, 34, 40), (140, 56, 60)], 'tongue': [(150, 66, 70), (178, 88, 88)], 'tooth': [(196, 184, 152), (236, 228, 204)], 'claw': [(30, 26, 24), (58, 50, 44), (88, 78, 66)]}, special=special))
M.save_texture('spinosaurus'); M.save_cloth('spinosaurus', GROUND); M.save_java('SpinosaurusGeometry', 'tools/dinos/spinosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (7.4, (0, 40, 10)), (7.2, (0, 40, -10)), (14, (0, 62, -50)))
