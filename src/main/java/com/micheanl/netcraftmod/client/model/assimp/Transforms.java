package com.micheanl.netcraftmod.client.model.assimp;

import org.joml.Matrix4f;
import org.lwjgl.assimp.AIMatrix4x4;

final class Transforms {
    private Transforms() {
    }

    static Matrix4f matrix(AIMatrix4x4 source) {
        return new Matrix4f(
                source.a1(), source.b1(), source.c1(), source.d1(),
                source.a2(), source.b2(), source.c2(), source.d2(),
                source.a3(), source.b3(), source.c3(), source.d3(),
                source.a4(), source.b4(), source.c4(), source.d4()
        );
    }
}
