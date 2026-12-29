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
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** The same live network and storage probes on both modern AE2 generations. */
final class DriveTestNetworks {
    public static void driveAndCounters(GameTestHelper test) {
        var drive = new BlockPos(4, 2, 4);
        var input = drive.above();
        var output = drive.below();
        var level = test.getLevel();
        var worldPos = test.absolutePos(drive);
        test.setBlock(drive.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drive, AEBlocks.DRIVE.block());
        test.setBlock(drive.east(), AEBlocks.CRAFTING_STORAGE_1K.block());
        DriveBlockEntity entity = (DriveBlockEntity) test.getBlockEntity(drive);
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
                    ProbeBlockEntity probe = (ProbeBlockEntity) test.getBlockEntity(input);
                    test.assertTrue(!probe.reading().available(), "Stale reading after drive removal");
                    test.succeed();
                });
            });
        });
    }

    public static void splitAndReconnect(GameTestHelper test) {
        var bridge = new BlockPos(4, 2, 4);
        var left = bridge.west();
        var right = bridge.east();
        test.setBlock(left.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(right.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(bridge, AEBlocks.DRIVE.block());
        for (var drive : java.util.List.of(left, right)) {
            test.setBlock(drive, AEBlocks.DRIVE.block());
            place(test, drive.above(), Meter.GRID_NODES, Direction.UP);
            place(test, drive.below(), Meter.INSERTION, Direction.DOWN);
        }
        DriveBlockEntity entity = (DriveBlockEntity) test.getBlockEntity(left);
        entity.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        test.startSequence().thenExecuteAfter(80, () -> {
            check(test, left.above(), 5);
            check(test, right.above(), 5);
            test.setBlock(bridge, Blocks.AIR);
        }).thenExecuteAfter(80, () -> {
            check(test, left.above(), 2);
            check(test, right.above(), 2);
            var grid = GridHelper.getExposedNode(test.getLevel(), test.absolutePos(left), Direction.UP).getGrid();
            var amount = grid.getStorageService().getInventory().insert(
                    AEItemKey.of(Items.IRON_INGOT), 27, Actionable.MODULATE, IActionSource.empty());
            test.assertTrue(amount == 27, "Detached drive could not accept items");
        }).thenExecuteAfter(15, () -> {
            check(test, left.below(), 27);
            check(test, right.below(), 0);
            test.setBlock(bridge, AEBlocks.DRIVE.block());
        }).thenExecuteAfter(80, () -> {
            check(test, left.above(), 5);
            check(test, right.above(), 5);
            check(test, left.below(), 0);
            check(test, right.below(), 0);
            var grid = GridHelper.getExposedNode(test.getLevel(), test.absolutePos(right), Direction.UP).getGrid();
            var amount = grid.getStorageService().getInventory().insert(
                    AEItemKey.of(Items.IRON_INGOT), 13, Actionable.MODULATE, IActionSource.empty());
            test.assertTrue(amount == 13, "Rejoined grid could not reach left cell");
        }).thenExecuteAfter(15, () -> {
            check(test, left.below(), 13);
            check(test, right.below(), 13);
        }).thenSucceed();
    }

    public static void replacementAndOverflow(GameTestHelper test) {
        var drive = new BlockPos(4, 2, 4);
        var input = drive.above();
        var output = drive.below();
        var level = test.getLevel();
        var pos = test.absolutePos(drive);
        test.setBlock(drive.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drive, AEBlocks.DRIVE.block());
        var original = (DriveBlockEntity) test.getBlockEntity(drive);
        original.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        var key = AEItemKey.of(Items.IRON_INGOT);
        test.runAfterDelay(70, () -> {
            var node = GridHelper.getExposedNode(level, pos, Direction.UP);
            test.assertTrue(node != null && node.isActive(), "Drive did not boot");
            var grid = node.getGrid();
            int channels = node.getUsedChannels();
            int size = grid.size();
            place(test, input, Meter.INSERTION, Direction.UP);
            place(test, output, Meter.EXTRACTION, Direction.DOWN);
            test.startSequence().thenExecuteAfter(12, () -> {
                test.assertTrue(!((ProbeBlockEntity) test.getBlockEntity(input)).reading().available(),
                        "Partial first second displayed as zero");
            }).thenExecuteAfter(30, () -> {
                check(test, input, 0);
                check(test, output, 0);
                test.assertTrue(grid.size() == size && node.getUsedChannels() == channels,
                        "Observers changed grid nodes or channel use");
                var store = grid.getStorageService().getInventory();
                var source = IActionSource.ofMachine(grid::getPivot);
                test.assertTrue(store.insert(key, 9000, Actionable.MODULATE, source) == 8128,
                        "Expected a partial insert into a 1k cell");
                test.assertTrue(store.extract(key, 9000, Actionable.MODULATE, source) == 8128,
                        "Expected only the committed portion back");
            }).thenExecuteAfter(14, () -> {
                check(test, input, 8128);
                check(test, output, 8128);
                test.setBlock(drive, Blocks.AIR);
                test.setBlock(drive.west(), Blocks.AIR);
            }).thenExecuteAfter(15, () -> {
                test.assertTrue(!((ProbeBlockEntity) test.getBlockEntity(input)).reading().available(),
                        "Retained removed grid");
                test.setBlock(drive.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
                test.setBlock(drive, AEBlocks.DRIVE.block());
                var replacement = (DriveBlockEntity) test.getBlockEntity(drive);
                var cell = AEItems.ITEM_CELL_1K.stack();
                var basic = (appeng.api.storage.cells.IBasicCellItem) cell.getItem();
                basic.getUpgrades(cell).setItemDirect(0, AEItems.VOID_CARD.stack());
                replacement.getInternalInventory().setItemDirect(0, cell);
            }).thenExecuteAfter(12, () -> {
                test.assertTrue(!((ProbeBlockEntity) test.getBlockEntity(output)).reading().available(),
                        "Replacement inherited a warm window");
            }).thenExecuteAfter(68, () -> {
                check(test, input, 0);
                var fresh = GridHelper.getExposedNode(level, pos, Direction.UP).getGrid();
                test.assertTrue(grid != fresh, "Expected a separate grid");
                var store = fresh.getStorageService().getInventory();
                var source = IActionSource.ofMachine(fresh::getPivot);
                test.assertTrue(store.insert(key, 9000, Actionable.MODULATE, source) == 9000,
                        "Overflow destruction card did not accept surplus");
                test.assertTrue(store.extract(key, 9000, Actionable.MODULATE, source) == 8128,
                        "Voided items reappeared");
            }).thenExecuteAfter(14, () -> {
                check(test, input, 9000);
                check(test, output, 8128);
            }).thenSucceed();
        });
    }

    static void check(GameTestHelper test, BlockPos pos, int expected) {
        ProbeBlockEntity probe = (ProbeBlockEntity) test.getBlockEntity(pos);
        var actual = probe.reading();
        test.assertTrue(actual.available() && actual.value().intValueExact() == expected,
                "At " + pos + " expected " + expected + ", got " + actual);
    }

    static void place(GameTestHelper test, BlockPos pos, Meter meter, Direction face) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(Meter.MOD + ":" + meter.id));
        test.setBlock(pos, block.defaultBlockState().setValue(ProbeBlock.FACING, face));
    }
}
