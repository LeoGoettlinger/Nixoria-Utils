package net.nixoria.drills;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import java.util.*;
import net.nixoria.items.NixoriaConfig;

public final class NixoriaDrills implements ModInitializer {
    public static final String MOD_ID = "nixoria_drills";
    public static final List<Item> DRILLS = new ArrayList<>();
    private static final Set<UUID> EXPANDING = new HashSet<>();
    private static final Map<UUID, Direction> FACES = new HashMap<>();

    @Override public void onInitialize() {
        for (DrillItem.Owner owner : DrillItem.Owner.values()) {
            for (int tier = 1; tier <= 3; tier++) register(owner, tier);
        }
        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, Identifier.ofVanilla("tools_and_utilities"))).register(entries -> DRILLS.forEach(entries::add));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> {
            if(!NixoriaConfig.isEnabled())return true;
            if (!(world instanceof ServerWorld server) || !(player instanceof ServerPlayerEntity sp)) return true;
            ItemStack stack = player.getMainHandStack();
            if (!(stack.getItem() instanceof DrillItem drill)) return true;
            if (!EXPANDING.contains(sp.getUuid())) {
                // Use the server player's current yaw/pitch, not a render-tick interpolated rotation.
                Vec3d eye = sp.getEyePos();
                Vec3d look = Vec3d.fromPolar(sp.getPitch(), sp.getYaw());
                BlockHitResult hit = server.raycast(new RaycastContext(eye, eye.add(look.multiply(6.0)),
                        RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, sp));
                Direction face = hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)
                        ? hit.getSide() : Direction.getFacing(look).getOpposite();
                FACES.put(sp.getUuid(), face);
            }
            drill.sync(stack, server, drill.fortuneFor(state));
            return true;
        });
        PlayerBlockBreakEvents.CANCELED.register((world, player, pos, state, entity) -> {
            if (NixoriaConfig.isEnabled() && world instanceof ServerWorld server) reset(player.getMainHandStack(), server);
            if (!EXPANDING.contains(player.getUuid())) FACES.remove(player.getUuid());
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
            if(!NixoriaConfig.isEnabled()){FACES.remove(player.getUuid());return;}
            if (!(world instanceof ServerWorld server) || !(player instanceof ServerPlayerEntity sp)) return;
            ItemStack stack = player.getMainHandStack();
            reset(stack, server);
            UUID id = sp.getUuid();
            if (EXPANDING.contains(id)) return;
            Direction face = FACES.remove(id);
            if (!(stack.getItem() instanceof DrillItem drill) || drill.single(stack)
                    || !state.isIn(BlockTags.PICKAXE_MINEABLE) || sp.isSpectator()) return;
            if (face == null) face = Direction.getFacing(Vec3d.fromPolar(sp.getPitch(), sp.getYaw())).getOpposite();
            // V3 aimed at eye height on a wall starts at the player's feet.
            // Floor/ceiling mining and deliberate aiming above or below stay centered.
            int verticalShift = 0;
            if (drill.tier == 3 && face.getAxis() != Direction.Axis.Y
                    && (pos.getY() == sp.getBlockY() + 1
                        || pos.getY() == net.minecraft.util.math.MathHelper.floor(sp.getEyeY()))) {
                verticalShift = sp.getBlockY() + drill.radius - pos.getY();
            }
            EXPANDING.add(id);
            try {
                for (int u = -drill.radius; u <= drill.radius; u++) {
                    for (int v = -drill.radius; v <= drill.radius; v++) {
                        if (sp.getMainHandStack() != stack || stack.isEmpty()) return;
                        BlockPos target = switch (face.getAxis()) {
                            case X -> pos.add(0, u + verticalShift, v);
                            case Y -> pos.add(u, 0, v);
                            case Z -> pos.add(u, v + verticalShift, 0);
                        };
                        if (target.equals(pos)) continue;
                        if (!server.getWorldBorder().contains(target) || !server.isChunkLoaded(target)) continue;
                        BlockState candidate = server.getBlockState(target);
                        if (candidate.isAir() || !candidate.isIn(BlockTags.PICKAXE_MINEABLE)
                                || candidate.getHardness(server, target) < 0 || candidate.hasBlockEntity()
                                || !stack.isSuitableFor(candidate)) continue;
                        if (!server.canEntityModifyAt(sp, target)) continue;
                        sp.interactionManager.tryBreakBlock(target);
                    }
                }
            } finally {
                EXPANDING.remove(id);
                reset(sp.getMainHandStack(), server);
            }
        });
    }

    private static void reset(ItemStack stack, ServerWorld world) {
        if (stack.getItem() instanceof DrillItem drill) drill.sync(stack, world, 0);
    }

    private static void register(DrillItem.Owner owner, int tier) {
        String name = owner.name().toLowerCase(Locale.ROOT) + "_drill_v" + tier;
        Identifier id = Identifier.of(MOD_ID, name);
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
        int efficiency = tier == 1 ? 10 : 15;
        int diameter = tier == 3 ? 5 : 3;
        Formatting color = switch (owner) { case JAYJAY -> Formatting.RED; case BOB -> Formatting.AQUA; case SAMPLE -> Formatting.GOLD; };
        String bonus = switch (owner) { case JAYJAY -> "Redstone: Glück 10"; case BOB -> "Diamanten: Glück 10"; case SAMPLE -> "Alle Erze: Glück 5"; };
        Item.Settings settings = new Item.Settings().registryKey(key).pickaxe(ToolMaterial.NETHERITE, 1.0F, -2.8F)
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                        Text.literal("Normaler Modus: Effizienz " + efficiency + " | " + diameter + "×" + diameter).formatted(Formatting.GRAY),
                        Text.literal("Immer: Haltbarkeit 10 | Mending").formatted(Formatting.GRAY),
                        Text.literal(bonus).formatted(color),
                        Text.literal("Sneaken + Rechtsklick: Modus umschalten").formatted(Formatting.YELLOW),
                        Text.literal("2. Modus: 1×1 | Effizienz 5").formatted(Formatting.GRAY))));
        DRILLS.add(Registry.register(Registries.ITEM, key, new DrillItem(owner, tier, settings)));
    }
}
