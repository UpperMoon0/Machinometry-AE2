# Compatibility and measurement boundaries

The following pins identify upstream releases checked against [AE2's release metadata](https://api.modrinth.com/v2/project/ae2/version), downloaded binaries and matching source tags. They are development targets. No loader combination has passed full in-game acceptance yet.

| Minecraft | Loader | AE2 source | Artifact | Additional dependency |
| --- | --- | --- | --- | --- |
| 1.12.2 | Forge 14.23.5.2864 | [rv6.stable.7](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/rv6.stable.7) | [2747063](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2/files/2747063) | Java 8 |
| 1.16.5 | Forge 36.2.42 | [8.4.7](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/v8.4.7) | [8.4.7](https://modmaven.dev/appeng/appliedenergistics2/8.4.7/) | Java 8 |
| 1.20.1 | Fabric 0.16.10, Fabric API 0.92.6 | [15.4.12](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/fabric/v15.4.12) | [hRMIJ07u](https://modrinth.com/mod/ae2/version/hRMIJ07u) | Team Reborn Energy 3.0.0 |
| 1.20.1 | Forge 47.3.12 | [15.4.12](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/forge/v15.4.12) | [QRpVsqDI](https://modrinth.com/mod/ae2/version/QRpVsqDI) | GuideME 20.1.7 |
| 1.21.1 | NeoForge 21.1.240 | [19.2.20](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/neoforge/v19.2.20) | [7Ac6mXbf](https://modrinth.com/mod/ae2/version/7Ac6mXbf) | GuideME 21.1.1 |

Each target also requires its corresponding Machinometry binary. The default development dependency is 0.1.0.

| Other requested target | Reason for exclusion |
| --- | --- |
| Fabric 1.21.1, 26.1.2 and 26.2 | No official Fabric release appears in the upstream artifact list. A search for Fabric ports on Modrinth found no verified equivalent. |
| NeoForge 26.1.2 and 26.2 | [26.1.16-beta](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/v26.1.16-beta) and [26.2.1-alpha](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/v26.2.1-alpha) are prereleases. No stable AE2 pin was found. |

## Legacy Forge catalogue

Both legacy versions provide 18 instruments. The network set covers status, channel use and capacity, nodes, energy consumption, supply and buffer, controllers and wireless access points. Connect a drive for item or fluid capacity, bytes, types, occupancy and full cells. CPU usage, crafting memory and active jobs come from the crafting grid. The modern transfer and completion hooks do not apply to these grid implementations. The legacy builds omit those counters. A change in occupied bytes cannot distinguish insertion from extraction.

## API and hook audit for 1.20.1 and 1.21.1

- The side-specific node comes from `GridHelper.getExposedNode`. Its owner and grid are never retained by a reading. Probe blocks do not register nodes. The two targeted parts use their existing external node or displayed key.
- `DriveBlockEntity.getOriginalCellInventory` exposes the cell behind AE2's drive wrapper. `BasicCellInventory.getUsedBytes` includes type overhead and rounding. The implementation reads those counters directly.
- `StorageService.getInventory` returns the grid's `NetworkStorage`. In the linked releases the insertion and extraction methods return the accepted amount, including partial success and zero for reentrant calls. The return hooks count only positive MODULATE results. They never hook individual mounted inventories.
- `CraftingCpuLogic.finishJob(boolean)` calls the completion path only for success. Cancellations pass false. A return hook records the successful event against the cluster's current grid. Polling CPU occupancy alone cannot detect quick jobs or distinguish cancellation.
- The hooks target AE2 internals and require verification against any new release. A missing injection fails startup to avoid silent false readings.

## Verification scope

All three candidate JARs built and passed the six automated arithmetic, history and resource checks per target. On NeoForge 1.21.1 the client loaded the four Machinometry integrations together. An ME Drive with one 1K item cell accepted 4,000 iron ingots. The panel displayed one occupied bay out of ten, 508 of 1,024 bytes used and an idle crafting CPU. The byte count includes eight bytes of type overhead. The software-rendered panel inspection covered south-facing gauges. It did not verify every mounting direction, remote multiplayer or either 1.20.1 client.

The two dedicated GameTests passed on NeoForge 1.21.1, Forge 1.20.1 and Fabric 1.20.1. The Fabric GameTest server ran on JDK 21 with Java 17 compilation. All three runs exercised actual drive, provider, assembler and CPU blocks.

## Reproducing checks

Use JDK 17 for 1.20.1 and JDK 21 for 1.21.1, with the matching Machinometry binary in Maven local. Supply `-PmachinometryRepository=URL -PmachinometryVersion=VERSION` to select a different binary.

```sh
./gradlew -p platforms/fabric-1.20.1 build
./gradlew -p platforms/forge-1.20.1 build
./gradlew -p platforms/neoforge-1.21.1 build
./gradlew -p platforms/fabric-1.20.1 -PgameTests runGameTestServer
./gradlew -p platforms/forge-1.20.1 -PgameTests runGameTestServer -x downloadAssets
./gradlew -p platforms/neoforge-1.21.1 -PgameTests runGameTestServer -x downloadAssets
python3 tools/check_assets.py
```

Run these checks sequentially within each platform. The loader runs use a separate test world. Verify the log contains `All 2 required tests passed` and inspect `run/reports/gametest.xml` on Fabric.

The first GameTest constructs a powered grid with an ME Drive, item cell, crafting storage and two physical probes. It checks simulated, rejected, partial and simultaneous operations plus byte accounting and drive removal. The second GameTest encodes an oak plank pattern for a real pattern provider and molecular assembler, submits a 64-plank job, then checks the active job and completion dials against stored outputs. Graphical inspection and large factory benchmarks remain separate acceptance requirements.
