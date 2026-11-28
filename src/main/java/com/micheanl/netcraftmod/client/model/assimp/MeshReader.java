package com.micheanl.netcraftmod.client.model.assimp;

import com.micheanl.netcraftmod.client.model.scene.Mesh;
import java.util.ArrayList;
import java.util.Arrays;
import org.lwjgl.assimp.AIBone;
import org.lwjgl.assimp.AIMesh;

final class MeshReader {
    private static final int INFLUENCES = 4;

    Mesh read(AIMesh mesh, HierarchyReader.Hierarchy hierarchy) {
        int vertexCount = mesh.mNumVertices();
        float[] positions = new float[Math.multiplyExact(vertexCount, 3)];
        float[] normals = new float[positions.length];
        float[] uv = new float[Math.multiplyExact(vertexCount, 2)];
        float[] colors = new float[Math.multiplyExact(vertexCount, 4)];
        Arrays.fill(colors, 1.0F);
        var nativePositions = mesh.mVertices();
        var nativeNormals = mesh.mNormals();
        var nativeUv = mesh.mTextureCoords(0);
        var nativeColors = mesh.mColors(0);
        for (int vertex = 0; vertex < vertexCount; vertex++) {
            var position = nativePositions.get(vertex);
            int xyz = vertex * 3;
            positions[xyz] = position.x();
            positions[xyz + 1] = position.y();
            positions[xyz + 2] = position.z();

            if (nativeNormals != null) {
                var normal = nativeNormals.get(vertex);
                normals[xyz] = normal.x();
                normals[xyz + 1] = normal.y();
                normals[xyz + 2] = normal.z();
            }
            if (nativeUv != null) {
                var coordinate = nativeUv.get(vertex);
                uv[vertex * 2] = coordinate.x();
                uv[vertex * 2 + 1] = coordinate.y();
            }
            if (nativeColors != null) {
                var color = nativeColors.get(vertex);
                int rgba = vertex * 4;
                colors[rgba] = color.r();
                colors[rgba + 1] = color.g();
                colors[rgba + 2] = color.b();
                colors[rgba + 3] = color.a();
            }
        }

        int[] joints = new int[Math.multiplyExact(vertexCount, INFLUENCES)];
        float[] weights = new float[joints.length];
        int[] counts = new int[vertexCount];
        var bones = new ArrayList<Mesh.Bone>(mesh.mNumBones());
        for (int joint = 0; joint < mesh.mNumBones(); joint++) {
            AIBone bone = AIBone.create(mesh.mBones().get(joint));
            int node = hierarchy.resolve(bone.mName().dataString());
            int paletteIndex = 0;
            if (node >= 0) {
                bones.add(new Mesh.Bone(node, Transforms.matrix(bone.mOffsetMatrix())));
                paletteIndex = bones.size();
            }
            var nativeWeights = bone.mWeights();
            for (int i = 0; i < bone.mNumWeights(); i++) {
                var weight = nativeWeights.get(i);
                int vertex = weight.mVertexId();
                float value = weight.mWeight();
                if (value <= 0.0F) {
                    continue;
                }
                if (vertex < 0 || vertex >= vertexCount || !Float.isFinite(value) || counts[vertex] == INFLUENCES) {
                    throw new IllegalArgumentException("Invalid bone weights in mesh " + mesh.mName().dataString());
                }
                int offset = vertex * INFLUENCES + counts[vertex]++;
                joints[offset] = paletteIndex;
                weights[offset] = value;
            }
        }

        for (int vertex = 0; vertex < vertexCount; vertex++) {
            int offset = vertex * INFLUENCES;
            if (counts[vertex] == 0) {
                weights[offset] = 1.0F;
                continue;
            }
            float total = 0.0F;
            for (int i = 0; i < counts[vertex]; i++) {
                total += weights[offset + i];
            }
            for (int i = 0; i < counts[vertex]; i++) {
                weights[offset + i] /= total;
            }
        }

        int[] indices = new int[Math.multiplyExact(mesh.mNumFaces(), 3)];
        var faces = mesh.mFaces();
        for (int i = 0; i < faces.capacity(); i++) {
            var face = faces.get(i);
            if (face.mNumIndices() != 3) {
                throw new IllegalArgumentException("Expected a triangulated DirectX mesh");
            }
            face.mIndices().get(indices, i * 3, 3);
        }
        for (int index : indices) {
            if (index < 0 || index >= vertexCount) {
                throw new IllegalArgumentException("Invalid DirectX mesh vertex index");
            }
        }
        return new Mesh(mesh.mMaterialIndex(), positions, normals, uv, colors, indices, joints, weights, bones);
    }
}
