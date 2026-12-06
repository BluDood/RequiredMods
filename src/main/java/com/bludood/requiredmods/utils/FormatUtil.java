package com.bludood.requiredmods.utils;

import com.bludood.requiredmods.Constants;

public class FormatUtil {
    public static String buildDisconnectMessage(String[] components) {
        StringBuilder title = new StringBuilder(Constants.MOD_TITLE_FORMATTED);

        for (var component : components) {
            if (!component.isEmpty()) title.append("\n\n").append(component);
        }

        return title.toString();
    }

    public static String formatForConsole(String message) {
        return message.replace(Constants.MOD_TITLE_FORMATTED, Constants.MOD_TITLE).replaceAll("§[0-9a-fklmnor]", "");
    }
}
