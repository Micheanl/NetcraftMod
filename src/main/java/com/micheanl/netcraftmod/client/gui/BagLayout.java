package com.micheanl.netcraftmod.client.gui;

import net.minecraft.world.inventory.InventoryMenu;

record BagLayout(float x, float y, float scale) {
    static final Frame BODY = new Frame(0, 0, 1116, 600);
    static final Frame CLOSE = new Frame(1118, 0, 50, 47);
    static final Frame TITLE = new Frame(298, -72, 540, 103);
    static final Frame EXPAND = cell(32);
    static final Frame RECALL = cell(35);
    static final Frame MORE = new Frame(1021, 520, 53, 53);
    static final Frame SORT = new Frame(891, 520, 120, 53);
    static final Frame DELETE = new Frame(876, 520, 198, 53);
    static final Frame FIRST = new Frame(867, 362, 205, 54);
    static final Frame SECOND = new Frame(867, 437, 205, 54);
    static final Frame SHOP = new Frame(-63, 501, 121, 108);
    static final Frame CANDY = new Frame(52, 523, 191, 55);
    static final Frame CHEESE = new Frame(255, 523, 189, 55);
    static final Frame DIALOG = new Frame(315, 169, 486, 257);
    static final Frame CANCEL = new Frame(365, 333, 171, 59);
    static final Frame CONFIRM = new Frame(585, 333, 171, 59);
    static final Frame CHARACTER = new Frame(22, 46, 346, 522);
    static final Frame RECIPE = new Frame(615, 23, 481, 552);
    static final Frame RESULT = new Frame(986, 42, 94, 94);
    static final Frame FILTER = new Frame(324, 515, 218, 51);
    static final Frame MAKE = new Frame(712, 455, 287, 93);
    static final Frame MINUS = new Frame(648, 373, 59, 52);
    static final Frame PLUS = new Frame(921, 373, 59, 52);
    static final Frame MAX = new Frame(1006, 373, 55, 52);
    static final Frame PREVIOUS = new Frame(633, 152, 97, 58);
    static final Frame NEXT = new Frame(866, 152, 97, 58);

    static BagLayout fit(int width, int height) {
        float scale = Math.min(1f / 3, Math.min(Math.max(1, width - 8) / 1289f, Math.max(1, height - 8) / 691f));
        return new BagLayout((width - 1160 * scale) / 2, (height - 674 * scale) / 2 + 72 * scale, scale);
    }

    static Frame cell(int index) {
        return new Frame(40 + index % 9 * 115, 46 + index / 9 * 115, 108, 108);
    }

    static Frame tab(int index) {
        return new Frame(1114, 121 + index * 119, 107, 93);
    }

    static Frame armor(int row) {
        return new Frame(386, 46 + row * 89, 81, 81);
    }

    static Frame candidate(int index) {
        return new Frame(513 + index % 5 * 112, 113 + index / 5 * 112, 103, 103);
    }

    static Frame ingredient(int index) {
        return new Frame(634 + index * 115, 231, 98, 98);
    }

    static Frame recipe(int index) {
        return new Frame(20 + index % 4 * 122, 84 + index / 4 * 112, 105, 105);
    }

    static int packIndex(int index) {
        return index < 9 ? InventoryMenu.USE_ROW_SLOT_START + index : InventoryMenu.INV_SLOT_START + index - 9;
    }

    Frame screen(Frame frame) {
        return new Frame(Math.round(x + frame.x() * scale), Math.round(y + frame.y() * scale),
                Math.max(1, Math.round(frame.width() * scale)), Math.max(1, Math.round(frame.height() * scale)));
    }

    int localX(double coordinate) {
        return (int) Math.floor((coordinate - x) / scale);
    }

    int localY(double coordinate) {
        return (int) Math.floor((coordinate - y) / scale);
    }
}
