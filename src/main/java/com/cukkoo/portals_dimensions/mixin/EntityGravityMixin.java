package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityGravityMixin {

    @Inject(method = "getGravity()D", at = @At("RETURN"), cancellable = true)
    private void modifyGravity(CallbackInfoReturnable<Double> cir) {
        Entity self = (Entity) (Object) this;
        if (self.level() == null) return;
        DimensionConfig config = DimensionRules.getConfig(self.level().dimension());
        if (config != null) {
            float mult = config.getGravityMultiplier();
            if (mult != 1.0f) {
                cir.setReturnValue(cir.getReturnValue() * mult);
            }
        }
    }
}
