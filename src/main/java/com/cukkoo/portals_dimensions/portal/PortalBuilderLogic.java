package com.cukkoo.portals_dimensions.portal;

import com.cukkoo.portals_dimensions.LighterSettings;
import com.cukkoo.portals_dimensions.ModBlocks;
import com.cukkoo.portals_dimensions.block.CustomPortalBlock;
import com.cukkoo.portals_dimensions.block.CustomPortalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;

public class PortalBuilderLogic {

    private static final Set<String> VALID_FRAME_BLOCKS = Set.of(
        "minecraft:obsidian", "minecraft:crying_obsidian", "minecraft:iron_block",
        "minecraft:gold_block", "minecraft:diamond_block", "minecraft:netherite_block",
        "minecraft:stone_bricks", "minecraft:deepslate_bricks", "minecraft:end_stone_bricks",
        "minecraft:blackstone", "minecraft:prismarine"
    );

    public static Set<String> getValidFrameBlocks() { return VALID_FRAME_BLOCKS; }

    public static boolean tryBuildPortal(Level level, BlockPos clickedPos,
                                          Direction clickedFace, LighterSettings settings,
                                          Player player) {
        Identifier frameId = Identifier.parse(settings.frameBlock());
        Block frameBlock = BuiltInRegistries.BLOCK.getValue(frameId);
        if (frameBlock == Blocks.AIR) return false;

        int width = settings.portalWidth();
        int height = settings.portalHeight();

        var result = findFrame(level, clickedPos, frameBlock, width, height);
        if (result == null) return false;

        if (settings.orientation() == LighterSettings.Orientation.VERTICAL
                && result.normalAxis() == Direction.Axis.Y)
            return false;
        if (settings.orientation() == LighterSettings.Orientation.HORIZONTAL
                && result.normalAxis() != Direction.Axis.Y)
            return false;

        fillPortal(level, result.minCorner(), result.maxCorner(), result.dir1(), result.dir2(),
                   result.depthCoord(), result.normalAxis(), settings, player);
        return true;
    }

    private record FrameResult(BlockPos minCorner, BlockPos maxCorner,
                               Direction dir1, Direction dir2,
                               int depthCoord, Direction.Axis normalAxis) {}

    // ==================== FRAME DETECTION ====================

    private static FrameResult findFrame(Level level, BlockPos start, Block frameBlock,
                                          int expectedWidth, int expectedHeight) {
        // Find the nearest frame block from the clicked position
        BlockPos origin = null;
        int searchDist = Math.max(expectedWidth, expectedHeight) + 3;
        outer:
        for (int dist = 0; dist <= searchDist; dist++) {
            for (Direction d : Direction.values()) {
                BlockPos check = start.relative(d, dist);
                if (level.getBlockState(check).is(frameBlock)) {
                    origin = check;
                    break outer;
                }
            }
        }
        if (origin == null) return null;

        // Try each normal axis
        Direction.Axis[] normals = {Direction.Axis.X, Direction.Axis.Z, Direction.Axis.Y};
        for (Direction.Axis normalAxis : normals) {
            var result = tryOrientation(level, origin, normalAxis, frameBlock,
                                        expectedWidth, expectedHeight);
            if (result != null) return result;
        }
        return null;
    }

