package com.nstut.machinometry.ae2;

import appeng.api.implementations.parts.IPartStorageMonitor;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.data.IAEItemStack;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.parts.p2p.PartP2PTunnelME;
import appeng.api.networking.*;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.pathing.IPathingGrid;
import appeng.api.networking.security.ISecurityGrid;
import appeng.api.storage.IStorageChannel;
import appeng.api.storage.*;
import appeng.api.storage.channels.IFluidStorageChannel;
import appeng.api.storage.channels.IItemStorageChannel;
import appeng.api.util.AEPartLocation;
import appeng.api.AEApi;
import appeng.core.AEConfig;
import appeng.core.features.AEFeature;
import appeng.me.GridNode;
import appeng.me.storage.DriveWatcher;
import appeng.tile.networking.TileWireless;
import appeng.tile.storage.TileDrive;
import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;
import java.util.EnumMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

final class Measurements {
    private static final java.util.WeakHashMap<IGrid, LegacyStats.Uptime> UPTIME = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<TileDrive, LegacyStats.Runway> RUNWAY = new java.util.WeakHashMap<>();
    private static final NetworkSamples<IGrid, EnumMap<Meter, Reading>> GRID =
            new NetworkSamples<>(10, Measurements::network);
    private static final NetworkSamples<TileDrive, EnumMap<Meter, Reading>> DRIVES =
            new NetworkSamples<>(10, Measurements::drive);

    static Reading read(Meter meter, WorldServer level, BlockPos pos, EnumFacing side) {
        return read(meter, level, pos, side, null);
    }

