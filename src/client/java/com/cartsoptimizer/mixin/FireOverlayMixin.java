package com.cartsoptimizer.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla's fire overlay covers most of the screen and hides the cart outline exactly
// when the player needs it most. Scaling the existing overlay keeps the warning visible
// while leaving world, damage, and fire mechanics untouched.
@Mixin(ScreenEffectRenderer.class)
public final class FireOverlayMixin {

    @Inject(method = "renderFire", at = @At("HEAD"))
    private static void cartsoptimizer$reduceFireOverlay(Minecraft client, PoseStack matrices,
                                                          CallbackInfo ci) {
        matrices.scale(0.72f, 0.72f, 0.72f);
    }
}
