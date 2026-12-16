#!/usr/bin/env python3
"""Therizinosaurus: model, texture and preview.   python3 tools/dinos/therizinosaurus.py [preview.png]
Taller than a T. rex and eats leaves: a feathered giant with a pot belly, a long neck held up high, a small beaked head
and arms that end in three claws each as long as a sword. It hooks branches down with them; it can also swipe.
Carries one rider in a seat behind its shoulders."""
import sys
import numpy as np
from dinokit import Model, skin, preview, ramp, hash2
import biped, saddlery

M = Model(256); M.hip = 40
# TherizinosaurusModel (BipedModel.Kind THERIZINOSAURUS) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 40.0, 17.0, 16.0, 8.0, 3.0
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-10, 9), along=0)
hips.box(-8, -10, -8, 16, 19, 16).box(-4, 8, -7, 8, 2, 15)
# The body slopes up towards the shoulders, with the belly hanging low between the legs.
torso = M.bone('torso', hips, (0, 2, -7), (-24, 0, 0), (-16, 8), -7); torso.box(-10, -16, -16, 20, 23, 18).box(-5, 6, -15, 10, 3, 16)
chest = M.bone('chest', torso, (0, -1, -15), (-14, 0, 0), (-11, 7), -22); chest.box(-7.5, -11, -10, 15, 17, 11).box(-4, 5, -9, 8, 2, 9)
# The seat, strapped on behind the shoulders, round the barrel of the body.
saddle = M.bone('saddle', torso, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-8, 9, -13, 16, 2, 15, 'blanket').box(-10, 7, -12, 20, 2, 13, 'blanket').pair(10, -3, -11, 2, 11, 11, 'blanket')
saddle.box(-4, 11, -11, 8, 3, 10, 'leather').box(-5, 11, -1, 10, 6, 2, 'wood').box(-3, 11, -13, 6, 5, 2, 'wood').box(-6, 11, 1, 12, 4, 4, 'roll').pair(1.5, 16, -14, 1, 3, 2, 'bone')
saddle.pair(10.5, -14, -7, 1, 11, 3, 'strap').box(-10, -17, -7, 20, 2, 3, 'strap').pair(12, -4, -7, 1, 4, 4, 'bone')
# A long neck carried upright, a ruff of long feathers at its root, and a small head with a toothless beak at the front.
neck = M.bone('neck', chest, (0, 2, -8), (-54, 0, 0), (-5, 5), -30); neck.box(-4.5, -5, -15, 9, 10, 17).box(-5.5, -5.5, -4, 11, 11, 5, 'ruff')
neck2 = M.bone('neck2', neck, (0, 0, -14), (-8, 0, 0), (-4, 4), -44); neck2.box(-3.5, -4, -14, 7, 8, 16)
head = M.bone('head', neck2, (0, 1, -12), (62, 0, 0), (-3, 4), -57)
head.box(-3.5, -3, -7, 7, 7, 8).box(-2.5, -3, -11, 5, 5, 4).box(-2, -3, -14, 4, 4, 3, 'beak')
head.pair(3, 0.5, -6, 1, 2, 2, 'eye').pair(1.5, -1, -11.5, 1, 1, 1, 'nostril').box(-1, 4, -6, 2, 2, 6, 'crest')
jaw = M.bone('jaw', head, (0, -2.5, -1), (3, 0, 0), (-2, 1), -57); jaw.box(-3, -2, -9, 6, 2, 10).box(-1.5, -2, -13, 3, 2, 4, 'beak')
def fan(k, t, w, h, ln):
    if k == 2: t.box(-6, -0.5, 2, 12, 1, 8, 'plume')
    if k == 3: t.box(-7, -0.4, 0, 14, 1, 9, 'plume').box(-4, -0.3, 8, 8, 1, 5, 'plume')
biped.tail(M, hips, (0, 3, 7), 7, ((13, 14, 11, 8), (10, 10, 11, 3), (7, 7, 10, -2), (4, 5, 9, -4)), fan)
# Long arms with a fringe of feathers, and the three great claws on each hand.
arm = M.bone('left_arm', chest, (7, -3, -6), (52, 0, -10), (-15, 2), 0); arm.box(-1.5, -16, -2.5, 4, 18, 5).box(1, -14, 0, 1, 12, 6, 'wing')
fore = M.bone('left_forearm', arm, (0.5, -15, 0), (-48, 0, 0), (-14, 1), 0); fore.box(-1.5, -14, -2, 3, 15, 4).box(0.5, -14, 0, 1, 14, 7, 'wing')
hand = M.bone('left_hand', fore, (0, -14, 0), (64, 0, 0), (-4, 1), 0); hand.box(-2, -3, -2, 4, 4, 4)
for k, x in enumerate((-2.2, -0.5, 1.2)):
    long = (15, 17, 14)[k]
    hand.box(x, -2 - long, -2, 1, long, 3, 'claw').box(x, -5 - long, -0.5, 1, 3, 2, 'claw')
