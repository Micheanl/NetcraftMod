package com.micheanl.netcraftmod.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

final class Crafting {
    private static final int PER_PAGE = 12;
    private List<Choice> recipes = List.of();
    private List<Choice> visible = List.of();
    private Object source = List.of();
    private int inventoryRevision = -1;
    private int offset;
    private int count = 1;
    private boolean craftableOnly = true;
    private Choice selected;
    private int pending;
    private int wait;
    private boolean placing;
    private boolean bulk;

    void draw(GuiGraphicsExtractor graphics, Minecraft minecraft, LocalPlayer player, InventoryMenu menu, int x, int y) {
        refresh(player, menu);
        var font = minecraft.font;
        Pieces.fill(graphics, new Frame(20, 24, 189, 49), 0xDD3D486D);
        Pieces.center(graphics, font, "配方", new Frame(20, 24, 189, 49), 2.0F, Pieces.WHITE);
        for (int i = 0; i < PER_PAGE && offset + i < visible.size(); i++) {
            Choice entry = visible.get(offset + i);
            Pieces.stack(graphics, font, entry.output(), BagLayout.recipe(i), entry == selected);
        }
        Pieces.button(graphics, font, BagLayout.FILTER, "Yellow", (craftableOnly ? "✓ " : "□ ") + "显示可合成配方");
        Pieces.panel(graphics, "CraftPanel", BagLayout.RECIPE);
        ItemStack result = menu.getResultSlot().getItem();
        if (result.isEmpty() && selected != null) {
            result = selected.output();
        }
        Pieces.stack(graphics, font, result, BagLayout.RESULT, false);
        if (!result.isEmpty()) {
            var name = result.getHoverName().getString();
            Pieces.text(graphics, font, name, Math.max(655, 967 - Math.round(font.width(Pieces.label(name)) * 2.8f)),
                    75, 2.8F, Pieces.ORANGE);
        }
        Pieces.button(graphics, font, BagLayout.PREVIOUS, "Yellow", "‹");
        Pieces.button(graphics, font, BagLayout.NEXT, "Yellow", "›");
        Pieces.center(graphics, font, "配方", new Frame(732, 152, 126, 58), 2.4F, Pieces.ORANGE);
        var ghost = selected == null ? List.<ItemStack>of() : selected.ingredients();
        for (int i = 0; i < 4; i++) {
            var slot = menu.getInputGridSlots().get(i);
            ItemStack ingredient = slot.getItem();
            Pieces.stack(graphics, font, ingredient.isEmpty() && i < ghost.size() ? ghost.get(i) : ingredient,
                    BagLayout.ingredient(i), false);
        }
        Pieces.frame(graphics, "YYCommon/InvBg", "normal", new Frame(746, 369, 131, 61));
        Pieces.center(graphics, font, Integer.toString(count), new Frame(746, 369, 131, 61), 3.6F, Pieces.WHITE);
        Pieces.center(graphics, font, "−", BagLayout.MINUS, 5F, Pieces.ORANGE);
        Pieces.center(graphics, font, "+", BagLayout.PLUS, 5F, 0xFF92CA3A);
        Pieces.center(graphics, font, "⏭", BagLayout.MAX, 3.0F, 0xFFFF634F);
        Pieces.button(graphics, font, BagLayout.MAKE, "Green", pending > 0 ? "制作中…" : "制作");
    }

    boolean click(Minecraft minecraft, LocalPlayer player, InventoryMenu menu, int x, int y, boolean shift) {
        refresh(player, menu);
        cancel();
        if (BagLayout.FILTER.contains(x, y)) {
            craftableOnly = !craftableOnly;
            filter();
            return true;
        }
        if (BagLayout.PREVIOUS.contains(x, y) || BagLayout.NEXT.contains(x, y)) {
            return scroll(BagLayout.PREVIOUS.contains(x, y) ? 1 : -1);
        }
        if (BagLayout.MINUS.contains(x, y) || BagLayout.PLUS.contains(x, y) || BagLayout.MAX.contains(x, y)) {
            count = BagLayout.MAX.contains(x, y) ? 64 : Math.clamp(count + (BagLayout.PLUS.contains(x, y) ? 1 : -1), 1, 64);
            return true;
        }
        if (BagLayout.MAKE.contains(x, y)) {
            if (menu.getCarried().isEmpty() && (selected != null || menu.getResultSlot().hasItem())) {
                pending = count;
                bulk = shift || count == 64;
            }
            return true;
        }
        for (int i = 0; i < PER_PAGE && offset + i < visible.size(); i++) {
            if (BagLayout.recipe(i).contains(x, y)) {
                selected = visible.get(offset + i);
                count = 1;
                return true;
            }
        }
        return false;
    }

    boolean scroll(double vertical) {
        int last = visible.isEmpty() ? 0 : (visible.size() - 1) / PER_PAGE * PER_PAGE;
        offset = Math.clamp(offset + (vertical > 0 ? -PER_PAGE : PER_PAGE), 0, last);
        return true;
    }

