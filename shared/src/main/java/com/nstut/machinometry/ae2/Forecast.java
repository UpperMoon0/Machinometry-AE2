package com.nstut.machinometry.ae2;

import com.nstut.machinometry.api.Reading;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

/** A net occupancy trend, never a transfer measurement. */
final class Forecast {
    private final TreeMap<Long, BigDecimal> history = new TreeMap<>();
    private BigDecimal capacity;

    // A fresh cell can have the same byte capacity and a completely different fill.
    // Keep no strong references from the grid cache back to its cells or drives.
    private final ArrayList<WeakReference<Object>> media = new ArrayList<>();

    boolean observe(int index, Object cell) {
        if (index == media.size()) {
            media.add(new WeakReference<>(cell));
        } else {
            if (media.get(index).get() == cell) return false;
            media.set(index, new WeakReference<>(cell));
        }
        reset();
        return true;
    }

    void finish(int count) {
        if (count < media.size()) {
            media.subList(count, media.size()).clear();
            reset();
        }
    }

    void reset() {
        history.clear();
        capacity = null;
    }

    Reading sample(long now, long used, long total) {
        return sample(now, BigDecimal.valueOf(used), BigDecimal.valueOf(total));
    }

    Reading sample(long now, BigDecimal used, BigDecimal total) {
        if (total.signum() <= 0 || used.compareTo(total) > 0 || used.signum() < 0) {
            reset();
            return Reading.unavailable();
        }
        if (capacity == null || total.compareTo(capacity) != 0 || now < history.lastKey()
                || now - history.lastKey() > 30) {
            history.clear();
            capacity = total;
        }
        history.put(now, used);
        // Keep the closest observation at least ten seconds old, even with uneven polling.
        Map.Entry<Long, BigDecimal> baseline = history.floorEntry(now - 200);
        if (baseline != null) history.headMap(baseline.getKey()).clear();
        BigDecimal free = total.subtract(used);
        if (free.signum() == 0) return Reading.of(0);
        if (baseline == null) return Reading.unavailable();
        BigDecimal growth = used.subtract(baseline.getValue());
        if (growth.signum() <= 0) return Reading.unavailable();
        return Reading.of(free.multiply(BigDecimal.valueOf(now - baseline.getKey()))
                .divide(growth.multiply(BigDecimal.valueOf(20)), 0, RoundingMode.CEILING));
    }
}
