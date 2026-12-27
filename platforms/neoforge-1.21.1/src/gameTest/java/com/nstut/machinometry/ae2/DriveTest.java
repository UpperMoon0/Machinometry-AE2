package com.nstut.machinometry.ae2;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import java.util.Arrays;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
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

    @GameTest(template = "empty", timeoutTicks = 1000)
    public static void autocrafting(GameTestHelper test) {
        var drive = new BlockPos(4, 2, 4);
        var level = test.getLevel();
        var jobs = drive.above();
        var completed = drive.below();
        test.setBlock(drive.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drive, AEBlocks.DRIVE.block());
        test.setBlock(drive.east(), AEBlocks.CRAFTING_STORAGE_1K.block());
        test.setBlock(drive.west().south(), AEBlocks.PATTERN_PROVIDER.block());
        test.setBlock(drive.west().south(2), AEBlocks.MOLECULAR_ASSEMBLER.block());
        DriveBlockEntity entity = test.getBlockEntity(drive);
        entity.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        PatternProviderBlockEntity provider = test.getBlockEntity(drive.west().south());
        var recipe = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(r -> r.id().equals(ResourceLocation.withDefaultNamespace("oak_planks")))
                .findFirst().orElseThrow();
        ItemStack[] pattern = new ItemStack[9];
        Arrays.fill(pattern, ItemStack.EMPTY);
        pattern[0] = new ItemStack(Items.OAK_LOG);
        var encoded = PatternDetailsHelper.encodeCraftingPattern(recipe, pattern,
                new ItemStack(Items.OAK_PLANKS, 4), false, false);
        provider.getLogic().getPatternInv().setItemDirect(0, encoded);
        place(test, jobs, Meter.ACTIVE_JOBS, Direction.UP);
        place(test, completed, Meter.COMPLETION, Direction.DOWN);

        test.runAfterDelay(100, () -> {
            var node = GridHelper.getExposedNode(level, test.absolutePos(drive), Direction.UP);
            test.assertTrue(node != null && node.isActive(), "Crafting grid did not boot");
            var grid = node.getGrid();
            long accepted = grid.getStorageService().getInventory().insert(AEItemKey.of(Items.OAK_LOG),
                    16, Actionable.MODULATE, IActionSource.empty());
            test.assertTrue(accepted == 16, "Drive rejected crafting inputs");
            // AE2 takes the cached inventory for a non-player requester. Advance past the end-tick refresh.
            test.runAfterDelay(5, () -> {
                var planks = AEItemKey.of(Items.OAK_PLANKS);
                test.assertTrue(!grid.getCraftingService().getCraftingFor(planks).isEmpty(),
                        "Pattern provider did not expose the oak plank pattern");
                test.assertTrue(grid.getStorageService().getCachedInventory().get(AEItemKey.of(Items.OAK_LOG)) == 16,
                        "Planning snapshot does not contain the crafting inputs");
                var future = grid.getCraftingService().beginCraftingCalculation(level,
                        () -> IActionSource.ofMachine(grid::getPivot), planks, 64, CalculationStrategy.REPORT_MISSING_ITEMS);
                submit(test, grid, future, jobs, completed);
            });
        });
    }

    private static void submit(GameTestHelper test, IGrid grid, Future<ICraftingPlan> future,
                               BlockPos jobs, BlockPos completed) {
        if (!future.isDone()) {
            test.runAfterDelay(1, () -> submit(test, grid, future, jobs, completed));
            return;
        }
        ICraftingPlan plan;
        try {
            plan = future.get();
        } catch (Exception e) {
            test.fail("Planning failed " + e);
            return;
        }
        test.assertTrue(!plan.simulation(), "Plan could not be executed");
        var result = grid.getCraftingService().submitJob(plan, null, null, true, IActionSource.ofMachine(grid::getPivot));
        test.assertTrue(result.successful(), "Submit failed " + result.errorCode());
        test.runAfterDelay(20, () -> {
            check(test, jobs, 1);
            test.succeedWhen(() -> {
                check(test, completed, 1);
                var stored = grid.getStorageService().getCachedInventory().get(AEItemKey.of(Items.OAK_PLANKS));
                test.assertTrue(stored == 64, "Expected 64 planks in drive");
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
