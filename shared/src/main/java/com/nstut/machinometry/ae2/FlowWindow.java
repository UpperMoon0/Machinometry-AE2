package com.nstut.machinometry.ae2;

import java.math.BigInteger;
import java.util.Arrays;

/** Exact sliding sum for the last 20 completed ticks. A partial first second has no reading. */
final class FlowWindow {
    private final BigInteger[] amounts = new BigInteger[21];
    private final long[] times = new long[21];
    private final long start;

    FlowWindow(long start) {
        this.start = start;
        Arrays.fill(times, Long.MIN_VALUE);
    }

    void record(long tick, long amount) {
        if (amount <= 0 || tick <= start) return;
        int i = Math.toIntExact(Math.floorMod(tick, (long) times.length));
        BigInteger previous = times[i] == tick ? amounts[i] : BigInteger.ZERO;
        amounts[i] = previous.add(BigInteger.valueOf(amount));
        times[i] = tick;
    }

    BigInteger sum(long now) {
        if (now - start <= 20) return null;
        BigInteger result = BigInteger.ZERO;
        for (int i = 0; i < times.length; i++) {
            if (times[i] >= now - 20 && times[i] < now) result = result.add(amounts[i]);
        }
        return result;
    }
}
