package com.micheanl.netcraftmod.client.model.scene;

import java.util.Arrays;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class Pose {
    public Matrix4f[] sample(Scene scene, Animation animation, double seconds, boolean loop) {
        return sample(scene, animation, new Playback.Clock(0.0, 0.0, loop, Playback.Sampling.INTERPOLATE), seconds);
    }

    public Matrix4f[] sample(Scene scene, Animation animation, Playback playback, double seconds) {
        return sample(scene, animation, playback, seconds, null);
    }

    public Matrix4f[] sample(Scene scene, Animation animation, Playback playback, double seconds, Transition transition) {
        Matrix4f[] globals = local(scene, animation, playback, seconds, transition);
        for (int i = 0; i < globals.length; i++) {
            int parent = scene.nodes().get(i).parent();
            if (parent >= 0) {
                globals[i] = globals[parent].mul(globals[i], new Matrix4f());
            }
        }
        return globals;
    }

    public Transition transition(Scene scene, Animation animation, Playback playback, double seconds, double duration,
                                 Transition previous) {
        if (!Double.isFinite(seconds) || !Double.isFinite(duration) || duration <= 0.0) {
            throw new IllegalArgumentException("Transition duration must be finite and positive and its start time finite");
        }
        Matrix4f[] interrupted = previous != null && previous.active(scene, seconds)
                ? local(scene, animation, playback, seconds, previous) : null;
        return new Transition(scene, animation, playback, seconds, duration, interrupted);
    }

    private Matrix4f[] local(Scene scene, Animation animation, Playback playback, double seconds, Transition transition) {
        if (transition == null || !transition.active(scene, seconds)) {
            return local(scene, animation, playback, seconds);
        }
        Matrix4f[] from = transition.interrupted == null
                ? local(scene, transition.animation, transition.playback, seconds) : transition.interrupted;
        if (seconds <= transition.start) {
            return transition.interrupted == null ? from : Arrays.stream(from).map(Matrix4f::new).toArray(Matrix4f[]::new);
        }
        Matrix4f[] to = local(scene, animation, playback, seconds);
        float fraction = (float) ((seconds - transition.start) / transition.duration);
        float weight = fraction * fraction * (3.0F - 2.0F * fraction);
        for (int i = 0; i < to.length; i++) {
            to[i] = blend(from[i], to[i], weight);
        }
        return to;
    }

    private Matrix4f[] local(Scene scene, Animation animation, Playback playback, double seconds) {
        if (playback instanceof Playback.Bind) {
            animation = null;
        }
        double time = animation == null ? 0.0 : animation.sourceStart() + playback.tick(animation, seconds);
        boolean interpolate = playback.sampling() == Playback.Sampling.INTERPOLATE;
        Matrix4f[] transforms = new Matrix4f[scene.nodes().size()];
        for (int i = 0; i < transforms.length; i++) {
            Node node = scene.nodes().get(i);
            Animation.Channel channel = animation == null ? null : animation.channels().get(i);
            transforms[i] = channel == null ? new Matrix4f(node.transform()) : animated(node, channel, time, interpolate);
        }
        return transforms;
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

        Transform transform = Transform.from(node.transform());
        Vector3f position = transform.position();
        Quaternionf rotation = transform.rotation();
        Vector3f scale = transform.scale();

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

    private Matrix4f blend(Matrix4f from, Matrix4f to, float weight) {
        if (from.equals(to)) {
            return to;
        }
        if (from.equals(new Matrix4f(to).setTranslation(from.m30(), from.m31(), from.m32()))) {
            var position = from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), weight);
            return to.setTranslation(position);
        }
        Transform start = Transform.from(from);
        Transform end = Transform.from(to);
        return to.translationRotateScale(
                start.position().lerp(end.position(), weight),
                start.rotation().slerp(end.rotation(), weight),
                start.scale().lerp(end.scale(), weight));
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

    private record Transform(Vector3f position, Quaternionf rotation, Vector3f scale) {
        static Transform from(Matrix4fc matrix) {
            var position = matrix.getTranslation(new Vector3f());
            var rotation = new Quaternionf();
            var scale = matrix.getScale(new Vector3f());
            if (matrix.determinant3x3() < 0.0F) {
                scale.x = -scale.x;
                new Matrix4f(matrix).scale(-1.0F, 1.0F, 1.0F).getUnnormalizedRotation(rotation).normalize();
            } else {
                matrix.getUnnormalizedRotation(rotation).normalize();
            }
            if (!rotation.isFinite()) {
                rotation.identity();
            }
            return new Transform(position, rotation, scale);
        }
    }

    public static final class Transition {
        private final Scene scene;
        private final Animation animation;
        private final Playback playback;
        private final double start;
        private final double duration;
        private final Matrix4f[] interrupted;

        private Transition(Scene scene, Animation animation, Playback playback, double start, double duration,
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

        private boolean active(Scene scene, double seconds) {
            return this.scene == scene && !finished(seconds);
        }
    }
}
