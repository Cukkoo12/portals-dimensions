package com.cukkoo.portals_dimensions.dimension;

import com.cukkoo.portals_dimensions.math.MathExpression;
import com.cukkoo.portals_dimensions.math.PerlinNoise3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import com.mojang.serialization.MapCodec;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class MathFormulaChunkGenerator extends ChunkGenerator {

    private final MathExpression.CompiledExpression formula;
    private final String formulaText;
    private final int seaLevel;
    private final int minY;
    private final int genDepth;
    private final int maxY;
    private final BlockState surfaceBlock;
    private final BlockState undergroundBlock;
    private final BlockState fluidBlock;
    private final BlockState air = Blocks.AIR.defaultBlockState();
    private final BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
    private final boolean caves;
    private final float caveDensity;
    private final boolean oreGeneration;
    private final boolean is3D;
    private final boolean smoothTerrain;
    private final double scale;
    private final boolean structureGeneration;

    public MathFormulaChunkGenerator(BiomeSource biomeSource,
                                     Holder<DimensionType> dimTypeHolder,
                                     DimensionConfig config) {
        super(biomeSource);
        this.formulaText = config.getFormula();
        this.formula = MathExpression.compile(formulaText);
        this.minY = dimTypeHolder.value().minY();
        this.genDepth = dimTypeHolder.value().height();
        this.maxY = minY + genDepth;
        this.seaLevel = config.getSeaLevel();
        this.caves = config.isCaveGeneration();
        this.caveDensity = config.getCaveDensity();
        this.oreGeneration = config.isOreGeneration();
        this.is3D = formula.is3D();
        this.smoothTerrain = config.isSmoothTerrain();
        float rawScale = config.getCoordinateScale();
        this.scale = rawScale > 0.01f ? rawScale : 8.0;
        this.structureGeneration = config.isStructureGeneration();

        Block surface = resolveBlock(config.getSurfaceBlock());
        Block underground = resolveBlock(config.getUndergroundBlock());
        Block fluid = resolveBlock(config.getFluidBlock());
        if (fluid == Blocks.AIR) fluid = Blocks.WATER;
        this.surfaceBlock = surface.defaultBlockState();
        this.undergroundBlock = underground.defaultBlockState();
        this.fluidBlock = fluid.defaultBlockState();
    }

    private static Block resolveBlock(String blockId) {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockId));
        return block != Blocks.AIR ? block : Blocks.STONE;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return MapCodec.unit(this);
    }

    private BlockState getOreBlock(int y, double oreNoise) {
        if (y <= minY + 3) return null;
        if (y >= 0 && y <= 128 && oreNoise > 0.92) return Blocks.COAL_ORE.defaultBlockState();
        if (y >= -16 && y <= 56 && oreNoise > 0.94) return Blocks.IRON_ORE.defaultBlockState();
        if (y >= -16 && y <= 112 && oreNoise > 0.935) return Blocks.COPPER_ORE.defaultBlockState();
        if (y >= -64 && y <= 32 && oreNoise > 0.97) return Blocks.GOLD_ORE.defaultBlockState();
        if (y >= -64 && y <= 15 && oreNoise > 0.955) return Blocks.REDSTONE_ORE.defaultBlockState();
        if (y >= -64 && y <= 16 && oreNoise > 0.985) return Blocks.DIAMOND_ORE.defaultBlockState();
        if (y >= -64 && y <= 64 && oreNoise > 0.975) return Blocks.LAPIS_ORE.defaultBlockState();
        return null;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                         StructureManager structureManager,
                                                         ChunkAccess chunk) {
        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();

        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int worldX = startX + dx;
                int worldZ = startZ + dz;

                if (is3D) {
                    fillColumn3D(chunk, worldX, worldZ);
                } else {
                    fillColumn2D(chunk, worldX, worldZ);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    private void fillColumn2D(ChunkAccess chunk, int worldX, int worldZ) {
        double h = formula.eval(worldX / scale, worldZ / scale);
        int surfaceY;
        double frac = 0;

        if (smoothTerrain) {
            // Use floor + fractional part for smooth surface transition
            surfaceY = (int) Math.floor(h);
            frac = h - surfaceY;
            // Less aggressive clamping for smooth terrain
            surfaceY = Math.clamp(surfaceY, minY + 3, maxY - 3);
        } else {
            surfaceY = (int) Math.round(h);
            surfaceY = Math.clamp(surfaceY, minY + 4, maxY - 3);
        }

        for (int y = minY; y < maxY; y++) {
            BlockPos pos = new BlockPos(worldX, y, worldZ);
            BlockState block = air;

            if (y <= minY + 2) {
                block = bedrock;
            } else if (y < surfaceY) {
                boolean isCaveAir = false;
                if (caves && y > minY + 3 && y < surfaceY - 2) {
                    double caveVal = PerlinNoise3D.fbm(
                        worldX * 0.05, y * 0.08, worldZ * 0.05, 3, 2.0, 0.5);
                    if (caveVal > (1.0 - caveDensity)) {
                        block = air;
                        isCaveAir = true;
                    }
                }
                if (!isCaveAir) {
                    if (oreGeneration && undergroundBlock.is(Blocks.STONE)) {
                        double oreNoise = PerlinNoise3D.noise(
                            worldX * 0.1, y * 0.12, worldZ * 0.1);
                        BlockState ore = getOreBlock(y, oreNoise);
                        block = ore != null ? ore : undergroundBlock;
                    } else {
                        block = undergroundBlock;
                    }
                }
            } else if (y == surfaceY) {
                if (smoothTerrain && frac < 0.5) {
                    // Fractional height is close to next block — mix surface/underground
                    block = frac > 0.3 ? surfaceBlock : undergroundBlock;
                } else {
                    block = surfaceBlock;
                }
            } else if (y <= seaLevel) {
                block = fluidBlock;
            } else {
                block = air;
            }

            chunk.setBlockState(pos, block, 0);
        }
    }

    private void fillColumn3D(ChunkAccess chunk, int worldX, int worldZ) {
        int topSolid = minY - 1;
        boolean[] solid = new boolean[maxY - minY];

        // First pass: determine solid/air for each y
        for (int yi = 0; yi < maxY - minY; yi++) {
            int y = minY + yi;
            double density = formula.eval3d(worldX / scale, y, worldZ / scale);
            if (smoothTerrain) {
                // Add subtle noise perturbation to threshold for natural-looking surfaces
                double perturbation = PerlinNoise3D.noise(worldX * 0.3, y * 0.3, worldZ * 0.3) * 0.8;
                solid[yi] = density + perturbation > 0;
            } else {
                solid[yi] = density > 0;
            }
            if (solid[yi] && y > topSolid) topSolid = y;
        }

        // Second pass: place blocks
        for (int yi = 0; yi < maxY - minY; yi++) {
            int y = minY + yi;
            BlockPos pos = new BlockPos(worldX, y, worldZ);
            BlockState block;

            if (y <= minY + 2) {
                block = bedrock;
            } else if (solid[yi]) {
                if (y == topSolid && topSolid > seaLevel) {
                    block = surfaceBlock;
                } else {
                    // 1-2 blocks below surface: mix toward surface appearance
                    if (smoothTerrain && topSolid - y <= 2 && topSolid > seaLevel) {
                        block = topSolid - y == 1 ? surfaceBlock : undergroundBlock;
                    } else if (oreGeneration && undergroundBlock.is(Blocks.STONE) && y < topSolid - 2) {
                        double oreNoise = PerlinNoise3D.noise(
                            worldX * 0.1, y * 0.12, worldZ * 0.1);
                        BlockState ore = getOreBlock(y, oreNoise);
                        block = ore != null ? ore : undergroundBlock;
                    } else {
                        block = undergroundBlock;
                    }
                }
            } else if (y <= seaLevel && y > topSolid) {
                block = fluidBlock;
            } else {
                block = air;
            }

            chunk.setBlockState(pos, block, 0);
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type,
                              LevelHeightAccessor level, RandomState randomState) {
        if (is3D) {
            for (int yi = maxY - 1 - minY; yi >= 0; yi--) {
                int y = minY + yi;
                if (formula.eval3d(x / scale, y, z / scale) > 0) return y;
            }
            return minY;
        }
        double h = formula.eval(x / scale, z / scale);
        return Math.clamp((int) Math.round(h), minY, maxY - 1);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level,
                                      RandomState randomState) {
        BlockState[] states = new BlockState[genDepth];
        if (is3D) {
            int topSolid = minY - 1;
            for (int i = genDepth - 1; i >= 0; i--) {
                int y = minY + i;
                if (formula.eval3d(x / scale, y, z / scale) > 0) { topSolid = y; break; }
            }
            for (int i = 0; i < genDepth; i++) {
                int y = minY + i;
                if (y <= minY + 2) states[i] = bedrock;
                else if (formula.eval3d(x / scale, y, z / scale) > 0) {
                    states[i] = (y == topSolid && topSolid > seaLevel) ? surfaceBlock : undergroundBlock;
                } else if (y <= seaLevel) states[i] = fluidBlock;
                else states[i] = air;
            }
        } else {
            int h = (int) Math.round(formula.eval(x / scale, z / scale));
            h = Math.clamp(h, minY, maxY - 1);
            for (int i = 0; i < genDepth; i++) {
                int y = minY + i;
                if (y <= minY + 2) states[i] = bedrock;
                else if (y < h) states[i] = undergroundBlock;
                else if (y == h) states[i] = surfaceBlock;
                else if (y <= seaLevel) states[i] = fluidBlock;
                else states[i] = air;
            }
        }
        return new NoiseColumn(minY, states);
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures,
                              RandomState randomState, ChunkAccess chunk) {}

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState,
                              BiomeManager biomeManager, StructureManager structures,
                              ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        if (!structureGeneration) return;
        ChunkPos center = region.getCenter();
        int surfaceY = region.getHeight(Heightmap.Types.MOTION_BLOCKING,
            center.getMiddleBlockX(), center.getMiddleBlockZ());
        BlockPos samplePos = center.getMiddleBlockPosition(surfaceY);
        Holder<Biome> biome = region.getBiomeManager().getBiome(samplePos);
        NaturalSpawner.spawnMobsForChunkGeneration(region, biome, center, region.getRandom());
    }

    @Override
    public void createStructures(RegistryAccess registryAccess,
                                  ChunkGeneratorStructureState structureState,
                                  StructureManager structureManager,
                                  ChunkAccess chunk,
                                  StructureTemplateManager templateManager,
                                  ResourceKey<Level> dimensionKey) {
        if (structureGeneration) {
            super.createStructures(registryAccess, structureState, structureManager,
                chunk, templateManager, dimensionKey);
        }
    }

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structureManager,
                                  ChunkAccess chunk) {
        if (structureGeneration) {
            super.createReferences(level, structureManager, chunk);
        }
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk,
                                      StructureManager structureManager) {
        if (structureGeneration) {
            super.applyBiomeDecoration(level, chunk, structureManager);
        }
    }

    @Override
    public int getGenDepth() { return genDepth; }

    @Override
    public int getSeaLevel() { return seaLevel; }

    @Override
    public int getMinY() { return minY; }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState,
                                    BlockPos pos) {
        info.add("MathFormula: " + formulaText);
    }
}
