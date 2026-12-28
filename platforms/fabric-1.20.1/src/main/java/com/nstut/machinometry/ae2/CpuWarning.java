package com.nstut.machinometry.ae2;

import appeng.me.cluster.implementations.CraftingCPUCluster;

final class CpuWarning {
    static boolean raised(CraftingCPUCluster cpu) {
        return !cpu.isBusy() && cpu.craftingLogic.isCantStoreItems();
    }
}
