# StructureKit

A code-first structure library for **Minecraft 26.3 (Fabric)**, version **1.0.0**. Structures are defined in Java, or
loaded from structure block files (`.nbt`) when you prefer to build in game. No JSON, no data packs to keep in sync.

- **Blueprints**: a fluent builder (walls, roofs, doors, stairs, domes, ASCII layers, free-form code) with palettes,
  rotation and mirroring that fix `facing`, hinges, stair shapes and connections for you.
- **`.nbt` templates**: save a build with a structure block, drop the file in `data/<namespace>/structurekit/`, use it
  like any blueprint (village palettes included).
- **Add to vanilla jigsaw structures**: a new village house in about 10 lines, in all five village variants at once.
- **New structures** with biomes, placement, height rules, spawns, loot and `/locate` support.
- **Room themes**: generated dungeons with rules ("exactly one boss room"), capped dead ends and deterministic layouts.
- **Presets** (`DungeonSmall`, `StrongholdLike`, `BastionLike`) and **block processors** (moss, cracks, decay, loot).
- **Attachments** for structures that are not jigsaw (strongholds, mineshafts, pyramids, ...).
- **Events** to veto rooms, cancel or extend any structure, and decorate placed pieces.
- **Safe worlds**: saved pieces store ids, not code; a missing blueprint skips only its piece and comes back with its mod.
  Works on dedicated servers.

## Install

Add the library to your Fabric mod (Loom, Java 25, Minecraft 26.3, Fabric API):

```groovy
repositories {
    mavenLocal()   // or the Maven repository StructureKit is published to
}

dependencies {
    implementation "dev.goshi:structurekit:1.0.0"
    include "dev.goshi:structurekit:1.0.0"   // ship it inside your jar (jar-in-jar)
}
```

and in your `fabric.mod.json`: `"depends": { "structurekit": ">=1.0.0" }`.

To publish the library yourself: `./gradlew :structurekit:publishToMavenLocal`, or
`./gradlew :structurekit:publishMavenJavaPublicationToBuildRepoRepository` (writes `build/repo`), or set `MAVEN_URL`,
`MAVEN_USERNAME`, `MAVEN_PASSWORD` and run `./gradlew :structurekit:publish`.

## 5-minute quick start: a house in every village

**1. Write the blueprint** (coordinates are local; y = 0 is the floor; the door faces north):

```java
public final class CozyHouse {
    public static final Blueprint BLUEPRINT = Blueprint.builder(Identifier.fromNamespaceAndPath("mymod", "cozy_house"), 9, 10, 9)
            .palette(Palettes.VILLAGE_PLAINS)               // roles below become oak, cobblestone, ... (per village)
            .tags("houses")
            .foundation(Role.FOUNDATION, 6).clearAbove(1)   // fill down to the ground, clear grass above
            .floor(0, 0, 0, 8, 8, Role.FLOOR)
            .clear(1, 1, 1, 7, 3, 7)
            .walls(0, 1, 0, 8, 4, 8, Role.WALL)
            .roof(RoofStyle.GABLED, 0, 5, 0, 8, 8, Role.WALL)
            .door(4, 1, 0, Facing.NORTH)
            .window(2, 2, 8, 3, 3, 8)
            .chest(1, 1, 6, Facing.EAST, LootTables.VILLAGE_HOUSE)
            .bed(6, 1, 5, Facing.SOUTH, "red")
            .lantern(4, 3, 4, true)
            .connector("entrance", ConnectorType.DOOR, 4, 1, 0, Facing.NORTH, 1, 2)   // where the street meets the door
            .build();
}
```

**2. Register it and inject it** in your mod initializer:

```java
public final class MyMod implements ModInitializer {
    @Override
    public void onInitialize() {
        StructureKit.registerBlueprint(CozyHouse.BLUEPRINT);
        StructureKit.inject(Identifier.fromNamespaceAndPath("mymod", "cozy_houses"))
                .into(VillagePools.houses(VillageType.ALL))   // plains, desert, savanna, snowy, taiga
                .add(CozyHouse.BLUEPRINT, 4)                  // weight 4 (vanilla houses use 1-4)
                .register();
    }
}
```

**3. Try it.** Start the game and create a new world:

- `/structurekit place mymod:cozy_house` places the house at your feet (`cw90`, a seed and a mirror are optional).
- `/structurekit preview mymod:cozy_house` prints it layer by layer.
- `/locate structure minecraft:village_desert` and walk around: your house is there, in sandstone.
- `/structurekit dump pools village/desert/houses` lists the pool entries, yours included.

That is the whole integration: no JSON, no template files, and it stays compatible with other mods injecting into the
same pools. Built the house in game instead? `NbtBlueprints.builder(id)` turns a structure block file into the same kind
of blueprint ([NBT Templates](wiki/NBT-Templates.md)).

## Documentation

The developer docs are the wiki pages in [`wiki/`](wiki/Home.md) (ready to push to the GitHub wiki, see
[Building and Publishing](wiki/Building-and-Publishing.md)):

- [Getting Started](wiki/Getting-Started.md), [Blueprints](wiki/Blueprints.md), [NBT Templates](wiki/NBT-Templates.md)
- [Pool Injection](wiki/Pool-Injection.md), [New Structures](wiki/New-Structures.md), [Room Themes](wiki/Room-Themes.md),
  [Attachments](wiki/Attachments.md), [Events](wiki/Events.md)
- [Which vanilla structures can I extend, and how?](wiki/Vanilla-Structures.md)
- [FAQ](wiki/FAQ.md), [Changelog](CHANGELOG.md)
- [Putting the project on GitHub](GITHUB.md) and the [Modrinth page files](modrinth/README.md).

## Repository layout

- `structurekit`: the library. `dev.goshi.structurekit.api` is public API; `...internal` may change at any time.
- `structurekit-example`: example mod using only the public API (houses, a tower, dungeons, presets, attachments,
  event listeners). Read it as a cookbook.
- `structurekit-testmod` (only on the `testmod` branch): a second mod injecting into the same pools, for cross-mod checks.

## Build and run

Requires JDK 25.

```
./gradlew build                                # compile, unit tests, server-safety check
./gradlew :structurekit-example:runClient      # dev client with the example mod
./gradlew :structurekit-testmod:runClient      # testmod branch: library + example + test mod together
./gradlew :structurekit-testmod:runServer      # testmod branch: dedicated server (accept the EULA in run/eula.txt first)
```

Unit tests run against an in-memory world, without starting Minecraft.

## License

MIT, see [LICENSE](LICENSE).
