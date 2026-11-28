package com.micheanl.netcraftmod.mixin.interaction;

import com.micheanl.netcraftmod.client.interaction.Cursor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class Mouse {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private boolean ignoreFirstMove;

    @Inject(method = "onMove(JDDDD)V", at = @At("HEAD"))
    private void movePointer(long handle, double x, double y, double deltaX, double deltaY, CallbackInfo callback) {
        if (!ignoreFirstMove && handle != 0 && handle == minecraft.getWindow().handle() && Cursor.accepts(minecraft)) {
            Cursor.move(minecraft, deltaX, deltaY);
        }
    }

    @Inject(method = "turnPlayer(D)V", at = @At("HEAD"), cancellable = true)
    private void keepCameraFixed(double elapsed, CallbackInfo callback) {
        if (Cursor.accepts(minecraft)) {
            callback.cancel();
        }
    }
}
