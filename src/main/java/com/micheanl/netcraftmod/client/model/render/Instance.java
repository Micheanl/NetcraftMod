package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.scene.Playback;
import com.micheanl.netcraftmod.client.model.scene.Pose;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public record Instance(Identifier model, Vec3 position, float yaw, float scale, String animation, Playback playback,
                       Pose.Transition transition) {
    public Instance {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(playback, "playback");
        if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)
                || !Float.isFinite(yaw) || !Float.isFinite(scale) || scale <= 0.0F) {
            throw new IllegalArgumentException("Invalid model instance transform");
        }
    }

    public Instance(Identifier model, Vec3 position, float yaw, float scale, String animation, Playback playback) {
        this(model, position, yaw, scale, animation, playback, null);
    }

    public Instance(Identifier model, Vec3 position, float yaw, float scale, String animation, boolean loop, double startSeconds) {
        this(model, position, yaw, scale, animation, new Playback.Clock(startSeconds, 0.0, loop, Playback.Sampling.INTERPOLATE));
    }

    public Instance withPlayback(Playback playback) {
        return withAnimation(animation, playback, transition);
    }

    Instance withAnimation(String animation, Playback playback, Pose.Transition transition) {
        return new Instance(model, position, yaw, scale, animation, playback, transition);
    }

    Instance finishTransition(double seconds) {
        return transition != null && transition.finished(seconds) ? withAnimation(animation, playback, null) : this;
    }
}
