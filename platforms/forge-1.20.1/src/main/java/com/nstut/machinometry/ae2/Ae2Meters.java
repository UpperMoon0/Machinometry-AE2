package com.nstut.machinometry.ae2;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Meter.MOD)
public final class Ae2Meters {
    public Ae2Meters() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, Meter.MOD);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, Meter.MOD);
        List<Supplier<? extends Item>> entries = new ArrayList<>();
        for (Meter meter : Meter.values()) {
            var block = blocks.register(meter.id, meter::create);
            entries.add(items.register(meter.id, () -> new BlockItem(block.get(), new Item.Properties())));
        }
        blocks.register(bus);
        items.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS)
                entries.forEach(entry -> {
                    if (((com.nstut.machinometry.api.ProbeBlock) ((net.minecraft.world.item.BlockItem) entry.get()).getBlock()).primaryMode()) event.accept(entry.get());
                });
        });
    }
}
