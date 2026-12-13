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

## Try Phase 0

1. `./gradlew runClient`, then Singleplayer > Create New World.
2. More tab > World Type > **Prehistoric**.
3. You spawn in the placeholder Cretaceous Delta: warm-coloured jungle-ish land, ferns, no hostile mobs.
4. Test Theropods spawn naturally in small groups. You can also grab a spawn egg from the **Dinosaurs and More Dinosaurs** creative tab.

Phase 0 gate: a test dinosaur walks around a custom-generated world.

## Open in an IDE

IntelliJ IDEA: File > Open > pick this folder (the `build.gradle`). Run configurations for client and server appear after the Gradle sync.

## Layout

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
