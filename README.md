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

### River swamp, badlands and canyon

- **Sarcosuchus**, a giant crocodile, lies at the river bank half in the water. Come close and it lunges, grabs and rolls you. Hit it hard
  and it lets go. It is slow on land. Nobody tames it.
- **Baryonyx** wades in the shallows and snatches fish. It bites back when hurt. Raise one from the egg on fish.
- **Protoceratops** graze in small herds. The grown-ups stand up for their young and flare their frills. Win one over with plants.
- **Oviraptor** steals eggs from other dinosaurs' nests and runs off with one in its beak. Hit it and it drops the egg. Raise one from the egg:
  a tame one leaves your nests alone.
- **Dilophosaurus** flares its frill and hisses, then spits. The spit stings and blinds you for a moment. It darts in, bites and backs off.
  Raise one from the egg only.
- **Pachycephalosaurus** herds butt heads. Get too close and one charges you: it hurts little but throws you back, even off your mount.
  Tame one with plants and saddle it. Your attack key is a headbutt charge.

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
| Quetzalcoatlus, flies further, higher and faster than the Pteranodon, two seats | takes off, climbs | beak |
| Spinosaurus, walks and swims; under water it goes where you look and you can breathe | a roar on land; in water it rises | bite |
| Tyrannosaurus | a roar: everything wild within 30 blocks runs | bite |

On the Brachiosaurus you sit side by side, and the inventory key opens its 54 cargo slots.

**The T. rex nest.** Rare, in a clearing full of bones deep in the jungle, at least 330 blocks from the start, with a parent guarding two eggs.
Once the journal has eight of the other species, the T. rex page gives the way to the nearest nest. A wild T. rex cannot pass by meat on the ground:
it stops to eat for about 5 seconds, then leaves you alone for a while. One of you feeds it, the other takes the egg.

**You are alone.** Nobody else was ever here: no camps, no huts, no chests, no notes. Just the two of you.

**Places.** Three kinds, rare and far apart. Climb high (28 blocks above the land, or above y 150) or fly, and the journal notes which
way the nearest of each lies within 360 blocks. Both players share what is found, and the journal keeps the way back.

| Place | What is there |
| --- | --- |
| Tar pit | tar that slows whoever wades in, players and dinosaurs alike; brush the suspicious gravel for fossils |
| The Titan | a skeleton about 90 blocks long that you can walk and fly through |
| Hidden valley | green land in a ring of cliffs, plant eaters only. Fly over the cliffs, or find the one crack in the rock |


**The conifer valleys, the snow and the sea.** Three new lands, far from the start; the sketch map in the journal says which way. They need a new world.

| Land | What is there |
| --- | --- |
| Conifer valleys | redwoods, firs and yellow ginkgos between snowy peaks, lakes and waterfalls. Stegosaurus, and Allosaurus that hunt in pairs |
| The snow | snowfields, snowy woods and a glacier with blue ice. Pachyrhinosaurus herds and the white Nanuqsaurus; both kinds really lived in Alaska. On clear nights the northern lights hang over it |
| The sea | on the far side from the snow: dunes and long beaches, white chalk headlands, stacks standing in the shallows, and past them open water 25 to 40 blocks deep with kelp forests and rock reefs. Plesiosaurs in the shallows and out at sea, Pteranodons fishing, and in the deep water the Mosasaurus |

The snow is too cold without help. A full set of hide clothes is enough by day. At night wear a fur coat, add a fire, sit in a hot spring (pale stone
pools that never freeze), or stay close to a tame Pachyrhinosaurus or Nanuqsaurus.

**The swamp, the badlands and the canyons.** Three warm lands a long walk out, 700 to 1500 blocks; the sketch map in the journal says which way. They need a new world.

