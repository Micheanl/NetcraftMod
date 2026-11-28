package com.micheanl.netcraftmod.mixin.player;

import com.micheanl.netcraftmod.client.player.Avatars;
import com.micheanl.netcraftmod.client.player.Hands;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
abstract class Body {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0))
    private void submitHeldItems(LivingEntityRenderState state, PoseStack stack, SubmitNodeCollector collector,
                                 CameraRenderState camera, CallbackInfo callback) {
        if (state instanceof AvatarRenderState avatar) {
            Hands.submit(avatar, stack, collector);
        }
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void replaceBody(LivingEntityRenderState state, boolean visible, boolean transparent, boolean glowing,
                             CallbackInfoReturnable<RenderType> callback) {
        if (Avatars.replacesBody(state)) {
            callback.setReturnValue(null);
        }
    }
}
