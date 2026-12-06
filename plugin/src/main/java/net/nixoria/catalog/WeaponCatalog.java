package net.nixoria.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.nixoria.NixoriaUtilsPlugin;
import net.nixoria.enchant.CustomEnchantments;
import net.nixoria.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Katalog der 30 Custom-Items — Port von CatalogEntries / WeaponCatalog / tools/item_designs.json.
 * In der Mod sind das Vanilla-Basisitems mit ITEM_MODEL-Komponente, CUSTOM_NAME,
 * Lore, PDC-Tag "nixoria_weapon" und echten (Vanilla + datengetriebenen) Verzauberungen.
 * Im Plugin: Vanilla-Basisitem + Custom Name (Verlauf) + Lore + PDC + item_model
 * (Texture Pack) + Vanilla-Verzauberungen; Custom-Verzauberungen als Lore + PDC
 * mit Listener-Effekten (siehe CustomEnchantments) und optionalem Datapack.
 */
public final class WeaponCatalog {
    private WeaponCatalog() {}

    public enum Group { TOOLS, COMBAT }

    public enum Skill {
        COPPER_RADAR, LUMBER_RUSH, SAND_DASH, FIELD_HEAL, FISH_LUCK, VINE_SHOT, DUSK_SLASH,
        IRON_FOCUS, MOSS_HEAL, SALT_MAGNET, SEED_MAGNET, PEARL_DIVE, SHARD_SHOT, CRYSTAL_RADAR,
        AMBER_GUARD, TIDE, BASALT_WAVE, FROST_FIELD, SOLAR_HARVEST, LAVA_CORE, STORM_CUT,
        MIST_ARROW, GLACIER_FOCUS, SHADOW_STEP, GUARDIAN, OBSIDIAN_CLEAVE, LIGHTNING,
        GRAVITY_SMASH, ECLIPSE, AETHER_RADAR
    }

    public record Spec(String id, String label, String material, Group group, Skill skill,
                       float damage, double range, int cooldownTicks,
                       String rarity, int dark, int light, String enchantments,
                       String description, String ability) {}

