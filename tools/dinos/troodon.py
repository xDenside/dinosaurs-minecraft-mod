#!/usr/bin/env python3
"""Troodon: model, texture, glowing eyes and preview.   python3 tools/dinos/troodon.py [preview.png]
Built at twice its size; BipedModel shrinks the whole root by half. A small feathered night hunter with very big eyes,
a sickle claw held up off the ground on each foot, and a long stiff tail with a fan of feathers at the end.
troodon_eyes.png is the eyeshine: the game draws it at full brightness on dark nights, like a spider's eyes."""
import sys
import numpy as np
from PIL import Image
from dinokit import Model, skin, preview, ramp, hash2, ROOT
import biped

M = Model(128); M.hip = 20
# TroodonModel (BipedModel.Kind TROODON) uses the same numbers.
HIP, THIGH, SHIN, META, FOOT = 20.0, 8.0, 9.0, 7.0, 1.5
root = M.bone('root', None, (0, 0, 0))
hips = M.bone('hips', root, (0, HIP, 0), span=(-4.5, 4.5), along=0)
hips.box(-3.5, -4.5, -4.5, 7, 9, 10).box(-2, 4, -4, 4, 2, 9, 'down')
torso = M.bone('torso', hips, (0, 1, -4), (-4, 0, 0), (-5, 5), -4); torso.box(-4, -6, -8, 8, 10, 9).box(-2.5, 3, -7, 5, 2, 8, 'down')
chest = M.bone('chest', torso, (0, 0, -7), (-6, 0, 0), (-5, 4), -11); chest.box(-3, -5, -5, 6, 8, 6).box(-2.5, -6, -4, 5, 2, 4, 'down')
neck = M.bone('neck', chest, (0, 1, -3), (-48, 0, 0), (-3, 3), -14); neck.box(-1.5, -2.5, -7, 3, 5, 8).box(-2, -3.5, -3, 4, 6, 4, 'down')
neck2 = M.bone('neck2', neck, (0, 0, -6), (-14, 0, 0), (-2, 2), -20); neck2.box(-1.5, -2, -6, 3, 4, 7)
head = M.bone('head', neck2, (0, 1, -5), (68, 0, 0), (-3, 3), -26)
# A rounded skull behind a long narrow snout; the eyes sit high and face a little forward, as big as the snout is wide.
head.box(-3, -2.5, -5, 6, 5, 6).box(-1.5, -2.5, -10, 3, 3, 5).box(-1, -2.5, -13, 2, 2, 3)
head.pair(1.6, -0.5, -5, 2, 4, 4, 'socket').pair(2.6, 0, -4.5, 1, 3, 3, 'eye').pair(0.6, -1, -12.5, 1, 1, 1, 'nostril')
for k in range(4): head.pair(0.8, -3, -12 + k * 1.7, 1, 1, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -2, -1), (4, 0, 0), (-2, 1), -26); jaw.box(-2, -2, -5, 4, 2, 6).box(-1, -2, -12, 2, 2, 7)
def fan(k, t, w, h, ln):
    """Feathers along the last half of the tail, longest at the tip, spread flat."""
    if k == 2: t.box(-3, -0.5, 1, 6, 1, 6, 'plume')
    if k == 3: t.box(-4.5, -0.4, 0, 9, 1, 7, 'plume').box(-3, -0.3, 6, 6, 1, 4, 'plume')
biped.tail(M, hips, (0, 1, 5), 5, ((5, 6, 7, 4), (4, 4, 8, 1), (3, 3, 8, -1), (2, 2, 8, -2)), fan)
# Feathered arms folded against the body like small wings, three slim fingers.
arm = M.bone('left_arm', chest, (3, -2, -3), (42, 0, -8), (-6, 1), 0); arm.box(-0.5, -6, -1.5, 2, 7, 3).box(0.5, -6, -0.5, 1, 6, 4, 'wing')
fore = M.bone('left_forearm', arm, (0.5, -5.5, 0), (-94, 0, 0), (-6, 1), 0); fore.box(-1, -6, -1, 2, 7, 2).box(0, -6, 0, 1, 7, 5, 'wing')
hand = M.bone('left_hand', fore, (0, -6, 0), (40, 0, 0), (-3, 1), 0); hand.box(-1, -2, -1, 2, 2, 2)
for k in range(3): hand.box(-1 + k * 0.6, -5, -1 + k * 0.6, 1, 3, 1, 'claw')
M.mirror(arm, chest)
# Long thin legs; the second toe carries the sickle claw, held up off the ground.
biped.legs(M, root, 3, HIP, THIGH, SHIN, META, FOOT, -22, 0.5,
           [(-2.5, -7, -4, 5, 10, 8)], [(-1.5, -6, -2, 3, 8, 4), (-1, -9, -1, 2, 4, 2, 'bare')], [(-1, -7, -1, 2, 8, 2, 'bare')],
           [(-1.5, -1.5, -2, 3, 2, 3, 'bare'), (-0.5, -1.5, -6, 1, 1, 5, 'bare'), (0.8, -1.5, -5, 1, 1, 4, 'bare'),
            (-0.5, -1.5, -7, 1, 1, 1, 'claw'), (0.8, -1.5, -6, 1, 1, 1, 'claw'),
            (-1.9, -1, -4, 1, 2, 3, 'bare'), (-1.9, 0.5, -5, 1, 2, 2, 'claw'), (-1.9, -0.5, -6, 1, 2, 1, 'claw')])

