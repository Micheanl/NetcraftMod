package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.Netcraft;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

final class Expressions {
    static final Style FONT = Style.EMPTY.withFont(new Resource(Identifier.fromNamespaceAndPath(Netcraft.MODID, "chat")));
    private static final int FIRST_GLYPH = 0xE100;
    private static final Pattern CODES = Pattern.compile("<[^<>\\s]{1,12}>");
    static final List<Entry> ENTRIES = read();
    private static final Map<String, String> GLYPHS = glyphs();

    private Expressions() {
    }

    static String display(String text) {
        return CODES.matcher(text).replaceAll(match -> Matcher.quoteReplacement(GLYPHS.getOrDefault(match.group(), match.group())));
    }

    static void append(MutableComponent result, String text, Style style) {
        String displayed = display(text);
        int start = 0;
        Style originalColors = style.withColor(0xFFFFFF);
        for (int i = 0; i < displayed.length(); i++) {
            char glyph = displayed.charAt(i);
            if (glyph < FIRST_GLYPH || glyph >= FIRST_GLYPH + ENTRIES.size()) {
                continue;
            }
            if (i > start) {
                result.append(Component.literal(displayed.substring(start, i)).setStyle(style));
            }
            result.append(Component.literal(Character.toString(glyph)).setStyle(originalColors));
            start = i + 1;
        }
        if (start < displayed.length()) {
            result.append(Component.literal(displayed.substring(start)).setStyle(style));
        }
    }

    private static List<Entry> read() {
        List<Entry> entries = new ArrayList<>();
        try (InputStream resource = Expressions.class.getResourceAsStream("/assets/netcraft/ui/emoji.tsv")) {
            if (resource == null) {
                throw new IOException("Missing chat expression definitions");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    String[] fields = line.split("\\t", 2);
                    entries.add(new Entry(Art.sprite(fields[0]), fields[1]));
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load chat expressions", exception);
        }
        return List.copyOf(entries);
    }

    private static Map<String, String> glyphs() {
        Map<String, String> glyphs = new HashMap<>();
        for (int i = 0; i < ENTRIES.size(); i++) {
            glyphs.putIfAbsent(ENTRIES.get(i).code(), Character.toString(FIRST_GLYPH + i));
        }
        return Map.copyOf(glyphs);
    }

    record Entry(Identifier sprite, String code) {
    }
}
