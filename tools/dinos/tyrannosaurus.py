#!/usr/bin/env python3
"""Tyrannosaurus: model, texture and preview.   python3 tools/dinos/tyrannosaurus.py [preview.png]"""
import math, sys
import numpy as np
from PIL import Image
from dinokit import Model, noise, hash2, ramp
import saddlery

M = Model(512)
HIP, THIGH, SHIN, META, FOOT = 63.0, 25.0, 24.0, 18.0, 5.0     # leg lengths; TyrannosaurusModel.java uses the same numbers
root = M.bone('root', None, (0, 0, 0))

# ---- body ------------------------------------------------------------------------------------------------------
hips = M.bone('hips', root, (0, HIP, 6), span=(-16, 13), along=0)
hips.box(-11, -15, -9, 22, 25, 22).box(-8, 8, -10, 16, 5, 23).box(-7, -18, -4, 14, 5, 14)
torso = M.bone('torso', hips, (0, 2, -6), (3, 0, 0), (-22, 13), -6)
torso.box(-13, -19, -25, 26, 28, 26).box(-9, 7, -25, 18, 6, 27).box(-10, -22, -23, 20, 5, 22).box(-4, 12, -23, 8, 2, 24)
for k in range(4): torso.pair(12, -14 + k % 2, -22 + k * 6, 2, 15 - k, 3)                       # ribs under the skin
chest = M.bone('chest', torso, (0, 0, -24), (-6, 0, 0), (-21, 13), -30)
chest.box(-12, -18, -13, 24, 26, 16).box(-8, 6, -13, 16, 6, 16).box(-9, -21, -10, 18, 5, 13).box(-4, 11, -12, 8, 2, 14).pair(10, -13, -10, 3, 12, 10)
neck = M.bone('neck', chest, (0, 1, -10), (-34, 0, 0), (-15, 13), -40)
neck.box(-9, -11, -15, 18, 21, 19).box(-6, 8, -14, 12, 5, 17).box(-6, -14, -13, 12, 5, 15).box(-3, 12, -12, 6, 2, 13).pair(8, -6, -12, 2, 11, 4).pair(8, -7, -5, 2, 12, 4)
neck2 = M.bone('neck2', neck, (0, 1, -13), (-6, 0, 0), (-13, 12), -53)
neck2.box(-8, -10, -13, 16, 19, 16).box(-5, 7, -12, 10, 5, 14).box(-5, -13, -11, 10, 5, 13).box(-3, 11, -11, 6, 2, 11).pair(7, -7, -9, 2, 10, 4)

# ---- head ------------------------------------------------------------------------------------------------------
head = M.bone('head', neck2, (0, 3, -11), (38, 0, 0), (-6, 12), -64)
head.box(-10, -5, -13, 20, 15, 15).box(-8, 9, -11, 16, 3, 12)                                     # wide back of the skull
head.box(-7, -4, -24, 14, 13, 12).box(-6, -4, -35, 12, 11, 12).box(-5, -4, -38, 10, 9, 4)          # snout in three steps
head.box(-4, 8, -22, 8, 2, 10).box(-3, 6, -34, 6, 2, 13).box(-2, 9, -20, 4, 2, 4, 'rust').box(-2, 8, -28, 4, 1, 4, 'rust').box(-2, 8, -33, 3, 1, 3, 'rust')
head.pair(6, 6.6, -16, 5, 4, 8, 'rust').pair(7, 10, -12, 3, 3, 4, 'rust').pair(9, -6, -8, 2, 8, 9)     # brow horns, jaw muscle
head.pair(7, 3, -15, 3, 5, 5, 'socket').pair(8, 4.6, -14.6, 2, 2, 3, 'eye', 0.2)
head.pair(6, -3, -22, 2, 3, 9).pair(5.2, 3.2, -37.2, 1, 2, 3, 'nostril')
head.box(-5, -5, -36, 10, 1, 24, 'mouth')
for k, n in enumerate((3, 4, 3, 5, 4, 3, 3, 2, 2)): head.pair(5.2 if k < 5 else 6.0, -4 - n, -36.5 + k * 2.6, 1, n, 2, 'tooth')
for x in (-3.5, -1.2): head.pair(abs(x) - 0.5, -7, -38, 1, 3, 1, 'tooth')
jaw = M.bone('jaw', head, (0, -4, -3), (11, 0, 0), (-8, 1), -64)
jaw.box(-9, -6, -8, 18, 6, 11).box(-6, -6, -20, 12, 5, 13).box(-5, -5, -32, 10, 4, 13).box(-4, -7, -31, 8, 3, 10).box(-4, -1.6, -30, 8, 1, 24, 'mouth')
jaw.box(-3, -1, -26, 6, 1, 19, 'tongue').box(-5, -9, -16, 10, 4, 18)
for k, n in enumerate((3, 2, 3, 3, 2, 2, 2)): jaw.pair(3.8 if k < 4 else 4.8, -1, -31.5 + k * 2.6, 1, n, 2, 'tooth')
jaw.pair(0.8, -1, -32, 1, 2, 1, 'tooth')

