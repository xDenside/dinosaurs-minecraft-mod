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
                             HeavyDinosaurEntity (shared by all giants: moods, actions, footfalls), ApexPredatorEntity with HunterStyle (T. rex, Allosaurus, Nanuqsaurus: seats, bite, roar or leap, pairs),
                             HerdGrazerEntity (leader, calves, thirst) with HerdStyle (fights, flees, swings, ignores),
                             PackHunterEntity, FlyerEntity, CompsognathusEntity (a small HerdGrazer: carries food in its mouth, eats it later)
                             CompanionEntity with its Bond (trust, growing, orders, saved), MountEntity with MountStyle (seats, speeds, jump and attack keys),
                             TowerEntity (Brachiosaurus: side-by-side seats, cargo, look-out). FlyerEntity is a companion too; its rider's game does the flying
                             SwimmerEntity (Plesiosaurus, Mosasaurus): steers itself through the water without a path; its rider's game does the
                             swimming and the saddle gives conduit power; the Mosasaurus circles, strikes and backs off, only where the water is DEEP
  entity/ai/                 BehaviorGoals: builds a dinosaur's brain from its behavior class
                             ApexHuntGoal (stalk, roar, charge, bite), PatrolGoal, RetreatGoal, ChargeRun (shared charge),
                             HerdDefendGoal (warn, charge, gore), HerdLifeGoals (follow, graze, wander, drink, flee, stomp),
                             MeatGoal (wild T. rex eats dropped meat), PackHuntGoal, PackFollowGoal, CompanionGoals (follow, stay, defend a friend),
                             CompyGoals (snatch food, run off with it, bring it to a friend, trail a player and freeze when watched)
  journal/                   FieldJournal (shared notes, saved with the world, sent to everyone), JournalNotes, Note, JournalItem
  nest/                      NestBlock (eggs, angry parents), EggBlock and EggBlockEntity (warmth, hatching)
  home/                      TroughBlock and TroughBlockEntity (who eats what: TroughGoal), NestBedBlock (joins sideways, heals in the morning)
  mixin/                     BiomeMixin: hot springs do not freeze. The only mixin; prefer events
  network/                   RideAttack: the rider's attack key, sent to the server. JournalSync: the journal, sent to the players.
                             NameDinosaur: a name written in NameScreen
  test/                      CompanionTests, run by ./gradlew runGameTestServer
  world/                     types the JSON world files use, SpawnVista (where players start and the opening herds),
                             Wildlife (animal groups placed in newly generated chunks, by zone)
  world/site/                places worth finding: Site (the kinds and where they may stand), Sites (where they are, worked out from the land alone),
                             SiteLog (which are built, saved with the world), one builder each: Lair, TarPit, Titan (the valley needs none)
  world/delta/               DeltaTerrain: shape of the Cretaceous Delta, plain Java without Minecraft classes
  world/feature/             PrehistoricTreeFeature: trees built from silhouettes
  client/dev/                ShotRunner: automatic screenshots, development only
  client/journal/            the open book, its key and the "new note" pop-up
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

`tools/dinos/theropod.py` is the shared body of the mid-size hunters. `dinokit.skin(..., fur=...)` paints a shaggy coat; `Species.shaggy` makes it warm.

GeckoLib has no 26.3 build, so models use the game's own model parts.

## Behavior classes

Each species has one `BehaviorClass` (apex predator, pack hunter, herd grazer, ...). `BehaviorGoals` turns the
class into AI goals; species numbers (speed, senses, damage) make each one a variation. New behaviors are new
goal classes in `entity/ai`, switched on per class.

## Taming another species

Trust, orders and growing work for every `CompanionEntity`: add an item tag `<species>_food`. Nests and eggs: add the species to the loop
in `ModBlocks` and to `SHELLS`, `MUDS`, `LITTERS`, `TWIGS` in `tools/gen_nest_art.py`. Riding: a `MountStyle`, a `saddle` bone painted with
`tools/dinos/saddlery.py`, and a saddle recipe.
Dyed blankets: `M.save_cloth(name, GROUND)` in the dinosaur's script writes the grey mask that `ClothLayer` colours. `PackHunterEntity` is the example of a companion that hunts and cannot be won over in the wild.

