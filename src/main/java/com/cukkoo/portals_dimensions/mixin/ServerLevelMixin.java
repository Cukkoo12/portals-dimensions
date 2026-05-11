package com.cukkoo.portals_dimensions.mixin;

import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.dimension.DimensionRules;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {

    @Inject(method = "tick", at = @At("RETURN"))
    private void afterTick(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        DimensionConfig config = DimensionRules.getConfig(self.dimension());
        if (config == null) return;

        if (!config.isDayNightCycle()) {
            ((ServerLevelData) self.getLevelData()).setGameTime(config.getFixedTime());
        }

        String weather = config.getWeatherLock();
        if (!"NONE".equals(weather)) {
            WeatherData wd = self.getWeatherData();
            switch (weather) {
                case "CLEAR" -> {
                    wd.setRaining(false);
                    wd.setThundering(false);
                    wd.setRainTime(12000);
                    wd.setThunderTime(12000);
                }
                case "RAIN" -> {
                    wd.setRaining(true);
                    wd.setThundering(false);
                    wd.setRainTime(12000);
                }
                case "THUNDER" -> {
                    wd.setRaining(true);
                    wd.setThundering(true);
                    wd.setRainTime(12000);
                    wd.setThunderTime(12000);
                }
            }
        }

        // Ambient particles
        float intensity = config.getParticleIntensity();
        if (intensity > 0 && self.getGameTime() % Math.max(1, (int)(20 - intensity * 18)) == 0) {
            ParticleOptions particle = resolveParticle(config.getParticleType());
            for (ServerPlayer player : self.players()) {
                double px = player.getX() + (player.getRandom().nextDouble() - 0.5) * 16;
                double py = player.getY() + player.getRandom().nextDouble() * 8;
                double pz = player.getZ() + (player.getRandom().nextDouble() - 0.5) * 16;
                self.sendParticles(player, particle, true, true, px, py, pz, 1, 0, 0, 0, 0);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends ParticleOptions> T resolveParticle(String particleId) {
        try {
            var type = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.parse(particleId));
            return (T) type;
        } catch (Exception ignored) {}
        return (T) ParticleTypes.PORTAL;
    }
}
