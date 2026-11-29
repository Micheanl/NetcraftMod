package com.micheanl.netcraftmod.client.player;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class Sprint {
    private static final long[] LAST_PRESS = new long[4];
    private static KeyMapping[] directions;

    private Sprint() {
    }

    public static void tick(ClientTickEvent.Pre event) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            scan(minecraft, minecraft.player);
        }
    }

    public static void scan(Minecraft minecraft, LocalPlayer player) {
        if (directions == null) {
            directions = new KeyMapping[]{
                    minecraft.options.keyUp, minecraft.options.keyDown,
                    minecraft.options.keyLeft, minecraft.options.keyRight
            };
        }
        long window = Math.max(0, minecraft.options.sprintWindow().get()) * 1_000_000L;
        long now = Util.getNanos();
        for (int index = 0; index < directions.length; index++) {
            while (directions[index].consumeClick()) {
                if (window > 0L && now - LAST_PRESS[index] <= window) {
                    start(player);
                }
                LAST_PRESS[index] = now;
            }
        }
    }

    private static void start(LocalPlayer player) {
        if (player.isSpectator() || player.isPassenger() || player.isShiftKeyDown()) {
            return;
        }
        player.setSprinting(true);
    }
}
