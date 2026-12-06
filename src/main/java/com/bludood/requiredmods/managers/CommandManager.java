package com.bludood.requiredmods.managers;

import com.bludood.requiredmods.Constants;
import com.bludood.requiredmods.config.Config;
import com.bludood.requiredmods.utils.FormatUtil;
import com.bludood.requiredmods.utils.ModsValidator;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;


public class CommandManager {
    public static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(literal(Constants.MOD_ID)
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(literal("list")
                                .executes(context -> {
                                    if (ConfigManager.isDisabled()) {
                                        StringBuilder sb = new StringBuilder();
                                        sb.append(Constants.MOD_TITLE_FORMATTED).append("\n\n");
                                        sb.append("§c✖ ").append(" RequiredMods is disabled").append("§r\n");

                                        context.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                                        return 1;
                                    }

                                    var players = context.getSource().getServer().getPlayerList().getPlayers();
                                    if (players.isEmpty()) {
                                        context.getSource().sendSuccess(() -> Component.literal("No players are online"), false);
                                    } else {
                                        StringBuilder sb = new StringBuilder();
                                        sb.append(Constants.MOD_TITLE_FORMATTED).append("\n\n");
                                        for (var player : players) {
                                            var mods = PlayerManager.getPlayer(player.getUUID());
                                            if (mods == null) {
                                                sb.append("§c✖ ").append(player.getName().getString()).append(" (Not using RequiredMods)").append("§r\n");
                                                continue;
                                            }
                                            var valid = ModsValidator.validateModList(mods);
                                            sb
                                                    .append(valid ? "§a✔ " : "§c✖ ")
                                                    .append(player.getName().getString())
                                                    .append(" (").append(mods.length)
                                                    .append(" mods)")
                                                    .append("§r\n");
                                        }

                                        var message = context.getSource().isPlayer() ? sb.toString() : FormatUtil.formatForConsole(sb.toString());
                                        context.getSource().sendSuccess(() -> Component.literal(message), false);
                                    }
                                    return 1;
                                })
                        )
                        .then(literal("query").then(argument("player", EntityArgument.player())
                                        .executes(context -> {
                                            if (ConfigManager.isDisabled()) {
                                                StringBuilder sb = new StringBuilder();
                                                sb.append(Constants.MOD_TITLE_FORMATTED).append("\n\n");
                                                sb.append("§c✖ ").append(" RequiredMods is disabled").append("§r\n");

                                                context.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                                                return 1;
                                            }

                                            var player = EntityArgument.getPlayer(context, "player");
                                            var uuid = player.getUUID();
                                            var mods = PlayerManager.getPlayer(uuid);

                                            StringBuilder sb = new StringBuilder();
                                            sb.append(Constants.MOD_TITLE_FORMATTED).append("\n\n");

                                            if (mods == null) {
                                                sb.append("§c✖ ").append(player.getName().getString()).append(" is not using RequiredMods.").append("§r\n");
                                                context.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                                            } else {
                                                var valid = ModsValidator.validateModList(mods);
                                                var incorrectList = ModsValidator.getIncorrectMods(mods, true);

                                                sb
                                                        .append(valid ? "§a✔ " : "§c✖ ")
                                                        .append(player.getName().getString())
                                                        .append(" (").append(mods.length)
                                                        .append(" mods)")
                                                        .append("§r\n");

                                                var mode = ConfigManager.getMode();
                                                var allowExtra = ConfigManager.shouldAllowExtraMods();

                                                for (var mod : mods) {
                                                    if (Arrays.asList(Constants.DEFAULT_MODS).contains(ModsValidator.getId(mod))) continue;

                                                    if (mode == Config.Mode.ALLOW) {
                                                        if (ModsValidator.isListed(ConfigManager.getAllowedMods(), mod)) {
                                                            sb.append("§a   ").append(mod).append("§r\n");
                                                        } else {
                                                            sb.append("§c   ").append(mod).append("§r\n");
                                                        }
                                                    } else if (mode == Config.Mode.DENY) {
                                                        if (ModsValidator.isListed(ConfigManager.getDeniedMods(), mod)) {
                                                            sb.append("§c   ").append(mod).append("§r\n");
                                                        } else {
                                                            sb.append("§a   ").append(mod).append("§r\n");
                                                        }
                                                    } else if (mode == Config.Mode.STRICT) {
                                                        if (ModsValidator.isListed(ConfigManager.getRequiredMods(), mod) || (!allowExtra && ModsValidator.isListed(ConfigManager.getAllowedMods(), mod))) {
                                                            sb.append("§a   ").append(mod).append("§r\n");
                                                        } else {
                                                            sb.append(allowExtra ? "§6   " : "§c + ").append(mod).append("§r\n");
                                                        }
                                                    }
                                                }

                                                for (var mod : incorrectList) {
                                                    if (Arrays.asList(mods).contains(mod)) continue;
                                                    sb.append("§c - ").append(mod).append("§r\n");
                                                }

                                                var message = context.getSource().isPlayer() ? sb.toString() : FormatUtil.formatForConsole(sb.toString());
                                                context.getSource().sendSuccess(() -> Component.literal(message), false);
                                            }
                                            return 1;
                                        })
                                )
                        )
                        .then(literal("reload")
                                .executes(context -> {
                                    ConfigManager.load();

                                    StringBuilder sb = new StringBuilder();
                                    sb.append(Constants.MOD_TITLE_FORMATTED).append("\n\n");
                                    sb.append("§a✔ ").append("Config reloaded!").append("§r\n");

                                    var message = context.getSource().isPlayer() ? sb.toString() : FormatUtil.formatForConsole(sb.toString());
                                    context.getSource().sendSuccess(() -> Component.literal(message), false);

                                    return 1;
                                })
                        )
                ));
    }
}
