package com.cartsoptimizer.render;

import com.cartsoptimizer.ModState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

// Everything drawn here is on your own screen. Nothing is sent to the server.
//
// The cart box is drawn at the entity's real bounding box (0.98 wide, 0.7 tall), which is
// where the game itself says the hitbox is. The model you see can sit slightly away from
// that while a cart is moving, because the model is smoothed between ticks and the box is
// not. That difference is real and we leave it visible on purpose, it is not a bug.
//
// Boxes are filled with the debug quad pipeline. It is translucent and depth tested, so a
// box behind a wall is hidden. We keep the filled faces as the readable outline because
// OpenGL clamps line width to 1 on most drivers anyway.
public final class PlacementPreview {

    private static final int YELLOW = 0xFFFFD21A; // ordinary minecart
    private static final int HOT_RED = 0xFFFF3B30; // primed, fuse very low
    private static final int WARM = 0xFFFFA733;    // primed, fuse not low yet
    private static final int DROP_CYAN = 0xFF2EE6FF; // a dropped cart item on the ground
    private static final int PLAIN_GREEN = 0xFF37D67A; // ghost, plain cart would fit
    private static final int TARGET_CYAN = 0xFF66F7FF; // cart under the crosshair

    // The cart hitbox is basically the same size as the cart model, so a box drawn exactly on
    // it hides inside the model. We push the bright edge shell out a little so it sits just
    // outside the cart and is easy to read, while the thin faces stay on the real hitbox.
    private static final double EDGE_INFLATE = 0.05;
    private static final double EDGE = 0.022;
    private static final double CORNER_EDGE = EDGE * 1.7;

    private static Level cachedLevel;
    private static long cachedTick = Long.MIN_VALUE;
    private static List<AbstractMinecart> cachedCarts = List.of();
    private static List<ItemEntity> cachedDrops = List.of();
    private static int cachedRange = -1;

    private PlacementPreview() {
    }

