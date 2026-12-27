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

    public static void init() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("feecoords", "markers"),
            (graphics, tick) -> draw(graphics));
    }

    private static Vec3 axis(Quaternionf rotation, float x, float y, float z) {
        Vector3f v = rotation.transform(new Vector3f(x, y, z));
        return new Vec3(v.x, v.y, v.z);
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        // Fade over about 0.4 seconds when toggled
        long now = System.currentTimeMillis();
        float step = Math.min(now - last, 100) / 400f;
        last = now;
        alpha = hidden ? Math.max(0, alpha - step) : Math.min(1, alpha + step);
        if (alpha < 0.05f) return;
        int fade = (int) (alpha * 255) << 24;
        String dimension = mc.player.level().dimension().identifier().getPath();
        int dim = dimension.equals("the_nether") ? -1 : dimension.equals("the_end") ? 1 : 0;
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 eye = camera.position();
        Vec3 forward = axis(camera.rotation(), 0, 0, -1);
        Vec3 right = axis(camera.rotation(), 1, 0, 0);
        Vec3 up = axis(camera.rotation(), 0, 1, 0);
        double scale = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);

        for (LunarWaypoints.Row w : LunarWaypoints.fresh(mc)) {
            if (!w.visible() || w.dim() != dim) continue;
            Vec3 to = new Vec3(w.x() + 0.5, w.y() + 1, w.z() + 0.5).subtract(eye);
            double depth = to.dot(forward);
            if (depth < 0.1) continue; // behind you
            int x = (int) (g.guiWidth() / 2.0 + to.dot(right) / depth * scale);
            int y = (int) (g.guiHeight() / 2.0 - to.dot(up) / depth * scale);
            if (x < 0 || x > g.guiWidth() || y < 0 || y > g.guiHeight()) continue;
            g.fill(x - 3, y - 3, x + 3, y + 3, fade | ConfigScreen.COLORS[Math.floorMod(FeeCoords.config.markerColor, ConfigScreen.COLORS.length)]);
            g.drawCenteredString(mc.font, (int) to.length() + "m", x, y - 14, fade | 0xFFFFFF);
        }
    }
}
