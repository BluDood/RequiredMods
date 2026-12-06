package com.bludood.requiredmods;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

public class Constants {
    public static final String MOD_ID = "requiredmods";
    public static final ResourceLocation CLIENT_INFO_CHANNEL_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "client_info");
    public static final String MOD_TITLE = "RequiredMods";
    public static final String MOD_TITLE_FORMATTED = "§7§ka§r §9§lRequired§b§lMods§r §7§ka§r";
    public static final String MOD_VERSION = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
    public static final String PACK_VERSION_FILE = "requiredmods-pack.txt";
    public static final String[] DEFAULT_MODS = {
            "fabric-api",
            "requiredmods",
    };
}