    public static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameRenderer == null) {
            return;
        }
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        PoseStack stack = ctx.matrices();
        MultiBufferSource buffers = ctx.consumers();
        if (stack == null || buffers == null) {
            return;
        }
        Matrix4f mat = stack.last().pose();
        VertexConsumer fill = buffers.getBuffer(RenderTypes.debugQuads());

        refresh(mc, mc.level);

        if (ModState.get().settings().hitbox) {
            carts(mc, cam, fill, mat);
        }
        if (ModState.get().settings().placementPreview) {
            ghostBox(mc, mc.level, cam, fill, mat);
        }
        if (ModState.get().settings().dropBox) {
            drops(cam, fill, mat);
        }
    }

    private static void refresh(Minecraft mc, Level level) {
        long tick = level.getGameTime();
        int range = ModState.get().settings().hitboxRange;
        if (cachedLevel == level && cachedTick == tick && cachedRange == range) {
            return;
        }
        cachedLevel = level;
        cachedTick = tick;
        cachedRange = range;
        AABB area = mc.player.getBoundingBox().inflate(range);
        cachedCarts = List.copyOf(level.getEntitiesOfClass(AbstractMinecart.class, area));
        cachedDrops = List.copyOf(level.getEntitiesOfClass(ItemEntity.class, area,
                e -> e.getItem().getItem() instanceof MinecartItem));
    }

    private static void carts(Minecraft mc, Vec3 cam, VertexConsumer fill, Matrix4f mat) {
        for (AbstractMinecart cart : cachedCarts) {
            if (cart.isRemoved() || cart.distanceToSqr(mc.player) > cachedRange * cachedRange) {
                continue;
            }
            AABB bb = cart.getBoundingBox();
            int color = YELLOW;
            int edgeAlpha = 0xE6;
            boolean targeted = mc.hitResult instanceof EntityHitResult hit
                    && hit.getEntity() == cart;
            if (targeted) {
                color = TARGET_CYAN;
                edgeAlpha = 0xFF;
            }
            if (cart instanceof MinecartTNT tnt && tnt.isPrimed()) {
                if (!targeted) {
                    color = tnt.getFuse() <= 20 ? HOT_RED : WARM;
                }
                if (color == HOT_RED) {
                    long now = System.currentTimeMillis();
                    edgeAlpha = 0xC0 + (int) (0x30 * (0.5 + 0.5 * Math.sin(now / 130.0)));
                }
            }
            drawBox(fill, mat, cam,
                    bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ, color, 0x4C, edgeAlpha);
        }
    }

    private static void drops(Vec3 cam, VertexConsumer fill, Matrix4f mat) {
        for (ItemEntity item : cachedDrops) {
            if (item.isRemoved() || item.distanceToSqr(Minecraft.getInstance().player) > cachedRange * cachedRange) {
                continue;
            }
            AABB bb = item.getBoundingBox();
            drawBox(fill, mat, cam,
                    bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ, DROP_CYAN, 0x66, 0xE6);
        }
    }

    private static void ghostBox(Minecraft mc, Level level, Vec3 cam, VertexConsumer fill, Matrix4f mat) {
        ItemStack held = heldCart(mc.player);
        if (held.isEmpty()) {
            return;
        }
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult bhr)) {
            return;
        }
        BlockPos clicked = bhr.getBlockPos();

        // Vanilla only places a minecart when the clicked block is a rail. Mirror that exactly
        // so the ghost never floats over air or a plain block that would reject the cart.
        BlockState clickedState = level.getBlockState(clicked);
        if (!clickedState.is(BlockTags.RAILS)) {
            return;
        }
        // Use the game's own interaction-range test so the ghost matches exactly what the
        // client will actually let you place, and never shows on something out of reach.
        if (!mc.player.isWithinBlockInteractionRange(clicked, 0.5)) {
            return;
        }

        RailShape shape = RailShape.NORTH_SOUTH;
        if (clickedState.getBlock() instanceof BaseRailBlock rail) {
            shape = clickedState.getValue(rail.getShapeProperty());
        }

        // Same numbers the game uses when it actually spawns a minecart on a rail.
        double x = clicked.getX() + 0.5;
        double y = clicked.getY() + 0.0625 + (shape.isSlope() ? 0.5 : 0.0);
        double z = clicked.getZ() + 0.5;
        double hw = 0.49;
        double h = 0.7;
        double x1 = x - hw, y1 = y, z1 = z - hw;
        double x2 = x + hw, y2 = y + h, z2 = z + hw;

        // Slight inflation so a cart that is almost overlapping also counts as taken.
        boolean occupied = !level.getEntitiesOfClass(AbstractMinecart.class,
                new AABB(x1 - 0.05, y1 - 0.05, z1 - 0.05, x2 + 0.05, y2 + 0.05, z2 + 0.05)).isEmpty();
        BlockState above = level.getBlockState(clicked.above());
        boolean blockedAbove = above.is(BlockTags.FIRE) || !above.canBeReplaced();

        boolean invalid = occupied || blockedAbove;
        // Green = spot is open. Red = cart already there, or the spot is blocked by fire.
        int color = invalid ? HOT_RED : PLAIN_GREEN;

        // Brighter fill than before so the target reads at a glance in a fight.
        drawBox(fill, mat, cam, x1, y1, z1, x2, y2, z2, color, 0x5C, 0xFF);

        // Exact landing marker: a footprint on the rail top, a bright centre dot, and a thin
        // vertical guide so the spot is never ambiguous even with the cart model in the way.
        fillBox(fill, mat,
                x1 - cam.x, y1 - cam.y + 0.002, z1 - cam.z,
                x2 - cam.x, y1 - cam.y + 0.006, z2 - cam.z, withAlpha(color, 0x70));
        double dot = 0.14;
        fillBox(fill, mat,
                x - dot - cam.x, y1 - cam.y + 0.006, z - dot - cam.z,
                x + dot - cam.x, y1 - cam.y + 0.016, z + dot - cam.z, withAlpha(color, 0xFF));
        double guide = 0.012;
        fillBox(fill, mat,
                x - guide - cam.x, y1 - cam.y, z - guide - cam.z,
                x + guide - cam.x, y2 - cam.y, z + guide - cam.z, withAlpha(color, 0x48));
    }

    private static void drawBox(VertexConsumer fill, Matrix4f mat, Vec3 cam,
                                double x1, double y1, double z1, double x2, double y2, double z2,
                                int color, int fillAlpha, int edgeAlpha) {
        double ax1 = x1 - cam.x, ay1 = y1 - cam.y, az1 = z1 - cam.z;
        double ax2 = x2 - cam.x, ay2 = y2 - cam.y, az2 = z2 - cam.z;

        // faint volume on the real hitbox, plus a bright shell a touch outside it so the
        // outline does not hide inside the cart model
        fillBox(fill, mat, ax1, ay1, az1, ax2, ay2, az2, withAlpha(color, fillAlpha));
        double ox1 = ax1 - EDGE_INFLATE, oy1 = ay1 - EDGE_INFLATE, oz1 = az1 - EDGE_INFLATE;
        double ox2 = ax2 + EDGE_INFLATE, oy2 = ay2 + EDGE_INFLATE, oz2 = az2 + EDGE_INFLATE;
        wireFrame(fill, mat, ox1, oy1, oz1, ox2, oy2, oz2, withAlpha(color, edgeAlpha));
        // Short, thicker segments at each corner. Reads as a clean target frame instead of a
        // flat wire cage, and keeps the shape obvious when the cart model sits inside it.
        corners(fill, mat, ox1, oy1, oz1, ox2, oy2, oz2, withAlpha(color, edgeAlpha));
    }

    // Three short prisms sticking inward from each of the eight corners.
    private static void corners(VertexConsumer vc, Matrix4f m,
                                double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
        double lx = Math.min((x2 - x1) * 0.28, 0.22);
        double ly = Math.min((y2 - y1) * 0.28, 0.22);
        double lz = Math.min((z2 - z1) * 0.28, 0.22);
        double e = CORNER_EDGE;
        for (double cx : new double[]{x1, x2}) {
            for (double cy : new double[]{y1, y2}) {
                for (double cz : new double[]{z1, z2}) {
                    double dx = cx == x1 ? lx : -lx;
                    double dy = cy == y1 ? ly : -ly;
                    double dz = cz == z1 ? lz : -lz;
                    edge(vc, m, cx, cy, cz, cx + dx, cy, cz, e, argb);
                    edge(vc, m, cx, cy, cz, cx, cy + dy, cz, e, argb);
                    edge(vc, m, cx, cy, cz, cx, cy, cz + dz, e, argb);
                }
            }
        }
    }

    // The 12 edges of a box, each drawn as a thin filled prism. This gives a crisp frame
    // without touching the shared line buffer that is unsafe mid frame.
    private static void wireFrame(VertexConsumer vc, Matrix4f m,
                                  double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
        double e = EDGE;
        // vertical edges
        edge(vc, m, x1, y1, z1, x1, y2, z1, e, argb);
        edge(vc, m, x2, y1, z1, x2, y2, z1, e, argb);
        edge(vc, m, x1, y1, z2, x1, y2, z2, e, argb);
        edge(vc, m, x2, y1, z2, x2, y2, z2, e, argb);
        // edges along X
        edge(vc, m, x1, y1, z1, x2, y1, z1, e, argb);
        edge(vc, m, x1, y2, z1, x2, y2, z1, e, argb);
        edge(vc, m, x1, y1, z2, x2, y1, z2, e, argb);
        edge(vc, m, x1, y2, z2, x2, y2, z2, e, argb);
        // edges along Z
        edge(vc, m, x1, y1, z1, x1, y1, z2, e, argb);
        edge(vc, m, x2, y1, z1, x2, y1, z2, e, argb);
        edge(vc, m, x1, y2, z1, x1, y2, z2, e, argb);
        edge(vc, m, x2, y2, z1, x2, y2, z2, e, argb);
    }

    private static void edge(VertexConsumer vc, Matrix4f m,
                             double ax, double ay, double az, double bx, double by, double bz,
                             double e, int argb) {
        fillBox(vc, m,
                Math.min(ax, bx) - e, Math.min(ay, by) - e, Math.min(az, bz) - e,
                Math.max(ax, bx) + e, Math.max(ay, by) + e, Math.max(az, bz) + e, argb);
    }

    // Six faces of a box as filled quads, using the position plus colour debug pipeline.
    private static void fillBox(VertexConsumer vc, Matrix4f m,
                                double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int a = (argb >> 24) & 0xFF;

        quad(vc, m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a); // bottom
        quad(vc, m, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, r, g, b, a); // top
        quad(vc, m, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b, a); // north
        quad(vc, m, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2, r, g, b, a); // south
        quad(vc, m, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1, r, g, b, a); // west
        quad(vc, m, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b, a); // east
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             double ax, double ay, double az, double bx, double by, double bz,
                             double cx, double cy, double cz, double dx, double dy, double dz,
                             int r, int g, int b, int a) {
        vc.addVertex(m, (float) ax, (float) ay, (float) az).setColor(r, g, b, a);
        vc.addVertex(m, (float) bx, (float) by, (float) bz).setColor(r, g, b, a);
        vc.addVertex(m, (float) cx, (float) cy, (float) cz).setColor(r, g, b, a);
        vc.addVertex(m, (float) dx, (float) dy, (float) dz).setColor(r, g, b, a);
    }

    private static int withAlpha(int rgb, int alpha) {
        return (alpha & 0xFF) << 24 | (rgb & 0xFFFFFF);
    }

    private static ItemStack heldCart(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof MinecartItem) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof MinecartItem) {
            return off;
        }
        return ItemStack.EMPTY;
    }
}
