package com.bludood.requiredmods.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerManager {
    private static final Map<UUID, String[]> players = new HashMap<>();
    private static final Map<UUID, String> packVersions = new HashMap<>();

    public static void addPlayer(UUID uuid, String[] mods) {
        players.put(uuid, mods);
    }

    public static void removePlayer(UUID uuid) {
        players.remove(uuid);
        packVersions.remove(uuid);
    }

    public static void setPackVersion(UUID uuid, String version) {
        packVersions.put(uuid, version);
    }

    public static String getPackVersion(UUID uuid) {
        return packVersions.get(uuid);
    }

    public static String[] getPlayer(UUID uuid) {
        return players.get(uuid);
    }
}
