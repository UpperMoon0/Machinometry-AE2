package com.nstut.machinometry.ae2;

import appeng.api.implementations.parts.IStorageMonitorPart;
import appeng.api.parts.IPartHost;
import appeng.parts.p2p.MEP2PTunnelPart;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.MeasurementProfile;
import com.nstut.machinometry.api.ProbeBlock;
import java.math.BigDecimal;
import java.util.Locale;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;

enum Meter {
    NETWORK_UPTIME("Network Uptime Meter", "s", 3600,
            new MeasurementProfile("panel", "network", "duration", "none", 0, false)),
    P2P_CHANNELS("P2P Channel Gauge", "channels", 32,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    STOCK("Stock Gauge", "units", 4096,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    EXHAUSTION("Estimated Byte Runway", "s (est.)", 3600,
            new MeasurementProfile("panel", "machine", "duration", "none", 0, true)),
    CRAFTING_PROGRESS("Crafting Progress Gauge", "steps", 100,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    PATTERN("Pattern Indicator", "patterns", 1,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    CPU_ALARM("Crafting CPU Warning", "CPUs", 1,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    BACKLOG("Crafting Backlog Gauge", "steps", 1000,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    INSERTION("Network Item Insertion Meter", "items/s", 256,
            new MeasurementProfile("panel", "network", "rate", "input", 20, false)),
    EXTRACTION("Network Item Extraction Meter", "items/s", 256,
            new MeasurementProfile("panel", "network", "rate", "output", 20, false)),
    FLUID_INSERTION("Network Fluid Insertion Meter", "mB/s", 10000,
            new MeasurementProfile("panel", "network", "rate", "input", 20, false)),
    FLUID_EXTRACTION("Network Fluid Extraction Meter", "mB/s", 10000,
            new MeasurementProfile("panel", "network", "rate", "output", 20, false)),
    COMPLETION("Crafting Completion Meter", "jobs/s", 4,
            new MeasurementProfile("panel", "network", "rate", "none", 20, false)),
    NETWORK_STATUS("Network Status Indicator", "active", 1,
            new MeasurementProfile("panel", "machine", "binary", "none", 0, false)),
    CHANNEL_USAGE("Channel Usage Gauge", "channels", 8,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CHANNEL_CAPACITY("Channel Capacity Gauge", "channels", 32,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    GRID_NODES("Grid Node Counter", "nodes", 128,
            new MeasurementProfile("panel", "network", "count", "none", 0, false)),
    ENERGY_CONSUMPTION("Energy Consumption Meter", "AE/t", 256,
            new MeasurementProfile("panel", "network", "rate", "consumption", 0, false)),
    ENERGY_SUPPLY("Energy Supply Meter", "AE/t", 256,
            new MeasurementProfile("panel", "network", "rate", "input", 0, false)),
    ENERGY_BUFFER("Energy Buffer Gauge", "AE", 10000,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    CONTROLLER_STATUS("Controller Indicator", "status", 2,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    WIRELESS_ACCESS("Wireless Access Indicator", "APs", 4,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    ITEM_CAPACITY("Item Cell Gauge", "items", 8192,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    FLUID_CAPACITY("Fluid Cell Gauge", "mB", 8192000,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    STORAGE_BYTES("Cell Byte Gauge", "bytes", 1024,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    STORAGE_TYPES("Cell Type Gauge", "types", 63,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CELL_OCCUPANCY("Drive Occupancy Gauge", "cells", 10,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    SATURATION("Full Cell Warning", "full cells", 1,
            new MeasurementProfile("panel", "machine", "level", "none", 0, false)),
    CPU_USAGE("Crafting CPU Gauge", "CPUs", 4,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    CRAFTING_MEMORY("Crafting Storage Meter", "bytes", 16384,
            new MeasurementProfile("panel", "network", "level", "none", 0, false)),
    ACTIVE_JOBS("Crafting Job Counter", "jobs", 8,
            new MeasurementProfile("panel", "network", "count", "none", 0, false));
    static final String MOD = "machinometry_ae2";
    final String id;
    final Instrument instrument;

    Meter(String name, String unit, int scale, MeasurementProfile profile) {
        id = name().toLowerCase(Locale.ROOT);
        instrument = new Instrument(MOD + ":" + id, unit, BigDecimal.valueOf(scale));
        profile.register(instrument);
        com.nstut.machinometry.api.Housing.register(instrument, HousingModels.boxes(instrument.id()));
    }

    ProbeBlock create() {
        return Blocks.create(this);
    }

    // Keep game classes out of catalog initialization on the standalone test classpath.
    private static final class Blocks {
        static ProbeBlock create(Meter meter) {
            return new ProbeBlock(meter.instrument, (level, pos, face) -> Measurements.read(meter, level, pos, face)) {
                @Override public com.nstut.machinometry.api.Reading sampleTracked(ServerWorld server, BlockPos target, Direction face,
                        com.nstut.machinometry.api.History history) {
                    return Measurements.read(meter, server, target, face, history);
                }

                public boolean acceptsTarget(ServerWorld server, BlockPos target, Direction face) {
                    // For multipart instruments sampleIdentity checks the actual part on the selected face.
                    if (meter == Meter.P2P_CHANNELS || meter == Meter.STOCK || meter == Meter.PATTERN) return true;
                    Object host = server.getBlockEntity(target);
                    if (LegacyStats.requiresDrive(meter) && !(host instanceof appeng.tile.storage.DriveTileEntity)) return false;
                    return host instanceof appeng.api.networking.IGridHost
                            && ((appeng.api.networking.IGridHost) host).getGridNode(appeng.api.util.AEPartLocation.fromFacing(face)) != null;
                }

                // Bind to the actual removable part. Rewiring a cable preserves the part,
                // replacing a tunnel or monitor on that same host must invalidate the dial.
                public Object sampleIdentity(ServerWorld server, BlockPos target, Direction face) {
                    Object host = server.getBlockEntity(target);
                    if (meter != Meter.P2P_CHANNELS && meter != Meter.STOCK && meter != Meter.PATTERN) return host;
                    if (!(host instanceof IPartHost)) return null;
                    Object part = ((IPartHost) host).getPart(face);
                    if (meter == Meter.P2P_CHANNELS) return part instanceof MEP2PTunnelPart ? part : null;
                    return part instanceof IStorageMonitorPart ? part : null;
                }
            };
        }
    }

    static {
        com.nstut.machinometry.api.ProbeModes.define("machinometry_ae2",
                "cpu_usage", "active_jobs");
        com.nstut.machinometry.api.ProbeModes.define("machinometry_ae2",
                "channel_usage", "channel_capacity", "p2p_channels");
        com.nstut.machinometry.api.ProbeModes.define("machinometry_ae2",
                "crafting_progress", "backlog");
    }

    static {
        com.nstut.machinometry.api.History.Metric.IDLE.register("machinometry_ae2",
                "network_status");
        com.nstut.machinometry.api.History.Metric.RESERVE.register("machinometry_ae2",
                "channel_usage", "item_capacity", "fluid_capacity", "storage_bytes", "storage_types", "cell_occupancy");
        com.nstut.machinometry.api.History.Metric.LOSS.register("machinometry_ae2",
                "grid_nodes", "wireless_access", "crafting_memory", "pattern");
        com.nstut.machinometry.api.History.Metric.RISE.register("machinometry_ae2",
                "energy_consumption");
        com.nstut.machinometry.api.History.Metric.LOW.register("machinometry_ae2",
                "energy_supply");
        com.nstut.machinometry.api.History.Metric.DRAIN.register("machinometry_ae2",
                "energy_buffer", "stock");
        com.nstut.machinometry.api.History.Metric.CHANGES.register("machinometry_ae2",
                "controller_status");
        com.nstut.machinometry.api.History.Metric.ACTIVE.register("machinometry_ae2",
                "saturation", "cpu_alarm");
        com.nstut.machinometry.api.History.Metric.FULL.register("machinometry_ae2",
                "cpu_usage");
        com.nstut.machinometry.api.History.Metric.STABLE.register("machinometry_ae2",
                "crafting_progress");
    }
}