    static Reading read(Meter meter, WorldServer level, BlockPos pos, EnumFacing side, com.nstut.machinometry.api.History history) {
        if (!level.isBlockLoaded(pos)) return Reading.unavailable();
        Object target = level.getTileEntity(pos);
        if (!(target instanceof IGridHost)) return Reading.unavailable();
        IGridNode node;
        IPartStorageMonitor monitor = null;
        if (meter == Meter.STOCK || meter == Meter.PATTERN || meter == Meter.P2P_CHANNELS) {
            if (!(target instanceof IPartHost)) return Reading.unavailable();
            IPart part = ((IPartHost) target).getPart(side);
            if (meter == Meter.P2P_CHANNELS) {
                if (!(part instanceof PartP2PTunnelME)) return Reading.unavailable();
                node = part.getExternalFacingNode();
            } else {
                if (!(part instanceof IPartStorageMonitor)) return Reading.unavailable();
                monitor = (IPartStorageMonitor) part;
                node = monitor.getGridNode();
            }
        } else {
            node = ((IGridHost) target).getGridNode(AEPartLocation.fromFacing(side));
        }
        if (node == null || node.getGrid() == null) return Reading.unavailable();
        IGrid grid = node.getGrid();
        ISecurityGrid security = grid.getCache(ISecurityGrid.class);
        if (security == null || security.isAvailable()
                || LegacySecurity.hasProvider(grid.getMachinesClasses(), type -> !grid.getMachines(type).isEmpty())) {
            LegacyActivity.invalidate(grid);
            GRID.invalidate(grid);
            UPTIME.remove(grid);
            if (target instanceof TileDrive) {
                DRIVES.invalidate((TileDrive) target);
                RUNWAY.remove(target);
            }
            return Reading.unavailable();
        }
        if (history != null && "network".equals(com.nstut.machinometry.api.MeasurementProfile.forId(meter.instrument.id()).scope()))
            history.trackNetwork(grid);
        if (meter == Meter.NETWORK_STATUS) return Reading.of(node.isActive() ? 1 : 0, 1);
        IPathingGrid pathing = grid.getCache(IPathingGrid.class);
        if (meter == Meter.CONTROLLER_STATUS) {
            switch (pathing.getControllerState()) {
                case NO_CONTROLLER: return Reading.of(0, 2);
                case CONTROLLER_ONLINE: return Reading.of(1, 2);
                case CONTROLLER_CONFLICT: return Reading.of(2, 2);
                default: return Reading.unavailable();
            }
        }
        long tick = level.getTotalWorldTime();
        if (meter == Meter.NETWORK_UPTIME) {
            IEnergyGrid energy = grid.getCache(IEnergyGrid.class);
            return UPTIME.computeIfAbsent(grid, ignored -> new LegacyStats.Uptime())
                    .sample(tick, grid.getNodes().size(), !pathing.isNetworkBooting() && energy.isNetworkPowered());
        }
        if (pathing.isNetworkBooting()) return Reading.unavailable();
        if (monitor != null) {
            if (!node.isActive()) return Reading.unavailable();
            Object displayed = monitor.getDisplayed();
            if (!(displayed instanceof IAEItemStack)) return Reading.unavailable();
            IAEItemStack key = (IAEItemStack) displayed;
            if (history != null) history.track(monitor, key.copy().setStackSize(1));
            if (meter == Meter.STOCK) return Reading.of(key.getStackSize());
            ICraftingGrid crafting = grid.getCache(ICraftingGrid.class);
            return Reading.of(crafting.getCraftingFor(key, null, 0, level).size());
        }
        if (meter == Meter.CHANNEL_CAPACITY || meter == Meter.CHANNEL_USAGE || meter == Meter.P2P_CHANNELS) {
            if (!(node instanceof GridNode) || node.hasFlag(GridFlags.CANNOT_CARRY)) return Reading.unavailable();
            // rv6 PathGridCache bypasses both channel limits when the feature is disabled.
            return ChannelReading.sample(AEConfig.instance().isFeatureEnabled(AEFeature.CHANNELS),
                    node.hasFlag(GridFlags.DENSE_CAPACITY), ((GridNode) node).usedChannels(),
                    meter == Meter.CHANNEL_CAPACITY);
        }
        switch (meter) {
            case INSERTION: case EXTRACTION: case FLUID_INSERTION: case FLUID_EXTRACTION: case COMPLETION:
                return LegacyActivity.watch(grid, level, meter);
            case EXHAUSTION:
                if (!(target instanceof TileDrive) || !node.isActive()) return Reading.unavailable();
                TileDrive drive = (TileDrive) target;
                LegacyStats.Runway runway = RUNWAY.computeIfAbsent(drive, ignored -> new LegacyStats.Runway());
                boolean changed = runway.forecast.observe(0, grid);
                for (int i = 0; i < drive.getCellCount(); i++)
                    changed |= runway.forecast.observe(i + 1, drive.getInternalInventory().getStackInSlot(i));
                runway.forecast.finish(drive.getCellCount() + 1);
                if (changed) DRIVES.invalidate(drive);
                return runway.sample(tick, DRIVES.read(drive, tick).get(Meter.STORAGE_BYTES));
            case ITEM_CAPACITY: case FLUID_CAPACITY: case STORAGE_BYTES:
            case STORAGE_TYPES: case SATURATION: case CELL_OCCUPANCY:
                if (!(target instanceof TileDrive) || !node.isActive()) return Reading.unavailable();
                return DRIVES.read((TileDrive) target, level.getTotalWorldTime()).getOrDefault(meter, Reading.unavailable());
            default:
                return GRID.read(grid, level.getTotalWorldTime()).getOrDefault(meter, Reading.unavailable());
        }
    }

