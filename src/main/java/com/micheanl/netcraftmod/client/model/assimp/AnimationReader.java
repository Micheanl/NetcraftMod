package com.micheanl.netcraftmod.client.model.assimp;

import com.micheanl.netcraftmod.client.model.scene.Animation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.lwjgl.assimp.AIAnimation;
import org.lwjgl.assimp.AINodeAnim;
import org.lwjgl.assimp.AIQuatKey;
import org.lwjgl.assimp.AIVectorKey;

final class AnimationReader {
    Animation read(AIAnimation source, HierarchyReader.Hierarchy hierarchy) {
        var channels = new HashMap<Integer, Animation.Channel>();
        for (int i = 0; i < source.mNumChannels(); i++) {
            AINodeAnim channel = AINodeAnim.create(source.mChannels().get(i));
            var positions = vectors(channel.mPositionKeys());
            var rotations = rotations(channel.mRotationKeys());
            var scales = vectors(channel.mScalingKeys());
            if (!positions.isEmpty() || !rotations.isEmpty() || !scales.isEmpty()) {
                int node = hierarchy.resolve(channel.mNodeName().dataString());
                if (node >= 0) {
                    channels.put(node, new Animation.Channel(positions, rotations, scales));
                }
            }
        }
        double ticksPerSecond = source.mTicksPerSecond() > 0.0 ? source.mTicksPerSecond() : 25.0;
        return new Animation(source.mDuration(), ticksPerSecond, channels);
    }

    private List<Animation.Key<Vector3fc>> vectors(AIVectorKey.Buffer keys) {
        var values = new ArrayList<Animation.Key<Vector3fc>>();
        if (keys != null) {
            for (int i = 0; i < keys.capacity(); i++) {
                var key = keys.get(i);
                var value = key.mValue();
                values.add(new Animation.Key<>(key.mTime(), new Vector3f(value.x(), value.y(), value.z())));
            }
        }
        return values;
    }

    private List<Animation.Key<Quaternionfc>> rotations(AIQuatKey.Buffer keys) {
        var values = new ArrayList<Animation.Key<Quaternionfc>>();
        if (keys != null) {
            for (int i = 0; i < keys.capacity(); i++) {
                var key = keys.get(i);
                var value = key.mValue();
                values.add(new Animation.Key<>(key.mTime(), new Quaternionf(value.x(), value.y(), value.z(), value.w()).normalize()));
            }
        }
        return values;
    }
}
