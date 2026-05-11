package com.cukkoo.portals_dimensions;

import com.cukkoo.portals_dimensions.item.CustomLighterItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class ModItems {
    private static final ResourceKey<Item> LIGHTER_KEY = ResourceKey.create(
        Registries.ITEM,
        Identifier.fromNamespaceAndPath("portals_dimensions", "custom_lighter"));

    public static final Item CUSTOM_LIGHTER = Registry.register(
        BuiltInRegistries.ITEM,
        LIGHTER_KEY,
        new CustomLighterItem(new Item.Properties().setId(LIGHTER_KEY).stacksTo(1))
    );

    public static void init() {
        // class loading triggers registration
    }
}
