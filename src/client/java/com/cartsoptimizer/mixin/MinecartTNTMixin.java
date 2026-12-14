package com.cartsoptimizer.mixin;

import com.cartsoptimizer.ModState;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A TNT minecart's own explosion cannot break the rail it sits on: the game protects
// rails (and the block under a rail) from a primed cart's blast, so the block you want
// to build on is already fine the moment the cart goes off. The only thing that holds
// you up is the dead cart itself. On the client it keeps standing there until the
// server's remove packet arrives, eating the click you meant for the rail.
//
// So once a cart is lit we freeze how many ticks early to drop it, measured once from
// the ping we had at that moment. Freezing it is important: reading live ping every
// tick made the threshold jump around and the cart would pop at slightly different
// points from one cart to the next. One cart, one fixed answer, every time.
@Mixin(MinecartTNT.class)
public class MinecartTNTMixin {

    @Unique private boolean cartsoptimizer$seenPrimed;
    // Ticks-before-zero at which this particular cart gets cleared. -1 = not decided.
    @Unique private int cartsoptimizer$clearAt = -1;

    @Inject(method = "tick", at = @At("TAIL"))
    private void cartsoptimizer$clearDeadCart(CallbackInfo ci) {
        MinecartTNT self = (MinecartTNT) (Object) this;
        if (self.level() == null || !self.level().isClientSide()) {
            return;
        }
        if (self.isRemoved()) {
            return;
        }

        if (self.isPrimed()) {
            if (!cartsoptimizer$seenPrimed) {
                cartsoptimizer$seenPrimed = true;
                // Decide the clear point exactly once, the instant the fuse appears. Cap it
                // at fuse - 1 so a low-fuse cart isn't discarded on the very tick it lights.
                cartsoptimizer$clearAt = Math.min(ModState.get().earlyTicks(),
                        Math.max(0, self.getFuse() - 1));
            }
        }
        if (!cartsoptimizer$seenPrimed) {
            return;
        }
        if (!ModState.get().settings().explodeCleanup) {
            return;
        }

        // getFuse() counts down every tick on the client too, so this is the real local
        // fuse. When it reaches our frozen threshold we drop our copy; the server still
        // explodes and removes the real cart exactly as before.
        if (self.getFuse() <= cartsoptimizer$clearAt) {
            ModState.get().stats().cleanups++;
            self.discard();
        }
    }
}
