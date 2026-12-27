package com.fee.feecoords;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public class ChatWaypoints {
    // "12 110 100", "12, 110, 100" or "X: 12 Y: 110 Z: 100"
    private static final Pattern COORDS = Pattern.compile(
        "(?<![\\w.-])(?:x[:=]?\\s*)?(-?\\d{1,8})(?:\\s*,\\s*|\\s+)(?:y[:=]?\\s*)?(-?\\d{1,3})"
        + "(?:\\s*,\\s*|\\s+)(?:z[:=]?\\s*)?(-?\\d{1,8})(?![\\w.])", Pattern.CASE_INSENSITIVE);
    private static Screen pending;

    public static void init() {
        // System messages can be edited in place
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> overlay ? message : withButtons(message));
        // Player chat cannot, so show our own copy with the buttons instead
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> {
            Component changed = withButtons(message);
            if (changed == message) return true;
            Minecraft.getInstance().gui.getChat().addMessage(changed);
            return false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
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

            // /wp saves as typed, /wpn gives the Nether spot, /wpo gives the Overworld spot
            for (String word : new String[] {"wp", "wpow", "wpn", "wpo"}) {
                dispatcher.register(ClientCommandManager.literal(word)
                    .then(ClientCommandManager.argument("x", IntegerArgumentType.integer())
                    .then(ClientCommandManager.argument("z", IntegerArgumentType.integer())
                    .executes(c -> quick(c.getSource(), word,
                        IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"))))));
            }
        });
    }

    private static int quick(FabricClientCommandSource source, String word, int x, int z) {
        String here = source.getPlayer().level().dimension().identifier().getPath();
        int dim = here.equals("the_nether") ? -1 : here.equals("the_end") ? 1 : 0;
        if (word.equals("wpow")) {
            dim = 0; // Overworld from anywhere, numbers unchanged
        } else if (word.equals("wpn")) {
            x = Math.floorDiv(x, 8);
            z = Math.floorDiv(z, 8);
            dim = -1;
        } else if (word.equals("wpo")) {
            x *= 8;
            z *= 8;
            dim = 0;
        }
        String result = LunarWaypoints.queue(source.getClient(), "", x, source.getPlayer().blockPosition().getY(), z, dim);
        source.sendFeedback(Component.literal(x + ", " + z + ": " + result));
        return 1;
    }

    private static Component withButtons(Component message) {
        Matcher m = COORDS.matcher(message.getString());
        MutableComponent out = null;
        int found = 0;
        while (found < 2 && m.find()) {
            int y = Integer.parseInt(m.group(2));
            if (y < -64 || y > 320) continue;
            String coords = m.group(1) + " " + y + " " + m.group(3);
            if (out == null) out = message.copy();
            out.append(Component.literal(" [+WP]").withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.RunCommand("/feewp " + coords))));
            found++;
        }
        return out == null ? message : out;
    }
}
