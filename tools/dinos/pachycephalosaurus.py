#!/usr/bin/env python3
"""Pachycephalosaurus: model, texture and preview.   python3 tools/dinos/pachycephalosaurus.py [preview.png]
A stocky two-legged plant eater with a dome of solid bone on its head, ringed with knobs. Carries one rider."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped, saddlery

M = Model(256); M.hip = 26
# BipedModel.java (Kind.PACHYCEPHALOSAURUS) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 26.0, 11.0, 11.0, 7.0, 2.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-8, 8), along=0)
hips.box(-6, -7, -7, 12, 14, 14).box(-3, 6, -6, 6, 2, 13)
torso = M.bone('torso', hips, (0, 1, -6), (-2, 0, 0), (-10, 7), -6); torso.box(-7, -9, -13, 14, 16, 15).box(-4, 6, -12, 8, 2, 13)
chest = M.bone('chest', torso, (0, 0, -12), (-4, 0, 0), (-9, 6), -18); chest.box(-5.5, -8, -8, 11, 13, 10).box(-3, 4, -7, 6, 2, 8)
# A light seat for one, strapped round the barrel of its body.
saddle = M.bone('saddle', torso, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-6, 8, -12, 12, 2, 15, 'blanket').box(-8, 6, -11, 16, 2, 13, 'blanket').pair(7, -3, -9, 2, 10, 10, 'blanket')
saddle.box(-3, 10, -10, 6, 3, 10, 'leather').box(-4, 10, 0, 8, 5, 2, 'wood').box(-2, 10, -12, 4, 5, 2, 'wood').box(-5, 10, 2, 10, 4, 4, 'roll').pair(1, 14, -13, 1, 3, 2, 'bone')
saddle.pair(7, -10, -6, 1, 8, 3, 'strap').box(-8, -11, -6, 16, 2, 3, 'strap').pair(9, -4, -6, 1, 3, 4, 'bone')
neck = M.bone('neck', chest, (0, 1, -6), (-26, 0, 0), (-5, 5), -24); neck.box(-4, -5, -8, 8, 10, 10)
neck2 = M.bone('neck2', neck, (0, 0, -7), (-6, 0, 0), (-4, 4), -31); neck2.box(-3.5, -4, -7, 7, 8, 9)
head = M.bone('head', neck2, (0, 1, -6), (32, 0, 0), (-4, 6), -38)
head.box(-4, -4, -7, 8, 8, 9).box(-2.5, -4, -12, 5, 5, 6).box(-1.5, -4, -14, 3, 3, 2, 'beak')
# The dome: thick bone, highest at the back, ringed with blunt knobs, and little horns on the nose.
head.box(-4.5, 3, -8, 9, 4, 11, 'dome').box(-3.5, 7, -7, 7, 2, 9, 'dome').box(-2, 9, -5, 4, 1, 5, 'dome')
head.pair(4, 2, 0, 2, 2, 2, 'knob').pair(3.5, 4, 2, 2, 2, 2, 'knob').box(-1, 4, 3, 2, 2, 2, 'knob').pair(4.5, 1, -4, 1, 2, 2, 'knob').pair(1.5, 4, 3, 1, 2, 1, 'knob')
head.box(-1, 1, -13, 2, 1, 3, 'knob').pair(1.5, 0, -12, 1, 1, 2, 'knob').pair(2.5, -1, -9, 1, 1, 2, 'knob')
head.pair(4, -0.5, -6, 1, 3, 3, 'socket').pair(4.3, 0.5, -5.5, 1, 2, 2, 'eye').pair(1.5, -2, -13.5, 1, 1, 2, 'nostril')
jaw = M.bone('jaw', head, (0, -3.5, -1), (3, 0, 0), (-3, 1), -38); jaw.box(-3, -2, -10, 6, 2, 11).box(-1.5, -2, -13, 3, 2, 3, 'beak')
biped.tail(M, hips, (0, 2, 6), 6, ((9, 10, 12, 6), (7, 8, 12, 2), (5, 6, 12, -1), (3, 4, 11, -3), (2, 3, 9, -3)))
arm = M.bone('left_arm', chest, (4.5, -4, -5), (30, 0, -6), (-6, 1), 0); arm.box(-1, -6, -1.5, 2, 7, 3)
fore = M.bone('left_forearm', arm, (0, -5.5, 0), (-70, 0, 0), (-5, 1), 0); fore.box(-1, -5, -1, 2, 6, 2)
hand = M.bone('left_hand', fore, (0, -5, 0), (30, 0, 0), (-3, 1), 0); hand.box(-1, -2, -1, 2, 2, 2)
for k in range(3): hand.box(-1 + k * 0.5, -3, -1.5 + k * 0.5, 1, 1, 1, 'claw')
M.mirror(arm, chest)
biped.legs(M, root, 4.5, HIP, THIGH, SHIN, META, FOOT, -20, 1.0,
           [(-3.5, -8, -5, 7, 12, 10), (-2.5, -11, -3, 5, 5, 6)], [(-2.5, -7, -2.5, 5, 9, 5), (-2, -11, -2, 4, 6, 4)], [(-2, -7, -2, 4, 9, 4)],
           [(-2.5, -2.5, -3, 5, 3, 5), (-1, -2.5, -8, 2, 2, 6), (1.3, -2.5, -6, 2, 2, 4), (-3.3, -2.5, -6, 2, 2, 4),
            (-0.5, -2.5, -9, 1, 1, 1, 'claw'), (1.8, -2.5, -7, 1, 1, 1, 'claw'), (-2.8, -2.5, -7, 1, 1, 1, 'claw')])

# Chestnut with thin cream stripes down its sides, like a bongo antelope; a pale dome with a dark band and dark knobs.
HIDE = [(34, 20, 14), (52, 30, 18), (74, 42, 24), (98, 58, 32), (122, 76, 42), (146, 98, 58), (172, 124, 80), (198, 156, 112), (222, 192, 152)]
DOME = [(88, 66, 48), (124, 100, 76), (160, 138, 108), (190, 172, 140), (212, 198, 170)]
def stripes(t, along, n1, n2, x):
    """Thin pale bands from the spine down the flanks, and a dark line along the back."""
    band = np.abs(((along + (n1 - 0.5) * 2) % 6.5) - 3.25) < 0.55
    return 2.6 * (band & (t > 0.35) & (t < 0.92)) - 1.1 * (t > 0.93)
def dome(bone, box, side, x, y, z, fine, n1, n2, up):
    edge = (y < 4.2) & (box.y == 3)
    return ramp(DOME, 2.4 + up * 1.2 + (fine - 0.5) * 0.9 + (n1 - 0.5) * 0.8 - edge * 1.6 + (side == 'top') * 0.6)
def zigzag(run, across):
    """Ochre cloth with dark brown zigzags and a teal border."""
    a = across % 7; return np.where(a == 0, 2, np.where(np.abs(run % 6 - 3) + 1 == a, 1, 0))
GROUND = [(128, 88, 38), (156, 112, 50), (184, 138, 66)]
CLOTH = saddlery.mats(GROUND, [(62, 36, 22), (82, 50, 30)], [(40, 104, 104), (30, 80, 82)], zigzag)
M.pack()
M.paint(skin(HIDE, stripes, {**CLOTH, 'eye': eye(((130, 84, 30), (200, 150, 64))), 'socket': [(26, 18, 14), (40, 28, 20)], 'nostril': [(24, 16, 12), (34, 24, 18)],
    'dome': dome, 'knob': [(46, 40, 36), (70, 62, 54), (98, 88, 76)], 'beak': [(58, 46, 36), (84, 70, 54), (112, 96, 76)], 'claw': [(30, 26, 22), (54, 48, 40), (84, 76, 66)]},
    belly=(7.4, 7.0, 5.4, 4.2, 3.0, 2.4)))
M.save_texture('pachycephalosaurus'); M.save_cloth('pachycephalosaurus', GROUND); M.save_java('PachycephalosaurusGeometry', 'tools/dinos/pachycephalosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (11, (0, 28, 4)), (10, (0, 28, 0)), (17, (0, 44, -30)))
