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
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.LightLayer;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;

public final class Placement {
    static final ContextKey<Frame> KEY = new ContextKey<>(Identifier.fromNamespaceAndPath(Netcraft.MODID, "x_models"));
    private final Models models;
    private final Instances instances;
    private final Assembler assembler;

    public Placement(Models models, Instances instances) {
        this(models, instances, (level, id, model, asset) -> Assembly.EMPTY);
    }

    public Placement(Models models, Instances instances, Assembler assembler) {
        this.models = models;
        this.instances = instances;
        this.assembler = assembler;
    }

    public void extract(ExtractLevelRenderStateEvent event) {
        var state = event.getRenderState();
        double seconds = (state.gameTime + (double) state.worldPartialTicks) / 20.0;
        var available = models.assets();
        var visible = new ArrayList<Entry>();
        instances.snapshot(event.getLevel(), seconds).forEach((id, instance) -> {
            ModelAsset asset = available.get(instance.model());
            if (asset != null) {
                BlockPos position = BlockPos.containing(instance.position());
                int sky = event.getLevel().getBrightness(LightLayer.SKY, position);
                int block = event.getLevel().getBrightness(LightLayer.BLOCK, position);
                float light = (float) Math.max(0.18, Math.max(sky, block) / 15.0);
                Assembly assembly = assembler.assemble(event.getLevel(), id, instance.model(), asset);
                visible.add(new Entry(id, instance, asset, seconds, light, assembly));
            }
        });
        state.setRenderData(KEY, new Frame(available, List.copyOf(visible)));
    }

    record Frame(Map<Identifier, ModelAsset> assets, List<Entry> placements) {
    }

    record Entry(UUID id, Instance instance, ModelAsset asset, double seconds, float light, Assembly assembly) {
        Entry(UUID id, Instance instance, ModelAsset asset, double seconds, float light) {
            this(id, instance, asset, seconds, light, Assembly.EMPTY);
        }
    }

    @FunctionalInterface
    public interface Assembler {
        Assembly assemble(ClientLevel level, UUID id, Identifier model, ModelAsset asset);
    }
}
