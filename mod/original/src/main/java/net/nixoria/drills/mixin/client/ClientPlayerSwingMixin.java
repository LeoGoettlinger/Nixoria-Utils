package net.nixoria.drills.mixin.client;

import net.nixoria.drills.client.DrillClient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerSwingMixin {
    // Match either Yarn dev or intermediary runtime method name.
    @Inject(method = {"swingHand", "method_6104"}, at = @At("HEAD"),
        cancellable = true, remap = false, require = 1)
    private void nixoria$skipMiningSwing(Hand hand, CallbackInfo ci) {
        if (hand == Hand.MAIN_HAND && DrillClient.mining(MinecraftClient.getInstance())) {
            ci.cancel();
        }
    }
}
