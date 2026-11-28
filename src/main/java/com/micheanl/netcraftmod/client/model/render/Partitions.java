package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.scene.Mesh;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

final class Partitions {
    private static final int INFLUENCES = 4;

    List<Mesh> split(Mesh mesh) {
        if (mesh.bones().size() <= Uniforms.MAX_BONES) {
            return List.of(mesh);
        }
        var result = new ArrayList<Mesh>();
        var palette = new LinkedHashMap<Integer, Integer>();
        var triangleJoints = new int[3 * INFLUENCES];
        int start = 0;
        for (int index = 0; index < mesh.indices().length; index += 3) {
            int unique = collectJoints(mesh, index, palette, triangleJoints);
            if (palette.size() + unique > Uniforms.MAX_BONES) {
                result.add(copy(mesh, palette, start, index));
                palette.clear();
                start = index;
                unique = collectJoints(mesh, index, palette, triangleJoints);
            }
            for (int i = 0; i < unique; i++) {
                palette.put(triangleJoints[i], palette.size() + 1);
            }
        }
        if (start < mesh.indices().length) {
            result.add(copy(mesh, palette, start, mesh.indices().length));
        }
        return List.copyOf(result);
    }

    private int collectJoints(Mesh mesh, int firstIndex, LinkedHashMap<Integer, Integer> palette, int[] result) {
        int unique = 0;
        for (int corner = 0; corner < 3; corner++) {
            int firstJoint = mesh.indices()[firstIndex + corner] * INFLUENCES;
            for (int influence = 0; influence < INFLUENCES; influence++) {
                int joint = mesh.joints()[firstJoint + influence];
                if (mesh.weights()[firstJoint + influence] > 0.0F && joint != 0 && !palette.containsKey(joint)) {
                    int i = 0;
                    while (i < unique && result[i] != joint) {
                        i++;
                    }
                    if (i == unique) {
                        result[unique++] = joint;
                    }
                }
            }
        }
        return unique;
    }

    private Mesh copy(Mesh source, LinkedHashMap<Integer, Integer> palette, int start, int end) {
        var vertices = new LinkedHashMap<Integer, Integer>();
        int[] indices = Arrays.copyOfRange(source.indices(), start, end);
        for (int index = 0; index < indices.length; index++) {
            int original = indices[index];
            indices[index] = vertices.computeIfAbsent(original, ignored -> vertices.size());
        }
        int count = vertices.size();
        float[] positions = new float[count * 3];
        float[] normals = new float[count * 3];
        float[] uv = new float[count * 2];
        float[] colors = new float[count * 4];
        int[] joints = new int[count * INFLUENCES];
        float[] weights = new float[joints.length];
        vertices.forEach((from, to) -> {
            System.arraycopy(source.positions(), from * 3, positions, to * 3, 3);
            System.arraycopy(source.normals(), from * 3, normals, to * 3, 3);
            System.arraycopy(source.uv(), from * 2, uv, to * 2, 2);
            System.arraycopy(source.colors(), from * 4, colors, to * 4, 4);
            System.arraycopy(source.weights(), from * INFLUENCES, weights, to * INFLUENCES, INFLUENCES);
            for (int i = 0; i < INFLUENCES; i++) {
                if (weights[to * INFLUENCES + i] > 0.0F) {
                    joints[to * INFLUENCES + i] = palette.getOrDefault(source.joints()[from * INFLUENCES + i], 0);
                }
            }
        });
        var bones = palette.keySet().stream().map(joint -> source.bones().get(joint - 1)).toList();
        return new Mesh(source.material(), positions, normals, uv, colors, indices, joints, weights, bones);
    }
}
