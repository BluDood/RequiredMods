package com.bludood.requiredmods.utils;

import com.bludood.requiredmods.Constants;
import com.bludood.requiredmods.config.Config;
import com.bludood.requiredmods.managers.ConfigManager;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModEnvironment;

import java.util.Arrays;
import java.util.stream.Stream;

public class ModsValidator {
    public static boolean validateModList(String[] modList) {
        return getIncorrectMods(modList, true).length == 0;
    }

    public static String[] getIncorrectMods(String[] list, boolean clean) {
        var mode = ConfigManager.getMode();
        var modList = withoutDefaults(list);

        if (mode == Config.Mode.ALLOW) {
            return Arrays.stream(modList).filter(mod -> !isListed(ConfigManager.getAllowedMods(), mod)).toArray(String[]::new);
        } else if (mode == Config.Mode.DENY) {
            return Arrays.stream(modList).filter(mod -> isListed(ConfigManager.getDeniedMods(), mod)).toArray(String[]::new);
        } else if (mode == Config.Mode.STRICT) {
            var allowExtra = ConfigManager.shouldAllowExtraMods();
            var requiredMods = withoutDefaults(ConfigManager.getRequiredMods());

            var incorrectRequiredMods = Arrays.stream(requiredMods).filter(entry -> Arrays.stream(modList).noneMatch(mod -> matches(entry, mod)));
            if (allowExtra) return incorrectRequiredMods.toArray(String[]::new);

            var extraMods = Arrays.stream(modList).filter(mod -> !isListed(requiredMods, mod) && !isListed(ConfigManager.getAllowedMods(), mod));
            return clean ?
                    Stream.concat(incorrectRequiredMods, extraMods).toArray(String[]::new)
                    : Stream.concat(incorrectRequiredMods.map((m) -> "+ " + m), extraMods.map((m) -> "- " + m)).toArray(String[]::new);
        }

        return new String[0];
    }

    public static boolean isListed(String[] list, String mod) {
        return Arrays.stream(list).anyMatch(entry -> matches(entry, mod));
    }

    private static boolean matches(String entry, String mod) {
        return entry.contains("@") ? entry.equals(mod) : entry.equals(getId(mod));
    }

    public static String getId(String mod) {
        return mod.split("@")[0];
    }

    private static String[] withoutDefaults(String[] mods) {
        return Arrays.stream(mods).filter(mod -> !Arrays.asList(Constants.DEFAULT_MODS).contains(getId(mod))).toArray(String[]::new);
    }

    public static boolean isTopLevel(ModContainer mod) {
        return mod.getContainingMod().isEmpty() && !mod.getMetadata().getType().equals("builtin") && !mod.getMetadata().getId().equals("fabricloader");
    }

    public static String[] getVersionMismatches(String[][] modList) {
        if (!ConfigManager.shouldMatchServerVersions()) return new String[0];

        var ignored = Arrays.asList(ConfigManager.getIgnoreVersionMods());
        var pinned = Arrays.stream(getCheckedLists())
                .flatMap(Arrays::stream)
                .filter(entry -> entry.contains("@"))
                .map(ModsValidator::getId)
                .toList();

        return FabricLoader.getInstance().getAllMods().stream()
                .filter(ModsValidator::isTopLevel)
                .filter(mod -> !mod.getMetadata().getEnvironment().equals(ModEnvironment.SERVER))
                .filter(mod -> !ignored.contains(mod.getMetadata().getId()) && !pinned.contains(mod.getMetadata().getId()))
                .flatMap(mod -> {
                    var id = mod.getMetadata().getId();
                    var version = mod.getMetadata().getVersion().getFriendlyString();

                    return Arrays.stream(modList)
                            .filter(m -> m[0].equals(id) && !m[1].equals(version))
                            .map(m -> id + ": have " + m[1] + ", need " + version);
                })
                .toArray(String[]::new);
    }

    private static String[][] getCheckedLists() {
        var mode = ConfigManager.getMode();
        if (mode == Config.Mode.ALLOW) return new String[][]{ConfigManager.getAllowedMods()};
        if (mode == Config.Mode.STRICT && ConfigManager.shouldAllowExtraMods()) return new String[][]{ConfigManager.getRequiredMods()};
        if (mode == Config.Mode.STRICT) return new String[][]{ConfigManager.getRequiredMods(), ConfigManager.getAllowedMods()};
        return new String[0][];
    }
}
