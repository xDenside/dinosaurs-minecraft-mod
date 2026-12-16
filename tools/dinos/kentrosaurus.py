#!/usr/bin/env python3
"""Kentrosaurus: model, texture and preview.   python3 tools/dinos/kentrosaurus.py [preview.png]
The Stegosaurus' small spiky cousin from the conifer valleys: little plates over the neck and shoulders, then pairs of
spikes all the way down the back and tail, and a long spike sticking out backwards from each shoulder. KentrosaurusModel
moves it like the Ankylosaurus; the tail swing is its whole defence."""
import sys
import numpy as np
from dinokit import Model, leg, skin, eye, preview, ramp

M = Model(256); M.hip = 26
root = M.bone('root', None, (0, 0, 0))
# A low arched back, highest over the hips.
body = M.bone('body', root, (0, 22, 2), (9, 0, 0), (-10, 10), 0)
body.box(-8.5, -8.5, -8.5, 17, 17, 18).box(-7.5, -8, -16, 15, 14, 9).box(-7.5, -7, 8, 15, 15, 8).box(-5.5, 8, -8, 11, 2, 17).box(-5, 5, -15, 10, 2, 8).box(-7, -10.5, -8, 14, 3, 16)
neck = M.bone('neck', body, (0, -2, -15), (12, 0, 0), (-5, 5), -16); neck.box(-4.5, -5, -8, 9, 9, 9).box(-3.5, -6.5, -7, 7, 2, 7)
head = M.bone('head', neck, (0, -1, -7), (4, 0, 0), (-3, 3), -24)
head.box(-3, -2.5, -6, 6, 6, 7).box(-2.5, -2.5, -10, 5, 5, 4).box(-2, -2.5, -12, 4, 4, 2, 'beak')
head.pair(2.6, 0.5, -5, 1, 2, 2, 'socket').pair(2.9, 1, -4.5, 1, 1, 1, 'eye').pair(1.5, 0, -11, 1, 1, 1, 'nostril')
jaw = M.bone('jaw', head, (0, -2, -1), (0, 0, 0), (-3, 1), -24); jaw.box(-2.5, -2, -7, 5, 2, 8).box(-1.5, -1.5, -10, 3, 1, 3, 'beak')
parent, pivot, along = body, (0, 1, 15), 16
tails = []
for k, (w, up, down, ln, tilt) in enumerate(((11, 6, 6, 9, -13), (9, 4, 5, 9, -6), (6, 3, 4, 9, 4), (4, 2, 3, 9, 6), (3, 2, 1, 8, 4))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 2), along); tails.append(t)
    t.box(-w / 2, -down, -2, w, up + down, ln + 2)
    parent, pivot, along = t, (0, 0, ln - 1), along + ln
# Small kite plates over the neck and shoulders, in two staggered rows.
def plate(bone, n, side, x, y, z, size):
    p = M.bone(f'plate{n}', bone, (x * side, y, z), (0, 0, 12 * side), (0, 1), 0); s = lambda v: max(1, round(v * size))
    p.box(-1, -2, -s(3.5), 2, s(5) + 2, s(7), 'plate').box(-1, s(4), -s(5), 2, s(6), s(10), 'plate').box(-0.5, s(9), -s(2.5), 1, s(4), s(5), 'plate')
for n, (bone, x, y, z, size) in enumerate(((neck, 1.5, 3, -5, 0.32), (neck, 1.5, 3, 0, 0.38), (body, 2, 8, -14, 0.46), (body, 2.5, 9, -8, 0.52))):
    plate(bone, n, 1 if n % 2 else -1, x, y, z, size)
# Then pairs of spikes, leaning back, all along the hips and the tail.
def spike(bone, name, x, y, z, length, up):
    for side in (1, -1):
        s = M.bone(f'{name}{"lr"[side < 0]}', bone, (x * side, y, z), (up, 14 * side, 0), (0, 1), 0)
        a = max(2, round(length * 0.35)); b = max(2, round(length * 0.35)); c = max(1, length - a - b)
        s.box(-1.5, -1.5, -1, 3, 3, a + 1, 'horn').box(-1, -1, a, 2, 2, b, 'horn').box(-0.5, -0.5, a + b, 1, 1, c, 'horn')
