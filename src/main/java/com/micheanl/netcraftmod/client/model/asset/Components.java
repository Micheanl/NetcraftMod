package com.micheanl.netcraftmod.client.model.asset;

import com.micheanl.netcraftmod.client.model.scene.Material;
import com.micheanl.netcraftmod.client.model.scene.Mesh;
import com.micheanl.netcraftmod.client.model.scene.Node;
import com.micheanl.netcraftmod.client.model.scene.Rig;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import java.util.ArrayList;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

final class Components {
    ModelAsset add(Identifier id, ModelAsset body, Map<String, Identifier> sources, Map<Identifier, ModelAsset> assets) {
        var scene = body.scene();
        var nodes = new ArrayList<>(scene.nodes());
        var meshes = new ArrayList<>(scene.meshes());
        var materials = new ArrayList<>(scene.materials());
        var surfaces = new ArrayList<>(body.surfaces());
        for (var entry : sources.entrySet()) {
            String slot = entry.getKey();
            Identifier source = entry.getValue();
            ModelAsset component = assets.get(source);
            if (slot.isBlank() || source.equals(id) || component == null) {
                throw new IllegalArgumentException("Invalid body component " + slot + ": " + source);
            }
            Scene part = component.scene();
            if (part.nodes().stream().flatMap(node -> node.meshes().stream())
                    .noneMatch(mesh -> part.meshes().get(mesh).indices().length > 0)) {
                throw new IllegalArgumentException("Body component has no faces: " + source);
            }

            Rig rig = Rig.bind(scene, part);
            int[] remapped = new int[part.nodes().size()];
            int meshOffset = meshes.size();
            for (int i = 0; i < remapped.length; i++) {
                Node node = part.nodes().get(i);
                int joint = rig.joint(i);
                var meshIndices = node.meshes().stream().map(index -> index + meshOffset).toList();
                if (joint >= 0) {
                    remapped[i] = joint;
                    if (!meshIndices.isEmpty()) {
                        nodes.add(new Node(slot + "/" + node.name(), joint, new Matrix4f(), meshIndices));
                    }
                } else {
                    int parent = node.parent() < 0 ? -1 : remapped[node.parent()];
                    remapped[i] = nodes.size();
                    nodes.add(new Node(slot + "/" + node.name(), parent, node.transform(), meshIndices));
                }
            }

            int materialOffset = materials.size();
            for (Mesh mesh : part.meshes()) {
                var bones = mesh.bones().stream().map(bone -> new Mesh.Bone(remapped[bone.node()], bone.inverseBind())).toList();
                meshes.add(new Mesh(mesh.material() + materialOffset, mesh.positions(), mesh.normals(), mesh.uv(), mesh.colors(),
                        mesh.indices(), mesh.joints(), mesh.weights(), bones));
            }
            for (Material material : part.materials()) {
                materials.add(new Material(slot + "/" + material.name(), material.color(), material.emissive(),
                        material.specular(), material.shininess(), material.texture(), material.opacityTexture(), material.doubleSided()));
            }
            surfaces.addAll(component.surfaces());
        }
        return new ModelAsset(new Scene(nodes, meshes, materials, scene.animations(), scene.unresolvedNodes()),
                surfaces, body.animation(), body.scale());
    }
}
