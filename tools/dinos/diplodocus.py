#!/usr/bin/env python3
"""Diplodocus: model, texture and preview.   python3 tools/dinos/diplodocus.py [preview.png]
Long and low where the Brachiosaurus is tall: hips higher than the shoulders, a neck held out ahead, a whip of a tail, spines down the back."""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp
import saddlery

M = Model(512); M.hip = 74
root = M.bone('root', None, (0, 0, 0))
# The back slopes down from high hips to the shoulders.
body = M.bone('body', root, (0, 70, 0), (7, 0, 0), span=(-20, 17), along=0)
body.box(-17, -19, -36, 34, 33, 26).box(-19, -22, -12, 38, 39, 28).box(-17, -18, 14, 34, 34, 22)
body.box(-14, 16, -32, 28, 4, 60).box(-14, -26, -26, 28, 5, 40).box(-15, -22, -35, 30, 4, 16)
for k in range(4): body.pair(19, -11 + k % 2 * 2, -8 + k * 7, 1, 17 - k, 5)               # ribs showing through the side
for z in (-31, 21, 28): body.box(-1, 20, z, 2, 3, 4, 'ridge')                               # the spines, where no saddle sits

# Two seats one behind the other along the back, bags down its sides. Hidden until someone puts it on.
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-14, 20, -21, 28, 2, 34, 'blanket').box(-17, 17, -20, 34, 3, 32, 'blanket').pair(18, 1, -18, 2, 16, 29, 'blanket')
saddle.box(-5, 22, -20, 10, 4, 3, 'wood').box(-5, 22, -17, 10, 2, 9, 'leather').box(-5, 22, -8, 10, 4, 3, 'wood')
saddle.box(-5, 22, -5, 10, 2, 9, 'leather').box(-6, 22, 4, 12, 5, 2, 'wood').box(-10, 21, 7, 20, 4, 4, 'roll')
saddle.pair(2, 26, -21, 2, 4, 2, 'bone').pair(5, 26, 4, 2, 3, 2, 'bone')
saddle.pair(20, 0, -13, 5, 11, 11, 'chest').pair(20, 2, 0, 4, 8, 9, 'roll')
for z in (-11, 2): saddle.pair(19, -22, z, 2, 23, 4, 'strap').box(-19, -27, z, 38, 2, 4, 'strap')

