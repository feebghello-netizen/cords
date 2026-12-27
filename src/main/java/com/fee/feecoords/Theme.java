package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;

public class Theme {
    /** Dimmed screen with a centered neon card. */
    public static void card(GuiGraphics g, int width, int height, int top, int bottom) {
        g.fill(0, 0, width, height, 0xB0070512);
        int l = width / 2 - 168, r = width / 2 + 168;
        g.fillGradient(l, top, r, bottom, 0xF51D1040, 0xF5081F33);
        g.fillGradient(l, top, l + 2, bottom, 0xFFFF4FD8, 0xFF3DF5FF);
        g.fillGradient(r - 2, top, r, bottom, 0xFF3DF5FF, 0xFFFF4FD8);
        g.fill(l, top, r, top + 2, 0xFF9B5CFF);
        g.fill(l, bottom - 2, r, bottom, 0xFF9B5CFF);
    }
}
