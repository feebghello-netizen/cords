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
    // Two numbers are X Z, three are X Y Z; commas and x: y: z: labels are fine.
    // Skips times like 12:30, decimals and digits inside names.
    private static final String NUM = "(-?\\d{1,8})";
    private static final String SEP = "(?:\\s*,\\s*|\\s+)(?:[yz][:=]?\\s*)?";
    private static final Pattern COORDS = Pattern.compile(
        "(?<![\\w.:/-])(?:x[:=]?\\s*)?" + NUM + SEP + NUM + "(?:" + SEP + NUM + ")?(?![\\w:/]|\\.\\d)",
        Pattern.CASE_INSENSITIVE);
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
                .executes(c -> {
                    pending = new AddWaypointScreen(IntegerArgumentType.getInteger(c, "x"),
                        c.getSource().getPlayer().blockPosition().getY(), IntegerArgumentType.getInteger(c, "y"));
                    return 1;
                })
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
        var config = FeeCoords.config;
        if (!config.chatButtons) return message;
        ChatFormatting[] colors = {ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.GOLD,
            ChatFormatting.RED, ChatFormatting.WHITE};
        ChatFormatting color = colors[Math.floorMod(config.buttonColor, colors.length)];
        Matcher m = COORDS.matcher(message.getString());
        MutableComponent out = null;
        int found = 0;
        while (found < 2 && m.find()) {
            if (m.group(3) == null && !config.twoNumbers) continue;
            String coords = m.group(1) + " " + m.group(2) + (m.group(3) == null ? "" : " " + m.group(3));
            if (out == null) out = message.copy();
            out.append(Component.literal(" [+]").withStyle(style -> style
                .withColor(color)
                .withClickEvent(new ClickEvent.RunCommand("/feewp " + coords))));
            found++;
        }
        return out == null ? message : out;
    }
}
