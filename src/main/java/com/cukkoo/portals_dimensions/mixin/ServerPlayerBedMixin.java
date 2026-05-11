package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRules;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerBedMixin {

    @Inject(method = "startSleepInBed", at = @At("HEAD"), cancellable = true)
    private void onStartSleepInBed(BlockPos pos, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ServerLevel level = self.level();
        if (level == null) return;

        DimensionConfig config = DimensionRules.getConfig(level.dimension());
        if (config == null) return;

        if (!config.isBedWorks()) {
            self.sendSystemMessage(Component.literal("Beds don't work in this dimension."));
            cir.setReturnValue(Either.left(Player.BedSleepingProblem.OTHER_PROBLEM));
        }
    }
}
