package com.micheanl.netcraftmod.client.gui;

record Panel(float x, float y, float scale, boolean minimized) {
    static final int WIDTH = 661;
    static final int HEIGHT = 461;
    static final int COLUMNS = 13;
    static final int PICKER_SIZE = COLUMNS * 4;
    static final Frame OPEN = new Frame(0, 0, 71, 70);
    static final Frame SETTINGS = new Frame(494, 12, 44, 42);
    static final Frame MINIMIZE = new Frame(553, 12, 42, 42);
    static final Frame RESIZE = new Frame(610, 12, 41, 42);
    static final Frame FILTERS = new Frame(449, 64, 212, 183);
    static final Frame PRIVATE = new Frame(21, 403, 614, 44);
    static final Frame MESSAGES = new Frame(12, 77, 637, 300);
    private static final int MARGIN = 16;

    static Panel place(int width, int height, boolean minimized, boolean enlarged) {
        Strip strip = Strip.arrange(width, height);
        float stripTop = strip.y() + strip.heart().y() * strip.scale();
        if (minimized) {
            float scale = Math.min(1F / 3, Math.max(1, Math.min(width, height) - 6) / 100F);
            float x = 20 * scale;
            float bottom = x + OPEN.right() * scale >= strip.x() ? stripTop : height;
            return new Panel(x, Math.max(0, bottom - (OPEN.height() + MARGIN) * scale), scale, true);
        }
        Corner.Placement corner = Corner.Placement.arrange(width, height, strip);
        int leftWidth = Math.min(width, Math.max(1, (int) corner.x(false) - 2));
        float bottom = height;
        float preferred = enlarged ? 0.4F : 1F / 3;
        float scale = fit(leftWidth, bottom, preferred);
        if ((WIDTH + 12) * scale >= strip.x()) {
            bottom = stripTop;
            scale = fit(leftWidth, bottom, preferred);
        }
        return new Panel(2 * scale, Math.max(0, bottom - (HEIGHT + MARGIN) * scale), scale, false);
    }

    private static float fit(int width, float bottom, float preferred) {
        float available = Math.min(Math.max(1, width - 4) / (WIDTH + 2F), Math.max(1, bottom - 4) / (HEIGHT + MARGIN));
        return Math.min(preferred, available);
    }

    static Frame tab(int index) {
        return new Frame(20 + 73 * index, 12, 62, 42);
    }

    static Frame contact(int index) {
        return new Frame(18, 84 + 34 * index, 194, 30);
    }

    static Frame filter(int index) {
        return new Frame(FILTERS.x() + 11, FILTERS.y() + 12 + 45 * index, 196, 31);
    }

    static Frame field(boolean picker) {
        return picker ? new Frame(0, 121, 517, 54) : new Frame(0, 403, 478, 44);
    }

    static Frame emoji(boolean picker) {
        return picker ? new Frame(517, 121, 46, 50) : new Frame(501, 403, 48, 44);
    }

    static Frame send(boolean picker) {
        return picker ? new Frame(581, 121, 80, 54) : new Frame(565, 403, 82, 44);
    }

    static Frame expression(int index) {
        return new Frame(1 + index % COLUMNS * 50, 175 + index / COLUMNS * 72, 50, 72);
    }

    int localX(double screenX) {
        return (int) Math.floor((screenX - x) / scale);
    }

    int localY(double screenY) {
        return (int) Math.floor((screenY - y) / scale);
    }

    int screenX(int localX) {
        return Math.round(x + localX * scale);
    }

    int screenY(int localY) {
        return Math.round(y + localY * scale);
    }

    boolean covers(int x, int y) {
        if (minimized) {
            return OPEN.contains(x, y);
        }
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }
}
