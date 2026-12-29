package com.nstut.machinometry.ae2.mixin;

import appeng.api.networking.security.IActionSource;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.me.cache.NetworkMonitor;
import com.nstut.machinometry.ae2.LegacyActivity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NetworkMonitor.class, remap = false)
abstract class NetworkMonitorMixin {
    // AE2 8.4.7 only invokes this helper after a non-simulated, outermost transfer.
    // No inventory change notifications (mounts or cell removal) pass through it.
    @Inject(method = "monitorDifference", at = @At("HEAD"))
    private void machinometry$transfer(IAEStack<?> original, IAEStack<?> returned, boolean extraction,
                                       IActionSource source, CallbackInfoReturnable<IAEStack<?>> info) {
        if (original instanceof IAEItemStack || original instanceof IAEFluidStack)
            LegacyActivity.transfer(this, original instanceof IAEFluidStack, extraction, original.getStackSize(),
                    returned == null ? 0 : returned.getStackSize());
    }
}