for n, (bone, x, y, z, length) in enumerate(((body, 3, 8, -1, 8), (body, 3, 8, 6, 10), (body, 3, 7, 12, 11), (tails[0], 2.5, 5, 2, 12), (tails[0], 2.5, 4, 7, 12), (tails[1], 2, 3, 4, 11), (tails[2], 1.5, 2, 4, 10))):
    spike(bone, f'spike{n}', x, y, z, length, 52)
# The long spike that sticks out backwards from each shoulder.
for side in (1, -1):
    s = M.bone(f'shoulder_spike{"lr"[side < 0]}', body, (8 * side, -2, -10), (8, 42 * side, 0), (0, 1), 0)
    s.box(-2, -2, -1, 4, 4, 6, 'horn').box(-1.5, -1.5, 5, 3, 3, 6, 'horn').box(-1, -1, 11, 2, 2, 5, 'horn').box(-0.5, -0.5, 16, 1, 1, 3, 'horn')
# The tail ends in two pairs of long spikes, out and back, like its big cousin's.
club = M.bone('club', parent, (0, 1, 4), (0, 0, 0), (0, 1), 0)
for n, z in enumerate((-6, 0)):
    for side in (1, -1):
        a = M.bone(f'tip{n}{"lr"[side < 0]}', club, (1.5 * side, 0, z), (-22, 50 * side, 0), (0, 1), 0)
        a.box(-1.5, -1.5, -1, 3, 3, 5, 'horn').box(-1, -1, 4, 2, 2, 5, 'horn').box(-0.5, -0.5, 8, 1, 1, 4, 'horn')
M.bone('saddle', body, (0, 0, 0))      # nobody rides it; KentrosaurusModel expects the bone
def feet(w): return [(-w / 2, -5, -w / 2 - 1, w, 7, w + 1)] + [(-w / 2 + k * (w - 2) / 2, -5, -w / 2 - 2, 2, 2, 2, 'nail') for k in range(3)]
leg(M, root, 'front', (7, 15, -10), 7, 7, 5, 0, 1, ((-2.5, -7, -3, 5, 11, 7),), ((-2, -7, -2.5, 4, 8, 5),), feet(5))
leg(M, root, 'back', (7, 24, 8), 11, 9, 5, 1, -1, ((-3, -12, -5, 6, 17, 10), (-2.5, -13, -3, 5, 5, 7)), ((-2.5, -10, -2.5, 5, 12, 6),), feet(6))

# Ochre and tan with dark mottles along the back, a pale belly; rust plates, bone-coloured spikes with dark points.
HIDE = [(40, 30, 20), (58, 44, 28), (80, 60, 36), (104, 80, 48), (128, 102, 62), (152, 126, 82), (176, 152, 106), (198, 178, 134), (216, 200, 162)]
PLATE = [(64, 34, 26), (98, 50, 32), (136, 72, 40), (170, 102, 56), (200, 140, 84)]
HORN = [(38, 30, 24), (66, 54, 42), (104, 90, 70), (146, 130, 102), (184, 170, 140)]
def pattern(t, along, n1, n2, x):
    return -1.4 * ((n1 > 0.58) & (t > 0.55)) - 0.6 * ((n2 > 0.75) & (t > 0.35)) + 0.5 * ((np.sin(along / 5) > 0.8) & (t > 0.3) & (t < 0.6))
def plate_(bone, box, side, x, y, z, fine, n1, n2, up):
    return ramp(PLATE, 0.8 + 2.6 * up + (fine - 0.5) * 0.9 - 1.0 * (side in ('front', 'back')))
def horn(bone, box, side, x, y, z, fine, n1, n2, up):
    """Pale at the root, darker towards the point; the last box of a spike is its tip."""
    return ramp(HORN, 3.3 - (box.w < 2) * 2.2 - (box.w == 2) * 1.2 - (box.w == 3) * 0.4 + (fine - 0.5) * 0.8 - (side == 'bottom') * 0.6)
M.pack()
M.paint(skin(HIDE, pattern, {'eye': eye(((120, 72, 30), (180, 120, 50))), 'socket': [(30, 24, 18), (42, 34, 26)], 'nostril': [(26, 20, 16), (34, 28, 22)],
    'plate': plate_, 'horn': horn, 'beak': [(46, 40, 32), (72, 62, 48), (100, 86, 66)], 'nail': [(56, 48, 38), (94, 82, 66)]}))
M.save_texture('kentrosaurus'); M.save_java('KentrosaurusGeometry', 'tools/dinos/kentrosaurus.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (11, (0, 22, 14)), (10, (0, 22, 4)), (18, (0, 20, -22)))
