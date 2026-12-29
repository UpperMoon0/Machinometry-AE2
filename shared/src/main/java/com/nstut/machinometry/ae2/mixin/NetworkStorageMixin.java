package com.nstut.machinometry.ae2.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;
import com.nstut.machinometry.ae2.Activity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NetworkStorage.class, remap = false)
abstract class NetworkStorageMixin {
    @Inject(method = "insert", at = @At("RETURN"))
    private void machinometry$insert(AEKey key, long request, Actionable mode, IActionSource source,
                                      CallbackInfoReturnable<Long> result) {
        if (mode == Actionable.MODULATE && result.getReturnValueJ() > 0)
            Activity.transfer(this, key, true, result.getReturnValueJ());
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void machinometry$extract(AEKey key, long request, Actionable mode, IActionSource source,
                                       CallbackInfoReturnable<Long> result) {
        if (mode == Actionable.MODULATE && result.getReturnValueJ() > 0)
            Activity.transfer(this, key, false, result.getReturnValueJ());
    }
}
