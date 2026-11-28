package com.micheanl.netcraftmod.client.interaction;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class ActionLock {
    private ActionLock() {
    }

    public static boolean locked(LocalPlayer player) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.gameMode == null || player.hurtTime > 0) {
            return false;
        }
        return minecraft.gameMode.isDestroying() || player.isUsingItem() || minecraft.options.keyUse.isDown();
    }

    public static void tick(ClientTickEvent.Pre event) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || player.hurtTime <= 0) {
            return;
        }
        if (minecraft.gameMode != null && minecraft.gameMode.isDestroying()) {
            minecraft.gameMode.stopDestroyBlock();
        }
        if (player.isUsingItem()) {
            player.stopUsingItem();
        }
    }
}
