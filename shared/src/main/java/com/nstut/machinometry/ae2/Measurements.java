package com.nstut.machinometry.ae2;

import appeng.api.implementations.parts.IStorageMonitorPart;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.events.GridBootingStatusChange;
import appeng.api.networking.events.GridCraftingCpuChange;
import appeng.api.networking.events.GridPowerStatusChange;
import appeng.api.parts.IPartHost;
import appeng.api.stacks.AEKeyType;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.IBasicCellItem;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.me.cells.BasicCellInventory;
import appeng.parts.p2p.MEP2PTunnelPart;
import com.nstut.machinometry.api.NetworkSamples;
import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;
import java.util.EnumMap;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Reacquire the side-specific node on every sample. No grid node is created by a probe. */
final class Measurements {
    private static final WeakHashMap<IGrid, Measurements> CACHE = new WeakHashMap<>();
    private static final NetworkSamples<IGrid, Reading> WIRELESS = new NetworkSamples<>(10,
            grid -> Reading.of(grid.getActiveMachines(WirelessAccessPointBlockEntity.class).size()));
    private static final NetworkSamples<IGrid, EnumMap<Meter, Reading>> JOBS =
            new NetworkSamples<>(10, Measurements::collectJobs);

    // Initialized on the logical server at the first probe sample, outside parallel mod construction.
    static {
        GridHelper.addEventHandler(GridBootingStatusChange.class, (grid, event) -> invalidate(grid));
        GridHelper.addEventHandler(GridPowerStatusChange.class, (grid, event) -> invalidate(grid));
        GridHelper.addEventHandler(GridCraftingCpuChange.class, (grid, event) -> JOBS.invalidate(grid));
    }

    private static void invalidate(IGrid grid) {
        CACHE.remove(grid);
        WIRELESS.invalidate(grid);
        JOBS.invalidate(grid);
        Activity.invalidate(grid);
    }

    private final EnumMap<Meter, Reading> readings = new EnumMap<>(Meter.class);
    private final Forecast forecast = new Forecast();
    private long drivesAt = -1, lastPowered = -1, since;
    private int nodes;

    static Reading read(Meter meter, ServerLevel level, BlockPos pos, Direction side) {
        return read(meter, level, pos, side, null);
    }

    static Reading read(Meter meter, ServerLevel level, BlockPos pos, Direction side, com.nstut.machinometry.api.History history) {
        if (!level.hasChunkAt(pos)) return Reading.unavailable();
        if (meter == Meter.STOCK || meter == Meter.PATTERN || meter == Meter.P2P_CHANNELS) {
            if (!(level.getBlockEntity(pos) instanceof IPartHost host)) return Reading.unavailable();
            var part = host.getPart(side);
            if (meter == Meter.P2P_CHANNELS) {
                return part instanceof MEP2PTunnelPart tunnel
                        ? channels(tunnel.getExternalFacingNode(), false) : Reading.unavailable();
            }
            if (!(part instanceof IStorageMonitorPart monitor)) return Reading.unavailable();
            var key = monitor.getDisplayed();
            var node = monitor.getGridNode();
            if (key == null || node == null || !node.isActive()) return Reading.unavailable();
            if (history != null) {
                history.trackNetwork(node.getGrid());
                history.track(part, key);
            }
            return meter == Meter.STOCK ? Reading.of(monitor.getAmount())
                    : Reading.of(node.getGrid().getCraftingService().getCraftingFor(key).size());
        }

        var node = GridHelper.getExposedNode(level, pos, side);
        if (node == null) return Reading.unavailable();
        var grid = node.getGrid();
        if (history != null && "network".equals(com.nstut.machinometry.api.MeasurementProfile.forId(meter.instrument.id()).scope()))
            history.trackNetwork(grid);
        var path = grid.getPathingService();
        var power = grid.getEnergyService();
        return switch (meter) {
            case NETWORK_STATUS -> Reading.of(node.isActive() ? 1 : 0);
            case CHANNEL_USAGE, CHANNEL_CAPACITY -> channels(node, meter == Meter.CHANNEL_CAPACITY);
            case GRID_NODES -> Reading.of(grid.size());
            case CONTROLLER_STATUS -> Reading.of(switch (path.getControllerState()) {
                case NO_CONTROLLER -> 0;
                case CONTROLLER_ONLINE -> 1;
                case CONTROLLER_CONFLICT -> 2;
            });
            case ENERGY_CONSUMPTION -> Reading.of(power.getAvgPowerUsage());
            case ENERGY_SUPPLY -> Reading.of(power.getAvgPowerInjection());
            case ENERGY_BUFFER -> Reading.of(power.getStoredPower(), power.getMaxStoredPower());
            case INSERTION, EXTRACTION, FLUID_INSERTION, FLUID_EXTRACTION, COMPLETION ->
                    Activity.watch(grid, level, meter);
            default -> CACHE.computeIfAbsent(grid, ignored -> new Measurements())
                    .snapshot(meter, grid, level.getGameTime());
        };
    }

    private static Reading channels(IGridNode node, boolean capacity) {
        if (node == null || !node.hasGridBooted()) return Reading.unavailable();
        int max = node.getMaxChannels();
        if (max == 0 || max == Integer.MAX_VALUE) return Reading.unavailable();
        return capacity ? Reading.of(max) : Reading.of(node.getUsedChannels(), max);
    }

