#!/usr/bin/env python3
"""Dilophosaurus: model, texture and preview.   python3 tools/dinos/dilophosaurus.py [preview.png]
Two thin crests on the head and a folded frill on each side of the neck, which BipedModel opens when it hisses or spits."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped

M = Model(256); M.hip = 32
# BipedModel.java (Kind.DILOPHOSAURUS) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 32.0, 13.0, 14.0, 10.0, 2.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-7, 7), along=0)
hips.box(-5, -6, -7, 10, 12, 14).box(-3, 5, -6, 6, 2, 13)
torso = M.bone('torso', hips, (0, 1, -6), (-4, 0, 0), (-8, 6), -6); torso.box(-5, -8, -13, 10, 13, 15).box(-3, 4, -12, 6, 2, 13)
chest = M.bone('chest', torso, (0, 0, -12), (-4, 0, 0), (-7, 6), -18); chest.box(-4, -7, -8, 8, 12, 10).box(-2.5, 4, -7, 5, 2, 8)
neck = M.bone('neck', chest, (0, 1, -6), (-46, 0, 0), (-4, 4), -25); neck.box(-3, -4, -10, 6, 9, 12)
neck2 = M.bone('neck2', neck, (0, 0, -9), (-10, 0, 0), (-4, 4), -35); neck2.box(-2.5, -4, -10, 5, 8, 12)
head = M.bone('head', neck2, (0, 1, -8), (60, 0, 0), (-3, 4), -44)
head.box(-3.5, -3, -7, 7, 7, 9).box(-2.5, -3, -13, 5, 5, 7).box(-2, -3.5, -19, 4, 4, 6)
# Two thin crests side by side, highest over the eyes.
head.pair(1, 2, -18, 1, 2, 14, 'crest').pair(1, 4, -15, 1, 2, 10, 'crest').pair(1, 6, -12, 1, 1, 5, 'crest')
head.pair(2.5, 2.5, -6, 1, 2, 4, 'brow').pair(3, 0, -5, 1, 3, 3, 'socket').pair(3.3, 1, -4.5, 1, 2, 2, 'eye').pair(1.3, -0.5, -18.5, 1, 1, 2, 'nostril')
for k in range(5): head.pair(1.2 + (k > 1) * 0.6, -4 - (k < 2) * 0.5, -18.5 + k * 2.6, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -2.6, -1), (6, 0, 0), (-3, 1), -44); jaw.box(-2.5, -2, -11, 5, 2, 12).box(-1.5, -2, -18, 3, 2, 8)
for k in range(4): jaw.pair(0.7 + (k > 1) * 0.6, 0, -16 + k * 2.6, 1, 1, 1, 'tooth')
# The frill, drawn open: BipedModel hides it, folded away, until the animal hisses or spits. Bright in front, plain skin behind.
frill = M.bone('left_frill', head, (3, -1, 1), (0, 78, 0), (-7, 7), 0)
frill.box(0, -7, 0, 1, 14, 8, 'frill').box(0, -5, 8, 1, 10, 2, 'frill').box(0, -3, 10, 1, 6, 1, 'frill')
M.mirror(frill, head)
biped.tail(M, hips, (0, 2, 6), 6, ((8, 9, 11, 3), (6, 7, 12, 2), (4, 6, 12, 0), (3, 4, 12, -2), (2, 3, 12, -3)))
arm = M.bone('left_arm', chest, (4, -4, -5), (36, 0, -6), (-8, 2), 0); arm.box(-1, -6, -2, 3, 8, 4)
fore = M.bone('left_forearm', arm, (0.5, -5, 0), (-84, 0, 0), (-6, 1), 0); fore.box(-1, -6, -1.5, 2, 7, 3)
hand = M.bone('left_hand', fore, (0, -6, 0), (40, 0, 0), (-5, 1), 0); hand.box(-1.5, -2, -1.5, 3, 3, 3)
for k in range(3): hand.box(-1.5 + k, -5, -1.5 + k * 0.9, 1, 4, 1, 'claw')
M.mirror(arm, chest)
biped.legs(M, root, 4.5, HIP, THIGH, SHIN, META, FOOT, -24, 1.0,
           [(-3, -9, -5, 6, 14, 10), (-2, -14, -3, 4, 7, 6)], [(-2, -8, -2.5, 4, 10, 5), (-1.5, -14, -1.5, 3, 8, 3)], [(-1.5, -10, -1.5, 3, 12, 3)],
           [(-2, -2.5, -3, 4, 2, 4), (-1, -2.5, -9, 2, 2, 7), (1.2, -2.5, -7, 2, 2, 5), (-3.2, -2.5, -7, 2, 2, 5),
            (-0.5, -2.5, -11, 1, 1, 2, 'claw'), (1.7, -2.5, -9, 1, 1, 2, 'claw'), (-2.7, -2.5, -9, 1, 1, 2, 'claw'), (-1, -2, 1, 2, 1, 3, 'claw')])

# Dusty olive-brown above with rows of pale flecks, like a lace monitor; a cream belly. Red crests, and the frill of a frilled lizard.
HIDE = [(30, 28, 20), (44, 40, 28), (62, 56, 38), (84, 76, 50), (108, 98, 66), (134, 122, 86), (162, 150, 112), (190, 178, 140), (214, 204, 170)]
CREST = [(98, 52, 36), (138, 74, 44), (176, 104, 58), (206, 142, 86), (228, 196, 150)]
def bands(t, along, n1, n2, x):
    """Dark cross bands down the back and tail."""
    wave = np.sin((along / 7.5 + (n1 - 0.5) * 0.7) * 2 * np.pi); reach = np.interp(t, (0.35, 0.65, 1), (1.3, 0.3, -0.3))
    return -1.8 * np.clip((wave - reach) * 2.5, 0, 1)
def flecks(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if 'left' in bone.name or 'right' in bone.name or bone.name == 'jaw': return None
    a, b = (z, y) if side in ('west', 'east') else (x, z) if side in ('top', 'bottom') else (x, y)
    row = np.floor((b + 200) / 3); col = np.floor((a + 200 + (row % 2) * 1.5) / 3)
    dot = ((b + 200) % 3 < 1) & ((a + 200 + (row % 2) * 1.5) % 3 < 1) & (hash2(col, row, 17) < 0.55) & (t > 0.45) & (np.sin((along / 7.5 + (n1 - 0.5) * 0.7) * 2 * np.pi) < 0.2)
    return dot, np.array((206, 192, 132.0))
def crest(bone, box, side, x, y, z, fine, n1, n2, up):
    bar = (np.floor(z + 100) % 3 == 0) & (side in ('west', 'east'))
    return ramp(CREST, 1.2 + up * 2.6 + (fine - 0.5) * 0.8 - bar * 1.2)
def frill_(bone, box, side, x, y, z, fine, n1, n2, up):
    """Outside: skin. Inside: yellow at the root, orange, a black rim, with dark ribs running out."""
    if side == 'west': return ramp(HIDE, 3.4 + (fine - 0.5) * 1.1 + (n1 - 0.5))
    r = np.hypot(z, y * 0.95); rib = (np.floor(np.degrees(np.arctan2(y, z + 2)) / 15) % 2 == 0) & (r > 2.5)
    inner = ramp([(238, 204, 92), (226, 158, 58), (204, 102, 40), (138, 46, 28), (52, 24, 18)], np.interp(r, (0, 2.5, 5.5, 8.5, 10.2), (0, 1, 2, 3, 4)) + (fine - 0.5) * 0.6 + rib * 0.7)
    if side == 'east': return inner
    return ramp([(48, 22, 18), (86, 32, 24)], fine * 1.4)
M.pack()
M.paint(skin(HIDE, bands, {'eye': eye(((176, 120, 20), (236, 196, 64))), 'socket': [(22, 18, 14), (34, 28, 22)], 'nostril': [(20, 16, 12), (28, 22, 16)], 'brow': CREST[:3],
    'crest': crest, 'frill': frill_, 'tooth': [(210, 198, 168), (234, 224, 200)], 'claw': [(26, 22, 18), (46, 40, 34), (78, 70, 60)]}, belly=(7.2, 6.8, 5.4, 4.2, 3.0, 2.4), special=flecks))
M.save_texture('dilophosaurus'); M.save_java('DilophosaurusGeometry', 'tools/dinos/dilophosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (10, (0, 32, 4)), (9.5, (0, 32, 0)), (17, (0, 52, -34)))
