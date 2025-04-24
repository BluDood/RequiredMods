package com.bludood.requiredmods.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerManager {
    private static final Map<UUID, String[]> players = new HashMap<>();

    public static void addPlayer(UUID uuid, String[] mods) {
        players.put(uuid, mods);
    }

    public static void removePlayer(UUID uuid) {
        players.remove(uuid);
    }

    public static String[] getPlayer(UUID uuid) {
        return players.get(uuid);
    }
}
