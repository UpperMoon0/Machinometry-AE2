# Machinometry: Applied Energistics

Turn your ME network into a readable control panel. Mount physical gauges beside ME cables and drives to see local channel use, controller status, energy demand, cell occupancy, storage pressure and crafting activity. Separate dials track accepted item and fluid transfers in each direction. Observe a configured ME Storage Monitor to follow one resource or check its crafting patterns.

## ME storage room

One 1k cell holds 4,000 iron ingots. The middle gauge shows 508 bytes in use. The other two show one occupied cell slot and no busy crafting CPUs.

![ME storage room](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/room.png)

![ME cell occupancy, bytes used and busy CPUs on the same powered grid](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/detail.png)

Right-click the **ME Cell Byte Gauge** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![ME Cell Byte Gauge settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/ui.png)

### All 31 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 31 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/faces.png)

## Switching readings at the crafting grid

Craft the first instrument in a row. Place it alone in any crafting grid to get the next one. Repeat to cycle back.

- ME Crafting CPU Gauge → Crafting Job Counter → CPU Gauge
- ME Channel Usage Gauge → Channel Capacity → P2P Channels → Channel Usage
- ME Crafting Progress Gauge → Crafting Backlog → Crafting Progress

Use the job counter for a raw count of busy CPUs and the CPU gauge for utilization. Mount the P2P variant against the external tunnel face.

Existing installations keep their readings and alarms. Conversions create a fresh item. Use an unconfigured spare if you want to preserve a setup.

## Using the instruments

The instruments are passive observers and use no ME channels. Inspect a dial for its exact reading, set an alarm threshold, or send a proportional signal to a comparator.

Install the matching versions of **Machinometry**, **Applied Energistics 2** and their dependencies on both client and server. Other Machinometry integrations are optional.

The Forge editions for Minecraft 1.12.2 and 1.16.5 include all 31 instruments, including committed item and fluid transfers and crafting completion rates.

[Instrument guide](https://github.com/UpperMoon0/Machinometry-AE2/blob/main/docs/instruments.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-AE2/blob/main/LICENSE)
