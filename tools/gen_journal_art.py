#!/usr/bin/env python3
"""The field journal: ink sketches and watercolours drawn from the real models, the open book and its icon.
     python3 tools/gen_journal_art.py [preview.png]"""
import math, os, pathlib, random, runpy, sys
import numpy as np
from PIL import Image
HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / 'dinos'))
from dinokit import noise, hash2
GUI = HERE.parent / 'src/main/resources/assets/dinosaurs/textures/gui/journal'; GUI.mkdir(parents=True, exist_ok=True)
ITEM = HERE.parent / 'src/main/resources/assets/dinosaurs/textures/item'
W, H = 256, 160                                             # drawn at half this size, so the pen is finer than a pixel of the book

# yaw, pitch of the pose
POSES = {'tyrannosaurus': (62, 6), 'triceratops': (58, 9), 'brachiosaurus': (64, 5), 'parasaurolophus': (66, 6), 'ankylosaurus': (56, 14),
         'velociraptor': (62, 6), 'pteranodon': (32, 38), 'gallimimus': (64, 6),
         'stegosaurus': (64, 9), 'allosaurus': (62, 6), 'pachyrhinosaurus': (56, 9), 'nanuqsaurus': (60, 6), 'diplodocus': (66, 6),
         'plesiosaurus': (58, 16), 'mosasaurus': (62, 12), 'compsognathus': (60, 8), 'spinosaurus': (62, 6), 'quetzalcoatlus': (40, 20), 'ichthyosaurus': (58, 12), 'archelon': (50, 20),
         'sarcosuchus': (50, 22), 'baryonyx': (62, 7), 'protoceratops': (56, 10), 'oviraptor': (60, 8), 'dilophosaurus': (62, 7), 'pachycephalosaurus': (60, 8),
         'therizinosaurus': (62, 6), 'troodon': (60, 8), 'carnotaurus': (62, 7),
         'iguanodon': (62, 6), 'microraptor': (60, 10), 'deinonychus': (62, 8), 'kentrosaurus': (60, 8)}

def model(name):
    old = sys.argv; sys.argv = [name]
    try: M = runpy.run_path(str(HERE / f'dinos/{name}.py'))['M']
    finally: sys.argv = old
    def worn(b): return b is not None and (b.name in ('saddle', 'deck') or worn(b.parent))
    M.bones = [b for b in M.bones if not worn(b)]
    return M

def blur(a, n):
    for _ in range(n): a = (a + np.roll(a, 1, 0) + np.roll(a, -1, 0) + np.roll(a, 1, 1) + np.roll(a, -1, 1)) / 5
    return a

