package com.fee.feecoords;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class WaypointsScreen extends Screen {
    private final Screen parent;
    private List<LunarWaypoints.Row> rows = List.of();
    private int scroll = 0;
    private boolean confirmDelete = false;

    public WaypointsScreen(Screen parent) {
        super(Component.literal("Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rows = LunarWaypoints.list(minecraft);
        int left = width / 2 - 160, fit = Math.max(1, (height - 100) / 22);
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
        boolean onServer = minecraft.getCurrentServer() != null;
        addRenderableWidget(new NeonButton(left, height - 52, 77, 20, "+ Add", 0xFF55FF55, () -> {
            if (minecraft.player == null) return;
            var pos = minecraft.player.blockPosition();
            minecraft.setScreen(new AddWaypointScreen(pos.getX(), pos.getY(), pos.getZ()));
        })).active = onServer;
        addRenderableWidget(new NeonButton(left + 81, height - 52, 77, 20, "Hide All", 0, () -> setAll(false)));
        addRenderableWidget(new NeonButton(left + 162, height - 52, 77, 20, "Show All", 0, () -> setAll(true)));
        // Two clicks, and only for the server you are on
        addRenderableWidget(new NeonButton(left + 243, height - 52, 77, 20,
            confirmDelete ? "Sure?" : "Delete All", 0xFFFF5555, () -> {
                if (confirmDelete) rows.forEach(w -> LunarWaypoints.delete(w.id()));
                confirmDelete = !confirmDelete;
                rebuildWidgets();
            })).active = onServer && !rows.isEmpty();
        addRenderableWidget(new NeonButton(left + 82, height - 27, 156, 20, "Done", 0, this::onClose));
    }

    private void setAll(boolean visible) {
        rows.forEach(w -> LunarWaypoints.setVisible(w.id(), visible));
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
        Theme.card(g, width, height, 6, height - 4);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int left = width / 2 - 160, fit = Math.max(1, (height - 100) / 22);
        g.drawCenteredString(font, title, width / 2, 16, 0xFFEDEDED);
        for (int i = scroll; i < Math.min(rows.size(), scroll + fit); i++) {
            var w = rows.get(i);
            String where = w.dim() == -1 ? "Nether" : w.dim() == 1 ? "End" : "OW";
            String from = minecraft.getCurrentServer() == null ? "  @" + LunarWaypoints.SERVER_OF.get(w.id()) : "";
            String text = w.name() + "  " + w.x() + " " + w.y() + " " + w.z() + "  " + where + from;
            g.drawString(font, font.plainSubstrByWidth(text, 168), left, 42 + (i - scroll) * 22,
                w.visible() ? 0xFFEDEDED : 0xFF6A6A6A);
        }
        if (rows.isEmpty()) g.drawCenteredString(font, "No waypoints found", width / 2, height / 2, 0xFF8A8A8A);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
