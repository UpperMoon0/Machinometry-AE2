package com.nstut.machinometry.ae2;

import java.util.EnumMap;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = Meter.MOD, name = "Machinometry: Applied Energistics", version = "0.0.3",
        acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:machinometry@[0.1.2,);required-after:appliedenergistics2@[rv6-stable-7,)")
@Mod.EventBusSubscriber(modid = Meter.MOD)
public final class AppliedInstruments {
    private static final EnumMap<Meter, Block> DIALS = new EnumMap<>(Meter.class);

    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        for (Meter meter : Meter.values()) {
            Block block = meter.create().setRegistryName(Meter.MOD, meter.id)
                    .setTranslationKey(Meter.MOD + "." + meter.id);
            if (((com.nstut.machinometry.api.ProbeBlock) block).primaryMode()) block.setCreativeTab(CreativeTabs.REDSTONE);
            event.getRegistry().register(block);
            DIALS.put(meter, block);
        }
    }

    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        for (Block block : DIALS.values()) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @Mod.EventBusSubscriber(modid = Meter.MOD, value = Side.CLIENT)
    public static final class Client {
        @SubscribeEvent public static void models(ModelRegistryEvent event) {
            for (Block block : DIALS.values()) {
                ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0,
                        new ModelResourceLocation(block.getRegistryName(), "inventory"));
            }
        }
    }
}
