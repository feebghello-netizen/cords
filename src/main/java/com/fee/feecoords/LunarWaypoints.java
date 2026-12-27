package com.fee.feecoords;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public class LunarWaypoints {
    private static final Path FILE = Path.of(System.getProperty("user.home"),
        ".lunarclient", "settings", "game", "waypoints.json");
    private record Pending(String server, String name, int x, int y, int z, int dim) {}
    private static final List<Pending> PENDING = new ArrayList<>();

    /** dim: 0 overworld, -1 nether, 1 end. A blank name becomes the next free number. */
    public static synchronized String queue(Minecraft mc, String name, int x, int y, int z, int dim) {
        if (mc.getCurrentServer() == null) return "Waypoints work on servers only";
        if (!Files.exists(FILE)) return "Lunar waypoint file not found";
        // Lunar leaves the default port off its server names
        String server = "mp:" + mc.getCurrentServer().ip.toLowerCase().replaceFirst(":25565$", "");

        List<String> used = new ArrayList<>();
        try {
            JsonObject all = child(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(), "waypoints");
            for (String key : new String[] {server, server + ":25565"}) {
                if (!all.has(key)) continue;
                for (Map.Entry<String, JsonElement> e : child(all.getAsJsonObject(key), "").entrySet()) {
                    JsonElement n = e.getValue().getAsJsonObject().get("name");
                    used.add(n == null ? e.getKey() : n.getAsString());
                }
            }
        } catch (Exception e) {
            return "Could not read Lunar waypoints";
        }
        for (Pending p : PENDING) if (p.server().equals(server)) used.add(p.name());

        String base = name.trim();
        String result = base;
        for (int n = base.isEmpty() ? 1 : 2; result.isEmpty() || used.contains(result); n++) {
            result = base.isEmpty() ? String.valueOf(n) : base + " " + n;
        }
        PENDING.add(new Pending(server, result, x, y, z, dim));
        return "Waypoint " + result + " saved, in Lunar after you reopen the game";
    }

    public static synchronized void flush() {
        if (PENDING.isEmpty()) return;
        try {
            Files.copy(FILE, FILE.resolveSibling("waypoints.feecoords-backup.json"),
                StandardCopyOption.REPLACE_EXISTING);
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            JsonObject all = child(root, "waypoints");
            long now = System.currentTimeMillis();
            for (Pending p : PENDING) {
                JsonObject list = child(child(all, p.server()), "");
                // Move waypoints saved by older FeeCoords builds to the right server name
                String old = p.server() + ":25565";
                if (all.has(old)) {
                    for (Map.Entry<String, JsonElement> e : child(all.getAsJsonObject(old), "").entrySet()) {
                        list.add(e.getKey(), e.getValue());
                    }
                    all.remove(old);
                }
                String id = UUID.randomUUID().toString();
                JsonObject w = json("{'icon':'PI_MAP_PIN_SOLID','isLegacyWaypoint':false,"
                    + "'isSkyBlockWaypoint':false,'skyBlockLocation':'None','sortIndex':-1,'groupIndex':-1,"
                    + "'visible':true,'unremovable':false,'isDeathWaypoint':false,'type':'standard'}");
                w.addProperty("id", id);
                w.addProperty("name", p.name());
                w.addProperty("addedAtMs", now);
                w.add("location", json("{'x':" + p.x() + ".0,'y':" + p.y() + ".0,'z':" + p.z() + ".0}"));
                w.addProperty("dimension", p.dim());
                w.addProperty("dimensionKey", p.dim() == -1 ? "minecraft:the_nether"
                    : p.dim() == 1 ? "minecraft:the_end" : "minecraft:overworld");
                w.add("renderConfig", json("{'showBeam':true,'showText':true,'showDistance':true,"
                    + "'highlightBlock':true,'icon':'PI_MAP_PIN_SOLID','color':{'value':-1754827}}"));
                list.add(id, w);
            }
            Files.writeString(FILE, new Gson().toJson(root));
            PENDING.clear();
        } catch (Exception e) {
            System.err.println("FeeCoords: could not add Lunar waypoints: " + e);
        }
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    private static JsonObject child(JsonObject parent, String key) {
        if (!parent.has(key)) parent.add(key, new JsonObject());
        return parent.getAsJsonObject(key);
    }
}
