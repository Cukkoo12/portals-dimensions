package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.client.ClientDimensionCache;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void afterExtractRenderState(ClientLevel level, float partialTick, Camera camera,
                                          SkyRenderState state, CallbackInfo ci) {
        if (level == null) return;
        DimensionConfig config = ClientDimensionCache.get(level.dimension());
        if (config == null) return;

        // Apply sky color from config
        state.skyColor = config.getSkyColor() & 0xFFFFFF;
    }
}
