package com.micheanl.netcraftmod.client.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Pose;

final class AvatarAction {
    private AvatarAction() {
    }

    static Action select(LocalPlayer player, AvatarRenderState state, AvatarConfig.Visual visual) {
        if (state.deathTime > 0.0F) {
            return Action.DEATH;
        }
        if (state.hasPose(Pose.SLEEPING)) {
            return Action.SLEEP;
        }
        if (state.isFallFlying) {
            return Action.GLIDE;
        }
        if (state.isVisuallySwimming) {
            return Action.SWIM;
        }
        if (state.isPassenger) {
            return Action.RIDE;
        }
        if (state.isUsingItem && visual.actions().containsKey(Action.USE)) {
            return Action.USE;
        }
        if (player.onClimbable() && visual.actions().containsKey(Action.CLIMB)) {
            return Action.CLIMB;
        }
        if (!player.onGround() && !state.isInWater && !player.getAbilities().flying) {
            return player.getDeltaMovement().y > 0.0 ? Action.JUMP : Action.FALL;
        }
        if (state.isCrouching && visual.actions().containsKey(Action.CROUCH)) {
            return Action.CROUCH;
        }
        if (state.walkAnimationSpeed > 0.035F) {
            return player.isSprinting() ? Action.RUN : Action.WALK;
        }
        return Action.IDLE;
    }
}