# ---- tail ------------------------------------------------------------------------------------------------------
parent, pivot, tilt = hips, (0, 1, 11), 4
for k, (w, up, down, ln) in enumerate(((19, 10, 13, 20), (15, 8, 10, 20), (11, 6, 7, 20), (8, 4, 5, 20), (5, 3, 2, 17))):
    t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 2), 18 + k * 19)
    t.box(-w / 2, -down, -1, w, up + down, ln + 1)
    ridge = max(2, round(w * 0.55)); ridge += (ridge - w) % 2
    t.box(-ridge / 2, up - 1, 0, ridge, 3, ln - 1)
    if k < 3: t.box(-ridge / 2, -down - 2, 0, ridge, 3, ln - 1)
    parent, pivot, tilt = t, (0, 0, ln - 1), (-3, -4, -3, -2)[min(k, 3)]
parent.box(-1.5, -1, 15, 3, 3, 10).box(-1, -0.5, 24, 2, 2, 6)
# small osteoderms down the spine
def spikes(bone, y, zs, big=False):
    for k, z in enumerate(zs): bone.box(-1, y - 1, z, 2, 3 + (big and k % 2 == 0), 3, 'rust')
spikes(neck2, 13, (-9, -4)); spikes(neck, 14, (-11, -6, -1), True); spikes(chest, 13, (-10, -4), True); spikes(torso, 14, (-21, -15, -9, -3), True); spikes(hips, 13, (-7, -1, 5), True)
for k, name in enumerate(('tail1', 'tail2', 'tail3', 'tail4')):
    t = next(b for b in M.bones if b.name == name); spikes(t, (12, 10, 8, 6)[k], (2, 8, 14))

# ---- saddle: hidden until someone puts it on -------------------------------------------------------------------
saddle = M.bone('saddle', torso, (0, 0, 0), (0, 0, 0), (0, 1), 0)
saddle.box(-10, 11, -24, 20, 3, 25, 'blanket').box(-14, 7, -23, 28, 3, 24, 'blanket').pair(14, -7, -22, 2, 15, 22, 'blanket')
saddle.box(-4, 14, -25, 8, 6, 4, 'wood').box(-6, 14, -21, 12, 4, 9, 'leather').box(-6, 14, -12, 12, 7, 3, 'wood')
saddle.box(-6, 14, -9, 12, 4, 9, 'leather').box(-7, 14, 0, 14, 7, 2, 'wood')
saddle.pair(2, 19, -26, 2, 5, 2, 'bone').pair(4, 20, -12, 2, 3, 2, 'bone').pair(5, 20, 0, 2, 5, 2, 'bone')
saddle.pair(15, -21, -15, 2, 24, 4, 'strap').box(-17, -23, -15, 34, 2, 4, 'strap').pair(16, -9, -16, 2, 4, 6, 'bone')

# ---- arms ------------------------------------------------------------------------------------------------------
arm = M.bone('left_arm', chest, (11, -13, -8), (38, 0, -8), (-9, 3), 0); arm.box(-2, -9, -3, 5, 11, 6)
fore = M.bone('left_forearm', arm, (0.5, -8, 0), (-78, 0, 0), (-8, 1), 0); fore.box(-1.5, -7, -1.5, 3, 8, 3).box(-2, -9, -2, 4, 3, 4)
for x in (-2, 1): fore.box(x, -12, -2.5, 1, 4, 2, 'claw')
M.mirror(arm, chest)

# ---- legs ------------------------------------------------------------------------------------------------------
def leg_angles(dz, foot_y, meta_abs):
    """Two-bone solve: foot joint at (dz back, foot_y up); returns the absolute angle of thigh, shin, metatarsal."""
    ax, ay = dz - META * math.sin(meta_abs), foot_y + META * math.cos(meta_abs)      # ankle
    dx, dy = ax, HIP - ay; dist = min(math.hypot(dx, dy), THIGH + SHIN - 0.01)
    base = math.atan2(dx, dy); knee = math.acos((THIGH ** 2 + dist ** 2 - SHIN ** 2) / (2 * THIGH * dist))
    thigh = base - knee
    kx, ky = THIGH * math.sin(thigh), HIP - THIGH * math.cos(thigh)
    return thigh, math.atan2(ax - kx, ky - ay), meta_abs
