package com.micheanl.netcraftmod.client.model.asset;

import com.micheanl.netcraftmod.client.model.scene.Animation;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.List;

public record ModelAsset(Scene scene, List<Surface> surfaces, String animation, double scale) {
    public ModelAsset {
        surfaces = List.copyOf(surfaces);
    }

    public Animation selectAnimation(String name) {
        String clip = name == null ? animation : name;
        return clip == null ? null : scene.animations().get(clip);
    }
}
