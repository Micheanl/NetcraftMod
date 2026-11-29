package com.micheanl.netcraftmod.client.interaction;

import com.micheanl.netcraftmod.client.camera.View;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

public final class Cursor {
    private static final double MARGIN = 0.008;
    private static Position position = Position.CENTER;

    private Cursor() {
    }

    public static boolean accepts(Minecraft minecraft) {
        return minecraft != null && View.active() && minecraft.isWindowActive()
                && minecraft.mouseHandler.isMouseGrabbed() && minecraft.gui.screen() == null
                && minecraft.gui.overlay() == null;
    }

    public static void move(Minecraft minecraft, double deltaX, double deltaY) {
        var window = minecraft.getWindow();
        position = position.move(deltaX, deltaY, window.getScreenWidth(), window.getScreenHeight());
    }

    public static void tick(ClientTickEvent.Post event) {
        if (!View.active()) {
            position = Position.CENTER;
        }
    }

    public static void scroll(InputEvent.MouseScrollingEvent event) {
        var minecraft = Minecraft.getInstance();
        int steps = event.getAccumulatedScrollY();
        if (steps == 0 || !accepts(minecraft) || !controlled()
                || minecraft.gui.hud.getSpectatorGui().isMenuActive()) {
            return;
        }
        View.zoom(steps);
        event.setCanceled(true);
    }

    public static boolean controlled() {
        return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
    }

    public static Position position() {
        return position;
    }

    public record Position(double x, double y) {
        static final Position CENTER = new Position(0.5, 0.5);

        Position move(double deltaX, double deltaY, int width, int height) {
            if (width <= 0 || height <= 0 || !Double.isFinite(deltaX) || !Double.isFinite(deltaY)) {
                return this;
            }
            double nextX = Math.clamp(x + deltaX / width, MARGIN, 1.0 - MARGIN);
            double nextY = Math.clamp(y + deltaY / height, MARGIN, 1.0 - MARGIN);
            return new Position(nextX, nextY);
        }
    }
}
