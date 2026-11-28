package com.micheanl.netcraftmod.client.model.asset;

import java.io.IOException;
import java.nio.ByteBuffer;

final class BlockCompression {
    Image read(ByteBuffer data, int width, int height, int type, boolean premultiplied) throws IOException {
        int columns = (width + 3) / 4;
        int rows = (height + 3) / 4;
        int blockBytes = type == 1 ? 8 : 16;
        if ((long) columns * rows * blockBytes > data.remaining()) {
            throw new IOException("Truncated DDS compressed blocks");
        }
        byte[] rgba = new byte[width * height * 4];
        int[] colors = new int[4];
        int[] alpha = new int[8];
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                long alphaBits = type == 1 ? 0 : data.getLong();
                int first = Short.toUnsignedInt(data.getShort());
                int second = Short.toUnsignedInt(data.getShort());
                int colorBits = data.getInt();
                colorPalette(colors, first, second, type != 1 || first > second);
                if (type == 3) {
                    alphaPalette(alpha, (int) alphaBits & 255, (int) (alphaBits >>> 8) & 255);
                    alphaBits >>>= 16;
                }
                for (int pixel = 0; pixel < 16; pixel++) {
                    int px = x * 4 + pixel % 4;
                    int py = y * 4 + pixel / 4;
                    if (px >= width || py >= height) {
                        continue;
                    }
                    int color = colors[colorBits >>> (2 * pixel) & 3];
                    int opacity = switch (type) {
                        case 1 -> color >>> 24;
                        case 2 -> (int) (alphaBits >>> (4 * pixel) & 15) * 17;
                        default -> alpha[(int) (alphaBits >>> (3 * pixel) & 7)];
                    };
                    int output = (py * width + px) * 4;
                    rgba[output] = (byte) (color >>> 16);
                    rgba[output + 1] = (byte) (color >>> 8);
                    rgba[output + 2] = (byte) color;
                    rgba[output + 3] = (byte) opacity;
                    if (premultiplied) {
                        straighten(rgba, output);
                    }
                }
            }
        }
        return new Image(width, height, rgba);
    }

    static void straighten(byte[] rgba, int offset) {
        int alpha = Byte.toUnsignedInt(rgba[offset + 3]);
        if (alpha > 0 && alpha < 255) {
            for (int channel = 0; channel < 3; channel++) {
                rgba[offset + channel] = (byte) Math.min(255, Byte.toUnsignedInt(rgba[offset + channel]) * 255 / alpha);
            }
        }
    }

    private void colorPalette(int[] colors, int first, int second, boolean fourColors) {
        colors[0] = rgb565(first);
        colors[1] = rgb565(second);
        colors[2] = mix(colors[0], colors[1], fourColors ? 2 : 1, 1);
        colors[3] = fourColors ? mix(colors[0], colors[1], 1, 2) : 0;
    }

    private int rgb565(int source) {
        int r = (source >>> 11) * 255 / 31;
        int g = (source >>> 5 & 63) * 255 / 63;
        int b = (source & 31) * 255 / 31;
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    private int mix(int a, int b, int first, int second) {
        int color = 0xff000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int value = ((a >>> shift & 255) * first + (b >>> shift & 255) * second) / (first + second);
            color |= value << shift;
        }
        return color;
    }

    private void alphaPalette(int[] alpha, int first, int second) {
        alpha[0] = first;
        alpha[1] = second;
        int parts = first > second ? 7 : 5;
        for (int i = 1; i < parts; i++) {
            alpha[i + 1] = ((parts - i) * first + i * second) / parts;
        }
        if (parts == 5) {
            alpha[6] = 0;
            alpha[7] = 255;
        }
    }
}
