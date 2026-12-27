package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Asks for the Overworld range (or fixed coords) before fake coords turn on. */
public class FakeCoordsScreen extends Screen {
    private final Screen parent;
    private EditBox range, x, y, z;
    private String error = "";

    public FakeCoordsScreen(Screen parent) {
        super(Component.literal("Fake Coords"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var c = FeeCoords.config;
        range = box(width / 2 - 60, 58, 120, range == null ? String.valueOf(c.fakeRange) : range.getValue());
        x = box(width / 2 - 100, 108, 64, x == null ? c.fakeX : x.getValue());
        y = box(width / 2 - 32, 108, 64, y == null ? c.fakeY : y.getValue());
        z = box(width / 2 + 36, 108, 64, z == null ? c.fakeZ : z.getValue());
        addRenderableWidget(new NeonButton(width / 2 - 154, 148, 150, 20, "Turn On", 0xFF55FF55, this::turnOn));
        addRenderableWidget(new NeonButton(width / 2 + 4, 148, 150, 20, "Cancel", 0xFFEDEDED, this::onClose));
    }

    private EditBox box(int left, int top, int w, String value) {
        EditBox box = new EditBox(font, left, top, w, 20, Component.literal("number"));
        box.setMaxLength(9);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void turnOn() {
        String fx = x.getValue().trim(), fy = y.getValue().trim(), fz = z.getValue().trim();
        try {
            int r = Integer.parseInt(range.getValue().trim());
            if (r < 1 || r > 29_999_984) {
                error = "Range must be 1 to 29999984";
                return;
            }
            // Blank stays random, anything typed must be a whole number
            for (String value : new String[] {fx, fy, fz}) {
                if (!value.isEmpty()) Integer.parseInt(value);
            }
            var c = FeeCoords.config;
            c.fakeRange = r;
            c.fakeX = fx;
            c.fakeY = fy;
            c.fakeZ = fz;
            c.fakeCoords = true;
            FeeCoords.save();
            onClose();
        } catch (NumberFormatException e) {
            error = "Whole numbers only";
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 0, height);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        g.drawCenteredString(font, "Overworld range in blocks (from 0 0)", width / 2, 44, 0xFFEDEDED);
        g.drawCenteredString(font, "Fixed X  Y  Z (leave blank for random)", width / 2, 92, 0xFFAAAAAA);
        g.drawCenteredString(font, error, width / 2, 176, 0xFFFF5555);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
