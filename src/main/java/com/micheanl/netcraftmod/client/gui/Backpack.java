package com.micheanl.netcraftmod.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;

public final class Backpack extends AbstractContainerScreen<InventoryMenu> {
    private static final int MAIN_SLOTS = 32;
    private static final int SLOTS = 36;
    private static final Frame PAGE = BagLayout.cell(33);
    private static final Frame ACTIONS = new Frame(858, 341, 218, 165);
    private final LocalPlayer player;
    private final Crafting crafting = new Crafting();
    private final Profile profile = new Profile();
    private BagLayout layout;
    private Tab tab = Tab.PACK;
    private Dialog dialog;
    private boolean actions;
    private boolean deleting;
    private boolean extra;
    private int sorting = -1;
    private ItemStack hoverStack = ItemStack.EMPTY;
    private Frame hoverFrame;
    private Frame slotFrame;

    private Backpack(LocalPlayer player) {
        super(player.inventoryMenu, player.getInventory(), Component.literal("我的背包"));
        this.player = player;
    }

    public static void replace(ScreenEvent.Opening event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == InventoryScreen.class
                && minecraft.player != null && !minecraft.player.hasInfiniteMaterials()
                && Looks.INSTANCE.frames("YYCommon/CommonBG").containsKey("frame")) {
            event.setNewScreen(new Backpack(minecraft.player));
        }
    }

    @Override
    protected void init() {
        super.init();
        layout = BagLayout.fit(width, height);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = layout.localX(mouseX);
        int y = layout.localY(mouseY);
        hoverStack = ItemStack.EMPTY;
        hoverFrame = null;
        hoveredSlot = slotAt(mouseX, mouseY);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(layout.x(), layout.y());
        pose.scale(layout.scale(), layout.scale());
        Pieces.panel(graphics, "CommonBG", BagLayout.BODY);
        if (profile.fullPage()) {
            profile.draw(graphics, minecraft, player, menu, layout, x, y);
        } else {
            switch (tab) {
                case PACK -> drawPack(graphics, x, y);
                case CRAFT -> crafting.draw(graphics, minecraft, player, menu, x, y);
                case EQUIPMENT, INFO -> profile.draw(graphics, minecraft, player, menu, layout, x, y);
            }
            for (int i = 0; i < Tab.values().length; i++) {
                Tab entry = Tab.values()[i];
                Frame bounds = BagLayout.tab(i);
                Pieces.frame(graphics, "MallTabButtonImage", entry == tab ? "pushed" : "normal", bounds);
                Pieces.outline(graphics, font, entry.label, bounds, 3.05F, Pieces.WHITE);
            }
        }
        Pieces.image(graphics, "YYCommonImages/close_red", BagLayout.CLOSE);
        String heading = profile.heading();
        if (heading != null || !profile.fullPage()) {
            Pieces.title(graphics, font, BagLayout.TITLE, heading == null ? "我的" + tab.label : heading);
        }
        if (dialog != null) {
            graphics.nextStratum();
            Pieces.fill(graphics, new Frame(layout.localX(0), layout.localY(0),
                    Math.round(width / layout.scale()) + 2, Math.round(height / layout.scale()) + 2), 0x60000000);
            drawDialog(graphics);
        }
        pose.popMatrix();
        profile.drawInput(graphics, mouseX, mouseY, delta);
    }

    private void drawPack(GuiGraphicsExtractor graphics, int x, int y) {
        int first = extra ? MAIN_SLOTS : 0;
        int limit = extra ? SLOTS : MAIN_SLOTS;
        for (int i = first; i < limit; i++) {
            Frame area = BagLayout.cell(i - first);
            Slot slot = menu.getSlot(BagLayout.packIndex(i));
            ItemStack stack = slot.getItem();
            Pieces.stack(graphics, font, stack, area, false);
            if (deleting && !stack.isEmpty()) {
                Pieces.image(graphics, "YYCommonImages/pack_delete_icon",
                        new Frame(area.right() - 40, area.y() + 67, 37, 37));
            }
            if (area.contains(x, y) && dialog == null && (!actions || !ACTIONS.contains(x, y))) {
                hover(area, stack);
            }
        }
        if (!extra) {
            Pieces.image(graphics, "YYCommonImages/unlockinv_normal", BagLayout.EXPAND);
            Pieces.frame(graphics, "YYCommon/InvBg", "pushed", BagLayout.RECALL);
            Pieces.image(graphics, "YYCommonImages/teleport_icon",
                    new Frame(BagLayout.RECALL.x() + 18, BagLayout.RECALL.y() + 17, 72, 72));
            if (overflowOccupied()) {
                Pieces.button(graphics, font, PAGE, "Green", "下一页");
            }
        } else {
            Pieces.button(graphics, font, PAGE, "Green", "上一页");
        }
        Pieces.panel(graphics, "PopTipBg", new Frame(4, 510, 1108, 85));
        Pieces.image(graphics, "YYMallImages/mall_normal", BagLayout.SHOP);
        Pieces.image(graphics, "YYMallImages/sweet_normal", BagLayout.CANDY);
        Pieces.image(graphics, "YYMallImages/cheese_normal", BagLayout.CHEESE);
        Pieces.center(graphics, font, "0", new Frame(111, 522, 76, 55), 2.15F, Pieces.BROWN);
        Pieces.center(graphics, font, "0", new Frame(307, 522, 76, 55), 2.15F, Pieces.BROWN);
        if (deleting) {
            option(graphics, BagLayout.DELETE, "退出删除", "pack_delete_btn_icon");
        } else {
            option(graphics, BagLayout.SORT, "整理", "pack_clear_btn_icon");
            Pieces.image(graphics, "YYCommonImages/pack_more_normal", BagLayout.MORE);
            if (actions) {
                Pieces.panel(graphics, "PopTipBg", ACTIONS);
                option(graphics, BagLayout.FIRST, "快捷删除", "pack_delete_btn_icon");
                option(graphics, BagLayout.SECOND, "交易记录", "pack_recode_btn_icon");
            }
        }
    }

    private void option(GuiGraphicsExtractor graphics, Frame area, String title, String icon) {
        Pieces.frame(graphics, "GreenButtonImage", "normal", area);
        Pieces.image(graphics, "YYCommonImages/" + icon, new Frame(area.x() - 12, area.y() + 7, 38, 40));
        Pieces.center(graphics, font, title, area, 2.1F, 0xFF619A2C);
    }

    private void drawDialog(GuiGraphicsExtractor graphics) {
        Pieces.panel(graphics, "CommonYellowBG", BagLayout.DIALOG);
        List<FormattedCharSequence> rows = font.split(Pieces.label(dialog.label()), 151);
        int y = BagLayout.DIALOG.y() + 50;
        for (FormattedCharSequence row : rows) {
            Pieces.text(graphics, font, row, BagLayout.DIALOG.x() + (BagLayout.DIALOG.width() - font.width(row) * 2.7F) / 2,
                    y, 2.7F, Pieces.BROWN);
            y += 31;
        }
        Pieces.button(graphics, font, BagLayout.CANCEL, "Red", "取消");
        Pieces.button(graphics, font, BagLayout.CONFIRM, "Green", dialog.confirm());
    }

    void hover(Frame area, ItemStack stack) {
        if (!stack.isEmpty()) {
            hoverStack = stack;
            hoverFrame = area;
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (dialog != null || !menu.getCarried().isEmpty()) {
            return;
        }
        if (hoverStack.isEmpty() && hoveredSlot != null && hoveredSlot.hasItem()) {
            hover(slotFrame, hoveredSlot.getItem());
        }
        if (hoverStack.isEmpty() && tab == Tab.CRAFT && !profile.fullPage()) {
            var x = layout.localX(mouseX);
            var y = layout.localY(mouseY);
            var preview = crafting.previewAt(x, y);
            if (preview != null) {
                hover(preview.area(), preview.stack());
            }
        }
        if (hoverFrame == null || hoverStack.isEmpty()) {
            return;
        }
        List<Component> text = getTooltipFromContainerItem(hoverStack);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (int i = 1; i < text.size(); i++) {
            lines.addAll(font.split(text.get(i).copy().withStyle(style -> style.withFont(Expressions.FONT.getFont())), 223));
        }
        int h = 90 + lines.size() * 29;
        int left = Math.clamp(hoverFrame.x(), layout.localX(6), layout.localX(width - 6) - 660);
        int top = hoverFrame.y() + hoverFrame.height() + 5;
        if (top + h > layout.localY(height - 6)) {
            top = Math.max(layout.localY(6), hoverFrame.y() - h - 5);
        }
        graphics.nextStratum();
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(layout.x(), layout.y());
        pose.scale(layout.scale(), layout.scale());
        Pieces.fill(graphics, new Frame(left, top, 660, h), 0xFFC9C9C9);
        Pieces.fill(graphics, new Frame(left + 2, top + 2, 656, h - 4), 0xFF50514E);
        Pieces.text(graphics, font, hoverStack.getHoverName().getString(), left + 33, top + 27, 2.75F, Pieces.ORANGE);
        String count = "数量： " + hoverStack.getCount();
        Pieces.text(graphics, font, count, left + 626 - Math.round(font.width(Pieces.label(count)) * 2.75F),
                top + 27, 2.75F, Pieces.ORANGE);
        for (int i = 0; i < lines.size(); i++) {
            Pieces.text(graphics, font, lines.get(i), left + 33, top + 84 + i * 29, 2.45F, Pieces.WHITE);
        }
        pose.popMatrix();
    }

    public Slot slotAt(double screenX, double screenY) {
        slotFrame = null;
        if (layout == null || dialog != null || profile.overlay() || deleting) {
            return null;
        }
        int x = layout.localX(screenX);
        int y = layout.localY(screenY);
        if (tab == Tab.PACK) {
            if (actions && ACTIONS.contains(x, y)) {
                return null;
            }
            int first = extra ? MAIN_SLOTS : 0;
            for (int i = first; i < (extra ? SLOTS : MAIN_SLOTS); i++) {
                if (BagLayout.cell(i - first).contains(x, y)) {
                    slotFrame = BagLayout.cell(i - first);
                    return menu.getSlot(BagLayout.packIndex(i));
                }
            }
        } else if (tab == Tab.CRAFT) {
            if (BagLayout.RESULT.contains(x, y)) {
                slotFrame = BagLayout.RESULT;
                return menu.getResultSlot();
            }
            for (int i = 0; i < InventoryMenu.CRAFT_SLOT_COUNT; i++) {
                if (BagLayout.ingredient(i).contains(x, y)) {
                    slotFrame = BagLayout.ingredient(i);
                    return menu.getInputGridSlots().get(i);
                }
            }
        } else if (tab == Tab.EQUIPMENT) {
            for (int i = 0; i < 5; i++) {
                if (BagLayout.armor(i).contains(x, y)) {
                    slotFrame = BagLayout.armor(i);
                    return menu.getSlot(i == 4 ? InventoryMenu.SHIELD_SLOT : InventoryMenu.ARMOR_SLOT_START + i);
                }
            }
            List<Slot> choices = profile.equipment();
            for (int i = 0; i < choices.size(); i++) {
                if (BagLayout.candidate(i).contains(x, y)) {
                    slotFrame = BagLayout.candidate(i);
                    return choices.get(i);
                }
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        sorting = -1;
        int x = layout.localX(event.x()), y = layout.localY(event.y());
        if (dialog != null) {
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                Dialog current = dialog;
                if (BagLayout.CANCEL.contains(x, y) || BagLayout.CONFIRM.contains(x, y)) {
                    dialog = null;
                    if (BagLayout.CONFIRM.contains(x, y)) {
                        current.action().run();
                    }
                }
            }
            return true;
        }
        if (profile.editing()) {
            if (profile.fieldClicked(event, doubleClick)) {
                setDragging(true);
                return true;
            }
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                profile.click(this, minecraft, x, y);
                if (!profile.editing()) {
                    setFocused(null);
                }
            }
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (BagLayout.CLOSE.contains(x, y)) {
                if (!profile.back()) {
                    onClose();
                }
                return true;
            }
            if (!profile.fullPage()) {
                for (int i = 0; i < Tab.values().length; i++) {
                    if (BagLayout.tab(i).contains(x, y)) {
                        tab = Tab.values()[i];
                        actions = false;
                        deleting = false;
                        crafting.cancel();
                        profile.tab(tab == Tab.EQUIPMENT);
                        return true;
                    }
                }
            }
            boolean used = profile.fullPage() ? profile.click(this, minecraft, x, y)
                    : switch (tab) {
                        case PACK -> clickPack(x, y);
                        case CRAFT -> crafting.click(minecraft, player, menu, x, y, event.hasShiftDown());
                        case EQUIPMENT, INFO -> profile.click(this, minecraft, x, y);
                    };
            if (used) {
                return true;
            }
        }
        return !profile.overlay() && super.mouseClicked(event, doubleClick);
    }

    private boolean clickPack(int x, int y) {
        if (deleting) {
            if (BagLayout.DELETE.contains(x, y)) {
                deleting = false;
                return true;
            }
            int first = extra ? MAIN_SLOTS : 0;
            for (int i = first; i < (extra ? SLOTS : MAIN_SLOTS); i++) {
                if (BagLayout.cell(i - first).contains(x, y)) {
                    Slot slot = menu.getSlot(BagLayout.packIndex(i));
                    if (slot.hasItem()) {
                        ItemStack target = slot.getItem().copy();
                        dialog("将「" + target.getHoverName().getString() + "」丢到地上？", "确定", () -> {
                            if (ItemStack.matches(slot.getItem(), target)) {
                                clickSlot(slot, 1, ContainerInput.THROW);
                            }
                        });
                    }
                    return true;
                }
            }
        }
        if (actions && ACTIONS.contains(x, y)) {
            if (BagLayout.FIRST.contains(x, y)) {
                deleting = menu.getCarried().isEmpty();
                actions = false;
            } else if (BagLayout.SECOND.contains(x, y)) {
                profile.trade();
                actions = false;
            }
            return true;
        }
        if (BagLayout.MORE.contains(x, y)) {
            actions = !actions;
            return true;
        }
        actions = false;
        if (BagLayout.SORT.contains(x, y)) {
            sorting = menu.getCarried().isEmpty() ? InventoryMenu.INV_SLOT_START : -1;
            return true;
        }
        if (PAGE.contains(x, y) && (extra || overflowOccupied())) {
            extra = !extra;
            return true;
        }
        if (!extra && BagLayout.EXPAND.contains(x, y)) {
            dialog("当前没有可用奶酪。可翻页查看余下的 Minecraft 背包格子。", "查看格子", () -> extra = true);
            return true;
        }
        if (!extra && BagLayout.RECALL.contains(x, y)) {
            dialog("确认使用回城石，将传送到最近的驿站或出生点。", "确定",
                    () -> unavailable("当前服务器未接入回城石服务"));
            return true;
        }
        if (BagLayout.SHOP.contains(x, y) || BagLayout.CANDY.contains(x, y) || BagLayout.CHEESE.contains(x, y)) {
            unavailable("当前服务器未接入糖果屋及货币服务");
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical == 0 || dialog != null) {
            return false;
        }
        if (profile.overlay()) {
            return profile.scroll(vertical);
        }
        if (tab == Tab.PACK && BagLayout.BODY.contains(layout.localX(x), layout.localY(y)) && menu.getCarried().isEmpty()) {
            extra = vertical < 0;
            return true;
        }
        if (tab == Tab.CRAFT) {
            return crafting.scroll(vertical);
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape() && (dialog != null || profile.overlay())) {
            if (dialog != null) {
                dialog = null;
            } else {
                profile.back();
                setFocused(null);
            }
            return true;
        }
        if (profile.key(event)) {
            if (!profile.editing()) {
                setFocused(null);
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    protected boolean hasClickedOutside(double screenX, double screenY, int left, int top) {
        int x = layout.localX(screenX), y = layout.localY(screenY);
        return !BagLayout.BODY.contains(x, y) && !BagLayout.TITLE.contains(x, y) && !BagLayout.SHOP.contains(x, y)
                && !(x >= 1114 && x < 1221 && y >= 121 && y < 571);
    }

    public boolean covers(double x, double y) {
        return layout != null && (dialog != null || !hasClickedOutside(x, y, leftPos, topPos)
                || BagLayout.CLOSE.contains(layout.localX(x), layout.localY(y)));
    }

    BagLayout layout() {
        return layout;
    }

    @Override
    protected void containerTick() {
        if (player.hasInfiniteMaterials()) {
            minecraft.gui.setScreen(new InventoryScreen(player));
            return;
        }
        if (tab == Tab.CRAFT) {
            crafting.tick(minecraft, player, menu);
        }
        sortNext();
    }

    private void sortNext() {
        if (sorting < 0 || !menu.getCarried().isEmpty()) {
            sorting = -1;
            return;
        }
        if (sorting >= InventoryMenu.INV_SLOT_END) {
            sorting = -1;
            return;
        }
        int position = sorting++;
        Slot current = menu.getSlot(position);
        Slot lowest = current;
        for (int i = position + 1; i < InventoryMenu.INV_SLOT_END; i++) {
            Slot next = menu.getSlot(i);
            if (!next.hasItem()) {
                continue;
            }
            if (!lowest.hasItem() || key(next.getItem()).compareTo(key(lowest.getItem())) < 0) {
                lowest = next;
            }
        }
        if (lowest != current) {
            clickSlot(lowest, 0, ContainerInput.PICKUP);
            clickSlot(current, 0, ContainerInput.PICKUP);
            if (!menu.getCarried().isEmpty()) {
                clickSlot(lowest, 0, ContainerInput.PICKUP);
            }
        }
    }

    private static String key(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private void clickSlot(Slot slot, int button, ContainerInput operation) {
        minecraft.gameMode.handleContainerInput(menu.containerId, slot.index, button, operation, player);
    }

    private boolean overflowOccupied() {
        for (int i = MAIN_SLOTS; i < SLOTS; i++) {
            if (menu.getSlot(BagLayout.packIndex(i)).hasItem()) {
                return true;
            }
        }
        return false;
    }

    void dialog(String label, String confirm, Runnable action) {
        dialog = new Dialog(label, confirm, action);
    }

    void unavailable(String text) {
        dialog(text, "确定", () -> {});
    }

    private enum Tab {
        PACK("背包"), CRAFT("合成"), EQUIPMENT("装备"), INFO("信息");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record Dialog(String label, String confirm, Runnable action) {
    }
}
