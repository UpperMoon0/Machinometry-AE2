package com.nstut.machinometry.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.me.service.P2PService;
import appeng.parts.p2p.MEP2PTunnelPart;
import com.nstut.machinometry.api.ProbeBlockEntity;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;

final class DriveTestParts {
    // The pinned foundation predates target binding. Run -PoffsetTests against the candidate
    // to require both a live physical panel and the underlying native reading.
    private static void bind(GameTestHelper test, BlockPos panel, Meter meter, BlockPos target) {
        if (!Boolean.getBoolean("machinometry.testOffsets")) return;
        DriveTestNetworks.place(test, panel, meter, Direction.UP);
        var probe = (ProbeBlockEntity) test.getBlockEntity(panel);
        try {
            var bind = ProbeBlockEntity.class.getMethod("bind", BlockPos.class, Direction.class);
            test.assertTrue((boolean) bind.invoke(probe, target, Direction.NORTH), "Binding failed " + meter);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Expected offset-capable Machinometry", ex);
        }
    }

    private static void checkPanel(GameTestHelper test, BlockPos panel, int value) {
        if (!Boolean.getBoolean("machinometry.testOffsets")) return;
        if (value >= 0) DriveTestNetworks.check(test, panel, value);
        else test.assertTrue(!((ProbeBlockEntity) test.getBlockEntity(panel)).reading().available(), "Stale panel");
    }

    static void tunnelEndpoint(GameTestHelper test, BiConsumer<MEP2PTunnelPart, MEP2PTunnelPart> link) {
        var level = test.getLevel();
        var a = new BlockPos(3, 2, 4);
        var b = a.east(2);
        var cable = AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT);
        test.setBlock(a.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        for (var p : java.util.List.of(a, a.east(), b)) {
            PartHelper.setPart(level, test.absolutePos(p), null, null, cable);
        }
        var pos = test.absolutePos(a);
        var input = PartHelper.setPart(level, pos, Direction.NORTH, null, AEParts.ME_P2P_TUNNEL.asItem());
        var output = PartHelper.setPart(level, test.absolutePos(b), Direction.NORTH, null, AEParts.ME_P2P_TUNNEL.asItem());
        var host = level.getBlockEntity(pos);
        var panel = a.south(2);
        bind(test, panel, Meter.P2P_CHANNELS, pos);
        PartHelper.setPart(level, pos.north(), null, null, cable);
        test.setBlock(a.north(2), AEBlocks.CONTROLLER.block());
        PartHelper.setPart(level, test.absolutePos(b.north()), null, null, cable);
        test.setBlock(b.north(2), AEBlocks.DRIVE.block());
        test.startSequence().thenExecuteAfter(90, () -> {
            var grid = input.getMainNode().getGrid();
            P2PService.get(grid).updateFreq(input, (short) 13);
            link.accept(input, output);
        }).thenExecuteAfter(110, () -> {
            checkPanel(test, panel, 1);
            test.assertTrue(host == level.getBlockEntity(pos), "Cable replaced the tunnel host");
            test.assertTrue(output.getInput() == input, "Tunnel did not link");
            var node = input.getExternalFacingNode();
            test.assertTrue(node.getGrid() == output.getExternalFacingNode().getGrid(), "Endpoints disconnected");
            test.assertTrue(node.getGrid() != input.getMainNode().getGrid(), "Carrier grid merged");
            var result = Measurements.read(Meter.P2P_CHANNELS, level, pos, Direction.NORTH);
            test.assertTrue(node.getUsedChannels() == 1 && result.available()
                    && result.value().intValueExact() == 1 && result.capacity().intValueExact() == node.getMaxChannels(),
                    "Expected one external channel, got " + result);
            test.assertTrue(!Measurements.read(Meter.P2P_CHANNELS, level, pos, Direction.EAST).available(),
                    "Read tunnel on another face");
            P2PService.get(input.getMainNode().getGrid()).updateFreq(input, (short) 17);
        }).thenExecuteAfter(110, () -> {
            checkPanel(test, panel, 0);
            test.assertTrue(output.getInput() == null, "Old frequency still connected");
            var result = Measurements.read(Meter.P2P_CHANNELS, level, pos, Direction.NORTH);
            test.assertTrue(result.available() && result.value().signum() == 0, "Stale channel after unlink " + result);
            PartHelper.setPart(level, pos, Direction.NORTH, null, AEParts.STORAGE_MONITOR.asItem());
            test.assertTrue(!Measurements.read(Meter.P2P_CHANNELS, level, pos, Direction.NORTH).available(),
                    "Retained replaced tunnel");
        }).thenExecuteAfter(20, () -> {
            checkPanel(test, panel, -1);
        }).thenSucceed();
    }