def drawing(name):
    M = model(name); yaw, pitch = POSES[name]; k = 3        # three samples to a pixel
    _, z, _ = M.render(yaw, pitch, 2, (900, 900), (0, 40, 0), True); ys, xs = np.nonzero(z < 1e8)
    w, h = (xs.max() - xs.min()) / 2, (ys.max() - ys.min()) / 2; scale = min((W - 22) / w, (H - 26) / h)
    big = (W * k, H * k); cx, cy = ((xs.max() + xs.min()) / 2 - 450) / 2, ((ys.max() + ys.min()) / 2 - 450) / 2
    _, z, _ = M.render(yaw, pitch, scale * k, big, (0, 40, 0), True)
    c, s = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)); p = math.radians(pitch)
    # move the middle of the animal to the middle of the paper
    centre = (cx * c, 40 - cy / math.cos(p), cx * s)
    img, z, n = M.render(yaw, pitch, scale * k, big, centre, True)
    inside = z < 1e8; zz = np.where(inside, z, z[inside].max() + 60)
    dx = np.abs(np.roll(zz, 1, 1) - zz); dy = np.abs(np.roll(zz, 1, 0) - zz)
    outline = (np.roll(inside, 2, 1) != inside) | (np.roll(inside, 2, 0) != inside) | (np.roll(inside, 1, 1) != inside) | (np.roll(inside, 1, 0) != inside)
    step = (np.maximum(dx, dy) > 3.2) & inside; folds = (np.abs(np.roll(n, 1, 1) - n).sum(2) + np.abs(np.roll(n, 1, 0) - n).sum(2) > 0.5) & inside
    Y, X = np.mgrid[0:H * k, 0:W * k]; grain = noise(X / 5, Y / 5, 4); press = noise(X / 46, Y / 46, 9)
    grey = blur(img.mean(2), 3); lo, hi = np.percentile(grey[inside], (4, 96)); tone = np.clip((grey - lo) / (hi - lo), 0, 1); tone = np.where(inside, tone, 1)
    wob = (noise(X / 60, Y / 60, 2) - 0.5) * 9
    def hatch(angle, gap, wide):
        a = math.radians(angle); return ((X * math.cos(a) + Y * math.sin(a) + wob) % gap) < wide
    ink = np.zeros((H * k, W * k))
    ink = np.maximum(ink, 0.50 * (hatch(52, 9, 2.6) & (tone < 0.52)) * (0.55 + grain * 0.7))
    ink = np.maximum(ink, 0.62 * (hatch(-38, 9, 2.6) & (tone < 0.24)) * (0.55 + grain * 0.7))
    ink = np.maximum(ink, 0.42 * folds * (0.4 + grain)); ink = np.maximum(ink, 0.85 * step * (0.6 + press * 0.5)); ink *= inside
    ink = np.maximum(ink, outline * (0.75 + press * 0.35))
    ys, xs = np.nonzero(inside); foot = ys.max()            # a few strokes of ground
    if name != 'pteranodon':
        r = random.Random(len(name)); mid = (xs.min() + xs.max()) / 2; half = (xs.max() - xs.min()) / 2
        for _ in range(26):
            x = int(mid + r.gauss(0, 0.52) * half); y = int(foot - r.uniform(-6, 16)); l = r.randint(12, 60)
            for d in range(l):
                px, py = x + d, y + int(math.sin(d / 19) * 1.3)
                if 0 <= px < W * k and 0 <= py < H * k - 1 and not inside[py, px]: ink[py:py + 2, px] = np.maximum(ink[py:py + 2, px], 0.42 * (1 - abs(d / l - 0.5)))
    down = lambda a: np.clip(a, 0, 1).reshape(H, k, W, k, -1).mean((1, 3)).squeeze()
    ink = down(ink); ink = np.round(np.clip(ink * 1.25, 0, 1) * 5) / 5
    wash = blur(img, 4) / 255; cover = blur(inside.astype(float), 5) * (0.62 + 0.38 * noise(X / 30, Y / 30, 12)) * 0.82
    wash, cover = down(wash), down(cover)
    grey = wash.mean(2, keepdims=True); wash = np.clip((wash - grey) * 1.55 + grey * 0.9 + 0.12, 0, 1)
    return ink, np.round(wash * 14) / 14, np.round(cover * 6) / 6, down(inside.astype(float))

def scenery(name):
    """A place, drawn from a picture taken in the game (tools/places), with ragged edges like a quick watercolour."""
    k = 3; img = np.asarray(Image.open(HERE / f'places/{name}.png').convert('RGB')).astype(float); Y, X = np.mgrid[0:H * k, 0:W * k]
    soft = blur(img, 3); grey = soft.mean(2); grain = noise(X / 5, Y / 5, 4); press = noise(X / 46, Y / 46, 9)
    lo, hi = np.percentile(grey, (3, 95)); tone = np.clip((grey - lo) / (hi - lo), 0, 1)
    r = np.hypot((X / (W * k) - 0.5) * 2 * 1.03, (Y / (H * k) - 0.5) * 2 * 1.04); r = np.maximum(r * 0.8, np.maximum(np.abs(X / (W * k) - 0.5), np.abs(Y / (H * k) - 0.5)) * 2)
    inside = np.clip((1.0 - r - (noise(X / 34, Y / 34, 15) - 0.2) * 0.22) * 14, 0, 1)
    g = blur(img, 2); edge = sum(np.abs(np.roll(g, 2, ax) - np.roll(g, -2, ax)).sum(2) for ax in (0, 1)); sharp = np.clip((edge - 46) / 90, 0, 1)
    wob = (noise(X / 60, Y / 60, 2) - 0.5) * 9
    def hatch(angle, gap, wide):
        a = math.radians(angle); return ((X * math.cos(a) + Y * math.sin(a) + wob) % gap) < wide
    ink = 0.78 * sharp * (0.6 + press * 0.5); dark = blur(tone, 6)
    ink = np.maximum(ink, 0.42 * (hatch(52, 9, 2.6) & (dark < 0.40)) * (0.55 + grain * 0.7)); ink = np.maximum(ink, 0.55 * (hatch(-38, 9, 2.6) & (dark < 0.20)) * (0.55 + grain * 0.7))
    ink *= inside; cover = inside * (0.62 + 0.38 * noise(X / 30, Y / 30, 12)) * 0.86
    down = lambda a: np.clip(a, 0, 1).reshape(H, k, W, k, -1).mean((1, 3)).squeeze()
    ink = np.round(np.clip(down(ink) * 1.2, 0, 1) * 5) / 5; wash = down(blur(img, 5) / 255); m = wash.mean(2, keepdims=True)
    wash = np.clip((wash - m) * 1.35 + m * 0.85 + 0.18, 0, 1); return ink, np.round(wash * 14) / 14, np.round(down(cover) * 6) / 6, down(inside)

