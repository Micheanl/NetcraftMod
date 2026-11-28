package com.micheanl.netcraftmod.client.model.scene;

import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class Pose {
    public Matrix4f[] sample(Scene scene, Animation animation, double seconds, boolean loop) {
        return sample(scene, animation, new Playback.Clock(0.0, 0.0, loop, Playback.Sampling.INTERPOLATE), seconds);
    }

    public Matrix4f[] sample(Scene scene, Animation animation, Playback playback, double seconds) {
        if (playback instanceof Playback.Bind) {
            animation = null;
        }
        double time = animation == null ? 0.0 : animation.sourceStart() + playback.tick(animation, seconds);
        boolean interpolate = playback.sampling() == Playback.Sampling.INTERPOLATE;
        Matrix4f[] globals = new Matrix4f[scene.nodes().size()];
        for (int i = 0; i < globals.length; i++) {
            Node node = scene.nodes().get(i);
            Animation.Channel channel = animation == null ? null : animation.channels().get(i);
            Matrix4f local = channel == null ? new Matrix4f(node.transform()) : animated(node, channel, time, interpolate);
            globals[i] = node.parent() < 0 ? local : globals[node.parent()].mul(local, new Matrix4f());
        }
        return globals;
    }

    private Matrix4f animated(Node node, Animation.Channel channel, double time, boolean interpolate) {
        int positionKey = floorIndex(channel.positions(), time);
        int rotationKey = floorIndex(channel.rotations(), time);
        int scaleKey = floorIndex(channel.scales(), time);
        if (rotationKey < 0 && scaleKey < 0) {
            Matrix4f local = new Matrix4f(node.transform());
            if (positionKey >= 0) {
                local.setTranslation(vector(channel.positions(), positionKey, time, interpolate, new Vector3f()));
            }
            return local;
        }

        Vector3f position = node.transform().getTranslation(new Vector3f());
        Quaternionf rotation = node.transform().getUnnormalizedRotation(new Quaternionf()).normalize();
        Vector3f scale = node.transform().getScale(new Vector3f());
        if (node.transform().determinant3x3() < 0.0F) {
            scale.x = -scale.x;
            new Matrix4f(node.transform()).scale(-1.0F, 1.0F, 1.0F).getUnnormalizedRotation(rotation).normalize();
        }
        if (!rotation.isFinite()) {
            rotation.identity();
        }

        if (positionKey >= 0) {
            vector(channel.positions(), positionKey, time, interpolate, position);
        }
        if (rotationKey >= 0) {
            var keys = channel.rotations();
            var from = keys.get(rotationKey);
            Quaternionfc start = from.value();
            if (interpolate && rotationKey + 1 < keys.size()) {
                var to = keys.get(rotationKey + 1);
                start.slerp(to.value(), fraction(from.time(), to.time(), time), rotation);
            } else {
                rotation.set(start);
            }
        }
        if (scaleKey >= 0) {
            vector(channel.scales(), scaleKey, time, interpolate, scale);
        }
        return new Matrix4f().translationRotateScale(position, rotation, scale);
    }

    private Vector3f vector(List<Animation.Key<Vector3fc>> keys, int index, double time, boolean interpolate, Vector3f output) {
        var from = keys.get(index);
        if (!interpolate || index + 1 == keys.size()) {
            return output.set(from.value());
        }
        var to = keys.get(index + 1);
        return from.value().lerp(to.value(), fraction(from.time(), to.time(), time), output);
    }

    private int floorIndex(List<? extends Animation.Key<?>> keys, double time) {
        int low = 0;
        int high = keys.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (keys.get(mid).time() <= time) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low - 1;
    }

    private float fraction(double from, double to, double time) {
        return (float) ((time - from) / (to - from));
    }
}
