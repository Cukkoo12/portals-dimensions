package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(NaturalSpawner.class)
public class NaturalSpawnerMixin {

    @Inject(method = "spawnForChunk", at = @At("HEAD"))
    private static void onSpawnForChunk(ServerLevel level, LevelChunk chunk,
                                         NaturalSpawner.SpawnState state,
                                         List<MobCategory> categories, CallbackInfo ci) {
        DimensionConfig config = DimensionRules.getConfig(level.dimension());
        if (config == null) return;

        if (!config.isNaturalSpawning()) {
            categories.removeIf(cat -> cat == MobCategory.CREATURE || cat == MobCategory.AMBIENT);
        }
    }
}
