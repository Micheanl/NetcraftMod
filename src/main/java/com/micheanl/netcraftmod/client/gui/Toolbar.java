package com.micheanl.netcraftmod.client.gui;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class Toolbar {
    private static final Identifier SELECTION = Art.sprite("YYCommonImages/item_select2");
    private static final int ITEM_SIZE = 64;
    private static final int SELECTION_OVERHANG = 5;
    private static final float FRAME_SCALE = 1.5F;
    private static final float NUMBER_SCALE = 1.65F;
    private final int[] quantities = new int[Strip.COUNT];
    private final Component[] labels = new Component[Strip.COUNT];
    private Slices normalSlot;
    private Slices selectedSlot;
    private Slices wearTrack;
    private Slices wearFill;
    private Slices experienceTrack;
    private Slices experienceFill;
    private int shownLevel = -1;
    private Component levelLabel;

    boolean arrange(Looks looks) {
        Map<String, Slices> cellLook = looks.frames("YYCommon/ToolBarItemBg");
        Map<String, Slices> wearLook = looks.frames("YYCommon/ToolProgressBar");
        Map<String, Slices> experienceLook = looks.frames("YYCommon/ExpProgressBar");
        normalSlot = cellLook.get("normal");
        selectedSlot = cellLook.get("pushed");
        wearTrack = wearLook.get("progress_bg");
        wearFill = wearLook.get("progress");
        experienceTrack = experienceLook.get("progress_bg");
        experienceFill = experienceLook.get("progress");
        return normalSlot != null && selectedSlot != null && wearTrack != null && wearFill != null
                && experienceTrack != null && experienceFill != null;
    }

    void extract(GuiGraphicsExtractor graphics, Minecraft minecraft, LocalPlayer player, Strip strip) {
        Inventory inventory = player.getInventory();
        int selected = inventory.getSelectedSlot();
        Frame[] slots = strip.slots();
        for (int i = 0; i < slots.length; i++) {
            (i == selected ? selectedSlot : normalSlot).draw(graphics, slots[i], FRAME_SCALE);
        }
        Frame active = slots[selected];
        int overhang = SELECTION_OVERHANG;
        Art.draw(graphics, SELECTION, active.x() - overhang, active.y() - overhang,
                active.width() + overhang * 2, active.height() + overhang * 2);

        for (int i = 0; i < slots.length; i++) {
            Frame slot = slots[i];
            ItemStack item = inventory.getItem(i);
            if (!item.isEmpty()) {
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(slot.x() + (slot.width() - ITEM_SIZE) / 2.0F, slot.y() + (slot.height() - ITEM_SIZE) / 2.0F);
                pose.scale(ITEM_SIZE / 16.0F, ITEM_SIZE / 16.0F);
                graphics.item(player, item, 0, 0, i + 1);
                pose.popMatrix();

                int count = item.getCount();
                if (count > 1) {
                    if (quantities[i] != count) {
                        quantities[i] = count;
                        labels[i] = Art.text(Integer.toString(count));
                    }
                    Art.outline(graphics, minecraft.font, labels[i], slot.x() + 8, slot.y() + 12, NUMBER_SCALE, 0xFFFFDA64);
                }
                if (item.isDamaged()) {
                    Frame wear = strip.durability()[i];
                    float remaining = 1 - (float) item.getDamageValue() / item.getMaxDamage();
                    wearTrack.draw(graphics, wear, 1);
                    wearFill.draw(graphics, wear.x(), wear.y(), Math.round(wear.width() * remaining), wear.height(), 1);
                }
            }
        }

        if (minecraft.gameMode.hasExperience()) {
            Frame experience = strip.experience();
            experienceTrack.draw(graphics, experience, FRAME_SCALE);
            int inset = 2;
            int filled = Math.round((experience.width() - 2 * inset) * Math.clamp(player.experienceProgress, 0, 1));
            experienceFill.draw(graphics, experience.x() + inset, experience.y() + inset, filled,
                    experience.height() - 2 * inset, FRAME_SCALE);
            if (shownLevel != player.experienceLevel) {
                shownLevel = player.experienceLevel;
                levelLabel = Art.text("Lv:" + shownLevel);
            }
            Frame level = strip.level();
            float x = level.right() - minecraft.font.width(levelLabel) * NUMBER_SCALE;
            float y = level.y() + (level.height() - minecraft.font.lineHeight * NUMBER_SCALE) / 2;
            Art.outline(graphics, minecraft.font, levelLabel, x, y, NUMBER_SCALE, 0xFFFFF9E9);
        }
    }
}
