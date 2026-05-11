package com.cukkoo.portals_dimensions.dimension;

import com.cukkoo.portals_dimensions.LighterSettings;
import com.cukkoo.portals_dimensions.block.CustomPortalBlockEntity;
import com.cukkoo.portals_dimensions.item.CustomLighterItem;
import com.cukkoo.portals_dimensions.mixin.MinecraftServerMixin;
import com.cukkoo.portals_dimensions.portal.TeleportHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;

public class DimensionRegistrar {

    private static final List<String> failedDimensions = new ArrayList<>();

    public static void registerDimensions(MinecraftServer server) {
        PortalDimensionData data = PortalDimensionData.get(server);
        if (data == null) return;

        failedDimensions.clear();
        int registered = 0;

        for (DimensionConfig config : data.getDimensions().values()) {
            try {
                if (registerDimension(server, config)) {
                    registered++;
                } else {
                    failedDimensions.add(config.getId());
                }
            } catch (Exception e) {
                System.err.println("[PortalsDimensions] Failed to register dimension: "
                    + config.getId() + " - " + e.getMessage());
                failedDimensions.add(config.getId());
            }
        }

        if (registered > 0) {
            System.out.println("[PortalsDimensions] Registered " + registered + " custom dimension(s)");
        }
        if (!failedDimensions.isEmpty()) {
            System.out.println("[PortalsDimensions] WARNING: " + failedDimensions.size()
                + " dimension(s) could not be registered: " + String.join(", ", failedDimensions));
            System.out.println("[PortalsDimensions] Use /pdims reload to retry");
        }
    }

    private static String sanitizeId(String id) {
        return id.toLowerCase().replaceAll("[^a-z0-9/._-]", "_");
    }

    private static boolean registerDimension(MinecraftServer server, DimensionConfig config) {
        String dimId = sanitizeId(config.getId());
        ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath("portals_dimensions", dimId));

        ServerLevel existing = server.getLevel(dimKey);
        if (existing != null) {
            System.out.println("[PortalsDimensions] Dimension already loaded: " + dimId);
            return true;
        }

        try {
            Holder<Biome> biome = resolveBiome(server, config.getBiomeId());
            BiomeSource biomeSource;

            if (config.isMixedBiomes() && config.getBiomeList() != null && config.getBiomeList().size() > 1) {
                List<Holder<Biome>> biomeHolders = new ArrayList<>();
                for (String bId : config.getBiomeList()) {
                    biomeHolders.add(resolveBiome(server, bId));
                }
                biomeSource = new MathFormulaBiomeSource(biomeHolders);
            } else {
                biomeSource = new FixedBiomeSource(biome);
            }

            Holder<DimensionType> dimTypeHolder = resolveDimensionType(server, config);

            ChunkGenerator chunkGenerator = createChunkGenerator(server, config, biomeSource, biome, dimTypeHolder);

            LevelStem stem = new LevelStem(dimTypeHolder, chunkGenerator);

            MinecraftServerMixin serverAccess = (MinecraftServerMixin) server;
            ServerLevelData overworldData = (ServerLevelData) server.overworld().getLevelData();
            WorldData worldData = (WorldData) overworldData;
            ServerLevelData levelData = new DerivedLevelData(worldData, overworldData);

            ServerLevel serverLevel = new ServerLevel(
                server,
                Executors.newFixedThreadPool(2),
                serverAccess.getStorageSource(),
                levelData,
                dimKey,
                stem,
                false,
                server.overworld().getSeed(),
                List.of(),
                true
            );

            serverAccess.getLevelsMap().put(dimKey, serverLevel);

            // Apply dimension-specific gamerules locally — null server prevents global broadcast
            GameRules rules = serverLevel.getGameRules();
            if (config.isKeepInventory()) rules.set(GameRules.KEEP_INVENTORY, true, null);
            if (!config.isPvp()) rules.set(GameRules.PVP, false, null);
            if (!config.isFallDamage()) rules.set(GameRules.FALL_DAMAGE, false, null);
            if (!config.isMobSpawning()) {
                rules.set(GameRules.SPAWN_MOBS, false, null);
                rules.set(GameRules.SPAWN_MONSTERS, false, null);
            }
            if (!config.isFireSpread()) rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, null);

            if (!config.isDayNightCycle()) {
                levelData.setGameTime(config.getFixedTime());
            }

            DimensionRules.register(dimKey, config);

