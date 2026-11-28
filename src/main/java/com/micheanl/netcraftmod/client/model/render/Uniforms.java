package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.asset.Surface;
import com.micheanl.netcraftmod.client.model.scene.Mesh;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.lwjgl.system.MemoryStack;

final class Uniforms {
    static final int MAX_BONES = 252;
    private static final int HEADER_BYTES = 144;
    private static final int MATRIX_BYTES = 64;
    private static final int BUFFER_BYTES = HEADER_BYTES + (MAX_BONES + 1) * MATRIX_BYTES;

    GpuBuffer create(GpuDevice device) {
        return device.createBuffer(() -> "DirectX mesh palette", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, BUFFER_BYTES);
    }

    void upload(CommandEncoder encoder, GpuBuffer uniform, Matrix4fc view, Surface material,
                Mesh mesh, int node, Matrix4f[] globals, int lightCoords, Vector3fc lightDirection) {
        int usedBytes = HEADER_BYTES + (mesh.bones().size() + 1) * MATRIX_BYTES;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var bytes = stack.malloc(usedBytes);
            view.get(0, bytes);
            material.color().get(MATRIX_BYTES, bytes);
            bytes.putFloat(80, material.alphaMode().ordinal());
            bytes.putFloat(84, material.cutoff());
            bytes.putFloat(88, material.opacityChannel());
            bytes.putFloat(92, LightCoordsUtil.block(lightCoords) * 16.0F);
            lightDirection.get(96, bytes);
            bytes.putFloat(108, LightCoordsUtil.sky(lightCoords) * 16.0F);
            material.emissive().get(112, bytes);
            bytes.putFloat(124, 0.0F);
            material.specular().get(128, bytes);
            bytes.putFloat(140, material.shininess());
            globals[node].get(HEADER_BYTES, bytes);
            Matrix4f joint = new Matrix4f();
            for (int i = 0; i < mesh.bones().size(); i++) {
                var bone = mesh.bones().get(i);
                globals[bone.node()].mul(bone.inverseBind(), joint);
                joint.get(HEADER_BYTES + (i + 1) * MATRIX_BYTES, bytes);
            }
            encoder.writeToBuffer(uniform.slice(0, usedBytes), bytes);
        }
    }
}