M.mirror(arm, chest)
biped.legs(M, root, 6, HIP, THIGH, SHIN, META, FOOT, -14, 1.5,
           [(-4.5, -12, -7, 9, 19, 14), (-3.5, -17, -5, 7, 7, 9)], [(-3, -11, -3.5, 6, 13, 7), (-2.5, -16, -2.5, 5, 7, 5)], [(-2.5, -8, -2.5, 5, 10, 5)],
           [(-3.5, -3, -4, 7, 3, 6), (-1.5, -3, -10, 3, 3, 7), (1.5, -3, -8, 3, 3, 6), (-4.5, -3, -8, 3, 3, 6), (-5, -3, -3, 2, 2, 4),
            (-1, -3, -12, 2, 2, 2, 'claw'), (2, -3, -10, 2, 2, 2, 'claw'), (-4, -3, -10, 2, 2, 2, 'claw')])

# Shaggy rust-brown feathers, darker along the back, a pale cream neck and ruff, a grey face and beak, horn-coloured claws.
COAT = [(30, 18, 12), (46, 28, 18), (66, 40, 24), (90, 56, 32), (116, 74, 42), (142, 96, 56), (168, 122, 76), (194, 154, 108), (216, 188, 146)]
CREAM = [(120, 104, 80), (150, 134, 106), (180, 166, 136), (206, 194, 166), (228, 220, 196)]
def pale_neck(bone, box, side, x, y, z, t, along, fine, n1, n2):
    """The neck and head fade from the rust of the body to cream; a few dark flecks on the throat."""
    if bone.name not in ('neck', 'neck2', 'head', 'jaw') or box.mat != 'hide': return None
    fade = 1.0 if bone.name != 'neck' else np.clip((-z - 2) / 9, 0, 1)
    col = ramp(CREAM, 2.0 + t * 1.2 + (fine - 0.5) * 0.9 + (n1 - 0.5) * 0.8 - (hash2(np.floor(z + 99), np.floor(y + 99), 13) < 0.08) * 1.8)
    return (hash2(np.floor(z * 2 + 99), np.floor(y * 2 + 99), 7) < fade), col
def streaks(t, along, n1, n2, x): return -0.9 * np.clip((t - 0.55) * 3, 0, 1) + (n1 - 0.5) * 0.9
def feathers(tones):
    def paint(bone, box, side, x, y, z, fine, n1, n2, up):
        across = z if side in ('west', 'east') else x; rib = np.floor(across + 200) % 3
        tip = y < box.y + 1.4 + (np.floor(across + 200) % 2)
        return ramp(tones, 3.0 + (rib == 1) * 0.7 - (rib == 2) * 0.8 + (fine - 0.5) * 0.8 + (n1 - 0.5) - tip * 1.4)
    return paint
def ruff(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y + hash2(column, column * 0, 3) * 4) / 4), 23)
    return ramp(CREAM, 1.6 + strand * 1.6 + up * 1.0 + (fine - 0.5) * 0.6)
def claw(bone, box, side, x, y, z, fine, n1, n2, up):
    """Dark at the root, horn-pale towards the points, with a sharp darker edge."""
    return ramp([(30, 26, 24), (54, 48, 42), (88, 80, 68), (128, 118, 100), (172, 162, 140)], 0.6 + (1 - up) * 2.8 + (fine - 0.5) * 0.6 - (side == 'front') * 0.8)
def stripes(run, across):
    """Cream cloth with rust-red bands and a dark green border."""
    a = across % 8; return np.where(a == 0, 2, np.where((run % 7 < 2) & (a > 1), 1, 0))
GROUND = [(196, 178, 136), (214, 198, 158), (230, 218, 182)]
CLOTH = saddlery.mats(GROUND, [(140, 54, 34), (166, 72, 44)], [(42, 70, 50), (30, 54, 38)], stripes)
M.pack()
M.paint(skin(COAT, streaks, {**CLOTH, 'eye': [(16, 12, 10), (40, 30, 20), (120, 80, 30)], 'nostril': [(40, 36, 32), (56, 50, 44)],
    'beak': [(96, 90, 80), (122, 116, 104), (148, 142, 128), (172, 166, 150)], 'crest': feathers(CREAM), 'ruff': ruff, 'claw': claw,
    'plume': feathers(COAT), 'wing': feathers(COAT)},
    belly=(7.2, 6.8, 5.6, 4.6, 3.4, 2.8), limb=(2.8, 3.6, 4.4, 4.2), special=pale_neck, fur=3))
M.save_texture('therizinosaurus'); M.save_cloth('therizinosaurus', GROUND); M.save_java('TherizinosaurusGeometry', 'tools/dinos/therizinosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (6.2, (0, 48, 0)), (5.8, (0, 48, -4)), (10, (0, 80, -40)))
