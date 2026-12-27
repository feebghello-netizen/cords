package com.fee.feecoords;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** FeeCoords' own waypoints: drawn on screen as soon as they are added. */
public class Markers {
    private record Marker(String place, String name, int x, int y, int z, int dim) {}
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("feecoords-waypoints.json");
    private static final List<Marker> LIST = new ArrayList<>();

    public static void init() {
        try {
            if (Files.exists(FILE)) LIST.addAll(Arrays.asList(new Gson().fromJson(Files.readString(FILE), Marker[].class)));
        } catch (Exception e) {
            System.err.println("FeeCoords: could not load waypoints: " + e);
        }
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("feecoords", "markers"),
            (graphics, tick) -> draw(graphics));
    }

    private static String place(Minecraft mc) {
        return mc.getCurrentServer() == null ? "singleplayer" : mc.getCurrentServer().ip.toLowerCase();
    }

    public static String add(Minecraft mc, String wanted, int x, int y, int z, int dim) {
        String place = place(mc);
        String base = wanted.trim();
        String name = base;
        for (int n = base.isEmpty() ? 1 : 2; name.isEmpty() || taken(place, name); n++) {
            name = base.isEmpty() ? String.valueOf(n) : base + " " + n;
        }
        LIST.add(new Marker(place, name, x, y, z, dim));
        save();
        LunarWaypoints.queue(mc, name, x, y, z, dim); // copied into Lunar when the game next closes
        return "Waypoint " + name + " added";
    }

    public static String remove(Minecraft mc, String name) {
        boolean gone = LIST.removeIf(m -> m.place().equals(place(mc)) && (name == null || m.name().equals(name)));
        save();
        return gone ? "Removed from FeeCoords" : "No such waypoint";
    }

    private static boolean taken(String place, String name) {
        return LIST.stream().anyMatch(m -> m.place().equals(place) && m.name().equals(name));
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(LIST));
        } catch (Exception e) {
            System.err.println("FeeCoords: could not save waypoints: " + e);
        }
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        String dimension = mc.player.level().dimension().identifier().getPath();
        int dim = dimension.equals("the_nether") ? -1 : dimension.equals("the_end") ? 1 : 0;
        String place = place(mc);
        Vec3 eye = mc.player.getEyePosition();
        double yaw = Math.toRadians(mc.player.getYRot()), pitch = Math.toRadians(mc.player.getXRot());
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double scale = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);

        for (Marker m : LIST) {
            if (m.dim() != dim || !m.place().equals(place)) continue;
            Vec3 to = new Vec3(m.x() + 0.5, m.y() + 1, m.z() + 0.5).subtract(eye);
            double depth = to.dot(forward);
            if (depth < 0.1) continue; // behind you
            int x = (int) (g.guiWidth() / 2.0 + to.dot(right) / depth * scale);
            int y = (int) (g.guiHeight() / 2.0 - to.dot(up) / depth * scale);
            if (x < 0 || x > g.guiWidth() || y < 0 || y > g.guiHeight()) continue;
            g.fill(x - 3, y - 3, x + 3, y + 3, 0xFFFF4FD8);
            g.drawCenteredString(mc.font, m.name() + "  " + (int) to.length() + "m", x, y - 14, 0xFFFFFFFF);
        }
    }
}
