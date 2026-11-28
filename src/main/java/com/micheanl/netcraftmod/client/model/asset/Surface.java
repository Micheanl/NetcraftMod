package com.micheanl.netcraftmod.client.model.asset;

import org.joml.Vector3fc;
import org.joml.Vector4fc;

public record Surface(Vector4fc color, Vector3fc emissive, Vector3fc specular, float shininess,
                      Image texture, Image opacityTexture, int opacityChannel,
                      AlphaMode alphaMode, float cutoff, boolean doubleSided) {
    public Surface withTexture(Image image) {
        return new Surface(color, emissive, specular, shininess, image, opacityTexture, opacityChannel, alphaMode, cutoff, doubleSided);
    }

    public enum AlphaMode {
        OPAQUE, CUTOUT, BLEND
    }
}
