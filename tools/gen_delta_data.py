#!/usr/bin/env python3
"""Writes the Cretaceous Delta world generation files. Edit here, then run:
     python3 tools/gen_delta_data.py
Cave shapes are taken from the game's own overworld file (read from the built jar), everything else is ours."""
import json, pathlib, shutil, zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
DATA = ROOT / 'src/main/resources/data'
WG = DATA / 'dinosaurs/worldgen'
jar = zipfile.ZipFile(next((ROOT / 'build/moddev/artifacts').glob('minecraft-patched-*-merged.jar')))

def vanilla(path): return json.loads(jar.read(f'data/minecraft/worldgen/{path}.json'))
def write(path, obj):
    f = WG / f'{path}.json'; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(json.dumps(obj, indent=2) + '\n')
def replace(node, old, new):
    if isinstance(node, dict): return {k: replace(v, old, new) for k, v in node.items()}
    if isinstance(node, list): return [replace(v, old, new) for v in node]
    return new if node == old else node

# ---- terrain ---------------------------------------------------------------------------------------------------
def channel(name): return {'type': 'dinosaurs:delta', 'channel': name}
def add(a, b): return {'type': 'minecraft:add', 'left': a, 'right': b}
def mul(a, b): return {'type': 'minecraft:mul', 'left': a, 'right': b}
minus_y = {'type': 'minecraft:gradient', 'axis': 'y', 'from_coordinate': -64, 'from_value': 64.0, 'to_coordinate': 320, 'to_value': -320.0}
for c in ('height', 'zone', 'lava', 'shore', 'volcano', 'slope', 'bed'):
    write(f'density_function/delta/{c}', channel(c))
write('density_function/delta/above_ground', add('dinosaurs:delta/height', minus_y))
# Steep places get real 3D shape: flat-lying noise that eats ledges and overhangs into the walls.
crag = {'type': 'minecraft:clamp', 'input': mul(add('dinosaurs:delta/slope', -1.3), 0.55), 'min': 0.0, 'max': 1.0}
ledges = {'type': 'minecraft:noise', 'noise': 'minecraft:cave_layer', 'xz_scale': 6.0, 'y_scale': 14.0}
write('density_function/delta/sloped_cheese', add(mul('dinosaurs:delta/above_ground', 0.15), mul(crag, mul(ledges, 1.5))))
write('density_function/delta/depth', mul('dinosaurs:delta/above_ground', 1 / 128))
write('density_function/delta/chunk_surface_level',
      {'type': 'minecraft:interpolated', 'cell_size_xz': 16, 'cell_size_y': 1, 'input': 'dinosaurs:delta/height'})
write('density_function/delta/final_density',
      replace(vanilla('density_function/overworld/final_density'), 'minecraft:overworld/sloped_cheese', 'dinosaurs:delta/sloped_cheese'))

# The game only fills a channel to sea level when its surface reads at least 8 below it; our rivers are shallower.
write('density_function/delta/water_table', {'type': 'minecraft:range_choice', 'input': 'dinosaurs:delta/height', 'min_inclusive': -1000000.0,
      'max_exclusive': 66.0, 'when_in_range': add('dinosaurs:delta/height', -12.0), 'when_out_of_range': 'dinosaurs:delta/height'})
overworld = vanilla('noise_settings/overworld')
aquifers = replace(overworld['aquifers'], 'minecraft:overworld/preliminary_surface_level', 'dinosaurs:delta/water_table')
aquifers['exclusion'] = -1.0
write('noise_settings/prehistoric', {
    'aquifers': aquifers,
    'default_block': 'minecraft:stone', 'default_fluid': 'minecraft:water', 'disable_mob_generation': False,
    'legacy_random_source': False, 'material_rule': 'dinosaurs:delta', 'noise': {'height': 384, 'min_y': -64},
    'noise_router': {
        'chunk_surface_level': 'dinosaurs:delta/chunk_surface_level', 'continents': 'dinosaurs:delta/zone',
        'depth': 0.0, 'erosion': 0.0, 'final_density': 'dinosaurs:delta/final_density',
        'ridges': 0.0, 'temperature': 0.0, 'vegetation': 0.0},
    'sea_level': 63, 'spawn_target': []})

# ---- surface ---------------------------------------------------------------------------------------------------
def seq(*r): return {'type': 'minecraft:sequence', 'sequence': list(r)}
def when(cond, then): return {'type': 'minecraft:condition', 'if_true': cond, 'then_run': then}
def no(cond): return {'type': 'minecraft:not', 'invert': cond}
def block(name): return {'type': 'minecraft:block', 'result_state': name if ':' in name else f'minecraft:{name}'}
def biome(name): return {'type': 'minecraft:biome', 'biome_is': f'dinosaurs:{name}'}
def band(lo, hi, noise='minecraft:surface'): return {'type': 'minecraft:noise_threshold', 'noise': noise, 'min_threshold': lo, 'max_threshold': hi}
def level(c, lo=-1e6, hi=1e6): return {'type': 'dinosaurs:density_threshold', 'function': f'dinosaurs:delta/{c}', 'min': lo, 'max': hi}
FLOOR, UNDER, DRY = 'minecraft:on_floor', 'minecraft:under_floor', 'minecraft:not_underwater'
def y_above(y): return {'type': 'minecraft:y_above', 'anchor': {'absolute': y}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}
LIME, BAND, MOSSY, LITTER = 'dinosaurs:delta_limestone', 'dinosaurs:banded_limestone', 'dinosaurs:mossy_limestone', 'dinosaurs:forest_floor'
# Beds of rock at fixed heights, so a layer can be followed round a whole valley.
beds, y = [], 236
for thick, rock in ((9, LIME), (3, BAND), (7, LIME), (2, 'tuff'), (12, LIME), (5, BAND), (8, LIME), (2, BAND), (14, LIME), (3, 'tuff'), (6, LIME), (6, BAND), (11, LIME), (2, BAND)) * 3:
    y -= thick
    if y < 52: break
    beds.append(when(y_above(y), block(rock)))
