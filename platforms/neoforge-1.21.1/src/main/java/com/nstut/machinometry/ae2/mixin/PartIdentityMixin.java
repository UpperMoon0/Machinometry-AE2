package com.nstut.machinometry.ae2.mixin;

import appeng.parts.AEBasePart;
import com.nstut.machinometry.core.MountSelection;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the marker in the selected part's own save data, independent of the cable or configuration. */
@Mixin(value = AEBasePart.class, remap = false)
abstract class PartIdentityMixin implements MountSelection.Part {
    @Unique private String machinometry$marker = "";

    @Override
    public String machinometryMarker(boolean create) {
        if (create && machinometry$marker.isEmpty()) machinometry$marker = UUID.randomUUID().toString();
        return machinometry$marker;
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void machinometry$readMarker(CompoundTag data, net.minecraft.core.HolderLookup.Provider registries, CallbackInfo ci) {
        machinometry$marker = data.getString("machinometry:part_id");
    }

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void machinometry$writeMarker(CompoundTag data, net.minecraft.core.HolderLookup.Provider registries, CallbackInfo ci) {
        if (!machinometry$marker.isEmpty()) data.putString("machinometry:part_id", machinometry$marker);
    }
}
