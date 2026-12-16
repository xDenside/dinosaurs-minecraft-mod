#!/usr/bin/env python3
"""Archelon: model, texture and preview.   python3 tools/dinos/archelon.py [preview.png]
The biggest sea turtle there ever was: a wide low leathery shell with ridges running down it, a hooked beak and great
front flippers that row slowly. Its back is flat enough to stand on."""
import sys
import numpy as np
from dinokit import Model, skin, eye, preview, ramp, hash2

M = Model(512); M.hip = 8
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 8, 0), (0, 0, 0), span=(-6, 10), along=0)
body.box(-18, -6, -20, 36, 8, 40).box(-22, -3, -16, 44, 4, 32, 'shell').box(-20, 2, -22, 40, 5, 42, 'shell').box(-16, 7, -18, 32, 3, 34, 'shell')
for x in (-11, -1, 9): body.box(x, 10, -16, 2, 1, 30, 'ridge')
body.box(-12, -7, -18, 24, 1, 34, 'belly')
neck = M.bone('neck', body, (0, 1, -20), (0, 0, 0), (-4, 4), -20)
neck.box(-5, -4, -8, 10, 8, 9)
head = M.bone('head', neck, (0, 0, -7), (4, 0, 0), (-4, 5), -28)
head.box(-5, -4, -9, 10, 9, 10).box(-4, -3, -13, 8, 7, 5).box(-2, -4, -15, 4, 6, 3, 'beak')
head.pair(4.4, 1, -9, 1, 3, 3, 'socket').pair(4.8, 1.5, -8.5, 1, 2, 2, 'eye')
jaw = M.bone('jaw', head, (0, -3, -4), (0, 0, 0), (-2, 1), -28)
jaw.box(-4, -2, -9, 8, 2, 9).box(-2, -2, -11, 4, 3, 3, 'beak')
tail = M.bone('tail1', body, (0, 0, 20), (6, 0, 0), (-2, 2), 20); tail.box(-2, -2, -1, 4, 3, 7)

def flipper(name, at, length, width, sweep, tilt):
    a = M.bone(f'left_{name}', body, at, (0, -sweep, tilt), (-2, 2), 0)
    a.box(0, -1.5, -width / 2, length, 3, width, 'flip')
    b = M.bone(f'left_{name}_tip', a, (length - 1, 0, 0), (0, 0, -4), (-1, 1), 0)
    b.box(0, -1, -width / 2 + 1, length - 4, 2, width - 3, 'flip').box(length - 4, -1, -width / 2 + 2, 4, 2, width - 6, 'flip')
    M.mirror(a, body)
flipper('front', (20, -2, -12), 18, 10, 22, -6)
flipper('back', (18, -2, 14), 9, 8, 55, -6)

HIDE = [(26, 30, 28), (38, 44, 40), (52, 60, 54), (70, 78, 68), (92, 100, 86), (120, 126, 108), (152, 154, 134), (186, 184, 160), (214, 208, 182)]
SHELL = [(22, 28, 26), (32, 40, 36), (44, 54, 48), (58, 68, 58), (74, 84, 70), (94, 102, 84)]
def pattern(t, along, n1, n2, x): return -0.7 * (n2 > 0.75) + 0.6 * ((n1 > 0.82) & (t > 0.4))
def shell(bone, box, side, x, y, z, fine, n1, n2, up):
    """Dark leathery hide with pale freckles, darker at the rim."""
    spot = hash2(np.floor(x / 2 + 80), np.floor(z / 2 + 80), 7) > 0.86
    rim = (side in ('west', 'east', 'front', 'back')) * 0.8
    return np.where(spot[..., None] & (side == 'top'), SHELL[4], ramp(SHELL, 2.6 + up * 1.2 + (fine - 0.5) * 0.8 + (n1 - 0.5) * 0.6 - rim))
def ridge(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(SHELL, 1.0 + (fine - 0.5) * 0.6 + (np.floor(z + 60) % 4 == 0) * 1.0)
def flip(bone, box, side, x, y, z, fine, n1, n2, up):
    scale = (np.floor(x + 60) % 3 == 0) | (np.floor(z + 60) % 3 == 0)
    return ramp(HIDE, (2.0 if side == 'top' else 6.0 if side == 'bottom' else 3.2) + (fine - 0.5) * 0.7 - scale * 0.5)
def beak(bone, box, side, x, y, z, fine, n1, n2, up): return ramp([(40, 36, 30), (70, 64, 50), (104, 96, 74)], 0.6 + fine * 1.2)
M.pack()
M.paint(skin(HIDE, pattern, {'shell': shell, 'ridge': ridge, 'flip': flip, 'beak': beak, 'belly': [(186, 176, 146), (204, 196, 166), (222, 214, 186)],
    'eye': eye(((60, 50, 30), (120, 100, 50))), 'socket': [(18, 20, 18), (28, 30, 26)]},
    belly=(7.4, 7.0, 6.0, 4.6, 3.4, 2.8), limb=(3.0, 3.4, 3.8, 3.6), cell=(3, 3)))
M.save_texture('archelon'); M.save_java('ArchelonGeometry', 'tools/dinos/archelon.py')
if len(sys.argv) > 1: preview(M, sys.argv[1], (6, (0, 8, 0)), (5.5, (0, 8, 0)), (11, (0, 12, -26)))
