package com.micheanl.netcraftmod.client.model.asset;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

final class DdsReader {
    private static final int MAGIC = 0x20534444;
    private static final int DXT1 = 0x31545844;
    private static final int DXT2 = 0x32545844;
    private static final int DXT3 = 0x33545844;
    private static final int DXT4 = 0x34545844;
    private static final int DXT5 = 0x35545844;
    private static final int DX10 = 0x30315844;
    private static final int FOUR_CC = 4;
    private static final int RGB = 0x40;
    private static final int PITCH = 8;

    private final BlockCompression blocks = new BlockCompression();

    boolean matches(byte[] bytes) {
        return bytes.length >= 4 && buffer(bytes).getInt(0) == MAGIC;
    }

    Image read(byte[] bytes) throws IOException {
        var data = buffer(bytes);
        if (bytes.length < 128 || data.getInt(4) != 124 || data.getInt(76) != 32) {
            throw new IOException("Invalid DDS header");
        }
        if ((data.getInt(112) & 0x0020_FE00) != 0) {
            throw new IOException("DDS cubemaps and volume textures cannot be used as model textures");
        }
        int width = data.getInt(16);
        int height = data.getInt(12);
        ImageReader.checkSize(width, height);

        int flags = data.getInt(80);
        if ((flags & FOUR_CC) != 0) {
            int code = data.getInt(84);
            data.position(128);
            if (code == DX10) {
                return extended(data, width, height);
            }
            return switch (code) {
                case DXT1 -> blocks.read(data, width, height, 1, false);
                case DXT2, DXT3 -> blocks.read(data, width, height, 2, code == DXT2);
                case DXT4, DXT5 -> blocks.read(data, width, height, 3, code == DXT4);
                default -> throw new IOException("Unsupported legacy DDS FourCC: " + Integer.toHexString(code));
            };
        }
        if ((flags & RGB) == 0) {
            throw new IOException("Unsupported DDS pixel format");
        }
        data.position(128);
        int pitch = (data.getInt(8) & PITCH) != 0 ? data.getInt(20) : 0;
        return rgb(data, width, height, data.getInt(88), pitch, data.getInt(92), data.getInt(96),
                data.getInt(100), data.getInt(104));
    }

    private Image extended(ByteBuffer data, int width, int height) throws IOException {
        if (data.remaining() < 20 || data.getInt(132) != 3 || (data.getInt(136) & 4) != 0 || data.getInt(140) != 1) {
            throw new IOException("Expected a single 2D DDS texture");
        }
        int format = data.getInt(128);
        boolean premultiplied = (data.getInt(144) & 7) == 2;
        int pitch = (data.getInt(8) & PITCH) != 0 ? data.getInt(20) : 0;
        data.position(148);
        Image image = switch (format) {
            case 71, 72 -> blocks.read(data, width, height, 1, false);
            case 74, 75 -> blocks.read(data, width, height, 2, premultiplied);
            case 77, 78 -> blocks.read(data, width, height, 3, premultiplied);
            case 28, 29 -> rgb(data, width, height, 32, pitch, 0xff, 0xff00, 0xff0000, 0xff000000);
            case 87, 91 -> rgb(data, width, height, 32, pitch, 0xff0000, 0xff00, 0xff, 0xff000000);
            case 88, 93 -> rgb(data, width, height, 32, pitch, 0xff0000, 0xff00, 0xff, 0);
            default -> throw new IOException("Unsupported DXGI DDS texture format: " + format);
        };
        if (premultiplied && (format == 28 || format == 29 || format == 87 || format == 91)) {
            byte[] pixels = image.rgba();
            for (int offset = 0; offset < pixels.length; offset += 4) {
                BlockCompression.straighten(pixels, offset);
            }
        }
        return image;
    }

    private Image rgb(ByteBuffer data, int width, int height, int bits, int pitch, int r, int g, int b, int a) throws IOException {
        if (bits != 16 && bits != 24 && bits != 32 || r == 0 || g == 0 || b == 0) {
            throw new IOException("Unsupported uncompressed DDS channel layout");
        }
        int pixelSize = bits / Byte.SIZE;
        int rowSize = width * pixelSize;
        int stride = Math.max(rowSize, pitch);
        if ((long) stride * (height - 1) + rowSize > data.remaining()) {
            throw new IOException("Truncated DDS pixel data");
        }

        byte[] rgba = new byte[width * height * 4];
        int origin = data.position();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int input = origin + y * stride + x * pixelSize;
                int packed = 0;
                for (int i = 0; i < pixelSize; i++) {
                    packed |= Byte.toUnsignedInt(data.get(input + i)) << (8 * i);
                }
                int output = (y * width + x) * 4;
                rgba[output] = component(packed, r);
                rgba[output + 1] = component(packed, g);
                rgba[output + 2] = component(packed, b);
                rgba[output + 3] = a == 0 ? (byte) 255 : component(packed, a);
            }
        }
        return new Image(width, height, rgba);
    }

    private byte component(int packed, int mask) {
        int shift = Integer.numberOfTrailingZeros(mask);
        return (byte) (Integer.toUnsignedLong((packed & mask) >>> shift) * 255L / (mask >>> shift));
    }

    private ByteBuffer buffer(byte[] bytes) {
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    }
}
