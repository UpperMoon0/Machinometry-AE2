package com.nstut.machinometry.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Meter.MOD)
@PrefixGameTestTemplate(false)
public final class DriveTest {
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void driveAndCounters(GameTestHelper test) {
        var drive = new BlockPos(4, 2, 4);
        var input = drive.above();
        var output = drive.below();
        var level = test.getLevel();
        var worldPos = test.absolutePos(drive);
        test.setBlock(drive.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drive, AEBlocks.DRIVE.block());
        test.setBlock(drive.east(), AEBlocks.CRAFTING_STORAGE_1K.block());
        DriveBlockEntity entity = test.getBlockEntity(drive);
        entity.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        place(test, input, Meter.INSERTION, Direction.UP);
        place(test, output, Meter.EXTRACTION, Direction.DOWN);

        test.runAfterDelay(80, () -> {
            var node = GridHelper.getExposedNode(level, worldPos, Direction.UP);
            test.assertTrue(node != null && node.isActive(), "ME drive did not boot");
            var grid = node.getGrid();
            test.assertTrue(grid.getCraftingService().getCpus().size() == 1, "Missing crafting CPU");
            int nodes = grid.size();
            var store = grid.getStorageService().getInventory();
            var key = AEItemKey.of(Items.IRON_INGOT);
            var source = IActionSource.empty();
            test.assertTrue(store.insert(key, 500, Actionable.SIMULATE, source) == 500, "Simulation failed");
            test.assertTrue(store.insert(key, 32, Actionable.MODULATE, source) == 32, "Commit failed");
            test.assertTrue(store.extract(key, 10, Actionable.SIMULATE, source) == 10, "Expected 10 simulated");
            test.assertTrue(store.extract(key, 100, Actionable.MODULATE, source) == 32, "Partial extract failed");
            test.assertTrue(store.extract(key, 10, Actionable.MODULATE, source) == 0, "Expected rejection");
            test.assertTrue(store.insert(key, 8, Actionable.MODULATE, source) == 8, "Second commit failed");
            test.runAfterDelay(15, () -> {
                check(test, input, 40);
                check(test, output, 32);
                var bytes = Measurements.read(Meter.STORAGE_BYTES, level, worldPos, Direction.UP);
                test.assertTrue(bytes.available() && bytes.value().intValueExact() == 9
                        && bytes.capacity().intValueExact() == 1024, "Expected 8 type bytes and 1 data byte");
                test.assertTrue(nodes == grid.size(), "Probe changed grid topology");
                test.setBlock(drive, Blocks.AIR);
                test.runAfterDelay(15, () -> {
                    ProbeBlockEntity probe = test.getBlockEntity(input);
                    test.assertTrue(!probe.reading().available(), "Stale reading after drive removal");
                    test.succeed();
                });
            });
        });
    }

    private static void check(GameTestHelper test, BlockPos pos, int expected) {
        ProbeBlockEntity probe = test.getBlockEntity(pos);
        var actual = probe.reading();
        test.assertTrue(actual.available() && actual.value().intValueExact() == expected,
                "At " + pos + " expected " + expected + ", got " + actual);
    }

    private static void place(GameTestHelper test, BlockPos pos, Meter meter, Direction face) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(Meter.MOD, meter.id));
        test.setBlock(pos, block.defaultBlockState().setValue(ProbeBlock.FACING, face));
    }
}
