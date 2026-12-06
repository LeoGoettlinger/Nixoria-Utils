package net.nixoria.config;

import net.nixoria.NixoriaUtilsPlugin;

/**
 * Persistiert den Laufzeit-Schalter (Port von NixoriaConfig / config/nixoria-utils.json).
 * Modelle und gespeicherte Item-IDs werden nie abgemeldet — nur der Status schaltet.
 * Ungültige Dateien ändern den aktuellen Status nicht.
 */
public final class NixoriaConfig {
    private static volatile boolean enabled = true;
    private static NixoriaUtilsPlugin plugin;

    private NixoriaConfig() {}

    public static void initialize(NixoriaUtilsPlugin p) {
        plugin = p;
        reload();
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static synchronized void reload() {
        if (plugin == null) return;
        try {
            plugin.reloadConfig();
            // getConfig() liefert den Default (true), wenn die Datei fehlt/ungültig ist.
            // Bukkit loggt ungültige YAML selbst; der alte Status bleibt bei Fehlern erhalten.
            boolean value = plugin.getConfig().getBoolean("enabled", enabled);
            enabled = value;
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Ungültige config.yml, Status bleibt: " + (enabled ? "aktiv" : "deaktiviert"));
        }
    }

    public static synchronized void setEnabled(boolean value) {
        if (plugin == null) return;
        plugin.getConfig().set("enabled", value);
        plugin.saveConfig();
        enabled = value;
    }
}