strata = seq(when(FLOOR, when(band(-0.2, 9), block(MOSSY))), *beds, block(LIME))
# The cold land: grey granite country instead of limestone, snow and layered old ice.
GREY = ((9, 'stone'), (4, 'andesite'), (12, 'stone'), (3, 'tuff'), (7, 'andesite'), (14, 'stone'), (2, 'granite'))
greys, y = [], 250
for thick, rock in GREY * 6:
    y -= thick
    if y < 52: break
    greys.append(when(y_above(y), block(rock)))
crags = lambda top: seq(when(FLOOR, when(band(0.42, 9), block(top))), *greys, block('stone'))
ices = seq(when(band(-0.06, 0.02), block('blue_ice')), *[when(y_above(t), when(no(y_above(t + 2)), block('blue_ice'))) for t in (70, 79, 85, 94, 103, 109, 121)], block('packed_ice'))
CONIFER, PEAKS, LAKE, SNOW, SNOW_WOOD, GLACIER = (biome(b) for b in ('conifer_valleys', 'misty_peaks', 'mountain_lake', 'snowfields', 'snow_forest', 'ice_sheet'))
def either(*conds, then): return seq(*[when(c, then) for c in conds])
# The coast and the sea: sand, dunes held by grass, pebble streaks, white limestone cliffs and stacks; a floor of sand, gravel and rock reefs.
COAST, SEA = biome('cretaceous_coast'), biome('open_sea')
# Chalk: white limestone with thin dark flint bands, so the cliffs and stacks read pale from far out.
chalks, y = [], 236
for thick, rock in ((10, LIME), (1, 'calcite'), (7, LIME), (2, 'calcite'), (12, LIME), (1, BAND), (6, LIME), (1, 'calcite'), (9, LIME), (3, 'calcite'), (8, LIME), (1, 'tuff')) * 4:
    y -= thick
    if y < 40: break
    chalks.append(when(y_above(y), block(rock)))
chalk = seq(when(FLOOR, when(band(0.1, 9), block(MOSSY))), *chalks, block(LIME))
sea_ground = either(COAST, SEA, then=seq(
    when(level('slope', 1.15), when(y_above(54), chalk)),
    when(FLOOR, seq(
        when(no(DRY), seq(
            when(level('height', -1e6, 45), seq(when(band(0.5, 9), block('stone')), when(band(-9, -0.55), block('tuff')), when(band(-0.12, 0.12), block('gravel')),
                                               when(band(0.3, 0.5), block('clay')), block('sand'))),
            when(band(-0.07, 0.05), block('gravel')), when(band(0.62, 9), block('clay')), when(band(-9, -0.72), block('mossy_cobblestone')), block('sand'))),
        when(level('height', 74), seq(when(level('slope', 0.85), seq(when(band(-0.3, 0.3), block(MOSSY)), block(LIME))),
                                      when(band(0.45, 9), block('coarse_dirt')), when(band(-0.2, -0.05), block(LITTER)), block('grass_block'))),
        when(level('shore', -1e6, 0.45), seq(when(band(-0.04, 0.03), block('gravel')), block('sand'))),
        when(band(0.2, 9), block('grass_block')), when(band(-0.5, -0.35), block('coarse_dirt')), block('sand'))),
    when(UNDER, seq(when(level('height', 74), block('dirt')), block('sandstone')))))
# The warm far lands. The swamp: mud and clay under murky water, mossy hummocks, mud along every edge.
SWAMP, BADLANDS, CANYON = biome('river_swamp'), biome('volcanic_badlands'), biome('red_canyons')
ASH, BLACK = 'dinosaurs:volcanic_ash', 'dinosaurs:black_sand'
swamp_ground = when(SWAMP, seq(
    when(FLOOR, seq(
        when(no(DRY), seq(when(band(-0.1, 0.12), block('clay')), when(band(0.55, 9), block('gravel')), block('mud'))),
        when(level('shore', -1e6, 0.3), seq(when(band(0.35, 9), block('muddy_mangrove_roots')), block('mud'))),
        when(band(0.45, 9), block('moss_block')), when(band(-0.22, -0.02), block('mud')), when(band(-9, -0.62), block('rooted_dirt')), when(band(0.12, 0.2), block('podzol')),
        block('grass_block'))),
    when(UNDER, seq(when(level('shore', -1e6, 0.3), block('mud')), block('dirt')))))
# The badlands: grey ash fields with patches of black sand, old lava flows of smooth basalt and blackstone, blackstone and magma round the lava.
badlands_ground = when(BADLANDS, seq(
    when(FLOOR, seq(
        when(level('lava', 0.45), seq(when(band(-0.2, 0.25), block('blackstone')), block('magma_block'))),
        when(level('lava', 0.12), seq(when(band(-0.07, 0.07), block('magma_block')), block('blackstone'))),
        when(level('slope', 1.25), seq(when(band(-9, -0.1), block('tuff')), when(band(0.4, 9), block('blackstone')), block('basalt'))),
        when(level('bed', 0.5), seq(when(band(-0.12, 0.1), block('blackstone')), when(band(0.42, 9), block('basalt')), when(band(-9, -0.55), block('tuff')), block('smooth_basalt'))),
        when(level('slope', 0.7), seq(when(band(-0.3, 0.15), block('tuff')), block(ASH))),
        when(band(-0.3, 0.12), block(BLACK)), when(band(0.58, 9), block('coarse_dirt')), when(band(-9, -0.7), block('gravel')),
        block(ASH))),
    when(UNDER, seq(when(level('bed', 0.5), block('basalt')), block('tuff')))))
# The canyons: bands of coloured rock in the walls, red sand on the floor, dried mud and pale sand in the old riverbeds.
CANYON_BANDS = ((4, 'terracotta'), (2, 'orange_terracotta'), (5, 'terracotta'), (1, 'yellow_terracotta'), (3, 'red_terracotta'), (6, 'terracotta'), (2, 'white_terracotta'),
                (4, 'orange_terracotta'), (1, 'brown_terracotta'), (5, 'terracotta'), (3, 'light_gray_terracotta'), (2, 'red_terracotta'), (7, 'orange_terracotta'),
                (1, 'white_terracotta'), (4, 'terracotta'), (2, 'brown_terracotta'))      # the same list as BANDS in FarLandFeatures.java, from y 150 down
canyon_bands, y = [], 150
for thick, rock in CANYON_BANDS * 3:
    y -= thick
    if y < 40: break
    canyon_bands.append(when(y_above(y), block(rock)))
