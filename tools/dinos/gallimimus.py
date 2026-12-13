#!/usr/bin/env python3
"""Gallimimus: model, texture and preview.   python3 tools/dinos/gallimimus.py [preview.png]"""
import math, sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import saddlery

M = Model(256); M.hip = 38
# GallimimusModel.java uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 38.0, 14.0, 18.0, 14.0, 2.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-8, 9), along=0)
hips.box(-6, -7, -7, 12, 15, 15).box(-4, 7, -6, 8, 2, 14).box(-5, -5, 7, 10, 12, 4)
torso = M.bone('torso', hips, (0, 1, -6), (-5, 0, 0), (-9, 8), -6)
torso.box(-6.5, -9, -13, 13, 16, 15).box(-4, 6, -12, 8, 2, 13).box(-5, -10, -11, 10, 2, 11)
chest = M.bone('chest', torso, (0, 0, -12), (-5, 0, 0), (-8, 7), -18)
chest.box(-5, -8, -7, 10, 14, 9).box(-3.5, 5, -6, 7, 2, 8).box(-3.5, -6, -9, 7, 10, 3)
# A light seat for one, strapped behind the wings.
saddle = M.bone('saddle', torso, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-5, 7, -12, 10, 2, 16, 'blanket').box(-8, 6, -11, 16, 2, 14, 'blanket').pair(7, -4, -9, 2, 11, 10, 'blanket')
saddle.box(-3, 9, -10, 6, 3, 10, 'leather').box(-4, 9, 0, 8, 5, 2, 'wood').box(-2, 9, -12, 4, 5, 2, 'wood').box(-5, 9, 2, 10, 4, 4, 'roll').pair(1, 13, -13, 1, 3, 2, 'bone')
saddle.pair(7, -11, -6, 1, 8, 3, 'strap').box(-8, -12, -6, 16, 2, 3, 'strap').pair(9, -5, -6, 1, 3, 4, 'bone')
neck = M.bone('neck', chest, (0, 2, -5), (-28, 0, 0), (-6, 5), -26); neck.box(-3.5, -6, -8, 7, 10, 11).box(-4.5, -7, -5, 9, 12, 4, 'ruff')
neck2 = M.bone('neck2', neck, (0, 0, -7), (-30, 0, 0), (-4, 4), -34); neck2.box(-2.5, -4, -13, 5, 7, 15)
neck3 = M.bone('neck3', neck2, (0, 0, -12), (6, 0, 0), (-3, 3), -45); neck3.box(-2, -3, -12, 4, 6, 14)
head = M.bone('head', neck3, (0, 0.5, -11), (76, 0, 0), (-3, 4), -56)
head.box(-3, -3, -6, 6, 7, 8).box(-2, 3, -4, 4, 2, 6, 'crown').box(-2.5, -2, -10, 5, 5, 5).box(-2, -2, -15, 4, 3, 7, 'beak')
head.pair(2.6, 0, -5, 1, 3, 4, 'socket').pair(2.9, 0.5, -4.5, 1, 2, 3, 'eye').pair(1.2, 0.4, -12, 1, 1, 2, 'nostril').box(-1, 3.5, 1, 2, 3, 4, 'crown')
jaw = M.bone('jaw', head, (0, -2, 0), (3, 0, 0), (-2, 1), -56); jaw.box(-2.5, -2, -8, 5, 2, 9).box(-1.5, -1.6, -14, 3, 2, 8, 'beak')
parent, pivot, along = hips, (0, 2, 9), 9
for k, (w, h, ln, tilt) in enumerate(((8, 10, 12, 2), (5, 7, 12, 1), (4, 5, 12, -2), (3, 4, 12, -4))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along); t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k == 1: t.box(-5, -0.5, 4, 10, 1, 9, 'plume')
    if k == 2: t.box(-7, -0.3, 1, 14, 1, 12, 'plume').box(-1, 1.5, 0, 2, 3, 12, 'plume')
    if k == 3: t.box(-8, -0.1, 1, 16, 1, 9, 'plume').box(-6, -0.2, 9, 12, 1, 5, 'plume').box(-3, -0.3, 13, 6, 1, 4, 'plume').box(-1, 1, 0, 2, 3, 12, 'plume')
    parent, pivot, along = t, (0, 0.2, ln - 1), along + ln
