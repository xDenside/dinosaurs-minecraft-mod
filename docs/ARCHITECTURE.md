# Architecture

The mod is built to grow to about 30 species and 10 regions without each addition costing more than the last.

```
src/main/java/com/xdenside/dinosaurs/
  DinosaursMod.java          entry point, wires registries and listeners only
  DinosaursModClient.java    client-only wiring: models, renderers, config screen
  config/                    DinoConfig: toggles for every survival extra
  registry/                  ModEntities, ModItems, ModBlocks, ModCreativeTabs
  entity/dinosaur/           DinosaurEntity (shared base), DinosaurSpecies (per-species numbers),
                             Species (the species list), BehaviorClass, Era
  entity/ai/                 BehaviorGoals: builds a dinosaur's brain from its behavior class
  world/                     keys for the data-driven world generation
  client/model, renderer     models and renderers (generic DinosaurRenderer)

src/main/resources/
  assets/dinosaurs/          textures, models, item definitions, translations
  data/dinosaurs/worldgen/   the Prehistoric world preset and region biomes (JSON)
  data/minecraft/tags/...    adds Prehistoric to the World Type button
```

## Adding a dinosaur

1. Add a `DinosaurSpecies` constant in `Species` and put it in `Species.ALL`. The entity type, attributes,
   spawn rules and spawn egg are generated from that list.
2. Add a model, a texture in `assets/dinosaurs/textures/entity/`, and one renderer line in `DinosaursModClient`.
3. Add translations and a spawn egg texture plus item model.
4. Add it to the `natural_mob_spawns` of the biomes it lives in.

## Behavior classes

Each species has one `BehaviorClass` (apex predator, pack hunter, herd grazer, ...). `BehaviorGoals` turns the
class into AI goals; species numbers (speed, senses, damage) make each one a variation. New behaviors are new
goal classes in `entity/ai`, switched on per class.

## World generation

The world is data first. `world_preset/prehistoric.json` replaces the overworld; each region is a biome JSON.
Phase 0 has one placeholder biome everywhere. Phase 1 brings custom noise settings, terrain and trees for the
Cretaceous Delta, and later a region-scale biome source that places many regions at random.

## Planned additions

- Animation library (GeckoLib or similar) and Blockbench models, once it has a 26.3 build (Phase 1).
- Data generation for models, lang and loot tables once there is enough content to make it worth it.
