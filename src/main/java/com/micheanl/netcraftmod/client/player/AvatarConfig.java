package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.scene.Playback;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;

final class AvatarConfig {
    private static final Identifier DEFAULT_MODEL = Identifier.fromNamespaceAndPath(Netcraft.MODID, "player/body");

    private AvatarConfig() {
    }

    static Map<PlayerModelType, Visual> bind(JsonObject config, Map<Identifier, ModelAsset> assets) {
        var models = new EnumMap<PlayerModelType, ModelSpec>(PlayerModelType.class);
        if (config.has("models")) {
            config.getAsJsonObject("models").asMap().forEach((name, value) -> models.put(type(name), spec(value)));
        }
        if (config.has("model")) {
            var model = new ModelSpec(Identifier.parse(config.get("model").getAsString()), null);
            for (var type : PlayerModelType.values()) {
                models.putIfAbsent(type, model);
            }
        }
        if (models.isEmpty()) {
            for (var type : PlayerModelType.values()) {
                models.put(type, new ModelSpec(DEFAULT_MODEL, null));
            }
        }
        var forced = force(config);
        if (forced != null) {
            ModelSpec spec = models.get(forced);
            if (spec == null) {
                throw new IllegalArgumentException("Missing avatar model for forced type: " + forced);
            }
            for (var type : PlayerModelType.values()) {
                models.put(type, spec);
            }
        }
        var shared = config.has("hands") ? config.getAsJsonObject("hands") : null;
        var visuals = new EnumMap<PlayerModelType, Visual>(PlayerModelType.class);
        models.forEach((type, spec) -> {
            Visual visual = visual(spec.model(), config, assets, spec.hands() == null ? shared : spec.hands());
            if (visual != null) {
                visuals.put(type, visual);
            }
        });
        if (visuals.isEmpty() && (config.has("model") || config.has("models"))) {
            throw new IllegalArgumentException("Avatar body is missing or has no faces");
        }
        return Map.copyOf(visuals);
    }

    static Visual visual(Identifier model, JsonObject config, Map<Identifier, ModelAsset> assets, JsonObject handSockets) {
        var body = assets.get(model);
        if (body == null || body.scene().nodes().stream().flatMap(node -> node.meshes().stream())
                .noneMatch(mesh -> body.scene().meshes().get(mesh).indices().length > 0)) {
            return null;
        }
        float yaw = config.has("yaw_offset") ? config.get("yaw_offset").getAsFloat() : 0.0F;
        double fade = config.has("fade_seconds") ? config.get("fade_seconds").getAsDouble() : 0.12;
        if (!Float.isFinite(yaw) || !Double.isFinite(fade) || fade < 0.0) {
            throw new IllegalArgumentException("Invalid avatar yaw or fade");
        }

        var actions = new EnumMap<Action, Sequence>(Action.class);
        for (Action action : Action.values()) {
            String name = action.name().toLowerCase(Locale.ROOT);
            if (body.scene().animations().containsKey(name)) {
                actions.put(action, new Sequence(name, action.loop, Playback.Sampling.INTERPOLATE));
            }
        }
        if (config.has("actions")) {
            config.getAsJsonObject("actions").asMap().forEach((name, value) -> {
                Action action = Action.valueOf(name.toUpperCase(Locale.ROOT));
                var settings = value.isJsonObject() ? value.getAsJsonObject() : null;
                String clip = settings == null ? value.getAsString() : settings.get("clip").getAsString();
                if (!body.scene().animations().containsKey(clip)) {
                    throw new IllegalArgumentException("Unknown avatar animation: " + clip);
                }
                var sampling = settings != null && settings.has("sampling")
                        ? Playback.Sampling.valueOf(settings.get("sampling").getAsString().toUpperCase(Locale.ROOT))
                        : Playback.Sampling.INTERPOLATE;
                actions.put(action, new Sequence(clip, action.loop, sampling));
            });
        }
        var hands = handSockets == null ? Map.<HumanoidArm, HandSockets.Socket>of() : HandSockets.bind(handSockets, body.scene());
        var fallback = actions.getOrDefault(Action.IDLE, new Sequence(body.animation(), true, Playback.Sampling.INTERPOLATE));
        return new Visual(model, body, Map.copyOf(actions), fallback, hands, yaw, fade);
    }

    private static ModelSpec spec(JsonElement value) {
        if (value.isJsonObject()) {
            var object = value.getAsJsonObject();
            var hands = object.has("hands") ? object.getAsJsonObject("hands") : null;
            return new ModelSpec(Identifier.parse(object.get("model").getAsString()), hands);
        }
        return new ModelSpec(Identifier.parse(value.getAsString()), null);
    }

    private static PlayerModelType force(JsonObject config) {
        if (!config.has("force")) {
            return null;
        }
        return switch (config.get("force").getAsString().toLowerCase(Locale.ROOT)) {
            case "auto" -> null;
            case "female" -> PlayerModelType.SLIM;
            case "male" -> PlayerModelType.WIDE;
            default -> throw new IllegalArgumentException("Unknown avatar force: " + config.get("force").getAsString());
        };
    }

    private static PlayerModelType type(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "slim" -> PlayerModelType.SLIM;
            case "wide", "default" -> PlayerModelType.WIDE;
            default -> throw new IllegalArgumentException("Unknown player model type: " + name);
        };
    }

    record Sequence(String clip, boolean loop, Playback.Sampling sampling) {
    }

    record Visual(Identifier model, ModelAsset body, Map<Action, Sequence> actions, Sequence fallback,
                  Map<HumanoidArm, HandSockets.Socket> hands, float yaw, double fade) {
        Sequence sequence(Action action) {
            Sequence result = actions.get(action);
            if (result == null && action == Action.RUN) {
                result = actions.get(Action.WALK);
            }
            return result == null ? fallback : result;
        }
    }

    private record ModelSpec(Identifier model, JsonObject hands) {
    }
}
