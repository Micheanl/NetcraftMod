package com.micheanl.netcraftmod.client.interaction;

import java.util.function.Supplier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Reach {
    private Reach() {
    }

    static boolean contains(Vec3 eye, HitResult target, double blockRange, double entityRange,
                            boolean weaponReach, Supplier<BlockHitResult> sight) {
        if (target.getType() == HitResult.Type.ENTITY) {
            return (weaponReach || target.getLocation().closerThan(eye, entityRange)) && sight.get().getType() == HitResult.Type.MISS;
        }
        if (target.getType() != HitResult.Type.BLOCK || !target.getLocation().closerThan(eye, blockRange)) {
            return false;
        }
        BlockHitResult obstacle = sight.get();
        return obstacle.getType() == HitResult.Type.MISS
                || obstacle.getBlockPos().equals(((BlockHitResult) target).getBlockPos());
    }
}
