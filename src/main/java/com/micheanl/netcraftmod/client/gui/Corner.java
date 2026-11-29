package com.micheanl.netcraftmod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;

final class Corner {
    private static final int PITCH = 76;
    private static final int WIDTH = 299;
    private static final int HEIGHT = 228;
    private static final int OPEN_OFFSET = 4;
    private static final int MARGIN = 12;
    private static final int BACKGROUND = 0x80000000;
    private static final Button[] CLOSED = {
            button("hud_map_btn", 3, 0),
            button("hud_random_birth", 0, 1),
            button("hud_horse_show_normal", 1, 1),
            button("new_player_help_hover", 2, 1),
            button("hud_notice_btn", 3, 1),
            button("hud_pet_btn", 0, 2),
            button("backbag_hover", 1, 2, Action.INVENTORY),
            button("hud_mall_hover", 2, 2),
            button("hud_expand_normal", 3, 2, Action.TOGGLE)
    };
    private static final Button[] OPEN = {
            button("email_normal", 0, 0),
            button("hud_pet_pve_btn", 1, 0),
            button("hud_elf_btn", 2, 0),
            button("hud_recommended_normal", 3, 0),
            button("hud_pet_pvp_btn", 0, 1),
            button("camera_enter_btn", 1, 1),
            button("hud_newbee_hover", 2, 1),
            button("main_friend_hover", 3, 1),
            button("main_land_hover", 0, 2),
            button("hud_action_hover", 1, 2),
            button("main_setting_hover", 2, 2, Action.PAUSE),
            button("hud_sub_normal", 3, 2, Action.TOGGLE)
    };

    private boolean expanded;
    private Placement placement;

    void arrange(int width, int height, Strip strip) {
        placement = Placement.arrange(width, height, strip);
    }

    void extract(GuiGraphicsExtractor graphics) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(placement.x(expanded), placement.y(expanded));
        pose.scale(placement.scale(), placement.scale());
        if (expanded) {
            graphics.fill(3, 0, 295, HEIGHT, BACKGROUND);
            graphics.fill(0, 3, 3, HEIGHT - 3, BACKGROUND);
        }
        for (Button button : buttons()) {
            Art.draw(graphics, button.image(), button.area());
        }
        pose.popMatrix();
    }

    boolean click(Minecraft minecraft, double x, double y) {
        Button button = buttonAt(placement.localX(x, expanded), placement.localY(y, expanded));
        if (button == null) {
            return false;
        }
        switch (button.action()) {
            case TOGGLE -> toggle();
            case INVENTORY -> openInventory(minecraft);
            case PAUSE -> minecraft.pauseGame(false);
            case DISPLAY -> { }
        }
        return true;
    }

    boolean covers(double x, double y) {
        int localX = placement.localX(x, expanded);
        int localY = placement.localY(y, expanded);
        return expanded && localX >= 0 && localX < 295 && localY >= 0 && localY < HEIGHT
                || buttonAt(localX, localY) != null;
    }

    private Button buttonAt(int x, int y) {
        for (Button button : buttons()) {
            if (button.area().contains(x, y)) {
                return button;
            }
        }
        return null;
    }

    void toggle() {
        expanded = !expanded;
    }

    void reset() {
        expanded = false;
    }

    static void openInventory(Minecraft minecraft) {
        if (minecraft.gameMode.isServerControlledInventory()) {
            minecraft.player.sendOpenInventory();
        } else {
            minecraft.getTutorial().onOpenInventory();
            minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
        }
    }

    private Button[] buttons() {
        return expanded ? OPEN : CLOSED;
    }

    private static Button button(String image, int column, int row) {
        return button(image, column, row, Action.DISPLAY);
    }

    private static Button button(String image, int column, int row, Action action) {
        return new Button(Art.sprite("YYHudImages/" + image), new Frame(column * PITCH, row * PITCH, 64, 62), action);
    }

    private enum Action {
        DISPLAY, TOGGLE, INVENTORY, PAUSE
    }

    private record Button(Identifier image, Frame area, Action action) {
    }

    record Placement(float x, float y, float scale) {
        static Placement arrange(int width, int height, Strip strip) {
            float bottom = height;
            float scale = scale(strip, bottom);
            float x = width - (WIDTH + MARGIN) * scale;
            Frame lastSlot = strip.slots()[Strip.COUNT - 1];
            float stripRight = strip.x() + (lastSlot.right() + 12) * strip.scale();
            if (x < stripRight) {
                bottom = strip.y() + strip.heart().y() * strip.scale();
                scale = scale(strip, bottom);
                x = width - (WIDTH + MARGIN) * scale;
            }
            return new Placement(x, Math.max(0, bottom - (HEIGHT + MARGIN) * scale), scale);
        }

        private static float scale(Strip strip, float bottom) {
            return Math.min(strip.scale(), Math.max(1, bottom - 4) / (HEIGHT + MARGIN));
        }

        float x(boolean expanded) {
            return x + (expanded ? OPEN_OFFSET * scale : 0);
        }

        float y(boolean expanded) {
            return y + (expanded ? OPEN_OFFSET * scale : 0);
        }

        int localX(double x, boolean expanded) {
            return (int) Math.floor((x - x(expanded)) / scale);
        }

        int localY(double y, boolean expanded) {
            return (int) Math.floor((y - y(expanded)) / scale);
        }
    }
}
