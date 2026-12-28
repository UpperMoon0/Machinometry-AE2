package com.nstut.machinometry.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.channels.IFluidStorageChannel;
import appeng.api.storage.data.IAEFluidStack;
import appeng.me.helpers.BaseActionSource;
import net.minecraftforge.fluids.FluidStack;

/** In the same tick as item traffic, exercise both lanes of the drive's fluid monitor. */
final class MeterSmokeFluid {
    static final int AMOUNT = 1375;

    static void transfer(IStorageGrid grid, IFluidStorageChannel channel, FluidStack water, BaseActionSource source) {
        IAEFluidStack request = channel.createStack(water);
        if (grid.getInventory(channel).injectItems(request.copy(), Actionable.SIMULATE, source) != null
                || grid.getInventory(channel).injectItems(request.copy(), Actionable.MODULATE, source) != null)
            throw new AssertionError("Drive rejected fluid insertion");

        request.setStackSize(2 * AMOUNT);
        for (Actionable mode : new Actionable[]{Actionable.SIMULATE, Actionable.MODULATE}) {
            IAEFluidStack drained = grid.getInventory(channel).extractItems(request.copy(), mode, source);
            if (drained == null || drained.getStackSize() != AMOUNT)
                throw new AssertionError("Partial fluid extraction failed: " + mode);
        }
        if (grid.getInventory(channel).extractItems(request.copy(), Actionable.MODULATE, source) != null)
            throw new AssertionError("Empty drive supplied fluid");
    }
}