| Land | What is there |
| --- | --- |
| River swamp | wide slow brown rivers, mangroves on their roots, reeds, lily pads and mud under a low haze. The water rises a little when it rains. Sarcosuchus, Baryonyx and Spinosaurus |
| Volcanic badlands | grey ash, black sand, old basalt flows, rivers and pools of lava, small cinder cones and vents that smoke. Dead trees, and fossil beds the rain has opened, bones in the rock. Protoceratops herds, Oviraptors after their eggs, Quetzalcoatlus overhead |
| Red canyons | mesas in bands of coloured rock, deep canyons with dry riverbeds, lone buttes and stone arches. Dry scrub, and bones in the canyon walls. Pachycephalosaurus, Dilophosaurus, Quetzalcoatlus |

The sea now has caves too: in the rock under headlands and under the deep floor, with kelp and glow lichen.

**Fossils.** Bone shows in pale rock in the badlands fossil beds, in the canyon walls and now and then in sea cave walls. Make a bone brush
(string / hide / bone, one above the other) and hold use on a fossil. It takes a dozen strokes; stop too soon and the dust settles back.
Out come bones, sometimes a tooth or a shell, and rarely a whole skull: T. rex, Triceratops, Spinosaurus, Velociraptor or Mosasaurus. Skulls
can be put down like any block. The journal has a fossil page that fills in as you find them.

**Storms.** In thunderstorms lightning goes for the tallest tree or the highest ground near by and can set a tree alight. Never anything you built.
Wild herds within about 48 blocks of a strike run from it together.

**The sea animals.** None of them lays eggs: they are born at sea.
- **Plesiosaurus:** small groups that surface to breathe now and then. Win one over with fish, from a boat or the shore, and ride it, two at a time.
  It goes where you look, under water too, and you can breathe while you ride. Jump brings it up, attack snaps its jaws.
- **Ichthyosaurus:** pods that swim beside a boat with someone rowing and leap clear of the water now and then. Not for riding.
- **Archelon:** a turtle the size of a boat, near the surface and along the coast. Climb onto its shell and it holds still under you.
- **Mosasaurus:** keeps to deep water, never the shallows. It circles below whoever swims or rows out there, then comes up fast and bites,
  boats included; after a bite it backs off for a moment, which is the time to make for shallow water. It cannot be won over.

**Making it yours.** These also work in worlds you already have.

| What | How |
| --- | --- |
| A name | Click a tame one with a name tag and write it. Hide and string make a name tag |
| Saddle colours | Click a saddled one with any dye, or dye the saddle on a crafting table. A cauldron washes it |
| Feeding trough | Logs: log, gap, log / log, log, log. Fill it with plants or meat; tame ones within 18 blocks come when they get hungry. Troughs in a row join up |
| Nest bed | hide, hide, hide / three leafy plants / three sticks. Two side by side make one nest for two. Tame ones within 20 blocks heal overnight |

**The cart, eggs of your own and armour.** These also work in worlds you already have.

| What | How |
| --- | --- |
| Dinosaur cart | lead, gap, chest / planks, planks, planks / stick, gap, stick. Use it on a grown tame Triceratops or Pachyrhinosaurus and it is hitched behind it. Two sit in the cart, and whoever rides the animal steers. Sneak and click the cart for its 27-slot chest; a lead on the cart hitches or unhitches it |
| Eggs | feed two grown tame ones of the same kind (not the sea animals) within half a minute of each other, close together. One lays an egg beside it; keep it warm. Each pair can lay again after 8 minutes |
| Coat colours | wild ones are now and then sandy, dusky, russet or mossy. A hatchling from two tame parents often takes after one of them, and about one in twenty gets a rare coat: golden, ghost or coal |
| Dinosaur armour | bone block, iron, bone block / hide, hide, hide / bone block, iron, bone block. One armour fits every kind and takes that animal's shape: bone plates over its back, neck and tail. It takes almost half of every hit. Shears take it off (before the saddle) |
| Saddlebags | leather, chest, leather. Put on a saddled tame Triceratops, Pachyrhinosaurus, Parasaurolophus, Diplodocus, Stegosaurus, Ankylosaurus, Tyrannosaurus, Spinosaurus, Allosaurus or Nanuqsaurus. Press E while riding (either seat) for 18 slots. Shears take off armour, then bags (with what is in them), then the saddle. The Brachiosaurus keeps its own deck chest |

