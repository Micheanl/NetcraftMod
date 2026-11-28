package com.micheanl.netcraftmod.mixin.player;

import com.micheanl.netcraftmod.client.player.Hands;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class HeldItem {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void replaceItem(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack itemStack,
                             HumanoidArm arm, PoseStack stack, SubmitNodeCollector collector, int lightCoords,
                             CallbackInfo callback) {
        if (Hands.replaces(state, arm)) {
            callback.cancel();
        }
    }
}
