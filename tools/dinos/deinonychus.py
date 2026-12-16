#!/usr/bin/env python3
"""Deinonychus: model, texture and preview.   python3 tools/dinos/deinonychus.py [preview.png]
The pack hunter of the red canyons, a head taller than a Velociraptor: a long low head, feathered arms with big hooked
claws, a stiff tail held straight out, and the great sickle claw raised on each foot. One rider, low behind the shoulders."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2
import biped, saddlery

M = Model(256); M.hip = 32
# DeinonychusModel (BipedModel.Kind) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 32.0, 13.0, 14.0, 9.0, 2.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-7, 7), along=0)
hips.box(-5.5, -6.5, -6.5, 11, 13, 14).box(-3, 6, -5, 6, 2, 12, 'quill')
torso = M.bone('torso', hips, (0, 1, -5), (-3, 0, 0), (-8, 6), -5); torso.box(-6, -8, -13, 12, 14, 15).box(-3, 5, -12, 6, 2, 13, 'quill')
chest = M.bone('chest', torso, (0, 0, -12), (-6, 0, 0), (-7, 6), -17); chest.box(-5, -7, -8, 10, 12, 10).box(-3.5, -8, -6, 7, 2, 6, 'down')
# One seat, low behind the shoulders, with a blanket that hangs down both flanks.
saddle = M.bone('saddle', torso, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-5, 6, -12, 10, 2, 13, 'blanket').box(-6.5, 4, -11, 13, 2, 11, 'blanket').pair(6.5, -4, -10, 1, 10, 9, 'blanket')
saddle.box(-3.5, 8, -10, 7, 3, 7, 'leather').box(-4, 8, -12, 8, 5, 2, 'wood').box(-4, 8, -3, 8, 5, 2, 'wood').pair(1, 13, -13, 1, 3, 2, 'bone')
saddle.pair(6.5, -8, -6, 1, 5, 3, 'strap').box(-6.5, -9, -6, 13, 1, 3, 'strap')
neck = M.bone('neck', chest, (0, 1, -6), (-40, 0, 0), (-5, 5), -23); neck.box(-3, -5, -10, 6, 10, 12).box(-3.5, -5.5, -4, 7, 11, 4, 'down')
neck2 = M.bone('neck2', neck, (0, 0, -9), (-8, 0, 0), (-4, 4), -32); neck2.box(-2.5, -4, -8, 5, 8, 10)
head = M.bone('head', neck2, (0, 1, -6), (56, 0, 0), (-4, 4), -40)
# A long, low head with a ridge over each eye and a row of hooked teeth.
head.box(-3.5, -3, -7, 7, 7, 9).box(-2.5, -3, -13, 5, 5, 7).box(-2, -3, -18, 4, 4, 6)
head.pair(2, 3, -7, 2, 1, 5, 'brow').pair(3, 0, -6, 1, 3, 3, 'socket').pair(3.3, 1, -5.5, 1, 2, 2, 'eye').pair(1.4, -0.5, -17.5, 1, 1, 2, 'nostril')
for k in range(5): head.pair(1.2 + (k > 1) * 0.5, -4, -17.5 + k * 2.4, 1, 2, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -2.6, -1), (6, 0, 0), (-3, 1), -40); jaw.box(-2.5, -2, -11, 5, 2, 12).box(-1.5, -2, -16, 3, 2, 6)
for k in range(4): jaw.pair(0.7 + (k > 1) * 0.6, 0, -15 + k * 2.5, 1, 1, 1, 'tooth')
def fan(k, t, w, h, ln):
    """Short feathers along the end of the stiff tail."""
    if k == 3: t.box(-3, -0.5, 2, 6, 1, 10, 'plume')
    if k == 4: t.box(-4, -0.4, 0, 8, 1, 10, 'plume')
biped.tail(M, hips, (0, 2, 6), 6, ((8, 9, 11, 3), (6, 7, 12, 2), (4, 5, 12, 0), (3, 4, 12, -1), (2, 3, 12, -2)), fan)
# Long arms folded like wings, a fringe of feathers behind them, three big hooked claws.
arm = M.bone('left_arm', chest, (4.5, -4, -5), (38, 0, -6), (-8, 2), 0); arm.box(-1, -9, -2, 3, 11, 4).box(1, -9, 0, 1, 9, 5, 'wing')
fore = M.bone('left_forearm', arm, (0.5, -8, 0), (-88, 0, 0), (-8, 1), 0); fore.box(-1, -8, -1.5, 2, 9, 3).box(0, -8, 0, 1, 8, 6, 'wing')
hand = M.bone('left_hand', fore, (0, -8, 0), (42, 0, 0), (-5, 1), 0); hand.box(-1.5, -2, -1.5, 3, 3, 3)
for k in range(3): hand.box(-1.5 + k, -6, -1.5 + k, 1, 5, 1, 'claw')
M.mirror(arm, chest)
# Long legs; the second toe carries the sickle claw, held up off the ground.
biped.legs(M, root, 4.5, HIP, THIGH, SHIN, META, FOOT, -24, 1.0,
           [(-3, -9, -5, 6, 14, 10, 'down'), (-2, -14, -3, 4, 7, 6)], [(-2, -7, -2.5, 4, 9, 5), (-1.5, -14, -1.5, 3, 8, 3)], [(-1.5, -9, -1.5, 3, 11, 3)],
           [(-2, -2.5, -3, 4, 2, 4), (0.2, -2.5, -8, 2, 2, 6), (-1.8, -2.5, -7, 2, 2, 5), (0.7, -2.5, -10, 1, 1, 2, 'claw'), (-1.3, -2.5, -9, 1, 1, 2, 'claw'),
            (-3.2, -1.5, -5, 1, 2, 4), (-3.2, 0, -7, 1, 3, 2, 'sickle'), (-3.2, -1.5, -8, 1, 3, 1, 'sickle')])

# Dusky brown-grey with a rusty wash over the shoulders, a dark mask through the eye, a pale throat and belly.
COAT = [(24, 20, 18), (36, 30, 26), (50, 42, 36), (66, 56, 46), (86, 74, 60), (110, 96, 78), (138, 122, 100), (168, 152, 126), (198, 186, 160)]
RUST = [(96, 44, 26), (124, 60, 34), (150, 80, 44), (176, 106, 60)]
def plumage(t, along, n1, n2, x):
    """Faint bars across the back and down the tail."""
    bars = (np.sin((along / 6.5 + (n1 - 0.5) * 0.6) * 2 * np.pi) > 0.55) & (t > 0.55)
    return -1.0 * bars - 0.6 * np.clip((t - 0.6) * 2.5, 0, 1) + (n2 - 0.5) * 0.6
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'head': return (np.abs(y - 1) < 1.2) & (z > -12) & (side in ('west', 'east')), np.array((30, 24, 20.0))
    if bone.name in ('neck', 'neck2', 'chest'): return (t > 0.7 - n1 * 0.15) & (n2 > 0.35), ramp(RUST, 0.8 + fine + n1)
def feathers(tones):
    def paint(bone, box, side, x, y, z, fine, n1, n2, up):
        across = y if side in ('west', 'east') else x; rib = np.floor(across + 200) % 3; tip = z > box.z + box.d - 2
        return ramp(tones, 2.6 + (rib == 1) * 0.6 - (rib == 2) * 0.7 + (fine - 0.5) * 0.8 + (n1 - 0.5) - tip * 1.2)
    return paint
def down(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y + hash2(column, column * 0, 3) * 3) / 3), 37)
    return ramp(COAT, 3.2 + strand * 1.8 + up * 1.4 + (fine - 0.5) * 0.5)
def sickle(bone, box, side, x, y, z, fine, n1, n2, up):
    return ramp([(16, 14, 12), (34, 30, 26), (62, 56, 48), (104, 96, 84)], 0.6 + up * 2.4 + (fine - 0.5) * 0.6)
def chevrons(run, across):
    """Sand cloth with dark chevrons and a rust border."""
    a = across % 8; return np.where(a == 0, 2, np.where((np.abs((run % 6) - 3) == a % 4) & (a > 1), 1, 0))
GROUND = [(188, 164, 118), (206, 184, 138), (222, 204, 160)]
CLOTH = saddlery.mats(GROUND, [(58, 42, 32), (44, 32, 24)], [(150, 66, 36), (122, 52, 30)], chevrons)
M.pack()
M.paint(skin(COAT, plumage, {**CLOTH, 'eye': eye(((196, 140, 30), (240, 200, 80))), 'socket': [(20, 16, 14), (30, 24, 20)], 'nostril': [(18, 14, 12), (26, 20, 16)],
    'brow': RUST[:3], 'tooth': [(206, 194, 166), (232, 222, 198)], 'claw': [(22, 18, 16), (42, 36, 32), (74, 66, 58)], 'sickle': sickle,
    'quill': feathers(RUST), 'plume': feathers(COAT[1:8]), 'wing': feathers(COAT[1:8]), 'down': down},
    belly=(7.2, 6.8, 5.4, 4.2, 3.0, 2.4), limb=(2.8, 3.6, 4.2, 4.0), special=face))
M.save_texture('deinonychus'); M.save_cloth('deinonychus', GROUND); M.save_java('DeinonychusGeometry', 'tools/dinos/deinonychus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (9, (0, 30, 6)), (8.6, (0, 30, 0)), (16, (0, 46, -30)))
