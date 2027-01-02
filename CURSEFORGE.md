# Machinometry: Applied Energistics

Turn your ME network into a readable control panel. Mount physical gauges beside ME cables and drives to see local channel use, controller status, energy demand, cell occupancy, storage pressure and crafting activity. Separate dials track accepted item and fluid transfers in each direction. Observe a configured ME Storage Monitor to follow one resource or check its crafting patterns.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Applied Energistics 2 and this add-on for the same Minecraft version and loader. Open the Machinometry chapter in the AE2 guide on supported versions. [Check versions](https://github.com/UpperMoon0/Machinometry-AE2/blob/main/docs/compatibility.md) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[![Watch the Machinometry trailer on YouTube](https://i.ytimg.com/vi/eMo6mSLYGQw/maxresdefault.jpg)](https://www.youtube.com/watch?v=eMo6mSLYGQw)

[Watch the Machinometry trailer on YouTube](https://www.youtube.com/watch?v=eMo6mSLYGQw)

## ME storage room

One 1k cell holds 4,000 iron ingots. The middle gauge shows 508 bytes in use. The other two show one occupied cell slot and no busy crafting CPUs.

![ME storage room](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/room.png)

![ME cell occupancy, bytes used and busy CPUs on the same powered grid](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/detail.png)

Right-click the **ME Cell Byte Gauge** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![ME Cell Byte Gauge settings in OpenUI MC](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/ui.png)

### All 31 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 31 instrument faces on NeoForge 1.21.1 with Ponder example readings](https://raw.githubusercontent.com/UpperMoon0/Machinometry-AE2/main/docs/gallery/faces.png)

## Selecting a reading

Craft the first gauge in each row. Right-click it with an empty hand, open **Readings**, choose a **Measurement** and press **Apply reading**. Choose a mode before linking an offset panel. Alarm settings are saved separately. A new alternate mode starts with its alarm off.

- Crafting CPU Gauge → Job Counter
- Channel Usage → Channel Capacity → P2P Channels
- Crafting Progress → Crafting Backlog

For P2P, use the external tunnel face. Choose the reading before linking a remote panel.

Old installations keep their reading and alarm. Craft a spare legacy variant alone to recover the primary gauge. This produces a fresh item.

Requires **Machinometry 0.1.2** or newer. Open **Readings** in the gauge settings to inspect recent samples. Under **Display**, choose **Diagnostic** or **Live value**, then press **Apply reading**. The Gauge Configurator copies the measurement, display and active alarm to compatible gauges. The needle and alarm keep using the live reading.

| Recent measurement | Instrument |
| --- | --- |
| Consecutive ticks at zero | ME Network Status Indicator |
| Smallest spare capacity, negative on overload | ME Channel Usage Gauge, ME Item Cell Gauge, ME Fluid Cell Gauge, ME Cell Byte Gauge, ME Cell Type Gauge, ME Drive Occupancy Gauge |
| Drop from the sampled peak | ME Grid Node Counter, ME Wireless Access Indicator, ME Crafting Storage Meter, ME Pattern Indicator |
| Current value minus the sampled minimum | ME Energy Consumption Meter |
| Lowest sampled value | ME Energy Supply Meter |
| Estimated seconds to zero at net drain | ME Energy Buffer Gauge, ME Stock Gauge |
| Changes between consecutive readings | ME Controller Indicator |
| Consecutive ticks above or below zero | ME Full Cell Warning, ME Crafting CPU Warning |
| Consecutive ticks at or above capacity | ME Crafting CPU Gauge |
| Ticks unchanged | ME Crafting Progress Gauge |

Only supported instruments appear on each version. Durations cover the current sample window. Forecasts assume the observed net rate continues.

## Using the instruments

The instruments are passive observers and use no ME channels. Inspect a dial for its exact reading, set an alarm threshold, or send a proportional signal to a comparator.

Install the matching versions of **Machinometry**, **Applied Energistics 2** and their dependencies on both client and server. Other Machinometry integrations are optional.

The Forge editions for Minecraft 1.12.2 and 1.16.5 include all 31 instruments, including committed item and fluid transfers and crafting completion rates.

## Documentation and support

- [Instrument guide](https://github.com/UpperMoon0/Machinometry-AE2/blob/main/docs/instruments.md)
- [Join the Discord community](https://discord.gg/4vD9WuT2As)
- [Report bugs on GitHub](https://github.com/UpperMoon0/Machinometry-AE2/issues)

[GNU General Public License v3.0 only](https://github.com/UpperMoon0/Machinometry-AE2/blob/main/LICENSE)
