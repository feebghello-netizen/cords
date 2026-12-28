package com.fee.feecoords;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public class Death {
    private static boolean wasDead, askPending;
    private static int x, y, z, dim;

    private static String save(Minecraft mc) {
        return LunarWaypoints.queue(mc, "Death", x, y, z, dim);
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                wasDead = askPending = false;
                return;
            }
            boolean dead = client.player.isDeadOrDying();
            if (dead && !wasDead) {
                var pos = client.player.blockPosition();
                String name = client.player.level().dimension().identifier().getPath();
                x = pos.getX(); y = pos.getY(); z = pos.getZ();
                dim = name.equals("the_nether") ? -1 : name.equals("the_end") ? 1 : 0;
                if (FeeCoords.config.deathChat) {
                    // Added straight to the chat window: only you see it
                    var chat = client.gui.getChat();
                    chat.addMessage(Component.literal("You died at " + x + " " + y + " " + z + " (" + name + ")")
                        .withStyle(ChatFormatting.RED));
                    chat.addMessage(Component.literal("[+ Make waypoint]").withStyle(style -> style
                        .withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent.RunCommand("/feedeath"))));
                }
                if (FeeCoords.config.autoDeath) {
                    client.gui.getChat().addMessage(Component.literal(save(client)));
                }
                askPending = FeeCoords.config.deathPrompt && !FeeCoords.config.autoDeath;
            }
            wasDead = dead;
            // Ask once you have respawned, so the death screen is not replaced
            if (askPending && !dead && client.screen == null) {
                askPending = false;
                client.setScreen(new ConfirmScreen(yes -> {
                    if (yes) client.gui.getChat().addMessage(Component.literal(save(client)));
                    client.setScreen(null);
                }, Component.literal("Make a death waypoint?"), Component.literal(x + " " + y + " " + z)));
            }
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("feedeath").executes(c -> {
                c.getSource().sendFeedback(Component.literal(save(c.getSource().getClient())));
                return 1;
            })));
    }
}
