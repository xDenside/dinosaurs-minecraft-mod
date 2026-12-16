#!/usr/bin/env python3
"""Carnotaurus: model, texture and preview.   python3 tools/dinos/carnotaurus.py [preview.png]
The bull of the badlands: a short deep face with a thick horn over each eye, arms so small they are hardly there, long
running legs, and rows of round scales down its sides."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped

M = Model(256); M.hip = 36
# CarnotaurusModel (BipedModel.Kind CARNOTAURUS) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 36.0, 15.0, 15.0, 11.0, 3.0
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-8, 8), along=0)
hips.box(-6, -7, -7, 12, 14, 15).box(-3, 6, -6, 6, 2, 14)
torso = M.bone('torso', hips, (0, 1, -6), (-2, 0, 0), (-10, 7), -6); torso.box(-6.5, -10, -15, 13, 16, 17).box(-3.5, 5, -14, 7, 3, 15)
# Rows of big round scales along the flanks.
for k in range(4): torso.pair(6.3, -2 + (k % 2) * 2, -13 + k * 4, 1, 2, 2, 'scute')
chest = M.bone('chest', torso, (0, 0, -14), (-3, 0, 0), (-9, 6), -20); chest.box(-5.5, -9, -9, 11, 14, 11).box(-3, 4, -8, 6, 2, 9)
neck = M.bone('neck', chest, (0, 1, -7), (-28, 0, 0), (-5, 5), -28); neck.box(-4, -5, -10, 8, 11, 12)
neck2 = M.bone('neck2', neck, (0, 0, -9), (-6, 0, 0), (-5, 5), -38); neck2.box(-3.5, -5, -8, 7, 10, 10)
head = M.bone('head', neck2, (0, 1, -7), (34, 0, 0), (-4, 5), -45)
# A short, deep, blunt face; the horns stand out sideways over the eyes and curve up.
head.box(-4.5, -4, -8, 9, 9, 10).box(-3.5, -4, -15, 7, 8, 8).box(-3, -4, -18, 6, 6, 3)
head.pair(4, 3, -8, 3, 3, 4, 'horn').pair(6.5, 4, -7, 2, 3, 3, 'horn').pair(7.5, 6, -6.5, 1, 2, 2, 'horn')
head.pair(3.7, 0.5, -10, 1, 3, 3, 'socket').pair(4, 1, -9.5, 1, 2, 2, 'eye').pair(1.6, 0, -17.5, 1, 2, 2, 'nostril')
for k in range(5): head.pair(2.2 + (k > 2) * 0.4, -5, -17.5 + k * 2.4, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -3.6, -1), (5, 0, 0), (-3, 1), -45); jaw.box(-4, -2.5, -9, 8, 3, 10).box(-3, -2.5, -17, 6, 3, 9)
for k in range(4): jaw.pair(1.8, 0.4, -16 + k * 2.6, 1, 1, 1, 'tooth')
biped.tail(M, hips, (0, 2, 7), 7, ((10, 11, 13, 3), (8, 9, 13, 2), (6, 7, 13, 0), (4, 5, 13, -2), (3, 4, 12, -3), (2, 3, 10, -3)))
# Tiny arms: a stump of an upper arm and a forearm hardly longer than a hand.
arm = M.bone('left_arm', chest, (5, -5, -6), (20, 0, -4), (-4, 1), 0); arm.box(-1, -4, -1.5, 3, 5, 3)
fore = M.bone('left_forearm', arm, (0.5, -3.5, 0), (-60, 0, 0), (-3, 1), 0); fore.box(-1, -3, -1, 2, 3, 2)
hand = M.bone('left_hand', fore, (0, -3, 0), (30, 0, 0), (-2, 1), 0); hand.box(-1, -2, -1, 2, 2, 2)
M.mirror(arm, chest)
biped.legs(M, root, 5, HIP, THIGH, SHIN, META, FOOT, -22, 1.0,
           [(-3.5, -10, -6, 7, 16, 12), (-2.5, -15, -4, 5, 7, 8)], [(-2.5, -9, -3, 5, 11, 6), (-2, -15, -2, 4, 8, 4)], [(-2, -11, -2, 4, 13, 4)],
           [(-2.5, -3, -3, 5, 3, 5), (-1, -3, -10, 2, 2, 8), (1.5, -3, -8, 2, 2, 6), (-3.5, -3, -8, 2, 2, 6),
            (-0.5, -3, -12, 1, 1, 2, 'claw'), (2, -3, -10, 1, 1, 2, 'claw'), (-3, -3, -10, 1, 1, 2, 'claw')])

# Brick-red above like the badlands rock, dark bands across the back, a dusty cream belly; the scales a shade paler.
HIDE = [(34, 18, 14), (52, 26, 18), (74, 36, 24), (98, 50, 32), (124, 66, 42), (150, 88, 58), (176, 118, 84), (200, 154, 118), (222, 192, 158)]
def bands(t, along, n1, n2, x):
    wave = np.sin((along / 10 + (n1 - 0.5) * 0.8) * 2 * np.pi); reach = np.interp(t, (0.35, 0.65, 1), (1.4, 0.4, -0.2))
    return -1.7 * np.clip((wave - reach) * 2.4, 0, 1)
def scales(bone, box, side, x, y, z, t, along, fine, n1, n2):
    """Rows of pale round scales on the flanks and neck, as the skin impressions show."""
    if bone.name not in ('torso', 'hips', 'chest', 'neck', 'neck2') or box.mat != 'hide' or side not in ('west', 'east'): return None
    row = np.floor((y + 200) / 3); col = np.floor((z + 200 + (row % 2) * 2) / 4)
    dot = ((y + 200) % 3 < 1.2) & ((z + 200 + (row % 2) * 2) % 4 < 1.6) & (t > 0.42) & (t < 0.85) & (hash2(col, row, 5) < 0.7)
    return dot, np.array((188, 132, 96.0))
def horn(bone, box, side, x, y, z, fine, n1, n2, up):
    return ramp([(36, 26, 22), (58, 44, 34), (86, 68, 52), (118, 98, 76), (152, 132, 104)], 0.8 + up * 1.4 + (fine - 0.5) * 0.8 + (box.x > 6 or box.x < -8) * 1.0)
M.pack()
M.paint(skin(HIDE, bands, {'eye': eye(((170, 120, 30), (230, 190, 70))), 'socket': [(24, 14, 12), (38, 22, 18)], 'nostril': [(22, 12, 10), (30, 18, 14)],
    'horn': horn, 'scute': [(150, 96, 66), (180, 128, 92), (204, 160, 122)],
    'tooth': [(214, 204, 176), (238, 230, 210)], 'claw': [(28, 22, 18), (48, 40, 34), (82, 72, 62)]}, belly=(7.4, 7.0, 5.6, 4.4, 3.2, 2.6), special=scales))
M.save_texture('carnotaurus'); M.save_java('CarnotaurusGeometry', 'tools/dinos/carnotaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (8.6, (0, 36, 2)), (8, (0, 36, -4)), (14, (0, 52, -40)))
