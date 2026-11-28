package com.micheanl.netcraftmod.client.interaction;

import com.micheanl.netcraftmod.Netcraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class Reticle {
    private static final Identifier POINTER = Identifier.fromNamespaceAndPath(Netcraft.MODID, "hud/pointer");
    private static final int IDLE = 0xfff4f4f4;
    private static final int BLOCK = 0xffd4f0e7;
    private static final int ENTITY = 0xfff4e3cb;

    private long drawnAt;
    private float blockFocus;
    private float entityFocus;

    public void extract(RenderGuiLayerEvent.Pre event) {
        if (!VanillaGuiLayers.CROSSHAIR.equals(event.getName())) {
            return;
        }
        var minecraft = Minecraft.getInstance();
        if (!Cursor.accepts(minecraft)) {
            return;
        }

        var graphics = event.getGuiGraphics();
        var position = Cursor.position();
        var hit = minecraft.getCameraEntity() == minecraft.player ? minecraft.hitResult : null;
        update(hit == null ? HitResult.Type.MISS : hit.getType(), Util.getNanos());
        int accent = ARGB.srgbLerp(entityFocus, ARGB.srgbLerp(blockFocus, IDLE, BLOCK), ENTITY);

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) (graphics.guiWidth() * position.x()), (float) (graphics.guiHeight() * position.y()));
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, POINTER, -2, -2, 14, 16, accent);
        pose.popMatrix();
        event.setCanceled(true);
    }

    private void update(HitResult.Type type, long now) {
        float progress = drawnAt == 0 ? 1.0F : (float) -Math.expm1(-(now - drawnAt) / 80_000_000.0);
        drawnAt = now;
        blockFocus += ((type == HitResult.Type.BLOCK ? 1.0F : 0.0F) - blockFocus) * progress;
        entityFocus += ((type == HitResult.Type.ENTITY ? 1.0F : 0.0F) - entityFocus) * progress;
    }
}