    private static FrameResult tryOrientation(Level level, BlockPos origin,
                                               Direction.Axis normalAxis, Block frameBlock,
                                               int expectedWidth, int expectedHeight) {
        // Determine the two planar axes
        Direction.Axis p1, p2;
        if (normalAxis == Direction.Axis.X) { p1 = Direction.Axis.Y; p2 = Direction.Axis.Z; }
        else if (normalAxis == Direction.Axis.Y) { p1 = Direction.Axis.X; p2 = Direction.Axis.Z; }
        else { p1 = Direction.Axis.X; p2 = Direction.Axis.Y; }

        int depth = coord(origin, normalAxis);
        int maxSearch = Math.max(expectedWidth, expectedHeight) + 5;

        // Step 1: Step from origin INTO the portal interior
        BlockPos interiorStart = findInterior(level, origin, normalAxis, p1, p2, frameBlock, maxSearch);
        if (interiorStart == null) return null;

        // Step 2: From interior, walk in 4 planar directions to find the frame edges
        Direction p1Pos = dir(p1, true);
        Direction p1Neg = dir(p1, false);
        Direction p2Pos = dir(p2, true);
        Direction p2Neg = dir(p2, false);

        int maxP1 = walkInteriorBound(level, interiorStart, p1Pos, frameBlock, maxSearch);
        int minP1 = walkInteriorBound(level, interiorStart, p1Neg, frameBlock, maxSearch);
        int maxP2 = walkInteriorBound(level, interiorStart, p2Pos, frameBlock, maxSearch);
        int minP2 = walkInteriorBound(level, interiorStart, p2Neg, frameBlock, maxSearch);

        // Interior dimensions
        int intW = maxP1 - minP1 + 1;
        int intH = maxP2 - minP2 + 1;

        boolean match = (intW >= expectedWidth && intH >= expectedHeight)
                     || (intW >= expectedHeight && intH >= expectedWidth);
        if (!match || intW < 1 || intH < 1) return null;

        // Frame edge coordinates (one outside interior on each side)
        int frameMinP1 = minP1 - 1;
        int frameMaxP1 = maxP1 + 1;
        int frameMinP2 = minP2 - 1;
        int frameMaxP2 = maxP2 + 1;

        // Step 3: Validate all non-corner positions on the 4 frame edges
        // Top edge: p1 = frameMaxP1, p2 from frameMinP2+1 to frameMaxP2-1
        for (int v2 = frameMinP2 + 1; v2 < frameMaxP2; v2++) {
            if (!level.getBlockState(planePos(depth, frameMaxP1, v2, normalAxis)).is(frameBlock))
                return null;
        }
        // Bottom edge: p1 = frameMinP1, p2 from frameMinP2+1 to frameMaxP2-1
        for (int v2 = frameMinP2 + 1; v2 < frameMaxP2; v2++) {
            if (!level.getBlockState(planePos(depth, frameMinP1, v2, normalAxis)).is(frameBlock))
                return null;
        }
        // Left edge: p2 = frameMinP2, p1 from frameMinP1+1 to frameMaxP1-1
        for (int v1 = frameMinP1 + 1; v1 < frameMaxP1; v1++) {
            if (!level.getBlockState(planePos(depth, v1, frameMinP2, normalAxis)).is(frameBlock))
                return null;
        }
        // Right edge: p2 = frameMaxP2, p1 from frameMinP1+1 to frameMaxP1-1
        for (int v1 = frameMinP1 + 1; v1 < frameMaxP1; v1++) {
            if (!level.getBlockState(planePos(depth, v1, frameMaxP2, normalAxis)).is(frameBlock))
                return null;
        }

        // Step 4: Validate interior is clear (all air or replaceable)
        for (int v1 = minP1; v1 <= maxP1; v1++) {
            for (int v2 = minP2; v2 <= maxP2; v2++) {
                BlockState s = level.getBlockState(planePos(depth, v1, v2, normalAxis));
                if (!s.isAir() && !s.canBeReplaced()) return null;
            }
        }

        // Step 5: Reject if there are frame blocks immediately outside edges (adjacent structures)
        // Check just outside each edge (not corners)
        for (int v2 = frameMinP2 + 1; v2 < frameMaxP2; v2++) {
            if (level.getBlockState(planePos(depth, frameMaxP1 + 1, v2, normalAxis)).is(frameBlock))
                return null;
            if (level.getBlockState(planePos(depth, frameMinP1 - 1, v2, normalAxis)).is(frameBlock))
                return null;
        }
        for (int v1 = frameMinP1 + 1; v1 < frameMaxP1; v1++) {
            if (level.getBlockState(planePos(depth, v1, frameMaxP2 + 1, normalAxis)).is(frameBlock))
                return null;
            if (level.getBlockState(planePos(depth, v1, frameMinP2 - 1, normalAxis)).is(frameBlock))
                return null;
        }

        // Build result — dir1 is the width direction, dir2 is height
        Direction dir1, dir2;
        if (intW == expectedWidth) {
            dir1 = Direction.fromAxisAndDirection(p1, Direction.AxisDirection.POSITIVE);
            dir2 = Direction.fromAxisAndDirection(p2, Direction.AxisDirection.POSITIVE);
        } else {
            dir1 = Direction.fromAxisAndDirection(p2, Direction.AxisDirection.POSITIVE);
            dir2 = Direction.fromAxisAndDirection(p1, Direction.AxisDirection.POSITIVE);
        }

        // Interior corners (min and max interior positions)
        BlockPos minCorner = planePos(depth, minP1, minP2, normalAxis);
        BlockPos maxCorner = planePos(depth, maxP1, maxP2, normalAxis);

        return new FrameResult(minCorner, maxCorner, dir1, dir2, depth, normalAxis);
    }