a, b, c = (math.degrees(v) for v in leg_angles(0.0, FOOT, math.radians(-20)))
thigh = M.bone('left_thigh', root, (12.5, HIP, 8), (a, 0, 0), (-27, 8), 8)
thigh.box(-5, -21, -11, 11, 29, 21).box(-6, -14, -8, 13, 20, 16).box(-4, -28, -9, 9, 9, 13).box(-4, -10, 8, 9, 15, 5)
shin = M.bone('left_shin', thigh, (0.5, -THIGH, 0), (b - a, 0, 0), (-27, 3), 8)
shin.box(-5, -13, -6, 10, 16, 12).box(-4, -25, -4, 8, 14, 9).box(-4, -13, 4, 8, 12, 4)
meta = M.bone('left_meta', shin, (0, -SHIN, 0), (c - b, 0, 0), (-19, 3), 8)
meta.box(-4, -18, -4, 8, 20, 8).box(-3, -3, 2, 6, 6, 4).box(-3, -17, -5, 6, 13, 2)
foot = M.bone('left_foot', meta, (0, -META, 0), (-c, 0, 0), (-5, 3), 8)
foot.box(-5, -5, -6, 10, 7, 11)
for x, z, turn in ((-6.5, -14, 0), (-2, -17, 0), (2.5, -14, 0)):
    foot.box(x, -5, z, 4, 4, 11).box(x + 0.5, -4, z + 4, 3, 4, 4).box(x + 1, -5, z - 4, 2, 3, 5, 'claw')
foot.box(-1.5, -4, 4, 3, 4, 4).box(-1, -5, 7, 2, 2, 3, 'claw')
M.mirror(thigh, root)

# ---- paint -----------------------------------------------------------------------------------------------------
HIDE = [(30, 23, 24), (44, 32, 29), (61, 43, 34), (82, 57, 41), (105, 74, 50), (129, 95, 64), (156, 121, 84), (181, 149, 109), (203, 176, 136)]
RUST = [(52, 26, 24), (78, 34, 27), (108, 45, 32), (138, 62, 40), (166, 86, 54)]
BONE = [(112, 96, 72), (160, 142, 110), (204, 190, 156), (232, 222, 194)]
CLAW = [(24, 21, 23), (38, 33, 33), (58, 50, 47), (84, 73, 64)]
FLESH = [(72, 24, 30), (104, 36, 42), (138, 54, 58), (170, 80, 80)]
LIMB = ('thigh', 'shin', 'meta', 'foot', 'arm')

def teeth(run, across):
    row = across % 12; jaw = np.abs(run % 8 - 4) >= row
    return np.where((row < 5) & jaw, 1, np.where((row == 6) | (row == 8), 2, 0))
GROUND = [(34, 30, 34), (44, 39, 42), (56, 50, 51)]
SADDLE = saddlery.mats(GROUND, [(206, 188, 150), (230, 214, 178)], [(126, 36, 30), (158, 50, 38)], teeth)

