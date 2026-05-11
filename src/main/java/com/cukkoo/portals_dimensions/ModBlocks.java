package com.cukkoo.portals_dimensions;

import com.cukkoo.portals_dimensions.block.CustomPortalBlock;
import com.cukkoo.portals_dimensions.block.CustomPortalBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlocks {
    private static final ResourceKey<Block> PORTAL_KEY = ResourceKey.create(
        Registries.BLOCK,
        Identifier.fromNamespaceAndPath("portals_dimensions", "custom_portal"));

    public static final Block CUSTOM_PORTAL = Registry.register(
        BuiltInRegistries.BLOCK,
        PORTAL_KEY,
        new CustomPortalBlock(PORTAL_KEY)
    );

    public static final BlockEntityType<CustomPortalBlockEntity> CUSTOM_PORTAL_ENTITY =
        Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath("portals_dimensions", "custom_portal"),
            FabricBlockEntityTypeBuilder.create(CustomPortalBlockEntity::new, CUSTOM_PORTAL).build()
        );

    public static void init() {
        // class loading triggers registration
    }
}
