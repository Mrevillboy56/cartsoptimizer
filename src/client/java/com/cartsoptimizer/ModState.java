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

    // How many ticks before the bang we stop showing the dead cart. The client's fuse
    // lags the server's fuse by one-way latency (ping/2), so clearing at that many ticks
    // drops our copy right when the server explodes: never before the bang, never so late
    // that the dead cart keeps blocking the rail. Capped so it never pops visibly early.
    // Zero means only clear at fuse zero, i.e. no early clear.
    public int earlyTicks() {
        int byPing = (pingMs() + 99) / 100;
        int cap = Math.max(0, settings().earlyTicksCap);
        return Math.min(byPing, cap);
    }

    public int pingMs() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.player == null) {
            return 0;
        }
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }
}
