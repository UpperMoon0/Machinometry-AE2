package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.ProbeBlockEntity;
import java.util.EnumMap;
import java.util.function.BiFunction;
import net.minecraft.util.math.BlockPos;

final class MeterSmokePanel {
    private static final EnumMap<Meter, ProbeBlockEntity> PANELS = new EnumMap<>(Meter.class);

    static boolean enabled() {
        return Boolean.getBoolean("machinometry.testOffsets");
    }

    static void create(BlockPos drive, Enum<?> face, BiFunction<Meter, Integer, ProbeBlockEntity> place) {
        Meter[] meters = {Meter.CELL_OCCUPANCY, Meter.STORAGE_BYTES, Meter.STORAGE_TYPES,
                Meter.ITEM_CAPACITY, Meter.FLUID_CAPACITY, Meter.SATURATION, Meter.EXHAUSTION};
        try {
            java.lang.reflect.Method bind = ProbeBlockEntity.class.getMethod("bind", BlockPos.class, face.getDeclaringClass());
            for (int i = 0; i < meters.length; i++) {
                ProbeBlockEntity panel = place.apply(meters[i], i);
                if (!(boolean) bind.invoke(panel, drive, face)) throw new AssertionError("Bind " + meters[i]);
                PANELS.put(meters[i], panel);
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Expected offset-capable Machinometry", failure);
        }
    }

    static ProbeBlockEntity get(Meter meter, ProbeBlockEntity adjacent) {
        return PANELS.getOrDefault(meter, adjacent);
    }

    static void check(boolean removed) {
        PANELS.forEach((meter, panel) -> {
            boolean expected = !removed && meter != Meter.EXHAUSTION;
            if (panel.reading().available() != expected)
                throw new AssertionError("Unexpected drive reading " + meter + " " + panel.reading());
        });
    }
}