    void tick(Minecraft minecraft, LocalPlayer player, InventoryMenu menu) {
        if (pending == 0) {
            return;
        }
        ItemStack result = menu.getResultSlot().getItem();
        if (!menu.getCarried().isEmpty()) {
            cancel();
            return;
        }
        if (result.isEmpty() || selected != null && !ItemStack.isSameItem(result, selected.output())) {
            if (selected != null && !placing) {
                minecraft.gameMode.handlePlaceRecipe(menu.containerId, selected.entry().id(), bulk);
                placing = true;
            }
            if (++wait > 25) {
                cancel();
            }
            return;
        }
        placing = false;
        wait = 0;
        if (bulk) {
            minecraft.gameMode.handleContainerInput(menu.containerId, InventoryMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
            cancel();
            return;
        }
        int destination = destination(menu, result);
        if (destination < 0) {
            cancel();
            return;
        }
        var game = minecraft.gameMode;
        game.handleContainerInput(menu.containerId, InventoryMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        if (!menu.getCarried().isEmpty()) {
            game.handleContainerInput(menu.containerId, destination, 0, ContainerInput.PICKUP, player);
        }
        pending--;
    }

    private static int destination(InventoryMenu menu, ItemStack stack) {
        int empty = -1;
        for (int i = InventoryMenu.INV_SLOT_START; i < InventoryMenu.USE_ROW_SLOT_END; i++) {
            var slot = menu.getSlot(i);
            ItemStack current = slot.getItem();
            if (current.isEmpty()) {
                if (empty < 0) {
                    empty = i;
                }
            } else if (ItemStack.isSameItemSameComponents(current, stack)
                    && slot.getMaxStackSize(stack) - current.getCount() >= stack.getCount()) {
                return i;
            }
        }
        return empty;
    }

    void cancel() {
        pending = 0;
        wait = 0;
        placing = false;
    }

    Preview previewAt(int x, int y) {
        for (int i = 0; i < PER_PAGE && offset + i < visible.size(); i++) {
            Frame area = BagLayout.recipe(i);
            if (area.contains(x, y)) {
                return new Preview(area, visible.get(offset + i).output());
            }
        }
        if (selected != null && BagLayout.RESULT.contains(x, y)) {
            return new Preview(BagLayout.RESULT, selected.output());
        }
        if (selected != null) {
            for (int i = 0; i < selected.ingredients().size(); i++) {
                Frame area = BagLayout.ingredient(i);
                if (area.contains(x, y)) {
                    return new Preview(area, selected.ingredients().get(i));
                }
            }
        }
        return null;
    }

    private void refresh(LocalPlayer player, InventoryMenu menu) {
        var collections = player.getRecipeBook().getCollections();
        int revision = player.getInventory().getTimesChanged();
        if (source == collections && revision == inventoryRevision) {
            return;
        }
        source = collections;
        inventoryRevision = revision;
        RecipeDisplayId selection = selected == null ? null : selected.entry().id();
        var items = new StackedItemContents();
        player.getInventory().fillStackedContents(items);
        for (var slot : menu.getInputGridSlots()) {
            items.accountSimpleStack(slot.getItem());
        }
        var context = SlotDisplayContext.fromLevel(player.level());
        List<Choice> collected = new ArrayList<>();
        selected = null;
        for (var collection : collections) {
            for (var recipe : collection.getRecipes()) {
                List<SlotDisplay> ingredients = ingredients(recipe.display());
                if (ingredients.isEmpty()) {
                    continue;
                }
                var result = recipe.resultItems(context);
                if (result.isEmpty()) {
                    continue;
                }
                List<ItemStack> preview = ingredients.stream().map(ingredient -> ingredient.resolveForStacks(context))
                        .map(stacks -> stacks.isEmpty() ? ItemStack.EMPTY : stacks.getFirst()).toList();
                var choice = new Choice(recipe, result.getFirst(), preview, recipe.canCraft(items));
                collected.add(choice);
                if (recipe.id().equals(selection)) {
                    selected = choice;
                }
            }
        }
        recipes = List.copyOf(collected);
        updateVisible();
    }

    private void filter() {
        offset = 0;
        updateVisible();
    }

    private void updateVisible() {
        visible = craftableOnly ? recipes.stream().filter(Choice::craftable).toList() : recipes;
        if (offset >= visible.size()) {
            offset = 0;
        }
    }

    private static List<SlotDisplay> ingredients(RecipeDisplay display) {
        if (display instanceof ShapelessCraftingRecipeDisplay recipe && recipe.ingredients().size() <= 4) {
            return recipe.ingredients();
        }
        if (display instanceof ShapedCraftingRecipeDisplay recipe && recipe.width() <= 2 && recipe.height() <= 2) {
            if (recipe.width() == 1 && recipe.height() == 2) {
                return List.of(recipe.ingredients().get(0), SlotDisplay.Empty.INSTANCE, recipe.ingredients().get(1));
            }
            return recipe.ingredients();
        }
        return List.of();
    }

    record Preview(Frame area, ItemStack stack) {
    }

    private record Choice(RecipeDisplayEntry entry, ItemStack output, List<ItemStack> ingredients, boolean craftable) {
    }
}
