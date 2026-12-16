#!/usr/bin/env python3
"""The dugout canoe: one redwood trunk, hollowed with an adze, bark left on the outside, a pointed bow and stern, two
thwarts to sit by and two paddles that rest along the gunwales.   python3 tools/dinos/canoe.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, skin, preview, ramp, hash2, noise

M = Model(256); M.hip = 8
root = M.bone('root', None, (0, 0, 0))
hull = M.bone('hull', root, (0, 0, 0))
# the round underside, the solid lower trunk (its top is the floor inside), the walls, and the ends
hull.box(-5, 0, -22, 10, 2, 44, 'bark').box(-8, 2, -24, 16, 5, 48, 'log').pair(5, 7, -24, 3, 5, 48, 'wall')
hull.box(-5, 7, -24, 10, 5, 2, 'end').box(-5, 7, 22, 10, 5, 2, 'end')
for s in (-1, 1):                                        # bow (s = -1, the front) and stern taper to a point
    z = -27 if s < 0 else 24
    hull.box(-6, 2, z, 12, 9, 3, 'bark').box(-4, 3, z - 2 if s < 0 else z + 3, 8, 8, 2, 'bark').box(-2, 4, z - 3 if s < 0 else z + 5, 4, 6, 1, 'cut')
hull.box(-5, 9, -9, 10, 1, 3, 'thwart').box(-5, 9, 10, 10, 1, 3, 'thwart')
def paddle(side):
    x = 6.5 if side == 'left' else -6.5
    p = M.bone(f'{side}_paddle', root, (x, 12, -3))
    p.box(-0.5, 0, -2, 1, 1, 18, 'shaft').box(-1.5, -0.5, 15, 3, 1, 6, 'blade').box(-1, 0, -4, 2, 1, 2, 'shaft')
paddle('left'); paddle('right')

BARK = [(52, 30, 22), (70, 40, 28), (90, 52, 34), (112, 66, 42), (132, 82, 52)]
WOOD = [(120, 82, 54), (142, 100, 66), (162, 118, 80), (180, 136, 94), (198, 154, 108)]
RING = [(96, 60, 40), (150, 106, 70), (176, 128, 88)]
def bark(bone, box, side, x, y, z, fine, n1, n2, up):
    """Deep fissures running along the trunk, ridges between them catching the light."""
    across = y if side in ('west', 'east') else x
    if side in ('front', 'back'): across = x
    ridge = hash2(np.floor(across / 2 + 300), np.floor(z / 9 + 300), 3); crack = (np.floor(across + 300) % 3 == 0) & (ridge > 0.35)
    return ramp(BARK, 2.4 + (ridge - 0.5) * 1.6 + (fine - 0.5) * 0.7 - crack * 1.8 + (side == 'top') * 0.4)
def carved(x, z, fine, seed=1):
    """Pale wood with the marks of the adze, scoop after scoop along the length."""
    scoop = (np.floor(z + 300) % 5 == 0) & (hash2(np.floor(x / 3 + 300), np.floor(z / 5 + 300), seed) > 0.3)
    return ramp(WOOD, 2.2 + (fine - 0.5) * 0.8 + (noise(x / 4 + 9, z / 6 + 9, seed) - 0.5) * 1.2 - scoop * 1.6)
def log(bone, box, side, x, y, z, fine, n1, n2, up):
    return carved(x, z, fine) if side == 'top' else bark(bone, box, side, x, y, z, fine, n1, n2, up)
def wall(bone, box, side, x, y, z, fine, n1, n2, up):
    inner = side == 'west'      # the face looking into the boat is carved (the right wall is the left one mirrored)
    if side == 'top': return ramp(RING, 1.6 + (fine - 0.5))
    return carved(y * 3, z, fine, 2) if inner else bark(bone, box, side, x, y, z, fine, n1, n2, up)
def end(bone, box, side, x, y, z, fine, n1, n2, up):
    inner = (side == 'back') if z.mean() < 0 else (side == 'front')
    if side == 'top': return ramp(RING, 1.6 + (fine - 0.5))
    return carved(x, y * 3, fine, 3) if inner else bark(bone, box, side, x, y, z, fine, n1, n2, up)
def cut(bone, box, side, x, y, z, fine, n1, n2, up):
    r = np.hypot(x, y - 7); return ramp(RING, 1 + (np.floor(r * 1.2) % 2) + (fine - 0.5) * 0.5)
def thwart(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(WOOD, 1.2 + (fine - 0.5) * 0.8 + (side == 'top') * 0.8 - (np.abs(x) > 4.2) * 1)
def shaft(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(WOOD, 1.6 + (fine - 0.5) * 0.8 + (side == 'top') * 0.6)
def blade(bone, box, side, x, y, z, fine, n1, n2, up):
    edge = (np.abs(x) > 1) | (z > box.z + box.d - 1); return ramp(WOOD, 2.6 + (fine - 0.5) * 0.6 - edge * 1.2 + (side == 'top') * 0.5)
MATS = {'bark': bark, 'log': log, 'wall': wall, 'end': end, 'cut': cut, 'thwart': thwart, 'shaft': shaft, 'blade': blade}
M.pack()
M.paint(skin([(90, 70, 50)] * 3, None, MATS))
M.save_texture('dugout_canoe'); M.save_java('CanoeGeometry', 'tools/dinos/canoe.py', public=True)
if len(sys.argv) > 1: preview(M, sys.argv[1], (9, (0, 6, 0)), (9, (0, 6, 0)), (14, (0, 8, -12)))
