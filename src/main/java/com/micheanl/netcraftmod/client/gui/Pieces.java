package com.micheanl.netcraftmod.client.gui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

final class Pieces {
    static final int WHITE = 0xFFFFFFFF;
    static final int ORANGE = 0xFFFFA02C;
    static final int BROWN = 0xFFBC732A;
    static final int GRAY = 0xFF686765;
    private static final Map<String, Identifier> IMAGES = new HashMap<>();

    private Pieces() {
    }

    static void image(GuiGraphicsExtractor graphics, String name, Frame area) {
        Art.draw(graphics, IMAGES.computeIfAbsent(name, Art::sprite), area);
    }

    static void frame(GuiGraphicsExtractor graphics, String type, String state, Frame area) {
        Looks.INSTANCE.frames(type).get(state).draw(graphics, area, 1.48F);
    }

    static void panel(GuiGraphicsExtractor graphics, String type, Frame area) {
        frame(graphics, "YYCommon/" + type, "frame", area);
    }

    static void title(GuiGraphicsExtractor graphics, Font font, Frame area, String title) {
        int cap = 160;
        image(graphics, "YYCommonImages/panel_title_l", new Frame(area.x(), area.y(), cap, area.height()));
        image(graphics, "YYCommonImages/panel_title_m", new Frame(area.x() + cap, area.y(), area.width() - cap * 2, area.height()));
        image(graphics, "YYCommonImages/panel_title_r", new Frame(area.right() - cap, area.y(), cap, area.height()));
        center(graphics, font, title, area, 3.4F, BROWN);
    }

    static void button(GuiGraphicsExtractor graphics, Font font, Frame area, String type, String label) {
        frame(graphics, type + "ButtonImage", "normal", area);
        outline(graphics, font, label, area, area.height() >= 70 ? 3.0F : 2.05F, WHITE);
    }

    static void fill(GuiGraphicsExtractor graphics, Frame area, int color) {
        graphics.fill(area.x(), area.y(), area.right(), area.y() + area.height(), color);
    }

    static Component label(String value) {
        return Component.literal(value).setStyle(Expressions.FONT);
    }

    static void center(GuiGraphicsExtractor graphics, Font font, String value, Frame area, float scale, int color) {
        Component text = label(value);
        text(graphics, font, text.getVisualOrderText(), area.x() + (area.width() - font.width(text) * scale) / 2,
                area.y() + (area.height() - font.lineHeight * scale) / 2, scale, color);
    }

    static void outline(GuiGraphicsExtractor graphics, Font font, String value, Frame area, float scale, int color) {
        Component text = label(value);
        Art.outline(graphics, font, text, area.x() + (area.width() - font.width(text) * scale) / 2,
                area.y() + (area.height() - font.lineHeight * scale) / 2, scale, color);
    }

    static void text(GuiGraphicsExtractor graphics, Font font, String value, int x, int y, float scale, int color) {
        text(graphics, font, label(value).getVisualOrderText(), x, y, scale, color);
    }

    static void text(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, float x, float y, float scale, int color) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        graphics.text(font, text, 0, 0, color, false);
        pose.popMatrix();
    }

    static void stack(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Frame area, boolean selected) {
        frame(graphics, "YYCommon/InvBg", selected ? "pushed" : "normal", area);
        if (stack.isEmpty()) {
            return;
        }
        int size = Math.round(Math.min(area.width(), area.height()) * 0.69F);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(area.x() + (area.width() - size) / 2f, area.y() + (area.height() - size) / 2f);
        pose.scale(size / 16f, size / 16f);
        graphics.item(stack, 0, 0);
        pose.popMatrix();
        if (stack.getCount() > 1) {
            Art.outline(graphics, font, Art.text(Integer.toString(stack.getCount())), area.x() + 9, area.y() + 7, 1.6F, 0xFFFFD17B);
        }
        if (stack.isDamaged()) {
            int bar = area.width() - 22;
            float fraction = (float) stack.getDamageValue() / stack.getMaxDamage();
            graphics.fill(area.x() + 11, area.y() + area.height() - 13, area.x() + 11 + bar,
                    area.y() + area.height() - 8, 0xFF242423);
            graphics.fill(area.x() + 11, area.y() + area.height() - 13, area.x() + 11 + Math.round(bar * (1 - fraction)),
                    area.y() + area.height() - 9, 0xFF8DB750);
        }
    }
}
