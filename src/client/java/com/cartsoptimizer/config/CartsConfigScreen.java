package com.cartsoptimizer.config;

import com.cartsoptimizer.ModState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// The screen Mod Menu opens. Every setting is saved the moment you tap it, so there is
// no separate "apply" to forget about.
public final class CartsConfigScreen extends Screen {

    private final Screen parent;

    public CartsConfigScreen(Screen parent) {
        super(Component.literal("CartsOptimizer"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 54;

        addRenderableWidget(Button.builder(cleanupLabel(), b -> {
            CartSettings s = ModState.get().settings();
            s.explodeCleanup = !s.explodeCleanup;
            s.save();
            b.setMessage(cleanupLabel());
        }).bounds(cx - 110, top, 220, 20).build());

        addRenderableWidget(Button.builder(earlyLabel(), b -> {
            CartSettings s = ModState.get().settings();
            s.earlyTicksCap = (s.earlyTicksCap + 1) % 11;
            s.save();
            b.setMessage(earlyLabel());
        }).bounds(cx - 110, top + 24, 220, 20).build());

        addRenderableWidget(Button.builder(previewLabel(), b -> {
            CartSettings s = ModState.get().settings();
            s.placementPreview = !s.placementPreview;
            s.save();
            b.setMessage(previewLabel());
        }).bounds(cx - 110, top + 48, 220, 20).build());

        addRenderableWidget(Button.builder(fuseLabel(), b -> {
            CartSettings s = ModState.get().settings();
            s.fuseHud = !s.fuseHud;
            s.save();
            b.setMessage(fuseLabel());
        }).bounds(cx - 110, top + 72, 220, 20).build());

        addRenderableWidget(Button.builder(hitboxLabel(), b -> {
            CartSettings s = ModState.get().settings();
            s.hitbox = !s.hitbox;
            s.save();
            b.setMessage(hitboxLabel());
        }).bounds(cx - 110, top + 96, 220, 20).build());

        addRenderableWidget(Button.builder(rangeLabel(), b -> {
            CartSettings s = ModState.get().settings();
            s.hitboxRange = CartSettings.nextHitboxRange(s.hitboxRange);
            s.save();
            b.setMessage(rangeLabel());
        }).bounds(cx - 110, top + 120, 220, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx - 110, top + 152, 220, 20).build());
    }

    private static Component cleanupLabel() {
        boolean on = ModState.get().settings().explodeCleanup;
        return Component.literal("Dead-cart cleanup: " + (on ? "ON" : "OFF"));
    }

    private static Component earlyLabel() {
        return Component.literal("Early clear: " + ModState.get().settings().earlyTicksCap + " ticks");
    }

    private static Component previewLabel() {
        boolean on = ModState.get().settings().placementPreview;
        return Component.literal("Rail placement box: " + (on ? "ON" : "OFF"));
    }

    private static Component fuseLabel() {
        boolean on = ModState.get().settings().fuseHud;
        return Component.literal("Fuse countdown: " + (on ? "ON" : "OFF"));
    }

    private static Component hitboxLabel() {
        boolean on = ModState.get().settings().hitbox;
        return Component.literal("Minecart hitbox outlines: " + (on ? "ON" : "OFF"));
    }

    private static Component rangeLabel() {
        return Component.literal("Hitbox range: " + ModState.get().settings().hitboxRange + " blocks");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // The framework already drew the background before this runs; just draw our own
        // text on top of the widgets.
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 78, 0xFFFFFF);
        g.drawCenteredString(this.font,
                Component.literal("The rail survives the blast; this just clears the dead cart sooner."),
                this.width / 2, this.height / 2 + 66, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}
