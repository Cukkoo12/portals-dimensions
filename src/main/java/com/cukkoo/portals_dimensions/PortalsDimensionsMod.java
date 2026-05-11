package com.cukkoo.portals_dimensions;

import com.cukkoo.portals_dimensions.block.CustomPortalBlockEntity;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRegistrar;
import com.cukkoo.portals_dimensions.dimension.PortalDimensionData;
import com.cukkoo.portals_dimensions.network.ModNetworking;
import com.cukkoo.portals_dimensions.portal.TeleportHandler;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Set;

public class PortalsDimensionsMod implements ClientModInitializer {

    public static final String MOD_ID = "portals_dimensions";

    public static final CreativeModeTab CREATIVE_TAB = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        Identifier.fromNamespaceAndPath(MOD_ID, "tab"),
        CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
            .title(Component.translatable("itemGroup.portals_dimensions"))
            .icon(() -> new ItemStack(ModItems.CUSTOM_LIGHTER))
            .displayItems((params, output) -> {
                output.accept(ModItems.CUSTOM_LIGHTER);
            })
            .build()
    );

    @Override
    public void onInitializeClient() {
        ModDataComponents.init();
        ModItems.init();
        ModBlocks.init();
        ModNetworking.init();
        ModNetworking.initClient();

        // Defer color provider registration until after Minecraft is initialized
        var tintRegistered = new boolean[1];
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (tintRegistered[0]) return;
            tintRegistered[0] = true;
            BlockTintSource portalTint = new BlockTintSource() {
                @Override
                public int color(net.minecraft.world.level.block.state.BlockState state) {
                    return 0xFF6B3FA0;
                }

                @Override
                public int colorInWorld(net.minecraft.world.level.block.state.BlockState state,
                                        BlockAndTintGetter world, BlockPos pos) {
                    if (world != null && pos != null) {
                        var be = world.getBlockEntity(pos);
                        if (be instanceof CustomPortalBlockEntity pbe) {
                            return 0xFF000000 | (pbe.getPortalColor() & 0xFFFFFF);
                        }
                    }
                    return 0xFF6B3FA0;
                }
            };
            client.getBlockColors().register(
                java.util.List.of(portalTint), ModBlocks.CUSTOM_PORTAL);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            DimensionRegistrar.registerDimensions(server);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("pdims")
                .then(Commands.literal("reload").executes(context -> {
                    var server = context.getSource().getServer();
                    DimensionRegistrar.reloadDimensions(server);
                    context.getSource().sendSuccess(() ->
                        Component.literal("[PortalsDimensions] Dimension configs reloaded."), true);
                    return 1;
                }))
                .then(Commands.literal("list").executes(context -> {
                    var server = context.getSource().getServer();
                    var data = com.cukkoo.portals_dimensions.dimension.PortalDimensionData.get(server);
                    if (data == null || data.getDimensions().isEmpty()) {
                        context.getSource().sendSuccess(() ->
                            Component.literal("[PortalsDimensions] No custom dimensions configured."), false);
                    } else {
                        context.getSource().sendSuccess(() ->
                            Component.literal("[PortalsDimensions] Configured dimensions: "
                                + String.join(", ", data.getDimensions().keySet())), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("tp")
                    .then(Commands.argument("dimension", StringArgumentType.word())
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            String dimName = StringArgumentType.getString(context, "dimension");
                            ServerLevel target = resolveDimension(
                                context.getSource().getServer(), dimName);
                            if (target == null) {
                                context.getSource().sendFailure(
                                    Component.literal("Dimension not found: " + dimName));
                                return 0;
                            }
                            double y = TeleportHandler.findSafeY(target,
                                player.getBlockX(), player.getBlockZ());
                            player.teleportTo(target, player.getX(), y, player.getZ(),
                                Set.of(), player.getYRot(), player.getXRot(), true);
                            context.getSource().sendSuccess(() ->
                                Component.literal("Teleported to " + dimName), true);
                            return 1;
                        })
                    )
                )
                .then(Commands.literal("info")
                    .then(Commands.argument("dimension", StringArgumentType.word())
                        .executes(context -> {
                            String dimName = StringArgumentType.getString(context, "dimension");
                            var server = context.getSource().getServer();
                            var data = PortalDimensionData.get(server);
                            DimensionConfig cfg = data != null ? data.getDimension(dimName) : null;
                            if (cfg == null) {
                                context.getSource().sendFailure(
                                    Component.literal("Dimension not found: " + dimName));
                                return 0;
                            }
                            context.getSource().sendSuccess(() -> Component.literal(
                                "§6=== " + cfg.getId() + " §7(" + cfg.getDisplayName() + ") §6===\n" +
                                "§bTerrain:§r " + cfg.getTerrainType() +
                                " §7|§r §bBiome:§r " + cfg.getBiomeId() +
                                " §7|§r §bSea:§r " + cfg.getSeaLevel() + "\n" +
                                "§bSurface:§r " + shortBlockName(cfg.getSurfaceBlock()) +
                                " §7|§r §bUnder:§r " + shortBlockName(cfg.getUndergroundBlock()) +
                                " §7|§r §bFluid:§r " + shortBlockName(cfg.getFluidBlock()) + "\n" +
                                "§bSky:§r #" + Integer.toHexString(cfg.getSkyColor() & 0xFFFFFF) +
                                " §7|§r §bFog:§r #" + Integer.toHexString(cfg.getFogColor() & 0xFFFFFF) +
                                " §7|§r §bFogDens:§r " + String.format("%.2f", cfg.getFogDensity()) + "\n" +
                                "§bWater:§r #" + Integer.toHexString(cfg.getWaterColor() & 0xFFFFFF) +
                                " §7|§r §bCloud:§r #" + Integer.toHexString(cfg.getCloudColor() & 0xFFFFFF) + "\n" +
                                "§bGravity:§r " + String.format("%.2f", cfg.getGravityMultiplier()) + "x" +
                                " §7|§r §bScale:§r " + String.format("%.1f", cfg.getCoordinateScale()) + "x" +
                                " §7|§r §bLight:§r " + cfg.getLightLevel() + "\n" +
                                "§bCaves:§r " + yn(cfg.isCaveGeneration()) +
                                " §7|§r §bOres:§r " + yn(cfg.isOreGeneration()) +
                                " §7|§r §bStructs:§r " + yn(cfg.isStructureGeneration()) +
                                " §7|§r §bSmooth:§r " + yn(cfg.isSmoothTerrain()) + "\n" +
                                "§bDayCycle:§r " + yn(cfg.isDayNightCycle()) +
                                " §7|§r §bMobs:§r " + yn(cfg.isMobSpawning()) +
                                " §7|§r §bNatSpn:§r " + yn(cfg.isNaturalSpawning()) +
                                " §7|§r §bPvP:§r " + yn(cfg.isPvp()) + "\n" +
                                "§bFall:§r " + yn(cfg.isFallDamage()) +
                                " §7|§r §bFire:§r " + yn(cfg.isFireSpread()) +
                                " §7|§r §bBeds:§r " + yn(cfg.isBedWorks()) +
                                " §7|§r §bRespawn:§r " + yn(cfg.isRespawnAllowed()) + "\n" +
                                "§bKeepInv:§r " + yn(cfg.isKeepInventory()) +
                                " §7|§r §bWeather:§r " + cfg.getWeatherLock() +
                                " §7|§r §bSounds:§r " + yn(cfg.isAmbientSounds()) + "\n" +
                                (cfg.getFormula() != null ? "§bFormula:§r " + cfg.getFormula() : "")
                            ), false);
                            return 1;
                        })
                    )
                )
            );
        });
    }

    private static String yn(boolean v) { return v ? "ON" : "OFF"; }

    private static String shortBlockName(String id) {
        if (id == null) return "none";
        int idx = id.lastIndexOf(':');
        return idx >= 0 ? id.substring(idx + 1) : id;
    }

    private static ServerLevel resolveDimension(net.minecraft.server.MinecraftServer server,
                                                 String dimName) {
        String safe = dimName.toLowerCase().replaceAll("[^a-z0-9/._-]", "_");
        Identifier id = Identifier.parse(safe);
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        ServerLevel level = server.getLevel(key);
        if (level != null) return level;

        Identifier prefixed = Identifier.fromNamespaceAndPath("portals_dimensions", id.getPath());
        level = server.getLevel(ResourceKey.create(Registries.DIMENSION, prefixed));
        return level;
    }
}
