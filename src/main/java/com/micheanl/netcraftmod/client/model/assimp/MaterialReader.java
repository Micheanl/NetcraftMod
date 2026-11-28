package com.micheanl.netcraftmod.client.model.assimp;

import com.micheanl.netcraftmod.client.model.scene.Material;
import java.nio.IntBuffer;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.assimp.AIColor4D;
import org.lwjgl.assimp.AIMaterial;
import org.lwjgl.assimp.AIString;
import org.lwjgl.system.MemoryStack;

import static org.lwjgl.assimp.Assimp.*;

final class MaterialReader {
    Material read(AIMaterial material, int index) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            AIString text = AIString.malloc(stack);
            String name = aiGetMaterialString(material, AI_MATKEY_NAME, 0, 0, text) == aiReturn_SUCCESS
                    ? text.dataString() : "material_" + index;
            AIColor4D diffuse = AIColor4D.malloc(stack);
            Vector4f color = aiGetMaterialColor(material, AI_MATKEY_COLOR_DIFFUSE, 0, 0, diffuse) == aiReturn_SUCCESS
                    ? new Vector4f(diffuse.r(), diffuse.g(), diffuse.b(), diffuse.a()) : new Vector4f(1.0F);

            var opacity = stack.mallocFloat(1);
            if (aiGetMaterialFloatArray(material, AI_MATKEY_OPACITY, 0, 0, opacity, stack.ints(1)) == aiReturn_SUCCESS) {
                color.w *= opacity.get(0);
            }
            color.w = Math.clamp(color.w, 0.0F, 1.0F);

            var twoSided = stack.mallocInt(1);
            boolean doubleSided = aiGetMaterialIntegerArray(material, AI_MATKEY_TWOSIDED, 0, 0, twoSided, stack.ints(1))
                    == aiReturn_SUCCESS && twoSided.get(0) != 0;
            var shininess = stack.mallocFloat(1);
            float power = aiGetMaterialFloatArray(material, AI_MATKEY_SHININESS, 0, 0, shininess, stack.ints(1)) == aiReturn_SUCCESS
                    ? Math.max(0.0F, shininess.get(0)) : 0.0F;
            return new Material(name, color, rgb(material, AI_MATKEY_COLOR_EMISSIVE, diffuse),
                    rgb(material, AI_MATKEY_COLOR_SPECULAR, diffuse), power, texture(material, aiTextureType_DIFFUSE, text),
                    texture(material, aiTextureType_OPACITY, text), doubleSided);
        }
    }

    private Vector3f rgb(AIMaterial material, String property, AIColor4D color) {
        return aiGetMaterialColor(material, property, 0, 0, color) == aiReturn_SUCCESS
                ? new Vector3f(color.r(), color.g(), color.b()) : new Vector3f();
    }

    private String texture(AIMaterial material, int type, AIString path) {
        return aiGetMaterialTexture(material, type, 0, path, (IntBuffer) null, null, null, null, null, null)
                == aiReturn_SUCCESS ? path.dataString() : null;
    }
}
