package com.cukkoo.portals_dimensions;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public class ModDataComponents {
    public static final DataComponentType<LighterSettings> LIGHTER_SETTINGS =
        Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath("portals_dimensions", "lighter_settings"),
            DataComponentType.<LighterSettings>builder()
                .persistent(LighterSettings.CODEC)
                .build()
        );

    public static void init() {
        // class loading triggers registration
    }
}
