package com.micheanl.netcraftmod.client.interaction;

import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.gui.Backpack;
import com.micheanl.netcraftmod.client.gui.Conversation;
import com.micheanl.netcraftmod.client.gui.Hud;
import com.micheanl.netcraftmod.mixin.gui.Pointer;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLPixels;
import org.lwjgl.sdl.SDLSurface;

public final class Reticle {
    private static final int SIZE = 32;
    private static final CursorSprite CURSOR = sprite("cursor", 6, 4);
    private static final CursorSprite HAND = sprite("hand", 6, 2);
    private static final CursorSprite LINK = sprite("link", 6, 3);
    private static final CursorSprite PLUS = sprite("plus", 3, 0);
    private static final CursorSprite FORBIDDEN = sprite("forbidden", 6, 4);
    private CursorType nativePlus;
    private long nativeHandle;

    public void extract(RenderGuiLayerEvent.Pre event) {
        if (!VanillaGuiLayers.CROSSHAIR.equals(event.getName())) {
            return;
        }
        if (Cursor.accepts(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    public void overlay(RenderGuiEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        if (!Cursor.accepts(minecraft)) {
            return;
        }
        var graphics = event.getGuiGraphics();
        var position = Cursor.position();
        float x = (float) (graphics.guiWidth() * position.x());
        float y = (float) (graphics.guiHeight() * position.y());
        CursorSprite cursor;
        if (Hud.INSTANCE.covers(minecraft, graphics.guiWidth(), graphics.guiHeight(), x, y)) {
            cursor = PLUS;
        } else {
            var hit = minecraft.getCameraEntity() == minecraft.player ? minecraft.hitResult : null;
            var raw = minecraft.getCameraEntity() == minecraft.player ? Targeting.hovered() : null;
            cursor = select(minecraft, hit, raw);
        }
        float scale = 1.0F / Math.max(1, minecraft.getWindow().getGuiScale());

        graphics.nextStratum();
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, cursor.sprite(), -cursor.hotspotX(), -cursor.hotspotY(),
                SIZE, SIZE, 0xFFFFFFFF);
        pose.popMatrix();
    }

    public void screen(ScreenEvent.Render.Post event) {
        var screen = event.getScreen();
        if (!(screen instanceof Conversation) && !(screen instanceof Backpack)) {
            return;
        }
        var minecraft = Minecraft.getInstance();
        var graphics = event.getGuiGraphics();
        boolean over = screen instanceof Backpack backpack ? backpack.covers(event.getMouseX(), event.getMouseY())
                : Hud.INSTANCE.covers(minecraft, graphics.guiWidth(), graphics.guiHeight(), event.getMouseX(), event.getMouseY());
        if (over) {
            graphics.requestCursor(nativePlus(minecraft));
        }
    }

    public void release(GameShuttingDownEvent event) {
        if (nativeHandle != 0) {
            Minecraft.getInstance().getWindow().selectCursor(CursorType.DEFAULT);
            SDLMouse.SDL_DestroyCursor(nativeHandle);
            nativeHandle = 0;
        }
    }

    private CursorType nativePlus(Minecraft minecraft) {
        if (nativePlus != null) {
            return nativePlus;
        }
        nativePlus = CursorTypes.CROSSHAIR;
        Identifier texture = PLUS.sprite().withPath(path -> "textures/gui/sprites/" + path + ".png");
        try (var stream = minecraft.getResourceManager().open(texture); var image = NativeImage.read(stream)) {
            long surface = SDLSurface.nSDL_CreateSurfaceFrom(image.getWidth(), image.getHeight(), SDLPixels.SDL_PIXELFORMAT_RGBA32,
                    image.getPointer(), image.getWidth() * Integer.BYTES);
            if (surface != 0) {
                try {
                    nativeHandle = SDLMouse.nSDL_CreateColorCursor(surface, PLUS.hotspotX(), PLUS.hotspotY());
                    if (nativeHandle != 0) {
                        nativePlus = Pointer.create("plus", nativeHandle);
                    }
                } finally {
                    SDLSurface.nSDL_DestroySurface(surface);
                }
            }
        } catch (IOException exception) {
            Netcraft.LOGGER.warn("Could not load the HUD pointer", exception);
        }
        return nativePlus;
    }

    private static CursorSprite select(Minecraft minecraft, HitResult hit, HitResult raw) {
        var player = minecraft.player;
        if (player == null) {
            return CURSOR;
        }
        if (minecraft.gameMode != null && minecraft.gameMode.isDestroying()) {
            return HAND;
        }
        if (player.isUsingItem() || minecraft.options.keyUse.isDown()) {
            return HAND;
        }
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            if (hit.getType() == HitResult.Type.ENTITY) {
                return LINK;
            }
            if (hit instanceof BlockHitResult block && minecraft.level != null
                    && minecraft.level.getBlockEntity(block.getBlockPos()) != null) {
                return HAND;
            }
            return PLUS;
        }
        if (raw != null && raw.getType() != HitResult.Type.MISS) {
            return FORBIDDEN;
        }
        return CURSOR;
    }

    private static CursorSprite sprite(String name, int hotspotX, int hotspotY) {
        return new CursorSprite(Identifier.fromNamespaceAndPath(Netcraft.MODID, "hud/cursor/" + name),
                hotspotX, hotspotY);
    }

    private record CursorSprite(Identifier sprite, int hotspotX, int hotspotY) {
    }
}
