package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.client.ClientDimensionCache;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public class LightmapMixin {

    @Inject(method = "extract", at = @At("RETURN"))
    private void overrideAmbientLight(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;

        DimensionConfig config = ClientDimensionCache.get(level.dimension());
        if (config == null) return;

        int lightLevel = config.getLightLevel();
        if (lightLevel >= 15) return;

        float ambient = lightLevel / 15.0f;
        state.ambientColor = new Vector3f(ambient, ambient, ambient);
    }
}
