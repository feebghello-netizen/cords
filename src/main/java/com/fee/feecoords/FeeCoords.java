package com.fee.feecoords;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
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
import org.lwjgl.glfw.GLFW;

public class FeeCoords implements ClientModInitializer {
    public static class Config {
        public String players = "";
        public String message = "I am at {x} {y} {z} ({dim}){other}";
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("feecoords.json");
    public static Config config = new Config();
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private int wait = 0;

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping publicKey = key("key.feecoords.public", GLFW.GLFW_KEY_K);
        KeyMapping privateKey = key("key.feecoords.private", GLFW.GLFW_KEY_J);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (publicKey.consumeClick()) {
                if (client.player != null) client.player.connection.sendChat(text(client));
            }
            while (privateKey.consumeClick()) {
                if (client.player == null || !queue.isEmpty()) continue;
                String text = text(client);
                for (String name : config.players.split("[,\\s]+")) {
                    if (name.matches("\\.?[A-Za-z0-9_]{1,16}")) queue.add("msg " + name + " " + text);
                }
                if (queue.isEmpty()) {
                    client.player.displayClientMessage(
                        Component.literal("FeeCoords: add player names in Mod Menu > FeeCoords"), false);
                }
            }
            if (wait > 0) wait--;
            // One /msg per second so servers do not kick for spam
            if (wait == 0 && client.player != null && !queue.isEmpty()) {
                client.player.connection.sendCommand(queue.poll());
                wait = 20;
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

    private static KeyMapping key(String id, int code) {
        return KeyBindingHelper.registerKeyBinding(
            new KeyMapping(id, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }

    private static String text(Minecraft client) {
        var pos = client.player.blockPosition();
        String dim = client.player.level().dimension().identifier().getPath();
        String other = "";
        if (dim.equals("overworld")) {
            other = " | Nether: " + Math.floorDiv(pos.getX(), 8) + " " + pos.getY() + " " + Math.floorDiv(pos.getZ(), 8);
        } else if (dim.equals("the_nether")) {
            other = " | Overworld: " + pos.getX() * 8 + " " + pos.getY() + " " + pos.getZ() * 8;
        }
        String out = config.message
            .replace("{other}", other)
            .replace("{x}", String.valueOf(pos.getX()))
            .replace("{y}", String.valueOf(pos.getY()))
            .replace("{z}", String.valueOf(pos.getZ()))
            .replace("{dim}", dim);
        // A leading slash would turn a public message into a command
        while (out.startsWith("/")) out = out.substring(1);
        return out;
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
