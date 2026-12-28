package com.nstut.machinometry.ae2;

import appeng.api.networking.IGrid;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEFluidStack;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.channels.IFluidStorageChannel;
import appeng.api.storage.channels.IItemStorageChannel;
import appeng.api.AEApi;
import com.nstut.machinometry.api.Reading;
import java.lang.ref.WeakReference;
import java.math.BigInteger;
import java.util.EnumMap;
import java.util.WeakHashMap;
import net.minecraft.world.WorldServer;

/** Monitor instances belong to one grid and one storage channel. */
public final class LegacyActivity {
    public interface CpuState {
        boolean machinometry$complete();
    }

    private static final WeakHashMap<Object, LegacyActivity> WATCHES = new WeakHashMap<>();
    private final WeakReference<WorldServer> clock;
    private final EnumMap<Meter, FlowWindow> windows = new EnumMap<>(Meter.class);
    private long last;

    private LegacyActivity(WorldServer level) {
        clock = new WeakReference<>(level);
    }

    static synchronized void invalidate(IGrid grid) {
        if (WATCHES.isEmpty()) return;
        WATCHES.remove(grid);
        IStorageGrid cache = grid.getCache(IStorageGrid.class);
        if (cache == null) return;
        WATCHES.remove(cache.getInventory(AEApi.instance().storage().getStorageChannel(IItemStorageChannel.class)));
        WATCHES.remove(cache.getInventory(AEApi.instance().storage().getStorageChannel(IFluidStorageChannel.class)));
    }

    static synchronized Reading watch(IGrid grid, WorldServer level, Meter meter) {
        IStorageGrid cache = grid.getCache(IStorageGrid.class);
        Object key;
        switch (meter) {
            case INSERTION: case EXTRACTION:
                key = cache.getInventory(AEApi.instance().storage().getStorageChannel(IItemStorageChannel.class));
                break;
            case FLUID_INSERTION: case FLUID_EXTRACTION:
                key = cache.getInventory(AEApi.instance().storage().getStorageChannel(IFluidStorageChannel.class));
                break;
            case COMPLETION: key = grid; break;
            default: return Reading.unavailable();
        }
        if (meter == Meter.COMPLETION ? !Observed.class.isAssignableFrom(CraftingCPUCluster.class)
                : !(key instanceof Observed)) return Reading.unavailable();
        long now = level.getTotalWorldTime();
        LegacyActivity watch = WATCHES.get(key);
        if (watch == null || watch.clock.get() == null || now < watch.last || now - watch.last > 20) {
            watch = new LegacyActivity(level);
            WATCHES.put(key, watch);
        }
        watch.last = now;
        BigInteger amount = watch.windows.computeIfAbsent(meter, ignored -> new FlowWindow(now)).watch(now);
        return amount == null ? Reading.unavailable() : Reading.of(amount);
    }

    public interface Observed {}

    public static void committed(Object monitor, IAEStack<?> original, IAEStack<?> returned, boolean extraction) {
        if (original instanceof IAEItemStack || original instanceof IAEFluidStack)
            transfer(monitor, original instanceof IAEFluidStack, extraction, original.getStackSize(),
                    returned == null ? 0 : returned.getStackSize());
    }

    private static void transfer(Object monitor, boolean fluid, boolean extraction, long requested, long returned) {
        if (requested <= 0 || returned < 0 || returned > requested) return;
        Meter lane = fluid ? (extraction ? Meter.FLUID_EXTRACTION : Meter.FLUID_INSERTION)
                : (extraction ? Meter.EXTRACTION : Meter.INSERTION);
        record(monitor, lane, extraction ? returned : requested - returned);
    }

    public static void completed(boolean alreadyComplete, IGrid grid) {
        if (!alreadyComplete && grid != null) record(grid, Meter.COMPLETION, 1);
    }

    private static synchronized void record(Object key, Meter meter, long amount) {
        LegacyActivity watch = WATCHES.get(key);
        if (watch == null || amount <= 0) return;
        WorldServer level = watch.clock.get();
        if (level == null || level.getTotalWorldTime() - watch.last > 20) {
            WATCHES.remove(key);
            return;
        }
        FlowWindow window = watch.windows.get(meter);
        if (window != null) window.record(level.getTotalWorldTime(), amount);
    }
}
