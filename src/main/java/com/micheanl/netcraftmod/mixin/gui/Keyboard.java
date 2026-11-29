package com.micheanl.netcraftmod.mixin.gui;

import com.micheanl.netcraftmod.client.gui.Chat;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(KeyboardHandler.class)
abstract class Keyboard {
    @Redirect(method = "keyPress", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;toggleDebugOverlay()V"))
    private void toggle(DebugScreenEntryList debug) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.keyDebugModifier.getKey().getValue() != InputConstants.KEY_F3
                || minecraft.gui.screen() != null || !Chat.INSTANCE.shortcut(minecraft)) {
            debug.toggleDebugOverlay();
        }
    }
}