    public static final List<Spec> ALL = List.of(
        new Spec("kupfersucher", "Kupfersucher", "stone_pickaxe", Group.TOOLS, Skill.COPPER_RADAR, 0f, 8, 360, "BASIS", 0x9B4D2B, 0xF4A46B, "kernschliff:1;efficiency:5;unbreaking:3", "Ein solider Einstieg für den Bergbau.", "Kupferradar: zeigt das nächste Kupfererz im Radius 8."),
        new Spec("forstaxt", "Forstaxt", "iron_axe", Group.TOOLS, Skill.LUMBER_RUSH, 0f, 0, 400, "BASIS", 0x416F35, 0xB9DC79, "kernschliff:1;efficiency:5;unbreaking:3;stahlhaut:1", "Das Werkzeug der jungen Holzfäller.", "Holzfällerrausch: 10 s Eile I und Schnelligkeit I."),
        new Spec("sandgleiter", "Sandgleiter", "iron_shovel", Group.TOOLS, Skill.SAND_DASH, 0f, 0, 300, "BASIS", 0xA47740, 0xFFE0A0, "kernschliff:1;efficiency:5;unbreaking:3", "Eine schmale Schaufel für weichen Boden.", "Dünensprung: Vorwärtsschub und 5 s sanfter Fall."),
        new Spec("feldklinge", "Feldklinge", "iron_hoe", Group.TOOLS, Skill.FIELD_HEAL, 0f, 0, 440, "BASIS", 0x678B31, 0xE0E891, "stahlhaut:2;efficiency:5;unbreaking:3", "Schlichtes, langlebiges Werkzeug für Felder.", "Feldpflege: 6 s Regeneration I; pflanzt reife Feldfrüchte mit Saatgut nach."),
        new Spec("seefaden", "Seefaden", "fishing_rod", Group.TOOLS, Skill.FISH_LUCK, 0f, 0, 480, "BASIS", 0x356B8D, 0x9BD7F8, "tiefenfang:2;koederfluss:1;lure:3;luck_of_the_sea:3;unbreaking:3", "Für ruhige Stunden am Wasser.", "Fischerglück: 20 s Glück II und Wasseratmung."),
        new Spec("waldspanner", "Waldspanner", "bow", Group.COMBAT, Skill.VINE_SHOT, 6f, 16, 300, "BASIS", 0x356D42, 0xA1DC91, "zielkern:2;power:4;unbreaking:3", "Aus biegsamem Holz und grüner Faser.", "Rankenschuss: 3 Herzen Rohschaden und 4 s Verlangsamung."),
        new Spec("daemmerstahl", "Dämmerstahl", "iron_sword", Group.COMBAT, Skill.DUSK_SLASH, 7f, 5, 280, "BASIS", 0x6468A5, 0xC0C9FF, "kantenschliff:2;sharpness:4;unbreaking:3", "Eine einfache Klinge mit sauberem Schliff.", "Dämmerhieb: 3,5 Herzen Rohschaden; heilt bei Treffer 1 Herz."),
        new Spec("eisenkern", "Eisenkern", "iron_pickaxe", Group.TOOLS, Skill.IRON_FOCUS, 0f, 0, 400, "SELTEN", 0x6B788A, 0xC9D9E7, "kernschliff:2;efficiency:5;unbreaking:3", "Verstärkter Eisenkopf mit gebürsteten Kanten.", "Eisenfokus: 12 s Eile I und Nachtsicht."),
        new Spec("mooshacker", "Mooshacker", "iron_axe", Group.TOOLS, Skill.MOSS_HEAL, 0f, 0, 500, "SELTEN", 0x457E52, 0xBAF2A5, "kernschliff:2;efficiency:5;unbreaking:3;stahlhaut:2", "Ein kompakter Kopf mit Moosbesatz.", "Moosheilung: heilt 2 Herzen und entfernt Gift."),
        new Spec("salzspaten", "Salzspaten", "diamond_shovel", Group.TOOLS, Skill.SALT_MAGNET, 0f, 6, 320, "SELTEN", 0x738BA4, 0xD8F4FF, "kernschliff:2;efficiency:5;unbreaking:3;stahlhaut:1", "Kristallkante für Sand und Kies.", "Salzmagnet: zieht bis zu 24 lose Items aus 6 Blöcken heran."),
        new Spec("saatsporn", "Saatsporn", "diamond_hoe", Group.TOOLS, Skill.SEED_MAGNET, 0f, 7, 360, "SELTEN", 0x557E32, 0xE5F38B, "stahlhaut:2;efficiency:5;unbreaking:4", "Gebogener Zinken für die große Ernte.", "Saatensog: zieht bis zu 24 Drops an; pflanzt reife Feldfrüchte mit Saatgut nach."),
        new Spec("perlentaucher", "Perlentaucher", "fishing_rod", Group.TOOLS, Skill.PEARL_DIVE, 0f, 0, 500, "SELTEN", 0x247B91, 0xB4F7EF, "tiefenfang:3;koederfluss:2;lure:4;luck_of_the_sea:4;unbreaking:4", "Schimmernde Rute mit Perlmuttrolle.", "Perlentauchgang: 18 s Wasseratmung, Nachtsicht und Delfingnade."),
        new Spec("splitterschnapper", "Splitterschnapper", "crossbow", Group.COMBAT, Skill.SHARD_SHOT, 8f, 22, 360, "SELTEN", 0x8C6448, 0xEED0A6, "quick_charge:3;piercing:4;stahlhaut:2;unbreaking:3", "Kompakte Armbrust mit mechanischer Sperre.", "Splitterblitz: 4 Herzen Rohschaden am Ziel; ein naher Gegner erhält 2 Herzen."),
        new Spec("glasbruch", "Glasbruch", "diamond_pickaxe", Group.TOOLS, Skill.CRYSTAL_RADAR, 0f, 10, 480, "SELTEN", 0x4593B9, 0xC4FFFF, "kernschliff:2;efficiency:6;unbreaking:4;fortune:2", "Facettierte Kristalle arbeiteten sich durch Stein.", "Kristallspürer: zeigt das nächste Eisen- oder Golderz im Radius 10."),
        new Spec("bernsteinbeil", "Bernsteinbeil", "diamond_axe", Group.TOOLS, Skill.AMBER_GUARD, 0f, 0, 440, "SELTEN", 0xA85215, 0xFFCF65, "kernschliff:2;efficiency:6;stahlhaut:2;unbreaking:4;kantenschliff:2", "Dunkler Griff mit eingelassenem Bernstein.", "Bernsteinpanzer: 8 s Resistenz I und 2 Absorptionsherzen."),
        new Spec("riffgabel", "Riffgabel", "trident", Group.COMBAT, Skill.TIDE, 8f, 8, 360, "EPISCH", 0x286F80, 0x8DEEDB, "loyalty:3;impaling:5;unbreaking:4;kantenschliff:2", "Meeresmetall mit einer kleinen Strömungsrune.", "Gezeitenstoß: Vorwärtsschub, 4 Herzen Rohschaden und 15 s Wasseratmung."),
        new Spec("basaltstampfer", "Basaltstampfer", "mace", Group.COMBAT, Skill.BASALT_WAVE, 7f, 4, 400, "EPISCH", 0x4B5463, 0xA0AAC0, "stosskern:2;unbreaking:4;density:4;kantenschliff:2", "Ein schwerer, kantiger Basaltkopf.", "Basaltwelle: 3,5 Herzen Rohschaden und Rückstoß in 4 Blöcken."),
        new Spec("frostspaten", "Frostspaten", "netherite_shovel", Group.TOOLS, Skill.FROST_FIELD, 5f, 5, 400, "EPISCH", 0x4D9BD1, 0xD6F8FF, "kernschliff:3;efficiency:6;unbreaking:4;stahlhaut:2", "Kaltes Metall mit Eiskristallspitze.", "Frostfeld: 2,5 Herzen Rohschaden und 5 s Verlangsamung in 5 Blöcken."),
        new Spec("sonnenrechen", "Sonnenrechen", "netherite_hoe", Group.TOOLS, Skill.SOLAR_HARVEST, 0f, 9, 480, "EPISCH", 0xB47D25, 0xFFF4A2, "efficiency:6;stahlhaut:3;unbreaking:4;mending:1", "Goldene Zinken für lange Farmarbeit.", "Sonnenernte: 12 s Eile II und Drop-Magnet; pflanzt mit Saatgut nach."),
        new Spec("lavakern", "Lavakern", "diamond_pickaxe", Group.TOOLS, Skill.LAVA_CORE, 0f, 0, 500, "EPISCH", 0xB53B15, 0xFFD077, "kernschliff:3;efficiency:6;fortune:3;unbreaking:4", "Ein erhitzter Kristall im Werkzeugkopf.", "Lavakern: 20 s Feuerresistenz und 12 s Eile II."),
        new Spec("sturmschneider", "Sturmschneider", "netherite_axe", Group.TOOLS, Skill.STORM_CUT, 9f, 4, 320, "EPISCH", 0x3977A4, 0xA0EAFF, "efficiency:6;stosskern:3;unbreaking:4;kantenschliff:3", "Gezacktes Blatt, in dem ein Windkern sitzt.", "Sturmstoß: 4,5 Herzen Rohschaden und heftiger Rückstoß in 4 Blöcken."),
        new Spec("nebelbogen", "Nebelbogen", "bow", Group.COMBAT, Skill.MIST_ARROW, 10f, 24, 320, "EPISCH", 0x6A59A0, 0xD6C8FF, "zielkern:3;unbreaking:4;power:5", "Leichter Bogen mit milchig-violetten Spitzen.", "Nebelstrahl: 5 Herzen Rohschaden, 4 s Blindheit und Verlangsamung."),
        new Spec("gletscherklaue", "Gletscherklaue", "netherite_pickaxe", Group.TOOLS, Skill.GLACIER_FOCUS, 0f, 0, 440, "EPISCH", 0x24639A, 0x90E5FF, "kernschliff:4;efficiency:6;fortune:3;unbreaking:5;mending:1", "Massiver Kern mit blauen Kanten.", "Gletscherfokus: 15 s Eile II und 5 s Resistenz I."),
        new Spec("phasenstab", "Phasenstab", "blaze_rod", Group.COMBAT, Skill.SHADOW_STEP, 0f, 0, 440, "LIMITIERT", 0x744DB0, 0xE7BEFF, "rune:2;kantenschliff:2", "Ein schwebender Kristall in einem Metallkäfig.", "Schattensprung: Vorwärtsschub, 8 s Unsichtbarkeit und Schnelligkeit II."),
        new Spec("waechtersiegel", "Wächtersiegel", "totem_of_undying", Group.COMBAT, Skill.GUARDIAN, 0f, 0, 700, "LIMITIERT", 0x887231, 0xFFE2A0, "rune:2;stahlhaut:3", "Eingraviertes Siegel eines alten Wächters.", "Wächterschild: 8 s Resistenz II, 4 Absorptionsherzen und Regeneration."),
        new Spec("obsidianbrecher", "Obsidianbrecher", "netherite_axe", Group.TOOLS, Skill.OBSIDIAN_CLEAVE, 11f, 4.5, 400, "LIMITIERT", 0x463859, 0xC2A3D8, "kantenschliff:4;efficiency:7;unbreaking:5;mending:1;stahlhaut:3", "Doppelblatt aus dunklem Metall, keine Schockexplosion.", "Obsidianhieb: 5,5 Herzen Rohschaden und 5 s Schwäche in 4,5 Blöcken."),
        new Spec("horizontlanze", "Horizontlanze", "trident", Group.COMBAT, Skill.LIGHTNING, 12f, 24, 440, "LIMITIERT", 0x27638C, 0xA6E5FF, "loyalty:3;unbreaking:5;impaling:6;kantenschliff:3;mending:1", "Drei gezackte Spitzen um einen leuchtenden Kern.", "Horizontblitz: 6 Herzen Rohschaden, kurzes Glühen und Verlangsamung."),
        new Spec("sternenamboss", "Sternenamboss", "mace", Group.COMBAT, Skill.GRAVITY_SMASH, 12f, 5, 480, "LIMITIERT", 0x694A89, 0xEAB5FF, "stosskern:3;unbreaking:5;density:5;kantenschliff:3;mending:1", "Metallhammer mit einem kleinen Sternenfragment.", "Sternensturz: 6 Herzen Rohschaden und schleudert Gegner hoch."),
        new Spec("eclipse", "Nixoria Eclipse", "netherite_sword", Group.COMBAT, Skill.ECLIPSE, 14f, 12, 440, "LIMITIERT", 0xBC3158, 0xFFC0A3, "kantenschliff:4;sharpness:6;unbreaking:5;mending:1", "Die seltene rote Nixoria-Klinge mit zweigeteilter Schneide.", "Sonnenfinsternis: 7 Herzen Rohschaden, 4 s Brand, heilt bei Treffer 2 Herzen."),
        new Spec("aetherkern", "Aetherkern", "netherite_pickaxe", Group.TOOLS, Skill.AETHER_RADAR, 0f, 14, 600, "LIMITIERT", 0x5F52A7, 0xE1C5FF, "kernschliff:4;efficiency:7;fortune:4;unbreaking:6;mending:1;stahlhaut:3", "Die beste klassische Spitzhacke. Kein Ersatz für einen Bohrer.", "Aetherradar: findet seltenes Erz im Radius 14; 15 s Eile II und Nachtsicht.")
    );

