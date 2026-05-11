package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.client.ClientDimensionCache;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void onSetupFog(Camera camera, int renderDistance, DeltaTracker tracker,
                             float partialTick, ClientLevel level,
                             CallbackInfoReturnable<FogData> cir) {
        if (level == null) return;
        DimensionConfig config = ClientDimensionCache.get(level.dimension());
        if (config == null) return;

        FogData data = cir.getReturnValue();

        // Apply fog color from config
        int fc = config.getFogColor();
        float fr = ((fc >> 16) & 0xFF) / 255f;
        float fg = ((fc >> 8) & 0xFF) / 255f;
        float fb = (fc & 0xFF) / 255f;
        data.color = new Vector4f(fr, fg, fb, data.color.w);

        // Apply fog density: lower density = farther fog
        float density = config.getFogDensity();
        if (density > 0) {
            float visibility = 512f / (density + 0.1f);
            data.environmentalEnd = Math.min(data.environmentalEnd, visibility);
            data.renderDistanceEnd = Math.min(data.renderDistanceEnd, visibility);
        }
    }
}
