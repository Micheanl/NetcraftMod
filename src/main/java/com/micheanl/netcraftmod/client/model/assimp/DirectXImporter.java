package com.micheanl.netcraftmod.client.model.assimp;

import com.micheanl.netcraftmod.client.model.scene.Animation;
import com.micheanl.netcraftmod.client.model.scene.Material;
import com.micheanl.netcraftmod.client.model.scene.Mesh;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.lwjgl.assimp.AIAnimation;
import org.lwjgl.assimp.AIMaterial;
import org.lwjgl.assimp.AIMesh;
import org.lwjgl.assimp.AIScene;
import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.assimp.Assimp.*;

public final class DirectXImporter {
    private static final int MAX_FILE_BYTES = 64 * 1024 * 1024;
    private static final int FLAGS = aiProcess_Triangulate
            | aiProcess_GenSmoothNormals | aiProcess_LimitBoneWeights
            | aiProcess_SortByPType | aiProcess_FlipUVs;

    private final HierarchyReader hierarchyReader = new HierarchyReader();
    private final MeshReader meshReader = new MeshReader();
    private final MaterialReader materialReader = new MaterialReader();
    private final AnimationReader animationReader = new AnimationReader();

    public Scene read(InputStream source) throws IOException {
        return read(source, false);
    }

    public Scene read(InputStream source, boolean allowSkeleton) throws IOException {
        byte[] bytes = source.readNBytes(MAX_FILE_BYTES + 1);
        if (bytes.length < 16 || bytes.length > MAX_FILE_BYTES
                || bytes[0] != 'x' || bytes[1] != 'o' || bytes[2] != 'f' || bytes[3] != ' ') {
            throw new IOException("Invalid DirectX .x header or file size");
        }
        ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
        try {
            buffer.put(bytes).flip();
            AIScene scene = aiImportFileFromMemory(buffer, FLAGS, "x");
            if (scene == null) {
                throw new IOException("Assimp rejected the DirectX scene: " + aiGetErrorString());
            }
            try {
                return copy(scene, allowSkeleton);
            } catch (IllegalArgumentException error) {
                throw new IOException("Invalid DirectX scene: " + error.getMessage(), error);
            } finally {
                aiReleaseImport(scene);
            }
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }

    private Scene copy(AIScene source, boolean allowSkeleton) {
        boolean hasMeshes = source.mNumMeshes() > 0 && (source.mFlags() & AI_SCENE_FLAGS_INCOMPLETE) == 0;
        boolean skeleton = source.mNumMeshes() == 0 && (source.mNumAnimations() > 0 || allowSkeleton);
        if (source.mRootNode() == null || (!hasMeshes && !skeleton)) {
            throw new IllegalArgumentException("The scene has no complete meshes or skeletal animations");
        }
        var hierarchy = hierarchyReader.read(source.mRootNode());
        var meshes = new ArrayList<Mesh>(source.mNumMeshes());
        for (int i = 0; i < source.mNumMeshes(); i++) {
            meshes.add(meshReader.read(AIMesh.create(source.mMeshes().get(i)), hierarchy));
        }
        var materials = new ArrayList<Material>(source.mNumMaterials());
        for (int i = 0; i < source.mNumMaterials(); i++) {
            materials.add(materialReader.read(AIMaterial.create(source.mMaterials().get(i)), i));
        }
        for (var node : hierarchy.nodes()) {
            for (int mesh : node.meshes()) {
                if (mesh < 0 || mesh >= meshes.size()) {
                    throw new IllegalArgumentException("Invalid mesh index in " + node.name());
                }
            }
        }
        for (Mesh mesh : meshes) {
            if (mesh.material() < 0 || mesh.material() >= materials.size()) {
                throw new IllegalArgumentException("Invalid mesh material index");
            }
        }
        var animations = new LinkedHashMap<String, Animation>();
        for (int i = 0; i < source.mNumAnimations(); i++) {
            AIAnimation animation = AIAnimation.create(source.mAnimations().get(i));
            String name = animation.mName().dataString();
            if (name.isBlank() || animations.containsKey(name)) {
                name = "animation_" + i;
            }
            animations.put(name, animationReader.read(animation, hierarchy));
        }
        return new Scene(hierarchy.nodes(), meshes, materials, animations, List.copyOf(hierarchy.unresolved()));
    }
}
