#!/usr/bin/env python3
"""Triceratops: model, texture and preview.   python3 tools/dinos/triceratops.py [preview.png]"""
import math, sys
import numpy as np
from PIL import Image
from dinokit import Model, noise, hash2, ramp

M = Model(512)
# Leg lengths; TriceratopsModel.java uses the same numbers.
SHOULDER, F_UP, F_LOW = 30.0, 15.0, 13.0
HIP, B_UP, B_LOW = 35.0, 18.0, 16.0
FOOT = 4.0
root = M.bone('root', None, (0, 0, 0))

# ---- body ------------------------------------------------------------------------------------------------------
body = M.bone('body', root, (0, 32, 0), span=(-18, 18), along=0)
body.box(-16, -14, -14, 32, 28, 29).box(-14, -13, -25, 28, 27, 13).box(-14, -11, 13, 28, 25, 13)
body.box(-11, 12, -22, 22, 4, 44).box(-6, 15, -14, 12, 3, 30).box(-12, -18, -12, 24, 5, 27).box(-10, -15, -22, 20, 4, 11)
for k in range(4): body.pair(15, -9 + k % 2, -10 + k * 6, 2, 14 - k % 2, 4)
for x, y, z in ((5, 15, -17), (8, 15, -9), (7, 15, 2), (8, 15, 10), (5, 15, 17), (14, 8, 6), (14, 10, -5), (12, 12, 15)): body.pair(x, y, z, 2, 2, 2, 'knob')
neck = M.bone('neck', body, (0, 3, -23), (4, 0, 0), (-13, 12), -23)
neck.box(-11, -12, -8, 22, 19, 11).box(-8, -14, -8, 16, 4, 10)

# ---- saddle: hidden until someone puts it on; two seats, because there are two of you -----------------------------
saddle = M.bone('saddle', body, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-7, 17, -15, 14, 2, 30, 'blanket').box(-13, 14, -14, 26, 3, 27, 'blanket').pair(15, 0, -11, 3, 15, 17, 'blanket')
saddle.box(-4, 19, -15, 8, 4, 3, 'wood').box(-5, 19, -12, 10, 2, 10, 'leather').box(-5, 19, -2, 10, 3, 3, 'wood')
saddle.box(-5, 19, 1, 10, 2, 10, 'leather').box(-6, 19, 11, 12, 5, 2, 'wood').box(-10, 18, 14, 20, 4, 4, 'roll')
saddle.pair(2, 22, -16, 2, 4, 2, 'bone').pair(5, 22, 11, 2, 3, 2, 'bone')
saddle.pair(16, -14, -5, 2, 15, 4, 'strap').box(-18, -15, -5, 36, 2, 4, 'strap').box(-13, -19, -5, 26, 2, 4, 'strap')
saddle.pair(17, -5, -6, 2, 4, 6, 'bone')

# ---- head ------------------------------------------------------------------------------------------------------
head = M.bone('head', neck, (0, 1, -9), (16, 0, 0), (-9, 9), -33)
head.box(-8, -8, -11, 16, 16, 13).box(-6, -8, -20, 12, 14, 10).box(-4, 4, -20, 8, 4, 11)
head.box(-3, -7, -25, 6, 11, 6, 'beak').box(-2, -9, -26, 4, 6, 3, 'beak').box(-2, 2, -25, 4, 3, 5, 'beak')
head.pair(7, -10, -6, 4, 9, 6).pair(8, -13, -5, 3, 4, 4, 'horn')                                   # cheek spikes
head.box(-2, 6, -22, 4, 4, 5, 'horn').box(-1, 9, -23, 2, 4, 3, 'horn')                             # nose horn
head.pair(5, 5, -12, 5, 4, 8).pair(7.2, 0, -11, 1, 5, 5, 'socket').pair(7.6, 1.2, -10.2, 1, 3, 3, 'eye').pair(5.2, 0, -19, 1, 3, 4, 'nostril')
jaw = M.bone('jaw', head, (0, -6, -2), (0, 0, 0), (-9, 3), -33)
jaw.box(-5, -6, -16, 10, 6, 17).box(-2, -5, -21, 4, 4, 6, 'beak').box(-7, -5, -5, 14, 6, 7)
for side, s in (('left', 1), ('right', -1)):
    h1 = M.bone(f'{side}_horn', head, (6.0 * s, 7.5, -8), (-52, 9 * -s, 0), (0, 1), 0)
    h2 = M.bone(f'{side}_horn2', h1, (0, 0, -8.5), (15, 0, 0), (0, 1), 9)
    h3 = M.bone(f'{side}_horn3', h2, (0, 0, -9.5), (13, 0, 0), (0, 1), 18)
    if s > 0:
        h1.box(-2.5, -2.5, -9, 5, 5, 11, 'horn'); h2.box(-2, -2, -10, 4, 4, 11, 'horn'); h3.box(-1.5, -1.5, -7, 3, 3, 7, 'horn').box(-1, -1, -12, 2, 2, 6, 'horn')
        left = (h1, h2, h3)
    else:
        for a, b in zip(left, (h1, h2, h3)):
            for o in a.boxes:
                t = type(o)(-o.x - o.w, o.y, o.z, o.w, o.h, o.d, o.mat, o.grow, mirror=True); t.twin = o; b.boxes.append(t)
