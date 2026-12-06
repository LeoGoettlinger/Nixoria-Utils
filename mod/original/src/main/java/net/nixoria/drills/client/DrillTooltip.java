package net.nixoria.drills.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.nixoria.drills.DrillItem;
import net.nixoria.drills.Soulbound;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
import java.util.List;

/** Owner-colored tooltips, with no modification to mining or enchantment data. */
public final class DrillTooltip implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> styleStackTooltip(stack, lines));
    }

    static void styleStackTooltip(ItemStack stack, List<Text> lines) {
        if (stack.getItem() instanceof DrillItem drill) {
            styleTooltip(lines, drill.owner);
        }
        if (Soulbound.isBound(stack)) lines.add(soulboundLabel());
    }

    static Text soulboundLabel() {
        return Text.literal("Soulbound").setStyle(Style.EMPTY.withColor(Formatting.GRAY).withBold(false).withItalic(false));
    }

    static void styleTooltip(List<Text> lines, DrillItem.Owner owner) {
        if (lines.isEmpty()) return;
        int dark, light;
        String ownerName;
        switch (owner) {
            case JAYJAY -> { dark = 0xB51830; light = 0xFF8881; ownerName = "JayJay"; }
            case BOB -> { dark = 0x2769D8; light = 0x8DE4FF; ownerName = "Bob"; }
            case SAMPLE -> { dark = 0xB84A08; light = 0xFFD08A; ownerName = "Sample"; }
            default -> throw new IllegalArgumentException("Unknown drill owner");
        }
        // Identify actual vanilla enchantment translation keys before replacing the style.
        int lastEnchantment = 0;
        for (int i = 1; i < lines.size(); i++) {
            if (isEnchantment(lines.get(i))) lastEnchantment = i;
        }
        // Only the item title and owner motto get the custom gradient.
        // Leave enchantments, attributes and ordinary lore exactly as Minecraft supplies them.
        String plain = lines.getFirst().getString();
        if (!plain.isEmpty()) lines.set(0, gradient(plain, dark, light));
        // When an enchantment is hidden or no enchantment is present, put the motto below the title.
        lines.add(lastEnchantment + 1, gradient("Nutze die Macht des Owners " + ownerName, dark, light));
    }

    private static boolean isEnchantment(Text text) {
        if (text.getContent() instanceof TranslatableTextContent tr && tr.getKey().startsWith("enchantment.")) return true;
        for (Text sibling : text.getSiblings()) if (isEnchantment(sibling)) return true;
        return false;
    }

    static MutableText gradient(String text, int dark, int light) {
        int[] cps = text.codePoints().toArray();
        MutableText line = Text.empty().setStyle(Style.EMPTY.withBold(true).withItalic(false));
        for (int i = 0; i < cps.length; i++) {
            double t = cps.length < 2 ? 0 : (double)i / (cps.length - 1);
            int rgb = channel(dark, light, 16, t) << 16
                    | channel(dark, light, 8, t) << 8 | channel(dark, light, 0, t);
            line.append(Text.literal(new String(Character.toChars(cps[i])))
                    .setStyle(Style.EMPTY.withColor(rgb).withBold(true).withItalic(false)));
        }
        return line;
    }

    private static int channel(int a, int b, int shift, double t) {
        return (int)Math.round(((a >> shift)&255)*(1-t) + ((b >> shift)&255)*t);
    }
}
