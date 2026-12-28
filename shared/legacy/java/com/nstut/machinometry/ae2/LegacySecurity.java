package com.nstut.machinometry.ae2;

import appeng.api.networking.security.ISecurityProvider;
import java.util.function.Predicate;

final class LegacySecurity {
    // AE2 reports security unavailable when the attached station loses power.
    static <T extends Class<?>> boolean hasProvider(Iterable<T> machines, Predicate<T> attached) {
        for (T machine : machines) {
            if (ISecurityProvider.class.isAssignableFrom(machine) && attached.test(machine)) return true;
        }
        return false;
    }

    private LegacySecurity() {}
}