frill = M.bone('frill', head, (0, 4, 1), (-38, 0, 0), (-8, 24), 0)
frill.box(-15, -8, -1, 30, 11, 3, 'frill').box(-18, 2, -1.2, 36, 13, 3, 'frill').box(-15, 14, -1, 30, 6, 3, 'frill').box(-9, 19, -1.2, 18, 4, 3, 'frill')
frill.box(-2, -4, -2.4, 4, 24, 2, 'frill').box(-11, -8, 1, 22, 15, 4)
for x, y in ((17, 1), (17.5, 6), (17.5, 11), (14.5, 15.5), (11, 18.5), (6.5, 21.5), (14, -5)): frill.pair(x, y, -0.7, 3, 3, 2, 'horn')
frill.box(-1.5, 21.8, -0.7, 3, 3, 2, 'horn')

# ---- tail ------------------------------------------------------------------------------------------------------
parent, pivot = body, (0, 3, 24)
for k, (w, up, down, ln, tilt) in enumerate(((20, 9, 11, 13, -16), (14, 7, 8, 13, -8), (10, 5, 5, 12, 3), (6, 3, 3, 12, 7))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 2), 24 + k * 12)
    t.box(-w / 2, -down, -1, w, up + down, ln + 1)
    r = w // 2 + (w // 2) % 2; t.box(-r / 2, up - 1, 0, r, 3, ln - 1)
    if k < 3: t.box(-1, up + 1, 3, 2, 2, 2, 'knob').box(-1, up + 1, 8, 2, 2, 2, 'knob')
    parent, pivot = t, (0, 0, ln - 1)
t.box(-1.5, -1.5, 11, 3, 3, 5)

# ---- legs ------------------------------------------------------------------------------------------------------
def solve(height, upper, lower, z, knee):
    """Absolute angles of the two leg bones with the ankle z behind the joint; knee = -1 bends forward, 1 backward."""
    dy = height - FOOT; d = min(math.hypot(z, dy), upper + lower - 0.01)
    base = math.atan2(z, dy); a = base + knee * math.acos((upper ** 2 + d ** 2 - lower ** 2) / (2 * upper * d))
    return math.degrees(a), math.degrees(math.atan2(z - upper * math.sin(a), dy - upper * math.cos(a)))
def leg(name, x, y, z, up, low, rest, knee, boxes):
    a, b = solve(y, up, low, rest, knee)
    u = M.bone(f'left_{name}', root, (x, y, z), (a, 0, 0), (-up, 8), 0)
    l = M.bone(f'left_{name}_low', u, (0, -up, 0), (b - a, 0, 0), (-low, 3), 0)
    f = M.bone(f'left_{name}_foot', l, (0, -low, 0), (-b, 0, 0), (-4, 3), 0)
    for q in boxes[0]: u.box(*q)
    for q in boxes[1]: l.box(*q)
    f.box(-5, -4, -6, 10, 6, 11)
    for tx in (-5, -1.5, 2): f.box(tx, -4, -8, 3, 3, 3, 'nail')
    M.mirror(u, root)
leg('front', 11.7, SHOULDER, -18, F_UP, F_LOW, 0, 1, (((-5, -13, -6, 10, 22, 13), (-4, -17, -4, 8, 6, 9)), ((-4, -13, -4, 8, 14, 8), (-4.5, -5, -4.5, 9, 5, 9))))
leg('back', 11.3, HIP, 15, B_UP, B_LOW, 1, -1, (((-5, -14, -9, 11, 24, 18), (-4, -20, -6, 9, 8, 12)), ((-4, -16, -4, 8, 18, 9), (-4.5, -6, -4.5, 9, 5, 9))))

# ---- paint -----------------------------------------------------------------------------------------------------
HIDE = [(31, 32, 32), (44, 46, 43), (60, 63, 55), (79, 82, 69), (100, 102, 83), (123, 123, 99), (149, 145, 116), (176, 168, 136), (202, 192, 160)]
FRILL = [(58, 34, 30), (94, 48, 35), (136, 69, 40), (172, 98, 50), (201, 136, 74), (222, 176, 116)]
HORN = [(58, 48, 42), (92, 78, 64), (136, 119, 94), (182, 165, 132), (214, 200, 168), (234, 224, 198)]
BEAK = [(44, 39, 37), (64, 56, 50), (88, 77, 66), (116, 103, 86)]

