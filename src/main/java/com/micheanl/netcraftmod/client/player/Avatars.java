package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Models;
import com.micheanl.netcraftmod.client.model.render.HeadTurn;
import com.micheanl.netcraftmod.client.model.render.Instance;
import com.micheanl.netcraftmod.client.model.render.Placement;
import com.micheanl.netcraftmod.client.model.scene.Playback;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;

public final class Avatars extends SimplePreparableReloadListener<JsonObject> {
    private static final Identifier SETTINGS = Identifier.fromNamespaceAndPath(Netcraft.MODID, "avatars/player.json");
    private static final Identifier DEFAULT_MODEL = Identifier.fromNamespaceAndPath(Netcraft.MODID, "player/body");
    private static final ContextKey<Boolean> BODY = new ContextKey<>(Identifier.fromNamespaceAndPath(Netcraft.MODID, "avatar_body"));

    private final Models models;
    private final Wardrobe wardrobe;
    private Map<PlayerModelType, Visual> visuals = Map.of();
    private ClientLevel level;
    private State state;
    private Control control;

    public Avatars(Models models, Wardrobe wardrobe) {
        this.models = models;
        this.wardrobe = wardrobe;
    }

    public static boolean replacesBody(LivingEntityRenderState state) {
        return state instanceof AvatarRenderState && Boolean.TRUE.equals(state.getRenderData(BODY));
    }

    public synchronized boolean setPlayback(LocalPlayer player, String clip, Playback playback) {
        Objects.requireNonNull(playback, "playback");
        Visual visual = visual();
        if (player == null || player != localPlayer() || !(player.level() instanceof ClientLevel world)
                || visual == null || models.assets().get(visual.model()) != visual.body()) {
            return false;
        }
        String selected = clip == null ? visual.sequence(Action.IDLE).clip() : clip;
        if (selected != null && !visual.body().scene().animations().containsKey(selected)) {
            return false;
        }
        control = new Control(player, world, new Motion.Request(selected, playback));
        return true;
    }

    public synchronized boolean resumePlayback(LocalPlayer player) {
        if (control == null || player != control.player()) {
            return false;
        }
        control = null;
        return true;
    }

    public synchronized List<Placement.Entry> extract(ExtractLevelRenderStateEvent event, Map<UUID, Instance> existing) {
        ClientLevel world = event.getLevel();
        if (world != level) {
            state = null;
            level = world;
        }
        LocalPlayer player = localPlayer();
        if (control != null && (control.player() != player || control.level() != world)) {
            control = null;
        }
        if (player == null || player.level() != world || visuals.isEmpty() || existing.containsKey(player.getUUID())) {
            return List.of();
        }

        for (var renderState : event.getRenderState().entityRenderStates) {
            if (!(renderState instanceof AvatarRenderState avatar) || avatar.id != player.getId() || avatar.isInvisible
                    || avatar.isSpectator || avatar.isUpsideDown || avatar.appearsGlowing() || avatar.isAutoSpinAttack) {
                continue;
            }
            Visual visual = visual(avatar.skin.model());
            if (visual == null || models.assets().get(visual.model()) != visual.body()) {
                return List.of();
            }
            Action action = action(player, avatar);
            if (control == null && action.replacesPose() && !visual.actions().containsKey(action)) {
                continue;
            }

            double seconds = (player.tickCount + (double) avatar.partialTick) / 20.0;
            if (state == null || state.player() != player || state.visual() != visual) {
                state = new State(player, visual, new Motion(visual));
            }
            var motion = state.motion().sample(action, player.getCurrentSwing(), player.hurtTime, seconds,
                    control == null ? null : control.request());
            Vec3 position = new Vec3(avatar.x, avatar.y, avatar.z);
            if (avatar.passengerOffset != null) {
                position = position.add(avatar.passengerOffset);
            }
            var instance = new Instance(visual.model(), position, visual.yaw() - avatar.bodyRot, avatar.scale,
                    motion.clip(), motion.playback(), motion.transition());
            var assembly = wardrobe.assembly(player, visual.model(), visual.body());
            var transforms = Hands.extract(avatar, visual.body(), instance, seconds, visual.hands());
            HeadTurn head = action.replacesPose() ? null : new HeadTurn(avatar.yRot, avatar.xRot);
            avatar.setRenderData(BODY, true);
            return List.of(new Placement.Entry(player.getUUID(), instance, visual.body(), seconds, avatar.lightCoords,
                    assembly, transforms, head));
        }
        return List.of();
    }

