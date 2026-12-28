package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import java.math.BigDecimal;
import java.util.Locale;

enum Meter {
    NETWORK_STATUS("Network Status Indicator", "active", 1),
    CHANNEL_USAGE("Channel Usage Gauge", "channels", 8),
    CHANNEL_CAPACITY("Channel Capacity Gauge", "channels", 32),
    GRID_NODES("Grid Node Counter", "nodes", 128),
    ENERGY_CONSUMPTION("Energy Consumption Meter", "AE/t", 256),
    ENERGY_SUPPLY("Energy Supply Meter", "AE/t", 256),
    ENERGY_BUFFER("Energy Buffer Gauge", "AE", 10000),
    CONTROLLER_STATUS("Controller Indicator", "status", 2),
    NETWORK_UPTIME("Network Uptime Meter", "s", 3600),
    P2P_CHANNELS("P2P Channel Gauge", "channels", 32),
    WIRELESS_ACCESS("Wireless Access Indicator", "APs", 4),
    ITEM_CAPACITY("Item Cell Gauge", "items", 8192),
    FLUID_CAPACITY("Fluid Cell Gauge", "fluid units", 8192000),
    STORAGE_BYTES("Cell Byte Gauge", "bytes", 1024),
    STORAGE_TYPES("Cell Type Gauge", "types", 63),
    CELL_OCCUPANCY("Drive Occupancy Gauge", "cells", 10),
    STOCK("Stock Gauge", "units", 4096),
    INSERTION("Item Insertion Meter", "items/s", 256),
    EXTRACTION("Item Extraction Meter", "items/s", 256),
    FLUID_INSERTION("Fluid Insertion Meter", "fluid units/s", 10000),
    FLUID_EXTRACTION("Fluid Extraction Meter", "fluid units/s", 10000),
    SATURATION("Full Cell Warning", "full cells", 1),
    EXHAUSTION("Estimated Byte Runway", "s (est.)", 3600),
    CPU_USAGE("Crafting CPU Gauge", "CPUs", 4),
    CRAFTING_MEMORY("Crafting Storage Meter", "bytes", 16384),
    ACTIVE_JOBS("Crafting Job Counter", "jobs", 8),
    CRAFTING_PROGRESS("Crafting Progress Gauge", "steps", 100),
    COMPLETION("Crafting Completion Meter", "jobs/s", 4),
    PATTERN("Pattern Indicator", "patterns", 1),
    BACKLOG("Crafting Backlog Gauge", "steps", 1000),
    CPU_ALARM("Crafting CPU Warning", "CPUs", 1);

    static final String MOD = "machinometry_ae2";
    final String id;
    final Instrument instrument;

    Meter(String name, String unit, int scale) {
        id = name().toLowerCase(Locale.ROOT);
        instrument = new Instrument(MOD + ":" + id, unit, BigDecimal.valueOf(scale));
    }

    ProbeBlock create() {
        return new ProbeBlock(instrument, (level, pos, face) -> Measurements.read(this, level, pos, face));
    }
}
