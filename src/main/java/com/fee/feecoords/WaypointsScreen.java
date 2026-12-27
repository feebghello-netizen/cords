package com.fee.feecoords;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class WaypointsScreen extends Screen {
    private final Screen parent;
    private List<LunarWaypoints.Row> rows = List.of();
    private int scroll = 0;

    public WaypointsScreen(Screen parent) {
        super(Component.literal("Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rows = LunarWaypoints.list(minecraft);
        int left = width / 2 - 160, fit = Math.max(1, (height - 76) / 22);
        scroll = Math.max(0, Math.min(scroll, rows.size() - fit));
        for (int i = scroll; i < Math.min(rows.size(), scroll + fit); i++) {
            var w = rows.get(i);
            int y = 36 + (i - scroll) * 22;
            addRenderableWidget(new NeonButton(left + 172, y, 38, 20, "Edit", 0,
                () -> minecraft.setScreen(new AddWaypointScreen(this, w))));
            addRenderableWidget(new NeonButton(left + 214, y, 50, 20, w.visible() ? "Hide" : "Show", 0xFFEDEDED, () -> {
                LunarWaypoints.setVisible(w.id(), !w.visible());
                rebuildWidgets();
            }));
            addRenderableWidget(new NeonButton(left + 268, y, 52, 20, "Delete", 0xFFEDEDED, () -> {
                LunarWaypoints.delete(w.id());
                rebuildWidgets();
            }));
        }
        addRenderableWidget(new NeonButton(left, height - 28, 156, 20, "+ Add waypoint", 0xFF55FF55, () -> {
            if (minecraft.player == null) return;
            var pos = minecraft.player.blockPosition();
            minecraft.setScreen(new AddWaypointScreen(pos.getX(), pos.getY(), pos.getZ()));
        }));
        addRenderableWidget(new NeonButton(left + 164, height - 28, 156, 20, "Done", 0xFFEDEDED, this::onClose));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double amount) {
        scroll -= (int) Math.signum(amount);
        rebuildWidgets();
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 6, height - 4);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int left = width / 2 - 160, fit = Math.max(1, (height - 76) / 22);
        g.drawCenteredString(font, title, width / 2, 16, 0xFFEDEDED);
        for (int i = scroll; i < Math.min(rows.size(), scroll + fit); i++) {
            var w = rows.get(i);
            String where = w.dim() == -1 ? "Nether" : w.dim() == 1 ? "End" : "OW";
            String text = w.name() + "  " + w.x() + " " + w.y() + " " + w.z() + "  " + where;
            g.drawString(font, font.plainSubstrByWidth(text, 168), left, 42 + (i - scroll) * 22,
                w.visible() ? 0xFFEDEDED : 0xFF6A6A6A);
        }
        if (rows.isEmpty()) g.drawCenteredString(font, "No waypoints on this server", width / 2, height / 2, 0xFF8A8A8A);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
