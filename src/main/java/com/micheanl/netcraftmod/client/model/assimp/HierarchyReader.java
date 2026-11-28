package com.micheanl.netcraftmod.client.model.assimp;

import com.micheanl.netcraftmod.client.model.scene.Node;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.lwjgl.assimp.AINode;

final class HierarchyReader {
    Hierarchy read(AINode root) {
        var nodes = new ArrayList<Node>();
        var names = new HashMap<String, Integer>();
        var pending = new ArrayDeque<Pending>();
        pending.add(new Pending(root, -1));
        while (!pending.isEmpty()) {
            Pending current = pending.removeLast();
            AINode node = current.node();
            int index = nodes.size();
            String name = node.mName().dataString();
            names.merge(name, index, (previous, duplicate) -> -1);
            var meshes = new ArrayList<Integer>(node.mNumMeshes());
            for (int i = 0; i < node.mNumMeshes(); i++) {
                meshes.add(node.mMeshes().get(i));
            }
            nodes.add(new Node(name, current.parent(), Transforms.matrix(node.mTransformation()), meshes));
            for (int i = node.mNumChildren() - 1; i >= 0; i--) {
                pending.add(new Pending(AINode.create(node.mChildren().get(i)), index));
            }
        }
        return new Hierarchy(nodes, names, new LinkedHashSet<>());
    }

    record Hierarchy(List<Node> nodes, Map<String, Integer> names, Set<String> unresolved) {
        int resolve(String name) {
            int index = names.getOrDefault(name, -1);
            if (index < 0) {
                unresolved.add(name);
            }
            return index;
        }
    }

    private record Pending(AINode node, int parent) {
    }
}