    static void selectedMonitor(GameTestHelper test) {
        var level = test.getLevel();
        var bus = new BlockPos(4, 2, 4);
        var pos = test.absolutePos(bus);
        test.setBlock(bus.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(bus.east(), AEBlocks.DRIVE.block());
        var drive = (DriveBlockEntity) test.getBlockEntity(bus.east());
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        PartHelper.setPart(level, pos, null, null, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var monitor = PartHelper.setPart(level, pos, Direction.NORTH, null, AEParts.STORAGE_MONITOR.asItem());
        var iron = AEItemKey.of(Items.IRON_INGOT);
        monitor.setConfiguredItem(iron);
        monitor.setLocked(true);
        var stockPanel = bus.south(2);
        var patternPanel = stockPanel.east();
        bind(test, stockPanel, Meter.STOCK, pos);
        bind(test, patternPanel, Meter.PATTERN, pos);
        test.startSequence().thenExecuteAfter(80, () -> {
            var grid = monitor.getGridNode().getGrid();
            test.assertTrue(grid.getStorageService().getInventory().insert(iron, 7, Actionable.MODULATE,
                    IActionSource.empty()) == 7, "Could not stock drive");
        }).thenExecuteAfter(25, () -> {
            checkPanel(test, stockPanel, 7);
            checkPanel(test, patternPanel, 0);
            var stock = Measurements.read(Meter.STOCK, level, pos, Direction.NORTH);
            var patterns = Measurements.read(Meter.PATTERN, level, pos, Direction.NORTH);
            test.assertTrue(stock.available() && stock.value().intValueExact() == 7, "Wrong stock " + stock);
            test.assertTrue(patterns.available() && patterns.value().signum() == 0, "Wrong patterns " + patterns);
            test.assertTrue(monitor.isLocked() && iron.equals(monitor.getDisplayed()), "Changed monitor");
            test.assertTrue(level.isEmptyBlock(pos.north()), "Blocked monitor front");
            monitor.setLocked(false);
            monitor.setConfiguredItem(null);
        }).thenExecuteAfter(20, () -> {
            checkPanel(test, stockPanel, -1);
            checkPanel(test, patternPanel, -1);
            test.assertTrue(!Measurements.read(Meter.STOCK, level, pos, Direction.NORTH).available()
                    && !Measurements.read(Meter.PATTERN, level, pos, Direction.NORTH).available(), "Stale selection");
            var replacement = PartHelper.setPart(level, pos, Direction.NORTH, null, AEParts.STORAGE_MONITOR.asItem());
            replacement.setConfiguredItem(iron);
        }).thenExecuteAfter(90, () -> {
            var current = Measurements.read(Meter.STOCK, level, pos, Direction.NORTH);
            // setConfiguredItem on an already attached part sets its key without refreshing
            // watchers. Compare to the live part even when its reported count is zero.
            var host = (appeng.api.parts.IPartHost) level.getBlockEntity(pos);
            var live = (appeng.parts.reporting.StorageMonitorPart) host.getPart(Direction.NORTH);
            test.assertTrue(live != monitor && live.getGridNode().isActive() && iron.equals(live.getDisplayed())
                    && current.available() && current.value().longValueExact() == live.getAmount(),
                    "Replacement monitor did not expose its own reading " + current);
            checkPanel(test, stockPanel, -1);
            checkPanel(test, patternPanel, -1);
        }).thenSucceed();
    }
}
