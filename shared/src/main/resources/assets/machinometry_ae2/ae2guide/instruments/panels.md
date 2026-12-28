---
navigation:
  parent: machinometry_ae2:instruments/first-reading.md
  title: Remote panels
  icon: minecraft:compass
  position: 60
---

# Put the warning in your control room

<ItemImage id="minecraft:compass" scale="2" />

Make two identical [Cell Byte Gauges](first-reading.md). Install the first on the ME grid and place the other in the control room.

1. Use a compass on the local gauge.
2. Within 1,200 game ticks, use it on the matching gauge in the same dimension, at most 64 blocks away.
3. Inspect the receiver with an empty hand. Its source coordinates appear beside the reading. Sneak and use it to set a separate alarm threshold.

Both gauges must stay loaded. The source must keep ticking. The receiver can lag by one sampling interval. A blank receiver means the reading is unavailable. It cannot relay another receiver.

Use the compass on the receiver to restore local measurement. If you replace the source gauge, unlink the receiver and set up the pair again.

## Reading a trend

The number after the current reading is the mean. The bracketed pair gives the lowest and highest readings in the current series of up to 60 samples. A disconnect starts a fresh series. The two gauges sample separately, so their histories can differ.