bands = seq(*canyon_bands, block('terracotta'))
canyon_ground = when(CANYON, seq(
    when(level('slope', 0.62), when(y_above(56), bands)),
    when(FLOOR, seq(
        when(no(DRY), block('red_sand')),
        when(level('bed', 0.45), seq(when(band(-0.18, 0.1), block('gravel')), when(band(0.35, 9), block('sand')), block('packed_mud'))),
        when(level('height', 92), seq(when(band(0.3, 9), block('coarse_dirt')), when(band(-0.3, -0.12), block('terracotta')), block('red_sand'))),
        when(band(-0.06, 0.04), block('coarse_dirt')), when(band(0.55, 9), block('terracotta')), when(band(-9, -0.66), block('orange_terracotta')), block('red_sand'))),
    when(UNDER, seq(when(level('bed', 0.45), block('sandstone')), bands))))
cold_ground = seq(
    when(GLACIER, seq(when(level('slope', 1.0), when(y_above(60), ices)), when(FLOOR, seq(when(no(DRY), block('packed_ice')), block('snow_block'))), when(UNDER, ices))),
    either(SNOW, SNOW_WOOD, then=seq(
        when(level('slope', 1.3), when(y_above(60), crags('snow_block'))),
        when(FLOOR, seq(
            when(no(DRY), seq(when(band(-0.18, 0.2), block('gravel')), block('stone'))),
            when(SNOW_WOOD, seq(when(band(0.35, 9), block('podzol')), when(band(-0.2, 0.05), block('snow_block')), block('grass_block'))),
            when(band(-0.42, -0.3), block('grass_block')), when(band(0.62, 9), block('coarse_dirt')), block('snow_block'))),
        when(UNDER, seq(when(band(-0.3, 0.5), block('snow_block')), block('dirt'))))),
    either(CONIFER, PEAKS, LAKE, then=seq(
        when(level('slope', 1.25), when(y_above(60), crags('mossy_cobblestone'))),
        when(FLOOR, seq(
            when(no(DRY), seq(when(band(-0.25, 0.25), block('gravel')), when(band(0.5, 9), block('clay')), block('stone'))),
            when(level('shore', -1e6, 0.3), seq(when(band(-0.1, 0.5), block('gravel')), when(band(0.5, 9), block('stone')), block('coarse_dirt'))),
            when(PEAKS, seq(when(band(-0.14, 0.1), block('stone')), when(band(0.3, 9), block('gravel')), when(band(-9, -0.5), block('andesite')), block('grass_block'))),
            when(level('slope', 0.9), seq(when(band(-0.1, 0.12), block('mossy_cobblestone')), when(band(0.4, 9), block('coarse_dirt')), block('grass_block'))),
            when(band(0.22, 9), block('podzol')), when(band(-0.22, -0.02), block(LITTER)), when(band(-9, -0.55), block('moss_block')),
            block('grass_block'))),
        when(UNDER, block('dirt')))))
write('material_rule/delta', seq(
    'minecraft:bedrock_floor', 'minecraft:overworld/copper_ore_vein', 'minecraft:overworld/iron_ore_vein',
    when({'type': 'minecraft:above_preliminary_surface'}, seq(
        when(level('lava', 0.9), seq(when(FLOOR, block('lava')), when(UNDER, block('magma_block')))),
        when(biome('volcano_slopes'), seq(
            when(FLOOR, seq(
                when(level('lava', 0.45), seq(when(band(-0.2, 0.25), block('blackstone')), block('magma_block'))),
                when(level('lava', 0.12), seq(when(band(-0.07, 0.07), block('magma_block')), block('blackstone'))),
                when(level('volcano', 0.94), seq(when(band(-0.02, 0.03), block('magma_block')), when(band(0.2, 9), block('blackstone')), when(band(-9, -0.3), block('tuff')), block('basalt'))),
                when(level('volcano', 0.62), seq(when(band(-0.25, 0.05), block('blackstone')), when(band(0.3, 9), block('tuff')), when(band(-9, -0.5), block('basalt')), block('dinosaurs:volcanic_ash'))),
                when(level('slope', 1.5), seq(when(band(-9, 0), block('tuff')), block('basalt'))),
                when(level('volcano', -1e6, 0.45), seq(when(band(-0.1, 0.35), block('coarse_dirt')), when(band(0.35, 9), block('grass_block')), block('dinosaurs:volcanic_ash'))),
                when(band(-0.06, 0.06), block('blackstone')),
                block('dinosaurs:volcanic_ash'))),
            when(UNDER, seq(when(level('volcano', 0.6), block('basalt')), block('tuff'))))),
        cold_ground,
        sea_ground,
        swamp_ground,
        badlands_ground,
        canyon_ground,
        when(level('slope', 1.35), when(y_above(60), strata)),
        when(FLOOR, seq(
            when(no(DRY), seq(when(band(-0.18, 0.12), block('gravel')), when(band(0.35, 9), block('clay')), when(band(-9, -0.45), block('sand')), block('mud'))),
            when(level('shore', -1e6, 0.16), seq(when(band(-0.25, 0.3), block('mud')), block('sand'))),
            when(level('slope', 0.95), seq(when(band(-0.08, 0.1), block(MOSSY)), when(band(0.3, 9), block('moss_block')), when(band(-9, -0.45), block(LIME)), when(band(-0.45, -0.3), block('coarse_dirt')), block('grass_block'))),
            when(biome('jungle_edge'), seq(when(band(0.4, 9), block('moss_block')), when(band(-0.3, 0.16), block(LITTER)), when(band(-9, -0.6), block('rooted_dirt')), block('grass_block'))),
            when(biome('stone_towers'), seq(when(band(0.15, 9), block('moss_block')), when(band(-0.12, 0.03), block(LITTER)), when(band(-9, -0.55), block(MOSSY)), block('grass_block'))),
            when(biome('cloud_highlands'), seq(when(band(0.5, 9), block(MOSSY)), when(band(-0.16, 0.02), block(LITTER)), when(band(-9, -0.6), block('coarse_dirt')), block('grass_block'))),
            when(band(-0.05, 0.02), block('coarse_dirt')), when(band(-9, -0.7), block(LITTER)),
            when(band(0.62, 9), block('moss_block')),
            block('grass_block'))),
        when(UNDER, seq(when(level('shore', -1e6, 0.16), block('sandstone')), block('dirt'))))),
    # Tall walls reach below what the game takes for the surface; without this they show plain stone.
    when(GLACIER, when(level('slope', 0.9), when(y_above(64), ices))),
    either(COAST, SEA, then=when(level('slope', 1.0), when(y_above(56), chalk))),
    either(CONIFER, PEAKS, LAKE, SNOW, SNOW_WOOD, then=when(level('slope', 1.0), when(y_above(64), crags('stone')))),
    when(CANYON, when(level('slope', 0.55), when(y_above(56), bands))),
    when(BADLANDS, when(level('slope', 1.0), when(y_above(60), seq(when(band(-9, -0.1), block('tuff')), block('basalt'))))),
    when(no({'type': 'minecraft:biome', 'biome_is': ['dinosaurs:volcano_slopes', 'dinosaurs:volcanic_badlands', 'dinosaurs:red_canyons']}), when(level('slope', 1.0), when(y_above(64), strata))),
    'minecraft:overworld/underground'))

