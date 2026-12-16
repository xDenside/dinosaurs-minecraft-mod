#!/usr/bin/env python3
"""Iguanodon: model, texture and preview.   python3 tools/dinos/iguanodon.py [preview.png]
The big plant eater of the groves and valleys: a long horse-like head with a toothless beak, a deep body, a heavy tail
held straight out, and strong arms it can walk on. Each thumb is a spike, and that is what it stabs with.
Carries two riders on a long saddle."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped, saddlery

M = Model(256); M.hip = 36
# IguanodonModel (BipedModel.Kind) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 36.0, 15.0, 14.0, 9.0, 3.0
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-9, 8), along=0)
hips.box(-8, -10, -8, 16, 18, 17).box(-4, 7, -7, 8, 2, 15)
torso = M.bone('torso', hips, (0, 1, -7), (-4, 0, 0), (-13, 8), -7); torso.box(-9.5, -15, -17, 19, 23, 19).box(-4.5, 7, -16, 9, 2, 17)
chest = M.bone('chest', torso, (0, -1, -16), (-8, 0, 0), (-11, 7), -23); chest.box(-8, -11, -10, 16, 18, 11).box(-3.5, 6, -9, 7, 2, 9)
# A long saddle strapped round the barrel of the body: two seats, one behind the other.
saddle = M.bone('saddle', torso, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-8, 8, -16, 16, 2, 19, 'blanket').box(-10.5, 6, -15, 21, 2, 17, 'blanket').pair(10.5, -5, -14, 2, 12, 15, 'blanket')
saddle.box(-4, 10, -14, 8, 3, 6, 'leather').box(-4, 10, -5, 8, 3, 6, 'leather')
saddle.box(-5, 10, -16, 10, 5, 2, 'wood').box(-5, 10, -8, 10, 5, 2, 'wood').box(-5, 10, 1, 10, 6, 2, 'wood').pair(1.5, 15, -17, 1, 3, 2, 'bone')
saddle.pair(10, -15, -9, 1, 10, 3, 'strap').box(-10, -16.5, -9, 20, 2, 3, 'strap').pair(12.5, -3, -9, 1, 4, 4, 'bone')
# A thick neck, carried forward and a little up, a long deep head with a beak and a lip of cheek behind it.
neck = M.bone('neck', chest, (0, 2, -8), (-16, 0, 0), (-5, 5), -31); neck.box(-4.5, -5.5, -12, 9, 11, 14)
neck2 = M.bone('neck2', neck, (0, 0, -11), (-6, 0, 0), (-4, 4), -42); neck2.box(-3.5, -4.5, -9, 7, 9, 11)
head = M.bone('head', neck2, (0, 1, -8), (24, 0, 0), (-4, 4), -50)
head.box(-3.5, -3.5, -8, 7, 8, 9).box(-3, -3.5, -14, 6, 7, 6).box(-2.5, -3, -18, 5, 5, 4, 'beak').box(-3.5, 4, -7, 7, 1, 5)
head.pair(3, 1, -7, 1, 2, 3, 'eye').pair(2, -0.5, -16, 1, 2, 2, 'nostril').pair(3, -3, -12, 1, 3, 5, 'cheek')
jaw = M.bone('jaw', head, (0, -3, -1), (3, 0, 0), (-2, 1), -50); jaw.box(-3, -2.5, -11, 6, 3, 12).box(-2, -2.5, -15, 4, 2, 4, 'beak')
biped.tail(M, hips, (0, 3, 8), 8, ((12, 13, 12, 6), (10, 10, 12, 2), (8, 8, 12, 0), (6, 6, 12, -2), (4, 4, 11, -3), (3, 3, 9, -3)))
# Strong arms, long enough to walk on; three middle fingers bound into a hoof and the thumb a spike.
arm = M.bone('left_arm', chest, (7.5, -4, -5), (22, 0, -8), (-14, 2), 0); arm.box(-2, -14, -3, 5, 16, 6)
fore = M.bone('left_forearm', arm, (0.5, -13, 0), (-30, 0, 0), (-13, 1), 0); fore.box(-2, -13, -2.5, 4, 14, 5)
hand = M.bone('left_hand', fore, (0, -13, 0), (14, 0, 0), (-5, 1), 0); hand.box(-2.5, -4, -2.5, 5, 5, 5).box(-2.5, -6, -2.5, 4, 2, 4, 'nail')
hand.box(-4, -2.5, -4, 2, 3, 3, 'spike').box(-3.6, -1.8, -6.5, 1, 2, 3, 'spike').box(-3.6, -1.3, -8, 1, 1, 2, 'tip')
M.mirror(arm, chest)
biped.legs(M, root, 6, HIP, THIGH, SHIN, META, FOOT, -18, 1.5,
           [(-4.5, -11, -6.5, 9, 17, 13), (-3.5, -15, -4.5, 7, 6, 9)], [(-3.5, -10, -4, 7, 12, 8), (-3, -14, -3, 6, 6, 6)], [(-3, -8, -3, 6, 10, 6)],
           [(-4, -3, -4, 8, 3, 7), (-1.5, -3, -9, 3, 3, 6), (1.5, -3, -7, 3, 3, 4), (-4.5, -3, -7, 3, 3, 4),
            (-1, -3, -11, 2, 2, 2, 'nail'), (2, -3, -9, 2, 2, 2, 'nail'), (-4, -3, -9, 2, 2, 2, 'nail')])

# Olive-green above with dark bands across the back, a sandy belly, a pale stripe along the flank.
HIDE = [(30, 34, 22), (44, 50, 30), (60, 68, 40), (80, 88, 52), (102, 108, 66), (128, 130, 84), (156, 152, 106), (184, 176, 132), (208, 200, 160)]
def bands(t, along, n1, n2, x):
    wave = np.sin((along / 13 + (n1 - 0.5) * 0.7) * 2 * np.pi); reach = np.interp(t, (0.4, 0.7, 1), (1.4, 0.45, -0.1))
    return -1.5 * np.clip((wave - reach) * 2.2, 0, 1)
def stripe(bone, box, side, x, y, z, t, along, fine, n1, n2):
    """A broken pale line low along each flank, from the shoulder to the base of the tail."""
    if bone.name not in ('torso', 'hips', 'chest', 'tail1') or box.mat != 'hide' or side not in ('west', 'east'): return None
    band = (t > 0.34 + (n1 - 0.5) * 0.08) & (t < 0.42 + (n1 - 0.5) * 0.08) & (hash2(np.floor(z + 99), 1, 9) < 0.8)
    return band, np.array((170, 164, 118.0))
def spike(bone, box, side, x, y, z, fine, n1, n2, up):
    return ramp([(70, 62, 50), (112, 102, 82), (160, 150, 124), (206, 198, 172)], 1.3 + (fine - 0.5) * 0.8 - (side == 'bottom') * 0.8 + (box.d < 3) * 0.8)
def stripes(run, across):
    """Rust cloth with a cream zigzag and a dark border."""
    a = across % 9; return np.where(a == 0, 2, np.where((np.abs((run % 8) - 4) == a % 5) & (a > 1), 1, 0))
GROUND = [(150, 70, 42), (172, 86, 52), (194, 106, 66)]
CLOTH = saddlery.mats(GROUND, [(226, 210, 168), (204, 186, 140)], [(52, 40, 32), (36, 28, 22)], stripes)
M.pack()
M.paint(skin(HIDE, bands, {**CLOTH, 'eye': eye(((136, 90, 34), (196, 150, 64))), 'nostril': [(26, 26, 18), (36, 36, 26)],
    'beak': [(58, 54, 46), (84, 78, 64), (112, 104, 86), (138, 130, 108)], 'cheek': [(96, 98, 62), (118, 118, 76), (138, 136, 92)],
    'nail': [(48, 44, 38), (72, 66, 56), (98, 92, 78)], 'spike': spike, 'tip': [(186, 178, 150), (222, 214, 188)]},
    belly=(7.4, 7.0, 5.6, 4.4, 3.2, 2.6), special=stripe))
M.save_texture('iguanodon'); M.save_cloth('iguanodon', GROUND); M.save_java('IguanodonGeometry', 'tools/dinos/iguanodon.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (7.4, (0, 36, 2)), (7, (0, 36, -4)), (12, (0, 54, -38)))
