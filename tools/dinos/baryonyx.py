#!/usr/bin/env python3
"""Baryonyx: model, texture and preview.   python3 tools/dinos/baryonyx.py [preview.png]
A fisher: a long low snout like a crocodile's, and a great hooked claw on each thumb."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped

M = Model(256); M.hip = 36
# BipedModel.java (Kind.BARYONYX) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 36.0, 15.0, 15.0, 10.0, 3.0
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-8, 8), along=0)
hips.box(-6, -7, -7, 12, 14, 15).box(-3, 6, -6, 6, 2, 14)
torso = M.bone('torso', hips, (0, 1, -6), (-3, 0, 0), (-10, 7), -6); torso.box(-6.5, -10, -15, 13, 16, 17).box(-3.5, 5, -14, 7, 3, 15)
chest = M.bone('chest', torso, (0, 0, -14), (-3, 0, 0), (-9, 6), -20); chest.box(-5, -9, -9, 10, 14, 11).box(-3, 4, -8, 6, 2, 9)
neck = M.bone('neck', chest, (0, 1, -7), (-30, 0, 0), (-5, 5), -28); neck.box(-3.5, -5, -11, 7, 10, 13)
neck2 = M.bone('neck2', neck, (0, 0, -10), (-8, 0, 0), (-4, 4), -39); neck2.box(-3, -4, -10, 6, 8, 12)
head = M.bone('head', neck2, (0, 1, -8), (40, 0, 0), (-3, 4), -48)
head.box(-4, -3, -8, 8, 7, 10).box(-3, -3, -15, 6, 5, 8).box(-2, -3, -25, 4, 4, 11).box(-2.5, -3.5, -29, 5, 4, 4)
head.box(-1, 2, -16, 2, 2, 8, 'crest').box(-1, 4, -13, 2, 1, 4, 'crest')                    # a low bump of a crest above the nose
head.pair(3, 2.5, -7, 1, 2, 4, 'brow').pair(3.5, 0, -6, 1, 3, 3, 'socket').pair(3.8, 1, -5.5, 1, 2, 2, 'eye').pair(1.5, -0.5, -27, 1, 1, 2, 'nostril')
for k in range(8): head.pair(1.3 + (k < 2) * 0.6 + (k > 5) * 0.5, -4.5 - (k < 2) * 0.5, -28.5 + k * 2.6, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -2.6, -1), (5, 0, 0), (-3, 1), -48); jaw.box(-3, -2, -13, 6, 2, 14).box(-2, -2, -24, 4, 2, 12).box(-2.5, -2, -28, 5, 2, 4)
for k in range(6): jaw.pair(1.0 + (k < 1) * 0.6, 0, -27 + k * 2.8, 1, 1, 1, 'tooth')
biped.tail(M, hips, (0, 2, 7), 7, ((10, 11, 13, 3), (8, 9, 13, 2), (6, 7, 13, 0), (4, 5, 13, -2), (3, 4, 12, -3), (2, 3, 10, -3)))
arm = M.bone('left_arm', chest, (4.5, -5, -5), (34, 0, -6), (-9, 2), 0); arm.box(-1.5, -9, -2.5, 4, 11, 5)
fore = M.bone('left_forearm', arm, (0.5, -8, 0), (-80, 0, 0), (-8, 1), 0); fore.box(-1.5, -8, -2, 3, 9, 4)
hand = M.bone('left_hand', fore, (0, -8, 0), (40, 0, 0), (-6, 1), 0); hand.box(-2, -2, -2, 4, 3, 4)
hand.box(-2.5, -7, -2.5, 1, 6, 2, 'claw').box(-2.5, -9, -1.5, 1, 2, 2, 'claw').box(-0.5, -5, -1.5, 1, 4, 1, 'claw').box(1, -4, -1, 1, 3, 1, 'claw')     # the heavy thumb claw
M.mirror(arm, chest)
biped.legs(M, root, 5, HIP, THIGH, SHIN, META, FOOT, -22, 1.0,
           [(-3.5, -10, -6, 7, 16, 12), (-2.5, -15, -4, 5, 7, 8)], [(-2.5, -9, -3, 5, 11, 6), (-2, -15, -2, 4, 8, 4)], [(-2, -10, -2, 4, 12, 4)],
           [(-2.5, -3, -3, 5, 3, 5), (-1, -3, -10, 2, 2, 8), (1.5, -3, -8, 2, 2, 6), (-3.5, -3, -8, 2, 2, 6),
            (-0.5, -3, -12, 1, 1, 2, 'claw'), (2, -3, -10, 1, 1, 2, 'claw'), (-3, -3, -10, 1, 1, 2, 'claw'), (-1, -2.5, 2, 2, 1, 3, 'claw')])

# Olive grey above, a sandy side and a cream belly, broken dark blotches down the back like a gharial's.
HIDE = [(28, 32, 26), (40, 46, 36), (56, 62, 46), (76, 82, 58), (98, 102, 72), (124, 124, 90), (152, 148, 112), (182, 176, 140), (210, 204, 172)]
def blotches(t, along, n1, n2, x):
    wave = np.sin((along / 9 + (n1 - 0.5) * 0.9) * 2 * np.pi) + (n2 - 0.5) * 0.8; reach = np.interp(t, (0.4, 0.7, 1), (1.4, 0.45, 0.0))
    return -1.6 * np.clip((wave - reach) * 2.2, 0, 1)
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head' and side in ('west', 'east'):           # a pale lip line under a dark streak along the snout
        return (y < -1.6) & (y > -2.6) & (z < -6), np.array((176, 168, 130.0))
M.pack()
M.paint(skin(HIDE, blotches, {'eye': eye(((150, 124, 40), (214, 190, 90))), 'socket': [(20, 20, 16), (32, 32, 26)], 'nostril': [(18, 18, 14), (26, 26, 20)], 'brow': HIDE[2:5],
    'crest': [(88, 70, 50), (118, 96, 66), (150, 124, 86)], 'tooth': [(212, 204, 176), (236, 230, 208)], 'claw': [(24, 22, 20), (44, 40, 36), (80, 74, 64), (112, 104, 90)]},
    belly=(7.4, 7.0, 5.6, 4.4, 3.2, 2.6), special=face))
M.save_texture('baryonyx'); M.save_java('BaryonyxGeometry', 'tools/dinos/baryonyx.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (8.6, (0, 36, 2)), (8, (0, 36, -4)), (14, (0, 56, -42)))
