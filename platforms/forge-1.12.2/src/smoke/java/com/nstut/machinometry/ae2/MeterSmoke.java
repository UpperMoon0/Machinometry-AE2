package com.nstut.machinometry.ae2;

import appeng.tile.storage.TileDrive;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.crafting.ICraftingJob;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.channels.IItemStorageChannel;
import appeng.api.storage.channels.IFluidStorageChannel;
import net.minecraftforge.fluids.FluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.config.Actionable;
import appeng.api.util.AEPartLocation;
import appeng.me.helpers.BaseActionSource;
import appeng.util.item.AEItemStack;
import java.util.concurrent.Future;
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
    private static Future<ICraftingJob> plan;
    private static boolean active, submitted, completed;
    private static int removed;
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
            if (MeterSmokePanel.enabled()) {
                MeterSmokePanel.create(drive, EnumFacing.NORTH, (meter, index) -> {
                    BlockPos point = drive.add(index - 3, 0, 3);
                    world.setBlockState(point, ForgeRegistries.BLOCKS.getValue(
                            new ResourceLocation(Meter.MOD, meter.id)).getDefaultState());
                    return (ProbeBlockEntity) world.getTileEntity(point);
                });
            } else {
                world.setBlockState(drive.south(), ForgeRegistries.BLOCKS.getValue(
                        new ResourceLocation(Meter.MOD, "cell_occupancy")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.SOUTH));
                world.setBlockState(drive.north(), ForgeRegistries.BLOCKS.getValue(
                        new ResourceLocation(Meter.MOD, "storage_bytes")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.NORTH));
            }
            world.setBlockState(drive.east(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "network_uptime")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.EAST));
            world.setBlockState(drive.up(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "backlog")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.UP));
            if (!MeterSmokePanel.enabled()) world.setBlockState(drive.down(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "exhaustion")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.DOWN));
        } else if (age == 30) {
            TileDrive entity = (TileDrive) world.getTileEntity(drive);
            ItemStack cell = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("appliedenergistics2:storage_cell_1k")));
            require(!cell.isEmpty() && entity.getInternalInventory().insertItem(0, cell, false).isEmpty(), "Cell rejected");
            ItemStack fluidCell = new ItemStack(ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("appliedenergistics2:fluid_storage_cell_1k")));
            require(!fluidCell.isEmpty() && entity.getInternalInventory().insertItem(1, fluidCell, false).isEmpty(),
                    "Fluid cell rejected");
        } else if (age == 80 || age == 90 || age == 100 || age == 110 || age == 130) {
            for (Meter meter : new Meter[]{Meter.INSERTION, Meter.EXTRACTION,
                    Meter.FLUID_INSERTION, Meter.FLUID_EXTRACTION, Meter.COMPLETION}) {
                com.nstut.machinometry.api.Reading value = Measurements.read(meter, world, drive, EnumFacing.NORTH);
                if (age == 110 || age == 130) {
                    int count = 0;
                    if (age == 110) {
                        if (meter == Meter.INSERTION) count = 9;
                        if (meter == Meter.EXTRACTION) count = 4;
                        if (meter == Meter.FLUID_INSERTION || meter == Meter.FLUID_EXTRACTION) count = MeterSmokeFluid.AMOUNT;
                    }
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
                MeterSmokeFluid.transfer(grid, appeng.api.AEApi.instance().storage().getStorageChannel(IFluidStorageChannel.class),
                        new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, MeterSmokeFluid.AMOUNT), source);
            }
        } else if (age == 140) {
            ProbeBlockEntity occupancy = MeterSmokePanel.get(Meter.CELL_OCCUPANCY,
                    (ProbeBlockEntity) world.getTileEntity(drive.south()));
            ProbeBlockEntity bytes = MeterSmokePanel.get(Meter.STORAGE_BYTES,
                    (ProbeBlockEntity) world.getTileEntity(drive.north()));
            ProbeBlockEntity uptime = (ProbeBlockEntity) world.getTileEntity(drive.east());
            ProbeBlockEntity backlog = (ProbeBlockEntity) world.getTileEntity(drive.up());
            ProbeBlockEntity runway = MeterSmokePanel.get(Meter.EXHAUSTION,
                    (ProbeBlockEntity) world.getTileEntity(drive.down()));
            MeterSmokePanel.check(false);
            require(uptime.reading().available() && uptime.reading().value().signum() > 0, "No observed uptime");
            require(backlog.reading().available() && backlog.reading().value().signum() == 0, "Idle backlog");
            require(!runway.reading().available(), "No growth cannot predict exhaustion");
            require(occupancy.reading().available() && occupancy.reading().value().intValueExact() == 2, "Occupied slots");
            require(bytes.reading().available() && bytes.reading().capacity().intValueExact() == 2048, "Two 1K cells");
            System.out.println("AE2_1122_MIXED_FLOW_PASS");
            world.setBlockState(drive.east(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:interface")).getDefaultState());
            world.setBlockState(drive.east().east(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:molecular_assembler")).getDefaultState());
            world.setBlockState(drive.down(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("appliedenergistics2:crafting_storage_1k")).getDefaultState());
            world.setBlockState(drive.south(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "active_jobs")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.SOUTH));
            world.setBlockState(drive.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Meter.MOD, "completion")).getDefaultState().withProperty(ProbeBlock.FACING, EnumFacing.NORTH));
        } else if (age == 175) {
            ItemStack pattern = new ItemStack(ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("appliedenergistics2:encoded_pattern")));
            net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
            net.minecraft.nbt.NBTTagList inputs = new net.minecraft.nbt.NBTTagList();
            net.minecraft.nbt.NBTTagList outputs = new net.minecraft.nbt.NBTTagList();
            inputs.appendTag(new ItemStack(Blocks.LOG).writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            for (int i = 1; i < 9; i++) inputs.appendTag(new net.minecraft.nbt.NBTTagCompound());
            outputs.appendTag(new ItemStack(Blocks.PLANKS, 4).writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            tag.setTag("in", inputs);
            tag.setTag("out", outputs);
            tag.setBoolean("crafting", true);
            tag.setBoolean("substitute", false);
            pattern.setTagCompound(tag);
            appeng.tile.misc.TileInterface provider = (appeng.tile.misc.TileInterface) world.getTileEntity(drive.east());
            require(provider.getInventoryByName("patterns").insertItem(0, pattern, false).isEmpty(), "Pattern rejected");
        } else if (age >= 240 && removed == 0) {
            require(age < 1200, "Timed out waiting for ME crafting");
            TileDrive entity = (TileDrive) world.getTileEntity(drive);
            IGrid grid = entity.getGridNode(AEPartLocation.NORTH).getGrid();
            ICraftingGrid crafting = grid.getCache(ICraftingGrid.class);
            IStorageGrid storage = grid.getCache(IStorageGrid.class);
            IItemStorageChannel items = appeng.api.AEApi.instance().storage().getStorageChannel(IItemStorageChannel.class);
            IAEItemStack planks = AEItemStack.fromItemStack(new ItemStack(Blocks.PLANKS, 64));
            BaseActionSource source = new BaseActionSource();
            if (plan == null) {
                require(!crafting.getCraftingFor(planks, null, 0, world).isEmpty(), "Pattern not indexed");
                IAEItemStack logs = AEItemStack.fromItemStack(new ItemStack(Blocks.LOG, 16));
                require(storage.getInventory(items).injectItems(logs, Actionable.MODULATE, source) == null, "Logs refused");
                plan = crafting.beginCraftingJob(world, grid, source, planks, null);
            } else if (!submitted && plan.isDone()) {
                try {
                    ICraftingJob job = plan.get();
                    require(!job.isSimulation(), "Simulated plan");
                    require(crafting.submitJob(job, null, null, true, source) != null, "CPU refused job");
                    submitted = true;
                } catch (Exception failure) {
                    throw new AssertionError("Planning failed", failure);
                }
            } else if (submitted) {
                ProbeBlockEntity jobs = (ProbeBlockEntity) world.getTileEntity(drive.south());
                ProbeBlockEntity finish = (ProbeBlockEntity) world.getTileEntity(drive.north());
                if (!active && jobs.reading().available() && jobs.reading().value().intValueExact() == 1) {
                    com.nstut.machinometry.api.Reading progress = Measurements.read(
                            Meter.CRAFTING_PROGRESS, world, drive, EnumFacing.NORTH);
                    com.nstut.machinometry.api.Reading pending = Measurements.read(
                            Meter.BACKLOG, world, drive, EnumFacing.NORTH);
                    active = progress.available() && pending.available() && pending.value().signum() > 0
                            && progress.value().add(pending.value()).compareTo(progress.capacity()) == 0;
                }
                if (finish.reading().available()) {
                    int count = finish.reading().value().intValueExact();
                    require(count <= 1, "Duplicate completion");
                    completed |= count == 1;
                }
                if (!completed || !jobs.reading().available() || jobs.reading().value().signum() != 0) return;
                IAEItemStack stored = storage.getInventory(items).getStorageList().findPrecise(planks);
                if (stored == null || stored.getStackSize() != 64) return;
                require(active, "No active CPU with balanced progress and backlog observed");
                removed = age;
                world.setBlockState(drive, Blocks.AIR.getDefaultState());
            }
        } else if (removed > 0 && age == removed + 30) {
            require(!((ProbeBlockEntity) world.getTileEntity(drive.south())).reading().available(), "Removed drive");
            System.out.println("AE2_1122_CRAFT_PASS");
            System.out.println("AE2_1122_DRIVE_PASS");
            MeterSmokePanel.check(true);
            passed = true;
        }
    }
}
