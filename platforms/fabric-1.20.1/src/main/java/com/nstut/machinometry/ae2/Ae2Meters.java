package com.nstut.machinometry.ae2;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class Ae2Meters implements ModInitializer {
    @Override
    public void onInitialize() {
        List<Item> entries = new ArrayList<>();
        for (Meter meter : Meter.values()) {
            var key = new ResourceLocation(Meter.MOD, meter.id);
            var block = Registry.register(BuiltInRegistries.BLOCK, key, meter.create());
            entries.add(Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, new Item.Properties())));
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS)
                .register(tab -> entries.forEach(item -> {
                    if (((com.nstut.machinometry.api.ProbeBlock) ((BlockItem) item).getBlock()).primaryMode()) tab.accept(item);
                }));
    }
}
