package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;

/** A net occupancy trend, never a transfer measurement. */
final class Forecast {
    private long start, last, capacity, initial;

    void reset() {
        capacity = 0;
    }

    Reading sample(long now, long used, long total) {
        if (total <= 0 || used > total || used < 0) {
            reset();
            return Reading.unavailable();
        }
        if (capacity != total || now < last || now - last > 30 || used < initial) {
            start = now;
            initial = used;
            capacity = total;
        }
        last = now;
        if (used == total) return Reading.of(0);
        if (now - start < 200 || used == initial) return Reading.unavailable();
        var estimate = BigInteger.valueOf(total - used).multiply(BigInteger.valueOf(now - start))
                .divide(BigInteger.valueOf(used - initial)).divide(BigInteger.valueOf(20));
        return Reading.of(estimate);
    }
}
