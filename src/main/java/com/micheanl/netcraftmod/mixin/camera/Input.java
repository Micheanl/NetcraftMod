package com.micheanl.netcraftmod.mixin.camera;

import com.micheanl.netcraftmod.client.camera.Movement;
import com.micheanl.netcraftmod.client.camera.View;
import com.micheanl.netcraftmod.client.interaction.ActionLock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LocalPlayer.class)
abstract class Input {
    @ModifyVariable(method = "applyInput()V", at = @At("STORE"), ordinal = 0)
    private Vec2 alignWithView(Vec2 movement) {
        var player = (LocalPlayer) (Object) this;
        if (ActionLock.locked(player)) {
            return Vec2.ZERO;
        }
        return View.active() ? Movement.relative(movement, View.yaw(), player.getYRot()) : movement;
    }
}
