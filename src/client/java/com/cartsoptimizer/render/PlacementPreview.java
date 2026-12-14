package com.cartsoptimizer.render;

import com.cartsoptimizer.ModState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.List;

// Client-side visuals only. Three things:
// 1. Rail placement ghost: aim at a rail while holding a minecart/TNT minecart and a
//    thin box appears exactly where the cart will spawn (yellow=TNT, green=plain, red=blocked).
// 2. Hitbox outlines: ALL nearby minecarts (yours and other players') get a thick neon
//    outline so you can see them in PvP — even through fire and particles.
//    TNT carts bright red; other carts neon yellow-green.
// 3. Explosion range sphere: primed TNT carts show a red sphere around them so you see
//    exactly when/where it will blow.
// Nothing leaves the client; no server entities, reach, or hitboxes are changed.
public final class PlacementPreview {

    private static Level cachedLevel;
    private static long cachedTick = Long.MIN_VALUE;
    private static int cachedRange = -1;
    private static List<AbstractMinecart> cachedCarts = List.of();

    private PlacementPreview() {
    }

    public static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameRenderer == null) {
            return;
        }

        Level level = mc.level;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        PoseStack stack = ctx.matrices();
        if (stack == null) {
            return;
        }
        MultiBufferSource consumers = ctx.consumers();
        if (consumers == null) {
            return;
        }
        VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());

        // 1. Thin ghost placement box on the rail you are aiming at.
        renderGhostBox(mc, level, cam, stack, lines);

        // 2. Thick neon hitbox outlines + explosion range spheres (PvP visibility).
        renderHitboxes(mc, level, cam, stack, lines);
    }

    private static void renderGhostBox(Minecraft mc, Level level, Vec3 cam,
                                       PoseStack stack, VertexConsumer lines) {
        if (!ModState.get().settings().placementPreview) {
            return;
        }
        HitResult hit = mc.hitResult;
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockTags.RAILS)) {
            return;
        }
        ItemStack held = heldMinecart(mc.player);
        if (held.isEmpty()) {
            return;
        }

        // Exact vanilla spawn position (copied from MinecartItem.useOn).
        RailShape shape = state.getBlock() instanceof BaseRailBlock rail
                ? state.getValue(rail.getShapeProperty())
                : RailShape.NORTH_SOUTH;
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.0625 + (shape.isSlope() ? 0.5 : 0.0);
        double cz = pos.getZ() + 0.5;

        double halfW = 0.49;   // minecart is 0.98 wide
        double height = 0.7;   // and 0.7 tall
        double x1 = cx - halfW, y1 = cy, z1 = cz - halfW;
        double x2 = cx + halfW, y2 = cy + height, z2 = cz + halfW;

        boolean blocked = !level.getEntitiesOfClass(AbstractMinecart.class,
                new AABB(x1, y1, z1, x2, y2, z2)).isEmpty();
        boolean tnt = held.is(Items.TNT_MINECART);
        int color = blocked ? 0xFFFF4433 : (tnt ? 0xFFFFE23A : 0xFF55DD77);

        VoxelShape box = Shapes.box(x1 - cam.x, y1 - cam.y, z1 - cam.z,
                x2 - cam.x, y2 - cam.y, z2 - cam.z);
        // Thin wireframe so it doesn't fill your screen; just enough to see where it lands.
        lines.setLineWidth(0.5f);
        ShapeRenderer.renderShape(stack, lines, box, 0.0, 0.0, 0.0, color, 0.35f);
    }

    private static void renderHitboxes(Minecraft mc, Level level, Vec3 cam,
                                       PoseStack stack, VertexConsumer lines) {
        if (!ModState.get().settings().hitbox) {
            return;
        }
        int range = ModState.get().settings().hitboxRange;
        double rangeSq = range * range;

        if (cachedLevel != level || cachedTick != level.getGameTime() || cachedRange != range) {
            cachedLevel = level;
            cachedTick = level.getGameTime();
            cachedRange = range;
            cachedCarts = List.copyOf(level.getEntitiesOfClass(AbstractMinecart.class,
                    mc.player.getBoundingBox().inflate(range)));
        }

        for (AbstractMinecart cart : cachedCarts) {
            if (cart.isRemoved()) {
                continue;
            }
            // Only outline carts actually within range (inflate is a loose AABB).
            if (cart.distanceToSqr(mc.player) > rangeSq) {
                continue;
            }
            AABB bb = cart.getBoundingBox();

            // ---- Hitbox outline: thick neon box around every cart ----
            int color = cart instanceof MinecartTNT ? 0xFFFF3333 : 0xFFCCFF33;
            VoxelShape box = Shapes.box(bb.minX - cam.x, bb.minY - cam.y, bb.minZ - cam.z,
                    bb.maxX - cam.x, bb.maxY - cam.y, bb.maxZ - cam.z);
            lines.setLineWidth(3.0f);
            ShapeRenderer.renderShape(stack, lines, box, 0.0, 0.0, 0.0, color, 1.0f);

            // ---- Explosion range: primed TNT shows its approximate blast boundary ----
            if (cart instanceof MinecartTNT tnt && tnt.isPrimed()) {
                double fuse = tnt.getFuse();
                // Explosion power for TNT minecart is 4.0 blocks.
                double blastRadius = 4.0;
                double bx = cart.getX() - cam.x;
                double by = cart.getY() - cam.y;
                double bz = cart.getZ() - cam.z;
                // The boundary gets brighter as the fuse runs out.
                int sphereColor = fuse <= 20 ? 0xFFFF4433 : 0xFFFFAA33;
                VoxelShape blastBox = Shapes.box(bx - blastRadius, by - blastRadius, bz - blastRadius,
                        bx + blastRadius, by + blastRadius, bz + blastRadius);
                lines.setLineWidth(2.0f);
                ShapeRenderer.renderShape(stack, lines, blastBox, 0.0, 0.0, 0.0, sphereColor, 0.5f);
            }
        }
    }

    private static ItemStack heldMinecart(Player player) {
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
