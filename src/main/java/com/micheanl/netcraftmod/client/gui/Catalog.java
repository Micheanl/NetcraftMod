package com.micheanl.netcraftmod.client.gui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class Catalog {
    static final List<Entry> PORTRAITS = read("portraits");
    static final List<Entry> COSTUMES = read("costumes");
    static final List<Entry> SKINS = read("skins");

    private Catalog() {
    }

    private static List<Entry> read(String name) {
        try (InputStream input = Catalog.class.getResourceAsStream("/assets/netcraft/ui/" + name + ".tsv")) {
            if (input == null) {
                throw new IOException("Missing catalogue " + name);
            }
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                var result = new ArrayList<Entry>();
                for (String line; (line = reader.readLine()) != null;) {
                    String[] fields = line.split("\\t", 5);
                    result.add(new Entry(fields[0], fields[1], Integer.parseInt(fields[2]), fields[3],
                            fields.length == 5 ? fields[4] : ""));
                }
                return List.copyOf(result);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load inventory catalogue", exception);
        }
    }

    record Entry(String key, String label, int kind, String icon, String description) {
    }
}
