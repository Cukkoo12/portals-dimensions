package com.cukkoo.portals_dimensions;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import java.util.Base64;
import java.util.List;

public record LighterSettings(
    int portalWidth,
    int portalHeight,
    Orientation orientation,
    String frameBlock,
    int portalColor,
    String displayName,
    String targetDimension,
    String terrainType,
    String biomeId,
    boolean mixedBiomes,
    List<String> biomeList,
    int ambientLightColor,
    int fogColor,
    int lightLevel,
    float gravityMultiplier,
    boolean dayNightCycle,
    int fixedTime,
    boolean mobSpawning,
    float coordinateScale,
    String particleType,
    float particleIntensity,
    int skyColor,
    String weatherLock,
    boolean ambientSounds,
    int waterColor
) {
    public enum Orientation {
        VERTICAL, HORIZONTAL
    }

    private static final Gson GSON = new Gson();

    public static final Codec<LighterSettings> CODEC = Codec.STRING.xmap(
        json -> {
            LighterSettings s = GSON.fromJson(json, LighterSettings.class);
            return s != null ? s : defaults();
        },
        GSON::toJson
    );

    public static final StreamCodec<FriendlyByteBuf, LighterSettings> STREAM_CODEC =
        StreamCodec.of(
            (buf, settings) -> buf.writeUtf(GSON.toJson(settings)),
            buf -> {
                LighterSettings s = GSON.fromJson(buf.readUtf(), LighterSettings.class);
                return s != null ? s : defaults();
            }
        );

    public static LighterSettings defaults() {
        return new LighterSettings(
            4, 5, Orientation.VERTICAL, "minecraft:obsidian", 0xFF6B3FA0,
            "Portal Lighter", "minecraft:overworld",
            "NORMAL", "minecraft:plains", false, List.of(),
            0xFFFFFF, 0xC0D8FF, 15, 1.0f, true, 6000, true, 8.0f,
            "minecraft:portal", 0.5f, 0x6A9CFF, "NONE", true, 0x3F76E4
        );
    }

    // --- withX() methods ---

    public LighterSettings withPortalWidth(int v) { return new LighterSettings(v, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withPortalHeight(int v) { return new LighterSettings(portalWidth, v, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withOrientation(Orientation v) { return new LighterSettings(portalWidth, portalHeight, v, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withFrameBlock(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, v, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withPortalColor(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, v, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withDisplayName(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, v, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withTargetDimension(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, v, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withTerrainType(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, v, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withBiomeId(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, v, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withMixedBiomes(boolean v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, v, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withBiomeList(List<String> v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, v, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withAmbientLightColor(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, v, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withFogColor(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, v, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withLightLevel(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, v, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withGravityMultiplier(float v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, v, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withDayNightCycle(boolean v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, v, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withFixedTime(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, v, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withMobSpawning(boolean v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, v, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withCoordinateScale(float v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, v, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withParticleType(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, v, particleIntensity, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withParticleIntensity(float v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, v, skyColor, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withSkyColor(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, v, weatherLock, ambientSounds, waterColor); }
    public LighterSettings withWeatherLock(String v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, v, ambientSounds, waterColor); }
    public LighterSettings withAmbientSounds(boolean v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, v, waterColor); }
    public LighterSettings withWaterColor(int v) { return new LighterSettings(portalWidth, portalHeight, orientation, frameBlock, portalColor, displayName, targetDimension, terrainType, biomeId, mixedBiomes, biomeList, ambientLightColor, fogColor, lightLevel, gravityMultiplier, dayNightCycle, fixedTime, mobSpawning, coordinateScale, particleType, particleIntensity, skyColor, weatherLock, ambientSounds, v); }

    public String generateShareCode() {
        try {
            String json = GSON.toJson(this);
            return Base64.getEncoder().encodeToString(json.getBytes());
        } catch (Exception e) {
            return "";
        }
    }

    public static LighterSettings fromShareCode(String code) {
        try {
            String json = new String(Base64.getDecoder().decode(code));
            return GSON.fromJson(json, LighterSettings.class);
        } catch (Exception e) {
            return null;
        }
    }
}
