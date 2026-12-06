package net.nixoria.drills.client;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.text.Text;
import net.nixoria.drills.DrillItem;
public final class TooltipCheck {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args) {
        int[] starts={0xB51830,0x2769D8,0xB84A08}, ends={0xFF8881,0x8DE4FF,0xFFD08A};
        for (DrillItem.Owner owner:DrillItem.Owner.values()) {
            List<Text> lines = new ArrayList<>(List.of(
                Text.literal("Bohrer V3"),
                Text.translatable("enchantment.minecraft.efficiency").append(Text.literal(" XV")),
                Text.translatable("enchantment.minecraft.mending"),
                Text.literal("Normaler Modus: Effizienz 15 | 5×5"),
                Text.literal("Immer: Haltbarkeit 10 | Mending")
            ));
            List<String> before=lines.stream().map(Text::getString).toList();
            List<Text> original=List.copyOf(lines);
            DrillTooltip.styleTooltip(lines, owner);
            check(lines.size()==6,"line count");
            check(lines.get(3).getString().startsWith("Nutze die Macht des Owners "),"motto after enchants");
            for(int i=0;i<before.size();i++) check(lines.get(i<3?i:i+1).getString().equals(before.get(i)),"existing text lost");
            for(int i=1;i<original.size();i++) check(lines.get(i<3?i:i+1)==original.get(i),"ordinary text restyled");
            for(Text t:List.of(lines.getFirst(),lines.get(3))) {
                check(!t.getSiblings().isEmpty(),"missing gradient");
                var first=t.getSiblings().getFirst().getStyle();
                var last=t.getSiblings().getLast().getStyle();
                check(first.isBold() && last.isBold() && !first.isItalic() && !last.isItalic(),"style");
                check(first.getColor()!=null && last.getColor()!=null,"color");
                check(first.getColor().getRgb()!=last.getColor().getRgb(),"gradient");
                check(first.getColor().getRgb()==starts[owner.ordinal()] && last.getColor().getRgb()==ends[owner.ordinal()],"exact gradient endpoints");
            }
            System.out.println("TOOLTIP TEST PASS "+owner+": original enchant/lore objects / title and motto bold gradient / motto after enchantments");
            List<Text> noEnchants = new ArrayList<>(List.of(Text.literal("Test"),Text.literal("Lore")));
            DrillTooltip.styleTooltip(noEnchants,owner);
            check(noEnchants.get(1).getString().startsWith("Nutze"),"fallback index");
        }
    }
}
