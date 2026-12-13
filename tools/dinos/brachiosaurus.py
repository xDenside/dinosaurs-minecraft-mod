#!/usr/bin/env python3
"""Brachiosaurus: model, texture and preview.   python3 tools/dinos/brachiosaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp
import saddlery

M = Model(512); M.hip = 88
root = M.bone('root', None, (0, 0, 0))
# The back slopes down from tall shoulders.
body = M.bone('body', root, (0, 82, 0), (-9, 0, 0), span=(-24, 20), along=0)
body.box(-21, -20, -24, 42, 37, 28).box(-20, -21, 3, 40, 35, 25).box(-18, -16, -40, 36, 34, 17).box(-16, -17, 27, 32, 29, 11)
body.box(-14, 15, -34, 28, 5, 34).box(-12, 13, 0, 24, 4, 30).box(-15, -25, -18, 30, 6, 40).box(-6, 19, -26, 12, 2, 26).box(-12, -19, -36, 24, 5, 18)
for k in range(5): body.pair(20, -8 + k % 2 * 2, -20 + k * 9, 2, 17 - k, 6)

# A lookout deck for two side by side, with room for cargo behind them. Hidden until someone puts it on.
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-16, 19, -22, 32, 3, 38, 'blanket').pair(21, -3, -19, 2, 23, 32, 'blanket').pair(16, 17, -20, 6, 4, 34, 'blanket')
for z in (-16, 6): saddle.pair(22, -20, z, 2, 24, 5, 'strap').box(-22, -27, z, 44, 2, 5, 'strap')
deck = M.bone('deck', saddle, (0, 0, 0), (9, 0, 0), (0, 1), 0)             # level, whatever the back does
deck.box(-20, 29, -21, 40, 2, 39, 'wood')
for z in (-19, -2, 14): deck.box(-21, 26, z, 42, 3, 3, 'beam')
for z in (-18, 12): deck.pair(15, 15, z, 3, 12, 3, 'beam')
for x, z in ((18, -21), (18, -4), (18, 15)): deck.pair(x, 31, z, 3, 12, 3, 'beam')
deck.pair(19, 40, -18, 1, 2, 33, 'wood').pair(19, 35, -18, 1, 2, 33, 'wood').box(-18, 40, -20, 36, 2, 1, 'wood').box(-18, 35, -20, 36, 2, 1, 'wood').box(-18, 40, 16, 36, 2, 1, 'wood')
deck.box(-16, 31, -8, 32, 4, 9, 'wood').pair(2, 35, -8, 13, 2, 9, 'leather').box(-16, 35, 1, 32, 8, 2, 'wood')
deck.pair(5, 31, 6, 11, 9, 8, 'chest').pair(9, 36, 5, 3, 3, 1, 'bone').box(-4, 31, 6, 8, 5, 8, 'roll')
deck.pair(18, 43, -21, 3, 3, 3, 'bone').box(-20, 43, 15, 2, 30, 2, 'beam').box(-19.5, 60, 17, 1, 12, 17, 'flag')
for k in range(9): deck.box(21, 24 - k * 9, -1, 1, 1, 8, 'wood')             # a rope ladder down its left side
deck.box(21, -49, -2, 1, 78, 1, 'strap').box(21, -49, 7, 1, 78, 1, 'strap')
parent, pivot, along = body, (0, 6, -37), -37
for k, (w, h, ln, tilt) in enumerate(((27, 26, 25, -36), (21, 21, 24, -15), (18, 18, 24, -5), (16, 16, 23, 3), (14, 14, 22, 8), (12, 12, 19, 13))):
    n = M.bone(f'neck{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along)
    n.box(-w / 2, -h / 2, -ln, w, h, ln + 4).box(-w / 2 + 3, h / 2 - 1, -ln + 1, w - 6, 3, ln - 1)
    if k < 4: n.box(-w / 2 + 4, -h / 2 - 2, -ln + 2, w - 8, 3, ln)
    for q in range(2): n.box(-1, h / 2 + 1, -ln + 4 + q * 11, 2, 2, 5, 'ridge')
    parent, pivot, along = n, (0, 0, -ln + 1), along - ln
head = M.bone('head', parent, (0, 1, -17), (38, 0, 0), (-6, 7), -200)
head.box(-6, -5, -9, 12, 11, 12).box(-5, -4, -18, 10, 7, 10).box(-5.5, -4, -20, 11, 5, 4, 'lip')
head.box(-3, 5, -10, 6, 5, 8, 'crest').box(-2, 2, -15, 4, 4, 6, 'crest').pair(1, 9, -8, 2, 1, 3, 'nostril')
head.pair(5.3, 0, -7, 1, 4, 4, 'socket').pair(5.7, 1, -6, 1, 2, 2, 'eye')
jaw = M.bone('jaw', head, (0, -4, -2), (2, 0, 0), (-5, 2), -200)
jaw.box(-4, -4, -16, 8, 4, 17).box(-4.5, -3, -17, 9, 3, 5, 'lip')

parent, pivot, along = body, (0, 2, 35), 35
for k, (w, h, ln, tilt) in enumerate(((27, 26, 22, 2), (21, 20, 22, -7), (16, 15, 22, -4), (11, 11, 22, 3), (8, 8, 22, 6), (5, 5, 22, 5))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along)
    t.box(-w / 2, -h / 2, -2, w, h, ln + 2)
    if k < 4: t.box(-w / 2 + 3, h / 2 - 1, 0, w - 6, 3, ln - 2)
    if k < 5: t.box(-1, h / 2 + 1 - (k == 4), 3, 2, 2, 5, 'ridge').box(-1, h / 2 + 1 - (k == 4), 13, 2, 2, 5, 'ridge')
    parent, pivot, along = t, (0, 0, ln - 1), along + ln

def toes(w): return [(-w / 2 + 0.5 + k * (w - 4) / 2, -8, -w / 2 - 2, 3, 4, 3, 'nail') for k in range(3)]
leg(M, root, 'front', (15, 88, -26), 43, 38, 8, 1, 1, ((-8, -24, -11, 16, 36, 22), (-8, -44, -8, 15, 24, 17)),
    ((-7, -36, -7, 14, 38, 15), (-7.5, -20, -7.5, 15, 8, 16)), ((-8, -8, -8, 16, 11, 16), *toes(16)))
leg(M, root, 'back', (14, 76, 26), 39, 33, 7, 2, -1, ((-8, -22, -11, 16, 34, 22), (-8, -41, -8, 16, 22, 18)),
    ((-7, -32, -6, 14, 34, 15), (-7.5, -14, -6.5, 15, 7, 15)), ((-8, -7, -8, 16, 10, 16), *[(x, y + 1, z - 1, w, h, d, m) for x, y, z, w, h, d, m in toes(16)]))

HIDE = [(42, 48, 50), (54, 62, 63), (69, 78, 77), (86, 96, 92), (105, 115, 107), (127, 135, 122), (151, 156, 138), (174, 175, 152), (194, 191, 166)]
WARM = [(88, 62, 46), (116, 82, 58), (146, 106, 74), (172, 132, 94)]
def pattern(t, along, n1, n2, x):
    """Wide soft bands that break up towards the belly, like light through leaves."""
    wave = np.sin((along / 31 + (n1 - 0.5) * 0.8) * 2 * np.pi); reach = np.interp(t, (0.3, 0.6, 1), (1.2, 0.5, 0.05))
    return -1.15 * np.clip((wave - reach) * 2.5, 0, 1) - 0.7 * ((n2 > 0.76) & (t > 0.3)) + 0.5 * ((n2 < 0.2) & (t > 0.4))
def face(bone, box, side, x, y, z, t, along, fine, n1, n2):
    if bone.name == 'neck6' or bone.name == 'neck5':                # a warm throat that fades down the neck
        return (t < 0.42 + n1 * 0.25) & (n2 > (0.2 if bone.name == 'neck6' else 0.5)), ramp(WARM, 1.2 + fine + n1)
def leaves(run, across):
    """Deep green cloth with cream leaf shapes between red lines."""
    band = across % 12; r = run % 8; leaf = np.abs(r - 3.5) + np.abs(band - 6) < 3.2; return np.where((band == 0) | (band == 11), 2, np.where(leaf & ~((np.floor(r) == 3) & (band % 2 == 0)), 1, 0))
GROUND = [(38, 62, 48), (50, 78, 58), (64, 94, 68)]
CLOTH = saddlery.mats(GROUND, [(226, 212, 172), (198, 180, 136)], [(162, 62, 42), (126, 44, 34)], leaves)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((138, 84, 30), (206, 148, 62))), 'socket': [(36, 38, 38), (48, 52, 52), (60, 66, 64)], 'nostril': [(22, 22, 22), (34, 32, 32)],
    'lip': [(70, 70, 64), (92, 90, 80), (116, 110, 96)], 'crest': WARM, 'ridge': [(38, 42, 42), (52, 56, 54), (70, 74, 68)], 'nail': [(72, 66, 58), (110, 102, 88), (148, 138, 118)]},
    cell=(4, 3), special=face))
M.save_texture('brachiosaurus'); M.save_cloth('brachiosaurus', GROUND); M.save_java('BrachiosaurusGeometry', 'tools/dinos/brachiosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (2.75, (0, 105, 0)), (2.7, (0, 105, -10)), (8, (0, 188, -110)))
