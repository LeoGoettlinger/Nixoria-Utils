package net.nixoria.enchant;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.nixoria.NixoriaUtilsPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerFishEvent;
import org.bukkit.event.entity.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * Die 8 datengetriebenen Verzauberungen der Mod (nixoria_items: kernschliff, stahlhaut,
 * kantenschliff, zielkern, tiefenfang, koederfluss, stosskern, rune).
 *
 * In der Fabric-Mod sind das echte, datengetriebene Enchantments (data/nixoria_items/enchantment/*.json).
 * Ein Bukkit-Plugin kann keine neuen Enchantment-Typen registrieren — deshalb:
 *  - Vanilla-Verzauberungen werden als echte Enchantments gesetzt (siehe WeaponCatalog).
 *  - Custom-Verzauberungen stehen als Lore-Zeile + PDC-Tag "nixoria_ench" auf dem Item.
 *  - Effekte werden in Listenern nachgebaut, wo Bukkit das erlaubt:
 *      Kantenschliff: +1,0 / +0,75 pro Stufe Schaden (EntityDamageByEntityEvent)
 *      Zielkern:      +1,5 / +1,0 pro Stufe Pfeilschaden (nur Pfeile)
 *      Stoßkern:      +0,4 / +0,35 pro Stufe Rückstoß
 *      Stahlhaut:     15 % / +10 % pro Stufe Haltbarkeitsschutz (PlayerItemDamageEvent)
 *      Tiefenfang:    +1 / +1 pro Stufe Fangglück (PlayerFishEvent-Chance)
 *      Kernschliff (Mining-Effizienz) und Rune (Bewegungsgeschwindigkeit) sowie
 *      Köderfluss (Angelzeit) haben keine Bukkit-Entsprechung und werden über das
 *      optionale Datapack (plugin/src/main/resources/datapack) als echte Enchantments
 *      bereitgestellt — siehe README. Vanilla-Effizienz auf den Items deckt den
 *      größten Teil von Kernschliff bereits ab.
 */
public final class CustomEnchantments implements Listener {
    private static final Set<String> CUSTOM = Set.of(
            "kernschliff", "stahlhaut", "kantenschliff", "zielkern",
            "tiefenfang", "koederfluss", "stosskern", "rune");

    private final NixoriaUtilsPlugin plugin;

    public CustomEnchantments(NixoriaUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    public static boolean isCustom(String id) {
        return CUSTOM.contains(id);
    }

    public static String displayName(String id) {
        return switch (id) {
            case "kernschliff" -> "Kernschliff";
            case "stahlhaut" -> "Stahlhaut";
            case "kantenschliff" -> "Kantenschliff";
            case "zielkern" -> "Zielkern";
            case "tiefenfang" -> "Tiefenfang";
            case "koederfluss" -> "Köderfluss";
            case "stosskern" -> "Stoßkern";
            case "rune" -> "Lebensrune";
            default -> id;
        };
    }

    /** Liest die Custom-Verzauberungen eines Items aus dem PDC-Tag ("kernschliff:1;..."). */
    public static Map<String, Integer> levelsOf(ItemStack stack, NixoriaUtilsPlugin plugin) {
        Map<String, Integer> out = new HashMap<>();
        if (stack == null || stack.getType().isAir()) return out;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return out;
        String raw = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "nixoria_ench"), PersistentDataType.STRING);
        if (raw == null || raw.isBlank()) return out;
        for (String pair : raw.split(";")) {
            String[] parts = pair.split(":");
            if (parts.length == 2) {
                try {
                    out.put(parts[0], Integer.parseInt(parts[1]));
                } catch (NumberFormatException ignored) {
                    // Unbekannte/fehlerhafte Einträge ignorieren.
                }
            }
        }
        return out;
    }

    public static int levelOf(ItemStack stack, NixoriaUtilsPlugin plugin, String id) {
        return levelsOf(stack, plugin).getOrDefault(id, 0);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity victim = event.getEntity();
        if (!(victim instanceof LivingEntity living)) return;
        if (damager instanceof Player player) {
            ItemStack held = player.getInventory().getItemInMainHand();
            Map<String, Integer> levels = levelsOf(held, plugin);
            int kante = levels.getOrDefault("kantenschliff", 0);
            if (kante > 0) {
                event.setDamage(event.getDamage() + 1.0 + 0.75 * (kante - 1));
            }
            int stoss = levels.getOrDefault("stosskern", 0);
            if (stoss > 0) {
                Vector push = living.getLocation().toVector()
                        .subtract(player.getLocation().toVector())
                        .setY(0).normalize().multiply(0.4 + 0.35 * (stoss - 1));
                living.setVelocity(living.getVelocity().add(push).add(new Vector(0, 0.1, 0)));
            }
        } else if (damager instanceof Arrow arrow && arrow.getShooter() instanceof Player shooter) {
            ItemStack held = shooter.getInventory().getItemInMainHand();
            int ziel = levelOf(held, plugin, "zielkern");
            if (ziel > 0) {
                event.setDamage(event.getDamage() + 1.5 + 1.0 * (ziel - 1));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        int stahl = levelOf(event.getItem(), plugin, "stahlhaut");
        if (stahl > 0) {
            double chance = 0.15 + 0.10 * (stahl - 1);
            if (Math.random() < chance) {
                event.setDamage(0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        Player player = event.getPlayer();
        int tiefen = levelOf(player.getInventory().getItemInMainHand(), plugin, "tiefenfang");
        if (tiefen > 0) {
            // Vanilla-Glück (luck_of_the_sea) wirkt bereits; Tiefenfang erhöht die
            // Schatz-Chance zusätzlich um 0,05 pro Stufe (Datapack: fishing_luck_bonus).
            event.setChance(Math.min(1.0, event.getChance() + 0.05 * tiefen));
        }
    }
}
