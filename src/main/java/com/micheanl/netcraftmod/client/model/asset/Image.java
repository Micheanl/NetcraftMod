package com.micheanl.netcraftmod.client.model.asset;

public record Image(int width, int height, byte[] rgba) {
    public static final Image WHITE = new Image(1, 1, new byte[]{-1, -1, -1, -1});
}
