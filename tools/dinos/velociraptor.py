#!/usr/bin/env python3
"""Velociraptor: model, texture and preview.   python3 tools/dinos/velociraptor.py [preview.png]"""
import math, sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp

M = Model(256); M.hip = 30
# VelociraptorModel.java uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 30.0, 13.0, 13.0, 9.0, 2.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-7, 7), along=0)
hips.box(-5, -6, -6, 10, 12, 13).box(-3, 5, -5, 6, 2, 12)
torso = M.bone('torso', hips, (0, 1, -5), (-4, 0, 0), (-7, 6), -5); torso.box(-5, -7, -12, 10, 12, 14).box(-3, 4, -11, 6, 2, 12)
chest = M.bone('chest', torso, (0, 0, -11), (-4, 0, 0), (-7, 6), -16); chest.box(-4.5, -7, -8, 9, 12, 10).box(-3, 4, -7, 6, 2, 8)
neck = M.bone('neck', chest, (0, 1, -6), (-42, 0, 0), (-5, 5), -23); neck.box(-3, -5, -9, 6, 10, 12)
neck2 = M.bone('neck2', neck, (0, 0, -8), (-8, 0, 0), (-4, 4), -32); neck2.box(-2.5, -4, -8, 5, 8, 10)
head = M.bone('head', neck2, (0, 1, -6), (58, 0, 0), (-4, 4), -40)
head.box(-3.5, -3, -6, 7, 7, 8).box(-2.5, -3, -12, 5, 5, 7).box(-2, -3, -17, 4, 4, 6)
head.pair(2, 2.5, -6, 2, 2, 4, 'brow').pair(3, 0, -5, 1, 3, 3, 'socket').pair(3.3, 1, -4.5, 1, 2, 2, 'eye').pair(1.4, -0.5, -16.5, 1, 1, 2, 'nostril')
for k in range(5): head.pair(1.2 + (k > 1) * 0.5, -4, -16.5 + k * 2.3, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -2.6, -1), (6, 0, 0), (-3, 1), -40); jaw.box(-2.5, -2, -10, 5, 2, 11).box(-1.5, -2, -15, 3, 2, 6)
for k in range(4): jaw.pair(0.7 + (k > 1) * 0.6, 0, -14 + k * 2.4, 1, 1, 1, 'tooth')
parent, pivot, along = hips, (0, 2, 6), 6
for k, (w, h, ln, tilt) in enumerate(((8, 9, 11, 3), (6, 7, 12, 2), (4, 5, 12, 0), (3, 4, 12, -2), (2, 3, 12, -3))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along); t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    parent, pivot, along = t, (0, 0.2, ln - 1), along + ln
arm = M.bone('left_arm', chest, (4, -4, -5), (38, 0, -6), (-8, 2), 0); arm.box(-1, -8, -2, 3, 10, 4)
fore = M.bone('left_forearm', arm, (0.5, -7, 0), (-88, 0, 0), (-7, 1), 0); fore.box(-1, -7, -1.5, 2, 8, 3)
hand = M.bone('left_hand', fore, (0, -7, 0), (42, 0, 0), (-5, 1), 0); hand.box(-1.5, -2, -1.5, 3, 3, 3)
for k in range(3): hand.box(-1.5 + k, -5, -1.5 + k, 1, 4, 1, 'claw')
M.mirror(arm, chest)
ankle = math.radians(-24); az = 1.0 - META * math.sin(ankle); ay = FOOT + META * math.cos(ankle); dy = HIP - ay
d = min(math.hypot(az, dy), THIGH + SHIN - 0.05); base = math.atan2(az, dy); a = base - math.acos((THIGH ** 2 + d ** 2 - SHIN ** 2) / (2 * THIGH * d))
b = math.atan2(az - THIGH * math.sin(a), HIP - THIGH * math.cos(a) - ay)
thigh = M.bone('left_thigh', root, (4.5, HIP, 0), (math.degrees(a), 0, 0), (-13, 5), 0); thigh.box(-3, -9, -5, 6, 14, 10).box(-2, -14, -3, 4, 7, 6)
shin = M.bone('left_shin', thigh, (0, -THIGH, 0), (math.degrees(b - a), 0, 0), (-13, 2), 0); shin.box(-2, -7, -2.5, 4, 9, 5).box(-1.5, -13, -1.5, 3, 7, 3)
meta = M.bone('left_meta', shin, (0, -SHIN, 0), (math.degrees(ankle - b), 0, 0), (-9, 2), 0); meta.box(-1.5, -9, -1.5, 3, 11, 3)
foot = M.bone('left_foot', meta, (0, -META, 0), (-math.degrees(ankle), 0, 0), (-3, 1), 0)
foot.box(-2, -2.5, -3, 4, 2, 4).box(0.2, -2.5, -8, 2, 2, 6).box(-1.8, -2.5, -7, 2, 2, 5).box(0.7, -2.5, -10, 1, 1, 2, 'claw').box(-1.3, -2.5, -9, 1, 1, 2, 'claw')
foot.box(-3, -1.5, -5, 1, 2, 4).box(-3, 0, -7, 1, 3, 2, 'claw').box(-3, -1, -8, 1, 2, 1, 'claw')                       # the raised sickle claw
M.mirror(thigh, root)

HIDE = [(34, 26, 22), (52, 38, 29), (74, 53, 37), (99, 72, 48), (124, 93, 62), (148, 116, 80), (172, 142, 103), (194, 168, 129), (212, 192, 156)]
RUST = [(74, 30, 22), (108, 44, 28), (140, 62, 36), (166, 88, 52)]
def pattern(t, along, n1, n2, x):
    """Thin broken tiger stripes."""
    wave = np.sin((along / 5.6 + (n1 - 0.5) * 0.8) * 2 * np.pi); reach = np.interp(t, (0.3, 0.6, 1), (1.2, 0.35, -0.35))
    return -2.3 * np.clip((wave - reach) * 3, 0, 1)
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head': return (y > 0.5 + n2 * 1.4) & (z > -9), ramp(RUST, 0.6 + fine * 1.2 + n1)
    if bone.name in ('neck', 'neck2', 'chest', 'torso'): return (t > 0.82 - n1 * 0.12) & (n2 > 0.3), ramp(RUST, 0.4 + fine + n1)
M.pack()
M.paint(skin(HIDE, pattern, {'eye': eye(((196, 130, 22), (246, 204, 70))), 'socket': [(22, 18, 16), (34, 26, 22)], 'nostril': [(20, 16, 14), (28, 22, 18)], 'brow': RUST[:3],
    'tooth': [(206, 194, 166), (232, 222, 198)], 'claw': [(26, 22, 20), (46, 40, 36), (78, 70, 62)]}, special=face))
M.save_texture('velociraptor'); M.save_java('VelociraptorGeometry', 'tools/dinos/velociraptor.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (10.5, (0, 28, 6)), (10, (0, 28, 0)), (19, (0, 46, -30)))
