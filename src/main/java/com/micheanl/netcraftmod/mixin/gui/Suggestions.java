package com.micheanl.netcraftmod.mixin.gui;

import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatScreen.class)
public interface Suggestions {
    @Accessor("commandSuggestions")
    CommandSuggestions suggestions();
}