    /**
     * Step from a frame block origin into the portal interior.
     * For edge blocks: walk perpendicular to the edge into the interior.
     * For corner blocks: walk diagonally between the two edge directions.
     */
    private static BlockPos findInterior(Level level, BlockPos origin,
                                          Direction.Axis normalAxis,
                                          Direction.Axis p1, Direction.Axis p2,
                                          Block frameBlock, int maxDist) {
        Direction p1Pos = dir(p1, true);
        Direction p1Neg = dir(p1, false);
        Direction p2Pos = dir(p2, true);
        Direction p2Neg = dir(p2, false);

        // Try cardinal directions: walk until hitting opposite frame edge
        Direction[] cardinals = {p1Pos, p1Neg, p2Pos, p2Neg};
        for (Direction dir : cardinals) {
            BlockPos.MutableBlockPos pos = origin.mutable();
            int airCount = 0;
            for (int i = 0; i < maxDist; i++) {
                pos.move(dir);
                BlockState s = level.getBlockState(pos);
                if (s.is(frameBlock)) {
                    if (airCount > 0) return origin.relative(dir); // found interior
                    break; // immediate frame neighbor — along the edge
                } else if (s.isAir() || s.canBeReplaced()) {
                    airCount++;
                } else {
                    break; // solid non-frame blocks the way
                }
            }
        }

        // No cardinal direction works — origin might be a corner.
        // Try diagonal: sum the two edge direction step vectors
        Direction edge1 = null, edge2 = null;
        for (Direction d : cardinals) {
            if (level.getBlockState(origin.relative(d)).is(frameBlock)) {
                if (edge1 == null) edge1 = d;
                else if (edge2 == null) edge2 = d;
            }
        }
        if (edge1 != null && edge2 != null) {
            int dx = edge1.getStepX() + edge2.getStepX();
            int dy = edge1.getStepY() + edge2.getStepY();
            int dz = edge1.getStepZ() + edge2.getStepZ();
            BlockPos diag = origin.offset(dx, dy, dz);
            if (level.getBlockState(diag).isAir() || level.getBlockState(diag).canBeReplaced()) {
                return diag;
            }
        }

        return null;
    }

    // ==================== INTERIOR WALK ====================

    /** Walk from interiorStart in dir, return the coordinate of the last air block
     *  before hitting a frame block. */
    private static int walkInteriorBound(Level level, BlockPos start, Direction dir,
                                          Block frameBlock, int maxDist) {
        BlockPos.MutableBlockPos pos = start.mutable();
        int lastAir = coord(start, dir.getAxis());
        for (int i = 0; i < maxDist; i++) {
            pos.move(dir);
            BlockState s = level.getBlockState(pos);
            if (s.is(frameBlock)) return lastAir;
            if (!s.isAir() && !s.canBeReplaced()) return lastAir;
            lastAir = coord(pos, dir.getAxis());
        }
        return lastAir;
    }

