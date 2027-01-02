# Machinometry: Applied Energistics

<img src="shared/src/main/resources/assets/machinometry_ae2/logo.png" alt="Machinometry AE2 gauge" width="96" align="right">

Read an ME grid from the factory floor. Watch channels on a cable, compare energy supply with demand, see how many bytes the drives use and route an alarm to redstone. Each physical dial has one job. A dial never joins the grid or requests a channel.

**Mod compatibility** — Install [Machinometry 0.1.2](https://github.com/UpperMoon0/Machinometry/releases/tag/v0.1.2), Applied Energistics 2 and this add-on for the same Minecraft version and loader. Open the Machinometry chapter in the AE2 guide on supported versions. [Check versions](docs/compatibility.md) · [HUD, computer and display options](https://github.com/UpperMoon0/Machinometry/blob/main/docs/compatibility.md)

[Instrument guide](docs/instruments.md) · [Changelog](CHANGELOG.md) · [NsTut Discord](https://discord.gg/4vD9WuT2As)

## ME storage room

One 1k cell holds 4,000 iron ingots. The middle gauge shows 508 bytes in use. The other two show one occupied cell slot and no busy crafting CPUs.

![ME storage room](docs/gallery/room.png)

![ME cell occupancy, bytes used and busy CPUs on the same powered grid](docs/gallery/detail.png)

Right-click the **ME Cell Byte Gauge** to open its settings. The screen shown here uses [OpenUI MC](https://github.com/UpperMoon0/OpenUI-MC).

![ME Cell Byte Gauge settings in OpenUI MC](docs/gallery/ui.png)

### All 31 instrument faces

*NeoForge 1.21.1. This gallery uses Ponder example readings. The workshop and settings above show live machines.*

![All 31 instrument faces on NeoForge 1.21.1 with Ponder example readings](docs/gallery/faces.png)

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

## Learning the dials

On 1.20.1 and 1.21.1, open **Machinometry** in the AE2 guide. Rotate the ME Drive example to see where the Cell Byte Gauge attaches. On older versions, start with the [instrument guide](docs/instruments.md).

## Installation

This is a development preview. The [compatibility table](docs/compatibility.md) separates available upstream artifacts from tested combinations. Install matching builds of [Machinometry](https://github.com/UpperMoon0/Machinometry), [Applied Energistics 2](https://modrinth.com/mod/ae2) and this add-on on the server and every client. The legacy Forge builds include [31 instruments on both 1.12.2 and 1.16.5](docs/compatibility.md#legacy-forge-catalogue). Include GuideME on Forge 1.20.1 and NeoForge 1.21.1, or Fabric API and the dependencies of Machinometry on Fabric. Use the same Minecraft version and loader for all files.

Other Machinometry integrations are optional. A second factory can use [Refined Storage instruments](https://github.com/UpperMoon0/Machinometry-Refined-Storage) without changing your ME grid.

## First reading

1. Find the ME Cell Byte Gauge in the Redstone tab, or craft one using the recipe viewer. Look for a processor, Fluix cable, comparator and glass pane.
2. Place the gauge against an exposed connection on a powered ME cable or the side of an ME Drive. The dial faces you. Keep the front of the drive accessible.
3. Right-click the dial to open settings. Choose a threshold and the faces that send alarm power. Turn the alarm off to keep only the comparator output.
4. Read the proportional signal with a comparator or connect redstone for the alarm. For example, select 80% to light a warning lamp before your cells run out of bytes.

If the needle disappears, check the connected face, grid power and the instrument's prerequisites. Flow meters need a complete second of observation. A missing reading differs from an observed zero.

This independent add-on is maintained by UpperMoon0.

## Computers

Read these instruments from Lua with the optional [Machinometry computer interface](https://github.com/UpperMoon0/Machinometry/blob/main/docs/computers.md). The computer reads the same server sample as the dial.

## License

[GNU General Public License v3.0 only](LICENSE) (GPL-3.0-only).