LEATHER = [(52, 30, 20), (78, 46, 28), (106, 66, 38), (134, 88, 52), (160, 112, 70)]
WOOD = [(48, 34, 26), (72, 52, 36), (98, 72, 48), (122, 94, 64)]
WOOL = dict(dark=(24, 52, 66), mid=(33, 72, 88), light=(46, 94, 108), cream=(222, 208, 172), shade=(188, 170, 134), red=(158, 58, 40), deep=(116, 40, 32))

def woven(x, y, z, face, box, fine):
    """A striped blanket: teal, with a cream zigzag between red bands, and a cream fringe at the bottom of the side flaps."""
    run = np.floor(z + 60); across = np.floor(np.abs(x) if face in ('top', 'bottom', 'front', 'back') and box.w > 6 else 30 - y)
    out = np.where(fine[..., None] < 0.3, WOOL['dark'], np.where(fine[..., None] < 0.85, WOOL['mid'], WOOL['light']))
    band = across % 10; zig = np.abs(run % 6 - 3)
    for mask, a, b in (((band == 1) | (band == 8), 'red', 'deep'), (np.floor(band - 3) == np.floor(zig), 'cream', 'shade'), (np.floor(band - 4) == np.floor(zig), 'shade', 'shade')):
        out = np.where(mask[..., None], np.where(fine[..., None] < 0.7, WOOL[a], WOOL[b]), out)
    if face in ('west', 'east') and box.h > 8:
        low = y < box.y + 3; out = np.where((low & (run % 2 == 0))[..., None], WOOL['cream'], np.where(low[..., None], WOOL['shade'], out))
    return out

