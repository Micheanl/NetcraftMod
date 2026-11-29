package com.micheanl.netcraftmod.client.player;

import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.render.Instance;
import com.micheanl.netcraftmod.client.model.scene.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Hands {
    private static final ContextKey<Map<HumanoidArm, Matrix4fc>> GRIPS =
            new ContextKey<>(Identifier.fromNamespaceAndPath(Netcraft.MODID, "player_grips"));
    private static final Pose POSE = new Pose();

    private Hands() {
    }

    static Matrix4f[] extract(AvatarRenderState state, ModelAsset body, Instance instance, double seconds,
                              Map<HumanoidArm, HandSockets.Socket> sockets) {
        if (sockets.isEmpty()) {
            return null;
        }
        Matrix4f[] pose = null;
        var grips = new EnumMap<HumanoidArm, Matrix4fc>(HumanoidArm.class);
        for (var entry : sockets.entrySet()) {
            var arm = entry.getKey();
            if (item(state, arm).isEmpty() || usesEye(state, arm)) {
                continue;
            }
            if (pose == null) {
                pose = POSE.sample(body.scene(), body.selectAnimation(instance.animation()), instance.playback(),
                        seconds, instance.transition());
            }
            var socket = entry.getValue();
            var grip = grip(pose[socket.node()], socket, body.scale(), instance.scale(), instance.yaw());
            if (grip != null) {
                grips.put(arm, grip);
            }
        }
        if (!grips.isEmpty()) {
            state.setRenderData(GRIPS, grips);
        }
        return pose;
    }

    public static boolean replaces(ArmedEntityRenderState state, HumanoidArm arm) {
        var grips = state.getRenderData(GRIPS);
        return state instanceof AvatarRenderState && grips != null && grips.containsKey(arm);
    }

    public static void submit(AvatarRenderState state, PoseStack stack, SubmitNodeCollector collector) {
        var grips = state.getRenderData(GRIPS);
        if (grips == null) {
            return;
        }
        grips.forEach((arm, transform) -> {
            stack.pushPose();
            if (state.isCrouching) {
                stack.translate(0.0, state.scale / 8.0, 0.0);
            }
            stack.mulPose(transform);
            item(state, arm).submit(stack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            stack.popPose();
        });
    }

    static Matrix4f grip(Matrix4fc bone, HandSockets.Socket socket, double modelScale, float entityScale, float yaw) {
        var rotation = new Quaternionf();
        if (bone.determinant3x3() < 0.0F) {
            new Matrix4f(bone).scale(-1.0F, 1.0F, 1.0F).getUnnormalizedRotation(rotation);
        } else {
            bone.getUnnormalizedRotation(rotation);
        }
        rotation.normalize();
        if (!rotation.isFinite() || !bone.isFinite()) {
            return null;
        }
        var translation = bone.getTranslation(new Vector3f()).mul((float) modelScale);
        return new Matrix4f().rotationY((float) Math.toRadians(yaw)).scale(entityScale)
                .translate(translation).rotate(rotation).mul(socket.transform());
    }

    private static boolean usesEye(AvatarRenderState state, HumanoidArm arm) {
        return state.isUsingItem && state.useItemHand.asArm(state.mainArm) == arm
                && state.swingAnimation < 1.0E-5F && !state.heldOnHead.isEmpty();
    }

    private static ItemStackRenderState item(AvatarRenderState state, HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? state.leftHandItemState : state.rightHandItemState;
    }
}
