"""The parts the middle-sized hunters share. Bone names match TyrannosaurusModel.java, which moves them all."""
import math
from dinokit import Model

def body(M, HIP, THIGH, SHIN, META, FOOT, k, slim=1.0, tail=((15, 8, 10, 17), (11, 6, 8, 17), (8, 5, 5, 17), (6, 3, 3, 17), (4, 2, 2, 16)), neck_up=-34):
    """k = size against the T. rex, slim = width on top of that. Returns the bones by name."""
    M.hip = HIP; R = lambda v: round(v * k); W = lambda v: max(2, 2 * round(v * k * slim / 2))
    def mid(bone, w, y, z, h, d, *mat): bone.box(-W(w) / 2, R(y), R(z), W(w), max(1, R(h)), max(1, R(d)), *mat)
    b = {}; root = b['root'] = M.bone('root', None, (0, 0, 0))
    hips = b['hips'] = M.bone('hips', root, (0, HIP, 4), span=(R(-16), R(12)), along=0)
    mid(hips, 21, -14, -9, 23, 22); mid(hips, 14, 8, -10, 5, 23); mid(hips, 13, -18, -4, 6, 14)
    torso = b['torso'] = M.bone('torso', hips, (0, R(2), R(-6)), (3, 0, 0), (R(-21), R(12)), R(-6))
    mid(torso, 24, -18, -25, 26, 26); mid(torso, 16, 7, -25, 5, 27); mid(torso, 18, -22, -23, 6, 22)
    chest = b['chest'] = M.bone('chest', torso, (0, 0, R(-24)), (-6, 0, 0), (R(-20), R(12)), R(-30))
    mid(chest, 21, -17, -13, 24, 16); mid(chest, 14, 6, -13, 5, 16); mid(chest, 15, -20, -10, 5, 13)
    neck = b['neck'] = M.bone('neck', chest, (0, R(1), R(-10)), (neck_up, 0, 0), (R(-13), R(11)), R(-40))
    mid(neck, 15, -10, -17, 18, 21); mid(neck, 10, 7, -16, 4, 19)
    neck2 = b['neck2'] = M.bone('neck2', neck, (0, R(1), R(-15)), (-6, 0, 0), (R(-11), R(10)), R(-55))
    mid(neck2, 12, -9, -14, 16, 17); mid(neck2, 8, 6, -13, 4, 15)
    parent, pivot, tilt, along = hips, (0, R(1), R(11)), 4, R(16)
    for n, (w, up, down, ln) in enumerate(tail):
        t = b[f'tail{n + 1}'] = M.bone(f'tail{n + 1}', parent, pivot, (tilt, 0, 0), (-down, up + 2), along)
        t.box(-w / 2, -down, -1, w, up + down, ln + 1)
        if n < 4: r = max(2, 2 * round(w * 0.28)); t.box(-r / 2, up - 1, 0, r, 2, ln - 1)
        parent, pivot, tilt, along = t, (0, 0, ln - 1), (-3, -4, -3, -2)[min(n, 3)], along + ln
    def angles(dz, foot_y, meta_abs):
        ax, ay = dz - META * math.sin(meta_abs), foot_y + META * math.cos(meta_abs); dx, dy = ax, HIP - ay
        dist = min(math.hypot(dx, dy), THIGH + SHIN - 0.01); knee = math.acos((THIGH ** 2 + dist ** 2 - SHIN ** 2) / (2 * THIGH * dist)); thigh = math.atan2(dx, dy) - knee
        return thigh, math.atan2(ax - THIGH * math.sin(thigh), HIP - THIGH * math.cos(thigh) - ay), meta_abs
    a, c, e = (math.degrees(v) for v in angles(0.0, FOOT, math.radians(-20)))
    thigh = M.bone('left_thigh', root, (R(12 * slim), HIP, 6), (a, 0, 0), (-THIGH, 6), 6)
    thigh.box(-R(5), R(-21), R(-11), R(10), R(29), R(20)).box(-R(5) - 1, R(-13), R(-8), R(10) + 2, R(18), R(15)).box(-R(4), -THIGH - 2, R(-8), R(8), R(9), R(12))
    shin = M.bone('left_shin', thigh, (0, -THIGH, 0), (c - a, 0, 0), (-SHIN, 3), 6)
    shin.box(-R(4), R(-13), R(-6), R(9), R(16), R(11)).box(-R(3), -SHIN - 1, R(-4), R(7), R(15), R(8))
    meta = M.bone('left_meta', shin, (0, -SHIN, 0), (e - c, 0, 0), (-META, 2), 6); meta.box(-R(3), -META, R(-4), R(7), META + 2, R(7))
    foot = M.bone('left_foot', meta, (0, -META, 0), (-e, 0, 0), (-FOOT, 2), 6); foot.box(-R(4), -FOOT, -4, R(8) + 1, FOOT + 1, 7)
    for x, z in ((-R(5), -9), (-1.5, -11), (R(5) - 3, -9)): foot.box(x, -FOOT, z, 3, 3, 7).box(x + 0.5, -FOOT, z - 3, 2, 2, 4, 'claw')
    foot.box(-1, -FOOT, 3, 2, 2, 5, 'claw')
    b.update(thigh=thigh, shin=shin, meta=meta, foot=foot)
    return b

def finish_legs(M, b): M.mirror(b['thigh'], b['root'])

def saddle(M, b, k, y, half):
    """Two leather seats on a blanket; y = top of the back in the torso's own space, half = half its width."""
    s = M.bone('saddle', b['torso'], (0, 0, 0), (0, 0, 0), (0, 1), 0)
    s.box(-6, y, -17, 12, 2, 20, 'blanket').box(-half - 1, y - 4, -16, half * 2 + 2, 3, 18, 'blanket').pair(half, y - 14, -15, 2, 11, 16, 'blanket')
    s.box(-3, y + 2, -18, 6, 5, 3, 'wood').box(-4, y + 2, -15, 8, 3, 7, 'leather').box(-5, y + 2, -8, 10, 5, 2, 'wood').box(-4, y + 2, -6, 8, 3, 7, 'leather').box(-5, y + 2, 1, 10, 6, 2, 'wood')
    s.pair(1.5, y + 6, -19, 2, 4, 2, 'bone').pair(4, y + 7, 1, 2, 4, 2, 'bone').pair(half + 1, y - 22, -11, 1, 20, 3, 'strap')
    return s