# Dusky grey-brown with pale buff speckles down the back, like a nightjar; a buff belly. Amber eyes that shine green-gold in the dark.
COAT = [(22, 20, 20), (32, 29, 28), (44, 40, 38), (58, 53, 48), (74, 68, 60), (94, 86, 74), (118, 108, 92), (146, 134, 112), (178, 166, 138)]
SPECK = np.array((196, 176, 128.0))
def plumage(t, along, n1, n2, x): return -0.9 * np.clip((t - 0.35) * 2, 0, 1) + (n1 - 0.5) * 1.2
def speckles(bone, box, side, x, y, z, t, along, fine, n1, n2):
    """Pale spots in loose rows over the back and down the tail."""
    if 'left' in bone.name or 'right' in bone.name or bone.name == 'jaw' or box.mat != 'hide': return None
    a, b = (z, y) if side in ('west', 'east') else (x, z) if side in ('top', 'bottom') else (x, y)
    row = np.floor((b + 200) / 2.5); col = np.floor((a + 200 + (row % 2) * 1.25) / 2.5)
    dot = ((b + 200) % 2.5 < 1) & ((a + 200 + (row % 2) * 1.25) % 2.5 < 1) & (hash2(col, row, 41) < 0.42) & (t > 0.5)
    return dot, SPECK
def feathers(tones, bars):
    def paint(bone, box, side, x, y, z, fine, n1, n2, up):
        across = x if box.w > 2 else y; rib = np.floor(across + 200) % 3; tip = z > box.z + box.d - 1.6 - (np.floor(across + 200) % 2)
        bar = (np.floor(z + 200) % 3 == 0) if bars else False
        return ramp(tones, 2.4 + (rib == 1) * 0.7 - (rib == 2) * 0.8 + (fine - 0.5) * 0.8 + (n1 - 0.5) + tip * 1.4 - bar * 1.4)
    return paint
def down(bone, box, side, x, y, z, fine, n1, n2, up):
    column = np.floor((z if side in ('west', 'east') else x) + 500); strand = hash2(column, np.floor((y + hash2(column, column * 0, 3) * 3) / 3), 31)
    return ramp(COAT, 2.6 + strand * 1.8 + up * 1.4 + (fine - 0.5) * 0.5)
IRIS = [(14, 12, 10), (124, 84, 22), (176, 126, 34), (220, 176, 62)]
def eye_(bone, box, side, x, y, z, fine, n1, n2, up):
    """A big amber eye with a round black pupil, lit from above."""
    if side not in ('west', 'east', 'front'): return ramp(IRIS, 1)
    u = z - (box.z + box.d / 2) if side != 'front' else x - (box.x + box.w / 2); v = y - (box.y + box.h / 2)
    r = np.hypot(u, v)
    return np.where((r < 0.75)[..., None], IRIS[0], ramp(IRIS, 2.4 + (v > 0.4) * 0.8 - (r > 1.3) * 0.9))
FEATHER = [(30, 26, 24), (44, 40, 36), (60, 54, 48), (84, 74, 62), (112, 100, 82), (150, 136, 110), (190, 174, 140)]
M.pack()
M.paint(skin(COAT, plumage, {'eye': eye_, 'socket': [(18, 16, 16), (28, 26, 24), (40, 36, 34)], 'nostril': [(16, 14, 14), (24, 22, 20)],
    'tooth': [(206, 198, 172), (232, 226, 206)], 'plume': feathers(FEATHER, True), 'wing': feathers(FEATHER, True), 'down': down,
    'bare': [(40, 38, 38), (58, 56, 54), (80, 76, 72)], 'claw': [(18, 16, 16), (36, 32, 30), (64, 58, 52)]},
    belly=(7.2, 6.8, 5.6, 4.4, 3.4, 3.0), limb=(3.0, 3.6, 4.2, 4.0), special=speckles))
M.save_texture('troodon'); M.save_java('TroodonGeometry', 'tools/dinos/troodon.py')

# The eyeshine: only the eyes, on the faces that look out, a green-gold glow brighter in the middle.
GLOW = np.zeros_like(M.tex)
for bone in M.bones:
    for b in bone.boxes:
        if b.mat != 'eye' or hasattr(b, 'twin'): continue
        for face, c, du, dv, u0, v0, cu, cv in M.faces(b):
            if face not in ('west', 'east', 'front'): continue
            j, i = np.mgrid[0:cv, 0:cu]
            edge = (i == 0) | (j == 0) | (i == cu - 1) | (j == cv - 1)
            area = GLOW[v0:v0 + cv, u0:u0 + cu]
            area[..., :3] = np.where(edge[..., None], (150, 196, 70), (222, 252, 150)); area[..., 3] = 255
Image.fromarray(GLOW).save(ROOT / 'src/main/resources/assets/dinosaurs/textures/entity/troodon_eyes.png', optimize=True)
if len(sys.argv) > 1: preview(M, sys.argv[1], (16, (0, 20, 2)), (15, (0, 20, 0)), (28, (0, 32, -16)))
