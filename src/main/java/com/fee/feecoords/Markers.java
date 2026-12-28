package com.fee.feecoords;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws new waypoints straight away, until Lunar takes them over after a restart. */
public class Markers {
    public static boolean hidden = false;
    private static float alpha = 1;
    private static long last = System.currentTimeMillis();
    private static Vec3 eye, forward, right, up;
    private static double scale;

    public static void init() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("feecoords", "markers"),
            (graphics, tick) -> draw(graphics));
    }

    private static Vec3 axis(Quaternionf rotation, float x, float y, float z) {
        Vector3f v = rotation.transform(new Vector3f(x, y, z));
        return new Vec3(v.x, v.y, v.z);
    }

    /** Screen position of a world point, or null if it is behind the camera. */
    private static int[] project(GuiGraphics g, double x, double y, double z) {
        Vec3 to = new Vec3(x, y, z).subtract(eye);
        double depth = to.dot(forward);
        if (depth < 0.1) return null;
        return new int[] {(int) (g.guiWidth() / 2.0 + to.dot(right) / depth * scale),
            (int) (g.guiHeight() / 2.0 - to.dot(up) / depth * scale)};
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        // Fade over about 0.4 seconds when toggled
        long now = System.currentTimeMillis();
        float step = Math.min(now - last, 100) / 400f;
        last = now;
        alpha = hidden ? Math.max(0, alpha - step) : Math.min(1, alpha + step);
        var c = FeeCoords.config;
        float strength = alpha * (4 - Math.floorMod(c.opacity, 4)) / 4f;
        if (strength < 0.05f) return;
        int fade = (int) (strength * 255) << 24;
        int color = fade | ConfigScreen.COLORS[Math.floorMod(c.markerColor, ConfigScreen.COLORS.length)];
        int dot = new int[] {2, 3, 5}[Math.floorMod(c.markerSize, 3)];
        int range = ConfigScreen.RANGES[Math.floorMod(c.maxRange, ConfigScreen.RANGES.length)];

        var camera = mc.gameRenderer.getMainCamera();
        eye = camera.position();
        forward = axis(camera.rotation(), 0, 0, -1);
        right = axis(camera.rotation(), 1, 0, 0);
        up = axis(camera.rotation(), 0, 1, 0);
        scale = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        String dimension = mc.player.level().dimension().identifier().getPath();
        int dim = dimension.equals("the_nether") ? -1 : dimension.equals("the_end") ? 1 : 0;

        for (LunarWaypoints.Row w : LunarWaypoints.fresh(mc)) {
            if (!w.visible() || w.dim() != dim) continue;
            Vec3 to = new Vec3(w.x() + 0.5, w.y() + 1, w.z() + 0.5).subtract(eye);
            int meters = (int) to.length();
            if (range > 0 && meters > range) continue;
            if (c.highlight) box(g, w, color);
            if (c.beam) beam(g, w, (fade >>> 1 & 0xFF000000) | (color & 0xFFFFFF));
            int[] p = project(g, w.x() + 0.5, w.y() + 1, w.z() + 0.5);
            boolean onScreen = p != null && p[0] >= 0 && p[0] <= g.guiWidth() && p[1] >= 0 && p[1] <= g.guiHeight();
            if (!onScreen) {
                if (!c.edgeArrows) continue;
                // Pin a dot to the screen edge, pointing the way to turn
                double dx = to.dot(right), dy = -to.dot(up), length = Math.hypot(dx, dy);
                if (length < 0.001) { dy = 1; length = 1; }
                p = new int[] {(int) (g.guiWidth() / 2.0 + dx / length * (g.guiWidth() / 2.0 - 16)),
                    (int) (g.guiHeight() / 2.0 + dy / length * (g.guiHeight() / 2.0 - 16))};
            }
            g.fill(p[0] - dot, p[1] - dot, p[0] + dot, p[1] + dot, color);
            String label = ((c.showName ? w.name() + " " : "") + (c.showDistance ? meters + "m" : "")).trim();
            if (label.isEmpty()) continue;
            int half = mc.font.width(label) / 2;
            if (c.textBackground) g.fill(p[0] - half - 2, p[1] - dot - 12, p[0] + half + 2, p[1] - dot - 1, fade >>> 1 & 0xFF000000);
            g.drawCenteredString(mc.font, label, p[0], p[1] - dot - 10, fade | 0xFFFFFF);
        }
    }

    private static void beam(GuiGraphics g, LunarWaypoints.Row w, int color) {
        int[] before = null;
        for (int h = 0; h <= 120; h += 4) {
            int[] p = project(g, w.x() + 0.5, w.y() + 2 + h, w.z() + 0.5);
            if (p != null && before != null && p[0] >= 0 && p[0] < g.guiWidth()) {
                int top = Math.max(0, Math.min(p[1], before[1]));
                int bottom = Math.min(g.guiHeight(), Math.max(p[1], before[1]));
                if (bottom > top) g.fill(p[0], top, p[0] + 2, bottom, color);
            }
            before = p;
        }
    }

    private static void box(GuiGraphics g, LunarWaypoints.Row w, int color) {
        int x1 = Integer.MAX_VALUE, y1 = Integer.MAX_VALUE, x2 = Integer.MIN_VALUE, y2 = Integer.MIN_VALUE;
        for (int i = 0; i < 8; i++) {
            int[] p = project(g, w.x() + (i & 1), w.y() + (i >> 1 & 1), w.z() + (i >> 2 & 1));
            if (p == null) return;
            x1 = Math.min(x1, p[0]); y1 = Math.min(y1, p[1]);
            x2 = Math.max(x2, p[0]); y2 = Math.max(y2, p[1]);
        }
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }
}