Journal: add the species to `ORDER` in `JournalScreen`, write its `journal.dinosaurs.*` lines, and run `tools/gen_journal_art.py`, which draws the sketches
from the dinosaur models.

## Tools, heat and cold

`tool/` holds the sling, whistle, spear and clothes materials; what the sling throws is set by the tags `sling_stones` and `sling_bait`.
`Warmth.climate` gives a zone's temperature, `target` adds the player's fire, clothes and friends, `step` moves the felt value towards it.
The felt value is a synced attachment and `WarmthOverlay` draws it.
`client/Aurora` draws the northern lights over the cold lands (how bright per biome: `LANDS`) on clear nights, in its own render pass right after the sky
(`RenderLevelStageEvent.AfterSky`, additive, no depth), so land, trees and clouds cover it. No texture: the curtains are coloured strips built each frame.
Icons, recipes and tags: `tools/gen_tool_art.py`.
`Warmth.clothes` counts what is worn: tag `warm_clothes` (hide, leather) 0.24 a piece, `fur_clothes` (the fur coat) 1.05.
Trophies (plate, tooth, fur) come from `ToolKit.trophy`, in code so the young can be left out. The plate shield is a `ShieldItem` with a
`blocks_attacks` component: the game only holds a `ShieldItem` up like a shield in first person. Its model is plain JSON in the place of the
wooden shield's special model, and its first-person poses are turned 180 degrees, because that model is drawn turned round there.

## Game tests

They run side by side on plots at random places, often across a chunk border, and the chunk next door may never tick. Move projectiles by hand,
or keep the chunks around loaded with `setChunkForced` (the compy test does). Animals with their AI on also see the hunters and meat in the
tests next door: the compy test stands on a ledge 40 blocks up.

## Flickering faces

Two boxes with faces in the same plane flicker. `dinokit` finds them (also in bent poses) and swells one box by a fraction of a pixel;
each script prints how many are left, which should be 0.

## World generation

Places: a site is planned from the terrain alone and built once the chunks around it exist; `SiteLog` remembers it. To add one, add it to `Site`,
write a `SiteBuilder`, and for a journal page add it to `JournalNotes.PLACES`, its `journal.dinosaurs.place.*` lines and a 768x480 game picture in
`tools/places`, which `tools/gen_journal_art.py` turns into the drawing. Hidden valleys are part of the land itself (`DeltaTerrain.valleyAt`).

The cold land grows around poles: `firstSnow` is the nearest, `firstForest` the conifer belt before it. Which animal belongs to which land: `JournalNotes.land`.
The sea lies round sea poles on the other side of the start (`brine` = blocks past the coastline; it always gives way to the cold).
`firstShore` is the nearest beach; zones `COAST` (dunes, beach, chalk headlands, stacks, shallows to `shelf`) and `SEA` (25-40 deep, rock reefs);
`openSea`/`coast` test a column, `Zone.sea()` both. Sea animals go in `JournalNotes.SEA_ANIMALS` and the `COAST`/`SEA` rows of `Wildlife`, which puts swimmers in the water of a column (`Wildlife.swimmer`).
`Note.fits` leaves the nest out for them, and everything but SEEN for the Mosasaurus. Shot step `near SPECIES blocks side up` puts the camera by the nearest one.
Shots: `coast beach|cliff|inland N pitch` finds views of the first coast; `tools/shots/sea.txt`. Map: `java -cp <classes> tools/PreviewTerrain.java out.png 1 1200 600 sea`.
In shot scripts `land ZONE rank up pitch` flies to the rank-nearest place of that zone and `find BLOCK dx dy dz` to the nearest such block.

`DeltaTerrain` decides height, zone, lava and shore for every column. `dinosaurs:delta` hands those values to the JSON
files: noise settings, the Delta biomes, the six cold ones and the surface rules. Caves and ores come from the normal overworld.

The files in `data/dinosaurs/worldgen` are generated: edit `tools/gen_delta_data.py` and run it. Same for blocks
(`tools/gen_block_art.py`; nest, egg, hide and saddle in `tools/gen_nest_art.py`; trough and nest bed in `tools/gen_home_art.py`). Later regions get their own terrain class plus a region-scale chooser.

