package com.nstut.machinometry.ae2;

import appeng.me.cluster.implementations.CraftingCPUCluster;

final class CpuWarning {
    static boolean raised(CraftingCPUCluster cpu) {
        if (!cpu.isBusy()) return cpu.craftingLogic.isCantStoreItems();
        return cpu.craftingLogic.isJobSuspended();
    }
}
