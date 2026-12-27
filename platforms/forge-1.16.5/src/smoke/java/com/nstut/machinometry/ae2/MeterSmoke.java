package com.nstut.machinometry.ae2;

import appeng.tile.storage.DriveTileEntity;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.registries.ForgeRegistries;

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
        ServerWorld world = ServerLifecycleHooks.getCurrentServer().overworld();
        if (world == null || world.players().isEmpty()) return;
        if (drive == null) drive = world.getSharedSpawnPos().offset(3, 4, 0);
        if (++age == 1) {
            world.setBlockAndUpdate(drive.west(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:creative_energy_cell")).defaultBlockState());
            world.setBlockAndUpdate(drive, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:drive")).defaultBlockState());
            world.setBlockAndUpdate(drive.south(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "cell_occupancy")).defaultBlockState().setValue(ProbeBlock.FACING, Direction.SOUTH));
            world.setBlockAndUpdate(drive.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "storage_bytes")).defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));
        } else if (age == 30) {
            DriveTileEntity entity = (DriveTileEntity) world.getBlockEntity(drive);
            ItemStack cell = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("appliedenergistics2:1k_storage_cell")));
            require(!cell.isEmpty() && entity.getInternalInventory().insertItem(0, cell, false).isEmpty(), "Cell rejected");
        } else if (age == 140) {
            ProbeBlockEntity occupancy = (ProbeBlockEntity) world.getBlockEntity(drive.south());
            ProbeBlockEntity bytes = (ProbeBlockEntity) world.getBlockEntity(drive.north());
            require(occupancy.reading().available() && occupancy.reading().value().intValueExact() == 1, "Occupied slots");
            require(bytes.reading().available() && bytes.reading().capacity().intValueExact() == 1024, "1K cell capacity");
            world.setBlockAndUpdate(drive, Blocks.AIR.defaultBlockState());
        } else if (age == 170) {
            require(!((ProbeBlockEntity) world.getBlockEntity(drive.south())).reading().available(), "Removed drive");
            System.out.println("AE2_1165_DRIVE_PASS");
            passed = true;
        }
    }
}