## Tools

- `java tools/PreviewTerrain.java` style map: see the comment at the top of the file.
- `python3 tools/dinos/tyrannosaurus.py preview.png` (or `triceratops.py`): rebuild a dinosaur and draw it.
- `./gradlew runShots -Pshots=vista` (or `rex`, `hunt`, `hero`, `trike`, `herd`, `nosy`, `new`, `land`, `life`, `fights`, `flee`, `companion`, `nest`, `raise`, `charge`, `mounts`, `raptor`, `fetch`, `wildnests`, `tower`, `flight`, `giants`, `swoop`, `journal`, `lair`, `king`, `places`, `pages`, `home`, `family`, `trough`, `icons`, `tools`, `gallimimus`, `warmth`, `cold`, `coldherds`, `fourmore`, `spring`, `feel`, `aurora`, `gear`, `diplodocus`, `migrate`, `sea`, `sea_animals`, `sea_hunt`, `sea_life`, `compy`, `beasts`, `swamp`, `badlands`, `canyon`, `fossils`, `seacave`, `four`, `kit`, `cart`, `check`, `cartride`, `storm`, `alphas`, `digsite`, `newkinds`, `ranch`): the game builds a world, follows `tools/shots/<name>.txt`,
  saves pictures in `run-shots/screenshots` and quits. Muted, and its window stays in the background.

## Sounds

Every sound must be a real recording or human-made synth with a CC0 or CC-BY licence (or US public domain), credited. No AI audio.
`tools/sounds/build_sounds.py` cuts, slows and layers the recordings (Freesound previews, Wikimedia Commons and nps.gov files, kept in `tools/sounds/cache`,
not in git) and writes the `.ogg` files, `sounds.json`, the subtitles and `sounds/credits.txt`, which ships inside the mod.
The quiet `air.*` loops are the background of each biome, built in `airs()`.
To add a sound: read the recording's page for its licence and any mention of AI, add it to `SOURCES`, add a recipe in
`sounds()`, run the script, and add the name to `ModSounds`. `./gradlew runShots -Pshots=sounds` plays them all and logs each file.

## Small animals

The Compsognathus is a `HerdGrazerEntity` with `HerdStyle.COMPSOGNATHUS` (FLEES, but not a `runner()`: each one scatters on its own and the
herd's Follow goal brings them back together). Two hooks let a species change the shared rules: `HerdGrazerEntity.frightRange(player)` (how near a
player may come before the herd runs; compies only mind someone sprinting at them) and `CompanionEntity.mealTrust()` (trust from one meal while
wild). What it carries is its main-hand item; `MouthLayer` draws it for any model that implements `Mouth` (Velociraptor, Compsognathus).
`JournalScreen.PLACES` must be `FIRST` plus the number of animals in `ORDER`: a check at class load throws if a new species is added to one and not the other.

## River swamp, badlands and canyon animals

