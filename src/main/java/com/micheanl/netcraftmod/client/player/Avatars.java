package com.micheanl.netcraftmod.client.player;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.Models;
import com.micheanl.netcraftmod.client.model.render.HeadTurn;
import com.micheanl.netcraftmod.client.model.render.Instance;
import com.micheanl.netcraftmod.client.model.render.Placement;
import com.micheanl.netcraftmod.client.model.scene.Playback;
import java.io.IOException;
import java.util.List;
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
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;

public final class Avatars extends SimplePreparableReloadListener<JsonObject> {
    private static final Identifier SETTINGS = Identifier.fromNamespaceAndPath(Netcraft.MODID, "avatars/player.json");
    private static final ContextKey<Boolean> BODY = new ContextKey<>(Identifier.fromNamespaceAndPath(Netcraft.MODID, "avatar_body"));

    private final Models models;
    private final Wardrobe wardrobe;
    private Map<PlayerModelType, AvatarConfig.Visual> visuals = Map.of();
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
        AvatarConfig.Visual visual = visual();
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
            AvatarConfig.Visual visual = visual(avatar.skin.model());
            if (visual == null || models.assets().get(visual.model()) != visual.body()) {
                return List.of();
            }
            Action action = AvatarAction.select(player, avatar, visual);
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

    private AvatarConfig.Visual visual() {
        AvatarConfig.Visual wide = visuals.get(PlayerModelType.WIDE);
        return wide != null ? wide : visuals.isEmpty() ? null : visuals.values().iterator().next();
    }

    private AvatarConfig.Visual visual(PlayerModelType type) {
        AvatarConfig.Visual visual = visuals.get(type);
        return visual != null ? visual : visual();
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
            visuals = AvatarConfig.bind(config, models.assets());
        } catch (RuntimeException error) {
            Netcraft.LOGGER.error("Could not configure player avatar {}", SETTINGS, error);
        }
    }

    private record State(LocalPlayer player, AvatarConfig.Visual visual, Motion motion) {
    }

    private record Control(LocalPlayer player, ClientLevel level, Motion.Request request) {
    }
}
