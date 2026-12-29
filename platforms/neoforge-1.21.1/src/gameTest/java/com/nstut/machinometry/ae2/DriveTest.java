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
import appeng.util.SettingsFrom;
import java.util.Arrays;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Meter.MOD)
@PrefixGameTestTemplate(false)
public final class DriveTest {
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void driveAndCounters(GameTestHelper test) {
        DriveTestNetworks.driveAndCounters(test);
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
        DriveTestNetworks.place(test, jobs, Meter.ACTIVE_JOBS, Direction.UP);
        DriveTestNetworks.place(test, completed, Meter.COMPLETION, Direction.DOWN);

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
        var cpu = (appeng.me.cluster.implementations.CraftingCPUCluster)
                grid.getCraftingService().getCpus().iterator().next();
        cpu.craftingLogic.setJobSuspended(true);
        test.runAfterDelay(20, () -> {
            DriveTestNetworks.check(test, jobs, 1);
            var alarm = Measurements.read(Meter.CPU_ALARM, test.getLevel(), test.absolutePos(jobs.below()), Direction.UP);
            test.assertTrue(alarm.available() && alarm.value().intValueExact() == 1, "Suspended job not reported");
            cpu.craftingLogic.setJobSuspended(false);
            var position = test.absolutePos(jobs.below());
            var progress = Measurements.read(Meter.CRAFTING_PROGRESS, test.getLevel(), position, Direction.UP);
            var backlog = Measurements.read(Meter.BACKLOG, test.getLevel(), position, Direction.UP);
            test.assertTrue(progress.available() && backlog.available() && backlog.value().signum() > 0
                    && progress.value().add(backlog.value()).compareTo(progress.capacity()) == 0,
                    "Crafting work does not balance");
            test.succeedWhen(() -> {
                DriveTestNetworks.check(test, completed, 1);
                var cleared = Measurements.read(Meter.CPU_ALARM, test.getLevel(), position, Direction.UP);
                test.assertTrue(cleared.available() && cleared.value().signum() == 0, "Job warning stuck");
                var stored = grid.getStorageService().getCachedInventory().get(AEItemKey.of(Items.OAK_PLANKS));
                test.assertTrue(stored == 64, "Expected 64 planks in drive");
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void splitAndReconnect(GameTestHelper test) {
        DriveTestNetworks.splitAndReconnect(test);
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void replacementAndOverflow(GameTestHelper test) {
        DriveTestNetworks.replacementAndOverflow(test);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void tunnelEndpoint(GameTestHelper test) {
        DriveTestParts.tunnelEndpoint(test, (input, output) ->
                output.importSettings(SettingsFrom.MEMORY_CARD, input.exportSettings(SettingsFrom.MEMORY_CARD), null));
    }

    @GameTest(template = "empty", timeoutTicks = 320)
    public static void selectedMonitor(GameTestHelper test) {
        DriveTestParts.selectedMonitor(test);
    }
}
