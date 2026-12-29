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

Forge 1.12.2 and 1.16.5 share 31 instruments. The network set covers status, channel use and capacity, nodes, energy consumption, supply and buffer, controllers, wireless access points, observed uptime and the external node of an ME P2P tunnel. Point the stock and pattern gauges at a Storage Monitor showing the desired item. They read the grid's matching stored count and whether the crafting grid has a pattern for that item.

Connect a drive for item or fluid capacity, bytes, types, occupancy and full cells. The exhaustion estimate projects time to byte capacity from net growth over at least ten seconds. It cannot predict a type limit or filter restriction. CPU usage, crafting memory and active jobs come from the crafting grid. Progress and backlog use the work counts reported by busy crafting clusters.

In both AE2 rv6.stable.7 and 8.4.7 the network monitor reports the outer committed transaction to `monitorDifference`. Insertion counts the request minus the remainder. Extraction counts the returned stack. A successful `CraftingCPUCluster.completeJob` counts one job. Rates use the preceding 20 complete ticks. Forge 1.12.2 uses a transformer for these two methods. Rates are unavailable if the corresponding hook is missing. Forge 1.16.5 uses the bundled Mixin runtime.

## API and hook audit for 1.20.1 and 1.21.1

- The side-specific node comes from `GridHelper.getExposedNode`. Its owner and grid are never retained by a reading. Probe blocks do not register nodes. The two targeted parts use their existing external node or displayed key.
- `DriveBlockEntity.getOriginalCellInventory` exposes the cell behind AE2's drive wrapper. `BasicCellInventory.getUsedBytes` includes type overhead and rounding. The implementation reads those counters directly.
- `StorageService.getInventory` returns the grid's `NetworkStorage`. In the linked releases the insertion and extraction methods return the accepted amount, including partial success and zero for reentrant calls. The return hooks count only positive MODULATE results. They never hook individual mounted inventories.
- `CraftingCpuLogic.finishJob(boolean)` calls the completion path only for success. Cancellations pass false. A return hook records the successful event against the cluster's current grid. Polling CPU occupancy alone cannot detect quick jobs or distinguish cancellation.
- The hooks target AE2 internals and require verification against any new release. A missing injection fails startup to avoid silent false readings.

## Verification scope

The Forge 1.12.2 and 1.16.5 client checks run with `-Psmoke runClient` from their platform directories. Each creates an integrated world and powers an ME Drive with a 1K item cell and a 1K fluid cell. The gauges must report two occupied bays and 2,048 bytes of capacity. With an offset-capable candidate, add `-PoffsetTests` to mount all seven local drive instruments on a separate row. This additionally checks the item and fluid gauges, type and saturation readings, unavailable runway on idle storage and removal of the original drive.

In the same tick the fixture inserts nine iron ingots, extracts four, fills 1,375 mB of water and requests twice that amount back. The partial drain returns 1,375 mB. Simulations and another drain against the empty cell must leave both counters unchanged. Both fluid meters therefore read 1,375 mB/s even though the cell ends empty. The fixture checks that the rates return to zero after the rolling window expires.

The same grid then assembles 64 oak planks from 16 logs. The fixture checks active CPU work, progress, backlog, completion and stored output. Removing the drive must invalidate the attached reading.

The three 1.20.1 and 1.21.1 candidate JARs built and passed the six automated arithmetic, history and resource checks per target. On NeoForge 1.21.1 the client loaded the four Machinometry integrations together. An ME Drive with one 1K item cell accepted 4,000 iron ingots. The panel displayed one occupied bay out of ten, 508 of 1,024 bytes used and an idle crafting CPU. The byte count includes eight bytes of type overhead. The software-rendered panel inspection covered south-facing gauges. It did not verify every mounting direction, remote multiplayer or either 1.20.1 client.

The original two dedicated GameTests passed on NeoForge 1.21.1, Forge 1.20.1 and Fabric 1.20.1. The Fabric GameTest server ran on JDK 21 with Java 17 compilation. All three runs exercised actual drive, provider, assembler and CPU blocks.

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

Run these checks sequentially within each platform. The loader runs use a separate test world. Verify the log contains `All 6 required tests passed` and inspect `run/reports/gametest.xml` on Fabric.

The first GameTest constructs a powered grid with an ME Drive, item cell, crafting storage and two physical probes. It checks simulated, rejected, partial and simultaneous operations plus byte accounting and drive removal. The second GameTest encodes an oak plank pattern for a real pattern provider and molecular assembler, submits a 64-plank job, then checks the active job and completion dials against stored outputs. The suite now also checks that active crafting progress and backlog sum to total work. The third test splits a five-node powered grid into two independent halves. Only the left half can observe 27 ingots entering the left drive. After reconnection, inserting 13 ingots from the right must produce matching readings at both ends. The fourth test compares channels and nodes before and after observation, then swaps the entire grid at the same position. A regular 1k cell accepts 8,128 of 9,000 offered ingots. With an Overflow Destruction Card the new cell accepts all 9,000 and returns only 8,128. The replacement must complete its own warm-up. Graphical inspection and large factory benchmarks remain separate acceptance requirements.


The fifth test powers a pair of ME P2P tunnels, uses AE2 memory card settings to link them, checks the external channel load and changes frequency. The sixth configures, clears and replaces a locked ME Storage Monitor. Add `-PoffsetTests` to the GameTest commands with the matching foundation candidate to exercise the physical panels as well. These assertions cover preview, a connected tunnel, two dials on one monitor, restoring a separate cable host and panel selection from saved data, and invalidation on replacement by another monitor on the same cable.

On all five targets, AE2 saves each cable side separately. The `AEBasePart.readFromNBT` and `writeToNBT` hooks preserve a UUID under `machinometry:part_id` only after a link is committed. The interface comes from `MountSelection.Part` in the foundation. Forge 1.12.2 uses a transformer for the two rv6 methods. The newer versions use Mixins. A tool that copies raw world NBT may duplicate the marker, unlike normal removal and placement.

### CPU warnings

Both legacy releases expose only active CPUs through the crafting service.
Reading the private completion flag avoids calling the legacy busy check,
which removes finished task entries. The existing cluster transformer and
mixin expose that flag without writing to the CPU. A completed CPU with
items in its native crafting inventory contributes one warning. The modern
adapters read the active CPU logic's failed storage flag and, on 19.2.20,
its explicit job suspension flag. Slow work alone cannot establish a stall.
