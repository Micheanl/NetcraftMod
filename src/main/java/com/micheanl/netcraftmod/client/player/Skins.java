package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonObject;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.Image;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Surface;
import com.micheanl.netcraftmod.client.model.asset.TextureResolver;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;

final class Skins {
    Map<String, Map<String, Image>> read(Identifier id, JsonObject definitions, TextureResolver textures) {
        var skins = new HashMap<String, Map<String, Image>>();
        definitions.asMap().forEach((name, definition) -> {
            try {
                if (name.isBlank()) {
                    throw new IllegalArgumentException("Skin names must not be empty");
                }
                var changes = new HashMap<String, Image>();
                for (var material : definition.getAsJsonObject().asMap().entrySet()) {
                    changes.put(material.getKey(), textures.read(Identifier.parse(material.getValue().getAsString())));
                }
                skins.put(name, changes);
            } catch (IOException | RuntimeException error) {
                Netcraft.LOGGER.error("Could not load skin {} of player {}", name, id, error);
            }
        });
        return skins;
    }

    Map<String, List<Surface>> bind(Identifier id, ModelAsset body, Map<String, Map<String, Image>> definitions) {
        var skins = new HashMap<String, List<Surface>>();
        definitions.forEach((name, images) -> {
            var matched = new HashSet<String>();
            var surfaces = new ArrayList<>(body.surfaces());
            for (int i = 0; i < surfaces.size(); i++) {
                String index = Integer.toString(i);
                String material = body.scene().materials().get(i).name();
                matched.add(index);
                matched.add(material);
                Image image = images.getOrDefault(index, images.get(material));
                if (image != null) {
                    surfaces.set(i, surfaces.get(i).withTexture(image));
                }
            }
            if (matched.containsAll(images.keySet())) {
                skins.put(name, List.copyOf(surfaces));
            } else {
                Netcraft.LOGGER.error("Skin {} of player {} references unknown materials", name, id);
            }
        });
        return skins;
    }
}
