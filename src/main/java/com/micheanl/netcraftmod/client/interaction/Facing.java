package com.micheanl.netcraftmod.client.interaction;

import com.micheanl.netcraftmod.client.camera.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class Facing {
    private static final float YAW_STEP = 18.0F;
    private static final float PITCH_STEP = 14.0F;
    private static final float WALK_PITCH = 0.0F;

    private Facing() {
    }

    public static void tick(ClientTickEvent.Pre event) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || !View.active() || ActionLock.locked(player) || minecraft.getCameraEntity() != player
                || player.isSpectator() || player.isPassenger() || player.isFallFlying() || aims(minecraft, player)) {
            return;
        }
        Vec2 move = player.input.getMoveVector();
        if (move.lengthSquared() < 1.0E-6F) {
            return;
        }
        player.setYRot(approach(player.getYRot(), moveYaw(move), YAW_STEP));
        player.setXRot(approach(player.getXRot(), WALK_PITCH, PITCH_STEP));
    }

    public static boolean aims(Minecraft minecraft, LocalPlayer player) {
        if (player.isUsingItem() || player.getCurrentSwing() != null || minecraft.options.keyUse.isDown()) {
            return true;
        }
        boolean target = minecraft.hitResult != null && minecraft.hitResult.getType() != HitResult.Type.MISS;
        return minecraft.options.keyAttack.isDown() && target;
    }

    private static float moveYaw(Vec2 move) {
        float angle = View.yaw() * Mth.DEG_TO_RAD;
        float sin = Mth.sin(angle);
        float cos = Mth.cos(angle);
        double x = move.x * cos - move.y * sin;
        double z = move.y * cos + move.x * sin;
        return (float) Math.toDegrees(Math.atan2(-x, z));
    }

    private static float approach(float current, float target, float step) {
        float delta = Mth.wrapDegrees(target - current);
        return current + Mth.clamp(delta, -step, step);
    }
}
