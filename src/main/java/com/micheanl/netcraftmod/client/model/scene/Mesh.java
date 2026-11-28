package com.micheanl.netcraftmod.client.model.scene;

import java.util.List;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public record Mesh(int material, float[] positions, float[] normals, float[] uv, float[] colors, int[] indices,
                   int[] joints, float[] weights, List<Bone> bones) {
    public Mesh {
        bones = List.copyOf(bones);
    }

    public int vertexCount() {
        return positions.length / 3;
    }

    public record Bone(int node, Matrix4fc inverseBind) {
        public Bone {
            inverseBind = new Matrix4f(inverseBind);
        }
    }
}
