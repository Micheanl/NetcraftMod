package com.micheanl.netcraftmod.client.model.scene;

import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;

public final class Rig {
    private static final float TOLERANCE = 0.3F;
    private final int[] joints;
    private final Scene part;

    private Rig(int[] joints, Scene part) {
        this.joints = joints;
        this.part = part;
    }

    public static Rig bind(Scene body, Scene part) {
        var bodyNames = names(body);
        var partNames = names(part);
        var pose = new Pose();
        var bodyBind = pose.sample(body, null, new Playback.Bind(), 0.0);
        var partBind = pose.sample(part, null, new Playback.Bind(), 0.0);
        int[] joints = new int[partBind.length];
        for (int i = 0; i < joints.length; i++) {
            String name = part.nodes().get(i).name();
            int index = bodyNames.getOrDefault(name, -1);
            joints[i] = index >= 0 && partNames.get(name) == i && bodyBind[index].equals(partBind[i], TOLERANCE) ? index : -1;
        }
        for (var mesh : part.meshes()) {
            for (var bone : mesh.bones()) {
                if (joints[bone.node()] < 0) {
                    throw new IllegalArgumentException("Missing or incompatible part joint: " + part.nodes().get(bone.node()).name());
                }
            }
        }
        return new Rig(joints, part);
    }

    public Matrix4f[] pose(Matrix4f[] body) {
        var globals = new Matrix4f[joints.length];
        for (int i = 0; i < globals.length; i++) {
            var node = part.nodes().get(i);
            int joint = joints[i];
            if (joint >= 0) {
                globals[i] = body[joint];
            } else if (node.parent() >= 0) {
                globals[i] = globals[node.parent()].mul(node.transform(), new Matrix4f());
            } else {
                globals[i] = new Matrix4f(node.transform());
            }
        }
        return globals;
    }

    public int joint(int partNode) {
        return joints[partNode];
    }

    private static Map<String, Integer> names(Scene scene) {
        var result = new HashMap<String, Integer>();
        for (int i = 0; i < scene.nodes().size(); i++) {
            result.merge(scene.nodes().get(i).name(), i, (previous, duplicate) -> -1);
        }
        return result;
    }
}
