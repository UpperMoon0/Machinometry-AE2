---
navigation:
  title: Machinometry
  icon: machinometry_ae2:storage_bytes
  position: 65
item_ids:
- machinometry_ae2:storage_bytes
---

# Your first ME dial

Use a **Cell Byte Gauge** to see when a drive bank needs more room. One dial reads all active ME Drives on the same grid. It requires neither a channel nor a separate power cable.

<GameScene zoom="5" interactive={true}>
  <Block id="ae2:creative_energy_cell" x="-1" />
  <Block id="ae2:drive" p:facing="north" />
  <Block id="machinometry_ae2:storage_bytes" x="1" p:facing="east" />
</GameScene>

Rotate this example to see how the dial sits against the drive. The creative energy cell stands in for your normal grid power. The diagram shows placement only.

1. Put a standard 1k item cell in a powered ME Drive. Leave its front accessible.
2. Place the gauge against a side that accepts cable. The back of the gauge must touch the drive.
3. Store a stack of cobblestone. Watch the dial rise as the drive uses more bytes. AE2 spends some bytes on the item type itself.
4. Right-click the dial with an empty hand to open settings. Enable **Alarm**, choose **At least** and **Percent**, set the threshold to 10 and select **Apply**.
5. Place a redstone lamp against an enabled output side of the gauge. Add cobblestone until the lamp lights. A comparator reads the fill level even with the alarm disabled.

A missing needle means the source is unavailable. Check grid power, the connection face and the installed cell. A needle at the start of the scale means a valid zero.

<Recipe id="machinometry_ae2:storage_bytes" />

## Next steps

- [Trace a channel or power problem](network.md)
- [Compare bytes, types and drive space](capacity.md)
- [Measure transfers in both directions](flow.md)
- [Watch a single resource and its patterns](selection.md)
- [Follow a crafting job](crafting.md)
- [Build a remote instrument panel](panels.md)
