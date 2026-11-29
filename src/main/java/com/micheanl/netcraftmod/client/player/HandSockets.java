package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

final class HandSockets {
    private HandSockets() {
    }

    static Map<HumanoidArm, Socket> bind(JsonObject config, Scene scene) {
        var sockets = new EnumMap<HumanoidArm, Socket>(HumanoidArm.class);
        config.asMap().forEach((name, definition) -> {
            var arm = HumanoidArm.valueOf(name.toUpperCase(Locale.ROOT));
            if (sockets.putIfAbsent(arm, socket(scene, definition)) != null) {
                throw new IllegalArgumentException("Duplicate hand socket: " + name);
            }
        });
        return Map.copyOf(sockets);
    }

    private static Socket socket(Scene scene, JsonElement definition) {
        var config = definition.isJsonObject() ? definition.getAsJsonObject() : new JsonObject();
        String name = definition.isJsonObject() ? config.get("node").getAsString() : definition.getAsString();
        int index = -1;
        for (int i = 0; i < scene.nodes().size(); i++) {
            if (scene.nodes().get(i).name().equals(name)) {
                if (index >= 0) {
                    throw new IllegalArgumentException("Ambiguous hand node: " + name);
                }
                index = i;
            }
        }
        if (index < 0) {
            throw new IllegalArgumentException("Unknown hand node: " + name);
        }

        float scale = config.has("scale") ? config.get("scale").getAsFloat() : 1.0F;
        if (!Float.isFinite(scale) || scale <= 0.0F) {
            throw new IllegalArgumentException("Hand item scale must be finite and positive");
        }
        var offset = vector(config, "offset");
        var rotation = vector(config, "rotation").mul((float) (Math.PI / 180.0));
        var transform = new Matrix4f().translation(offset).rotateXYZ(rotation.x, rotation.y, rotation.z).scale(scale);
        return new Socket(index, transform);
    }

    private static Vector3f vector(JsonObject config, String key) {
        if (!config.has(key)) {
            return new Vector3f();
        }
        var values = config.getAsJsonArray(key);
        if (values.size() != 3) {
            throw new IllegalArgumentException(key + " requires three components");
        }
        var result = new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
        if (!result.isFinite()) {
            throw new IllegalArgumentException(key + " components must be finite");
        }
        return result;
    }

    record Socket(int node, Matrix4fc transform) {
    }
}
