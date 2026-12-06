package net.nixoria.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.nixoria.NixoriaUtilsPlugin;
import net.nixoria.catalog.WeaponCatalog;
import net.nixoria.config.NixoriaConfig;
import net.nixoria.drill.DrillManager;
import net.nixoria.gui.NixoriaMenu;
import net.nixoria.soulbound.SoulboundManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Alle Befehle — Port von CustomItems / ItemsMenu / NixoriaConfig / Soulbound Befehlen.
 * In der Mod sind alle Befehle OP-only (hasPermissionLevel(3)). Im Plugin: Permission "nixoria.op" (default op).
 * Aliase: /itemselector, /nixoria, /nu, /soulbind, /customitems.
 */
public final class NixoriaCommands implements CommandExecutor, TabCompleter {
    private final NixoriaUtilsPlugin plugin;
    private final NixoriaMenu menu;
    private final SoulboundManager soulbound;

    public NixoriaCommands(NixoriaUtilsPlugin plugin, NixoriaMenu menu, SoulboundManager soulbound) {
        this.plugin = plugin;
        this.menu = menu;
        this.soulbound = soulbound;
    }

    static boolean isOp(CommandSender sender) {
        return sender.hasPermission("nixoria.op");
    }

    static void deny(CommandSender sender) {
        sender.sendMessage("§cKeine Berechtigung. §7(nixoria.op)");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase();
        return switch (name) {
            case "itemselector" -> handleItemSelector(sender);
            case "nixoria" -> handleNixoria(sender, args);
            case "nu" -> handleNu(sender, args);
            case "soulbind" -> handleSoulbind(sender, args);
            case "customitems" -> handleCustomItems(sender, args);
            default -> false;
        };
    }

    boolean handleItemSelector(CommandSender sender) {
        if (!isOp(sender)) { deny(sender); return true; }
        if (!(sender instanceof Player player)) { sender.sendMessage("§cNur für Spieler."); return true; }
        menu.openDrills(player);
        return true;
    }

    boolean handleNixoria(CommandSender sender, String[] args) {
        if (!isOp(sender)) { deny(sender); return true; }
        if (!(sender instanceof Player player)) { sender.sendMessage("§cNur für Spieler."); return true; }
        if (args.length == 0) { menu.openDrills(player); return true; }
        if (args[0].equalsIgnoreCase("items")) { menu.openDrills(player); return true; }
        if (args[0].equalsIgnoreCase("give")) {
            if (args.length < 2) {
                sender.sendMessage("§eBenutzung: §f/nixoria give <Item>");
                return true;
            }
            giveTo(player, player, args[1], sender);
            return true;
        }
        sender.sendMessage("§eBenutzung: §f/nixoria [items|give <Item>]");
        return true;
    }

