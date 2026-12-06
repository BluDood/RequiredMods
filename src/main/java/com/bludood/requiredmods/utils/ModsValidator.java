package com.bludood.requiredmods.utils;

import com.bludood.requiredmods.config.Config;
import com.bludood.requiredmods.managers.ConfigManager;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModEnvironment;

import java.util.Arrays;
import java.util.stream.Stream;

public class ModsValidator {
    public static boolean validateModList(String[] modList) {
        var mode = ConfigManager.getMode();

        if (mode == Config.Mode.ALLOW) {
            return Arrays.stream(modList).anyMatch(mod -> Arrays.asList(ConfigManager.getAllowedMods()).contains(mod));
        } else if (mode == Config.Mode.DENY) {
            return Arrays.stream(modList).noneMatch(mod -> Arrays.asList(ConfigManager.getDeniedMods()).contains(mod));
        } else if (mode == Config.Mode.STRICT) {
            var allowExtra = ConfigManager.shouldAllowExtraMods();
            var requiredMods = ConfigManager.getRequiredMods();

            if (allowExtra) {
                return Arrays.stream(requiredMods).allMatch(mod -> Arrays.asList(modList).contains(mod)) && modList.length >= requiredMods.length;
            } else {
                return Arrays.stream(requiredMods).allMatch(mod -> Arrays.asList(modList).contains(mod)) && modList.length == requiredMods.length;
            }
        }

        return false;
    }

    public static String[] getIncorrectMods(String[] modList, boolean clean) {
        var mode = ConfigManager.getMode();

        if (mode == Config.Mode.ALLOW) {
            return Arrays.stream(modList).filter(mod -> !Arrays.asList(ConfigManager.getAllowedMods()).contains(mod)).toArray(String[]::new);
        } else if (mode == Config.Mode.DENY) {
            return Arrays.stream(modList).filter(mod -> Arrays.asList(ConfigManager.getDeniedMods()).contains(mod)).toArray(String[]::new);
        } else if (mode == Config.Mode.STRICT) {
            var allowExtra = ConfigManager.shouldAllowExtraMods();
            var requiredMods = ConfigManager.getRequiredMods();

            if (allowExtra) {
                return Arrays.stream(requiredMods).filter(mod -> !Arrays.asList(modList).contains(mod)).toArray(String[]::new);
            } else {
                var incorrectRequiredMods = Arrays.stream(requiredMods).filter(mod -> !Arrays.asList(modList).contains(mod));
                var extraMods = Arrays.stream(modList).filter(mod -> !Arrays.asList(requiredMods).contains(mod));
                return clean ?
                        Stream.concat(incorrectRequiredMods, extraMods).toArray(String[]::new)
                        : Stream.concat(incorrectRequiredMods.map((m) -> "+ " + m), extraMods.map((m) -> "- " + m)).toArray(String[]::new);
            }
        }

        return new String[0];
    }

    public static boolean isTopLevel(ModContainer mod) {
        return mod.getContainingMod().isEmpty() && !mod.getMetadata().getType().equals("builtin") && !mod.getMetadata().getId().equals("fabricloader");
    }

    public static String[] getVersionMismatches(String[][] modList) {
        if (!ConfigManager.shouldMatchServerVersions()) return new String[0];

        var ignored = Arrays.asList(ConfigManager.getIgnoreVersionMods());

        return FabricLoader.getInstance().getAllMods().stream()
                .filter(ModsValidator::isTopLevel)
                .filter(mod -> !mod.getMetadata().getEnvironment().equals(ModEnvironment.SERVER))
                .filter(mod -> !ignored.contains(mod.getMetadata().getId()))
                .flatMap(mod -> {
                    var id = mod.getMetadata().getId();
                    var version = mod.getMetadata().getVersion().getFriendlyString();

                    return Arrays.stream(modList)
                            .filter(m -> m[0].equals(id) && !m[1].equals(version))
                            .map(m -> id + ": have " + m[1] + ", need " + version);
                })
                .toArray(String[]::new);
    }
}