INK = np.array((58, 38, 26)) / 255
def picture(rgb, alpha): return Image.fromarray((np.dstack([np.broadcast_to(rgb, (H, W, 3)), alpha]) * 255).round().astype(np.uint8), 'RGBA')

BW, BH = 320, 208
def book():
    """An open leather book, two pages of old paper. Drawn a pixel to a pixel."""
    img = np.zeros((256, 512, 4)); Y, X = np.mgrid[0:BH, 0:BW]
    def rect(x0, y0, x1, y1, corner=2):
        dx = np.maximum(np.maximum(x0 - X, X - x1), 0); dy = np.maximum(np.maximum(y0 - Y, Y - y1), 0)
        cut = (np.minimum(X - x0, x1 - X) + np.minimum(Y - y0, y1 - Y)) < corner
        return (dx + dy == 0) & ~cut
    out = np.zeros((BH, BW, 4))
    def put(mask, colour): out[mask] = np.concatenate([np.broadcast_to(colour, (BH, BW, 3)), np.ones((BH, BW, 1))], 2)[mask]
    leather = np.array([(58, 35, 24), (72, 44, 29), (86, 54, 35), (100, 65, 42)])
    lv = np.clip(np.round(1.3 + (noise(X / 4, Y / 4, 3) - 0.5) * 1.8 + (hash2(X, Y, 5) - 0.5) * 0.7), 0, 3).astype(int)
    put(rect(0, 0, BW - 1, BH - 1, 3), (34, 21, 16)); put(rect(1, 1, BW - 2, BH - 2, 3), leather[lv])
    put(rect(1, 1, BW - 2, 1, 2), (118, 78, 51))
    stitch = ((X + Y) % 5 < 3) & ((np.isin(Y, (3, BH - 4)) & (X > 5) & (X < BW - 6)) | (np.isin(X, (3, BW - 4)) & (Y > 5) & (Y < BH - 6))); put(stitch, (168, 122, 76))
    for k in range(3): put(rect(6 - k + 1, 7 + k, BW - 8 + k, BH - 6 - 2 + k - 1, 1), ((150, 126, 88), (196, 174, 130), (174, 150, 108))[k])      # edges of the leaves below
    page = rect(8, 6, BW - 9, BH - 10, 2)
    mid = (BW - 1) / 2; far = np.abs(X - mid); age = noise(X / 34, Y / 34, 7) * 0.6 + noise(X / 11, Y / 11, 8) * 0.4
    edge = np.minimum(np.minimum(X - 8, BW - 9 - X), np.minimum(Y - 6, BH - 10 - Y))
    v = 4.2 + (age - 0.5) * 1.5 - np.clip(1 - edge / 9, 0, 1) * 1.5 - np.clip(1 - far / 15, 0, 1) ** 1.5 * 3 + (hash2(X, Y, 3) - 0.5) * 0.55
    paper = np.array([(142, 112, 76), (176, 146, 102), (204, 176, 130), (220, 196, 152), (231, 210, 170), (238, 220, 184), (243, 228, 196)])
    put(page, paper[np.clip(np.round(v), 0, 6).astype(int)]); put(page & (far < 1), (112, 84, 56))
    out[..., :3] /= 255; img[:BH, :BW] = out
    # marks beside the notes, 11 x 11 each, from x = 0 in the rows below the book: open, done, quill
    rows = [['..o.o.o.o..', '.o.......o.', '...........', '.o.......o.', '...........', '.o.......o.', '...........', '.o.......o.', '...........', '.o.......o.', '..o.o.o.o..'],
            ['.........xx', '.ooooooo.xx', 'o.......xx.', 'o......xxo.', 'xx....xx.o.', 'xxx..xxx.o.', 'oxx..xx..o.', 'o.xxxx...o.', 'o..xxx...o.', 'o...x....o.', '.oooooooo..']]
    pal = {'o': (126, 98, 68), 'x': (164, 58, 38)}
    for k, icon in enumerate(rows):
        for y, row in enumerate(icon):
            for x, c in enumerate(row):
                if c != '.': img[212 + y, k * 16 + x] = (*(np.array(pal[c]) / 255), 1)
    return Image.fromarray((img * 255).round().astype(np.uint8), 'RGBA')

