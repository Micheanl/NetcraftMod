package com.micheanl.netcraftmod.client.gui;

record Frame(int x, int y, int width, int height) {
    int right() {
        return x + width;
    }

    boolean contains(int pointX, int pointY) {
        return pointX >= x && pointX < right() && pointY >= y && pointY < y + height;
    }
}
