package com.fee.feecoords;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;

public class LunarWaypoints {
    private static final Path FILE = Path.of(System.getProperty("user.home"),
        ".lunarclient", "settings", "game", "waypoints.json");
    private record Pending(String id, String server, String name, int x, int y, int z, int dim) {}
    private static final List<Pending> PENDING = new ArrayList<>();
    // waypoint id -> what to do with it when the file is written
    private static final Set<String> HIDE = new HashSet<>(), SHOW = new HashSet<>(), DELETE = new HashSet<>();

    private static final Map<String, Row> EDITS = new HashMap<>();

    public static synchronized void edit(String id, String name, int x, int y, int z, int dim) {
        for (int i = 0; i < PENDING.size(); i++) {
            Pending p = PENDING.get(i);
            if (p.id().equals(id)) {
                PENDING.set(i, new Pending(id, p.server(), name, x, y, z, dim));
                return;
            }
        }
        EDITS.put(id, new Row(id, name, x, y, z, dim, true, false));
    }

    public static final Map<String, String> SERVER_OF = new HashMap<>();

    public record Row(String id, String name, int x, int y, int z, int dim, boolean visible, boolean fresh) {}

    private static String server(Minecraft mc) {
        return "mp:" + mc.getCurrentServer().ip.toLowerCase().replaceFirst(":25565$", "");
    }

    /** Lunar's waypoints for this server, plus the ones added since the game started. */
    public static synchronized List<Row> list(Minecraft mc) {
        List<Row> rows = new ArrayList<>();
        // On a server: that server only. Title screen or singleplayer: every server.
        String server = mc.getCurrentServer() == null ? null : server(mc);
        try {
            JsonObject all = child(JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(), "waypoints");
            for (Map.Entry<String, JsonElement> s : all.entrySet()) {
                if (server != null && !s.getKey().equals(server) && !s.getKey().equals(server + ":25565")) continue;
                // Includes custom server worlds, which Lunar keeps in separate maps
                for (Map.Entry<String, JsonElement> world : s.getValue().getAsJsonObject().entrySet())
                for (Map.Entry<String, JsonElement> e : world.getValue().getAsJsonObject().entrySet()) {
                    String id = e.getKey();
                    SERVER_OF.put(id, s.getKey().substring(s.getKey().indexOf(':') + 1));
                    if (DELETE.contains(id)) continue;
                    JsonObject w = e.getValue().getAsJsonObject();
                    JsonObject at = w.getAsJsonObject("location");
                    boolean visible = SHOW.contains(id) || !HIDE.contains(id) && w.get("visible").getAsBoolean();
                    Row changed = EDITS.get(id);
                    if (changed != null) {
                        rows.add(new Row(id, changed.name(), changed.x(), changed.y(), changed.z(), changed.dim(), visible, false));
                        continue;
                    }
                    rows.add(new Row(id, w.has("name") ? w.get("name").getAsString() : id,
                        at.get("x").getAsInt(), at.get("y").getAsInt(), at.get("z").getAsInt(),
                        w.get("dimension").getAsInt(), visible, false));
                }
            }
        } catch (Exception e) {
            System.err.println("FeeCoords: could not read Lunar waypoints: " + e);
        }
        rows.addAll(fresh(mc));
        return rows;
    }

    /** Added this session, so Lunar is not drawing them yet. */
    public static synchronized List<Row> fresh(Minecraft mc) {
        List<Row> rows = new ArrayList<>();
        if (mc.getCurrentServer() == null) return rows;
        for (Pending p : PENDING) {
            if (p.server().equals(server(mc))) {
                rows.add(new Row(p.id(), p.name(), p.x(), p.y(), p.z(), p.dim(), !HIDE.contains(p.id()), true));
            }
        }
        return rows;
    }

    public static synchronized void setVisible(String id, boolean visible) {
        (visible ? SHOW : HIDE).add(id);
        (visible ? HIDE : SHOW).remove(id);
    }

    public static synchronized void delete(String id) {
        if (!PENDING.removeIf(p -> p.id().equals(id))) DELETE.add(id);
    }

    /** dim: 0 overworld, -1 nether, 1 end. A blank name becomes the next free number. */
    public static synchronized String queue(Minecraft mc, String name, int x, int y, int z, int dim) {
        if (mc.getCurrentServer() == null) return "Waypoints work on servers only";
        if (!Files.exists(FILE)) return "Lunar waypoint file not found";
        // Lunar leaves the default port off its server names
        String server = server(mc);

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
        PENDING.add(new Pending(UUID.randomUUID().toString(), server, result, x, y, z, dim));
        return "Waypoint " + result + " added (moves into Lunar after a restart)";
    }

    public static synchronized void flush() {
        if (PENDING.isEmpty() && HIDE.isEmpty() && SHOW.isEmpty() && DELETE.isEmpty() && EDITS.isEmpty()) return;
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
                String id = p.id();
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
                // Marker settings carry over to the Lunar waypoint
                var c = FeeCoords.config;
                JsonObject style = json("{'icon':'PI_MAP_PIN_SOLID','color':{}}");
                style.addProperty("showBeam", c.beam);
                style.addProperty("showText", c.showName);
                style.addProperty("showDistance", c.showDistance);
                style.addProperty("highlightBlock", c.highlight);
                style.getAsJsonObject("color").addProperty("value",
                    0xFF000000 | ConfigScreen.COLORS[Math.floorMod(c.markerColor, ConfigScreen.COLORS.length)]);
                w.add("renderConfig", style);
                list.add(id, w);
            }
            for (Map.Entry<String, JsonElement> serverEntry : all.entrySet()) {
                for (Map.Entry<String, JsonElement> world : serverEntry.getValue().getAsJsonObject().entrySet()) {
                JsonObject list = world.getValue().getAsJsonObject();
                for (String id : DELETE) list.remove(id);
                for (Row r : EDITS.values()) {
                    if (!list.has(r.id())) continue;
                    JsonObject w = list.getAsJsonObject(r.id());
                    w.addProperty("name", r.name());
                    w.add("location", json("{'x':" + r.x() + ".0,'y':" + r.y() + ".0,'z':" + r.z() + ".0}"));
                    // Leave custom server worlds alone unless the dimension was really changed
                    if (w.get("dimension").getAsInt() != r.dim()) {
                        w.addProperty("dimension", r.dim());
                        w.addProperty("dimensionKey", r.dim() == -1 ? "minecraft:the_nether"
                            : r.dim() == 1 ? "minecraft:the_end" : "minecraft:overworld");
                    }
                }
                for (String id : HIDE) if (list.has(id)) list.getAsJsonObject(id).addProperty("visible", false);
                for (String id : SHOW) if (list.has(id)) list.getAsJsonObject(id).addProperty("visible", true);
            }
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