# Little wings, folded back along its sides.
arm = M.bone('left_arm', chest, (5, -1, -3), (34, 0, -5), (-9, 2), 0); arm.box(-1, -9, -2, 2, 11, 4).box(0, -8, 0, 1, 10, 8, 'wing')
fore = M.bone('left_forearm', arm, (0, -8, 0), (-96, 0, 0), (-9, 1), 0); fore.box(-1, -9, -1.5, 2, 10, 3).box(0.2, -8, 0, 1, 11, 9, 'wing').box(0.1, -11, 1, 1, 4, 6, 'wing')
hand = M.bone('left_hand', fore, (0, -9, 0), (50, 0, 0), (-5, 1), 0); hand.box(-1, -4, -1.5, 2, 4, 3)
for k in range(3): hand.box(-0.5, -7, -1.5 + k, 1, 3, 1, 'claw')
M.mirror(arm, chest)
ankle = math.radians(-18); az = 1.0 - META * math.sin(ankle); ay = FOOT + META * math.cos(ankle); dy = HIP - ay
d = min(math.hypot(az, dy), THIGH + SHIN - 0.05); base = math.atan2(az, dy); a = base - math.acos((THIGH ** 2 + d ** 2 - SHIN ** 2) / (2 * THIGH * d))
b = math.atan2(az - THIGH * math.sin(a), HIP - THIGH * math.cos(a) - ay)
thigh = M.bone('left_thigh', root, (5.5, HIP, 0), (math.degrees(a), 0, 0), (-14, 6), 0); thigh.box(-3.5, -11, -6, 7, 17, 12).box(-2.5, -15, -4, 5, 6, 8)
shin = M.bone('left_shin', thigh, (0, -THIGH, 0), (math.degrees(b - a), 0, 0), (-18, 2), 0); shin.box(-2, -10, -3, 4, 12, 6, 'bare').box(-1.5, -18, -1.5, 3, 9, 3, 'bare')
meta = M.bone('left_meta', shin, (0, -SHIN, 0), (math.degrees(ankle - b), 0, 0), (-14, 2), 0); meta.box(-1.5, -14, -1.5, 3, 16, 3, 'bare')
foot = M.bone('left_foot', meta, (0, -META, 0), (-math.degrees(ankle), 0, 0), (-3, 1), 0)
foot.box(-2, -2.5, -3, 4, 3, 5, 'bare').box(-1, -2.5, -8, 2, 2, 6, 'bare').box(1, -2.5, -6, 2, 2, 5, 'bare').box(-3, -2.5, -6, 2, 2, 5, 'bare')
foot.box(-0.5, -2.5, -10, 1, 1, 2, 'claw').box(1.5, -2.5, -8, 1, 1, 2, 'claw').box(-2.5, -2.5, -8, 1, 1, 2, 'claw')
M.mirror(thigh, root)

COAT = [(24, 23, 28), (34, 32, 38), (46, 43, 49), (60, 56, 61), (78, 72, 75), (108, 99, 97), (148, 138, 130), (190, 180, 166), (220, 212, 196)]
BLUE = [(74, 92, 112), (98, 122, 142), (126, 152, 168), (158, 180, 190)]
PINK = [(142, 82, 84), (178, 108, 104), (206, 140, 130), (226, 172, 156)]
RUSSET = [(66, 28, 20), (98, 42, 26), (132, 60, 34), (164, 86, 48), (194, 116, 70)]
def plumage(t, along, n1, n2, x):
    """Darker along the back, a little uneven like ruffled feathers."""
    return -1.1 * np.clip((t - 0.35) * 2, 0, 1) + (n1 - 0.5) * 1.2
