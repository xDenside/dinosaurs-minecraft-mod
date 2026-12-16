#!/usr/bin/env python3
"""Oviraptor: model, texture and preview.   python3 tools/dinos/oviraptor.py [preview.png]
Built at twice its size; BipedModel shrinks the whole root by half. A feathered egg thief with a beak and a tall crest."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped

M = Model(128); M.hip = 22
# BipedModel.java (Kind.OVIRAPTOR) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 22.0, 9.0, 10.0, 7.0, 1.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-5, 5), along=0)
hips.box(-4, -5, -5, 8, 10, 11).box(-2.5, 4, -4, 5, 2, 9, 'down')
torso = M.bone('torso', hips, (0, 1, -4), (-4, 0, 0), (-6, 5), -4); torso.box(-4.5, -7, -9, 9, 11, 10).box(-3, 3, -8, 6, 2, 9, 'down')
chest = M.bone('chest', torso, (0, 0, -8), (-6, 0, 0), (-6, 5), -12); chest.box(-3.5, -6, -6, 7, 10, 7).box(-3, -7, -5, 6, 2, 5, 'down')
neck = M.bone('neck', chest, (0, 1, -4), (-44, 0, 0), (-3, 3), -16); neck.box(-2, -3, -7, 4, 6, 8).box(-2.5, -4, -3, 5, 7, 4, 'down')
neck2 = M.bone('neck2', neck, (0, 0, -6), (-14, 0, 0), (-3, 3), -22); neck2.box(-2, -2.5, -6, 4, 5, 7)
head = M.bone('head', neck2, (0, 1, -5), (72, 0, 0), (-3, 4), -28)
head.box(-2.5, -3, -6, 5, 6, 7).box(-2, -2, -9, 4, 4, 3, 'beak').box(-1.5, -3, -11, 3, 4, 3, 'beak')
# The tall rounded crest of hollow bone, from the top of the beak over the eyes.
head.box(-1, 1, -11, 2, 4, 8, 'casque').box(-1, 5, -10, 2, 2, 6, 'casque').box(-1, 7, -9, 2, 1, 3, 'casque')
head.pair(2.2, 0, -4.5, 1, 3, 3, 'socket').pair(2.5, 0.5, -4, 1, 2, 2, 'eye').pair(0.6, 0, -10, 1, 1, 1, 'nostril').box(-1.5, -4, -5, 3, 2, 4, 'wattle')
jaw = M.bone('jaw', head, (0, -2, -1), (4, 0, 0), (-2, 1), -28); jaw.box(-2, -2, -6, 4, 2, 7).box(-1.5, -2, -10, 3, 2, 4, 'beak')
def fan(k, t, w, h, ln):
    if k == 2: t.box(-4, -0.5, 1, 8, 1, 6, 'plume')
    if k == 3: t.box(-6, -0.3, 0, 12, 1, 8, 'plume').box(-4, -0.4, 7, 8, 1, 4, 'plume').box(-1, 1, -1, 2, 2, 9, 'plume')
biped.tail(M, hips, (0, 1, 5), 5, ((6, 7, 7, 6), (4, 5, 7, 2), (3, 4, 6, -2), (2, 3, 6, -4)), fan)
# Feathered arms, folded like small wings.
arm = M.bone('left_arm', chest, (3.5, -2, -3), (40, 0, -8), (-6, 1), 0); arm.box(-0.5, -6, -1.5, 2, 7, 3).box(0.5, -6, -0.5, 1, 6, 4, 'wing')
fore = M.bone('left_forearm', arm, (0.5, -5.5, 0), (-92, 0, 0), (-6, 1), 0); fore.box(-1, -6, -1, 2, 7, 2).box(0, -6, 0, 1, 7, 5, 'wing')
hand = M.bone('left_hand', fore, (0, -6, 0), (40, 0, 0), (-3, 1), 0); hand.box(-1, -2, -1, 2, 2, 2)
for k in range(3): hand.box(-1 + k * 0.6, -5, -1 + k * 0.6, 1, 3, 1, 'claw')
M.mirror(arm, chest)
biped.legs(M, root, 3, HIP, THIGH, SHIN, META, FOOT, -22, 0.5,
           [(-2.5, -7, -4, 5, 10, 8, 'down')], [(-1.5, -6, -2, 3, 8, 4), (-1, -10, -1, 2, 5, 2, 'bare')], [(-1, -7, -1, 2, 8, 2, 'bare')],
           [(-1.5, -1.5, -2, 3, 2, 3, 'bare'), (-0.5, -1.5, -6, 1, 1, 5, 'bare'), (0.8, -1.5, -5, 1, 1, 4, 'bare'), (-1.8, -1.5, -5, 1, 1, 4, 'bare'),
            (-0.5, -1.5, -7, 1, 1, 1, 'claw'), (0.8, -1.5, -6, 1, 1, 1, 'claw'), (-1.8, -1.5, -6, 1, 1, 1, 'claw')])

# Feathered like a cassowary: near-black brown plumage, a bare blue-grey head with a red throat, a horn-coloured crest. Rufous barred wings and tail.
COAT = [(20, 16, 14), (30, 24, 20), (42, 34, 28), (56, 46, 36), (72, 58, 44), (92, 74, 54), (118, 96, 70), (150, 126, 96), (184, 162, 130)]
RUFOUS = [(70, 30, 18), (104, 46, 24), (138, 66, 32), (168, 92, 46), (196, 128, 72), (226, 196, 150)]
BLUE = [(58, 74, 96), (80, 100, 124), (106, 128, 150), (140, 160, 176)]
def plumage(t, along, n1, n2, x): return -1.0 * np.clip((t - 0.3) * 2, 0, 1) + (n1 - 0.5) * 1.1
def special(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name in ('head', 'neck2', 'jaw') and box.mat == 'hide':      # bare skin
        return np.ones_like(t, bool), ramp(BLUE, 1.4 + (fine - 0.5) * 1.1 + (n1 - 0.5) * 1.4 + (y > 1) * 0.6)
def feathers(tones, bars):
    def paint(bone, box, side, x, y, z, fine, n1, n2, up):
        across = x if box.w > 2 else y; rib = np.floor(across + 200) % 3; tip = z > box.z + box.d - 1.6 - (np.floor(across + 200) % 2)
        bar = (np.floor(z + 200) % 4 == 0) if bars else False
        return ramp(tones, 2.2 + (rib == 1) * 0.7 - (rib == 2) * 0.8 + (fine - 0.5) * 0.8 + (n1 - 0.5) + tip * 1.6 - bar * 1.6)
    return paint
def down(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y + hash2(column, column * 0, 3) * 3) / 3), 29)
    return ramp(COAT, 2.0 + strand * 1.8 + up * 1.2 + (fine - 0.5) * 0.5)
def casque(bone, box, side, x, y, z, fine, n1, n2, up):
    return ramp([(96, 58, 34), (140, 88, 46), (182, 122, 62), (210, 160, 92), (230, 196, 140)], 1.0 + (y - 2) / 3.2 + (fine - 0.5) * 0.8 - (side == 'bottom'))
M.pack()
M.paint(skin(COAT, plumage, {'eye': eye(((150, 76, 20), (222, 150, 50))), 'socket': [(30, 36, 50), (44, 52, 68)], 'nostril': [(30, 26, 24), (40, 34, 30)],
    'beak': [(40, 34, 30), (62, 54, 46), (90, 80, 66), (118, 106, 86)], 'casque': casque, 'wattle': [(120, 28, 30), (160, 42, 38), (196, 62, 50)],
    'plume': feathers(RUFOUS, True), 'wing': feathers([(24, 18, 14), (38, 30, 24), (56, 44, 34), (96, 52, 28), (150, 84, 44)], True), 'down': down, 'bare': [(62, 64, 72), (86, 90, 98), (112, 116, 122)],
    'claw': [(26, 22, 20), (46, 40, 36), (76, 68, 60)]}, belly=(6.4, 6.0, 4.6, 3.4, 2.4, 2.0), limb=(2.4, 2.8, 3.2, 3.2), special=special))
M.save_texture('oviraptor'); M.save_java('OviraptorGeometry', 'tools/dinos/oviraptor.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (15, (0, 22, 2)), (14, (0, 22, 0)), (26, (0, 34, -18)))
