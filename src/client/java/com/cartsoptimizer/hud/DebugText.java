package com.cartsoptimizer.hud;

import com.cartsoptimizer.ModState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

// One line, top-left, only when debug is on (F8 or /cartsopt debug).
public final class DebugText {

    private DebugText() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        var mod = ModState.get();
        if (mc.player == null || mc.level == null || !mod.settings().debug) {
            return;
        }
        var s = mod.settings();
        String line = "[cartsopt] " + (s.explodeCleanup ? "on" : "off")
                + "  early " + mod.earlyTicks() + "t"
                + "  ping " + mod.pingMs() + "ms"
                + "  cleared " + mod.stats().cleanups;

        g.drawString(mc.font, line, 4, 4, s.explodeCleanup ? 0xFF55DD77 : 0xFFAAAAAA, true);
    }
}
