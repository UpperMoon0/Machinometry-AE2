package com.nstut.machinometry.ae2.mixin;

import appeng.api.networking.IGrid;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.nstut.machinometry.ae2.LegacyActivity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CraftingCPUCluster.class, remap = false)
abstract class ClusterMixin implements LegacyActivity.CpuState {
    @Shadow private boolean isComplete;

    @Override public boolean machinometry$complete() { return isComplete; }

    @Shadow private IGrid getGrid() { throw new AssertionError(); }

    // Both MODULATE branches finish here when finalOutput reaches zero. Cancellation does not.
    @Inject(method = "completeJob", at = @At("RETURN"))
    private void machinometry$completed(CallbackInfo info) {
        LegacyActivity.completed(getGrid());
    }
}
