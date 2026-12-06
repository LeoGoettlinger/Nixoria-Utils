package net.nixoria.drill;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.nixoria.NixoriaUtilsPlugin;
import net.nixoria.catalog.WeaponCatalog;
import net.nixoria.config.NixoriaConfig;
import net.nixoria.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;

/**
 * Die 9 Bohrer (JayJay / Bob / Sample × V1–V3) — Port von DrillItem / NixoriaDrills.
 * In der Mod sind das eigene Items mit Effizienz 10/15, Haltbarkeit 10, Mending,
 * erzabhängigem Glück, 3×3-/5×5-Flächenabbau, 1×1-Modus (Sneaken + Rechtsklick)
 * und clientseitiger Dreh-Animation. Im Plugin: Netherite-Spitzhacke mit
 * Custom Name (Verlauf), Lore, echten Verzauberungen, PDC-Tag "nixoria_single"
 * und item_model (Texture Pack). Die Dreh-Animation ist clientseitig und kann
 * ein Server-Plugin nicht nachbauen (siehe README).
 */
public final class DrillManager implements Listener {
    public enum Owner { JAYJAY, BOB, SAMPLE }

    public record DrillInfo(Owner owner, int tier, int efficiency, int radius) {}

    private final NixoriaUtilsPlugin plugin;
    private final Set<UUID> expanding = new HashSet<>();
    private final Map<UUID, Long> toggleCooldown = new HashMap<>();

