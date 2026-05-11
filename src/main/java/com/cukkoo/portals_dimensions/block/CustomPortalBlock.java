package com.cukkoo.portals_dimensions.block;

import com.cukkoo.portals_dimensions.portal.TeleportHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CustomPortalBlock extends NetherPortalBlock implements EntityBlock {

    public static final BooleanProperty HORIZONTAL = BooleanProperty.create("horizontal");
    private static final VoxelShape HORIZONTAL_SHAPE = Block.box(0, 7, 0, 16, 9, 16);
    private static final VoxelShape VERTICAL_SHAPE_X = Block.box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape VERTICAL_SHAPE_Z = Block.box(0, 0, 7, 16, 16, 9);

    public CustomPortalBlock(ResourceKey<net.minecraft.world.level.block.Block> key) {
        super(Properties.of()
            .setId(key)
            .noOcclusion()
            .noCollision()
            .lightLevel(state -> 11)
            .strength(-1.0f, 3600000.0f)
            .noLootTable()
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, HORIZONTAL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(HORIZONTAL)) return HORIZONTAL_SHAPE;
        return state.getValue(AXIS) == Direction.Axis.X ? VERTICAL_SHAPE_X : VERTICAL_SHAPE_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess tickAccess,
                                      BlockPos pos, Direction direction, BlockPos neighborPos,
                                      BlockState neighborState, RandomSource random) {
        return state;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CustomPortalBlockEntity(pos, state);
    }

    @Override
    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        System.out.println("[PD] getPortalDestination: entity=" + entity.getName().getString()
            + " sourceDim=" + level.dimension().identifier() + " pos=" + pos);

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CustomPortalBlockEntity portalBe)) {
            System.out.println("[PD] No CustomPortalBlockEntity at " + pos);
            return null;
        }

        // Ensure source portal is in global cache (handles portals loaded from disk)
        TeleportHandler.registerPortal(portalBe.getPortalId(),
            level.dimension().identifier().toString(), pos);

        String targetDimStr = portalBe.getTargetDimension();
        System.out.println("[PD] getPortalDestination: portalId=" + portalBe.getPortalId()
            + " targetDim=" + targetDimStr
            + " returnDim=" + portalBe.getReturnDimension()
            + " hasDest=" + portalBe.hasDestination());

        if (targetDimStr == null || targetDimStr.isEmpty()) {
            targetDimStr = "minecraft:overworld";
        }

        ServerLevel targetLevel = resolveTargetLevel(level, targetDimStr);
        if (targetLevel == null) {
            targetLevel = level.getServer().overworld();
        }

        double destX, destY, destZ;

        String sourceDimId = level.dimension().identifier().toString();
        BlockPos partnerPos = TeleportHandler.findPartnerPortal(targetLevel, portalBe.getPortalId(), sourceDimId);
        if (partnerPos != null) {
            destX = partnerPos.getX() + 0.5;
            destY = partnerPos.getY() + 0.5;
            destZ = partnerPos.getZ() + 0.5;
            System.out.println("[PD] Found partner portal at: " + partnerPos);
        } else if (portalBe.hasDestination()) {
            destX = portalBe.getDestX() + 0.5;
            destY = portalBe.getDestY();
            destZ = portalBe.getDestZ() + 0.5;
            System.out.println("[PD] Using stored destination: " + portalBe.getDestX() + "," + portalBe.getDestY() + "," + portalBe.getDestZ());
        } else {
            int sourceX = pos.getX(), sourceY = pos.getY(), sourceZ = pos.getZ();
            destX = entity.getX();
            destZ = entity.getZ();
            destY = TeleportHandler.findSafeY(targetLevel, (int) destX, (int) destZ);
            System.out.println("[PD] Building partner portal at: (" + (int)destX + "," + (int)destY + "," + (int)destZ + ")");

            BlockPos built = TeleportHandler.buildPartnerPortal(
                targetLevel, (int) destX, (int) destY, (int) destZ,
                portalBe.getPortalId(), portalBe.getPortalColor(),
                portalBe.getFrameBlock(), portalBe.getPortalWidth(),
                portalBe.getPortalHeight(), sourceDimId,
                sourceX, sourceY, sourceZ,
                portalBe.isHorizontal(), portalBe.getNormalAxis());
            if (built != null) {
                destX = built.getX() + 0.5;
                destY = built.getY() + 0.5;
                destZ = built.getZ() + 0.5;
                System.out.println("[PD] Partner portal built at: " + built);
                if (level.getBlockEntity(pos) instanceof CustomPortalBlockEntity origBe) {
                    origBe.setDestination(built.getX(), built.getY(), built.getZ());
                }
            } else {
                System.out.println("[PD] buildPartnerPortal returned null");
            }
        }

        System.out.println("[PD] Teleport: dim=" + targetLevel.dimension().identifier()
            + " pos=" + String.format("%.0f", destX) + "," + String.format("%.0f", destY) + "," + String.format("%.0f", destZ));

        return new TeleportTransition(
            targetLevel,
            new Vec3(destX, destY, destZ),
            entity.getDeltaMovement(),
            entity.getYRot(),
            entity.getXRot(),
            TeleportTransition.PLAY_PORTAL_SOUND
        );
    }

    private static ServerLevel resolveTargetLevel(ServerLevel sourceLevel, String targetDimStr) {
        String safe = targetDimStr.toLowerCase().replaceAll("[^a-z0-9/._:-]", "_");
        Identifier targetId = Identifier.parse(safe);
        ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, targetId);

        ServerLevel targetLevel = sourceLevel.getServer().getLevel(targetKey);
        if (targetLevel != null) return targetLevel;

        String sanitizedPath = targetId.getPath().replaceAll("[^a-z0-9/._-]", "_");

        // Also try fully sanitized version (replace colon too, matching DimensionRegistrar.sanitizeId)
        String fullySanitized = targetDimStr.toLowerCase().replaceAll("[^a-z0-9/._-]", "_");
        Identifier fullySanitizedId = Identifier.fromNamespaceAndPath("portals_dimensions", fullySanitized);

        if (!"portals_dimensions".equals(targetId.getNamespace())) {
            Identifier prefixedId = Identifier.fromNamespaceAndPath("portals_dimensions", targetId.getPath());
            targetLevel = sourceLevel.getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, prefixedId));
            if (targetLevel != null) {
                System.out.println("[PortalsDimensions] Resolved dimension via prefix: " + prefixedId);
                return targetLevel;
            }

            if (!sanitizedPath.equals(targetId.getPath())) {
                Identifier sanitizedId = Identifier.fromNamespaceAndPath("portals_dimensions", sanitizedPath);
                targetLevel = sourceLevel.getServer().getLevel(
                    ResourceKey.create(Registries.DIMENSION, sanitizedId));
                if (targetLevel != null) {
                    System.out.println("[PortalsDimensions] Resolved dimension via sanitized path: " + sanitizedId);
                    return targetLevel;
                }
            }

            // Try fully sanitized (colon→underscore, matching how DimensionRegistrar stores it)
            targetLevel = sourceLevel.getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, fullySanitizedId));
            if (targetLevel != null) {
                System.out.println("[PortalsDimensions] Resolved dimension via full sanitize: " + fullySanitizedId);
                return targetLevel;
            }
        }

        for (ServerLevel level : sourceLevel.getServer().getAllLevels()) {
            String levelPath = level.dimension().identifier().getPath();
            if (levelPath.equals(targetId.getPath()) || levelPath.equals(sanitizedPath)
                || levelPath.equals(fullySanitized)
                || levelPath.endsWith("_" + targetId.getPath())) {
                System.out.println("[PortalsDimensions] Resolved dimension via path scan: "
                    + level.dimension().identifier());
                return level;
            }
        }

        System.out.println("[PortalsDimensions] Target dimension not found: " + targetDimStr
            + ", falling back to overworld");
        return sourceLevel.getServer().overworld();
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof net.minecraft.server.level.ServerPlayer ? 1 : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) != 0) return;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CustomPortalBlockEntity portalBe)) return;
        int color = portalBe.getPortalColor() & 0xFFFFFF;

        double px = pos.getX() + random.nextDouble();
        double py = pos.getY() + random.nextDouble();
        double pz = pos.getZ() + random.nextDouble();

        level.addParticle(new net.minecraft.core.particles.DustParticleOptions(color, 0.8f),
            px, py, pz, 0, 0, 0);
    }
}
