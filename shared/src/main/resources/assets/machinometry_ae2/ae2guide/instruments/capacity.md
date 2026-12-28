---
navigation:
  parent: machinometry_ae2:instruments/first-reading.md
  title: Drive capacity
  icon: machinometry_ae2:storage_types
  position: 20
item_ids:
- machinometry_ae2:item_capacity
- machinometry_ae2:fluid_capacity
- machinometry_ae2:storage_types
- machinometry_ae2:cell_occupancy
- machinometry_ae2:saturation
- machinometry_ae2:exhaustion
---

# Why won't a new item fit?

<ItemImage id="machinometry_ae2:storage_types" scale="2" />

A drive can have free bytes and still reject a new type. Mount these gauges against exposed cable connections on the same grid.

1. Compare the [Cell Byte Gauge](first-reading.md) with the **Cell Type Gauge**. If every type slot is taken, try adding more of a resource already in storage.
2. Check the **Drive Occupancy Gauge** for an empty bay before crafting another drive. It counts installed cells, even when empty.
3. Look at the **Full Cell Warning**. One full cell can raise its alarm while other cells still have room.

<Recipe id="machinometry_ae2:storage_types" />

## Estimate how much fits

The **Item Cell Gauge** and **Fluid Cell Gauge** show stored amounts and space at the current type overhead. New types cost bytes. Partitions can also prevent insertion.

Only active standard ME Drives contribute to these totals. External storage and ME Chests are outside the measurement. Creative or unsupported cells can make a capacity reading unavailable.

## Estimate when to expand

The **Estimated Byte Runway** needs at least ten seconds of net byte growth at stable capacity. A blank estimate can mean the grid has stopped filling. Changing the mix of types can change the forecast. Use [flow meters](flow.md) to see what actually entered and left the grid.