    public DrillManager(NixoriaUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    public static String drillId(Owner owner, int tier) {
        return owner.name().toLowerCase(Locale.ROOT) + "_drill_v" + tier;
    }

    public static DrillInfo infoOf(Owner owner, int tier) {
        int efficiency = tier == 1 ? 10 : 15;
        int radius = tier == 3 ? 2 : 1;
        return new DrillInfo(owner, tier, efficiency, radius);
    }

    public static boolean isDrillId(String id) {
        return id.matches("(jayjay|bob|sample)_drill_v[123]");
    }

    public static DrillInfo parse(String id) {
        if (!isDrillId(id)) return null;
        Owner owner = id.startsWith("jayjay") ? Owner.JAYJAY : id.startsWith("bob") ? Owner.BOB : Owner.SAMPLE;
        int tier = Character.getNumericValue(id.charAt(id.length() - 1));
        return infoOf(owner, tier);
    }

    public static String label(Owner owner, int tier) {
        return switch (owner) {
            case JAYJAY -> "JayJays Bohrer V" + tier;
            case BOB -> "Bobs Bohrer V" + tier;
            case SAMPLE -> "Samples Bohrer V" + tier;
        };
    }

    static int[] colors(Owner owner) {
        return switch (owner) {
            case JAYJAY -> new int[]{0xB51830, 0xFF8881};
            case BOB -> new int[]{0x2769D8, 0x8DE4FF};
            case SAMPLE -> new int[]{0xB84A08, 0xFFD08A};
        };
    }

    public static ItemStack create(DrillInfo info, NixoriaUtilsPlugin plugin) {
        ItemStack stack = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        int[] c = colors(info.owner());
        meta.setItemModel(new NamespacedKey("nixoria_drills", drillId(info.owner(), info.tier())));
        meta.setEnchantmentGlintOverride(false);
        meta.displayName(TextUtil.gradient(label(info.owner(), info.tier()), c[0], c[1]));
        int diameter = info.radius() * 2 + 1;
        NamedTextColor bonusColor = switch (info.owner()) {
            case JAYJAY -> NamedTextColor.RED;
            case BOB -> NamedTextColor.AQUA;
            case SAMPLE -> NamedTextColor.GOLD;
        };
        String bonus = switch (info.owner()) {
            case JAYJAY -> "Redstone: Glück 10";
            case BOB -> "Diamanten: Glück 10";
            case SAMPLE -> "Alle Erze: Glück 5";
        };
        meta.lore(java.util.List.of(
            TextUtil.plain("Normaler Modus: Effizienz " + info.efficiency() + " | " + diameter + "×" + diameter, NamedTextColor.GRAY),
            TextUtil.plain("Immer: Haltbarkeit 10 | Mending", NamedTextColor.GRAY),
            TextUtil.plain(bonus, bonusColor),
            TextUtil.plain("Sneaken + Rechtsklick: Modus umschalten", NamedTextColor.YELLOW),
            TextUtil.plain("2. Modus: 1×1 | Effizienz 5", NamedTextColor.GRAY)));
        meta.getPersistentDataContainer().set(
                new NamespacedKey(plugin, "nixoria_drill"), PersistentDataType.STRING,
                drillId(info.owner(), info.tier()));
        stack.setItemMeta(meta);
        // Startwerte wie in der Mod (Glück 0 außerhalb des Abbaus).
        sync(stack, info, 0);
        return stack;
    }

    public static DrillInfo infoOfStack(ItemStack stack, NixoriaUtilsPlugin plugin) {
        if (stack == null || stack.getType() != Material.NETHERITE_PICKAXE) return null;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return null;
        String id = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "nixoria_drill"), PersistentDataType.STRING);
        if (id == null) return null;
        DrillInfo info = parse(id);
        // Nur echte Nixoria-Bohrer (Basis + Tag) — kein Vanilla-Netherite-Pickaxe.
        if (info == null) return null;
        return info;
    }

    public static boolean isSingle(ItemStack stack, NixoriaUtilsPlugin plugin) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        Boolean v = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "nixoria_single"), PersistentDataType.BOOLEAN);
        return Boolean.TRUE.equals(v);
    }

    static void setSingle(ItemStack stack, boolean enabled, NixoriaUtilsPlugin plugin) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(
                new NamespacedKey(plugin, "nixoria_single"), PersistentDataType.BOOLEAN, enabled);
        stack.setItemMeta(meta);
    }

    /** Hält Effizienz/Haltbarkeit/Mending/Glück wie in DrillItem.sync. */
    public static void sync(ItemStack stack, DrillInfo info, int fortune) {
        if (stack == null || stack.getType().isAir()) return;
        int level = isSingle(stack, NixoriaUtilsPlugin.getInstance()) ? 5 : info.efficiency();
        setEnchant(stack, Enchantment.EFFICIENCY, level);
        setEnchant(stack, Enchantment.UNBREAKING, 10);
        setEnchant(stack, Enchantment.MENDING, 1);
        setEnchant(stack, Enchantment.FORTUNE, fortune);
        // Silk Touch würde mit den erzabhängigen Glück-Boni kollidieren (wie in der Mod).
        stack.removeEnchantment(Enchantment.SILK_TOUCH);
    }

    static void setEnchant(ItemStack stack, Enchantment ench, int level) {
        if (stack.getEnchantmentLevel(ench) == level) return;
        if (level <= 0) stack.removeEnchantment(ench);
        else stack.addEnchantment(ench, level);
    }

    public static int fortuneFor(DrillInfo info, Block block) {
        Material t = block.getType();
        return switch (info.owner()) {
            case JAYJAY -> isRedstoneOre(t) ? 10 : 0;
            case BOB -> isDiamondOre(t) ? 10 : 0;
            case SAMPLE -> isAnyOre(t) ? 5 : 0;
        };
    }

    static boolean isRedstoneOre(Material t) {
        return t == Material.REDSTONE_ORE || t == Material.DEEPSLATE_REDSTONE_ORE;
    }

    static boolean isDiamondOre(Material t) {
        return t == Material.DIAMOND_ORE || t == Material.DEEPSLATE_DIAMOND_ORE;
    }

    static boolean isAnyOre(Material t) {
        return t == Material.COAL_ORE || t == Material.DEEPSLATE_COAL_ORE
            || t == Material.IRON_ORE || t == Material.DEEPSLATE_IRON_ORE
            || t == Material.COPPER_ORE || t == Material.DEEPSLATE_COPPER_ORE
            || t == Material.GOLD_ORE || t == Material.DEEPSLATE_GOLD_ORE
            || t == Material.NETHER_GOLD_ORE
            || t == Material.REDSTONE_ORE || t == Material.DEEPSLATE_REDSTONE_ORE
            || t == Material.LAPIS_ORE || t == Material.DEEPSLATE_LAPIS_ORE
            || t == Material.DIAMOND_ORE || t == Material.DEEPSLATE_DIAMOND_ORE
            || t == Material.EMERALD_ORE || t == Material.DEEPSLATE_EMERALD_ORE
            || t == Material.NETHER_QUARTZ_ORE;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!NixoriaConfig.isEnabled()) return;
        Player player = event.getPlayer();
        ItemStack stack = player.getInventory().getItemInMainHand();
        DrillInfo info = infoOfStack(stack, plugin);
        if (info == null) return;
        if (expanding.contains(player.getUniqueId())) return;
        Block block = event.getBlock();
        // Glück für diesen Block setzen (wirkt auf die Drops), danach zurücksetzen.
        sync(stack, info, fortuneFor(info, block));
        // Flächenabbau erst nach dem Hauptblock (wie AFTER in der Mod).
        if (isSingle(stack, plugin)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> sync(stack, info, 0), 1L);
            return;
        }
        BlockFace face = faceOf(player, block);
        int radius = info.radius();
        int verticalShift = 0;
        if (info.tier() == 3 && face != BlockFace.UP && face != BlockFace.DOWN
                && (block.getY() == player.getLocation().getBlockY() + 1
                    || block.getY() == (int) Math.floor(player.getEyeLocation().getY()))) {
            verticalShift = player.getLocation().getBlockY() + radius - block.getY();
        }
        final int shift = verticalShift;
        final BlockFace f = face;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            expanding.add(player.getUniqueId());
            try {
                for (int u = -radius; u <= radius; u++) {
                    for (int v = -radius; v <= radius; v++) {
                        if (player.getInventory().getItemInMainHand() != stack || stack.getType().isAir()) return;
                        Block target = switch (f) {
                            case NORTH, SOUTH -> block.getRelative(u, v + shift, 0);
                            case EAST, WEST -> block.getRelative(0, u + shift, v);
                            case UP, DOWN -> block.getRelative(u, 0, v);
                            default -> block.getRelative(u, v + shift, 0);
                        };
                        if (target.equals(block)) continue;
                        if (!target.getWorld().getWorldBorder().isInside(target.getLocation())) continue;
                        if (!target.getWorld().isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) continue;
                        if (target.getType().isAir()) continue;
                        if (target.getType().getHardness() < 0) continue;
                        if (target.getState() instanceof org.bukkit.block.TileState) continue;
                        if (!stack.isSuitableFor(target)) continue;
                        // Schutz-Plugins (WorldGuard etc.) über BlockBreakEvent abbilden:
                        // breakNaturally feuert selbst BlockBreakEvent; der Guard oben
                        // verhindert Rekursion, fremde Schutz-Checks bleiben Vanilla.
                        target.breakNaturally(stack);
                    }
                }
            } finally {
                expanding.remove(player.getUniqueId());
                sync(stack, info, 0);
            }
        }, 1L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> sync(stack, info, 0), 2L);
    }

    static BlockFace faceOf(Player player, Block block) {
        RayTraceResult hit = player.rayTraceBlocks(6.0);
        if (hit != null && hit.getHitBlock() != null && hit.getHitBlock().equals(block)
                && hit.getHitBlockFace() != null) {
            return hit.getHitBlockFace();
        }
        BlockFace facing = player.getFacing();
        // Wie in der Mod: Blickrichtung → gegenüberliegende Fläche.
        return switch (facing) {
            case NORTH -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.NORTH;
            case EAST -> BlockFace.WEST;
            case WEST -> BlockFace.EAST;
            case UP -> BlockFace.DOWN;
            case DOWN -> BlockFace.UP;
            default -> BlockFace.SOUTH;
        };
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != PlayerInteractEvent.Action.RIGHT_CLICK_AIR
                && event.getAction() != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!player.isSneaking()) return;
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        ItemStack stack = player.getInventory().getItemInMainHand();
        DrillInfo info = infoOfStack(stack, plugin);
        if (info == null) return;
        if (!NixoriaConfig.isEnabled()) {
            event.setCancelled(true);
            return;
        }
        long now = System.currentTimeMillis();
        Long until = toggleCooldown.get(player.getUniqueId());
        if (until != null && now < until) {
            event.setCancelled(true);
            return;
        }
        toggleCooldown.put(player.getUniqueId(), now + 300);
        boolean next = !isSingle(stack, plugin);
        setSingle(stack, next, plugin);
        sync(stack, info, 0);
        int diameter = info.radius() * 2 + 1;
        player.sendActionBar(Component.text(next
                ? "2. Modus: 1×1 | Effizienz 5"
                : "Normaler Modus: " + diameter + "×" + diameter + " | Effizienz " + info.efficiency()));
        event.setCancelled(true);
    }

    /** Periodischer Abgleich wie inventoryTick in der Mod (1× pro Sekunde). */
    public void startSyncTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!NixoriaConfig.isEnabled()) return;
            for (Player player : Bukkit.getOnlinePlayers()) {
                ItemStack stack = player.getInventory().getItemInMainHand();
                DrillInfo info = infoOfStack(stack, plugin);
                if (info != null) sync(stack, info, 0);
            }
        }, 20L, 20L);
    }

    /** Alle 39 IDs für Tab-Vervollständigung (9 Bohrer + 30 Custom-Items). */
    public static java.util.List<String> allIds() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (Owner owner : Owner.values()) {
            for (int tier = 1; tier <= 3; tier++) ids.add(drillId(owner, tier));
        }
        WeaponCatalog.ALL.forEach(s -> ids.add(s.id()));
        return ids;
    }
}
