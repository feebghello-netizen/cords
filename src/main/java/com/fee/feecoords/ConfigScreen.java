package com.fee.feecoords;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings pages laid out like a shader settings screen. */
public class ConfigScreen extends Screen {
    static final int[] COLORS = {0xE53935, 0x202020, 0x55FF55, 0xFFFFFF, 0x55FFFF, 0xFFAA00, 0xFF55FF};
    static final int[] RANGES = {0, 500, 1000, 5000};
    private static final String[] COLOR_NAMES = {"Red", "Black", "Green", "White", "Aqua", "Gold", "Pink"};
    private static final int GOLD = 0xFFFFD54A, GREEN = 0xFF55FF55, AQUA = 0xFF55FFFF;
    private enum Page { MAIN, MARKERS, WAYPOINTS, MESSAGES, COMMANDS, BUTTONS, DEATH, WHISPER, CONVERT }
    private final Screen parent;
    private final Page page;
    private int count, top;

    public ConfigScreen(Screen parent) {
        this(parent, Page.MAIN, "FeeCoords Settings");
    }

    private ConfigScreen(Screen parent, Page page, String title) {
        super(Component.literal(title));
        this.parent = parent;
        this.page = page;
    }

    @Override
    protected void init() {
        count = 0;
        top = 34;
        var c = FeeCoords.config;
        boolean inGame = minecraft.player != null;
        switch (page) {
            case MAIN -> {
                // Most important, so it sits alone at the top in gold
                addRenderableWidget(new NeonButton(width / 2 - 100, 32, 200, 24, "\u2605 Trusted Players \u2605",
                    GOLD, () -> minecraft.setScreen(new SettingsScreen(this))));
                top = 64;
                option("Waypoints...", GREEN, () -> minecraft.setScreen(new WaypointsScreen(this)));
                option("Convert Coords...", AQUA, () -> open(Page.CONVERT, "Converter"));
                option("Marker Settings...", 0, () -> open(Page.MARKERS, "Marker Settings"));
                option("Waypoint Settings...", 0, () -> open(Page.WAYPOINTS, "Waypoint Settings"));
                option("Chat Messages...", 0, () -> open(Page.MESSAGES, "Chat Messages"));
                option("Chat [+] Button...", 0, () -> open(Page.BUTTONS, "Chat Button"));
                option("Death Settings...", 0, () -> open(Page.DEATH, "Death Settings"));
                option("Whisper Settings...", 0, () -> open(Page.WHISPER, "Whisper Settings"));
                option("Key Binds...", 0, () -> minecraft.setScreen(new KeysScreen(this)));
                option("Commands (/wp)...", 0, () -> open(Page.COMMANDS, "Commands"));
            }
            case MARKERS -> {
                int color = Math.floorMod(c.markerColor, COLORS.length);
                option("New Markers: " + onOff(!Markers.hidden), 0, () -> toggle(() -> Markers.hidden = !Markers.hidden));
                option("Color: " + COLOR_NAMES[color], 0, () -> toggle(() -> c.markerColor = (color + 1) % COLORS.length));
                option("Name: " + onOff(c.showName), 0, () -> toggle(() -> c.showName = !c.showName));
                option("Distance: " + onOff(c.showDistance), 0, () -> toggle(() -> c.showDistance = !c.showDistance));
                option("Highlight Block: " + onOff(c.highlight), 0, () -> toggle(() -> c.highlight = !c.highlight));
                option("Beam: " + onOff(c.beam), 0, () -> toggle(() -> c.beam = !c.beam));
                option("Size: " + new String[] {"Small", "Medium", "Large"}[Math.floorMod(c.markerSize, 3)], 0,
                    () -> toggle(() -> c.markerSize = (c.markerSize + 1) % 3));
                option("Opacity: " + (4 - Math.floorMod(c.opacity, 4)) * 25 + "%", 0,
                    () -> toggle(() -> c.opacity = (c.opacity + 1) % 4));
                int range = RANGES[Math.floorMod(c.maxRange, RANGES.length)];
                option("Max Range: " + (range == 0 ? "Unlimited" : range + "m"), 0,
                    () -> toggle(() -> c.maxRange = (c.maxRange + 1) % RANGES.length));
                option("Text Background: " + onOff(c.textBackground), 0,
                    () -> toggle(() -> c.textBackground = !c.textBackground));
                option("Edge Arrows: " + onOff(c.edgeArrows), 0, () -> toggle(() -> c.edgeArrows = !c.edgeArrows));
            }
            case WAYPOINTS -> {
                option("Add Here...", GREEN, () -> {
                    var pos = minecraft.player.blockPosition();
                    minecraft.setScreen(new AddWaypointScreen(pos.getX(), pos.getY(), pos.getZ()));
                }).active = inGame;
                option("Hide All", 0, () -> setAll(false)).active = inGame;
                option("Show All", 0, () -> setAll(true)).active = inGame;
            }
            case MESSAGES -> {
                option("Random Messages: " + onOff(c.randomLines), 0, () -> toggle(() -> c.randomLines = !c.randomLines));
                option("Fake Coords: " + onOff(c.fakeCoords), c.fakeCoords ? GOLD : 0,
                    () -> toggle(() -> c.fakeCoords = !c.fakeCoords));
                option("Edit Messages...", 0, () -> minecraft.setScreen(new LinesScreen(this)));
                option("Nether/OW Coords: " + onOff(c.otherCoords), 0, () -> toggle(() -> c.otherCoords = !c.otherCoords));
            }
            case COMMANDS -> { }
            case BUTTONS -> {
                String[] names = {"Green", "Aqua", "Gold", "Red", "White"};
                int color = Math.floorMod(c.buttonColor, names.length);
                option("[+] Button: " + onOff(c.chatButtons), 0, () -> toggle(() -> c.chatButtons = !c.chatButtons));
                option("Two-Number Coords: " + onOff(c.twoNumbers), 0, () -> toggle(() -> c.twoNumbers = !c.twoNumbers));
                option("Button Color: " + names[color], 0, () -> toggle(() -> c.buttonColor = (color + 1) % names.length));
            }
            case DEATH -> {
                option("Death Prompt: " + onOff(c.deathPrompt), 0, () -> toggle(() -> c.deathPrompt = !c.deathPrompt));
                option("Death Coords: " + onOff(c.deathChat), 0, () -> toggle(() -> c.deathChat = !c.deathChat));
                option("Auto Save: " + onOff(c.autoDeath), 0, () -> toggle(() -> c.autoDeath = !c.autoDeath));
            }
            case WHISPER -> {
                option("Delay: " + (1 + Math.floorMod(c.whisperDelay, 3)) + "s", 0,
                    () -> toggle(() -> c.whisperDelay = (c.whisperDelay + 1) % 3));
                option("Goofy Lines: " + onOff(c.whisperLines), 0, () -> toggle(() -> c.whisperLines = !c.whisperLines));
                option("Confirm Everyone: " + onOff(c.confirmEveryone), 0,
                    () -> toggle(() -> c.confirmEveryone = !c.confirmEveryone));
            }
            case CONVERT -> {
                option("Open Converter...", AQUA, () -> minecraft.setScreen(new ConvertScreen(this))).active = inGame;
                option("Auto Copy: " + onOff(c.autoCopy), 0, () -> toggle(() -> c.autoCopy = !c.autoCopy));
                option("Copy As: " + (c.commaCopy ? "1, 2, 3" : "1 2 3"), 0, () -> toggle(() -> c.commaCopy = !c.commaCopy));
            }
        }
        addRenderableWidget(new NeonButton(width / 2 - 100, height - 27, 200, 20, "Done", 0, this::onClose));
    }

    private void open(Page next, String title) {
        minecraft.setScreen(new ConfigScreen(this, next, title));
    }

    private NeonButton option(String label, int color, Runnable action) {
        NeonButton button = addRenderableWidget(new NeonButton(width / 2 - 155 + (count % 2) * 160,
            top + (count / 2) * 24, 150, 20, label, color, action));
        count++;
        return button;
    }

    private void toggle(Runnable change) {
        change.run();
        FeeCoords.save();
        rebuildWidgets();
    }

    private void setAll(boolean visible) {
        for (var row : LunarWaypoints.list(minecraft)) LunarWaypoints.setVisible(row.id(), visible);
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 0, height);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        if (page == Page.COMMANDS) {
            String[] lines = {"/wp <x> <z>  -  your dimension", "/wpow <x> <z>  -  always Overworld",
                "/wpn <x> <z>  -  Overworld to Nether", "/wpo <x> <z>  -  Nether to Overworld",
                "Saves at your current height"};
            for (int i = 0; i < lines.length; i++) {
                g.drawCenteredString(font, lines[i], width / 2, 48 + i * 16, i < 4 ? GREEN : 0xFFAAAAAA);
            }
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
