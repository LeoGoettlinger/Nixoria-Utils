package net.nixoria;

import net.nixoria.ability.WeaponAbilities;
import net.nixoria.catalog.WeaponCatalog;
import net.nixoria.command.NixoriaCommands;
import net.nixoria.config.NixoriaConfig;
import net.nixoria.drill.DrillAnimation;
import net.nixoria.drill.DrillManager;
import net.nixoria.enchant.CustomEnchantments;
import net.nixoria.gui.NixoriaMenu;
import net.nixoria.soulbound.SoulboundManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Nixoria Utils — Bukkit/Paper/LeafMC Plugin 26.2–26.3.
 * Port der Fabric-Mod 1.7.0 (Autor in der Mod: JayJay / Nixoria, im Port: SampleCraft).
 * LeafMC ist Paper-kompatibel; das Plugin kompiliert gegen Paper-API 26.2 und läuft auf 26.2–26.3.
 */
public final class NixoriaUtilsPlugin extends JavaPlugin {
    private static NixoriaUtilsPlugin instance;

    public static NixoriaUtilsPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        NixoriaConfig.initialize(this);

        DrillManager drills = new DrillManager(this);
        DrillAnimation animation = new DrillAnimation(this);
        WeaponAbilities abilities = new WeaponAbilities(this);
        SoulboundManager soulbound = new SoulboundManager(this);
        NixoriaMenu menu = new NixoriaMenu(this);
        CustomEnchantments enchants = new CustomEnchantments(this);
        NixoriaCommands commands = new NixoriaCommands(this, menu, soulbound);

        getServer().getPluginManager().registerEvents(drills, this);
        getServer().getPluginManager().registerEvents(animation, this);
        getServer().getPluginManager().registerEvents(abilities, this);
        getServer().getPluginManager().registerEvents(soulbound, this);
        getServer().getPluginManager().registerEvents(menu, this);
        getServer().getPluginManager().registerEvents(enchants, this);

        drills.startSyncTask();
        animation.start();

        for (String cmd : new String[]{"itemselector", "nixoria", "nu", "soulbind", "customitems"}) {
            var c = getCommand(cmd);
            if (c != null) {
                c.setExecutor(commands);
                c.setTabCompleter(commands);
            } else {
                getLogger().warning("Befehl nicht in plugin.yml registriert: " + cmd);
            }
        }

        getLogger().info("Nixoria Utils " + getDescription().getVersion()
                + " von SampleCraft geladen — 9 Bohrer, " + WeaponCatalog.ALL.size() + " Custom-Items (LeafMC/Paper 26.2–26.3, Animation aktiv).");
        getLogger().info("Texture-Pack: /texturepack/build/libs/Nixoria-Texturepack-26.1-26.3.zip (formate 84–97, MC 26.1–26.3).");
    }

    @Override
    public void onDisable() {
        instance = null;
    }
}
