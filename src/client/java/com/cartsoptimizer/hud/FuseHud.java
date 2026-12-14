package com.cartsoptimizer.hud;

import com.cartsoptimizer.ModState;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import java.util.List;

// Exact countdown to the nearest primed TNT cart you can see in range. It reads the
// cart's real fuse, so the number is the actual ticks left, not a guess. Turns amber
// then red as it runs out, the same way the anchor and crystal helpers colour their
// counters.
public final class FuseHud {

    private static List<MinecartTNT> cachedCarts = List.of();
    private static MinecartTNT cachedNearest;
    private static long cachedTick = Long.MIN_VALUE;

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

        long gameTick = mc.level.getGameTime();
        if (cachedTick != gameTick) {
            cachedTick = gameTick;
            cachedCarts = List.copyOf(mc.level.getEntitiesOfClass(MinecartTNT.class,
                    mc.player.getBoundingBox().inflate(24.0)));
            cachedNearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (MinecartTNT cart : cachedCarts) {
                if (!cart.isPrimed()) {
                    continue;
                }
                double distance = cart.distanceToSqr(mc.player);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    cachedNearest = cart;
                }
            }
        }

        MinecartTNT nearest = cachedNearest;
        if (nearest == null) {
            return;
        }

        int fuse = nearest.getFuse();
        String txt = String.format(Locale.ROOT, "TNT %.1fs", fuse / 20.0);
        int color = fuse <= 20 ? 0xFFFF4433 : (fuse <= 40 ? 0xFFFFAA33 : 0xFFFFE23A);

        int w = mc.font.width(txt);
        int sw = mc.getWindow().getGuiScaledWidth();
        g.drawString(mc.font, txt, (sw - w) / 2, 42, color, true);
    }
}