parent, pivot, along = body, (0, 4, -34), -34
for k, (w, h, ln, tilt) in enumerate(((24, 23, 22, -13), (18, 17, 22, -5), (15, 14, 21, -2), (13, 12, 20, 0), (11, 10, 19, 2), (9, 9, 17, 4))):
    n = M.bone(f'neck{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along)
    n.box(-w / 2, -h / 2, -ln, w, h, ln + 4).box(-w / 2 + 2.5, h / 2 - 1, -ln + 1, w - 5, 3, ln - 1)
    if k < 4: n.box(-w / 2 + 3, -h / 2 - 2, -ln + 2, w - 6, 3, ln)
    n.box(-1, h / 2 + 1, -ln + 5, 2, 2, 3, 'ridge').box(-1, h / 2 + 1, -ln + 14, 2, 2, 3, 'ridge')
    parent, pivot, along = n, (0, 0, -ln + 1), along - ln
# A small long head that looks down at the ferns it eats, with peg teeth in front and the nostrils high up between the eyes.
head = M.bone('head', parent, (0, 0, -14), (26, 0, 0), (-5, 6), -200)
head.box(-4.5, -4, -8, 9, 9, 10).box(-4, -4, -17, 8, 6, 10).box(-4.5, -4, -19, 9, 4, 3, 'lip')
head.box(-2.5, 5, -7, 5, 2, 5, 'crest').pair(0.5, 6.4, -6, 1, 1, 2, 'nostril')
head.pair(4.3, -0.5, -6, 1, 4, 4, 'socket').pair(4.7, 0.5, -5, 1, 2, 2, 'eye')
head.box(-3.5, -4.6, -18.6, 7, 1, 1, 'teeth')
jaw = M.bone('jaw', head, (0, -4, -2), (2, 0, 0), (-4, 2), -200)
jaw.box(-3.5, -3, -15, 7, 3, 16).box(-4, -2.5, -17, 8, 3, 4, 'lip').box(-3, -0.4, -16.6, 6, 1, 1, 'teeth')

parent, pivot, along = body, (0, 3, 35), 35
for k, (w, h, ln, tilt) in enumerate(((27, 25, 22, -9), (20, 18, 23, -4), (14, 13, 24, -2), (10, 10, 24, 0), (7, 7, 24, 2), (5, 5, 24, 2), (3, 3, 24, 1), (2, 2, 22, 0))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along)
    t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k < 4: t.box(-w / 2 + 2.5, h / 2 - 1, 0, w - 5, 3, ln - 2)
    if k < 5: t.box(-1, h / 2 + 1 - (k == 4) * 0.5, 4, 2, 3 - k // 2, 4, 'ridge').box(-1, h / 2 + 1 - (k == 4) * 0.5, 14, 2, 3 - k // 2, 4, 'ridge')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln

def toes(w, y): return [(-w / 2 + 0.5 + k * (w - 4) / 2, y, -w / 2 - 2, 3, 4, 3, 'nail') for k in range(3)]
leg(M, root, 'front', (13, 62, -24), 30, 25, 7, 1, 1, ((-7, -18, -9, 14, 26, 18), (-6.5, -31, -7, 13, 15, 14)),
    ((-6, -24, -6, 12, 26, 12), (-6.5, -14, -6.5, 13, 6, 13)), ((-7, -7, -7, 14, 9, 14), *toes(14, -7)))
leg(M, root, 'back', (13, 74, 26), 36, 31, 8, 2, -1, ((-8, -20, -11, 16, 30, 22), (-8, -37, -8, 16, 20, 17)),
    ((-7, -30, -6, 14, 32, 14), (-7.5, -13, -7, 15, 7, 15)), ((-8, -7, -8, 16, 10, 16), *[(x, y + 1, z - 1, w, h, d, m) for x, y, z, w, h, d, m in toes(16, -8)]))

HIDE = [(40, 40, 38), (52, 53, 48), (66, 67, 58), (82, 82, 70), (100, 98, 82), (120, 116, 96), (142, 136, 112), (166, 158, 132), (190, 182, 154)]
RUST = [(92, 58, 40), (118, 76, 50), (144, 98, 64)]
def pattern(t, along, n1, n2, x):
    """Narrow dark bands across the back, broken by noise and fading out down the flanks; a rusty wash along the spine."""
    wave = np.sin((along / 15 + (n1 - 0.5) * 0.9) * 2 * np.pi); reach = np.interp(t, (0.35, 0.7, 1), (1.3, 0.35, 0.0))
    return -1.1 * np.clip((wave - reach) * 2.2, 0, 1) - 0.6 * ((n2 > 0.8) & (t > 0.35)) + 0.4 * ((n2 < 0.18) & (t > 0.45))
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if box.mat == 'hide' and side == 'top':                          # a faint rusty wash down the spine, broken up, from neck to tail
        return (np.abs(x) < 2.5 + n1 * 1.5) & (n2 > 0.45) & (fine > 0.35), ramp(RUST, 0.8 + fine + n1 - 0.5)
def zigzag(run, across):
    """Rust-red cloth with a cream zigzag between dark lines."""
    band = across % 10; z = np.abs((run % 8) - 4); return np.where((band == 0) | (band == 9), 2, np.where(np.abs(band - 4.5 - (z - 2) * 0.9) < 1.1, 1, 0))
GROUND = [(112, 48, 34), (136, 60, 40), (156, 74, 48)]
CLOTH = saddlery.mats(GROUND, [(230, 214, 176), (204, 186, 144)], [(52, 34, 28), (74, 48, 36)], zigzag)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((128, 90, 40), (196, 150, 70))), 'socket': [(34, 34, 32), (46, 46, 42), (58, 58, 52)], 'nostril': [(20, 20, 18), (32, 30, 28)],
    'lip': [(66, 64, 56), (88, 84, 72), (110, 104, 88)], 'crest': [(70, 70, 60), (92, 90, 76), (116, 112, 94)], 'teeth': [(196, 188, 160), (226, 218, 190)],
    'ridge': [(46, 40, 34), (66, 56, 44), (90, 76, 58)], 'nail': [(70, 64, 56), (106, 98, 84), (142, 132, 112)]},
    cell=(3, 2), special=face))
M.save_texture('diplodocus'); M.save_cloth('diplodocus', GROUND); M.save_java('DiplodocusGeometry', 'tools/dinos/diplodocus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (2.4, (0, 70, 10)), (2.3, (0, 70, 0)), (7, (0, 80, -150)))
