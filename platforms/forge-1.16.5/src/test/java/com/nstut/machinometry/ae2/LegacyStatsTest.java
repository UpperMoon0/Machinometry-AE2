package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class LegacyStatsTest {
    @Test public void ratesUseTwentyCompleteTicksAndPreservePrecision() {
        FlowWindow window = new FlowWindow(80);
        window.record(80, 16);
        window.record(81, Long.MAX_VALUE);
        window.record(81, 1);
        window.record(100, 0);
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
}
