#!/usr/bin/env python3
"""Microraptor: model, texture and preview.   python3 tools/dinos/microraptor.py [preview.png]
Built at twice its size; BipedModel shrinks the whole root by half. A crow-sized feathered glider with four wings: long
flight feathers on its arms and on its legs, and a fan at the tip of a long tail. Black feathers with a blue-green sheen.
In the air it spreads all four and glides from one tree to the next."""
import sys
import numpy as np
from dinokit import Model, skin, preview, ramp, hash2
import biped

M = Model(128); M.hip = 14
# MicroraptorModel (BipedModel.Kind) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 14.0, 6.0, 6.5, 4.5, 1.0
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-3.5, 3.5), along=0)
hips.box(-2.5, -3.5, -3.5, 5, 7, 8)
torso = M.bone('torso', hips, (0, 0.5, -3), (-4, 0, 0), (-4, 4), -3); torso.box(-3, -4, -7, 6, 8, 8)
chest = M.bone('chest', torso, (0, 0, -6), (-8, 0, 0), (-4, 3), -9); chest.box(-2.5, -4, -4, 5, 7, 5).box(-2, -5, -3, 4, 2, 3, 'down')
neck = M.bone('neck', chest, (0, 1, -3), (-46, 0, 0), (-2, 2), -12); neck.box(-1.5, -2, -6, 3, 4, 7)
neck2 = M.bone('neck2', neck, (0, 0, -5), (-12, 0, 0), (-2, 2), -17); neck2.box(-1, -1.5, -4, 2, 3, 5)
head = M.bone('head', neck2, (0, 0.5, -3.5), (62, 0, 0), (-2, 2), -21)
# A small head with a short snout; a crest of short feathers at the back of the skull.
head.box(-2, -2, -4, 4, 4, 5).box(-1, -2, -8, 2, 2, 4).box(-1.5, 2, -2, 3, 1, 3, 'crest')
head.pair(1.4, 0.5, -3, 1, 1, 1, 'eye').pair(0.5, -1, -7.5, 1, 1, 1, 'nostril')
jaw = M.bone('jaw', head, (0, -1.5, -1), (4, 0, 0), (-1, 1), -21); jaw.box(-1.5, -1.5, -4, 3, 1, 5).box(-1, -1.5, -7, 2, 1, 3)
def fan(k, t, w, h, ln):
    """A diamond of long feathers at the tip of the tail, spread flat."""
    if k == 2: t.box(-2, -0.4, 1, 4, 1, 6, 'plume')
    if k == 3: t.box(-4, -0.3, 0, 8, 1, 6, 'plume').box(-2, -0.2, 6, 4, 1, 4, 'plume')
biped.tail(M, hips, (0, 1, 4), 4, ((4, 4, 6, 3), (3, 3, 7, 1), (2, 2, 7, -1), (2, 2, 7, -2)), fan)
# The arms are wings: flight feathers trail back from the forearm and the hand. Folded along the body at rest.
arm = M.bone('left_arm', chest, (2.5, -1.5, -2), (70, 0, -8), (-5, 1), 0); arm.box(-0.5, -5, -1, 2, 6, 2).box(0.5, -5, 0, 1, 5, 3, 'wing')
fore = M.bone('left_forearm', arm, (0.5, -4.5, 0), (-160, 0, 0), (-5, 1), 0); fore.box(-1, -5, -1, 2, 6, 2).box(0, -5, 0.5, 1, 6, 4, 'wing')
hand = M.bone('left_hand', fore, (0, -5, 0), (150, 0, 0), (-3, 1), 0); hand.box(-0.5, -3, -0.5, 1, 3, 1).box(0, -7, 0, 1, 7, 4, 'wing')
hand.box(-0.5, -4, -0.5, 1, 1, 1, 'claw')
M.mirror(arm, chest)
# Thin legs with long feathers down the shin and the foot: the hind wings.
biped.legs(M, root, 2, HIP, THIGH, SHIN, META, FOOT, -22, 0.5,
           [(-1.5, -5, -2.5, 3, 7, 5, 'down')], [(-1, -6, -1, 2, 7, 2), (1, -6, 0.5, 1, 6, 3, 'wing')], [(-0.5, -5, -0.5, 1, 6, 1, 'bare'), (0.5, -4, 0.5, 1, 4, 3, 'wing')],
           [(-1, -1, -1.5, 2, 1, 2, 'bare'), (-0.5, -1, -4, 1, 1, 3, 'bare'), (-0.5, -1, -5, 1, 1, 1, 'claw'), (-1.5, -0.5, -2, 1, 1, 1, 'claw')])

# Glossy black: blue-black on the body, the wing feathers with a green and violet sheen along their upper edges.
COAT = [(10, 10, 14), (16, 16, 22), (22, 22, 30), (30, 30, 40), (40, 40, 54), (52, 54, 70), (66, 70, 90), (84, 90, 112), (104, 112, 136)]
SHEEN = [(10, 12, 16), (18, 22, 30), (26, 36, 46), (30, 58, 70), (36, 86, 92), (62, 110, 118), (104, 86, 146)]
def plumage(t, along, n1, n2, x): return -0.6 * np.clip((t - 0.4) * 2, 0, 1) + (n1 - 0.5) * 0.9
def sheen(bone, box, side, x, y, z, t, along, fine, n1, n2):
    """Here and there along the back a feather catches the light, blue-green."""
    if 'left' in bone.name or 'right' in bone.name or box.mat != 'hide' or side not in ('top', 'west', 'east'): return None
    glint = (hash2(np.floor(x * 2 + 99), np.floor(z * 2 + 99), 61) < 0.12) & (t > 0.55)
    return glint, np.array((44, 92, 100.0))
def feathers(bone, box, side, x, y, z, fine, n1, n2, up):
    """Long vanes with dark shafts; the outer edge shines green, now and then violet."""
    across = y if side in ('west', 'east') else x; rib = np.floor(across + 200) % 2
    edge = (z > box.z + box.d - 2) & (side in ('west', 'east', 'top'))
    violet = hash2(np.floor(across + 200), 3, 17) < 0.18
    tone = 1.6 + rib * 0.8 + (fine - 0.5) * 0.8 + (n1 - 0.5) * 0.8 + edge * 1.6 + up * 0.6
    return np.where((edge & violet)[..., None], SHEEN[6], ramp(SHEEN, np.minimum(tone, 5.4)))
def down(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y + hash2(column, column * 0, 3) * 2) / 2), 29)
    return ramp(COAT, 1.6 + strand * 1.6 + up * 1.2 + (fine - 0.5) * 0.5)
IRIS = [(10, 8, 6), (150, 108, 30), (210, 164, 52)]
M.pack()
M.paint(skin(COAT, plumage, {'eye': IRIS, 'nostril': [(8, 8, 10), (14, 14, 18)], 'crest': feathers, 'plume': feathers, 'wing': feathers, 'down': down,
    'bare': [(30, 28, 28), (44, 42, 40), (62, 58, 54)], 'claw': [(10, 10, 10), (26, 24, 22), (48, 44, 40)]},
    belly=(4.6, 4.2, 3.6, 3.0, 2.4, 2.0), limb=(2.0, 2.6, 3.0, 2.8), special=sheen))
M.save_texture('microraptor'); M.save_java('MicroraptorGeometry', 'tools/dinos/microraptor.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (22, (0, 14, 2)), (20, (0, 14, 0)), (36, (0, 22, -12)))
