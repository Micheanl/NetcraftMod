package com.micheanl.netcraftmod.client.model.scene;

import java.util.List;
import java.util.Map;

public record Scene(List<Node> nodes, List<Mesh> meshes, List<Material> materials, Map<String, Animation> animations,
                    List<String> unresolvedNodes) {
    public Scene {
        nodes = List.copyOf(nodes);
        meshes = List.copyOf(meshes);
        materials = List.copyOf(materials);
        animations = Map.copyOf(animations);
        unresolvedNodes = List.copyOf(unresolvedNodes);
    }
}
