package com.bludood.requiredmods;

import com.bludood.requiredmods.managers.CommandManager;
import com.bludood.requiredmods.managers.ConfigManager;
import com.bludood.requiredmods.managers.PlayerManager;
import com.bludood.requiredmods.mixin.ServerLoginNetworkHandlerAccessor;
import com.bludood.requiredmods.utils.FormatUtil;
import com.bludood.requiredmods.utils.ModsValidator;
import com.bludood.requiredmods.utils.ResponseDecoder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.FriendlyByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;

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

            sender.sendPacket(Constants.CLIENT_INFO_CHANNEL_ID, FriendlyByteBufs.create());

            ServerLoginNetworking.registerReceiver(handler, Constants.CLIENT_INFO_CHANNEL_ID, (server1, handler1, understood, buf, synchronizer1, packetSender) -> {
                var modList = ResponseDecoder.decodeClientResponse(buf);
                var packVersion = ResponseDecoder.decodePackVersion(buf);

                if (modList == null) {
                    if (ConfigManager.shouldKickWithoutMod()) {
                        var message = FormatUtil.buildDisconnectMessage(new String[]{
                                "You do not have RequiredMods installed."
                        });

                        handler.disconnect(Component.literal(message));
                    }
                } else {
                    var reqModsVersion = Arrays.stream(modList).filter(m -> m[0].equals("requiredmods")).findFirst().orElse(null);

                    if (reqModsVersion == null || !reqModsVersion[1].equals(Constants.MOD_VERSION)) {
                        var message = FormatUtil.buildDisconnectMessage(new String[]{
                                "RequiredMods is outdated! Please update to the latest version.",
                        });

                        handler.disconnect(Component.literal(message));
                    } else {
                        var ids = Arrays.stream(modList).map(m -> m[0]).filter(m -> !Arrays.asList(Constants.DEFAULT_MODS).contains(m)).toArray(String[]::new);
                        var incorrectMods = ModsValidator.getIncorrectMods(ids, false);
                        var versionMismatches = ModsValidator.getVersionMismatches(modList);

                        if (versionMismatches.length != 0 && !ConfigManager.shouldAllowIncorrectMods()) {
                            var truncateLength = 10;
                            var truncatedList = Arrays.stream(versionMismatches).limit(truncateLength).toList();

                            var message = FormatUtil.buildDisconnectMessage(new String[]{
                                    "You have the wrong version of the following mods, please update your modpack: ",
                                    String.join("\n", truncatedList),
                                    versionMismatches.length > truncateLength ? "and " + (versionMismatches.length - truncateLength) + " more..." : "",
                            });

                            handler.disconnect(Component.literal(message));
                        } else if (incorrectMods.length != 0 && !ConfigManager.shouldAllowIncorrectMods()) {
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

                            handler.disconnect(Component.literal(message));
                        } else {
                            var profile = ((ServerLoginNetworkHandlerAccessor) handler).getGameProfile();
                            PlayerManager.addPlayer(profile.id(), ids);
                            PlayerManager.setPackVersion(profile.id(), packVersion);
                        }
                    }
                }

                waiter.complete(null);
                ServerLoginNetworking.unregisterReceiver(handler, Constants.CLIENT_INFO_CHANNEL_ID);
            });
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var latest = ConfigManager.getPackVersion();
            var current = PlayerManager.getPackVersion(handler.getPlayer().getUUID());
            if (ConfigManager.isDisabled() || latest.isEmpty() || current == null || current.equals(latest)) return;

            var message = FormatUtil.buildDisconnectMessage(new String[]{
                    "§6Your modpack is outdated (" + (current.isEmpty() ? "unknown version" : current) + "), the latest version is " + latest + ". Please update your modpack.§r",
            });

            handler.getPlayer().sendSystemMessage(Component.literal(message));
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var id = handler.getPlayer().getUUID();
            if (PlayerManager.getPlayer(id) != null) PlayerManager.removePlayer(id);
        });
    }
}
