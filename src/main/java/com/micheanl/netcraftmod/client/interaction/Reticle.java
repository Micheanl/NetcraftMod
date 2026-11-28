package com.micheanl.netcraftmod.client.interaction;

import com.micheanl.netcraftmod.Netcraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class Reticle {
    private static final int SIZE = 32;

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
        var raw = minecraft.getCameraEntity() == minecraft.player ? Targeting.hovered() : null;
        CursorSprite cursor = select(minecraft, hit, raw);

        float x = (float) (graphics.guiWidth() * position.x());
        float y = (float) (graphics.guiHeight() * position.y());
        float scale = 1.0F / Math.max(1, minecraft.getWindow().getGuiScale());

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, cursor.sprite(), -cursor.hotspotX(), -cursor.hotspotY(),
                SIZE, SIZE, 0xFFFFFFFF);
        pose.popMatrix();
        event.setCanceled(true);
    }

    private static CursorSprite select(Minecraft minecraft, HitResult hit, HitResult raw) {
        var player = minecraft.player;
        if (player == null) {
            return sprite("cursor", 6, 4);
        }
        if (minecraft.gameMode != null && minecraft.gameMode.isDestroying()) {
            return sprite("hand", 6, 2);
        }
        if (player.isUsingItem() || minecraft.options.keyUse.isDown()) {
            return sprite("hand", 6, 2);
        }
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            if (hit.getType() == HitResult.Type.ENTITY) {
                return sprite("link", 6, 3);
            }
            if (hit instanceof BlockHitResult block && minecraft.level != null
                    && minecraft.level.getBlockEntity(block.getBlockPos()) != null) {
                return sprite("hand", 6, 2);
            }
            return sprite("plus", 3, 0);
        }
        if (raw != null && raw.getType() != HitResult.Type.MISS) {
            return sprite("forbidden", 6, 4);
        }
        return sprite("cursor", 6, 4);
    }

    private static CursorSprite sprite(String name, int hotspotX, int hotspotY) {
        return new CursorSprite(Identifier.fromNamespaceAndPath(Netcraft.MODID, "hud/cursor/" + name),
                hotspotX, hotspotY);
    }

    private record CursorSprite(Identifier sprite, int hotspotX, int hotspotY) {
    }
}
