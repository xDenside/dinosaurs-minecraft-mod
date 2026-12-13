"""Paint for saddles: mats for dinokit.skin(). Every kind of animal gets its own blanket."""
import numpy as np
from dinokit import ramp, hash2

LEATHER = [(52, 30, 20), (78, 46, 28), (106, 66, 38), (134, 88, 52), (160, 112, 70)]
WOOD = [(48, 34, 26), (72, 52, 36), (98, 72, 48), (122, 94, 64)]
BONE = [(92, 78, 64), (136, 119, 94), (182, 165, 132), (214, 200, 168), (234, 224, 198)]

def mats(ground, motif, trim, design):
    """ground = three tones of the cloth, motif and trim = two tones each, design(run, across) -> 0 cloth, 1 motif, 2 trim."""
    def cloth(bone, box, side, x, y, z, fine, n1, n2, up):
        run = np.floor(z + 60); across = np.floor(np.abs(x) if side in ('top', 'bottom', 'front', 'back') else 40 - y)
        if side in ('front', 'back'): run = np.floor(y + 60)
        out = np.where(fine[..., None] < 0.3, ground[0], np.where(fine[..., None] < 0.85, ground[1], ground[2])); d = design(run, across)
        for k, tone in ((1, motif), (2, trim)): out = np.where((d == k)[..., None], np.where(fine[..., None] < 0.7, tone[0], tone[1]), out)
        if side in ('west', 'east') and box.h > 8:                      # fringe
            low = y < box.y + 2; out = np.where((low & (run % 2 == 0))[..., None], trim[0], np.where(low[..., None], trim[1], out))
        return out
    def edges(box, side, x, y, z):
        a, lo, w = (z, box.z, box.d) if side in ('west', 'east') else (x, box.x, box.w); b, lo2, h = (z, box.z, box.d) if side in ('top', 'bottom') else (y, box.y, box.h)
        return np.minimum(np.minimum(a - lo, lo + w - a), np.minimum(b - lo2, lo2 + h - b)), np.floor(a) + np.floor(b)
    def leather(bone, box, side, x, y, z, fine, n1, n2, up):
        e, k = edges(box, side, x, y, z); stitch = (e >= 1) & (e < 2) & (k % 2 == 0) & (side == 'top')
        return np.where(stitch[..., None], (206, 178, 128), ramp(LEATHER, 2.5 + (fine - 0.5) * 0.9 + (n1 - 0.5) - (e < 1) * 1.1))
    def strap(bone, box, side, x, y, z, fine, n1, n2, up): return ramp(LEATHER, 1.2 + (fine - 0.5) * 0.9 + (n1 - 0.5))
    def wood(bone, box, side, x, y, z, fine, n1, n2, up):
        long = x if box.w >= box.d else z; cross = z if box.w >= box.d else x
        grain = hash2(np.floor(cross / (3 if side == 'top' and min(box.w, box.d) > 6 else 1)), np.floor(long / 7), 5) - 0.5
        seam = (side == 'top') & (min(box.w, box.d) > 6) & (np.floor(cross + 300) % 3 == 0)
        return ramp(WOOD, 1.8 + grain * 1.1 + (fine - 0.5) * 0.7 + (side == 'top') * 0.5 - seam * 1.1)
    def roll(bone, box, side, x, y, z, fine, n1, n2, up):
        tie = (np.abs(np.abs(x) - box.w / 2 + 3) < 1) & (side not in ('west', 'east'))
        return np.where(tie[..., None], LEATHER[0], ramp([motif[1], motif[0], trim[1]], 0.5 + fine * 0.9 - (side == 'bottom') * 0.5))
    def beam(bone, box, side, x, y, z, fine, n1, n2, up): return wood(bone, box, side, x, y, z, fine, n1, n2, up) * 0.78
    def chest(bone, box, side, x, y, z, fine, n1, n2, up):
        a = (x if side not in ('west', 'east') else z); lid = np.floor(y - box.y) == np.floor(box.h * 0.6)
        e, _ = edges(box, side, x, y, z); hoop = (np.floor(np.abs(a - (box.x + box.w / 2 if side not in ('west', 'east') else box.z + box.d / 2))) == 3)
        c = ramp([(74, 50, 30), (104, 72, 42), (134, 94, 56), (158, 114, 70)], 1.7 + (fine - 0.5) * 0.9 + (n1 - 0.5) - (e < 1) * 1.3)
        return np.where((lid & (side not in ('top', 'bottom')))[..., None], (44, 30, 20), np.where(hoop[..., None], LEATHER[0], c))
    def flag(bone, box, side, x, y, z, fine, n1, n2, up):
        u, v = z - box.z, y - box.y; point = u > box.d - np.abs(v - box.h / 2) * 0.0 - 1
        c = np.where((fine < 0.6)[..., None], trim[0], trim[1]); ring = np.abs(np.hypot(u - box.d * 0.45, v - box.h / 2) - 3.4) < 0.8; line = (np.abs(v - box.h / 2) > box.h / 2 - 2) & (np.abs(v - box.h / 2) < box.h / 2 - 1)
        return np.where((ring | line | (np.hypot(u - box.d * 0.45, v - box.h / 2) < 1.3))[..., None], motif[0], c)
    return {'beam': beam, 'chest': chest, 'flag': flag, 'blanket': cloth, 'leather': leather, 'strap': strap, 'wood': wood, 'roll': roll, 'bone': BONE}
