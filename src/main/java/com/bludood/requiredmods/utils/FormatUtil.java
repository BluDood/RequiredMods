package com.bludood.requiredmods.utils;

import com.bludood.requiredmods.Constants;

public class FormatUtil {
    public static String buildDisconnectMessage(String[] components) {
        StringBuilder title = new StringBuilder(Constants.MOD_TITLE_FORMATTED);

        for (int i = 0; i < components.length; i++) {
            title.append(i == components.length - 1 ? "" : "\n\n").append(components[i]);
        }

        return title.toString();
    }

    public static String formatForConsole(String message) {
        return message.replace(Constants.MOD_TITLE_FORMATTED, Constants.MOD_TITLE).replaceAll("§[0-9a-fklmnor]", "");
    }
}
