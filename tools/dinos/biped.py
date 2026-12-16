"""Parts the two-legged animals of the river swamp, the badlands and the canyon share. Bone names match BipedModel.java."""
import math


def tail(M, parent, pivot, along, segments, extra=None):
    """segments = (width, height, length, tilt); extra(k, bone, w, h, ln) adds boxes. Returns the last bone."""
    t = parent
    for k, (w, h, ln, tilt) in enumerate(segments):
        t = M.bone(f'tail{k + 1}', parent, pivot, (tilt, 0, 0), (-h / 2, h / 2), along); t.box(-w / 2, -h / 2, -1, w, h, ln + 1)
        if extra: extra(k, t, w, h, ln)
        parent, pivot, along = t, (0, 0, ln - 1), along + ln
    return t


def legs(M, root, x, HIP, THIGH, SHIN, META, FOOT, ankle_deg, toe_z, thigh, shin, meta, foot):
    """A left leg standing with its toes toe_z in front of the hip, and its mirror image. thigh/shin/meta/foot: lists of box tuples."""
    ankle = math.radians(ankle_deg); az = toe_z - META * math.sin(ankle); ay = FOOT + META * math.cos(ankle); dy = HIP - ay
    d = min(math.hypot(az, dy), THIGH + SHIN - 0.05); a = math.atan2(az, dy) - math.acos((THIGH ** 2 + d ** 2 - SHIN ** 2) / (2 * THIGH * d))
    b = math.atan2(az - THIGH * math.sin(a), HIP - THIGH * math.cos(a) - ay)
    t = M.bone('left_thigh', root, (x, HIP, 0), (math.degrees(a), 0, 0), (-THIGH, 5), 0)
    s = M.bone('left_shin', t, (0, -THIGH, 0), (math.degrees(b - a), 0, 0), (-SHIN, 2), 0)
    m = M.bone('left_meta', s, (0, -SHIN, 0), (math.degrees(ankle - b), 0, 0), (-META, 2), 0)
    f = M.bone('left_foot', m, (0, -META, 0), (-math.degrees(ankle), 0, 0), (-FOOT, 1), 0)
    for bone, boxes in ((t, thigh), (s, shin), (m, meta), (f, foot)):
        for q in boxes: bone.box(*q)
    M.mirror(t, root)
    return t
