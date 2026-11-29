package com.micheanl.netcraftmod.client.interaction;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class Targeting {
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static HitResult hovered;

    private Targeting() {
    }

    public static HitResult hovered() {
        return hovered;
    }

    public static boolean update(Minecraft minecraft, float partialTick) {
        if (!Cursor.accepts(minecraft)) {
            hovered = null;
            return false;
        }

        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        var camera = minecraft.gameRenderer.mainCamera();
        if (level == null || player == null || camera.entity() != player || !camera.isInitialized()) {
            hovered = null;
            return false;
        }

        var ray = Sightline.through(camera.position(), camera.getViewRotationProjectionMatrix(PROJECTION), Cursor.position());
        if (ray == null) {
            hovered = null;
            return false;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        AttackRange weaponRange = player.getActiveItem().get(DataComponents.ATTACK_RANGE);
        double reach = Math.max(player.entityInteractionRange(), player.blockInteractionRange());
        if (weaponRange != null) {
            reach = Math.max(reach, weaponRange.effectiveMaxRange(player) + weaponRange.hitboxMargin());
        }

        HitResult closest = closest(level, player, ray, Math.max(eye.distanceTo(ray.start()) + reach + 1, 32.0));
        hovered = closest;
        Vec3 point = closest.getLocation();
        boolean extended = closest instanceof EntityHitResult && weaponRange != null && weaponRange.isInRange(player, point);
        HitResult available = Reach.contains(eye, closest, player.blockInteractionRange(), player.entityInteractionRange(), extended,
                () -> trace(level, player, eye, point, ClipContext.Block.COLLIDER))
                ? closest : miss(closest.getLocation(), ray.direction());
        minecraft.hitResult = available;
        minecraft.crosshairPickEntity = available instanceof EntityHitResult entity ? entity.getEntity() : null;
        if (Facing.aims(minecraft, player)) {
            face(player, eye, aimPoint(ray, hovered, player.getY()));
        }
        return true;
    }

    private static HitResult closest(ClientLevel level, LocalPlayer player, Sightline ray, double distance) {
        Vec3 end = ray.end(distance);
        BlockHitResult block = trace(level, player, ray.start(), end, ClipContext.Block.OUTLINE);
        Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        var search = new AABB(ray.start(), stop).inflate(1.0);
        var entity = ProjectileUtil.getEntityHitResult(player, ray.start(), stop, search,
                EntitySelector.CAN_BE_PICKED, ray.start().distanceToSqr(stop));
        return entity == null ? block : entity;
    }

    private static BlockHitResult trace(ClientLevel level, LocalPlayer player, Vec3 from, Vec3 to, ClipContext.Block shape) {
        return level.clip(new ClipContext(from, to, shape, ClipContext.Fluid.NONE, player));
    }

    private static Vec3 aimPoint(Sightline ray, HitResult hit, double height) {
        if (hit.getType() == HitResult.Type.MISS && ray.direction().y < -0.001) {
            double distance = (height - ray.start().y) / ray.direction().y;
            if (distance > 0.0 && distance < 96.0) {
                return ray.end(distance);
            }
        }
        return hit.getLocation();
    }

    private static void face(LocalPlayer player, Vec3 eye, Vec3 target) {
        Vec3 offset = target.subtract(eye);
        if (offset.horizontalDistanceSqr() < 0.04) {
            return;
        }

        float yaw = (float) (Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(offset.y, Math.sqrt(offset.horizontalDistanceSqr())));
        player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()));
        player.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
    }

    private static BlockHitResult miss(Vec3 point, Vec3 direction) {
        return BlockHitResult.miss(point, Direction.getApproximateNearest(direction), BlockPos.containing(point));
    }
}
