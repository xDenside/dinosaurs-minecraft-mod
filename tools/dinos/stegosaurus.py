#!/usr/bin/env python3
"""Stegosaurus: model, texture and preview.   python3 tools/dinos/stegosaurus.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp
import saddlery

M = Model(512); M.hip = 42
root = M.bone('root', None, (0, 0, 0))
# The back is an arch: low at the shoulders, highest over the hips.
body = M.bone('body', root, (0, 36, 4), (9, 0, 0), (-17, 17), 0)
body.box(-14, -14, -14, 28, 28, 30).box(-12, -13, -26, 24, 23, 14).box(-12, -11, 14, 24, 25, 12).box(-9, 13, -12, 18, 3, 28).box(-8, 9, -24, 16, 3, 14).box(-11, -17, -14, 22, 4, 26).box(-9, -15, -23, 18, 3, 11)
for k in range(4): body.pair(13, -9 + k % 2, -11 + k * 6, 2, 15 - k % 2, 4)
neck = M.bone('neck', body, (0, -3, -24), (12, 0, 0), (-8, 8), -26); neck.box(-7, -8, -12, 14, 14, 14).box(-5, -10, -11, 10, 3, 12)
head = M.bone('head', neck, (0, -1, -11), (4, 0, 0), (-5, 5), -40)
head.box(-4.5, -4, -9, 9, 9, 10).box(-3.5, -4, -15, 7, 7, 7).box(-3, -4, -18, 6, 5, 4, 'beak').pair(3, 3, -8, 2, 2, 4, 'knob')
head.pair(4.2, 0, -8, 1, 3, 3, 'socket').pair(4.6, 0.6, -7.5, 1, 2, 2, 'eye').pair(2.8, 0, -16, 1, 1, 2, 'nostril')
jaw = M.bone('jaw', head, (0, -3.5, -2), (0, 0, 0), (-4, 2), -40); jaw.box(-3.5, -3, -11, 7, 3, 12).box(-2.5, -2.5, -15, 5, 2, 5, 'beak').box(-3, -5, -6, 6, 3, 7, 'throat')
parent, pivot, along = body, (0, 2, 24), 26
tails = []
for k, (w, up, down, ln, tilt) in enumerate(((18, 9, 10, 14, -13), (14, 7, 8, 14, -6), (10, 5, 6, 14, 4), (7, 4, 4, 14, 6), (5, 3, 2, 13, 4))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 2), along); tails.append(t)
    t.box(-w / 2, -down, -2, w, up + down, ln + 2)
    if k < 4: r = 2 * round(w / 4); t.box(-r / 2, up - 1, 0, r, 2, ln - 1)
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
# Plates in two staggered rows: thin kites that lean outwards a little.
def plate(bone, n, side, x, y, z, size, lean=14):
    p = M.bone(f'plate{n}', bone, (x * side, y, z), (0, 0, lean * side), (0, 1), 0); s = lambda v: max(1, round(v * size))
    p.box(-1, -2, -s(3.5), 2, s(5) + 2, s(7), 'plate').box(-1, s(4), -s(6), 2, s(7), s(12), 'plate').box(-1, s(10), -s(4.5), 2, s(5), s(10), 'plate').box(-0.5, s(14), -s(2.5), 1, s(4), s(7), 'plate').box(-0.5, s(17), -s(0.5), 1, s(3), s(4), 'plate')
rows = ((neck, 2.5, 5, -8, 0.42), (neck, 2.5, 5, -1, 0.55), (body, 3.5, 10, -18, 0.72), (body, 4, 14, -9, 0.95), (body, 4, 14, 1, 1.12), (body, 4, 14, 11, 1.2), (tails[0], 3.5, 9, 1, 1.05), (tails[0], 3, 9, 10, 0.85), (tails[1], 2.5, 7, 6, 0.68), (tails[2], 2, 5, 3, 0.52), (tails[2], 2, 5, 11, 0.4))
for n, (bone, x, y, z, size) in enumerate(rows): plate(bone, n, 1 if n % 2 else -1, x, y, z, size)
# Four spikes near the end of the tail, out and back.
thag = M.bone('club', parent, (0, 1, 5), (0, 0, 0), (0, 1), 0)
for n, z in enumerate((-9, -1)):
    for side in (1, -1):
        a = M.bone(f'spike{n}{"lr"[side < 0]}', thag, (2 * side, 0, z), (-28, 58 * side, 0), (0, 1), 0)
        a.box(-2, -2, -1, 4, 4, 8, 'horn').box(-1.5, -1.5, 6, 3, 3, 7, 'horn').box(-1, -1, 12, 2, 2, 6, 'horn')
# No room between the plates, so it carries two baskets, one on each side.
saddle = M.bone('saddle', body, (0, 0, 0), (-9, 0, 0), (0, 1), 0)
for side in (1, -1):
    q = (lambda x, w: x if side > 0 else -x - w)
    saddle.box(q(15, 1), -9, -11, 1, 22, 20, 'blanket').box(q(17, 12), -7, -8, 12, 2, 14, 'wood').box(q(18, 10), -5, -7, 10, 2, 12, 'leather')
    saddle.box(q(28, 1), -6, -8, 1, 8, 14, 'wood').box(q(17, 12), -6, -9, 12, 7, 1, 'wood').box(q(17, 12), -6, 6, 12, 12, 1, 'wood').box(q(27, 2), 1, -9, 2, 4, 2, 'bone').box(q(27, 2), 6, 5, 2, 4, 2, 'bone')
saddle.pair(16, -16, -4, 1, 10, 3, 'strap').box(-16, -19, -4, 32, 2, 3, 'strap').pair(16, 2, -9, 1, 6, 2, 'strap').pair(16, 2, 5, 1, 6, 2, 'strap')
def feet(w): return [(-w / 2, -5, -w / 2 - 1, w, 7, w + 1)] + [(-w / 2 + k * (w - 3) / 2, -5, -w / 2 - 3, 3, 3, 3, 'nail') for k in range(3)]
leg(M, root, 'front', (11, 25, -16), 11, 11, 5, 0, 1, ((-4, -12, -5, 8, 18, 11),), ((-3.5, -11, -4, 7, 13, 8),), feet(8))
leg(M, root, 'back', (11, 42, 13), 20, 18, 5, 1, -1, ((-5, -20, -8, 10, 28, 17), (-4, -23, -5, 8, 8, 12)), ((-4, -18, -4, 8, 20, 9),), feet(9))

HIDE = [(38, 33, 24), (54, 46, 32), (74, 62, 40), (97, 82, 51), (122, 104, 65), (148, 128, 84), (172, 152, 106), (194, 176, 132), (212, 198, 160)]
PLATE = [(60, 34, 30), (98, 48, 36), (142, 68, 42), (184, 98, 54), (214, 140, 80), (232, 180, 118)]
HORN = [(70, 58, 46), (112, 96, 76), (156, 138, 110), (198, 181, 150), (226, 214, 188)]
def pattern(t, along, n1, n2, x):
    return -1.3 * ((np.sin((along / 17 + n1 * 0.9) * 2 * np.pi) > 0.35) & (t > 0.5 - n2 * 0.2)) + 0.9 * ((n2 > 0.7) & (t > 0.3) & (t < 0.7)) - 0.5 * (n1 > 0.72)
def plate_(bone, box, side, x, y, z, fine, n1, n2, up):
    """Blood shows through: bright in the middle, dark at the rim, veins that run up and fan out."""
    top = max(b.y + b.h for b in bone.boxes); f = np.clip(y / top, 0, 1); half = np.interp(f, (0, 0.35, 0.7, 1), (0.36, 0.62, 0.5, 0.16)) * top * 0.56
    e = np.clip(1 - np.abs(z - f * top * 0.06) / np.maximum(half, 1), 0, 1); vein = np.sin(z * 1.1 / (0.35 + f)) > 0.75
    return ramp(PLATE, 0.7 + 3.1 * e ** 0.7 + 0.5 * f - 0.9 * vein + (fine - 0.5) * 0.9 - 1.2 * (side in ('front', 'back')))
def horn(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HORN, np.interp(z, (0, 5, 18), (1.0, 2.6, 4.2)) + (fine - 0.5) * 0.9 - (np.floor(z) % 4 == 0) * 0.4)
def leaves(run, across): a, r = across % 8 - 3, run % 8 - 3; return np.where((np.abs(a) + np.abs(r) < 3) & (r <= 1), 1, np.where((a == 0) & (r == 3), 2, 0))
GROUND = [(34, 62, 66), (46, 82, 86), (62, 104, 106)]
CLOTH = saddlery.mats(GROUND, [(222, 186, 92), (188, 150, 64)], [(232, 220, 188), (198, 184, 150)], leaves)
M.pack()
M.paint(skin(HIDE, pattern, {**CLOTH, 'eye': eye(((140, 72, 30), (206, 130, 56))), 'socket': [(30, 25, 20), (42, 35, 28)], 'nostril': [(28, 23, 18), (36, 30, 24)], 'plate': plate_, 'horn': horn, 'throat': [(168, 150, 112), (190, 172, 134), (204, 188, 150)],
    'beak': [(48, 42, 34), (76, 66, 50), (104, 90, 68)], 'nail': [(60, 52, 42), (100, 88, 70)], 'knob': [(120, 104, 70), (160, 140, 98)]}))
M.save_texture('stegosaurus'); M.save_cloth('stegosaurus', GROUND); M.save_java('StegosaurusGeometry', 'tools/dinos/stegosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (7.4, (0, 36, 20)), (6.8, (0, 34, 4)), (14, (0, 26, -34)))