**Alphas.** Now and then (about 3 in 100) a grown wild hunter spawns as an alpha: Tyrannosaurus, Allosaurus, Nanuqsaurus, Spinosaurus,
Sarcosuchus, Velociraptor, Baryonyx or Dilophosaurus. It is a quarter bigger, darker, scarred, has twice the health and bites half again as hard.
It never leaves, can't be won over, and drops twice the usual loot plus an Alpha Tooth. `/summon dinosaurs:tyrannosaurus ~ ~ ~ {Alpha:1b}` makes one.

**Fossil maps.** Craft one from a map, a fossil tooth and a bone (shapeless). Use it in the far lands and it becomes a map with a
red X in the badlands or canyons: a skull lies in a small washed-out hollow there, one the journal hasn't got yet where it can.

**Advancements.** A Dinosaurs tab with 19 goals: first sighting, first friend, riding, armour, the cart, hatching, a rare coat, every kind seen,
every kind befriended, the first fossil, all five skulls, the far lands, spotting a place from up high, the Titan, the hidden valley, the first
photograph, ten kinds photographed and an alpha. What the shared journal knows counts for both players; hatching, armour, the cart and the
alpha go to whoever was there.

**Three more animals.** They need a new world.

- **Therizinosaurus** (conifer valleys, now and then the grove and jungle edge): taller than a T. rex, calm, pulls branches down with its
  claws to eat. Hit it, or hang about near its young, and it swipes hard. Won with plants or leaves; one rider; jump rears, attack swipes.
- **Troodon** (packs at night in the conifer valleys, swamp and groves): small, glowing eyes. At night they nip and run, and steal: an
  egg, food on the ground, or one stack of food from an unlit chest nobody is near. Light (a torch, a lantern, a lit room) drives them off;
  hit one and it drops what it took. Won with meat or fish, a tame one brings stolen things back and makes monsters near you glow at night.
- **Carnotaurus** (alone in the volcanic badlands): lines up, paws, and charges dead straight. Step aside and it skids past and has to
  turn round. Can't be won; can be an alpha.

**Four more animals.** They need a new world.

- **Iguanodon** (herds in the magnolia groves, jungle edge and conifer valleys): drops onto its hands to graze. Hit it and it stabs back
  with its thumb spike, and the herd joins in. Won with plants; two seats and saddlebags; jump rears and stamps, attack stabs.
- **Microraptor** (small flocks in the trees): climbs to a treetop, sits, then glides to the next tree. Any fall becomes a glide. Shy;
  won with meat, fish or eggs. A tame one follows and glides after you.
- **Deinonychus** (packs of 3 or 4 in the red canyons): the leader holds in front of its prey while the others close in from the sides
  and take turns with the sickle claw. Eggs only; one seat; jump pounces, attack kicks. Can be an alpha.
- **Kentrosaurus** (small herds in the conifer valleys): turns its spiked tail on anything that hangs about behind it. Won with plants.

**A livelier world.** In the prehistoric world only, also in worlds you already have.

- **Far-off calls:** now and then a quiet call from an animal of the area, far away. Both players hear the same one.
- **Dawn and dusk:** herds call at sunrise. At dusk the plant eaters gather by their leader and lie down, calves at a grown one's side;
  walk up without crouching, or let a hunter come near, and they wake.
- **Hunts:** a wild raptor pack or Allosaurus pair now and then runs down a calf or a small plant eater. The kill leaves a carcass:
  the hunters feed, Pteranodons circle and land, Compsognathus come to pick, and it goes to bare bones in about ten minutes. Take meat
  from it while it is fresh, bones at the end, with an empty hand.
