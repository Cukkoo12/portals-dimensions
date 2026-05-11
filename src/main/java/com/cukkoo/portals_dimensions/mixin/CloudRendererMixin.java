package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.client.ClientDimensionCache;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.util.ARGB;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CloudRenderer.class)
public class CloudRendererMixin {

    @Redirect(method = "render",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/util/ARGB;vector4fFromARGB32(I)Lorg/joml/Vector4f;"))
    private Vector4f overrideCloudColor(int originalColor) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            DimensionConfig config = ClientDimensionCache.get(level.dimension());
            if (config != null) {
                return ARGB.vector4fFromARGB32(0xFF000000 | (config.getCloudColor() & 0xFFFFFF));
            }
        }
        return ARGB.vector4fFromARGB32(originalColor);
    }
}
