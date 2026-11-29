package com.micheanl.netcraftmod.client.gui;

record Strip(float x, float y, float scale, Frame[] slots, Frame[] durability,
        Frame health, Frame hunger, Frame heart, Frame food, Frame experience, Frame level) {
    static final int COUNT = 9;
    private static final int SLOT = 93;
    private static final float PITCH = 97.25F;
    private static final int REFERENCE_WIDTH = 677;
    private static final int WIDTH = Math.round((COUNT - 1) * PITCH) + SLOT;

    static Strip arrange(int viewportWidth, int viewportHeight) {
        float scale = Math.min(1.0F / 3.0F, Math.max(1, viewportWidth - 8) / (float) (WIDTH + 10));
        float x = (viewportWidth - WIDTH * scale) / 2;
        float y = viewportHeight - (SLOT + 8) * scale;
        Frame[] slots = new Frame[COUNT];
        Frame[] durability = new Frame[COUNT];
        for (int i = 0; i < COUNT; i++) {
            int left = Math.round(i * PITCH);
            slots[i] = new Frame(left, 0, SLOT, SLOT);
            durability[i] = new Frame(left + 11, 76, 70, 5);
        }
        int extra = WIDTH - REFERENCE_WIDTH;
        int half = extra / 2;
        return new Strip(x, y, scale, slots, durability,
                new Frame(43, -55, 284 + half, 18), new Frame(384 + half, -55, 285 + extra - half, 18),
                new Frame(10, -59, 29, 26), new Frame(350 + half, -59, 31, 26),
                new Frame(66, -28, WIDTH - 76, 20), new Frame(20, -28, 40, 20));
    }

    boolean covers(double x, double y) {
        int localX = (int) Math.floor((x - this.x) / scale);
        int localY = (int) Math.floor((y - this.y) / scale);
        return slot(x, y) >= 0 || health.contains(localX, localY) || hunger.contains(localX, localY)
                || heart.contains(localX, localY) || food.contains(localX, localY)
                || experience.contains(localX, localY) || level.contains(localX, localY);
    }

    int slot(double x, double y) {
        double localX = (x - this.x) / scale;
        double localY = (y - this.y) / scale;
        if (localY < 0 || localY >= SLOT || localX < 0 || localX >= WIDTH) {
            return -1;
        }
        int pixel = (int) localX;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].contains(pixel, (int) localY)) {
                return i;
            }
        }
        return -1;
    }
}
