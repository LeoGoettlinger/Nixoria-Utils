package net.nixoria.soulbound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.nixoria.NixoriaUtilsPlugin;
import net.nixoria.config.NixoriaConfig;
import net.nixoria.util.TextUtil;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Soulbound — Port von Soulbound / PlayerSoulboundMixin.
 * In der Mod: NBT "nixoria_soulbound" in CUSTOM_DATA, takeBound/remove vor
 * Vanilla-Drop, respawn COPY_FROM, overflow via offerOrDrop.
 * Im Plugin: PDC "nixoria_soulbound"=true, gebundene Stacks bleiben beim Tod
 * erhalten (keine Drops), beim Respawn wieder im Inventar. Bestehende Bindungen
 * gelten auch bei disabled Mod nicht abgemeldet — nur neue Bindungen werden blockiert.
 */
public final class SoulboundManager implements Listener {
    private final NixoriaUtilsPlugin plugin;
    private final NamespacedKey key;
    // UUID -> gebundene Items bis zum Respawn (inkl. Rüstung/Offhand).
    private final Map<UUID, List<ItemStack>> pending = new HashMap<>();

    public SoulboundManager(NixoriaUtilsPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "nixoria_soulbound");
    }

    public NamespacedKey key() {
        return key;
    }

    public boolean isBound(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return false;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        Boolean v = meta.getPersistentDataContainer().get(key, PersistentDataType.BOOLEAN);
        return Boolean.TRUE.equals(v);
    }

    public boolean bind(ItemStack stack) {
        if (!NixoriaConfig.isEnabled()) return false;
        if (stack == null || stack.getType().isAir()) return false;
        if (isBound(stack)) return false;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        meta.getPersistentDataContainer().set(key, PersistentDataType.BOOLEAN, true);
        // Lore-Zeile wie DrillTooltip / Soulbound.
        List<Component> lore = meta.lore();
        if (lore == null) lore = new ArrayList<>();
        else lore = new ArrayList<>(lore);
        Component tag = TextUtil.plain("Soulbound", NamedTextColor.GRAY);
        boolean already = lore.stream().anyMatch(c -> c.equals(tag));
        if (!already) lore.add(tag);
        meta.lore(lore);
        stack.setItemMeta(meta);
        return true;
    }

    public boolean unbind(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return false;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        if (!isBound(stack)) return false;
        meta.getPersistentDataContainer().remove(key);
        List<Component> lore = meta.lore();
        if (lore != null) {
            lore = new ArrayList<>(lore);
            lore.removeIf(c -> c.equals(TextUtil.plain("Soulbound", NamedTextColor.GRAY)));
            meta.lore(lore);
        }
        stack.setItemMeta(meta);
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        if (event.getKeepInventory()) return;
        Player player = event.getEntity();
        List<ItemStack> bound = new ArrayList<>();
        // Hauptinventar
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (isBound(stack)) {
                bound.add(stack.clone());
                player.getInventory().setItem(i, null);
            }
        }
        // Rüstung + Offhand separat (Paper 26: getContents enthält sie je nach Version nicht).
        var armor = player.getInventory().getArmorContents();
        boolean armorChanged = false;
        for (int i = 0; i < armor.length; i++) {
            if (isBound(armor[i])) {
                bound.add(armor[i].clone());
                armor[i] = null;
                armorChanged = true;
            }
        }
        if (armorChanged) player.getInventory().setArmorContents(armor);
        ItemStack off = player.getInventory().getItemInOffHand();
        if (isBound(off)) {
            bound.add(off.clone());
            player.getInventory().setItemInOffHand(null);
        }
        // Enderchest bleibt Vanilla (wie in der Mod — nur Spieler-Inventar wird geschützt).
        // Drops aus event.getDrops() zusätzlich filtern, falls andere Plugins dort bereits gebundene Items reingeschoben haben.
        event.getDrops().removeIf(this::isBound);
        if (!bound.isEmpty()) {
            pending.put(player.getUniqueId(), bound);
            player.sendMessage(Component.text("§7Soulbound-Items wurden für dich aufbewahrt und kehren beim Respawn zurück."));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        List<ItemStack> bound = pending.remove(player.getUniqueId());
        if (bound == null || bound.isEmpty()) return;
        // Einen Tick warten, damit das Inventar nach dem Respawn bereit ist.
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            for (ItemStack stack : bound) {
                HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
                for (ItemStack rest : overflow.values()) {
                    player.getWorld().dropItem(player.getLocation(), rest);
                }
            }
        }, 1L);
    }

    /** Für /nu remove / soulbind: inventarweite Suche. */
    public int removeFromInventory(Player player, String id, int amount) {
        int removed = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getSize() && removed < amount; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack == null || stack.getType().isAir()) continue;
            String stackId = stackId(stack);
            if (!id.equals(stackId)) continue;
            int take = Math.min(stack.getAmount(), amount - removed);
            stack.setAmount(stack.getAmount() - take);
            if (stack.getAmount() <= 0) inv.setItem(i, null);
            removed += take;
        }
        return removed;
    }

    String stackId(ItemStack stack) {
        if (stack == null) return "";
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return "";
        String drill = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "nixoria_drill"), PersistentDataType.STRING);
        if (drill != null) return drill;
        String weapon = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "nixoria_weapon"), PersistentDataType.STRING);
        if (weapon != null) return weapon;
        return "";
    }
}
