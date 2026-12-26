package com.fee.feecoords;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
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
        String ip = mc.getCurrentServer().ip.toLowerCase();
        if (!ip.contains(":")) ip += ":25565";

        List<String> used = new ArrayList<>();
        try {
            JsonObject all = child(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(), "waypoints");
            for (String key : new String[] {ip, ip.replaceFirst(":25565$", "")}) {
                if (all.has("mp:" + key)) used.addAll(child(all.getAsJsonObject("mp:" + key), "").keySet());
            }
        } catch (Exception e) {
            return "Could not read Lunar waypoints";
        }
        for (Pending p : PENDING) if (p.server().equals("mp:" + ip)) used.add(p.name());

        String base = name.trim();
        String result = base;
        for (int n = base.isEmpty() ? 1 : 2; result.isEmpty() || used.contains(result); n++) {
            result = base.isEmpty() ? String.valueOf(n) : base + " " + n;
        }
        PENDING.add(new Pending("mp:" + ip, result, x, y, z, dim));
        return "Waypoint " + result + " saved, shows after you restart";
    }

    public static synchronized void flush() {
        if (PENDING.isEmpty()) return;
        try {
            Files.copy(FILE, FILE.resolveSibling("waypoints.feecoords-backup.json"),
                StandardCopyOption.REPLACE_EXISTING);
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            JsonObject groups = child(root, "groups");
            JsonObject all = child(root, "waypoints");
            long now = System.currentTimeMillis();
            for (Pending p : PENDING) {
                // Use Lunar's own key for this server if it has one without the port
                String server = p.server();
                String bare = server.replaceFirst(":25565$", "");
                if (!all.has(server) && all.has(bare)) server = bare;
                String id = "feecoords-" + server;
                if (!groups.has(id)) {
                    JsonObject g = json("{'name':'FeeCoords','visible':true,'sortIndex':100,'isDefault':false,"
                        + "'renderOptionsOverrideMembers':false}");
                    g.addProperty("id", id);
                    g.addProperty("server", server);
                    g.addProperty("addedAtMs", now);
                    g.add("renderConfig", style());
                    groups.add(id, g);
                }
                JsonObject w = json("{'icon':'PI_MAP_PIN_SOLID','isDeathWaypoint':false,'visible':true,"
                    + "'isSkyBlockWaypoint':false,'skyBlockLocation':'None','sortIndex':-1}");
                w.add("location", json("{'x':" + p.x() + ",'y':" + p.y() + ",'z':" + p.z() + "}"));
                w.addProperty("addedAtMs", now);
                w.addProperty("dimension", p.dim());
                w.addProperty("dimensionKey", p.dim() == -1 ? "minecraft:the_nether"
                    : p.dim() == 1 ? "minecraft:the_end" : "minecraft:overworld");
                w.addProperty("groupId", id);
                w.add("renderConfig", style());
                child(child(all, server), "").add(p.name(), w);
            }
            Files.writeString(FILE, new Gson().toJson(root));
            PENDING.clear();
        } catch (Exception e) {
            System.err.println("FeeCoords: could not add Lunar waypoints: " + e);
        }
    }

    private static JsonObject style() {
        return json("{'showBeam':true,'showText':true,'showDistance':true,'highlightBlock':true,"
            + "'icon':'PI_MAP_PIN_SOLID','color':{'value':-1}}");
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    private static JsonObject child(JsonObject parent, String key) {
        if (!parent.has(key)) parent.add(key, new JsonObject());
        return parent.getAsJsonObject(key);
    }
}
