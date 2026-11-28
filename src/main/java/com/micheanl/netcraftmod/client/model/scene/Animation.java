package com.micheanl.netcraftmod.client.model.scene;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

public record Animation(double duration, double ticksPerSecond, Map<Integer, Channel> channels, double sourceStart) {
    public Animation {
        if (!Double.isFinite(sourceStart) || sourceStart < 0.0 || !Double.isFinite(sourceStart + duration)
                || duration < 0.0 || !Double.isFinite(ticksPerSecond) || ticksPerSecond <= 0.0) {
            throw new IllegalArgumentException("Invalid animation duration or tick rate");
        }
        channels = Map.copyOf(channels);
    }

    public Animation(double duration, double ticksPerSecond, Map<Integer, Channel> channels) {
        this(duration, ticksPerSecond, channels, 0.0);
    }

    public Animation slice(double start, double end) {
        if (!Double.isFinite(start) || !Double.isFinite(end) || start < 0.0 || end < start || end > duration) {
            throw new IllegalArgumentException("Animation range must be within the source timeline");
        }
        return new Animation(end - start, ticksPerSecond, channels, sourceStart + start);
    }

    public record Channel(List<Key<Vector3fc>> positions, List<Key<Quaternionfc>> rotations, List<Key<Vector3fc>> scales) {
        public Channel {
            positions = ordered(positions);
            rotations = ordered(rotations);
            scales = ordered(scales);
        }

        private static <T> List<Key<T>> ordered(List<Key<T>> keys) {
            return keys.stream().sorted(Comparator.comparingDouble(Key::time)).toList();
        }
    }

    public record Key<T>(double time, T value) {
    }
}