# ---- plants ----------------------------------------------------------------------------------------------------
def state(name, **p):
    name = name if ':' in name else f'minecraft:{name}'
    return {'id': name, 'properties': p} if p else name
def weighted(*pairs): return {'type': 'minecraft:weighted', 'entries': [{'data': s, 'weight': w} for s, w in pairs]}
def tree(shape, lo, hi, log, wood, leaves):
    return {'type': 'dinosaurs:prehistoric_tree', 'shape': shape, 'min_height': lo, 'max_height': hi, 'log': state(log), 'wood': state(wood), 'leaves': leaves}
def spread(n): return {'type': 'minecraft:trapezoid', 'min': -n, 'max': n, 'plateau': 0}
def place(name, feature, count=None, rarity=None, patch=None, reach=6, dry=True, extra=(), glades=0):
    p = []
    if rarity: p.append({'type': 'minecraft:rarity_filter', 'chance': rarity})
    if count: p.append({'type': 'minecraft:count', 'count': count})
    if glades:      # 'count' per chunk in the thick of the wood on top of none in the clearings
        p = [{'type': 'minecraft:noise_threshold_count', 'noise_level': -0.1, 'below_noise': 0, 'above_noise': glades}] if count == 1 else \
            [{'type': 'minecraft:noise_threshold_count', 'noise_level': -0.1, 'below_noise': 1, 'above_noise': glades}]
    p.append({'type': 'minecraft:in_square'})
    if dry: p.append({'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0})
    p += [{'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING_NO_LEAVES' if patch else 'OCEAN_FLOOR'}, {'type': 'minecraft:biome'}]
    if patch:
        p += [{'type': 'minecraft:count', 'count': patch}, {'type': 'minecraft:offset', 'x': spread(reach), 'y': spread(2), 'z': spread(reach)},
              {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:matching_block_tag', 'tag': 'minecraft:air'}}]
    write(f'feature/{name}', feature); write(f'placed_feature/{name}', {'feature': f'dinosaurs:{name}', 'placement': p + list(extra)})
def plants(*pairs): return {'type': 'minecraft:simple_block', 'to_place': weighted(*pairs)}

jungle = weighted((state('jungle_leaves'), 7), (state('azalea_leaves'), 2))
magnolia = weighted((state('dinosaurs:magnolia_leaves'), 5), (state('azalea_leaves'), 2))
needles, spikes = weighted((state('dinosaurs:redwood_leaves'), 1)), weighted((state('dinosaurs:araucaria_leaves'), 1))
redwood = lambda lo, hi: tree('redwood', lo, hi, 'dinosaurs:redwood_log', 'dinosaurs:redwood_wood', needles)
araucaria = lambda lo, hi: tree('araucaria', lo, hi, 'dinosaurs:araucaria_log', 'dinosaurs:araucaria_wood', spikes)
place('tree_redwood', redwood(40, 62), count=1)
place('tree_redwood_sparse', redwood(32, 48), rarity=12)
place('tree_redwood_young', redwood(14, 26), rarity=2)
place('tree_araucaria', araucaria(17, 31), count=1)
place('tree_araucaria_sparse', araucaria(18, 32), rarity=5)
place('tree_snag', tree('snag', 5, 12, 'dinosaurs:araucaria_log', 'dinosaurs:araucaria_wood', spikes), rarity=2)
place('tree_giant', tree('giant', 22, 34, 'jungle_log', 'jungle_wood', jungle), rarity=2)
place('tree_canopy', tree('canopy', 12, 24, 'jungle_log', 'jungle_wood', jungle), count=2)
place('tree_canopy_sparse', tree('canopy', 9, 19, 'jungle_log', 'jungle_wood', jungle), rarity=5)
def wild(kind): return {'type': 'dinosaurs:wilderness', 'kind': kind}
place('waterfall', wild('waterfall'), count=3)
place('boulders', wild('boulders'), rarity=5)
place('boulders_many', wild('boulders'), rarity=2)
place('fallen_giant', wild('fallen_giant'), rarity=7)
place('bones', wild('bones'), rarity=260)
place('tree_magnolia', tree('spreading', 7, 13, 'pale_oak_log', 'pale_oak_wood', magnolia), count=2)
place('tree_magnolia_sparse', tree('spreading', 5, 8, 'pale_oak_log', 'pale_oak_wood', magnolia), rarity=9)
fir = lambda lo, hi: tree('fir', lo, hi, 'spruce_log', 'spruce_wood', weighted((state('dinosaurs:fir_leaves'), 1)))
place('tree_fir', fir(17, 33), count=2, glades=5)
place('tree_fir_few', fir(10, 22), rarity=2)
place('tree_fir_snow', fir(12, 27), count=1, glades=5)
place('tree_redwood_grove', redwood(44, 66), count=1, glades=2)
place('tree_ginkgo', tree('ginkgo', 11, 20, 'dinosaurs:araucaria_log', 'dinosaurs:araucaria_wood', weighted((state('dinosaurs:ginkgo_leaves'), 1))), rarity=4)
place('hot_spring', wild('hot_spring'), rarity=26)
place('hot_spring_rare', wild('hot_spring'), rarity=90)
place('ice_blocks', wild('ice_blocks'), rarity=18)
fern_leaves = weighted((state('jungle_leaves'), 1))
place('tree_fern', tree('tree_fern', 5, 11, 'mangrove_log', 'mangrove_wood', fern_leaves), count=2)
place('tree_fern_sparse', tree('tree_fern', 4, 10, 'mangrove_log', 'mangrove_wood', fern_leaves), rarity=2)
place('fallen_log', {'type': 'minecraft:fallen_tree', 'trunk_provider': weighted((state('jungle_log'), 1)),
      'log_length': {'type': 'minecraft:uniform', 'min_inclusive': 5, 'max_inclusive': 10}, 'stump_decorators': [], 'log_decorators': []}, rarity=3)
low, up = {'half': 'lower'}, {}
place('ground_ferns', plants((state('fern'), 5), (state('large_fern', **low), 4), (state('short_grass'), 3), (state('dinosaurs:cycad'), 1)), count=7, patch=40, reach=7)
place('meadow_cover', plants((state('short_grass'), 9), (state('fern'), 5), (state('tall_grass', **low), 2), (state('large_fern', **low), 2), (state('dinosaurs:cycad'), 1)), count=8, patch=40, reach=7)
place('big_ferns', plants((state('dinosaurs:giant_fern'), 1)), count=3, patch=9, reach=6)
place('big_ferns_few', plants((state('dinosaurs:giant_fern'), 4), (state('dinosaurs:giant_leaf'), 1)), rarity=2, patch=7, reach=5)
place('big_leaves', plants((state('dinosaurs:giant_leaf'), 1)), count=1, patch=7, reach=5)
place('cycads', plants((state('dinosaurs:cycad'), 1)), rarity=2, patch=10, reach=4)
place('horsetails', plants((state('dinosaurs:horsetail', **low), 1)), rarity=2, patch=30, reach=4, dry=False)
place('grove_flowers', plants((state('pink_petals', flower_amount='4', facing='north'), 3), (state('pink_petals', flower_amount='3', facing='east'), 3),
      (state('azure_bluet'), 1), (state('oxeye_daisy'), 1)), count=2, patch=40, reach=6)
place('meadow_flowers', plants((state('wildflowers', flower_amount='4', facing='north'), 4), (state('azure_bluet'), 1), (state('dandelion'), 1)), rarity=3, patch=34, reach=6)
place('ash_scrub', plants((state('dead_bush'), 3), (state('fern'), 1)), rarity=3, patch=12, reach=6)

place('forest_cover', plants((state('fern'), 9), (state('large_fern', half='lower'), 4), (state('short_grass'), 4), (state('leaf_litter', segment_amount='3', facing='north'), 3),
      (state('sweet_berry_bush', age='3'), 1), (state('brown_mushroom'), 1)), count=6, patch=34, reach=7)
place('peak_cover', plants((state('short_grass'), 5), (state('fern'), 2), (state('azure_bluet'), 1)), count=2, patch=22, reach=6)
place('dune_cover', plants((state('short_grass'), 6), (state('tall_grass', **low), 3), (state('fern'), 1)), count=5, patch=30, reach=6)
place('beach_scrub', plants((state('dead_bush'), 3), (state('short_dry_grass'), 2)), rarity=2, patch=10, reach=7)
place('driftwood', {'type': 'minecraft:fallen_tree', 'trunk_provider': weighted((state('dinosaurs:araucaria_log'), 2), (state('pale_oak_log'), 1)),
      'log_length': {'type': 'minecraft:uniform', 'min_inclusive': 4, 'max_inclusive': 8}, 'stump_decorators': [], 'log_decorators': []}, rarity=9)
# The far lands.
write('placed_feature/mangroves', {'feature': 'minecraft:mangrove', 'placement': [{'type': 'minecraft:count', 'count': 2}, {'type': 'minecraft:in_square'},
      {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 2}, {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}, {'type': 'minecraft:biome'},
      {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:would_survive', 'state': 'minecraft:mangrove_propagule'}}]})
place('reed_beds', plants((state('dinosaurs:horsetail', **low), 5), (state('sugar_cane'), 2), (state('tall_grass', **low), 1)), count=4, patch=40, reach=5, dry=False)
place('lily_pads', plants((state('lily_pad'), 1)), count=3, patch=24, reach=6, dry=False)
place('swamp_cover', plants((state('fern'), 5), (state('short_grass'), 5), (state('moss_carpet'), 3), (state('large_fern', **low), 2), (state('brown_mushroom'), 1),
      (state('firefly_bush'), 1)), count=6, patch=34, reach=7)
place('tree_dead', tree('snag', 6, 14, 'pale_oak_log', 'pale_oak_wood', spikes), rarity=7)
place('hot_vents', wild('hot_vent'), rarity=5)
place('fossil_beds', wild('fossil_bed'), rarity=9)
place('stone_arches', wild('stone_arch'), rarity=14)
place('canyon_fossils', wild('canyon_fossils'), rarity=5)
place('sea_caves', wild('sea_cave'), rarity=22, dry=False)
place('dry_scrub', plants((state('dead_bush'), 3), (state('short_dry_grass'), 4), (state('tall_dry_grass'), 2), (state('dinosaurs:cycad'), 1)), count=2, patch=16, reach=7)
place('snow_cover', plants((state('fern'), 3), (state('sweet_berry_bush', age='2'), 2), (state('short_grass'), 2)), rarity=2, patch=16, reach=6)

# ---- biomes ----------------------------------------------------------------------------------------------------
ORES = [f for f in vanilla('biome/jungle')['features'][6] if 'magma' not in f]
ORDER = ['dinosaurs:sea_caves', 'dinosaurs:fossil_beds', 'dinosaurs:stone_arches', 'dinosaurs:canyon_fossils', 'dinosaurs:hot_vents', 'dinosaurs:waterfall', 'dinosaurs:hot_spring', 'dinosaurs:hot_spring_rare', 'dinosaurs:ice_blocks', 'dinosaurs:bones', 'dinosaurs:boulders', 'dinosaurs:boulders_many', 'dinosaurs:fallen_giant', 'dinosaurs:tree_redwood_grove', 'dinosaurs:tree_redwood', 'dinosaurs:tree_redwood_sparse', 'dinosaurs:tree_ginkgo', 'dinosaurs:tree_fir', 'dinosaurs:tree_fir_snow', 'dinosaurs:tree_fir_few',
         'dinosaurs:tree_araucaria', 'dinosaurs:tree_araucaria_sparse', 'dinosaurs:tree_snag', 'dinosaurs:tree_redwood_young', 'dinosaurs:tree_giant', 'dinosaurs:tree_canopy', 'dinosaurs:tree_canopy_sparse', 'dinosaurs:tree_magnolia', 'dinosaurs:tree_magnolia_sparse',
         'dinosaurs:tree_dead', 'dinosaurs:mangroves', 'dinosaurs:tree_fern', 'dinosaurs:tree_fern_sparse', 'dinosaurs:fallen_log', 'dinosaurs:reed_beds', 'dinosaurs:lily_pads', 'dinosaurs:swamp_cover', 'dinosaurs:dry_scrub', 'dinosaurs:horsetails', 'dinosaurs:cycads', 'dinosaurs:grove_flowers',
         'dinosaurs:meadow_flowers', 'dinosaurs:ash_scrub', 'dinosaurs:big_ferns', 'dinosaurs:big_ferns_few', 'dinosaurs:big_leaves', 'dinosaurs:forest_cover', 'dinosaurs:peak_cover', 'dinosaurs:snow_cover', 'dinosaurs:dune_cover', 'dinosaurs:beach_scrub', 'dinosaurs:driftwood', 'dinosaurs:ground_ferns', 'dinosaurs:meadow_cover', 'minecraft:patch_sugar_cane',
         'minecraft:patch_waterlily', 'minecraft:kelp_cold', 'minecraft:kelp_warm', 'minecraft:seagrass_warm', 'minecraft:seagrass_deep', 'minecraft:seagrass_river', 'minecraft:patch_firefly_bush_near_water', 'minecraft:vines']
def spawn(t, lo, hi, w): return {'type': t, 'weight': w, 'count': {'type': 'minecraft:uniform', 'min_inclusive': lo, 'max_inclusive': hi}}
SMALL = [spawn('minecraft:chicken', 2, 3, 2), spawn('minecraft:rabbit', 2, 3, 2)]
FISH = [spawn('minecraft:tropical_fish', 4, 8, 20), spawn('minecraft:salmon', 2, 4, 8)]
def make_biome(name, veg, grass, leaves, sky, fog, water, creatures, air, particles=None, temp=0.95, haze=(30, 480), deep='#2c5f50', fish=None, music='jungle', rain=True):
    names = {v if ':' in v else f'dinosaurs:{v}' for v in veg}
    assert names <= set(ORDER), names - set(ORDER)
    attrs = {
        'minecraft:audio/background_music': {'default': {'sound': f'minecraft:music.overworld.{music}', 'min_delay': 12000, 'max_delay': 24000}},
        'minecraft:audio/ambient_sounds': {'loop': f'dinosaurs:air.{air}'},
        # Wildlife.java fills new land with herds; these spawns only refill it later.
        'minecraft:gameplay/creature_world_gen_spawn_probability': 0.03,
        'minecraft:gameplay/natural_mob_spawns': {'modifier': 'overlay', 'argument': {'spawn_costs': {}, 'spawns_by_category': {
            'creature': creatures, 'monster': [], 'water_creature': [], 'water_ambient': fish if fish is not None else FISH[1:] if temp < 0.6 else FISH}}},
        'minecraft:visual/sky_color': sky, 'minecraft:visual/fog_color': fog, 'minecraft:visual/water_fog_color': deep,
        'minecraft:visual/fog_start_distance': float(haze[0]), 'minecraft:visual/fog_end_distance': float(haze[1]), 'minecraft:visual/sky_fog_end_distance': 420.0}
    if particles: attrs['minecraft:visual/ambient_particles'] = {'modifier': 'append', 'argument': [{'particle': {'type': p}, 'probability': c} for p, c in particles]}
    write(f'biome/{name}', {'attributes': attrs, 'carvers': ['minecraft:cave', 'minecraft:cave_extra_underground'], 'downfall': 0.9, 'temperature': temp,
        'has_precipitation': rain, 'effects': {'water_color': water, 'grass_color': grass, 'foliage_color': leaves},
        'features': [[], [], [], [], [], [], ORES, [], [] if name == 'volcano_slopes' or temp < 0 else ['minecraft:spring_water'], [f for f in ORDER if f in names], ['minecraft:freeze_top_layer']]})

REX, TRIKE, BRACHIO, PARA, ANKY, RAPTOR, PTERA, GALLI, STEGO, ALLO, PACHY, NANUQ, DIPLO, COMPY = (f'dinosaurs:{n}' for n in ('tyrannosaurus', 'triceratops', 'brachiosaurus', 'parasaurolophus', 'ankylosaurus', 'velociraptor', 'pteranodon', 'gallimimus',
    'stegosaurus', 'allosaurus', 'pachyrhinosaurus', 'nanuqsaurus', 'diplodocus', 'compsognathus'))
POLLEN, MIST = ('dinosaurs:pollen', 0.004), ('dinosaurs:mist', 0.0003)
make_biome('cretaceous_delta', ['bones', 'boulders', 'tree_redwood_sparse', 'tree_araucaria_sparse', 'tree_canopy_sparse', 'tree_magnolia_sparse', 'tree_fern_sparse', 'horsetails', 'cycads',
           'meadow_flowers', 'big_ferns_few', 'meadow_cover', 'fallen_log', 'minecraft:patch_sugar_cane', 'minecraft:patch_firefly_bush_near_water'],
           '#86b049', '#5f9a34', '#86bfe6', '#dfdcc4', '#3f8f86', SMALL + [spawn(TRIKE, 4, 6, 5), spawn(PARA, 4, 6, 5), spawn(BRACHIO, 1, 3, 3), spawn(REX, 1, 1, 2), spawn(GALLI, 6, 9, 5), spawn(DIPLO, 3, 4, 1), spawn(COMPY, 4, 7, 3)], 'delta', [POLLEN], haze=(40, 560))
make_biome('delta_river', ['horsetails', 'minecraft:patch_waterlily', 'minecraft:seagrass_river', 'minecraft:patch_sugar_cane', 'minecraft:patch_firefly_bush_near_water'],
           '#86b049', '#5f9a34', '#86bfe6', '#d8dcc8', '#3f8f86', SMALL + [spawn(PTERA, 2, 4, 2)], 'delta', [('dinosaurs:mist', 0.0002)], haze=(30, 480))
make_biome('magnolia_grove', ['boulders', 'tree_magnolia', 'tree_redwood_sparse', 'tree_fern_sparse', 'cycads', 'grove_flowers', 'big_ferns_few', 'meadow_cover', 'fallen_log'],
           '#93b850', '#6ca23c', '#92c3e8', '#ecd9cb', '#48958c', SMALL + [spawn(PARA, 4, 6, 5), spawn(TRIKE, 3, 5, 3), spawn(RAPTOR, 3, 3, 1), spawn(GALLI, 5, 7, 2), spawn(COMPY, 4, 8, 4), spawn('dinosaurs:therizinosaurus', 1, 2, 1), spawn('dinosaurs:troodon', 3, 4, 1), spawn('dinosaurs:iguanodon', 3, 5, 3), spawn('dinosaurs:microraptor', 2, 4, 2)], 'delta', [('dinosaurs:pollen', 0.006)], haze=(30, 420))
make_biome('jungle_edge', ['waterfall', 'boulders', 'tree_redwood', 'tree_redwood_young', 'tree_giant', 'tree_canopy', 'tree_fern', 'fallen_giant', 'fallen_log', 'cycads', 'big_ferns', 'big_leaves', 'ground_ferns', 'minecraft:vines'],
           '#5f9a35', '#3f8427', '#7fb3d6', '#b9c9a8', '#37806c', SMALL + [spawn(RAPTOR, 3, 5, 5), spawn(REX, 1, 1, 3), spawn(ANKY, 1, 2, 2), spawn(PARA, 3, 5, 2), spawn('dinosaurs:therizinosaurus', 1, 1, 1), spawn('dinosaurs:iguanodon', 2, 4, 2)], 'jungle', [POLLEN, MIST], haze=(12, 300))
make_biome('volcano_slopes', ['boulders', 'tree_snag', 'ash_scrub', 'tree_fern_sparse'], '#8c9a52', '#6f8740', '#a7adb0', '#b9a596', '#4c7f7c', [spawn('minecraft:rabbit', 1, 2, 1), spawn(ANKY, 2, 3, 4), spawn(PTERA, 2, 3, 2)], 'volcano',
           particles=[('minecraft:white_ash', 0.03), ('minecraft:ash', 0.02)], temp=1.6, haze=(20, 420))
make_biome('stone_towers', ['waterfall', 'boulders_many', 'tree_araucaria_sparse', 'tree_canopy', 'tree_fern', 'fallen_log', 'big_ferns', 'big_leaves', 'ground_ferns', 'minecraft:vines'],
           '#6aa13a', '#478b2d', '#8fbcd4', '#cfd8cc', '#3c8a7a', SMALL + [spawn(PTERA, 3, 5, 5), spawn(RAPTOR, 3, 4, 2), spawn(ANKY, 1, 2, 2)], 'jungle', [POLLEN, ('dinosaurs:mist', 0.0005)], haze=(8, 260))
make_biome('cloud_highlands', ['waterfall', 'boulders_many', 'tree_redwood_sparse', 'tree_araucaria', 'tree_fern_sparse', 'cycads', 'big_ferns_few', 'meadow_cover', 'fallen_log'],
           '#7ba646', '#568f36', '#9cc4dc', '#d8dedb', '#4a94a0', SMALL + [spawn(BRACHIO, 2, 3, 4), spawn(PTERA, 3, 5, 3), spawn(ANKY, 2, 3, 2)], 'highlands', [('dinosaurs:mist', 0.0004)], temp=0.8, haze=(20, 380))
make_biome('hidden_valley', ['boulders', 'tree_magnolia_sparse', 'tree_araucaria_sparse', 'tree_fern_sparse', 'tree_canopy_sparse', 'cycads', 'grove_flowers', 'meadow_flowers', 'big_ferns_few', 'meadow_cover',
           'minecraft:patch_firefly_bush_near_water'], '#9cc653', '#6dab3c', '#93cdf0', '#e8e6c6', '#43a099', SMALL + [spawn(PARA, 3, 5, 5), spawn(TRIKE, 3, 4, 4), spawn(BRACHIO, 1, 2, 2), spawn(GALLI, 5, 7, 3)], 'delta',
           [('dinosaurs:pollen', 0.008)], haze=(40, 420))

# The Conifer Valleys and the Snowlands.
make_biome('conifer_valleys', ['waterfall', 'boulders', 'hot_spring_rare', 'tree_redwood_grove', 'tree_fir', 'tree_fir_few', 'tree_ginkgo', 'fallen_giant', 'horsetails', 'big_ferns_few', 'forest_cover'],
           '#6f9a4e', '#4f8040', '#8fb4cf', '#c2cfd0', '#3a7788', SMALL + [spawn(STEGO, 2, 4, 5), spawn(ALLO, 2, 2, 2), spawn(PTERA, 2, 3, 1), spawn(DIPLO, 3, 4, 1), spawn(COMPY, 4, 6, 3), spawn('dinosaurs:therizinosaurus', 1, 3, 3), spawn('dinosaurs:troodon', 3, 5, 2), spawn('dinosaurs:iguanodon', 3, 5, 2), spawn('dinosaurs:microraptor', 2, 4, 3), spawn('dinosaurs:kentrosaurus', 2, 4, 3)], 'conifer', [('dinosaurs:mist', 0.0002), ('dinosaurs:pollen', 0.001)], temp=0.5, haze=(16, 330))
make_biome('misty_peaks', ['waterfall', 'boulders_many', 'tree_fir_few', 'peak_cover'],
           '#7a9a5a', '#58824a', '#a3bfd4', '#d3dce0', '#3a7788', [spawn('minecraft:goat', 1, 3, 2), spawn(PTERA, 2, 4, 4)], 'highlands', [('dinosaurs:mist', 0.0004)], temp=0.22, haze=(10, 300))
make_biome('mountain_lake', ['horsetails', 'minecraft:patch_waterlily', 'minecraft:seagrass_river'],
           '#6f9a4e', '#4f8040', '#8fb4cf', '#c6d2d4', '#2c6684', SMALL, 'conifer', [('dinosaurs:mist', 0.0004)], temp=0.5, haze=(20, 420))
make_biome('snowfields', ['boulders', 'hot_spring', 'ice_blocks', 'tree_fir_few', 'snow_cover'],
           '#8fa58a', '#6f9080', '#a9c9e6', '#e6eef4', '#3d6f94', [spawn('minecraft:rabbit', 2, 3, 2), spawn('minecraft:fox', 1, 2, 1), spawn(PACHY, 4, 6, 4), spawn(NANUQ, 1, 2, 1)], 'snow', [('minecraft:snowflake', 0.0012)], temp=-0.5, haze=(30, 420))
make_biome('snow_forest', ['boulders', 'hot_spring', 'tree_fir_snow', 'tree_fir_few', 'snow_cover'],
           '#8fa58a', '#6f9080', '#a3c2de', '#dde7ee', '#3d6f94', [spawn('minecraft:rabbit', 2, 3, 2), spawn('minecraft:fox', 1, 2, 2), spawn(NANUQ, 2, 2, 2), spawn(PACHY, 3, 5, 2)], 'snow', [('minecraft:snowflake', 0.0012)], temp=-0.5, haze=(16, 300))
make_biome('ice_sheet', ['ice_blocks'],
           '#8fa58a', '#6f9080', '#b4d2ec', '#e2eef6', '#3d6f94', [], 'snow', [('minecraft:snowflake', 0.002)], temp=-0.7, haze=(30, 420))

# The coast and the open sea. Animals for them come from the main session.
SEA_FISH = [spawn('minecraft:cod', 3, 6, 15), spawn('minecraft:salmon', 2, 4, 5)]
make_biome('cretaceous_coast', ['sea_caves', 'bones', 'boulders', 'driftwood', 'tree_araucaria_sparse', 'tree_fern_sparse', 'cycads', 'beach_scrub', 'dune_cover', 'meadow_cover',
           'minecraft:patch_sugar_cane', 'minecraft:kelp_warm', 'minecraft:seagrass_warm'],
           '#8db552', '#64a03c', '#86c3ea', '#e3e6d6', '#2fa5ad', [], 'delta', [('dinosaurs:mist', 0.0001)], haze=(40, 560), deep='#1f6a74', fish=FISH)
make_biome('open_sea', ['sea_caves', 'minecraft:kelp_cold', 'minecraft:seagrass_deep'],
           '#8db552', '#64a03c', '#83bde8', '#dde6ea', '#2378a8', [], 'highlands', haze=(40, 600), deep='#143f5c', fish=SEA_FISH)

# The warm far lands. Animals for them come from the main session.
FROG = spawn('minecraft:frog', 2, 4, 3)
make_biome('river_swamp', ['bones', 'mangroves', 'tree_fern_sparse', 'fallen_log', 'reed_beds', 'lily_pads', 'swamp_cover', 'big_leaves', 'minecraft:patch_sugar_cane',
           'minecraft:seagrass_river', 'minecraft:patch_firefly_bush_near_water', 'minecraft:vines'],
           '#6a7c3c', '#56702f', '#93aebb', '#b4b9a2', '#5d6a3c', [FROG, spawn(PARA, 3, 5, 4), spawn(PTERA, 2, 3, 2), spawn('dinosaurs:sarcosuchus', 1, 1, 2), spawn('dinosaurs:baryonyx', 1, 2, 3), spawn('dinosaurs:spinosaurus', 1, 1, 2), spawn('dinosaurs:troodon', 3, 4, 2)], 'jungle',
           [('dinosaurs:mist', 0.0004), ('dinosaurs:pollen', 0.002)], temp=0.85, haze=(16, 300), deep='#2e3a22', music='swamp')
make_biome('volcanic_badlands', ['bones', 'fossil_beds', 'hot_vents', 'tree_dead', 'ash_scrub'],
           '#8c8a5a', '#6f7a48', '#b0a69c', '#a8978a', '#4c7f7c', [spawn(ANKY, 2, 3, 3), spawn(PTERA, 2, 3, 2), spawn('dinosaurs:protoceratops', 3, 5, 6), spawn('dinosaurs:oviraptor', 1, 2, 3), spawn('dinosaurs:quetzalcoatlus', 1, 2, 1), spawn('dinosaurs:carnotaurus', 1, 1, 2)], 'volcano',
           [('minecraft:white_ash', 0.02), ('minecraft:ash', 0.015)], temp=1.6, haze=(24, 360), music='badlands')
make_biome('red_canyons', ['stone_arches', 'canyon_fossils', 'tree_dead', 'dry_scrub', 'cycads'],
           '#b8a55a', '#9a9a4a', '#8ec2ea', '#e8d2b4', '#3f8f86', [spawn(GALLI, 5, 8, 3), spawn(RAPTOR, 2, 3, 2), spawn('dinosaurs:dilophosaurus', 2, 3, 4), spawn('dinosaurs:pachycephalosaurus', 2, 4, 5), spawn('dinosaurs:quetzalcoatlus', 1, 2, 2), spawn('dinosaurs:deinonychus', 3, 4, 2)], 'highlands',
           None, temp=1.4, haze=(60, 620), music='desert', rain=False)

ZONES = ['delta_river', 'cretaceous_delta', 'magnolia_grove', 'jungle_edge', 'volcano_slopes', 'stone_towers', 'cloud_highlands', 'hidden_valley',
         'conifer_valleys', 'misty_peaks', 'mountain_lake', 'snowfields', 'snow_forest', 'ice_sheet', 'cretaceous_coast', 'open_sea',
         'river_swamp', 'volcanic_badlands', 'red_canyons']
preset = vanilla('world_preset/normal')
preset['dimensions']['minecraft:overworld']['generator'] = {'type': 'minecraft:noise', 'settings': 'dinosaurs:prehistoric', 'biome_source': {
    'type': 'minecraft:multi_noise', 'biomes': [{'biome': f'dinosaurs:{b}', 'parameters': {'temperature': 0.0, 'humidity': 0.0,
        'continentalness': i * 0.125 - 1, 'erosion': 0.0, 'weirdness': 0.0, 'depth': 0.0, 'offset': 0.0}} for i, b in enumerate(ZONES)]}}
write('world_preset/prehistoric', preset)
print('ok')