    private Reading snapshot(Meter meter, IGrid grid, long now) {
        boolean online = !grid.getPathingService().isNetworkBooting() && grid.getEnergyService().isNetworkPowered();
        if (nodes != grid.size() || !online) {
            nodes = grid.size();
            drivesAt = lastPowered = -1;
            JOBS.invalidate(grid);
            WIRELESS.invalidate(grid);
            forecast.reset();
        }
        if (meter == Meter.NETWORK_UPTIME) {
            if (!online) return Reading.of(0);
            if (lastPowered < 0 || now - lastPowered > 20 || now < lastPowered) since = now;
            lastPowered = now;
            return Reading.of((now - since) / 20);
        }
        if (!online) return Reading.unavailable();
        switch (meter) {
            case CPU_USAGE, CRAFTING_MEMORY, ACTIVE_JOBS, CRAFTING_PROGRESS, BACKLOG, CPU_ALARM -> {
                return JOBS.read(grid, now).get(meter);
            }
            case WIRELESS_ACCESS -> {
                return WIRELESS.read(grid, now);
            }
            default -> {
                if (stale(drivesAt, now)) {
                    try {
                        collectDrives(grid, now);
                    } catch (ArithmeticException overflow) {
                        // Third-party cell implementations can report amounts near Long.MAX_VALUE.
                        readings.clear();
                        forecast.reset();
                    }
                    drivesAt = now;
                }
            }
        }
        return readings.getOrDefault(meter, Reading.unavailable());
    }

    private static boolean stale(long tick, long now) {
        return tick < 0 || now < tick || now - tick >= 10;
    }

    private static EnumMap<Meter, Reading> collectJobs(IGrid grid) {
        var readings = new EnumMap<Meter, Reading>(Meter.class);
        var cpus = grid.getCraftingService().getCpus();
        int busy = 0, alarms = 0;
        boolean supportedCpus = true;
        BigInteger memory = BigInteger.ZERO, total = BigInteger.ZERO, done = BigInteger.ZERO;
        boolean known = true;
        for (var cpu : cpus) {
            memory = memory.add(BigInteger.valueOf(cpu.getAvailableStorage()));
            if (cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster cluster) {
                if (CpuWarning.raised(cluster)) alarms++;
            } else {
                supportedCpus = false;
            }
            if (!cpu.isBusy()) continue;
            busy++;
            var job = cpu.getJobStatus();
            if (job == null || job.totalItems() <= 0 || job.progress() > job.totalItems()) {
                known = false;
                continue;
            }
            done = done.add(BigInteger.valueOf(job.progress()));
            total = total.add(BigInteger.valueOf(job.totalItems()));
        }
        readings.put(Meter.CPU_USAGE, ratio(busy, cpus.size()));
        readings.put(Meter.CRAFTING_MEMORY, Reading.of(memory));
        readings.put(Meter.CPU_ALARM, supportedCpus ? Reading.of(alarms) : Reading.unavailable());
        readings.put(Meter.ACTIVE_JOBS, Reading.of(busy));
        readings.put(Meter.CRAFTING_PROGRESS, known && busy > 0 ? Reading.of(done, total) : Reading.unavailable());
        readings.put(Meter.BACKLOG, known ? Reading.of(total.subtract(done)) : Reading.unavailable());
        return readings;
    }

    private void collectDrives(IGrid grid, long now) {
        long slots = 0, occupied = 0, full = 0, bytes = 0, used = 0, types = 0, usedTypes = 0;
        long items = 0, itemFree = 0, fluids = 0, fluidFree = 0;
        boolean supported = true;
        int cellIndex = 0;
        for (var drive : grid.getActiveMachines(DriveBlockEntity.class)) {
            slots = Math.addExact(slots, drive.getCellCount());
            for (int i = 0; i < drive.getCellCount(); i++) {
                var item = drive.getCellItem(i);
                if (item == null) continue;
                occupied++;
                if (!(drive.getOriginalCellInventory(i) instanceof BasicCellInventory cell)
                        || !(item instanceof IBasicCellItem basic)) {
                    supported = false;
                    continue;
                }
                forecast.observe(cellIndex++, cell);
                if (cell.getStatus() == CellState.FULL) full++;
                bytes = Math.addExact(bytes, cell.getTotalBytes());
                used = Math.addExact(used, cell.getUsedBytes());
                types = Math.addExact(types, cell.getTotalItemTypes());
                usedTypes = Math.addExact(usedTypes, cell.getStoredItemTypes());
                if (basic.getKeyType() == AEKeyType.items()) {
                    items = Math.addExact(items, cell.getStoredItemCount());
                    itemFree = Math.addExact(itemFree, cell.getRemainingItemCount());
                } else if (basic.getKeyType() == AEKeyType.fluids()) {
                    fluids = Math.addExact(fluids, cell.getStoredItemCount());
                    fluidFree = Math.addExact(fluidFree, cell.getRemainingItemCount());
                }
            }
        }
        forecast.finish(cellIndex);
        readings.put(Meter.CELL_OCCUPANCY, ratio(occupied, slots));
        readings.put(Meter.ITEM_CAPACITY, supported ? ratio(items, Math.addExact(items, itemFree)) : Reading.unavailable());
        readings.put(Meter.FLUID_CAPACITY, supported ? ratio(fluids, Math.addExact(fluids, fluidFree)) : Reading.unavailable());
        readings.put(Meter.STORAGE_BYTES, supported ? ratio(used, bytes) : Reading.unavailable());
        readings.put(Meter.STORAGE_TYPES, supported ? ratio(usedTypes, types) : Reading.unavailable());
        readings.put(Meter.SATURATION, supported && occupied > 0 ? Reading.of(full) : Reading.unavailable());
        readings.put(Meter.EXHAUSTION, forecast.sample(now, used, supported ? bytes : 0));
    }

    private static Reading ratio(long used, long capacity) {
        return capacity > 0 ? Reading.of(used, capacity) : Reading.unavailable();
    }
}
