package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    private final Screen parent;
    private EditBox players;
    private EditBox message;

    public SettingsScreen(Screen parent) {
        super(Component.literal("FeeCoords Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        players = box(60, 256, FeeCoords.config.players, "Player names");
        message = box(105, 200, FeeCoords.config.message, "Message");
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
                FeeCoords.config.players = players.getValue();
                FeeCoords.config.message = message.getValue();
                FeeCoords.save();
                onClose();
            }).bounds(width / 2 - 104, 140, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
            .bounds(width / 2 + 4, 140, 100, 20).build());
    }

    private EditBox box(int y, int max, String value, String label) {
        EditBox box = new EditBox(font, width / 2 - 150, y, 300, 20, Component.literal(label));
        box.setMaxLength(max);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFFFF);
        graphics.drawString(font, "Players for /msg (separate with commas)", width / 2 - 150, 48, 0xFFAAAAAA);
        graphics.drawString(font, "Message: {x} {y} {z} {dim} {other}", width / 2 - 150, 93, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
