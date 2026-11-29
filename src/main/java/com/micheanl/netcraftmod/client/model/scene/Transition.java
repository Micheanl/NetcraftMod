package com.micheanl.netcraftmod.client.model.scene;

import org.joml.Matrix4f;

public final class Transition {
    final Scene scene;
    final Animation animation;
    final Playback playback;
    final double start;
    final double duration;
    final Matrix4f[] interrupted;

    Transition(Scene scene, Animation animation, Playback playback, double start, double duration,
               Matrix4f[] interrupted) {
        this.scene = scene;
        this.animation = animation;
        this.playback = playback;
        this.start = start;
        this.duration = duration;
        this.interrupted = interrupted;
    }

    public boolean finished(double seconds) {
        return seconds - start >= duration;
    }

    boolean active(Scene scene, double seconds) {
        return this.scene == scene && !finished(seconds);
    }
}
