package com.cartsoptimizer;

import com.cartsoptimizer.config.CartSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

// Everything the mod needs at runtime, built once and shared. Lazy so the mixin can
// grab it the instant the game touches a cart, before the entrypoint has run.
public final class ModState {

    private static ModState inst;

    private final CartSettings settings;
    private final Stats stats;
    private int smoothedPing = -1;
    private long lastPingSampleTick = Long.MIN_VALUE;

    private ModState() {
        settings = CartSettings.load();
        stats = new Stats();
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

    public Stats stats() {
        return stats;
    }

    // How many ticks before the bang we stop showing the dead cart. The client sees the
    // server's fuse with roughly half the round-trip delay, plus a server tick boundary.
    // Sampling once per game tick and smoothing the ping keeps one bad latency spike from
    // changing the cleanup point for the next cart.
    public int earlyTicks() {
        int ping = pingMs();
        int byPing = ping == 0 ? 0 : (ping + 99) / 100 + 1;
        int cap = Math.max(0, settings().earlyTicksCap);
        return Math.min(byPing, cap);
    }

    public int pingMs() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.player == null) {
            smoothedPing = -1;
            lastPingSampleTick = Long.MIN_VALUE;
            return 0;
        }
        long gameTick = mc.level == null ? Long.MIN_VALUE : mc.level.getGameTime();
        if (gameTick == lastPingSampleTick) {
            return Math.max(0, smoothedPing);
        }
        lastPingSampleTick = gameTick;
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
