package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRules;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerRespawnMixin {

    @Inject(method = "die", at = @At("HEAD"))
    private void onDie(DamageSource source, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ServerLevel level = self.level();
        DimensionConfig config = DimensionRules.getConfig(level.dimension());
        if (config == null || config.isRespawnAllowed()) return;

        // Clear respawn position so player respawns at world spawn (overworld)
        self.setRespawnPosition(
            new ServerPlayer.RespawnConfig(LevelData.RespawnData.DEFAULT, false),
            false
        );
    }
}
