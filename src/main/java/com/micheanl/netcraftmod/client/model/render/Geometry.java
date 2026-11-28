package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.scene.Mesh;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.device.GpuDevice;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.lwjgl.system.MemoryUtil;

record Geometry(GpuBuffer vertices, GpuBuffer indices, int indexCount, Vector3fc center) implements AutoCloseable {
    static Geometry upload(GpuDevice device, Mesh mesh) {
        var vertexData = MemoryUtil.memAlloc(Math.multiplyExact(mesh.vertexCount(), Pipelines.VERTEX.getVertexSize()));
        try {
            for (int vertex = 0; vertex < mesh.vertexCount(); vertex++) {
                for (int axis = 0; axis < 3; axis++) {
                    vertexData.putFloat(mesh.positions()[vertex * 3 + axis]);
                }
                for (int axis = 0; axis < 3; axis++) {
                    vertexData.putFloat(mesh.normals()[vertex * 3 + axis]);
                }
                vertexData.putFloat(mesh.uv()[vertex * 2]);
                vertexData.putFloat(mesh.uv()[vertex * 2 + 1]);
                for (int influence = 0; influence < 4; influence++) {
                    vertexData.putInt(mesh.joints()[vertex * 4 + influence]);
                }
                for (int influence = 0; influence < 4; influence++) {
                    vertexData.putFloat(mesh.weights()[vertex * 4 + influence]);
                }
                for (int channel = 0; channel < 4; channel++) {
                    vertexData.putFloat(mesh.colors()[vertex * 4 + channel]);
                }
            }

            var indexData = MemoryUtil.memAlloc(Math.multiplyExact(mesh.indices().length, Integer.BYTES));
            try {
                indexData.asIntBuffer().put(mesh.indices());
                GpuBuffer vertices = device.createBuffer(() -> "DirectX mesh vertices", GpuBuffer.USAGE_VERTEX, vertexData.flip());
                try {
                    GpuBuffer indices = device.createBuffer(() -> "DirectX mesh indices", GpuBuffer.USAGE_INDEX, indexData);
                    return new Geometry(vertices, indices, mesh.indices().length, center(mesh));
                } catch (RuntimeException | Error error) {
                    vertices.close();
                    throw error;
                }
            } finally {
                MemoryUtil.memFree(indexData);
            }
        } finally {
            MemoryUtil.memFree(vertexData);
        }
    }

    private static Vector3fc center(Mesh mesh) {
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        Vector3f position = new Vector3f();
        float[] coordinates = mesh.positions();
        for (int i = 0; i < coordinates.length; i += 3) {
            position.set(coordinates[i], coordinates[i + 1], coordinates[i + 2]);
            min.min(position);
            max.max(position);
        }
        return min.lerp(max, 0.5F);
    }

    @Override
    public void close() {
        vertices.close();
        indices.close();
    }
}
