package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.asset.Image;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.IdentityHashMap;
import java.util.Map;
import org.lwjgl.system.MemoryUtil;

final class Textures implements AutoCloseable {
    private final Map<Image, Entry> entries = new IdentityHashMap<>();

    GpuTextureView get(GpuDevice device, Image image) {
        return entries.computeIfAbsent(image, source -> upload(device, source)).view();
    }

    private Entry upload(GpuDevice device, Image image) {
        GpuTexture texture = device.createTexture("DirectX material texture", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                GpuFormat.RGBA8_UNORM, image.width(), image.height(), 1, 1);
        var data = MemoryUtil.memAlloc(image.rgba().length);
        try {
            data.put(image.rgba()).flip();
            device.createCommandEncoder().writeToTexture(texture, data, 0, 0, 0, 0, image.width(), image.height());
            return new Entry(texture, device.createTextureView(texture));
        } catch (RuntimeException | Error error) {
            texture.close();
            throw error;
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    @Override
    public void close() {
        entries.values().forEach(Entry::close);
        entries.clear();
    }

    private record Entry(GpuTexture texture, GpuTextureView view) {
        void close() {
            view.close();
            texture.close();
        }
    }
}
