package com.micheanl.netcraftmod.client.model.asset;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class TextureResolver {
    private final ResourceManager resources;
    private final ImageReader reader = new ImageReader();
    private final Map<Identifier, Image> images = new HashMap<>();

    public TextureResolver(ResourceManager resources) {
        this.resources = resources;
    }

    Image read(Identifier model, String reference, boolean explicit) throws IOException {
        if (reference == null || reference.isBlank()) {
            return Image.WHITE;
        }
        return read(explicit ? Identifier.parse(reference) : relative(model, reference));
    }

    public Image read(Identifier id) throws IOException {
        Image cached = images.get(id);
        if (cached != null) {
            return cached;
        }
        try (var input = resources.open(id)) {
            Image image = reader.read(input);
            images.put(id, image);
            return image;
        } catch (IOException error) {
            throw new IOException("Could not read texture " + id, error);
        }
    }

    private Identifier relative(Identifier model, String reference) throws IOException {
        String path = reference.replace('\\', '/').strip().toLowerCase(Locale.ROOT);
        if (path.startsWith("/") || path.indexOf(':') >= 0 || path.startsWith("*")) {
            throw new IOException("Set an explicit resource texture for reference " + reference);
        }

        int folder = model.getPath().lastIndexOf('/');
        String joined = folder < 0 ? path : model.getPath().substring(0, folder + 1) + path;
        var parts = new ArrayDeque<String>();
        for (String part : joined.split("/")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                if (parts.isEmpty()) {
                    throw new IOException("Texture path escapes the resource namespace: " + reference);
                }
                parts.removeLast();
            } else {
                parts.addLast(part);
            }
        }
        String resourcePath = String.join("/", parts);
        if (resourcePath.isEmpty()) {
            throw new IOException("Empty texture path: " + reference);
        }
        Identifier exact = model.withPath(resourcePath);
        if (resources.getResource(exact).isEmpty()) {
            int extension = resourcePath.lastIndexOf('.');
            Identifier png = model.withPath((extension > resourcePath.lastIndexOf('/')
                    ? resourcePath.substring(0, extension) : resourcePath) + ".png");
            if (resources.getResource(png).isPresent()) {
                return png;
            }
        }
        return exact;
    }
}
