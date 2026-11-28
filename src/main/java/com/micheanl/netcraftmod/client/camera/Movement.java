package com.micheanl.netcraftmod.client.camera;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

public final class Movement {
    private Movement() {
    }

    public static Vec2 relative(Vec2 vector, float cameraYaw, float playerYaw) {
        if (vector.lengthSquared() == 0.0F) {
            return vector;
        }
        float angle = Mth.wrapDegrees(cameraYaw - playerYaw) * Mth.DEG_TO_RAD;
        float sine = Mth.sin(angle);
        float cosine = Mth.cos(angle);
        return new Vec2(vector.x * cosine - vector.y * sine, vector.y * cosine + vector.x * sine);
    }
}
