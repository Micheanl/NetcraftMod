package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.Netcraft;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

final class Art {
    private static final Style TEXT_STYLE = Style.EMPTY.withFont(new Resource(
            Identifier.fromNamespaceAndPath(Netcraft.MODID, "yyworld")));

    private Art() {
    }

    static Identifier sprite(String original) {
        return Identifier.fromNamespaceAndPath(Netcraft.MODID, "ui/" + original.toLowerCase(Locale.ROOT).replace(' ', '_'));
    }

    static void draw(GuiGraphicsExtractor graphics, Identifier image, Frame frame) {
        draw(graphics, image, frame.x(), frame.y(), frame.width(), frame.height());
    }

    static void draw(GuiGraphicsExtractor graphics, Identifier image, int x, int y, int width, int height) {
        if (width > 0 && height > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, image, x, y, width, height);
        }
    }

    static MutableComponent text(String value) {
        return Component.literal(value).setStyle(TEXT_STYLE);
    }

    static void outline(GuiGraphicsExtractor graphics, Font font, Component message, float x, float y, float scale, int color) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        int shadow = 0xFF24211C;
        graphics.text(font, message, -1, 0, shadow, false);
        graphics.text(font, message, 1, 0, shadow, false);
        graphics.text(font, message, 0, -1, shadow, false);
        graphics.text(font, message, 0, 1, shadow, false);
        graphics.text(font, message, 0, 0, color, false);
        pose.popMatrix();
    }
}
