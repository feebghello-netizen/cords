package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class LinesScreen extends Screen {
    private final Screen parent;
    private EditBox input;
    private int scroll = 0;
    private int editing = -1;

    public LinesScreen(Screen parent) {
        super(Component.literal("Public Messages"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var lines = FeeCoords.config.lines;
        int left = width / 2 - 155;
        String typed = input == null ? "" : input.getValue();
        input = new EditBox(font, left, 38, 246, 20, Component.literal("Message"));
        input.setMaxLength(60);
        input.setHint(Component.literal("new line, e.g. F tier at"));
        input.setValue(typed);
        addRenderableWidget(input);
        addRenderableWidget(new NeonButton(left + 250, 38, 60, 20, editing < 0 ? "Add" : "Save", 0, () -> {
            String text = input.getValue().trim();
            // A leading slash would turn the message into a command
            if (text.isEmpty() || text.startsWith("/")) return;
            if (editing >= 0 && editing < lines.size()) lines.set(editing, text);
            else lines.add(text);
            editing = -1;
            input.setValue("");
            changed();
        }));
        // Two columns; click a line to remove it
        int fit = Math.max(1, (height - 100) / 22);
        scroll = Math.max(0, Math.min(scroll, (lines.size() + 1) / 2 - fit));
        for (int i = scroll * 2; i < Math.min(lines.size(), (scroll + fit) * 2); i++) {
            int index = i, n = i - scroll * 2;
            // Click the line to edit it, or the X to delete it
            addRenderableWidget(new NeonButton(left + (n % 2) * 160, 64 + (n / 2) * 22, 128, 20,
                font.plainSubstrByWidth(lines.get(i), 118), 0, () -> {
                    editing = index;
                    input.setValue(lines.get(index));
                    rebuildWidgets();
                }));
            addRenderableWidget(new NeonButton(left + (n % 2) * 160 + 130, 64 + (n / 2) * 22, 20, 20,
                "\u2715", 0, () -> {
                    lines.remove(index);
                    editing = -1;
                    changed();
                }));
        }
        addRenderableWidget(new NeonButton(left, height - 27, 150, 20, "Reset Defaults", 0, () -> {
            FeeCoords.config.lines = FeeCoords.defaultLines();
            editing = -1;
            changed();
        }));
        addRenderableWidget(new NeonButton(left + 160, height - 27, 150, 20, "Done", 0, this::onClose));
    }

    private void changed() {
        FeeCoords.save();
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double amount) {
        scroll -= (int) Math.signum(amount);
        rebuildWidgets();
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 0, height);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
