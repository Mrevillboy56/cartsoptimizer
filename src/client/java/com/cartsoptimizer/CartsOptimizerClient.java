package com.cartsoptimizer;

import com.cartsoptimizer.config.CartSettings;
import com.cartsoptimizer.hud.DebugText;
import com.cartsoptimizer.hud.FuseHud;
import com.cartsoptimizer.render.PlacementPreview;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

// Entry point. The cleanup happens in MinecartTNTMixin, the box in PlacementPreview and
// the countdown in FuseHud; here we wire the keys, the /cartsopt command and the HUD.
public class CartsOptimizerClient implements ClientModInitializer {

    private static KeyMapping keyToggle, keyDebug, keyPreview, keyHitbox;

    @Override
    public void onInitializeClient() {
        ModState.init();
        keybinds();
        command();

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("cartsoptimizer", "debug"), DebugText::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("cartsoptimizer", "fuse"), FuseHud::render);

        WorldRenderEvents.AFTER_ENTITIES.register(PlacementPreview::render);
    }

    private static void keybinds() {
        var cat = KeyMapping.Category.GAMEPLAY;
        keyToggle = bind("toggle", GLFW.GLFW_KEY_F9, cat);
        keyDebug = bind("debug", GLFW.GLFW_KEY_F8, cat);
        keyPreview = bind("preview", GLFW.GLFW_KEY_F7, cat);
        keyHitbox = bind("hitbox", GLFW.GLFW_KEY_F6, cat);
    }

    private static KeyMapping bind(String id, int code, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.cartsoptimizer." + id, InputConstants.Type.KEYSYM, code, cat));
    }

    // /cartsopt for anyone who would rather type than bind a key. Touches nothing on the
    // server.
    private static void command() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("cartsopt")
                        .executes(ctx -> setOn(ctx.getSource(), !ModState.get().settings().explodeCleanup))
                        .then(ClientCommandManager.literal("on")
                                .executes(ctx -> setOn(ctx.getSource(), true)))
                        .then(ClientCommandManager.literal("off")
                                .executes(ctx -> setOn(ctx.getSource(), false)))
                        .then(ClientCommandManager.literal("preview").executes(ctx -> {
                            CartSettings s = ModState.get().settings();
                            s.placementPreview = !s.placementPreview;
                            s.save();
                            ctx.getSource().sendFeedback(Component.literal("cartsopt preview " + (s.placementPreview ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("hud").executes(ctx -> {
                            CartSettings s = ModState.get().settings();
                            s.fuseHud = !s.fuseHud;
                            s.save();
                            ctx.getSource().sendFeedback(Component.literal("cartsopt hud " + (s.fuseHud ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("debug").executes(ctx -> {
                            CartSettings s = ModState.get().settings();
                            s.debug = !s.debug;
                            s.save();
                            ctx.getSource().sendFeedback(Component.literal("cartsopt debug " + (s.debug ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("hitbox").executes(ctx -> {
                            CartSettings s = ModState.get().settings();
                            s.hitbox = !s.hitbox;
                            s.save();
                            ctx.getSource().sendFeedback(Component.literal("cartsopt hitbox " + (s.hitbox ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("range").executes(ctx -> {
                            CartSettings s = ModState.get().settings();
                            s.hitboxRange = CartSettings.nextHitboxRange(s.hitboxRange);
                            s.save();
                            ctx.getSource().sendFeedback(Component.literal("cartsopt range " + s.hitboxRange));
                            return 1;
                        }))));
    }

    private static int setOn(FabricClientCommandSource src, boolean on) {
        CartSettings s = ModState.get().settings();
        s.explodeCleanup = on;
        s.save();
        src.sendFeedback(Component.literal("cartsopt " + (on ? "on" : "off")));
        return 1;
    }

    private void tick(Minecraft mc) {
        CartSettings s = ModState.get().settings();
        boolean dirty = false;
        while (keyToggle.consumeClick()) {
            s.explodeCleanup = !s.explodeCleanup;
            dirty = true;
        }
        while (keyDebug.consumeClick()) {
            s.debug = !s.debug;
            dirty = true;
        }
        while (keyPreview.consumeClick()) {
            s.placementPreview = !s.placementPreview;
            dirty = true;
        }
        while (keyHitbox.consumeClick()) {
            s.hitbox = !s.hitbox;
            dirty = true;
        }
        if (dirty) {
            s.save();
        }
    }
}
