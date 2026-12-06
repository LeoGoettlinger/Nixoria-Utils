package net.nixoria.drills;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

/** The real item name is colored, including when Minecraft shows it over the hotbar. */
public final class DrillNames {
    private DrillNames() {}
    public static Text colored(Text base, DrillItem.Owner owner) {
        int dark, light;
        switch (owner) {
            case JAYJAY -> { dark=0xB51830; light=0xFF8881; }
            case BOB -> { dark=0x2769D8; light=0x8DE4FF; }
            case SAMPLE -> { dark=0xB84A08; light=0xFFD08A; }
            default -> throw new IllegalArgumentException("Unknown drill owner");
        }
        int[] cps = base.getString().codePoints().toArray();
        if (cps.length == 0) return base;
        MutableText line = Text.empty().setStyle(Style.EMPTY.withBold(true).withItalic(false));
        for (int i=0;i<cps.length;i++) {
            double t = cps.length < 2 ? 0 : (double)i/(cps.length-1);
            int rgb = channel(dark,light,16,t)<<16 | channel(dark,light,8,t)<<8 | channel(dark,light,0,t);
            line.append(Text.literal(new String(Character.toChars(cps[i])))
                .setStyle(Style.EMPTY.withColor(rgb).withBold(true).withItalic(false)));
        }
        return line;
    }
    private static int channel(int a,int b,int shift,double t) {
        return (int)Math.round(((a>>shift)&255)*(1-t)+((b>>shift)&255)*t);
    }
}
