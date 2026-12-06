package net.nixoria.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Farbverläufe und Lore-Helfer — Port von DrillNames / WeaponCatalog.gradient.
 * Der echte Item-Name ist farbig, auch in der Hotbar-Anzeige.
 */
public final class TextUtil {
    private TextUtil() {}

    /** Farbverlauf wie in der Mod: dunkel → hell, fett, nicht kursiv. */
    public static Component gradient(String text, int dark, int light) {
        int[] cps = text.codePoints().toArray();
        if (cps.length == 0) return Component.empty();
        TextComponent.Builder line = Component.text()
                .decorate(TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false);
        for (int i = 0; i < cps.length; i++) {
            double t = cps.length < 2 ? 0 : (double) i / (cps.length - 1);
            int rgb = channel(dark, light, 16, t) << 16
                    | channel(dark, light, 8, t) << 8
                    | channel(dark, light, 0, t);
            line.append(Component.text(new String(Character.toChars(cps[i])))
                    .color(TextColor.color(rgb))
                    .decorate(TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
        }
        return line.build();
    }

    private static int channel(int a, int b, int shift, double t) {
        return (int) Math.round(((a >> shift) & 255) * (1 - t) + ((b >> shift) & 255) * t);
    }

    public static Component plain(String s, NamedTextColor color) {
        return Component.text(s).color(color)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, false);
    }

    public static Component plain(String s, TextColor color) {
        return Component.text(s).color(color)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, false);
    }

    public static Component bold(String s, NamedTextColor color) {
        return Component.text(s).color(color)
                .decorate(TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false);
    }
}
