package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;

final class ChannelReading {
    static Reading sample(boolean enabled, boolean dense, int used, boolean capacityOnly) {
        if (!enabled) return Reading.unavailable();
        int capacity = dense ? 32 : 8;
        return capacityOnly ? Reading.of(capacity) : Reading.of(used, capacity);
    }
}
