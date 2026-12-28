package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ConvertScreen extends Screen {
    private final Screen parent;
    private EditBox x, y, z;
    private String result = "";
    private NeonButton waypoint;
    private int wx, wy, wz, wdim;

    public ConvertScreen(Screen parent) {
        super(Component.literal("Coordinate Converter"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var pos = minecraft.player.blockPosition();
        x = box(-105, "X", x == null ? String.valueOf(pos.getX()) : x.getValue());
        y = box(-35, "Y", y == null ? String.valueOf(pos.getY()) : y.getValue());
        z = box(35, "Z", z == null ? String.valueOf(pos.getZ()) : z.getValue());
        int left = width / 2 - 154;
        addRenderableWidget(new NeonButton(left, 90, 150, 22, "Overworld \u27a1 Nether", 0xFFEDEDED, () -> convert(true)));
        addRenderableWidget(new NeonButton(left + 158, 90, 150, 22, "Nether \u27a1 Overworld", 0xFFEDEDED, () -> convert(false)));
        waypoint = addRenderableWidget(new NeonButton(left, 146, 150, 22, "+ add waypoint", 0xFF55FF55, () -> {
            result = LunarWaypoints.queue(minecraft, "", wx, wy, wz, wdim);
            waypoint.active = false;
        }));
        waypoint.active = false;
        addRenderableWidget(new NeonButton(left + 158, 146, 150, 22, "back", 0xFFEDEDED, this::onClose));
    }

    private EditBox box(int offset, String label, String value) {
        EditBox box = new EditBox(font, width / 2 + offset, 50, 70, 20, Component.literal(label));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void convert(boolean toNether) {
        try {
            int ix = Integer.parseInt(x.getValue().trim());
            int iy = Integer.parseInt(y.getValue().trim());
            int iz = Integer.parseInt(z.getValue().trim());
            int nx = toNether ? Math.floorDiv(ix, 8) : ix * 8;
            int nz = toNether ? Math.floorDiv(iz, 8) : iz * 8;
            String coords = nx + " " + iy + " " + nz;
            if (FeeCoords.config.autoCopy) {
                minecraft.keyboardHandler.setClipboard(FeeCoords.config.commaCopy ? coords.replace(" ", ", ") : coords);
            }
            result = (toNether ? "Nether: " : "Overworld: ") + coords + (FeeCoords.config.autoCopy ? " (copied)" : "");
            wx = nx; wy = iy; wz = nz; wdim = toNether ? -1 : 0;
            waypoint.active = true;
        } catch (NumberFormatException e) {
            result = "Enter whole numbers";
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 8, 180);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Converter", width / 2, 20, 0xFFEDEDED);
        g.drawString(font, "X", width / 2 - 105, 38, 0xFFEDEDED);
        g.drawString(font, "Y", width / 2 - 35, 38, 0xFFEDEDED);
        g.drawString(font, "Z", width / 2 + 35, 38, 0xFFEDEDED);
        g.drawCenteredString(font, result.isEmpty() ? "pick a direction" : result, width / 2, 125, 0xFFEDEDED);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
