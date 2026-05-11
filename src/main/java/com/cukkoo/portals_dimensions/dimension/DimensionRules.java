package com.cukkoo.portals_dimensions.dimension;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DimensionRules {

    private static final Map<ResourceKey<Level>, DimensionConfig> configs = new ConcurrentHashMap<>();

    public static void register(ResourceKey<Level> key, DimensionConfig config) {
        configs.put(key, config);
    }

    public static void unregister(ResourceKey<Level> key) {
        configs.remove(key);
    }

    public static DimensionConfig getConfig(ResourceKey<Level> key) {
        return configs.get(key);
    }

    public static boolean isCustomDimension(ResourceKey<Level> key) {
        return configs.containsKey(key);
    }

    public static boolean keepInventory(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c != null && c.isKeepInventory();
    }

    public static boolean pvpAllowed(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isPvp();
    }

    public static boolean fallDamage(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isFallDamage();
    }

    public static boolean fireSpread(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isFireSpread();
    }

    public static boolean respawnAllowed(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isRespawnAllowed();
    }

    public static boolean bedWorks(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isBedWorks();
    }

    public static boolean mobSpawning(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isMobSpawning();
    }

    public static boolean naturalSpawning(ResourceKey<Level> key) {
        DimensionConfig c = configs.get(key);
        return c == null || c.isNaturalSpawning();
    }

    public static void clear() {
        configs.clear();
    }
}