            System.out.println("[PortalsDimensions] Created runtime dimension: " + dimId
                + " (terrain: " + config.getTerrainType()
                + ", biome: " + config.getBiomeId()
                + ", formula: " + config.getFormula()
                + ", scale: " + config.getCoordinateScale() + "x"
                + ", rules: keepInv=" + config.isKeepInventory()
                + " pvp=" + config.isPvp()
                + " fall=" + config.isFallDamage() + ")");
            return true;

        } catch (Exception e) {
            System.err.println("[PortalsDimensions] Failed to create dimension '"
                + dimId + "': " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private static ChunkGenerator createChunkGenerator(MinecraftServer server, DimensionConfig config,
                                                        BiomeSource biomeSource, Holder<Biome> biome,
                                                        Holder<DimensionType> dimTypeHolder) {
        String terrain = config.getTerrainType();
        var registryAccess = server.registryAccess();

        if ("VOID".equals(terrain)) {
            // Empty flat world with air layers covering the full dimension height
            int totalHeight = dimTypeHolder.value().height();
            List<FlatLayerInfo> layers = List.of(
                new FlatLayerInfo(totalHeight, Blocks.AIR)
            );
            FlatLevelGeneratorSettings flatSettings = FlatLevelGeneratorSettings
                .getDefault(
                    registryAccess.lookupOrThrow(Registries.BIOME),
                    registryAccess.lookupOrThrow(Registries.STRUCTURE_SET),
                    registryAccess.lookupOrThrow(Registries.PLACED_FEATURE))
                .withBiomeAndLayers(layers, Optional.empty(), biome);
            return new FlatLevelSource(flatSettings);

        } else if ("FLAT".equals(terrain)) {
            // Flat world with configured surface/underground blocks and sea level
            Block surfaceBlock = resolveBlock(config.getSurfaceBlock());
            Block undergroundBlock = resolveBlock(config.getUndergroundBlock());

            List<FlatLayerInfo> layers = new ArrayList<>();
            layers.add(new FlatLayerInfo(config.getSeaLevel() - 60, undergroundBlock));
            layers.add(new FlatLayerInfo(5, surfaceBlock));
            layers.add(new FlatLayerInfo(1, Blocks.BEDROCK));

            FlatLevelGeneratorSettings flatSettings = FlatLevelGeneratorSettings
                .getDefault(
                    registryAccess.lookupOrThrow(Registries.BIOME),
                    registryAccess.lookupOrThrow(Registries.STRUCTURE_SET),
                    registryAccess.lookupOrThrow(Registries.PLACED_FEATURE))
                .withBiomeAndLayers(layers, Optional.empty(), biome);
            return new FlatLevelSource(flatSettings);

        } else if ("MATH".equals(terrain)) {
            // MATH → user-supplied formula (no default — formula field must be filled)
            return new MathFormulaChunkGenerator(biomeSource, dimTypeHolder, config);

        } else {
            // NORMAL, AMPLIFIED, LARGE_BIOMES, NETHER, END, CAVES, FLOATING_ISLANDS → vanilla noise
            ResourceKey<NoiseGeneratorSettings> noiseKey = switch (terrain) {
                case "AMPLIFIED" -> NoiseGeneratorSettings.AMPLIFIED;
                case "LARGE_BIOMES" -> NoiseGeneratorSettings.LARGE_BIOMES;
                case "NETHER" -> NoiseGeneratorSettings.NETHER;
                case "END" -> NoiseGeneratorSettings.END;
                case "CAVES" -> NoiseGeneratorSettings.CAVES;
                case "FLOATING_ISLANDS" -> NoiseGeneratorSettings.FLOATING_ISLANDS;
                default -> NoiseGeneratorSettings.OVERWORLD;
            };
            Holder<NoiseGeneratorSettings> noiseSettings = registryAccess
                .lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(noiseKey);
            return new NoiseBasedChunkGenerator(biomeSource, noiseSettings);
        }
    }

    private static Block resolveBlock(String blockId) {
        Identifier id = Identifier.parse(blockId);
        Block block = BuiltInRegistries.BLOCK.getValue(id);
        return block != Blocks.AIR ? block : Blocks.STONE;
    }

    private static Holder<Biome> resolveBiome(MinecraftServer server, String biomeId) {
        Identifier id = Identifier.parse(biomeId);
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id);
        return server.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key);
    }

    private static Holder<DimensionType> resolveDimensionType(MinecraftServer server, DimensionConfig config) {
        ResourceKey<DimensionType> key;
        if (config.isUltrawarm() || config.isHasCeiling()) {
            key = ResourceKey.create(Registries.DIMENSION_TYPE,
                Identifier.fromNamespaceAndPath("minecraft", "the_nether"));
        } else if (!config.isHasSkylight()) {
            key = ResourceKey.create(Registries.DIMENSION_TYPE,
                Identifier.fromNamespaceAndPath("minecraft", "the_end"));
        } else {
            key = switch (config.getTerrainType()) {
                case "NETHER" -> ResourceKey.create(Registries.DIMENSION_TYPE,
                    Identifier.fromNamespaceAndPath("minecraft", "the_nether"));
                case "END" -> ResourceKey.create(Registries.DIMENSION_TYPE,
                    Identifier.fromNamespaceAndPath("minecraft", "the_end"));
                default -> ResourceKey.create(Registries.DIMENSION_TYPE,
                    Identifier.fromNamespaceAndPath("minecraft", "overworld"));
            };
        }
        return server.registryAccess()
            .lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(key);
    }

    public static void reloadDimensions(MinecraftServer server) {
        System.out.println("[PortalsDimensions] Reloading dimensions...");
        PortalDimensionData.reset();
        registerDimensions(server);
        if (failedDimensions.isEmpty()) {
            System.out.println("[PortalsDimensions] All dimensions loaded successfully.");
        }
    }

    public static List<String> getFailedDimensions() {
        return failedDimensions;
    }

    public static void createDimension(MinecraftServer server, DimensionConfig config) {
        PortalDimensionData data = PortalDimensionData.get(server);
        if (data == null) return;

        String sanitizedId = sanitizeId(config.getId());
        config.setId(sanitizedId);

        if (data.getDimension(sanitizedId) != null) {
            System.out.println("[PortalsDimensions] Dimension already exists: " + sanitizedId);
            return;
        }

        data.addDimension(config);
        data.save(server);
        System.out.println("[PortalsDimensions] Created dimension config: " + sanitizedId
            + " (terrain: " + config.getTerrainType() + ")");

        try {
            registerDimension(server, config);
        } catch (Exception e) {
            System.out.println("[PortalsDimensions] Config saved but runtime registration failed: "
                + sanitizedId + " - " + e.getMessage());
        }
    }

    public static void deleteDimension(MinecraftServer server, String rawDimensionId) {
        PortalDimensionData data = PortalDimensionData.get(server);
        if (data == null) return;

        // Sanitize to match how dimensions are stored (colon → underscore etc.)
        String dimensionId = sanitizeId(rawDimensionId);

        data.removeDimension(dimensionId);
        data.save(server);

        // Remove all portal blocks targeting this dimension
        String fullTargetId = "portals_dimensions:" + dimensionId;
        var targetIds = new java.util.HashSet<String>();
        targetIds.add(fullTargetId);
        targetIds.add(dimensionId);
        targetIds.add(rawDimensionId);

        int totalRemoved = 0;

        // 1. Directly remove portal blocks at cached partner positions
        for (var portalEntry : TeleportHandler.getPortalCache().entrySet()) {
            boolean inDeletedDim = false;
            for (String dimKey : portalEntry.getValue().keySet()) {
                if (targetIds.contains(dimKey)) { inDeletedDim = true; break; }
            }
            if (!inDeletedDim) continue;

            for (var dimEntry : portalEntry.getValue().entrySet()) {
                if (targetIds.contains(dimEntry.getKey())) continue;
                ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION,
                    Identifier.parse(dimEntry.getKey()));
                ServerLevel partnerLevel = server.getLevel(dimKey);
                if (partnerLevel == null) continue;

                BlockPos center = dimEntry.getValue();
                for (int dx = -5; dx <= 5; dx++) {
                    for (int dy = -5; dy <= 5; dy++) {
                        for (int dz = -5; dz <= 5; dz++) {
                            BlockPos checkPos = center.offset(dx, dy, dz);
                            if (partnerLevel.getBlockEntity(checkPos) instanceof CustomPortalBlockEntity pbe) {
                                if (targetIds.contains(pbe.getTargetDimension())) {
                                    partnerLevel.removeBlock(checkPos, false);
                                    totalRemoved++;
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Fallback: scan all loaded chunks for any remaining portal blocks
        List<BlockPos> toRemove = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            level.getChunkSource().chunkMap.forEachReadyToSendChunk(chunk -> {
                for (var entry : chunk.getBlockEntities().entrySet()) {
                    if (entry.getValue() instanceof CustomPortalBlockEntity pbe) {
                        if (targetIds.contains(pbe.getTargetDimension())) {
                            toRemove.add(entry.getKey());
                        }
                    }
                }
            });
            for (BlockPos pos : toRemove) {
                level.removeBlock(pos, false);
                totalRemoved++;
            }
            toRemove.clear();
        }

        if (totalRemoved > 0) {
            System.out.println("[PortalsDimensions] Removed " + totalRemoved + " portal block(s) targeting " + dimensionId);
        }

        // Reset CustomLighterItem held by players targeting this dimension
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.getItem() instanceof CustomLighterItem) {
                    LighterSettings s = CustomLighterItem.getSettings(stack);
                    if (targetIds.contains(s.targetDimension())) {
                        CustomLighterItem.setSettings(stack,
                            s.withTargetDimension("minecraft:overworld"));
                        player.sendSystemMessage(Component.literal(
                            "[Portals & Dimensions] Target dimension deleted, reset to overworld."));
                    }
                }
            }
        }

        // Unregister dimension rules
        ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath("portals_dimensions", dimensionId));
        DimensionRules.unregister(dimKey);

        // Remove from server levels map
        ((MinecraftServerMixin) server).getLevelsMap().remove(dimKey);

        failedDimensions.remove(dimensionId);

        // Clean up portal position cache
        TeleportHandler.removePortalsInDimension(fullTargetId);

        System.out.println("[PortalsDimensions] Deleted dimension: " + dimensionId);
    }
}
