package com.micheanl.netcraftmod.client.interaction;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

record Sightline(Vec3 start, Vec3 direction) {
    static Sightline through(Vec3 camera, Matrix4fc projection, Cursor.Position position) {
        float x = (float) (position.x() * 2.0 - 1.0);
        float y = (float) (1.0 - position.y() * 2.0);
        var near = new Matrix4f(projection).invert().transformProject(new Vector3f(x, y, 0.5F));
        if (!near.isFinite() || near.lengthSquared() == 0.0F) {
            return null;
        }
        return new Sightline(camera, new Vec3(near.normalize()));
    }

    Vec3 end(double distance) {
        return start.add(direction.scale(distance));
    }
}
