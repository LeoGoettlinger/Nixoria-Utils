package net.nixoria.drills;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.rule.GameRules;
import net.nixoria.items.NixoriaConfig;
import net.nixoria.items.NixoriaItems;
import java.util.LinkedHashMap;
import java.util.Map;

/** An opt-in death protection flag stored in the item's own persistent item data. */
public final class Soulbound implements ModInitializer {
    public static final String KEY = "nixoria_soulbound";

    @Override public void onInitialize() {
        // Fabric invokes COPY_FROM at the tail of ServerPlayerEntity.copyFrom.
        ServerPlayerEvents.COPY_FROM.register(Soulbound::onRespawn);
    }

    public static int editHeld(ServerCommandSource source, ServerPlayerEntity target, boolean add) {
        if (!NixoriaItems.canUse(source)) {
            source.sendError(Text.literal("Nur OPs können diesen Befehl verwenden."));
            return 0;
        }
        if (target == null) { source.sendError(Text.literal("Kein Zielspieler.")); return 0; }
        if (add && !NixoriaConfig.isEnabled()) {
            source.sendError(Text.literal("Nixoria Utils ist deaktiviert. /nu enablemod"));return 0;
        }
        ItemStack stack = target.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.literal("Der Zielspieler muss ein Item in der Haupthand halten."));
            return 0;
        }
        if (isBound(stack) == add) {
            source.sendFeedback(() -> Text.literal(add?"Dieses Item ist bereits Soulbound.":"Dieses Item ist nicht Soulbound."), false);
            return 0;
        }
        if(add)bind(stack);else unbind(stack);
        target.getInventory().markDirty();
        String message=add?"§aItem ist jetzt Soulbound.":"§eSoulbound vom Item entfernt.";
        source.sendFeedback(() -> Text.literal(target.getCommandSource().getName()+": "+message),false);
        if(source.getPlayer()!=target)target.sendMessage(Text.literal(message),false);
        return 1;
    }

    public static boolean isBound(ItemStack stack) {
        return !stack.isEmpty()
            && stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT)
                .copyNbt().getBoolean(KEY, false);
    }

    static void bind(ItemStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Cannot bind an empty stack");
        NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
        nbt.putBoolean(KEY, true);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
    }

    static void unbind(ItemStack stack) {
        if (stack.isEmpty()) return;
        NbtCompound nbt=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();
        nbt.remove(KEY);
        if(nbt.isEmpty())stack.remove(DataComponentTypes.CUSTOM_DATA);
        else stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(nbt));
    }

    // Remove only bound items before vanilla processes vanishing and the inventory drop.
    public static Map<Integer, ItemStack> takeBound(Inventory inventory) {
        Map<Integer, ItemStack> retained = new LinkedHashMap<>();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (isBound(stack)) {
                retained.put(i, stack);
                inventory.setStack(i, ItemStack.EMPTY);
            }
        }
        return retained;
    }

    // Keep references, not copies: an item can never be both dropped and restored.
    public static void restoreToDeadInventory(Inventory inventory, Map<Integer, ItemStack> retained) {
        retained.forEach(inventory::setStack);
        inventory.markDirty();
    }

    static void onRespawn(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer, boolean alive) {
        // Vanilla already transfers the inventory on alive dimension changes, spectator
        // respawns, and keepInventory. Do not copy items a second time.
        if (alive || oldPlayer.isSpectator() ||
            newPlayer.getEntityWorld().getGameRules().getValue(GameRules.KEEP_INVENTORY)) return;
        Map<Integer,ItemStack> remainder = moveBound(oldPlayer.getInventory(), newPlayer.getInventory());
        // Vanilla's new inventory is empty. If another mod fills every slot, do not overwrite
        // its items; use the standard overflow handling rather than duplicating an item.
        for (ItemStack stack : remainder.values()) newPlayer.getInventory().offerOrDrop(stack);
    }

    static Map<Integer,ItemStack> moveBound(Inventory oldInventory, Inventory newInventory) {
        Map<Integer,ItemStack> retained = takeBound(oldInventory);
        Map<Integer,ItemStack> overflow = new LinkedHashMap<>();
        retained.forEach((slot, stack) -> {
            int target = slot;
            if (slot >= newInventory.size() || !newInventory.getStack(slot).isEmpty()) {
                target = -1;
                for (int i=0; i<Math.min(36, newInventory.size()); i++) {
                    if (newInventory.getStack(i).isEmpty()) { target=i; break; }
                }
            }
            if (target >= 0) newInventory.setStack(target, stack);
            else overflow.put(slot, stack);
        });
        oldInventory.markDirty();
        newInventory.markDirty();
        return overflow;
    }
}
