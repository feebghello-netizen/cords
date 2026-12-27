package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;

public class Theme {
    /** Vanilla-style list screen: dimmed world, darker middle, header and footer lines. */
    public static void card(GuiGraphics g, int width, int height, int top, int bottom) {
        g.fill(0, 0, width, height, 0x70000000);
        g.fill(0, 32, width, height - 34, 0x70000000);
        g.fill(0, 31, width, 32, 0x80FFFFFF);
        g.fill(0, 32, width, 33, 0xC0000000);
        g.fill(0, height - 34, width, height - 33, 0xC0000000);
        g.fill(0, height - 33, width, height - 32, 0x80FFFFFF);
    }
}
