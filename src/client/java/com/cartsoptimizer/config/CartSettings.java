package com.cartsoptimizer.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

// Only the settings that actually matter. Everything else is gone.
public final class CartSettings {

    public static final int[] HITBOX_RANGES = {32, 64, 96, 128};

    // Hide the stale local cart near the end of its fuse instead of waiting for the server packet.
    public boolean explodeCleanup = true;
    public int earlyTicksCap = 5;
    public boolean fastPlace = true;

    // Ghost box on the spot the cart would land.
    public boolean placementPreview = true;

    // Optional fuse readout; off by default to keep the screen clear.
    public boolean fuseHud = false;

    // A box on every cart within the selected range.
    public boolean hitbox = true;
    public int hitboxRange = 64;
    public boolean dropBox = true;

    private static final Path FILE =
            FabricLoader.getInstance().getConfigDir().resolve("cartsoptimizer.properties");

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
        c.earlyTicksCap = integer(p, "earlyTicksCap", c.earlyTicksCap, 0, 10);
        c.fastPlace = flag(p, "fastPlace", c.fastPlace);
        c.placementPreview = flag(p, "placementPreview", c.placementPreview);
        c.fuseHud = flag(p, "fuseHud", c.fuseHud);
        c.hitbox = flag(p, "hitbox", c.hitbox);
        c.hitboxRange = validRange(integer(p, "hitboxRange", c.hitboxRange, 0, 128));
        c.dropBox = flag(p, "dropBox", c.dropBox);
        return c;
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("explodeCleanup", Boolean.toString(explodeCleanup));
        p.setProperty("earlyTicksCap", Integer.toString(earlyTicksCap));
        p.setProperty("fastPlace", Boolean.toString(fastPlace));
        p.setProperty("placementPreview", Boolean.toString(placementPreview));
        p.setProperty("fuseHud", Boolean.toString(fuseHud));
        p.setProperty("hitbox", Boolean.toString(hitbox));
        p.setProperty("hitboxRange", Integer.toString(hitboxRange));
        p.setProperty("dropBox", Boolean.toString(dropBox));
        try {
            Files.createDirectories(FILE.getParent());
            Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(tmp)) {
                p.store(out, "cartsoptimizer");
            }
            try {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // the config folder is read only, nothing useful to do here
        }
    }

    private static boolean flag(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static int integer(Properties p, String k, int def, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(k, Integer.toString(def)).trim())));
        } catch (NumberFormatException ignored) {
            return def;
        }
    }

    private static int validRange(int value) {
        for (int range : HITBOX_RANGES) {
            if (range == value) {
                return range;
            }
        }
        return 64;
    }
}
