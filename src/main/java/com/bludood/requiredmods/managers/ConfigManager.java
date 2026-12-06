package com.bludood.requiredmods.managers;

import com.bludood.requiredmods.Constants;
import com.bludood.requiredmods.config.Config;
import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    private static Config config;

    private static Path getConfigFile() {
        var configDir = FabricLoader.getInstance().getConfigDir();
        return configDir.resolve(Constants.MOD_ID + ".json");
    }

    private static void writeDefaultConfig(Path path) {
        var defaultConfig = new Config();
        var gson = new Gson();

        try {
            Files.createFile(path);
            Files.writeString(path, gson.toJson(defaultConfig));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void load() {
        var configPath = getConfigFile();
        if (!Files.exists(configPath)) {
            writeDefaultConfig(configPath);
        }

        try {
            var file = Files.readString(configPath);
            var gson = new Gson();
            config = gson.fromJson(file, Config.class);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static Config getConfig() {
        if (config == null) load();

        return config;
    }

    public static boolean isDisabled() {
        return !getConfig().enabled;
    }

    public static Config.Mode getMode() {
        return getConfig().mode;
    }

    public static String[] getAllowedMods() {
        return getConfig().allowMods;
    }

    public static String[] getDeniedMods() {
        return getConfig().denyMods;
    }

    public static String[] getRequiredMods() {
        return getConfig().requiredMods;
    }

    public static boolean shouldAllowExtraMods() {
        return getConfig().allowExtraMods;
    }

    public static boolean shouldAllowIncorrectMods() {
        return getConfig().allowIncorrectMods;
    }

    public static boolean shouldKickWithoutMod() {
        return getConfig().kickWithoutMod;
    }

    public static boolean shouldMatchServerVersions() {
        return getConfig().matchServerVersions;
    }

    public static String[] getIgnoreVersionMods() {
        return getConfig().ignoreVersionMods;
    }

    public static String getPackVersion() {
        return getConfig().packVersion;
    }
}
