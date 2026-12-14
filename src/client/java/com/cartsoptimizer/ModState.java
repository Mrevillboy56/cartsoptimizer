package com.cartsoptimizer;

import com.cartsoptimizer.config.CartSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

// Everything the mod needs at runtime, built once and shared.
public final class ModState {

    private static ModState inst;

    private final CartSettings settings;
    private int smoothedPing = -1;
    private long lastPingSampleTick = Long.MIN_VALUE;

    private ModState() {
        settings = CartSettings.load();
    }

    public static ModState get() {
        if (inst == null) {
            inst = new ModState();
        }
        return inst;
    }

    public static void init() {
        get();
    }

    public CartSettings settings() {
        return settings;
    }

    // How many ticks before the bang we stop showing the dead cart. A small fixed lead so
    // the dead cart is gone by the time the click reaches the rail.
    public int earlyTicks() {
        int ping = pingMs();
        int byPing = ping <= 0 ? 0 : (ping + 99) / 100 + 1;
        return Math.min(settings.earlyTicksCap, Math.max(0, byPing));
    }

    public int pingMs() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            return 0;
        }
        long tick = mc.level == null ? Long.MIN_VALUE : mc.level.getGameTime();
        if (tick == lastPingSampleTick) {
            return Math.max(0, smoothedPing);
        }
        lastPingSampleTick = tick;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        int measured = info == null ? 0 : Math.max(0, info.getLatency());
        if (measured == 0) {
            return Math.max(0, smoothedPing);
        }
        smoothedPing = smoothedPing < 0
                ? measured
                : (smoothedPing * 3 + measured + 2) / 4;
        return smoothedPing;
    }
}
