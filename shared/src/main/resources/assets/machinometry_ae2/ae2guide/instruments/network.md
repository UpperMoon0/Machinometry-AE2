---
navigation:
  parent: machinometry_ae2:instruments/first-reading.md
  title: Power and channels
  icon: machinometry_ae2:channel_usage
  position: 10
item_ids:
- machinometry_ae2:network_status
- machinometry_ae2:channel_usage
- machinometry_ae2:channel_capacity
- machinometry_ae2:grid_nodes
- machinometry_ae2:energy_consumption
- machinometry_ae2:energy_supply
- machinometry_ae2:energy_buffer
- machinometry_ae2:controller_status
- machinometry_ae2:network_uptime
- machinometry_ae2:p2p_channels
- machinometry_ae2:wireless_access
---

# Why is this branch offline?

Open **Readings** on the **ME Channel Usage Gauge** to select **ME P2P Channel Gauge**.

Open **Readings** on the **ME Channel Usage Gauge** to select **ME Channel Capacity Gauge**.

<ItemImage id="machinometry_ae2:channel_usage" scale="2" />

Mount a **Network Status Indicator** on the affected device. A one means its node is active. If you see zero, wait for the grid to finish booting, then work back toward the controller.

## Check the cable

Place a **Channel Usage Gauge** against a cable segment. Compare its reading with a **Channel Capacity Gauge** on the same segment. Move upstream past a branch to see the combined load. A reading of 8 out of 8 explains why one more device might need a second route.

## Read a connected ME P2P tunnel

Place a **P2P Channel Gauge** within eight blocks, away from the cable path. Right-click air with the Gauge Configurator and choose **Link machine**.

1. Crouch and use the configurator on the outer face of the ME P2P tunnel before attaching its external cable.
2. Release crouch and use the configurator on the gauge within 30 seconds.
3. Connect the cable and power both networks. Check the reading after boot.

The gauge reads channels on that endpoint's external node. Another face can hold a different part. A gauge placed directly in front would block the cable. Channel readings can disappear while the network boots, in infinite channel mode or on a node that cannot carry channels.

<Recipe id="machinometry_ae2:channel_usage" />

## Check power

Compare **Energy Supply** and **Energy Consumption** in AE per tick. These are moving averages. If demand keeps exceeding supply, watch the **Energy Buffer** for falling reserves.

The **Controller Indicator** reads zero on a controllerless network, one for an online controller and two for a conflict. **Network Uptime** counts observed seconds with power after boot. A change in node count, an outage, a long sampling gap or a restart can reset it.

## Check the grid

The **Grid Node Counter** includes cables. A device can contribute more than one node. The **Wireless Access Indicator** counts active access points on the grid. A player can still be out of range.

[Show a reading on a Create Display Board](panels.md)