    public synchronized void clear() {
        state = null;
        control = null;
        level = null;
    }

    private LocalPlayer localPlayer() {
        var minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.player;
    }

    private Visual visual() {
        Visual wide = visuals.get(PlayerModelType.WIDE);
        return wide != null ? wide : visuals.isEmpty() ? null : visuals.values().iterator().next();
    }

    private Visual visual(PlayerModelType type) {
        Visual visual = visuals.get(type);
        return visual != null ? visual : visual();
    }

    private Action action(LocalPlayer player, AvatarRenderState state) {
        if (state.deathTime > 0.0F) {
            return Action.DEATH;
        }
        if (state.hasPose(Pose.SLEEPING)) {
            return Action.SLEEP;
        }
        if (state.isFallFlying) {
            return Action.GLIDE;
        }
        if (state.isVisuallySwimming) {
            return Action.SWIM;
        }
        if (state.isPassenger) {
            return Action.RIDE;
        }
        if (state.isUsingItem && visual().actions().containsKey(Action.USE)) {
            return Action.USE;
        }
        if (player.onClimbable() && visual().actions().containsKey(Action.CLIMB)) {
            return Action.CLIMB;
        }
        if (!player.onGround() && !state.isInWater && !player.getAbilities().flying) {
            return player.getDeltaMovement().y > 0.0 ? Action.JUMP : Action.FALL;
        }
        if (state.isCrouching && visual().actions().containsKey(Action.CROUCH)) {
            return Action.CROUCH;
        }
        if (state.walkAnimationSpeed > 0.035F) {
            return player.isSprinting() ? Action.RUN : Action.WALK;
        }
        return Action.IDLE;
    }

    @Override
    protected JsonObject prepare(ResourceManager resources, ProfilerFiller profiler) {
        var config = resources.getResource(SETTINGS);
        if (config.isPresent()) {
            try (var reader = config.get().openAsReader()) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            } catch (IOException | RuntimeException error) {
                Netcraft.LOGGER.error("Could not load avatar settings {}", SETTINGS, error);
                return null;
            }
        }
        return new JsonObject();
    }

    @Override
    protected synchronized void apply(JsonObject config, ResourceManager resources, ProfilerFiller profiler) {
        state = null;
        control = null;
        visuals = Map.of();
        if (config == null) {
            return;
        }
        try {
            visuals = bind(config, models.assets());
        } catch (RuntimeException error) {
            Netcraft.LOGGER.error("Could not configure player avatar {}", SETTINGS, error);
        }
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
        var hands = handSockets == null ? Map.<HumanoidArm, Hands.Socket>of() : Hands.bind(handSockets, body.scene());
        var fallback = actions.getOrDefault(Action.IDLE, new Sequence(body.animation(), true, Playback.Sampling.INTERPOLATE));
        return new Visual(model, body, Map.copyOf(actions), fallback, hands, yaw, fade);
    }

    record Sequence(String clip, boolean loop, Playback.Sampling sampling) {
    }

    record Visual(Identifier model, ModelAsset body, Map<Action, Sequence> actions, Sequence fallback,
                  Map<HumanoidArm, Hands.Socket> hands, float yaw, double fade) {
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

    private record State(LocalPlayer player, Visual visual, Motion motion) {
    }

    private record Control(LocalPlayer player, ClientLevel level, Motion.Request request) {
    }
}
