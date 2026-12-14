package com.cartsoptimizer.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

// config/cartsoptimizer.properties. Plain properties because it is tiny and needs no
// dependency. Everything here is client-side only.
public final class CartSettings {

    public static final int[] HITBOX_RANGES = {32, 64, 96, 128};

    public boolean explodeCleanup = true;   // clear the dead cart the instant it blows
    public int earlyTicksCap = 5;           // maximum ticks to clear before the bang, one tick is 50ms
    public boolean placementPreview = true; // yellow ghost box on the rail you are aiming at
    public boolean fuseHud = true;          // exact countdown to the nearest primed cart
    public boolean hitbox = true;           // red outline around nearby placed minecarts (PvP)
    public int hitboxRange = 64;            // how far away carts get outlined, in blocks
    public boolean debug = false;           // status line, toggled with F8 or /cartsopt debug

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cartsoptimizer.properties");

    public static CartSettings load() {
        CartSettings c = new CartSettings();
        if (!Files.exists(FILE)) {
            return c;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
        } catch (IOException e) {
            return c;
        }
        c.explodeCleanup = flag(p, "explodeCleanup", c.explodeCleanup);
        c.placementPreview = flag(p, "placementPreview", c.placementPreview);
        c.fuseHud = flag(p, "fuseHud", c.fuseHud);
        c.hitbox = flag(p, "hitbox", c.hitbox);
        c.hitboxRange = validHitboxRange(ii(p, "hitboxRange", c.hitboxRange));
        c.debug = flag(p, "debug", c.debug);
        c.earlyTicksCap = clamp(ii(p, "earlyTicksCap", c.earlyTicksCap), 0, 10);
        return c;
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("explodeCleanup", Boolean.toString(explodeCleanup));
        p.setProperty("placementPreview", Boolean.toString(placementPreview));
        p.setProperty("fuseHud", Boolean.toString(fuseHud));
        p.setProperty("hitbox", Boolean.toString(hitbox));
        p.setProperty("hitboxRange", Integer.toString(hitboxRange));
        p.setProperty("debug", Boolean.toString(debug));
        p.setProperty("earlyTicksCap", Integer.toString(earlyTicksCap));
        try {
            Files.createDirectories(FILE.getParent());
            Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(temporary)) {
                p.store(out, "cartsoptimizer");
            }
            try {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // nothing we can do if the folder is read-only, just do not crash
        }
    }

    private static boolean flag(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static int ii(Properties p, String k, int def) {
        try {
            String v = p.getProperty(k);
            return v == null ? def : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    public static int nextHitboxRange(int current) {
        for (int i = 0; i < HITBOX_RANGES.length; i++) {
            if (HITBOX_RANGES[i] == current) {
                return HITBOX_RANGES[(i + 1) % HITBOX_RANGES.length];
            }
        }
        return HITBOX_RANGES[0];
    }

    private static int validHitboxRange(int value) {
        for (int range : HITBOX_RANGES) {
            if (range == value) {
                return value;
            }
        }
        return 64;
    }
}
