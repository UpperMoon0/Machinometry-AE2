package com.nstut.machinometry.ae2;

import appeng.api.networking.IGrid;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.nstut.machinometry.api.Reading;
import java.lang.ref.WeakReference;
import java.util.EnumMap;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;

/** Only subscribed ME inventories allocate counters. Values never keep a grid or level alive. */
public final class Activity {
    private static final WeakHashMap<Object, Activity> WATCHES = new WeakHashMap<>();
    private final EnumMap<Meter, FlowWindow> windows = new EnumMap<>(Meter.class);
    private final WeakReference<ServerLevel> clock;
    private long lastWatch;

    private Activity(ServerLevel level) {
        clock = new WeakReference<>(level);
    }

    static synchronized void invalidate(IGrid grid) {
        if (!WATCHES.isEmpty()) WATCHES.remove(grid.getStorageService().getInventory());
    }

    static synchronized Reading watch(IGrid grid, ServerLevel level, Meter metric) {
        long now = level.getGameTime();
        Object inventory = grid.getStorageService().getInventory();
        Activity a = WATCHES.get(inventory);
        if (a == null || a.clock.get() == null || now - a.lastWatch > 20 || now < a.lastWatch) {
            a = new Activity(level);
            WATCHES.put(inventory, a);
        }
        a.lastWatch = now;
        var value = a.windows.computeIfAbsent(metric, key -> new FlowWindow(now)).watch(now);
        return value == null ? Reading.unavailable() : Reading.of(value);
    }

    public static void transfer(Object inventory, AEKey key, boolean input, long accepted) {
        if (key instanceof AEItemKey) {
            add(inventory, input ? Meter.INSERTION : Meter.EXTRACTION, accepted);
        } else if (key instanceof AEFluidKey) {
            add(inventory, input ? Meter.FLUID_INSERTION : Meter.FLUID_EXTRACTION, accepted);
        }
    }

    public static void completed(IGrid grid) {
        if (grid != null) add(grid.getStorageService().getInventory(), Meter.COMPLETION, 1);
    }

    private static synchronized void add(Object inventory, Meter metric, long amount) {
        Activity a = WATCHES.get(inventory);
        if (a == null) return;
        var level = a.clock.get();
        if (level == null || level.getGameTime() - a.lastWatch > 20) {
            WATCHES.remove(inventory);
            return;
        }
        FlowWindow window = a.windows.get(metric);
        if (window != null) window.record(level.getGameTime(), amount);
    }
}
