package com.nstut.machinometry.ae2;

import org.junit.Test;
import static org.junit.Assert.*;

public class TotalsTest {
    @Test public void preservesLargeCapacities() {
        Totals totals = new Totals();
        assertFalse(totals.read().available());
        totals.add(Long.MAX_VALUE - 1, 1);
        totals.add(1, 5);
        assertEquals("9223372036854775807", totals.read().value().toPlainString());
        assertEquals("9223372036854775813", totals.read().capacity().toPlainString());
    }

    @Test public void rejectsUnknownCapacity() {
        Totals totals = new Totals();
        totals.add(12, 17);
        totals.add(50, Long.MAX_VALUE);
        assertFalse(totals.read().available());
    }
}
