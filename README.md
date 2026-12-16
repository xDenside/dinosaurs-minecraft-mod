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
6. Every biome has its own mix of the sixteen species. Diplodocus herds never settle: they walk on across the land, through every kind of country. Parasaurolophus run from hunters, Gallimimus flocks flee as one, Ankylosaurus swings its tail club,
   Brachiosaurus stomps when hurt, and Velociraptors hunt in packs.
   Compsognathus, chicken-sized, skitter about in flocks in the groves, flats and conifer valleys: they trail you, freeze when you look
   straight at them, snatch any food left on the ground (meat first) and run off to eat it, and scatter when you run at them. Hold meat
   out and stand still and they come close, and now and then one nips you. About five meals win one over; a tame one fetches dropped food back to you.

Phase 1 gate: you stop and stare at spawn, and the T. rex is scary. Still to come in this phase: a test with two players.

## Try Phase 2

Use a new world: nests are placed when the land is made.

0. **Field journal** (key J, or the book you start with). Shared by everyone in the world: it fills in as either of you sees, hatches, raises
   and rides each species, and says what to try next.
1. **Egg.** Every species nests. Click a nest with an empty hand to take an egg.
   Triceratops, Ankylosaurus and raptor parents that see you attack; Parasaurolophus and Gallimimus run away;
   Pteranodons dive at you.
2. **Hatch it.** Put the egg within three blocks of a lit campfire. It hatches after about 6 minutes. Click it to see how long is left.
3. **Raise it.** The hatchling follows whoever is closest. Plant eaters like cycads, horsetails, ferns and giant leaves; raptors and T. rexes want meat, Pteranodons fish or meat, and every
   dinosaur drops some meat. It is grown in about 25 minutes, a T. rex in about 40, sooner if fed. More trust makes it stronger.
   Or win over a wild plant eater: sneak up with food in your hand and feed it every 30 seconds, about nine times. Raptors, Pteranodons, Allosaurus, Nanuqsaurus and T. rexes only from the egg.
4. **Orders.** Sneak and click with an empty hand: follow, stay, wander. Both players can give orders and ride.
5. **Saddle** a grown tame one with the **Dinosaur Saddle** (bone, planks, bone / hide, hide, hide / hide, gap, hide). One saddle fits
   every kind you can ride and takes that kind's shape once it is on: seats, a lookout deck, baskets. Two seats each (Gallimimus has one);
   shears take it off.

| Animal | Jump (hold and release) | Attack |
| --- | --- | --- |
| Triceratops | charge | horns |
| Parasaurolophus, fast | long leap | a call: hunters within 64 blocks glow |
| Gallimimus, the fastest on land, one seat | a burst of speed, then a rest | kick |
| Ankylosaurus, slow and tough | drops flat, armour covers you both | tail club, sides and back |
| Brachiosaurus, a walking lookout tower | rears up and stomps | look-out: smoke rises over nests with eggs within 240 blocks |
| Diplodocus, long and steady, two seats one behind the other | rears up and stomps | tail whip, far behind it |
| Stegosaurus, slow, a basket on each side | drops flat, plates cover you both | tail spikes, sides and back |
| Pachyrhinosaurus, its coat keeps you warm | charge | horns |
| Allosaurus, faster than the T. rex | a roar: everything wild within 20 blocks runs | bite |
| Nanuqsaurus, its feathers keep you warm | a long leap | bite |
| Pteranodon, flies | takes off, climbs | claws |
| Plesiosaurus, swims, under water too | comes up to the surface | snaps its jaws |
| Tyrannosaurus | a roar: everything wild within 30 blocks runs | bite |

On the Brachiosaurus you sit side by side, and the inventory key opens its 54 cargo slots.

**The T. rex nest.** Rare, in a clearing full of bones deep in the jungle, at least 330 blocks from the start, with a parent guarding two eggs.
Once the journal has eight of the other species, the T. rex page gives the way to the nearest nest. A wild T. rex cannot pass by meat on the ground:
it stops to eat for about 5 seconds, then leaves you alone for a while. One of you feeds it, the other takes the egg.

**Places.** Four kinds, rare and far apart. Both players share what is found, and the journal keeps the way back.

| Place | What is there |
| --- | --- |
| Research camp | tents, a lookout tower, barrels with supplies, loose pages. An old map in the journal shows the nearest one from the start |
| Tar pit | tar that slows whoever wades in, players and dinosaurs alike; brush the suspicious gravel for fossils |
| The Titan | a skeleton about 90 blocks long that you can walk and fly through |
| Hidden valley | green land in a ring of cliffs, plant eaters only, with a hut. Fly over the cliffs, or find the one crack in the rock |

There are eight loose pages. They always come in order, and pages 2, 3 and 5 say where the nearest tar pit, Titan and valley are.

