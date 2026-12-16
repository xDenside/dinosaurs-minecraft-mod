#!/usr/bin/env python3
"""Compsognathus: model, texture and preview.   python3 tools/dinos/compsognathus.py [preview.png]
Built at twice its size; CompsognathusModel shrinks the whole root by SIZE, so it stands about as high as a chicken."""
import math, sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp

M = Model(128); M.hip = 18
# CompsognathusModel.java uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 18.0, 7.0, 8.0, 6.0, 1.0
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-4, 4), along=0)
hips.box(-3, -4, -4, 6, 8, 8).box(-2, 3, -3, 4, 2, 7)
torso = M.bone('torso', hips, (0, 0, -4), (-3, 0, 0), (-4, 4), -4); torso.box(-3, -4, -7, 6, 7, 8).box(-2, 2, -6, 4, 2, 7)
chest = M.bone('chest', torso, (0, 0, -6), (-4, 0, 0), (-4, 3), -10); chest.box(-2.5, -4, -5, 5, 6, 6)
neck = M.bone('neck', chest, (0, 0, -4), (-40, 0, 0), (-2, 2), -14); neck.box(-1.5, -2, -6, 3, 4, 7)
neck2 = M.bone('neck2', neck, (0, 0, -5), (-12, 0, 0), (-2, 2), -19); neck2.box(-1.5, -2, -5, 3, 4, 6)
head = M.bone('head', neck2, (0, 0.5, -4), (62, 0, 0), (-2, 3), -23)
head.box(-2, -2, -4, 4, 4, 5).box(-1.5, -2, -8, 3, 3, 4).box(-1, -2, -10, 2, 2, 2)
head.pair(1.6, -0.2, -3.5, 1, 2, 2, 'eye')
jaw = M.bone('jaw', head, (0, -2, -1), (4, 0, 0), (-1, 0), -23); jaw.box(-1.5, -1, -8, 3, 1, 8).box(-1, -1, -10, 2, 1, 2)
parent, pivot, along = hips, (0, 1, 3), 3
for k, (w, h, ln, tilt) in enumerate(((5, 5, 6, 6), (4, 4, 7, 2), (3, 3, 7, 0), (2, 3, 7, -2), (2, 2, 7, -3), (1, 2, 6, -2))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along); t.box(-w / 2, -h / 2, -1, w, h, ln + 1)
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
arm = M.bone('left_arm', chest, (2.5, -2, -3), (40, 0, -8), (-4, 1), 0); arm.box(-0.5, -4, -1, 1, 5, 2)
fore = M.bone('left_forearm', arm, (0, -3.5, 0), (-80, 0, 0), (-4, 1), 0); fore.box(-0.5, -4, -0.5, 1, 4, 1).box(-0.5, -5, -0.5, 1, 1, 1, 'claw')
M.mirror(arm, chest)
ankle = math.radians(-22); az = 0.5 - META * math.sin(ankle); ay = FOOT + META * math.cos(ankle); dy = HIP - ay
d = min(math.hypot(az, dy), THIGH + SHIN - 0.05); a = math.atan2(az, dy) - math.acos((THIGH ** 2 + d ** 2 - SHIN ** 2) / (2 * THIGH * d))
b = math.atan2(az - THIGH * math.sin(a), HIP - THIGH * math.cos(a) - ay)
thigh = M.bone('left_thigh', root, (2.5, HIP, 0), (math.degrees(a), 0, 0), (-7, 3), 0); thigh.box(-1.5, -6, -2, 3, 8, 4).box(-1, -8, -1.5, 2, 3, 3)
shin = M.bone('left_shin', thigh, (0, -THIGH, 0), (math.degrees(b - a), 0, 0), (-8, 1), 0); shin.box(-1, -5, -1.5, 2, 6, 3).box(-0.5, -8, -0.5, 1, 4, 1, 'bare')
meta = M.bone('left_meta', shin, (0, -SHIN, 0), (math.degrees(ankle - b), 0, 0), (-6, 1), 0); meta.box(-0.5, -6, -0.5, 1, 7, 1, 'bare')
foot = M.bone('left_foot', meta, (0, -META, 0), (-math.degrees(ankle), 0, 0), (-2, 1), 0)
foot.box(-1, -1, -2, 2, 2, 2, 'bare').box(-0.5, -1, -5, 1, 1, 3, 'bare').box(0.5, -1, -4, 1, 1, 2, 'bare').box(-1.5, -1, -4, 1, 1, 2, 'bare')
M.mirror(thigh, root)

# Sandy olive, darker saddle-stripes down the back, a cream belly.
HIDE = [(38, 36, 22), (56, 52, 30), (78, 72, 40), (104, 96, 54), (130, 120, 72), (156, 146, 94), (182, 172, 122), (206, 198, 156), (226, 220, 188)]
def stripes(t, along, n1, n2, x):
    wave = np.sin((along / 4.2 + (n1 - 0.5) * 0.6) * 2 * np.pi); reach = np.interp(t, (0.45, 0.7, 1), (1.3, 0.2, -0.4))
    return -2.4 * np.clip((wave - reach) * 3, 0, 1)
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head' and side in ('west', 'east'):      # a dark stripe from the snout through the eye
        return (np.abs(y - 0.5) < 0.5) & (z < -1) & (z > -7), np.array((62, 54, 32.0))
M.pack()
M.paint(skin(HIDE, stripes, {'eye': eye(((150, 96, 20), (222, 170, 52))), 'snout': [(70, 60, 40), (96, 84, 56), (120, 108, 74)], 'crest': [(118, 62, 34), (150, 84, 44), (176, 108, 58)],
    'bare': [(70, 58, 44), (92, 78, 58), (116, 100, 76)], 'claw': [(30, 26, 22), (52, 46, 40)]}, belly=(7.4, 7.0, 5.8, 4.6, 3.2, 2.6), limb=(3.6, 4.2, 4.8, 4.4), special=face))
M.save_texture('compsognathus'); M.save_java('CompsognathusGeometry', 'tools/dinos/compsognathus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (17, (0, 15, 4)), (17, (0, 15, 0)), (40, (0, 28, -18)))
