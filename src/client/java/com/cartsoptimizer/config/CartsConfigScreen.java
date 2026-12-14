package com.cartsoptimizer.config;

import com.cartsoptimizer.ModState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

// Clean config screen. Four toggles, Done below. Nothing covers anything.
public final class CartsConfigScreen extends Screen {

    private final Screen parent;

    public CartsConfigScreen(Screen parent) {
        super(Component.literal("CartsOptimizer"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int colW = Math.min(220, (this.width - 40) / 2);
        int leftX = cx - colW - 4;
        int rightX = cx + 4;
        int top = this.height / 2 - 60;
        int step = 26;

        // Left column
        button(leftX, top + step * 0, colW, this::cleanupLabel,
                () -> ModState.get().settings().explodeCleanup ^= true);
        button(leftX, top + step * 1, colW, this::previewLabel,
                () -> ModState.get().settings().placementPreview ^= true);

        // Right column
        button(rightX, top + step * 0, colW, this::hitboxLabel,
                () -> ModState.get().settings().hitbox ^= true);
        button(rightX, top + step * 1, colW, this::dropBoxLabel,
                () -> ModState.get().settings().dropBox ^= true);

        int doneW = colW * 2 + 8;
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx - doneW / 2, top + step * 2 + 16, doneW, 20).build());
    }

    private void button(int x, int y, int w, Supplier<Component> label, Runnable action) {
        addRenderableWidget(Button.builder(label.get(), b -> {
            action.run();
            ModState.get().settings().save();
            b.setMessage(label.get());
        }).bounds(x, y, w, 20).build());
    }

    private Component cleanupLabel() {
        return Component.literal("Dead-cart cleanup: " + onOff(ModState.get().settings().explodeCleanup));
    }

    private Component previewLabel() {
        return Component.literal("Placement ghost: " + onOff(ModState.get().settings().placementPreview));
    }

    private Component hitboxLabel() {
        return Component.literal("Cart boxes: " + onOff(ModState.get().settings().hitbox));
    }

    private Component dropBoxLabel() {
        return Component.literal("Dropped-cart box: " + onOff(ModState.get().settings().dropBox));
    }

    private static String onOff(boolean b) {
        return b ? "ON" : "OFF";
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 96, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}
