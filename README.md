# Dinosaurs and More Dinosaurs

An original prehistoric survival mod for Minecraft, built on NeoForge, made for two players sharing one world.
The design doc lives in Claude: https://claude.ai/artifact/GTghUa2VCVuEdGXUJQgm7N

| | |
| --- | --- |
| Minecraft | 26.3 |
| NeoForge | 26.3.0.119 |
| Java | 25 (Gradle downloads it automatically if missing) |
| Mod id | `dinosaurs` |

## Run it

You need any Java 21+ installed to start Gradle; the build fetches Java 25 itself.

```bash
./gradlew runClient     # opens Minecraft with the mod loaded
./gradlew build         # makes the mod jar in build/libs/
./gradlew runServer     # dedicated server, for multiplayer tests
```

First run downloads Minecraft and NeoForge, so it takes a few minutes.

## Try Phase 1

1. `./gradlew runClient`, then Singleplayer > Create New World.
2. More tab > World Type > **Prehistoric**. Use a new world: older test worlds keep their old terrain and animals.
3. You start on a bluff facing the river, the smoking volcano and mixed herds, with Pteranodons overhead.
4. Walk up to the Triceratops in Survival: about 10 blocks away they face you and stamp. Stay close and one charges; step aside at
   the last moment. Sneaking lets you get nearer. Hurt one and the nearby adults join in.
5. The T. rex is rare and never starts near spawn. Walk into the jungle to find one, or use the **Tyrannosaurus Spawn Egg**
   from the creative tab. Put one next to a herd to see them fight. Nothing attacks players in Creative.
6. Every biome has its own mix of seven species. Parasaurolophus run from hunters, Ankylosaurus swings its tail club,
   Brachiosaurus stomps when hurt, and Velociraptors hunt in packs.

Phase 1 gate: you stop and stare at spawn, and the T. rex is scary. Still to come in this phase: a test with two players.

## Try Phase 2

Use a new world: nests are placed when the land is made.

1. **Egg.** Triceratops, Parasaurolophus, Ankylosaurus and Velociraptor herds live around nests. Click a nest with an empty hand to take an egg.
   Triceratops, Ankylosaurus and raptor parents that see you attack; Parasaurolophus run away.
2. **Hatch it.** Put the egg within three blocks of a lit campfire. It hatches after about 6 minutes. Click it to see how long is left.
3. **Raise it.** The hatchling follows whoever is closest. Plant eaters like cycads, horsetails, ferns and giant leaves; raptors want meat, and every
   dinosaur drops some. It is grown in about 25 minutes, sooner if fed. More trust makes it stronger.
   Or win over a wild plant eater: sneak up with food in your hand and feed it every 30 seconds, about nine times. Raptors only from the egg.
4. **Orders.** Sneak and click with an empty hand: follow, stay, wander. Both players can give orders and ride.
5. **Saddle** a grown tame one, two seats each; shears take it off.

| Animal | Saddle | Jump (hold and release) | Attack |
| --- | --- | --- | --- |
| Triceratops | bone, planks, bone / hide, hide, hide / hide, gap, hide | charge | horns |
| Parasaurolophus, the fastest | bone, string, bone / hide, hide, hide / string, gap, string | long leap | a call: hunters within 64 blocks glow |
| Ankylosaurus, slow and tough | bone, planks, bone / planks, planks, planks / hide, hide, hide | drops flat, armour covers you both | tail club, sides and back |

A tame Parasaurolophus also calls by itself when hunters come near. A grown raptor attacks what you attack or what attacks you, and brings you the loot.

Phase 2 gate: raising and riding a Triceratops feels good (passed).

All dinosaur sounds are real recordings; see [the sound credits](src/main/resources/assets/dinosaurs/sounds/credits.txt).

## Open in an IDE

IntelliJ IDEA: File > Open > pick this folder (the `build.gradle`). Run configurations for client and server appear after the Gradle sync.

## Layout

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
