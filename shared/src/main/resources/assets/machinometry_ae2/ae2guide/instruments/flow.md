---
navigation:
  parent: machinometry_ae2:instruments/first-reading.md
  title: Insertion and extraction
  icon: machinometry_ae2:insertion
  position: 30
item_ids:
- machinometry_ae2:insertion
- machinometry_ae2:extraction
- machinometry_ae2:fluid_insertion
- machinometry_ae2:fluid_extraction
---

# See both directions

Place **ME Network Item Insertion Meter** and **ME Network Item Extraction Meter** on two exposed connections of the same grid. Import and export cobblestone at the same time. Give both meters a full game second to collect a reading.

<GameScene zoom="5" interactive={true}>
  <Block id="ae2:creative_energy_cell" x="-1" />
  <Block id="ae2:drive" p:facing="north" />
  <Block id="ae2:drive" p:facing="north" x="1" />
  <Block id="machinometry_ae2:insertion" z="1" p:facing="south" />
  <Block id="machinometry_ae2:extraction" x="1" z="1" p:facing="south" />
</GameScene>

The diagram shows the mounting faces. In your world, power the drives, insert an item cell and use import and export buses on the same grid to move items.

If 64 items enter while 64 leave in the same window, each meter reads 64 items per second. A stock gauge might show no change at all.

<Recipe id="machinometry_ae2:insertion" />

<Recipe id="machinometry_ae2:extraction" />

## What counts?

The connection is a sampling point for the whole grid. Two insertion meters on the same grid show the same traffic once their windows fill. Keep subnet readings separate.

Each meter covers the previous 20 complete game ticks. A simulated operation contributes nothing. If storage accepts only 12 items from a stack, the meter counts 12.

AE2 reports accepted operations at the grid inventory, including internal users. A voiding cell can accept resources without keeping them. A transfer across two grids can appear on both. Avoid summing them as factory production.

**ME Network Fluid Insertion Meter** and **ME Network Fluid Extraction Meter** work the same way. A bucket is 1,000 mB on Forge and NeoForge or 81,000 droplets on Fabric.

[Read a specific resource](selection.md)

<Recipe id="machinometry_ae2:fluid_insertion" />

<Recipe id="machinometry_ae2:fluid_extraction" />
