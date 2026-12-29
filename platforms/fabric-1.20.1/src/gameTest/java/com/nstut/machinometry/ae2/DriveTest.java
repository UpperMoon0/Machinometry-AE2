package com.nstut.machinometry.ae2;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;

public final class DriveTest implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
    public void driveAndCounters(GameTestHelper test) {
        DriveSuite.driveAndCounters(test);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 360)
    public void splitAndReconnect(GameTestHelper test) {
        DriveSuite.splitAndReconnect(test);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 360)
    public void replacementAndOverflow(GameTestHelper test) {
        DriveSuite.replacementAndOverflow(test);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void autocrafting(GameTestHelper test) {
        DriveSuite.autocrafting(test);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 500)
    public void tunnelEndpoint(GameTestHelper test) {
        DriveSuite.tunnelEndpoint(test);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 320)
    public void selectedMonitor(GameTestHelper test) {
        DriveTestParts.selectedMonitor(test);
    }
}
