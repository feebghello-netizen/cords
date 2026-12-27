package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;

public class Theme {
    /** Dimmed screen with a plain centered panel. */
    public static void card(GuiGraphics g, int width, int height, int top, int bottom) {
        g.fill(0, 0, width, height, 0x90000000);
        int l = width / 2 - 168, r = width / 2 + 168;
        g.fill(l, top, r, bottom, 0xFF2E2E2E);
        g.fill(l + 1, top + 1, r - 1, bottom - 1, 0xF20E0E0E);
    }
}
