package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AddWaypointScreen extends Screen {
    private final int x, y, z;
    private EditBox name;

    public AddWaypointScreen(int x, int y, int z) {
        super(Component.literal("Which dimension?"));
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    protected void init() {
        name = new EditBox(font, width / 2 - 100, 70, 200, 20, Component.literal("Name"));
        name.setHint(Component.literal("name (optional)"));
        addRenderableWidget(name);
        addRenderableWidget(new NeonButton(width / 2 - 154, 100, 100, 20, "Overworld", 0xFFEDEDED, () -> add(0)));
        addRenderableWidget(new NeonButton(width / 2 - 50, 100, 100, 20, "Nether", 0xFFEDEDED, () -> add(-1)));
        addRenderableWidget(new NeonButton(width / 2 + 54, 100, 100, 20, "End", 0xFFEDEDED, () -> add(1)));
        addRenderableWidget(new NeonButton(width / 2 - 50, 130, 100, 20, "Cancel", 0xFFEDEDED, this::onClose));
    }

    private void add(int dim) {
        String result = LunarWaypoints.queue(minecraft, name.getValue(), x, y, z, dim);
        if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(result), false);
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 18, 162);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 30, 0xFFFFFFFF);
        g.drawCenteredString(font, x + " " + y + " " + z, width / 2, 46, 0xFFEDEDED);
    }
}
