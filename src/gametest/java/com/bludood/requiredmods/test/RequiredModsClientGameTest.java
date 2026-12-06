package com.bludood.requiredmods.test;

import com.bludood.requiredmods.Constants;
import com.bludood.requiredmods.client.utils.ResponseEncoder;
import com.bludood.requiredmods.config.Config;
import com.bludood.requiredmods.managers.ConfigManager;
import com.bludood.requiredmods.managers.PlayerManager;
import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

public class RequiredModsClientGameTest implements FabricClientGameTest {
    private final List<String> chat = new ArrayList<>();
    private ClientLoginNetworking.LoginQueryRequestHandler realHandler;

    @Override
    public void runTest(ClientGameTestContext context) {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> chat.add(message.getString()));
        realHandler = ClientLoginNetworking.unregisterGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID);
        ClientLoginNetworking.registerGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID, realHandler);

        checkClientModList();

        // Matching client joins, and an outdated pack only gets a chat warning
        writeConfig(config -> config.packVersion = "2", "1");
        TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            context.waitTicks(20);
            assertJoined(world, "matching client");
            assertTrue(chat.stream().anyMatch(m -> m.contains("Your modpack version is 1, but the server uses 2")), "pack warning missing, chat: " + chat);
            log("PASS matching client joins, pack warning shown: " + chat.stream().filter(m -> m.contains("modpack")).toList());
        }

        // Up to date pack gets no warning, extra client-only mods are allowed
        chat.clear();
        writeConfig(config -> config.packVersion = "2", "2");
        fakeClient(mods -> append(mods, new String[]{"sodium", "0.6.0"}, new String[]{"iris", "1.8.0"}));
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(20);
            assertJoined(world, "client with extra client-only mods");
            assertTrue(chat.stream().noneMatch(m -> m.contains("modpack")), "unexpected pack warning: " + chat);
            log("PASS extra client-only mods allowed, no warning for current pack");
        }

        // Older version of a shared mod is kicked with a clear list
        writeConfig(config -> {}, "2");
        fakeClient(mods -> withVersion(mods, "requiredmods-test", "0.9.0"));
        var reason = joinExpectingKick(context, save);
        assertTrue(reason.contains("requiredmods-test: have 0.9.0, need 1.0.0"), "wrong kick reason: " + reason);
        log("PASS older shared mod kicked: " + reason.replace("\n", " | "));

        // ignoreVersionMods lets that mod through
        writeConfig(config -> config.ignoreVersionMods = new String[]{"requiredmods-test"}, "2");
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(20);
            assertJoined(world, "ignored version mismatch");
            log("PASS ignoreVersionMods allows the mismatch");
        }

        // A version pinned in requiredMods wins over the server's own version
        writeConfig(config -> config.requiredMods = new String[]{"requiredmods-test@0.9.0"}, "2");
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(20);
            assertJoined(world, "pinned version");
            log("PASS requiredMods@version accepts the pinned version");
        }

        // allowMods is not checked while allowExtraMods is on, so a version there doesn't skip the version check
        writeConfig(config -> config.allowMods = new String[]{"requiredmods-test@0.9.0"}, "2");
        reason = joinExpectingKick(context, save);
        assertTrue(reason.contains("requiredmods-test: have 0.9.0, need 1.0.0"), "wrong kick reason: " + reason);
        log("PASS unused allowMods@version does not skip the version check");

        writeConfig(config -> config.requiredMods = new String[]{"requiredmods-test@0.9.0"}, "2");
        realClient();
        reason = joinExpectingKick(context, save);
        assertTrue(reason.contains("requiredmods-test@0.9.0"), "wrong kick reason: " + reason);
        log("PASS requiredMods@version kicks other versions: " + reason.replace("\n", " | "));

        // Exact list: required mods plus allowMods, nothing else
        writeConfig(config -> {
            config.allowExtraMods = false;
            config.requiredMods = new String[]{"requiredmods-test"};
            config.allowMods = new String[]{"sodium"};
        }, "2");
        fakeClient(mods -> append(only(mods, "requiredmods", "fabric-api", "requiredmods-test"), new String[]{"sodium", "0.6.0"}));
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(20);
            assertJoined(world, "exact list with an allowed extra");
            log("PASS allowMods are allowed next to requiredMods when allowExtraMods is off");
        }

        fakeClient(mods -> append(only(mods, "requiredmods", "fabric-api", "requiredmods-test"), new String[]{"sodium", "0.6.0"}, new String[]{"iris", "1.8.0"}));
        reason = joinExpectingKick(context, save);
        assertTrue(reason.contains("- iris@1.8.0") && !reason.contains("sodium"), "wrong kick reason: " + reason);
        log("PASS mods outside requiredMods and allowMods are kicked: " + reason.replace("\n", " | "));

        // Client without RequiredMods is kicked
        writeConfig(config -> {}, "2");
        ClientLoginNetworking.unregisterGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID);
        reason = joinExpectingKick(context, save);
        assertTrue(reason.contains("You do not have RequiredMods installed."), "wrong kick reason: " + reason);
        log("PASS client without RequiredMods kicked: " + reason.replace("\n", " | "));

        ClientLoginNetworking.registerGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID, realHandler);
        writeConfig(config -> {}, null);
    }

    private void checkClientModList() {
        var mods = decode(ResponseEncoder.encodeClientResponse(FabricLoader.getInstance().getAllMods()));
        var ids = Arrays.stream(mods).map(m -> m[0]).toList();
        log("client sends " + ids);
        // Fabric API modules are separate jars in dev, in production they are nested in fabric-api and skipped too
        for (var id : List.of("java", "minecraft", "fabricloader")) {
            assertTrue(!ids.contains(id), id + " should not be sent");
        }
        assertTrue(ids.contains("requiredmods") && ids.contains("requiredmods-test"), "top-level mods missing");
        log("PASS client sends top-level mods only");
    }

    private void realClient() {
        ClientLoginNetworking.unregisterGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID);
        ClientLoginNetworking.registerGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID, realHandler);
    }

    private void fakeClient(UnaryOperator<String[][]> change) {
        ClientLoginNetworking.unregisterGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID);
        ClientLoginNetworking.registerGlobalReceiver(Constants.CLIENT_INFO_CHANNEL_ID, (client, handler, buf, callbacks) -> {
            var real = realHandler.receive(client, handler, buf, callbacks).join();
            var mods = change.apply(decode(real.readUtf()));
            var pack = real.readUtf();

            var response = PacketByteBufs.create();
            response.writeUtf(Base64.getEncoder().encodeToString(new Gson().toJson(mods).getBytes(StandardCharsets.UTF_8)));
            response.writeUtf(pack);
            return CompletableFuture.completedFuture(response);
        });
    }

    private String joinExpectingKick(ClientGameTestContext context, TestWorldSave save) {
        var levelId = save.getSaveDirectory().getFileName().toString();
        context.runOnClient(client -> client.createWorldOpenFlows().openWorld(levelId, () -> {}));
        context.waitForScreen(DisconnectedScreen.class);
        String reason = context.computeOnClient(client -> client.screen.getNarrationMessage().getString());
        // 1.21.11 keeps the integrated server running after a login kick
        var server = context.computeOnClient(client -> client.getSingleplayerServer());
        context.runOnClient(client -> client.disconnect(new TitleScreen(), false));
        if (server != null) {
            server.execute(() -> server.halt(false));
            context.waitFor(client -> server.isStopped());
        }
        context.waitFor(client -> client.screen instanceof TitleScreen);
        return reason;
    }

    private void assertJoined(TestSingleplayerContext world, String scenario) {
        var tracked = world.getServer().computeOnServer(server ->
                PlayerManager.getPlayer(server.getPlayerList().getPlayers().getFirst().getUUID()) != null);
        assertTrue(tracked, scenario + " did not pass the RequiredMods check");
    }

    private static void writeConfig(java.util.function.Consumer<Config> change, String packFile) {
        var config = new Config();
        change.accept(config);
        var dir = FabricLoader.getInstance().getConfigDir();
        try {
            Files.writeString(dir.resolve(Constants.MOD_ID + ".json"), new Gson().toJson(config));
            var pack = dir.resolve(Constants.PACK_VERSION_FILE);
            if (packFile == null) Files.deleteIfExists(pack);
            else Files.writeString(pack, packFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        ConfigManager.load();
    }

    private static String[][] decode(String encoded) {
        return new Gson().fromJson(new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8), String[][].class);
    }

    private static String[][] append(String[][] mods, String[]... extra) {
        var list = new ArrayList<>(Arrays.asList(mods));
        list.addAll(Arrays.asList(extra));
        return list.toArray(String[][]::new);
    }

    private static String[][] only(String[][] mods, String... ids) {
        return Arrays.stream(mods).filter(m -> Arrays.asList(ids).contains(m[0])).toArray(String[][]::new);
    }

    private static String[][] withVersion(String[][] mods, String id, String version) {
        return Arrays.stream(mods).map(m -> m[0].equals(id) ? new String[]{id, version} : m).toArray(String[][]::new);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void log(String message) {
        System.out.println("[RequiredModsTest] " + message);
    }
}
