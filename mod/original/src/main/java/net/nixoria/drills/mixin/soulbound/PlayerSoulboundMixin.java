package net.nixoria.drills.mixin.soulbound;

import java.util.Map;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.rule.GameRules;
import net.nixoria.drills.Soulbound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
abstract class PlayerSoulboundMixin {
    @Unique private Map<Integer,ItemStack> nixoria$retainedDrills;

    @Inject(method = {"dropInventory", "method_16078"}, at = @At("HEAD"), remap = false, require = 1)
    private void nixoria$beforeDeathDrop(ServerWorld world, CallbackInfo ci) {
        if ((Object)this instanceof ServerPlayerEntity player &&
            !world.getGameRules().getValue(GameRules.KEEP_INVENTORY)) {
            nixoria$retainedDrills = Soulbound.takeBound(player.getInventory());
        }
    }

    @Inject(method = {"dropInventory", "method_16078"}, at = @At("RETURN"), remap = false, require = 1)
    private void nixoria$afterDeathDrop(ServerWorld world, CallbackInfo ci) {
        if (nixoria$retainedDrills != null) {
            PlayerEntity player = (PlayerEntity)(Object)this;
            Soulbound.restoreToDeadInventory(player.getInventory(), nixoria$retainedDrills);
            nixoria$retainedDrills = null;
        }
    }
}
