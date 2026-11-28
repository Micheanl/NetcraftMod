package com.micheanl.netcraftmod.client.model.scene;

import java.util.List;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public record Node(String name, int parent, Matrix4fc transform, List<Integer> meshes) {
    public Node {
        transform = new Matrix4f(transform);
        meshes = List.copyOf(meshes);
    }
}