def painter(bone, box, face, local, world, i, j, cu, cv):
    x, y, z = local[..., 0], local[..., 1], local[..., 2]
    a, b = (z, y) if face in ('west', 'east') else (x, z) if face in ('top', 'bottom') else (x, y)
    salt = sum(map(ord, bone.name)); fine = hash2(np.floor(a + 500), np.floor(b + 500), salt)
    n1 = noise(a / 7 + 40, b / 7 + 40, 3 + salt); n2 = noise(a / 3 + 90, b / 3 + 90, 5 + salt)
    if box.mat == 'blanket': return woven(x, y, z, face, box, fine)
    if box.mat == 'roll':
        turns = ((np.abs(y - box.y - 2) + np.abs(z - box.z - 2)) if face in ('west', 'east') else np.abs(x)) ; tie = np.abs(np.abs(x) - 6) < 1
        out = ramp([WOOL['deep'], WOOL['red'], (182, 82, 54)], 0.6 + fine * 1.2 - (np.floor(turns) % 2) * 0.6 * (face in ('west', 'east')))
        return np.where((tie & (face not in ('west', 'east')))[..., None], LEATHER[0], out)
    if box.mat in ('leather', 'strap'):
        edge = (i == 0) | (i == cu - 1) | (j == 0) | (j == cv - 1); stitch = ((i == 1) | (i == cu - 2) | (j == 1) | (j == cv - 2)) & ((i + j) % 2 == 0) & (box.mat == 'leather') & (cv > 4)
        v = (2.5 if box.mat == 'leather' else 1.3) + (fine - 0.5) * 0.9 + (n1 - 0.5) - edge * 1.1
        return np.where(stitch[..., None], (206, 178, 128), ramp(LEATHER, v))
    if box.mat == 'wood': return ramp(WOOD, 1.7 + (n2 - 0.5) * 1.6 + (hash2(np.floor(y), np.floor(z) if face in ('west', 'east') else 0, salt) - 0.5) - (j == cv - 1) * 0.7 + (face == 'top') * 0.6)
    if box.mat == 'bone': return ramp(HORN, 3.4 + (fine - 0.5) * 1.2 - (j == cv - 1) * 0.9)
    if box.mat == 'eye':
        c = ramp([(18, 14, 12), (150, 78, 28), (214, 138, 48)], np.where(b > box.y + 1.9, 2, 1))
        if face in ('west', 'east'): c[(np.abs(a - box.z - 1.5) < 0.6) & (b < box.y + 2)] = (14, 10, 10)
        return c
    if box.mat == 'socket': return ramp(HIDE, 0.6 + fine)
    if box.mat == 'nostril': return ramp(HIDE, fine * 0.8)
    if box.mat == 'beak': return ramp(BEAK, 1.0 + 1.6 * np.clip((y - box.y) / box.h, 0, 1) + (fine - 0.5) * 1.2 - ((b + 300) % 4 < 1) * 0.5)
    if box.mat == 'knob': return ramp(HIDE, 4.6 + fine * 1.4 - 1.5 * (face == 'bottom'))
    if box.mat == 'nail': return ramp(HORN, 1.2 + 1.4 * np.clip((y - box.y) / box.h, 0, 1) + fine * 0.8)
    if box.mat == 'horn':
        if 'horn' in bone.name:                                        # long horns: dark root, pale shaft, dark tip
            d = bone.along - z
            return ramp(HORN, np.interp(d, (-1, 4, 11, 22, 29), (1.6, 3.2, 4.4, 3.6, 0.8)) + (fine - 0.5) * 0.9 - ((np.floor(d) % 3) < 1) * 0.45)
        return ramp(HORN, 2.3 + 1.7 * np.clip((y - box.y) / box.h, 0, 1) + (fine - 0.5))
    if box.mat == 'frill':
        # a bright fan with a dark rim, rays from the skull and two pale eye spots
        ax = np.abs(x); r = np.hypot(x, (y + 4) * 0.9); ang = np.arctan2(ax, y + 9)
        v = 3.0 + (n1 - 0.5) * 1.3 + (fine - 0.5) * 0.7
        v = v - 1.1 * (np.sin(ang * 13) > 0.45) * np.clip((r - 7) / 5, 0, 1)
        edge = np.minimum(19 - ax - np.clip(y - 13, 0, 9) * 0.95, 24 - y); v = np.where(edge < 3.2, 0.7 + fine * 0.8, v)
        spot = np.hypot(ax - 10.5, (y - 9) * 1.1)
        v = np.where(spot + n2 * 2.2 < 5.0, 0.6 + fine * 0.7, v); v = np.where(spot + n2 * 1.5 < 2.4, 3.6 + fine, v)
        if z.mean() > 0.8 and face == 'back': return ramp(HIDE, 3.0 + (n1 - 0.5) * 2 + (fine - 0.5))
        return ramp(FRILL, v)
    lo, hi = bone.span; t = np.clip((y - lo) / (hi - lo), 0, 1); along = bone.along + z
    row = np.floor((b + 300) / 2); off = (row % 2) * 1.5; cell = np.floor((a + 300 + off) / 3)
    scale = hash2(cell, row, salt + 7) - 0.5; gap = ((b + 300) % 2 < 1) & ((a + 300 + off) % 3 < 1)
    if any(k in bone.name for k in ('front', 'back')):
        v = np.interp(24 - world[..., 1], (0, 6, 16, 30), (3.0, 3.9, 4.6, 4.2)) + (1.2 if face == 'west' else 0) - 1.1 * (np.sin((world[..., 1] / 8 + n1) * 6.28) > 0.72) * (face != 'west')
        if 'foot' in bone.name: v = v - 0.5
    else:
        tt = t + (n1 - 0.5) * 0.24 + (n2 - 0.5) * 0.08
        v = np.interp(tt, (0, 0.14, 0.3, 0.6, 0.9, 1), (7.3, 6.8, 5.5, 4.4, 3.1, 2.6))
        if face == 'bottom': v = np.maximum(v, 6.2)
        if face == 'top': v = np.minimum(v, 3.1)
        # broad broken saddles across the back, unlike the thin stripes of the hunter
        wave = np.sin((along / 19 + (n1 - 0.5) * 0.5) * 2 * np.pi); reach = np.interp(t, (0.35, 0.6, 1), (1.3, 0.55, -0.1))
        v = v - 1.5 * np.clip((wave - reach) * 3.5, 0, 1) * (0.35 if bone.name in ('head', 'jaw') else 1)
        v = v - 0.8 * ((n2 > 0.72) & (t > 0.35))
    v = v + scale * 0.9 - gap * 0.5 + (n2 - 0.5) * 0.6
    if bone.name == 'head':                                            # rust mask that ties the face to the frill
        mask = (y > 1.5 + n2 * 2) & (z < -2) & (face != 'bottom')
        v = np.where(y < -6.6, v - 1.3, v)
        out = ramp(HIDE, v); out[mask] = ramp(FRILL, 1.2 + scale + n1 * 1.2)[mask]; return out
    if face in ('west', 'east', 'front', 'back') and cv > 5: v = v + 0.45 * (j == 0) - 0.5 * (j == cv - 1)
    return ramp(HIDE, v)

M.pack(); M.paint(painter); M.save_texture('triceratops'); M.save_cloth('triceratops', [WOOL[k] for k in ('dark', 'mid', 'light')]); M.save_java('TriceratopsGeometry', 'tools/dinos/triceratops.py')
if len(sys.argv) > 1:
    out = Image.new('RGB', (1500, 1240))
    out.paste(M.render(90, 0, 8.6, (1500, 620), (0, 32, -2)), (0, 0))
    out.paste(M.render(35, 14, 8.4, (760, 620), (0, 32, -14)), (0, 620))
    out.paste(M.render(48, 8, 12, (740, 620), (0, 38, -46)), (760, 620))
    out.save(sys.argv[1])
