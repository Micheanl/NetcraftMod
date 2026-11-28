package com.micheanl.netcraftmod.client.model.render;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public record HeadTurn(float yaw, float pitch) {
    public HeadTurn {
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)) {
            throw new IllegalArgumentException("Head yaw and pitch must be finite");
        }
    }

    public Matrix4f orient(Matrix4fc bone) {
        return new Matrix4f()
                .translation(bone.getTranslation(new Vector3f()))
                .rotateY((float) Math.toRadians(-yaw))
                .rotateX((float) Math.toRadians(pitch));
    }
}
