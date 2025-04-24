package com.bludood.requiredmods;

import com.bludood.requiredmods.managers.CommandManager;
import com.bludood.requiredmods.managers.ConfigManager;
import com.bludood.requiredmods.managers.PlayerManager;
import com.bludood.requiredmods.mixin.ServerLoginNetworkHandlerAccessor;
import com.bludood.requiredmods.utils.FormatUtil;
import com.bludood.requiredmods.utils.ModsValidator;
import com.bludood.requiredmods.utils.ResponseDecoder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

public class RequiredMods implements ModInitializer {
    @Override
    public void onInitialize() {
        ConfigManager.load();
        CommandManager.registerCommands();

        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> {
            if (ConfigManager.isDisabled()) return;

            var waiter = new CompletableFuture<Void>();
            synchronizer.waitFor(waiter);

            sender.sendPacket(Constants.CLIENT_INFO_CHANNEL_ID, PacketByteBufs.create());

            ServerLoginNetworking.registerReceiver(handler, Constants.CLIENT_INFO_CHANNEL_ID, (server1, handler1, understood, buf, synchronizer1, packetSender) -> {
                var modList = ResponseDecoder.decodeClientResponse(buf);

                if (modList == null) {
                    if (ConfigManager.shouldKickWithoutMod()) {
                        var message = FormatUtil.buildDisconnectMessage(new String[]{
                                "You do not have RequiredMods installed."
                        });

                        handler.disconnect(Text.of(message));
                    }
                } else {
                    var reqModsVersion = Arrays.stream(modList).filter(m -> m[0].equals("requiredmods")).findFirst().orElse(null);

                    if (reqModsVersion == null || !reqModsVersion[1].equals(Constants.MOD_VERSION)) {
                        var message = FormatUtil.buildDisconnectMessage(new String[]{
                                "RequiredMods is outdated! Please update to the latest version.",
                        });

                        handler.disconnect(Text.of(message));
                    } else {
                        var ids = Arrays.stream(modList).map(m -> m[0]).toArray(String[]::new);
                        var incorrectMods = ModsValidator.getIncorrectMods(ids, false);

                        if (incorrectMods.length != 0 && !ConfigManager.shouldAllowIncorrectMods()) {
                            var mode = ConfigManager.getMode();
                            var allowExtra = ConfigManager.shouldAllowExtraMods();

                            var reason = switch (mode) {
                                case ALLOW, DENY -> "You have the following mods that are not allowed: ";
                                case STRICT ->
                                        allowExtra ? "You are missing the following required mods: " : "You have some incorrect mods, please remove (-) or add (+) mods as following: ";
                            };

                            var truncateLength = 10;
                            var filteredList = Arrays.stream(incorrectMods).filter(m -> !Arrays.asList(Constants.DEFAULT_MODS).contains(m.replaceAll("[.+-] ", ""))).toList();
                            var truncatedList = filteredList.stream().limit(truncateLength).toList();

                            var message = FormatUtil.buildDisconnectMessage(new String[]{
                                    reason,
                                    String.join("\n", truncatedList),
                                    filteredList.size() > truncateLength ? "and " + (filteredList.size() - truncateLength) + " more..." : "",
                            });

                            handler.disconnect(Text.of(message));
                        } else {
                            var profile = ((ServerLoginNetworkHandlerAccessor) handler).getGameProfile();
                            PlayerManager.addPlayer(profile.getId(), ids);
                        }
                    }
                }

                waiter.complete(null);
                ServerLoginNetworking.unregisterReceiver(handler, Constants.CLIENT_INFO_CHANNEL_ID);
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var id = handler.getPlayer().getUuid();
            if (PlayerManager.getPlayer(id) != null) PlayerManager.removePlayer(id);
        });
    }
}
