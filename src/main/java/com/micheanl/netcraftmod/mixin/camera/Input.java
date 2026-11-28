package com.micheanl.netcraftmod.mixin.camera;

import com.micheanl.netcraftmod.client.camera.Movement;
import com.micheanl.netcraftmod.client.camera.View;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LocalPlayer.class)
abstract class Input {
    @ModifyVariable(method = "applyInput()V", at = @At("STORE"), ordinal = 0)
    private Vec2 alignWithView(Vec2 movement) {
        return View.active() ? Movement.relative(movement, View.yaw(), ((LocalPlayer) (Object) this).getYRot()) : movement;
    }
}
