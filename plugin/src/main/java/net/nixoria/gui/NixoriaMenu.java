package net.nixoria.gui;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.nixoria.NixoriaUtilsPlugin;
import net.nixoria.catalog.WeaponCatalog;
import net.nixoria.config.NixoriaConfig;
import net.nixoria.drill.DrillManager;
import net.nixoria.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * OP-Item-Menüs — Port von ItemsMenu (54 Slots, DRILLS / TOOLS / COMBAT Tabs).
 * Tabs sind Klick-Buttons, nicht verschiebbar.
 */
public final class NixoriaMenu implements Listener {
    private static final Component TITLE_DRILLS = Component.text("Nixoria — Bohrer")
            .color(NamedTextColor.GOLD).decorate(TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false);
    private static final Component TITLE_TOOLS = Component.text("Nixoria — Werkzeuge")
            .color(NamedTextColor.GREEN).decorate(TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false);
    private static final Component TITLE_COMBAT = Component.text("Nixoria — Kampf")
            .color(NamedTextColor.RED).decorate(TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false);

    private final NixoriaUtilsPlugin plugin;

    public NixoriaMenu(NixoriaUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    public void openDrills(Player player) {
        if (!NixoriaConfig.isEnabled()) {
            player.sendMessage(Component.text("§7Die Nixoria-Utils sind deaktiviert. §e/nu enablemod §7zum Aktivieren."));
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_DRILLS);
        fillDrills(inv);
        player.openInventory(inv);
    }

    public void openTools(Player player) {
        if (!NixoriaConfig.isEnabled()) {
            player.sendMessage(Component.text("§7Die Nixoria-Utils sind deaktiviert."));
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_TOOLS);
        fillTools(inv);
        player.openInventory(inv);
    }

    public void openCombat(Player player) {
        if (!NixoriaConfig.isEnabled()) {
            player.sendMessage(Component.text("§7Die Nixoria-Utils sind deaktiviert."));
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_COMBAT);
        fillCombat(inv);
        player.openInventory(inv);
    }

    void fillDrills(Inventory inv) {
        int slot = 10;
        for (DrillManager.Owner owner : DrillManager.Owner.values()) {
            for (int tier = 1; tier <= 3; tier++) {
                DrillManager.DrillInfo info = DrillManager.infoOf(owner, tier);
                ItemStack preview = DrillManager.create(info, plugin);
                // Preview: nicht bindbar, Klick gibt echtes Item.
                inv.setItem(slot++, preview);
                if (slot % 9 == 8) slot += 2;
            }
        }
        inv.setItem(45, tab(Material.IRON_PICKAXE, "Bohrer", NamedTextColor.GOLD, true));
        inv.setItem(46, tab(Material.IRON_AXE, "Werkzeuge", NamedTextColor.GREEN, false));
        inv.setItem(47, tab(Material.IRON_SWORD, "Kampf", NamedTextColor.RED, false));
        inv.setItem(53, closeButton());
    }

    void fillTools(Inventory inv) {
        int slot = 10;
        for (WeaponCatalog.Spec spec : WeaponCatalog.group(WeaponCatalog.Group.TOOLS)) {
            inv.setItem(slot++, WeaponCatalog.create(spec, true, plugin));
            if (slot % 9 == 8) slot += 2;
        }
        inv.setItem(45, tab(Material.IRON_PICKAXE, "Bohrer", NamedTextColor.GOLD, false));
        inv.setItem(46, tab(Material.IRON_AXE, "Werkzeuge", NamedTextColor.GREEN, true));
        inv.setItem(47, tab(Material.IRON_SWORD, "Kampf", NamedTextColor.RED, false));
        inv.setItem(53, closeButton());
    }

    void fillCombat(Inventory inv) {
        int slot = 10;
        for (WeaponCatalog.Spec spec : WeaponCatalog.group(WeaponCatalog.Group.COMBAT)) {
            inv.setItem(slot++, WeaponCatalog.create(spec, true, plugin));
            if (slot % 9 == 8) slot += 2;
        }
        inv.setItem(45, tab(Material.IRON_PICKAXE, "Bohrer", NamedTextColor.GOLD, false));
        inv.setItem(46, tab(Material.IRON_AXE, "Werkzeuge", NamedTextColor.GREEN, false));
        inv.setItem(47, tab(Material.IRON_SWORD, "Kampf", NamedTextColor.RED, true));
        inv.setItem(53, closeButton());
    }

    static ItemStack tab(Material mat, String name, NamedTextColor color, boolean active) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.plain((active ? "▶ " : "") + name, color));
            if (active) meta.setEnchantmentGlintOverride(true);
            meta.lore(List.of(TextUtil.plain(active ? "Aktuell" : "Klicken zum Wechseln", NamedTextColor.GRAY)));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    static ItemStack closeButton() {
        ItemStack stack = new ItemStack(Material.BARRIER);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.plain("Schließen", NamedTextColor.RED));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    boolean isNixoriaInventory(Inventory inv) {
        if (inv == null) return false;
        Component title = inv.getType().isCreatable() ? null : null; // Paper ViewTitle über InventoryView.
        // Fallback: Größe + Tab-Slots erkennen.
        if (inv.getSize() != 54) return false;
        ItemStack tab = inv.getItem(45);
        if (tab == null) return false;
        // Tab-Slot 45 ist immer gesetzt in unseren Menüs.
        return tab.getType() == Material.IRON_PICKAXE || tab.getType() == Material.IRON_AXE || tab.getType() == Material.IRON_SWORD;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Inventory top = event.getView().getTopInventory();
        // Nur in unseren 54-Slot-Menüs abfangen.
        if (top.getSize() != 54) return;
        if (top.getItem(45) == null || top.getItem(53) == null) return;
        // Bottom-Inventory-Klicks (Spieler-Inventar) nicht blockieren, wenn es kein Drag ist.
        boolean isTop = event.getClickedInventory() == top;
        if (!isTop && event.getClick().isShiftClick()) {
            event.setCancelled(true);
            return;
        }
        if (!isTop) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) return;
        int slot = event.getSlot();
        if (slot == 53) {
            player.closeInventory();
            return;
        }
        if (slot == 45) { openDrills(player); return; }
        if (slot == 46) { openTools(player); return; }
        if (slot == 47) { openCombat(player); return; }
        // Item-Slots: echtes Item geben.
        if (!NixoriaConfig.isEnabled()) {
            player.sendMessage(Component.text("§7Die Nixoria-Utils sind deaktiviert."));
            return;
        }
        ItemStack give = null;
        // Bohrer haben keine PDC im Preview — anhand des Namens + Lore identifizieren geht über Position.
        // Stattdessen: Preview-Stack neu als echtes Item bauen.
        // Position → ID Mapping wie in fill*.
        if (slot >= 10 && slot <= 16) {
            // Fallback: Material + DisplayName vergleichen — Bohrer sind NETHERITE_PICKAXE.
            if (clicked.getType() == Material.NETHERITE_PICKAXE) {
                String id = idFromDrillSlot(slot);
                if (id != null) {
                    DrillManager.DrillInfo info = DrillManager.parse(id);
                    if (info != null) give = DrillManager.create(info, plugin);
                }
            }
        }
        if (give == null) {
            // Custom-Items: PDC ist im Preview nicht gesetzt — per DisplayName-Match.
            // Besser: Slot → Spec Mapping.
            WeaponCatalog.Spec spec = specFromSlot(player.getOpenInventory().getTopInventory(), slot);
            if (spec != null) give = WeaponCatalog.create(spec, false, plugin);
            else if (clicked.getType() != Material.AIR) {
                // Fallback: Preview-Stack als Basis nehmen und PDC nachrüsten (für Tab-Buttons irrelevant, aber schadet nicht).
                // Für Bohrer/Custom-Items haben wir oben bereits gemappt; hier nur für unbekannte Fälle.
                return;
            }
        }
        if (give != null) {
            var overflow = player.getInventory().addItem(give);
            for (ItemStack rest : overflow.values()) player.getWorld().dropItem(player.getLocation(), rest);
            player.sendMessage(Component.text("§aErhalten: ").append(give.displayName()));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getSize() != 54) return;
        if (event.getView().getTopInventory().getItem(45) == null) return;
        event.setCancelled(true);
    }

    String idFromDrillSlot(int slot) {
        // fillDrills: slot 10,11,12 | 19,20,21 | 28,29,30
        int[] slots = {10, 11, 12, 19, 20, 21, 28, 29, 30};
        String[] ids = {
            "jayjay_drill_v1", "jayjay_drill_v2", "jayjay_drill_v3",
            "bob_drill_v1", "bob_drill_v2", "bob_drill_v3",
            "sample_drill_v1", "sample_drill_v2", "sample_drill_v3"
        };
        for (int i = 0; i < slots.length; i++) if (slots[i] == slot) return ids[i];
        return null;
    }

    WeaponCatalog.Spec specFromSlot(Inventory inv, int slot) {
        // TOOLS/COMBAT belegen ab Slot 10, 2 Spalten Rand (8 = Rand, 9 = nächste Zeile).
        // Einfacher: Inv-Titel unterscheiden.
        boolean isTools = isToolsInventory(inv);
        boolean isCombat = isCombatInventory(inv);
        if (!isTools && !isCombat) return null;
        List<WeaponCatalog.Spec> list = isTools
                ? WeaponCatalog.group(WeaponCatalog.Group.TOOLS)
                : WeaponCatalog.group(WeaponCatalog.Group.COMBAT);
        int[] slots = slotsFor(list.size());
        for (int i = 0; i < slots.length && i < list.size(); i++) if (slots[i] == slot) return list.get(i);
        return null;
    }

    int[] slotsFor(int count) {
        List<Integer> out = new ArrayList<>();
        int slot = 10;
        for (int i = 0; i < count; i++) {
            out.add(slot++);
            if (slot % 9 == 8) slot += 2;
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    boolean isToolsInventory(Inventory inv) {
        ItemStack tab = inv.getItem(46);
        if (tab == null || tab.getItemMeta() == null) return false;
        Boolean glint = tab.getItemMeta().getEnchantmentGlintOverride();
        return Boolean.TRUE.equals(glint) && tab.getType() == Material.IRON_AXE;
    }

    boolean isCombatInventory(Inventory inv) {
        ItemStack tab = inv.getItem(47);
        if (tab == null || tab.getItemMeta() == null) return false;
        Boolean glint = tab.getItemMeta().getEnchantmentGlintOverride();
        return Boolean.TRUE.equals(glint) && tab.getType() == Material.IRON_SWORD;
    }
}
