package com.micheanl.netcraftmod.client.gui;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

final class Slices {
    private final Identifier topLeft;
    private final Identifier top;
    private final Identifier topRight;
    private final Identifier left;
    private final Identifier center;
    private final Identifier right;
    private final Identifier bottomLeft;
    private final Identifier bottom;
    private final Identifier bottomRight;
    private final int leftEdge;
    private final int topEdge;
    private final int rightEdge;
    private final int bottomEdge;

    Slices(Map<Part, Identifier> images, int leftEdge, int topEdge, int rightEdge, int bottomEdge) {
        topLeft = images.get(Part.TopLeftCorner);
        top = images.get(Part.TopEdge);
        topRight = images.get(Part.TopRightCorner);
        left = images.get(Part.LeftEdge);
        center = images.get(Part.Background);
        right = images.get(Part.RightEdge);
        bottomLeft = images.get(Part.BottomLeftCorner);
        bottom = images.get(Part.BottomEdge);
        bottomRight = images.get(Part.BottomRightCorner);
        this.leftEdge = leftEdge;
        this.topEdge = topEdge;
        this.rightEdge = rightEdge;
        this.bottomEdge = bottomEdge;
    }

    void draw(GuiGraphicsExtractor graphics, Frame frame, float scale) {
        draw(graphics, frame.x(), frame.y(), frame.width(), frame.height(), scale);
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float scale) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int l = Math.min(width / 2, Math.round(leftEdge * scale));
        int r = Math.min(width - l, Math.round(rightEdge * scale));
        int t = Math.min(height / 2, Math.round(topEdge * scale));
        int b = Math.min(height - t, Math.round(bottomEdge * scale));
        int middleX = x + l;
        int middleY = y + t;
        int rightX = x + width - r;
        int bottomY = y + height - b;
        int middleWidth = width - l - r;
        int middleHeight = height - t - b;
        Art.draw(graphics, topLeft, x, y, l, t);
        Art.draw(graphics, top, middleX, y, middleWidth, t);
        Art.draw(graphics, topRight, rightX, y, r, t);
        Art.draw(graphics, left, x, middleY, l, middleHeight);
        Art.draw(graphics, center, middleX, middleY, middleWidth, middleHeight);
        Art.draw(graphics, right, rightX, middleY, r, middleHeight);
        Art.draw(graphics, bottomLeft, x, bottomY, l, b);
        Art.draw(graphics, bottom, middleX, bottomY, middleWidth, b);
        Art.draw(graphics, bottomRight, rightX, bottomY, r, b);
    }

    enum Part {
        TopLeftCorner, TopEdge, TopRightCorner, LeftEdge, Background, RightEdge, BottomLeftCorner, BottomEdge, BottomRightCorner
    }
}
