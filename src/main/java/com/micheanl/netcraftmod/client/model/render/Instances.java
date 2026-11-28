package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.asset.Models;
import com.micheanl.netcraftmod.client.model.scene.Playback;
import com.micheanl.netcraftmod.client.model.scene.Pose;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;

public final class Instances {
    private final Models assets;
    private final Pose pose = new Pose();
    private final Map<UUID, Instance> models = new HashMap<>();
    private ClientLevel level;

    public Instances(Models assets) {
        this.assets = Objects.requireNonNull(assets, "assets");
    }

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

    public synchronized boolean setAnimation(ClientLevel world, UUID key, String animation, Playback playback,
                                             double seconds, double fadeSeconds) {
        if (!Double.isFinite(seconds) || !Double.isFinite(fadeSeconds) || fadeSeconds < 0.0) {
            throw new IllegalArgumentException("Animation start time and fade duration must be finite and duration nonnegative");
        }
        Objects.requireNonNull(playback, "playback");
        Instance instance = world == level ? models.get(key) : null;
        if (instance == null) {
            return false;
        }
        var asset = assets.assets().get(instance.model());
        if (asset == null || (animation != null && asset.selectAnimation(animation) == null)) {
            return false;
        }
        var transition = fadeSeconds == 0.0 ? null : pose.transition(asset.scene(), asset.selectAnimation(instance.animation()),
                instance.playback(), seconds, fadeSeconds, instance.transition());
        models.put(key, instance.withAnimation(animation, playback, transition));
        return true;
    }

    synchronized Map<UUID, Instance> snapshot(ClientLevel world, double seconds) {
        changeLevel(world);
        models.replaceAll((id, instance) -> instance.finishTransition(seconds));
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
