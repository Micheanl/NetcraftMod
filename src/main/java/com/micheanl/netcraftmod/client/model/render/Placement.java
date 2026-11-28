package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Models;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.LightLayer;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Matrix4f;

public final class Placement {
    static final ContextKey<Frame> KEY = new ContextKey<>(Identifier.fromNamespaceAndPath(Netcraft.MODID, "x_models"));
    private final Models models;
    private final Instances instances;
    private final Assembler assembler;
    private final Source source;

    public Placement(Models models, Instances instances) {
        this(models, instances, (level, id, model, asset) -> Assembly.EMPTY);
    }

    public Placement(Models models, Instances instances, Assembler assembler) {
        this(models, instances, assembler, (event, existing) -> List.of());
    }

    public Placement(Models models, Instances instances, Assembler assembler, Source source) {
        this.models = models;
        this.instances = instances;
        this.assembler = assembler;
        this.source = source;
    }

    public void extract(ExtractLevelRenderStateEvent event) {
        var state = event.getRenderState();
        double seconds = (state.gameTime + (double) state.worldPartialTicks) / 20.0;
        var available = models.assets();
        var visible = new ArrayList<Entry>();
        var existing = instances.snapshot(event.getLevel(), seconds);
        existing.forEach((id, instance) -> {
            ModelAsset asset = available.get(instance.model());
            if (asset != null) {
                BlockPos position = BlockPos.containing(instance.position());
                int sky = event.getLevel().getBrightness(LightLayer.SKY, position);
                int block = event.getLevel().getBrightness(LightLayer.BLOCK, position);
                int lightCoords = LightCoordsUtil.pack(block, sky);
                Assembly assembly = assembler.assemble(event.getLevel(), id, instance.model(), asset);
                visible.add(new Entry(id, instance, asset, seconds, lightCoords, assembly));
            }
        });
        visible.addAll(source.extract(event, existing));
        state.setRenderData(KEY, new Frame(available, List.copyOf(visible)));
    }

    record Frame(Map<Identifier, ModelAsset> assets, List<Entry> placements) {
    }

    public record Entry(UUID id, Instance instance, ModelAsset asset, double seconds, int lightCoords, Assembly assembly,
                        Matrix4f[] transforms, HeadTurn head) {
        Entry(UUID id, Instance instance, ModelAsset asset, double seconds, int lightCoords) {
            this(id, instance, asset, seconds, lightCoords, Assembly.EMPTY);
        }

        public Entry(UUID id, Instance instance, ModelAsset asset, double seconds, int lightCoords, Assembly assembly) {
            this(id, instance, asset, seconds, lightCoords, assembly, null);
        }

        public Entry(UUID id, Instance instance, ModelAsset asset, double seconds, int lightCoords, Assembly assembly,
                     Matrix4f[] transforms) {
            this(id, instance, asset, seconds, lightCoords, assembly, transforms, null);
        }
    }

    @FunctionalInterface
    public interface Assembler {
        Assembly assemble(ClientLevel level, UUID id, Identifier model, ModelAsset asset);
    }

    @FunctionalInterface
    public interface Source {
        List<Entry> extract(ExtractLevelRenderStateEvent event, Map<UUID, Instance> existing);
    }
}
