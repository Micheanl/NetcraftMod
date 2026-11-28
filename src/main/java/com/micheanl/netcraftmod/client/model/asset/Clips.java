package com.micheanl.netcraftmod.client.model.asset;

import com.google.gson.JsonObject;
import com.micheanl.netcraftmod.client.model.scene.Animation;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

final class Clips {
    private final AnimationBinding binding = new AnimationBinding();

    Scene add(Scene scene, JsonObject definitions, Map<Identifier, Scene> sources) {
        if (definitions.isEmpty()) {
            return scene;
        }

        var animations = new HashMap<>(scene.animations());
        definitions.asMap().forEach((name, value) -> {
            if (name.isBlank() || animations.containsKey(name)) {
                throw new IllegalArgumentException("Duplicate or empty animation name: " + name);
            }

            var definition = value.getAsJsonObject();
            Scene origin = definition.has("model") ? sources.get(Identifier.parse(definition.get("model").getAsString())) : scene;
            if (origin == null) {
                throw new IllegalArgumentException("Unknown animation model: " + definition.get("model"));
            }
            Animation source = find(origin, definition);
            boolean rebind = definition.has("rebind") && definition.get("rebind").getAsBoolean();
            try {
                double start = definition.has("start") ? definition.get("start").getAsDouble() : 0.0;
                double end = definition.has("end") ? definition.get("end").getAsDouble() : source.duration();
                double rate = definition.has("ticks_per_second") ? definition.get("ticks_per_second").getAsDouble() : source.ticksPerSecond();
                Animation section = source.slice(start, end);
                var channels = origin == scene ? section.channels() : binding.bind(origin, scene, section, rebind);
                animations.put(name, new Animation(section.duration(), rate, channels, section.sourceStart()));
            } catch (IllegalArgumentException error) {
                throw new IllegalArgumentException("Invalid animation range for " + name, error);
            }
        });
        return new Scene(scene.nodes(), scene.meshes(), scene.materials(), animations, scene.unresolvedNodes());
    }

    private Animation find(Scene scene, JsonObject definition) {
        if (!definition.has("source") && scene.animations().size() == 1) {
            return scene.animations().values().iterator().next();
        }
        if (!definition.has("source")) {
            throw new IllegalArgumentException("Set the source animation for this range");
        }
        String source = definition.get("source").getAsString();
        Animation animation = scene.animations().get(source);
        if (animation == null) {
            throw new IllegalArgumentException("Unknown source animation: " + source);
        }
        return animation;
    }
}
