package com.cukkoo.portals_dimensions.math;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FormulaHistory {

    private static final int MAX = 12;
    private static final Path FILE = FabricLoader.getInstance()
        .getConfigDir().resolve("portals_dimensions_formulas.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static List<String> history = null;

    public static List<String> getAll() {
        if (history == null) load();
        return new ArrayList<>(history);
    }

    public static void add(String formula) {
        if (formula == null || formula.isBlank()) return;
        if (history == null) load();
        history.remove(formula);
        history.addFirst(formula);
        while (history.size() > MAX) history.removeLast();
        save();
    }

    private static void load() {
        try {
            if (Files.exists(FILE)) {
                String json = Files.readString(FILE);
                history = GSON.fromJson(json, new TypeToken<ArrayList<String>>(){}.getType());
                if (history == null) history = new ArrayList<>();
                return;
            }
        } catch (Exception ignored) {}
        history = new ArrayList<>();
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(history));
        } catch (Exception ignored) {}
    }
}
