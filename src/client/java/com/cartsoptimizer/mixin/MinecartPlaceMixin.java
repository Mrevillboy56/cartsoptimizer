package com.cartsoptimizer.mixin;

import com.cartsoptimizer.ModState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Vanilla waits four client ticks before trying another right click. For a minecart,
// that delay only blocks the next input; the server still validates every use packet.
// We remove the local delay after a placement was accepted, without changing inventory,
// sending extra clicks, or changing the server's rules.
@Mixin(MultiPlayerGameMode.class)
public final class MinecartPlaceMixin {

    @Unique
    private boolean cartsoptimizer$minecartUse;

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void cartsoptimizer$rememberMinecart(LocalPlayer player, InteractionHand hand,
                                                  BlockHitResult hit,
                                                  CallbackInfoReturnable<InteractionResult> cir) {
        cartsoptimizer$minecartUse = player != null
                && player.getItemInHand(hand).getItem() instanceof MinecartItem;
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void cartsoptimizer$clearMinecartCooldown(LocalPlayer player, InteractionHand hand,
                                                       BlockHitResult hit,
                                                       CallbackInfoReturnable<InteractionResult> cir) {
        if (!ModState.get().settings().fastPlace || player == null
                || !cir.getReturnValue().consumesAction()
                || !cartsoptimizer$minecartUse) {
            return;
        }
        ((MinecraftAccessor) Minecraft.getInstance()).cartsoptimizer$setRightClickDelay(0);
        cartsoptimizer$minecartUse = false;
    }
}
