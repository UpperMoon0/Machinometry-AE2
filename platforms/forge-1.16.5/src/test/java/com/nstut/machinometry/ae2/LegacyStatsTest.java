package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class LegacyStatsTest {
    @Test public void fullCellWarningUsesOneCellAsFullScale() {
        assertFalse(LegacyStats.fullCells(0, 0).available());
        assertFalse(LegacyStats.fullCells(0, 10).alarm(Meter.SATURATION.instrument, 100));
        Reading warning = LegacyStats.fullCells(1, 10);
        assertTrue(warning.alarm(Meter.SATURATION.instrument, 100));
        assertEquals(15, warning.signal(Meter.SATURATION.instrument));
        assertEquals(3, LegacyStats.fullCells(3, 10).value().intValueExact());
    }

    @Test public void onlyLocalDriveReadingsRequireADrive() {
        java.util.Set<Meter> local = java.util.EnumSet.of(Meter.EXHAUSTION, Meter.ITEM_CAPACITY,
                Meter.FLUID_CAPACITY, Meter.STORAGE_BYTES, Meter.STORAGE_TYPES, Meter.SATURATION,
                Meter.CELL_OCCUPANCY);
        for (Meter meter : Meter.values())
            assertEquals(local.contains(meter), LegacyStats.requiresDrive(meter));
    }

    @Test public void ratesUseTwentyCompleteTicksAndPreservePrecision() {
        FlowWindow window = new FlowWindow(80);
        window.record(80, 16);
        window.record(81, Long.MAX_VALUE);
        window.record(81, 1);
        window.record(100, 0);
        window.watch(100);
        window.record(101, 7);
        assertNull(window.sum(100));
        assertEquals("9223372036854775808", window.sum(101).toString());
        assertEquals(7, window.sum(102).intValueExact());
        assertEquals(0, window.sum(122).signum());
    }

    @Test public void busyCpusAggregateByTrackedWork() {
        LegacyStats.Work work = new LegacyStats.Work();
        assertFalse(work.progress().available());
        assertEquals(0, work.backlog().value().signum());
        work.add(20, 2);
        work.add(80, 50);
        assertEquals(48, work.progress().value().intValueExact());
        assertEquals(100, work.progress().capacity().intValueExact());
        assertEquals(52, work.backlog().value().intValueExact());
        work.add(Long.MAX_VALUE, Long.MAX_VALUE);
        assertEquals("9223372036854775859", work.backlog().value().toPlainString());
        work.add(10, 11);
        assertFalse(work.progress().available());
        assertFalse(work.backlog().available());
    }

    @Test public void uptimeRequiresContinuousObservation() {
        LegacyStats.Uptime clock = new LegacyStats.Uptime();
        assertEquals(0, clock.sample(1, 2, true).value().signum());
        assertEquals(1, clock.sample(21, 2, true).value().intValueExact());
        assertEquals(0, clock.sample(22, 3, true).value().signum());
        assertEquals(0, clock.sample(43, 3, true).value().signum());
        clock.sample(52, 3, false);
        assertEquals(0, clock.sample(63, 3, true).value().signum());
    }

    @Test public void runwayRequiresMeasuredGrowthOnTheSameCapacity() {
        LegacyStats.Runway runway = new LegacyStats.Runway();
        for (int tick = 0; tick < 200; tick += 10)
            assertFalse(runway.sample(tick, Reading.of(10, 100)).available());
        assertEquals(80, runway.sample(200, Reading.of(20, 100)).value().intValueExact());
        assertFalse(runway.sample(210, Reading.of(20, 200)).available());
        assertEquals(0, runway.sample(220, Reading.of(200, 200)).value().signum());
        assertFalse(runway.sample(230, null).available());
        assertFalse(runway.sample(500, Reading.of(60, 100)).available());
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
        LegacyStats.Runway f = new LegacyStats.Runway();
        for (int t = 0; t < 200; t += 10) f.sample(t, Reading.of(0, 100));
        assertEquals(1, f.sample(200, Reading.of(99, 100)).value().intValueExact());
        for (int t = 210; t < 400; t += 10) f.sample(t, Reading.of(99, 100));
        assertFalse(f.sample(400, Reading.of(99, 100)).available());
        assertEquals(0, f.sample(410, Reading.of(100, 100)).value().signum());
    }

    @Test public void attachedProviderBlocksReadsEvenWithoutActiveSecurity() {
        Class<?> station = appeng.api.networking.security.ISecurityProvider.class;
        java.util.List<Class<?>> types = java.util.Arrays.asList(Object.class, station);
        assertFalse(LegacySecurity.hasProvider(types, type -> type == Object.class));
        assertTrue(LegacySecurity.hasProvider(types, type -> type == station));
    }
}
