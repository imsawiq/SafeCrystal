package org.sawiq;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SafeCrystalConfig {
    public boolean enabled = true;
    public int radius = 10;
    public List<String> valuableItemIds = List.of(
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
    );

    private transient Set<Item> valuableItemsCache = null;

    public void rebuildCache() {
        Set<Item> set = new HashSet<>();
        for (String idStr : valuableItemIds) {
            Identifier id = Identifier.tryParse(idStr);
            if (id == null) {
                continue;
            }
            Item item = Registries.ITEM.get(id);
            if (item != Items.AIR) {
                set.add(item);
            }
        }
        this.valuableItemsCache = Collections.unmodifiableSet(set);
    }

    public boolean isValuableItem(Item item) {
        if (valuableItemsCache == null) {
            rebuildCache();
        }
        return valuableItemsCache.contains(item);
    }
}