def special(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name in ('neck2', 'neck3') or bone.name == 'head':              # bare skin: blue above, pink at the throat
        v = 1.3 + (fine - 0.5) * 1.1 + (n1 - 0.5) * 1.6
        low = (t < 0.42 + (n1 - 0.5) * 0.3) if bone.name != 'head' else (y < -0.6 + n1)
        return np.ones_like(t, bool), np.where(low[..., None], ramp(PINK, v), ramp(BLUE, v))
    if bone.name in ('hips', 'torso', 'chest', 'neck') or 'thigh' in bone.name:      # white flecks in rows, like a guinea fowl
        a, b = (z, y) if side in ('west', 'east') else (x, z) if side in ('top', 'bottom') else (x, y); row = np.floor((b + 200) / 3); c = np.floor((a + 200 + (row % 2) * 2) / 4)
        dot = ((b + 200) % 3 < 1) & ((a + 200 + (row % 2) * 2) % 4 < 1) & (hash2(c, row, 31) < 0.72) & (t > 0.2)
        return dot, np.array((206, 198, 184.0))
def feathers(tones, long):
    """Barbs running out along the length, with darker gaps between single feathers and pale tips."""
    def paint(bone, box, side, x, y, z, fine, n1, n2, up):
        across = x if box.w > 3 else y; out = z - box.z if long == 'z' else -(y - box.y - box.h)
        rib = np.floor(across + 200) % 3; v = 2.1 + (rib == 1) * 0.8 - (rib == 2) * 0.9 + (fine - 0.5) * 0.9 + (n1 - 0.5); tip = z > box.z + box.d - 1.6 - (np.floor(across + 200) % 2)
        return np.where(tip[..., None], ramp(tones, v + 1.6), ramp(tones, v))
    return paint
def bare(bone, box, side, x, y, z, fine, n1, n2, up):
    ring = np.floor(y + 200) % 3 == 0; return ramp([(84, 66, 70), (112, 88, 90), (142, 112, 110), (170, 138, 132)], 1.5 + (fine - 0.5) * 0.9 - ring * 0.8 + (side == 'front') * 0.5)
def weave(run, across):
    """Deep blue cloth with russet lines and cream steps."""
    band = (across - 28) % 8; return np.where((band == 0) | (band == 6), 2, np.where((band >= 2) & (band <= 4) & ((run + band) % 5 < 2), 1, 0))
GROUND = [(28, 58, 82), (36, 76, 104), (48, 96, 126)]
CLOTH = saddlery.mats(GROUND, [(232, 220, 186), (204, 188, 150)], [(178, 78, 40), (142, 56, 30)], weave)
M.pack()
M.paint(skin(COAT, plumage, {**CLOTH, 'eye': eye(((176, 92, 20), (248, 176, 56))), 'socket': [(40, 44, 54), (58, 66, 78)], 'nostril': [(40, 34, 30), (52, 44, 38)], 'beak': [(92, 76, 54), (136, 114, 80), (174, 150, 110), (200, 180, 140)],
    'crown': RUSSET[1:], 'ruff': [(150, 142, 132), (190, 182, 168), (218, 210, 196), (236, 230, 218)], 'plume': feathers(RUSSET, 'z'), 'wing': feathers([(24, 23, 28), (40, 37, 43), (58, 54, 60), (84, 78, 82), (196, 186, 172)], 'z'),
    'bare': bare, 'claw': [(30, 26, 26), (52, 46, 44), (84, 76, 70)]}, belly=(6.9, 6.2, 4.6, 3.4, 2.6, 2.2), limb=(3, 3.2, 3.4, 3.4), special=special))
M.save_texture('gallimimus'); M.save_cloth('gallimimus', GROUND); M.save_java('GallimimusGeometry', 'tools/dinos/gallimimus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (8.6, (0, 38, 4)), (8, (0, 38, 0)), (17, (0, 66, -34)))
