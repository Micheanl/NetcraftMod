package com.micheanl.netcraftmod.client.player;

import java.util.Map;

public record Appearance(String skin, Map<String, String> hair, Map<String, String> fashion) {
    static final Appearance EMPTY = new Appearance(null, Map.of(), Map.of());

    public Appearance {
        if (skin != null && skin.isBlank()) {
            throw new IllegalArgumentException("Skin names must not be empty");
        }
        hair = slots(hair);
        fashion = slots(fashion);
    }

    private static Map<String, String> slots(Map<String, String> value) {
        var slots = Map.copyOf(value);
        if (slots.entrySet().stream().anyMatch(slot -> slot.getKey().isBlank() || slot.getValue().isBlank())) {
            throw new IllegalArgumentException("Cosmetic and slot names must not be empty");
        }
        return slots;
    }
}
