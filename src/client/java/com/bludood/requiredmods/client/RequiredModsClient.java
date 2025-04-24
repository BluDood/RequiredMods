package com.bludood.requiredmods.client;

import com.bludood.requiredmods.Constants;
import com.bludood.requiredmods.client.utils.ResponseEncoder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;

import java.util.concurrent.CompletableFuture;

public class RequiredModsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientLoginNetworking.registerGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID, (client, handler, buf, packetCallbacksConsumer) -> {
            var mods = FabricLoader.getInstance().getAllMods();
            var encoded = ResponseEncoder.encodeClientResponse(mods);

            var responseBuf = PacketByteBufs.create();
            responseBuf.writeString(encoded);

            return CompletableFuture.completedFuture(responseBuf);
        });
    }
}