def painter(bone, box, face, local, world, i, j, cu, cv):
    x, y, z = local[..., 0], local[..., 1], local[..., 2]
    # two surface coordinates for this face, so noise sits flat on it
    a, b = (z, y) if face in ('west', 'east') else (x, z) if face in ('top', 'bottom') else (x, y)
    salt = sum(map(ord, bone.name))
    fine = hash2(np.floor(a * 1.0 + 500), np.floor(b * 1.0 + 500), salt)
    if box.mat in SADDLE:
        up = np.clip((y - box.y) / max(box.h, 1), 0, 1); n1 = noise(a / 7 + 40, b / 7 + 40, 3 + salt); n2 = noise(a / 3 + 90, b / 3 + 90, 5 + salt); mat = SADDLE[box.mat]
        return mat(bone, box, face, x, y, z, fine, n1, n2, up) if callable(mat) else ramp(mat, 0.6 + (len(mat) - 2) * up + (fine - 0.5) * 1.1)
    if box.mat == 'eye':
        c = ramp([(20, 14, 12), (196, 120, 24), (246, 190, 58)], np.where(b > box.y + 1.0, 2, 1))
        if face in ('west', 'east'): c[np.abs(a - (box.z + 1.5)) < 0.6] = (14, 10, 10)
        return c
    if box.mat == 'socket': return ramp(HIDE, 0.3 + fine)
    if box.mat == 'nostril': return ramp(HIDE, 0 * fine)
    if box.mat == 'mouth': return ramp(FLESH, 0.7 + fine * 1.2 + (np.floor(z / 2) % 2) * 0.5)
    if box.mat == 'tongue': return ramp(FLESH, 2.0 + fine * 0.9 - (np.abs(x) < 0.6))
    if box.mat == 'tooth':
        root_end = (y - box.y) / box.h if bone.name == 'head' else 1 - (y - box.y) / box.h
        return ramp(BONE, 2.9 - 2.2 * np.clip(root_end - 0.35, 0, 1) * (face not in ('top', 'bottom')) + fine * 0.3)
    if box.mat == 'claw':
        return ramp(CLAW, 0.6 + 1.9 * np.clip((z - box.z) / box.d if box.d > box.h else (y - box.y) / box.h, 0, 1) + fine * 0.6)
    if box.mat == 'rust':
        return ramp(RUST, 1.0 + 2.2 * np.clip((y - box.y) / box.h, 0, 1) + (fine - 0.5) * 1.5)
    lo, hi = bone.span; t = np.clip((y - lo) / (hi - lo), 0, 1)
    limb = any(k in bone.name for k in LIMB)
    along = bone.along + z
    n1 = noise(a / 7 + 40, b / 7 + 40, 3 + salt); n2 = noise(a / 3 + 90, b / 3 + 90, 5 + salt)
    # overlapping scales: staggered 3x2 cells, each a touch lighter or darker, with a shadow under it
    row = np.floor((b + 300) / 2); cell = np.floor((a + 300 + (row % 2) * 1.5) / 3)
    scale = hash2(cell, row, salt + 7) - 0.5; gap = ((b + 300) % 2 < 1) & ((a + 300 + (row % 2) * 1.5) % 3 < 1)
    if limb:
        inner = (x < 0) & (face == 'west')
        v = np.interp(world[..., 1], (-60, -40, -20, 10, 24), (3.2, 4.1, 4.7, 3.7, 2.9)) + (1.4 if face == 'west' else 0)
        phase = world[..., 1] / 11 + (n1 - 0.5) * 1.5 + world[..., 2] * 0.03
        stripe = np.clip((np.sin(phase * 2 * np.pi) - 0.45) * 4, 0, 1) * (0.35 if face == 'west' else 1) * (0.5 if 'arm' in bone.name else 1)
        if 'meta' in bone.name or 'foot' in bone.name: stripe = stripe * 0.45
    else:
        # dark back, tan flank, pale underside with a ragged border
        tt = t + (n1 - 0.5) * 0.22 + (n2 - 0.5) * 0.08
        v = np.interp(tt, (0, 0.16, 0.30, 0.55, 0.85, 1.0), (7.6, 7.0, 5.5, 4.3, 3.1, 2.4))
        if face == 'bottom': v = np.maximum(v, 6.4)
        if face == 'top': v = np.minimum(v, 3.2)
        # wedge stripes hang from the spine and thin out down the flank
        period = 15.0 if 'tail' not in bone.name else 11.0
        wave = np.sin((along / period + (n1 - 0.5) * 0.35 + (1 - t) * 0.22) * 2 * np.pi)
        reach = np.interp(t, (0.22, 0.45, 1.0), (1.2, 0.62, -0.15)) + (noise(along / period + 9, along * 0 + 1, 21) - 0.5) * 0.5
        stripe = np.clip((wave - reach) * 4, 0, 1)
        if bone.name in ('head', 'jaw'): stripe = stripe * np.clip((z + 16) / 12, 0, 1) * 0.8
        if 'tail' in bone.name: v = v - 0.35 * (int(bone.name[-1]) - 1) * 0.8
    v = v - stripe * 1.9 + scale * 0.85 - gap * 0.5 + (n2 - 0.5) * 0.6
    if bone.name == 'head':
        v = v - 0.7 * ((y > 2) & (z < -14)) + 0.5 * (y < -2)
        v = np.where((y < -2.9) & (face != 'top'), v - 1.2, v)                                      # dark lip line
        v = np.where((face in ('west', 'east')) & (np.abs(z + 14) < 3.5) & (y > 2) & (y < 8), v - 1.4, v)     # shadow round the eye
    if bone.name == 'jaw' and face == 'top': return ramp(FLESH, 0.8 + fine)
    if face in ('west', 'east', 'front', 'back') and cv > 5:
        v = v + 0.45 * (j == 0) - 0.5 * (j == cv - 1)
    return ramp(HIDE, v)

M.pack(); M.paint(painter); M.save_texture('tyrannosaurus'); M.save_cloth('tyrannosaurus', GROUND); M.save_java('TyrannosaurusGeometry', 'tools/dinos/tyrannosaurus.py')
if len(sys.argv) > 1:
    out = Image.new('RGB', (1500, 1240))
    out.paste(M.render(90, 0, 6.2, (1500, 620), (0, 50, 12)), (0, 0))
    out.paste(M.render(35, 14, 6.0, (760, 620), (0, 50, -20)), (0, 620))
    out.paste(M.render(52, 4, 13, (740, 620), (0, 78, -62)), (760, 620))
    out.save(sys.argv[1])
