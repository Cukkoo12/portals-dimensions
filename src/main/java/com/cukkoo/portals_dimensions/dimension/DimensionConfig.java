package com.cukkoo.portals_dimensions.dimension;

import com.cukkoo.portals_dimensions.LighterSettings;
import com.google.gson.Gson;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import java.util.ArrayList;
import java.util.List;

public class DimensionConfig {
    // Identity
    private String id = "";
    private String displayName = "";

    // Terrain
    private String terrainType = "NORMAL";
    private String biomeId = "minecraft:plains";
    private boolean mixedBiomes = false;
    private List<String> biomeList = new ArrayList<>();
    private int seaLevel = 63;
    private String surfaceBlock = "minecraft:grass_block";
    private String undergroundBlock = "minecraft:stone";
    private boolean oreGeneration = true;
    private boolean structureGeneration = true;
    private String formula = "sin(x/10)*cos(z/10)*20 + 50";
    private boolean caveGeneration = true;
    private float caveDensity = 0.12f;

    // Atmosphere
    private int skyColor = 0x6A9CFF;
    private int fogColor = 0xC0D8FF;
    private float fogDensity = 0.5f;
    private int ambientLightColor = 0xFFFFFF;
    private boolean hasCeiling = false;
    private boolean hasSkylight = true;
    private boolean ultrawarm = false;

    // Rules
    private boolean dayNightCycle = true;
    private int fixedTime = 6000;
    private boolean mobSpawning = true;
    private boolean pvp = true;
    private boolean fallDamage = true;
    private boolean fireSpread = true;
    private boolean respawnAllowed = true;
    private boolean keepInventory = false;
    private boolean bedWorks = true;
    private boolean naturalSpawning = true;

    // Misc
    private String weatherLock = "NONE";
    private float gravityMultiplier = 1.0f;
    private float coordinateScale = 8.0f;
    private int lightLevel = 15;
    private String particleType = "minecraft:portal";
    private float particleIntensity = 0.5f;
    private boolean ambientSounds = true;
    private int waterColor = 0x3F76E4;
    private String fluidBlock = "minecraft:water";
    private int cloudColor = 0xFFFFFF;
    private boolean smoothTerrain = true;

    public DimensionConfig() {}

    public DimensionConfig(String id) { this.id = id; }

    // === STREAM CODEC ===

    public static final StreamCodec<FriendlyByteBuf, DimensionConfig> STREAM_CODEC =
        new StreamCodec<>() {
            @Override
            public DimensionConfig decode(FriendlyByteBuf buf) {
                String json = buf.readUtf();
                return new Gson().fromJson(json, DimensionConfig.class);
            }

            @Override
            public void encode(FriendlyByteBuf buf, DimensionConfig config) {
                buf.writeUtf(new Gson().toJson(config));
            }
        };

