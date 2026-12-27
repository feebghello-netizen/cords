package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AddWaypointScreen extends Screen {
    private final int x, y, z;
    private EditBox bx, by, bz;
    private LunarWaypoints.Row editing;
    private Screen back;
    private EditBox name;

    public AddWaypointScreen(int x, int y, int z) {
        super(Component.literal("Which dimension?"));
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** Edit an existing waypoint, then return to the list. */
    public AddWaypointScreen(Screen back, LunarWaypoints.Row row) {
        this(row.x(), row.y(), row.z());
        this.back = back;
        this.editing = row;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    protected void init() {
        name = new EditBox(font, width / 2 - 100, 70, 200, 20, Component.literal("Name"));
        name.setHint(Component.literal("name (optional)"));
        if (editing != null) name.setValue(editing.name());
        addRenderableWidget(name);
        bx = coord(-100, x);
        by = coord(-32, y);
        bz = coord(36, z);
        addRenderableWidget(new NeonButton(width / 2 - 154, 124, 100, 20, "Overworld", 0xFF55FF55, () -> add(0)));
        addRenderableWidget(new NeonButton(width / 2 - 50, 124, 100, 20, "Nether", 0xFF55FF55, () -> add(-1)));
        addRenderableWidget(new NeonButton(width / 2 + 54, 124, 100, 20, "End", 0xFF55FF55, () -> add(1)));
        addRenderableWidget(new NeonButton(width / 2 - 50, 150, 100, 20, "Cancel", 0xFFEDEDED, this::onClose));
    }

    private EditBox coord(int offset, int value) {
        EditBox box = new EditBox(font, width / 2 + offset, 96, 64, 20, Component.literal("coordinate"));
        box.setValue(String.valueOf(value));
        return addRenderableWidget(box);
    }

    private void add(int dim) {
        int nx, ny, nz;
        try {
            nx = Integer.parseInt(bx.getValue().trim());
            ny = Integer.parseInt(by.getValue().trim());
            nz = Integer.parseInt(bz.getValue().trim());
        } catch (NumberFormatException e) {
            return; // stay open until X Y Z are whole numbers
        }
        if (editing != null) {
            String newName = name.getValue().trim();
            LunarWaypoints.edit(editing.id(), newName.isEmpty() ? editing.name() : newName, nx, ny, nz, dim);
        } else {
            String result = LunarWaypoints.queue(minecraft, name.getValue(), nx, ny, nz, dim);
            if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(result), false);
        }
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 18, 180);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 30, 0xFFFFFFFF);
        g.drawCenteredString(font, editing == null ? "name, then X  Y  Z" : "edit, then pick a dimension to save", width / 2, 50, 0xFF8A8A8A);
    }
}