def icon():
    rows = ['................', '..kkkkkkkkkkk...', '.kbmmmmmmmmmbk..', '.kmlllllllllmkp.', '.kml...o...lmkp.', '.kml...o...lmkp.', '.kml.o.o.o.lmkp.', '.kml.o.o.o.lmkp.', '.kml.ooooo.lmkp.', '.kml..ooo..lmkp.',
            '.kml...o...lmkp.', '.kmlllllllllmkp.', '.kbmmmmmmmmmbkp.', '.kddddddddddkpk.', '..kkkkkkkkkkkk..', '................']
    pal = {'k': (40, 24, 18), 'b': (206, 170, 98), 'm': (108, 68, 42), 'l': (134, 88, 54), 'd': (76, 46, 30), 'o': (222, 198, 148), 'p': (226, 208, 168), '.': None}
    i = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if pal[c]: i.putpixel((x, y), pal[c] + (255,))
            elif 4 <= x <= 10 and 4 <= y <= 10: i.putpixel((x, y), (120, 77, 47, 255))
    return i

import json
def js(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2) + '\n')
RES = HERE.parent / 'src/main/resources'
js(RES / 'assets/dinosaurs/models/item/field_journal.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'dinosaurs:item/field_journal'}})
js(RES / 'assets/dinosaurs/items/field_journal.json', {'model': {'type': 'minecraft:model', 'model': 'dinosaurs:item/field_journal'}})
js(RES / 'data/dinosaurs/recipe/field_journal.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ['minecraft:book', 'dinosaurs:cycad'], 'result': {'id': 'dinosaurs:field_journal'}})
B = book(); B.save(GUI / 'book.png', optimize=True); icon().save(ITEM / 'field_journal.png')
sheet = Image.new('RGB', (4 * W, 7 * H), (231, 210, 170))
for k, name in enumerate(POSES):
    ink, wash, cover, body = drawing(name)
    sketch = picture(INK, ink)
    a = ink + cover * (1 - ink); colour = (INK * ink[..., None] + wash * (cover * (1 - ink))[..., None]) / np.maximum(a, 1e-6)[..., None]
    painted = picture(np.clip(colour, 0, 1), a)
    shade = picture(np.array((150, 122, 86)) / 255, np.round(body * 4) / 4 * 0.38)
    for n, i in (('sketch', sketch), ('painted', painted), ('shape', shade)): i.save(GUI / f'{name}_{n}.png', optimize=True)
    y, x = k // 2 * H, k % 2 * 2 * W; sheet.paste(sketch, (x, y), sketch); sheet.paste(painted, (x + W, y), painted)
sheet.paste(shade, (0, 6 * H), shade); t = icon().resize((128, 128), Image.NEAREST); sheet.paste(t, (W + 20, 6 * H + 10), t)
places = Image.new('RGB', (2 * W, 4 * H), (231, 210, 170))
for k, name in enumerate(('camp', 'tar_pit', 'titan', 'valley')):
    ink, wash, cover, body = scenery(name); a = ink + cover * (1 - ink)
    painted = picture(np.clip((INK * ink[..., None] + wash * (cover * (1 - ink))[..., None]) / np.maximum(a, 1e-6)[..., None], 0, 1), a)
    shape = picture(np.array((150, 122, 86)) / 255, np.round(body * 4) / 4 * 0.16 + np.round(blur(ink, 2) * 4) / 4 * 0.22)       # hearsay: only a rough idea
    for n, i in (('painted', painted), ('shape', shape)): i.save(GUI / f'{name}_{n}.png', optimize=True)
    places.paste(painted, (0, k * H), painted); places.paste(shape, (W, k * H), shape)
if len(sys.argv) > 2: places.save(sys.argv[2])
if len(sys.argv) > 1:
    o = Image.new('RGB', (1024, 800 + 430), (90, 110, 90)); o.paste(sheet, (0, 0)); b = B.crop((0, 0, 320, 230)).resize((640, 460), Image.NEAREST); o.paste(b, (10, 805), b); o.save(sys.argv[1])
