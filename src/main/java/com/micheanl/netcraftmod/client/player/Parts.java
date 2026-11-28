package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonObject;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.render.Assembly;
import com.micheanl.netcraftmod.client.model.scene.Rig;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.minecraft.resources.Identifier;

final class Parts {
    Map<String, Assembly.Part> load(Identifier id, String category, Scene body, JsonObject definitions,
                                    Map<Identifier, ModelAsset> assets) {
        var parts = new HashMap<String, Assembly.Part>();
        definitions.asMap().forEach((name, entry) -> {
            try {
                if (name.isBlank()) {
                    throw new IllegalArgumentException("Part names must not be empty");
                }
                parts.put(name, load(body, entry.getAsJsonObject(), assets));
            } catch (RuntimeException error) {
                Netcraft.LOGGER.error("Could not configure {} option {} of player {}", category, name, id, error);
            }
        });
        return parts;
    }

    private Assembly.Part load(Scene body, JsonObject definition, Map<Identifier, ModelAsset> assets) {
        Identifier id = Identifier.parse(definition.get("model").getAsString());
        var asset = assets.get(id);
        if (asset == null || asset.scene().meshes().isEmpty()) {
            throw new IllegalArgumentException("Part model is missing or has no meshes: " + id);
        }
        int socket = definition.has("socket") ? node(body, definition.get("socket").getAsString()) : -1;
        var hidden = new HashSet<Integer>();
        if (definition.has("hide")) {
            for (var name : definition.getAsJsonArray("hide")) {
                hidden.add(node(body, name.getAsString()));
            }
        }
        Rig rig = socket < 0 ? Rig.bind(body, asset.scene()) : null;
        boolean headTurn = definition.has("head_turn") && definition.get("head_turn").getAsBoolean();
        return new Assembly.Part(asset, socket, rig, hidden, headTurn);
    }

    private int node(Scene scene, String name) {
        int index = -1;
        for (int i = 0; i < scene.nodes().size(); i++) {
            if (scene.nodes().get(i).name().equals(name)) {
                if (index >= 0) {
                    throw new IllegalArgumentException("Ambiguous body node: " + name);
                }
                index = i;
            }
        }
        if (index < 0) {
            throw new IllegalArgumentException("Unknown body node: " + name);
        }
        return index;
    }
}
