package com.micheanl.netcraftmod.client.model.asset;

import com.google.gson.JsonObject;
import com.micheanl.netcraftmod.client.model.scene.Material;
import java.io.IOException;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

final class MaterialResolver {
    Surface resolve(Material base, JsonObject config, Identifier model, TextureResolver textures, boolean vertexAlpha) throws IOException {
        Vector4f color = new Vector4f(base.color());
        if (config.has("color")) {
            var values = config.getAsJsonArray("color");
            if (values.size() != 4) {
                throw new IllegalArgumentException("Material color requires four RGBA components");
            }
            for (int i = 0; i < 4; i++) {
                color.setComponent(i, unit(values.get(i).getAsFloat(), "color"));
            }
        }
        if (config.has("opacity")) {
            color.w = unit(config.get("opacity").getAsFloat(), "opacity");
        }
        Image texture = texture(textures, model, config, "texture", base.texture());
        Image opacity = texture(textures, model, config, "opacity_texture", base.opacityTexture());
        int channel = switch (text(config, "opacity_channel", "red")) {
            case "red" -> 0;
            case "green" -> 1;
            case "blue" -> 2;
            case "alpha" -> 3;
            default -> throw new IllegalArgumentException("Unknown opacity_channel");
        };
        Surface.AlphaMode alpha = switch (text(config, "alpha", "auto").toLowerCase(Locale.ROOT)) {
            case "auto" -> automatic(color.w, texture, opacity, channel, vertexAlpha);
            case "opaque" -> Surface.AlphaMode.OPAQUE;
            case "cutout" -> Surface.AlphaMode.CUTOUT;
            case "blend" -> Surface.AlphaMode.BLEND;
            default -> throw new IllegalArgumentException("Unknown alpha mode");
        };
        float cutoff = config.has("cutoff") ? unit(config.get("cutoff").getAsFloat(), "cutoff") : 0.5F;
        boolean doubleSided = config.has("double_sided") ? config.get("double_sided").getAsBoolean() : base.doubleSided();
        float shininess = config.has("shininess") ? config.get("shininess").getAsFloat() : base.shininess();
        if (!Float.isFinite(shininess) || shininess < 0.0F) {
            throw new IllegalArgumentException("Shininess must be finite and nonnegative");
        }
        return new Surface(color, rgb(config, "emissive", base.emissive()), rgb(config, "specular", base.specular()),
                shininess, texture, opacity, channel, alpha, cutoff, doubleSided);
    }

    private Vector3fc rgb(JsonObject config, String key, Vector3fc fallback) {
        if (!config.has(key)) {
            return fallback;
        }
        var value = config.getAsJsonArray(key);
        if (value.size() != 3) {
            throw new IllegalArgumentException(key + " requires three RGB components");
        }
        return new Vector3f(unit(value.get(0).getAsFloat(), key), unit(value.get(1).getAsFloat(), key),
                unit(value.get(2).getAsFloat(), key));
    }

    private Image texture(TextureResolver textures, Identifier model, JsonObject config, String key, String fallback) throws IOException {
        return textures.read(model, text(config, key, fallback), config.has(key));
    }

    private String text(JsonObject config, String key, String fallback) {
        if (!config.has(key)) {
            return fallback;
        }
        return config.get(key).isJsonNull() ? null : config.get(key).getAsString();
    }

    private float unit(float value, String field) {
        if (!Float.isFinite(value) || value < 0.0F || value > 1.0F) {
            throw new IllegalArgumentException(field + " must be in [0, 1]");
        }
        return value;
    }

    private Surface.AlphaMode automatic(float alpha, Image diffuse, Image opacity, int channel, boolean vertexAlpha) {
        if (alpha < 1.0F || vertexAlpha) {
            return Surface.AlphaMode.BLEND;
        }
        return max(scan(diffuse, 3), scan(opacity, channel));
    }

    private Surface.AlphaMode max(Surface.AlphaMode first, Surface.AlphaMode second) {
        return first.ordinal() >= second.ordinal() ? first : second;
    }

    private Surface.AlphaMode scan(Image image, int channel) {
        boolean transparent = false;
        byte[] pixels = image.rgba();
        for (int i = channel; i < pixels.length; i += 4) {
            int value = Byte.toUnsignedInt(pixels[i]);
            if (value > 0 && value < 255) {
                return Surface.AlphaMode.BLEND;
            }
            transparent |= value == 0;
        }
        return transparent ? Surface.AlphaMode.CUTOUT : Surface.AlphaMode.OPAQUE;
    }
}
