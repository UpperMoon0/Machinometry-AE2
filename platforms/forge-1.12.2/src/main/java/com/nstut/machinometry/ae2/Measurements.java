package com.nstut.machinometry.ae2;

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
    private static final NetworkSamples<IGrid, EnumMap<Meter, Reading>> GRID =
            new NetworkSamples<>(10, Measurements::network);
    private static final NetworkSamples<TileDrive, EnumMap<Meter, Reading>> DRIVES =
            new NetworkSamples<>(10, Measurements::drive);

    static Reading read(Meter meter, WorldServer level, BlockPos pos, EnumFacing side) {
        if (!level.isBlockLoaded(pos)) return Reading.unavailable();
        Object target = level.getTileEntity(pos);
        if (!(target instanceof IGridHost)) return Reading.unavailable();
        IGridNode node = ((IGridHost) target).getGridNode(AEPartLocation.fromFacing(side));
        if (node == null || node.getGrid() == null) return Reading.unavailable();
        IGrid grid = node.getGrid();
        ISecurityGrid security = grid.getCache(ISecurityGrid.class);
        if (security == null || security.isAvailable()) return Reading.unavailable();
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
        if (pathing.isNetworkBooting()) return Reading.unavailable();
        if (meter == Meter.CHANNEL_CAPACITY || meter == Meter.CHANNEL_USAGE) {
            if (!(node instanceof GridNode) || node.hasFlag(GridFlags.CANNOT_CARRY)) return Reading.unavailable();
            // rv6 PathGridCache bypasses both channel limits when the feature is disabled.
            return ChannelReading.sample(AEConfig.instance().isFeatureEnabled(AEFeature.CHANNELS),
                    node.hasFlag(GridFlags.DENSE_CAPACITY), ((GridNode) node).usedChannels(),
                    meter == Meter.CHANNEL_CAPACITY);
        }
        switch (meter) {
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
        int busy = 0;
        BigInteger memory = BigInteger.ZERO;
        java.util.Set<ICraftingCPU> cpus = crafting.getCpus();
        for (ICraftingCPU cpu : cpus) {
            if (cpu.isBusy()) busy++;
            memory = memory.add(BigInteger.valueOf(cpu.getAvailableStorage()));
        }
        if (!cpus.isEmpty()) values.put(Meter.CPU_USAGE, Reading.of(busy, cpus.size()));
        values.put(Meter.ACTIVE_JOBS, Reading.of(busy));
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
        if (occupied == 0) return result;
        result.put(Meter.SATURATION, Reading.of(full, occupied));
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
