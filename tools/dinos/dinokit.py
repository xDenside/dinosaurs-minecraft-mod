"""Small kit for building dinosaurs as code: bones made of boxes, textures painted in 3D so patterns run across
boxes, a Java exporter and an offline preview. Units are Minecraft pixels (16 = 1 block).

Local coordinates are easy ones: x = the animal's left, y = UP, z = backwards (the animal faces -z), relative to the
bone's pivot. Rotations are degrees, Minecraft signs: a positive x rotation tips the nose down."""
import math, pathlib
import numpy as np
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent

def rot(rx, ry, rz):
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X

class Box:
    def __init__(s, x, y, z, w, h, d, mat, grow, uv=None, mirror=False):
        s.x, s.y, s.z, s.w, s.h, s.d, s.mat, s.grow, s.uv, s.mirror = x, y, z, w, h, d, mat, grow, uv, mirror

class Bone:
    """span = (low, high) local y of the body's underside and back here; along = distance along the body at the pivot."""
    def __init__(s, model, name, parent, pivot, r, span, along):
        s.model, s.name, s.parent, s.pivot, s.r, s.boxes, s.span, s.along = model, name, parent, pivot, r, [], span, along
    def box(s, x, y, z, w, h, d, mat='hide', grow=0.0):
        s.boxes.append(Box(x, y, z, w, h, d, mat, grow)); return s
    def pair(s, x, y, z, w, h, d, mat='hide', grow=0.0):
        """The same box on both sides, sharing one piece of texture."""
        a = Box(x, y, z, w, h, d, mat, grow); b = Box(-x - w, y, z, w, h, d, mat, grow, mirror=True); b.twin = a
        s.boxes += [a, b]; return s
    def matrix(s):
        px, py, pz = s.pivot
        m = np.eye(4); m[:3, :3] = rot(*s.r); m[:3, 3] = (px, -py, pz)
        return s.parent.matrix() @ m if s.parent else np.array([[1, 0, 0, 0], [0, 1, 0, 24.0], [0, 0, 1, 0], [0, 0, 0, 1]]) @ m

