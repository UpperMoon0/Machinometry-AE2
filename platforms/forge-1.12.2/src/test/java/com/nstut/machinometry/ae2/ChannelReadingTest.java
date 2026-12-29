package com.nstut.machinometry.ae2;

import org.junit.Test;
import static org.junit.Assert.*;

public class ChannelReadingTest {
    @Test public void unlimitedChannelsHaveNoReading() {
        assertFalse(ChannelReading.sample(false, true, 44, true).available());
        assertFalse(ChannelReading.sample(false, false, 12, false).available());
    }

    @Test public void nativeLimits() {
        assertEquals(32, ChannelReading.sample(true, true, 5, true).value().intValueExact());
        assertEquals(8, ChannelReading.sample(true, false, 5, false).capacity().intValueExact());
    }
}
