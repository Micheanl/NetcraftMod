package com.micheanl.netcraftmod.client.model.scene;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

public record Animation(double duration, double ticksPerSecond, Map<Integer, Channel> channels) {
    public Animation {
        if (!Double.isFinite(duration) || duration < 0.0 || !Double.isFinite(ticksPerSecond) || ticksPerSecond <= 0.0) {
            throw new IllegalArgumentException("Invalid animation duration or tick rate");
        }
        channels = Map.copyOf(channels);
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
