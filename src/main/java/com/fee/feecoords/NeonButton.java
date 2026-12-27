package com.fee.feecoords;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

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
        // Vanilla stone button textures, so resource packs apply too
        String sprite = !active ? "widget/button_disabled"
            : isHoveredOrFocused() ? "widget/button_highlighted" : "widget/button";
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace(sprite),
            getX(), getY(), width, height);
        g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + width / 2,
            getY() + (height - 8) / 2, !active ? 0xFFA0A0A0 : color == 0 ? 0xFFFFFFFF : color);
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
