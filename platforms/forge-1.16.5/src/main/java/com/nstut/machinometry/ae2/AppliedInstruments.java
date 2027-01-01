package com.nstut.machinometry.ae2;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(Meter.MOD)
public final class AppliedInstruments {
    public AppliedInstruments() {
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, Meter.MOD);
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, Meter.MOD);
        for (Meter meter : Meter.values()) {
            java.util.function.Supplier<Block> block = () -> meter.create();
            java.util.function.Supplier<Block> registered = blocks.register(meter.id, block);
            items.register(meter.id, () -> new BlockItem(registered.get(), ((com.nstut.machinometry.api.ProbeBlock) registered.get()).primaryMode() ? new Item.Properties().tab(ItemGroup.TAB_REDSTONE) : new Item.Properties()));
        }
        blocks.register(FMLJavaModLoadingContext.get().getModEventBus());
        items.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
