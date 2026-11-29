package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.client.interaction.Cursor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class Hud {
    public static final Hud INSTANCE = new Hud();
    private final Toolbar toolbar = new Toolbar();
    private final StatusBars status = new StatusBars();
    private final Corner corner = new Corner();
    private int revision = -1;
    private int width;
    private int height;
    private Strip strip;
    private boolean ready;

    private Hud() {
    }

    public void extract(RenderGuiLayerEvent.Pre event) {
        Identifier layer = event.getName();
        boolean hotbar = layer.equals(VanillaGuiLayers.HOTBAR);
        if (!hotbar && !hidden(layer)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!visible(minecraft, player)) {
            return;
        }
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        arrange(graphics.guiWidth(), graphics.guiHeight());
        if (!ready) {
            return;
        }
        event.setCanceled(true);
        if (hotbar) {
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(strip.x(), strip.y());
            pose.scale(strip.scale(), strip.scale());
            toolbar.extract(graphics, minecraft, player, strip);
            status.extract(graphics, player, strip);
            pose.popMatrix();
            corner.extract(graphics);
        }
    }

    public void click(InputEvent.MouseButton.Pre event) {
        if (event.getButton() != InputConstants.MOUSE_BUTTON_LEFT || event.getAction() != InputConstants.PRESS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!visible(minecraft, player) || !Cursor.accepts(minecraft)) {
            return;
        }
        var window = minecraft.getWindow();
        arrange(window.getGuiScaledWidth(), window.getGuiScaledHeight());
        if (!ready) {
            return;
        }
        var pointer = Cursor.position();
        double x = width * pointer.x();
        double y = height * pointer.y();
        if (Chat.INSTANCE.click(minecraft, x, y) || corner.click(minecraft, x, y)) {
            event.setCanceled(true);
            return;
        }
        int slot = strip.slot(x, y);
        if (slot >= 0) {
            player.getInventory().setSelectedSlot(slot);
            event.setCanceled(true);
        }
    }

    public void key(InputEvent.Key event) {
        if (event.getAction() != InputConstants.PRESS || event.getModifiers() != 0 || !ready) {
            return;
        }
        int key = event.getKey();
        if (key != InputConstants.KEY_EQUALS && key != InputConstants.KEY_B) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!visible(minecraft, minecraft.player) || !Cursor.accepts(minecraft)) {
            return;
        }
        if (key == InputConstants.KEY_EQUALS) {
            corner.toggle();
        } else {
            Corner.openInventory(minecraft);
        }
    }

    public void reset() {
        corner.reset();
    }

    public boolean covers(Minecraft minecraft, int width, int height, double x, double y) {
        if ((!minecraft.gui.hud.isHidden() || minecraft.gui.screen() instanceof Conversation)
                && Chat.INSTANCE.covers(minecraft, width, height, x, y)) {
            return true;
        }
        if (!visible(minecraft, minecraft.player)) {
            return false;
        }
        arrange(width, height);
        return ready && (strip.covers(x, y) || corner.covers(x, y));
    }

    private void arrange(int width, int height) {
        Looks looks = Looks.INSTANCE;
        int revision = looks.revision();
        if (this.revision == revision && this.width == width && this.height == height) {
            return;
        }
        if (this.revision != revision) {
            ready = toolbar.arrange(looks) && status.arrange(looks);
        }
        this.revision = revision;
        this.width = width;
        this.height = height;
        strip = Strip.arrange(width, height);
        corner.arrange(width, height, strip);
    }

    private static boolean hidden(Identifier layer) {
        return layer.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || layer.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || layer.equals(VanillaGuiLayers.FOOD_LEVEL)
                || layer.equals(VanillaGuiLayers.AIR_LEVEL)
                || layer.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)
                || layer.equals(VanillaGuiLayers.CONTEXTUAL_INFO_BAR)
                || layer.equals(VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND);
    }

    private static boolean visible(Minecraft minecraft, LocalPlayer player) {
        return player != null && minecraft.gameMode != null && !player.isSpectator() && !minecraft.gui.hud.isHidden();
    }
}
