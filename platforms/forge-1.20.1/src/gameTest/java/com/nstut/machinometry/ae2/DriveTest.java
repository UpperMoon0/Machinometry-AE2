package com.nstut.machinometry.ae2;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Meter.MOD)
@PrefixGameTestTemplate(false)
public final class DriveTest {
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void driveAndCounters(GameTestHelper test) {
        DriveSuite.driveAndCounters(test);
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void splitAndReconnect(GameTestHelper test) {
        DriveSuite.splitAndReconnect(test);
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void replacementAndOverflow(GameTestHelper test) {
        DriveSuite.replacementAndOverflow(test);
    }

    @GameTest(template = "empty", timeoutTicks = 1000)
    public static void autocrafting(GameTestHelper test) {
        DriveSuite.autocrafting(test);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void tunnelEndpoint(GameTestHelper test) {
        DriveSuite.tunnelEndpoint(test);
    }

    @GameTest(template = "empty", timeoutTicks = 320)
    public static void selectedMonitor(GameTestHelper test) {
        DriveTestParts.selectedMonitor(test);
    }
}
