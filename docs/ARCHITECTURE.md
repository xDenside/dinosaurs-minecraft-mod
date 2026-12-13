# Architecture

The mod is built to grow to about 30 species and 10 regions without each addition costing more than the last.

```
src/main/java/com/xdenside/dinosaurs/
  DinosaursMod.java          entry point, wires registries and listeners only
  DinosaursModClient.java    client-only wiring: models, renderers, config screen
  config/                    DinoConfig: toggles for every survival extra
  registry/                  ModEntities, ModItems, ModBlocks, ModSounds, ModCreativeTabs
  entity/dinosaur/           DinosaurEntity (shared base), DinosaurSpecies (per-species numbers),
                             Species (the species list), BehaviorClass, Era
                             HeavyDinosaurEntity (shared by all giants: moods, actions, footfalls), ApexPredatorEntity,
                             HerdGrazerEntity (leader, calves, thirst) with HerdStyle (fights, flees, swings, ignores),
                             PackHunterEntity, FlyerEntity
                             CompanionEntity with its Bond (trust, growing, orders, saved), MountEntity with MountStyle (seats, speeds, jump and attack keys)
  entity/ai/                 BehaviorGoals: builds a dinosaur's brain from its behavior class
                             ApexHuntGoal (stalk, roar, charge, bite), PatrolGoal, RetreatGoal, ChargeRun (shared charge),
                             HerdDefendGoal (warn, charge, gore), HerdLifeGoals (follow, graze, wander, drink, flee, stomp),
                             PackHuntGoal, PackFollowGoal, CompanionGoals (follow, stay, defend a friend)
  nest/                      NestBlock (eggs, angry parents), EggBlock and EggBlockEntity (warmth, hatching)
  network/                   RideAttack: the rider's attack key, sent to the server
  test/                      CompanionTests, run by ./gradlew runGameTestServer
  world/                     types the JSON world files use, SpawnVista (where players start and the opening herds),
                             Wildlife (animal groups placed in newly generated chunks, by zone)
  world/delta/               DeltaTerrain: shape of the Cretaceous Delta, plain Java without Minecraft classes
  world/feature/             PrehistoricTreeFeature: trees built from silhouettes
  client/dev/                ShotRunner: automatic screenshots, development only
  client/model, renderer     models and renderers (HeavyDinosaurRenderer for the giants)

src/main/resources/
  assets/dinosaurs/          textures, models, item definitions, translations
  data/dinosaurs/worldgen/   the Prehistoric world preset and region biomes (JSON)
  data/minecraft/tags/...    adds Prehistoric to the World Type button
```

## Adding a dinosaur

1. Add a `DinosaurSpecies` constant in `Species` and put it in `Species.ALL`. The entity type, attributes,
   spawn rules and spawn egg are generated from that list.
2. Write `tools/dinos/<species>.py` with `dinokit`: bones, boxes and a painter. It writes the texture and the
   `<Species>Geometry` class, and draws a preview without starting the game.
3. Write the `<Species>Model` that moves it, and one renderer line in `DinosaursModClient`.
4. Add translations and a spawn egg texture plus item model.
5. Add it to the biomes it lives in, in `tools/gen_delta_data.py`, and to its zones in `Wildlife`.

GeckoLib has no 26.3 build, so models use the game's own model parts.

## Behavior classes

Each species has one `BehaviorClass` (apex predator, pack hunter, herd grazer, ...). `BehaviorGoals` turns the
class into AI goals; species numbers (speed, senses, damage) make each one a variation. New behaviors are new
goal classes in `entity/ai`, switched on per class.

## Taming another species

Trust, orders and growing work for every `CompanionEntity`: add an item tag `<species>_food`. Nests and eggs: add the species to the loop
in `ModBlocks` and to `SHELLS`, `MUDS`, `LITTERS`, `TWIGS` in `tools/gen_nest_art.py`. Riding: a `MountStyle`, a `saddle` bone painted with
`tools/dinos/saddlery.py`, and a saddle recipe. `PackHunterEntity` is the example of a companion that hunts and cannot be won over in the wild.

## Flickering faces

Two boxes with faces in the same plane flicker. `dinokit` finds them (also in bent poses) and swells one box by a fraction of a pixel;
each script prints how many are left, which should be 0.

## World generation

`DeltaTerrain` decides height, zone, lava and shore for every column. `dinosaurs:delta` hands those values to the JSON
files: noise settings, the seven Delta biomes and the surface rules. Caves and ores come from the normal overworld.

The files in `data/dinosaurs/worldgen` are generated: edit `tools/gen_delta_data.py` and run it. Same for blocks
(`tools/gen_block_art.py`; nest, egg, hide and saddle in `tools/gen_nest_art.py`). Later regions get their own terrain class plus a region-scale chooser.

## Tools

- `java tools/PreviewTerrain.java` style map: see the comment at the top of the file.
- `python3 tools/dinos/tyrannosaurus.py preview.png` (or `triceratops.py`): rebuild a dinosaur and draw it.
- `./gradlew runShots -Pshots=vista` (or `rex`, `hunt`, `hero`, `trike`, `herd`, `nosy`, `new`, `land`, `life`, `fights`, `flee`, `companion`, `nest`, `raise`, `charge`, `mounts`, `raptor`, `fetch`, `wildnests`): the game builds a world, follows `tools/shots/<name>.txt`,
  saves pictures in `run-shots/screenshots` and quits. Muted, and its window stays in the background.

## Sounds

Every sound must be a real recording or human-made synth with a CC0 or CC-BY licence (or US public domain), credited. No AI audio.
`tools/sounds/build_sounds.py` cuts, slows and layers the recordings (Freesound previews, Wikimedia Commons and nps.gov files, kept in `tools/sounds/cache`,
not in git) and writes the `.ogg` files, `sounds.json`, the subtitles and `sounds/credits.txt`, which ships inside the mod.
The quiet `air.*` loops are the background of each biome, built in `airs()`.
To add a sound: read the recording's page for its licence and any mention of AI, add it to `SOURCES`, add a recipe in
`sounds()`, run the script, and add the name to `ModSounds`. `./gradlew runShots -Pshots=sounds` plays them all and logs each file.