class Model:
    def __init__(s, size): s.bones, s.size = [], size
    def bone(s, name, parent, pivot, r=(0, 0, 0), span=(0, 1), along=0):
        b = Bone(s, name, parent, pivot, r, span, along); s.bones.append(b); return b
    def mirror(s, bone, parent, name=None):
        """Copies a left limb to the right."""
        fix = lambda n: n.replace('left', 'right')
        x, y, z = bone.pivot
        b = s.bone(fix(bone.name), parent, (-x, y, z), (bone.r[0], -bone.r[1], -bone.r[2]), bone.span, bone.along)
        for o in bone.boxes:
            t = Box(-o.x - o.w, o.y, o.z, o.w, o.h, o.d, o.mat, o.grow, mirror=not o.mirror); t.twin = getattr(o, 'twin', o); b.boxes.append(t)
        for child in [c for c in s.bones if c.parent is bone]: s.mirror(child, b)
        return b
    def flicker(s, close=0.07, least=0.5):
        """Pairs of boxes with visible faces in the same plane, looking the same way: the game cannot tell which is in front."""
        step = 0.5; boxes, faces, found = [], [], []
        for bone in s.bones:
            m = bone.matrix(); R, T = m[:3, :3], m[:3, 3]
            for b in bone.boxes:
                g = b.grow; lo = np.array([b.x - g, -(b.y + b.h) - g, b.z - g]); hi = np.array([b.x + b.w + g, -b.y + g, b.z + b.d + g])
                boxes.append((R, T, lo, hi))
                for axis in range(3):
                    for way in (-1, 1):
                        at = (hi if way > 0 else lo)[axis]; c = (lo + hi) / 2; c[axis] = at
                        faces.append((b, R, T, lo, hi, axis, at, R[:, axis] * way, R @ c + T))
        normals = np.array([f[7] for f in faces]); centres = np.array([f[8] for f in faces])
        for k, (b, R, T, lo, hi, axis, at, n, c) in enumerate(faces):
            near = np.nonzero((normals[k + 1:] @ n > 0.9998) & (np.abs((centres[k + 1:] - c) @ n) < close))[0] + k + 1
            if not len(near): continue
            a1, a2 = [a for a in range(3) if a != axis]
            U, V = np.meshgrid(np.arange(lo[a1] + step / 2, hi[a1], step), np.arange(lo[a2] + step / 2, hi[a2], step))
            P = np.zeros((U.size, 3)); P[:, a1], P[:, a2], P[:, axis] = U.ravel(), V.ravel(), at; W = P @ R.T + T
            for other in near:
                o, R2, T2, lo2, hi2, axis2 = faces[other][:6]
                if o is b: continue
                q = (W - T2) @ R2; ok = np.ones(len(q), bool)
                for a in range(3):
                    if a != axis2: ok &= (q[:, a] > lo2[a]) & (q[:, a] < hi2[a])
                if not ok.any(): continue
                out = W[ok] + n * 0.2; seen = np.ones(len(out), bool)
                for r, t, l, h in boxes:
                    q = (out - t) @ r; seen &= ~((q > l) & (q < h)).all(1)
                if seen.sum() * step * step >= least: found.append((b, o, seen.sum() * step * step))
        return found

    def moving_flicker(s):
        """At rest and in some bent poses: joints mostly turn round x, which keeps their sides in one plane."""
        rest = [bone.r for bone in s.bones]; found = []
        for pose in (0, 14, -14, 30, -30):
            for k, bone in enumerate(s.bones):
                if bone.parent: bone.r = (rest[k][0] + pose * (1 if k % 2 else -0.7), *rest[k][1:])
            found += s.flicker()
        for bone, r in zip(s.bones, rest): bone.r = r
        return found

    def unflicker(s):
        """Swells the smaller box of each such pair by a hair, so one face always wins. Boxes that share a texture stay alike."""
        base = lambda b: getattr(b, 'twin', b)
        for b in (b for bone in s.bones for b in bone.boxes): b.lift = 0
        first = None
        for _ in range(40):
            found = s.moving_flicker(); first = len(found) if first is None else first
            pairs = {(id(base(a)), id(base(b))): (base(a), base(b)) for a, b, _ in found if base(a) is not base(b)}
            if not pairs: break
            raised = set()
            for a, b in pairs.values():
                small = min((a, b), key=lambda q: (q.mat == 'hide', q.w * q.h * q.d))
                if a.lift != b.lift and abs(a.grow - b.grow) > 1e-6: small = max((a, b), key=lambda q: q.lift)
                if small.lift > 3: small = min((a, b), key=lambda q: q.lift)      # going round in circles: move the other one
                raised.add(id(small))
            for bone in s.bones:
                for b in bone.boxes:
                    if id(base(b)) in raised: b.grow = round(b.grow + 0.09, 4); b.lift += 1
        most = max(b.lift for bone in s.bones for b in bone.boxes)
        print(f'same-plane faces: {first} before, {len(s.moving_flicker())} left, largest lift {most * 0.09:.2f} px')

    def pack(s):
        s.unflicker()
        own = sorted((b for bone in s.bones for b in bone.boxes if not hasattr(b, 'twin')), key=lambda b: -(b.h + b.d))
        x = y = row = 0
        for b in own:
            w, h = 2 * (b.w + b.d), b.h + b.d
            if x + w > s.size: x, y, row = 0, y + row, 0
            b.uv = (x, y); x += w; row = max(row, h)
        assert y + row <= s.size, f'texture too small: needs {y + row}'
        for bone in s.bones:
            for b in bone.boxes:
                if hasattr(b, 'twin'): b.uv = b.twin.uv
        print(f'{len(s.bones)} bones, {sum(len(b.boxes) for b in s.bones)} boxes, texture {y + row}/{s.size} rows')

    def faces(s, b):
        """name, corner at (u0, v0), step per texel right, step per texel down, u0, v0, columns, rows; in game (y down) space."""
        g = b.grow; x0, x1 = b.x - g, b.x + b.w + g; y0, y1 = -(b.y + b.h) - g, -b.y + g; z0, z1 = b.z - g, b.z + b.d + g
        if b.mirror: x0, x1 = x1, x0
        u, v = b.uv; w, h, d = b.w, b.h, b.d
        P = lambda *p: np.array(p, float)
        def f(n, c0, c1, c2, u0, v0, cu, cv): return n, c0, (c1 - c0) / cu, (c2 - c0) / cv, u0, v0, cu, cv
        return [f('top', P(x0, y0, z1), P(x1, y0, z1), P(x0, y0, z0), u + d, v, w, d),
                f('bottom', P(x0, y1, z1), P(x1, y1, z1), P(x0, y1, z0), u + d + w, v, w, d),
                f('west', P(x0, y0, z1), P(x0, y0, z0), P(x0, y1, z1), u, v + d, d, h),
                f('front', P(x0, y0, z0), P(x1, y0, z0), P(x0, y1, z0), u + d, v + d, w, h),
                f('east', P(x1, y0, z0), P(x1, y0, z1), P(x1, y1, z0), u + d + w, v + d, d, h),
                f('back', P(x1, y0, z1), P(x0, y0, z1), P(x1, y1, z1), u + 2 * d + w, v + d, w, h)]

    def paint(s, painter):
        s.tex = np.zeros((s.size, s.size, 4), np.uint8)
        for bone in s.bones:
            m = bone.matrix()
            for b in bone.boxes:
                if hasattr(b, 'twin'): continue
                for name, c, du, dv, u0, v0, cu, cv in s.faces(b):
                    j, i = np.mgrid[0:cv, 0:cu]
                    p = c + du * (i[..., None] + 0.5) + dv * (j[..., None] + 0.5)
                    world = p @ m[:3, :3].T + m[:3, 3]
                    local = p * np.array([1, -1, 1])
                    s.tex[v0:v0 + cv, u0:u0 + cu, :3] = painter(bone, b, name, local, world, i, j, cu, cv)
                    s.tex[v0:v0 + cv, u0:u0 + cu, 3] = 255

    # ---- output ------------------------------------------------------------------------------------------------
    def save_texture(s, name):
        f = ROOT / f'src/main/resources/assets/dinosaurs/textures/entity/{name}.png'; Image.fromarray(s.tex).save(f, optimize=True)
        s.save_armour(name)
        if name in s.BAGGED: s.save_bags(name)
        if name in s.ALPHAS: s.save_alpha(name)

    ARMOURED = ('body', 'torso', 'hips', 'chest', 'neck', 'neck2', 'neck3', 'tail', 'tail1', 'head')

    def save_armour(s, name):
        """Bone-and-leather barding over its own body: plate rows along the back and the top of the flanks, transparent
        everywhere else. Drawn over the hide on the same boxes, so it takes each animal's shape."""
        out = np.zeros_like(s.tex)
        LEATHER = np.array([(46, 30, 22), (70, 46, 30), (92, 62, 40)]); BONE = np.array([(150, 136, 110), (196, 182, 150), (226, 214, 184), (240, 232, 208)])
        for bone in s.bones:
            if bone.name not in s.ARMOURED: continue
            for b in bone.boxes:
                if b.mat != 'hide' or hasattr(b, 'twin') or min(b.w, b.d) < 3: continue
                for face, c, du, dv, u0, v0, cu, cv in s.faces(b):
                    if face not in ('top', 'west', 'east') or (bone.name == 'head' and face != 'top'): continue
                    j, i = np.mgrid[0:cv, 0:cu]
                    p = (c + du * (i[..., None] + 0.5) + dv * (j[..., None] + 0.5)) * np.array([1, -1, 1])
                    x, y, z = p[..., 0], p[..., 1], p[..., 2]
                    up = (y - b.y) / max(b.h, 1)
                    cover = np.ones_like(up, bool) if face == 'top' else up > 0.42
                    along = z + bone.along if hasattr(bone, 'along') else z
                    row = np.floor((along + 400) / 5); inrow = ((along + 400) % 5) / 5
                    side = np.abs(x) if face == 'top' else (1 - up) * b.h
                    col = np.floor((side + 0.5 * (row % 2)) / 3)
                    tone = 2.2 - inrow * 1.6 + (hash2(row, col, 31) - 0.5) * 0.6
                    rgb = BONE[np.clip(np.round(tone).astype(int), 0, 3)]
                    seam = inrow > 0.8
                    rgb = np.where(seam[..., None], LEATHER[1], rgb)
                    rivet = (inrow < 0.22) & (((side + 0.5 * (row % 2)) % 3) < 0.9)
                    rgb = np.where(rivet[..., None], LEATHER[0], rgb)
                    if face != 'top':
                        hem = (up > 0.42) & (up < 0.42 + 1.6 / max(b.h, 1))
                        rgb = np.where(hem[..., None], np.where(((along + 400) % 2 < 1)[..., None], LEATHER[2], LEATHER[1]), rgb)
                    area = out[v0:v0 + cv, u0:u0 + cu]
                    area[..., :3] = np.where(cover[..., None], rgb, area[..., :3]); area[..., 3] = np.where(cover, 255, area[..., 3])
        if out[..., 3].any():
            Image.fromarray(out).save(ROOT / f'src/main/resources/assets/dinosaurs/textures/entity/{name}_armour.png', optimize=True)

    # the kinds big enough for saddlebags, and the hunters that can grow into an alpha; CompanionEntity has the same lists
    BAGGED = ('triceratops', 'pachyrhinosaurus', 'parasaurolophus', 'diplodocus', 'stegosaurus', 'ankylosaurus', 'tyrannosaurus', 'spinosaurus', 'allosaurus', 'nanuqsaurus', 'therizinosaurus', 'iguanodon')
    ALPHAS = ('tyrannosaurus', 'allosaurus', 'nanuqsaurus', 'spinosaurus', 'sarcosuchus', 'baryonyx', 'velociraptor', 'dilophosaurus', 'carnotaurus', 'deinonychus')

    def _bag_panels(s):
        """The outermost side panel of the saddle on each flank (blanket flap, basket wall or chest): bags hang there."""
        best = {}
        for bone in s.bones:
            if not bone.name.startswith('saddle'): continue
            for b in bone.boxes:
                if b.mat not in ('blanket', 'wood', 'chest') or hasattr(b, 'twin') or b.h < 7 or b.d < 9 or b.w > 5: continue
                side = 1 if b.x + b.w / 2 > 0 else -1; out = abs(b.x + b.w / 2)
                if side not in best or out > best[side][0]: best[side] = (out, b)
        return [(side, b) for side, (_, b) in sorted(best.items())]

    def save_bags(s, name):
        """A leather saddlebag on each flank, hung on the outside of the saddle: a flap with a stitched edge and a brass
        buckle, the strap running up to the top. Painted over the saddle's side panel, transparent everywhere else."""
        out = np.zeros_like(s.tex)
        LEATHER = [(40, 24, 16), (66, 40, 24), (92, 58, 34), (118, 78, 46), (146, 100, 60), (170, 124, 78)]
        BRASS = [(96, 70, 26), (178, 140, 52), (232, 200, 100)]; THREAD = (212, 186, 140)
        for side, b in s._bag_panels():
            W = int(np.clip(round(b.d * 0.76), 7, 16)); H = int(np.clip(round(b.h * 0.74), 6, 13)); flap = max(2, round(H * 0.4))
            z0 = b.z + round((b.d - W) / 2); bottom = b.y + max(0, round(b.h * 0.12)); top = bottom + H
            strap = (z0 + W // 2 - 1, z0 + W // 2 + 1)
            for face, c, du, dv, u0, v0, cu, cv in s.faces(b):
                if face != ('east' if side > 0 else 'west'): continue
                j, i = np.mgrid[0:cv, 0:cu]
                p = (c + du * (i[..., None] + 0.5) + dv * (j[..., None] + 0.5)) * np.array([1, -1, 1])
                y, z = p[..., 1], p[..., 2]
                u = np.floor(z - z0).astype(int); v = np.floor(top - y).astype(int)      # texel in the bag, v down from its top
                bag = (u >= 0) & (u < W) & (v >= 0) & (v < H) & ~(((u == 0) | (u == W - 1)) & (v == H - 1))
                hang = (z >= strap[0]) & (z < strap[1]) & (y > top)
                tone = 3 + (u <= 1) * 0.6 - (u >= W - 2) * 0.8 - (v >= H - 2) * 0.9 + (hash2(u, v, 77) - 0.5) * 0.7
                tone = np.where(v < flap, tone + 0.7, tone - 0.3)
                rgb = ramp(LEATHER, tone).astype(int)
                rgb[(u == 0) | (u == W - 1) | (v == H - 1) | ((u == 1) | (u == W - 2)) & (v == H - 2)] = LEATHER[0]
                rgb[v == flap] = LEATHER[1]                                              # shadow under the flap
                rgb[(v == flap - 1) & ((u == 1) | (u == W - 2))] = LEATHER[1]
                if flap >= 3:
                    rgb[(v == flap - 2) & (u >= 2) & (u <= W - 3) & (u % 2 == 0)] = THREAD
                mid = W // 2
                rgb[(u >= mid - 1) & (u <= mid) & (v >= flap - 1) & (v <= min(H - 3, flap + 2))] = LEATHER[4]
                buckle = (u >= mid - 2) & (u <= mid + 1) & (v >= flap) & (v <= flap + 1)
                rgb[buckle] = BRASS[1]; rgb[buckle & (v == flap) & (u <= mid - 1)] = BRASS[2]
                rgb[buckle & (u >= mid - 1) & (u <= mid) & (v == flap + 1)] = BRASS[0]
                strip = ramp(LEATHER, 2.4 + (np.floor(top - y) % 3 == 0) * 0.6 - (z < strap[0] + 1) * 0.8).astype(int)
                rgb = np.where((hang & ~bag)[..., None], strip, rgb)
                cover = bag | hang
                area = out[v0:v0 + cv, u0:u0 + cu]
                area[..., :3] = np.where(cover[..., None], rgb, area[..., :3]); area[..., 3] = np.where(cover, 255, area[..., 3])
        assert out[..., 3].any(), 'no room for bags'
        Image.fromarray(out).save(ROOT / f'src/main/resources/assets/dinosaurs/textures/entity/{name}_bags.png', optimize=True)

    def save_alpha(s, name):
        """An alpha's old fights: three healed claw slashes down each flank, one across the snout. Pale raised scar with a
        dark edge under it, laid over its own hide (the renderer darkens the whole animal as well)."""
        out = np.zeros_like(s.tex)
        SCAR = [(92, 52, 46), (176, 136, 120), (214, 182, 160)]
        flank = next(b for b in s.bones if b.name in ('torso', 'body'))
        head = next(b for b in s.bones if b.name == 'head')
        for bone, slashes in ((flank, 3), (head, 1)):
            boxes = [b for b in bone.boxes if b.mat == 'hide' and not hasattr(b, 'twin') and b.h >= 5 and b.d >= 6]
            if not boxes: continue
            b = max(boxes, key=lambda b: b.h * b.d)
            for face, c, du, dv, u0, v0, cu, cv in s.faces(b):
                if face not in ('west', 'east'): continue
                j, i = np.mgrid[0:cv, 0:cu]
                p = (c + du * (i[..., None] + 0.5) + dv * (j[..., None] + 0.5)) * np.array([1, -1, 1])
                y, z = p[..., 1], p[..., 2]
                cz, cy = b.z + b.d * 0.45, b.y + b.h * 0.58
                L = min(b.d * 0.6, b.h * 0.75, 14); gap = max(1.8, min(3.0, b.h / 7))
                a = (z - cz) * 0.8 + (y - cy) * 0.6; o = -(z - cz) * 0.6 + (y - cy) * 0.8    # along and across a slash, tipped 37 degrees
                rgb = np.zeros(z.shape + (3,), int); cover = np.zeros(z.shape, bool)
                for k in range(slashes):
                    off = (k - (slashes - 1) / 2) * gap * 1.6; ln = L * (1 - 0.18 * abs(k - (slashes - 1) / 2))
                    inside = np.abs(a - k * 0.8) < ln / 2
                    ridge = inside & (np.abs(o - off) < 0.7); shade = inside & (o - off >= 0.7) & (o - off < 1.6)
                    tip = np.abs(a - k * 0.8) > ln / 2 - 1.5
                    rgb[shade] = SCAR[0]; rgb[ridge] = np.where(tip[ridge][..., None], SCAR[1], SCAR[2]); cover |= ridge | shade
                area = out[v0:v0 + cv, u0:u0 + cu]
                area[..., :3] = np.where(cover[..., None], rgb, area[..., :3]); area[..., 3] = np.where(cover, 255, area[..., 3])
        assert out[..., 3].any(), 'no scars drawn'
        Image.fromarray(out).save(ROOT / f'src/main/resources/assets/dinosaurs/textures/entity/{name}_alpha.png', optimize=True)

    def save_cloth(s, name, ground):
        """The part of the saddle blanket that takes a dye, in greys; the pattern woven into it keeps its colours."""
        out = np.zeros_like(s.tex)
        for bone in s.bones:
            for b in bone.boxes:
                if b.mat != 'blanket' or hasattr(b, 'twin'): continue
                for _, _, _, _, u0, v0, cu, cv in s.faces(b):
                    part = s.tex[v0:v0 + cv, u0:u0 + cu, :3].astype(int)
                    for tone, grey in zip(ground, (176, 212, 244)): out[v0:v0 + cv, u0:u0 + cu][(part == np.array(tone)).all(-1)] = (grey, grey, grey, 255)
        assert out[..., 3].any(), 'no blanket found'
        Image.fromarray(out).save(ROOT / f'src/main/resources/assets/dinosaurs/textures/entity/{name}_cloth.png', optimize=True)

    def save_java(s, cls, source, public=False):
        n = lambda v: f'{v:.4g}F' if abs(v) > 1e-6 else '0.0F'
        n = lambda v: f'{round(float(v), 4)}F'
        out = [f'package com.xdenside.dinosaurs.client.model;\n', 'import net.minecraft.client.model.geom.PartPose;',
               'import net.minecraft.client.model.geom.builders.CubeDeformation;', 'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
               'import net.minecraft.client.model.geom.builders.LayerDefinition;', 'import net.minecraft.client.model.geom.builders.MeshDefinition;',
               'import net.minecraft.client.model.geom.builders.PartDefinition;\n', f'/** GENERATED by {source}. Do not edit: change the script and run it again. */',
               f'{"public " if public else ""}final class {cls} {{', f'    private {cls}() {{}}\n', f'    {"public " if public else ""}static LayerDefinition create() {{', '        MeshDefinition mesh = new MeshDefinition();']
        for k, bone in enumerate(s.bones):
            parent = f'b{s.bones.index(bone.parent)}' if bone.parent else 'mesh.getRoot()'
            px, py, pz = bone.pivot; rx, ry, rz = (math.radians(v) for v in bone.r)
            oy = -py if bone.parent else 24 - py
            out.append(f'        PartDefinition b{k} = {parent}.addOrReplaceChild("{bone.name}", CubeListBuilder.create()')
            for b in bone.boxes:
                deform = f', new CubeDeformation({n(b.grow)})' if b.grow else ''
                out.append(f'                .mirror({str(b.mirror).lower()}).texOffs({b.uv[0]}, {b.uv[1]}).addBox({n(b.x)}, {n(-b.y - b.h)}, {n(b.z)}, {n(b.w)}, {n(b.h)}, {n(b.d)}{deform})')
            out[-1] += ','
            out.append(f'                PartPose.offsetAndRotation({n(px)}, {n(oy)}, {n(pz)}, {n(rx)}, {n(ry)}, {n(rz)}));')
        out += [f'        return LayerDefinition.create(mesh, {s.size}, {s.size});', '    }', '}']
        (ROOT / f'src/main/java/com/xdenside/dinosaurs/client/model/{cls}.java').write_text('\n'.join(out) + '\n')

    def render(s, yaw, pitch, scale, size, centre, buffers=False):
        """Plain orthographic picture with Minecraft-like face shading. centre = world point (y up) in the middle."""
        W, H = size; img = np.zeros((H, W, 3)); img[:] = (146, 176, 196); zb = np.full((H, W), 1e9); faces = np.zeros((H, W, 3))
        view = rot(pitch, 0, 0) @ rot(0, yaw, 0); cen = np.array([centre[0], 24 - centre[1], centre[2]])
        light = np.array([0.35, -0.85, -0.45]); light /= np.linalg.norm(light)
        for bone in s.bones:
            m = bone.matrix()
            for b in bone.boxes:
                for name, c, du, dv, u0, v0, cu, cv in s.faces(b):
                    R = m[:3, :3]; o = view @ (R @ c + m[:3, 3] - cen); a = view @ (R @ du); e = view @ (R @ dv)
                    nrm = np.cross(du, dv); nrm = nrm / np.linalg.norm(nrm)
                    mid = np.array([0, 0, 0.0]); centre_box = np.array([b.x + b.w / 2, -(b.y + b.h / 2), b.z + b.d / 2])
                    if nrm @ (c + du * cu / 2 + dv * cv / 2 - centre_box) < 0: nrm = -nrm
                    wn = R @ nrm
                    det = a[0] * e[1] - a[1] * e[0]
                    if abs(det) < 1e-9 or (view @ wn)[2] >= 0: continue
                    shade = 0.62 + 0.38 * max(0, wn @ light) + 0.08 * wn[2] * -1
                    q = np.array([o, o + a * cu, o + e * cv, o + a * cu + e * cv]) * scale + (W / 2, H / 2, 0)
                    x0, y0 = np.maximum(np.floor(q[:, :2].min(0)).astype(int), 0); x1, y1 = np.minimum(np.ceil(q[:, :2].max(0)).astype(int) + 1, (W, H))
                    if x0 >= x1 or y0 >= y1: continue
                    Y, X = np.mgrid[y0:y1, x0:x1]; sx = (X + 0.5 - W / 2) / scale - o[0]; sy = (Y + 0.5 - H / 2) / scale - o[1]
                    i = (sx * e[1] - sy * e[0]) / det; j = (sy * a[0] - sx * a[1]) / det
                    depth = o[2] + a[2] * i + e[2] * j
                    ok = (i >= 0) & (i < cu) & (j >= 0) & (j < cv) & (depth < zb[y0:y1, x0:x1])
                    if not ok.any(): continue
                    col = s.tex[v0 + j[ok].astype(int), u0 + i[ok].astype(int), :3] * shade
                    img[y0:y1, x0:x1][ok] = np.minimum(col, 255); zb[y0:y1, x0:x1][ok] = depth[ok]; faces[y0:y1, x0:x1][ok] = view @ wn
        if buffers: return img, zb, faces                  # for drawings: colour, distance, which way each face looks
        return Image.fromarray(img.astype(np.uint8))

# ---- painting helpers ------------------------------------------------------------------------------------------
def hash2(a, b, seed):
    h = (np.asarray(a, np.int64) * 374761393 + np.asarray(b, np.int64) * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0

def noise(x, y, seed):
    xi, yi = np.floor(x), np.floor(y); fx, fy = x - xi, y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
    h = lambda dx, dy: hash2(xi + dx, yi + dy, seed)
    return (h(0, 0) * (1 - fx) + h(1, 0) * fx) * (1 - fy) + (h(0, 1) * (1 - fx) + h(1, 1) * fx) * fy

def ramp(colours, index):
    c = np.array(colours, float); return c[np.clip(np.round(index), 0, len(c) - 1).astype(int)]

# ---- shared anatomy --------------------------------------------------------------------------------------------
def solve(height, upper, lower, z, knee, foot):
    """Absolute angles of a two-bone leg with the ankle z behind the joint; knee = -1 bends forward, 1 backward."""
    dy = height - foot; d = min(math.hypot(z, dy), upper + lower - 0.01)
    base = math.atan2(z, dy); a = base + knee * math.acos((upper ** 2 + d ** 2 - lower ** 2) / (2 * upper * d))
    return math.degrees(a), math.degrees(math.atan2(z - upper * math.sin(a), dy - upper * math.cos(a)))

def leg(M, root, name, at, up, low, foot, rest, knee, upper, lower, feet):
    """Left leg plus its mirror image, named like QuadrupedModel expects. Boxes: (x, y, z, w, h, d[, material])."""
    x, y, z = at; a, b = solve(y, up, low, rest, knee, foot)
    u = M.bone(f'left_{name}', root, at, (a, 0, 0), (-up, 8), 0)
    l = M.bone(f'left_{name}_low', u, (0, -up, 0), (b - a, 0, 0), (-low, 3), 0)
    f = M.bone(f'left_{name}_foot', l, (0, -low, 0), (-b, 0, 0), (-foot, 3), 0)
    for q in upper: u.box(*q)
    for q in lower: l.box(*q)
    for q in feet: f.box(*q)
    M.mirror(u, root)

def skin(hide, along_pattern=None, mats=None, belly=(7.3, 6.8, 5.5, 4.4, 3.1, 2.6), limb=(3.0, 3.9, 4.6, 4.2), cell=(3, 2), special=None, fine_gain=0.9, fur=0):
    """The scaly (or, with fur > 0, shaggy) painter all animals share: pale belly, dark back, scale rows, then the species' own pattern.
    along_pattern(t, along, n1, n2, x) returns how many tones to add; t = 0 belly .. 1 spine."""
    mats = mats or {}; cw, ch = cell
    def painter(bone, box, face, local, world, i, j, cu, cv):
        x, y, z = local[..., 0], local[..., 1], local[..., 2]
        a, b = (z, y) if face in ('west', 'east') else (x, z) if face in ('top', 'bottom') else (x, y)
        salt = sum(map(ord, bone.name.replace('right', 'left'))); fine = hash2(np.floor(a + 500), np.floor(b + 500), salt)
        n1 = noise(a / 7 + 40, b / 7 + 40, 3 + salt); n2 = noise(a / 3 + 90, b / 3 + 90, 5 + salt)
        up = np.clip((y - box.y) / max(box.h, 1), 0, 1)
        if box.mat in mats:
            r = mats[box.mat]
            return r(bone, box, face, x, y, z, fine, n1, n2, up) if callable(r) else ramp(r, 0.6 + (len(r) - 2) * up + (fine - 0.5) * 1.1)
        lo, hi = bone.span; t = np.clip((y - lo) / (hi - lo), 0, 1); along = bone.along + z
        row = np.floor((b + 300) / ch); off = (row % 2) * cw / 2; c = np.floor((a + 300 + off) / cw)
        scale = hash2(c, row, salt + 7) - 0.5; gap = ((b + 300) % ch < 1) & ((a + 300 + off) % cw < 1)
        if any(k in bone.name for k in ('left', 'right')) and 'wing' not in bone.name and 'arm' not in bone.name:
            h = 24 - world[..., 1]; top = bone.model.hip
            v = np.interp(h / top, (0, 0.18, 0.5, 1), limb) + (0.9 if face == 'west' else 0)
            if along_pattern is not None and face != 'west': v = v + 0.6 * along_pattern(np.full_like(t, 0.7), h * 0.8, n1, n2, x)
        else:
            tt = t + (n1 - 0.5) * 0.24 + (n2 - 0.5) * 0.08
            v = np.interp(tt, (0, 0.14, 0.3, 0.6, 0.9, 1), belly)
            if face == 'bottom': v = np.maximum(v, belly[2] + 0.5)
            if face == 'top': v = np.minimum(v, belly[4])
            if along_pattern is not None: v = v + along_pattern(tt, along, n1, n2, x)
        if fur and not any(k in bone.name for k in ('_foot', 'meta')):      # hanging tufts instead of scales, 'fur' pixels long
            column = np.floor(a + 500); tuft = np.floor((b + 300 + hash2(column, column * 0 + 3, salt) * fur) / fur)
            inside = ((b + 300 + hash2(column, column * 0 + 3, salt) * fur) % fur) / fur
            v = v + (hash2(column, tuft, salt + 11) - 0.5) * 1.5 + (inside - 0.5) * 1.1 + (n2 - 0.5) * 0.5
        else: v = v + scale * fine_gain - gap * 0.5 + (n2 - 0.5) * 0.6
        if face in ('west', 'east', 'front', 'back') and cv > 5: v = v + 0.45 * (j == 0) - 0.5 * (j == cv - 1)
        out = ramp(hide, v)
        if special is not None:
            extra = special(bone, box, face, x, y, z, t, along, fine, n1, n2)
            if extra is not None:
                mask, colour = extra; out = np.where(mask[..., None], colour, out)
        return out
    return painter

def eye(iris):
    """An eye on the side of the head: dark brow line, bright iris, upright slit."""
    def paint(bone, box, face, x, y, z, fine, n1, n2, up):
        c = ramp([(18, 14, 12), iris[0], iris[1]], np.where(y > box.y + box.h - 1.1, 2, 1))
        if box.d < 3:                                  # tiny eyes: bright in front, pupil behind
            c[z > box.z + 1] = (14, 10, 9); c[(z > box.z + 1) & (y > box.y + box.h - 1.1)] = (60, 44, 24)
        elif face in ('west', 'east'): c[(np.abs(z - box.z - box.d / 2) < 0.6)] = (12, 9, 9)
        return c
    return paint

def preview(M, path, side, quarter, head):
    """side, three-quarter and head pictures; each is (scale, centre)."""
    out = Image.new('RGB', (1500, 1240))
    out.paste(M.render(90, 0, side[0], (1500, 620), side[1]), (0, 0))
    out.paste(M.render(35, 14, quarter[0], (760, 620), quarter[1]), (0, 620))
    out.paste(M.render(48, 8, head[0], (740, 620), head[1]), (760, 620))
    out.save(path)
