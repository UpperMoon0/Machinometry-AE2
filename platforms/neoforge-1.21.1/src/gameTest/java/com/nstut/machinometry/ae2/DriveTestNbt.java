package com.nstut.machinometry.ae2;

import appeng.api.parts.IPartHost;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

final class DriveTestNbt {
    static IPartHost reload(ServerLevel level, BlockPos pos) {
        var data = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        return (IPartHost) BlockEntity.loadStatic(pos, level.getBlockState(pos), data, level.registryAccess());
    }
}
