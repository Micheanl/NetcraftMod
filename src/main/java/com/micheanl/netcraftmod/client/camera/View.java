package com.micheanl.netcraftmod.client.camera;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

public final class View {
    private static final float YAW = 45.0F;
    private static final float PITCH = 40.0F;
    private static final float FOV = 34.0F;
    private static final View INSTANCE = new View();

    private final FollowDistance followDistance = new FollowDistance();
    private final Zoom zoom = new Zoom();
    private Entity followed;

    private View() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(INSTANCE::distance);
        gameBus.addListener(INSTANCE::fov);
        gameBus.addListener(INSTANCE::logout);
    }

    public static boolean active() {
        return active(Minecraft.getInstance());
    }

    private static boolean active(Minecraft minecraft) {
        return minecraft != null && minecraft.level != null && minecraft.player != null;
    }

    public static boolean controls(Camera camera) {
        var minecraft = Minecraft.getInstance();
        return active(minecraft) && camera == minecraft.gameRenderer.mainCamera() && !camera.isPanoramicMode();
    }

    public static float follow(Camera camera, float requested, float clearDistance) {
        if (!controls(camera)) {
            return clearDistance;
        }
        if (INSTANCE.followed != camera.entity()) {
            INSTANCE.followed = camera.entity();
            INSTANCE.followDistance.reset();
        }
        return INSTANCE.followDistance.update(requested, clearDistance, Util.getNanos());
    }

    public static void zoom(int steps) {
        INSTANCE.zoom.scroll(steps);
    }

    public static float yaw() {
        return YAW;
    }

    public static float pitch() {
        return PITCH;
    }

    private void distance(CalculateDetachedCameraDistanceEvent event) {
        if (controls(event.getCamera())) {
            event.setDistance(zoom.distance(Util.getNanos()));
        }
    }

    private void fov(ViewportEvent.ComputeFov event) {
        if (controls(event.getCamera())) {
            event.setFOV(FOV);
        }
    }

    private void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        followed = null;
        followDistance.reset();
        zoom.reset();
    }
}