Six species keep to their own files and two hooks: `Beasts.create` (first thing in `ModEntities.create`) and `BeastGoals.add` (first thing in
`BehaviorGoals.addGoals`). `SarcosuchusEntity` (a companion that is never won: ambush at banks, `Action.BITE` turns into `Action.ROLL`, holding
its prey at the jaws), `BaryonyxEntity` and `DilophosaurusEntity` (pack hunters; `DiloSpit` is the blinding spit), `ProtoceratopsEntity` and
`PachycephalosaurusEntity` (herd grazers; `HerdGrazerEntity.goreReach()` sets how close a defender must get, the Pachycephalosaurus is a
`MountEntity` with the HORNS gift, its charge throws riders off), `OviraptorEntity` (a compy that raids other kinds' nests).
`BipedModel` draws the four bipeds from one set of poses with a `Kind` per species; `ProtoceratopsModel` is a small `TriceratopsModel`.
Model scripts: `tools/dinos/{sarcosuchus,baryonyx,protoceratops,oviraptor,dilophosaurus,pachycephalosaurus}.py` (bipeds share `biped.py`).

## The warm far lands, fossils and storms

`DeltaTerrain.Land` names the swamp, the badlands and the canyons. The first of each is a `Patch` placed in the constructor
(swamp and badlands either side of the snow's direction, the canyons opposite, 1000 to 1250 blocks out); further ones come from `farLand()`,
one chance per 4800-block cell past 2800 blocks. `into()` is how far inside a patch a place is; it keeps 260 blocks from the other lands,
350 from the cold and 150 to 400 from the sea. `swamp()`, `badlands()` and `canyon()` give the height; `Sample.bed` (density channel `bed`)
marks standing swamp water, old lava flows and dry riverbeds for the surface rules. The zones are `SWAMP`, `BADLANDS`, `CANYON`, at the end
of `Zone`; `Zone.far()` is true for them. `ShotRunner`'s `land` step finds views in them, and `middle LAND dx dz up yaw pitch` goes to the middle.

`FarLandFeatures` holds the `WildernessFeature` kinds `HOT_VENT`, `FOSSIL_BED`, `CANYON_FOSSILS`, `STONE_ARCH` and `SEA_CAVE`. Each
stays inside the 3x3 chunks round its start (`within()` for the sea caves, which search furthest). The canyon rock bands are one list,
`BANDS` in `FarLandFeatures` and `CANYON_BANDS` in `tools/gen_delta_data.py`; change both. `VentBlock` smokes on the client through its block entity ticker.

Fossils: `FossilBlock` counts brush strokes in `DUSTED` (12) and settles back by scheduled ticks; `BoneBrushItem` is a vanilla brush that also
strokes fossils every 10 ticks. Finds and the skull kind by land are in `FossilBlock.finds()`. `FossilSkullBlock` is one block per entry of
`JournalNotes.SKULLS`. The journal keys are `fossil/first` and `fossil/<kind>`; the spread `FOSSILS` (4, before the animals) shows them on the left
and the old map (every `JournalNotes.LANDS` lead) on the right. Art, models, loot, recipe and the sea cave chest come from `tools/gen_fossil_art.py`.

`Storms` moves natural lightning in prehistoric worlds onto the tallest tree or highest natural ground within 12 blocks, never near block
entities or tame animals, adds fire to struck crowns, and calls `HerdGrazerEntity.spook()` on wild herds within 48 blocks;
`HerdLifeGoals.Stampede` runs them away from the strike together. `Flood` (saved data) turns soft bank blocks at water level next to
river or swamp water into water while it rains near players (at most 600), and gives every one back once it stops and when the server stops.

## Big mounts, sea friends, the cart, eggs and armour

`SpinosaurusEntity` is an `ApexPredatorEntity` (`HunterStyle.SPINOSAURUS`) that swims: ridden in deep water it goes where the rider looks,
riders get conduit power and stay on (`dismountsUnderwater()`), and a wild one goes after fish. `FlyerEntity.giant()` is the Quetzalcoatlus:
bigger, flies higher, further and faster ridden, and wild ones land now and then to walk and snap up small prey. `SwimmerEntity.pod()`
(Ichthyosaurus) swims beside boats that someone is rowing and leaps; `turtle()` (Archelon) can be stood on (`canBeCollidedWith`) and holds still
under a player. The Ichthyosaurus uses the Mosasaurus bones, so `SeaModels.Mosasaurus` animates it; `SeaModels.Archelon` is its own.

`cart/CartEntity` is a `VehicleEntity` and `ContainerEntity` (27 slots, the chest-boat pattern). The puller's UUID is saved and its id synced;
each tick the cart sets itself `SHAFTS` behind the puller's hitch point and turns towards it. `CartItem` places it, or hitches it at once when
used on a puller. `CartRenderer` draws `CartGeometry` (from `tools/dinos/cart.py`) at `SCALE` and turns the wheels by distance.

Eggs: feeding a grown tame land animal sets `Bond.loveUntil`; `Bond.tick` pairs two of a kind within reach, and `EggBlockEntity.lay()` puts an
egg beside one with both parents' coats. `Coat` is the colour: a tint `HeavyDinosaurRenderer.getModelTint` lays over the texture,
synced on `CompanionEntity`, rolled by `Coat.wild()` at spawn and `Coat.hatch()` from an egg (rare coats only from tame parents).

Armour: `CompanionEntity.isArmoured()`, put on with `ModItems.DINOSAUR_ARMOUR`, cuts damage to 55% (not damage that bypasses armour).
`ArmourLayer` draws `<species>_armour.png` over the animal's own model; dinokit's `save_texture` writes it from the body, neck, tail and head
boxes (`Model.ARMOURED`), so any species script run again gets one.

## Alphas, saddlebags and advancements

Alpha: a synced, saved flag on `CompanionEntity` (`isAlpha()`), rolled (3%) in `finalizeSpawn` only for grown wild hunters on a natural or
chunk-generation spawn; `Alpha:1b` forces it. Size, health, bite and knockback resistance are attribute modifiers on top of the base stats,
so growing up keeps them. `FlagLayer` draws `<species>_alpha.png` (scars from dinokit) over a darker tint; `Bond` won't tame one;
`loot_table/entities/alpha.json` adds the tooth on top of a second roll of the normal table.

Saddlebags: a synced, saved flag plus an 18-slot container saved as `Saddlebags` (apart from the Brachiosaurus deck chest). Every rideable
animal reports `HasCustomInventoryScreen`; `mixin/client/MultiPlayerGameModeMixin` sends E to the player's own inventory when the animal has
nothing to open. `FlagLayer` draws `<species>_bags.png` on the saddle's side panel, above the dyed blanket.

Advancements: `tools/gen_advancements.py` writes `data/dinosaurs/advancement/` and the English lines; every criterion is `minecraft:impossible`
and awarded by `journal/Achievements`. `Achievements.sync` runs every 40 ticks per player from `FieldJournal.onPlayerTick` and ticks what
the shared journal knows (species seen and befriended, fossils, places) and which far-land biome the player stands in. Hatching
(`EggBlockEntity`), armour, the cart and alpha kills (`CompanionEntity.die`, everyone within 48 blocks) award directly. Game tests use
`makeMockServerPlayer`, not `...InLevel`: a player in the player list gets the journal packet, which a mock connection refuses.

Nobody else is in this world: `Site.CAMP` and `Site.DIG` stay in the enum only so the other places keep their spots; `Site.gone()`
keeps them from being built, cleared, kept free of herds or written down. No chests, barrels, pages, lanterns or flags are placed
anywhere. Places get their journal lead from `FieldJournal.spot`: every two seconds a player at least `HIGH` (28) blocks above the land, or
above y 150, under open sky, learns which way the nearest unfound place lies within `SPOTS` (360) blocks ("spotted/<place>" toast,
`eagle_eye` advancement). `fossil/FossilMapItem` is crafted (map, fossil tooth, bone) and turns into a vanilla filled map with a target
decoration; `FossilMaps` picks flat ground in the warm lands away from earlier picks, saves it, and lays the skull in a washed-out hollow once
the chunks there are loaded. Shots: `cross dx dy dz`; tests in `test/DigTests` (environment `dinosaurs:dig`).

Races (`race/`): `RaceFlagBlock` (facing, number 1-15, no collision) and `StartPostBlock` with a `Post` block entity that keeps each
rider's best time in ticks. `RaceFlags` (saved data) indexes every flag so a course is a list lookup: flags within `REACH` (256) of the post,
by number then distance. A flag takes the next number when placed (`setPlacedBy`). `Racing` (server tick) holds the runs in memory: three
seconds of counting in by titles, flags passed in order within 5.5 blocks of the rider's root vehicle, `END_ROD` particles over the next flag
sent to that rider only, the finish at the post. Art: `tools/gen_race_art.py`. Tests: `test/RaceTests` (environment `dinosaurs:race`).

Field camera (`camera/`): `FieldCameraItem` (spyglass use pose; `client/camera/CameraZoom` narrows the FOV while it is held) takes the
`DinosaurEntity` hit by a ray, or the one nearest the middle of the view, on release; one paper per picture outside creative. The
photograph is a plain item with a custom name and lore lines (`moments`). `FieldJournal.photo` writes "photo/<species>", stamped on the
animal page; `say_cheese` and `photo_album` (ten kinds) advancements. Art: `tools/gen_camera_art.py`.

## Therizinosaurus, Troodon, Carnotaurus, the ranch and dishes

`TherizinosaurusEntity` is a `MountEntity` (HERD_GRAZER) that browses leaves (`NewKindGoals`) and swipes; `TroodonEntity` extends the
Compsognathus (`eats(ItemStack)` lets it keep stolen food), sleeps by day, avoids block light 10+ and held torches, and steals at most one
stack per raid; `TroodonRenderer` adds the eye layer. `CarnotaurusEntity` is a `PackHunterEntity` whose charge locks its heading and
overshoots. Night-only spawning is `NewKindsSpawns`. Tests: `test/NewKindsTests` (environment `new_kinds`). The journal contents page
tightens its line spacing when the list would not fit.

`ranch/Ranch` registers its own blocks, items, block entities and the canoe. Egg items carry Mother/Father/Lab in custom data, and
`EggBlockEntity.hatchAt` hatches for both nests and incubators; `HeatLampBlock.near` counts as fire in `EggBlockEntity.warm`. The incubator's
block states follow `ModBlocks.EGGS`: re-run `tools/gen_ranch_art.py` when a kind with eggs is added. The hitching post is in
`#minecraft:wooden_fences` for lead knots; `Bond.holdHunger` freezes hunger while tied. `CanoeEntity` is towed like the cart. Tests: `test/CraftTests`.

Dishes: `ModItems` (FERN_STEW, EMBER_STEW, GINKGO_TEA, TRAIL_JERKY) and `registry/ModEffects` (WARM_BELLY counts as fire in `Warmth.target`;
SURE_SEAT multiplies `getRiddenSpeed` in `MountEntity` and `ApexPredatorEntity` via `ModEffects.pace`). Art: `tools/gen_food_art.py`.

Small life and events live in `life/` (`Life` registers them and `/dinosaurs erupt`) and `client/life/`. `Critters` spawns Meganeura and
Zalambdalestes near players in prehistoric worlds only; `#dinosaurs:small_prey` lets `CompyGoals` hunt them. `Tracks` places `TrackBlock`
prints behind alphas and wanderers on bare ground, never near homes (`Storms.nearHome`) or sites, ageing out after 3 minutes, 240 at most.
`Eruption` runs the event server-side and syncs it (`EruptionSync`) for `Ashfall`; `LavaBomb` splashes avoid built blocks; herds are
spooked as in `Storms`. Fireflies are client particles (`Fireflies`). Art: `tools/gen_life_art.py`. Tests: `test/LifeTests`.
ShotRunner steps: `erupt [stop]`, `crater`, `go`, `frame`, `track`; shots `alive`.

## Later kinds and a livelier world

- `entity/dinosaur/MoreKinds` registers Iguanodon, Microraptor, Deinonychus and Kentrosaurus; their goals are in `entity/ai/MoreKindGoals`
  (Deinonychus `Flank`, Kentrosaurus `Crowd`, Microraptor climbing and gliding). `IguanodonEntity` extends `TherizinosaurusEntity` for its swipe.
- `alive/` runs the world's own events from server ticks: `Hunts` (wild hunters pick prey), `Carcasses` and `CarcassBlock` (fresh, picked,
  bones, gone; at most 6), `FeedGoal`, `FarCalls`, `HerdNights` (dawn calls, dusk rest, read by `client/alive/RestPose`) and `Migrations`
  with `MigrationRoute`. `FlyerEntity` gained circling, perching and landing for the scavengers.
- `life/sky/` holds the coast animals: `RhamphorhynchusEntity` (cheap flocking round a shared drifting middle), `FishSchoolEntity` (one
  entity, the fish drawn by its renderer), `AmmoniteEntity`, `HorseshoeCrabEntity`, spawned by `SkySpawns` near players.
- `client/life/Moods` makes the weather moods from particles only, switched by `config/MoodConfig` (`dinosaurs-client.toml`).
- GameTests: every test floor sits at its own height (or along its own stretch), because tests from all classes run side by side.

