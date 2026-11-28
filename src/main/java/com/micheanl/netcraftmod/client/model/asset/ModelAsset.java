package com.micheanl.netcraftmod.client.model.asset;

import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.List;

public record ModelAsset(Scene scene, List<Surface> surfaces, String animation, double scale) {
    public ModelAsset {
        surfaces = List.copyOf(surfaces);
    }
}
