package com.cartsoptimizer;

import com.cartsoptimizer.config.CartSettings;
import com.cartsoptimizer.hud.FuseHud;
import com.cartsoptimizer.render.PlacementPreview;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

// Wires the mod together. Only input is /cartsopt <thing> to flip one setting.
public class CartsOptimizerClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModState.init();
        command();

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("cartsoptimizer", "fuse"), FuseHud::render);

        WorldRenderEvents.AFTER_ENTITIES.register(PlacementPreview::render);
    }

    // /cartsopt <thing> flips one client-only setting and reports it in chat.
    private static void command() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("cartsopt");
            root.executes(ctx -> status(ctx.getSource()));
            root.then(node("cleanup"));
            root.then(node("fastplace"));
            root.then(node("preview"));
            root.then(node("hitbox"));
            root.then(node("fuse"));
            root.then(node("dropbox"));
            root.then(node("range"));
            dispatcher.register(root);
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> node(String name) {
        return ClientCommandManager.literal(name).executes(ctx -> flip(ctx.getSource(), name));
    }

    private static int status(FabricClientCommandSource src) {
        CartSettings s = ModState.get().settings();
        src.sendFeedback(Component.literal(
                "cartsopt cleanup=" + s.explodeCleanup
                        + " preview=" + s.placementPreview
                        + " fastplace=" + s.fastPlace
                        + " hitbox=" + s.hitbox
                        + " fuse=" + s.fuseHud
                        + " dropbox=" + s.dropBox
                        + " range=" + s.hitboxRange));
        return 1;
    }

    private static int flip(FabricClientCommandSource src, String what) {
        CartSettings s = ModState.get().settings();
        boolean state;
        if (what.equals("range")) {
            s.hitboxRange = nextRange(s.hitboxRange);
            s.save();
            src.sendFeedback(Component.literal("cartsopt range " + s.hitboxRange));
            return 1;
        }
        switch (what) {
            case "cleanup" -> state = s.explodeCleanup = !s.explodeCleanup;
            case "fastplace" -> state = s.fastPlace = !s.fastPlace;
            case "preview" -> state = s.placementPreview = !s.placementPreview;
            case "hitbox" -> state = s.hitbox = !s.hitbox;
            case "fuse" -> state = s.fuseHud = !s.fuseHud;
            case "dropbox" -> state = s.dropBox = !s.dropBox;
            default -> state = false;
        }
        s.save();
        src.sendFeedback(Component.literal("cartsopt " + what + " " + (state ? "on" : "off")));
        return 1;
    }

    private static int nextRange(int current) {
        int[] ranges = CartSettings.HITBOX_RANGES;
        for (int i = 0; i < ranges.length; i++) {
            if (ranges[i] == current) {
                return ranges[(i + 1) % ranges.length];
            }
        }
        return ranges[0];
    }

}
