package com.fee.feecoords;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Only FeeCoords' own keys. Click one, then press the new key. */
public class KeysScreen extends Screen {
    private final Screen parent;
    private KeyMapping waiting;

    public KeysScreen(Screen parent) {
        super(Component.literal("FeeCoords Keys"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        for (int i = 0; i < FeeCoords.KEYS.size(); i++) {
            KeyMapping key = FeeCoords.KEYS.get(i);
            String value = key == waiting ? "> press a key <" : key.getTranslatedKeyMessage().getString();
            addRenderableWidget(new NeonButton(width / 2 - 155, 30 + i * 21, 310, 20,
                Component.translatable(key.getName()).getString() + ": " + value,
                key == waiting ? 0xFFFFD54A : 0, () -> {
                    waiting = key;
                    rebuildWidgets();
                }));
        }
        addRenderableWidget(new NeonButton(width / 2 - 100, height - 25, 200, 20, "Done", 0, this::onClose));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting == null) return super.keyPressed(event);
        // Escape clears the binding, like vanilla
        waiting.setKey(event.isEscape() ? InputConstants.UNKNOWN : InputConstants.getKey(event));
        waiting = null;
        KeyMapping.resetMapping();
        minecraft.options.save();
        rebuildWidgets();
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.card(g, width, height, 0, height);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
