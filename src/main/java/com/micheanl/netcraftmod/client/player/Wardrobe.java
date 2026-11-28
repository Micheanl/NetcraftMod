package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.Image;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Models;
import com.micheanl.netcraftmod.client.model.asset.Surface;
import com.micheanl.netcraftmod.client.model.asset.TextureResolver;
import com.micheanl.netcraftmod.client.model.render.Assembly;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;

public final class Wardrobe extends SimplePreparableReloadListener<Map<Identifier, Wardrobe.Definition>> {
    private static final FileToIdConverter SOURCES = new FileToIdConverter("players", ".json");
    private final Models models;
    private final Skins skins = new Skins();
    private final Parts parts = new Parts();
    private final Map<UUID, Selection> selections = new HashMap<>();
    private Map<Identifier, Profile> profiles = Map.of();

    public Wardrobe(Models models) {
        this.models = models;
    }

    public synchronized boolean set(Player player, Identifier model, Appearance appearance) {
        Objects.requireNonNull(appearance, "appearance");
        if (!(player.level() instanceof ClientLevel)) {
            return false;
        }
        Profile profile = profiles.get(model);
        if (profile == null || !profile.accepts(appearance)) {
            return false;
        }
        selections.put(player.getUUID(), new Selection(model, appearance, profile.body(), profile.assemble(appearance)));
        return true;
    }

    public Assembly assembly(ClientLevel world, UUID id, Identifier model, ModelAsset body) {
        Player player = world.getPlayerByUUID(id);
        return player == null ? Assembly.EMPTY : assembly(player, model, body);
    }

    synchronized Assembly assembly(Player player, Identifier model, ModelAsset body) {
        Selection selection = selections.get(player.getUUID());
        if (selection != null && selection.body() == body && selection.model().equals(model)) {
            return selection.assembly();
        }
        Profile profile = profiles.get(model);
        return profile != null && profile.body() == body ? profile.defaults() : Assembly.EMPTY;
    }

    public synchronized void clear() {
        selections.clear();
    }

    @Override
    protected Map<Identifier, Definition> prepare(ResourceManager resources, ProfilerFiller profiler) {
        var definitions = new HashMap<Identifier, Definition>();
        var textures = new TextureResolver(resources);
        SOURCES.listMatchingResources(resources).forEach((path, resource) -> {
            Identifier id = SOURCES.fileToId(path);
            try (var reader = resource.openAsReader()) {
                var config = JsonParser.parseReader(reader).getAsJsonObject();
                definitions.put(id, new Definition(skins.read(id, section(config, "skins"), textures),
                        section(config, "head"), section(config, "hair"), section(config, "fashion"), defaults(config, id)));
            } catch (IOException | RuntimeException | LinkageError error) {
                Netcraft.LOGGER.error("Could not load player appearance {}", id, error);
            }
        });
        return definitions;
    }

    @Override
    protected synchronized void apply(Map<Identifier, Definition> prepared, ResourceManager resources, ProfilerFiller profiler) {
        var assets = models.assets();
        var loaded = new HashMap<Identifier, Profile>();
        prepared.forEach((id, definition) -> {
            var body = assets.get(id);
            if (body == null) {
                Netcraft.LOGGER.error("Missing body model for player appearance {}", id);
                return;
            }
            var profile = new Profile(body, skins.bind(id, body, definition.skins()),
                    parts.load(id, "head", body.scene(), definition.head(), assets),
                    parts.load(id, "hair", body.scene(), definition.hair(), assets),
                    parts.load(id, "fashion", body.scene(), definition.fashion(), assets), Assembly.EMPTY);
            if (!profile.accepts(definition.defaults())) {
                Netcraft.LOGGER.warn("Default appearance of {} references unavailable options", id);
            } else if (!definition.defaults().equals(Appearance.EMPTY)) {
                profile = profile.withDefaults(definition.defaults());
            }
            loaded.put(id, profile);
        });
        profiles = loaded;
        selections.replaceAll((id, selection) -> {
            Profile profile = profiles.get(selection.model());
            return new Selection(selection.model(), selection.appearance(), profile == null ? null : profile.body(),
                    profile == null ? Assembly.EMPTY : profile.assemble(selection.appearance()));
        });
    }

    private JsonObject section(JsonObject config, String name) {
        return config.has(name) ? config.getAsJsonObject(name) : new JsonObject();
    }

    private Appearance defaults(JsonObject config, Identifier id) {
        if (!config.has("default")) {
            return Appearance.EMPTY;
        }
        try {
            var selection = config.getAsJsonObject("default");
            var skin = selection.get("skin");
            return new Appearance(skin == null || skin.isJsonNull() ? null : skin.getAsString(),
                    slots(section(selection, "hair")), slots(section(selection, "fashion")));
        } catch (RuntimeException error) {
            Netcraft.LOGGER.error("Could not configure default appearance of {}", id, error);
            return Appearance.EMPTY;
        }
    }

    private Map<String, String> slots(JsonObject values) {
        var slots = new HashMap<String, String>();
        values.asMap().forEach((slot, option) -> slots.put(slot, option.getAsString()));
        return slots;
    }

    record Definition(Map<String, Map<String, Image>> skins, JsonObject head, JsonObject hair, JsonObject fashion,
                      Appearance defaults) {
    }

    private record Selection(Identifier model, Appearance appearance, ModelAsset body, Assembly assembly) {
    }

    private record Profile(ModelAsset body, Map<String, List<Surface>> skins, Map<String, Assembly.Part> head,
                           Map<String, Assembly.Part> hair, Map<String, Assembly.Part> fashion, Assembly defaults) {
        boolean accepts(Appearance appearance) {
            return (appearance.skin() == null || skins.containsKey(appearance.skin()))
                    && hair.keySet().containsAll(appearance.hair().values())
                    && fashion.keySet().containsAll(appearance.fashion().values());
        }

        Assembly assemble(Appearance appearance) {
            var parts = new HashMap<String, Assembly.Part>();
            head.forEach((name, part) -> parts.put("head/" + name, part));
            collect(parts, "hair/", hair, appearance.hair());
            collect(parts, "fashion/", fashion, appearance.fashion());
            return new Assembly(appearance.skin() == null ? null : skins.get(appearance.skin()), parts);
        }

        Profile withDefaults(Appearance appearance) {
            return new Profile(body, skins, head, hair, fashion, assemble(appearance));
        }

        private void collect(Map<String, Assembly.Part> resolved, String category, Map<String, Assembly.Part> options,
                             Map<String, String> choices) {
            choices.forEach((slot, name) -> {
                var part = options.get(name);
                if (part != null) {
                    resolved.put(category + slot, part);
                }
            });
        }
    }
}
