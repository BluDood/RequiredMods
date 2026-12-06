package com.bludood.requiredmods.client.utils;

import com.bludood.requiredmods.utils.ModsValidator;
import com.google.gson.Gson;
import net.fabricmc.loader.api.ModContainer;

import java.util.Base64;
import java.util.Collection;

public class ResponseEncoder {
    public static String encodeClientResponse(Collection<ModContainer> list) {
        var mods = list.stream().filter(ModsValidator::isTopLevel).map(m -> new String[]{
                m.getMetadata().getId(),
                m.getMetadata().getVersion().getFriendlyString()
        }).toList();

        var gson = new Gson();
        var json = gson.toJson(mods);

        return Base64.getEncoder().encodeToString(json.getBytes());
    }
}
