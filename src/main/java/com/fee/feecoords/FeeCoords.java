package com.fee.feecoords;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class FeeCoords implements ClientModInitializer {
    public static java.util.List<String> defaultLines() {
        return new java.util.ArrayList<>(java.util.List.of(
            "F tier at", "fight me at", "meet me at", "best player at", "skill issue at",
        "certified noob at", "cooked at", "touching grass at", "lost again at", "goofy goober at"));
    }

    public static class Config {
        public String players = "";
        public boolean randomLines = true;
        public boolean otherCoords = true;
        public boolean fakeCoords = false;
        public int markerColor = 0, markerSize = 1, opacity = 0, maxRange = 0;
        public boolean showName = false, showDistance = true, highlight = true, beam = true;
        public boolean textBackground = true, edgeArrows = false, deathPrompt = true, deathChat = true;
        public boolean chatButtons = true, twoNumbers = true, autoDeath = false;
        public boolean whisperLines = false, confirmEveryone = true, autoCopy = true, commaCopy = false;
        public int buttonColor = 0, whisperDelay = 0;
        public java.util.List<String> lines = defaultLines();
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("feecoords.json");
    public static Config config = new Config();
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private int wait = 0;
    private long everyoneArmed = 0;

    @Override
    public void onInitializeClient() {
        load();
        ChatWaypoints.init();
        Markers.init();
        Death.init();
        KeyMapping hereKey = key("key.feecoords.here", GLFW.GLFW_KEY_G);
        KeyMapping markersKey = key("key.feecoords.markers", GLFW.GLFW_KEY_Y);
        KeyMapping menuKey = key("key.feecoords.menu", GLFW.GLFW_KEY_N);
        KeyMapping publicKey = key("key.feecoords.public", GLFW.GLFW_KEY_K);
        KeyMapping privateKey = key("key.feecoords.private", GLFW.GLFW_KEY_J);
        KeyMapping everyoneKey = key("key.feecoords.everyone", GLFW.GLFW_KEY_U);
        KeyMapping convertKey = key("key.feecoords.convert", GLFW.GLFW_KEY_H);
        // Lunar rewrites its file while running, so waypoints are written as the game closes
        Runtime.getRuntime().addShutdownHook(new Thread(LunarWaypoints::flush));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (publicKey.consumeClick()) {
                if (client.player != null) client.player.connection.sendChat(goofyLine() + " " + outsiderText(client));
            }
            while (privateKey.consumeClick()) {
                if (client.player == null || !queue.isEmpty()) continue;
                String text = (config.whisperLines ? goofyLine() + " " : "") + text(client);
                for (String name : config.players.split("[,\\s]+")) {
                    if (name.matches("\\.?[A-Za-z0-9_]{1,16}")) queue.add("msg " + name + " " + text);
                }
                if (queue.isEmpty()) {
                    client.player.displayClientMessage(
                        Component.literal("FeeCoords: add trusted players in Mod Menu > FeeCoords"), false);
                }
            }
            while (everyoneKey.consumeClick()) {
                if (client.player == null) continue;
                // Pressing again while messages are still going out cancels them
                if (!queue.isEmpty()) {
                    queue.clear();
                    client.player.displayClientMessage(Component.literal("FeeCoords: stopped"), false);
                    continue;
                }
                // First press arms it, a second press within 5 seconds sends
                if (config.confirmEveryone && System.currentTimeMillis() - everyoneArmed > 5000) {
                    everyoneArmed = System.currentTimeMillis();
                    client.player.displayClientMessage(Component.literal("FeeCoords: press again to whisper everyone"), false);
                    continue;
                }
                everyoneArmed = 0;
                String text = outsiderText(client);
                String me = client.player.getGameProfile().name();
                for (var info : client.player.connection.getOnlinePlayers()) {
                    String name = info.getProfile().name();
                    if (!name.equals(me) && name.matches("\\.?[A-Za-z0-9_]{1,16}")) queue.add("msg " + name + " " + text);
                }
                client.player.displayClientMessage(Component.literal(
                    "FeeCoords: whispering " + queue.size() + " players, press again to stop"), false);
            }
            while (hereKey.consumeClick()) {
                if (client.player == null) continue;
                var pos = client.player.blockPosition();
                String dim = client.player.level().dimension().identifier().getPath();
                client.player.displayClientMessage(Component.literal(LunarWaypoints.queue(client, "",
                    pos.getX(), pos.getY(), pos.getZ(),
                    dim.equals("the_nether") ? -1 : dim.equals("the_end") ? 1 : 0)), false);
            }
            while (markersKey.consumeClick()) Markers.hidden = !Markers.hidden;
            while (menuKey.consumeClick()) {
                if (client.player != null) client.setScreen(new WaypointsScreen(null));
            }
            while (convertKey.consumeClick()) {
                if (client.player != null) client.setScreen(new ConvertScreen(null));
            }
            if (wait > 0) wait--;
            // One /msg per second so servers do not kick for spam
            if (wait == 0 && client.player != null && !queue.isEmpty()) {
                client.player.connection.sendCommand(queue.poll());
                wait = 20 * (1 + Math.floorMod(config.whisperDelay, 3));
            }
        });
        // Never carry unsent messages over to another server
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> queue.clear());

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Nether XZ"),
                        b -> client.setScreen(new ConvertScreen(screen)))
                    .bounds(8, 8, 70, 20).build());
            }
        });
    }

    private static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("feecoords", "main"));

    static final java.util.List<KeyMapping> KEYS = new java.util.ArrayList<>();

    private static KeyMapping key(String id, int code) {
        KeyMapping mapping = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(id, InputConstants.Type.KEYSYM, code, CATEGORY));
        KEYS.add(mapping);
        return mapping;
    }

    private static int lastLine = -1;

    // Random opener for public chat, never the same one twice in a row
    private static String goofyLine() {
        int size = config.lines.size();
        if (!config.randomLines || size == 0) return "I am at";
        int pick = ThreadLocalRandom.current().nextInt(size);
        // Step on by one rather than repeat the last line
        if (pick == lastLine && size > 1) pick = (pick + 1) % size;
        lastLine = pick;
        return config.lines.get(pick);
    }

    // Public and everyone messages only: trusted players always get the real spot
    private static String outsiderText(Minecraft client) {
        if (!config.fakeCoords) return text(client);
        // Not based on where you are, so it gives nothing away
        var random = ThreadLocalRandom.current();
        int x = random.nextInt(-5000, 5001), y = random.nextInt(60, 91), z = random.nextInt(-5000, 5001);
        if (!config.otherCoords) return x + " " + y + " " + z + " (overworld)";
        return "Overworld: " + x + " " + y + " " + z
            + " | Nether: " + Math.floorDiv(x, 8) + " " + y + " " + Math.floorDiv(z, 8);
    }

    private static String text(Minecraft client) {
        var pos = client.player.blockPosition();
        String dim = client.player.level().dimension().identifier().getPath();
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (!config.otherCoords) return x + " " + y + " " + z + " (" + dim + ")";
        if (dim.equals("overworld")) {
            return "Overworld: " + x + " " + y + " " + z
                + " | Nether: " + Math.floorDiv(x, 8) + " " + y + " " + Math.floorDiv(z, 8);
        }
        if (dim.equals("the_nether")) {
            return "Nether: " + x + " " + y + " " + z + " | Overworld: " + x * 8 + " " + y + " " + z * 8;
        }
        return "End: " + x + " " + y + " " + z;
    }

    private static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) config = c;
            }
        } catch (Exception e) {
            System.err.println("FeeCoords: could not read settings: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(config));
        } catch (Exception e) {
            System.err.println("FeeCoords: could not save settings: " + e);
        }
    }
}
