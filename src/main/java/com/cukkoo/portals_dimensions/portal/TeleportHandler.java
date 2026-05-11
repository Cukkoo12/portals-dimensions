package com.cukkoo.portals_dimensions.portal;

import com.cukkoo.portals_dimensions.ModBlocks;
import com.cukkoo.portals_dimensions.block.CustomPortalBlock;
import com.cukkoo.portals_dimensions.block.CustomPortalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TeleportHandler {

    // portalId -> (dimensionId -> BlockPos) — stores both sides of each portal
    private static final Map<UUID, Map<String, BlockPos>> portalCache = new ConcurrentHashMap<>();

    public static void registerPortal(UUID portalId, String dimensionId, BlockPos pos) {
        portalCache.computeIfAbsent(portalId, k -> new ConcurrentHashMap<>())
            .put(dimensionId, pos.immutable());
        System.out.println("[PD] Cache register: portalId=" + portalId
            + " dim=" + dimensionId + " pos=" + pos);
    }

    public static void unregisterPortal(UUID portalId) {
        portalCache.remove(portalId);
    }

    public static Map<UUID, Map<String, BlockPos>> getPortalCache() {
        return portalCache;
    }

    public static void removePortalsInDimension(String dimensionId) {
        portalCache.values().forEach(m -> m.remove(dimensionId));
        portalCache.entrySet().removeIf(e -> e.getValue().isEmpty());
    }

    public static double findSafeY(ServerLevel level, int x, int z) {
        int maxY = level.dimensionType().minY() + level.dimensionType().height();
        int minY = level.dimensionType().minY();
        int y = maxY;
        while (y > minY) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            BlockState below = level.getBlockState(pos.below());
            if ((state.isAir() || !state.blocksMotion())
                && below.blocksMotion() && !below.is(Blocks.BEDROCK)
                && !state.is(Blocks.WATER)) {
                return y;
            }
            y--;
        }
        return maxY / 2;
    }

    public static BlockPos buildPartnerPortal(ServerLevel level, int x, int y, int z,
                                                UUID portalId, int portalColor,
                                                String frameBlockId, int portalWidth,
                                                int portalHeight, String sourceDimId,
                                                int sourceX, int sourceY, int sourceZ,
                                                boolean horizontal, String normalAxis) {
        System.out.println("[PD] buildPartnerPortal: portalId=" + portalId
            + " horizontal=" + horizontal + " normalAxis=" + normalAxis
            + " sourceDim=" + sourceDimId + " size=" + portalWidth + "x" + portalHeight);
        Block frameBlock = BuiltInRegistries.BLOCK.getValue(Identifier.parse(frameBlockId));
        if (frameBlock == Blocks.AIR) frameBlock = Blocks.OBSIDIAN;
        BlockState frameState = frameBlock.defaultBlockState();

        String thisDimId = level.dimension().identifier().toString();

        if (horizontal) {
            BlockState portalState = ModBlocks.CUSTOM_PORTAL.defaultBlockState()
                .setValue(CustomPortalBlock.HORIZONTAL, true);

            int startX = x - 1;
            int startY = y;
            int startZ = z - 1;

            BlockPos interiorCenter = null;
            for (int dx = 0; dx <= portalWidth + 1; dx++) {
                for (int dz = 0; dz <= portalHeight + 1; dz++) {
                    boolean isEdge = dx == 0 || dx == portalWidth + 1
                                  || dz == 0 || dz == portalHeight + 1;
                    BlockPos bp = new BlockPos(startX + dx, startY, startZ + dz);
                    if (isEdge) {
                        level.setBlock(bp, frameState, 3);
                    } else {
                        level.setBlock(bp, portalState, 3);
                        var be = level.getBlockEntity(bp);
                        if (be instanceof CustomPortalBlockEntity pbe) {
                            pbe.setTargetDimension(sourceDimId);
                            pbe.setReturnDimension(thisDimId);
                            pbe.setPortalColor(portalColor);
                            pbe.setFrameBlock(frameBlockId);
                            pbe.setPortalWidth(portalWidth);
                            pbe.setPortalHeight(portalHeight);
                            pbe.setPortalId(portalId);
                            pbe.setDestination(sourceX, sourceY, sourceZ);
                            pbe.setHorizontal(true);
                            pbe.setNormalAxis("Y");
                        }
                        if (interiorCenter == null) interiorCenter = bp;
                    }
                }
            }
            if (interiorCenter != null) {
                registerPortal(portalId, thisDimId, interiorCenter);
            }
            return interiorCenter;
        } else {
            Direction.Axis axis = normalAxis != null && !normalAxis.isEmpty()
                ? Direction.Axis.valueOf(normalAxis) : Direction.Axis.Z;
            BlockState portalState = ModBlocks.CUSTOM_PORTAL.defaultBlockState()
                .setValue(CustomPortalBlock.HORIZONTAL, false)
                .setValue(CustomPortalBlock.AXIS, axis);

            int startX = x - 1;
            int startY = y;
            int startZ = z - 1;

            for (int dx = 0; dx <= portalWidth + 1; dx++) {
                level.setBlock(new BlockPos(startX + dx, startY, startZ), frameState, 3);
                level.setBlock(new BlockPos(startX + dx, startY + portalHeight + 1, startZ), frameState, 3);
            }
            for (int dy = 1; dy <= portalHeight; dy++) {
                level.setBlock(new BlockPos(startX, startY + dy, startZ), frameState, 3);
                level.setBlock(new BlockPos(startX + portalWidth + 1, startY + dy, startZ), frameState, 3);
            }

            BlockPos interiorCenter = null;
            for (int dx = 1; dx <= portalWidth; dx++) {
                for (int dy = 1; dy <= portalHeight; dy++) {
                    BlockPos pos = new BlockPos(startX + dx, startY + dy, startZ);
                    level.setBlock(pos, portalState, 3);
                    var be = level.getBlockEntity(pos);
                    if (be instanceof CustomPortalBlockEntity pbe) {
                        pbe.setTargetDimension(sourceDimId);
                        pbe.setReturnDimension(thisDimId);
                        pbe.setPortalColor(portalColor);
                        pbe.setFrameBlock(frameBlockId);
                        pbe.setPortalWidth(portalWidth);
                        pbe.setPortalHeight(portalHeight);
                        pbe.setPortalId(portalId);
                        pbe.setDestination(sourceX, sourceY, sourceZ);
                        pbe.setHorizontal(false);
                        pbe.setNormalAxis(axis.name());
                    }
                    if (interiorCenter == null) interiorCenter = pos;
                }
            }
            if (interiorCenter != null) {
                registerPortal(portalId, thisDimId, interiorCenter);
            }
            return interiorCenter;
        }
    }

    public static BlockPos findPartnerPortal(ServerLevel level, UUID portalId, String returnDimId) {
        String thisDimId = level.dimension().identifier().toString();
        System.out.println("[PD] findPartnerPortal: searching portalId=" + portalId
            + " in dim=" + thisDimId);

        // Check cache first
        Map<String, BlockPos> dims = portalCache.get(portalId);
        if (dims != null) {
            BlockPos cached = dims.get(thisDimId);
            if (cached != null) {
                System.out.println("[PD] findPartnerPortal: CACHE HIT at " + cached);
                return cached;
            }
        }

        // Fall back to scanning loaded chunks
        ServerChunkCache chunkSource = (ServerChunkCache) level.getChunkSource();
        var result = new BlockPos[1];

        chunkSource.chunkMap.forEachReadyToSendChunk(chunk -> {
            if (result[0] != null) return;
            for (var entry : chunk.getBlockEntities().entrySet()) {
                if (entry.getValue() instanceof CustomPortalBlockEntity pbe
                    && pbe.getPortalId().equals(portalId)) {
                    result[0] = entry.getKey();
                    return;
                }
            }
        });

        if (result[0] != null) {
            System.out.println("[PD] findPartnerPortal: FOUND in chunk scan at " + result[0]);
            // Update cache with found position
            registerPortal(portalId, thisDimId, result[0]);
        } else {
            System.out.println("[PD] findPartnerPortal: not found in cache or loaded chunks");
        }
        return result[0];
    }
}
