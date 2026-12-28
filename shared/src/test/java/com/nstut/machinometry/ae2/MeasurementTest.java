package com.nstut.machinometry.ae2;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class MeasurementTest {
    @Test void transferScalesRetainExistingCalibrationsInNativeUnits() {
        int bucket = appeng.api.stacks.AEFluidKey.AMOUNT_BUCKET;
        assertTrue(bucket == 1_000 || bucket == 81_000);
        String fluid = bucket == 81_000 ? "droplets" : "mB";
        assertEquals(fluid, Meter.FLUID_CAPACITY.instrument.unit());
        for (Meter meter : new Meter[]{Meter.FLUID_INSERTION, Meter.FLUID_EXTRACTION}) {
            assertEquals(fluid + "/s", meter.instrument.unit());
            assertEquals(10_000, meter.instrument.fullScale().intValueExact());
        }
        for (Meter meter : new Meter[]{Meter.INSERTION, Meter.EXTRACTION}) {
            assertEquals("items/s", meter.instrument.unit());
            assertEquals(256, meter.instrument.fullScale().intValueExact());
        }
    }

    @Test void registeredIdsResolveToPhysicalAssetsAndData() throws IOException {
        for (Meter meter : Meter.values()) {
            String id = meter.id;
            String assets = "/assets/" + Meter.MOD + "/";
            String data = "/data/" + Meter.MOD + "/";
            for (String path : new String[]{"blockstates/" + id + ".json", "models/item/" + id + ".json",
                    "models/block/" + id + ".json", "models/block/" + id + "_alarm.json"}) {
                assertNotNull(getClass().getResource(assets + path), path);
                if (!path.startsWith("models/block/")) continue;
                try (var reader = new InputStreamReader(getClass().getResourceAsStream(assets + path),
                        StandardCharsets.UTF_8)) {
                    var model = JsonParser.parseReader(reader).getAsJsonObject();
                    var textures = model.getAsJsonObject("textures");
                    assertTrue(textures.has("lamp"), path);
                    if (path.equals("models/block/" + id + "_alarm.json")) {
                        assertEquals(Meter.MOD + ":block/" + id, model.get("parent").getAsString(), path);
                    } else {
                        assertTrue(textures.has("face"), path);
                    }
                    for (var entry : textures.entrySet()) {
                        String ref = entry.getValue().getAsString();
                        assertTrue(ref.startsWith(Meter.MOD + ":"), ref);
                        String file = "textures/" + ref.substring(Meter.MOD.length() + 1) + ".png";
                        assertNotNull(getClass().getResource(assets + file), path + " references " + file);
                    }
                }
            }
            boolean modern = getClass().getResource(data + "recipe/" + id + ".json") != null;
            assertNotNull(getClass().getResource(data + (modern ? "recipe/" : "recipes/") + id + ".json"), id);
            assertNotNull(getClass().getResource(data + (modern ? "loot_table/" : "loot_tables/")
                    + "blocks/" + id + ".json"), id);
        }
    }

    @Test void warmupRejectsPartialTicksAndNoFlowIsEventuallyZero() {
        FlowWindow w = new FlowWindow(100);
        w.record(100, 999);
        assertNull(w.sum(120));
        assertEquals(BigInteger.ZERO, w.sum(121));
    }

    @Test void acceptedAmountsRemainExactAcrossTicksAndDirections() {
        FlowWindow input = new FlowWindow(0), output = new FlowWindow(0);
        input.record(1, 0);
        input.record(1, -1);
        input.record(1, Long.MAX_VALUE);
        input.record(1, Long.MAX_VALUE);
        output.record(1, 17);
        input.watch(20);
        input.record(21, 50);
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE).shiftLeft(1), input.sum(21));
        assertEquals(BigInteger.valueOf(17), output.sum(21));
        assertEquals(BigInteger.valueOf(50), input.sum(22));
        assertEquals(BigInteger.ZERO, output.sum(22));
        assertEquals(BigInteger.ZERO, input.sum(42));
    }

    @Test void manyWindowsMatchAnUnboundedReference() {
        Random random = new Random(0x41E2);
        FlowWindow w = new FlowWindow(0);
        long[] accepted = new long[10_000];
        for (int i = 1; i < accepted.length; i++) {
            accepted[i] = random.nextInt(1000);
            if (i % 10 == 0) w.watch(i);
            w.record(i, accepted[i]);
            if (i <= 20) continue;
            long expected = 0;
            for (int j = i - 20; j < i; j++) expected += accepted[j];
            assertEquals(BigInteger.valueOf(expected), w.sum(i));
        }
    }

    @Test void estimateNeedsStableCapacityAndPositiveTrend() {
        Forecast f = new Forecast();
        for (int t = 0; t < 200; t += 10) assertFalse(f.sample(t, t, 1000).available());
        assertEquals(40, f.sample(200, 200, 1000).value().longValueExact());
        assertFalse(f.sample(210, 200, 2000).available());
        assertFalse(f.sample(250, 500, 2000).available());
        assertFalse(f.sample(260, 500, 0).available());
        assertEquals(0, f.sample(270, 100, 100).value().longValueExact());
        f.reset();
        assertFalse(f.sample(280, 50, 100).available());
    }

    @Test void swappingAnEqualCapacityCellIsNotGrowth() {
        Forecast f = new Forecast();
        Object cell = new Object();
        for (int tick = 0; tick <= 200; tick += 10) {
            f.observe(0, cell);
            f.finish(1);
            assertEquals(tick == 200, f.sample(tick, tick, 1000).available());
        }
        f.observe(0, new Object());
        f.finish(1);
        assertFalse(f.sample(210, 950, 1000).available());
    }

    @Test void projectionDoesNotOverflowOrInventConsumption() {
        Forecast f = new Forecast();
        for (int i = 0; i <= 200; i += 10)
            assertFalse(f.sample(i, 1, Long.MAX_VALUE).available());
        var estimate = f.sample(220, 2, Long.MAX_VALUE);
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE - 2).multiply(BigInteger.TEN),
                estimate.value().toBigIntegerExact());
        assertFalse(f.sample(230, 0, Long.MAX_VALUE).available());
    }

    @Test public void resubscribingOneLaneNeedsItsOwnWarmup() {
        FlowWindow input = new FlowWindow(0), output = new FlowWindow(0);
        for (int tick = 10; tick <= 30; tick += 10) {
            input.watch(tick);
            output.watch(tick);
        }
        output.watch(40);
        output.watch(50);
        assertTrue(input.expired(51));
        assertNull(input.watch(51));
        assertEquals(0, output.watch(51).signum());
        input.record(52, 4);
        assertNull(input.watch(71));
        assertEquals(4, input.watch(72).intValueExact());
    }

    @Test public void estimateExpiresAfterTenFlatSecondsAndRoundsUpUntilFull() {
        Forecast f = new Forecast();
        for (int t = 0; t < 200; t += 10) f.sample(t, 0, 100);
        assertEquals(1, f.sample(200, 99, 100).value().intValueExact());
        for (int t = 210; t < 400; t += 10) f.sample(t, 99, 100);
        assertFalse(f.sample(400, 99, 100).available());
        assertEquals(0, f.sample(410, 100, 100).value().signum());
    }
}
