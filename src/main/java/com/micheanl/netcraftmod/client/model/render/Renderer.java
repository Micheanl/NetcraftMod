package com.micheanl.netcraftmod.client.model.render;

import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.neoforged.neoforge.client.event.PrepareRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class Renderer implements AutoCloseable {
    private final Preparation preparation = new Preparation();
    private LevelRenderState frame;

    public void prepare(PrepareRenderBuffersEvent event) {
        frame = preparation.prepare(event);
    }

    public void solid(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        if (event.getLevelRenderState() == frame) {
            preparation.draw(event.getRenderPass(), true, null);
        }
    }

    public void translucent(RenderLevelStageEvent.AfterTranslucentFeatures event) {
        if (event.getLevelRenderState() == frame) {
            preparation.draw(event.getRenderPass(), false, null);
        }
    }

    public void oit(RenderLevelStageEvent.OitTranslucent event) {
        if (event.getLevelRenderState() == frame) {
            preparation.draw(event.getRenderPass(), false, event.getOitStage());
        }
    }

    @Override
    public void close() {
        preparation.close();
        frame = null;
    }
}
