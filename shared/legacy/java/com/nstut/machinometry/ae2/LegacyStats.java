package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import java.math.BigInteger;

/** Server-only observations. The caller owns weak keys, never retained here. */
final class LegacyStats {
    static boolean requiresDrive(Meter meter) {
        switch (meter) {
            case EXHAUSTION: case ITEM_CAPACITY: case FLUID_CAPACITY: case STORAGE_BYTES:
            case STORAGE_TYPES: case SATURATION: case CELL_OCCUPANCY:
                return true;
            default:
                return false;
        }
    }

    static Reading fullCells(int full, int occupied) {
        // A single full cell triggers this warning, regardless of drive occupancy.
        return occupied == 0 ? Reading.unavailable() : Reading.of(full);
    }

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
        final Forecast forecast = new Forecast();

        Reading sample(long tick, Reading bytes) {
            if (bytes == null || !bytes.available()) {
                forecast.reset();
                return Reading.unavailable();
            }
            return forecast.sample(tick, bytes.value(), bytes.capacity());
        }
    }

    private LegacyStats() {}
}
