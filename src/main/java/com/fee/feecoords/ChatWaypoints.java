package com.fee.feecoords;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.ArrayDeque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public class ChatWaypoints {
    // "12 110 100", "12, 110, 100" or "X: 12 Y: 110 Z: 100"
    private static final Pattern COORDS = Pattern.compile(
        "(?<![\\w.-])(?:x[:=]?\\s*)?(-?\\d{1,8})(?:\\s*,\\s*|\\s+)(?:y[:=]?\\s*)?(-?\\d{1,3})"
        + "(?:\\s*,\\s*|\\s+)(?:z[:=]?\\s*)?(-?\\d{1,8})(?![\\w.])", Pattern.CASE_INSENSITIVE);
    private static final ArrayDeque<Component> LINES = new ArrayDeque<>();
    private static Screen pending;

    public static void init() {
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> scan(message.getString()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) scan(message.getString());
        });
        // Added a tick later so the button lands under the message it belongs to
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Only the lines already waiting, so this can never loop forever
            for (int n = client.player == null ? 0 : LINES.size(); n > 0; n--) {
                client.gui.getChat().addMessage(LINES.poll());
            }
            if (pending != null) {
                client.setScreen(pending);
                pending = null;
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            // Used by the chat button
            dispatcher.register(ClientCommandManager.literal("feewp")
                .then(ClientCommandManager.argument("x", IntegerArgumentType.integer())
                .then(ClientCommandManager.argument("y", IntegerArgumentType.integer())
                .then(ClientCommandManager.argument("z", IntegerArgumentType.integer())
                .executes(c -> {
                    pending = new AddWaypointScreen(IntegerArgumentType.getInteger(c, "x"),
                        IntegerArgumentType.getInteger(c, "y"), IntegerArgumentType.getInteger(c, "z"));
                    return 1;
                })))));

            var cord = ClientCommandManager.literal("cord");
            String[] names = {"overworld", "nether", "end"};
            int[] ids = {0, -1, 1};
            for (int i = 0; i < names.length; i++) {
                int dim = ids[i];
                cord.then(ClientCommandManager.literal(names[i])
                    .then(ClientCommandManager.argument("x", IntegerArgumentType.integer())
                    .then(ClientCommandManager.argument("z", IntegerArgumentType.integer())
                    .executes(c -> {
                        var source = c.getSource();
                        source.sendFeedback(Component.literal(LunarWaypoints.queue(source.getClient(), "",
                            IntegerArgumentType.getInteger(c, "x"), source.getPlayer().blockPosition().getY(),
                            IntegerArgumentType.getInteger(c, "z"), dim)));
                        return 1;
                    }))));
            }
            dispatcher.register(cord);
        });
    }

    private static void scan(String text) {
        // Never react to our own button lines
        if (text.startsWith("[+ Waypoint")) return;
        if (LINES.size() >= 8) return;
        Matcher m = COORDS.matcher(text);
        int found = 0;
        while (found < 4 && m.find()) {
            int y = Integer.parseInt(m.group(2));
            if (y < -64 || y > 320) continue;
            String coords = m.group(1) + " " + y + " " + m.group(3);
            LINES.add(Component.literal("[+ Waypoint " + coords + "]").withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.RunCommand("/feewp " + coords))));
            found++;
        }
    }
}
