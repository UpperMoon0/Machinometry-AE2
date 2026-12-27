package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/** Server-only observations. The caller owns weak keys, never retained here. */
final class LegacyStats {
    static final class Work {
        private BigInteger total = BigInteger.ZERO;
        private BigInteger pending = BigInteger.ZERO;
        private boolean known = true;

        void add(long started, long remaining) {
            if (started <= 0 || remaining < 0 || remaining > started) {
                known = false;
                return;
            }
            total = total.add(BigInteger.valueOf(started));
            pending = pending.add(BigInteger.valueOf(remaining));
        }

        Reading progress() {
            return known && total.signum() > 0 ? Reading.of(total.subtract(pending), total) : Reading.unavailable();
        }

        Reading backlog() {
            return known ? Reading.of(pending) : Reading.unavailable();
        }
    }

    static final class Uptime {
        private long since, last = -1;
        private int nodes;

        Reading sample(long tick, int size, boolean online) {
            if (!online) {
                last = -1;
                return Reading.of(0);
            }
            if (last < 0 || tick < last || tick - last > 20 || nodes != size) since = tick;
            nodes = size;
            last = tick;
            return Reading.of((tick - since) / 20);
        }
    }

    /** Net used-byte growth on a single drive. Never infer transfers from it. */
    static final class Runway {
        private long since, last;
        private BigDecimal baseline, capacity;

        Reading sample(long tick, Reading bytes) {
            if (bytes == null || !bytes.available() || bytes.capacity().signum() <= 0) {
                capacity = null;
                return Reading.unavailable();
            }
            BigDecimal used = bytes.value();
            if (!bytes.capacity().equals(capacity) || tick < last || tick - last > 30
                    || used.compareTo(baseline) < 0) {
                since = tick;
                baseline = used;
                capacity = bytes.capacity();
            }
            last = tick;
            BigDecimal free = capacity.subtract(used);
            if (free.signum() == 0) return Reading.of(0);
            BigDecimal growth = used.subtract(baseline);
            if (tick - since < 200 || growth.signum() <= 0) return Reading.unavailable();
            return Reading.of(free.multiply(BigDecimal.valueOf(tick - since))
                    .divide(growth.multiply(BigDecimal.valueOf(20)), 0, RoundingMode.DOWN));
        }
    }

    private LegacyStats() {}
}
