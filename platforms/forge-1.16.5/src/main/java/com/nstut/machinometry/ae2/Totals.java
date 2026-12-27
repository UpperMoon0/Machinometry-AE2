package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;

final class Totals {
    private BigInteger used = BigInteger.ZERO, remaining = BigInteger.ZERO;
    private boolean invalid;

    void add(long amount, long free) {
        if (amount < 0 || free < 0 || free == Long.MAX_VALUE) { invalid = true; return; }
        used = used.add(BigInteger.valueOf(amount));
        remaining = remaining.add(BigInteger.valueOf(free));
    }

    Reading read() {
        BigInteger capacity = used.add(remaining);
        return invalid || capacity.signum() == 0 ? Reading.unavailable() : Reading.of(used, capacity);
    }
}