    boolean handleNu(CommandSender sender, String[] args) {
        if (args.length == 0) return handleNuHelp(sender);
        // help/reload/info sind auch ohne OP lesbar — wie in der Mod (Befehle selbst sind OP, aber help/info schadet nicht).
        // Wir halten uns an die Vorgabe: alle Befehle nixoria.op.
        String sub = args[0].toLowerCase();
        return switch (sub) {
            case "help" -> handleNuHelp(sender);
            case "reload" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                NixoriaConfig.reload();
                sender.sendMessage("§aNixoria-Utils neu geladen. §7Status: " + (NixoriaConfig.isEnabled() ? "§aaktiv" : "§cdeaktiviert"));
                yield true;
            }
            case "disablemod" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                NixoriaConfig.setEnabled(false);
                Bukkit.broadcast(Component.text("§7Die Nixoria-Utils wurden §cdeaktiviert§7. Spezialfähigkeiten, Bohrer-Flächenabbau, Moduswechsel, Menü und neue Item-Ausgabe/Soulbind sind pausiert."));
                yield true;
            }
            case "enablemod" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                NixoriaConfig.setEnabled(true);
                Bukkit.broadcast(Component.text("§aDie Nixoria-Utils wurden aktiviert§7. Alle Funktionen sind wieder verfügbar."));
                yield true;
            }
            case "itemmenu", "items" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                if (!(sender instanceof Player p)) { sender.sendMessage("§cNur für Spieler."); yield true; }
                menu.openDrills(p);
                yield true;
            }
            case "drills" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                if (!(sender instanceof Player p)) { sender.sendMessage("§cNur für Spieler."); yield true; }
                menu.openDrills(p);
                yield true;
            }
            case "info" -> {
                if (args.length >= 2) handleInfo(sender, args[1]);
                else handleNuHelp(sender);
                yield true;
            }
            case "give" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                if (args.length < 3) { sender.sendMessage("§eBenutzung: §f/nu give <Spieler> <Item>"); yield true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§cSpieler nicht gefunden: " + args[1]); yield true; }
                giveTo(target, target, args[2], sender);
                yield true;
            }
            case "remove" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                if (args.length < 3) { sender.sendMessage("§eBenutzung: §f/nu remove <Spieler> <Item>"); yield true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§cSpieler nicht gefunden: " + args[1]); yield true; }
                int removed = soulbound.removeFromInventory(target, args[2], 64);
                if (removed == 0) sender.sendMessage("§7Nichts entfernt (Item nicht im Inventar oder unbekannte ID).");
                else sender.sendMessage("§a" + removed + "× " + args[2] + " §7von " + target.getName() + " entfernt.");
                yield true;
            }
            case "soulbind" -> {
                if (!isOp(sender)) { deny(sender); yield true; }
                if (args.length < 2) { sender.sendMessage("§eBenutzung: §f/nu soulbind add/remove [Spieler]"); yield true; }
                handleSoulbindInner(sender, args[1], args.length >= 3 ? args[2] : null);
                yield true;
            }
            default -> handleNuHelp(sender);
        };
    }

    boolean handleNuHelp(CommandSender sender) {
        sender.sendMessage("§6§lNixoria Utils §7— Befehle (OP, nixoria.op):");
        sender.sendMessage("§e/nu help §7— Diese Hilfe");
        sender.sendMessage("§e/nu reload §7— Konfiguration neu laden");
        sender.sendMessage("§e/nu disablemod §7— Mod-Funktionen pausieren");
        sender.sendMessage("§e/nu enablemod §7— Mod-Funktionen fortsetzen");
        sender.sendMessage("§e/nu itemmenu §7— Item-Menü öffnen");
        sender.sendMessage("§e/nu drills §7— Bohrer-Menü öffnen");
        sender.sendMessage("§e/nu info <Item> §7— Item-Details (39 Items)");
        sender.sendMessage("§e/nu give <Spieler> <Item> §7— Item geben");
        sender.sendMessage("§e/nu remove <Spieler> <Item> §7— Item entfernen");
        sender.sendMessage("§e/nu soulbind add/remove [Spieler] §7— Soulbound setzen/entfernen");
        sender.sendMessage("§e/itemselector §7— OP-Menü");
        sender.sendMessage("§e/soulbind add/remove [Spieler] §7— Soulbound");
        sender.sendMessage("§e/customitems give/remove <Spieler> <Item> §7— Custom-Items");
        return true;
    }

    void handleInfo(CommandSender sender, String id) {
        WeaponCatalog.Spec spec = WeaponCatalog.byId(id).orElse(null);
        if (spec != null) {
            sender.sendMessage("§6" + spec.label() + " §7(" + spec.id() + ") — " + spec.group());
            sender.sendMessage("§7" + spec.description());
            sender.sendMessage("§bFähigkeit: §f" + spec.ability());
            sender.sendMessage("§7Abklingzeit: " + (spec.cooldownTicks() / 20) + " s | Seltenheit: " + spec.rarity());
            sender.sendMessage("§7Verzauberungen: " + spec.enchantments());
            return;
        }
        DrillManager.DrillInfo info = DrillManager.parse(id);
        if (info != null) {
            sender.sendMessage("§6" + DrillManager.label(info.owner(), info.tier()) + " §7(" + id + ")");
            sender.sendMessage("§7Effizienz " + info.efficiency() + " | " + (info.radius() * 2 + 1) + "×" + (info.radius() * 2 + 1) + " | Haltbarkeit 10 | Mending");
            return;
        }
        sender.sendMessage("§cUnbekannte ID: " + id + " §7— /nu info ohne Argument listet alle.");
        sender.sendMessage("§7Bohrer: " + String.join(", ", DrillManager.allIds().subList(0, 9)));
        sender.sendMessage("§7Items: " + WeaponCatalog.ALL.stream().map(WeaponCatalog.Spec::id).collect(Collectors.joining(", ")));
    }

    boolean handleSoulbind(CommandSender sender, String[] args) {
        if (!isOp(sender)) { deny(sender); return true; }
        if (args.length < 1) { sender.sendMessage("§eBenutzung: §f/soulbind add/remove [Spieler]"); return true; }
        handleSoulbindInner(sender, args[0], args.length >= 2 ? args[1] : null);
        return true;
    }

    void handleSoulbindInner(CommandSender sender, String action, String targetName) {
        Player target;
        if (targetName != null) {
            target = Bukkit.getPlayerExact(targetName);
            if (target == null) { sender.sendMessage("§cSpieler nicht gefunden: " + targetName); return; }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            sender.sendMessage("§cSpieler angeben: /soulbind add/remove <Spieler>");
            return;
        }
        ItemStack held = target.getInventory().getItemInMainHand();
        if (held.getType().isAir()) { sender.sendMessage("§c" + target.getName() + " hält nichts in der Haupthand."); return; }
        if (action.equalsIgnoreCase("add")) {
            if (!NixoriaConfig.isEnabled()) { sender.sendMessage("§7Die Nixoria-Utils sind deaktiviert — keine neuen Soulbound-Bindungen."); return; }
            if (soulbound.bind(held)) sender.sendMessage("§aSoulbound gesetzt für " + target.getName() + ".");
            else sender.sendMessage("§7Bereits Soulbound oder nicht möglich.");
        } else if (action.equalsIgnoreCase("remove")) {
            if (soulbound.unbind(held)) sender.sendMessage("§aSoulbound entfernt für " + target.getName() + ".");
            else sender.sendMessage("§7Nicht Soulbound.");
        } else {
            sender.sendMessage("§eBenutzung: §f/soulbind add/remove [Spieler]");
        }
    }

    boolean handleCustomItems(CommandSender sender, String[] args) {
        if (!isOp(sender)) { deny(sender); return true; }
        if (args.length < 3) { sender.sendMessage("§eBenutzung: §f/customitems give/remove <Spieler> <Item>"); return true; }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) { sender.sendMessage("§cSpieler nicht gefunden: " + args[1]); return true; }
        if (args[0].equalsIgnoreCase("give")) {
            giveTo(target, target, args[2], sender);
        } else if (args[0].equalsIgnoreCase("remove")) {
            int removed = soulbound.removeFromInventory(target, args[2], 64);
            if (removed == 0) sender.sendMessage("§7Nichts entfernt.");
            else sender.sendMessage("§a" + removed + "× " + args[2] + " von " + target.getName() + " entfernt.");
        } else {
            sender.sendMessage("§eBenutzung: §f/customitems give/remove <Spieler> <Item>");
        }
        return true;
    }

    void giveTo(Player target, Player receiver, String id, CommandSender feedback) {
        if (!NixoriaConfig.isEnabled()) { feedback.sendMessage("§7Die Nixoria-Utils sind deaktiviert — keine neue Item-Ausgabe."); return; }
        ItemStack stack = resolve(id);
        if (stack == null) {
            feedback.sendMessage("§cUnbekannte ID: " + id);
            feedback.sendMessage("§7Verfügbar (39): " + String.join(", ", DrillManager.allIds()));
            return;
        }
        var overflow = receiver.getInventory().addItem(stack);
        for (ItemStack rest : overflow.values()) receiver.getWorld().dropItem(receiver.getLocation(), rest);
        feedback.sendMessage("§a" + id + " §7an " + receiver.getName() + " gegeben.");
        if (feedback != receiver) receiver.sendMessage(Component.text("§aDu hast ").append(stack.displayName()).append(Component.text(" §aerhalten.")));
    }

    ItemStack resolve(String id) {
        DrillManager.DrillInfo drill = DrillManager.parse(id);
        if (drill != null) return DrillManager.create(drill, plugin);
        return WeaponCatalog.byId(id).map(s -> WeaponCatalog.create(s, false, plugin)).orElse(null);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!isOp(sender)) return List.of();
        String name = command.getName().toLowerCase();
        if (name.equals("nu")) {
            if (args.length == 1) return filter(List.of("help", "reload", "disablemod", "enablemod", "itemmenu", "drills", "info", "give", "remove", "soulbind"), args[0]);
            if (args.length == 2) {
                String sub = args[0].toLowerCase();
                if (sub.equals("info")) return filter(DrillManager.allIds(), args[1]);
                if (sub.equals("give") || sub.equals("remove")) return filterOnline(args[1]);
                if (sub.equals("soulbind")) return filter(List.of("add", "remove"), args[1]);
            }
            if (args.length == 3) {
                String sub = args[0].toLowerCase();
                if (sub.equals("give") || sub.equals("remove")) return filter(DrillManager.allIds(), args[2]);
                if (sub.equals("soulbind")) return filterOnline(args[2]);
            }
        }
        if (name.equals("nixoria")) {
            if (args.length == 1) return filter(List.of("items", "give"), args[0]);
            if (args.length == 2 && args[0].equalsIgnoreCase("give")) return filter(DrillManager.allIds(), args[1]);
        }
        if (name.equals("soulbind")) {
            if (args.length == 1) return filter(List.of("add", "remove"), args[0]);
            if (args.length == 2) return filterOnline(args[1]);
        }
        if (name.equals("customitems")) {
            if (args.length == 1) return filter(List.of("give", "remove"), args[0]);
            if (args.length == 2) return filterOnline(args[1]);
            if (args.length == 3) return filter(DrillManager.allIds(), args[2]);
        }
        return List.of();
    }

    static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase();
        return options.stream().filter(o -> o.toLowerCase().startsWith(p)).toList();
    }

    static List<String> filterOnline(String prefix) {
        String p = prefix.toLowerCase();
        return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase().startsWith(p)).toList();
    }
}
