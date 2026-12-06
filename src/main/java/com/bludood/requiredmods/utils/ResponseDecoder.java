package com.bludood.requiredmods.utils;

import com.google.gson.Gson;
import net.minecraft.network.FriendlyByteBuf;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

public class ResponseDecoder {
    public static String[][] decodeClientResponse(FriendlyByteBuf buf) {
        try {
            var response = buf.readUtf(65536);
            if (response.isEmpty()) return null;

            var gson = new Gson();
            var decoded = Base64.getDecoder().decode(response);

            var list = gson.fromJson(new String(decoded, StandardCharsets.UTF_8), String[][].class);
            
            return Arrays.stream(list).toArray(String[][]::new);
        } catch (Exception e) {
            return null;
        }
    }

    public static String decodePackVersion(FriendlyByteBuf buf) {
        try {
            return buf.isReadable() ? buf.readUtf(256) : "";
        } catch (Exception e) {
            return "";
        }
    }
}
