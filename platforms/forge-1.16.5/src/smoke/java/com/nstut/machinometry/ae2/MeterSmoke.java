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
            world.setBlockAndUpdate(drive.east(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "network_uptime")).defaultBlockState().setValue(ProbeBlock.FACING, Direction.EAST));
            world.setBlockAndUpdate(drive.above(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "backlog")).defaultBlockState().setValue(ProbeBlock.FACING, Direction.UP));
            world.setBlockAndUpdate(drive.below(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "exhaustion")).defaultBlockState().setValue(ProbeBlock.FACING, Direction.DOWN));
        } else if (age == 30) {
            DriveTileEntity entity = (DriveTileEntity) world.getBlockEntity(drive);
            ItemStack cell = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("appliedenergistics2:1k_storage_cell")));
            require(!cell.isEmpty() && entity.getInternalInventory().insertItem(0, cell, false).isEmpty(), "Cell rejected");
        } else if (age == 80 || age == 90 || age == 100 || age == 110) {
            for (Meter meter : new Meter[]{Meter.INSERTION, Meter.EXTRACTION,
                    Meter.FLUID_INSERTION, Meter.FLUID_EXTRACTION, Meter.COMPLETION}) {
                com.nstut.machinometry.api.Reading value = Measurements.read(meter, world, drive, Direction.NORTH);
                if (age == 110) {
                    int count = meter == Meter.INSERTION ? 9 : meter == Meter.EXTRACTION ? 4 : 0;
                    require(value.available() && value.value().intValueExact() == count, meter + " transfer count");
                }
            }
            if (age == 100) {
                DriveTileEntity entity = (DriveTileEntity) world.getBlockEntity(drive);
                appeng.api.networking.storage.IStorageGrid grid = entity.getGridNode(appeng.api.util.AEPartLocation.NORTH)
                        .getGrid().getCache(appeng.api.networking.storage.IStorageGrid.class);
                appeng.api.storage.channels.IItemStorageChannel channel = appeng.core.Api.instance().storage()
                        .getStorageChannel(appeng.api.storage.channels.IItemStorageChannel.class);
                appeng.me.helpers.BaseActionSource source = new appeng.me.helpers.BaseActionSource();
                appeng.api.storage.data.IAEItemStack iron = appeng.util.item.AEItemStack.fromItemStack(
                        new ItemStack(net.minecraft.item.Items.IRON_INGOT, 9));
                grid.getInventory(channel).injectItems(iron.copy(), appeng.api.config.Actionable.SIMULATE, source);
                require(grid.getInventory(channel).injectItems(iron.copy(), appeng.api.config.Actionable.MODULATE, source) == null,
                        "Drive rejected insertion");
                iron.setStackSize(4);
                grid.getInventory(channel).extractItems(iron.copy(), appeng.api.config.Actionable.SIMULATE, source);
                require(grid.getInventory(channel).extractItems(iron.copy(), appeng.api.config.Actionable.MODULATE, source)
                        .getStackSize() == 4, "Drive extraction");
            }
        } else if (age == 140) {
            ProbeBlockEntity occupancy = (ProbeBlockEntity) world.getBlockEntity(drive.south());
            ProbeBlockEntity bytes = (ProbeBlockEntity) world.getBlockEntity(drive.north());
            ProbeBlockEntity uptime = (ProbeBlockEntity) world.getBlockEntity(drive.east());
            ProbeBlockEntity backlog = (ProbeBlockEntity) world.getBlockEntity(drive.above());
            ProbeBlockEntity runway = (ProbeBlockEntity) world.getBlockEntity(drive.below());
            require(uptime.reading().available() && uptime.reading().value().signum() > 0, "No observed uptime");
            require(backlog.reading().available() && backlog.reading().value().signum() == 0, "Idle backlog");
            require(!runway.reading().available(), "No growth cannot predict exhaustion");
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
