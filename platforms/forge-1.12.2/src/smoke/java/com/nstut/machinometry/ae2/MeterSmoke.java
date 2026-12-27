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
            world.setBlockState(drive.east(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "network_uptime")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.EAST));
            world.setBlockState(drive.up(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "backlog")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.UP));
            world.setBlockState(drive.down(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "exhaustion")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.DOWN));
        } else if (age == 30) {
            TileDrive entity = (TileDrive) world.getTileEntity(drive);
            ItemStack cell = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("appliedenergistics2:storage_cell_1k")));
            require(!cell.isEmpty() && entity.getInternalInventory().insertItem(0, cell, false).isEmpty(), "Cell rejected");
        } else if (age == 80 || age == 90 || age == 100 || age == 110) {
            for (Meter meter : new Meter[]{Meter.INSERTION, Meter.EXTRACTION,
                    Meter.FLUID_INSERTION, Meter.FLUID_EXTRACTION, Meter.COMPLETION}) {
                com.nstut.machinometry.api.Reading value = Measurements.read(meter, world, drive, EnumFacing.NORTH);
                if (age == 110) {
                    int count = meter == Meter.INSERTION ? 9 : meter == Meter.EXTRACTION ? 4 : 0;
                    require(value.available() && value.value().intValueExact() == count, meter + " transfer count");
                }
            }
            if (age == 100) {
                TileDrive entity = (TileDrive) world.getTileEntity(drive);
                appeng.api.networking.storage.IStorageGrid grid = entity.getGridNode(appeng.api.util.AEPartLocation.NORTH)
                        .getGrid().getCache(appeng.api.networking.storage.IStorageGrid.class);
                appeng.api.storage.channels.IItemStorageChannel channel = appeng.api.AEApi.instance().storage()
                        .getStorageChannel(appeng.api.storage.channels.IItemStorageChannel.class);
                appeng.me.helpers.BaseActionSource source = new appeng.me.helpers.BaseActionSource();
                appeng.api.storage.data.IAEItemStack iron = appeng.util.item.AEItemStack.fromItemStack(
                        new ItemStack(net.minecraft.init.Items.IRON_INGOT, 9));
                grid.getInventory(channel).injectItems(iron.copy(), appeng.api.config.Actionable.SIMULATE, source);
                require(grid.getInventory(channel).injectItems(iron.copy(), appeng.api.config.Actionable.MODULATE, source) == null,
                        "Drive rejected insertion");
                iron.setStackSize(4);
                grid.getInventory(channel).extractItems(iron.copy(), appeng.api.config.Actionable.SIMULATE, source);
                require(grid.getInventory(channel).extractItems(iron.copy(), appeng.api.config.Actionable.MODULATE, source)
                        .getStackSize() == 4, "Drive extraction");
            }
        } else if (age == 140) {
            ProbeBlockEntity occupancy = (ProbeBlockEntity) world.getTileEntity(drive.south());
            ProbeBlockEntity bytes = (ProbeBlockEntity) world.getTileEntity(drive.north());
            ProbeBlockEntity uptime = (ProbeBlockEntity) world.getTileEntity(drive.east());
            ProbeBlockEntity backlog = (ProbeBlockEntity) world.getTileEntity(drive.up());
            ProbeBlockEntity runway = (ProbeBlockEntity) world.getTileEntity(drive.down());
            require(uptime.reading().available() && uptime.reading().value().signum() > 0, "No observed uptime");
            require(backlog.reading().available() && backlog.reading().value().signum() == 0, "Idle backlog");
            require(!runway.reading().available(), "No growth cannot predict exhaustion");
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