    public static Optional<Spec> byId(String id) {
        return ALL.stream().filter(s -> s.id().equals(id)).findFirst();
    }

    public static List<Spec> group(Group group) {
        return ALL.stream().filter(s -> s.group() == group).toList();
    }

    public static Material materialOf(Spec spec) {
        return Material.valueOf(spec.material().toUpperCase(Locale.ROOT));
    }

    public static ItemStack create(Spec spec, boolean preview, NixoriaUtilsPlugin plugin) {
        ItemStack stack = new ItemStack(materialOf(spec));
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        meta.setMaxStackSize(1);
        meta.setItemModel(new NamespacedKey("nixoria_items", spec.id()));
        meta.setEnchantmentGlintOverride(false);
        meta.displayName(TextUtil.gradient(spec.label(), spec.dark(), spec.light()));
        List<Component> lore = new ArrayList<>(List.of(
            TextUtil.bold("NIXORIA • " + spec.rarity(), NamedTextColor.color(spec.light())),
            TextUtil.plain(spec.description(), NamedTextColor.GRAY),
            TextUtil.plain(spec.ability(), NamedTextColor.AQUA)));
        if (spec.cooldownTicks() > 0) {
            lore.add(TextUtil.plain("Sneaken + Rechtsklick: Fähigkeit", NamedTextColor.YELLOW));
            lore.add(TextUtil.plain("Abklingzeit: " + (spec.cooldownTicks() / 20) + " Sekunden", NamedTextColor.GRAY));
        }
        // Verzauberungen: Vanilla als echte Enchantments, Custom als Lore + PDC.
        List<Component> enchLore = new ArrayList<>();
        StringBuilder customEnch = new StringBuilder();
        for (String pair : spec.enchantments().split(";")) {
            if (pair.isBlank()) continue;
            String[] parts = pair.split(":");
            String enchId = parts[0];
            int level = Integer.parseInt(parts[1]);
            if (CustomEnchantments.isCustom(enchId)) {
                enchLore.add(TextUtil.plain(CustomEnchantments.displayName(enchId) + " " + roman(level),
                        NamedTextColor.LIGHT_PURPLE));
                if (customEnch.length() > 0) customEnch.append(";");
                customEnch.append(enchId).append(":").append(level);
            } else {
                Enchantment vanilla = vanillaEnchantment(enchId);
                if (vanilla != null) {
                    stack.addEnchantment(vanilla, level);
                    enchLore.add(TextUtil.plain(vanillaDisplayName(enchId) + " " + roman(level),
                            NamedTextColor.BLUE));
                }
            }
        }
        lore.addAll(enchLore);
        if (preview) {
            lore.add(TextUtil.plain("Klicken zum Erhalten (OP)", NamedTextColor.GREEN));
        } else {
            meta.getPersistentDataContainer().set(
                    new NamespacedKey(plugin, "nixoria_weapon"), PersistentDataType.STRING, spec.id());
            if (customEnch.length() > 0) {
                meta.getPersistentDataContainer().set(
                        new NamespacedKey(plugin, "nixoria_ench"), PersistentDataType.STRING, customEnch.toString());
            }
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    static Enchantment vanillaEnchantment(String id) {
        return switch (id) {
            case "efficiency" -> Enchantment.EFFICIENCY;
            case "unbreaking" -> Enchantment.UNBREAKING;
            case "mending" -> Enchantment.MENDING;
            case "fortune" -> Enchantment.FORTUNE;
            case "sharpness" -> Enchantment.SHARPNESS;
            case "power" -> Enchantment.POWER;
            case "loyalty" -> Enchantment.LOYALTY;
            case "impaling" -> Enchantment.IMPALING;
            case "lure" -> Enchantment.LURE;
            case "luck_of_the_sea" -> Enchantment.LUCK_OF_THE_SEA;
            case "quick_charge" -> Enchantment.QUICK_CHARGE;
            case "piercing" -> Enchantment.PIERCING;
            case "density" -> Enchantment.DENSITY;
            default -> null;
        };
    }

    static String vanillaDisplayName(String id) {
        return switch (id) {
            case "efficiency" -> "Effizienz";
            case "unbreaking" -> "Haltbarkeit";
            case "mending" -> "Reparatur";
            case "fortune" -> "Glück";
            case "sharpness" -> "Schärfe";
            case "power" -> "Stärke";
            case "loyalty" -> "Treue";
            case "impaling" -> "Durchbohren";
            case "lure" -> "Köder";
            case "luck_of_the_sea" -> "Glück des Meeres";
            case "quick_charge" -> "Schnellladen";
            case "piercing" -> "Durchschlag";
            case "density" -> "Dichte";
            default -> id;
        };
    }

    static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            default -> String.valueOf(level);
        };
    }

    public static Optional<Spec> fromStack(ItemStack stack, NixoriaUtilsPlugin plugin) {
        if (stack == null || stack.getType().isAir()) return Optional.empty();
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return Optional.empty();
        String id = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "nixoria_weapon"), PersistentDataType.STRING);
        if (id == null) return Optional.empty();
        return byId(id).filter(s -> stack.getType() == materialOf(s));
    }
}
