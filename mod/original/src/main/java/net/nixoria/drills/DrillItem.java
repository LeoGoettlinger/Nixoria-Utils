package net.nixoria.drills;

import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.nixoria.items.NixoriaConfig;

public final class DrillItem extends Item {
    public enum Owner { JAYJAY, BOB, SAMPLE }
    public final Owner owner;
    public final int tier;
    public final int efficiency;
    public final int radius;
    public DrillItem(Owner owner, int tier, Settings settings) {
        super(settings);
        this.owner = owner;
        this.tier = tier;
        this.efficiency = tier == 1 ? 10 : 15;
        this.radius = tier == 3 ? 2 : 1;
    }

    @Override public Text getName(ItemStack stack) {
        return DrillNames.colored(super.getName(stack), owner);
    }

    public boolean single(ItemStack stack) {
        return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT)
                .copyNbt().getBoolean("nixoria_single", false);
    }

    private void setSingle(ItemStack stack, boolean enabled) {
        NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
        nbt.putBoolean("nixoria_single", enabled);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
    }

    static RegistryEntry<Enchantment> enchant(ServerWorld world, RegistryKey<Enchantment> key) {
        return world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key);
    }

    public void sync(ItemStack stack, ServerWorld world, int fortune) {
        var eff = enchant(world, Enchantments.EFFICIENCY);
        var unbreaking = enchant(world, Enchantments.UNBREAKING);
        var mending = enchant(world, Enchantments.MENDING);
        var fort = enchant(world, Enchantments.FORTUNE);
        int level = single(stack) ? 5 : efficiency;
        if (EnchantmentHelper.getLevel(eff, stack) == level &&
            EnchantmentHelper.getLevel(unbreaking, stack) == 10 &&
            EnchantmentHelper.getLevel(mending, stack) == 1 &&
            EnchantmentHelper.getLevel(fort, stack) == fortune) return;
        EnchantmentHelper.apply(stack, b -> {
            b.set(eff, level);
            b.set(unbreaking, 10);
            b.set(mending, 1);
            b.set(fort, fortune);
            // Silk Touch would conflict with the dedicated ore Fortune bonuses.
            b.set(enchant(world, Enchantments.SILK_TOUCH), 0);
        });
    }

    public int fortuneFor(BlockState state) {
        return switch (owner) {
            case JAYJAY -> state.isIn(BlockTags.REDSTONE_ORES) ? 10 : 0;
            case BOB -> state.isIn(BlockTags.DIAMOND_ORES) ? 10 : 0;
            case SAMPLE -> state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.IRON_ORES)
                || state.isIn(BlockTags.COPPER_ORES) || state.isIn(BlockTags.GOLD_ORES)
                || state.isIn(BlockTags.REDSTONE_ORES) || state.isIn(BlockTags.LAPIS_ORES)
                || state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES)
                || state.isOf(net.minecraft.block.Blocks.NETHER_QUARTZ_ORE) ? 5 : 0;
        };
    }

    @Override public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, EquipmentSlot slot) {
        if(NixoriaConfig.isEnabled())sync(stack, world, 0);
    }

    private ActionResult toggle(World world, PlayerEntity user, ItemStack stack) {
        if (!user.isSneaking()) return ActionResult.PASS;
        if (world instanceof ServerWorld server) {
            if(!NixoriaConfig.isEnabled())return ActionResult.FAIL;
            boolean next = !single(stack);
            setSingle(stack, next);
            sync(stack, server, 0);
            user.sendMessage(Text.literal(next ? "2. Modus: 1×1 | Effizienz 5"
                    : "Normaler Modus: " + (radius*2+1) + "×" + (radius*2+1) + " | Effizienz " + efficiency), true);
            user.getItemCooldownManager().set(stack, 6);
        }
        return ActionResult.SUCCESS;
    }

    @Override public ActionResult use(World world, PlayerEntity user, Hand hand) {
        return toggle(world, user, user.getStackInHand(hand));
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        return player == null ? ActionResult.PASS : toggle(context.getWorld(), player, context.getStack());
    }
}
