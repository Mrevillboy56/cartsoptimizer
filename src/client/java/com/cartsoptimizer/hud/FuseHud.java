package com.cartsoptimizer.hud;

import com.cartsoptimizer.ModState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;

import java.util.List;
import java.util.Locale;

// Top center readout for the closest primed cart. It scans once per game tick and caches
// the result so the render loop never walks the world every frame.
public final class FuseHud {

    private static long cachedTick = Long.MIN_VALUE;
    private static MinecartTNT nearest;
    private static int count;
    private static double distSq;

    private FuseHud() {
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (!ModState.get().settings().fuseHud) {
            return;
        }
        update(mc);
        if (nearest == null) {
            return;
        }
        draw(g, mc, mc.getWindow().getGuiScaledWidth());
    }

    private static void update(Minecraft mc) {
        long tick = mc.level.getGameTime();
        if (tick == cachedTick) {
            return;
        }
        cachedTick = tick;
        List<MinecartTNT> carts = mc.level.getEntitiesOfClass(MinecartTNT.class,
                mc.player.getBoundingBox().inflate(24.0));
        nearest = null;
        count = 0;
        double best = Double.MAX_VALUE;
        for (MinecartTNT cart : carts) {
            if (!cart.isPrimed()) {
                continue;
            }
            count++;
            double d = cart.distanceToSqr(mc.player);
            if (d < best) {
                best = d;
                nearest = cart;
            }
        }
        distSq = best;
    }

    private static void draw(GuiGraphics g, Minecraft mc, int sw) {
        int fuse = nearest.getFuse();
        String txt = String.format(Locale.ROOT, "%.1fs", fuse / 20.0);
        int color = fuse <= 20 ? 0xFFFF4433 : (fuse <= 40 ? 0xFFFFAA33 : 0xFFFFE23A);

        int barW = 120;
        int x = (sw - barW) / 2;
        int y = 42;
        int fillW = (int) (barW * Math.min(1f, fuse / 80f));

        g.drawCenteredString(mc.font, txt, sw / 2, y - 12, color);
        g.fill(x, y, x + fillW, y + 4, color);

        if (count > 1) {
            g.drawString(mc.font, "x" + count, x + barW + 6, y - 4, 0xFFFFFFFF);
        }
        g.drawString(mc.font, Math.round(Math.sqrt(distSq)) + "m", x - 22, y - 4, 0xFFAAAAAA);
    }
}
