package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.client.ClientDimensionCache;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BiomeAmbientSoundsHandler.class)
public class AmbientSoundsMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onTick(CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;

        DimensionConfig config = ClientDimensionCache.get(level.dimension());
        if (config != null && !config.isAmbientSounds()) {
            ci.cancel();
        }
    }
}
