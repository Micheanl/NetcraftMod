package com.micheanl.netcraftmod.mixin.gui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CursorType.class)
public interface Pointer {
    @Invoker("<init>")
    static CursorType create(String name, long handle) {
        throw new AssertionError();
    }
}
