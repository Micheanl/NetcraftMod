package com.micheanl.netcraftmod.client.model.asset;

import com.micheanl.netcraftmod.client.model.scene.Animation;
import com.micheanl.netcraftmod.client.model.scene.Node;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class AnimationBundle {
    private static final int MAGIC = 0x4E43414E;
    private static final int VERSION = 1;
    private static final int MAX_TRACKS = 1024;
    private static final int MAX_NODES = 4096;
    private static final int MAX_FRAMES = 100_000;
    private static final int MAX_NAME_BYTES = 4096;
    private static final double ROTATION_SCALE = 32767.0;
    private static final double DEFAULT_TICKS_PER_SECOND = 25.0;

    private AnimationBundle() {
    }

    static Map<Identifier, Scene> read(InputStream source, Identifier bundle) throws IOException {
        var input = new DataInputStream(new BufferedInputStream(source));
        try {
            if (input.readInt() != MAGIC) {
                throw new IOException("Invalid animation bundle header: " + bundle);
            }
            int version = input.readInt();
            if (version != VERSION) {
                throw new IOException("Unsupported animation bundle version " + version + ": " + bundle);
            }
            int tracks = count(input, MAX_TRACKS, "track", bundle);
            var scenes = new LinkedHashMap<Identifier, Scene>();
            for (int track = 0; track < tracks; track++) {
                Identifier id = Identifier.fromNamespaceAndPath(bundle.getNamespace(), name(input, bundle));
                Scene scene = track(input, id);
                if (scenes.putIfAbsent(id, scene) != null) {
                    throw new IOException("Duplicate animation track " + id);
                }
            }
            return scenes;
        } catch (EOFException error) {
            throw new IOException("Truncated animation bundle: " + bundle, error);
        }
    }

    private static Scene track(DataInputStream input, Identifier id) throws IOException {
        float duration = input.readFloat();
        int firstFrame = input.readInt();
        int frameCount = count(input, MAX_FRAMES, "frame", id);
        float positionScale = input.readFloat();
        float scaleScale = input.readFloat();
        if (!(duration > 0.0F) || !Float.isFinite(duration)) {
            throw new IOException("Invalid animation duration in " + id);
        }
        if (firstFrame < 0 || frameCount <= 0 || firstFrame + (double) frameCount > duration + 1.0) {
            throw new IOException("Invalid animation frame range in " + id);
        }
        if (!(positionScale > 0.0F) || !Float.isFinite(positionScale)
                || !(scaleScale > 0.0F) || !Float.isFinite(scaleScale)) {
            throw new IOException("Invalid animation quantization in " + id);
        }

        int nodeCount = count(input, MAX_NODES, "node", id);
        var nodes = new ArrayList<Node>(nodeCount);
        for (int index = 0; index < nodeCount; index++) {
            String name = name(input, id);
            int parent = input.readInt();
            if (parent < -1 || parent >= index) {
                throw new IOException("Invalid animation node parent in " + id);
            }
            nodes.add(new Node(name, parent, matrix(input), List.of()));
        }

        var channels = new LinkedHashMap<Integer, Animation.Channel>();
        for (int index = 0; index < nodeCount; index++) {
            int mask = input.readUnsignedByte();
            if ((mask & ~7) != 0) {
                throw new IOException("Invalid animation channel mask in " + id);
            }
            if (mask == 0) {
                continue;
            }
            List<Animation.Key<Vector3fc>> positions = List.of();
            List<Animation.Key<Quaternionfc>> rotations = List.of();
            List<Animation.Key<Vector3fc>> scales = List.of();
            if ((mask & 1) != 0) {
                positions = vectors(input, frameCount, firstFrame, positionScale, id);
            }
            if ((mask & 2) != 0) {
                rotations = quaternions(input, frameCount, firstFrame, id);
            }
            if ((mask & 4) != 0) {
                scales = vectors(input, frameCount, firstFrame, scaleScale, id);
            }
            channels.put(index, new Animation.Channel(positions, rotations, scales));
        }
        var animation = new Animation(duration, DEFAULT_TICKS_PER_SECOND, channels);
        return new Scene(nodes, List.of(), List.of(), Map.of("Anim-1", animation), List.of());
    }

    private static List<Animation.Key<Vector3fc>> vectors(DataInputStream input, int frameCount, int firstFrame,
                                                          float scale, Identifier id) throws IOException {
        int mode = input.readUnsignedByte();
        if (mode == 0) {
            return List.of(new Animation.Key<Vector3fc>(0.0, new Vector3f(input.readFloat(), input.readFloat(), input.readFloat())));
        }
        if (mode != 1) {
            throw new IOException("Invalid animation value mode in " + id);
        }
        var keys = new ArrayList<Animation.Key<Vector3fc>>(frameCount);
        for (int frame = 0; frame < frameCount; frame++) {
            float x = input.readShort() / scale;
            float y = input.readShort() / scale;
            float z = input.readShort() / scale;
            keys.add(new Animation.Key<Vector3fc>(firstFrame + frame, new Vector3f(x, y, z)));
        }
        return keys;
    }

    private static List<Animation.Key<Quaternionfc>> quaternions(DataInputStream input, int frameCount,
                                                                 int firstFrame, Identifier id) throws IOException {
        int mode = input.readUnsignedByte();
        if (mode == 0) {
            var value = quaternion(input.readShort(), input.readShort(), input.readShort(), input.readShort());
            return List.of(new Animation.Key<Quaternionfc>(0.0, value));
        }
        if (mode != 1) {
            throw new IOException("Invalid animation value mode in " + id);
        }
        var keys = new ArrayList<Animation.Key<Quaternionfc>>(frameCount);
        for (int frame = 0; frame < frameCount; frame++) {
            var value = quaternion(input.readShort(), input.readShort(), input.readShort(), input.readShort());
            keys.add(new Animation.Key<Quaternionfc>(firstFrame + frame, value));
        }
        return keys;
    }

    private static Quaternionf quaternion(short x, short y, short z, short w) {
        var value = new Quaternionf(x / ROTATION_SCALE, y / ROTATION_SCALE, z / ROTATION_SCALE, w / ROTATION_SCALE);
        return value.normalize();
    }

    private static Matrix4f matrix(DataInputStream input) throws IOException {
        return new Matrix4f(
                input.readFloat(), input.readFloat(), input.readFloat(), input.readFloat(),
                input.readFloat(), input.readFloat(), input.readFloat(), input.readFloat(),
                input.readFloat(), input.readFloat(), input.readFloat(), input.readFloat(),
                input.readFloat(), input.readFloat(), input.readFloat(), input.readFloat());
    }

    private static String name(DataInputStream input, Identifier id) throws IOException {
        int length = count(input, MAX_NAME_BYTES, "name", id);
        if (length == 0) {
            throw new IOException("Empty animation bundle name in " + id);
        }
        byte[] bytes = new byte[length];
        input.readFully(bytes);
        String name = new String(bytes, StandardCharsets.UTF_8);
        if (name.isBlank() || name.indexOf('/') < 0 && name.contains("\\")) {
            throw new IOException("Invalid animation bundle name " + name + " in " + id);
        }
        return name;
    }

    private static int count(DataInputStream input, int maximum, String field, Identifier id) throws IOException {
        int value = input.readInt();
        if (value <= 0 || value > maximum) {
            throw new IOException("Invalid animation bundle " + field + " count " + value + " in " + id);
        }
        return value;
    }
}
