package org.sawiq.safecrystal.config;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * User settings, persisted as JSON. Field names are the file format and match older releases,
 * so existing configs keep working.
 */
public final class SafeCrystalConfig {
    public static final int MAX_RADIUS = 64;

    public boolean enabled = true;
    public int radius = 10;
    public List<String> valuableItemIds = new ArrayList<>(List.of(
            "minecraft:netherite_ingot",
            "minecraft:netherite_scrap",
            "minecraft:ancient_debris",
            "minecraft:netherite_helmet",
            "minecraft:netherite_chestplate",
            "minecraft:netherite_leggings",
            "minecraft:netherite_boots",
            "minecraft:netherite_sword",
            "minecraft:netherite_pickaxe",
            "minecraft:netherite_axe",
            "minecraft:netherite_shovel",
            "minecraft:netherite_hoe"
    ));

    public SafeCrystalConfig copy() {
        SafeCrystalConfig copy = new SafeCrystalConfig();
        copy.enabled = enabled;
        copy.radius = radius;
        copy.valuableItemIds = new ArrayList<>(valuableItemIds);
        return copy;
    }

    /** Repairs values a hand-edited or older file could have broken. */
    void sanitize() {
        radius = Math.clamp(radius, 0, MAX_RADIUS);
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        if (valuableItemIds != null) {
            valuableItemIds.stream()
                    .filter(id -> id != null && !id.isBlank())
                    .map(String::trim)
                    .forEach(ids::add);
        }
        valuableItemIds = new ArrayList<>(ids);
    }
}