- **Migrations:** every few days a line of Brachiosaurus or Diplodocus, calves among them, passes by at a distance.
- **Coast and water:** Rhamphorhynchus flocks wheel over the coast and lakes and dip for fish; silver fish schools dart away from
  swimmers and boats; ammonites jet off backwards and go in a water bucket; horseshoe crabs walk the beaches at night and sometimes
  flip over and lever themselves back.
- **Weather moods:** low morning fog in the valleys and swamp, heat shimmer and dust devils in the badlands and canyons, falling
  ginkgo leaves, and drips under the jungle leaves after rain. Switch them off under Mods, Dinosaurs, Config.
- Ops: `/dinosaurs call`, `/dinosaurs hunt`, `/dinosaurs migrate`.

**Small life and events.** In the prehistoric world only; tracks and the eruption also in worlds you already have.

- Giant dragonflies dart over water in the swamp, delta and lakes by day; small shrew-like mammals hide under ferns and come out at night
  (a Compsognathus hunts them); fireflies glow over plants and water on clear nights.
- **Tracks:** alphas, and now and then a rare wanderer far off, leave fresh footprints on bare ground that fade in three minutes.
  Look at one to read whose they are.
- **Eruptions:** about once in three days while someone is within 400 blocks of the volcano: ash darkens the sky, the ground rumbles,
  lava bombs land up to 60 blocks out (never on anything built) and herds run. 90 seconds. Ops can start one with `/dinosaurs erupt`.

**The ranch.** These also work in worlds you already have.

| What | How |
| --- | --- |
| Incubator | holds one egg and hatches it with no fire; the hatchling keeps its parents' coats. Sneak-click takes the egg back. Eggs you pick up now remember their parents |
| Heat lamp | standing or hanging; counts as a fire for eggs within 3 blocks |
| Fossil lab | click on a fossil skull, insect amber and a bone block; half a minute later an egg of that kind pops out, with a 1 in 5 chance of a rare coat. Not the Mosasaurus |
| Paddock gate | three blocks wide, opens as one; a grown Triceratops fits through |
| Hitching post | lead tame ones to it and click it: they stay, heal slowly and don't get hungry |
| Dugout canoe | two seats. A lead on it ties it to the nearest tame Spinosaurus or other swimmer, which tows it |

**Races.** Craft race flags (stick, red wool / stick / stick, makes 4) and a start post (log, white wool / log, black wool / log).
Put the flags down in the order you want to ride them; each takes the next number (look at one with a flag in hand to read it; click to
change it). Click the post: everyone within 16 blocks is counted in, 3, 2, 1, go. A light shows over your next flag; pass them in order
and come back to the post. It keeps each rider's best time: sneak and click it to read them. On a mount or on foot; courses reach 256 blocks.

**Field camera.** Copper / hide, hide, hide / iron, glass pane, iron. Hold use to raise it (the view closes in), let go to take the
picture. Each picture uses a sheet of paper and gives a photograph of the animal in the middle of the frame: its name, the day, who
took it, and the moment (an alpha, a youngster, a rare coat, on the wing, on the hunt, in the water, at night, in a storm, who was
riding it). The first picture of each kind stamps its journal page.

**Camp dishes.** Shapeless recipes.

| Dish | From | Does |
| --- | --- | --- |
| Fern stew | bowl, giant fern, horsetail, cooked dinosaur meat | warm belly: the cold bites as if by a fire, 4 minutes |
| Ember stew | bowl, cooked dinosaur meat, magma cream, cycad | fire resistance and a warm belly, 3 minutes |
| Ginkgo tea | glass bottle, ginkgo leaves, sugar | night vision, 4 minutes |
| Trail jerky (3) | cooked dinosaur meat, dried kelp | sure seat: your mount runs 15% faster, 5 minutes |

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
