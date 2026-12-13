#!/usr/bin/env python3
"""Pteranodon: model, texture and preview.   python3 tools/dinos/pteranodon.py [preview.png]"""
import sys
import numpy as np
from dinokit import Model, skin, eye, ramp
from PIL import Image

M = Model(256); M.hip = 14
root = M.bone('root', None, (0, 0, 0))
body = M.bone('body', root, (0, 14, 0), span=(-6, 6), along=0)
body.box(-5, -5, -9, 10, 11, 12).box(-4, -4, 2, 8, 8, 9).box(-3, 5, -7, 6, 2, 12).box(-3, -6, -7, 6, 2, 8)
neck = M.bone('neck', body, (0, 2, -8), (-16, 0, 0), (-4, 4), -8); neck.box(-2.5, -4, -8, 5, 7, 10)
neck2 = M.bone('neck2', neck, (0, 0, -7), (-8, 0, 0), (-3, 3), -16); neck2.box(-2, -3, -7, 4, 6, 9)
head = M.bone('head', neck2, (0, 1, -6), (24, 0, 0), (-3, 4), -23)
head.box(-2.5, -3, -6, 5, 7, 7).box(-2, -2, -12, 4, 5, 7).box(-1.5, -2, -19, 3, 4, 8, 'bill').box(-1, -2, -26, 2, 3, 8, 'bill').box(-0.5, -2, -31, 1, 2, 6, 'bill')
head.pair(1.9, 0, -5, 1, 3, 3, 'socket').pair(2.2, 1, -4.5, 1, 2, 2, 'eye')
crest = M.bone('crest', head, (0, 3, -3), (-30, 0, 0), (-2, 4), 0); crest.box(-1, -1, -3, 2, 5, 10, 'crest').box(-0.5, 0, 6, 1, 4, 8, 'crest').box(-0.5, 1, 13, 1, 2, 6, 'crest')
jaw = M.bone('jaw', head, (0, -2, -3), (2, 0, 0), (-2, 1), -23); jaw.box(-1.5, -2, -13, 3, 2, 14, 'bill').box(-1, -1.5, -25, 2, 1, 13, 'bill')
tail = M.bone('tail', body, (0, 1, 10), (4, 0, 0), (-2, 2), 10); tail.box(-1, -1, 0, 2, 2, 6)
# Wings: arm, forearm and the endless finger. The skin hangs behind the bones and is one pixel thick.
w1 = M.bone('left_wing', body, (4, 4, -5), (0, 0, 0), (-1, 1), 0)
w1.box(0, -1.5, -2, 14, 3, 3, 'bone').box(0, -0.5, 0, 14, 1, 17, 'web')
w2 = M.bone('left_wing2', w1, (14, 0, 0), (0, 0, 0), (-1, 1), 14)
w2.box(0, -1, -2, 18, 2, 3, 'bone').box(0, -0.5, 0, 18, 1, 16, 'web').box(15, -2, -5, 1, 1, 4, 'claw').box(17, -2, -5, 1, 1, 4, 'claw')
w3 = M.bone('left_wing3', w2, (18, 0, 0), (0, 0, 0), (-1, 1), 32)
w3.box(0, -1, -2, 16, 2, 2, 'bone').box(0, -0.5, -0.5, 16, 1, 13, 'web')
w4 = M.bone('left_wing4', w3, (16, 0, 0), (0, 0, 0), (-1, 1), 48)
w4.box(0, -0.5, -2, 14, 1, 2, 'bone').box(0, -0.5, -0.5, 8, 1, 9, 'web').box(8, -0.5, -0.5, 6, 1, 5, 'web')
M.mirror(w1, body)
leg = M.bone('left_leg', body, (3, -1, 8), (62, 0, 0), (-9, 1), 0); leg.box(-1.5, -7, -1.5, 3, 8, 3)
shin = M.bone('left_shin', leg, (0, -6, 0), (14, 0, 0), (-9, 1), 0); shin.box(-1, -9, -1, 2, 10, 2)
foot = M.bone('left_foot', shin, (0, -9, 0), (10, 0, 0), (-4, 1), 0); foot.box(-1.5, -4, -1, 3, 4, 1, 'claw')
M.mirror(leg, body)

HIDE = [(52, 46, 44), (72, 62, 56), (96, 82, 70), (122, 105, 87), (148, 130, 107), (172, 154, 129), (194, 178, 153), (214, 200, 177), (230, 219, 200)]
WEB = [(66, 44, 36), (92, 60, 46), (120, 80, 58), (146, 102, 74), (170, 126, 94), (190, 150, 116)]
CREST = [(120, 34, 24), (164, 52, 30), (204, 84, 40), (230, 134, 66)]
def web(bone, box, side, x, y, z, fine, n1, n2, up):
    """Warm skin with long fibres, darker towards the trailing edge and paler where the light comes through."""
    far = np.clip((z - box.z) / 17, 0, 1); reach = bone.along + np.abs(x)
    v = 3.7 - far * 1.5 - reach / 62 * 1.3 + (n1 - 0.5) * 0.9 + (fine - 0.5) * 0.5 - 0.9 * ((np.floor(z + reach * 0.35) % 4) < 1) * (far > 0.12)
    v = np.where(z > box.z + box.d - 1.2, v - 1.0, v)
    return ramp(WEB, v + (0.7 if side == 'bottom' else 0))
def bone_(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(HIDE, 2.2 + up * 1.2 + (fine - 0.5) - 1.4 * (n2 > 0.7))
def crest_(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(CREST, 0.6 + (z + 3) / 22 * 2.3 + (fine - 0.5) * 0.8)
def bill(bone, box, side, x, y, z, fine, n1, n2, up): return ramp([(86, 66, 44), (134, 104, 62), (178, 144, 88), (206, 176, 116)], np.interp(z, (-31, -20, -6), (0.4, 1.6, 2.5)) + up * 0.5 + (fine - 0.5) * 0.7)
M.pack()
M.paint(skin(HIDE, lambda t, along, n1, n2, x: -1.1 * (n2 > 0.66) * (t > 0.5), {'eye': eye(((190, 110, 30), (240, 190, 80))), 'socket': [(34, 28, 26), (48, 40, 36)], 'web': web, 'bone': bone_, 'crest': crest_, 'bill': bill,
    'claw': [(44, 38, 34), (70, 60, 52)]}))
M.save_texture('pteranodon'); M.save_java('PteranodonGeometry', 'tools/dinos/pteranodon.py')
if len(sys.argv) > 1:
    out = Image.new('RGB', (1500, 1240))
    out.paste(M.render(0, 88, 10, (1500, 620), (0, 14, 0)), (0, 0)); out.paste(M.render(35, 24, 6.5, (760, 620), (0, 14, 0)), (0, 620)); out.paste(M.render(60, 4, 13, (740, 620), (0, 18, -20)), (760, 620)); out.save(sys.argv[1])
