package org.sawiq.safecrystal.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.Optional;

/** Item ids as strings, across the {@code ResourceLocation} to {@code Identifier} rename. */
public final class ItemIds {
    private ItemIds() {
    }

    public static Optional<Item> item(String id) {
        //? if >=1.21.11 {
        net.minecraft.resources.Identifier parsed = net.minecraft.resources.Identifier.tryParse(id);
        //?} else {
        /*net.minecraft.resources.ResourceLocation parsed = net.minecraft.resources.ResourceLocation.tryParse(id);
        *///?}
        return parsed == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(parsed);
    }

    public static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static Iterable<Item> allItems() {
        return BuiltInRegistries.ITEM;
    }
}