**The conifer valleys, the snow and the sea.** Three new lands, far from the start; the old map in the journal says which way. They need a new world.

| Land | What is there |
| --- | --- |
| Conifer valleys | redwoods, firs and yellow ginkgos between snowy peaks, lakes and waterfalls. Stegosaurus, and Allosaurus that hunt in pairs |
| The snow | snowfields, snowy woods and a glacier with blue ice. Pachyrhinosaurus herds and the white Nanuqsaurus; both kinds really lived in Alaska. On clear nights the northern lights hang over it |
| The sea | on the far side from the snow: dunes and long beaches, white chalk headlands, stacks standing in the shallows, and past them open water 25 to 40 blocks deep with kelp forests and rock reefs. Plesiosaurs in the shallows and out at sea, Pteranodons fishing, and in the deep water the Mosasaurus |

The snow is too cold without help. A full set of hide clothes is enough by day. At night wear a fur coat, add a fire, sit in a hot spring (pale stone
pools that never freeze), or stay close to a tame Pachyrhinosaurus or Nanuqsaurus.

**The sea animals.** Neither lays eggs: they are born at sea.
- **Plesiosaurus:** small groups that surface to breathe now and then. Win one over with fish, from a boat or the shore, and ride it, two at a time.
  It goes where you look, under water too, and you can breathe while you ride. Jump brings it up, attack snaps its jaws.
- **Mosasaurus:** keeps to deep water, never the shallows. It circles below whoever swims or rows out there, then comes up fast and bites,
  boats included; after a bite it backs off for a moment, which is the time to make for shallow water. It cannot be won over.

**Making it yours.** These also work in worlds you already have.

| What | How |
| --- | --- |
| A name | Click a tame one with a name tag and write it. Hide and string make a name tag |
| Saddle colours | Click a saddled one with any dye, or dye the saddle on a crafting table. A cauldron washes it |
| Feeding trough | Logs: log, gap, log / log, log, log. Fill it with plants or meat; tame ones within 18 blocks come when they get hungry. Troughs in a row join up |
| Nest bed | hide, hide, hide / three leafy plants / three sticks. Two side by side make one nest for two. Tame ones within 20 blocks heal overnight |

**Tools from bone, claw and hide.**

| What | How | What it does |
| --- | --- | --- |
| Bone spear | bone, hide, stick and another stick, on a diagonal | reaches further than a sword |
| Claw knife | claw / hide / bone | what you hunt with it gives more hide and meat |
| Sling | string, gap, string / gap, hide, gap | hold and release. Throws stones and flint, or food held in the other hand: meat to lure a T. rex, dinner for a friend |
| Bone whistle | bone with a string below it on a diagonal | calls every tame dinosaur within 96 blocks; sneak to make those within 32 stay |
| Hide hood, coat, trousers, boots | like leather armour, from hide | warm |
| Leaf hat | leaf / leaf, string, leaf (giant leaves) | shade |

**From the far lands.** Grown animals leave a trophy, whatever killed them: a Stegosaurus a plate (sometimes two), an Allosaurus one or two teeth,
a Pachyrhinosaurus one to three pieces of shaggy fur.

| What | How | What it does |
| --- | --- | --- |
| Plate shield | bone, plate, bone / gap, hide, gap | a shield with 520 uses (wood: 336) that wears a quarter more slowly. Mend it with a plate |
| Tooth axe | tooth, hide / tooth, bone / gap, bone | hits like an iron axe and swings a little faster; mines like stone |
| Fur coat | fur, gap, fur / fur, hide, fur / fur, fur, fur | warmer than all four hide pieces together. With hide hood, trousers and boots a night in the snow is fine |

**Heat and cold.** The highlands, nights, rain and high air are cold; the volcano is hot. Frost or haze creeps in at the edges of the screen.
It slows you and makes you hungry but never hurts. Against cold: a fire, hide clothes, a fur coat, or standing by a big tame dinosaur. Against heat: shade,
water, a leaf hat. The `survival` section of the mod's config switches it off.

**Flying.** Jump takes off, then it goes where you look. Forward beats the wings, sprint beats them harder, no key glides, looking down gathers
speed, back slows down to land. Whoever lets go in the air floats down. A tame one flies after you when you are far away or in the air yourself.

A tame Parasaurolophus also calls by itself when hunters come near. A grown raptor attacks what you attack or what attacks you, and brings you the loot.

Phase 2 gate: raising and riding a Triceratops feels good (passed).

All dinosaur sounds are real recordings; see [the sound credits](src/main/resources/assets/dinosaurs/sounds/credits.txt).

## Open in an IDE

IntelliJ IDEA: File > Open > pick this folder (the `build.gradle`). Run configurations for client and server appear after the Gradle sync.

## Layout

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
