package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Surface;
import com.micheanl.netcraftmod.client.model.scene.Rig;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record Assembly(List<Surface> surfaces, Map<String, Part> parts) {
    public static final Assembly EMPTY = new Assembly(null, Map.of());

    public Assembly {
        surfaces = surfaces == null ? null : List.copyOf(surfaces);
        parts = Map.copyOf(parts);
    }

    public record Part(ModelAsset asset, int socket, Rig rig, Set<Integer> hidden, boolean headTurn) {
        public Part {
            hidden = Set.copyOf(hidden);
        }
    }
}