    // ==================== PORTAL FILL ====================

    private static void fillPortal(Level level, BlockPos min, BlockPos max,
                                    Direction dir1, Direction dir2,
                                    int depthCoord, Direction.Axis normalAxis,
                                    LighterSettings settings, Player player) {
        UUID portalId = UUID.randomUUID();
        boolean isHorizontal = settings.orientation() == LighterSettings.Orientation.HORIZONTAL;
        BlockState portalState = ModBlocks.CUSTOM_PORTAL.defaultBlockState()
            .setValue(CustomPortalBlock.HORIZONTAL, isHorizontal);
        if (!isHorizontal && normalAxis != Direction.Axis.Y) {
            portalState = portalState.setValue(CustomPortalBlock.AXIS, normalAxis);
        }
        String axisStr = normalAxis.name();

        for (int d1 = getAxis(min, dir1); d1 <= getAxis(max, dir1); d1++) {
            for (int d2 = getAxis(min, dir2); d2 <= getAxis(max, dir2); d2++) {
                int bx = normalAxis == Direction.Axis.X ? depthCoord
                       : (dir1.getAxis() == Direction.Axis.X ? d1 : d2);
                int by = normalAxis == Direction.Axis.Y ? depthCoord
                       : (dir1.getAxis() == Direction.Axis.Y ? d1 : d2);
                int bz = normalAxis == Direction.Axis.Z ? depthCoord
                       : (dir1.getAxis() == Direction.Axis.Z ? d1 : d2);
                BlockPos bp = new BlockPos(bx, by, bz);
                level.setBlock(bp, portalState, 3);
                var be = level.getBlockEntity(bp);
                if (be instanceof CustomPortalBlockEntity pbe) {
                    pbe.setTargetDimension(settings.targetDimension().toLowerCase());
                    pbe.setPortalColor(settings.portalColor());
                    pbe.setFrameBlock(settings.frameBlock());
                    pbe.setPortalWidth(settings.portalWidth());
                    pbe.setPortalHeight(settings.portalHeight());
                    pbe.setPortalId(portalId);
                    pbe.setLighterUuid(player.getUUID());
                    pbe.setReturnDimension(level.dimension().identifier().toString());
                    pbe.setHorizontal(isHorizontal);
                    pbe.setNormalAxis(axisStr);
                }
            }
        }

        // Register original portal in global cache
        int cx = (min.getX() + max.getX()) / 2;
        int cy = (min.getY() + max.getY()) / 2;
        int cz = (min.getZ() + max.getZ()) / 2;
        BlockPos center = new BlockPos(cx, cy, cz);
        TeleportHandler.registerPortal(portalId, level.dimension().identifier().toString(), center);
    }

    // ==================== COORDINATE HELPERS ====================

    private static int coord(BlockPos pos, Direction.Axis axis) {
        return switch (axis) {
            case X -> pos.getX(); case Y -> pos.getY(); case Z -> pos.getZ();
        };
    }

    private static Direction dir(Direction.Axis axis, boolean positive) {
        return Direction.fromAxisAndDirection(axis,
            positive ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
    }

    /** Create a BlockPos in the plane perpendicular to normalAxis at given depth.
     *  (v1, v2) map to the two planar axes in order: if normal=X, plane=(Y,Z); normal=Y → (X,Z); normal=Z → (X,Y). */
    private static BlockPos planePos(int depth, int v1, int v2, Direction.Axis normal) {
        return switch (normal) {
            case X -> new BlockPos(depth, v1, v2);
            case Y -> new BlockPos(v1, depth, v2);
            case Z -> new BlockPos(v1, v2, depth);
        };
    }

    private static int getAxis(BlockPos pos, Direction dir) {
        return switch (dir.getAxis()) {
            case X -> pos.getX(); case Y -> pos.getY(); case Z -> pos.getZ();
        };
    }
}
