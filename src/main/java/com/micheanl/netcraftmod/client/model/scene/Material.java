package com.micheanl.netcraftmod.client.model.scene;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public record Material(String name, Vector4fc color, Vector3fc emissive, Vector3fc specular, float shininess,
                       String texture, String opacityTexture, boolean doubleSided) {
    public Material {
        color = new Vector4f(color);
        emissive = new Vector3f(emissive);
        specular = new Vector3f(specular);
    }
}
