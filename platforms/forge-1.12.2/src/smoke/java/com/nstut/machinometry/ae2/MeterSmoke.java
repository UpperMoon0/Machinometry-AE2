package com.nstut.machinometry.ae2;

import appeng.tile.storage.TileDrive;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid = Meter.MOD)
public final class MeterSmoke {
    static volatile boolean passed;
    private static int age;
    private static BlockPos drive;

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry.smoke") || passed) return;
        WorldServer world = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        if (world == null || world.playerEntities.isEmpty()) return;
        if (drive == null) drive = world.getSpawnPoint().add(3, 4, 0);
        if (++age == 1) {
            world.setBlockState(drive.west(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:creative_energy_cell")).getDefaultState());
            world.setBlockState(drive, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:drive")).getDefaultState());
            world.setBlockState(drive.south(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "cell_occupancy")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.SOUTH));
            world.setBlockState(drive.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "storage_bytes")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.NORTH));
        } else if (age == 30) {
            TileDrive entity = (TileDrive) world.getTileEntity(drive);
            ItemStack cell = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("appliedenergistics2:storage_cell_1k")));
            require(!cell.isEmpty() && entity.getInternalInventory().insertItem(0, cell, false).isEmpty(), "Cell rejected");
        } else if (age == 140) {
            ProbeBlockEntity occupancy = (ProbeBlockEntity) world.getTileEntity(drive.south());
            ProbeBlockEntity bytes = (ProbeBlockEntity) world.getTileEntity(drive.north());
            require(occupancy.reading().available() && occupancy.reading().value().intValueExact() == 1, "Occupied slots");
            require(bytes.reading().available() && bytes.reading().capacity().intValueExact() == 1024, "1K cell capacity");
            world.setBlockState(drive, Blocks.AIR.getDefaultState());
        } else if (age == 170) {
            require(!((ProbeBlockEntity) world.getTileEntity(drive.south())).reading().available(), "Removed drive");
            System.out.println("AE2_1122_DRIVE_PASS");
            passed = true;
        }
    }
}
