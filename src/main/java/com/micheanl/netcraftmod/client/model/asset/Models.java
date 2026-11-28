package com.micheanl.netcraftmod.client.model.asset;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.assimp.DirectXImporter;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class Models extends SimplePreparableReloadListener<Map<Identifier, ModelAsset>> {
    private static final FileToIdConverter SOURCES = new FileToIdConverter("models/x", ".x");
    private final DirectXImporter importer = new DirectXImporter();
    private final MaterialResolver materialResolver = new MaterialResolver();
    private final Clips clips = new Clips();
    private final Components components = new Components();
    private volatile Map<Identifier, ModelAsset> assets = Map.of();

    public Map<Identifier, ModelAsset> assets() {
        return assets;
    }

    @Override
    protected Map<Identifier, ModelAsset> prepare(ResourceManager resources, ProfilerFiller profiler) {
        var definitions = new HashMap<Identifier, Definition>();
        var textures = new TextureResolver(resources);
        SOURCES.listMatchingResources(resources).forEach((path, file) -> {
            Identifier id = SOURCES.fileToId(path);
            try {
                definitions.put(id, load(resources, textures, path, file));
            } catch (IOException | RuntimeException | LinkageError error) {
                Netcraft.LOGGER.error("Could not load DirectX model {}", id, error);
            }
        });
        var sources = new HashMap<Identifier, Scene>();
        definitions.forEach((id, definition) -> sources.put(id, definition.scene()));
        var bundles = new HashSet<Identifier>();
        definitions.values().forEach(definition -> {
            if (definition.animations() != null) {
                bundles.add(definition.animations());
            }
        });
        bundles.forEach(bundle -> {
            try (var input = resources.open(bundle)) {
                sources.putAll(AnimationBundle.read(input, bundle));
            } catch (IOException | RuntimeException | LinkageError error) {
                Netcraft.LOGGER.error("Could not load animation bundle {}", bundle, error);
            }
        });
        var loaded = new HashMap<Identifier, ModelAsset>();
        definitions.forEach((id, definition) -> {
            try {
                Scene scene = clips.add(definition.scene(), definition.clips(), sources);
                String animation = definition.animation();
                if (animation != null && !scene.animations().containsKey(animation)) {
                    throw new IllegalArgumentException("Unknown animation " + animation);
                }
                loaded.put(id, new ModelAsset(scene, definition.surfaces(), animation, definition.scale()));
            } catch (RuntimeException error) {
                Netcraft.LOGGER.error("Could not configure DirectX model {}", id, error);
            }
        });
        var standalone = Map.copyOf(loaded);
        definitions.forEach((id, definition) -> {
            ModelAsset body = standalone.get(id);
            if (body == null || definition.components().isEmpty()) {
                return;
            }
            try {
                loaded.put(id, components.add(id, body, definition.components(), standalone));
            } catch (RuntimeException error) {
                loaded.remove(id);
                Netcraft.LOGGER.error("Could not assemble DirectX model {}", id, error);
            }
        });
        return Map.copyOf(loaded);
    }

    @Override
    protected void apply(Map<Identifier, ModelAsset> prepared, ResourceManager resources, ProfilerFiller profiler) {
        assets = prepared;
    }

    private Definition load(ResourceManager resources, TextureResolver textures, Identifier path, Resource file) throws IOException {
        Identifier settings = path.withPath(path.getPath().substring(0, path.getPath().length() - 2) + ".json");
        JsonObject config = new JsonObject();
        var resource = resources.getResource(settings);
        if (resource.isPresent()) {
            try (var reader = resource.get().openAsReader()) {
                config = JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
        var parts = new LinkedHashMap<String, Identifier>();
        if (config.has("components")) {
            config.getAsJsonObject("components").asMap().forEach((slot, asset) -> parts.put(slot, Identifier.parse(asset.getAsString())));
        }
        Scene scene;
        try (var input = file.open()) {
            scene = importer.read(input, !parts.isEmpty());
        }
        if (!scene.unresolvedNodes().isEmpty()) {
            Netcraft.LOGGER.warn("DirectX model {} has absent or ambiguous animation nodes: {}", path, scene.unresolvedNodes());
        }
        var overrides = config.has("materials") ? config.getAsJsonObject("materials") : new JsonObject();
        var materialKeys = new HashSet<String>();
        boolean[] vertexAlpha = vertexAlpha(scene);
        var surfaces = new ArrayList<Surface>();
        for (int i = 0; i < scene.materials().size(); i++) {
            var material = scene.materials().get(i);
            String index = Integer.toString(i);
            materialKeys.add(index);
            materialKeys.add(material.name());
            String key = overrides.has(index) ? index : material.name();
            var override = overrides.getAsJsonObject(key);
            surfaces.add(materialResolver.resolve(material, override == null ? new JsonObject() : override, path, textures, vertexAlpha[i]));
        }
        for (String key : overrides.keySet()) {
            if (!materialKeys.contains(key)) {
                throw new IOException("Unknown material override " + key);
            }
        }
        String animation = config.has("animation") ? config.get("animation").getAsString() : null;
        double scale = config.has("scale") ? config.get("scale").getAsDouble() : 1.0;
        if (!Double.isFinite(scale) || scale <= 0.0 || scale > Float.MAX_VALUE) {
            throw new IOException("Scale must be finite and positive");
        }
        JsonObject ranges = config.has("clips") ? config.getAsJsonObject("clips") : new JsonObject();
        Identifier animations = config.has("animations") ? Identifier.parse(config.get("animations").getAsString()) : null;
        return new Definition(scene, surfaces, animation, scale, ranges, parts, animations);
    }

    private boolean[] vertexAlpha(Scene scene) {
        boolean[] result = new boolean[scene.materials().size()];
        for (var mesh : scene.meshes()) {
            float[] colors = mesh.colors();
            for (int i = 3; !result[mesh.material()] && i < colors.length; i += 4) {
                result[mesh.material()] = colors[i] < 1.0F;
            }
        }
        return result;
    }

    private record Definition(Scene scene, List<Surface> surfaces, String animation, double scale, JsonObject clips,
                              Map<String, Identifier> components, Identifier animations) {
    }
}
