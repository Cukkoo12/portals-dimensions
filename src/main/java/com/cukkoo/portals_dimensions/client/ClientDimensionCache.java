package com.cukkoo.portals_dimensions.client;

import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClientDimensionCache {

    private static final Map<ResourceKey<Level>, DimensionConfig> configs = new ConcurrentHashMap<>();

    public static void put(ResourceKey<Level> key, DimensionConfig config) {
        configs.put(key, config);
    }

    public static DimensionConfig get(ResourceKey<Level> key) {
        return configs.get(key);
    }

    public static boolean isCustom(ResourceKey<Level> key) {
        return configs.containsKey(key);
    }

    public static java.util.List<String> getAllIds() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (ResourceKey<Level> key : configs.keySet()) {
            ids.add(key.identifier().getPath());
        }
        return ids;
    }

    public static DimensionConfig getByPath(String path) {
        for (var entry : configs.entrySet()) {
            if (entry.getKey().identifier().getPath().equals(path)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static void clear() {
        configs.clear();
    }
}