    private static EnumMap<Meter, Reading> network(IGrid grid) {
        EnumMap<Meter, Reading> values = new EnumMap<>(Meter.class);
        IEnergyGrid energy = grid.getCache(IEnergyGrid.class);
        values.put(Meter.ENERGY_CONSUMPTION, Reading.of(energy.getAvgPowerUsage()));
        values.put(Meter.ENERGY_SUPPLY, Reading.of(energy.getAvgPowerInjection()));
        values.put(Meter.ENERGY_BUFFER, Reading.of(energy.getStoredPower(), energy.getMaxStoredPower()));
        values.put(Meter.GRID_NODES, Reading.of(grid.getNodes().size()));
        int wireless = 0;
        for (IGridNode node : grid.getMachines(TileWireless.class)) if (node.isActive()) wireless++;
        values.put(Meter.WIRELESS_ACCESS, Reading.of(wireless));
        ICraftingGrid crafting = grid.getCache(ICraftingGrid.class);
        LegacyStats.Work work = new LegacyStats.Work();
        int busy = 0, alarms = 0;
        boolean supportedCpus = true;
        BigInteger memory = BigInteger.ZERO;
        java.util.Set<ICraftingCPU> cpus = crafting.getCpus();
        for (ICraftingCPU cpu : cpus) {
            // Native isBusy() prunes the task map on these two releases.
            // Read the lifecycle flag instead, including waits for external jobs.
            if (cpu instanceof CraftingCPUCluster && cpu instanceof LegacyActivity.CpuState) {
                CraftingCPUCluster cluster = (CraftingCPUCluster) cpu;
                if (!((LegacyActivity.CpuState) cpu).machinometry$complete()) {
                    busy++;
                    work.add(cluster.getStartItemCount(), cluster.getRemainingItemCount());
                } else if (cluster.getInventory() instanceof appeng.crafting.MECraftingInventory) {
                    appeng.crafting.MECraftingInventory buffer =
                            (appeng.crafting.MECraftingInventory) cluster.getInventory();
                    if (!buffer.getItemList().isEmpty()) alarms++;
                } else {
                    supportedCpus = false;
                }
            } else {
                supportedCpus = false;
            }
            memory = memory.add(BigInteger.valueOf(cpu.getAvailableStorage()));
        }
        if (!cpus.isEmpty() && supportedCpus) values.put(Meter.CPU_USAGE, Reading.of(busy, cpus.size()));
        values.put(Meter.CRAFTING_PROGRESS, supportedCpus ? work.progress() : Reading.unavailable());
        values.put(Meter.BACKLOG, supportedCpus ? work.backlog() : Reading.unavailable());
        values.put(Meter.CPU_ALARM, supportedCpus ? Reading.of(alarms) : Reading.unavailable());
        values.put(Meter.ACTIVE_JOBS, supportedCpus ? Reading.of(busy) : Reading.unavailable());
        values.put(Meter.CRAFTING_MEMORY, Reading.of(memory));
        return values;
    }

    private static EnumMap<Meter, Reading> drive(TileDrive drive) {
        EnumMap<Meter, Reading> result = new EnumMap<>(Meter.class);
        int occupied = 0, full = 0;
        for (int i = 0; i < drive.getCellCount(); i++) {
            if (!drive.getInternalInventory().getStackInSlot(i).isEmpty()) occupied++;
            if (drive.getCellStatus(i) == 3) full++;
        }
        result.put(Meter.CELL_OCCUPANCY, Reading.of(occupied, drive.getCellCount()));
        result.put(Meter.SATURATION, LegacyStats.fullCells(full, occupied));
        if (occupied == 0) return result;
        Totals bytes = new Totals(), types = new Totals(), items = new Totals(), fluids = new Totals();
        int recognized = 0;
        for (IStorageChannel<?> channel : AEApi.instance().storage().storageChannels()) {
            for (Object watcher : drive.getCellArray(channel)) {
                if (!(watcher instanceof DriveWatcher)) return result;
                Object handler = ((DriveWatcher<?>) watcher).getInternal();
                if (!(handler instanceof ICellInventoryHandler)) return result;
                ICellInventory<?> cell = ((ICellInventoryHandler<?>) handler).getCellInv();
                if (cell == null) return result;
                recognized++;
                bytes.add(cell.getUsedBytes(), cell.getFreeBytes());
                types.add(cell.getStoredItemTypes(), cell.getRemainingItemTypes());
                Totals family = channel instanceof IItemStorageChannel ? items :
                        channel instanceof IFluidStorageChannel ? fluids : null;
                if (family != null) family.add(cell.getStoredItemCount(), cell.getRemainingItemCount());
            }
        }
        if (recognized != occupied) return result;
        result.put(Meter.STORAGE_BYTES, bytes.read());
        result.put(Meter.STORAGE_TYPES, types.read());
        result.put(Meter.ITEM_CAPACITY, items.read());
        result.put(Meter.FLUID_CAPACITY, fluids.read());
        return result;
    }
}
