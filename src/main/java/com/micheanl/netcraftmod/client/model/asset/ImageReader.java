package com.micheanl.netcraftmod.client.model.asset;

import java.io.IOException;
import java.io.InputStream;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

final class ImageReader {
    private static final int MAX_FILE_BYTES = 64 * 1024 * 1024;
    private static final int MAX_DIMENSION = 8192;
    private static final int MAX_PIXELS = 16 * 1024 * 1024;
    private final DdsReader dds = new DdsReader();

    Image read(InputStream source) throws IOException {
        byte[] bytes = source.readNBytes(MAX_FILE_BYTES + 1);
        if (bytes.length == 0 || bytes.length > MAX_FILE_BYTES) {
            throw new IOException("Invalid texture file size");
        }
        if (dds.matches(bytes)) {
            return dds.read(bytes);
        }
        var input = MemoryUtil.memAlloc(bytes.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            input.put(bytes).flip();
            var width = stack.mallocInt(1);
            var height = stack.mallocInt(1);
            var channels = stack.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(input, width, height, channels)) {
                throw new IOException("Unsupported or invalid texture: " + STBImage.stbi_failure_reason());
            }
            int w = width.get(0);
            int h = height.get(0);
            checkSize(w, h);
            var rgba = STBImage.stbi_load_from_memory(input, width, height, channels, 4);
            if (rgba == null) {
                throw new IOException("Could not decode texture: " + STBImage.stbi_failure_reason());
            }
            try {
                byte[] pixels = new byte[Math.multiplyExact(Math.multiplyExact(w, h), 4)];
                rgba.get(0, pixels);
                return new Image(w, h, pixels);
            } finally {
                STBImage.stbi_image_free(rgba);
            }
        } finally {
            MemoryUtil.memFree(input);
        }
    }

    static void checkSize(int width, int height) throws IOException {
        if (width <= 0 || height <= 0 || width > MAX_DIMENSION || height > MAX_DIMENSION || (long) width * height > MAX_PIXELS) {
            throw new IOException("Texture dimensions exceed the supported limit");
        }
    }
}
