package net.nixoria.drills;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
public final class HotbarNameCheck {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args) throws Exception {
        check(DrillItem.class.getDeclaredMethod("getName", ItemStack.class).getReturnType()==Text.class,"missing item name override");
        int[] starts={0xB51830,0x2769D8,0xB84A08}, ends={0xFF8881,0x8DE4FF,0xFFD08A};
        for(DrillItem.Owner owner:DrillItem.Owner.values()) {
            String title=switch(owner){case JAYJAY->"JayJays Bohrer V3";case BOB->"Bobs Bohrer V3";case SAMPLE->"Samples Bohrer V3";};
            Text inner=DrillNames.colored(Text.literal(title),owner);
            // Vanilla InGameHud wraps the ItemStack name and sets its rarity color.
            Text hud=Text.empty().append(inner).formatted(Formatting.WHITE);
            var colors=new ArrayList<Integer>();
            hud.visit((style,chunk)->{
                if(!chunk.isEmpty()){
                    check(style.isBold(),"HUD text not bold");
                    colors.add(style.getColor().getRgb());
                }
                return Optional.empty();
            },Style.EMPTY);
            check(hud.getString().equals(title),"title changed");
            check(colors.getFirst()==starts[owner.ordinal()],"wrong first color");
            check(colors.getLast()==ends[owner.ordinal()],"wrong last color");
            check(colors.stream().distinct().count()>2,"no gradient");
            System.out.println("HOTBAR TEST PASS "+owner+": Minecraft HUD wrapper retained exact bold RGB gradient");
        }
    }
}
