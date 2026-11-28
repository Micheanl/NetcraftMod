package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.scene.Playback;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;

public final class Instances {
    private final Map<UUID, Instance> models = new HashMap<>();
    private ClientLevel level;

    public synchronized void put(ClientLevel world, UUID key, Instance instance) {
        changeLevel(world);
        models.put(key, instance);
    }

    public synchronized boolean remove(ClientLevel world, UUID key) {
        changeLevel(world);
        return models.remove(key) != null;
    }

    public synchronized boolean setPlayback(ClientLevel world, UUID key, Playback playback) {
        return world == level && models.computeIfPresent(key, (id, instance) -> instance.withPlayback(playback)) != null;
    }

    synchronized Map<UUID, Instance> snapshot(ClientLevel world) {
        changeLevel(world);
        return Map.copyOf(models);
    }

    public synchronized void clear() {
        models.clear();
        level = null;
    }

    private void changeLevel(ClientLevel world) {
        if (world != level) {
            models.clear();
            level = world;
        }
    }
}
