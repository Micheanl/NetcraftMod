package com.micheanl.netcraftmod.client.gui;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

final class StatusBars {
    private static final Identifier HEART = Art.sprite("YYCommonImages/heart");
    private static final Identifier FOOD = Art.sprite("YYCommonImages/flash");
    private Slices healthTrack;
    private Slices healthFill;
    private Slices foodTrack;
    private Slices foodFill;

    boolean arrange(Looks looks) {
        Map<String, Slices> health = looks.frames("YYCommon/HpProgressBar");
        Map<String, Slices> food = looks.frames("YYCommon/HungerProgressBar");
        healthTrack = health.get("progress_bg");
        healthFill = health.get("progress");
        foodTrack = food.get("progress_bg");
        foodFill = food.get("progress");
        return healthTrack != null && healthFill != null && foodTrack != null && foodFill != null;
    }

    void extract(GuiGraphicsExtractor graphics, LocalPlayer player, Strip strip) {
        Frame healthBar = strip.health();
        Frame foodBar = strip.hunger();
        draw(graphics, healthBar, healthTrack, healthFill, player.getHealth() / player.getMaxHealth());
        draw(graphics, foodBar, foodTrack, foodFill, player.getFoodData().getFoodLevel() / 20.0F);
        Art.draw(graphics, HEART, strip.heart());
        Art.draw(graphics, FOOD, strip.food());

    }

    private static void draw(GuiGraphicsExtractor graphics, Frame frame, Slices track, Slices fill, float progress) {
        track.draw(graphics, frame, 1);
        int inset = 3;
        int filled = Math.round((frame.width() - 2 * inset) * Math.clamp(progress, 0, 1));
        fill.draw(graphics, frame.x() + inset, frame.y() + inset, filled, frame.height() - 2 * inset, 1);
    }
}
