# ME instrument guide

Open **Readings** in the gauge settings to select a measurement. The CPU Gauge also counts active jobs. The Channel Usage Gauge cycles through capacity and P2P channels. The Progress Gauge also shows backlog. Select a mode before linking an offset panel. Each mode saves its own alarm.


On Minecraft 1.20.1 and 1.21.1, open the AE2 guide and look for **Machinometry**. Start with a Cell Byte Gauge and a powered ME Drive. You can also hover over an instrument in your inventory and use the guide shortcut shown in its tooltip. On 1.12.2 and 1.16.5, use this page as your reference.

![The Cell Byte Gauge and ME Drive in the AE2 guide](first-reading.png)

By default, dials sample the block immediately behind them. [Select a nearby face](#keep-the-working-face-open) to leave room for a cable or controls. Right-click to open settings and configure the alarm. The comparator uses a 0–15 scale capped at the top of the dial. Alarms use a percentage of the measured capacity when available, otherwise a fixed dial scale. The numeric reading retains the actual value above that scale.

## Power and channels

| Instrument | What the dial measures |
| --- | --- |
| Network Status Indicator | 1 for an active target node with power, boot complete and required channels, 0 otherwise |
| Channel Usage Gauge | Channels carried by this node over its local capacity |
| Channel Capacity Gauge | This node's maximum channels, with 32 at full scale |
| Grid Node Counter | Grid nodes, including cable nodes, with 128 at full scale |
| Energy Consumption Meter | AE2's moving average drain in AE/t, scale 256 |
| Energy Supply Meter | AE2's moving average injection in AE/t, scale 256 |
| Energy Buffer Gauge | Stored AE over the energy service's current maximum |
| Controller Indicator | 0 for an ad hoc grid, 1 for an online controller, 2 for a controller conflict |
| Network Uptime Meter | Seconds observed powered and booted, scale 3,600 |
| P2P Channel Gauge | Channels on the external node of the selected ME P2P tunnel |
| Wireless Access Indicator | Active wireless access points on this grid, scale 4 |

A grid may contain several nodes per device. A wireless access point count cannot guarantee that a particular terminal is in range. Local channel readings are unavailable during boot, on nodes that cannot carry channels or in infinite channel mode. Uptime starts over after a sampling gap over one second, an observed outage, a change in node count or a server restart. Brief interruptions between samples can go undetected.

## Drives and flow

| Instrument | What the dial measures |
| --- | --- |
| Item Cell Gauge | Item units stored over stored units plus remaining item space |
| Fluid Cell Gauge | Fluid units stored over stored units plus remaining fluid space |
| Cell Byte Gauge | Used bytes including type overhead over total installed bytes |
| Cell Type Gauge | Used type slots over total slots, counted separately per cell |
| Drive Occupancy Gauge | Occupied drive bays over all bays |
| Stock Gauge | Raw units reported by a configured ME Storage Monitor |
| Network Item Insertion Meter / Network Item Extraction Meter | Accepted item units per game second, scale 256 each |
| Network Fluid Insertion Meter / Network Fluid Extraction Meter | Accepted native fluid units per game second, scale 10,000 each |
| Full Cell Warning | Cells reporting FULL, alarm at one full cell |
| Estimated Byte Runway | Estimated seconds until measured drive bytes fill, scale 3,600 |

Drive totals cover active standard ME Drives on this grid. They exclude external storage, ME Chests and other storage providers. A creative or unsupported cell makes the corresponding grid capacity readings unavailable. Occupancy still counts installed cells. Item and fluid space uses AE2's remaining amount at the **current** type overhead. A new type can need additional bytes. Filters, partitions and per-type restrictions can prevent insertion sooner. A full type list alone does not mean every stored type has run out of space.

Read the ivory band on the fluid meter. A wide crown marks insertion into the network. A wide foot marks extraction. Both attach to the side of a network device. Neither moves fluid.

![ME fluid meters on the left and Refined Storage meters on the right, each pair measuring 8,000 mB/s in and 4,000 mB/s out](fluid-meters.png)

*On both networks, 400 mB enters and 200 mB leaves each tick. The needles differ because the default scales differ. Each pair works independently.*

The ME and Refined Storage meters keep their original automatic scales so existing percentage alarms and comparators stay calibrated. ME uses 256 items/s and 10,000 native fluid units/s. Refined Storage uses 128 items/s and 16 buckets/s. To compare traffic on the same scale, set **Full scale** on both networks to 128 for items or 16,000 mB for fluids (1,296,000 droplets on Fabric). This calibrates the comparator and percentage alarm. The physical dial keeps its native scale.

One bucket equals 1,000 mB on Forge and NeoForge or 81,000 droplets on Fabric. Insertion and extraction count successful operations at the grid inventory boundary, including internal users of that inventory. Voided material accepted by a cell counts as accepted. The meters do not describe production, consumption or net changes. A transfer routed through two distinct grids is visible at each boundary. Each window covers 20 complete game ticks, excluding the current tick. No lifetime count is displayed.

Runway uses net byte growth over at least ten seconds at stable capacity. This estimate goes blank when growth is absent or the observation is interrupted. Swapping a cell restarts the estimate even if the new cell has the same capacity. Changes to the mix of stored types can affect the estimate.

## Crafting

Each busy CPU runs one current job. Use **Crafting CPU Gauge** to detect when the grid runs out of spare processors. Use **Crafting Job Counter** for a fixed job threshold that stays the same as you add more CPUs. For example, two jobs on four CPUs give a comparator strength of 7 on the gauge and 3 on the counter. If you add four idle CPUs, the gauge drops to 3 and the counter stays at 3.

| Instrument | What the dial measures |
| --- | --- |
| Crafting CPU Warning | Number of CPUs reporting a problem, alarm at one |
| Crafting CPU Gauge | Busy CPUs over total CPUs exposed by AE2 |
| Crafting Storage Meter | Sum of installed CPU storage in bytes, scale 16,384 |
| Crafting Job Counter | Busy CPUs, one current job per CPU, scale 8 |
| Crafting Progress Gauge | Sum of reported progress over total tracked work in active jobs |
| Crafting Completion Meter | Successfully finished jobs in the previous 20 complete ticks, scale 4 |
| Pattern Indicator | Number of available patterns for the selected output, alarm at one |
| Crafting Backlog Gauge | Remaining tracked work in active jobs, scale 1,000 |

### Keep the working face open

Place the dial within eight blocks of the machine. Right-click air with the Gauge Configurator and choose **Link machine**. Crouch and use it on the desired face. Release crouch and use it on the dial within 30 seconds. Repeat for each dial.

* Select the ME P2P tunnel's outer face before installing its cable. Leave the tunnel in place and connect the cable after selection. A neighboring cable measures its own segment.
* On older builds with direct mounting only, a dial cannot share the tunnel's external space with a cable. For drive readings, leave the bays and network connection clear. On 1.12.2 and 1.16.5, a second drive reports its own cells.
* Leave the ME Storage Monitor display clear by selecting the same face for both Stock and Pattern. An adjacent face can belong to another part.

A linked dial remembers the individual tunnel or monitor across world saves. Replacing that part, even with the same type on the same cable, leaves the dial disconnected. Use **Link machine** again to confirm the new target. Links made before this feature may also need one confirmation.

For stock and patterns, configure an ME Storage Monitor using AE2's controls first. Select the monitor's display face for each instrument. It follows the monitor's selected key. The existing monitor needs its normal channel. The dial adds none. A missing key or inactive monitor gives no reading.

AE2 tracks work across ingredients and intermediate steps. Progress can change when jobs start or finish. Idle CPUs have no progress percentage. The backlog excludes requests that have yet to become active jobs. On 1.12.2 and 1.16.5 the CPU warning counts completed CPUs with items still in their internal inventory. This can include a brief wait before AE2 returns those items. On 1.20.1 and 1.21.1 it counts active idle CPUs that AE2 could not empty into storage. On 1.21.1 it includes jobs explicitly suspended in AE2. Each affected CPU counts once. A slow job alone never raises the warning.

## Display Boards

With Machinometry: Create and Create 6 on Minecraft 1.20.1 or 1.21.1, you can show a reading from any Machinometry instrument on a Display Board.

1. Mount the gauge on its machine and check that the needle is visible.
2. Assemble a Display Board and drive it with a spinning cogwheel.
3. Hold a Display Link and right-click the board to select the destination.
4. Without sneaking, place the link on a free face of the gauge. Open the link, choose **Instrument Reading**, select a row and confirm.

The link refreshes once per second. Two dashes mean the reading is unavailable. Keep the gauge, machine and display loaded and within Create’s link range. For a warning lamp, use the alarm output at the gauge.

## Troubleshooting

- **No reading on a drive.** Attach to a side or back face that accepts an ME cable. Allow the grid to reboot. Check whether the requested cell family is installed.
- **Unexpectedly high channel use.** Inspect the same cable segment, especially close to controllers or a P2P endpoint. A subnet reports its own grid only.
- **Redstone stays on.** Check the configured threshold and the dial's full scale. On status dials a high output can mean healthy operation.
- **Missing recipes.** Check the loader and Minecraft version of every dependency. Recipes include shaped crafting and one-item recovery for legacy variants and are visible to standard recipe viewers.
