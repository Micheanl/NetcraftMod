package com.micheanl.netcraftmod.client.model.asset;

import com.micheanl.netcraftmod.client.model.scene.Animation;
import com.micheanl.netcraftmod.client.model.scene.Node;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class AnimationBinding {
    Map<Integer, Animation.Channel> bind(Scene source, Scene target, Animation animation, boolean rebind) {
        var names = new HashMap<String, Integer>();
        for (int i = 0; i < target.nodes().size(); i++) {
            names.merge(target.nodes().get(i).name(), i, (previous, duplicate) -> -1);
        }

        var channels = new HashMap<Integer, Animation.Channel>();
        animation.channels().forEach((index, channel) -> {
            Node sourceNode = source.nodes().get(index);
            int targetIndex = names.getOrDefault(sourceNode.name(), -1);
            if (targetIndex < 0) {
                if (rebind) {
                    return;
                }
                throw new IllegalArgumentException("Missing or ambiguous target animation node: " + sourceNode.name());
            }
            Node targetNode = target.nodes().get(targetIndex);
            if (!rebind && (!Objects.equals(parentName(source.nodes(), sourceNode), parentName(target.nodes(), targetNode))
                    || !sourceNode.transform().equals(targetNode.transform(), 0.0001F))) {
                throw new IllegalArgumentException("Incompatible bind transform or parent for animation node: " + sourceNode.name());
            }
            if (channels.putIfAbsent(targetIndex, channel) != null) {
                throw new IllegalArgumentException("Multiple source channels map to animation node: " + sourceNode.name());
            }
        });
        return channels;
    }

    private String parentName(List<Node> nodes, Node node) {
        return node.parent() < 0 ? null : nodes.get(node.parent()).name();
    }
}
