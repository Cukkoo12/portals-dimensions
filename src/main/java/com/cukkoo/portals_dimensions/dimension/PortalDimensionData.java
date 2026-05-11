package com.cukkoo.portals_dimensions.dimension;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class PortalDimensionData {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, DimensionConfig>>() {}.getType();
    private static final String FILE_NAME = "portals_dimensions_dims.json";

    private Map<String, DimensionConfig> dimensions = new HashMap<>();
    private boolean dirty = false;

    private static PortalDimensionData instance;

    public static PortalDimensionData get(MinecraftServer server) {
        if (instance == null) {
            instance = new PortalDimensionData();
            instance.load(getSavePath(server));
        }
        return instance;
    }

    private static Path getSavePath(MinecraftServer server) {
        String worldName = server.getWorldData().getLevelName();
        return server.getServerDirectory()
            .resolve("config")
            .resolve("portals_dimensions")
            .resolve(worldName + "_" + FILE_NAME);
    }

    private void load(Path path) {
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path);
                Map<String, DimensionConfig> loaded = GSON.fromJson(json, MAP_TYPE);
                if (loaded != null) dimensions = loaded;
            }
        } catch (IOException ignored) {}
    }

    public void save(MinecraftServer server) {
        if (!dirty) return;
        try {
            Path path = getSavePath(server);
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(dimensions));
            dirty = false;
        } catch (IOException ignored) {}
    }

    public Map<String, DimensionConfig> getDimensions() { return dimensions; }

    public void addDimension(DimensionConfig config) {
        dimensions.put(config.getId(), config);
        dirty = true;
    }

    public void removeDimension(String id) {
        dimensions.remove(id);
        dirty = true;
    }

    public DimensionConfig getDimension(String id) {
        return dimensions.get(id);
    }

    public static void reset() {
        instance = null;
    }
}
