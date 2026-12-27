package com.fee.feecoords;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Draws new waypoints straight away, until Lunar takes them over after a restart. */
public class Markers {
    public static boolean hidden = false;

    public static void init() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("feecoords", "markers"),
            (graphics, tick) -> draw(graphics));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || hidden) return;
        String dimension = mc.player.level().dimension().identifier().getPath();
        int dim = dimension.equals("the_nether") ? -1 : dimension.equals("the_end") ? 1 : 0;
        Vec3 eye = mc.player.getEyePosition();
        double yaw = Math.toRadians(mc.player.getYRot()), pitch = Math.toRadians(mc.player.getXRot());
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double scale = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);

        for (LunarWaypoints.Row w : LunarWaypoints.fresh(mc)) {
            if (!w.visible() || w.dim() != dim) continue;
            Vec3 to = new Vec3(w.x() + 0.5, w.y() + 1, w.z() + 0.5).subtract(eye);
            double depth = to.dot(forward);
            if (depth < 0.1) continue; // behind you
            int x = (int) (g.guiWidth() / 2.0 + to.dot(right) / depth * scale);
            int y = (int) (g.guiHeight() / 2.0 - to.dot(up) / depth * scale);
            if (x < 0 || x > g.guiWidth() || y < 0 || y > g.guiHeight()) continue;
            g.fill(x - 3, y - 3, x + 3, y + 3, 0xFFE53935);
            g.drawCenteredString(mc.font, (int) to.length() + "m", x, y - 14, 0xFFFFFFFF);
        }
    }
}
