package com.micheanl.netcraftmod.mixin.gui;

import com.micheanl.netcraftmod.client.gui.Chat;
import com.micheanl.netcraftmod.client.gui.Conversation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ChatScreen.ChatConstructor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Gui.class)
abstract class Composer {
    @ModifyArg(method = "openChatScreen", index = 1, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/ChatComponent;openScreen(Lnet/minecraft/client/gui/components/ChatComponent$ChatMethod;Lnet/minecraft/client/gui/screens/ChatScreen$ChatConstructor;)V"))
    private ChatConstructor<?> constructor(ChatConstructor<?> original) {
        if (!Chat.available(Minecraft.getInstance())) {
            return original;
        }
        return (ChatConstructor<ChatScreen>) Conversation::new;
    }
}
