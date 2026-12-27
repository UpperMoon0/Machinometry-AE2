package com.nstut.machinometry.ae2.mixin;

import appeng.crafting.execution.CraftingCpuLogic;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.nstut.machinometry.ae2.Activity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CraftingCpuLogic.class, remap = false)
abstract class CraftingCpuMixin {
    @Shadow @Final private CraftingCPUCluster cluster;

    @Inject(method = "finishJob", at = @At("RETURN"))
    private void machinometry$finished(boolean success, CallbackInfo info) {
        if (success) Activity.completed(cluster.getGrid());
    }
}
