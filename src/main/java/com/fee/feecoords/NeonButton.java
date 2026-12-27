package com.fee.feecoords;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class NeonButton extends AbstractWidget {
    private final int color;
    private final Runnable action;

    public NeonButton(int x, int y, int w, int h, String label, int color, Runnable action) {
        super(x, y, w, h, Component.literal(label));
        this.color = color;
        this.action = action;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = getX(), y = getY();
        boolean hot = active && isHoveredOrFocused();
        // Flat dark button with a thin outline
        g.fill(x, y, x + width, y + height, color == 0xFF55FF55 && active ? color : hot ? 0xFFEDEDED : 0xFF3A3A3A);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, hot ? 0xFF2A2A2A : 0xFF171717);
        g.drawCenteredString(Minecraft.getInstance().font, getMessage(),
            x + width / 2, y + (height - 8) / 2, !active ? 0xFF6A6A6A : color == 0xFF55FF55 ? color : 0xFFEDEDED);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        action.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
