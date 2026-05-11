package com.cukkoo.portals_dimensions.dimension;

import com.cukkoo.portals_dimensions.math.PerlinNoise3D;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;

public class MathFormulaBiomeSource extends BiomeSource {

    private final List<Holder<Biome>> biomes;

    public MathFormulaBiomeSource(List<Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return MapCodec.unit(this);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        if (biomes.isEmpty()) return null;
        if (biomes.size() == 1) return biomes.get(0);

        // Two-axis noise for temperature/humidity-like natural biome placement
        double temp = PerlinNoise3D.fbm(x * 0.003, 0, z * 0.003, 3, 2.0, 0.5);
        double humid = PerlinNoise3D.fbm(x * 0.003 + 500, 0, z * 0.003 + 500, 3, 2.0, 0.5);

        // Map to grid position based on biome count
        int cols = Math.min(biomes.size(), 4);
        int rows = (biomes.size() + cols - 1) / cols;

        int col = (int) ((temp + 1.0) / 2.0 * cols);
        int row = (int) ((humid + 1.0) / 2.0 * rows);
        if (col >= cols) col = cols - 1;
        if (row >= rows) row = rows - 1;
        if (col < 0) col = 0;
        if (row < 0) row = 0;

        int idx = row * cols + col;
        if (idx >= biomes.size()) idx = biomes.size() - 1;
        return biomes.get(idx);
    }

    @Override
    protected java.util.stream.Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }
}