    // === GETTERS / SETTERS ===

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String v) { displayName = v; }

    public String getTerrainType() { return terrainType; }
    public void setTerrainType(String v) { terrainType = v; }

    public String getBiomeId() { return biomeId; }
    public void setBiomeId(String v) { biomeId = v; }

    public boolean isMixedBiomes() { return mixedBiomes; }
    public void setMixedBiomes(boolean v) { mixedBiomes = v; }

    public List<String> getBiomeList() { return biomeList; }
    public void setBiomeList(List<String> v) { biomeList = v; }

    public int getSeaLevel() { return seaLevel; }
    public void setSeaLevel(int v) { seaLevel = v; }

    public String getSurfaceBlock() { return surfaceBlock; }
    public void setSurfaceBlock(String v) { surfaceBlock = v; }

    public String getUndergroundBlock() { return undergroundBlock; }
    public void setUndergroundBlock(String v) { undergroundBlock = v; }

    public boolean isOreGeneration() { return oreGeneration; }
    public void setOreGeneration(boolean v) { oreGeneration = v; }

    public boolean isStructureGeneration() { return structureGeneration; }
    public void setStructureGeneration(boolean v) { structureGeneration = v; }

    public String getFormula() { return formula; }
    public void setFormula(String v) { formula = v; }

    public boolean isCaveGeneration() { return caveGeneration; }
    public void setCaveGeneration(boolean v) { caveGeneration = v; }

    public float getCaveDensity() { return caveDensity; }
    public void setCaveDensity(float v) { caveDensity = v; }

    public int getSkyColor() { return skyColor; }
    public void setSkyColor(int v) { skyColor = v; }

    public int getFogColor() { return fogColor; }
    public void setFogColor(int v) { fogColor = v; }

    public float getFogDensity() { return fogDensity; }
    public void setFogDensity(float v) { fogDensity = v; }

    public int getAmbientLightColor() { return ambientLightColor; }
    public void setAmbientLightColor(int v) { ambientLightColor = v; }

    public boolean isHasCeiling() { return hasCeiling; }
    public void setHasCeiling(boolean v) { hasCeiling = v; }

    public boolean isHasSkylight() { return hasSkylight; }
    public void setHasSkylight(boolean v) { hasSkylight = v; }

    public boolean isUltrawarm() { return ultrawarm; }
    public void setUltrawarm(boolean v) { ultrawarm = v; }

    public boolean isDayNightCycle() { return dayNightCycle; }
    public void setDayNightCycle(boolean v) { dayNightCycle = v; }

    public int getFixedTime() { return fixedTime; }
    public void setFixedTime(int v) { fixedTime = v; }

    public boolean isMobSpawning() { return mobSpawning; }
    public void setMobSpawning(boolean v) { mobSpawning = v; }

    public boolean isPvp() { return pvp; }
    public void setPvp(boolean v) { pvp = v; }

    public boolean isFallDamage() { return fallDamage; }
    public void setFallDamage(boolean v) { fallDamage = v; }

    public boolean isFireSpread() { return fireSpread; }
    public void setFireSpread(boolean v) { fireSpread = v; }

    public boolean isRespawnAllowed() { return respawnAllowed; }
    public void setRespawnAllowed(boolean v) { respawnAllowed = v; }

    public boolean isKeepInventory() { return keepInventory; }
    public void setKeepInventory(boolean v) { keepInventory = v; }

    public boolean isBedWorks() { return bedWorks; }
    public void setBedWorks(boolean v) { bedWorks = v; }

    public boolean isNaturalSpawning() { return naturalSpawning; }
    public void setNaturalSpawning(boolean v) { naturalSpawning = v; }

    public String getWeatherLock() { return weatherLock; }
    public void setWeatherLock(String v) { weatherLock = v; }

    public float getGravityMultiplier() { return gravityMultiplier; }
    public void setGravityMultiplier(float v) { gravityMultiplier = v; }

    public float getCoordinateScale() { return coordinateScale; }
    public void setCoordinateScale(float v) { coordinateScale = v; }

    public int getLightLevel() { return lightLevel; }
    public void setLightLevel(int v) { lightLevel = v; }

    public String getParticleType() { return particleType; }
    public void setParticleType(String v) { particleType = v; }

    public float getParticleIntensity() { return particleIntensity; }
    public void setParticleIntensity(float v) { particleIntensity = v; }

    public boolean isAmbientSounds() { return ambientSounds; }
    public void setAmbientSounds(boolean v) { ambientSounds = v; }

    public int getWaterColor() { return waterColor; }
    public void setWaterColor(int v) { waterColor = v; }

    public String getFluidBlock() { return fluidBlock; }
    public void setFluidBlock(String v) { fluidBlock = v; }

    public int getCloudColor() { return cloudColor; }
    public void setCloudColor(int v) { cloudColor = v; }

    public boolean isSmoothTerrain() { return smoothTerrain; }
    public void setSmoothTerrain(boolean v) { smoothTerrain = v; }

    // === CONVERSION ===

    public static DimensionConfig fromLighterSettings(LighterSettings s, String dimensionId) {
        DimensionConfig c = new DimensionConfig(dimensionId);
        c.setDisplayName(s.displayName());
        c.setTerrainType(s.terrainType());
        c.setBiomeId(s.biomeId());
        c.setMixedBiomes(s.mixedBiomes());
        c.setBiomeList(new ArrayList<>(s.biomeList()));
        c.setSkyColor(s.skyColor());
        c.setFogColor(s.fogColor());
        c.setAmbientLightColor(s.ambientLightColor());
        c.setWaterColor(s.waterColor());
        c.setLightLevel(s.lightLevel());
        c.setGravityMultiplier(s.gravityMultiplier());
        c.setDayNightCycle(s.dayNightCycle());
        c.setFixedTime(s.fixedTime());
        c.setMobSpawning(s.mobSpawning());
        c.setCoordinateScale(s.coordinateScale());
        c.setParticleType(s.particleType());
        c.setParticleIntensity(s.particleIntensity());
        c.setWeatherLock(s.weatherLock());
        c.setAmbientSounds(s.ambientSounds());
        return c;
    }
}
