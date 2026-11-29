package com.micheanl.netcraftmod.mixin.gui;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatComponent.class)
public interface Messages {
    @Accessor("allMessages")
    List<GuiMessage> messages();

    @Accessor("visibleMessageFilter")
    Predicate<GuiMessage> messageFilter();
}
